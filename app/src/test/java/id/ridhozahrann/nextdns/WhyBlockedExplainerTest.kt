package id.ridhozahrann.nextdns

import id.ridhozahrann.nextdns.data.model.CatalogOption
import id.ridhozahrann.nextdns.data.model.DnsLogEntry
import id.ridhozahrann.nextdns.data.model.DomainRule
import id.ridhozahrann.nextdns.data.model.FeatureCatalog
import id.ridhozahrann.nextdns.data.model.FeatureMetadata
import id.ridhozahrann.nextdns.data.model.LogReason
import id.ridhozahrann.nextdns.data.model.RiskLevel
import id.ridhozahrann.nextdns.ui.components.BlockReasonCategory
import id.ridhozahrann.nextdns.ui.components.buildDomainBlockExplanation
import id.ridhozahrann.nextdns.ui.components.extractRootDomain
import id.ridhozahrann.nextdns.ui.components.findRelatedAllowlistRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WhyBlockedExplainerTest {

    @Test
    fun `related Allowlist rule prefers exact entry even when paused`() {
        val exact = DomainRule("ads.example.com", active = false)
        val root = DomainRule("example.com", active = true)
        val entry = DnsLogEntry("ADS.EXAMPLE.COM.", "blocked", null, root = "example.com")
        val rules = mapOf(exact.id to exact, root.id to root)

        assertEquals(exact, findRelatedAllowlistRule(entry, rules))
        assertEquals(root, findRelatedAllowlistRule(entry, rules - exact.id))
        assertNull(findRelatedAllowlistRule(entry.copy(root = "unrelated.com"), mapOf("unrelated.com" to DomainRule("unrelated.com", true))))
    }

    @Test
    fun `related Allowlist rule matches the closest intermediate parent`() {
        val parent = DomainRule("cdn.example.com", active = false)
        val root = DomainRule("example.com", active = true)
        val entry = DnsLogEntry("media.cdn.example.com", "blocked", null, root = "example.com")
        assertEquals(parent, findRelatedAllowlistRule(entry, mapOf(parent.id to parent, root.id to root)))
        assertNull(findRelatedAllowlistRule(entry, mapOf("otherexample.com" to DomainRule("otherexample.com", true))))
    }

    @Test
    fun `extractRootDomain extracts registrable root across standard and two-part suffixes`() {
        assertEquals("example.com", extractRootDomain("ads.sub.example.com"))
        assertEquals("google-analytics.com", extractRootDomain("ssl.google-analytics.com."))
        assertEquals("shop.co.id", extractRootDomain("track.promo.shop.co.id"))
        assertEquals("news.co.uk", extractRootDomain("cdn.news.co.uk"))
        assertNull(extractRootDomain("example.com"))
        assertNull(extractRootDomain("shop.co.id"))
        assertNull(extractRootDomain("192.168.1.1"))
    }

    @Test
    fun `extractRootDomain honors explicit API root field when distinct`() {
        assertEquals("custom-root.net", extractRootDomain("deep.sub.custom-root.net", apiRoot = "custom-root.net"))
        assertNull(extractRootDomain("custom-root.net", apiRoot = "custom-root.net"))
    }

    @Test
    fun `buildDomainBlockExplanation categorizes blocklist native security parental and denylist reasons`() {
        val catalog = FeatureCatalog(
            version = "1.0.0",
            features = listOf(
                FeatureMetadata(
                    key = "threatIntelligenceFeeds",
                    section = "security",
                    title = "Threat Intelligence",
                    titleEn = "Threat Intelligence Feeds",
                    description = "Blokir domain berbahaya",
                    descriptionEn = "Real-time malicious domain feed.",
                    impact = "Aman",
                    impactEn = "Low breakage",
                    riskLevel = RiskLevel.SAFE,
                    isSimple = true,
                    isBeta = false,
                    confirmOnEnable = false,
                    confirmOnDisable = false,
                    confirmMessage = null,
                    safePresetValue = true,
                ),
            ),
            blocklists = listOf(
                CatalogOption(
                    id = "oisd",
                    name = "OISD",
                    nameEn = "OISD",
                    description = "Daftar umum",
                    descriptionEn = "Balanced ad & tracker list.",
                    impact = "Rendah",
                    impactEn = "Very low breakage",
                ),
            ),
            natives = listOf(
                CatalogOption(
                    id = "xiaomi",
                    name = "Xiaomi",
                    description = "Telemetri MIUI",
                    descriptionEn = "Blocks Xiaomi device telemetry.",
                ),
            ),
            parentalCategories = listOf(
                CatalogOption(
                    id = "social-networks",
                    name = "Social Networks",
                    descriptionEn = "Blocks major social platforms.",
                ),
            ),
            parentalServices = emptyList(),
        )

        val entry = DnsLogEntry(
            domain = "metrics.ads.example.com",
            status = "blocked",
            timestamp = "2026-12-10T10:00:00Z",
            reasonDetails = listOf(
                LogReason(id = "blocklist:oisd", name = "OISD"),
                LogReason(id = "native:xiaomi", name = "Xiaomi"),
                LogReason(id = "security:threatIntelligenceFeeds", name = "Threat Intelligence Feeds"),
                LogReason(id = "category:social-networks", name = "Social Networks"),
                LogReason(id = "denylist", name = "Denylist"),
                LogReason(id = "custom:unknown-filter", name = "Custom Filter"),
            ),
        )

        val explanation = buildDomainBlockExplanation(entry, catalog, isEnglish = true)
        assertEquals("metrics.ads.example.com", explanation.exactDomain)
        assertEquals("example.com", explanation.rootDomain)
        assertEquals(6, explanation.reasons.size)

        assertEquals(BlockReasonCategory.BLOCKLIST, explanation.reasons[0].category)
        assertTrue(explanation.reasons[0].explanation.orEmpty().contains("Balanced ad"))

        assertEquals(BlockReasonCategory.NATIVE_TRACKER, explanation.reasons[1].category)
        assertEquals(BlockReasonCategory.SECURITY, explanation.reasons[2].category)
        assertEquals(BlockReasonCategory.PARENTAL, explanation.reasons[3].category)
        assertEquals(BlockReasonCategory.DENYLIST, explanation.reasons[4].category)
        assertEquals(BlockReasonCategory.RULE, explanation.reasons[5].category)
    }
}
