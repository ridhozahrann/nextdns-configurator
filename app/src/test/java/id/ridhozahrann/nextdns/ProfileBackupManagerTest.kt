package id.ridhozahrann.nextdns

import id.ridhozahrann.nextdns.core.backup.ProfileBackupManager
import id.ridhozahrann.nextdns.core.backup.ProfileSnapshotRecord
import id.ridhozahrann.nextdns.core.errors.NextDnsException
import id.ridhozahrann.nextdns.data.model.DnsRewrite
import id.ridhozahrann.nextdns.data.model.DomainRule
import id.ridhozahrann.nextdns.data.model.ParentalControlConfig
import id.ridhozahrann.nextdns.data.model.PrivacyConfig
import id.ridhozahrann.nextdns.data.model.ProfileFullConfig
import id.ridhozahrann.nextdns.data.model.RecreationConfig
import id.ridhozahrann.nextdns.data.model.RecreationWindow
import id.ridhozahrann.nextdns.data.model.SecurityConfig
import id.ridhozahrann.nextdns.data.model.SettingsConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
    fun `import and export ignore account credentials in backup input`() {
        val input = """{"apiKey":"example-placeholder","accounts":[{"apiKey":"another-placeholder"}],"settings":{"apiKey":"nested-placeholder","logs":{"enabled":true}}}"""
        val parsed = ProfileBackupManager.parseBackupJson(input).getOrThrow()
        val exported = ProfileBackupManager.exportToJson(null, null, parsed.config)

        assertTrue(parsed.config.settings.valueFor("logs.enabled"))
        assertFalse(exported.contains("apiKey", ignoreCase = true))
        assertFalse(exported.contains("placeholder"))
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

    @Test
    fun `exportToJson and parseBackupJson roundtrip preserves nested logs drop keys`() {
        val original = ProfileFullConfig(
            security = SecurityConfig.EMPTY,
            privacy = PrivacyConfig.EMPTY,
            parentalControl = ParentalControlConfig.EMPTY,
            settings = SettingsConfig(
                boolToggles = mapOf(
                    "logs.enabled" to true,
                    "logs.drop.ip" to true,
                    "logs.drop.domain" to false,
                    "blockPage.enabled" to true,
                    "performance.ecs" to true,
                ),
                logRetention = 86400,
                logLocation = "ch",
            ),
            denylist = emptyList(),
            allowlist = emptyList(),
        )

        val json = ProfileBackupManager.exportToJson("Privacy", "p1", original, "2026-12-03T00:00:00Z")
        val parsed = ProfileBackupManager.parseBackupJson(json).getOrThrow()

        assertEquals(true, parsed.config.settings.boolToggles["logs.enabled"])
        assertEquals(true, parsed.config.settings.boolToggles["logs.drop.ip"])
        assertEquals(false, parsed.config.settings.boolToggles["logs.drop.domain"])
        assertEquals(true, parsed.config.settings.boolToggles["blockPage.enabled"])
        assertEquals(true, parsed.config.settings.boolToggles["performance.ecs"])
    }

    @Test
    fun `computeToggleDiff reverts keys enabled in current but absent from target`() {
        val current = mapOf(
            "threatIntelligenceFeeds" to true,
            "dnsRebinding" to true,
            "newlyAddedToggle" to true,
            "alreadyOffToggle" to false,
        )
        val target = mapOf(
            "threatIntelligenceFeeds" to true,
            "dnsRebinding" to false,
        )

        val diff = ProfileBackupManager.computeToggleDiff(current, target)
        assertEquals(
            mapOf(
                "dnsRebinding" to false,
                "newlyAddedToggle" to false,
            ),
            diff,
        )
    }

    @Test
    fun `computeDiffSummary counts changes accurately across included sections`() {
        val current = ProfileFullConfig(
            security = SecurityConfig(boolToggles = mapOf("a" to true, "b" to true), tlds = listOf("zip")),
            privacy = PrivacyConfig(activeBlocklistIds = setOf("oisd")),
            parentalControl = ParentalControlConfig.EMPTY,
            settings = SettingsConfig(logLocation = "us"),
            denylist = listOf(DomainRule("a.test", active = true)),
            allowlist = emptyList(),
        )
        val target = ProfileFullConfig(
            security = SecurityConfig(boolToggles = mapOf("a" to true), tlds = listOf("mov")),
            privacy = PrivacyConfig(activeBlocklistIds = setOf("hagezi-multi-normal")),
            parentalControl = ParentalControlConfig.EMPTY,
            settings = SettingsConfig(logLocation = "ch"),
            denylist = listOf(DomainRule("a.test", active = false), DomainRule("b.test", active = true)),
            allowlist = listOf(DomainRule("ok.test", active = true)),
        )

        val summary = ProfileBackupManager.computeDiffSummary(
            current = current,
            target = target,
            includedSections = setOf("security", "privacy", "settings", "denylist", "allowlist"),
        )
        assertEquals(1, summary.securityToggleChanges) // "b" reverted to false
        assertEquals(1, summary.tldAdds)
        assertEquals(1, summary.tldRemoves)
        assertEquals(1, summary.blocklistAdds)
        assertEquals(1, summary.blocklistRemoves)
        assertEquals(1, summary.settingsChanges)
        assertEquals(1, summary.denylistAdds)
        assertEquals(1, summary.denylistToggles)
        assertEquals(1, summary.allowlistAdds)
        assertTrue(summary.totalChanges == 9)
    }

    @Test
    fun `parseBackupJson deduplicates duplicate domains in denylist and allowlist`() {
        val raw = """
            {
              "version": 1,
              "denylist": [
                {"id": "ads.example.com", "active": true},
                {"id": "Ads.Example.com", "active": false}
              ],
              "allowlist": [
                {"id": "nextdns.io", "active": true},
                {"id": "NEXTDNS.IO", "active": true}
              ]
            }
        """.trimIndent()
        val parsed = ProfileBackupManager.parseBackupJson(raw).getOrThrow()
        assertEquals(1, parsed.config.denylist.size)
        assertEquals("ads.example.com", parsed.config.denylist.first().id)
        assertEquals(1, parsed.config.allowlist.size)
        assertEquals("nextdns.io", parsed.config.allowlist.first().id)
    }

    @Test
    fun `computeToggleDiff with empty target returns empty map unless explicitly reverted`() {
        val current = mapOf(
            "threatIntelligenceFeeds" to true,
            "dnsRebinding" to true,
        )
        assertEquals(emptyMap<String, Boolean>(), ProfileBackupManager.computeToggleDiff(current, emptyMap()))
        assertEquals(
            mapOf("threatIntelligenceFeeds" to false, "dnsRebinding" to false),
            ProfileBackupManager.computeToggleDiff(
                current = current,
                target = emptyMap(),
                revertMissingWhenTargetEmpty = true,
            ),
        )
    }

    @Test
    fun `export, parse, and diff support rewrites and remain backward compatible when rewrites are absent`() {
        val withRewrites = ProfileFullConfig(
            security = SecurityConfig.EMPTY,
            privacy = PrivacyConfig.EMPTY,
            parentalControl = ParentalControlConfig.EMPTY,
            settings = SettingsConfig.EMPTY,
            denylist = emptyList(),
            allowlist = emptyList(),
            rewrites = listOf(DnsRewrite(id = "rw1", name = "nas.local", content = "192.168.1.10")),
        )
        val exported = ProfileBackupManager.exportToJson("Home", "abc123", withRewrites)
        val parsed = ProfileBackupManager.parseBackupJson(exported).getOrThrow()
        assertTrue("rewrites" in parsed.includedSections)
        assertEquals(1, parsed.config.rewrites.size)
        assertEquals("nas.local", parsed.config.rewrites[0].name)

        val currentWithoutRewrites = withRewrites.copy(rewrites = emptyList())
        val diff = ProfileBackupManager.computeDiffSummary(currentWithoutRewrites, parsed.config, parsed.includedSections)
        assertEquals(1, diff.rewriteAdds)
        assertEquals(0, diff.rewriteRemoves)

        val legacyJson = """{"version":1,"denylist":[{"id":"ads.example.com","active":true}]}"""
        val legacyParsed = ProfileBackupManager.parseBackupJson(legacyJson).getOrThrow()
        assertFalse("rewrites" in legacyParsed.includedSections)
        assertTrue(legacyParsed.config.rewrites.isEmpty())
    }
}
