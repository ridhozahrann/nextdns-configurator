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
    fun `patchLogMetadata sends JSON null when location is cleared`() = runTest {
        server.enqueue(MockResponse().setResponseCode(204))

        client.patchLogMetadata("key", "abc123", location = "")

        val req = server.takeRequest()
        assertEquals("PATCH", req.method)
        assertEquals("/profiles/abc123/settings/logs", req.path)
        assertEquals("""{"location":null}""", req.body.readUtf8())
    }
}
