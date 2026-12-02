package id.ridhozahrann.nextdns

import id.ridhozahrann.nextdns.core.util.formatUnknownApiKey
import id.ridhozahrann.nextdns.data.model.DnsLogEntry
import id.ridhozahrann.nextdns.data.model.LogsPage
import id.ridhozahrann.nextdns.data.model.NextDnsProfile
import id.ridhozahrann.nextdns.data.model.ParentalControlConfig
import id.ridhozahrann.nextdns.data.model.PrivacyConfig
import id.ridhozahrann.nextdns.data.model.ProfileRole
import id.ridhozahrann.nextdns.data.model.SecurityConfig
import id.ridhozahrann.nextdns.data.model.SettingsConfig
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DefensiveParsingTest {

    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun `security config ignores non-bool beta mutations and discovers unknown boolean keys`() {
        val raw = """
            {
              "threatIntelligenceFeeds": true,
              "aiThreatDetection": { "enabled": true, "mode": "beta" },
              "nrd": "true",
              "newExperimentalFirewall": true,
              "future_beta_flag": false,
              "tlds": ["zip", {"id": "mov"}],
              "unknownObject": { "foo": 123 }
            }
        """.trimIndent()

        val parsed = SecurityConfig.fromJsonObject(json.parseToJsonElement(raw).jsonObject)

        assertTrue(parsed.valueFor("threatIntelligenceFeeds"))
        // Mutated object/string values do not crash and safely fall back to false
        assertFalse(parsed.valueFor("aiThreatDetection"))
        assertFalse(parsed.valueFor("nrd"))
        assertEquals(listOf("zip", "mov"), parsed.tlds)

        val unknown = parsed.unknownBooleanKeys(setOf("threatIntelligenceFeeds", "aiThreatDetection", "nrd"))
        assertEquals(listOf("future_beta_flag", "newExperimentalFirewall"), unknown)
    }

    @Test
    fun `privacy and parental control parse partial and mixed shapes safely`() {
        val privacyRaw = """
            {
              "disguisedTrackers": true,
              "blocklists": ["nextdns-recommended", {"id": "oisd", "active": true}, {"id": "old", "active": false}],
              "natives": [{"id": "apple"}, {"id": "xiaomi"}],
              "futurePrivacyToggle": true
            }
        """.trimIndent()
        val privacy = PrivacyConfig.fromJsonObject(json.parseToJsonElement(privacyRaw).jsonObject)
        assertEquals(setOf("nextdns-recommended", "oisd"), privacy.activeBlocklistIds)
        assertEquals(setOf("apple", "xiaomi"), privacy.activeNativeIds)
        assertEquals(listOf("futurePrivacyToggle"), privacy.unknownBooleanKeys(setOf("disguisedTrackers")))

        val parentalRaw = """
            {
              "safeSearch": true,
              "services": [{"id": "tiktok", "active": true}, {"id": "youtube", "active": false}],
              "categories": [{"id": "porn"}],
              "recreation": {
                "timezone": "Asia/Jakarta",
                "times": { "monday": { "start": "18:00", "end": "20:00" } }
              }
            }
        """.trimIndent()
        val parental = ParentalControlConfig.fromJsonObject(json.parseToJsonElement(parentalRaw).jsonObject)
        assertTrue(parental.valueFor("safeSearch"))
        assertTrue(parental.services["tiktok"] == true)
        assertFalse(parental.services["youtube"] == true)
        assertTrue(parental.categories["porn"] == true)
        assertEquals("18:00", parental.recreation.times["monday"]?.start)
    }

    @Test
    fun `settings config flattens nested booleans and extracts retention and location`() {
        val raw = """
            {
              "logs": {
                "enabled": true,
                "retention": 7776000,
                "location": "eu",
                "drop": { "ip": true, "domain": false }
              },
              "blockPage": { "enabled": false },
              "performance": { "ecs": true, "cacheBoost": true, "cnameFlattening": false },
              "web3": true,
              "newSettingsSwitch": true
            }
        """.trimIndent()
        val settings = SettingsConfig.fromJsonObject(json.parseToJsonElement(raw).jsonObject)

        assertTrue(settings.valueFor("logs.enabled"))
        assertTrue(settings.valueFor("logs.drop.ip"))
        assertFalse(settings.valueFor("logs.drop.domain"))
        assertFalse(settings.valueFor("blockPage.enabled"))
        assertTrue(settings.valueFor("performance.cacheBoost"))
        assertTrue(settings.valueFor("web3"))
        assertEquals(7776000, settings.logRetention)
        assertEquals("eu", settings.logLocation)

        val unknown = settings.unknownBooleanKeys(
            setOf(
                "logs.enabled",
                "logs.drop.ip",
                "logs.drop.domain",
                "blockPage.enabled",
                "performance.ecs",
                "performance.cacheBoost",
                "performance.cnameFlattening",
                "web3",
            ),
        )
        assertEquals(listOf("newSettingsSwitch"), unknown)
    }

    @Test
    fun `logs page handles string or object device and pagination cursor`() {
        val raw = """
            {
              "data": [
                {
                  "timestamp": "2026-12-01T00:00:00Z",
                  "domain": "ads.example.com",
                  "status": "blocked",
                  "device": { "id": "dev1", "name": "Pixel 9" },
                  "reasons": [{ "id": "oisd", "name": "OISD" }]
                },
                {
                  "domain": "ok.example.com",
                  "status": "allowed",
                  "device": "Laptop",
                  "reasons": ["Allowlist"]
                }
              ],
              "meta": {
                "pagination": { "cursor": "next_cursor_123" }
              }
            }
        """.trimIndent()
        val page = LogsPage.fromJsonObject(json.parseToJsonElement(raw).jsonObject)
        assertEquals(2, page.entries.size)
        assertEquals("Pixel 9", page.entries[0].deviceName)
        assertEquals(listOf("OISD"), page.entries[0].reasons)
        assertEquals("Laptop", page.entries[1].deviceName)
        assertEquals("next_cursor_123", page.nextCursor)

        val emptyCursorPage = LogsPage.fromJsonObject(json.parseToJsonElement("""{"data":[]}""").jsonObject)
        assertNull(emptyCursorPage.nextCursor)
    }

    @Test
    fun `formatUnknownApiKey produces human readable titles`() {
        assertEquals("New Security Toggle", formatUnknownApiKey("newSecurityToggle"))
        assertEquals("Some Beta Flag", formatUnknownApiKey("some_beta_flag"))
        assertEquals("Dns Over Quic", formatUnknownApiKey("dns.over.quic"))
    }

    @Test
    fun `profile handles null name and shared roles, and logs parse extra raw metadata`() {
        val viewerObj = json.parseToJsonElement(
            """{"id":"shared1","name":null,"role":"viewer","fingerprint":null}""",
        ).jsonObject
        val viewer = NextDnsProfile.fromJsonObject(viewerObj)
        assertEquals("shared1", viewer.name)
        assertEquals(ProfileRole.VIEWER, viewer.role)
        assertFalse(viewer.isOwner)
        assertFalse(viewer.canEditSettings)
        assertNull(viewer.fingerprint)

        val secObj = json.parseToJsonElement(
            """{"threatIntelligenceFeeds":true,"idnHomographs":false,"typosquatting":false,"dga":false,"csam":true}""",
        ).jsonObject
        val sec = SecurityConfig.fromJsonObject(secObj)
        assertTrue(sec.unknownBooleanKeys(setOf("threatIntelligenceFeeds")).isEmpty())

        val logObj = json.parseToJsonElement(
            """{"domain":"ads.example.com","status":"rewritten","encrypted":true,"type":"HTTPS","dnssec":true,"matched":"*.example.com","tracker":"doubleclick"}""",
        ).jsonObject
        val entry = DnsLogEntry.fromJsonObject(logObj)
        assertTrue(entry.isRewritten)
        assertEquals(true, entry.encrypted)
        assertEquals("HTTPS", entry.queryType)
        assertEquals(true, entry.dnssec)
        assertEquals("*.example.com", entry.matched)
        assertEquals("doubleclick", entry.tracker)
    }
}
