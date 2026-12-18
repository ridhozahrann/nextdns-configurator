package id.ridhozahrann.nextdns.ui.screens

import id.ridhozahrann.nextdns.data.guide.YokoffingTier
import id.ridhozahrann.nextdns.data.model.DeviceDnsVerificationState
import id.ridhozahrann.nextdns.data.model.HealthCheckItem
import id.ridhozahrann.nextdns.data.model.HealthSeverity
import id.ridhozahrann.nextdns.data.model.ProfileHealthReport
import id.ridhozahrann.nextdns.ui.state.AppUiState

internal data class DetectedProfileTier(
    val tier: YokoffingTier,
    val isCustom: Boolean,
    val evaluation: GuideEvaluationSummary,
)

private val TIER_PREFERENCE = listOf(
    YokoffingTier.SET_AND_FORGET,
    YokoffingTier.RECOMMENDED,
    YokoffingTier.STRICT,
)

internal fun detectProfileTier(state: AppUiState): DetectedProfileTier {
    val evaluations = TIER_PREFERENCE.map { tier ->
        tier to evaluateGuideProfile(state, tier)
    }
    val exactMatch = evaluations.firstOrNull { (_, summary) -> summary.coreDiffCount == 0 }
    if (exactMatch != null) {
        return DetectedProfileTier(
            tier = exactMatch.first,
            isCustom = false,
            evaluation = exactMatch.second,
        )
    }
    val closest = evaluations.minBy { (_, summary) -> summary.coreDiffCount }
    return DetectedProfileTier(
        tier = closest.first,
        isCustom = true,
        evaluation = closest.second,
    )
}

internal enum class ProfileHealthStatus {
    LOADING,
    UNAVAILABLE,
    NEEDS_ATTENTION,
    NO_CRITICAL_ISSUES,
}

internal enum class HomePrimaryAction {
    SET_UP_PRIVATE_DNS,
    CHECK_CONNECTION,
    RETRY_PROFILE,
    REVIEW_PROFILE,
}

internal val CRITICAL_HEALTH_ITEM_IDS = setOf(
    "sec_threat_feeds",
    "sec_csam",
    "bl_empty",
    "list_critical_blocked",
)

internal fun criticalHealthItems(report: ProfileHealthReport): List<HealthCheckItem> =
    report.items.filter { it.severity == HealthSeverity.WARNING && it.id in CRITICAL_HEALTH_ITEM_IDS }

internal fun resolveProfileHealthStatus(
    hasLoaded: Boolean,
    hasError: Boolean,
    report: ProfileHealthReport,
): ProfileHealthStatus = when {
    hasError -> ProfileHealthStatus.UNAVAILABLE
    !hasLoaded -> ProfileHealthStatus.LOADING
    criticalHealthItems(report).isNotEmpty() -> ProfileHealthStatus.NEEDS_ATTENTION
    else -> ProfileHealthStatus.NO_CRITICAL_ISSUES
}

internal fun DeviceDnsVerificationState.requiresSetup(): Boolean = when (this) {
    DeviceDnsVerificationState.PrivateDnsOff,
    DeviceDnsVerificationState.NotUsingNextDns,
    DeviceDnsVerificationState.ReversedHostname,
    is DeviceDnsVerificationState.DifferentProfile -> true
    else -> false
}

internal fun resolveHomePrimaryAction(
    device: DeviceDnsVerificationState,
    profile: ProfileHealthStatus,
): HomePrimaryAction? = when {
    device.requiresSetup() -> HomePrimaryAction.SET_UP_PRIVATE_DNS
    profile == ProfileHealthStatus.UNAVAILABLE -> HomePrimaryAction.RETRY_PROFILE
    profile == ProfileHealthStatus.NEEDS_ATTENTION -> HomePrimaryAction.REVIEW_PROFILE
    device == DeviceDnsVerificationState.Unverified ||
        device == DeviceDnsVerificationState.CheckFailed -> HomePrimaryAction.CHECK_CONNECTION
    else -> null
}
