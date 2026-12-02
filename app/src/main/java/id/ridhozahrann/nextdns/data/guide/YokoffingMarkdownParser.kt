package id.ridhozahrann.nextdns.data.guide

import id.ridhozahrann.nextdns.core.util.normalizeDomainInput
import id.ridhozahrann.nextdns.core.util.validateDomain
import id.ridhozahrann.nextdns.data.model.DomainListType
import java.util.Locale

/**
 * Pure-Kotlin defensive Markdown parser for https://github.com/yokoffing/NextDNS-Config/blob/main/README.md
 *
 * Designed to stay resilient to upstream updates:
 * - Reads live ![Enabled]/![Disabled] icons so recommendation flips take effect immediately.
 * - Extracts live TLD lists, log storage location, native brand lists, Denylist & Allowlist domain packs.
 * - Automatically surfaces newly added GitHub headings even before the app ships an update.
 */
object YokoffingMarkdownParser {

    private data class KnownToggleSpec(
        val id: String,
        val section: String,
        val targetSection: String? = null,
        val apiKey: String?,
        val candidateApiKeys: List<String> = emptyList(),
        val headingAliases: Set<String>,
        val title: String,
        val rationale: String,
        val rationaleEn: String,
        val defaultSetAndForgetOverride: Boolean? = null,
        val isOptional: Boolean = false,
        val crossGuideNote: String? = null,
        val crossGuideNoteEn: String? = null,
    )

