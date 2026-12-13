package id.ridhozahrann.nextdns.core.backup

import id.ridhozahrann.nextdns.core.util.formatLocationLabel
import id.ridhozahrann.nextdns.core.util.formatRetentionLabel
import id.ridhozahrann.nextdns.data.model.DomainRule
import id.ridhozahrann.nextdns.data.model.FeatureCatalog
import id.ridhozahrann.nextdns.data.model.ParentalControlConfig
import id.ridhozahrann.nextdns.data.model.PrivacyConfig
import id.ridhozahrann.nextdns.data.model.ProfileFullConfig
import id.ridhozahrann.nextdns.data.model.SecurityConfig
import id.ridhozahrann.nextdns.data.model.SettingsConfig
import java.util.Locale

enum class ProfileDiffKind {
    CHANGED,
    ONLY_LEFT,
    ONLY_RIGHT,
}

enum class ProfileDiffSectionId {
    SECURITY,
    PRIVACY,
    PARENTAL,
    SETTINGS,
    DENYLIST,
    ALLOWLIST,
    REWRITES,
}

data class ProfileDiffItem(
    val label: String,
    val leftValue: String,
    val rightValue: String,
    val kind: ProfileDiffKind,
)

data class ProfileDiffSection(
    val id: ProfileDiffSectionId,
    val items: List<ProfileDiffItem>,
)

data class ProfileComparisonResult(
    val summary: ProfileConfigDiffSummary,
    val sections: List<ProfileDiffSection>,
) {
    val totalDifferences: Int
        get() = sections.sumOf { it.items.size }
}

/**
 * Pure-Kotlin comparator between two [ProfileFullConfig] snapshots/profiles, producing
 * both an aggregate [ProfileConfigDiffSummary] and categorized human-readable diff items.
 */
object ProfileCompareEngine {
    private val ALL_SECTIONS = setOf(
        "security",
        "privacy",
        "parentalControl",
        "settings",
        "denylist",
        "allowlist",
        "rewrites",
    )

    fun compare(
        left: ProfileFullConfig,
        right: ProfileFullConfig,
        catalog: FeatureCatalog,
        isEnglish: Boolean,
    ): ProfileComparisonResult {
        val summary = ProfileBackupManager.computeDiffSummary(
            current = left,
            target = right,
            includedSections = ALL_SECTIONS,
        )

        val onLabel = if (isEnglish) "ON" else "AKTIF"
        val offLabel = if (isEnglish) "OFF" else "NONAKTIF"
        val presentLabel = if (isEnglish) "Enabled" else "Aktif"
        val absentLabel = "—"
        val activeLabel = if (isEnglish) "Active" else "Aktif"
        val pausedLabel = if (isEnglish) "Paused" else "Dijeda"

        val sections = buildList {
            val securityItems = buildSecurityItems(
                left = left.security,
                right = right.security,
                catalog = catalog,
                isEnglish = isEnglish,
                onLabel = onLabel,
                offLabel = offLabel,
                presentLabel = presentLabel,
                absentLabel = absentLabel,
            )
            if (securityItems.isNotEmpty()) {
                add(ProfileDiffSection(ProfileDiffSectionId.SECURITY, securityItems))
            }

            val privacyItems = buildPrivacyItems(
                left = left.privacy,
                right = right.privacy,
                catalog = catalog,
                isEnglish = isEnglish,
                onLabel = onLabel,
                offLabel = offLabel,
                presentLabel = presentLabel,
                absentLabel = absentLabel,
            )
            if (privacyItems.isNotEmpty()) {
                add(ProfileDiffSection(ProfileDiffSectionId.PRIVACY, privacyItems))
            }

            val parentalItems = buildParentalItems(
                left = left.parentalControl,
                right = right.parentalControl,
                catalog = catalog,
                isEnglish = isEnglish,
                onLabel = onLabel,
                offLabel = offLabel,
                absentLabel = absentLabel,
            )
            if (parentalItems.isNotEmpty()) {
                add(ProfileDiffSection(ProfileDiffSectionId.PARENTAL, parentalItems))
            }

            val settingsItems = buildSettingsItems(
                left = left.settings,
                right = right.settings,
                catalog = catalog,
                isEnglish = isEnglish,
                onLabel = onLabel,
                offLabel = offLabel,
                absentLabel = absentLabel,
            )
            if (settingsItems.isNotEmpty()) {
                add(ProfileDiffSection(ProfileDiffSectionId.SETTINGS, settingsItems))
            }

            val denyItems = buildDomainItems(
                left = left.denylist,
                right = right.denylist,
                activeLabel = activeLabel,
                pausedLabel = pausedLabel,
                absentLabel = absentLabel,
            )
            if (denyItems.isNotEmpty()) {
                add(ProfileDiffSection(ProfileDiffSectionId.DENYLIST, denyItems))
            }

            val allowItems = buildDomainItems(
                left = left.allowlist,
                right = right.allowlist,
                activeLabel = activeLabel,
                pausedLabel = pausedLabel,
                absentLabel = absentLabel,
            )
            if (allowItems.isNotEmpty()) {
                add(ProfileDiffSection(ProfileDiffSectionId.ALLOWLIST, allowItems))
            }

            val rewriteItems = buildRewriteItems(left, right, absentLabel)
            if (rewriteItems.isNotEmpty()) {
                add(ProfileDiffSection(ProfileDiffSectionId.REWRITES, rewriteItems))
            }
        }

        return ProfileComparisonResult(
            summary = summary,
            sections = sections,
        )
    }

