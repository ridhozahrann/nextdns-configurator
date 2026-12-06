package id.ridhozahrann.nextdns

import id.ridhozahrann.nextdns.data.guide.GuideReferenceRepo
import id.ridhozahrann.nextdns.data.guide.KhanhMarkdownParser
import id.ridhozahrann.nextdns.data.guide.YokoffingBlocklistTierPlan
import id.ridhozahrann.nextdns.data.guide.YokoffingGuideData
import id.ridhozahrann.nextdns.data.guide.YokoffingMarkdownParser
import id.ridhozahrann.nextdns.data.guide.YokoffingTier
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class YokoffingGuideParserTest {

    @Test
    fun `parses bundled yokoffing README fallback accurately`() {
        val candidatePaths = listOf(
            File("src/main/assets/yokoffing_readme_fallback.md"),
            File("app/src/main/assets/yokoffing_readme_fallback.md"),
        )
        val file = candidatePaths.firstOrNull { it.exists() }
            ?: error("yokoffing_readme_fallback.md not found from ${File(".").absolutePath}")

        val guide = YokoffingMarkdownParser.parse(file.readText())

        assertTrue("Expected >= 20 parsed toggles, got ${guide.toggles.size}", guide.toggles.size >= 20)

        fun toggleByApiKey(section: String, apiKey: String) =
            guide.toggles.firstOrNull { it.section == section && it.apiKey == apiKey }

        // Security key recommendations
        assertEquals(true, toggleByApiKey("security", "threatIntelligenceFeeds")?.recommended)
        assertEquals(false, toggleByApiKey("security", "aiThreatDetection")?.recommended)
        assertEquals(false, toggleByApiKey("security", "googleSafeBrowsing")?.recommended)
        val nrd = toggleByApiKey("security", "nrd")
        assertNotNull(nrd)
        assertEquals(true, nrd?.targetValueFor(YokoffingTier.RECOMMENDED))
        assertEquals(false, nrd?.targetValueFor(YokoffingTier.SET_AND_FORGET))
        assertEquals(true, toggleByApiKey("security", "ddns")?.recommended)
        assertEquals(true, toggleByApiKey("security", "dnsRebinding")?.recommended)
        assertEquals(false, toggleByApiKey("security", "cryptojacking")?.recommended)
        assertEquals(true, toggleByApiKey("security", "parking")?.recommended)
        assertEquals(true, toggleByApiKey("settings", "csam")?.recommended)
        assertNull(toggleByApiKey("security", "csam"))
        assertEquals(true, toggleByApiKey("security", "algorithmicallyGeneratedDomains")?.recommended)
        assertEquals(false, toggleByApiKey("security", "newlyActiveDomains")?.recommended)
        assertEquals(false, toggleByApiKey("security", "highRiskTlds")?.recommended)

        // Privacy key recommendations
        assertEquals(true, toggleByApiKey("privacy", "rotatingAdDomains")?.recommended)
        assertEquals(false, toggleByApiKey("privacy", "disguisedTrackers")?.recommended)
        assertEquals(true, toggleByApiKey("privacy", "allowAffiliate")?.recommended)

        // Parental Control
        assertEquals(false, toggleByApiKey("parentalControl", "youtubeRestrictedMode")?.recommended)
        assertEquals(false, toggleByApiKey("parentalControl", "blockBypass")?.recommended)

        // Settings
        assertEquals("ch", guide.recommendedLogLocation)
        assertEquals(false, toggleByApiKey("settings", "blockPage.enabled")?.recommended)
        assertEquals(true, toggleByApiKey("settings", "performance.ecs")?.recommended)
        assertEquals(true, toggleByApiKey("settings", "performance.cacheBoost")?.recommended)
        assertEquals(false, toggleByApiKey("settings", "performance.cnameFlattening")?.recommended)
        assertEquals(true, toggleByApiKey("settings", "bav")?.recommended)
        assertEquals(false, toggleByApiKey("settings", "web3")?.recommended)

        // Blocklist tiers
        assertEquals(
            listOf("hagezi-multi-normal", "oisd"),
            guide.blocklistPlanFor(YokoffingTier.SET_AND_FORGET).recommendedBlocklistIds,
        )
        assertEquals(
            listOf("hagezi-multi-pro"),
            guide.blocklistPlanFor(YokoffingTier.RECOMMENDED).recommendedBlocklistIds,
        )
        assertEquals(
            listOf("hagezi-multi-pro-plus"),
            guide.blocklistPlanFor(YokoffingTier.STRICT).recommendedBlocklistIds,
        )

        // 24 TLDs without leading dot
        assertEquals(24, guide.recommendedTlds.size)
        assertTrue("autos" in guide.recommendedTlds)
        assertTrue("voto" in guide.recommendedTlds)
        assertTrue(guide.recommendedTlds.none { it.startsWith(".") })

        // Native brands
        assertTrue("apple" in guide.recommendedNativeBrands)
        assertTrue("lg" in guide.recommendedNativeBrands)

        // Denylist packs split iCloud Private Relay primary vs extra caution
        assertTrue(guide.denylistPacks.size >= 2)
        val primaryRelay = guide.denylistPacks.first { !it.isCaution }
        assertEquals(listOf("mask.icloud.com"), primaryRelay.domains)
        val extraRelay = guide.denylistPacks.first { it.isCaution }
        assertTrue("apple-relay.cloudflare.com" in extraRelay.domains)

        // Allowlist essential nextdns.io + troubleshooting packs with trade-off consequences
        val nextdnsPack = guide.allowlistPacks.firstOrNull { it.isEssential }
        assertNotNull(nextdnsPack)
        assertEquals(listOf("nextdns.io"), nextdnsPack?.domains)
        assertFalse(nextdnsPack!!.hasTradeoffWarning)
        assertTrue(!nextdnsPack.localizedConsequence(false).isNullOrBlank())
        assertTrue(!nextdnsPack.localizedConsequence(true).isNullOrBlank())

        val paramountPack = guide.allowlistPacks.firstOrNull { it.title.contains("Paramount", ignoreCase = true) }
        assertNotNull(paramountPack)
        assertTrue("summerhamster.com" in paramountPack!!.domains)
        assertTrue("pubads.g.doubleclick.net" in paramountPack.domains)
        assertTrue(paramountPack.hasTradeoffWarning)
        assertTrue(paramountPack.localizedConsequence(false)!!.contains("pubads.g.doubleclick.net"))
        assertTrue(paramountPack.localizedConsequence(true)!!.contains("more ads"))

        val cbsPack = guide.allowlistPacks.firstOrNull { it.title.contains("CBS", ignoreCase = true) }
        assertNotNull(cbsPack)
        assertTrue(cbsPack!!.hasTradeoffWarning)
        assertTrue(cbsPack.localizedConsequence(false)!!.contains("iklan"))
    }

    @Test
    fun `dynamically reflects upstream recommendation flips and brand new GitHub toggles`() {
        val updatedReadme = """
            # Security :police_officer:

            ## Google Safe Browsing
            ![Enabled](https://raw.githubusercontent.com/yokoffing/NextDNS-Config/main/icons/enabled.svg) Enable Google Safe Browsing

            ## Quantum DNS Shield
            > [!TIP]
            > Protects against future quantum spoofing attacks.

            ![Enabled](https://raw.githubusercontent.com/yokoffing/NextDNS-Config/main/icons/enabled.svg) Enable Quantum DNS Shield

            # Settings :gear:

            ## Logs
            **Storage location** → European Union
        """.trimIndent()

        val guide = YokoffingMarkdownParser.parse(updatedReadme)

        val gsb = guide.toggles.first { it.apiKey == "googleSafeBrowsing" }
        assertTrue("Flipped upstream recommendation must be reflected live", gsb.recommended)

        val newItem = guide.toggles.firstOrNull { it.heading == "Quantum DNS Shield" }
        assertNotNull("Brand-new GitHub heading must be surfaced automatically", newItem)
        assertTrue(newItem!!.isNewFromGitHub)
        assertTrue(newItem.recommended)
        assertTrue(newItem.rationale.contains("quantum spoofing", ignoreCase = true))

        // Without live API key it stays web-only; once NextDNS exposes key it resolves automatically
        assertNull(newItem.resolveApiKey(setOf("threatIntelligenceFeeds", "nrd")))
        assertEquals(
            "quantumDnsShield",
            newItem.resolveApiKey(setOf("threatIntelligenceFeeds", "quantumDnsShield")),
        )
        // Excluded keys must never be hijacked by dynamic/unmapped headings
        assertNull(
            newItem.resolveApiKey(
                liveSectionBooleanKeys = setOf("quantumDnsShield"),
                excludedKeys = setOf("quantumDnsShield"),
            ),
        )

        // Log location updated dynamically
        assertEquals("eu", guide.recommendedLogLocation)
    }

    @Test
    fun `parses bundled khanh0209q README fallback accurately including Split rows`() {
        val candidatePaths = listOf(
            File("src/main/assets/khanh_readme_fallback.md"),
            File("app/src/main/assets/khanh_readme_fallback.md"),
        )
        val file = candidatePaths.firstOrNull { it.exists() }
            ?: error("khanh_readme_fallback.md not found from ${File(".").absolutePath}")

        val guide = KhanhMarkdownParser.parse(file.readText())
        assertEquals(GuideReferenceRepo.KHANH, guide.repo)
        assertEquals(GuideReferenceRepo.KHANH.repoUrl, guide.repoUrl)
        assertTrue("Expected >= 25 toggles in khanh guide, got ${guide.toggles.size}", guide.toggles.size >= 25)

        fun toggleByApiKey(section: String, apiKey: String) =
            guide.toggles.firstOrNull { it.section == section && it.apiKey == apiKey }

        // Security ON/OFF
        assertEquals(true, toggleByApiKey("security", "threatIntelligenceFeeds")?.recommended)
        assertEquals(false, toggleByApiKey("security", "googleSafeBrowsing")?.recommended)
        assertEquals(false, toggleByApiKey("security", "nrd")?.recommended)
        assertEquals(false, toggleByApiKey("security", "newlyActiveDomains")?.recommended)
        assertEquals(true, toggleByApiKey("security", "algorithmicallyGeneratedDomains")?.recommended)
        assertEquals(true, toggleByApiKey("security", "untrustedCertificates")?.recommended)
        assertEquals(false, toggleByApiKey("security", "dnsPayloadDelivery")?.recommended)
        assertEquals(true, toggleByApiKey("security", "cryptojacking")?.recommended)
        assertEquals(true, toggleByApiKey("security", "parking")?.recommended)

        // Split rows across 3 tiers (Phone & Laptop / Home & PC / Office)
        val aiThreat = toggleByApiKey("security", "aiThreatDetection")
        assertNotNull(aiThreat)
        assertEquals(false, aiThreat?.targetValueFor(YokoffingTier.SET_AND_FORGET))
        assertEquals(false, aiThreat?.targetValueFor(YokoffingTier.RECOMMENDED))
        assertEquals(true, aiThreat?.targetValueFor(YokoffingTier.STRICT))
        assertTrue(aiThreat!!.rationaleEn!!.contains("Office"))
        assertTrue(aiThreat.rationaleEn!!.contains("Trade-off"))
        assertFalse(aiThreat.rationaleEn!!.endsWith("..."))
        assertTrue(aiThreat.rationale.contains("Kantor"))

        val rebinding = toggleByApiKey("security", "dnsRebinding")
        assertNotNull(rebinding)
        assertEquals(false, rebinding?.targetValueFor(YokoffingTier.SET_AND_FORGET))
        assertEquals(true, rebinding?.targetValueFor(YokoffingTier.RECOMMENDED))
        assertEquals(true, rebinding?.targetValueFor(YokoffingTier.STRICT))

        // Privacy
        assertEquals(true, toggleByApiKey("privacy", "rotatingAdDomains")?.recommended)
        assertEquals(false, toggleByApiKey("privacy", "disguisedTrackers")?.recommended)
        assertEquals(true, toggleByApiKey("privacy", "allowAffiliate")?.recommended)

        // Settings + inline log sub-settings (Log client IP ON -> drop.ip=false, Log domains ON -> drop.domain=false, Retention 1 week)
        assertEquals(true, toggleByApiKey("settings", "logs.enabled")?.recommended)
        assertEquals(false, toggleByApiKey("settings", "logs.drop.ip")?.recommended)
        assertEquals(false, toggleByApiKey("settings", "logs.drop.domain")?.recommended)
        assertEquals(604800, guide.recommendedLogRetention)
        val ecs = toggleByApiKey("settings", "performance.ecs")
        assertEquals(false, ecs?.recommended)
        assertTrue(ecs!!.rationaleEn!!.contains("test.nextdns.io"))
        assertFalse(ecs.rationaleEn!!.contains("*"))
        assertTrue(ecs.rationale != ecs.rationaleEn)

        val cacheBoost = toggleByApiKey("settings", "performance.cacheBoost")
        assertNotNull(cacheBoost)
        assertEquals(true, cacheBoost?.targetValueFor(YokoffingTier.SET_AND_FORGET))
        assertEquals(false, cacheBoost?.targetValueFor(YokoffingTier.RECOMMENDED))
        assertEquals(false, cacheBoost?.targetValueFor(YokoffingTier.STRICT))
        assertTrue(cacheBoost!!.rationaleEn!!.contains("recommended for accuracy"))
        assertFalse(cacheBoost.rationaleEn!!.endsWith("..."))
        assertTrue(cacheBoost.rationale.contains("HP") || cacheBoost.rationale.contains("baterai"))

        assertEquals(false, toggleByApiKey("settings", "bav")?.recommended)
        assertEquals(true, toggleByApiKey("settings", "csam")?.recommended)

        // Parental Control Split Categories
        assertEquals(listOf("gambling"), guide.parentalCategoriesFor(YokoffingTier.SET_AND_FORGET))
        assertEquals(listOf("gambling"), guide.parentalCategoriesFor(YokoffingTier.RECOMMENDED))
        assertEquals(listOf("porn", "gambling", "dating", "piracy"), guide.parentalCategoriesFor(YokoffingTier.STRICT))

        // Blocklists (including explicitly omitted adguard-dns-filter) & log location & essential allowlist
        val safePlan = guide.blocklistPlanFor(YokoffingTier.SET_AND_FORGET)
        assertEquals(listOf("hagezi-multi-normal", "oisd"), safePlan.recommendedBlocklistIds)
        assertTrue("adguard-dns-filter" in safePlan.omittedBlocklistIds)
        assertNull(safePlan.suggestedRegionalBlocklistId)
        assertTrue(!safePlan.regionalNoteEn.isNullOrBlank() && !safePlan.regionalNote.isNullOrBlank())
        assertTrue(guide.clearNativeTrackingWhenApplying)
        assertTrue(guide.clearParentalServicesWhenApplying)
        assertTrue(!rebinding?.crossGuideNote.isNullOrBlank() && !rebinding?.crossGuideNoteEn.isNullOrBlank())
        assertEquals(
            listOf("hagezi-multi-normal", "oisd"),
            guide.blocklistPlanFor(YokoffingTier.STRICT).recommendedBlocklistIds,
        )
        assertEquals("ch", guide.recommendedLogLocation)
        assertTrue(guide.recommendedTlds.isEmpty())
        assertEquals(1, guide.allowlistPacks.size)
        assertTrue(guide.allowlistPacks.any { it.isEssential && it.domains == listOf("nextdns.io") })

        // Future dynamic GitHub row detection
        val dynamicDoc = """
            <h2>1. Security</h2>
            | Feature | State | Why I chose this |
            | :--- | :---: | :--- |
            | **Quantum Shield** <sup><code>NEW</code></sup> | <code>🟢&nbsp;ON</code> | Protects against quantum spoofing. |
        """.trimIndent()
        val parsedDyn = KhanhMarkdownParser.parse(dynamicDoc)
        val dynItem = parsedDyn.toggles.firstOrNull { it.heading == "Quantum Shield" }
        assertNotNull(dynItem)
        assertTrue(dynItem!!.isNewFromGitHub)
        assertEquals("quantumShield", dynItem.resolveApiKey(setOf("quantumShield")))

        // State words containing "ON" as a substring ("Optional", "None") must not misparse as ON
        val wordBoundaryDoc = """
            <h2>1. Security</h2>
            | Feature | State | Why I chose this |
            | :--- | :---: | :--- |
            | **Some Future Optional Toggle** | Optional | User preference. |
            | **Some Unset Future Toggle** | None | Not applicable. |
        """.trimIndent()
        val parsedBoundary = KhanhMarkdownParser.parse(wordBoundaryDoc)
        assertTrue(parsedBoundary.toggles.none { it.heading.contains("Optional Toggle") })
        assertTrue(parsedBoundary.toggles.none { it.heading.contains("Unset Future Toggle") })
    }

    @Test
    fun `builds concise bundled preset summaries for yokoffing in ID and EN`() {
        val candidatePaths = listOf(
            File("src/main/assets/yokoffing_readme_fallback.md"),
            File("app/src/main/assets/yokoffing_readme_fallback.md"),
        )
        val file = candidatePaths.firstOrNull { it.exists() }
            ?: error("yokoffing_readme_fallback.md not found")
        val guide = YokoffingMarkdownParser.parse(file.readText())

        val safeId = guide.presetSummaryFor(YokoffingTier.SET_AND_FORGET, isEnglish = false)
        assertEquals("HaGeZi Normal + OISD", safeId.techHighlights)
        val safeEn = guide.presetSummaryFor(YokoffingTier.SET_AND_FORGET, isEnglish = true)
        assertEquals("HaGeZi Normal + OISD", safeEn.techHighlights)

        val recId = guide.presetSummaryFor(YokoffingTier.RECOMMENDED, isEnglish = false)
        assertEquals("HaGeZi Pro + NRD", recId.techHighlights)
        val recEn = guide.presetSummaryFor(YokoffingTier.RECOMMENDED, isEnglish = true)
        assertEquals("HaGeZi Pro + NRD", recEn.techHighlights)

        val strictId = guide.presetSummaryFor(YokoffingTier.STRICT, isEnglish = false)
        assertEquals("HaGeZi Pro++ + NRD + 24 TLD", strictId.techHighlights)
        val strictEn = guide.presetSummaryFor(YokoffingTier.STRICT, isEnglish = true)
        assertEquals("HaGeZi Pro++ + NRD + 24 TLDs", strictEn.techHighlights)

        for (tier in YokoffingTier.entries) {
            for (isEn in listOf(false, true)) {
                val summary = guide.presetSummaryFor(tier, isEnglish = isEn)
                assertTrue(summary.roleSummary.isNotBlank())
                val combined = "${summary.techHighlights} · ${summary.roleSummary}"
                assertTrue(
                    "Expected combined length < 95 for $tier (isEn=$isEn), got ${combined.length}: $combined",
                    combined.length < 95,
                )
            }
        }
    }

    @Test
    fun `builds concise bundled preset summaries for khanh in ID and EN`() {
        val candidatePaths = listOf(
            File("src/main/assets/khanh_readme_fallback.md"),
            File("app/src/main/assets/khanh_readme_fallback.md"),
        )
        val file = candidatePaths.firstOrNull { it.exists() }
            ?: error("khanh_readme_fallback.md not found")
        val guide = KhanhMarkdownParser.parse(file.readText())

        val safeId = guide.presetSummaryFor(YokoffingTier.SET_AND_FORGET, isEnglish = false)
        assertEquals("HaGeZi Normal + OISD + Cache Boost", safeId.techHighlights)

        val recId = guide.presetSummaryFor(YokoffingTier.RECOMMENDED, isEnglish = false)
        assertEquals("HaGeZi Normal + OISD + DNS Rebinding", recId.techHighlights)

        val strictId = guide.presetSummaryFor(YokoffingTier.STRICT, isEnglish = false)
        assertEquals("HaGeZi Normal + OISD + AI Threat + DNS Rebinding", strictId.techHighlights)

        for (tier in YokoffingTier.entries) {
            for (isEn in listOf(false, true)) {
                val summary = guide.presetSummaryFor(tier, isEnglish = isEn)
                assertTrue(summary.roleSummary.isNotBlank())
                val combined = "${summary.techHighlights} · ${summary.roleSummary}"
                assertTrue(
                    "Expected combined length < 95 for khanh $tier (isEn=$isEn), got ${combined.length}: $combined",
                    combined.length < 95,
                )
            }
        }
    }

    @Test
    fun `presetSummaryFor reflects dynamic GitHub sync updates`() {
        val yokoffingPath = listOf(
            File("src/main/assets/yokoffing_readme_fallback.md"),
            File("app/src/main/assets/yokoffing_readme_fallback.md"),
        ).first { it.exists() }
        val yokoffingGuide = YokoffingMarkdownParser.parse(yokoffingPath.readText())

        val updatedTiers = yokoffingGuide.blocklistTiers.toMutableMap().apply {
            put(
                YokoffingTier.SET_AND_FORGET,
                YokoffingBlocklistTierPlan(
                    tier = YokoffingTier.SET_AND_FORGET,
                    recommendedBlocklistIds = listOf("hagezi-multi-normal", "custom-shield-list"),
                    rationale = "Updated",
                ),
            )
        }
        val updatedToggles = yokoffingGuide.toggles.map { item ->
            if (item.apiKey == "nrd") item.copy(setAndForgetOverride = true) else item
        }
        val updatedTlds = (1..30).map { "tld$it" }
        val modifiedYokoffing: YokoffingGuideData = yokoffingGuide.copy(
            blocklistTiers = updatedTiers,
            toggles = updatedToggles,
            recommendedTlds = updatedTlds,
        )

        assertEquals(
            "HaGeZi Normal + Custom Shield List + NRD",
            modifiedYokoffing.presetSummaryFor(YokoffingTier.SET_AND_FORGET, isEnglish = false).techHighlights,
        )
        assertEquals(
            "HaGeZi Pro++ + NRD + 30 TLD",
            modifiedYokoffing.presetSummaryFor(YokoffingTier.STRICT, isEnglish = false).techHighlights,
        )
        assertEquals(
            "HaGeZi Pro++ + NRD + 30 TLDs",
            modifiedYokoffing.presetSummaryFor(YokoffingTier.STRICT, isEnglish = true).techHighlights,
        )

        val khanhPath = listOf(
            File("src/main/assets/khanh_readme_fallback.md"),
            File("app/src/main/assets/khanh_readme_fallback.md"),
        ).first { it.exists() }
        val khanhGuide = KhanhMarkdownParser.parse(khanhPath.readText())
        val khanhWithoutCacheBoost = khanhGuide.copy(
            toggles = khanhGuide.toggles.map { item ->
                if (item.apiKey == "performance.cacheBoost") {
                    item.copy(recommended = false, setAndForgetOverride = false)
                } else {
                    item
                }
            },
        )
        assertEquals(
            "HaGeZi Normal + OISD",
            khanhWithoutCacheBoost.presetSummaryFor(YokoffingTier.SET_AND_FORGET, isEnglish = true).techHighlights,
        )
    }
}