    private val knownToggleSpecs = listOf(
        // Security
        KnownToggleSpec(
            id = "sec_tif",
            section = "security",
            apiKey = "threatIntelligenceFeeds",
            headingAliases = setOf("threat intelligence feeds"),
            title = "Threat Intelligence Feeds",
            rationale = "Lapisan keamanan dasar untuk memblokir malware dan situs penipuan secara otomatis.",
            rationaleEn = "Baseline security layer that blocks malware and phishing domains automatically.",
        ),
        KnownToggleSpec(
            id = "sec_ai",
            section = "security",
            apiKey = "aiThreatDetection",
            headingAliases = setOf("ai-driven threat detection", "ai threat detection"),
            title = "AI-Driven Threat Detection",
            rationale = "Yokoffing menyarankan nonaktif karena berpotensi memicu salah blokir (false positive).",
            rationaleEn = "Yokoffing recommends keeping off to avoid unnecessary false positives.",
            crossGuideNote = "khanh0209q menyalakannya hanya pada skenario Kantor (OFF di HP & Rumah).",
            crossGuideNoteEn = "khanh0209q enables this only for Office profiles (OFF for Home & Mobile).",
        ),
        KnownToggleSpec(
            id = "sec_gsb",
            section = "security",
            apiKey = "googleSafeBrowsing",
            headingAliases = setOf("google safe browsing"),
            title = "Google Safe Browsing",
            rationale = "Tidak dirancang untuk pemblokiran tingkat DNS; dapat menandai domain CNAME sah sebagai penipuan dan lama diperbaiki.",
            rationaleEn = "Not designed for DNS-level blocking; may flag legitimate CNAME domains and take months to clear.",
        ),
        KnownToggleSpec(
            id = "sec_nrd",
            section = "security",
            apiKey = "nrd",
            headingAliases = setOf("newly registered domains (nrds)", "newly registered domains"),
            title = "Newly Registered Domains (NRD)",
            rationale = "Efektif mencegah phishing baru (<30 hari). Matikan jika ingin konfigurasi benar-benar 'set-and-forget'.",
            rationaleEn = "Blocks domains under 30 days old to stop new phishing; disable for a true set-and-forget setup.",
            defaultSetAndForgetOverride = false,
            isOptional = true,
            crossGuideNote = "Otomatis OFF pada Set & Forget; ON di Balanced/Strict (khanh0209q selalu OFF).",
            crossGuideNoteEn = "Automatically OFF in Set & Forget; ON in Balanced/Strict (khanh0209q keeps OFF).",
        ),
        KnownToggleSpec(
            id = "sec_nad",
            section = "security",
            apiKey = "newlyActiveDomains",
            headingAliases = setOf("newly active domains"),
            title = "Newly Active Domains",
            rationale = "Cenderung memblokir situs sah bertrafik rendah (false positive).",
            rationaleEn = "Tends to block legitimate low-traffic websites (false positives).",
        ),
        KnownToggleSpec(
            id = "sec_free_hosting",
            section = "security",
            apiKey = "freeHostingDomains",
            headingAliases = setOf("free hosting domains"),
            title = "Free Hosting Domains",
            rationale = "Dibiarkan nonaktif agar tidak memblokir proyek atau situs sah di layanan hosting gratis.",
            rationaleEn = "Kept off so legitimate projects hosted on free platforms stay reachable.",
        ),
        KnownToggleSpec(
            id = "sec_ddns",
            section = "security",
            apiKey = "ddns",
            headingAliases = setOf("dynamic dns hostnames", "dynamic dns"),
            title = "Dynamic DNS (DDNS)",
            rationale = "Memblokir hostname DDNS gratis yang sering disalahgunakan; situs resmi penyedia DDNS tetap dapat diakses.",
            rationaleEn = "Blocks abused free DDNS hostnames while keeping DDNS provider websites reachable.",
        ),
        KnownToggleSpec(
            id = "sec_tunneling",
            section = "security",
            apiKey = "tunnelingEndpoints",
            headingAliases = setOf("tunneling endpoints"),
            title = "Tunneling Endpoints",
            rationale = "Memblokir endpoint tunnel berisiko. Perhatian: dapat memengaruhi alur kerja developer atau akses server rumah jarak jauh.",
            rationaleEn = "Blocks risky tunneling endpoints; may affect developer workflows or remote home servers.",
            isOptional = true,
            crossGuideNote = "Peringatan developer: dapat memutus ngrok/Cloudflare Tunnel/remote server (khanh0209q memilih OFF).",
            crossGuideNoteEn = "Developer note: may break ngrok, Cloudflare Tunnel, or home-server access (khanh0209q sets OFF).",
        ),
        KnownToggleSpec(
            id = "sec_residential_hosting",
            section = "security",
            apiKey = "residentialHosting",
            headingAliases = setOf("residential hosting"),
            title = "Residential Hosting",
            rationale = "Dibiarkan nonaktif secara default menurut panduan Yokoffing.",
            rationaleEn = "Left disabled by default per Yokoffing's guide.",
        ),
        KnownToggleSpec(
            id = "sec_untrusted_certs",
            section = "security",
            apiKey = "untrustedCertificates",
            headingAliases = setOf("untrusted certificates"),
            title = "Untrusted Certificates",
            rationale = "Validasi sertifikat umumnya sudah ditangani langsung oleh browser.",
            rationaleEn = "Certificate validation is already handled by your browser.",
            crossGuideNote = "OFF di Yokoffing (validasi browser), ON di khanh0209q untuk memblokir C2 bersertifikat palsu.",
            crossGuideNoteEn = "OFF in Yokoffing (handled by browser), ON in khanh0209q to block untrusted-cert C2.",
        ),
        KnownToggleSpec(
            id = "sec_data_drop",
            section = "security",
            apiKey = "dataDropServices",
            headingAliases = setOf("data drop services"),
            title = "Data Drop Services",
            rationale = "Dibiarkan nonaktif agar layanan berbagi berkas/paste sah tidak ikut terblokir.",
            rationaleEn = "Left disabled so legitimate file-sharing and paste services remain accessible.",
        ),
        KnownToggleSpec(
            id = "sec_dns_payload",
            section = "security",
            apiKey = "dnsPayloadDelivery",
            headingAliases = setOf("dns payload delivery"),
            title = "Disrupt DNS Payload Delivery",
            rationale = "Mengganggu pengiriman muatan berbahaya melalui kueri DNS.",
            rationaleEn = "Disrupts malicious payload delivery over DNS queries.",
            crossGuideNote = "ON di Yokoffing; khanh0209q mematikannya sementara demi kehati-hatian pada TXT/HTTPS record besar.",
            crossGuideNoteEn = "ON in Yokoffing; khanh0209q keeps OFF cautiously around large TXT/HTTPS records.",
        ),
        KnownToggleSpec(
            id = "sec_rebinding",
            section = "security",
            apiKey = "dnsRebinding",
            headingAliases = setOf("local network addresses", "dns rebinding protection", "dns rebinding"),
            title = "DNS Rebinding / Local Network",
            rationale = "Mencegah situs luar mengakses perangkat jaringan lokal (router, NAS, printer) lewat DNS.",
            rationaleEn = "Prevents external sites from accessing local network devices (router, NAS, printer) via DNS.",
            crossGuideNote = "Jika sering login Wi-Fi kafe/bandara (captive portal), pertimbangkan khanh0209q HP & Laptop yang menonaktifkan ini.",
            crossGuideNoteEn = "If Wi-Fi captive portals fail at cafés/airports, khanh0209q Phone & Laptop sets this OFF.",
        ),
        KnownToggleSpec(
            id = "sec_cryptojacking",
            section = "security",
            apiKey = "cryptojacking",
            headingAliases = setOf("cryptocurrency mining", "cryptojacking protection", "cryptojacking"),
            title = "Cryptojacking Protection",
            rationale = "Nonaktif jika sudah memakai blocklist HaGeZi (sudah tercakup). Biarkan aktif jika memakai blocklist lain.",
            rationaleEn = "Keep off when using HaGeZi (already included); enable if using other blocklists.",
            isOptional = true,
            crossGuideNote = "OFF di Yokoffing karena HaGeZi sudah mencakupnya (khanh0209q tetap menyalakan ON).",
            crossGuideNoteEn = "OFF in Yokoffing since HaGeZi covers cryptomining (khanh0209q leaves ON).",
        ),
        KnownToggleSpec(
            id = "sec_decentralized_web",
            section = "security",
            apiKey = "decentralizedWebGateways",
            headingAliases = setOf("decentralized web gateways"),
            title = "Decentralized Web Gateways",
            rationale = "Memblokir gateway web terdesentralisasi (seperti IPFS publik) yang sering dimanfaatkan untuk phishing.",
            rationaleEn = "Blocks decentralized web gateways often abused for phishing.",
        ),
        KnownToggleSpec(
            id = "sec_parking",
            section = "security",
            apiKey = "parking",
            headingAliases = setOf("parked domains"),
            title = "Parked Domains",
            rationale = "Memblokir domain kosong yang hanya menampilkan halaman iklan dan pelacak.",
            rationaleEn = "Blocks inactive parked domains that only display ads and trackers.",
        ),
        KnownToggleSpec(
            id = "sec_high_risk_tlds",
            section = "security",
            apiKey = "highRiskTlds",
            headingAliases = setOf("high-risk tlds"),
            title = "High-Risk TLDs",
            rationale = "Dibiarkan nonaktif untuk set-and-forget agar tidak memblokir domain sah secara berlebihan.",
            rationaleEn = "Kept off for set-and-forget setups to prevent overblocking legitimate domains.",
            isOptional = true,
        ),
        KnownToggleSpec(
            id = "sec_dga",
            section = "security",
            apiKey = "algorithmicallyGeneratedDomains",
            headingAliases = setOf("domain generation algorithms", "domain generation algorithms (dga)", "algorithmically generated domains"),
            title = "Algorithmically Generated Domains (DGA)",
            rationale = "Memblokir domain acak milik malware melalui field resmi algorithmicallyGeneratedDomains.",
            rationaleEn = "Blocks algorithmically generated malware domains via algorithmicallyGeneratedDomains.",
        ),
        KnownToggleSpec(
            id = "sec_csam",
            section = "security",
            targetSection = "settings",
            apiKey = "csam",
            headingAliases = setOf("block child sexual abuse material", "child sexual abuse material", "csam"),
            title = "Child Sexual Abuse Material (CSAM)",
            rationale = "Selalu disarankan aktif untuk memblokir konten ilegal CSAM tanpa risiko salah blokir.",
            rationaleEn = "Always recommended on to block CSAM content with zero false positives.",
        ),

        // Privacy
        KnownToggleSpec(
            id = "priv_rotating_ads",
            section = "privacy",
            apiKey = "rotatingAdDomains",
            headingAliases = setOf("block rotating ad domains", "rotating ad domains"),
            title = "Block Rotating Ad Domains",
            rationale = "Memblokir domain iklan yang terus berubah-ubah untuk menghindari filter biasa.",
            rationaleEn = "Blocks rotating ad domains designed to evade standard filter lists.",
        ),
        KnownToggleSpec(
            id = "priv_disguised",
            section = "privacy",
            apiKey = "disguisedTrackers",
            headingAliases = setOf("block disguised third-party trackers", "disguised third-party trackers"),
            title = "Disguised Third-Party Trackers",
            rationale = "Yokoffing menyarankan nonaktif karena dapat memblokir domain referral meski Allow Tracking Links aktif, sementara NextDNS sudah memblokir CNAME secara default.",
            rationaleEn = "Keep off so Allow Tracking Links works properly; NextDNS already strips CNAME trackers by default.",
        ),
        KnownToggleSpec(
            id = "priv_affiliate",
            section = "privacy",
            apiKey = "allowAffiliate",
            headingAliases = setOf("allow tracking links", "allow affiliate & tracking links"),
            title = "Allow Affiliate & Tracking Links",
            rationale = "Disarankan aktif agar tautan di email/promo tidak rusak. NextDNS menyembunyikan IP Anda otomatis lewat TCP proxying.",
            rationaleEn = "Recommended on so email and referral links keep working; NextDNS hides your IP via TCP proxying.",
        ),

        // Parental Control
        KnownToggleSpec(
            id = "par_yt",
            section = "parentalControl",
            apiKey = "youtubeRestrictedMode",
            headingAliases = setOf("youtube restricted mode"),
            title = "YouTube Restricted Mode",
            rationale = "Nonaktif untuk profil umum agar video edukasi/komentar tidak tersembunyi (aktifkan hanya di profil anak).",
            rationaleEn = "Keep off on general profiles so educational videos and comments are not hidden.",
            isOptional = true,
        ),
        KnownToggleSpec(
            id = "par_bypass",
            section = "parentalControl",
            apiKey = "blockBypass",
            headingAliases = setOf("block bypass methods"),
            title = "Block Bypass Methods",
            rationale = "Nonaktif karena sering menyebabkan gangguan tak terduga pada VPN, Private Relay, dan fitur keamanan browser.",
            rationaleEn = "Keep off because it frequently causes unexpected breakage on VPNs, Private Relay, and browsers.",
        ),

        // Settings
        KnownToggleSpec(
            id = "set_blockpage",
            section = "settings",
            apiKey = "blockPage.enabled",
            headingAliases = setOf("block page"),
            title = "Block Page",
            rationale = "Yokoffing menyarankan nonaktif karena bisa mematahkan PayPal 2FA, Teams, aplikasi perbankan, dan navigasi HTTPS jika tanpa NextDNS Root CA.",
            rationaleEn = "Keep off: Block Page breaks PayPal 2FA, Microsoft Teams, and banking apps unless NextDNS Root CA is installed.",
        ),
        KnownToggleSpec(
            id = "set_ecs",
            section = "settings",
            apiKey = "performance.ecs",
            headingAliases = setOf("anonymized edns client subnet"),
            title = "Anonymized EDNS Client Subnet",
            rationale = "Aktifkan untuk mendapatkan rute server CDN terdekat dan tercepat tanpa mengekspos IP lengkap Anda.",
            rationaleEn = "Enable for optimal CDN routing without exposing your exact IP address.",
            crossGuideNote = "ON di Yokoffing (rute CDN optimal); khanh0209q memilih OFF bila sudah ada server NextDNS lokal.",
            crossGuideNoteEn = "ON in Yokoffing for CDN routing; khanh0209q sets OFF when local NextDNS servers exist.",
        ),
        KnownToggleSpec(
            id = "set_cacheboost",
            section = "settings",
            apiKey = "performance.cacheBoost",
            headingAliases = setOf("cache boost"),
            title = "Cache Boost",
            rationale = "Mempercepat resolusi DNS dan menghemat kuota kueri bulanan NextDNS.",
            rationaleEn = "Speeds up DNS resolution and reduces monthly query quota usage.",
            crossGuideNote = "ON di Yokoffing; khanh0209q memilih OFF default demi akurasi TTL (opsional ON di HP/Laptop).",
            crossGuideNoteEn = "ON in Yokoffing; khanh0209q defaults OFF for TTL accuracy (optional ON on Phone & Laptop).",
        ),
        KnownToggleSpec(
            id = "set_cname_flattening",
            section = "settings",
            apiKey = "performance.cnameFlattening",
            headingAliases = setOf("cname flattening"),
            title = "CNAME Flattening",
            rationale = "Disarankan nonaktif karena berpotensi mengganggu Yahoo Mail dan menimbulkan konflik dengan beberapa blocklist.",
            rationaleEn = "Keep off: may break Yahoo Mail and conflict with some DNS blocklists.",
        ),
        KnownToggleSpec(
            id = "set_bypass_age",
            section = "settings",
            apiKey = "bav",
            headingAliases = setOf("bypass age verification"),
            title = "Bypass Age Verification",
            rationale = "Direkomendasikan aktif oleh panduan Yokoffing terbaru.",
            rationaleEn = "Recommended enabled in the latest Yokoffing guide.",
            crossGuideNote = "Perhatian profil keluarga/anak: melewati verifikasi usia situs dewasa. Matikan di profil keluarga (khanh0209q memilih OFF).",
            crossGuideNoteEn = "Family note: bypasses age checks on adult sites. Keep OFF on family/child profiles (khanh0209q sets OFF).",
        ),
        KnownToggleSpec(
            id = "set_web3",
            section = "settings",
            apiKey = "web3",
            headingAliases = setOf("web3"),
            title = "Web3 Domain Resolution",
            rationale = "Biarkan nonaktif kecuali Anda rutin mengakses domain berbasis kripto/Web3.",
            rationaleEn = "Leave disabled unless you regularly visit Web3/crypto domains.",
        ),
    )

