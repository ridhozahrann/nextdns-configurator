package id.ridhozahrann.nextdns.data.model

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull

enum class DomainListType(val endpointSegment: String, val label: String, val labelEn: String) {
    DENYLIST("denylist", "Denylist (Blokir)", "Denylist (Block)"),
    ALLOWLIST("allowlist", "Allowlist (Izinkan)", "Allowlist (Allow)");

    fun localizedLabel(isEnglish: Boolean): String = if (isEnglish) labelEn else label

    fun shortLabel(@Suppress("UNUSED_PARAMETER") isEnglish: Boolean = false): String =
        if (this == DENYLIST) "Denylist" else "Allowlist"
}

data class DomainRule(
    val id: String,
    val active: Boolean,
) {
    companion object {
        fun fromJsonObject(obj: JsonObject): DomainRule? {
            val id = (obj["id"] as? JsonPrimitive)?.content?.takeIf { it.isNotBlank() }
                ?: return null
            val active = (obj["active"] as? JsonPrimitive)
                ?.takeIf { !it.isString }
                ?.booleanOrNull ?: true
            return DomainRule(id = id, active = active)
        }
    }
}
