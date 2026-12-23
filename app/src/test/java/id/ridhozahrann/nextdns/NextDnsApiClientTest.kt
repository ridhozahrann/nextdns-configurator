package id.ridhozahrann.nextdns

import id.ridhozahrann.nextdns.core.errors.NextDnsException
import id.ridhozahrann.nextdns.data.api.NextDnsApiClient
import id.ridhozahrann.nextdns.data.model.AnalyticsRange
import id.ridhozahrann.nextdns.data.model.DomainListType
import id.ridhozahrann.nextdns.data.model.ProfileRole
import id.ridhozahrann.nextdns.data.model.RecreationConfig
import id.ridhozahrann.nextdns.data.model.RecreationWindow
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

class NextDnsApiClientTest {

    private lateinit var server: MockWebServer
    private lateinit var client: NextDnsApiClient

    @Test
    fun `patchSecurity skips retired fields while preserving supported settings and CSAM alias`() = runTest {
        client.patchSecurity("fixture-key", "abc123", mapOf("googleSafeBrowsing" to true))
        assertEquals(0, server.requestCount)

        server.enqueue(MockResponse().setResponseCode(204))
        client.patchSecurity("fixture-key", "abc123", mapOf(
            "googleSafeBrowsing" to true, "dga" to true, "csam" to true, "nrd" to false,
        ))
        val request = server.takeRequest()
        assertEquals("PATCH", request.method)
        val body = request.body.readUtf8()
        assertTrue(body.contains("\"csam\":true"))
        assertTrue(body.contains("\"nrd\":false"))
        assertFalse(body.contains("googleSafeBrowsing"))
        assertFalse(body.contains("\"dga\""))
    }

    @Test
    fun `missing data arrays are failures while empty arrays are valid`() = runTest {
        val calls: List<suspend () -> Boolean> = listOf(
            { client.getProfiles("key").isEmpty() },
            { client.getDomainList("key", "abc123", DomainListType.ALLOWLIST).isEmpty() },
            { client.getRewrites("key", "abc123").isEmpty() },
            { client.getLogs("key", "abc123").entries.isEmpty() },
            { client.getAnalyticsStatusSummary("key", "abc123").totalQueries == 0L },
        )
        for (call in calls) {
            server.enqueue(MockResponse().setResponseCode(200).setBody("""{"data":null}"""))
            assertTrue(runCatching { call() }.exceptionOrNull() is NextDnsException)
            server.enqueue(MockResponse().setResponseCode(200).setBody("""{"data":[]}"""))
            assertTrue(call())
        }
        assertEquals(10, server.requestCount)
    }

    @Test
    fun `incomplete aggregate profile response triggers fallback`() = runTest {
        server.enqueue(
            MockResponse().setResponseCode(200)
                .setBody("""{"data":{"security":{},"privacy":{},"parentalControl":{},"settings":{},"denylist":[]}}"""),
        )
        assertNull(client.getProfileFull("key", "abc123"))
        assertEquals(1, server.requestCount)
    }

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        client = NextDnsApiClient(baseUrl = server.url("/").toString())
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    @Test
    fun `sends X-Api-Key header and parses profiles`() = runTest {
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody("""{"data":[{"id":"abc123","name":"Rumah"}]}"""),
        )

        val profiles = client.getProfiles("secret_api_key_value")
        val recorded = server.takeRequest()

