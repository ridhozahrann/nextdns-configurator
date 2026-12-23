package id.ridhozahrann.nextdns

import id.ridhozahrann.nextdns.data.guide.GuideReferenceRepo
import id.ridhozahrann.nextdns.data.guide.KhanhMarkdownParser
import id.ridhozahrann.nextdns.data.guide.YokoffingGuideData
import id.ridhozahrann.nextdns.data.guide.YokoffingMarkdownParser
import id.ridhozahrann.nextdns.data.guide.YokoffingTier
import id.ridhozahrann.nextdns.data.model.ParentalControlConfig
import id.ridhozahrann.nextdns.data.model.PrivacyConfig
import id.ridhozahrann.nextdns.data.model.SecurityConfig
import id.ridhozahrann.nextdns.data.model.SettingsConfig
import id.ridhozahrann.nextdns.ui.screens.GuideEvaluationSummary
import id.ridhozahrann.nextdns.ui.screens.evaluateGuideProfile
import id.ridhozahrann.nextdns.ui.state.AppUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class GuideProfileEvaluatorTest {

    @Test
    fun `retired security toggle is not actionable even when present in a guide and API response`() {
        val guide = loadBundledGuide(GuideReferenceRepo.YOKOFFING)
        val state = AppUiState(
            yokoffingGuide = guide,
            security = SecurityConfig(boolToggles = mapOf("googleSafeBrowsing" to false)),
        )
        val evaluation = evaluateGuideProfile(state, YokoffingTier.SET_AND_FORGET)
        assertFalse(evaluation.evaluatedToggles.single { it.item.apiKey == "googleSafeBrowsing" }.isSupportedByApi)
        assertFalse(state.security.unknownBooleanKeys(emptySet()).contains("googleSafeBrowsing"))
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

    private fun assertInvariants(summary: GuideEvaluationSummary) {
        assertEquals(summary.totalDiffCount == 0, summary.notMatchedItemCount == 0)
        assertEquals(
            summary.notMatchedItemCount == 0,
            summary.matchedCheckCount == summary.totalCheckCount,
        )
        assertEquals(
            summary.totalCheckCount - summary.notMatchedItemCount,
            summary.matchedCheckCount,
        )
    }

    @Test
    fun `different managed blocklist appears in notMatchedItemCount`() {
        val base = matchedBaselineState(GuideReferenceRepo.KHANH, YokoffingTier.SET_AND_FORGET)
        val mutated = base.copy(
            privacy = base.privacy.copy(
                activeBlocklistIds = setOf("hagezi-multi-pro"),
            ),
        )

        val summary = evaluateGuideProfile(mutated, YokoffingTier.SET_AND_FORGET)

        assertFalse(summary.isBlocklistMatched)
        assertEquals(listOf("hagezi-multi-normal", "oisd"), summary.missingBlocklists)
        assertEquals(listOf("hagezi-multi-pro"), summary.extraManagedBlocklists)
        assertEquals(0, summary.toggleDiffCount)
        assertEquals(1, summary.notMatchedItemCount)
        assertEquals(3, summary.totalDiffCount)
        assertEquals(summary.totalCheckCount - 1, summary.matchedCheckCount)
        assertInvariants(summary)
    }

    @Test
    fun `additional regional or custom blocklist does not mark Not matched`() {
        val base = matchedBaselineState(GuideReferenceRepo.KHANH, YokoffingTier.SET_AND_FORGET)
        val mutated = base.copy(
            privacy = base.privacy.copy(
                activeBlocklistIds = base.privacy.activeBlocklistIds + setOf("abpindo", "stevenblack"),
            ),
        )

        val summary = evaluateGuideProfile(mutated, YokoffingTier.SET_AND_FORGET)

        assertTrue(summary.isBlocklistMatched)
        assertTrue(summary.missingBlocklists.isEmpty())
        assertTrue(summary.extraManagedBlocklists.isEmpty())
        assertEquals(0, summary.notMatchedItemCount)
        assertEquals(0, summary.totalDiffCount)
        assertEquals(summary.totalCheckCount, summary.matchedCheckCount)
        assertInvariants(summary)
    }

    @Test
    fun `omitted blocklist adguard-dns-filter on Khanh triggers Not matched`() {
        val base = matchedBaselineState(GuideReferenceRepo.KHANH, YokoffingTier.SET_AND_FORGET)
        val mutated = base.copy(
            privacy = base.privacy.copy(
                activeBlocklistIds = base.privacy.activeBlocklistIds + "adguard-dns-filter",
            ),
        )

        val summary = evaluateGuideProfile(mutated, YokoffingTier.SET_AND_FORGET)

        assertFalse(summary.isBlocklistMatched)
        assertEquals(listOf("adguard-dns-filter"), summary.extraManagedBlocklists)
        assertEquals(1, summary.notMatchedItemCount)
        assertEquals(1, summary.totalDiffCount)
        assertInvariants(summary)
    }

    @Test
    fun `yokoffing high-risk TLDs depend strictly on selected preset tier`() {
        // Aman (Set & Forget) -> TLDs are optional; 0 blocked TLDs is still Matched
        val safeZeroTlds = matchedBaselineState(
            repo = GuideReferenceRepo.YOKOFFING,
            tier = YokoffingTier.SET_AND_FORGET,
            includeStrictTlds = false,
        )
        val safeSummary = evaluateGuideProfile(safeZeroTlds, YokoffingTier.SET_AND_FORGET)
        assertFalse(safeSummary.requiresTldPack)
        assertTrue(safeSummary.isRequiredTldPackMatched)
        assertTrue(safeSummary.missingRequiredTlds.isEmpty())
        assertEquals(0, safeSummary.notMatchedItemCount)
        assertEquals(0, safeSummary.totalDiffCount)
        assertInvariants(safeSummary)

        // Disarankan (Balanced PRO) -> TLDs remain optional; 0 blocked TLDs is still Matched
        val recZeroTlds = matchedBaselineState(
            repo = GuideReferenceRepo.YOKOFFING,
            tier = YokoffingTier.RECOMMENDED,
            includeStrictTlds = false,
        )
        val recSummary = evaluateGuideProfile(recZeroTlds, YokoffingTier.RECOMMENDED)
        assertFalse(recSummary.requiresTldPack)
        assertTrue(recSummary.isRequiredTldPackMatched)
        assertEquals(0, recSummary.notMatchedItemCount)
        assertEquals(0, recSummary.totalDiffCount)
        assertInvariants(recSummary)

        // Ketat (PRO++) with 0 blocked TLDs -> Required & appears in Not matched
        val strictZeroTlds = matchedBaselineState(
            repo = GuideReferenceRepo.YOKOFFING,
            tier = YokoffingTier.STRICT,
            includeStrictTlds = false,
        )
        val strictMissingSummary = evaluateGuideProfile(strictZeroTlds, YokoffingTier.STRICT)
        assertTrue(strictMissingSummary.requiresTldPack)
        assertFalse(strictMissingSummary.isRequiredTldPackMatched)
        assertEquals(24, strictMissingSummary.missingRequiredTlds.size)
        assertEquals(1, strictMissingSummary.notMatchedItemCount)
        assertEquals(1, strictMissingSummary.totalDiffCount)
        assertEquals(strictMissingSummary.totalCheckCount - 1, strictMissingSummary.matchedCheckCount)
        assertInvariants(strictMissingSummary)

        // Ketat (PRO++) with all 24 TLDs blocked -> Matched
        val strictAllTlds = matchedBaselineState(
            repo = GuideReferenceRepo.YOKOFFING,
            tier = YokoffingTier.STRICT,
            includeStrictTlds = true,
        )
        val strictMatchedSummary = evaluateGuideProfile(strictAllTlds, YokoffingTier.STRICT)
        assertTrue(strictMatchedSummary.requiresTldPack)
        assertTrue(strictMatchedSummary.isRequiredTldPackMatched)
        assertTrue(strictMatchedSummary.missingRequiredTlds.isEmpty())
        assertEquals(0, strictMatchedSummary.notMatchedItemCount)
        assertEquals(0, strictMatchedSummary.totalDiffCount)
        assertEquals(strictMatchedSummary.totalCheckCount, strictMatchedSummary.matchedCheckCount)
        assertInvariants(strictMatchedSummary)
    }

    @Test
    fun `log location, extra managed parental category, and khanh extra protections appear in Not matched`() {
        val base = matchedBaselineState(GuideReferenceRepo.KHANH, YokoffingTier.SET_AND_FORGET)

        // 1) Wrong log location ("us" instead of "ch")
        val wrongLog = base.copy(settings = base.settings.copy(logLocation = "us"))
        val logSummary = evaluateGuideProfile(wrongLog, YokoffingTier.SET_AND_FORGET)
        assertFalse(logSummary.isLogLocationMatched)
        assertEquals("ch", logSummary.targetLogLocation)
        assertEquals(1, logSummary.notMatchedItemCount)
        assertInvariants(logSummary)

        // 2) Extra managed parental category ("porn" enabled when HP preset expects only "gambling")
        val extraCat = base.copy(
            parentalControl = base.parentalControl.copy(
                categories = base.parentalControl.categories + ("porn" to true),
            ),
        )
        val catSummary = evaluateGuideProfile(extraCat, YokoffingTier.SET_AND_FORGET)
        assertFalse(catSummary.isParentalCategoriesMatched)
        assertEquals(listOf("porn"), catSummary.extraManagedParentalCategories)
        assertEquals(1, catSummary.notMatchedItemCount)
        assertInvariants(catSummary)

        // 3) Extra native tracker ("apple") active on Khanh guide
        val extraNative = base.copy(
            privacy = base.privacy.copy(activeNativeIds = setOf("apple")),
        )
        val nativeSummary = evaluateGuideProfile(extraNative, YokoffingTier.SET_AND_FORGET)
        assertFalse(nativeSummary.isGuideExtrasMatched)
        assertEquals(listOf("apple"), nativeSummary.extraGuideNativeIds)
        assertEquals(1, nativeSummary.notMatchedItemCount)
        assertInvariants(nativeSummary)
    }
}
