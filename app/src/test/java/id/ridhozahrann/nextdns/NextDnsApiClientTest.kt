package id.ridhozahrann.nextdns

import id.ridhozahrann.nextdns.core.errors.NextDnsException
import id.ridhozahrann.nextdns.data.api.NextDnsApiClient
import id.ridhozahrann.nextdns.data.model.DomainListType
import kotlinx.coroutines.test.runTest
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class NextDnsApiClientTest {

    private lateinit var server: MockWebServer
    private lateinit var client: NextDnsApiClient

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
    fun `handles 204 No Content without JSON parse crash`() = runTest {
        server.enqueue(MockResponse().setResponseCode(204))

        client.patchSecurity("key", "abc123", mapOf("cryptojacking" to true))

        val recorded = server.takeRequest()
        assertEquals("PATCH", recorded.method)
        assertEquals("/profiles/abc123/security", recorded.path)
        assertTrue(recorded.body.readUtf8().contains("cryptojacking"))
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
    fun `setParentalService falls back to PATCH when POST returns 400`() = runTest {
        server.enqueue(
            MockResponse()
                .setResponseCode(400)
                .setBody("""{"errors":[{"code":"duplicate"}]}"""),
        )
        server.enqueue(MockResponse().setResponseCode(204))

        client.setParentalService("key", "abc123", "tiktok", true)

        val postReq = server.takeRequest()
        assertEquals("POST", postReq.method)
        assertEquals("/profiles/abc123/parentalControl/services", postReq.path)

        val patchReq = server.takeRequest()
        assertEquals("PATCH", patchReq.method)
        assertEquals("/profiles/abc123/parentalControl/services/tiktok", patchReq.path)
        assertEquals("""{"active":true}""", patchReq.body.readUtf8())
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
    fun `detects NextDNS user errors returned with HTTP 200 OK`() = runTest {
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody("""{"errors":[{"code":"invalid","detail":"Invalid domain name"}]}"""),
        )

        var caught: NextDnsException? = null
        try {
            client.addDomain("key", "abc123", DomainListType.DENYLIST, "bad_domain")
        } catch (e: NextDnsException) {
            caught = e
        }

        assertEquals(200, caught?.statusCode)
        assertEquals("invalid", caught?.errorCode)
        assertTrue(caught?.userMessage?.contains("Invalid domain name") == true)
    }

    @Test
    fun `addDomain falls back to PATCH active=true when NextDNS returns duplicate`() = runTest {
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody("""{"errors":[{"code":"duplicate"}]}"""),
        )
        server.enqueue(MockResponse().setResponseCode(204))

        client.addDomain("key", "abc123", DomainListType.ALLOWLIST, "nextdns.io")

        val postReq = server.takeRequest()
        assertEquals("POST", postReq.method)
        assertEquals("/profiles/abc123/allowlist", postReq.path)

        val patchReq = server.takeRequest()
        assertEquals("PATCH", patchReq.method)
        assertEquals("/profiles/abc123/allowlist/nextdns.io", patchReq.path)
        assertEquals("""{"active":true}""", patchReq.body.readUtf8())
    }

    @Test
    fun `profile CRUD sends POST, PATCH, and DELETE to official NextDNS profile endpoints`() = runTest {
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody("""{"data":{"id":"xyz789"}}"""),
        )
        server.enqueue(MockResponse().setResponseCode(204))
        server.enqueue(MockResponse().setResponseCode(204))

        val created = client.createProfile("key", "HP Ridho")
        assertEquals("xyz789", created.id)
        assertEquals("HP Ridho", created.name)

        client.renameProfile("key", "xyz789", "Pixel 8")
        client.deleteProfile("key", "xyz789")

        val postReq = server.takeRequest()
        assertEquals("POST", postReq.method)
        assertEquals("/profiles", postReq.path)
        assertEquals("""{"name":"HP Ridho"}""", postReq.body.readUtf8())

        val patchReq = server.takeRequest()
        assertEquals("PATCH", patchReq.method)
        assertEquals("/profiles/xyz789", patchReq.path)
        assertEquals("""{"name":"Pixel 8"}""", patchReq.body.readUtf8())

        val delReq = server.takeRequest()
        assertEquals("DELETE", delReq.method)
        assertEquals("/profiles/xyz789", delReq.path)
    }

    @Test
    fun `getTopDomainsByReason passes status, reason, from, and device query params`() = runTest {
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody("""{"data":[{"domain":"tracker.example.com","queries":1234}]}"""),
        )

        val domains = client.getTopDomainsByReason(
            apiKey = "key",
            profileId = "abc123",
            reasonId = "blocklist:hagezi-multi-pro",
            from = "-7d",
            device = "dev42",
        )

        val req = server.takeRequest()
        assertEquals("GET", req.method)
        assertTrue(req.path!!.contains("/profiles/abc123/analytics/domains"))
        assertTrue(req.path!!.contains("status=blocked"))
        assertTrue(req.path!!.contains("reason=blocklist%3Ahagezi-multi-pro"))
        assertTrue(req.path!!.contains("from=-7d"))
        assertTrue(req.path!!.contains("device=dev42"))
        assertEquals(1, domains.size)
        assertEquals("tracker.example.com", domains.first().domain)
        assertEquals(1234L, domains.first().queries)
    }
}
