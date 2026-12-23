package id.ridhozahrann.nextdns.data.guide

import id.ridhozahrann.nextdns.data.model.DomainListType
import id.ridhozahrann.nextdns.data.model.SecurityConfig
import java.util.Locale

enum class GuideReferenceRepo(
    val id: String,
    val displayName: String,
    val repoSlug: String,
    val repoUrl: String,
    val rawReadmeUrl: String,
    val bundledAssetName: String,
    val cacheFileName: String,
) {
    YOKOFFING(
        id = "yokoffing",
        displayName = "Yokoffing",
        repoSlug = "yokoffing/NextDNS-Config",
        repoUrl = "https://github.com/yokoffing/NextDNS-Config",
        rawReadmeUrl = "https://raw.githubusercontent.com/yokoffing/NextDNS-Config/main/README.md",
        bundledAssetName = "yokoffing_readme_fallback.md",
        cacheFileName = "yokoffing_readme_cache.md",
    ),
    KHANH(
        id = "khanh0209q",
        displayName = "khanh0209q",
        repoSlug = "khanh0209q/NextDNS-Config-Set-And-Forget",
        repoUrl = "https://github.com/khanh0209q/NextDNS-Config-Set-And-Forget",
        rawReadmeUrl = "https://raw.githubusercontent.com/khanh0209q/NextDNS-Config-Set-And-Forget/main/README.md",
        bundledAssetName = "khanh_readme_fallback.md",
        cacheFileName = "khanh_readme_cache.md",
    );

    companion object {
        fun fromId(raw: String?): GuideReferenceRepo =
            entries.firstOrNull { it.id.equals(raw, ignoreCase = true) } ?: YOKOFFING
    }
}

