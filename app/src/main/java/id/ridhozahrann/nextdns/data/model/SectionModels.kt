package id.ridhozahrann.nextdns.data.model

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.intOrNull
import java.time.ZoneId
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Extracts genuine JSON booleans defensively without crashing if a Beta or new field
 * changes type from boolean to object, array, string, or null.
 */
internal fun extractBooleanMap(
    obj: JsonObject,
    flattenNestedKeys: Set<String> = emptySet(),
): Map<String, Boolean> {
    val result = linkedMapOf<String, Boolean>()
    for ((key, value) in obj) {
        if (value is JsonPrimitive && !value.isString) {
            value.booleanOrNull?.let { result[key] = it }
        } else if (value is JsonObject && key in flattenNestedKeys) {
            flattenNestedBooleans(prefix = key, obj = value, out = result)
        }
    }
    return result
}

private fun flattenNestedBooleans(
    prefix: String,
    obj: JsonObject,
    out: MutableMap<String, Boolean>,
) {
    for ((key, value) in obj) {
        val compound = "$prefix.$key"
        if (value is JsonPrimitive && !value.isString) {
            value.booleanOrNull?.let { out[compound] = it }
        } else if (value is JsonObject) {
            flattenNestedBooleans(prefix = compound, obj = value, out = out)
        }
    }
}

data class SecurityConfig(
    val boolToggles: Map<String, Boolean> = emptyMap(),
    val tlds: List<String> = emptyList(),
) {
    fun valueFor(key: String, fallback: Boolean = false): Boolean =
        boolToggles[key] ?: fallback

    fun unknownBooleanKeys(knownKeys: Set<String>): List<String> =
        boolToggles.keys
            .filterNot { it in knownKeys || it in DEPRECATED_NOOP_KEYS }
            .sorted()

    fun copyWithToggle(key: String, value: Boolean): SecurityConfig =
        copy(boolToggles = boolToggles + (key to value))

    fun normalizedTldSet(): Set<String> =
        tlds.mapNotNull { it.trim().lowercase(Locale.ROOT).removePrefix(".").takeIf(String::isNotBlank) }.toSet()

    fun copyWithTld(tld: String, blocked: Boolean): SecurityConfig {
        val normalized = tld.trim().lowercase(Locale.ROOT).removePrefix(".")
        if (normalized.isEmpty()) return this
        val current = normalizedTldSet()
        val next = if (blocked) current + normalized else current - normalized
        return copy(tlds = next.sorted())
    }

    companion object {
        val EMPTY = SecurityConfig()
        val RETIRED_TOGGLE_KEYS = setOf("googleSafeBrowsing", "idnHomographs", "typosquatting", "dga")
        val DEPRECATED_NOOP_KEYS = RETIRED_TOGGLE_KEYS + "csam"

        fun fromJsonObject(obj: JsonObject): SecurityConfig {
            val tlds = linkedSetOf<String>()
            val rawTlds = obj["tlds"] as? JsonArray
            rawTlds?.forEach { item ->
                val raw = when (item) {
                    is JsonPrimitive -> item.takeIf { it.isString }?.content
                    is JsonObject -> (item["id"] as? JsonPrimitive)?.takeIf { it.isString }?.content
                    else -> null
                }
                raw?.trim()?.lowercase(Locale.ROOT)?.removePrefix(".")
                    ?.takeIf { it.isNotBlank() }
                    ?.let { tlds.add(it) }
            }
            return SecurityConfig(
                boolToggles = extractBooleanMap(obj),
                tlds = tlds.toList(),
            )
        }
    }
}

data class PrivacyConfig(
    val boolToggles: Map<String, Boolean> = emptyMap(),
    val activeBlocklistIds: Set<String> = emptySet(),
    val activeNativeIds: Set<String> = emptySet(),
) {
    fun valueFor(key: String, fallback: Boolean = false): Boolean =
        boolToggles[key] ?: fallback

    fun unknownBooleanKeys(knownKeys: Set<String>): List<String> =
        boolToggles.keys.filterNot { it in knownKeys }.sorted()

    fun copyWithToggle(key: String, value: Boolean): PrivacyConfig =
        copy(boolToggles = boolToggles + (key to value))

    companion object {
        val EMPTY = PrivacyConfig()

        fun fromJsonObject(obj: JsonObject): PrivacyConfig {
            fun parseIdSet(raw: Any?): Set<String> {
                val arr = raw as? JsonArray ?: return emptySet()
                val ids = linkedSetOf<String>()
                for (item in arr) {
                    when (item) {
                        is JsonPrimitive -> if (item.isString && item.content.isNotBlank()) ids.add(item.content)
                        is JsonObject -> {
                            val id = (item["id"] as? JsonPrimitive)?.takeIf { it.isString }?.content
                            val active = (item["active"] as? JsonPrimitive)
                                ?.takeIf { !it.isString }
                                ?.booleanOrNull
                            if (!id.isNullOrBlank() && (active == null || active)) {
                                ids.add(id)
                            }
                        }
                        else -> Unit
                    }
                }
                return ids
            }

            return PrivacyConfig(
                boolToggles = extractBooleanMap(obj),
                activeBlocklistIds = parseIdSet(obj["blocklists"]),
                activeNativeIds = parseIdSet(obj["natives"]),
            )
        }
    }
}

