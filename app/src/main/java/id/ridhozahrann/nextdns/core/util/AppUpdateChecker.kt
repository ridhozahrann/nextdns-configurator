package id.ridhozahrann.nextdns.core.util

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.util.Locale
import java.util.concurrent.TimeUnit

data class AppReleaseInfo(
    val tagName: String,
    val versionName: String,
    val releaseName: String,
    val htmlUrl: String,
    val apkDownloadUrl: String?,
    val apkName: String?,
    val expectedSha256: String?,
    val notesPreview: String?,
    val publishedAt: String?,
)

sealed interface UpdateCheckState {
    data object Idle : UpdateCheckState
    data object Checking : UpdateCheckState
    data class UpToDate(val currentVersion: String) : UpdateCheckState
    data class UpdateAvailable(val release: AppReleaseInfo) : UpdateCheckState
    data class Error(val messageId: String, val messageEn: String) : UpdateCheckState {
        fun localizedMessage(isEnglish: Boolean): String = if (isEnglish) messageEn else messageId
    }
}

sealed interface UpdateCheckResult {
    data class UpToDate(val currentVersion: String) : UpdateCheckResult
    data class UpdateAvailable(val release: AppReleaseInfo) : UpdateCheckResult
    data class Failed(val messageId: String, val messageEn: String) : UpdateCheckResult
}

interface AppUpdateChecker {
    suspend fun checkLatestRelease(currentVersion: String): UpdateCheckResult
}

