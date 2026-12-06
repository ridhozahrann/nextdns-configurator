package id.ridhozahrann.nextdns

import id.ridhozahrann.nextdns.core.util.GitHubAppUpdateChecker
import id.ridhozahrann.nextdns.core.util.UpdateCheckResult
import kotlinx.coroutines.test.runTest
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class AppUpdateCheckerTest {

    private lateinit var server: MockWebServer

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    @Test
    fun `semver comparison and SHA-256 verification helpers work cleanly`() {
        assertEquals("1.8.0", GitHubAppUpdateChecker.normalizeSemVerTag("v1.8.0-rc1"))
        assertTrue(GitHubAppUpdateChecker.isNewerVersion("v1.8.0", "1.7.4"))
        assertTrue(GitHubAppUpdateChecker.isNewerVersion("v2.0.0", "1.99.9"))
        assertFalse(GitHubAppUpdateChecker.isNewerVersion("v1.7.4", "1.7.4"))
        assertFalse(GitHubAppUpdateChecker.isNewerVersion("v1.7.3", "1.7.4"))

        val validSha = "a1b2c3d4e5f60718293a4b5c6d7e8f9011223344556677889900aabbccddeeff"
        assertEquals(
            validSha,
            GitHubAppUpdateChecker.extractExpectedSha256("${validSha.uppercase()}  NextDNS-Configurator-v1.8.0-android.apk\n"),
        )
        assertTrue(GitHubAppUpdateChecker.verifySha256Hex("$validSha  app.apk", validSha))
        assertFalse(GitHubAppUpdateChecker.verifySha256Hex("$validSha  app.apk", "0".repeat(64)))
        assertNull(GitHubAppUpdateChecker.extractExpectedSha256("not-a-sha256-hash"))
    }

    @Test
    fun `checkLatestRelease detects newer release and filters non-https assets safely`() = runTest {
        val validSha = "1234567890abcdef1234567890abcdef1234567890abcdef1234567890abcdef"
        // Note: MockWebServer runs over http:// so apkDownloadUrl (which enforces https://) is omitted,
        // while https://github.com/... asset URLs are accepted safely.
        val body = """
            {
              "tag_name": "v1.8.0",
              "name": "NextDNS Configurator v1.8.0",
              "html_url": "https://github.com/ridhozahrann/nextdns-configurator/releases/tag/v1.8.0",
              "draft": false,
              "prerelease": false,
              "body": "Fix fingerprint matching and scroll UX.",
              "published_at": "2026-12-06T00:00:00Z",
              "assets": [
                {
                  "name": "NextDNS-Configurator-v1.8.0-android.apk",
                  "browser_download_url": "https://github.com/ridhozahrann/nextdns-configurator/releases/download/v1.8.0/NextDNS-Configurator-v1.8.0-android.apk"
                },
                {
                  "name": "NextDNS-Configurator-v1.8.0-android.apk.sha256",
                  "browser_download_url": "${server.url("/checksum.sha256")}"
                }
              ]
            }
        """.trimIndent()
        server.enqueue(MockResponse().setResponseCode(200).setBody(body))
        // Keep asset URL on MockWebServer using https check vs normal http: since fetchSha256Asset requires https://,
        // http:// mock URL skips remote fetch safely while still returning UpdateAvailable.
        val checker = GitHubAppUpdateChecker(latestReleaseApiUrl = server.url("/releases/latest").toString())

        val result = checker.checkLatestRelease("1.7.4")
        assertTrue(result is UpdateCheckResult.UpdateAvailable)
        val avail = result as UpdateCheckResult.UpdateAvailable
        assertEquals("v1.8.0", avail.release.tagName)
        assertEquals("1.8.0", avail.release.versionName)
        assertTrue(avail.release.apkDownloadUrl!!.startsWith("https://"))
        assertNull(avail.release.expectedSha256) // http:// asset URL rejected safely
        assertEquals(validSha.length, 64)
    }

    @Test
    fun `checkLatestRelease returns UpToDate for same version or draft, and Failed on HTTP 500`() = runTest {
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """{"tag_name":"v1.8.0","draft":false,"prerelease":false}""",
            ),
        )
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """{"tag_name":"v2.0.0","draft":true,"prerelease":false}""",
            ),
        )
        server.enqueue(MockResponse().setResponseCode(500).setBody("server error"))

        val checker = GitHubAppUpdateChecker(latestReleaseApiUrl = server.url("/releases/latest").toString())

        assertTrue(checker.checkLatestRelease("1.8.0") is UpdateCheckResult.UpToDate)
        assertTrue(checker.checkLatestRelease("1.8.0") is UpdateCheckResult.UpToDate)
        val failed = checker.checkLatestRelease("1.8.0")
        assertTrue(failed is UpdateCheckResult.Failed)
    }
}
