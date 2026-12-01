package id.ridhozahrann.nextdns.data.model

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.intOrNull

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
        boolToggles.keys.filterNot { it in knownKeys }.sorted()

    fun copyWithToggle(key: String, value: Boolean): SecurityConfig =
        copy(boolToggles = boolToggles + (key to value))

    fun normalizedTldSet(): Set<String> =
        tlds.mapNotNull { it.trim().lowercase().removePrefix(".").takeIf(String::isNotBlank) }.toSet()

    fun copyWithTld(tld: String, blocked: Boolean): SecurityConfig {
        val normalized = tld.trim().lowercase().removePrefix(".")
        if (normalized.isEmpty()) return this
        val current = normalizedTldSet()
        val next = if (blocked) current + normalized else current - normalized
        return copy(tlds = next.sorted())
    }

    companion object {
        val EMPTY = SecurityConfig()

        fun fromJsonObject(obj: JsonObject): SecurityConfig {
            val tlds = linkedSetOf<String>()
            val rawTlds = obj["tlds"] as? JsonArray
            rawTlds?.forEach { item ->
                val raw = when (item) {
                    is JsonPrimitive -> item.content
                    is JsonObject -> (item["id"] as? JsonPrimitive)?.content
                    else -> null
                }
                raw?.trim()?.lowercase()?.removePrefix(".")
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
                        is JsonPrimitive -> if (item.content.isNotBlank()) ids.add(item.content)
                        is JsonObject -> {
                            val id = (item["id"] as? JsonPrimitive)?.content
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
    companion object {
        fun fromJsonObject(obj: JsonObject): RecreationWindow? {
            val start = (obj["start"] as? JsonPrimitive)?.content
            val end = (obj["end"] as? JsonPrimitive)?.content
            if (start.isNullOrBlank() || end.isNullOrBlank()) return null
            return RecreationWindow(start = start, end = end)
        }
    }
}

data class RecreationConfig(
    val timezone: String = "Asia/Jakarta",
    val times: Map<String, RecreationWindow> = emptyMap(),
) {
    companion object {
        val EMPTY = RecreationConfig()

        fun fromJsonObject(obj: JsonObject?): RecreationConfig {
            if (obj == null) return EMPTY
            val tz = (obj["timezone"] as? JsonPrimitive)?.content
                ?.takeIf { it.isNotBlank() } ?: "Asia/Jakarta"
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
            fun parseActiveMap(raw: Any?): Map<String, Boolean> {
                val arr = raw as? JsonArray ?: return emptyMap()
                val map = linkedMapOf<String, Boolean>()
                for (item in arr) {
                    if (item is JsonObject) {
                        val id = (item["id"] as? JsonPrimitive)?.content ?: continue
                        val active = (item["active"] as? JsonPrimitive)
                            ?.takeIf { !it.isString }
                            ?.booleanOrNull ?: true
                        map[id] = active
                    }
                }
                return map
            }

            return ParentalControlConfig(
                boolToggles = extractBooleanMap(obj),
                services = parseActiveMap(obj["services"]),
                categories = parseActiveMap(obj["categories"]),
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
