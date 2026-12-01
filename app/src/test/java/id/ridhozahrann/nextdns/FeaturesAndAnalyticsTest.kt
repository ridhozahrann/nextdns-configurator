package id.ridhozahrann.nextdns

import id.ridhozahrann.nextdns.core.util.buildDohUrl
import id.ridhozahrann.nextdns.core.util.buildPrivateDnsHostname
import id.ridhozahrann.nextdns.core.util.formatCompactCount
import id.ridhozahrann.nextdns.data.model.DetailedAnalytics
import id.ridhozahrann.nextdns.data.model.DnsLogEntry
import id.ridhozahrann.nextdns.data.model.LogReason
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FeaturesAndAnalyticsTest {

    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun `buildPrivateDnsHostname follows NextDNS DoT rules with double-hyphen spaces and 63-char label cap`() {
        assertEquals("abc123.dns.nextdns.io", buildPrivateDnsHostname("abc123", ""))
        assertEquals("abc123.dns.nextdns.io", buildPrivateDnsHostname("abc123", "   "))
        assertEquals("John--Router-ee6135.dns.nextdns.io", buildPrivateDnsHostname("ee6135", "John Router"))
        assertEquals("HP--Ridho-abc123.dns.nextdns.io", buildPrivateDnsHostname("abc123", "HP!@#  Ridho"))

        val longName = "VeryLongDeviceNameThatExceedsStandardSixtyThreeCharacterDnsLabelLimit"
        val host = buildPrivateDnsHostname("abc123", longName)
        val firstLabel = host.substringBefore('.')
        assertTrue("First DNS label must be <= 63 chars, got ${firstLabel.length}", firstLabel.length <= 63)
        assertTrue(host.endsWith("-abc123.dns.nextdns.io"))

        assertEquals(
            "https://dns.nextdns.io/ee6135/John%20Router",
            buildDohUrl("ee6135", "John Router"),
        )
    }

    @Test
    fun `parses NextDNS time-series, devices, reasons, encryption, and GAFAM defensively`() {
        val seriesJson = json.parseToJsonElement(
            """
            {
              "data": [
                {"status": "default", "queries": [100, 200, 150]},
                {"status": "allowed", "queries": [10, 5, 0]},
                {"status": "blocked", "queries": [25, 50, 30]}
              ],
              "meta": {
                "series": {
                  "times": ["2026-11-30T00:00:00Z", "2026-11-30T01:00:00Z", "2026-11-30T02:00:00Z"]
                }
              }
            }
            """.trimIndent(),
        ) as JsonObject

        val buckets = DetailedAnalytics.parseTimeSeries(seriesJson)
        assertEquals(3, buckets.size)
        assertEquals(110L, buckets[0].normalQueries)
        assertEquals(25L, buckets[0].blockedQueries)
        assertEquals(255L, buckets[1].totalQueries)

        val devicesArr = json.parseToJsonElement(
            """[{"id":"__UNIDENTIFIED__","queries":500},{"id":"dev1","name":"Pixel 8","queries":1200}]""",
        ) as JsonArray
        val devices = DetailedAnalytics.parseDevices(devicesArr)
        assertEquals(2, devices.size)
        assertEquals("Perangkat Tanpa Nama", devices[0].name)
        assertEquals("Pixel 8", devices[1].name)

        val encArr = json.parseToJsonElement(
            """[{"encrypted":true,"queries":950},{"encrypted":false,"queries":50}]""",
        ) as JsonArray
        val (encYes, encNo) = DetailedAnalytics.parseBooleanSplit(encArr, "encrypted")
        val analytics = DetailedAnalytics(encryptedQueries = encYes, unencryptedQueries = encNo)
        assertEquals(95, analytics.encryptedPercent)

        assertEquals("12.5rb", formatCompactCount(12_500L))
        assertEquals("1.2jt", formatCompactCount(1_200_000L))
    }

    @Test
    fun `DnsLogEntry preserves reason IDs and deviceId for accurate filtering`() {
        val logObj = json.parseToJsonElement(
            """
            {
              "domain": "ads.example.com",
              "status": "blocked",
              "timestamp": "2026-11-30T10:00:00Z",
              "device": {"id": "8TD1G", "name": "Pixel 8"},
              "reasons": [{"id": "blocklist:hagezi-multi-pro", "name": "HaGeZi Multi PRO"}]
            }
            """.trimIndent(),
        ) as JsonObject

        val entry = DnsLogEntry.fromJsonObject(logObj)
        assertEquals("8TD1G", entry.deviceId)
        assertEquals("Pixel 8", entry.deviceName)
        assertEquals(listOf("HaGeZi Multi PRO"), entry.reasons)
        assertTrue(entry.matchesReason(LogReason("blocklist:hagezi-multi-pro", "HaGeZi Multi PRO")))
        assertFalse(entry.matchesReason(LogReason("blocklist:oisd", "oisd")))
    }
}
