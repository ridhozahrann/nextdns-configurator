package id.ridhozahrann.nextdns.ui.screens

import id.ridhozahrann.nextdns.data.guide.YokoffingBlocklistTierPlan
import id.ridhozahrann.nextdns.data.guide.YokoffingGuideData
import id.ridhozahrann.nextdns.data.guide.YokoffingTier
import id.ridhozahrann.nextdns.data.guide.YokoffingToggleItem
import id.ridhozahrann.nextdns.ui.state.AppUiState

internal data class EvaluatedToggle(
    val item: YokoffingToggleItem,
    val resolvedKey: String?,
    val currentValue: Boolean?,
    val targetValue: Boolean,
) {
    val isSupportedByApi: Boolean get() = resolvedKey != null
    val isMatched: Boolean get() = currentValue != null && currentValue == targetValue
}

internal data class GuideEvaluationSummary(
    val evaluatedToggles: List<EvaluatedToggle>,
    val blocklistPlan: YokoffingBlocklistTierPlan,
    val missingBlocklists: List<String>,
    val extraManagedBlocklists: List<String>,
    val targetLogLocation: String?,
    val targetLogRetention: Int?,
    val missingParentalCategories: List<String>,
    val extraManagedParentalCategories: List<String>,
    val extraGuideNativeIds: List<String>,
    val extraGuideParentalServiceIds: List<String>,
    val toggleDiffCount: Int,
    val matchedToggleCount: Int,
    val actionableToggleCount: Int,
) {
    val isBlocklistMatched: Boolean
        get() = missingBlocklists.isEmpty() && extraManagedBlocklists.isEmpty()

    val isLogLocationMatched: Boolean
        get() = targetLogLocation == null

    val isLogRetentionMatched: Boolean
        get() = targetLogRetention == null

    val coreDiffCount: Int
        get() = toggleDiffCount +
            missingBlocklists.size +
            extraManagedBlocklists.size +
            (if (targetLogLocation != null) 1 else 0) +
            (if (targetLogRetention != null) 1 else 0) +
            missingParentalCategories.size +
            extraManagedParentalCategories.size

    val guideExtrasDiffCount: Int
        get() = extraGuideNativeIds.size + extraGuideParentalServiceIds.size

    val totalDiffCount: Int
        get() = coreDiffCount + guideExtrasDiffCount
}

internal fun evaluateGuideProfile(
    state: AppUiState,
    tier: YokoffingTier,
): GuideEvaluationSummary {
    val guide = state.yokoffingGuide
    val claimedKeysBySection = guide.toggles
        .filter { !it.apiKey.isNullOrBlank() }
        .groupBy { it.section }
        .mapValues { (_, items) -> items.mapNotNull { it.apiKey }.toSet() }

    val evaluated = guide.toggles.map { item ->
        val liveKeys = when (item.section) {
            "security" -> state.security.boolToggles.keys
            "privacy" -> state.privacy.boolToggles.keys
            "parentalControl" -> state.parentalControl.boolToggles.keys
            "settings" -> state.settings.boolToggles.keys
            else -> emptySet()
        }
        val excluded = if (item.apiKey.isNullOrBlank()) claimedKeysBySection[item.section].orEmpty() else emptySet()
        val resolvedKey = item.resolveApiKey(liveKeys, excluded)
        val currentValue = resolvedKey?.let { key ->
            when (item.section) {
                "security" -> state.security.valueFor(key)
                "privacy" -> state.privacy.valueFor(key)
                "parentalControl" -> state.parentalControl.valueFor(key)
                "settings" -> state.settings.valueFor(key)
                else -> null
            }
        }
        EvaluatedToggle(
            item = item,
            resolvedKey = resolvedKey,
            currentValue = currentValue,
            targetValue = item.targetValueFor(tier),
        )
    }

    val actionable = evaluated.filter { it.isSupportedByApi }
    val matched = actionable.count { it.isMatched }
    val diffToggles = actionable.count { !it.isMatched }

    val blocklistPlan = guide.blocklistPlanFor(tier)
    val desiredBlocklists = blocklistPlan.recommendedBlocklistIds.toSet()
    val missingBlocklists = blocklistPlan.recommendedBlocklistIds.filterNot {
        it in state.privacy.activeBlocklistIds
    }
    val extraManagedBlocklists = state.privacy.activeBlocklistIds.filter { id ->
        id !in desiredBlocklists && (
            (blocklistPlan.removeNextDnsRecommended && id == "nextdns-recommended") ||
                id in blocklistPlan.omittedBlocklistIds ||
                id in YokoffingGuideData.MANAGED_HAGEZI_AND_DEFAULT_BLOCKLISTS
            )
    }
    val targetLogLocation = guide.recommendedLogLocation
        ?.takeIf { !it.equals(state.settings.logLocation, ignoreCase = true) }
    val targetLogRetention = guide.recommendedLogRetention
        ?.takeIf { it != state.settings.logRetention }
    val recommendedCategories = guide.parentalCategoriesFor(tier)
    val managedCategories = guide.managedParentalCategories()
    val missingParentalCategories = recommendedCategories.filter {
        state.parentalControl.categories[it] != true
    }
    val extraManagedParentalCategories = managedCategories.filter { id ->
        id !in recommendedCategories && state.parentalControl.categories[id] == true
    }

    val extraGuideNativeIds = if (guide.clearNativeTrackingWhenApplying) {
        state.privacy.activeNativeIds.sorted()
    } else {
        emptyList()
    }
    val extraGuideParentalServiceIds = if (guide.clearParentalServicesWhenApplying) {
        state.parentalControl.services.filterValues { it }.keys.sorted()
    } else {
        emptyList()
    }

    return GuideEvaluationSummary(
        evaluatedToggles = evaluated,
        blocklistPlan = blocklistPlan,
        missingBlocklists = missingBlocklists,
        extraManagedBlocklists = extraManagedBlocklists,
        targetLogLocation = targetLogLocation,
        targetLogRetention = targetLogRetention,
        missingParentalCategories = missingParentalCategories,
        extraManagedParentalCategories = extraManagedParentalCategories,
        extraGuideNativeIds = extraGuideNativeIds,
        extraGuideParentalServiceIds = extraGuideParentalServiceIds,
        toggleDiffCount = diffToggles,
        matchedToggleCount = matched,
        actionableToggleCount = actionable.size,
    )
}
