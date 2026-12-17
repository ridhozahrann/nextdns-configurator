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

internal enum class OverallProtectionStatus {
    PROTECTED,
    NEEDS_ATTENTION,
    NOT_ACTIVE_ON_DEVICE,
    CHECKING,
    UNVERIFIED,
}

internal val CRITICAL_HEALTH_ITEM_IDS = setOf(
    "sec_threat_feeds",
    "sec_csam",
    "bl_empty",
    "list_critical_blocked",
)

internal fun criticalHealthItems(report: ProfileHealthReport): List<HealthCheckItem> =
    report.items.filter { it.severity == HealthSeverity.WARNING && it.id in CRITICAL_HEALTH_ITEM_IDS }

internal fun resolveOverallProtectionStatus(
    device: DeviceDnsVerificationState,
    health: ProfileHealthReport,
): OverallProtectionStatus = when {
    device is DeviceDnsVerificationState.PrivateDnsOff ||
        device is DeviceDnsVerificationState.NotUsingNextDns ||
        device is DeviceDnsVerificationState.DifferentProfile ||
        device is DeviceDnsVerificationState.ReversedHostname -> OverallProtectionStatus.NOT_ACTIVE_ON_DEVICE

    criticalHealthItems(health).isNotEmpty() -> OverallProtectionStatus.NEEDS_ATTENTION

    device is DeviceDnsVerificationState.Checking -> OverallProtectionStatus.CHECKING

    device is DeviceDnsVerificationState.Unverified ||
        device is DeviceDnsVerificationState.CheckFailed -> OverallProtectionStatus.UNVERIFIED

    device is DeviceDnsVerificationState.VerifiedActiveProfile -> OverallProtectionStatus.PROTECTED

    else -> OverallProtectionStatus.UNVERIFIED
}
