package id.ridhozahrann.nextdns.data.guide

import android.content.Context
import id.ridhozahrann.nextdns.core.storage.PreferencesStore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.IOException
import java.util.concurrent.TimeUnit

interface YokoffingGuideRepository {
    fun loadInitialGuide(): YokoffingGuideData
    fun loadInitialGuide(repo: GuideReferenceRepo): YokoffingGuideData = loadInitialGuide()
    fun isCacheStale(maxAgeMillis: Long = DEFAULT_AUTO_SYNC_TTL_MS): Boolean
    fun isCacheStale(repo: GuideReferenceRepo, maxAgeMillis: Long = DEFAULT_AUTO_SYNC_TTL_MS): Boolean =
        isCacheStale(maxAgeMillis)
    suspend fun syncFromGitHub(force: Boolean = false): GuideSyncResult
    suspend fun syncFromGitHub(repo: GuideReferenceRepo, force: Boolean = false): GuideSyncResult =
        syncFromGitHub(force)

    companion object {
        const val DEFAULT_AUTO_SYNC_TTL_MS = 24L * 60L * 60L * 1000L // 24 hours
    }
}

interface GuideMarkdownStore {
    fun readCached(): String?
    fun writeCached(markdown: String)
    fun readBundled(): String?
}

class AndroidGuideMarkdownStore(
    private val appContext: Context,
    private val cacheFileName: String = CACHE_FILE_NAME,
    private val bundledAssetName: String = BUNDLED_ASSET_NAME,
) : GuideMarkdownStore {
    private val cacheFile: File
        get() = File(appContext.filesDir, cacheFileName)

    override fun readCached(): String? = runCatching {
        if (cacheFile.exists()) cacheFile.readText() else null
    }.getOrNull()

    override fun writeCached(markdown: String) {
        runCatching { cacheFile.writeText(markdown) }
    }

    override fun readBundled(): String? = runCatching {
        appContext.assets.open(bundledAssetName).bufferedReader().use { it.readText() }
    }.getOrNull()

    companion object {
        private const val CACHE_FILE_NAME = "yokoffing_readme_cache.md"
        private const val BUNDLED_ASSET_NAME = "yokoffing_readme_fallback.md"
    }
}

class InMemoryGuideMarkdownStore(
    private var cached: String? = null,
    private val bundled: String? = null,
) : GuideMarkdownStore {
    override fun readCached(): String? = cached
    override fun writeCached(markdown: String) {
        cached = markdown
    }

    override fun readBundled(): String? = bundled
}

