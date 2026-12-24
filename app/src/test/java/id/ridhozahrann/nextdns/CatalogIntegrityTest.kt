package id.ridhozahrann.nextdns

import id.ridhozahrann.nextdns.data.model.FeatureCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class CatalogIntegrityTest {

    @Test
    fun `bundled features_catalog json parses cleanly with unique keys and safe preset rules`() {
        val candidatePaths = listOf(
            File("src/main/assets/features_catalog.json"),
            File("app/src/main/assets/features_catalog.json"),
        )
        val file = candidatePaths.firstOrNull { it.exists() }
            ?: error("features_catalog.json not found from working directory ${File(".").absolutePath}")

        val catalog = FeatureCatalog.fromJsonString(file.readText())

        assertTrue(catalog.features.isNotEmpty())
        assertTrue(catalog.blocklists.isNotEmpty())
        assertTrue(catalog.natives.isNotEmpty())
        assertTrue(catalog.parentalCategories.isNotEmpty())
        assertTrue(catalog.parentalServices.isNotEmpty())

        val sections = catalog.features.map { it.section }.toSet()
        assertEquals(setOf("security", "privacy", "parentalControl", "settings"), sections)

        // Ensure no duplicate (section, key) pairs
        val sectionKeyPairs = catalog.features.map { "${it.section}:${it.key}" }
        assertEquals(sectionKeyPairs.size, sectionKeyPairs.toSet().size)

        // Safe Preset must not unexpectedly mutate privacy/logging settings
        assertNull(catalog.findFeature("settings", "logs.enabled")?.safePresetValue)
        assertNull(catalog.findFeature("settings", "logs.drop.ip")?.safePresetValue)
        assertNull(catalog.findFeature("settings", "logs.drop.domain")?.safePresetValue)
        assertEquals(false, catalog.findFeature("settings", "blockPage.enabled")?.safePresetValue)
        assertEquals(true, catalog.findFeature("settings", "performance.cacheBoost")?.safePresetValue)

        // Deprecated no-op legacy fields removed; official newly documented keys present
        assertNull(catalog.findFeature("security", "idnHomographs"))
        assertNull(catalog.findFeature("security", "googleSafeBrowsing"))
        assertNull(catalog.findFeature("security", "typosquatting"))
        assertNull(catalog.findFeature("security", "dga"))
        assertTrue(catalog.findFeature("settings", "csam") != null)
        assertTrue(catalog.findFeature("settings", "bav") != null)
        assertTrue(catalog.findFeature("privacy", "rotatingAdDomains") != null)
        assertTrue(catalog.findFeature("security", "newlyActiveDomains") != null)
        assertTrue(catalog.findFeature("security", "algorithmicallyGeneratedDomains") != null)
        assertTrue(catalog.findFeature("security", "highRiskTlds") != null)
        assertTrue(listOf(
            "threatIntelligenceFeeds", "aiThreatDetection", "cryptojacking", "dnsRebinding", "nrd",
            "newlyActiveDomains", "algorithmicallyGeneratedDomains", "ddns", "freeHostingDomains",
            "tunnelingEndpoints", "dataDropServices", "residentialHosting", "untrustedCertificates",
            "dnsPayloadDelivery", "dnsDataExfiltration", "fastFluxNetworks",
            "decentralizedWebGateways", "highRiskTlds", "parking",
        ).all { catalog.findFeature("security", it) != null })
        assertEquals(false, catalog.findFeature("security", "aiThreatDetection")?.isBeta)
        assertEquals(true, catalog.findFeature("security", "dnsPayloadDelivery")?.isBeta)
        assertEquals(true, catalog.findFeature("security", "dnsDataExfiltration")?.isBeta)
        assertEquals(true, catalog.findFeature("security", "fastFluxNetworks")?.isBeta)

        // Ensure English translations exist for every feature
        for (feature in catalog.features) {
            assertTrue("Missing titleEn for ${feature.key}", !feature.titleEn.isNullOrBlank())
            assertTrue("Missing descriptionEn for ${feature.key}", !feature.descriptionEn.isNullOrBlank())
        }

        // Ensure every blocklist provides coverage scope, example domains, and upstream source URL
        for (blocklist in catalog.blocklists) {
            assertTrue("Missing scope for ${blocklist.id}", !blocklist.scope.isNullOrBlank())
            assertTrue("Missing scopeEn for ${blocklist.id}", !blocklist.scopeEn.isNullOrBlank())
            assertTrue("Missing sampleDomains for ${blocklist.id}", blocklist.sampleDomains.isNotEmpty())
            assertTrue("Missing sourceUrl for ${blocklist.id}", !blocklist.sourceUrl.isNullOrBlank())
        }
    }
}
