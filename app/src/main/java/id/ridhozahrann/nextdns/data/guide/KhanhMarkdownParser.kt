package id.ridhozahrann.nextdns.data.guide

import id.ridhozahrann.nextdns.data.model.DomainListType
import java.util.Locale

/**
 * Pure-Kotlin defensive Markdown + HTML table parser for
 * https://github.com/khanh0209q/NextDNS-Config-Set-And-Forget/blob/main/README.md
 *
 * Maps khanh0209q's 3 deployment scenarios onto [YokoffingTier]:
 * - [YokoffingTier.SET_AND_FORGET] -> Phone & Laptop (captive-portal friendly, AI Threat off)
 * - [YokoffingTier.RECOMMENDED]    -> Home & PC (DNS Rebinding on, AI Threat off)
 * - [YokoffingTier.STRICT]         -> Office (DNS Rebinding on, AI Threat on)
 */
object KhanhMarkdownParser {

    private data class KnownRowSpec(
        val id: String,
        val section: String,
        val apiKey: String?,
        val aliases: Set<String>,
        val title: String,
        val setAndForgetOverride: Boolean? = null,
        val recommendedOverride: Boolean? = null,
        val strictOverride: Boolean? = null,
        val isOptional: Boolean = false,
        val rationaleId: String? = null,
        val crossGuideNote: String? = null,
        val crossGuideNoteEn: String? = null,
    )

