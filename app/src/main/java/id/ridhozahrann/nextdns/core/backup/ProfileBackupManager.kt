package id.ridhozahrann.nextdns.core.backup

import id.ridhozahrann.nextdns.data.model.DomainRule
import id.ridhozahrann.nextdns.data.model.ParentalControlConfig
import id.ridhozahrann.nextdns.data.model.PrivacyConfig
import id.ridhozahrann.nextdns.data.model.ProfileFullConfig
import id.ridhozahrann.nextdns.data.model.SecurityConfig
import id.ridhozahrann.nextdns.data.model.SettingsConfig
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonObjectBuilder
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.put
import java.time.Instant

data class ParsedProfileBackup(
    val sourceProfileName: String?,
    val sourceProfileId: String?,
    val exportedAt: String?,
    val config: ProfileFullConfig,
    val includedSections: Set<String>,
)

@Serializable
data class ProfileSnapshotRecord(
    val id: String,
    val timestampMillis: Long,
    val labelId: String,
    val labelEn: String,
    val backupJson: String,
) {
    fun toSummary(): ProfileSnapshotSummary = ProfileSnapshotSummary(
        id = id,
        timestampMillis = timestampMillis,
        labelId = labelId,
        labelEn = labelEn,
    )
}

data class ProfileSnapshotSummary(
    val id: String,
    val timestampMillis: Long,
    val labelId: String,
    val labelEn: String,
) {
    fun localizedLabel(isEnglish: Boolean): String = if (isEnglish) labelEn else labelId
}

/**
 * Pure-Kotlin JSON backup serializer and local snapshot history store for NextDNS profiles.
 * Reuses the exact NextDNS JSON schema so exported files are both human-inspectable and
 * losslessly restorable onto any editable profile.
 */
object ProfileBackupManager {
    const val FORMAT_ID = "nextdns-configurator-backup"
    const val FORMAT_VERSION = 1
    const val MAX_SNAPSHOTS_PER_PROFILE = 5