    private fun buildSecurityItems(
        left: SecurityConfig,
        right: SecurityConfig,
        catalog: FeatureCatalog,
        isEnglish: Boolean,
        onLabel: String,
        offLabel: String,
        presentLabel: String,
        absentLabel: String,
    ): List<ProfileDiffItem> {
        val items = mutableListOf<ProfileDiffItem>()
        val toggleKeys = ((left.boolToggles.keys + right.boolToggles.keys) - SecurityConfig.DEPRECATED_NOOP_KEYS).sorted()
        for (key in toggleKeys) {
            val lVal = left.valueFor(key)
            val rVal = right.valueFor(key)
            if (lVal != rVal) {
                val title = catalog.findFeature("security", key)?.localizedTitle(isEnglish) ?: key
                items += ProfileDiffItem(
                    label = title,
                    leftValue = if (lVal) onLabel else offLabel,
                    rightValue = if (rVal) onLabel else offLabel,
                    kind = ProfileDiffKind.CHANGED,
                )
            }
        }
        val leftTlds = left.normalizedTldSet()
        val rightTlds = right.normalizedTldSet()
        val diffTlds = ((leftTlds - rightTlds) + (rightTlds - leftTlds)).sorted()
        for (tld in diffTlds) {
            val inLeft = tld in leftTlds
            items += ProfileDiffItem(
                label = "TLD .$tld",
                leftValue = if (inLeft) presentLabel else absentLabel,
                rightValue = if (inLeft) absentLabel else presentLabel,
                kind = if (inLeft) ProfileDiffKind.ONLY_LEFT else ProfileDiffKind.ONLY_RIGHT,
            )
        }
        return items
    }

    private fun buildPrivacyItems(
        left: PrivacyConfig,
        right: PrivacyConfig,
        catalog: FeatureCatalog,
        isEnglish: Boolean,
        onLabel: String,
        offLabel: String,
        presentLabel: String,
        absentLabel: String,
    ): List<ProfileDiffItem> {
        val items = mutableListOf<ProfileDiffItem>()
        val toggleKeys = (left.boolToggles.keys + right.boolToggles.keys).sorted()
        for (key in toggleKeys) {
            val lVal = left.valueFor(key)
            val rVal = right.valueFor(key)
            if (lVal != rVal) {
                val title = catalog.findFeature("privacy", key)?.localizedTitle(isEnglish) ?: key
                items += ProfileDiffItem(
                    label = title,
                    leftValue = if (lVal) onLabel else offLabel,
                    rightValue = if (rVal) onLabel else offLabel,
                    kind = ProfileDiffKind.CHANGED,
                )
            }
        }

        val blocklistById = catalog.blocklists.associateBy { it.id }
        val diffBlocklists = ((left.activeBlocklistIds - right.activeBlocklistIds) +
            (right.activeBlocklistIds - left.activeBlocklistIds)).sorted()
        for (id in diffBlocklists) {
            val inLeft = id in left.activeBlocklistIds
            val title = blocklistById[id]?.localizedName(isEnglish) ?: id
            items += ProfileDiffItem(
                label = title,
                leftValue = if (inLeft) presentLabel else absentLabel,
                rightValue = if (inLeft) absentLabel else presentLabel,
                kind = if (inLeft) ProfileDiffKind.ONLY_LEFT else ProfileDiffKind.ONLY_RIGHT,
            )
        }

        val nativeById = catalog.natives.associateBy { it.id }
        val diffNatives = ((left.activeNativeIds - right.activeNativeIds) +
            (right.activeNativeIds - left.activeNativeIds)).sorted()
        for (id in diffNatives) {
            val inLeft = id in left.activeNativeIds
            val title = nativeById[id]?.localizedName(isEnglish) ?: id
            val nativePrefix = if (isEnglish) "Native: " else "Pelacak: "
            items += ProfileDiffItem(
                label = "$nativePrefix$title",
                leftValue = if (inLeft) presentLabel else absentLabel,
                rightValue = if (inLeft) absentLabel else presentLabel,
                kind = if (inLeft) ProfileDiffKind.ONLY_LEFT else ProfileDiffKind.ONLY_RIGHT,
            )
        }
        return items
    }