data class RecreationWindow(
    val start: String,
    val end: String,
) {
    fun normalizedForApi(): RecreationWindow = RecreationWindow(
        start = normalizeRecreationTime(start),
        end = normalizeRecreationTime(end),
    )

    fun displayShort(): String {
        val s = start.take(5)
        val e = end.take(5)
        val displayEnd = if (e == "00:00" && s != "00:00") "24:00" else e
        val suffix = if (e != "00:00" && s > e) " (+1)" else ""
        return "$s – $displayEnd$suffix"
    }

    companion object {
        fun normalizeRecreationTime(raw: String): String {
            val parts = raw.trim().split(':')
            val h = parts.getOrNull(0)?.toIntOrNull()?.coerceIn(0, 24) ?: 0
            val m = parts.getOrNull(1)?.toIntOrNull()?.coerceIn(0, 59) ?: 0
            if (h == 24) return "00:00:00"
            val totalSlots = ((h * 60 + m) / 30.0).roundToInt().coerceIn(0, 48)
            if (totalSlots == 48) return "00:00:00"
            val nh = totalSlots / 2
            val nm = if (totalSlots % 2 == 0) 0 else 30
            return String.format(java.util.Locale.ROOT, "%02d:%02d:00", nh, nm)
        }

        fun fromJsonObject(obj: JsonObject): RecreationWindow? {
            val start = (obj["start"] as? JsonPrimitive)?.takeIf { it.isString }?.content
            val end = (obj["end"] as? JsonPrimitive)?.takeIf { it.isString }?.content
            if (start.isNullOrBlank() || end.isNullOrBlank()) return null
            return RecreationWindow(start = start, end = end)
        }
    }
}

data class RecreationConfig(
    val timezone: String = defaultTimezoneId(),
    val times: Map<String, RecreationWindow> = emptyMap(),
) {
    companion object {
        fun defaultTimezoneId(): String =
            runCatching { ZoneId.systemDefault().id }.getOrDefault("UTC")

        val EMPTY = RecreationConfig()

        fun fromJsonObject(obj: JsonObject?): RecreationConfig {
            if (obj == null) return EMPTY
            val tz = (obj["timezone"] as? JsonPrimitive)?.takeIf { it.isString }?.content
                ?.takeIf { it.isNotBlank() } ?: defaultTimezoneId()
            val parsedTimes = linkedMapOf<String, RecreationWindow>()
            val rawTimes = obj["times"] as? JsonObject
            rawTimes?.forEach { (day, value) ->
                if (value is JsonObject) {
                    RecreationWindow.fromJsonObject(value)?.let { parsedTimes[day] = it }
                }
            }
            return RecreationConfig(timezone = tz, times = parsedTimes)
        }
    }
}

data class ParentalControlConfig(
    val boolToggles: Map<String, Boolean> = emptyMap(),
    val services: Map<String, Boolean> = emptyMap(),
    val categories: Map<String, Boolean> = emptyMap(),
    val serviceRecreation: Map<String, Boolean> = emptyMap(),
    val categoryRecreation: Map<String, Boolean> = emptyMap(),
    val recreation: RecreationConfig = RecreationConfig.EMPTY,
) {
    fun valueFor(key: String, fallback: Boolean = false): Boolean =
        boolToggles[key] ?: fallback

    fun unknownBooleanKeys(knownKeys: Set<String>): List<String> =
        boolToggles.keys.filterNot { it in knownKeys }.sorted()

    fun copyWithToggle(key: String, value: Boolean): ParentalControlConfig =
        copy(boolToggles = boolToggles + (key to value))

    companion object {
        val EMPTY = ParentalControlConfig()

        fun fromJsonObject(obj: JsonObject): ParentalControlConfig {
            fun parseItemMaps(raw: Any?): Pair<Map<String, Boolean>, Map<String, Boolean>> {
                val arr = raw as? JsonArray ?: return emptyMap<String, Boolean>() to emptyMap()
                val activeMap = linkedMapOf<String, Boolean>()
                val recreationMap = linkedMapOf<String, Boolean>()
                for (item in arr) {
                    if (item is JsonObject) {
                        val id = (item["id"] as? JsonPrimitive)?.takeIf { it.isString }?.content ?: continue
                        val active = (item["active"] as? JsonPrimitive)
                            ?.takeIf { !it.isString }
                            ?.booleanOrNull ?: true
                        val rec = (item["recreation"] as? JsonPrimitive)
                            ?.takeIf { !it.isString }
                            ?.booleanOrNull ?: false
                        activeMap[id] = active
                        recreationMap[id] = rec
                    }
                }
                return activeMap to recreationMap
            }

            val (svcActive, svcRec) = parseItemMaps(obj["services"])
            val (catActive, catRec) = parseItemMaps(obj["categories"])

            return ParentalControlConfig(
                boolToggles = extractBooleanMap(obj),
                services = svcActive,
                categories = catActive,
                serviceRecreation = svcRec,
                categoryRecreation = catRec,
                recreation = RecreationConfig.fromJsonObject(obj["recreation"] as? JsonObject),
            )
        }
    }
}

