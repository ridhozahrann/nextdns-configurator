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
    )

    private val knownRowSpecs = listOf(
        // Security
        KnownRowSpec(
            id = "kh_sec_tif",
            section = "security",
            apiKey = "threatIntelligenceFeeds",
            aliases = setOf("threat intelligence feeds"),
            title = "Threat Intelligence Feeds",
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
        ),
        KnownRowSpec(
            id = "kh_sec_gsb",
            section = "security",
            apiKey = "googleSafeBrowsing",
            aliases = setOf("google safe browsing"),
            title = "Google Safe Browsing",
        ),
        KnownRowSpec(
            id = "kh_sec_nrd",
            section = "security",
            apiKey = "nrd",
            aliases = setOf("newly registered domains"),
            title = "Newly Registered Domains (NRD)",
        ),
        KnownRowSpec(
            id = "kh_sec_nad",
            section = "security",
            apiKey = "newlyActiveDomains",
            aliases = setOf("newly active domains"),
            title = "Newly Active Domains",
        ),
        KnownRowSpec(
            id = "kh_sec_dga",
            section = "security",
            apiKey = "algorithmicallyGeneratedDomains",
            aliases = setOf("algorithmically generated domains"),
            title = "Algorithmically Generated Domains",
        ),
        KnownRowSpec(
            id = "kh_sec_free_hosting",
            section = "security",
            apiKey = "freeHostingDomains",
            aliases = setOf("free hosting domains"),
            title = "Free Hosting Domains",
        ),
        KnownRowSpec(
            id = "kh_sec_ddns",
            section = "security",
            apiKey = "ddns",
            aliases = setOf("dynamic dns hostnames", "dynamic dns"),
            title = "Dynamic DNS Hostnames",
        ),
        KnownRowSpec(
            id = "kh_sec_tunneling",
            section = "security",
            apiKey = "tunnelingEndpoints",
            aliases = setOf("tunneling endpoints"),
            title = "Tunneling Endpoints",
        ),
        KnownRowSpec(
            id = "kh_sec_untrusted_certs",
            section = "security",
            apiKey = "untrustedCertificates",
            aliases = setOf("untrusted certificates"),
            title = "Untrusted Certificates",
        ),
        KnownRowSpec(
            id = "kh_sec_residential_hosting",
            section = "security",
            apiKey = "residentialHosting",
            aliases = setOf("residential hosting"),
            title = "Residential Hosting",
        ),
        KnownRowSpec(
            id = "kh_sec_data_drop",
            section = "security",
            apiKey = "dataDropServices",
            aliases = setOf("data drop services"),
            title = "Data Drop Services",
        ),
        KnownRowSpec(
            id = "kh_sec_dns_payload",
            section = "security",
            apiKey = "dnsPayloadDelivery",
            aliases = setOf("dns payload delivery"),
            title = "DNS Payload Delivery",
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
        ),
        KnownRowSpec(
            id = "kh_sec_cryptojacking",
            section = "security",
            apiKey = "cryptojacking",
            aliases = setOf("cryptocurrency mining", "cryptojacking"),
            title = "Cryptocurrency Mining",
        ),
        KnownRowSpec(
            id = "kh_sec_decentralized_web",
            section = "security",
            apiKey = "decentralizedWebGateways",
            aliases = setOf("decentralized web gateways"),
            title = "Decentralized Web Gateways",
        ),
        KnownRowSpec(
            id = "kh_sec_high_risk_tlds",
            section = "security",
            apiKey = "highRiskTlds",
            aliases = setOf("high-risk tlds"),
            title = "High-Risk TLDs",
        ),
        KnownRowSpec(
            id = "kh_sec_parking",
            section = "security",
            apiKey = "parking",
            aliases = setOf("parked domains"),
            title = "Parked Domains",
        ),

        // Privacy
        KnownRowSpec(
            id = "kh_priv_rotating_ads",
            section = "privacy",
            apiKey = "rotatingAdDomains",
            aliases = setOf("block rotating ad domains", "rotating ad domains"),
            title = "Block Rotating Ad Domains",
        ),
        KnownRowSpec(
            id = "kh_priv_disguised",
            section = "privacy",
            apiKey = "disguisedTrackers",
            aliases = setOf("block disguised third-party trackers", "disguised third-party trackers"),
            title = "Disguised Third-Party Trackers",
        ),
        KnownRowSpec(
            id = "kh_priv_affiliate",
            section = "privacy",
            apiKey = "allowAffiliate",
            aliases = setOf("allow tracking links", "allow affiliate & tracking links"),
            title = "Allow Tracking Links",
        ),

        // Parental Control
        KnownRowSpec(
            id = "kh_par_safesearch",
            section = "parentalControl",
            apiKey = "safeSearch",
            aliases = setOf("safesearch", "enforce safesearch"),
            title = "SafeSearch",
        ),
        KnownRowSpec(
            id = "kh_par_yt",
            section = "parentalControl",
            apiKey = "youtubeRestrictedMode",
            aliases = setOf("youtube restricted mode"),
            title = "YouTube Restricted Mode",
        ),
        KnownRowSpec(
            id = "kh_par_bypass",
            section = "parentalControl",
            apiKey = "blockBypass",
            aliases = setOf("block bypass methods"),
            title = "Block Bypass Methods",
        ),

        // Settings
        KnownRowSpec(
            id = "kh_set_logs_enabled",
            section = "settings",
            apiKey = "logs.enabled",
            aliases = setOf("enable logs", "query logs"),
            title = "Enable Logs",
        ),
        KnownRowSpec(
            id = "kh_set_blockpage",
            section = "settings",
            apiKey = "blockPage.enabled",
            aliases = setOf("enable block page", "block page"),
            title = "Enable Block Page",
        ),
        KnownRowSpec(
            id = "kh_set_ecs",
            section = "settings",
            apiKey = "performance.ecs",
            aliases = setOf("anonymized edns client subnet"),
            title = "Anonymized EDNS Client Subnet (ECS)",
        ),
        KnownRowSpec(
            id = "kh_set_cacheboost",
            section = "settings",
            apiKey = "performance.cacheBoost",
            aliases = setOf("cache boost"),
            title = "Cache Boost",
            setAndForgetOverride = false,
            recommendedOverride = false,
            strictOverride = false,
            isOptional = true,
        ),
        KnownRowSpec(
            id = "kh_set_cname_flattening",
            section = "settings",
            apiKey = "performance.cnameFlattening",
            aliases = setOf("cname flattening"),
            title = "CNAME Flattening",
        ),
        KnownRowSpec(
            id = "kh_set_bav",
            section = "settings",
            apiKey = "bav",
            aliases = setOf("bypass age verification"),
            title = "Bypass Age Verification",
        ),
        KnownRowSpec(
            id = "kh_set_web3",
            section = "settings",
            apiKey = "web3",
            aliases = setOf("web3"),
            title = "Web3",
        ),
        KnownRowSpec(
            id = "kh_set_csam",
            section = "settings",
            apiKey = "csam",
            aliases = setOf("child sexual abuse material", "block child sexual abuse material", "csam"),
            title = "Child Sexual Abuse Material (CSAM)",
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
    private val trailingNewBadgeRegex = Regex("\\b(?:NEW|EARLY ACCESS|BETA)\\b", RegexOption.IGNORE_CASE)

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
        val blocklistIds = linkedSetOf<String>()
        var removeNextDnsRecommended = false
        val allowNextDns = mutableListOf<String>()
        var hasRelayDenylist = false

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
                }
                continue
            }

            if (normCol0 == "storage location") {
                recommendedLogLocation = parseLocation(col1) ?: recommendedLogLocation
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
                    rationale = buildShortRationale(col2, col1),
                    rationaleEn = buildShortRationale(col2, col1),
                    isOptional = spec.isOptional || parsedState == null,
                    isNewFromGitHub = false,
                )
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

        val blocklistTiers = mapOf(
            YokoffingTier.SET_AND_FORGET to YokoffingBlocklistTierPlan(
                tier = YokoffingTier.SET_AND_FORGET,
                recommendedBlocklistIds = resolvedBlocklists,
                removeNextDnsRecommended = effectiveRemoveDefault,
                rationale = "HaGeZi Multi NORMAL + OISD untuk blokir iklan & pelacak tanpa salah blokir (Phone & Laptop).",
                rationaleEn = "HaGeZi Multi NORMAL + OISD for zero-breakage ad and tracker filtering (Phone & Laptop).",
            ),
            YokoffingTier.RECOMMENDED to YokoffingBlocklistTierPlan(
                tier = YokoffingTier.RECOMMENDED,
                recommendedBlocklistIds = resolvedBlocklists,
                removeNextDnsRecommended = effectiveRemoveDefault,
                rationale = "HaGeZi Multi NORMAL + OISD dipadukan DNS Rebinding ON untuk router & PC rumah.",
                rationaleEn = "HaGeZi Multi NORMAL + OISD paired with DNS Rebinding ON for Home & PC profiles.",
            ),
            YokoffingTier.STRICT to YokoffingBlocklistTierPlan(
                tier = YokoffingTier.STRICT,
                recommendedBlocklistIds = resolvedBlocklists,
                removeNextDnsRecommended = effectiveRemoveDefault,
                rationale = "HaGeZi Multi NORMAL + OISD dipadukan AI Threat Detection & DNS Rebinding ON untuk jaringan kantor.",
                rationaleEn = "HaGeZi Multi NORMAL + OISD paired with AI Threat Detection & DNS Rebinding ON for Office profiles.",
            ),
        )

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
            denylistPacks = denyPacks,
            allowlistPacks = allowPacks,
            source = source,
            lastSyncedAtMillis = lastSyncedAtMillis,
            etag = etag,
            repoUrl = GuideReferenceRepo.KHANH.repoUrl,
        )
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
            .replace("`", "")
            .replace(whitespaceRegex, " ")
            .trim()

    private fun parseRowState(stateCell: String): Boolean? {
        val upper = stateCell.uppercase(Locale.ROOT)
        return when {
            "SPLIT" in upper || "🟡" in stateCell -> null
            upper.contains("ON") || "🟢" in stateCell -> true
            upper.contains("OFF") || "⚪" in stateCell -> false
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
        if (clean.isBlank()) return rawState
        return if (clean.length > 260) clean.take(257).trimEnd() + "..." else clean
    }
}
