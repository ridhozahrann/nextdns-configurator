package id.ridhozahrann.nextdns.data.guide

import id.ridhozahrann.nextdns.data.model.DomainListType
import java.util.Locale

enum class YokoffingTier(
    val id: String,
    val label: String,
    val shortLabel: String,
    val subtitle: String,
) {
    SET_AND_FORGET(
        id = "set_and_forget",
        label = "Set & Forget",
        shortLabel = "Aman",
        subtitle = "HaGeZi Multi NORMAL + OISD. Minim salah blokir, cocok untuk keluarga & router.",
    ),
    RECOMMENDED(
        id = "recommended",
        label = "Disarankan",
        shortLabel = "Disarankan",
        subtitle = "HaGeZi Multi PRO + NRD aktif. Keseimbangan terbaik antara proteksi dan kenyamanan.",
    ),
    STRICT(
        id = "strict",
        label = "Ketat (PRO++)",
        shortLabel = "Ketat",
        subtitle = "HaGeZi Multi PRO++ + NRD + 24 TLD berisiko. Pemblokiran maksimal, sesekali butuh Allowlist.",
    );

    companion object {
        fun fromId(raw: String?): YokoffingTier =
            entries.firstOrNull { it.id.equals(raw, ignoreCase = true) } ?: SET_AND_FORGET
    }
}

enum class GuideSource(val label: String) {
    BUNDLED("Bawaan Offline"),
    CACHED_GITHUB("Cache GitHub"),
    LIVE_GITHUB("Terbaru dari GitHub"),
}

/**
 * Single boolean recommendation parsed from yokoffing/NextDNS-Config README.
 * Supports both curated NextDNS REST API keys and dynamically detected new headings from GitHub.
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
    val rationale: String,
    val isOptional: Boolean = false,
    val isNewFromGitHub: Boolean = false,
) {
    fun targetValueFor(tier: YokoffingTier): Boolean =
        if (tier == YokoffingTier.SET_AND_FORGET && setAndForgetOverride != null) {
            setAndForgetOverride
        } else {
            recommended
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
        if (!apiKey.isNullOrBlank()) return apiKey

        val eligibleKeys = liveSectionBooleanKeys.filterNot { live ->
            excludedKeys.any { ex -> ex.equals(live, ignoreCase = true) }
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
    val rationale: String,
)

data class YokoffingDomainPack(
    val id: String,
    val listType: DomainListType,
    val title: String,
    val description: String,
    val domains: List<String>,
    val isEssential: Boolean = false,
    val isCaution: Boolean = false,
)

data class YokoffingGuideData(
    val toggles: List<YokoffingToggleItem> = emptyList(),
    val blocklistTiers: Map<YokoffingTier, YokoffingBlocklistTierPlan> = emptyMap(),
    val recommendedNativeBrands: List<String> = emptyList(),
    val recommendedTlds: List<String> = emptyList(),
    val recommendedLogLocation: String? = "ch",
    val denylistPacks: List<YokoffingDomainPack> = emptyList(),
    val allowlistPacks: List<YokoffingDomainPack> = emptyList(),
    val source: GuideSource = GuideSource.BUNDLED,
    val lastSyncedAtMillis: Long? = null,
    val etag: String? = null,
    val repoUrl: String = REPO_URL,
) {
    fun blocklistPlanFor(tier: YokoffingTier): YokoffingBlocklistTierPlan =
        blocklistTiers[tier] ?: defaultBlocklistPlan(tier)

    fun togglesForSection(section: String): List<YokoffingToggleItem> =
        toggles.filter { it.section == section }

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

        fun defaultBlocklistPlan(tier: YokoffingTier): YokoffingBlocklistTierPlan = when (tier) {
            YokoffingTier.SET_AND_FORGET -> YokoffingBlocklistTierPlan(
                tier = tier,
                recommendedBlocklistIds = listOf("hagezi-multi-normal", "oisd"),
                removeNextDnsRecommended = true,
                rationale = "Memblokir iklan, pelacak, dan situs berbahaya tanpa merepotkan (set-and-forget).",
            )
            YokoffingTier.RECOMMENDED -> YokoffingBlocklistTierPlan(
                tier = tier,
                recommendedBlocklistIds = listOf("hagezi-multi-pro"),
                removeNextDnsRecommended = true,
                rationale = "Memblokir lebih banyak pelacak dengan gangguan situs yang sangat minim (pilihan utama Yokoffing).",
            )
            YokoffingTier.STRICT -> YokoffingBlocklistTierPlan(
                tier = tier,
                recommendedBlocklistIds = listOf("hagezi-multi-pro-plus"),
                removeNextDnsRecommended = true,
                rationale = "Pemblokiran lebih agresif; sesekali mungkin perlu menambahkan situs tertentu ke Allowlist.",
            )
        }
    }
}

sealed interface GuideSyncResult {
    data class Updated(val guide: YokoffingGuideData) : GuideSyncResult
    data class UpToDate(val guide: YokoffingGuideData) : GuideSyncResult
    data class Failed(val message: String, val fallbackGuide: YokoffingGuideData) : GuideSyncResult
}