data class SettingsConfig(
    val boolToggles: Map<String, Boolean> = emptyMap(),
    val logRetention: Int? = null,
    val logLocation: String? = null,
) {
    fun valueFor(key: String, fallback: Boolean = false): Boolean =
        boolToggles[key] ?: fallback

    fun unknownBooleanKeys(knownKeys: Set<String>): List<String> =
        boolToggles.keys.filterNot { it in knownKeys }.sorted()

    fun copyWithToggle(key: String, value: Boolean): SettingsConfig =
        copy(boolToggles = boolToggles + (key to value))

    companion object {
        val EMPTY = SettingsConfig()

        fun fromJsonObject(obj: JsonObject): SettingsConfig {
            val bools = extractBooleanMap(
                obj = obj,
                flattenNestedKeys = setOf("logs", "blockPage", "performance"),
            )
            val logsObj = obj["logs"] as? JsonObject
            val retention = (logsObj?.get("retention") as? JsonPrimitive)?.intOrNull
            val location = (logsObj?.get("location") as? JsonPrimitive)
                ?.takeIf { it.isString }
                ?.content
                ?.takeIf { it.isNotBlank() }

            return SettingsConfig(
                boolToggles = bools,
                logRetention = retention,
                logLocation = location,
            )
        }
    }
}

data class DnsRewrite(
    val id: String,
    val name: String,
    val content: String,
) {
    companion object {
        fun fromJsonObject(obj: JsonObject): DnsRewrite? {
            val name = (obj["name"] as? JsonPrimitive)?.takeIf { it.isString }?.content?.trim()
                ?.takeIf { it.isNotEmpty() } ?: return null
            val content = (obj["content"] as? JsonPrimitive)?.takeIf { it.isString }?.content?.trim()
                ?.takeIf { it.isNotEmpty() } ?: return null
            val id = (obj["id"] as? JsonPrimitive)?.takeIf { it.isString }?.content?.trim().orEmpty()
            return DnsRewrite(id = id, name = name, content = content)
        }
    }
}

data class ProfileFullConfig(
    val security: SecurityConfig,
    val privacy: PrivacyConfig,
    val parentalControl: ParentalControlConfig,
    val settings: SettingsConfig,
    val denylist: List<DomainRule>,
    val allowlist: List<DomainRule>,
    val rewrites: List<DnsRewrite> = emptyList(),
) {
    companion object {
        fun fromJsonObject(obj: JsonObject): ProfileFullConfig {
            val secObj = obj["security"] as? JsonObject ?: JsonObject(emptyMap())
            val privObj = obj["privacy"] as? JsonObject ?: JsonObject(emptyMap())
            val parObj = obj["parentalControl"] as? JsonObject ?: JsonObject(emptyMap())
            val setObj = obj["settings"] as? JsonObject ?: JsonObject(emptyMap())
            val denyArr = obj["denylist"] as? JsonArray ?: JsonArray(emptyList())
            val allowArr = obj["allowlist"] as? JsonArray ?: JsonArray(emptyList())
            val rewritesArr = obj["rewrites"] as? JsonArray ?: JsonArray(emptyList())

            return ProfileFullConfig(
                security = SecurityConfig.fromJsonObject(secObj),
                privacy = PrivacyConfig.fromJsonObject(privObj),
                parentalControl = ParentalControlConfig.fromJsonObject(parObj),
                settings = SettingsConfig.fromJsonObject(setObj),
                denylist = denyArr.mapNotNull { (it as? JsonObject)?.let(DomainRule::fromJsonObject) }
                    .distinctBy { it.id.lowercase(Locale.ROOT) },
                allowlist = allowArr.mapNotNull { (it as? JsonObject)?.let(DomainRule::fromJsonObject) }
                    .distinctBy { it.id.lowercase(Locale.ROOT) },
                rewrites = rewritesArr.mapNotNull { (it as? JsonObject)?.let(DnsRewrite::fromJsonObject) },
            )
        }
    }
}
