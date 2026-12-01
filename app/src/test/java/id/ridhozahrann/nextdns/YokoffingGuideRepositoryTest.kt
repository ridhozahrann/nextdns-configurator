package id.ridhozahrann.nextdns

import id.ridhozahrann.nextdns.core.storage.InMemoryPreferencesStore
import id.ridhozahrann.nextdns.data.guide.GitHubYokoffingGuideRepository
import id.ridhozahrann.nextdns.data.guide.GuideSource
import id.ridhozahrann.nextdns.data.guide.GuideSyncResult
import id.ridhozahrann.nextdns.data.guide.InMemoryGuideMarkdownStore
import kotlinx.coroutines.test.runTest
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class YokoffingGuideRepositoryTest {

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

    private fun sampleValidReadme(gsbEnabled: Boolean): String {
        val gsbIcon = if (gsbEnabled) "enabled.svg" else "disabled.svg"
        return """
            # Security
            ## Threat Intelligence Feeds
            ![Enabled](https://raw.githubusercontent.com/yokoffing/NextDNS-Config/main/icons/enabled.svg)
            ## Google Safe Browsing
            ![State](https://raw.githubusercontent.com/yokoffing/NextDNS-Config/main/icons/$gsbIcon)
            ## Dynamic DNS Hostnames
            ![Enabled](https://raw.githubusercontent.com/yokoffing/NextDNS-Config/main/icons/enabled.svg)
            ## Parked Domains
            ![Enabled](https://raw.githubusercontent.com/yokoffing/NextDNS-Config/main/icons/enabled.svg)
            ## Block Child Sexual Abuse Material
            ![Enabled](https://raw.githubusercontent.com/yokoffing/NextDNS-Config/main/icons/enabled.svg)
            # Settings
            ## Logs
            **Storage location** → Switzerland
        """.trimIndent()
    }

    @Test
    fun `syncs live README, caches ETag, respects 304 Not Modified, and guards against malformed responses`() = runTest {
        val prefs = InMemoryPreferencesStore()
        val store = InMemoryGuideMarkdownStore(bundled = sampleValidReadme(gsbEnabled = false))
        var clock = 1_000_000L
        val repo = GitHubYokoffingGuideRepository(
            markdownStore = store,
            prefsStore = prefs,
            rawReadmeUrl = server.url("/README.md").toString(),
            nowProvider = { clock },
        )

        // Initial load comes from bundled snapshot
        val initial = repo.loadInitialGuide()
        assertEquals(GuideSource.BUNDLED, initial.source)
        assertTrue(repo.isCacheStale())
        assertEquals(false, initial.toggles.first { it.apiKey == "googleSafeBrowsing" }.recommended)

        // 1. Live sync returns HTTP 200 with updated recommendation and ETag
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setHeader("ETag", "\"etag-v2\"")
                .setBody(sampleValidReadme(gsbEnabled = true)),
        )
        val firstSync = repo.syncFromGitHub(force = true)
        assertTrue(firstSync is GuideSyncResult.Updated)
        val updatedGuide = (firstSync as GuideSyncResult.Updated).guide
        assertEquals(GuideSource.LIVE_GITHUB, updatedGuide.source)
        assertEquals(true, updatedGuide.toggles.first { it.apiKey == "googleSafeBrowsing" }.recommended)
        assertEquals("\"etag-v2\"", prefs.yokoffingGuideEtag)
        assertFalse(repo.isCacheStale())

        // 2. Subsequent sync sends If-None-Match and handles 304 Not Modified cleanly
        clock += 5_000L
        server.enqueue(MockResponse().setResponseCode(304))
        val secondSync = repo.syncFromGitHub(force = true)
        assertTrue(secondSync is GuideSyncResult.UpToDate)
        val req1 = server.takeRequest()
        val req2 = server.takeRequest()
        assertEquals(null, req1.getHeader("If-None-Match"))
        assertEquals("\"etag-v2\"", req2.getHeader("If-None-Match"))
        assertEquals(clock, prefs.yokoffingGuideSyncedAtMillis)

        // 3. Malformed HTML response must NOT overwrite healthy cached guide
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody("<html><body>Temporary GitHub Error</body></html>"),
        )
        val badSync = repo.syncFromGitHub(force = true)
        assertTrue(badSync is GuideSyncResult.Failed)
        val afterBad = repo.loadInitialGuide()
        assertEquals(GuideSource.CACHED_GITHUB, afterBad.source)
        assertEquals(true, afterBad.toggles.first { it.apiKey == "googleSafeBrowsing" }.recommended)
    }
}
