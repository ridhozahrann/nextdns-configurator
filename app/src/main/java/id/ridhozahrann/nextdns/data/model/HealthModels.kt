package id.ridhozahrann.nextdns.data.model

import id.ridhozahrann.nextdns.core.util.AndroidPrivateDnsStatus
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull

/**
 * Result from NextDNS's official live diagnostic endpoint (`https://test.nextdns.io`).
 */
data class DnsConnectionTestResult(
    val status: String,
    val protocol: String? = null,
    val profileId: String? = null,
    val server: String? = null,
    val deviceName: String? = null,
    val clientName: String? = null,
    val anycast: Boolean? = null,
) {
    val isUsingNextDns: Boolean
        get() = status.equals("ok", ignoreCase = true)

    /**
     * `test.nextdns.io` returns an opaque profile fingerprint hash (typically `fp...` >= 10 chars)
     * rather than the human 6-character profile ID shown in URLs/setup pages.
     */
    val isFingerprintToken: Boolean
        get() = profileId?.let { it.startsWith("fp", ignoreCase = true) && it.length >= 10 } == true

    fun matchesProfile(
        expectedProfileId: String?,
        expectedFingerprint: String? = null,
    ): Boolean {
        if (!isUsingNextDns || profileId.isNullOrBlank()) return false
        if (!expectedFingerprint.isNullOrBlank() && profileId.equals(expectedFingerprint, ignoreCase = true)) {
            return true
        }
        return !expectedProfileId.isNullOrBlank() && profileId.equals(expectedProfileId, ignoreCase = true)
    }

    fun matchesProfile(profile: NextDnsProfile?): Boolean =
        matchesProfile(expectedProfileId = profile?.id, expectedFingerprint = profile?.fingerprint)

    companion object {
        fun fromJsonObject(obj: JsonObject): DnsConnectionTestResult {
            val status = (obj["status"] as? JsonPrimitive)?.content?.trim().orEmpty().ifEmpty { "unknown" }
            return DnsConnectionTestResult(
                status = status,
                protocol = (obj["protocol"] as? JsonPrimitive)?.content?.takeIf { it.isNotBlank() },
                profileId = (obj["profile"] as? JsonPrimitive)?.content?.takeIf { it.isNotBlank() },
                server = (obj["server"] as? JsonPrimitive)?.content?.takeIf { it.isNotBlank() },
                deviceName = (obj["deviceName"] as? JsonPrimitive)?.content?.takeIf { it.isNotBlank() },
                clientName = (obj["clientName"] as? JsonPrimitive)?.content?.takeIf { it.isNotBlank() },
                anycast = (obj["anycast"] as? JsonPrimitive)?.booleanOrNull,
            )
        }
    }
}

enum class HealthSeverity {
    GOOD,
    INFO,
    WARNING,
}

sealed interface HealthFixAction {
    data class EnableToggle(val section: String, val key: String, val displayTitle: String) : HealthFixAction
    data class DisableToggle(val section: String, val key: String, val displayTitle: String) : HealthFixAction
    data object ApplySafeBlocklists : HealthFixAction
    data object AllowNextDnsDomain : HealthFixAction
    data class RemoveFromDenylist(val domains: List<String>) : HealthFixAction
    data class PauseInAllowlist(val domains: List<String>) : HealthFixAction
}

data class HealthCheckItem(
    val id: String,
    val severity: HealthSeverity,
    val titleId: String,
    val titleEn: String,
    val messageId: String,
    val messageEn: String,
    val fixLabelId: String? = null,
    val fixLabelEn: String? = null,
    val fixAction: HealthFixAction? = null,
    val scoreDelta: Int = 0,
) {
    fun localizedTitle(isEnglish: Boolean): String = if (isEnglish) titleEn else titleId
    fun localizedMessage(isEnglish: Boolean): String = if (isEnglish) messageEn else messageId
    fun localizedFixLabel(isEnglish: Boolean): String? = if (isEnglish) fixLabelEn else fixLabelId
}