    private fun buildParentalItems(
        left: ParentalControlConfig,
        right: ParentalControlConfig,
        catalog: FeatureCatalog,
        isEnglish: Boolean,
        onLabel: String,
        offLabel: String,
        absentLabel: String,
    ): List<ProfileDiffItem> {
        val items = mutableListOf<ProfileDiffItem>()
        val toggleKeys = (left.boolToggles.keys + right.boolToggles.keys).sorted()
        for (key in toggleKeys) {
            val lVal = left.valueFor(key)
            val rVal = right.valueFor(key)
            if (lVal != rVal) {
                val title = catalog.findFeature("parentalControl", key)?.localizedTitle(isEnglish) ?: key
                items += ProfileDiffItem(
                    label = title,
                    leftValue = if (lVal) onLabel else offLabel,
                    rightValue = if (rVal) onLabel else offLabel,
                    kind = ProfileDiffKind.CHANGED,
                )
            }
        }

        val recreationTag = if (isEnglish) " (Recreation)" else " (Istirahat)"
        val catById = catalog.parentalCategories.associateBy { it.id }
        val allCategories = (left.categories.keys + right.categories.keys).sorted()
        for (id in allCategories) {
            val lActive = left.categories[id] == true
            val rActive = right.categories[id] == true
            val lRec = lActive && (left.categoryRecreation[id] == true)
            val rRec = rActive && (right.categoryRecreation[id] == true)
            if (lActive != rActive || lRec != rRec) {
                val title = catById[id]?.localizedName(isEnglish) ?: id
                val lDesc = if (!lActive) absentLabel else if (lRec) "$onLabel$recreationTag" else onLabel
                val rDesc = if (!rActive) absentLabel else if (rRec) "$onLabel$recreationTag" else onLabel
                items += ProfileDiffItem(
                    label = title,
                    leftValue = lDesc,
                    rightValue = rDesc,
                    kind = when {
                        lActive && !rActive -> ProfileDiffKind.ONLY_LEFT
                        !lActive && rActive -> ProfileDiffKind.ONLY_RIGHT
                        else -> ProfileDiffKind.CHANGED
                    },
                )
            }
        }

        val svcById = catalog.parentalServices.associateBy { it.id }
        val allServices = (left.services.keys + right.services.keys).sorted()
        for (id in allServices) {
            val lActive = left.services[id] == true
            val rActive = right.services[id] == true
            val lRec = lActive && (left.serviceRecreation[id] == true)
            val rRec = rActive && (right.serviceRecreation[id] == true)
            if (lActive != rActive || lRec != rRec) {
                val title = svcById[id]?.localizedName(isEnglish) ?: id
                val lDesc = if (!lActive) absentLabel else if (lRec) "$onLabel$recreationTag" else onLabel
                val rDesc = if (!rActive) absentLabel else if (rRec) "$onLabel$recreationTag" else onLabel
                items += ProfileDiffItem(
                    label = title,
                    leftValue = lDesc,
                    rightValue = rDesc,
                    kind = when {
                        lActive && !rActive -> ProfileDiffKind.ONLY_LEFT
                        !lActive && rActive -> ProfileDiffKind.ONLY_RIGHT
                        else -> ProfileDiffKind.CHANGED
                    },
                )
            }
        }

        if (left.recreation != right.recreation) {
            val leftDays = left.recreation.times.size
            val rightDays = right.recreation.times.size
            val daysWord = if (isEnglish) "days" else "hari"
            val lTz = left.recreation.timezone?.takeIf { it.isNotBlank() } ?: "UTC"
            val rTz = right.recreation.timezone?.takeIf { it.isNotBlank() } ?: "UTC"
            items += ProfileDiffItem(
                label = if (isEnglish) "Recreation schedule" else "Jadwal waktu istirahat",
                leftValue = "$leftDays $daysWord ($lTz)",
                rightValue = "$rightDays $daysWord ($rTz)",
                kind = ProfileDiffKind.CHANGED,
            )
        }
        return items
    }

