package id.ridhozahrann.nextdns.data.model

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.intOrNull

enum class LogStatusFilter(val apiValue: String?, val label: String, val labelEn: String) {
    ALL(null, "Semua", "All"),
    BLOCKED("blocked", "Diblokir", "Blocked"),
    ALLOWED("allowed", "Diizinkan", "Allowed"),
    DEFAULT("default", "Normal", "Normal");

    fun localizedLabel(isEnglish: Boolean): String = if (isEnglish) labelEn else label
}

data class DnsLogEntry(
    val domain: String,
    val status: String,
    val timestamp: String?,
    val root: String? = null,
    val protocol: String? = null,
    val clientIp: String? = null,
    val deviceName: String? = null,
    val reasons: List<String> = emptyList(),
) {
    val isBlocked: Boolean get() = status.equals("blocked", ignoreCase = true)
    val isAllowed: Boolean get() = status.equals("allowed", ignoreCase = true)

    companion object {
        fun fromJsonObject(obj: JsonObject): DnsLogEntry {
            val deviceName = when (val rawDevice = obj["device"]) {
                is JsonObject -> (rawDevice["name"] as? JsonPrimitive)?.content
                    ?: (rawDevice["id"] as? JsonPrimitive)?.content
                is JsonPrimitive -> rawDevice.content.takeIf { it.isNotBlank() }
                else -> null
            }

            val reasons = mutableListOf<String>()
            val rawReasons = obj["reasons"] as? JsonArray
            rawReasons?.forEach { item ->
                when (item) {
                    is JsonPrimitive -> if (item.content.isNotBlank()) reasons.add(item.content)
                    is JsonObject -> {
                        val name = (item["name"] as? JsonPrimitive)?.content
                            ?: (item["id"] as? JsonPrimitive)?.content
                        if (!name.isNullOrBlank()) reasons.add(name)
                    }
                    else -> Unit
                }
            }

            return DnsLogEntry(
                domain = (obj["domain"] as? JsonPrimitive)?.content ?: "-",
                status = (obj["status"] as? JsonPrimitive)?.content ?: "default",
                timestamp = (obj["timestamp"] as? JsonPrimitive)?.content,
                root = (obj["root"] as? JsonPrimitive)?.content,
                protocol = (obj["protocol"] as? JsonPrimitive)?.content,
                clientIp = (obj["clientIp"] as? JsonPrimitive)?.content,
                deviceName = deviceName,
                reasons = reasons,
            )
        }
    }
}

data class LogsPage(
    val entries: List<DnsLogEntry>,
    val nextCursor: String?,
) {
    companion object {
        fun fromJsonObject(obj: JsonObject): LogsPage {
            val entries = mutableListOf<DnsLogEntry>()
            val data = obj["data"] as? JsonArray
            data?.forEach { item ->
                if (item is JsonObject) {
                    entries.add(DnsLogEntry.fromJsonObject(item))
                }
            }

            var cursor: String? = null
            val meta = obj["meta"] as? JsonObject
            if (meta != null) {
                val pagination = meta["pagination"] as? JsonObject
                val rawCursor = (pagination?.get("cursor") as? JsonPrimitive)?.content
                    ?: (meta["cursor"] as? JsonPrimitive)?.content
                if (!rawCursor.isNullOrBlank()) {
                    cursor = rawCursor
                }
            }

            return LogsPage(entries = entries, nextCursor = cursor)
        }
    }
}

data class TopDomainStat(
    val domain: String,
    val queries: Int,
)

data class AnalyticsStatusSummary(
    val totalQueries: Int = 0,
    val blockedQueries: Int = 0,
    val allowedQueries: Int = 0,
    val defaultQueries: Int = 0,
    val topBlockedDomains: List<TopDomainStat> = emptyList(),
) {
    val blockedPercent: Int
        get() = if (totalQueries == 0) 0 else ((blockedQueries * 100.0) / totalQueries).toInt()

    companion object {
        val EMPTY = AnalyticsStatusSummary()

        fun fromJsonArrays(
            statusArray: JsonArray,
            topBlockedArray: JsonArray? = null,
        ): AnalyticsStatusSummary {
            var total = 0
            var blocked = 0
            var allowed = 0
            var defaultCount = 0

            for (item in statusArray) {
                val obj = item as? JsonObject ?: continue
                val status = (obj["status"] as? JsonPrimitive)?.content?.lowercase() ?: ""
                val count = (obj["queries"] as? JsonPrimitive)?.intOrNull ?: 0
                total += count
                when (status) {
                    "blocked" -> blocked += count
                    "allowed" -> allowed += count
                    else -> defaultCount += count
                }
            }

            val topBlocked = mutableListOf<TopDomainStat>()
            topBlockedArray?.forEach { item ->
                val obj = item as? JsonObject ?: return@forEach
                val domain = (obj["domain"] as? JsonPrimitive)?.content
                    ?: (obj["root"] as? JsonPrimitive)?.content
                    ?: return@forEach
                val queries = (obj["queries"] as? JsonPrimitive)?.intOrNull ?: 0
                topBlocked.add(TopDomainStat(domain = domain, queries = queries))
            }

            return AnalyticsStatusSummary(
                totalQueries = total,
                blockedQueries = blocked,
                allowedQueries = allowed,
                defaultQueries = defaultCount,
                topBlockedDomains = topBlocked,
            )
        }
    }
}