    private val knownRowSpecs = listOf(
        // Security
        KnownRowSpec(
            id = "kh_sec_tif",
            section = "security",
            apiKey = "threatIntelligenceFeeds",
            aliases = setOf("threat intelligence feeds"),
            title = "Threat Intelligence Feeds",
            rationaleId = "Feed real-time domain malware, phishing, dan server C2 dari sumber tepercaya. Karena hanya menyasar ancaman yang sudah terkonfirmasi, risiko salah blokir sangat jarang — lapisan keamanan dasar untuk setiap profil.",
        ),
        KnownRowSpec(
            id = "kh_sec_ai",
            section = "security",
            apiKey = "aiThreatDetection",
            aliases = setOf("ai-driven threat detection", "ai threat detection"),
            title = "AI-Driven Threat Detection",
            setAndForgetOverride = false,
            recommendedOverride = false,
            strictOverride = true,
            isOptional = true,
            rationaleId = "Rumah & HP/Laptop: OFF — terlalu agresif untuk set-and-forget; kerap keliru memblokir CDN, situs streaming, atau unduhan game. Kantor: ON — melindungi akun kerja dari phishing, peniruan merek, & pencurian kredensial. Catatan saat OFF: proteksi homograph IDN, typosquatting, & DGA bawaan AI ikut nonaktif (sebagian ditutup Threat Intelligence Feeds, DGA mandiri, & blocklist).",
            crossGuideNote = "Berbeda per skenario: OFF di HP/Rumah (minim false positive CDN/game), ON di Kantor. Yokoffing menyarankan OFF.",
            crossGuideNoteEn = "Split by scenario: OFF for Home/Mobile (fewer CDN/game false positives), ON for Office. Yokoffing sets OFF.",
        ),
        KnownRowSpec(
            id = "kh_sec_gsb",
            section = "security",
            apiKey = "googleSafeBrowsing",
            aliases = setOf("google safe browsing"),
            title = "Google Safe Browsing",
            rationaleId = "Sejalan dengan Yokoffing, GSB tidak dirancang untuk pemblokiran tingkat DNS dan dapat keliru menandai domain CNAME sah sebagai penipuan (butuh berbulan-bulan di NextDNS untuk dicabut). Threat Intelligence Feeds + HaGeZi + OISD sudah mencukupi.",
        ),
        KnownRowSpec(
            id = "kh_sec_nrd",
            section = "security",
            apiKey = "nrd",
            aliases = setOf("newly registered domains"),
            title = "Newly Registered Domains (NRD)",
            rationaleId = "Sesuai saran Yokoffing untuk set-and-forget, fitur ini dimatikan karena sesekali memblokir situs sah baru, link acara, atau domain startup yang baru dibuat (<30 hari).",
            crossGuideNote = "Yokoffing mengaktifkan NRD pada mode Balanced/Strict, sementara khanh0209q mematikannya untuk set-and-forget.",
            crossGuideNoteEn = "Yokoffing enables NRD on Balanced/Strict, while khanh0209q keeps it OFF for set-and-forget.",
        ),
        KnownRowSpec(
            id = "kh_sec_nad",
            section = "security",
            apiKey = "newlyActiveDomains",
            aliases = setOf("newly active domains"),
            title = "Newly Active Domains",
            rationaleId = "Menurut Yokoffing, opsi ini cenderung memblokir situs web sah yang trafiknya rendah.",
        ),
        KnownRowSpec(
            id = "kh_sec_dga",
            section = "security",
            apiKey = "algorithmicallyGeneratedDomains",
            aliases = setOf("algorithmically generated domains"),
            title = "Algorithmically Generated Domains",
            rationaleId = "Memblokir domain berpola string acak atau urutan angka yang dipakai penyerang untuk merotasi infrastruktur malware secara otomatis.",
        ),
        KnownRowSpec(
            id = "kh_sec_free_hosting",
            section = "security",
            apiKey = "freeHostingDomains",
            aliases = setOf("free hosting domains"),
            title = "Free Hosting Domains",
            rationaleId = "Dimatikan agar subdomain bawaan platform hosting gratis (*.vercel.app, *.pages.dev, *.netlify.app) milik proyek open-source, demo dev, dan aplikasi web independen tidak ikut terblokir.",
        ),
        KnownRowSpec(
            id = "kh_sec_ddns",
            section = "security",
            apiKey = "ddns",
            aliases = setOf("dynamic dns hostnames", "dynamic dns"),
            title = "Dynamic DNS Hostnames",
            rationaleId = "Memblokir subdomain DDNS gratis yang disalahgunakan phishing namun tetap meloloskan situs & API update resmi DDNS. Kamera pintar modern memakai Cloud P2P; jika punya server No-IP/DuckDNS pribadi, masukkan hostname Anda ke Allowlist (Allowlist selalu mengalahkan Security) atau matikan fitur ini.",
        ),
        KnownRowSpec(
            id = "kh_sec_tunneling",
            section = "security",
            apiKey = "tunnelingEndpoints",
            aliases = setOf("tunneling endpoints"),
            title = "Tunneling Endpoints",
            rationaleId = "Mencegah terputusnya alur kerja developer maupun akses jarak jauh seperti Cloudflare Tunnel dan ngrok.",
            crossGuideNote = "khanh0209q mematikan ini agar alat developer (Cloudflare Tunnel, ngrok) & remote access aman. Yokoffing menyarankan ON.",
            crossGuideNoteEn = "khanh0209q keeps OFF so developer tools (Cloudflare Tunnel, ngrok) & remote access keep working. Yokoffing sets ON.",
        ),
        KnownRowSpec(
            id = "kh_sec_untrusted_certs",
            section = "security",
            apiKey = "untrustedCertificates",
            aliases = setOf("untrusted certificates"),
            title = "Untrusted Certificates",
            rationaleId = "Situs sah hampir selalu memakai sertifikat SSL/TLS tepercaya, sedangkan NextDNS mencatat hampir 60% server C2 malware memakai sertifikat self-signed/tidak tepercaya. Akses via IP lokal seperti 192.168.1.1 tidak terpengaruh karena tidak melewati DNS.",
            crossGuideNote = "ON di khanh0209q untuk memblokir C2 bersertifikat palsu. Yokoffing menonaktifkan karena browser modern sudah memeriksa sertifikat.",
            crossGuideNoteEn = "ON in khanh0209q to block untrusted-cert C2 servers. Yokoffing leaves OFF, relying on browser checks.",
        ),
        KnownRowSpec(
            id = "kh_sec_residential_hosting",
            section = "security",
            apiKey = "residentialHosting",
            aliases = setOf("residential hosting"),
            title = "Residential Hosting",
            rationaleId = "Mencegah terblokirnya layanan self-hosted maupun server rumahan pribadi yang sah.",
        ),
        KnownRowSpec(
            id = "kh_sec_data_drop",
            section = "security",
            apiKey = "dataDropServices",
            aliases = setOf("data drop services"),
            title = "Data Drop Services",
            rationaleId = "NextDNS mencatat layanan ini juga banyak dipakai secara sah; mengaktifkannya dapat mematahkan webhook, Pastebin, dan alur kerja forum/developer.",
        ),
        KnownRowSpec(
            id = "kh_sec_dns_payload",
            section = "security",
            apiKey = "dnsPayloadDelivery",
            aliases = setOf("dns payload delivery"),
            title = "DNS Payload Delivery",
            rationaleId = "Fitur baru yang mekanisme pembatasannya belum dirinci penuh oleh NextDNS. Dimatikan sebagai langkah hati-hati agar record TXT berukuran besar (SPF/DKIM/verifikasi domain) maupun record HTTPS milik CDN & reverse proxy tidak terdampak.",
            crossGuideNote = "khanh0209q mematikan ini sebagai langkah hati-hati agar TXT/HTTPS record besar (SPF/DKIM/CDN) tidak terdampak. Yokoffing menyarankan ON.",
            crossGuideNoteEn = "khanh0209q keeps OFF cautiously to avoid impacting large TXT/HTTPS records. Yokoffing sets ON.",
        ),
        KnownRowSpec(
            id = "kh_sec_rebinding",
            section = "security",
            apiKey = "dnsRebinding",
            aliases = setOf("local network addresses", "dns rebinding protection", "dns rebinding"),
            title = "Local Network Addresses (DNS Rebinding)",
            setAndForgetOverride = false,
            recommendedOverride = true,
            strictOverride = true,
            isOptional = true,
            rationaleId = "Router & PC (Rumah/Kantor): ON untuk mencegah serangan DNS rebinding terhadap perangkat LAN. HP & Laptop: OFF agar halaman login Wi-Fi publik (captive portal) di kafe atau bandara terbuka lancar.",
            crossGuideNote = "OFF di HP & Laptop agar halaman login Wi-Fi publik (captive portal) lancar; ON di Rumah/PC, Kantor, & Yokoffing.",
            crossGuideNoteEn = "OFF on Phone & Laptop so café/airport Wi-Fi captive portals load; ON for Home/PC, Office, & Yokoffing.",
        ),
        KnownRowSpec(
            id = "kh_sec_cryptojacking",
            section = "security",
            apiKey = "cryptojacking",
            aliases = setOf("cryptocurrency mining", "cryptojacking"),
            title = "Cryptocurrency Mining",
            rationaleId = "Perlindungan latar belakang otomatis (tanpa perlu perawatan) terhadap penambangan kripto lewat browser.",
            crossGuideNote = "ON di khanh0209q sebagai lapisan ganda. Yokoffing mematikannya karena HaGeZi sudah memblokir cryptojacking.",
            crossGuideNoteEn = "ON in khanh0209q for zero-maintenance defense. Yokoffing sets OFF because HaGeZi already covers it.",
        ),
        KnownRowSpec(
            id = "kh_sec_decentralized_web",
            section = "security",
            apiKey = "decentralizedWebGateways",
            aliases = setOf("decentralized web gateways"),
            title = "Decentralized Web Gateways",
            rationaleId = "Memblokir gateway IPFS publik yang kerap disalahgunakan untuk menampung halaman phishing yang sulit dihapus, tanpa mengganggu browsing normal.",
        ),
        KnownRowSpec(
            id = "kh_sec_high_risk_tlds",
            section = "security",
            apiKey = "highRiskTlds",
            aliases = setOf("high-risk tlds"),
            title = "High-Risk TLDs",
            rationaleId = "Memblokir seluruh ekstensi domain tertentu (seperti .icu dan .cfd). Walau NextDNS membuat pengecualian untuk situs terkenal, blokir per TLD tetap berisiko mengenai domain niche yang sah, jadi dilewati untuk profil set-and-forget.",
        ),
        KnownRowSpec(
            id = "kh_sec_parking",
            section = "security",
            apiKey = "parking",
            aliases = setOf("parked domains"),
            title = "Parked Domains",
            rationaleId = "Memblokir domain kosong atau kadaluarsa yang dipenuhi iklan penipuan dan redirect berbahaya.",
        ),

        // Privacy
        KnownRowSpec(
            id = "kh_priv_rotating_ads",
            section = "privacy",
            apiKey = "rotatingAdDomains",
            aliases = setOf("block rotating ad domains", "rotating ad domains"),
            title = "Block Rotating Ad Domains",
            rationaleId = "Menangkap infrastruktur iklan pop-up dan redirect yang terus berganti domain sebelum sempat masuk daftar blocklist.",
        ),
        KnownRowSpec(
            id = "kh_priv_disguised",
            section = "privacy",
            apiKey = "disguisedTrackers",
            aliases = setOf("block disguised third-party trackers", "disguised third-party trackers"),
            title = "Disguised Third-Party Trackers",
            rationaleId = "Menurut Yokoffing, NextDNS sudah membuka samaran CNAME secara bawaan, sementara opsi ekstra ini dapat memblokir sebagian link referral yang tidak bisa dilewati Allow Tracking Links.",
        ),
        KnownRowSpec(
            id = "kh_priv_affiliate",
            section = "privacy",
            apiKey = "allowAffiliate",
            aliases = setOf("allow tracking links", "allow affiliate & tracking links"),
            title = "Allow Tracking Links",
            rationaleId = "Menjaga tautan e-commerce, iklan pencarian, dan email marketing tetap berfungsi mulus, sementara NextDNS otomatis menyembunyikan alamat IP Anda dari pelacak.",
        ),

        // Parental Control
        KnownRowSpec(
            id = "kh_par_safesearch",
            section = "parentalControl",
            apiKey = "safeSearch",
            aliases = setOf("safesearch", "enforce safesearch"),
            title = "SafeSearch",
            rationaleId = "Dimatikan agar hasil pencarian tidak dibatasi berlebihan dan tidak memblokir mesin pencari yang tidak mendukung SafeSearch.",
        ),
        KnownRowSpec(
            id = "kh_par_yt",
            section = "parentalControl",
            apiKey = "youtubeRestrictedMode",
            aliases = setOf("youtube restricted mode"),
            title = "YouTube Restricted Mode",
            rationaleId = "Dimatikan agar video edukasi/umum tidak tersaring tanpa perlu serta kolom komentar YouTube tidak ikut tersembunyi.",
        ),
        KnownRowSpec(
            id = "kh_par_bypass",
            section = "parentalControl",
            apiKey = "blockBypass",
            aliases = setOf("block bypass methods"),
            title = "Block Bypass Methods",
            rationaleId = "Sejalan dengan catatan Yokoffing, menyalakan opsi ini memblokir VPN, proxy, Tor, dan DNS terenkripsi yang sering dipakai juga oleh aplikasi sah.",
        ),

        // Settings
        KnownRowSpec(
            id = "kh_set_logs_enabled",
            section = "settings",
            apiKey = "logs.enabled",
            aliases = setOf("enable logs", "query logs"),
            title = "Enable Logs",
            rationaleId = "Log IP klien: ON · Log domain: ON · Retensi: 1 minggu. Menyimpan log domain & klien selama 7 hari mempermudah pelacakan dan pembukaan blokir jika terjadi salah blokir di perangkat rumah atau kantor.",
        ),
        KnownRowSpec(
            id = "kh_set_blockpage",
            section = "settings",
            apiKey = "blockPage.enabled",
            aliases = setOf("enable block page", "block page"),
            title = "Enable Block Page",
            rationaleId = "Per Yokoffing, opsi ini dapat mengganggu navigasi tanpa Root CA NextDNS serta mematahkan PayPal 2FA, Microsoft Teams, iCloud Private Relay, dan aplikasi perbankan dengan SSL pinning. Saat OFF, domain terblokir langsung mengembalikan 0.0.0.0 dan gagal cepat tanpa sertifikat ekstra.",
        ),
        KnownRowSpec(
            id = "kh_set_ecs",
            section = "settings",
            apiKey = "performance.ecs",
            aliases = setOf("anonymized edns client subnet"),
            title = "Anonymized EDNS Client Subnet (ECS)",
            rationaleId = "Dimatikan agar saat sudah memakai resolver NextDNS terdekat, CDN tetap memilih server terdekat berdasarkan IP resolver dan terhindar dari salah geolokasi subnet serta fragmentasi cache. Cek server NextDNS yang Anda pakai di test.nextdns.io.",
            crossGuideNote = "OFF di khanh0209q untuk mencegah salah geolokasi & fragmentasi cache bila server NextDNS lokal sudah dekat (cek test.nextdns.io). Yokoffing memilih ON.",
            crossGuideNoteEn = "OFF in khanh0209q to avoid wrong-country CDN geolocation & cache fragmentation when local NextDNS POPs exist. Yokoffing sets ON.",
        ),
        KnownRowSpec(
            id = "kh_set_cacheboost",
            section = "settings",
            apiKey = "performance.cacheBoost",
            aliases = setOf("cache boost"),
            title = "Cache Boost",
            setAndForgetOverride = true,
            recommendedOverride = false,
            strictOverride = false,
            isOptional = true,
            rationaleId = "Menerapkan TTL minimum pada respons DNS. HP & Laptop: default ON di preset ini untuk mengurangi wakeup DNS latar belakang, menghemat baterai & kuota gratis 300rb/bln (di panduan asli khanh0209q bersifat opsional ON/OFF demi akurasi TTL). Router & PC/Kantor: OFF karena cache sistem sudah optimal.",
            crossGuideNote = "HP & Laptop: ON (hemat baterai & kuota gratis 300rb/bln; di README khanh0209q opsional ON atau OFF demi akurasi TTL). Rumah/PC & Kantor: OFF. Yokoffing: ON.",
            crossGuideNoteEn = "Phones & Laptops: ON (saves battery & 300k free-tier quota; khanh0209q marks ON as optional, or OFF for TTL accuracy). Home/PC & Office: OFF. Yokoffing: ON.",
        ),
        KnownRowSpec(
            id = "kh_set_cname_flattening",
            section = "settings",
            apiKey = "performance.cnameFlattening",
            aliases = setOf("cname flattening"),
            title = "CNAME Flattening",
            rationaleId = "Menurut Yokoffing, mengaktifkan ini berisiko merusak kompatibilitas Yahoo! Mail serta menimbulkan konflik dengan sebagian blocklist.",
        ),
        KnownRowSpec(
            id = "kh_set_bav",
            section = "settings",
            apiKey = "bav",
            aliases = setOf("bypass age verification"),
            title = "Bypass Age Verification",
            rationaleId = "Melewati pemeriksaan usia pada situs dewasa; tidak diperlukan dan tidak cocok untuk profil bersama, keluarga, maupun kantor.",
            crossGuideNote = "OFF di khanh0209q agar cocok untuk profil keluarga & kantor. Yokoffing menyarankan ON.",
            crossGuideNoteEn = "OFF in khanh0209q for shared, family, or office safety. Yokoffing sets ON.",
        ),
        KnownRowSpec(
            id = "kh_set_web3",
            section = "settings",
            apiKey = "web3",
            aliases = setOf("web3"),
            title = "Web3",
            rationaleId = "Bertindak sebagai gateway tak tersaring ke domain blockchain dan IPFS; dimatikan agar konsisten dengan pemblokiran Decentralized Web Gateways.",
        ),
        KnownRowSpec(
            id = "kh_set_csam",
            section = "settings",
            apiKey = "csam",
            aliases = setOf("child sexual abuse material", "block child sexual abuse material", "csam"),
            title = "Child Sexual Abuse Material (CSAM)",
            rationaleId = "Lapisan perlindungan latar belakang penting tanpa dampak sedikit pun pada browsing normal. Memblokir domain CSAM bersama Project Arachnid tanpa mengirim balik informasi apa pun saat pemblokiran terjadi.",
        ),
    )