    private val nativeBrandMap = mapOf(
        "windows" to "windows",
        "apple" to "apple",
        "samsung" to "samsung",
        "xiaomi" to "xiaomi",
        "huawei" to "huawei",
        "amazon alexa" to "alexa",
        "alexa" to "alexa",
        "roku" to "roku",
        "sonos" to "sonos",
        "lg" to "lg",
    )

    private val htmlTagRegex = Regex("<[^>]+>")
    private val markdownLinkRegex = Regex("\\[([^\\]]+)]\\([^)]+\\)")
    private val emojiShortcodeRegex = Regex(":[a-z0-9_+-]+:")
    private val whitespaceRegex = Regex("\\s+")
    private val enabledBadgeRegex = Regex("!\\[enabled]\\([^)]*\\)|icons/enabled\\.svg", RegexOption.IGNORE_CASE)
    private val disabledBadgeRegex = Regex("!\\[disabled]\\([^)]*\\)|icons/disabled\\.svg", RegexOption.IGNORE_CASE)
    private val h1Regex = Regex("^#\\s+(.+)$")
    private val h2Regex = Regex("^##\\s+(.+)$")
    private val h3Regex = Regex("^###\\s+(.+)$")
    private val tldLineRegex = Regex("^\\.([a-z0-9-]{2,24})$")
    private val parentheticalSuffixRegex = Regex("\\s*\\([^)]*\\)\\s*$")