        assertEquals("secret_api_key_value", recorded.getHeader("X-Api-Key"))
        assertEquals("/profiles", recorded.path)
        assertEquals(1, profiles.size)
        assertEquals("abc123", profiles[0].id)
        assertEquals("Rumah", profiles[0].name)
    }

    @Test
    fun `authenticated requests reject redirects without forwarding API key`() = runTest {
        val redirectTarget = MockWebServer()
        redirectTarget.start()
        try {
            redirectTarget.enqueue(MockResponse().setBody("""{"data":[]}"""))
            server.enqueue(
                MockResponse().setResponseCode(302)
                    .addHeader("Location", redirectTarget.url("/capture")),
            )

            val error = runCatching { client.getProfiles("fixture_api_key") }.exceptionOrNull()
            assertTrue(error is NextDnsException)
            assertEquals(302, (error as NextDnsException).statusCode)
            assertEquals("fixture_api_key", server.takeRequest().getHeader("X-Api-Key"))
            assertEquals(0, redirectTarget.requestCount)
        } finally {
            redirectTarget.shutdown()
        }
    }

    @Test
    fun `handles 204 No Content without JSON parse crash`() = runTest {
        server.enqueue(MockResponse().setResponseCode(204))

        client.patchSecurity("key", "abc123", mapOf("cryptojacking" to true))

        val recorded = server.takeRequest()
        assertEquals("PATCH", recorded.method)
        assertEquals("/profiles/abc123/security", recorded.path)
        assertTrue(recorded.body.readUtf8().contains("cryptojacking"))
    }

    @Test
    fun `status summary performs one analytics request without loading top domains`() = runTest {
        server.enqueue(MockResponse().setResponseCode(200).setBody(
            """{"data":[{"status":"blocked","queries":20},{"status":"default","queries":80}]}""",
        ))
        val summary = client.getAnalyticsStatusSummary("key", "abc123", from = "-30d", device = "phone")
        val request = server.takeRequest()
        assertEquals("/profiles/abc123/analytics/status", request.requestUrl?.encodedPath)
        assertEquals("-30d", request.requestUrl?.queryParameter("from"))
        assertEquals("phone", request.requestUrl?.queryParameter("device"))
        assertEquals(100L, summary.totalQueries)
        assertEquals(20L, summary.blockedQueries)
        assertTrue(summary.topBlockedDomains.isEmpty())
        assertEquals(1, server.requestCount)
    }

    @Test
    fun `parses NextDNS errors array and never leaks API key`() = runTest {
        server.enqueue(
            MockResponse()
                .setResponseCode(400)
                .setBody("""{"errors":[{"code":"listLimitExceeded","detail":"Too many items"}]}"""),
        )

        var caught: NextDnsException? = null
        try {
            client.addDomain("super_secret_token_999", "abc123", DomainListType.DENYLIST, "bad.com")
        } catch (e: NextDnsException) {
            caught = e
        }

        assertEquals(400, caught?.statusCode)
        assertEquals("listLimitExceeded", caught?.errorCode)
        assertTrue(caught?.userMessage?.contains("5.000") == true)
        assertFalse(caught.toString().contains("super_secret_token_999"))
    }

    @Test
    fun `retries on HTTP 429 and succeeds on follow-up response`() = runTest {
        server.enqueue(
            MockResponse()
                .setResponseCode(429)
                .setHeader("Retry-After", "0"),
        )
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody("""{"data":[{"id":"abc123","name":"Rumah"}]}"""),
        )

        val profiles = client.getProfiles("key")
        assertEquals(2, server.requestCount)
        assertEquals("abc123", profiles.first().id)
    }

    @Test
    fun `patchSettingsKey routes nested logs keys to logs endpoint`() = runTest {
        server.enqueue(MockResponse().setResponseCode(204))

        client.patchSettingsKey("key", "abc123", "logs.futureFlag", true)

        val recorded = server.takeRequest()
        assertEquals("PATCH", recorded.method)
        assertEquals("/profiles/abc123/settings/logs", recorded.path)
        assertEquals("""{"futureFlag":true}""", recorded.body.readUtf8())
    }

    @Test
    fun `setParentalService falls back to PATCH preserving active and recreation`() = runTest {
        server.enqueue(
            MockResponse()
                .setResponseCode(400)
                .setBody("""{"errors":[{"code":"duplicate"}]}"""),
        )
        server.enqueue(MockResponse().setResponseCode(204))

        client.setParentalService("key", "abc123", "tiktok", active = true, recreation = true)

        val postReq = server.takeRequest()
        assertEquals("POST", postReq.method)
        assertEquals("/profiles/abc123/parentalControl/services", postReq.path)
        assertEquals("""{"id":"tiktok","active":true,"recreation":true}""", postReq.body.readUtf8())

        val patchReq = server.takeRequest()
        assertEquals("PATCH", patchReq.method)
        assertEquals("/profiles/abc123/parentalControl/services/tiktok", patchReq.path)
        assertEquals("""{"active":true,"recreation":true}""", patchReq.body.readUtf8())
    }

    @Test
    fun `setTldBlocked normalizes leading dot, ignores duplicate 400, and deletes cleanly`() = runTest {
        server.enqueue(MockResponse().setResponseCode(204))
        server.enqueue(
            MockResponse()
                .setResponseCode(400)
                .setBody("""{"errors":[{"code":"duplicate"}]}"""),
        )
        server.enqueue(MockResponse().setResponseCode(204))

        client.setTldBlocked("key", "abc123", ".AUTOS", true)
        client.setTldBlocked("key", "abc123", "autos", true)
        client.setTldBlocked("key", "abc123", ".autos", false)

        val addReq = server.takeRequest()
        assertEquals("POST", addReq.method)
        assertEquals("/profiles/abc123/security/tlds", addReq.path)
        assertEquals("""{"id":"autos"}""", addReq.body.readUtf8())

        val dupReq = server.takeRequest()
        assertEquals("POST", dupReq.method)

        val delReq = server.takeRequest()
        assertEquals("DELETE", delReq.method)
        assertEquals("/profiles/abc123/security/tlds/autos", delReq.path)
    }

    @Test
    fun `detects HTTP 200 OK errors payload and reactivates duplicate domain`() = runTest {
        // HTTP 200 with {"errors":[{"code":"invalid"}]} must throw NextDnsException
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody("""{"errors":[{"code":"invalid","detail":"bad domain"}]}"""),
        )
        var caught: NextDnsException? = null
        try {
            client.addDomain("key", "abc123", DomainListType.DENYLIST, "bad")
        } catch (e: NextDnsException) {
            caught = e
        }
        assertEquals("invalid", caught?.errorCode)

        // HTTP 200 with {"errors":[{"code":"duplicate"}]} on addDomain falls back to PATCH active=true
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody("""{"errors":[{"code":"duplicate"}]}"""),
        )
        server.enqueue(MockResponse().setResponseCode(204))

        client.addDomain("key", "abc123", DomainListType.ALLOWLIST, "example.com")
        server.takeRequest() // first invalid request
        val postReq = server.takeRequest()
        assertEquals("POST", postReq.method)
        val patchReq = server.takeRequest()
        assertEquals("PATCH", patchReq.method)
        assertEquals("/profiles/abc123/allowlist/example.com", patchReq.path)
        assertEquals("""{"active":true}""", patchReq.body.readUtf8())
    }

    @Test
    fun `treats 404 on DELETE as idempotent success and supports profile CRUD`() = runTest {
        server.enqueue(MockResponse().setResponseCode(404))
        client.setBlocklistEnabled("key", "abc123", "oisd", false)
        assertEquals("DELETE", server.takeRequest().method)

        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody("""{"data":{"id":"new999"}}"""),
        )
        val created = client.createProfile("key", "Work Phone")
        assertEquals("new999", created.id)
        assertEquals("Work Phone", created.name)
        val createReq = server.takeRequest()
        assertEquals("POST", createReq.method)
        assertEquals("/profiles", createReq.path)

        server.enqueue(MockResponse().setResponseCode(204))
        client.renameProfile("key", "new999", "Main Phone")
        val renameReq = server.takeRequest()
        assertEquals("PATCH", renameReq.method)
        assertEquals("/profiles/new999", renameReq.path)

        server.enqueue(MockResponse().setResponseCode(204))
        client.deleteProfile("key", "new999")
        val deleteReq = server.takeRequest()
        assertEquals("DELETE", deleteReq.method)
        assertEquals("/profiles/new999", deleteReq.path)
    }

    @Test
    fun `passes device and reason query params for logs and top blocked domains`() = runTest {
        server.enqueue(MockResponse().setResponseCode(200).setBody("""{"data":[]}"""))
        client.getLogs("key", "abc123", status = "blocked", device = "dev42")
        val logsReq = server.takeRequest()
        assertTrue(logsReq.path!!.contains("status=blocked"))
        assertTrue(logsReq.path!!.contains("device=dev42"))

        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody("""{"data":[{"domain":"tracker.example.com","queries":12345}]}"""),
        )
        val domains = client.getTopDomainsByReason("key", "abc123", reasonId = "hagezi-multi-pro", from = "-7d", device = "dev42")
        val domainsReq = server.takeRequest()
        assertTrue(domainsReq.path!!.contains("reason=hagezi-multi-pro"))
        assertTrue(domainsReq.path!!.contains("device=dev42"))
        assertEquals(1, domains.size)
        assertEquals(12345L, domains.first().queries)
    }

    @Test
    fun `testDnsConnection queries test endpoint without X-Api-Key and parses ok and unconfigured`() = runTest {
        val testClient = NextDnsApiClient(
            baseUrl = server.url("/").toString(),
            testEndpointUrl = server.url("/test-nextdns").toString(),
        )
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody("""{"status":"ok","protocol":"DOT","profile":"abc123","server":"vultr-sin-1","deviceName":"HP Ridho","anycast":true}"""),
        )
        val okResult = testClient.testDnsConnection()
        val okReq = server.takeRequest()
        assertEquals("/test-nextdns", okReq.path)
        assertEquals(null, okReq.getHeader("X-Api-Key"))
        assertTrue(okResult.isUsingNextDns)
        assertTrue(okResult.matchesProfile("abc123"))
        assertEquals("DOT", okResult.protocol)
        assertEquals("HP Ridho", okResult.deviceName)

        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody("""{"status":"unconfigured"}"""),
        )
        val offResult = testClient.testDnsConnection()
        assertFalse(offResult.isUsingNextDns)
        assertFalse(offResult.matchesProfile("abc123"))
    }

    @Test
    fun `patchLogMetadata validates location, skips blank or gb, and supports 6-month retention`() = runTest {
        server.enqueue(MockResponse().setResponseCode(204))

        client.patchLogMetadata("key", "abc123", retention = 15552000, location = "ch")
        client.patchLogMetadata("key", "abc123", location = "")
        client.patchLogMetadata("key", "abc123", location = "gb")

        assertEquals(1, server.requestCount)
        val req = server.takeRequest()
        assertEquals("PATCH", req.method)
        assertEquals("/profiles/abc123/settings/logs", req.path)
        assertEquals("""{"retention":15552000,"location":"ch"}""", req.body.readUtf8())
    }

    @Test
    fun `getProfileFull loads all profile sections in a single request and clearLogs sends DELETE`() = runTest {
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody(
                    """{
                        "data": {
                            "id": "abc123",
                            "name": null,
                            "role": "editor",
                            "security": { "threatIntelligenceFeeds": true },
                            "privacy": { "rotatingAdDomains": true, "blocklists": [{"id":"oisd","active":true}] },
                            "parentalControl": { "safeSearch": true, "services": [{"id":"tiktok","active":true,"recreation":true}] },
                            "denylist": [{ "id": "zip", "active": true }],
                            "allowlist": [{ "id": "nextdns.io", "active": true }],
                            "settings": { "csam": true, "bav": true, "logs": { "retention": 15552000, "location": "eu" } }
                        }
                    }""",
                ),
        )
        server.enqueue(MockResponse().setResponseCode(204))

        val full = client.getProfileFull("key", "abc123", locale = "en")!!
        val getReq = server.takeRequest()
        assertEquals("/profiles/abc123?locale=en", getReq.path)
        assertTrue(full.security.valueFor("threatIntelligenceFeeds"))
        assertTrue(full.privacy.valueFor("rotatingAdDomains"))
        assertEquals(setOf("oisd"), full.privacy.activeBlocklistIds)
        assertTrue(full.parentalControl.serviceRecreation["tiktok"] == true)
        assertTrue(full.settings.valueFor("csam"))
        assertTrue(full.settings.valueFor("bav"))
        assertEquals(15552000, full.settings.logRetention)
        assertEquals("eu", full.settings.logLocation)
        assertEquals("zip", full.denylist.first().id)

        client.clearLogs("key", "abc123")
        val delReq = server.takeRequest()
        assertEquals("DELETE", delReq.method)
        assertEquals("/profiles/abc123/logs", delReq.path)
    }

    @Test
    fun `patchRecreation normalizes times to HH_MM_SS half hours and clears empty times`() = runTest {
        server.enqueue(MockResponse().setResponseCode(204))
        server.enqueue(MockResponse().setResponseCode(204))

        client.patchRecreation(
            "key",
            "abc123",
            RecreationConfig(
                timezone = "Asia/Jakarta",
                times = mapOf("monday" to RecreationWindow("16:00", "24:00")),
            ),
        )
        client.patchRecreation("key", "abc123", RecreationConfig(timezone = "Asia/Jakarta", times = emptyMap()))

        val setReq = server.takeRequest()
        assertEquals("PATCH", setReq.method)
        assertEquals(
            """{"recreation":{"timezone":"Asia/Jakarta","times":{"monday":{"start":"16:00:00","end":"00:00:00"}}}}""",
            setReq.body.readUtf8(),
        )

        val clearReq = server.takeRequest()
        assertEquals("""{"recreation":{"times":{}}}""", clearReq.body.readUtf8())
    }

    @Test
    fun `403 insufficientRole is not unauthorized while authRequired is unauthorized, and 413 maps contentTooLarge`() = runTest {
        val roleEx = NextDnsException.fromResponse(403, """{"errors":[{"code":"insufficientRole"}]}""")
        assertFalse(roleEx.isUnauthorized)
        assertTrue(roleEx.localizedMessage(true).contains("role", ignoreCase = true))

        val authEx = NextDnsException.fromResponse(403, """{"errors":[{"code":"authRequired"}]}""")
        assertTrue(authEx.isUnauthorized)

        val largeEx = NextDnsException.fromResponse(413, """{"errors":[{"code":"contentTooLarge"}]}""")
        assertEquals(413, largeEx.statusCode)
        assertTrue(largeEx.localizedMessage(true).contains("1 MiB"))

        // Verify detailed analytics passes locale and clock alignment for series
        repeat(8) {
            server.enqueue(MockResponse().setResponseCode(200).setBody("""{"data":[]}"""))
        }
        client.getDetailedAnalytics("key", "abc123", AnalyticsRange.LAST_24H, locale = "id")
        val paths = List(8) { server.takeRequest().path!! }
        assertTrue(paths.any { it.contains("status;series") && it.contains("alignment=clock") && it.contains("partials=end") && it.contains("locale=id") })
    }

    @Test
    fun `getDetailedAnalytics throws immediately on 401 and throws when all endpoints fail`() = runTest {
        repeat(8) {
            server.enqueue(
                MockResponse()
                    .setResponseCode(401)
                    .setBody("""{"errors":[{"code":"authRequired"}]}"""),
            )
        }
        var unauthorizedCaught: NextDnsException? = null
        try {
            client.getDetailedAnalytics("key", "abc123", AnalyticsRange.LAST_24H)
        } catch (e: NextDnsException) {
            unauthorizedCaught = e
        }
        assertEquals(401, unauthorizedCaught?.statusCode)
        assertTrue(unauthorizedCaught?.isUnauthorized == true)

        repeat(8) {
            server.enqueue(
                MockResponse()
                    .setResponseCode(400)
                    .setBody("""{"errors":[{"code":"invalid"}]}"""),
            )
        }
        var allFailedCaught: NextDnsException? = null
        try {
            client.getDetailedAnalytics("key", "abc123", AnalyticsRange.LAST_24H)
        } catch (e: NextDnsException) {
            allFailedCaught = e
        }
        assertEquals(400, allFailedCaught?.statusCode)
    }

    @Test
    fun `createProfile does not retry on HTTP 500`() = runTest {
        server.enqueue(
            MockResponse()
                .setResponseCode(500)
                .setBody("""{"errors":[{"code":"serverError"}]}"""),
        )

        var caught: NextDnsException? = null
        try {
            client.createProfile("key", "No Retry")
        } catch (e: NextDnsException) {
            caught = e
        }

        assertEquals(500, caught?.statusCode)
        assertEquals(1, server.requestCount)
    }

    @Test
    fun `getRewrites, addRewrite, deleteRewrite, and getProfileFull rewrites parsing work`() = runTest {
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """{"data":[{"id":"rw1","name":"nas.local","content":"192.168.1.50"}]}""",
            ),
        )
        val list = client.getRewrites("key", "abc123")
        assertEquals(1, list.size)
        assertEquals("rw1", list[0].id)
        assertEquals("nas.local", list[0].name)
        assertEquals("192.168.1.50", list[0].content)
        assertEquals("/profiles/abc123/rewrites", server.takeRequest().path)

        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """{"data":{"id":"rw2","name":"router.home","content":"192.168.1.1"}}""",
            ),
        )
        val created = client.addRewrite("key", "abc123", "router.home", "192.168.1.1")
        assertEquals("rw2", created.id)
        assertEquals("router.home", created.name)
        val postReq = server.takeRequest()
        assertEquals("POST", postReq.method)
        assertEquals("""{"name":"router.home","content":"192.168.1.1"}""", postReq.body.readUtf8())

        server.enqueue(MockResponse().setResponseCode(404).setBody("""{"errors":[{"code":"notFound"}]}"""))
        client.deleteRewrite("key", "abc123", "rw2")
        val delReq = server.takeRequest()
        assertEquals("DELETE", delReq.method)
        assertEquals("/profiles/abc123/rewrites/rw2", delReq.path)

        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """{"data":{"security":{},"privacy":{},"parentalControl":{},"settings":{},"denylist":[],"allowlist":[],"rewrites":[{"id":"rw9","name":"plex.lan","content":"10.0.0.5"}]}}""",
            ),
        )
        val full = client.getProfileFull("key", "abc123")!!
        assertEquals(1, full.rewrites.size)
        assertEquals("plex.lan", full.rewrites[0].name)
    }
}