    private val nonBooleanFeatureNames = setOf(
        "native tracking",
        "websites, apps & games",
        "categories",
        "recreation time",
        "denylist",
        "allowlist",
        "storage location",
        "rewrites",
    )

    private val h2HtmlRegex = Regex("<h2[^>]*>(.*?)</h2>", RegexOption.IGNORE_CASE)
    private val h1Or2MdRegex = Regex("^#{1,2}\\s+(.+)$")
    private val h3MdRegex = Regex("^###\\s+(.+)$")
    private val supBadgeRegex = Regex("<sup[^>]*>.*?</sup>", RegexOption.IGNORE_CASE)
    private val brTagRegex = Regex("<br\\s*/?>", RegexOption.IGNORE_CASE)
    private val htmlTagRegex = Regex("<[^>]+>")
    private val markdownLinkRegex = Regex("\\[([^\\]]+)]\\([^)]+\\)")
    private val markdownSeparatorCellRegex = Regex("^:?-{2,}:?$")
    private val whitespaceRegex = Regex("\\s+")
    private val italicAsteriskRegex = Regex("\\*([^*]+)\\*")
    private val trailingNewBadgeRegex = Regex("\\b(?:NEW|EARLY ACCESS|BETA)\\b", RegexOption.IGNORE_CASE)
    private val onWordRegex = Regex("\\bON\\b")
    private val offWordRegex = Regex("\\bOFF\\b")

