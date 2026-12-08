package id.ridhozahrann.nextdns.core.backup

import id.ridhozahrann.nextdns.data.model.DnsRewrite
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
import java.util.Locale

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

data class ProfileConfigDiffSummary(
    val securityToggleChanges: Int = 0,
    val tldAdds: Int = 0,
    val tldRemoves: Int = 0,
    val privacyToggleChanges: Int = 0,
    val blocklistAdds: Int = 0,
    val blocklistRemoves: Int = 0,
    val nativeAdds: Int = 0,
    val nativeRemoves: Int = 0,
    val parentalChanges: Int = 0,
    val settingsChanges: Int = 0,
    val denylistAdds: Int = 0,
    val denylistRemoves: Int = 0,
    val denylistToggles: Int = 0,
    val allowlistAdds: Int = 0,
    val allowlistRemoves: Int = 0,
    val allowlistToggles: Int = 0,
    val rewriteAdds: Int = 0,
    val rewriteRemoves: Int = 0,
) {
    val totalChanges: Int
        get() = securityToggleChanges + tldAdds + tldRemoves +
            privacyToggleChanges + blocklistAdds + blocklistRemoves + nativeAdds + nativeRemoves +
            parentalChanges + settingsChanges +
            denylistAdds + denylistRemoves + denylistToggles +
            allowlistAdds + allowlistRemoves + allowlistToggles +
            rewriteAdds + rewriteRemoves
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
    const val MAX_BACKUP_BYTES = 2 * 1024 * 1024 // 2 MB cap for safe import I/O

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
            if (config.rewrites.isNotEmpty()) {
                put("rewrites", buildRewritesArray(config.rewrites))
            }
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
            "rewrites",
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

    /**
     * Computes boolean toggle updates across the union of [current] and [target] keys.
     * Any key currently `true` in [current] that is absent from [target] is reverted to `false`
     * only when [target] actually declares boolean toggles (or [revertMissingWhenTargetEmpty] is true),
     * preventing partial JSON imports such as `{"security":{"tlds":[...]}}` from wiping existing protections.
     */
    fun computeToggleDiff(
        current: Map<String, Boolean>,
        target: Map<String, Boolean>,
        excludedKeys: Set<String> = emptySet(),
        revertMissingWhenTargetEmpty: Boolean = false,
    ): Map<String, Boolean> {
        if (target.isEmpty() && !revertMissingWhenTargetEmpty) {
            return emptyMap()
        }
        val updates = linkedMapOf<String, Boolean>()
        val allKeys = (current.keys + target.keys) - excludedKeys
        for (key in allKeys) {
            val prevVal = current[key]
            val targetVal = target[key]
            if (targetVal != null) {
                if (prevVal != targetVal) {
                    updates[key] = targetVal
                }
            } else if (prevVal == true) {
                updates[key] = false
            }
        }
        return updates
    }

    fun computeDiffSummary(
        current: ProfileFullConfig,
        target: ProfileFullConfig,
        includedSections: Set<String>,
    ): ProfileConfigDiffSummary {
        val hasSec = "security" in includedSections
        val hasPriv = "privacy" in includedSections
        val hasPar = "parentalControl" in includedSections
        val hasSet = "settings" in includedSections
        val hasDeny = "denylist" in includedSections
        val hasAllow = "allowlist" in includedSections
        val hasRewrites = "rewrites" in includedSections

        val secToggleChanges = if (hasSec) {
            computeToggleDiff(
                current = current.security.boolToggles,
                target = target.security.boolToggles,
                excludedKeys = SecurityConfig.DEPRECATED_NOOP_KEYS,
            ).size
        } else 0
        val prevTlds = current.security.normalizedTldSet()
        val targetTlds = target.security.normalizedTldSet()

        val privToggleChanges = if (hasPriv) {
            computeToggleDiff(current.privacy.boolToggles, target.privacy.boolToggles).size
        } else 0

        val parChanges = if (hasPar) {
            val toggles = computeToggleDiff(current.parentalControl.boolToggles, target.parentalControl.boolToggles).size
            val prevCats = current.parentalControl.categories.filterValues { it }.keys
            val targetCats = target.parentalControl.categories.filterValues { it }.keys
            val catDiff = targetCats.count { id ->
                id !in prevCats ||
                    (target.parentalControl.categoryRecreation[id] == true) != (current.parentalControl.categoryRecreation[id] == true)
            } + (prevCats - targetCats).size
            val prevSvcs = current.parentalControl.services.filterValues { it }.keys
            val targetSvcs = target.parentalControl.services.filterValues { it }.keys
            val svcDiff = targetSvcs.count { id ->
                id !in prevSvcs ||
                    (target.parentalControl.serviceRecreation[id] == true) != (current.parentalControl.serviceRecreation[id] == true)
            } + (prevSvcs - targetSvcs).size
            val recDiff = if (target.parentalControl.recreation != current.parentalControl.recreation) 1 else 0
            toggles + catDiff + svcDiff + recDiff
        } else 0

        val setChanges = if (hasSet) {
            val toggles = computeToggleDiff(current.settings.boolToggles, target.settings.boolToggles).size
            val locDiff = if (target.settings.logLocation != null &&
                !target.settings.logLocation.equals(current.settings.logLocation, ignoreCase = true)
            ) 1 else 0
            val retDiff = if (target.settings.logRetention != null &&
                target.settings.logRetention != current.settings.logRetention
            ) 1 else 0
            toggles + locDiff + retDiff
        } else 0

        val prevDenyByLower = current.denylist.associateBy { it.id.lowercase(Locale.ROOT) }
        val targetDenyByLower = target.denylist.associateBy { it.id.lowercase(Locale.ROOT) }
        val prevAllowByLower = current.allowlist.associateBy { it.id.lowercase(Locale.ROOT) }
        val targetAllowByLower = target.allowlist.associateBy { it.id.lowercase(Locale.ROOT) }
        val prevRewriteKeys = current.rewrites.map {
            it.name.lowercase(Locale.ROOT) to it.content.lowercase(Locale.ROOT)
        }.toSet()
        val targetRewriteKeys = target.rewrites.map {
            it.name.lowercase(Locale.ROOT) to it.content.lowercase(Locale.ROOT)
        }.toSet()

        return ProfileConfigDiffSummary(
            securityToggleChanges = secToggleChanges,
            tldAdds = if (hasSec) (targetTlds - prevTlds).size else 0,
            tldRemoves = if (hasSec) (prevTlds - targetTlds).size else 0,
            privacyToggleChanges = privToggleChanges,
            blocklistAdds = if (hasPriv) (target.privacy.activeBlocklistIds - current.privacy.activeBlocklistIds).size else 0,
            blocklistRemoves = if (hasPriv) (current.privacy.activeBlocklistIds - target.privacy.activeBlocklistIds).size else 0,
            nativeAdds = if (hasPriv) (target.privacy.activeNativeIds - current.privacy.activeNativeIds).size else 0,
            nativeRemoves = if (hasPriv) (current.privacy.activeNativeIds - target.privacy.activeNativeIds).size else 0,
            parentalChanges = parChanges,
            settingsChanges = setChanges,
            denylistAdds = if (hasDeny) target.denylist.count { it.id.lowercase(Locale.ROOT) !in prevDenyByLower } else 0,
            denylistRemoves = if (hasDeny) current.denylist.count { it.id.lowercase(Locale.ROOT) !in targetDenyByLower } else 0,
            denylistToggles = if (hasDeny) {
                target.denylist.count { t ->
                    val p = prevDenyByLower[t.id.lowercase(Locale.ROOT)]
                    p != null && p.active != t.active
                }
            } else 0,
            allowlistAdds = if (hasAllow) target.allowlist.count { it.id.lowercase(Locale.ROOT) !in prevAllowByLower } else 0,
            allowlistRemoves = if (hasAllow) current.allowlist.count { it.id.lowercase(Locale.ROOT) !in targetAllowByLower } else 0,
            allowlistToggles = if (hasAllow) {
                target.allowlist.count { t ->
                    val p = prevAllowByLower[t.id.lowercase(Locale.ROOT)]
                    p != null && p.active != t.active
                }
            } else 0,
            rewriteAdds = if (hasRewrites) (targetRewriteKeys - prevRewriteKeys).size else 0,
            rewriteRemoves = if (hasRewrites) (prevRewriteKeys - targetRewriteKeys).size else 0,
        )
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

    private fun buildRewritesArray(rewrites: List<DnsRewrite>): JsonArray = buildJsonArray {
        rewrites.forEach { rw ->
            add(
                buildJsonObject {
                    put("name", rw.name)
                    put("content", rw.content)
                },
            )
        }
    }
}
