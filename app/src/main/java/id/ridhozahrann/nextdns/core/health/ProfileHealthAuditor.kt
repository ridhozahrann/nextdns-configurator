package id.ridhozahrann.nextdns.core.health

import id.ridhozahrann.nextdns.core.util.normalizeDomainInput
import id.ridhozahrann.nextdns.data.guide.GuideReferenceRepo
import id.ridhozahrann.nextdns.data.guide.YokoffingDomainPack
import id.ridhozahrann.nextdns.data.guide.YokoffingTier
import id.ridhozahrann.nextdns.data.model.DomainListType
import id.ridhozahrann.nextdns.data.model.DomainRule
import id.ridhozahrann.nextdns.data.model.DomainSafetyHint
import id.ridhozahrann.nextdns.data.model.DomainSafetyLevel
import id.ridhozahrann.nextdns.data.model.HealthCheckItem
import id.ridhozahrann.nextdns.data.model.HealthFixAction
import id.ridhozahrann.nextdns.data.model.HealthSeverity
import id.ridhozahrann.nextdns.data.model.ParentalControlConfig
import id.ridhozahrann.nextdns.data.model.PrivacyConfig
import id.ridhozahrann.nextdns.data.model.ProfileHealthReport
import id.ridhozahrann.nextdns.data.model.SecurityConfig
import id.ridhozahrann.nextdns.data.model.SettingsConfig
import java.util.Locale

/**
 * Pure-Kotlin profile safety & health auditor designed to eliminate overthinking:
 * verifies core security, daily-app safety (WhatsApp, notifications, banking),
 * blocklist balance, quota efficiency, and Allowlist/Denylist hygiene.
 */
object ProfileHealthAuditor {

    private val criticalDailyDomains = setOf(
        "nextdns.io",
        "whatsapp.com",
        "whatsapp.net",
        "google.com",
        "googleapis.com",
        "gstatic.com",
        "android.com",
        "gvt1.com",
        "gvt2.com",
        "apple.com",
        "icloud.com",
        "mzstatic.com",
        "microsoft.com",
        "cloudflare.com",
    )

    // Explicit functional subdomains whose blocking can break core messaging, auth, mail,
    // push, or app delivery. Tracker/ad/telemetry subdomains under the same roots are
    // intentionally excluded so users are not warned for blocking them.
    private val criticalFunctionalSubdomains = mapOf(
        "api.whatsapp.net" to "whatsapp.net",
        "g.whatsapp.net" to "whatsapp.net",
        "web.whatsapp.com" to "whatsapp.com",
        "accounts.google.com" to "google.com",
        "mtalk.google.com" to "google.com",
        "play.google.com" to "google.com",
        "play.googleapis.com" to "googleapis.com",
        "oauth2.googleapis.com" to "googleapis.com",
        "fcm.googleapis.com" to "googleapis.com",
        "mail.icloud.com" to "icloud.com",
        "gateway.icloud.com" to "icloud.com",
        "id.apple.com" to "apple.com",
        "gsa.apple.com" to "apple.com",
        "push.apple.com" to "apple.com",
        "login.microsoft.com" to "microsoft.com",
    )

    // Blocking one of these bare TLDs in the Denylist would break nearly every website.
    private val megaTlds = setOf("com", "net", "org", "io", "co", "id")

    private fun matchesRootOrSubdomain(domain: String, root: String): Boolean =
        domain == root || domain.endsWith(".$root")

    private fun matchedCriticalRoot(domain: String): String? =
        if (domain in criticalDailyDomains) domain else criticalFunctionalSubdomains[domain]

    private fun normalizedDomain(domain: String): String =
        normalizeDomainInput(domain).removePrefix("*.").lowercase(Locale.ROOT)

    // Apple Private Relay endpoints that both reference guides recommend blocking in the
    // Denylist (Yokoffing primary list, Khanh optional office pack). Blocking these only
    // disables the relay itself, so they must never count as essential daily domains.
    private val relayExemptDomains = setOf(
        "mask.icloud.com",
        "mask-h2.icloud.com",
        "mask-api.icloud.com",
        "mask-canary.icloud.com",
        "mask.apple-dns.net",
        "apple-relay.cloudflare.com",
        "apple-relay.fastly-edge.com",
        "doh.dns.apple.com",
        "doh.dns.apple.com.v.aaplimg.com",
    )