enum class YokoffingTier(
    val id: String,
    val label: String,
    val labelEn: String,
    val shortLabel: String,
    val shortLabelEn: String,
    val subtitle: String,
    val subtitleEn: String,
) {
    SET_AND_FORGET(
        id = "set_and_forget",
        label = "Set & Forget",
        labelEn = "Set & Forget",
        shortLabel = "Aman",
        shortLabelEn = "Safe",
        subtitle = "HaGeZi Multi NORMAL + OISD. Minim salah blokir; WhatsApp, notifikasi, dan aplikasi harian tetap lancar.",
        subtitleEn = "HaGeZi Multi NORMAL + OISD. Minimal false positives; keeps messaging, notifications, and daily apps smooth.",
    ),
    RECOMMENDED(
        id = "recommended",
        label = "Disarankan",
        labelEn = "Balanced (PRO)",
        shortLabel = "Disarankan",
        shortLabelEn = "Balanced",
        subtitle = "HaGeZi Multi PRO + NRD aktif. Keseimbangan terbaik antara proteksi dan kenyamanan.",
        subtitleEn = "HaGeZi Multi PRO + NRD enabled. Best balance between tracker blocking and daily usability.",
    ),
    STRICT(
        id = "strict",
        label = "Ketat (PRO++)",
        labelEn = "Strict (PRO++)",
        shortLabel = "Ketat",
        shortLabelEn = "Strict",
        subtitle = "HaGeZi Multi PRO++ + NRD + 24 TLD berisiko. Pemblokiran maksimal, sesekali butuh Allowlist.",
        subtitleEn = "HaGeZi Multi PRO++ + NRD + 24 abused TLDs. Aggressive blocking; may occasionally need Allowlist.",
    );

    fun localizedLabel(isEnglish: Boolean): String =
        localizedLabel(isEnglish, GuideReferenceRepo.YOKOFFING)

    fun localizedLabel(isEnglish: Boolean, repo: GuideReferenceRepo): String = when (repo) {
        GuideReferenceRepo.YOKOFFING -> if (isEnglish) labelEn else label
        GuideReferenceRepo.KHANH -> when (this) {
            SET_AND_FORGET -> if (isEnglish) "Phone & Laptop" else "HP & Laptop"
            RECOMMENDED -> if (isEnglish) "Home & PC" else "Rumah & PC"
            STRICT -> if (isEnglish) "Office" else "Kantor"
        }
    }

    fun localizedShortLabel(isEnglish: Boolean): String =
        localizedShortLabel(isEnglish, GuideReferenceRepo.YOKOFFING)

    fun localizedShortLabel(isEnglish: Boolean, repo: GuideReferenceRepo): String = when (repo) {
        GuideReferenceRepo.YOKOFFING -> if (isEnglish) shortLabelEn else shortLabel
        GuideReferenceRepo.KHANH -> when (this) {
            SET_AND_FORGET -> if (isEnglish) "Phone" else "HP"
            RECOMMENDED -> if (isEnglish) "Home & PC" else "Rumah"
            STRICT -> if (isEnglish) "Office" else "Kantor"
        }
    }

    fun localizedSubtitle(isEnglish: Boolean): String =
        localizedSubtitle(isEnglish, GuideReferenceRepo.YOKOFFING)

    fun localizedSubtitle(isEnglish: Boolean, repo: GuideReferenceRepo): String = when (repo) {
        GuideReferenceRepo.YOKOFFING -> if (isEnglish) subtitleEn else subtitle
        GuideReferenceRepo.KHANH -> when (this) {
            SET_AND_FORGET -> if (isEnglish) {
                "HaGeZi Multi NORMAL + OISD. Local Network off for Wi-Fi captive portals; optional Cache Boost on for mobile battery & quota; Untrusted Certs on; ECS & BAV off."
            } else {
                "HaGeZi Multi NORMAL + OISD. Local Network nonaktif agar captive portal Wi-Fi lancar; Cache Boost opsional aktif untuk hemat baterai & kuota HP; Untrusted Certs aktif; ECS & BAV nonaktif."
            }
            RECOMMENDED -> if (isEnglish) {
                "HaGeZi Multi NORMAL + OISD with DNS Rebinding (Local Network) on for home routers and PCs; AI Threat off."
            } else {
                "HaGeZi Multi NORMAL + OISD dengan DNS Rebinding (Local Network) aktif untuk router & PC rumah; AI Threat nonaktif."
            }
            STRICT -> if (isEnglish) {
                "Work network profile: AI-Driven Threat Detection & DNS Rebinding on, HaGeZi Multi NORMAL + OISD, Block Page & BAV off."
            } else {
                "Profil jaringan kerja: AI-Driven Threat Detection & DNS Rebinding aktif, HaGeZi Multi NORMAL + OISD, Block Page & BAV nonaktif."
            }
        }
    }

    companion object {
        fun fromId(raw: String?): YokoffingTier =
            entries.firstOrNull { it.id.equals(raw, ignoreCase = true) } ?: SET_AND_FORGET
    }
}

enum class GuideSource(val label: String, val labelEn: String) {
    BUNDLED("Bawaan Offline", "Offline bundled"),
    CACHED_GITHUB("Cache GitHub", "GitHub cache"),
    LIVE_GITHUB("Terbaru dari GitHub", "Live from GitHub");

    fun localizedLabel(isEnglish: Boolean): String = if (isEnglish) labelEn else label
}

/**
 * Single boolean recommendation parsed from a NextDNS GitHub configuration guide README.
 * Supports both curated NextDNS REST API keys and dynamically detected new headings/rows from GitHub.
 */