    fun parse(
        markdown: String,
        source: GuideSource = GuideSource.BUNDLED,
        lastSyncedAtMillis: Long? = null,
        etag: String? = null,
    ): YokoffingGuideData {
        var currentSection: String? = null
        var currentSubSection: String = ""
        val toggles = mutableListOf<YokoffingToggleItem>()
        val seenIds = mutableSetOf<String>()
        var recommendedLogLocation: String? = "ch"
        var recommendedLogRetention: Int? = null
        val blocklistIds = linkedSetOf<String>()
        val omittedBlocklists = linkedSetOf<String>()
        var removeNextDnsRecommended = false
        val allowNextDns = mutableListOf<String>()
        var hasRelayDenylist = false
        var homeParentalCategories = emptyList<String>()
        var officeParentalCategories = emptyList<String>()
        var clearNativeTracking = false
        var clearParentalServices = false

        for (rawLine in markdown.lineSequence()) {
            val trimmed = rawLine.trim()
            if (trimmed.isEmpty()) continue

            val htmlH2 = h2HtmlRegex.find(trimmed)
            if (htmlH2 != null) {
                currentSection = mapTopSection(cleanText(htmlH2.groupValues[1]))
                currentSubSection = ""
                continue
            }

            val mdHeading = h1Or2MdRegex.matchEntire(trimmed)
            if (mdHeading != null && !trimmed.startsWith("###")) {
                val mapped = mapTopSection(cleanText(mdHeading.groupValues[1]))
                if (mapped != null) {
                    currentSection = mapped
                    currentSubSection = ""
                }
                continue
            }

            val mdH3 = h3MdRegex.matchEntire(trimmed)
            if (mdH3 != null) {
                currentSubSection = cleanText(mdH3.groupValues[1]).lowercase(Locale.ROOT)
                continue
            }

            if (currentSection == null || !trimmed.startsWith("|")) continue
            val cells = splitTableCells(trimmed)
            if (cells.size < 3) continue
            if (cells.all { markdownSeparatorCellRegex.matches(it.trim()) }) continue

            val rawCol0 = cells[0]
            val rawCol1 = cells[1]
            val rawCol2 = cells[2]

            val col0 = cleanFeatureName(rawCol0)
            val col1 = cleanText(rawCol1)
            val col2 = cleanText(rawCol2)
            val normCol0 = col0.lowercase(Locale.ROOT)
            val normCol1 = col1.lowercase(Locale.ROOT)

            // Skip table header rows
            if (normCol0 in setOf("feature", "setting", "blocklist", "practice") &&
                normCol1 in setOf("state", "status", "recommendation")
            ) {
                continue
            }

            // Handle Blocklists subtable inside Privacy
            if (currentSection == "privacy" && currentSubSection.startsWith("blocklist")) {
                val lower0 = normCol0
                if ("oisd" in lower0 && ("active" in normCol1 || "🟢" in col1)) {
                    blocklistIds += "oisd"
                }
                if ("hagezi" in lower0 && "normal" in lower0 && ("active" in normCol1 || "🟢" in col1)) {
                    blocklistIds += "hagezi-multi-normal"
                }
                if ("nextdns ads" in lower0 && ("omitted" in normCol1 || "removing" in col2.lowercase(Locale.ROOT))) {
                    removeNextDnsRecommended = true
                    omittedBlocklists += "nextdns-recommended"
                }
                if ("adguard" in lower0 && ("omitted" in normCol1 || "🚫" in col1)) {
                    omittedBlocklists += "adguard-dns-filter"
                }
                continue
            }

            if (normCol0 == "storage location") {
                recommendedLogLocation = parseLocation(col1) ?: recommendedLogLocation
                continue
            }

            if (currentSection == "privacy" && normCol0 == "native tracking" && "empty" in normCol1) {
                clearNativeTracking = true
                continue
            }

            if (currentSection == "parentalControl" && normCol0.startsWith("websites, apps") && "empty" in normCol1) {
                clearParentalServices = true
                continue
            }

            if (currentSection == "parentalControl" && normCol0 == "categories") {
                val (homeCats, officeCats) = parseSplitParentalCategories(rawCol2)
                if (homeCats.isNotEmpty()) homeParentalCategories = homeCats
                if (officeCats.isNotEmpty()) officeParentalCategories = officeCats
                continue
            }

            if (normCol0.startsWith("allowlist") && rawCol0.contains("nextdns.io", ignoreCase = true)) {
                allowNextDns += "nextdns.io"
                continue
            }

            if (normCol0 == "denylist" && rawCol2.contains("mask.icloud.com", ignoreCase = true)) {
                hasRelayDenylist = true
                continue
            }

            if (nonBooleanFeatureNames.any { normCol0 == it || normCol0.startsWith("$it ") }) {
                continue
            }

            val parsedState = parseRowState(col1)
            val spec = findKnownSpec(currentSection, normCol0)

            if (spec != null) {
                if (!seenIds.add(spec.id)) continue
                val baseRecommended = parsedState ?: (spec.strictOverride ?: false)
                toggles += YokoffingToggleItem(
                    id = spec.id,
                    section = currentSection,
                    apiKey = spec.apiKey,
                    heading = col0,
                    title = spec.title,
                    recommended = baseRecommended,
                    setAndForgetOverride = spec.setAndForgetOverride,
                    recommendedOverride = spec.recommendedOverride,
                    strictOverride = spec.strictOverride,
                    rationale = spec.rationaleId ?: buildShortRationale(col2, col1),
                    rationaleEn = buildShortRationale(col2, col1),
                    crossGuideNote = spec.crossGuideNote,
                    crossGuideNoteEn = spec.crossGuideNoteEn,
                    isOptional = spec.isOptional || parsedState == null,
                    isNewFromGitHub = false,
                )

                // Parse Enable Logs inline sub-settings (Log client IP addresses, Log domains, Retention)
                if (spec.id == "kh_set_logs_enabled") {
                    parseLogSubSettings(col2)?.let { sub ->
                        if (sub.retentionSeconds != null) {
                            recommendedLogRetention = sub.retentionSeconds
                        }
                        if (sub.logClientIp != null && seenIds.add("kh_set_logs_drop_ip")) {
                            val dropIp = !sub.logClientIp
                            toggles += YokoffingToggleItem(
                                id = "kh_set_logs_drop_ip",
                                section = "settings",
                                apiKey = "logs.drop.ip",
                                heading = "Log client IP addresses",
                                title = "Don't Log Client IPs",
                                recommended = dropIp,
                                rationale = "Panduan khanh0209q mencatat IP klien (drop.ip = OFF) agar mudah melacak perangkat yang mengalami salah blokir.",
                                rationaleEn = "khanh0209q logs client IPs (drop.ip = OFF) so false positives are easy to spot per device.",
                                isOptional = false,
                                isNewFromGitHub = false,
                            )
                        }
                        if (sub.logDomains != null && seenIds.add("kh_set_logs_drop_domain")) {
                            val dropDomain = !sub.logDomains
                            toggles += YokoffingToggleItem(
                                id = "kh_set_logs_drop_domain",
                                section = "settings",
                                apiKey = "logs.drop.domain",
                                heading = "Log domains",
                                title = "Don't Log Domains",
                                recommended = dropDomain,
                                rationale = "Panduan khanh0209q mencatat domain (drop.domain = OFF) agar mudah menemukan dan mengizinkan false positive.",
                                rationaleEn = "khanh0209q logs domains (drop.domain = OFF) to make spotting and allowlisting false positives effortless.",
                                isOptional = false,
                                isNewFromGitHub = false,
                            )
                        }
                    }
                }
            } else if (parsedState != null && normCol0.length >= 3) {
                val dynamicId = "kh_dyn_${currentSection}_${YokoffingToggleItem.normalizeMatchToken(col0)}"
                if (!seenIds.add(dynamicId)) continue
                toggles += YokoffingToggleItem(
                    id = dynamicId,
                    section = currentSection,
                    apiKey = null,
                    heading = col0,
                    title = col0,
                    recommended = parsedState,
                    rationale = buildShortRationale(col2, col1),
                    rationaleEn = buildShortRationale(col2, col1),
                    isOptional = false,
                    isNewFromGitHub = true,
                )
            }
        }

        val resolvedBlocklists = if (blocklistIds.isNotEmpty()) {
            // Keep canonical order hagezi-multi-normal + oisd first if both active
            buildList {
                if ("hagezi-multi-normal" in blocklistIds) add("hagezi-multi-normal")
                if ("oisd" in blocklistIds) add("oisd")
                blocklistIds.filterNot { it == "hagezi-multi-normal" || it == "oisd" }.forEach(::add)
            }
        } else {
            listOf("hagezi-multi-normal", "oisd")
        }

        val effectiveRemoveDefault = removeNextDnsRecommended || blocklistIds.isEmpty()
        val khanhRegionalNoteId = "Panduan khanh0209q menambah ABPVN & hostsVN khusus wilayah Vietnam. Di Indonesia, HaGeZi Multi NORMAL + OISD sudah cukup; Anda bisa menambah ABPindo (opsional) jika iklan situs lokal Indonesia lolos."
        val khanhRegionalNoteEn = "khanh0209q adds ABPVN & hostsVN for Vietnam. Outside Vietnam (e.g. Indonesia), HaGeZi Multi NORMAL + OISD already works great—or add a regional filter like ABPindo below if local ads slip through."

        val blocklistTiers = mapOf(
            YokoffingTier.SET_AND_FORGET to YokoffingBlocklistTierPlan(
                tier = YokoffingTier.SET_AND_FORGET,
                recommendedBlocklistIds = resolvedBlocklists,
                removeNextDnsRecommended = effectiveRemoveDefault,
                omittedBlocklistIds = omittedBlocklists.toSet(),
                rationale = "HaGeZi Multi NORMAL + OISD untuk blokir iklan & pelacak tanpa salah blokir (Phone & Laptop).",
                rationaleEn = "HaGeZi Multi NORMAL + OISD for zero-breakage ad and tracker filtering (Phone & Laptop).",
                regionalNote = khanhRegionalNoteId,
                regionalNoteEn = khanhRegionalNoteEn,
                suggestedRegionalBlocklistId = "abpindo",
            ),
            YokoffingTier.RECOMMENDED to YokoffingBlocklistTierPlan(
                tier = YokoffingTier.RECOMMENDED,
                recommendedBlocklistIds = resolvedBlocklists,
                removeNextDnsRecommended = effectiveRemoveDefault,
                omittedBlocklistIds = omittedBlocklists.toSet(),
                rationale = "HaGeZi Multi NORMAL + OISD dipadukan DNS Rebinding ON untuk router & PC rumah.",
                rationaleEn = "HaGeZi Multi NORMAL + OISD paired with DNS Rebinding ON for Home & PC profiles.",
                regionalNote = khanhRegionalNoteId,
                regionalNoteEn = khanhRegionalNoteEn,
                suggestedRegionalBlocklistId = "abpindo",
            ),
            YokoffingTier.STRICT to YokoffingBlocklistTierPlan(
                tier = YokoffingTier.STRICT,
                recommendedBlocklistIds = resolvedBlocklists,
                removeNextDnsRecommended = effectiveRemoveDefault,
                omittedBlocklistIds = omittedBlocklists.toSet(),
                rationale = "HaGeZi Multi NORMAL + OISD dipadukan AI Threat Detection & DNS Rebinding ON untuk jaringan kantor.",
                rationaleEn = "HaGeZi Multi NORMAL + OISD paired with AI Threat Detection & DNS Rebinding ON for Office profiles.",
                regionalNote = khanhRegionalNoteId,
                regionalNoteEn = khanhRegionalNoteEn,
                suggestedRegionalBlocklistId = "abpindo",
            ),
        )

        val parentalCategoriesMap = buildMap<YokoffingTier, List<String>> {
            if (homeParentalCategories.isNotEmpty()) {
                put(YokoffingTier.SET_AND_FORGET, homeParentalCategories)
                put(YokoffingTier.RECOMMENDED, homeParentalCategories)
            }
            if (officeParentalCategories.isNotEmpty()) {
                put(YokoffingTier.STRICT, officeParentalCategories)
            }
        }

        val allowPacks = if (allowNextDns.isNotEmpty() || markdown.contains("nextdns.io", ignoreCase = true)) {
            listOf(
                YokoffingDomainPack(
                    id = "kh_allow_nextdns",
                    listType = DomainListType.ALLOWLIST,
                    title = "NextDNS (Wajib / Failsafe)",
                    titleEn = "NextDNS (Essential Failsafe)",
                    description = "Mencegah akses dashboard NextDNS ikut terblokir oleh blocklist pihak ketiga.",
                    descriptionEn = "Critical failsafe so you never get locked out of NextDNS if a third-party blocklist goes haywire.",
                    consequence = "Aman tanpa risiko iklan/pelacakan: hanya mengizinkan domain resmi NextDNS.",
                    consequenceEn = "Safe with zero ad or privacy downside: only allows NextDNS itself.",
                    domains = listOf("nextdns.io"),
                    isEssential = true,
                    isCaution = false,
                    hasTradeoffWarning = false,
                ),
            )
        } else {
            emptyList()
        }

        val denyPacks = if (hasRelayDenylist) {
            listOf(
                YokoffingDomainPack(
                    id = "kh_deny_icloud_relay",
                    listType = DomainListType.DENYLIST,
                    title = "iCloud Private Relay (Opsional Kantor)",
                    titleEn = "iCloud Private Relay (Optional Office)",
                    description = "Memblokir iCloud Private Relay pada jaringan kerja sesuai rekomendasi Apple agar DNS kantor tetap berlaku.",
                    descriptionEn = "Blocks iCloud Private Relay on office networks as recommended by Apple so managed DNS policies stay enforced.",
                    domains = listOf("mask.icloud.com", "mask-h2.icloud.com"),
                    isEssential = false,
                    isCaution = false,
                    hasTradeoffWarning = false,
                ),
            )
        } else {
            emptyList()
        }

        return YokoffingGuideData(
            repo = GuideReferenceRepo.KHANH,
            toggles = toggles,
            blocklistTiers = blocklistTiers,
            recommendedNativeBrands = emptyList(),
            recommendedTlds = emptyList(),
            recommendedLogLocation = recommendedLogLocation,
            recommendedLogRetention = recommendedLogRetention,
            recommendedParentalCategories = parentalCategoriesMap,
            clearNativeTrackingWhenApplying = clearNativeTracking,
            clearParentalServicesWhenApplying = clearParentalServices,
            denylistPacks = denyPacks,
            allowlistPacks = allowPacks,
            source = source,
            lastSyncedAtMillis = lastSyncedAtMillis,
            etag = etag,
            repoUrl = GuideReferenceRepo.KHANH.repoUrl,
        )
    }