    private val prettyJson = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
    }

    private val compactJson = Json {
        ignoreUnknownKeys = true
    }

    fun exportToJson(
        profileName: String?,
        profileId: String?,
        config: ProfileFullConfig,
        exportedAtIso: String = Instant.now().toString(),
    ): String {
        val root = buildJsonObject {
            put("format", FORMAT_ID)
            put("version", FORMAT_VERSION)
            put("exportedAt", exportedAtIso)
            if (!profileId.isNullOrBlank()) put("sourceProfileId", profileId)
            if (!profileName.isNullOrBlank()) put("sourceProfileName", profileName)

            put("security", buildSecurityJson(config.security))
            put("privacy", buildPrivacyJson(config.privacy))
            put("parentalControl", buildParentalJson(config.parentalControl))
            put("settings", buildSettingsJson(config.settings))
            put("denylist", buildDomainArray(config.denylist))
            put("allowlist", buildDomainArray(config.allowlist))
        }
        return prettyJson.encodeToString(JsonObject.serializer(), root)
    }

    fun parseBackupJson(rawJson: String): Result<ParsedProfileBackup> = runCatching {
        val trimmed = rawJson.trim()
        require(trimmed.isNotEmpty()) { "Backup JSON is empty." }
        val element = compactJson.parseToJsonElement(trimmed)
        val obj = element as? JsonObject ?: error("Backup root must be a JSON object.")

        val version = (obj["version"] as? JsonPrimitive)?.intOrNull
        if (version != null && version > FORMAT_VERSION) {
            error("Unsupported backup version: $version")
        }

        val sectionKeys = setOf(
            "security",
            "privacy",
            "parentalControl",
            "settings",
            "denylist",
            "allowlist",
        )
        val included = obj.keys.filterTo(linkedSetOf()) { it in sectionKeys }
        require(included.isNotEmpty()) { "No NextDNS configuration sections found in JSON." }

        val sourceName = (obj["sourceProfileName"] as? JsonPrimitive)?.takeIf { it.isString }?.content
        val sourceId = (obj["sourceProfileId"] as? JsonPrimitive)?.takeIf { it.isString }?.content
        val exportedAt = (obj["exportedAt"] as? JsonPrimitive)?.takeIf { it.isString }?.content
        val config = ProfileFullConfig.fromJsonObject(obj)

        ParsedProfileBackup(
            sourceProfileName = sourceName,
            sourceProfileId = sourceId,
            exportedAt = exportedAt,
            config = config,
            includedSections = included,
        )
    }

    fun serializeHistory(records: List<ProfileSnapshotRecord>): String =
        compactJson.encodeToString(records.take(MAX_SNAPSHOTS_PER_PROFILE))

    fun parseHistory(raw: String?): List<ProfileSnapshotRecord> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            compactJson.decodeFromString<List<ProfileSnapshotRecord>>(raw)
                .take(MAX_SNAPSHOTS_PER_PROFILE)
        }.getOrDefault(emptyList())
    }

    private fun buildSecurityJson(sec: SecurityConfig): JsonObject = buildJsonObject {
        sec.boolToggles.toSortedMap().forEach { (k, v) -> put(k, v) }
        put(
            "tlds",
            buildJsonArray {
                sec.normalizedTldSet().sorted().forEach { tld ->
                    add(buildJsonObject { put("id", tld) })
                }
            },
        )
    }

    private fun buildPrivacyJson(priv: PrivacyConfig): JsonObject = buildJsonObject {
        priv.boolToggles.toSortedMap().forEach { (k, v) -> put(k, v) }
        put(
            "blocklists",
            buildJsonArray {
                priv.activeBlocklistIds.sorted().forEach { id ->
                    add(
                        buildJsonObject {
                            put("id", id)
                            put("active", true)
                        },
                    )
                }
            },
        )
        put(
            "natives",
            buildJsonArray {
                priv.activeNativeIds.sorted().forEach { id ->
                    add(buildJsonObject { put("id", id) })
                }
            },
        )
    }

    private fun buildParentalJson(par: ParentalControlConfig): JsonObject = buildJsonObject {
        par.boolToggles.toSortedMap().forEach { (k, v) -> put(k, v) }
        put(
            "services",
            buildJsonArray {
                par.services.filterValues { it }.keys.sorted().forEach { id ->
                    add(
                        buildJsonObject {
                            put("id", id)
                            put("active", true)
                            put("recreation", par.serviceRecreation[id] == true)
                        },
                    )
                }
            },
        )
        put(
            "categories",
            buildJsonArray {
                par.categories.filterValues { it }.keys.sorted().forEach { id ->
                    add(
                        buildJsonObject {
                            put("id", id)
                            put("active", true)
                            put("recreation", par.categoryRecreation[id] == true)
                        },
                    )
                }
            },
        )
        put(
            "recreation",
            buildJsonObject {
                put("timezone", par.recreation.timezone)
                put(
                    "times",
                    buildJsonObject {
                        par.recreation.times.toSortedMap().forEach { (day, w) ->
                            put(
                                day,
                                buildJsonObject {
                                    put("start", w.start)
                                    put("end", w.end)
                                },
                            )
                        }
                    },
                )
            },
        )
    }

    private fun buildSettingsJson(settings: SettingsConfig): JsonObject = buildJsonObject {
        val nested = linkedMapOf<String, LinkedHashMap<String, Boolean>>()
        settings.boolToggles.toSortedMap().forEach { (key, value) ->
            val dotIdx = key.indexOf('.')
            if (dotIdx > 0 && dotIdx < key.lastIndex) {
                val group = key.substring(0, dotIdx)
                val child = key.substring(dotIdx + 1)
                nested.getOrPut(group) { linkedMapOf() }[child] = value
            } else {
                put(key, value)
            }
        }

        // Rebuild logs with metadata
        val logsChildren = nested.remove("logs").orEmpty()
        if (logsChildren.isNotEmpty() || settings.logRetention != null || !settings.logLocation.isNullOrBlank()) {
            put(
                "logs",
                buildJsonObject {
                    putNestedBooleans(logsChildren)
                    settings.logRetention?.let { put("retention", it) }
                    settings.logLocation?.takeIf { it.isNotBlank() }?.let { put("location", it) }
                },
            )
        }

        nested.forEach { (group, children) ->
            put(
                group,
                buildJsonObject {
                    putNestedBooleans(children)
                },
            )
        }
    }

    private fun JsonObjectBuilder.putNestedBooleans(map: Map<String, Boolean>) {
        val deep = linkedMapOf<String, LinkedHashMap<String, Boolean>>()
        map.forEach { (k, v) ->
            val dot = k.indexOf('.')
            if (dot > 0 && dot < k.lastIndex) {
                val parent = k.substring(0, dot)
                val leaf = k.substring(dot + 1)
                deep.getOrPut(parent) { linkedMapOf() }[leaf] = v
            } else {
                put(k, v)
            }
        }
        deep.forEach { (parent, leaves) ->
            put(parent, buildJsonObject { putNestedBooleans(leaves) })
        }
    }

    private fun buildDomainArray(rules: List<DomainRule>): JsonArray = buildJsonArray {
        rules.forEach { rule ->
            add(
                buildJsonObject {
                    put("id", rule.id)
                    put("active", rule.active)
                },
            )
        }
    }
}
