package id.ridhozahrann.nextdns.data.model

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

enum class ProfileRole(val apiValue: String) {
    OWNER("owner"),
    EDITOR("editor"),
    VIEWER("viewer");

    companion object {
        fun fromApiValue(raw: String?): ProfileRole =
            entries.firstOrNull { it.apiValue.equals(raw?.trim(), ignoreCase = true) } ?: OWNER
    }
}

data class NextDnsProfile(
    val id: String,
    val name: String,
    val fingerprint: String? = null,
    val role: ProfileRole = ProfileRole.OWNER,
) {
    val privateDnsHostname: String
        get() = "$id.dns.nextdns.io"

    val isOwner: Boolean
        get() = role == ProfileRole.OWNER

    val canEditSettings: Boolean
        get() = role != ProfileRole.VIEWER

    companion object {
        fun fromJsonObject(obj: JsonObject): NextDnsProfile {
            val rawId = (obj["id"] as? JsonPrimitive)?.takeIf { it.isString }?.content ?: ""
            val rawName = (obj["name"] as? JsonPrimitive)?.takeIf { it.isString }?.content
            val rawFingerprint = (obj["fingerprint"] as? JsonPrimitive)?.takeIf { it.isString }?.content
            val rawRole = (obj["role"] as? JsonPrimitive)?.takeIf { it.isString }?.content
            return NextDnsProfile(
                id = rawId,
                name = if (rawName.isNullOrBlank()) rawId else rawName,
                fingerprint = rawFingerprint,
                role = ProfileRole.fromApiValue(rawRole),
            )
        }
    }
}