    fun parse(
        markdown: String,
        source: GuideSource = GuideSource.BUNDLED,
        lastSyncedAtMillis: Long? = null,
        etag: String? = null,
    ): YokoffingGuideData {
        val sections = splitTopLevelSections(markdown)

        val toggles = mutableListOf<YokoffingToggleItem>()
        val seenIds = mutableSetOf<String>()
        var recommendedTlds = emptyList<String>()
        var recommendedNativeBrands = emptyList<String>()
        var recommendedLogLocation: String? = "ch"
        val blocklistTiers = linkedMapOf<YokoffingTier, YokoffingBlocklistTierPlan>()

        // Parse toggle sections: Security, Privacy, Parental Control, Settings
        val toggleSectionMap = listOf(
            "security" to sections["security"],
            "privacy" to sections["privacy"],
            "parentalControl" to sections["parentalControl"],
            "settings" to sections["settings"],
        )

        for ((sectionKey, sectionBody) in toggleSectionMap) {
            if (sectionBody.isNullOrBlank()) continue
            val subSections = splitH2SubSections(sectionBody)
            for ((rawHeading, body) in subSections) {
                val cleanHeading = cleanHeadingText(rawHeading)
                val normHeading = cleanHeading.lowercase(Locale.ROOT)

                if (sectionKey == "security" && normHeading.contains("top-level domains")) {
                    val parsed = parseTlds(body)
                    if (parsed.isNotEmpty()) recommendedTlds = parsed
                    continue
                }
                if (sectionKey == "privacy" && normHeading.startsWith("blocklists")) {
                    parseBlocklistTiers(body, blocklistTiers)
                    continue
                }
                if (sectionKey == "privacy" && normHeading.startsWith("native tracking protection")) {
                    val parsed = parseNativeBrands(body)
                    if (parsed.isNotEmpty()) recommendedNativeBrands = parsed
                    continue
                }
                if (sectionKey == "settings" && normHeading == "logs") {
                    recommendedLogLocation = parseLogLocation(body) ?: recommendedLogLocation
                    continue
                }

                val recommendedState = detectEnabledState(body) ?: continue
                val matchedSpec = findSpec(sectionKey, normHeading)
                val hasSetAndForgetSkip = body.contains("set-and-forget", ignoreCase = true) &&
                    (body.contains("disable this setting", ignoreCase = true) ||
                        body.contains("skip this step", ignoreCase = true))

                if (matchedSpec != null) {
                    if (seenIds.add(matchedSpec.id)) {
                        val setAndForget = when {
                            matchedSpec.defaultSetAndForgetOverride != null -> matchedSpec.defaultSetAndForgetOverride
                            hasSetAndForgetSkip -> false
                            else -> null
                        }
                        toggles += YokoffingToggleItem(
                            id = matchedSpec.id,
                            section = matchedSpec.targetSection ?: sectionKey,
                            apiKey = matchedSpec.apiKey,
                            candidateApiKeys = matchedSpec.candidateApiKeys,
                            heading = cleanHeading,
                            title = matchedSpec.title,
                            recommended = recommendedState,
                            setAndForgetOverride = setAndForget,
                            rationale = matchedSpec.rationale,
                            rationaleEn = matchedSpec.rationaleEn,
                            crossGuideNote = matchedSpec.crossGuideNote,
                            crossGuideNoteEn = matchedSpec.crossGuideNoteEn,
                            isOptional = matchedSpec.isOptional || hasSetAndForgetSkip,
                            isNewFromGitHub = false,
                        )
                    }
                } else {
                    val dynamicId = "gh_${sectionKey}_${YokoffingToggleItem.normalizeMatchToken(cleanHeading)}"
                    if (seenIds.add(dynamicId)) {
                        val extractedNote = extractBestCalloutOrNote(body)
                        toggles += YokoffingToggleItem(
                            id = dynamicId,
                            section = sectionKey,
                            apiKey = null,
                            candidateApiKeys = emptyList(),
                            heading = cleanHeading,
                            title = cleanHeading,
                            recommended = recommendedState,
                            setAndForgetOverride = if (hasSetAndForgetSkip) false else null,
                            rationale = extractedNote
                                ?: "Rekomendasi baru dari repo GitHub Yokoffing (${if (recommendedState) "Aktifkan" else "Nonaktifkan"}).",
                            rationaleEn = extractedNote
                                ?: "New recommendation from Yokoffing's GitHub guide (${if (recommendedState) "Enable" else "Disable"}).",
                            isOptional = hasSetAndForgetSkip,
                            isNewFromGitHub = true,
                        )
                    }
                }
            }
        }

        // Ensure all 3 tiers always exist even if upstream table formatting changes
        YokoffingTier.entries.forEach { tier ->
            blocklistTiers.putIfAbsent(tier, YokoffingGuideData.defaultBlocklistPlan(tier))
        }

        val denylistPacks = sections["denylist"]?.let {
            parseDomainPacks(it, DomainListType.DENYLIST)
        }.orEmpty()

        val allowlistPacks = sections["allowlist"]?.let {
            parseDomainPacks(it, DomainListType.ALLOWLIST)
        }.orEmpty()

        return YokoffingGuideData(
            toggles = toggles,
            blocklistTiers = blocklistTiers,
            recommendedNativeBrands = recommendedNativeBrands.ifEmpty {
                listOf("windows", "apple", "samsung", "xiaomi", "huawei", "alexa", "roku", "sonos", "lg")
            },
            recommendedTlds = recommendedTlds,
            recommendedLogLocation = recommendedLogLocation,
            denylistPacks = denylistPacks,
            allowlistPacks = allowlistPacks,
            source = source,
            lastSyncedAtMillis = lastSyncedAtMillis,
            etag = etag,
        )
    }

