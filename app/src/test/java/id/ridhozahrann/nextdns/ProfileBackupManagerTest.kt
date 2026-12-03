package id.ridhozahrann.nextdns

import id.ridhozahrann.nextdns.core.backup.ProfileBackupManager
import id.ridhozahrann.nextdns.core.backup.ProfileSnapshotRecord
import id.ridhozahrann.nextdns.core.errors.NextDnsException
import id.ridhozahrann.nextdns.data.model.DomainRule
import id.ridhozahrann.nextdns.data.model.ParentalControlConfig
import id.ridhozahrann.nextdns.data.model.PrivacyConfig
import id.ridhozahrann.nextdns.data.model.ProfileFullConfig
import id.ridhozahrann.nextdns.data.model.RecreationConfig
import id.ridhozahrann.nextdns.data.model.RecreationWindow
import id.ridhozahrann.nextdns.data.model.SecurityConfig
import id.ridhozahrann.nextdns.data.model.SettingsConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ProfileBackupManagerTest {

    @Test
    fun `exportToJson and parseBackupJson roundtrip preserves all sections and metadata`() {
        val original = ProfileFullConfig(
            security = SecurityConfig(
                boolToggles = mapOf("threatIntelligenceFeeds" to true, "dnsRebinding" to false),
                tlds = listOf("zip", "mov"),
            ),
            privacy = PrivacyConfig(
                boolToggles = mapOf("disguisedTrackers" to false, "allowAffiliate" to true),
                activeBlocklistIds = setOf("hagezi-multi-normal", "oisd"),
                activeNativeIds = setOf("apple"),
            ),
            parentalControl = ParentalControlConfig(
                boolToggles = mapOf("safeSearch" to true, "blockBypass" to false),
                services = mapOf("tiktok" to true),
                categories = mapOf("porn" to true),
                serviceRecreation = mapOf("tiktok" to true),
                categoryRecreation = mapOf("porn" to false),
                recreation = RecreationConfig(
                    timezone = "Asia/Jakarta",
                    times = mapOf("monday" to RecreationWindow("18:00:00", "21:00:00")),
                ),
            ),
            settings = SettingsConfig(
                boolToggles = mapOf("logs.enabled" to true, "performance.cacheBoost" to true, "csam" to true),
                logRetention = 604800,
                logLocation = "ch",
            ),
            denylist = listOf(DomainRule("ads.example.com", active = true)),
            allowlist = listOf(DomainRule("nextdns.io", active = true), DomainRule("paused.test", active = false)),
        )

        val json = ProfileBackupManager.exportToJson(
            profileName = "Home Wi-Fi",
            profileId = "abc123",
            config = original,
            exportedAtIso = "2026-12-03T00:00:00Z",
        )

        val parsed = ProfileBackupManager.parseBackupJson(json).getOrThrow()
        assertEquals("Home Wi-Fi", parsed.sourceProfileName)
        assertEquals("abc123", parsed.sourceProfileId)
        assertEquals("2026-12-03T00:00:00Z", parsed.exportedAt)
        assertEquals(original.security.boolToggles, parsed.config.security.boolToggles)
        assertEquals(original.security.normalizedTldSet(), parsed.config.security.normalizedTldSet())
        assertEquals(original.privacy.activeBlocklistIds, parsed.config.privacy.activeBlocklistIds)
        assertEquals(original.privacy.activeNativeIds, parsed.config.privacy.activeNativeIds)
        assertEquals(original.parentalControl.services, parsed.config.parentalControl.services)
        assertEquals(original.parentalControl.serviceRecreation, parsed.config.parentalControl.serviceRecreation)
        assertEquals(original.parentalControl.recreation, parsed.config.parentalControl.recreation)
        assertEquals(604800, parsed.config.settings.logRetention)
        assertEquals("ch", parsed.config.settings.logLocation)
        assertEquals(original.denylist, parsed.config.denylist)
        assertEquals(original.allowlist, parsed.config.allowlist)
    }

    @Test
    fun `parseBackupJson rejects invalid or non-NextDNS JSON`() {
        assertTrue(ProfileBackupManager.parseBackupJson("").isFailure)
        assertTrue(ProfileBackupManager.parseBackupJson("{\"hello\":\"world\"}").isFailure)
        assertTrue(ProfileBackupManager.parseBackupJson("{\"version\":99,\"security\":{}}").isFailure)
    }

    @Test
    fun `serializeHistory caps stored snapshots at MAX_SNAPSHOTS_PER_PROFILE`() {
        val records = (1..8).map { i ->
            ProfileSnapshotRecord(
                id = "snap_$i",
                timestampMillis = 1000L * i,
                labelId = "Label $i",
                labelEn = "Label $i",
                backupJson = "{}",
            )
        }
        val raw = ProfileBackupManager.serializeHistory(records)
        val decoded = ProfileBackupManager.parseHistory(raw)
        assertEquals(ProfileBackupManager.MAX_SNAPSHOTS_PER_PROFILE, decoded.size)
        assertEquals("snap_1", decoded.first().id)
    }

    @Test
    fun `NextDnsException includes Retry-After wait seconds in localized 429 message`() {
        val ex = NextDnsException.fromResponse(statusCode = 429, responseBody = null, retryAfterSeconds = 45L)
        assertTrue(ex.isRateLimited)
        assertEquals(45L, ex.retryAfterSeconds)
        assertTrue(ex.localizedMessage(isEnglish = true).contains("45"))
        assertTrue(ex.localizedMessage(isEnglish = false).contains("45"))
    }
}