data class ProfileHealthReport(
    val score: Int,
    val items: List<HealthCheckItem>,
) {
    val warningCount: Int get() = items.count { it.severity == HealthSeverity.WARNING }
    val infoCount: Int get() = items.count { it.severity == HealthSeverity.INFO }
    val isHealthy: Boolean get() = warningCount == 0 && score >= 80
}

enum class DomainSafetyLevel {
    INFO,
    WARNING,
    CRITICAL,
    HARD_BLOCK,
}

data class DomainSafetyHint(
    val level: DomainSafetyLevel = DomainSafetyLevel.WARNING,
    val messageId: String,
    val messageEn: String,
    val matchedRoot: String? = null,
) {
    val isWarning: Boolean
        get() = level == DomainSafetyLevel.WARNING ||
            level == DomainSafetyLevel.CRITICAL ||
            level == DomainSafetyLevel.HARD_BLOCK

    fun localizedMessage(isEnglish: Boolean): String = if (isEnglish) messageEn else messageId
}

sealed interface DeviceDnsVerificationState {
    data object Checking : DeviceDnsVerificationState
    data object VerifiedActiveProfile : DeviceDnsVerificationState
    data object ReversedHostname : DeviceDnsVerificationState
    data class DifferentProfile(val detectedProfileLabel: String? = null) : DeviceDnsVerificationState
    data object PrivateDnsOff : DeviceDnsVerificationState
    data object NotUsingNextDns : DeviceDnsVerificationState
    data object CheckFailed : DeviceDnsVerificationState
    data object Unverified : DeviceDnsVerificationState
}

fun resolveDeviceDnsVerificationState(
    activeProfile: NextDnsProfile?,
    dnsTest: DnsConnectionTestResult?,
    androidDns: AndroidPrivateDnsStatus?,
    isTesting: Boolean,
    error: String?,
    allProfiles: List<NextDnsProfile> = emptyList(),
): DeviceDnsVerificationState {
    val activeProfileId = activeProfile?.id
    val androidMismatch = androidDns != null &&
        !activeProfileId.isNullOrBlank() &&
        androidDns.isDifferentNextDnsProfile(activeProfileId)
    val androidReversed = androidDns != null &&
        androidDns.isLikelyReversedFormat(activeProfileId)
    val connMatchesActive = dnsTest != null && (
        dnsTest.matchesProfile(activeProfile?.id, activeProfile?.fingerprint) ||
            (dnsTest.isUsingNextDns && activeProfile?.fingerprint.isNullOrBlank() && androidDns?.matchesProfile(activeProfile?.id) == true)
        )

    return when {
        isTesting && dnsTest == null -> DeviceDnsVerificationState.Checking
        androidReversed -> DeviceDnsVerificationState.ReversedHostname
        androidMismatch -> DeviceDnsVerificationState.DifferentProfile(
            detectedProfileLabel = androidDns?.extractedProfileId,
        )
        dnsTest != null && connMatchesActive -> DeviceDnsVerificationState.VerifiedActiveProfile
        dnsTest != null && dnsTest.isUsingNextDns -> {
            val otherMatched = allProfiles.firstOrNull {
                it.id != activeProfileId && dnsTest.matchesProfile(it)
            }
            val label = when {
                otherMatched != null -> "${otherMatched.name} (${otherMatched.id})"
                else -> dnsTest.profileId?.takeUnless { dnsTest.isFingerprintToken }
            }
            DeviceDnsVerificationState.DifferentProfile(detectedProfileLabel = label)
        }
        androidDns?.isOff == true -> DeviceDnsVerificationState.PrivateDnsOff
        dnsTest != null && !dnsTest.isUsingNextDns -> DeviceDnsVerificationState.NotUsingNextDns
        !error.isNullOrBlank() && dnsTest == null -> DeviceDnsVerificationState.CheckFailed
        else -> DeviceDnsVerificationState.Unverified
    }
}