    private fun buildSettingsItems(
        left: SettingsConfig,
        right: SettingsConfig,
        catalog: FeatureCatalog,
        isEnglish: Boolean,
        onLabel: String,
        offLabel: String,
        absentLabel: String,
    ): List<ProfileDiffItem> {
        val items = mutableListOf<ProfileDiffItem>()
        val toggleKeys = (left.boolToggles.keys + right.boolToggles.keys).sorted()
        for (key in toggleKeys) {
            val lVal = left.valueFor(key)
            val rVal = right.valueFor(key)
            if (lVal != rVal) {
                val title = catalog.findFeature("settings", key)?.localizedTitle(isEnglish) ?: key
                items += ProfileDiffItem(
                    label = title,
                    leftValue = if (lVal) onLabel else offLabel,
                    rightValue = if (rVal) onLabel else offLabel,
                    kind = ProfileDiffKind.CHANGED,
                )
            }
        }
        val lLocNorm = left.logLocation?.trim()?.lowercase(Locale.ROOT).orEmpty()
        val rLocNorm = right.logLocation?.trim()?.lowercase(Locale.ROOT).orEmpty()
        if (lLocNorm != rLocNorm) {
            items += ProfileDiffItem(
                label = if (isEnglish) "Log storage region" else "Lokasi penyimpanan log",
                leftValue = formatLocationLabel(left.logLocation, isEnglish),
                rightValue = formatLocationLabel(right.logLocation, isEnglish),
                kind = ProfileDiffKind.CHANGED,
            )
        }
        if (left.logRetention != right.logRetention) {
            items += ProfileDiffItem(
                label = if (isEnglish) "Log retention" else "Retensi log",
                leftValue = formatRetentionLabel(left.logRetention, isEnglish),
                rightValue = formatRetentionLabel(right.logRetention, isEnglish),
                kind = ProfileDiffKind.CHANGED,
            )
        }
        return items
    }

    private fun buildDomainItems(
        left: List<DomainRule>,
        right: List<DomainRule>,
        activeLabel: String,
        pausedLabel: String,
        absentLabel: String,
    ): List<ProfileDiffItem> {
        val leftByLower = left.associateBy { it.id.lowercase(Locale.ROOT) }
        val rightByLower = right.associateBy { it.id.lowercase(Locale.ROOT) }
        val allKeys = (leftByLower.keys + rightByLower.keys).sorted()
        return buildList {
            for (key in allKeys) {
                val lRule = leftByLower[key]
                val rRule = rightByLower[key]
                when {
                    lRule != null && rRule == null -> add(
                        ProfileDiffItem(
                            label = lRule.id,
                            leftValue = if (lRule.active) activeLabel else pausedLabel,
                            rightValue = absentLabel,
                            kind = ProfileDiffKind.ONLY_LEFT,
                        ),
                    )
                    lRule == null && rRule != null -> add(
                        ProfileDiffItem(
                            label = rRule.id,
                            leftValue = absentLabel,
                            rightValue = if (rRule.active) activeLabel else pausedLabel,
                            kind = ProfileDiffKind.ONLY_RIGHT,
                        ),
                    )
                    lRule != null && rRule != null && lRule.active != rRule.active -> add(
                        ProfileDiffItem(
                            label = lRule.id,
                            leftValue = if (lRule.active) activeLabel else pausedLabel,
                            rightValue = if (rRule.active) activeLabel else pausedLabel,
                            kind = ProfileDiffKind.CHANGED,
                        ),
                    )
                }
            }
        }
    }

    private fun buildRewriteItems(
        left: ProfileFullConfig,
        right: ProfileFullConfig,
        absentLabel: String,
    ): List<ProfileDiffItem> {
        val leftMap = left.rewrites.associate { "${it.name.lowercase(Locale.ROOT)}->${it.content.lowercase(Locale.ROOT)}" to it }
        val rightMap = right.rewrites.associate { "${it.name.lowercase(Locale.ROOT)}->${it.content.lowercase(Locale.ROOT)}" to it }
        val keys = (leftMap.keys + rightMap.keys).sorted()
        return buildList {
            for (k in keys) {
                val lRw = leftMap[k]
                val rRw = rightMap[k]
                when {
                    lRw != null && rRw == null -> add(
                        ProfileDiffItem(
                            label = lRw.name,
                            leftValue = lRw.content,
                            rightValue = absentLabel,
                            kind = ProfileDiffKind.ONLY_LEFT,
                        ),
                    )
                    lRw == null && rRw != null -> add(
                        ProfileDiffItem(
                            label = rRw.name,
                            leftValue = absentLabel,
                            rightValue = rRw.content,
                            kind = ProfileDiffKind.ONLY_RIGHT,
                        ),
                    )
                }
            }
        }
    }
}
