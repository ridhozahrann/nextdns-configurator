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
    fun isCacheStale(maxAgeMillis: Long = DEFAULT_AUTO_SYNC_TTL_MS): Boolean
    suspend fun syncFromGitHub(force: Boolean = false): GuideSyncResult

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
) : GuideMarkdownStore {
    private val cacheFile: File
        get() = File(appContext.filesDir, CACHE_FILE_NAME)

    override fun readCached(): String? = runCatching {
        if (cacheFile.exists()) cacheFile.readText() else null
    }.getOrNull()

    override fun writeCached(markdown: String) {
        runCatching { cacheFile.writeText(markdown) }
    }

    override fun readBundled(): String? = runCatching {
        appContext.assets.open(BUNDLED_ASSET_NAME).bufferedReader().use { it.readText() }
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
    private val rawReadmeUrl: String = YokoffingGuideData.RAW_README_URL,
    private val client: OkHttpClient = defaultGuideHttpClient(),
    private val nowProvider: () -> Long = { System.currentTimeMillis() },
) : YokoffingGuideRepository {

    override fun loadInitialGuide(): YokoffingGuideData {
        val cached = markdownStore.readCached()
        if (!cached.isNullOrBlank()) {
            val parsed = runCatching {
                YokoffingMarkdownParser.parse(
                    markdown = cached,
                    source = GuideSource.CACHED_GITHUB,
                    lastSyncedAtMillis = prefsStore.yokoffingGuideSyncedAtMillis,
                    etag = prefsStore.yokoffingGuideEtag,
                )
            }.getOrNull()
            if (parsed != null && parsed.toggles.isNotEmpty()) {
                return parsed
            }
        }
        return loadBundledGuide()
    }

    override fun isCacheStale(maxAgeMillis: Long): Boolean {
        val lastSynced = prefsStore.yokoffingGuideSyncedAtMillis ?: return true
        return (nowProvider() - lastSynced) >= maxAgeMillis
    }

    override suspend fun syncFromGitHub(force: Boolean): GuideSyncResult = withContext(Dispatchers.IO) {
        val fallback = loadInitialGuide()
        val savedEtag = prefsStore.yokoffingGuideEtag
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
                        prefsStore.yokoffingGuideSyncedAtMillis = now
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
                        val parsed = YokoffingMarkdownParser.parse(
                            markdown = markdown,
                            source = GuideSource.LIVE_GITHUB,
                            lastSyncedAtMillis = now,
                            etag = newEtag,
                        )
                        // Guard against malformed/HTML responses overwriting a healthy cache
                        if (parsed.toggles.size < 5) {
                            return@withContext GuideSyncResult.Failed(
                                message = "Format panduan GitHub tidak dikenali. Tetap memakai data tersimpan.",
                                fallbackGuide = fallback,
                            )
                        }
                        markdownStore.writeCached(markdown)
                        prefsStore.yokoffingGuideEtag = newEtag
                        prefsStore.yokoffingGuideSyncedAtMillis = now
                        return@withContext GuideSyncResult.Updated(parsed)
                    }
                    else -> {
                        return@withContext GuideSyncResult.Failed(
                            message = "Gagal mengambil pembaruan dari GitHub (HTTP ${response.code}).",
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
                fallbackGuide = fallback,
            )
        } catch (_: Exception) {
            return@withContext GuideSyncResult.Failed(
                message = "Gagal memperbarui panduan dari GitHub.",
                fallbackGuide = fallback,
            )
        }
    }

    private fun loadBundledGuide(): YokoffingGuideData {
        val raw = markdownStore.readBundled().orEmpty()
        if (raw.isBlank()) return YokoffingGuideData.EMPTY
        return YokoffingMarkdownParser.parse(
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
            client: OkHttpClient = defaultGuideHttpClient(),
        ): GitHubYokoffingGuideRepository = GitHubYokoffingGuideRepository(
            markdownStore = AndroidGuideMarkdownStore(appContext),
            prefsStore = prefsStore,
            client = client,
        )

        fun defaultGuideHttpClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(12, TimeUnit.SECONDS)
            .build()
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
