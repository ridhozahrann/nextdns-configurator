package id.ridhozahrann.nextdns

import id.ridhozahrann.nextdns.core.backup.ProfileCompareEngine
import id.ridhozahrann.nextdns.core.backup.ProfileDiffKind
import id.ridhozahrann.nextdns.data.model.CatalogOption
import id.ridhozahrann.nextdns.data.model.DnsRewrite
import id.ridhozahrann.nextdns.data.model.DomainRule
import id.ridhozahrann.nextdns.data.model.FeatureCatalog
import id.ridhozahrann.nextdns.data.model.FeatureMetadata
import id.ridhozahrann.nextdns.data.model.ParentalControlConfig
import id.ridhozahrann.nextdns.data.model.PrivacyConfig
import id.ridhozahrann.nextdns.data.model.ProfileFullConfig
import id.ridhozahrann.nextdns.data.model.RecreationConfig
import id.ridhozahrann.nextdns.data.model.RecreationWindow
import id.ridhozahrann.nextdns.data.model.RiskLevel
import id.ridhozahrann.nextdns.data.model.SecurityConfig
import id.ridhozahrann.nextdns.data.model.SettingsConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ProfileCompareEngineTest {

    @Test
    fun `compare returns zero sections for identical profiles`() {
        val cfg = ProfileFullConfig(
            security = SecurityConfig(boolToggles = mapOf("threatIntelligenceFeeds" to true), tlds = listOf("zip")),
            privacy = PrivacyConfig(activeBlocklistIds = setOf("oisd")),
            parentalControl = ParentalControlConfig(),
            settings = SettingsConfig(logRetention = 86400, logLocation = "ch"),
            denylist = listOf(DomainRule(id = "ads.test", active = true)),
            allowlist = listOf(DomainRule(id = "ok.test", active = true)),
            rewrites = listOf(DnsRewrite(id = "1", name = "nas.local", content = "192.168.1.5")),
        )

        val result = ProfileCompareEngine.compare(cfg, cfg, FeatureCatalog.EMPTY, isEnglish = true)
        assertEquals(0, result.totalDifferences)
        assertTrue(result.sections.isEmpty())
    }

    @Test
    fun `compare identifies differences across all sections with localized catalog labels`() {
        val catalog = FeatureCatalog(
            version = "1.0.0",
            features = listOf(
                FeatureMetadata(
                    key = "threatIntelligenceFeeds",
                    section = "security",
                    title = "Threat Intel",
                    titleEn = "Threat Intelligence Feeds",
                    description = "",
                    impact = "",
                    riskLevel = RiskLevel.SAFE,
                    isSimple = true,
                    isBeta = false,
                    confirmOnEnable = false,
                    confirmOnDisable = false,
                    confirmMessage = null,
                    safePresetValue = true,
                ),
            ),
            blocklists = listOf(CatalogOption(id = "oisd", name = "OISD"), CatalogOption(id = "hagezi", name = "HaGeZi Multi Pro")),
            natives = listOf(CatalogOption(id = "apple", name = "Apple")),
            parentalCategories = listOf(CatalogOption(id = "gambling", name = "Gambling")),
            parentalServices = listOf(CatalogOption(id = "tiktok", name = "TikTok")),
        )

        val left = ProfileFullConfig(
            security = SecurityConfig(boolToggles = mapOf("threatIntelligenceFeeds" to true), tlds = listOf("zip")),
            privacy = PrivacyConfig(activeBlocklistIds = setOf("oisd"), activeNativeIds = setOf("apple")),
            parentalControl = ParentalControlConfig(
                categories = mapOf("gambling" to true),
                recreation = RecreationConfig(timezone = "Asia/Jakarta", times = mapOf("monday" to RecreationWindow("18:00", "20:00"))),
            ),
            settings = SettingsConfig(boolToggles = mapOf("ecs" to true), logLocation = "ch", logRetention = 86400),
            denylist = listOf(DomainRule(id = "only-left.com", active = true), DomainRule(id = "shared.com", active = true)),
            allowlist = listOf(DomainRule(id = "ok-left.com", active = true)),
            rewrites = listOf(DnsRewrite(id = "r1", name = "nas.local", content = "192.168.1.5")),
        )

        val right = ProfileFullConfig(
            security = SecurityConfig(boolToggles = mapOf("threatIntelligenceFeeds" to false), tlds = listOf("mov")),
            privacy = PrivacyConfig(activeBlocklistIds = setOf("hagezi"), activeNativeIds = emptySet()),
            parentalControl = ParentalControlConfig(
                services = mapOf("tiktok" to true),
                recreation = RecreationConfig(),
            ),
            settings = SettingsConfig(boolToggles = mapOf("ecs" to false), logLocation = "eu", logRetention = 604800),
            denylist = listOf(DomainRule(id = "shared.com", active = false), DomainRule(id = "only-right.com", active = true)),
            allowlist = emptyList(),
            rewrites = listOf(DnsRewrite(id = "r2", name = "router.local", content = "192.168.1.1")),
        )

        val result = ProfileCompareEngine.compare(left, right, catalog, isEnglish = true)
        assertEquals(7, result.sections.size)
        assertTrue(result.totalDifferences >= 14)

        val securitySection = result.sections.first { it.id.name == "SECURITY" }
        assertTrue(securitySection.items.any { it.label == "Threat Intelligence Feeds" && it.kind == ProfileDiffKind.CHANGED })
        assertTrue(securitySection.items.any { it.label == "TLD .zip" && it.kind == ProfileDiffKind.ONLY_LEFT })
        assertTrue(securitySection.items.any { it.label == "TLD .mov" && it.kind == ProfileDiffKind.ONLY_RIGHT })

        val denylistSection = result.sections.first { it.id.name == "DENYLIST" }
        assertTrue(denylistSection.items.any { it.label == "shared.com" && it.leftValue == "Active" && it.rightValue == "Paused" })
    }

    @Test
    fun `compare formats log location and log retention into human-readable localized labels`() {
        val left = ProfileFullConfig(
            security = SecurityConfig(),
            privacy = PrivacyConfig(),
            parentalControl = ParentalControlConfig(),
            settings = SettingsConfig(logLocation = "ch", logRetention = 86400),
            denylist = emptyList(),
            allowlist = emptyList(),
        )
        val right = ProfileFullConfig(
            security = SecurityConfig(),
            privacy = PrivacyConfig(),
            parentalControl = ParentalControlConfig(),
            settings = SettingsConfig(logLocation = "eu", logRetention = 604800),
            denylist = emptyList(),
            allowlist = emptyList(),
        )

        val enResult = ProfileCompareEngine.compare(left, right, FeatureCatalog.EMPTY, isEnglish = true)
        val enSettings = enResult.sections.first { it.id.name == "SETTINGS" }.items
        assertTrue(
            enSettings.any {
                it.label == "Log storage region" &&
                    it.leftValue == "Switzerland (CH)" &&
                    it.rightValue == "European Union (EU)"
            },
        )
        assertTrue(
            enSettings.any {
                it.label == "Log retention" &&
                    it.leftValue == "1 Day (24 Hours)" &&
                    it.rightValue == "7 Days"
            },
        )

        val idResult = ProfileCompareEngine.compare(left, right, FeatureCatalog.EMPTY, isEnglish = false)
        val idSettings = idResult.sections.first { it.id.name == "SETTINGS" }.items
        assertTrue(
            idSettings.any {
                it.label == "Lokasi penyimpanan log" &&
                    it.leftValue == "Swiss (CH)" &&
                    it.rightValue == "Eropa (EU)"
            },
        )
        assertTrue(
            idSettings.any {
                it.label == "Retensi log" &&
                    it.leftValue == "1 Hari (24 Jam)" &&
                    it.rightValue == "7 Hari"
            },
        )
    }
}