    private data class ParsedLogSubSettings(
        val logClientIp: Boolean?,
        val logDomains: Boolean?,
        val retentionSeconds: Int?,
    )

    private fun parseLogSubSettings(rationaleText: String): ParsedLogSubSettings? {
        val ipMatch = Regex("log client ip(?: addresses)?\\s*:\\s*(on|off)", RegexOption.IGNORE_CASE)
            .find(rationaleText)
        val domainMatch = Regex("log domains?\\s*:\\s*(on|off)", RegexOption.IGNORE_CASE)
            .find(rationaleText)
        val retentionMatch = Regex("retention\\s*:\\s*([0-9]+\\s*(?:hour|hours|day|days|week|weeks|month|months|year|years))", RegexOption.IGNORE_CASE)
            .find(rationaleText)

        val logIp = ipMatch?.groupValues?.get(1)?.equals("on", ignoreCase = true)
        val logDomain = domainMatch?.groupValues?.get(1)?.equals("on", ignoreCase = true)
        val retentionSec = retentionMatch?.groupValues?.get(1)?.let(::parseRetentionSeconds)
        if (logIp == null && logDomain == null && retentionSec == null) return null
        return ParsedLogSubSettings(
            logClientIp = logIp,
            logDomains = logDomain,
            retentionSeconds = retentionSec,
        )
    }