    private fun splitTopLevelSections(markdown: String): Map<String, String> {
        val result = linkedMapOf<String, StringBuilder>()
        var currentKey: String? = null
        var inCodeBlock = false

        for (rawLine in markdown.lineSequence()) {
            val trimmed = rawLine.trim()
            if (trimmed.startsWith("```")) {
                inCodeBlock = !inCodeBlock
            }
            if (!inCodeBlock) {
                val h1Match = h1Regex.matchEntire(trimmed)
                if (h1Match != null) {
                    val clean = cleanHeadingText(h1Match.groupValues[1]).lowercase(Locale.ROOT)
                    currentKey = when {
                        clean.startsWith("security") -> "security"
                        clean.startsWith("privacy") -> "privacy"
                        clean.startsWith("parental control") -> "parentalControl"
                        clean.startsWith("denylist") -> "denylist"
                        clean.startsWith("allowlist") -> "allowlist"
                        clean.startsWith("settings") -> "settings"
                        else -> null // Stop at FAQ, Mentions, Guidelines, etc.
                    }
                    if (currentKey != null) {
                        result.getOrPut(currentKey) { StringBuilder() }
                    }
                    continue
                }
            }
            if (currentKey != null) {
                result[currentKey]?.appendLine(rawLine)
            }
        }
        return result.mapValues { it.value.toString() }
    }

    private fun splitH2SubSections(sectionMarkdown: String): List<Pair<String, String>> {
        val items = mutableListOf<Pair<String, StringBuilder>>()
        var inCodeBlock = false

        for (rawLine in sectionMarkdown.lineSequence()) {
            val trimmed = rawLine.trim()
            if (trimmed.startsWith("```")) {
                inCodeBlock = !inCodeBlock
            }
            if (!inCodeBlock) {
                val match = h2Regex.matchEntire(trimmed)
                if (match != null) {
                    items += match.groupValues[1] to StringBuilder()
                    continue
                }
            }
            items.lastOrNull()?.second?.appendLine(rawLine)
        }
        return items.map { it.first to it.second.toString() }
    }

    private fun detectEnabledState(body: String): Boolean? {
        val hasEnabled = enabledBadgeRegex.containsMatchIn(body)
        val hasDisabled = disabledBadgeRegex.containsMatchIn(body)
        return when {
            hasEnabled && !hasDisabled -> true
            hasDisabled && !hasEnabled -> false
            else -> null
        }
    }

    private fun findSpec(section: String, normalizedHeading: String): KnownToggleSpec? {
        return knownToggleSpecs.firstOrNull { spec ->
            spec.section == section && spec.headingAliases.any { alias ->
                normalizedHeading == alias || normalizedHeading.startsWith(alias)
            }
        }
    }

    private fun parseTlds(body: String): List<String> {
        val tlds = linkedSetOf<String>()
        for (line in body.lineSequence()) {
            val token = line.trim().lowercase(Locale.ROOT)
            val match = tldLineRegex.matchEntire(token)
            if (match != null) {
                tlds += match.groupValues[1]
            }
        }
        return tlds.toList()
    }

    private fun parseNativeBrands(body: String): List<String> {
        val brands = linkedSetOf<String>()
        for (line in body.lineSequence()) {
            val cleaned = line.trim().lowercase(Locale.ROOT)
            nativeBrandMap[cleaned]?.let { brands += it }
        }
        return brands.toList()
    }

    private fun parseLogLocation(body: String): String? {
        val lower = body.lowercase(Locale.ROOT)
        return when {
            lower.contains("switzerland") -> "ch"
            lower.contains("european union") || lower.contains("europe") -> "eu"
            lower.contains("united states") -> "us"
            else -> null
        }
    }

