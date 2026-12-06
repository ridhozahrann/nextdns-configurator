package id.ridhozahrann.nextdns.core.util

import android.content.Context
import android.net.ConnectivityManager
import android.os.Build
import java.util.Locale

private const val NEXTDNS_DOT_SUFFIX = ".dns.nextdns.io"

/**
 * Snapshot of Android's system-level Private DNS (DNS-over-TLS) configuration
 * reported by [android.net.LinkProperties] on Android 9+ (API 28+).
 */
data class AndroidPrivateDnsStatus(
    val isSupported: Boolean = true,
    val isPrivateDnsActive: Boolean = false,
    val serverHostname: String? = null,
) {
    val normalizedHostname: String?
        get() = serverHostname?.trim()?.trimEnd('.')?.takeIf { it.isNotEmpty() }

    val isOpportunisticMode: Boolean
        get() = isSupported && isPrivateDnsActive && normalizedHostname == null

    val isOff: Boolean
        get() = isSupported && !isPrivateDnsActive && normalizedHostname == null

    val isNextDnsHostname: Boolean
        get() {
            val host = normalizedHostname?.lowercase(Locale.ROOT) ?: return false
            return host.endsWith(NEXTDNS_DOT_SUFFIX) && host.length > NEXTDNS_DOT_SUFFIX.length
        }

    /**
     * Extracts the NextDNS profile ID from a NextDNS Private DNS hostname.
     * Supports both `<profileId>.dns.nextdns.io` and `<deviceLabel>-<profileId>.dns.nextdns.io`.
     */
    val extractedProfileId: String?
        get() {
            if (!isNextDnsHostname) return null
            val host = normalizedHostname ?: return null
            val prefix = host.dropLast(NEXTDNS_DOT_SUFFIX.length)
            if (prefix.isBlank() || prefix.contains('.')) return null
            val candidate = if ('-' in prefix) {
                prefix.substringAfterLast('-')
            } else {
                prefix
            }
            if (STANDARD_PROFILE_ID_REGEX.matches(candidate)) return candidate
            return candidate.takeIf { it.length in 4..16 && it.all { ch -> ch.isLetterOrDigit() } }
        }

    /**
     * Detects when a user entered `<profileId>-<deviceName>.dns.nextdns.io` instead of
     * `<deviceName>-<profileId>.dns.nextdns.io`.
     */
    fun isLikelyReversedFormat(expectedProfileId: String?): Boolean {
        if (!isNextDnsHostname || matchesProfile(expectedProfileId)) return false
        val expected = expectedProfileId?.trim()?.takeIf { it.isNotEmpty() } ?: return false
        val host = normalizedHostname ?: return false
        val prefix = host.dropLast(NEXTDNS_DOT_SUFFIX.length)
        if ('-' !in prefix || prefix.contains('.')) return false
        return prefix.substringBefore('-').equals(expected, ignoreCase = true)
    }

    /**
     * Extracts the optional human-readable device label from `<deviceLabel>-<profileId>.dns.nextdns.io`,
     * reversing NextDNS's `--` space encoding.
     */
    val extractedDeviceLabel: String?
        get() {
            if (!isNextDnsHostname) return null
            val host = normalizedHostname ?: return null
            val prefix = host.dropLast(NEXTDNS_DOT_SUFFIX.length)
            val dashIdx = prefix.lastIndexOf('-')
            if (dashIdx <= 0) return null
            val rawLabel = prefix.substring(0, dashIdx).trim('-')
            if (rawLabel.isEmpty()) return null
            return rawLabel.replace("--", " ").trim().takeIf { it.isNotEmpty() }
        }

    fun matchesProfile(expectedProfileId: String?): Boolean {
        val actual = extractedProfileId ?: return false
        val expected = expectedProfileId?.trim()?.takeIf { it.isNotEmpty() } ?: return false
        return actual.equals(expected, ignoreCase = true)
    }

    fun isDifferentNextDnsProfile(expectedProfileId: String?): Boolean {
        val actual = extractedProfileId ?: return false
        val expected = expectedProfileId?.trim()?.takeIf { it.isNotEmpty() } ?: return false
        return !actual.equals(expected, ignoreCase = true)
    }

    private companion object {
        val STANDARD_PROFILE_ID_REGEX = Regex("^[a-fA-F0-9]{6}$")
    }
}

interface PrivateDnsInspector {
    fun inspect(): AndroidPrivateDnsStatus?
}

object NoopPrivateDnsInspector : PrivateDnsInspector {
    override fun inspect(): AndroidPrivateDnsStatus? = null
}

class AndroidConnectivityPrivateDnsInspector(
    context: Context,
) : PrivateDnsInspector {
    private val appContext = context.applicationContext

    override fun inspect(): AndroidPrivateDnsStatus {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) {
            return AndroidPrivateDnsStatus(isSupported = false)
        }
        return runCatching {
            val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return AndroidPrivateDnsStatus(isSupported = true)
            val network = cm.activeNetwork
                ?: return AndroidPrivateDnsStatus(isSupported = true)
            val props = cm.getLinkProperties(network)
                ?: return AndroidPrivateDnsStatus(isSupported = true)
            AndroidPrivateDnsStatus(
                isSupported = true,
                isPrivateDnsActive = props.isPrivateDnsActive,
                serverHostname = props.privateDnsServerName?.takeIf { it.isNotBlank() },
            )
        }.getOrElse {
            AndroidPrivateDnsStatus(isSupported = true)
        }
    }
}