    private fun parseRetentionSeconds(raw: String): Int? {
        val norm = raw.lowercase(Locale.ROOT).replace(whitespaceRegex, " ").trim()
        return when (norm) {
            "1 hour" -> 3600
            "6 hours" -> 21600
            "1 day", "24 hours" -> 86400
            "1 week", "7 days" -> 604800
            "1 month", "30 days" -> 2592000
            "3 months" -> 7776000
            "6 months" -> 15552000
            "1 year" -> 31536000
            "2 years" -> 63072000
            else -> null
        }
    }

    private fun parseSplitParentalCategories(rawCol2: String): Pair<List<String>, List<String>> {
        val segments = rawCol2.split(brTagRegex)
        var home = emptyList<String>()
        var office = emptyList<String>()
        for (segment in segments) {
            val cleaned = cleanText(segment)
            val lower = cleaned.lowercase(Locale.ROOT)
            if (lower.contains("don't add") || lower.contains("do not add")) continue
            val extracted = extractParentalCategoryIds(lower)
            if (extracted.isEmpty()) continue
            when {
                "home:" in lower -> home = extracted
                "office:" in lower -> office = extracted
            }
        }
        return home to office
    }

    private fun extractParentalCategoryIds(textLower: String): List<String> {
        val known = listOf(
            "porn" to "porn",
            "gambling" to "gambling",
            "dating" to "dating",
            "piracy" to "piracy",
            "social networks" to "social-networks",
            "online gaming" to "online-gaming",
            "video streaming" to "video-streaming",
        )
        return known.mapNotNull { (needle, id) ->
            if (Regex("\\b${Regex.escape(needle)}\\b").containsMatchIn(textLower)) id else null
        }
    }