    private fun parseBlocklistTiers(
        body: String,
        out: MutableMap<YokoffingTier, YokoffingBlocklistTierPlan>,
    ) {
        val removeDefault = body.contains("remove", ignoreCase = true) &&
            body.contains("nextdns-recommended", ignoreCase = true)

        for (line in body.lineSequence()) {
            val trimmed = line.trim()
            if (!trimmed.startsWith("|")) continue
            val lower = trimmed.lowercase(Locale.ROOT)
            when {
                lower.contains("pro++") -> {
                    out[YokoffingTier.STRICT] = YokoffingGuideData.defaultBlocklistPlan(YokoffingTier.STRICT)
                        .copy(removeNextDnsRecommended = removeDefault)
                }
                lower.contains("**pro**") || (lower.contains("multi") && lower.contains("pro") && !lower.contains("pro++")) -> {
                    out[YokoffingTier.RECOMMENDED] = YokoffingGuideData.defaultBlocklistPlan(YokoffingTier.RECOMMENDED)
                        .copy(removeNextDnsRecommended = removeDefault)
                }
                lower.contains("normal") -> {
                    val lists = buildList {
                        add("hagezi-multi-normal")
                        if (lower.contains("oisd")) add("oisd")
                    }
                    out[YokoffingTier.SET_AND_FORGET] = YokoffingGuideData.defaultBlocklistPlan(YokoffingTier.SET_AND_FORGET)
                        .copy(
                            recommendedBlocklistIds = lists,
                            removeNextDnsRecommended = removeDefault,
                        )
                }
            }
        }
    }

    private fun parseDomainPacks(
        sectionMarkdown: String,
        listType: DomainListType,
    ): List<YokoffingDomainPack> {
        val groups = mutableListOf<Pair<String, StringBuilder>>()
        for (rawLine in sectionMarkdown.lineSequence()) {
            val match = h3Regex.matchEntire(rawLine.trim())
            if (match != null) {
                groups += match.groupValues[1] to StringBuilder()
            } else {
                groups.lastOrNull()?.second?.appendLine(rawLine)
            }
        }

        val packs = mutableListOf<YokoffingDomainPack>()
        for ((rawTitle, bodyBuilder) in groups) {
            val title = cleanHeadingText(rawTitle)
            if (title.isBlank()) continue
            val body = bodyBuilder.toString()

            // Split into primary and caution sub-blocks if a [!CAUTION] appears after domains
            val primaryDomains = linkedSetOf<String>()
            val cautionDomains = linkedSetOf<String>()
            var seenCautionAfterDomain = false
            var hasCautionAnywhere = false

            for (rawLine in body.lineSequence()) {
                val trimmed = rawLine.trim()
                if (trimmed.contains("[!CAUTION]", ignoreCase = true) ||
                    trimmed.contains(":warning:", ignoreCase = true)
                ) {
                    hasCautionAnywhere = true
                    if (primaryDomains.isNotEmpty()) {
                        seenCautionAfterDomain = true
                    }
                    continue
                }

                // Domain entries in yokoffing README are indented with tab (sometimes preceded by spaces) or >=4 spaces
                val leadingWhitespace = rawLine.takeWhile { it == ' ' || it == '\t' }
                val isIndented = leadingWhitespace.contains('\t') || leadingWhitespace.length >= 4
                if (!isIndented) continue

                val candidate = trimmed
                    .replace(parentheticalSuffixRegex, "")
                    .trim()
                if (candidate.isEmpty() || candidate.startsWith("<") || candidate.startsWith("#")) continue

                val normalized = normalizeDomainInput(candidate)
                if (validateDomain(normalized) == null) {
                    if (seenCautionAfterDomain) {
                        cautionDomains += normalized
                    } else {
                        primaryDomains += normalized
                    }
                }
            }

            val slug = YokoffingToggleItem.normalizeMatchToken(title).ifEmpty { "pack_${packs.size}" }
            val prefix = if (listType == DomainListType.DENYLIST) "deny" else "allow"

            if (primaryDomains.isNotEmpty()) {
                val isNextDnsEssential = listType == DomainListType.ALLOWLIST &&
                    primaryDomains.any { it == "nextdns.io" }
                val descId = buildPackDescription(
                    title = title,
                    listType = listType,
                    isEssential = isNextDnsEssential,
                    isExtraCaution = false,
                    body = body,
                    isEnglish = false,
                )
                val descEn = buildPackDescription(
                    title = title,
                    listType = listType,
                    isEssential = isNextDnsEssential,
                    isExtraCaution = false,
                    body = body,
                    isEnglish = true,
                )
                val domainsList = primaryDomains.toList()
                val consequenceInfo = buildPackConsequence(
                    title = title,
                    listType = listType,
                    domains = domainsList,
                    isEssential = isNextDnsEssential,
                    isExtraCaution = false,
                    body = body,
                )
                packs += YokoffingDomainPack(
                    id = "${prefix}_$slug",
                    listType = listType,
                    title = if (cautionDomains.isNotEmpty()) "$title (Utama)" else title,
                    titleEn = if (cautionDomains.isNotEmpty()) "$title (Primary)" else title,
                    description = descId,
                    descriptionEn = descEn,
                    consequence = consequenceInfo.idText,
                    consequenceEn = consequenceInfo.enText,
                    domains = domainsList,
                    isEssential = isNextDnsEssential,
                    isCaution = hasCautionAnywhere && cautionDomains.isEmpty(),
                    hasTradeoffWarning = consequenceInfo.isWarning,
                )
            }

            if (cautionDomains.isNotEmpty()) {
                val extraDomainsList = cautionDomains.toList()
                val extraConsequence = buildPackConsequence(
                    title = title,
                    listType = listType,
                    domains = extraDomainsList,
                    isEssential = false,
                    isExtraCaution = true,
                    body = body,
                )
                packs += YokoffingDomainPack(
                    id = "${prefix}_${slug}_extra",
                    listType = listType,
                    title = "$title (Ketat / Ekstra)",
                    titleEn = "$title (Strict / Extra)",
                    description = "Domain tambahan bersifat agresif — hanya untuk profil sangat ketat (dapat memengaruhi pemuatan gambar eksternal di Apple Mail).",
                    descriptionEn = "Aggressive extra domains — only for strict profiles (may prevent external images from loading in Apple Mail).",
                    consequence = extraConsequence.idText,
                    consequenceEn = extraConsequence.enText,
                    domains = extraDomainsList,
                    isEssential = false,
                    isCaution = true,
                    hasTradeoffWarning = true,
                )
            }
        }
        return packs
    }