class GitHubAppUpdateChecker(
    private val latestReleaseApiUrl: String = DEFAULT_LATEST_RELEASE_URL,
    private val client: OkHttpClient = defaultUpdateHttpClient(),
) : AppUpdateChecker {

    private val json = Json { ignoreUnknownKeys = true }

    override suspend fun checkLatestRelease(currentVersion: String): UpdateCheckResult =
        withContext(Dispatchers.IO) {
            val request = Request.Builder()
                .url(latestReleaseApiUrl)
                .header("Accept", "application/vnd.github+json")
                .header("User-Agent", "NextDNS-Mobile-Configurator/$currentVersion")
                .get()
                .build()
            try {
                client.newCall(request).execute().use { response ->
                    if (response.code !in 200..299) {
                        return@withContext UpdateCheckResult.Failed(
                            messageId = "Gagal memeriksa pembaruan (HTTP ${response.code}).",
                            messageEn = "Failed to check for updates (HTTP ${response.code}).",
                        )
                    }
                    val body = response.body?.string().orEmpty()
                    if (body.isBlank()) {
                        return@withContext UpdateCheckResult.Failed(
                            messageId = "Respons rilis GitHub kosong.",
                            messageEn = "Empty GitHub release response.",
                        )
                    }
                    val root = runCatching { json.parseToJsonElement(body) as? JsonObject }.getOrNull()
                        ?: return@withContext UpdateCheckResult.Failed(
                            messageId = "Respons rilis GitHub tidak dapat dibaca.",
                            messageEn = "Could not parse GitHub release response.",
                        )

                    val isDraft = (root["draft"] as? JsonPrimitive)?.booleanOrNull == true
                    val isPrerelease = (root["prerelease"] as? JsonPrimitive)?.booleanOrNull == true
                    if (isDraft || isPrerelease) {
                        return@withContext UpdateCheckResult.UpToDate(currentVersion)
                    }

                    val tagName = (root["tag_name"] as? JsonPrimitive)
                        ?.takeIf { it.isString }
                        ?.content
                        ?.trim()
                        .orEmpty()
                    val normalizedVersion = normalizeSemVerTag(tagName)
                    if (normalizedVersion.isEmpty()) {
                        return@withContext UpdateCheckResult.UpToDate(currentVersion)
                    }

                    if (!isNewerVersion(latestTag = tagName, currentVersion = currentVersion)) {
                        return@withContext UpdateCheckResult.UpToDate(currentVersion)
                    }

                    val htmlUrl = (root["html_url"] as? JsonPrimitive)
                        ?.takeIf { it.isString }
                        ?.content
                        ?.trim()
                        ?.takeIf { it.startsWith("https://", ignoreCase = true) }
                        ?: DEFAULT_RELEASES_PAGE_URL
                    val releaseName = (root["name"] as? JsonPrimitive)
                        ?.takeIf { it.isString }
                        ?.content
                        ?.trim()
                        ?.takeIf { it.isNotEmpty() }
                        ?: tagName
                    val publishedAt = (root["published_at"] as? JsonPrimitive)
                        ?.takeIf { it.isString }
                        ?.content
                        ?.trim()
                    val rawBody = (root["body"] as? JsonPrimitive)
                        ?.takeIf { it.isString }
                        ?.content
                        ?.trim()
                        ?.takeIf { it.isNotEmpty() }

                    val assets = root["assets"] as? JsonArray
                    var apkUrl: String? = null
                    var apkName: String? = null
                    var shaAssetUrl: String? = null
                    assets?.forEach { assetElem ->
                        val assetObj = assetElem as? JsonObject ?: return@forEach
                        val name = (assetObj["name"] as? JsonPrimitive)?.takeIf { it.isString }?.content?.trim()
                            ?: return@forEach
                        val downloadUrl = (assetObj["browser_download_url"] as? JsonPrimitive)
                            ?.takeIf { it.isString }
                            ?.content
                            ?.trim()
                            ?.takeIf { it.startsWith("https://", ignoreCase = true) }
                            ?: return@forEach
                        if (apkUrl == null && name.endsWith(".apk", ignoreCase = true)) {
                            apkUrl = downloadUrl
                            apkName = name
                        }
                        if (shaAssetUrl == null && name.endsWith(".sha256", ignoreCase = true)) {
                            shaAssetUrl = downloadUrl
                        }
                    }

                    val expectedSha = shaAssetUrl?.let { fetchSha256Asset(it, currentVersion) }

                    UpdateCheckResult.UpdateAvailable(
                        AppReleaseInfo(
                            tagName = tagName,
                            versionName = normalizedVersion,
                            releaseName = releaseName,
                            htmlUrl = htmlUrl,
                            apkDownloadUrl = apkUrl,
                            apkName = apkName,
                            expectedSha256 = expectedSha,
                            notesPreview = rawBody,
                            publishedAt = publishedAt,
                        ),
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: IOException) {
                UpdateCheckResult.Failed(
                    messageId = "Tidak dapat menjangkau GitHub. Periksa koneksi internet Anda.",
                    messageEn = "Could not reach GitHub. Check your internet connection.",
                )
            } catch (_: Exception) {
                UpdateCheckResult.Failed(
                    messageId = "Gagal memeriksa pembaruan aplikasi.",
                    messageEn = "Failed to check for app updates.",
                )
            }
        }

    private fun fetchSha256Asset(url: String, currentVersion: String): String? {
        if (!url.startsWith("https://", ignoreCase = true)) return null
        return runCatching {
            val req = Request.Builder()
                .url(url)
                .header("Accept", "text/plain")
                .header("User-Agent", "NextDNS-Mobile-Configurator/$currentVersion")
                .get()
                .build()
            client.newCall(req).execute().use { res ->
                if (res.code !in 200..299) return@use null
                val contentLength = res.body?.contentLength() ?: -1L
                if (contentLength > 4096L) return@use null
                val text = res.body?.string()?.take(2048).orEmpty()
                extractExpectedSha256(text)
            }
        }.getOrNull()
    }

    companion object {
        const val DEFAULT_LATEST_RELEASE_URL =
            "https://api.github.com/repos/ridhozahrann/nextdns-configurator/releases/latest"
        const val DEFAULT_RELEASES_PAGE_URL =
            "https://github.com/ridhozahrann/nextdns-configurator/releases"

        private val SHA256_REGEX = Regex("\\b([0-9a-fA-F]{64})\\b")

        fun normalizeSemVerTag(raw: String): String =
            raw.trim().removePrefix("v").removePrefix("V").substringBefore('-').trim()

        fun compareSemVer(a: String, b: String): Int {
            val partsA = normalizeSemVerTag(a).split('.').map { it.toIntOrNull() ?: 0 }
            val partsB = normalizeSemVerTag(b).split('.').map { it.toIntOrNull() ?: 0 }
            val len = maxOf(partsA.size, partsB.size)
            for (i in 0 until len) {
                val va = partsA.getOrElse(i) { 0 }
                val vb = partsB.getOrElse(i) { 0 }
                if (va != vb) return va.compareTo(vb)
            }
            return 0
        }

        fun isNewerVersion(latestTag: String, currentVersion: String): Boolean =
            compareSemVer(latestTag, currentVersion) > 0

        fun extractExpectedSha256(checksumContent: String): String? =
            SHA256_REGEX.find(checksumContent)?.groupValues?.getOrNull(1)?.lowercase(Locale.ROOT)

        fun verifySha256Hex(expectedChecksumContent: String, actualSha256Hex: String): Boolean {
            val expected = extractExpectedSha256(expectedChecksumContent) ?: return false
            val actual = actualSha256Hex.trim().lowercase(Locale.ROOT)
            if (!SHA256_REGEX.matches(actual)) return false
            return expected == actual
        }

        fun defaultUpdateHttpClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .build()
    }
}