data class YokoffingToggleItem(
    val id: String,
    val section: String,
    val apiKey: String?,
    val candidateApiKeys: List<String> = emptyList(),
    val heading: String,
    val title: String,
    val recommended: Boolean,
    val setAndForgetOverride: Boolean? = null,
    val recommendedOverride: Boolean? = null,
    val strictOverride: Boolean? = null,
    val rationale: String,
    val rationaleEn: String? = null,
    val crossGuideNote: String? = null,
    val crossGuideNoteEn: String? = null,
    val isOptional: Boolean = false,
    val isNewFromGitHub: Boolean = false,
) {
    fun localizedRationale(isEnglish: Boolean): String =
        if (isEnglish && !rationaleEn.isNullOrBlank()) rationaleEn else rationale

    fun localizedCrossGuideNote(isEnglish: Boolean): String? =
        if (isEnglish && !crossGuideNoteEn.isNullOrBlank()) crossGuideNoteEn else crossGuideNote

    fun targetValueFor(tier: YokoffingTier): Boolean = when (tier) {
        YokoffingTier.SET_AND_FORGET -> setAndForgetOverride ?: recommended
        YokoffingTier.RECOMMENDED -> recommendedOverride ?: recommended
        YokoffingTier.STRICT -> strictOverride ?: recommended
    }

    /**
     * Resolves an actionable NextDNS API key for this guide item.
     * - Curated REST API keys are always returned directly.
     * - Newer/GitHub-added items are matched dynamically against live boolean keys returned by the
     *   user's profile so newly exposed NextDNS API fields work automatically without an app update.
     */
    fun resolveApiKey(
        liveSectionBooleanKeys: Set<String>,
        excludedKeys: Set<String> = emptySet(),
    ): String? {
        if (!apiKey.isNullOrBlank()) {
            return apiKey.takeUnless { section == "security" && it in SecurityConfig.RETIRED_TOGGLE_KEYS }
        }

        val eligibleKeys = liveSectionBooleanKeys.filterNot { live ->
            excludedKeys.any { ex -> ex.equals(live, ignoreCase = true) } ||
                (section == "security" && live in SecurityConfig.DEPRECATED_NOOP_KEYS)
        }

        for (candidate in candidateApiKeys) {
            val exact = eligibleKeys.firstOrNull { it.equals(candidate, ignoreCase = true) }
            if (exact != null) return exact
        }

        val normalizedHeading = normalizeMatchToken(heading)
        if (normalizedHeading.length >= 6) {
            val fuzzy = eligibleKeys.firstOrNull { liveKey ->
                val normKey = normalizeMatchToken(liveKey)
                normKey.length >= 4 && (normKey == normalizedHeading ||
                    normalizedHeading.contains(normKey) ||
                    normKey.contains(normalizedHeading))
            }
            if (fuzzy != null) return fuzzy
        }

        return null
    }

    companion object {
        private val nonAlphaNumRegex = Regex("[^a-z0-9]")

        internal fun normalizeMatchToken(raw: String): String =
            raw.lowercase(Locale.ROOT)
                .replace("block ", "")
                .replace("enable ", "")
                .replace("enforce ", "")
                .replace("disrupt ", "")
                .replace("use ", "")
                .replace(nonAlphaNumRegex, "")
    }
}

data class YokoffingBlocklistTierPlan(
    val tier: YokoffingTier,
    val recommendedBlocklistIds: List<String>,
    val removeNextDnsRecommended: Boolean = true,
    val omittedBlocklistIds: Set<String> = emptySet(),
    val rationale: String,
    val rationaleEn: String? = null,
    val regionalNote: String? = null,
    val regionalNoteEn: String? = null,
    val suggestedRegionalBlocklistId: String? = null,
) {
    fun localizedRationale(isEnglish: Boolean): String =
        if (isEnglish && !rationaleEn.isNullOrBlank()) rationaleEn else rationale

    fun localizedRegionalNote(isEnglish: Boolean): String? =
        if (isEnglish && !regionalNoteEn.isNullOrBlank()) regionalNoteEn else regionalNote
}

data class YokoffingDomainPack(
    val id: String,
    val listType: DomainListType,
    val title: String,
    val titleEn: String? = null,
    val description: String,
    val descriptionEn: String? = null,
    val consequence: String? = null,
    val consequenceEn: String? = null,
    val domains: List<String>,
    val isEssential: Boolean = false,
    val isCaution: Boolean = false,
    val hasTradeoffWarning: Boolean = false,
) {
    fun localizedTitle(isEnglish: Boolean): String =
        if (isEnglish && !titleEn.isNullOrBlank()) titleEn else title

    fun localizedDescription(isEnglish: Boolean): String =
        if (isEnglish && !descriptionEn.isNullOrBlank()) descriptionEn else description

    fun localizedConsequence(isEnglish: Boolean): String? =
        if (isEnglish && !consequenceEn.isNullOrBlank()) consequenceEn else consequence
}

