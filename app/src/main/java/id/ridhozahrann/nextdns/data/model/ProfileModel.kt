package id.ridhozahrann.nextdns.data.model

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

data class NextDnsProfile(
    val id: String,
    val name: String,
    val fingerprint: String? = null,
) {
    val privateDnsHostname: String
        get() = "$id.dns.nextdns.io"

    companion object {
        fun fromJsonObject(obj: JsonObject): NextDnsProfile {
            val rawId = (obj["id"] as? JsonPrimitive)?.content ?: ""
            val rawName = (obj["name"] as? JsonPrimitive)?.content
            val rawFingerprint = (obj["fingerprint"] as? JsonPrimitive)?.content
            return NextDnsProfile(
                id = rawId,
                name = if (rawName.isNullOrBlank()) rawId else rawName,
                fingerprint = rawFingerprint,
            )
        }
    }
}
