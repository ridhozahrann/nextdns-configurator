package id.ridhozahrann.nextdns.data.model

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull

enum class LogStatusFilter(val apiValue: String?, val label: String) {
    ALL(null, "Semua"),
    BLOCKED("blocked", "Diblokir"),
    ALLOWED("allowed", "Diizinkan"),
    DEFAULT("default", "Normal"),
}

enum class AnalyticsRange(val apiFrom: String, val label: String, val intervalHint: String) {
    LAST_24H("-24h", "24 Jam", "1h"),
    LAST_7D("-7d", "7 Hari", "1d"),
    LAST_30D("-30d", "30 Hari", "1d"),
}

data class LogReason(
    val id: String,
    val name: String,
)

data class DnsLogEntry(
    val domain: String,
    val status: String,
    val timestamp: String?,
    val root: String? = null,
    val protocol: String? = null,
    val clientIp: String? = null,
    val deviceId: String? = null,
    val deviceName: String? = null,
    val reasonItems: List<LogReason> = emptyList(),
) {
    val isBlocked: Boolean get() = status.equals("blocked", ignoreCase = true)
    val isAllowed: Boolean get() = status.equals("allowed", ignoreCase = true)
    val reasons: List<String> get() = reasonItems.map { it.name }

    fun matchesReason(filter: LogReason): Boolean = reasonItems.any { item ->
        item.id.equals(filter.id, ignoreCase = true) ||
            item.name.equals(filter.name, ignoreCase = true)
    }

    companion object {
        fun fromJsonObject(obj: JsonObject): DnsLogEntry {
            var parsedDeviceId: String? = null
            val deviceName = when (val rawDevice = obj["device"]) {
                is JsonObject -> {
                    parsedDeviceId = (rawDevice["id"] as? JsonPrimitive)?.content?.takeIf { it.isNotBlank() }
                    (rawDevice["name"] as? JsonPrimitive)?.content?.takeIf { it.isNotBlank() }
                        ?: parsedDeviceId
                }
                is JsonPrimitive -> {
                    val v = rawDevice.content.takeIf { it.isNotBlank() }
                    parsedDeviceId = v
                    v
                }
                else -> null
            }

            val reasonItems = mutableListOf<LogReason>()
            val rawReasons = obj["reasons"] as? JsonArray
            rawReasons?.forEach { item ->
                when (item) {
                    is JsonPrimitive -> if (item.content.isNotBlank()) {
                        reasonItems.add(LogReason(id = item.content, name = item.content))
                    }
                    is JsonObject -> {
                        val id = (item["id"] as? JsonPrimitive)?.content?.takeIf { it.isNotBlank() }
                        val name = (item["name"] as? JsonPrimitive)?.content?.takeIf { it.isNotBlank() }
                        if (id != null || name != null) {
                            reasonItems.add(LogReason(id = id ?: name!!, name = name ?: id!!))
                        }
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
                deviceId = parsedDeviceId,
                deviceName = deviceName,
                reasonItems = reasonItems,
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
    val queries: Long,
)

data class AnalyticsStatusSummary(
    val totalQueries: Long = 0L,
    val blockedQueries: Long = 0L,
    val allowedQueries: Long = 0L,
    val defaultQueries: Long = 0L,
    val topBlockedDomains: List<TopDomainStat> = emptyList(),
) {
    val blockedPercent: Int
        get() = if (totalQueries == 0L) 0 else ((blockedQueries * 100.0) / totalQueries).toInt()

    companion object {
        val EMPTY = AnalyticsStatusSummary()

        fun fromJsonArrays(
            statusArray: JsonArray,
            topBlockedArray: JsonArray? = null,
        ): AnalyticsStatusSummary {
            var total = 0L
            var blocked = 0L
            var allowed = 0L
            var defaultCount = 0L

            for (item in statusArray) {
                val obj = item as? JsonObject ?: continue
                val status = (obj["status"] as? JsonPrimitive)?.content?.lowercase() ?: ""
                val count = (obj["queries"] as? JsonPrimitive)?.content?.toLongOrNull() ?: 0L
                total += count
                when (status) {
                    "blocked" -> blocked += count
                    "allowed" -> allowed += count
                    else -> defaultCount += count
                }
            }

            val topBlocked = parseTopDomains(topBlockedArray)

            return AnalyticsStatusSummary(
                totalQueries = total,
                blockedQueries = blocked,
                allowedQueries = allowed,
                defaultQueries = defaultCount,
                topBlockedDomains = topBlocked,
            )
        }

        fun parseTopDomains(topBlockedArray: JsonArray?): List<TopDomainStat> {
            val topBlocked = mutableListOf<TopDomainStat>()
            topBlockedArray?.forEach { item ->
                val obj = item as? JsonObject ?: return@forEach
                val domain = (obj["domain"] as? JsonPrimitive)?.content
                    ?: (obj["root"] as? JsonPrimitive)?.content
                    ?: return@forEach
                val queries = (obj["queries"] as? JsonPrimitive)?.content?.toLongOrNull() ?: 0L
                topBlocked.add(TopDomainStat(domain = domain, queries = queries))
            }
            return topBlocked
        }
    }
}

data class TimeSeriesBucket(
    val timestamp: String?,
    val normalQueries: Long,
    val blockedQueries: Long,
) {
    val totalQueries: Long get() = normalQueries + blockedQueries
}

data class DeviceStat(
    val id: String,
    val name: String,
    val model: String? = null,
    val queries: Long,
)

data class ReasonStat(
    val id: String,
    val name: String,
    val queries: Long,
) {
    fun toLogReason(): LogReason = LogReason(id = id, name = name)
}

data class ProtocolStat(
    val protocol: String,
    val queries: Long,
)

data class GafamStat(
    val company: String,
    val queries: Long,
)

data class DetailedAnalytics(
    val range: AnalyticsRange = AnalyticsRange.LAST_24H,
    val timeSeries: List<TimeSeriesBucket> = emptyList(),
    val devices: List<DeviceStat> = emptyList(),
    val reasons: List<ReasonStat> = emptyList(),
    val protocols: List<ProtocolStat> = emptyList(),
    val gafam: List<GafamStat> = emptyList(),
    val encryptedQueries: Long = 0L,
    val unencryptedQueries: Long = 0L,
    val dnssecValidatedQueries: Long = 0L,
    val dnssecUnvalidatedQueries: Long = 0L,
) {
    val encryptedPercent: Int?
        get() {
            val total = encryptedQueries + unencryptedQueries
            return if (total <= 0L) null else ((encryptedQueries * 100.0) / total).toInt()
        }

    val dnssecPercent: Int?
        get() {
            val total = dnssecValidatedQueries + dnssecUnvalidatedQueries
            return if (total <= 0L) null else ((dnssecValidatedQueries * 100.0) / total).toInt()
        }

    companion object {
        val EMPTY = DetailedAnalytics()

        fun parseTimeSeries(root: JsonObject?): List<TimeSeriesBucket> {
            if (root == null) return emptyList()
            val data = root["data"] as? JsonArray ?: return emptyList()
            val metaSeries = (root["meta"] as? JsonObject)?.get("series") as? JsonObject
            val times = (metaSeries?.get("times") as? JsonArray)?.map {
                (it as? JsonPrimitive)?.content
            }.orEmpty()

            var bucketCount = times.size
            val blockedByIdx = mutableMapOf<Int, Long>()
            val normalByIdx = mutableMapOf<Int, Long>()

            for (item in data) {
                val obj = item as? JsonObject ?: continue
                val status = (obj["status"] as? JsonPrimitive)?.content?.lowercase() ?: "default"
                val arr = obj["queries"] as? JsonArray ?: continue
                if (arr.size > bucketCount) bucketCount = arr.size
                arr.forEachIndexed { idx, el ->
                    val count = (el as? JsonPrimitive)?.content?.toLongOrNull() ?: 0L
                    if (status == "blocked") {
                        blockedByIdx[idx] = (blockedByIdx[idx] ?: 0L) + count
                    } else {
                        normalByIdx[idx] = (normalByIdx[idx] ?: 0L) + count
                    }
                }
            }

            if (bucketCount == 0) return emptyList()
            return (0 until bucketCount).map { idx ->
                TimeSeriesBucket(
                    timestamp = times.getOrNull(idx),
                    normalQueries = normalByIdx[idx] ?: 0L,
                    blockedQueries = blockedByIdx[idx] ?: 0L,
                )
            }
        }

        fun parseDevices(arr: JsonArray?): List<DeviceStat> {
            if (arr == null) return emptyList()
            return arr.mapNotNull { item ->
                val obj = item as? JsonObject ?: return@mapNotNull null
                val id = (obj["id"] as? JsonPrimitive)?.content?.takeIf { it.isNotBlank() }
                    ?: return@mapNotNull null
                val rawName = (obj["name"] as? JsonPrimitive)?.content?.takeIf { it.isNotBlank() }
                val displayName = when {
                    rawName != null -> rawName
                    id == "__UNIDENTIFIED__" -> "Perangkat Tanpa Nama"
                    else -> id
                }
                val model = (obj["model"] as? JsonPrimitive)?.content?.takeIf { it.isNotBlank() }
                val queries = (obj["queries"] as? JsonPrimitive)?.content?.toLongOrNull() ?: 0L
                DeviceStat(id = id, name = displayName, model = model, queries = queries)
            }
        }

        fun parseReasons(arr: JsonArray?): List<ReasonStat> {
            if (arr == null) return emptyList()
            return arr.mapNotNull { item ->
                val obj = item as? JsonObject ?: return@mapNotNull null
                val id = (obj["id"] as? JsonPrimitive)?.content?.takeIf { it.isNotBlank() }
                    ?: return@mapNotNull null
                val name = (obj["name"] as? JsonPrimitive)?.content?.takeIf { it.isNotBlank() } ?: id
                val queries = (obj["queries"] as? JsonPrimitive)?.content?.toLongOrNull() ?: 0L
                ReasonStat(id = id, name = name, queries = queries)
            }
        }

        fun parseProtocols(arr: JsonArray?): List<ProtocolStat> {
            if (arr == null) return emptyList()
            return arr.mapNotNull { item ->
                val obj = item as? JsonObject ?: return@mapNotNull null
                val proto = (obj["protocol"] as? JsonPrimitive)?.content?.takeIf { it.isNotBlank() }
                    ?: return@mapNotNull null
                val queries = (obj["queries"] as? JsonPrimitive)?.content?.toLongOrNull() ?: 0L
                ProtocolStat(protocol = proto, queries = queries)
            }
        }

        fun parseGafam(arr: JsonArray?): List<GafamStat> {
            if (arr == null) return emptyList()
            return arr.mapNotNull { item ->
                val obj = item as? JsonObject ?: return@mapNotNull null
                val company = (obj["company"] as? JsonPrimitive)?.content?.takeIf { it.isNotBlank() }
                    ?: return@mapNotNull null
                val queries = (obj["queries"] as? JsonPrimitive)?.content?.toLongOrNull() ?: 0L
                GafamStat(company = company, queries = queries)
            }
        }

        fun parseBooleanSplit(arr: JsonArray?, flagKey: String): Pair<Long, Long> {
            if (arr == null) return 0L to 0L
            var yes = 0L
            var no = 0L
            for (item in arr) {
                val obj = item as? JsonObject ?: continue
                val flag = (obj[flagKey] as? JsonPrimitive)?.takeIf { !it.isString }?.booleanOrNull ?: continue
                val queries = (obj["queries"] as? JsonPrimitive)?.content?.toLongOrNull() ?: 0L
                if (flag) yes += queries else no += queries
            }
            return yes to no
        }
    }
}