    /**
     * Domains the selected guide itself recommends putting in the Denylist (its domain
     * packs) plus the static relay endpoints above. Each preset has its own stance, so the
     * audit must not penalize domains the active preset explicitly recommends.
     */
    fun guideExemptDomainSet(packs: List<YokoffingDomainPack>): Set<String> =
        (packs.flatMap { it.domains } + relayExemptDomains)
            .map { normalizedDomain(it) }
            .filter { it.isNotEmpty() }
            .toSet()

    private fun exemptSetOf(guideExemptDomains: Set<String>): Set<String> =
        (guideExemptDomains + relayExemptDomains).map { normalizedDomain(it) }.toSet()

    private val sharedGlobalAdDomains = setOf(
        "doubleclick.net",
        "pubads.g.doubleclick.net",
        "partnerad.l.doubleclick.net",
        "imasdk.googleapis.com",
        "googlesyndication.com",
        "googleadservices.com",
        "scorecardresearch.com",
        "demdex.net",
    )

    private val hageziTierIds = setOf(
        "hagezi-multi-light",
        "hagezi-multi-normal",
        "hagezi-multi-pro",
        "hagezi-multi-pro-plus",
        "hagezi-multi-ultimate",
    )

    fun audit(
        security: SecurityConfig,
        privacy: PrivacyConfig,
        parentalControl: ParentalControlConfig,
        settings: SettingsConfig,
        denylist: List<DomainRule>,
        allowlist: List<DomainRule>,
        guideRepo: GuideReferenceRepo? = GuideReferenceRepo.YOKOFFING,
        guideTier: YokoffingTier = YokoffingTier.SET_AND_FORGET,
        guideExemptDomains: Set<String> = emptySet(),
    ): ProfileHealthReport {
        val items = mutableListOf<HealthCheckItem>()
        var score = 100
        val expectsRebindingOn = guideRepo != null && (
            guideRepo != GuideReferenceRepo.KHANH || guideTier != YokoffingTier.SET_AND_FORGET
        )

        // 1. Core Security protection
        val threatFeeds = security.valueFor("threatIntelligenceFeeds")
        val csam = settings.boolToggles["csam"] ?: security.valueFor("csam")
        val rebinding = security.valueFor("dnsRebinding")

        if (!threatFeeds) {
            score -= 20
            items += HealthCheckItem(
                id = "sec_threat_feeds",
                severity = HealthSeverity.WARNING,
                titleId = "Perlindungan malware & phishing mati",
                titleEn = "Malware & phishing protection is off",
                messageId = "Threat Intelligence Feeds adalah lapisan keamanan paling penting dan aman untuk aplikasi harian.",
                messageEn = "Threat Intelligence Feeds is your essential security layer with virtually zero false positives.",
                fixLabelId = "Aktifkan",
                fixLabelEn = "Enable",
                fixAction = HealthFixAction.EnableToggle("security", "threatIntelligenceFeeds", "Threat Intelligence Feeds"),
                scoreDelta = -20,
            )
        }
        if (!csam) {
            score -= 10
            items += HealthCheckItem(
                id = "sec_csam",
                severity = HealthSeverity.WARNING,
                titleId = "Blokir CSAM nonaktif",
                titleEn = "CSAM blocking is off",
                messageId = "Disarankan selalu aktif — tidak ada risiko salah blokir situs normal.",
                messageEn = "Recommended to keep enabled with zero impact on normal sites.",
                fixLabelId = "Aktifkan",
                fixLabelEn = "Enable",
                fixAction = HealthFixAction.EnableToggle("settings", "csam", "CSAM"),
                scoreDelta = -10,
            )
        }
        if (expectsRebindingOn && !rebinding) {
            score -= 5
            items += HealthCheckItem(
                id = "sec_rebinding",
                severity = HealthSeverity.WARNING,
                titleId = "DNS Rebinding Protection mati",
                titleEn = "DNS Rebinding Protection is off",
                messageId = "Aktifkan untuk melindungi router/perangkat Wi-Fi lokal Anda dengan aman.",
                messageEn = "Enable to protect local network devices (router, NAS, printer) safely.",
                fixLabelId = "Aktifkan",
                fixLabelEn = "Enable",
                fixAction = HealthFixAction.EnableToggle("security", "dnsRebinding", "DNS Rebinding"),
                scoreDelta = -5,
            )
        }
        if (threatFeeds && csam && (rebinding || !expectsRebindingOn)) {
            val messageId = when {
                expectsRebindingOn || rebinding -> "Malware, phishing, CSAM, dan DNS Rebinding terlindungi dengan baik."
                guideRepo == null -> "Perlindungan malware, phishing, dan CSAM aktif."
                else -> "Malware & phishing dan CSAM aktif; DNS Rebinding sengaja OFF agar captive portal Wi-Fi publik lancar (khanh0209q)."
            }
            val messageEn = when {
                expectsRebindingOn || rebinding -> "Malware, phishing, CSAM, and DNS Rebinding protections are enabled."
                guideRepo == null -> "Malware, phishing, and CSAM protections are enabled."
                else -> "Malware, phishing, and CSAM are active; DNS Rebinding stays OFF for smooth public Wi-Fi captive portals (khanh0209q)."
            }
            items += HealthCheckItem(
                id = "sec_core_ok",
                severity = HealthSeverity.GOOD,
                titleId = "Keamanan inti aktif",
                titleEn = "Core security is active",
                messageId = messageId,
                messageEn = messageEn,
            )
        }

        // 2. Daily apps & notifications safety (anti-overthinking check)
        val nrdOn = security.valueFor("nrd")
        val expectsNrdOn = guideRepo == GuideReferenceRepo.YOKOFFING &&
            (guideTier == YokoffingTier.RECOMMENDED || guideTier == YokoffingTier.STRICT)
        val disguisedOn = privacy.valueFor("disguisedTrackers")
        val blockPageOn = settings.valueFor("blockPage.enabled")
        val blockBypassOn = parentalControl.valueFor("blockBypass")

        if (blockPageOn) {
            score -= 12
            items += HealthCheckItem(
                id = "daily_blockpage",
                severity = HealthSeverity.WARNING,
                titleId = "Block Page aktif (rawan ganggu banking & 2FA)",
                titleEn = "Block Page is on (may break banking & 2FA)",
                messageId = "Tanpa NextDNS Root CA, Block Page sering mengganggu PayPal 2FA, Microsoft Teams, dan aplikasi perbankan.",
                messageEn = "Without NextDNS Root CA installed, Block Page often breaks PayPal 2FA, Teams, and banking apps.",
                fixLabelId = "Matikan",
                fixLabelEn = "Disable",
                fixAction = HealthFixAction.DisableToggle("settings", "blockPage.enabled", "Block Page"),
                scoreDelta = -12,
            )
        }
        if (blockBypassOn) {
            score -= 10
            items += HealthCheckItem(
                id = "daily_bypass",
                severity = HealthSeverity.WARNING,
                titleId = "Block Bypass Methods aktif",
                titleEn = "Block Bypass Methods is on",
                messageId = "Dapat memutus VPN, Private Relay, atau beberapa fitur browser secara tidak terduga.",
                messageEn = "May unexpectedly break VPNs, Private Relay, or secure browser features.",
                fixLabelId = "Matikan",
                fixLabelEn = "Disable",
                fixAction = HealthFixAction.DisableToggle("parentalControl", "blockBypass", "Block Bypass Methods"),
                scoreDelta = -10,
            )
        }
        if (disguisedOn) {
            score -= 6
            items += HealthCheckItem(
                id = "daily_disguised",
                severity = HealthSeverity.INFO,
                titleId = "Disguised Trackers aktif",
                titleEn = "Disguised Third-Party Trackers is on",
                messageId = "NextDNS sudah memblokir pelacak CNAME secara bawaan; opsi ini kadang membuat tautan promo/email gagal dibuka.",
                messageEn = "NextDNS already strips CNAME trackers by default; this extra switch can occasionally break referral links.",
                fixLabelId = "Matikan",
                fixLabelEn = "Disable",
                fixAction = HealthFixAction.DisableToggle("privacy", "disguisedTrackers", "Disguised Trackers"),
                scoreDelta = -6,
            )
        }
        if (nrdOn && !expectsNrdOn) {
            score -= 4
            items += HealthCheckItem(
                id = "daily_nrd",
                severity = HealthSeverity.INFO,
                titleId = "Newly Registered Domains (NRD) aktif",
                titleEn = "Newly Registered Domains (NRD) is on",
                messageId = "Aman untuk mencegah phishing baru, tapi situs/link acara yang berumur < 30 hari bisa terblokir sementara.",
                messageEn = "Great against fresh phishing, though brand-new sites under 30 days old may be blocked temporarily.",
                fixLabelId = "Matikan",
                fixLabelEn = "Disable",
                fixAction = HealthFixAction.DisableToggle("security", "nrd", "NRD"),
                scoreDelta = -4,
            )
        }
        if (!blockPageOn && !blockBypassOn && !disguisedOn && (!nrdOn || expectsNrdOn)) {
            items += HealthCheckItem(
                id = "daily_safe_ok",
                severity = HealthSeverity.GOOD,
                titleId = "Aplikasi harian & notifikasi aman",
                titleEn = "Daily apps & notifications are unobstructed",
                messageId = "WhatsApp, notifikasi push, dan aplikasi perbankan tidak terganggu oleh filter ketat.",
                messageEn = "WhatsApp, push notifications, and banking apps have no high-breakage filters enabled.",
            )
        }

        // 3. Blocklist balance & overlap check
        val activeBlocklists = privacy.activeBlocklistIds
        val activeHageziCount = activeBlocklists.count { it in hageziTierIds }
        when {
            activeBlocklists.isEmpty() -> {
                score -= 15
                items += HealthCheckItem(
                    id = "bl_empty",
                    severity = HealthSeverity.WARNING,
                    titleId = "Belum ada blocklist aktif",
                    titleEn = "No blocklists are enabled",
                    messageId = "Iklan dan pelacak belum terblokir otomatis. Pasang HaGeZi Multi NORMAL + OISD untuk hasil aman dan nyaman.",
                    messageEn = "Ads and trackers are not being filtered. Enable HaGeZi Multi NORMAL + OISD for a safe setup.",
                    fixLabelId = "Pasang Aman",
                    fixLabelEn = "Apply Safe",
                    fixAction = HealthFixAction.ApplySafeBlocklists,
                    scoreDelta = -15,
                )
            }
            activeHageziCount > 1 || activeBlocklists.size >= 5 -> {
                score -= 10
                items += HealthCheckItem(
                    id = "bl_overlap",
                    severity = HealthSeverity.WARNING,
                    titleId = "Terlalu banyak blocklist tumpang tindih (${activeBlocklists.size})",
                    titleEn = "Overlapping blocklists detected (${activeBlocklists.size})",
                    messageId = "Menumpuk beberapa blocklist (atau lebih dari 1 tier HaGeZi) tidak lebih aman, malah memperbesar risiko salah blokir aplikasi harian.",
                    messageEn = "Stacking multiple overlapping blocklists or HaGeZi tiers increases false positives without meaningful extra protection.",
                    fixLabelId = "Rapikan",
                    fixLabelEn = "Simplify",
                    fixAction = HealthFixAction.ApplySafeBlocklists,
                    scoreDelta = -10,
                )
            }
            "hagezi-multi-pro-plus" in activeBlocklists || "hagezi-multi-ultimate" in activeBlocklists -> {
                items += HealthCheckItem(
                    id = "bl_strict_info",
                    severity = HealthSeverity.INFO,
                    titleId = "Blocklist tingkat ketat aktif",
                    titleEn = "Strict blocklist tier is active",
                    messageId = "Pemblokiran sangat kuat. Jika suatu aplikasi/link gagal terbuka, cukup buka Pemecah Masalah Cepat untuk 1-ketuk Allow.",
                    messageEn = "Strong blocking is active. If any app or link fails to load, use Instant Troubleshooter for 1-tap Allow.",
                )
            }
            else -> {
                items += HealthCheckItem(
                    id = "bl_balanced_ok",
                    severity = HealthSeverity.GOOD,
                    titleId = "Blocklist seimbang (${activeBlocklists.size} aktif)",
                    titleEn = "Blocklists are well-balanced (${activeBlocklists.size} active)",
                    messageId = "Tidak berlebihan dan ramah untuk penggunaan sehari-hari.",
                    messageEn = "Clean, non-redundant blocklist selection suitable for everyday use.",
                )
            }
        }

        // 4. Performance & Free-tier 300k Quota efficiency (guide-aware)
        val cacheBoostOn = settings.valueFor("performance.cacheBoost")
        val ecsOn = settings.valueFor("performance.ecs")
        if (guideRepo == GuideReferenceRepo.KHANH) {
            val expectsCacheBoostOn = guideTier == YokoffingTier.SET_AND_FORGET
            if (expectsCacheBoostOn) {
                if (!cacheBoostOn) {
                    score -= 3
                    items += HealthCheckItem(
                        id = "perf_cacheboost",
                        severity = HealthSeverity.INFO,
                        titleId = "Cache Boost nonaktif (HP & Laptop)",
                        titleEn = "Cache Boost is off (Phone & Laptop)",
                        messageId = "Disarankan aktif di HP/Laptop untuk hemat baterai & kuota gratis 300.000 kueri/bulan (opsional OFF bila mengutamakan akurasi TTL).",
                        messageEn = "Recommended ON for phones & laptops to save battery and your 300,000/month free query quota (optional OFF for strict TTL accuracy).",
                        fixLabelId = "Aktifkan",
                        fixLabelEn = "Enable",
                        fixAction = HealthFixAction.EnableToggle("settings", "performance.cacheBoost", "Cache Boost"),
                        scoreDelta = -3,
                    )
                }
                if (ecsOn) {
                    items += HealthCheckItem(
                        id = "perf_ecs_khanh",
                        severity = HealthSeverity.INFO,
                        titleId = "Anonymized ECS aktif",
                        titleEn = "Anonymized ECS is on",
                        messageId = "khanh0209q menyarankan ECS OFF bila server NextDNS lokal sudah dekat (cek di test.nextdns.io) untuk mencegah salah geolokasi & fragmentasi cache.",
                        messageEn = "khanh0209q suggests ECS OFF when a local NextDNS resolver is already nearby (check test.nextdns.io) to avoid wrong geolocation & cache fragmentation.",
                        fixLabelId = "Matikan",
                        fixLabelEn = "Disable",
                        fixAction = HealthFixAction.DisableToggle("settings", "performance.ecs", "ECS"),
                        scoreDelta = 0,
                    )
                }
                if (cacheBoostOn && !ecsOn) {
                    items += HealthCheckItem(
                        id = "perf_ok",
                        severity = HealthSeverity.GOOD,
                        titleId = "Performa optimal untuk HP & Laptop (khanh0209q)",
                        titleEn = "Optimal performance for Phone & Laptop (khanh0209q)",
                        messageId = "Cache Boost aktif untuk hemat baterai & kuota, dan ECS nonaktif sesuai panduan khanh0209q.",
                        messageEn = "Cache Boost is on for mobile battery & quota savings, and ECS is off per khanh0209q.",
                    )
                }
            } else {
                if (cacheBoostOn) {
                    items += HealthCheckItem(
                        id = "perf_cacheboost_khanh",
                        severity = HealthSeverity.INFO,
                        titleId = "Cache Boost aktif (Router/PC & Kantor)",
                        titleEn = "Cache Boost is on (Router/PC & Office)",
                        messageId = "Untuk Router, PC, & Kantor, khanh0209q menyarankan Cache Boost OFF agar pembaruan TTL DNS tetap akurat.",
                        messageEn = "For Routers, PCs, & Office, khanh0209q recommends Cache Boost OFF to avoid delaying DNS TTL updates.",
                        fixLabelId = "Matikan",
                        fixLabelEn = "Disable",
                        fixAction = HealthFixAction.DisableToggle("settings", "performance.cacheBoost", "Cache Boost"),
                        scoreDelta = 0,
                    )
                }
                if (ecsOn) {
                    items += HealthCheckItem(
                        id = "perf_ecs_khanh",
                        severity = HealthSeverity.INFO,
                        titleId = "Anonymized ECS aktif",
                        titleEn = "Anonymized ECS is on",
                        messageId = "khanh0209q menyarankan ECS OFF bila server NextDNS lokal sudah dekat (cek di test.nextdns.io) untuk mencegah salah geolokasi & fragmentasi cache.",
                        messageEn = "khanh0209q suggests ECS OFF when a local NextDNS resolver is already nearby (check test.nextdns.io) to avoid wrong geolocation & cache fragmentation.",
                        fixLabelId = "Matikan",
                        fixLabelEn = "Disable",
                        fixAction = HealthFixAction.DisableToggle("settings", "performance.ecs", "ECS"),
                        scoreDelta = 0,
                    )
                }
                if (!cacheBoostOn && !ecsOn) {
                    items += HealthCheckItem(
                        id = "perf_ok",
                        severity = HealthSeverity.GOOD,
                        titleId = "Performa sesuai panduan khanh0209q",
                        titleEn = "Performance aligns with khanh0209q guide",
                        messageId = "ECS & Cache Boost nonaktif untuk akurasi TTL & geolokasi resolver lokal.",
                        messageEn = "ECS & Cache Boost are off for TTL accuracy and clean local resolver routing.",
                    )
                }
            }
        } else if (guideRepo == GuideReferenceRepo.YOKOFFING) {
            if (!cacheBoostOn) {
                score -= 5
                items += HealthCheckItem(
                    id = "perf_cacheboost",
                    severity = HealthSeverity.INFO,
                    titleId = "Cache Boost nonaktif",
                    titleEn = "Cache Boost is off",
                    messageId = "Aktifkan untuk mempercepat DNS sekaligus menghemat kuota gratis 300.000 kueri/bulan.",
                    messageEn = "Enable to speed up DNS lookups and save your 300,000/month free query quota.",
                    fixLabelId = "Aktifkan",
                    fixLabelEn = "Enable",
                    fixAction = HealthFixAction.EnableToggle("settings", "performance.cacheBoost", "Cache Boost"),
                    scoreDelta = -5,
                )
            }
            if (!ecsOn) {
                score -= 3
                items += HealthCheckItem(
                    id = "perf_ecs",
                    severity = HealthSeverity.INFO,
                    titleId = "Anonymized EDNS Client Subnet mati",
                    titleEn = "Anonymized EDNS Client Subnet is off",
                    messageId = "Aktifkan agar rute server CDN terdekat terpilih lebih cepat tanpa mengekspos IP lengkap.",
                    messageEn = "Enable for faster nearby CDN routing without exposing your full IP.",
                    fixLabelId = "Aktifkan",
                    fixLabelEn = "Enable",
                    fixAction = HealthFixAction.EnableToggle("settings", "performance.ecs", "ECS"),
                    scoreDelta = -3,
                )
            }
            if (cacheBoostOn && ecsOn) {
                items += HealthCheckItem(
                    id = "perf_ok",
                    severity = HealthSeverity.GOOD,
                    titleId = "Performa & hemat kuota optimal",
                    titleEn = "Performance & quota savings optimal",
                    messageId = "Cache Boost dan Anonymized ECS aktif untuk resolusi cepat dan hemat kuota.",
                    messageEn = "Cache Boost and Anonymized ECS are enabled for fast lookups and lower query usage.",
                )
            }
        }

        // 5. Denylist & Allowlist hygiene (conflicts, critical daily domains, shared ad domains)
        val activeDeny = denylist.filter { it.active }
        val activeAllow = allowlist.filter { it.active }
        val activeAllowLower = activeAllow.map { it.id.lowercase(Locale.ROOT) }.toSet()

        val conflicts = activeDeny.filter { it.id.lowercase(Locale.ROOT) in activeAllowLower }.map { it.id }
        if (conflicts.isNotEmpty()) {
            score -= 6
            items += HealthCheckItem(
                id = "list_conflicts",
                severity = HealthSeverity.WARNING,
                titleId = "${conflicts.size} domain bentrok antara Denylist & Allowlist",
                titleEn = "${conflicts.size} conflicting domains in Denylist & Allowlist",
                messageId = "Domain ${conflicts.take(3).joinToString(", ")} aktif di kedua daftar. Di NextDNS, Allowlist selalu menang atas Denylist.",
                messageEn = "${conflicts.take(3).joinToString(", ")} is active in both lists. In NextDNS, Allowlist always overrides Denylist.",
                fixLabelId = "Hapus dari Denylist",
                fixLabelEn = "Remove from Denylist",
                fixAction = HealthFixAction.RemoveFromDenylist(conflicts),
                scoreDelta = -6,
            )
        }

        val exemptDomains = exemptSetOf(guideExemptDomains)
        val blockedCritical = activeDeny.filter { rule ->
            val d = rule.id.lowercase(Locale.ROOT).removePrefix("*.")
            (matchedCriticalRoot(d) != null || d in megaTlds) && d !in exemptDomains
        }.map { it.id }
        if (blockedCritical.isNotEmpty()) {
            // First critical domain costs the most; each additional one adds a smaller penalty.
            val penalty = minOf(12 + (blockedCritical.size - 1) * 3, 18)
            score -= penalty
            items += HealthCheckItem(
                id = "list_critical_blocked",
                severity = HealthSeverity.WARNING,
                titleId = "Domain penting harian ada di Denylist",
                titleEn = "Essential daily domain found in Denylist",
                messageId = "Memblokir ${blockedCritical.size} domain penting (${blockedCritical.take(3).joinToString(", ")}) dapat mengganggu aplikasi harian, notifikasi, atau akses NextDNS.",
                messageEn = "Blocking ${blockedCritical.size} essential domain(s) (${blockedCritical.take(3).joinToString(", ")}) may break daily apps, notifications, or NextDNS access.",
                fixLabelId = "Buka Blokir",
                fixLabelEn = "Unblock",
                fixAction = HealthFixAction.RemoveFromDenylist(blockedCritical),
                scoreDelta = -penalty,
            )
        }

        val allowedAdDomains = activeAllow.filter { rule ->
            val d = rule.id.lowercase(Locale.ROOT).removePrefix("*.")
            sharedGlobalAdDomains.any { ind -> d == ind || d.endsWith(".$ind") }
        }.map { it.id }
        if (allowedAdDomains.isNotEmpty()) {
            score -= 4
            items += HealthCheckItem(
                id = "list_ad_allowed",
                severity = HealthSeverity.INFO,
                titleId = "Domain iklan bersama aktif di Allowlist",
                titleEn = "Shared ad domain active in Allowlist",
                messageId = "${allowedAdDomains.take(3).joinToString(", ")} diizinkan — dapat membuat iklan muncul di situs/aplikasi lain. Jeda jika sedang tidak diperlukan.",
                messageEn = "${allowedAdDomains.take(3).joinToString(", ")} is allowed — this can let ads show on other sites. Pause if you no longer need it.",
                fixLabelId = "Jeda",
                fixLabelEn = "Pause",
                fixAction = HealthFixAction.PauseInAllowlist(allowedAdDomains),
                scoreDelta = -4,
            )
        }

        if ("nextdns.io" !in activeAllowLower) {
            score -= 3
            items += HealthCheckItem(
                id = "list_nextdns_allow",
                severity = HealthSeverity.INFO,
                titleId = "nextdns.io belum ada di Allowlist",
                titleEn = "nextdns.io is not in Allowlist yet",
                messageId = if (guideRepo == null) {
                    "Izinkan nextdns.io agar akses dashboard dan aplikasi NextDNS tetap tersedia."
                } else {
                    "Disarankan ${guideRepo.displayName} agar akses dashboard & aplikasi NextDNS tidak pernah ikut terblokir oleh blocklist pihak ketiga."
                },
                messageEn = if (guideRepo == null) {
                    "Allow nextdns.io to keep the NextDNS dashboard and apps accessible."
                } else {
                    "Recommended by ${guideRepo.displayName} so third-party blocklists can never block NextDNS itself."
                },
                fixLabelId = "Izinkan",
                fixLabelEn = "Allow",
                fixAction = HealthFixAction.AllowNextDnsDomain,
                scoreDelta = -3,
            )
        }

        if (guideRepo == GuideReferenceRepo.KHANH) {
            val activeNatives = privacy.activeNativeIds
            val activeServices = parentalControl.services.count { it.value }
            if (activeNatives.isNotEmpty() || activeServices > 0) {
                items += HealthCheckItem(
                    id = "kh_legacy_extras",
                    severity = HealthSeverity.INFO,
                    titleId = "Ada sisa setelan di luar panduan khanh0209q",
                    titleEn = "Legacy settings outside khanh0209q found",
                    messageId = "khanh0209q membiarkan Native Tracking & Blokir Aplikasi/Layanan kosong agar tidak redundan dengan HaGeZi. Anda bisa membersihkannya lewat opsi Terapkan panduan.",
                    messageEn = "khanh0209q leaves Native Tracking and Websites/Apps/Games empty to avoid redundancy with HaGeZi. You can clear them via the Apply Guide dialog.",
                )
            }
        }

        val sortedItems = items.sortedBy {
            when (it.severity) {
                HealthSeverity.WARNING -> 0
                HealthSeverity.INFO -> 1
                HealthSeverity.GOOD -> 2
            }
        }
        return ProfileHealthReport(
            score = score.coerceIn(0, 100),
            items = sortedItems,
        )
    }

