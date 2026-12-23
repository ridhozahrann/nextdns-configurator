package id.ridhozahrann.nextdns

import id.ridhozahrann.nextdns.core.i18n.AppStrings
import id.ridhozahrann.nextdns.data.guide.GuideReferenceRepo
import id.ridhozahrann.nextdns.data.guide.KhanhMarkdownParser
import id.ridhozahrann.nextdns.data.guide.YokoffingGuideData
import id.ridhozahrann.nextdns.data.guide.YokoffingMarkdownParser
import id.ridhozahrann.nextdns.data.guide.YokoffingTier
import id.ridhozahrann.nextdns.data.guide.YokoffingToggleItem
import id.ridhozahrann.nextdns.data.model.DeviceDnsVerificationState
import id.ridhozahrann.nextdns.data.model.HealthCheckItem
import id.ridhozahrann.nextdns.data.model.HealthSeverity
import id.ridhozahrann.nextdns.data.model.ParentalControlConfig
import id.ridhozahrann.nextdns.data.model.PrivacyConfig
import id.ridhozahrann.nextdns.data.model.ProfileHealthReport
import id.ridhozahrann.nextdns.data.model.SecurityConfig
import id.ridhozahrann.nextdns.data.model.SettingsConfig
import id.ridhozahrann.nextdns.ui.screens.HomePrimaryAction
import id.ridhozahrann.nextdns.ui.screens.ProfileHealthStatus
import id.ridhozahrann.nextdns.ui.screens.detectProfileTier
import id.ridhozahrann.nextdns.ui.screens.compareCustomProtection
import id.ridhozahrann.nextdns.ui.screens.EvaluatedToggle
import id.ridhozahrann.nextdns.ui.screens.mayAffectAppAccess
import id.ridhozahrann.nextdns.ui.screens.resolveHomePrimaryAction
import id.ridhozahrann.nextdns.ui.screens.resolveProfileHealthStatus
import id.ridhozahrann.nextdns.ui.state.AppUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class HomeProtectionStatusTest {

    @Test
    fun `preset access review includes only changes that may affect app access`() {
        fun toggle(section: String, key: String, current: Boolean, target: Boolean, supported: Boolean = true) =
            EvaluatedToggle(
                item = YokoffingToggleItem(
                    id = key, section = section, apiKey = key, heading = key, title = key,
                    recommended = target, rationale = "Review impact",
                ),
                resolvedKey = key.takeIf { supported },
                currentValue = current,
                targetValue = target,
            )

        assertTrue(toggle("security", "dnsRebinding", false, true).mayAffectAppAccess())
        assertTrue(toggle("privacy", "allowAffiliate", true, false).mayAffectAppAccess())
        assertTrue(toggle("settings", "blockPage.enabled", false, true).mayAffectAppAccess())
        assertTrue(toggle("parentalControl", "safeSearch", false, true).mayAffectAppAccess())
        assertFalse(toggle("privacy", "allowAffiliate", false, true).mayAffectAppAccess())
        assertFalse(toggle("security", "dnsRebinding", true, true).mayAffectAppAccess())
        assertFalse(toggle("settings", "logs.enabled", false, true).mayAffectAppAccess())
        assertFalse(toggle("security", "dnsRebinding", false, true, supported = false).mayAffectAppAccess())
    }

    @Test
    fun `custom comparison distinguishes differing recommendations and unavailable settings`() {
        val strings = AppStrings.En
        val guides = GuideReferenceRepo.entries.associateWith { repo ->
            YokoffingGuideData(
                repo = repo,
                toggles = listOf(
                    YokoffingToggleItem(
                        id = "rebinding",
                        section = "security",
                        apiKey = "dnsRebinding",
                        heading = "DNS Rebinding",
                        title = "DNS Rebinding",
                        recommended = repo == GuideReferenceRepo.YOKOFFING,
                        rationale = "Local network protection",
                    ),
                ),
            )
        }
        val state = AppUiState(
            isCustomProtection = true,
            security = SecurityConfig(boolToggles = mapOf("dnsRebinding" to true)),
        )
        val row = compareCustomProtection(state, guides, strings).single { it.title == "DNS Rebinding" }
        assertEquals(listOf(strings.customCompareOn, strings.customCompareOn, strings.customCompareOff), row.values.map { it.text })
        assertEquals(listOf(true, true, false), row.values.map { it.enabled })
        assertTrue(row.differs)

        val missing = compareCustomProtection(
            state.copy(security = SecurityConfig.EMPTY),
            guides - GuideReferenceRepo.KHANH,
            strings,
        ).single { it.title == "DNS Rebinding" }
        assertEquals(
            listOf(strings.customCompareUnavailable, strings.customCompareOn, strings.customCompareUnavailable),
            missing.values.map { it.text },
        )
        assertEquals(listOf(null, true, null), missing.values.map { it.enabled })
        assertFalse(missing.differs)
    }

    @Test
    fun `comparison displays bundled everyday preset targets and distinguishes unspecified blocklists`() {
        val guides = GuideReferenceRepo.entries.associateWith(::loadBundledGuide)
        val yokoffing = guides.getValue(GuideReferenceRepo.YOKOFFING)
        val khanh = guides.getValue(GuideReferenceRepo.KHANH)
        val baseline = matchedBaselineState(GuideReferenceRepo.YOKOFFING, YokoffingTier.SET_AND_FORGET)
        val state = baseline.copy(
            privacy = baseline.privacy.copy(activeBlocklistIds = baseline.privacy.activeBlocklistIds + "custom-regional-list"),
        )
        val rows = compareCustomProtection(state, guides, AppStrings.En)

        fun assertToggle(key: String, expected: List<Boolean?>) {
            val item = yokoffing.toggles.firstOrNull { it.apiKey == key }
                ?: khanh.toggles.first { it.apiKey == key }
            assertEquals(expected, rows.single { it.title == item.title }.values.map { it.enabled })
        }

        assertToggle("nrd", listOf(false, false, false))
        assertToggle("tunnelingEndpoints", listOf(true, true, false))
        assertToggle("dnsRebinding", listOf(true, true, false))
        assertToggle("untrustedCertificates", listOf(false, false, true))
        assertToggle("dnsPayloadDelivery", listOf(true, true, false))
        assertToggle("performance.ecs", listOf(true, true, false))
        assertToggle("performance.cacheBoost", listOf(true, true, false))
        assertToggle("bav", listOf(true, true, false))
        assertToggle("safeSearch", listOf(null, null, false))

        val blocklists = rows.filter { it.section == AppStrings.En.blocklistsHeader }
        fun assertBlocklist(id: String, expected: List<Boolean?>) {
            val title = YokoffingGuideData.formatShortBlocklistName(id)
            assertEquals(expected, blocklists.single { it.title == title }.values.map { it.enabled })
        }
        assertBlocklist("hagezi-multi-normal", listOf(true, true, true))
        assertBlocklist("nextdns-recommended", listOf(false, false, false))
        assertBlocklist("adguard-dns-filter", listOf(false, null, false))
        assertBlocklist("custom-regional-list", listOf(true, null, null))
    }

    private fun loadBundledGuide(repo: GuideReferenceRepo): YokoffingGuideData {
        val assetName = repo.bundledAssetName
        val file = listOf(
            File("src/main/assets/$assetName"),
            File("app/src/main/assets/$assetName"),
        ).firstOrNull { it.exists() }
            ?: error("$assetName not found from ${File(".").absolutePath}")
        val raw = file.readText()
        return when (repo) {
            GuideReferenceRepo.YOKOFFING -> YokoffingMarkdownParser.parse(raw)
            GuideReferenceRepo.KHANH -> KhanhMarkdownParser.parse(raw)
        }
    }

    private fun matchedBaselineState(
        repo: GuideReferenceRepo,
        tier: YokoffingTier,
        includeStrictTlds: Boolean = tier == YokoffingTier.STRICT,
    ): AppUiState {
        val guide = loadBundledGuide(repo)
        val secBools = linkedMapOf<String, Boolean>()
        val privBools = linkedMapOf<String, Boolean>()
        val parBools = linkedMapOf<String, Boolean>()
        val setBools = linkedMapOf<String, Boolean>()

        for (item in guide.toggles) {
            val key = item.apiKey ?: continue
            val target = item.targetValueFor(tier)
            when (item.section) {
                "security" -> secBools[key] = target
                "privacy" -> privBools[key] = target
                "parentalControl" -> parBools[key] = target
                "settings" -> setBools[key] = target
            }
        }

        val blocklistIds = guide.blocklistPlanFor(tier).recommendedBlocklistIds.toSet()
        val categories = guide.parentalCategoriesFor(tier).associateWith { true }
        val tlds = if (includeStrictTlds && repo == GuideReferenceRepo.YOKOFFING) {
            guide.recommendedTlds
        } else {
            emptyList()
        }

        return AppUiState(
            selectedGuideRepo = repo,
            yokoffingGuide = guide,
            selectedYokoffingTier = tier,
            security = SecurityConfig(
                boolToggles = secBools,
                tlds = tlds,
            ),
            privacy = PrivacyConfig(
                boolToggles = privBools,
                activeBlocklistIds = blocklistIds,
                activeNativeIds = emptySet(),
            ),
            parentalControl = ParentalControlConfig(
                boolToggles = parBools,
                categories = categories,
                services = emptyMap(),
            ),
            settings = SettingsConfig(
                boolToggles = setBools,
                logLocation = guide.recommendedLogLocation,
                logRetention = guide.recommendedLogRetention,
            ),
        )
    }

    @Test
    fun `detectProfileTier matches each Yokoffing baseline tier`() {
        for (tier in YokoffingTier.entries) {
            val state = matchedBaselineState(GuideReferenceRepo.YOKOFFING, tier)
            val detected = detectProfileTier(state)
            assertEquals(tier, detected.tier)
            assertFalse(detected.isCustom)
            assertEquals(0, detected.evaluation.coreDiffCount)
        }
    }

    @Test
    fun `detectProfileTier matches Khanh baselines with zero coreDiffCount`() {
        for (tier in YokoffingTier.entries) {
            val state = matchedBaselineState(GuideReferenceRepo.KHANH, tier)
            val detected = detectProfileTier(state)
            assertFalse(detected.isCustom)
            assertEquals(0, detected.evaluation.coreDiffCount)
        }
    }

    @Test
    fun `detectProfileTier flags custom when Safe baseline is modified`() {
        val base = matchedBaselineState(GuideReferenceRepo.YOKOFFING, YokoffingTier.SET_AND_FORGET)
        val modified = base.copy(
            settings = base.settings.copy(
                boolToggles = base.settings.boolToggles + ("blockPage.enabled" to true),
            ),
        )
        val detected = detectProfileTier(modified)
        assertTrue(detected.isCustom)
        assertEquals(YokoffingTier.SET_AND_FORGET, detected.tier)
    }

    @Test
    fun `detectProfileTier ignores selectedYokoffingTier`() {
        val safeState = matchedBaselineState(GuideReferenceRepo.YOKOFFING, YokoffingTier.SET_AND_FORGET)
            .copy(selectedYokoffingTier = YokoffingTier.STRICT)
        val detected = detectProfileTier(safeState)
        assertEquals(YokoffingTier.SET_AND_FORGET, detected.tier)
        assertFalse(detected.isCustom)
    }

    @Test
    fun `profile health reports critical settings separately from loading and refresh failure`() {
        val healthyReport = ProfileHealthReport(score = 100, items = emptyList())
        assertEquals(
            ProfileHealthStatus.LOADING,
            resolveProfileHealthStatus(hasLoaded = false, hasError = false, report = healthyReport),
        )
        assertEquals(
            ProfileHealthStatus.UNAVAILABLE,
            resolveProfileHealthStatus(hasLoaded = true, hasError = true, report = healthyReport),
        )

        val criticalReport = ProfileHealthReport(
            score = 80,
            items = listOf(
                HealthCheckItem(
                    id = "sec_threat_feeds",
                    severity = HealthSeverity.WARNING,
                    titleId = "Mati",
                    titleEn = "Off",
                    messageId = "Msg",
                    messageEn = "Msg",
                ),
            ),
        )
        assertEquals(
            ProfileHealthStatus.NEEDS_ATTENTION,
            resolveProfileHealthStatus(hasLoaded = true, hasError = false, report = criticalReport),
        )

        val nonCriticalReport = ProfileHealthReport(
            score = 88,
            items = listOf(
                HealthCheckItem(
                    id = "daily_blockpage",
                    severity = HealthSeverity.WARNING,
                    titleId = "Block Page",
                    titleEn = "Block Page",
                    messageId = "Msg",
                    messageEn = "Msg",
                ),
            ),
        )
        assertEquals(
            ProfileHealthStatus.NO_CRITICAL_ISSUES,
            resolveProfileHealthStatus(hasLoaded = true, hasError = false, report = nonCriticalReport),
        )
    }

    @Test
    fun `home prioritizes known device problems and otherwise offers a relevant action`() {
        val deviceIssues = listOf(
            DeviceDnsVerificationState.PrivateDnsOff,
            DeviceDnsVerificationState.NotUsingNextDns,
            DeviceDnsVerificationState.ReversedHostname,
            DeviceDnsVerificationState.DifferentProfile(),
        )
        for (device in deviceIssues) {
            assertEquals(
                HomePrimaryAction.SET_UP_PRIVATE_DNS,
                resolveHomePrimaryAction(device, ProfileHealthStatus.NEEDS_ATTENTION),
            )
        }
        assertEquals(
            HomePrimaryAction.REVIEW_PROFILE,
            resolveHomePrimaryAction(DeviceDnsVerificationState.VerifiedActiveProfile, ProfileHealthStatus.NEEDS_ATTENTION),
        )
        assertEquals(
            HomePrimaryAction.RETRY_PROFILE,
            resolveHomePrimaryAction(DeviceDnsVerificationState.VerifiedActiveProfile, ProfileHealthStatus.UNAVAILABLE),
        )
        assertEquals(
            HomePrimaryAction.CHECK_CONNECTION,
            resolveHomePrimaryAction(DeviceDnsVerificationState.CheckFailed, ProfileHealthStatus.NO_CRITICAL_ISSUES),
        )
        assertNull(
            resolveHomePrimaryAction(DeviceDnsVerificationState.Checking, ProfileHealthStatus.LOADING),
        )
        assertNull(
            resolveHomePrimaryAction(DeviceDnsVerificationState.VerifiedActiveProfile, ProfileHealthStatus.NO_CRITICAL_ISSUES),
        )
    }
}