    private data class PackConsequenceInfo(
        val idText: String?,
        val enText: String?,
        val isWarning: Boolean,
    )

    private val sharedAdDomainIndicators = listOf(
        "doubleclick.net",
        "imasdk.googleapis.com",
        "googlesyndication.com",
        "googleadservices.com",
        "scorecardresearch.com",
        "demdex.net",
    )

    private fun buildPackConsequence(
        title: String,
        listType: DomainListType,
        domains: List<String>,
        isEssential: Boolean,
        isExtraCaution: Boolean,
        body: String,
    ): PackConsequenceInfo {
        val lowerTitle = title.lowercase(Locale.ROOT)
        val lowerDomains = domains.map { it.lowercase(Locale.ROOT) }
        val matchedAdDomains = lowerDomains.filter { d ->
            sharedAdDomainIndicators.any { ind -> d == ind || d.endsWith(".$ind") }
        }

        if (isEssential) {
            return PackConsequenceInfo(
                idText = "Aman tanpa risiko iklan/pelacakan: Hanya mengizinkan domain resmi NextDNS agar akses dashboard & konfigurasi Anda tidak pernah ikut terblokir blocklist ketat.",
                enText = "Safe with zero ad or privacy downside: Only allows NextDNS itself so strict third-party blocklists never block your NextDNS access.",
                isWarning = false,
            )
        }

        if (listType == DomainListType.DENYLIST) {
            if (isExtraCaution) {
                return PackConsequenceInfo(
                    idText = "Perhatian: Memblokir domain tambahan ini dapat mencegah gambar eksternal dimuat di Apple Mail. Hanya diperlukan jika Anda memakai profil sangat ketat.",
                    enText = "Caution: Blocking these extra domains may prevent external images from loading in Apple Mail. Only needed for very aggressive profiles.",
                    isWarning = true,
                )
            }
            if (lowerTitle.contains("icloud private relay")) {
                return PackConsequenceInfo(
                    idText = "Dampak: Mencegah perangkat Apple melewati filter NextDNS lewat iCloud Private Relay. Fitur penyembunyi IP Safari milik Apple akan nonaktif di jaringan ini.",
                    enText = "Impact: Stops Apple devices from bypassing NextDNS via iCloud Private Relay. Apple's Safari IP-relay feature will be disabled on this network.",
                    isWarning = false,
                )
            }
        }

        return when {
            lowerTitle.contains("paramount") -> PackConsequenceInfo(
                idText = "Konsekuensi iklan: Paket ini mengizinkan domain jaringan iklan global seperti pubads.g.doubleclick.net, imasdk.googleapis.com, dan partnerad.l.doubleclick.net. Karena banyak situs memakai domain ini, mengaktifkannya dapat membuat lebih banyak iklan muncul di situs web dan aplikasi lain — bukan hanya Paramount+.",
                enText = "Ad trade-off: This pack allows shared ad-network domains like pubads.g.doubleclick.net, imasdk.googleapis.com, and partnerad.l.doubleclick.net. Because many sites use these domains for ads, allowing them can cause more ads to appear across other websites and apps, not just Paramount+.",
                isWarning = true,
            )

            lowerTitle.contains("cbs") -> PackConsequenceInfo(
                idText = "Konsekuensi iklan: Paket ini mencakup pubads.g.doubleclick.net (jaringan iklan Google) dan tags.tiqcdn.com. Mengaktifkannya dapat membuat iklan lebih banyak muncul di situs web dan aplikasi lain.",
                enText = "Ad trade-off: Includes pubads.g.doubleclick.net (Google's ad network) and tags.tiqcdn.com. Allowing it may let more ads appear on other websites and apps you visit.",
                isWarning = true,
            )

            lowerTitle.contains("hulu") -> PackConsequenceInfo(
                idText = "Konsekuensi iklan: Mengizinkan domain penayang iklan Hulu (ads-fa-darwin.hulustream.com) agar pemutaran video tidak macet, namun iklan di dalam aplikasi Hulu akan tetap tampil.",
                enText = "Ad trade-off: Allows Hulu's ad-serving domain (ads-fa-darwin.hulustream.com) so playback doesn't stall, meaning in-app Hulu ads will be displayed.",
                isWarning = true,
            )

            lowerTitle.contains("facebook") || lowerTitle.contains("instagram") -> PackConsequenceInfo(
                idText = "Konsekuensi privasi: Domain Graph API & Connect Meta juga digunakan untuk pelacakan lintas situs dan tombol/widget tersemat. Aktifkan hanya bila aplikasi Facebook atau Instagram gagal memuat.",
                enText = "Privacy trade-off: Meta's Graph API & Connect domains are also used for cross-site tracking and embedded widgets. Enable only if Facebook or Instagram fails to load.",
                isWarning = true,
            )

            lowerTitle.contains("apple device updates") -> PackConsequenceInfo(
                idText = "Konsekuensi privasi: xp.apple.com dikenal sebagai domain pelacakan/analitik Apple, tetapi diperlukan agar pembaruan sistem perangkat Apple bisa berjalan.",
                enText = "Privacy trade-off: xp.apple.com is a known Apple analytics/tracking domain, but it is required for Apple device software updates.",
                isWarning = true,
            )

            lowerTitle.contains("youtube history") -> PackConsequenceInfo(
                idText = "Konsekuensi privasi: Memulihkan sinkronisasi riwayat tontonan YouTube, dengan mengizinkan domain telemetri pemutaran milik Google (s.youtube.com).",
                enText = "Privacy trade-off: Restores YouTube watch history syncing by allowing Google's playback telemetry domain (s.youtube.com).",
                isWarning = false,
            )

            lowerTitle.contains("windows") || lowerTitle.contains("xbox") || lowerTitle.contains("google nest") ||
                lowerTitle.contains("zoom") || lowerTitle.contains("epic games") || lowerTitle.contains("xiaomi") ||
                lowerTitle.contains("nvidia") || lowerTitle.contains("chick-fil-a") -> PackConsequenceInfo(
                idText = "Konsekuensi privasi: Mengizinkan endpoint telemetri/analitik milik layanan ini agar fitur tertentu tidak macet. Aktifkan hanya jika Anda memakai aplikasi tersebut dan mengalami kendala.",
                enText = "Privacy trade-off: Allows telemetry or analytics endpoints for this service so specific features keep working. Enable only if you use this app and encounter breakage.",
                isWarning = false,
            )

            listType == DomainListType.ALLOWLIST && matchedAdDomains.isNotEmpty() -> PackConsequenceInfo(
                idText = "Konsekuensi iklan: Paket ini mengizinkan domain iklan bersama (${matchedAdDomains.take(3).joinToString(", ")}). Mengaktifkannya dapat menyebabkan lebih banyak iklan tampil di situs atau aplikasi lain.",
                enText = "Ad trade-off: Allows shared ad-network domains (${matchedAdDomains.take(3).joinToString(", ")}). Enabling this may cause more ads to appear on other websites and apps.",
                isWarning = true,
            )

            else -> {
                val warningLine = extractWarningLine(body)
                if (warningLine != null) {
                    PackConsequenceInfo(
                        idText = "Perhatian (Panduan Yokoffing): $warningLine",
                        enText = "Note (Yokoffing Guide): $warningLine",
                        isWarning = true,
                    )
                } else if (listType == DomainListType.ALLOWLIST) {
                    PackConsequenceInfo(
                        idText = "Domain pada paket ini akan selalu diizinkan melewati semua blocklist. Aktifkan hanya jika fitur atau situs terkait tidak bisa dimuat.",
                        enText = "Domains in this pack will always bypass all blocklists. Enable only if the related site or app fails to load.",
                        isWarning = false,
                    )
                } else {
                    PackConsequenceInfo(null, null, false)
                }
            }
        }
    }