class GitHubYokoffingGuideRepository(
    private val markdownStore: GuideMarkdownStore,
    private val prefsStore: PreferencesStore,
    private val guideRepo: GuideReferenceRepo = GuideReferenceRepo.YOKOFFING,
    private val rawReadmeUrl: String = guideRepo.rawReadmeUrl,
    private val client: OkHttpClient = defaultGuideHttpClient(),
    private val nowProvider: () -> Long = { System.currentTimeMillis() },
) : YokoffingGuideRepository {

    private fun readEtag(): String? = when (guideRepo) {
        GuideReferenceRepo.YOKOFFING -> prefsStore.yokoffingGuideEtag
        GuideReferenceRepo.KHANH -> prefsStore.khanhGuideEtag
    }

    private fun writeEtag(value: String?) {
        when (guideRepo) {
            GuideReferenceRepo.YOKOFFING -> prefsStore.yokoffingGuideEtag = value
            GuideReferenceRepo.KHANH -> prefsStore.khanhGuideEtag = value
        }
    }

    private fun readSyncedAt(): Long? = when (guideRepo) {
        GuideReferenceRepo.YOKOFFING -> prefsStore.yokoffingGuideSyncedAtMillis
        GuideReferenceRepo.KHANH -> prefsStore.khanhGuideSyncedAtMillis
    }

    private fun writeSyncedAt(value: Long?) {
        when (guideRepo) {
            GuideReferenceRepo.YOKOFFING -> prefsStore.yokoffingGuideSyncedAtMillis = value
            GuideReferenceRepo.KHANH -> prefsStore.khanhGuideSyncedAtMillis = value
        }
    }

    private fun parseMarkdown(
        markdown: String,
        source: GuideSource,
        lastSyncedAtMillis: Long?,
        etag: String?,
    ): YokoffingGuideData = when (guideRepo) {
        GuideReferenceRepo.YOKOFFING -> YokoffingMarkdownParser.parse(
            markdown = markdown,
            source = source,
            lastSyncedAtMillis = lastSyncedAtMillis,
            etag = etag,
        )
        GuideReferenceRepo.KHANH -> KhanhMarkdownParser.parse(
            markdown = markdown,
            source = source,
            lastSyncedAtMillis = lastSyncedAtMillis,
            etag = etag,
        )
    }

    override fun loadInitialGuide(): YokoffingGuideData {
        val cached = markdownStore.readCached()
        if (!cached.isNullOrBlank()) {
            val parsed = runCatching {
                parseMarkdown(
                    markdown = cached,
                    source = GuideSource.CACHED_GITHUB,
                    lastSyncedAtMillis = readSyncedAt(),
                    etag = readEtag(),
                )
            }.getOrNull()
            if (parsed != null && parsed.toggles.isNotEmpty()) {
                return parsed
            }
        }
        return loadBundledGuide()
    }

    override fun isCacheStale(maxAgeMillis: Long): Boolean {
        val lastSynced = readSyncedAt() ?: return true
        return (nowProvider() - lastSynced) >= maxAgeMillis
    }

    override suspend fun syncFromGitHub(force: Boolean): GuideSyncResult = withContext(Dispatchers.IO) {
        val fallback = loadInitialGuide()
        val savedEtag = readEtag()
        val hasValidCache = !markdownStore.readCached().isNullOrBlank()

        val requestBuilder = Request.Builder()
            .url(rawReadmeUrl)
            .header("Accept", "text/plain, text/markdown")
            .header("User-Agent", "NextDNS-Mobile-Configurator/1.0")

        if (!savedEtag.isNullOrBlank() && hasValidCache) {
            requestBuilder.header("If-None-Match", savedEtag)
        }

        try {
            client.newCall(requestBuilder.build()).execute().use { response ->
                val now = nowProvider()
                when (response.code) {
                    304 -> {
                        writeSyncedAt(now)
                        val upToDate = fallback.copy(
                            source = GuideSource.LIVE_GITHUB,
                            lastSyncedAtMillis = now,
                            etag = savedEtag,
                        )
                        return@withContext GuideSyncResult.UpToDate(upToDate)
                    }
                    in 200..299 -> {
                        val markdown = response.body?.string().orEmpty()
                        val newEtag = response.header("ETag")
                        val parsed = parseMarkdown(
                            markdown = markdown,
                            source = GuideSource.LIVE_GITHUB,
                            lastSyncedAtMillis = now,
                            etag = newEtag,
                        )
                        // Guard against malformed/HTML responses overwriting a healthy cache
                        if (parsed.toggles.size < 5) {
                            return@withContext GuideSyncResult.Failed(
                                message = "Format panduan GitHub tidak dikenali. Tetap memakai data tersimpan.",
                                messageEn = "Unrecognized GitHub guide format. Keeping saved guide.",
                                fallbackGuide = fallback,
                            )
                        }
                        markdownStore.writeCached(markdown)
                        writeEtag(newEtag)
                        writeSyncedAt(now)
                        return@withContext GuideSyncResult.Updated(parsed)
                    }
                    else -> {
                        return@withContext GuideSyncResult.Failed(
                            message = "Gagal mengambil pembaruan dari GitHub (HTTP ${response.code}).",
                            messageEn = "Failed to fetch guide update from GitHub (HTTP ${response.code}).",
                            fallbackGuide = fallback,
                        )
                    }
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: IOException) {
            return@withContext GuideSyncResult.Failed(
                message = "Tidak dapat menghubungi GitHub. Menampilkan panduan tersimpan.",
                messageEn = "Could not reach GitHub. Showing saved guide.",
                fallbackGuide = fallback,
            )
        } catch (_: Exception) {
            return@withContext GuideSyncResult.Failed(
                message = "Gagal memperbarui panduan dari GitHub.",
                messageEn = "Failed to update guide from GitHub.",
                fallbackGuide = fallback,
            )
        }
    }

    private fun loadBundledGuide(): YokoffingGuideData {
        val raw = markdownStore.readBundled().orEmpty()
        if (raw.isBlank()) return YokoffingGuideData.EMPTY.copy(repo = guideRepo, repoUrl = guideRepo.repoUrl)
        return parseMarkdown(
            markdown = raw,
            source = GuideSource.BUNDLED,
            lastSyncedAtMillis = null,
            etag = null,
        )
    }

    companion object {
        fun forAndroid(
            appContext: Context,
            prefsStore: PreferencesStore,
            guideRepo: GuideReferenceRepo = GuideReferenceRepo.YOKOFFING,
            client: OkHttpClient = defaultGuideHttpClient(),
        ): GitHubYokoffingGuideRepository = GitHubYokoffingGuideRepository(
            markdownStore = AndroidGuideMarkdownStore(
                appContext = appContext,
                cacheFileName = guideRepo.cacheFileName,
                bundledAssetName = guideRepo.bundledAssetName,
            ),
            prefsStore = prefsStore,
            guideRepo = guideRepo,
            client = client,
        )

        fun defaultGuideHttpClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(12, TimeUnit.SECONDS)
            .build()
    }
}

class MultiRepoGuideRepository(
    private val repositories: Map<GuideReferenceRepo, YokoffingGuideRepository>,
) : YokoffingGuideRepository {

    private fun repoFor(repo: GuideReferenceRepo): YokoffingGuideRepository =
        repositories[repo] ?: repositories.values.first()

    override fun loadInitialGuide(): YokoffingGuideData =
        repoFor(GuideReferenceRepo.YOKOFFING).loadInitialGuide()

    override fun loadInitialGuide(repo: GuideReferenceRepo): YokoffingGuideData =
        repoFor(repo).loadInitialGuide()

    override fun isCacheStale(maxAgeMillis: Long): Boolean =
        repoFor(GuideReferenceRepo.YOKOFFING).isCacheStale(maxAgeMillis)

    override fun isCacheStale(repo: GuideReferenceRepo, maxAgeMillis: Long): Boolean =
        repoFor(repo).isCacheStale(maxAgeMillis)

    override suspend fun syncFromGitHub(force: Boolean): GuideSyncResult =
        repoFor(GuideReferenceRepo.YOKOFFING).syncFromGitHub(force)

    override suspend fun syncFromGitHub(repo: GuideReferenceRepo, force: Boolean): GuideSyncResult =
        repoFor(repo).syncFromGitHub(force)

    companion object {
        fun forAndroid(
            appContext: Context,
            prefsStore: PreferencesStore,
            client: OkHttpClient = GitHubYokoffingGuideRepository.defaultGuideHttpClient(),
        ): MultiRepoGuideRepository = MultiRepoGuideRepository(
            repositories = GuideReferenceRepo.entries.associateWith { repo ->
                GitHubYokoffingGuideRepository.forAndroid(
                    appContext = appContext,
                    prefsStore = prefsStore,
                    guideRepo = repo,
                    client = client,
                )
            },
        )
    }
}

class StaticYokoffingGuideRepository(
    private val initial: YokoffingGuideData = YokoffingGuideData.EMPTY,
    private val stale: Boolean = false,
    private val syncHandler: suspend (Boolean) -> GuideSyncResult = { GuideSyncResult.UpToDate(initial) },
) : YokoffingGuideRepository {
    override fun loadInitialGuide(): YokoffingGuideData = initial
    override fun isCacheStale(maxAgeMillis: Long): Boolean = stale
    override suspend fun syncFromGitHub(force: Boolean): GuideSyncResult = syncHandler(force)
}
