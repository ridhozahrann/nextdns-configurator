package id.ridhozahrann.nextdns

import id.ridhozahrann.nextdns.core.health.ProfileHealthAuditor
import id.ridhozahrann.nextdns.core.util.AndroidPrivateDnsStatus
import id.ridhozahrann.nextdns.data.model.DeviceDnsVerificationState
import id.ridhozahrann.nextdns.data.model.DnsConnectionTestResult
import id.ridhozahrann.nextdns.data.model.DomainListType
import id.ridhozahrann.nextdns.data.model.DomainRule
import id.ridhozahrann.nextdns.data.guide.YokoffingDomainPack
import id.ridhozahrann.nextdns.data.model.DomainSafetyLevel
import id.ridhozahrann.nextdns.data.model.HealthFixAction
import id.ridhozahrann.nextdns.data.model.HealthSeverity
import id.ridhozahrann.nextdns.data.model.NextDnsProfile
import id.ridhozahrann.nextdns.data.model.ParentalControlConfig
import id.ridhozahrann.nextdns.data.model.PrivacyConfig
import id.ridhozahrann.nextdns.data.model.SecurityConfig
import id.ridhozahrann.nextdns.data.model.SettingsConfig
import id.ridhozahrann.nextdns.data.model.resolveDeviceDnsVerificationState
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ProfileHealthAuditorTest {

    @Test
    fun `custom mode checks real risks without enforcing a community guide`() {
        val report = ProfileHealthAuditor.audit(
            security = SecurityConfig(boolToggles = mapOf("threatIntelligenceFeeds" to true, "dnsRebinding" to false)),
            privacy = PrivacyConfig(activeBlocklistIds = setOf("oisd"), activeNativeIds = setOf("apple")),
            parentalControl = ParentalControlConfig(),
            settings = SettingsConfig(boolToggles = mapOf("csam" to true)),
            denylist = listOf(DomainRule("whatsapp.com", active = true)),
            allowlist = emptyList(),
            guideRepo = null,
        )
        assertTrue(report.items.any { it.id == "list_critical_blocked" })
        assertFalse(report.items.any { it.id in setOf("sec_rebinding", "perf_cacheboost", "perf_ecs", "kh_legacy_extras") })
    }

    @Test
    fun `optimal safe profile receives score 100 and zero warnings`() {
        val report = ProfileHealthAuditor.audit(
            security = SecurityConfig(
                boolToggles = mapOf(
                    "threatIntelligenceFeeds" to true,
                    "csam" to true,
                    "dnsRebinding" to true,
                    "nrd" to false,
                ),
            ),
            privacy = PrivacyConfig(
                boolToggles = mapOf("disguisedTrackers" to false),
                activeBlocklistIds = setOf("hagezi-multi-normal", "oisd"),
            ),
            parentalControl = ParentalControlConfig(
                boolToggles = mapOf("blockBypass" to false),
            ),
            settings = SettingsConfig(
                boolToggles = mapOf(
                    "blockPage.enabled" to false,
                    "performance.cacheBoost" to true,
                    "performance.ecs" to true,
                ),
            ),
            denylist = emptyList(),
            allowlist = listOf(DomainRule(id = "nextdns.io", active = true)),
        )

        assertEquals(100, report.score)
        assertEquals(0, report.warningCount)
        assertEquals(0, report.infoCount)
        assertTrue(report.isHealthy)
        assertTrue(report.items.all { it.severity == HealthSeverity.GOOD })
    }

    @Test
    fun `detects missing core security, risky daily toggles, overlapping blocklists, and list conflicts`() {
        val report = ProfileHealthAuditor.audit(
            security = SecurityConfig(
                boolToggles = mapOf(
                    "threatIntelligenceFeeds" to false,
                    "csam" to false,
                    "nrd" to true,
                ),
            ),
            privacy = PrivacyConfig(
                boolToggles = mapOf("disguisedTrackers" to true),
                activeBlocklistIds = setOf("hagezi-multi-normal", "hagezi-multi-pro"),
            ),
            parentalControl = ParentalControlConfig(
                boolToggles = mapOf("blockBypass" to true),
            ),
            settings = SettingsConfig(
                boolToggles = mapOf(
                    "blockPage.enabled" to true,
                    "performance.cacheBoost" to false,
                ),
            ),
            denylist = listOf(
                DomainRule(id = "whatsapp.net", active = true),
                DomainRule(id = "conflict.example.com", active = true),
            ),
            allowlist = listOf(
                DomainRule(id = "conflict.example.com", active = true),
                DomainRule(id = "pubads.g.doubleclick.net", active = true),
            ),
        )

        assertFalse(report.isHealthy)
        assertTrue(report.score < 50)
        assertTrue(report.items.any { it.id == "sec_threat_feeds" && it.severity == HealthSeverity.WARNING })
        assertTrue(report.items.any { it.id == "sec_csam" && it.severity == HealthSeverity.WARNING })
        assertTrue(report.items.any { it.id == "daily_blockpage" && it.fixAction is HealthFixAction.DisableToggle })
        assertTrue(report.items.any { it.id == "daily_bypass" && it.fixAction is HealthFixAction.DisableToggle })
        assertTrue(report.items.any { it.id == "bl_overlap" && it.fixAction is HealthFixAction.ApplySafeBlocklists })
        assertTrue(report.items.any { it.id == "list_conflicts" && it.fixAction is HealthFixAction.RemoveFromDenylist })
        assertTrue(report.items.any { it.id == "list_critical_blocked" && it.fixAction is HealthFixAction.RemoveFromDenylist })
        assertTrue(report.items.any { it.id == "list_ad_allowed" && it.fixAction is HealthFixAction.PauseInAllowlist })
        assertTrue(report.items.any { it.id == "list_nextdns_allow" && it.fixAction is HealthFixAction.AllowNextDnsDomain })
        // Warnings must be sorted ahead of INFO/GOOD
        assertEquals(HealthSeverity.WARNING, report.items.first().severity)
    }

    @Test
    fun `empty blocklists triggers ApplySafeBlocklists warning`() {
        val report = ProfileHealthAuditor.audit(
            security = SecurityConfig(
                boolToggles = mapOf("threatIntelligenceFeeds" to true, "csam" to true, "dnsRebinding" to true),
            ),
            privacy = PrivacyConfig(activeBlocklistIds = emptySet()),
            parentalControl = ParentalControlConfig.EMPTY,
            settings = SettingsConfig(
                boolToggles = mapOf("performance.cacheBoost" to true, "performance.ecs" to true),
            ),
            denylist = emptyList(),
            allowlist = listOf(DomainRule("nextdns.io", active = true)),
        )

        assertEquals(85, report.score)
        assertTrue(report.items.any { it.id == "bl_empty" && it.fixAction is HealthFixAction.ApplySafeBlocklists })
    }

    @Test
    fun `analyzeDomainInput warns on critical daily domains, shared ad domains, and opposite-list conflicts`() {
        val criticalDeny = ProfileHealthAuditor.analyzeDomainInput(
            rawDomain = "https://whatsapp.net/path",
            targetList = DomainListType.DENYLIST,
            oppositeActiveDomainsLower = emptySet(),
        )
        assertNotNull(criticalDeny)
        assertTrue(criticalDeny!!.isWarning)
        assertTrue(criticalDeny.localizedMessage(true).contains("whatsapp.net"))

        val adAllow = ProfileHealthAuditor.analyzeDomainInput(
            rawDomain = "pubads.g.doubleclick.net",
            targetList = DomainListType.ALLOWLIST,
            oppositeActiveDomainsLower = emptySet(),
        )
        assertNotNull(adAllow)
        assertTrue(adAllow!!.isWarning)
        assertTrue(adAllow.localizedMessage(false).contains("iklan"))

        val conflictDeny = ProfileHealthAuditor.analyzeDomainInput(
            rawDomain = "example.com",
            targetList = DomainListType.DENYLIST,
            oppositeActiveDomainsLower = setOf("example.com"),
        )
        assertNotNull(conflictDeny)
        assertTrue(conflictDeny!!.isWarning)

        val conflictAllow = ProfileHealthAuditor.analyzeDomainInput(
            rawDomain = "example.com",
            targetList = DomainListType.ALLOWLIST,
            oppositeActiveDomainsLower = setOf("example.com"),
        )
        assertNotNull(conflictAllow)
        assertFalse(conflictAllow!!.isWarning)

        val normalDomain = ProfileHealthAuditor.analyzeDomainInput(
            rawDomain = "tracker.unknown-site.test",
            targetList = DomainListType.DENYLIST,
            oppositeActiveDomainsLower = emptySet(),
        )
        assertNull(normalDomain)
    }

    @Test
    fun `analyzeDomainInput guards subdomains, nextdns io, and bare TLDs`() {
        val subCritical = ProfileHealthAuditor.analyzeDomainInput(
            rawDomain = "api.whatsapp.net",
            targetList = DomainListType.DENYLIST,
            oppositeActiveDomainsLower = emptySet(),
        )
        assertEquals(DomainSafetyLevel.CRITICAL, subCritical?.level)
        assertEquals("whatsapp.net", subCritical?.matchedRoot)

        val googleSub = ProfileHealthAuditor.analyzeDomainInput(
            rawDomain = "accounts.google.com",
            targetList = DomainListType.DENYLIST,
            oppositeActiveDomainsLower = emptySet(),
        )
        assertEquals(DomainSafetyLevel.CRITICAL, googleSub?.level)
        assertEquals("google.com", googleSub?.matchedRoot)

        val nextDnsSub = ProfileHealthAuditor.analyzeDomainInput(
            rawDomain = "api.nextdns.io",
            targetList = DomainListType.DENYLIST,
            oppositeActiveDomainsLower = emptySet(),
        )
        assertEquals(DomainSafetyLevel.HARD_BLOCK, nextDnsSub?.level)

        val nextDnsAllow = ProfileHealthAuditor.analyzeDomainInput(
            rawDomain = "nextdns.io",
            targetList = DomainListType.ALLOWLIST,
            oppositeActiveDomainsLower = emptySet(),
        )
        assertNull(nextDnsAllow)

        val megaTld = ProfileHealthAuditor.analyzeDomainInput(
            rawDomain = "com",
            targetList = DomainListType.DENYLIST,
            oppositeActiveDomainsLower = emptySet(),
        )
        assertEquals(DomainSafetyLevel.HARD_BLOCK, megaTld?.level)

        val bareTld = ProfileHealthAuditor.analyzeDomainInput(
            rawDomain = "zip",
            targetList = DomainListType.DENYLIST,
            oppositeActiveDomainsLower = emptySet(),
        )
        assertEquals(DomainSafetyLevel.CRITICAL, bareTld?.level)
        assertEquals("zip", bareTld?.matchedRoot)
    }

    private fun auditWithDenylist(domains: List<String>) = ProfileHealthAuditor.audit(
        security = SecurityConfig(
            boolToggles = mapOf("threatIntelligenceFeeds" to true, "csam" to true, "dnsRebinding" to true),
        ),
        privacy = PrivacyConfig(activeBlocklistIds = emptySet()),
        parentalControl = ParentalControlConfig.EMPTY,
        settings = SettingsConfig(
            boolToggles = mapOf("performance.cacheBoost" to true, "performance.ecs" to true),
        ),
        denylist = domains.map { DomainRule(id = it, active = true) },
        allowlist = listOf(DomainRule("nextdns.io", active = true)),
    )

    @Test
    fun `audit counts subdomain critical domains with tiered penalty`() {
        val one = auditWithDenylist(listOf("api.whatsapp.net"))
        val oneItem = one.items.single { it.id == "list_critical_blocked" }
        assertEquals(-12, oneItem.scoreDelta)
        assertEquals(73, one.score)

        val three = auditWithDenylist(listOf("whatsapp.net", "google.com", "gstatic.com"))
        val threeItem = three.items.single { it.id == "list_critical_blocked" }
        assertEquals(-18, threeItem.scoreDelta)
        assertEquals(67, three.score)
    }

    @Test
    fun `audit does not penalize guide recommended relay domains but still guards icloud root`() {
        val relay = auditWithDenylist(listOf("mask.icloud.com", "mask-h2.icloud.com"))
        assertTrue(relay.items.none { it.id == "list_critical_blocked" })
        assertEquals(85, relay.score)

        val root = auditWithDenylist(listOf("icloud.com"))
        assertEquals(-12, root.items.single { it.id == "list_critical_blocked" }.scoreDelta)

        val mailSub = auditWithDenylist(listOf("mail.icloud.com"))
        assertTrue(mailSub.items.any { it.id == "list_critical_blocked" })
    }

    @Test
    fun `audit and analyzeDomainInput ignore tracker subdomains and regional domains`() {
        val trackerAudit = auditWithDenylist(
            listOf(
                "crashlogs.whatsapp.net",
                "ads.google.com",
                "telemetry.microsoft.com",
                "metrics.icloud.com",
                "bca.co.id",
                "tokopedia.com",
            ),
        )
        assertTrue(trackerAudit.items.none { it.id == "list_critical_blocked" })

        val trackerHint = ProfileHealthAuditor.analyzeDomainInput(
            rawDomain = "crashlogs.whatsapp.net",
            targetList = DomainListType.DENYLIST,
            oppositeActiveDomainsLower = emptySet(),
        )
        assertNull(trackerHint)

        val regionalHint = ProfileHealthAuditor.analyzeDomainInput(
            rawDomain = "bca.co.id",
            targetList = DomainListType.DENYLIST,
            oppositeActiveDomainsLower = emptySet(),
        )
        assertNull(regionalHint)
    }

    @Test
    fun `guide exempt set comes from selected guide packs plus static relay domains`() {
        val pack = YokoffingDomainPack(
            id = "pack1",
            listType = DomainListType.DENYLIST,
            title = "Pack",
            description = "Desc",
            domains = listOf("*.Example-Domain.com", "ads.example.net"),
        )
        val exempt = ProfileHealthAuditor.guideExemptDomainSet(listOf(pack))
        assertTrue("example-domain.com" in exempt)
        assertTrue("ads.example.net" in exempt)
        assertTrue("mask.icloud.com" in exempt)

        val hint = ProfileHealthAuditor.analyzeDomainInput(
            rawDomain = "ads.example.net",
            targetList = DomainListType.DENYLIST,
            oppositeActiveDomainsLower = emptySet(),
            guideExemptDomains = exempt,
        )
        assertNull(hint)

        val relayHint = ProfileHealthAuditor.analyzeDomainInput(
            rawDomain = "mask-api.icloud.com",
            targetList = DomainListType.DENYLIST,
            oppositeActiveDomainsLower = emptySet(),
        )
        assertNull(relayHint)
    }

    @Test
    fun `DnsConnectionTestResult parses test nextdns io response and checks profile match`() {
        val okJson = Json.parseToJsonElement(
            """{"status":"ok","protocol":"DOT","profile":"abc123","server":"vultr-sin-1","deviceName":"Pixel 9","anycast":true}""",
        ).jsonObject
        val ok = DnsConnectionTestResult.fromJsonObject(okJson)
        assertTrue(ok.isUsingNextDns)
        assertEquals("DOT", ok.protocol)
        assertEquals("abc123", ok.profileId)
        assertEquals("vultr-sin-1", ok.server)
        assertEquals("Pixel 9", ok.deviceName)
        assertEquals(true, ok.anycast)
        assertTrue(ok.matchesProfile("ABC123"))
        assertFalse(ok.matchesProfile("other99"))

        val unconfiguredJson = Json.parseToJsonElement(
            """{"status":"unconfigured"}""",
        ).jsonObject
        val unconfigured = DnsConnectionTestResult.fromJsonObject(unconfiguredJson)
        assertFalse(unconfigured.isUsingNextDns)
        assertFalse(unconfigured.matchesProfile("abc123"))
    }

    @Test
    fun `khanh0209q Phone and Laptop expects cacheBoost ON, dnsRebinding OFF, and ecs OFF for score 100`() {
        val optimalReport = ProfileHealthAuditor.audit(
            security = SecurityConfig(
                boolToggles = mapOf(
                    "threatIntelligenceFeeds" to true,
                    "csam" to true,
                    "dnsRebinding" to false,
                ),
            ),
            privacy = PrivacyConfig(activeBlocklistIds = setOf("hagezi-multi-normal", "oisd")),
            parentalControl = ParentalControlConfig.EMPTY,
            settings = SettingsConfig(
                boolToggles = mapOf("performance.cacheBoost" to true, "performance.ecs" to false),
            ),
            denylist = emptyList(),
            allowlist = listOf(DomainRule("nextdns.io", active = true)),
            guideRepo = id.ridhozahrann.nextdns.data.guide.GuideReferenceRepo.KHANH,
            guideTier = id.ridhozahrann.nextdns.data.guide.YokoffingTier.SET_AND_FORGET,
        )

        assertEquals(100, optimalReport.score)
        assertTrue(optimalReport.items.none { it.id == "sec_rebinding" })
        assertTrue(optimalReport.items.any { it.id == "perf_ok" && it.severity == HealthSeverity.GOOD })
        assertTrue(optimalReport.items.none { it.id == "kh_legacy_extras" })

        val cacheOffReport = ProfileHealthAuditor.audit(
            security = SecurityConfig(
                boolToggles = mapOf(
                    "threatIntelligenceFeeds" to true,
                    "csam" to true,
                    "dnsRebinding" to false,
                ),
            ),
            privacy = PrivacyConfig(activeBlocklistIds = setOf("hagezi-multi-normal", "oisd")),
            parentalControl = ParentalControlConfig.EMPTY,
            settings = SettingsConfig(
                boolToggles = mapOf("performance.cacheBoost" to false, "performance.ecs" to false),
            ),
            denylist = emptyList(),
            allowlist = listOf(DomainRule("nextdns.io", active = true)),
            guideRepo = id.ridhozahrann.nextdns.data.guide.GuideReferenceRepo.KHANH,
            guideTier = id.ridhozahrann.nextdns.data.guide.YokoffingTier.SET_AND_FORGET,
        )

        assertEquals(97, cacheOffReport.score)
        assertTrue(
            cacheOffReport.items.any {
                it.id == "perf_cacheboost" &&
                    it.severity == HealthSeverity.INFO &&
                    it.fixAction is HealthFixAction.EnableToggle
            },
        )
    }

    @Test
    fun `khanh0209q Home and PC expects dnsRebinding ON, flags legacy extras, and surfaces INFO when cacheBoost or ecs is ON`() {
        val report = ProfileHealthAuditor.audit(
            security = SecurityConfig(
                boolToggles = mapOf(
                    "threatIntelligenceFeeds" to true,
                    "csam" to true,
                    "dnsRebinding" to false,
                ),
            ),
            privacy = PrivacyConfig(
                activeBlocklistIds = setOf("hagezi-multi-normal", "oisd"),
                activeNativeIds = setOf("apple"),
            ),
            parentalControl = ParentalControlConfig(services = mapOf("tiktok" to true)),
            settings = SettingsConfig(
                boolToggles = mapOf("performance.cacheBoost" to true, "performance.ecs" to true),
            ),
            denylist = emptyList(),
            allowlist = listOf(DomainRule("nextdns.io", active = true)),
            guideRepo = id.ridhozahrann.nextdns.data.guide.GuideReferenceRepo.KHANH,
            guideTier = id.ridhozahrann.nextdns.data.guide.YokoffingTier.RECOMMENDED,
        )

        assertTrue(report.score < 100)
        assertTrue(
            report.items.any {
                it.id == "sec_rebinding" &&
                    it.severity == HealthSeverity.WARNING &&
                    it.scoreDelta == -5
            },
        )
        assertTrue(report.items.any { it.id == "kh_legacy_extras" && it.severity == HealthSeverity.INFO })
        assertTrue(report.items.any { it.id == "perf_cacheboost_khanh" && it.severity == HealthSeverity.INFO && it.fixAction is HealthFixAction.DisableToggle })
        assertTrue(report.items.any { it.id == "perf_ecs_khanh" && it.severity == HealthSeverity.INFO && it.fixAction is HealthFixAction.DisableToggle })
        assertTrue(report.items.none { it.id == "perf_ok" })
    }

    @Test
    fun `blocklist overlap allows 4 non-overlapping regional lists and warns at 5 lists`() {
        val baseSecurity = SecurityConfig(
            boolToggles = mapOf("threatIntelligenceFeeds" to true, "csam" to true, "dnsRebinding" to true),
        )
        val baseSettings = SettingsConfig(
            boolToggles = mapOf("performance.cacheBoost" to false, "performance.ecs" to false),
        )
        val fourListReport = ProfileHealthAuditor.audit(
            security = baseSecurity,
            privacy = PrivacyConfig(activeBlocklistIds = setOf("hagezi-multi-normal", "oisd", "abpvn-list", "hostsvn")),
            parentalControl = ParentalControlConfig.EMPTY,
            settings = baseSettings,
            denylist = emptyList(),
            allowlist = listOf(DomainRule("nextdns.io", active = true)),
            guideRepo = id.ridhozahrann.nextdns.data.guide.GuideReferenceRepo.KHANH,
            guideTier = id.ridhozahrann.nextdns.data.guide.YokoffingTier.RECOMMENDED,
        )
        assertTrue(fourListReport.items.none { it.id == "bl_overlap" })

        val fiveListReport = ProfileHealthAuditor.audit(
            security = baseSecurity,
            privacy = PrivacyConfig(activeBlocklistIds = setOf("hagezi-multi-normal", "oisd", "abpvn-list", "hostsvn", "abpindo")),
            parentalControl = ParentalControlConfig.EMPTY,
            settings = baseSettings,
            denylist = emptyList(),
            allowlist = listOf(DomainRule("nextdns.io", active = true)),
            guideRepo = id.ridhozahrann.nextdns.data.guide.GuideReferenceRepo.KHANH,
            guideTier = id.ridhozahrann.nextdns.data.guide.YokoffingTier.RECOMMENDED,
        )
        assertTrue(fiveListReport.items.any { it.id == "bl_overlap" && it.severity == HealthSeverity.WARNING })
    }

    @Test
    fun `DnsConnectionTestResult matches NextDNS profile fingerprint hash accurately`() {
        val profile = id.ridhozahrann.nextdns.data.model.NextDnsProfile(
            id = "abc123",
            name = "Phone",
            fingerprint = "fp0881bfe5356f48ef",
        )
        val connJson = Json.parseToJsonElement(
            """{"status":"ok","protocol":"DOT","profile":"fp0881bfe5356f48ef","server":"vultr-sin-1","deviceName":"Pixel 9","anycast":true}""",
        ).jsonObject
        val conn = DnsConnectionTestResult.fromJsonObject(connJson)

        assertTrue(conn.isFingerprintToken)
        assertTrue(conn.matchesProfile(profile))
        assertTrue(conn.matchesProfile(expectedProfileId = "abc123", expectedFingerprint = "fp0881bfe5356f48ef"))
        assertFalse(conn.matchesProfile(expectedProfileId = "abc123", expectedFingerprint = "fp9999999999999999"))
        assertFalse(conn.matchesProfile(expectedProfileId = "abc123"))
    }

    @Test
    fun `sec_rebinding and perf_ecs fire independently even when threatFeeds or cacheBoost are enabled`() {
        val report = ProfileHealthAuditor.audit(
            security = SecurityConfig(
                boolToggles = mapOf(
                    "threatIntelligenceFeeds" to true,
                    "csam" to true,
                    "dnsRebinding" to false,
                ),
            ),
            privacy = PrivacyConfig(activeBlocklistIds = setOf("hagezi-multi-normal", "oisd")),
            parentalControl = ParentalControlConfig.EMPTY,
            settings = SettingsConfig(
                boolToggles = mapOf(
                    "performance.cacheBoost" to true,
                    "performance.ecs" to false,
                ),
            ),
            denylist = emptyList(),
            allowlist = listOf(DomainRule("nextdns.io", active = true)),
        )

        assertTrue(report.items.any { it.id == "sec_rebinding" && it.severity == HealthSeverity.WARNING })
        assertTrue(report.items.any { it.id == "perf_ecs" && it.severity == HealthSeverity.INFO })
        assertTrue(report.items.none { it.id == "perf_cache" })
    }

    @Test
    fun `Yokoffing Recommended and Strict guides accept nrd true with score 100 and no info note`() {
        listOf(
            id.ridhozahrann.nextdns.data.guide.YokoffingTier.RECOMMENDED,
            id.ridhozahrann.nextdns.data.guide.YokoffingTier.STRICT,
        ).forEach { tier ->
            val report = ProfileHealthAuditor.audit(
                security = SecurityConfig(
                    boolToggles = mapOf(
                        "threatIntelligenceFeeds" to true,
                        "csam" to true,
                        "dnsRebinding" to true,
                        "nrd" to true,
                    ),
                ),
                privacy = PrivacyConfig(activeBlocklistIds = setOf("hagezi-multi-pro")),
                parentalControl = ParentalControlConfig.EMPTY,
                settings = SettingsConfig(
                    boolToggles = mapOf("performance.cacheBoost" to true, "performance.ecs" to true),
                ),
                denylist = emptyList(),
                allowlist = listOf(DomainRule("nextdns.io", active = true)),
                guideRepo = id.ridhozahrann.nextdns.data.guide.GuideReferenceRepo.YOKOFFING,
                guideTier = tier,
            )
            assertEquals(100, report.score)
            assertTrue(report.items.none { it.id == "sec_nrd_info" })
        }
    }

    @Test
    fun `resolveDeviceDnsVerificationState distinguishes all device verification outcomes`() {
        val active = NextDnsProfile(id = "abc123", name = "Phone", fingerprint = "fp001122334455")
        val other = NextDnsProfile(id = "xyz789", name = "Laptop", fingerprint = "fp998877665544")

        assertEquals(
            DeviceDnsVerificationState.Checking,
            resolveDeviceDnsVerificationState(active, null, null, isTesting = true, error = null),
        )
        assertEquals(
            DeviceDnsVerificationState.VerifiedActiveProfile,
            resolveDeviceDnsVerificationState(
                active,
                DnsConnectionTestResult(status = "ok", profileId = "fp001122334455"),
                AndroidPrivateDnsStatus(isSupported = true, isPrivateDnsActive = true, serverHostname = "Phone-abc123.dns.nextdns.io"),
                isTesting = false,
                error = null,
            ),
        )
        assertEquals(
            DeviceDnsVerificationState.ReversedHostname,
            resolveDeviceDnsVerificationState(
                active,
                null,
                AndroidPrivateDnsStatus(isSupported = true, isPrivateDnsActive = true, serverHostname = "abc123-Phone.dns.nextdns.io"),
                isTesting = false,
                error = null,
            ),
        )
        assertEquals(
            DeviceDnsVerificationState.DifferentProfile("xyz789"),
            resolveDeviceDnsVerificationState(
                active,
                null,
                AndroidPrivateDnsStatus(isSupported = true, isPrivateDnsActive = true, serverHostname = "xyz789.dns.nextdns.io"),
                isTesting = false,
                error = null,
            ),
        )
        assertEquals(
            DeviceDnsVerificationState.DifferentProfile("Laptop (xyz789)"),
            resolveDeviceDnsVerificationState(
                active,
                DnsConnectionTestResult(status = "ok", profileId = "fp998877665544"),
                null,
                isTesting = false,
                error = null,
                allProfiles = listOf(active, other),
            ),
        )
        assertEquals(
            DeviceDnsVerificationState.PrivateDnsOff,
            resolveDeviceDnsVerificationState(
                active,
                DnsConnectionTestResult(status = "ok", profileId = "fp001122334455"),
                AndroidPrivateDnsStatus(isSupported = true, isPrivateDnsActive = false, serverHostname = null),
                isTesting = false,
                error = null,
            ),
        )
        assertEquals(
            DeviceDnsVerificationState.NotUsingNextDns,
            resolveDeviceDnsVerificationState(
                active,
                DnsConnectionTestResult(status = "unconfigured"),
                null,
                isTesting = false,
                error = null,
            ),
        )
        assertEquals(
            DeviceDnsVerificationState.CheckFailed,
            resolveDeviceDnsVerificationState(active, null, null, isTesting = false, error = "Timeout"),
        )
        assertEquals(
            DeviceDnsVerificationState.Unverified,
            resolveDeviceDnsVerificationState(active, null, null, isTesting = false, error = null),
        )
    }
}