    /**
     * Real-time safety check while a user types a domain in AddDomainDialog to prevent accidental
     * breakage of daily apps, Denylist/Allowlist conflicts, or accidental global ad whitelisting.
     */
    fun analyzeDomainInput(
        rawDomain: String,
        targetList: DomainListType,
        oppositeActiveDomainsLower: Set<String>,
        guideExemptDomains: Set<String> = emptySet(),
    ): DomainSafetyHint? {
        val domain = normalizeDomainInput(rawDomain).removePrefix("*.")
        if (domain.isEmpty()) return null

        if (targetList == DomainListType.DENYLIST) {
            // Hard blocks first: no override path exists for these in the UI.
            if (matchesRootOrSubdomain(domain, "nextdns.io")) {
                return DomainSafetyHint(
                    level = DomainSafetyLevel.HARD_BLOCK,
                    messageId = "Tidak bisa memblokir $domain: ini adalah domain NextDNS sendiri. Memblokirnya dapat memutus sinkronisasi aplikasi ini (api.nextdns.io) dari semua perangkat profil ini.",
                    messageEn = "Cannot block $domain: this is NextDNS's own domain. Blocking it can cut this app's sync (api.nextdns.io) off from every device using this profile.",
                    matchedRoot = "nextdns.io",
                )
            }
            if (domain.lowercase(Locale.ROOT) in exemptSetOf(guideExemptDomains)) {
                return null
            }
            if (!domain.contains('.')) {
                return if (domain in megaTlds) {
                    DomainSafetyHint(
                        level = DomainSafetyLevel.HARD_BLOCK,
                        messageId = "Tidak bisa memblokir .$domain: itu akan memblokir hampir semua situs dengan akhiran tersebut.",
                        messageEn = "Cannot block .$domain: that would block almost every site with this ending.",
                        matchedRoot = domain,
                    )
                } else {
                    DomainSafetyHint(
                        level = DomainSafetyLevel.CRITICAL,
                        messageId = "Hati-hati: .$domain adalah satu akhiran domain utuh. Memblokirnya memengaruhi semua situs dengan akhiran itu di semua perangkat profil ini.",
                        messageEn = "Careful: .$domain is an entire domain ending. Blocking it affects every site with that ending on all devices using this profile.",
                        matchedRoot = domain,
                    )
                }
            }
            matchedCriticalRoot(domain)?.let { root ->
                return DomainSafetyHint(
                    level = DomainSafetyLevel.CRITICAL,
                    messageId = "Hati-hati: $domain berada di bawah $root, layanan harian penting (pesan, notifikasi, perbankan, atau NextDNS). Memblokirnya bisa membuat aplikasi berhenti berfungsi di semua perangkat profil ini.",
                    messageEn = "Careful: $domain sits under $root, an essential daily service (messaging, notifications, banking, or NextDNS). Blocking it may break apps on all devices using this profile.",
                    matchedRoot = root,
                )
            }
        }

        if (domain in oppositeActiveDomainsLower) {
            return if (targetList == DomainListType.DENYLIST) {
                DomainSafetyHint(
                    level = DomainSafetyLevel.WARNING,
                    messageId = "Domain ini sedang aktif di Allowlist. Di NextDNS, Allowlist selalu menang sehingga blokir tidak akan berlaku sebelum dihapus/dijeda dari Allowlist.",
                    messageEn = "This domain is currently active in Allowlist. In NextDNS, Allowlist always overrides Denylist.",
                )
            } else {
                DomainSafetyHint(
                    level = DomainSafetyLevel.INFO,
                    messageId = "Domain ini ada di Denylist — menambahkannya ke Allowlist akan otomatis membatalkan pemblokirannya.",
                    messageEn = "This domain is in Denylist — adding it to Allowlist will automatically override the block.",
                )
            }
        }

        if (targetList == DomainListType.ALLOWLIST &&
            sharedGlobalAdDomains.any { ind -> matchesRootOrSubdomain(domain, ind) }
        ) {
            return DomainSafetyHint(
                level = DomainSafetyLevel.WARNING,
                messageId = "Konsekuensi iklan: $domain adalah domain jaringan iklan global. Mengizinkannya bisa membuat lebih banyak iklan muncul di berbagai situs & aplikasi.",
                messageEn = "Ad trade-off: $domain is a shared ad-network domain. Allowing it can let more ads appear across websites and apps.",
            )
        }

        return null
    }
}