    private fun extractWarningLine(body: String): String? {
        for (line in body.lineSequence()) {
            val trimmed = line.trim()
            if (trimmed.contains(":warning:", ignoreCase = true)) {
                val cleaned = cleanInlineMarkdown(trimmed.replace(":warning:", "", ignoreCase = true))
                if (cleaned.length >= 12) return cleaned.take(260)
            }
        }
        return null
    }

    private fun buildPackDescription(
        title: String,
        listType: DomainListType,
        isEssential: Boolean,
        isExtraCaution: Boolean,
        body: String,
        isEnglish: Boolean,
    ): String {
        if (isEssential) {
            return if (isEnglish) {
                "Recommended in Allowlist so NextDNS itself is never blocked by third-party filter lists."
            } else {
                "Sangat disarankan di Allowlist agar akses ke NextDNS tidak pernah ikut terblokir oleh blocklist pihak ketiga."
            }
        }
        if (title.contains("iCloud Private Relay", ignoreCase = true) && !isExtraCaution) {
            return if (isEnglish) {
                "Prevents Apple iCloud Private Relay from bypassing NextDNS filtering."
            } else {
                "Mencegah iCloud Private Relay melewati konfigurasi NextDNS di perangkat Apple."
            }
        }
        val note = extractBestCalloutOrNote(body)
        if (!note.isNullOrBlank()) return note
        return if (listType == DomainListType.DENYLIST) {
            if (isEnglish) "Yokoffing Denylist pack for $title." else "Paket domain Denylist dari panduan Yokoffing untuk $title."
        } else {
            if (isEnglish) "Enable if $title breaks under strict blocklists." else "Aktifkan bila fitur $title terganggu oleh blocklist ketat."
        }
    }

    private fun extractBestCalloutOrNote(body: String): String? {
        val calloutLines = mutableListOf<String>()
        var insideCallout = false
        for (line in body.lineSequence()) {
            val trimmed = line.trim()
            if (trimmed.startsWith(">")) {
                val stripped = trimmed.removePrefix(">").trim()
                if (stripped.startsWith("[!")) {
                    insideCallout = true
                    continue
                }
                if (insideCallout && stripped.isNotEmpty()) {
                    calloutLines += stripped
                }
            } else if (insideCallout && calloutLines.isNotEmpty()) {
                break
            }
        }
        if (calloutLines.isNotEmpty()) {
            return cleanInlineMarkdown(calloutLines.joinToString(" ")).take(240)
        }

        // Otherwise take first short plain prose sentence (ignoring badges/tags/links-only)
        for (line in body.lineSequence()) {
            val trimmed = line.trim()
            if (trimmed.isEmpty() ||
                trimmed.startsWith("!") ||
                trimmed.startsWith("<") ||
                trimmed.startsWith(">") ||
                trimmed.startsWith("#") ||
                trimmed.startsWith("|") ||
                trimmed.startsWith("```") ||
                line.startsWith("\t") ||
                line.startsWith("    ")
            ) {
                continue
            }
            val cleaned = cleanInlineMarkdown(trimmed)
            if (cleaned.length >= 16) {
                return cleaned.take(220)
            }
        }
        return null
    }

    internal fun cleanHeadingText(raw: String): String {
        return raw
            .replace(htmlTagRegex, " ")
            .replace(markdownLinkRegex, "$1")
            .replace(emojiShortcodeRegex, " ")
            .replace(Regex("\\b\\d+\\b(?=\\s*$)"), "") // trailing footnote numbers left from <sup>1</sup>
            .replace(Regex("\\s+\\d+(?:\\s+\\d+)*$"), "")
            .replace(whitespaceRegex, " ")
            .trim()
    }

    private fun cleanInlineMarkdown(raw: String): String {
        return raw
            .replace(htmlTagRegex, " ")
            .replace(markdownLinkRegex, "$1")
            .replace(emojiShortcodeRegex, "")
            .replace("**", "")
            .replace("*", "")
            .replace("`", "")
            .replace(whitespaceRegex, " ")
            .trim()
    }
}