data class GuidePresetSummary(
    val techHighlights: String,
    val roleSummary: String,
)

data class YokoffingGuideData(
    val repo: GuideReferenceRepo = GuideReferenceRepo.YOKOFFING,
    val toggles: List<YokoffingToggleItem> = emptyList(),
    val blocklistTiers: Map<YokoffingTier, YokoffingBlocklistTierPlan> = emptyMap(),
    val recommendedNativeBrands: List<String> = emptyList(),
    val recommendedTlds: List<String> = emptyList(),
    val recommendedLogLocation: String? = "ch",
    val recommendedLogRetention: Int? = null,
    val recommendedParentalCategories: Map<YokoffingTier, List<String>> = emptyMap(),
    val clearNativeTrackingWhenApplying: Boolean = false,
    val clearParentalServicesWhenApplying: Boolean = false,
    val denylistPacks: List<YokoffingDomainPack> = emptyList(),
    val allowlistPacks: List<YokoffingDomainPack> = emptyList(),
    val source: GuideSource = GuideSource.BUNDLED,
    val lastSyncedAtMillis: Long? = null,
    val etag: String? = null,
    val repoUrl: String = REPO_URL,
) {
    fun blocklistPlanFor(tier: YokoffingTier): YokoffingBlocklistTierPlan =
        blocklistTiers[tier] ?: defaultBlocklistPlan(tier)

    fun parentalCategoriesFor(tier: YokoffingTier): List<String> =
        recommendedParentalCategories[tier].orEmpty()

    fun managedParentalCategories(): Set<String> =
        recommendedParentalCategories.values.flatten().toSet()

    fun togglesForSection(section: String): List<YokoffingToggleItem> =
        toggles.filter { it.section == section }

    fun presetSummaryFor(tier: YokoffingTier, isEnglish: Boolean): GuidePresetSummary {
        fun targetOf(apiKey: String): Boolean =
            toggles.firstOrNull { it.apiKey == apiKey }?.targetValueFor(tier) == true

        val techParts = buildList<String> {
            blocklistPlanFor(tier).recommendedBlocklistIds
                .map(::formatShortBlocklistName)
                .forEach { formatted ->
                    if (formatted !in this) add(formatted)
                }

            when (repo) {
                GuideReferenceRepo.YOKOFFING -> {
                    if (targetOf("nrd")) add("NRD")
                    if (tier == YokoffingTier.STRICT && recommendedTlds.isNotEmpty()) {
                        add(if (isEnglish) "${recommendedTlds.size} TLDs" else "${recommendedTlds.size} TLD")
                    }
                }
                GuideReferenceRepo.KHANH -> {
                    if (targetOf("nrd")) add("NRD")
                    if (targetOf("aiThreatDetection")) add("AI Threat")
                    if (targetOf("dnsRebinding")) add("DNS Rebinding")
                    if (tier == YokoffingTier.SET_AND_FORGET && targetOf("performance.cacheBoost")) {
                        add("Cache Boost")
                    }
                }
            }
        }

        val roleSummary = when (repo) {
            GuideReferenceRepo.YOKOFFING -> when (tier) {
                YokoffingTier.SET_AND_FORGET -> if (isEnglish) {
                    "Minimal breakage, smooth for daily apps."
                } else {
                    "Minim salah blokir, lancar untuk harian."
                }
                YokoffingTier.RECOMMENDED -> if (isEnglish) {
                    "Best balance of protection and usability."
                } else {
                    "Seimbang antara proteksi dan kenyamanan."
                }
                YokoffingTier.STRICT -> if (isEnglish) {
                    "Maximum blocking, may need Allowlist."
                } else {
                    "Blokir maksimal, kadang perlu Allowlist."
                }
            }
            GuideReferenceRepo.KHANH -> when (tier) {
                YokoffingTier.SET_AND_FORGET -> if (isEnglish) {
                    "Battery-friendly & captive-portal safe."
                } else {
                    "Hemat baterai/kuota & ramah Wi-Fi publik."
                }
                YokoffingTier.RECOMMENDED -> if (isEnglish) {
                    "Tailored for home routers & PCs."
                } else {
                    "Aman untuk router & PC jaringan rumah."
                }
                YokoffingTier.STRICT -> if (isEnglish) {
                    "Hardened for work networks."
                } else {
                    "Keamanan ekstra untuk jaringan kerja."
                }
            }
        }

        return GuidePresetSummary(
            techHighlights = techParts.joinToString(" + "),
            roleSummary = roleSummary,
        )
    }

    companion object {
        const val REPO_URL = "https://github.com/yokoffing/NextDNS-Config"
        const val RAW_README_URL =
            "https://raw.githubusercontent.com/yokoffing/NextDNS-Config/main/README.md"

        val MANAGED_HAGEZI_AND_DEFAULT_BLOCKLISTS = setOf(
            "nextdns-recommended",
            "hagezi-multi-light",
            "hagezi-multi-normal",
            "hagezi-multi-pro",
            "hagezi-multi-pro-plus",
            "hagezi-multi-ultimate",
            "oisd",
        )

        val EMPTY = YokoffingGuideData()

        fun formatShortBlocklistName(id: String): String = when (id) {
            "hagezi-multi-light" -> "HaGeZi Light"
            "hagezi-multi-normal" -> "HaGeZi Normal"
            "hagezi-multi-pro" -> "HaGeZi Pro"
            "hagezi-multi-pro-plus" -> "HaGeZi Pro++"
            "hagezi-multi-ultimate" -> "HaGeZi Ultimate"
            "oisd" -> "OISD"
            "nextdns-recommended" -> "NextDNS Default"
            "abpindo" -> "ABPindo"
            else -> id.split('-')
                .filter { it.isNotBlank() }
                .joinToString(" ") { part ->
                    part.replaceFirstChar { it.titlecase(Locale.ROOT) }
                }
        }

        fun defaultBlocklistPlan(tier: YokoffingTier): YokoffingBlocklistTierPlan = when (tier) {
            YokoffingTier.SET_AND_FORGET -> YokoffingBlocklistTierPlan(
                tier = tier,
                recommendedBlocklistIds = listOf("hagezi-multi-normal", "oisd"),
                removeNextDnsRecommended = true,
                rationale = "Memblokir iklan, pelacak, dan situs berbahaya tanpa merepotkan (set-and-forget).",
                rationaleEn = "Blocks ads, trackers, and badware with virtually zero false positives (set-and-forget).",
            )
            YokoffingTier.RECOMMENDED -> YokoffingBlocklistTierPlan(
                tier = tier,
                recommendedBlocklistIds = listOf("hagezi-multi-pro"),
                removeNextDnsRecommended = true,
                rationale = "Memblokir lebih banyak pelacak dengan gangguan situs yang sangat minim (pilihan utama Yokoffing).",
                rationaleEn = "Blocks more trackers while keeping site breakage minimal (Yokoffing's primary pick).",
            )
            YokoffingTier.STRICT -> YokoffingBlocklistTierPlan(
                tier = tier,
                recommendedBlocklistIds = listOf("hagezi-multi-pro-plus"),
                removeNextDnsRecommended = true,
                rationale = "Pemblokiran lebih agresif; sesekali mungkin perlu menambahkan situs tertentu ke Allowlist.",
                rationaleEn = "Aggressive blocking; may occasionally require adding a domain to Allowlist.",
            )
        }
    }
}

sealed interface GuideSyncResult {
    data class Updated(val guide: YokoffingGuideData) : GuideSyncResult
    data class UpToDate(val guide: YokoffingGuideData) : GuideSyncResult
    data class Failed(
        val message: String,
        val fallbackGuide: YokoffingGuideData,
        val messageEn: String = message,
    ) : GuideSyncResult {
        fun localizedMessage(isEnglish: Boolean): String = if (isEnglish) messageEn else message
    }
}
