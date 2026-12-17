package id.ridhozahrann.nextdns

import id.ridhozahrann.nextdns.data.guide.GuideReferenceRepo
import id.ridhozahrann.nextdns.data.guide.KhanhMarkdownParser
import id.ridhozahrann.nextdns.data.guide.YokoffingGuideData
import id.ridhozahrann.nextdns.data.guide.YokoffingMarkdownParser
import id.ridhozahrann.nextdns.data.guide.YokoffingTier
import id.ridhozahrann.nextdns.data.model.DeviceDnsVerificationState
import id.ridhozahrann.nextdns.data.model.HealthCheckItem
import id.ridhozahrann.nextdns.data.model.HealthSeverity
import id.ridhozahrann.nextdns.data.model.ParentalControlConfig
import id.ridhozahrann.nextdns.data.model.PrivacyConfig
import id.ridhozahrann.nextdns.data.model.ProfileHealthReport
import id.ridhozahrann.nextdns.data.model.SecurityConfig
import id.ridhozahrann.nextdns.data.model.SettingsConfig
import id.ridhozahrann.nextdns.ui.screens.OverallProtectionStatus
import id.ridhozahrann.nextdns.ui.screens.detectProfileTier
import id.ridhozahrann.nextdns.ui.screens.resolveOverallProtectionStatus
import id.ridhozahrann.nextdns.ui.state.AppUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class HomeProtectionStatusTest {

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
    fun `resolveOverallProtectionStatus enforces device and critical health rules`() {
        val healthyReport = ProfileHealthReport(score = 100, items = emptyList())
        assertEquals(
            OverallProtectionStatus.PROTECTED,
            resolveOverallProtectionStatus(DeviceDnsVerificationState.VerifiedActiveProfile, healthyReport),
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
            OverallProtectionStatus.NEEDS_ATTENTION,
            resolveOverallProtectionStatus(DeviceDnsVerificationState.VerifiedActiveProfile, criticalReport),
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
            OverallProtectionStatus.PROTECTED,
            resolveOverallProtectionStatus(DeviceDnsVerificationState.VerifiedActiveProfile, nonCriticalReport),
        )

        assertEquals(
            OverallProtectionStatus.NOT_ACTIVE_ON_DEVICE,
            resolveOverallProtectionStatus(DeviceDnsVerificationState.PrivateDnsOff, healthyReport),
        )
        assertEquals(
            OverallProtectionStatus.NOT_ACTIVE_ON_DEVICE,
            resolveOverallProtectionStatus(DeviceDnsVerificationState.DifferentProfile(), healthyReport),
        )
        assertEquals(
            OverallProtectionStatus.UNVERIFIED,
            resolveOverallProtectionStatus(DeviceDnsVerificationState.Unverified, healthyReport),
        )
        assertEquals(
            OverallProtectionStatus.UNVERIFIED,
            resolveOverallProtectionStatus(DeviceDnsVerificationState.CheckFailed, healthyReport),
        )
        assertEquals(
            OverallProtectionStatus.CHECKING,
            resolveOverallProtectionStatus(DeviceDnsVerificationState.Checking, healthyReport),
        )
    }
}
