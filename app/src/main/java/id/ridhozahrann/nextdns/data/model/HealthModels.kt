package id.ridhozahrann.nextdns.data.model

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

data class DomainSafetyHint(
    val isWarning: Boolean,
    val messageId: String,
    val messageEn: String,
) {
    fun localizedMessage(isEnglish: Boolean): String = if (isEnglish) messageEn else messageId
}