    private fun mapTopSection(headingText: String): String? {
        val lower = headingText.lowercase(Locale.ROOT)
        return when {
            "security" in lower -> "security"
            "privacy" in lower -> "privacy"
            "parental" in lower -> "parentalControl"
            "settings" in lower -> "settings"
            else -> null // Ignore Deployment Note, References, etc.
        }
    }

    private fun splitTableCells(line: String): List<String> =
        line.trim()
            .removePrefix("|")
            .removeSuffix("|")
            .split('|')
            .map { it.trim() }

    private fun cleanFeatureName(raw: String): String =
        cleanText(raw)
            .replace(trailingNewBadgeRegex, "")
            .replace(whitespaceRegex, " ")
            .trim()

    private fun cleanText(raw: String): String =
        raw.replace(supBadgeRegex, " ")
            .replace(brTagRegex, " ")
            .replace(markdownLinkRegex, "$1")
            .replace(htmlTagRegex, " ")
            .replace("&nbsp;", " ")
            .replace("**", "")
            .replace(italicAsteriskRegex, "$1")
            .replace("`", "")
            .replace(whitespaceRegex, " ")
            .trim()

    private fun parseRowState(stateCell: String): Boolean? {
        val upper = stateCell.uppercase(Locale.ROOT)
        return when {
            "SPLIT" in upper || "🟡" in stateCell -> null
            onWordRegex.containsMatchIn(upper) || "🟢" in stateCell -> true
            offWordRegex.containsMatchIn(upper) || "⚪" in stateCell -> false
            else -> null
        }
    }

    private fun findKnownSpec(section: String, normName: String): KnownRowSpec? =
        knownRowSpecs.firstOrNull { spec ->
            spec.section == section && spec.aliases.any { alias ->
                normName == alias || normName.startsWith(alias)
            }
        }

    private fun parseLocation(stateCell: String): String? {
        val lower = stateCell.lowercase(Locale.ROOT)
        return when {
            "switzerland" in lower -> "ch"
            "european union" in lower || "europe" in lower -> "eu"
            "united states" in lower -> "us"
            else -> null
        }
    }

    private fun buildShortRationale(rawRationale: String, rawState: String): String {
        val clean = rawRationale
            .replace("•", " ")
            .replace("↳", " ")
            .replace(whitespaceRegex, " ")
            .trim()
        return clean.ifBlank { rawState }
    }
}
