package id.ridhozahrann.nextdns

import id.ridhozahrann.nextdns.core.util.buildDohUrl
import id.ridhozahrann.nextdns.core.util.buildPrivateDnsHostname
import id.ridhozahrann.nextdns.core.util.formatCompactCount
import id.ridhozahrann.nextdns.core.util.sanitizePrivateDnsDeviceName
import id.ridhozahrann.nextdns.data.model.AnalyticsStatusSummary
import id.ridhozahrann.nextdns.data.model.DetailedAnalytics
import id.ridhozahrann.nextdns.data.model.DnsLogEntry
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FeaturesAndAnalyticsTest {

    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun `private DNS device hostname and DoH URL follow NextDNS encoding rules`() {
        assertEquals("abc123.dns.nextdns.io", buildPrivateDnsHostname("abc123", ""))
        assertEquals("Pixel--9-abc123.dns.nextdns.io", buildPrivateDnsHostname("abc123", "Pixel 9"))
        assertEquals("John--Router-ee6135.dns.nextdns.io", buildPrivateDnsHostname("ee6135", "  John   Router!! "))
        assertEquals("https://dns.nextdns.io/abc123", buildDohUrl("abc123", ""))
        assertEquals("https://dns.nextdns.io/abc123/Pixel%209", buildDohUrl("abc123", "Pixel 9"))

        // DNS label length cap <= 63 chars
        val veryLong = "A".repeat(100)
        val hostname = buildPrivateDnsHostname("abc123", veryLong)
        val firstLabel = hostname.substringBefore(".")
        assertTrue("First label must be <= 63 chars, got ${firstLabel.length}", firstLabel.length <= 63)
        assertTrue(sanitizePrivateDnsDeviceName("___").isEmpty())
    }

    @Test
    fun `parses detailed analytics series, reasons, encryption, dnssec, and 64-bit counters safely`() {
        val statusArr = json.parseToJsonElement(
            """[{"status":"default","queries":2500000000},{"status":"blocked","queries":500000000}]""",
        ).jsonArray
        val summary = AnalyticsStatusSummary.fromJsonArrays(statusArr)
        assertEquals(3_000_000_000L, summary.totalQueries)
        assertEquals(500_000_000L, summary.blockedQueries)

        val seriesArr = json.parseToJsonElement(
            """[
                {"status":"default","queries":[10, 20, 30]},
                {"status":"blocked","queries":[2, 4, 6]},
                {"status":"allowed","queries":[1, 0, 2]}
            ]""",
        ).jsonArray
        val buckets = DetailedAnalytics.parseStatusSeries(seriesArr)
        assertEquals(3, buckets.size)
        assertEquals(13L, buckets[0].total)
        assertEquals(38L, buckets[2].total)

        val encArr = json.parseToJsonElement(
            """[{"encrypted":true,"queries":950},{"encrypted":false,"queries":50}]""",
        ).jsonArray
        val (enc, unenc) = DetailedAnalytics.parseBooleanSplit(encArr, "encrypted")
        val detailed = DetailedAnalytics(encryptedQueries = enc, unencryptedQueries = unenc)
        assertEquals(95, detailed.encryptedPercent)

        val reasonsArr = json.parseToJsonElement(
            """[{"id":"oisd","name":"OISD","queries":120},{"id":"hagezi","name":"HaGeZi","queries":450}]""",
        ).jsonArray
        val reasons = DetailedAnalytics.parseMetricItems(reasonsArr)
        assertEquals("hagezi", reasons.first().id)
        assertEquals(450L, reasons.first().queries)
    }

    @Test
    fun `DnsLogEntry preserves deviceId and structured LogReason details`() {
        val obj = json.parseToJsonElement(
            """{
                "domain":"ads.example.com",
                "status":"blocked",
                "device":{"id":"dev_9","name":"Pixel 9"},
                "reasons":[{"id":"hagezi-multi-pro","name":"HaGeZi Multi PRO"}]
            }""",
        ).jsonObject
        val entry = DnsLogEntry.fromJsonObject(obj)
        assertEquals("dev_9", entry.deviceId)
        assertEquals("Pixel 9", entry.deviceName)
        assertEquals(1, entry.reasonDetails.size)
        assertEquals("hagezi-multi-pro", entry.reasonDetails.first().id)
        assertEquals("HaGeZi Multi PRO", entry.reasonDetails.first().name)
        assertEquals("1.5K", formatCompactCount(1500L, isEnglish = true))
        assertEquals("300K", formatCompactCount(300_000L, isEnglish = true))
    }
}
