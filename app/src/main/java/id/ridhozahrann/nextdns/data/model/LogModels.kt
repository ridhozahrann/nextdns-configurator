package id.ridhozahrann.nextdns.data.model

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.longOrNull
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

enum class LogStatusFilter(val apiValue: String?, val label: String, val labelEn: String) {
    ALL(null, "Semua", "All"),
    BLOCKED("blocked", "Diblokir", "Blocked"),
    ALLOWED("allowed", "Diizinkan", "Allowed"),
    DEFAULT("default", "Normal", "Normal");

    fun localizedLabel(isEnglish: Boolean): String = if (isEnglish) labelEn else label
}

enum class AnalyticsRange(
    val apiFrom: String,
    val seriesInterval: String,
    val labelEn: String,
    val labelId: String,
) {
    LAST_24H("-24h", "1h", "24h", "24 Jam"),
    LAST_7D("-7d", "6h", "7d", "7 Hari"),
    LAST_30D("-30d", "1d", "30d", "30 Hari");

    fun localizedLabel(isEnglish: Boolean): String = if (isEnglish) labelEn else labelId
}

enum class HomeQueryRange(
    val id: String,
    val labelEn: String,
    val labelId: String,
    val subtitleEn: String,
    val subtitleId: String,
    private val relativeApiFrom: String?,
) {
    LAST_24H("24h", "24h", "24 Jam", "Last 24 hours", "24 jam terakhir", "-24h"),
    LAST_7D("7d", "7d", "7 Hari", "Last 7 days", "7 hari terakhir", "-7d"),
    LAST_30D("30d", "30d", "30 Hari", "Last 30 days", "30 hari terakhir", "-30d"),
    THIS_MONTH("this_month", "This month", "Bulan ini", "Since 1st (UTC) · quota reset", "Sejak tgl 1 (UTC) · reset kuota", null),
    LAST_3M("3m", "3 months", "3 Bulan", "Last 3 months", "3 bulan terakhir", "-3M"),
    ALL_TIME("all", "All time", "Semua", "All-time totals", "Semua waktu", null);

    fun localizedLabel(isEnglish: Boolean): String = if (isEnglish) labelEn else labelId

    fun localizedSubtitle(isEnglish: Boolean): String = if (isEnglish) subtitleEn else subtitleId

    fun resolveApiFrom(now: Instant = Instant.now()): String? = when (this) {
        THIS_MONTH -> {
            val monthStart = now.atZone(ZoneOffset.UTC)
                .withDayOfMonth(1)
                .truncatedTo(ChronoUnit.DAYS)
                .toInstant()
            DateTimeFormatter.ISO_INSTANT.format(monthStart)
        }
        ALL_TIME -> null
        else -> relativeApiFrom
    }

    companion object {
        val DEFAULT: HomeQueryRange = LAST_30D

        fun fromId(raw: String?): HomeQueryRange =
            entries.firstOrNull { it.id.equals(raw?.trim(), ignoreCase = true) } ?: DEFAULT
    }
}

enum class LiveLogRefreshInterval(
    val id: String,
    val intervalMillis: Long,
    val labelEn: String,
    val labelId: String,
) {
    SEC_10("10s", 10_000L, "10s", "10 dtk"),
    SEC_15("15s", 15_000L, "15s", "15 dtk"),
    SEC_30("30s", 30_000L, "30s", "30 dtk");

    fun localizedLabel(isEnglish: Boolean): String = if (isEnglish) labelEn else labelId

    companion object {
        val DEFAULT: LiveLogRefreshInterval = SEC_10

        fun fromId(raw: String?): LiveLogRefreshInterval =
            entries.firstOrNull { it.id.equals(raw?.trim(), ignoreCase = true) } ?: DEFAULT
    }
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
    val reasons: List<String> = emptyList(),
    val reasonDetails: List<LogReason> = emptyList(),
    val encrypted: Boolean? = null,
    val matched: String? = null,
    val tracker: String? = null,
    val queryType: String? = null,
    val dnssec: Boolean? = null,
    val client: String? = null,
) {
    val isBlocked: Boolean get() = status.equals("blocked", ignoreCase = true)
    val isAllowed: Boolean get() = status.equals("allowed", ignoreCase = true)
    val isError: Boolean get() = status.equals("error", ignoreCase = true)
    val isRewritten: Boolean get() = status.equals("rewritten", ignoreCase = true)
    val isRelayed: Boolean get() = status.equals("relayed", ignoreCase = true)

    fun effectiveReasonDetails(): List<LogReason> =
        if (reasonDetails.isNotEmpty()) reasonDetails else reasons.map { LogReason(id = it, name = it) }

    companion object {
        fun fromJsonObject(obj: JsonObject): DnsLogEntry {
            fun str(key: String): String? =
                (obj[key] as? JsonPrimitive)?.takeIf { it.isString }?.content?.takeIf { it.isNotBlank() }

            fun bool(key: String): Boolean? =
                (obj[key] as? JsonPrimitive)?.takeIf { !it.isString }?.booleanOrNull

            val (deviceId, deviceName) = when (val rawDevice = obj["device"]) {
                is JsonObject -> {
                    val id = (rawDevice["id"] as? JsonPrimitive)?.takeIf { it.isString }?.content?.takeIf { it.isNotBlank() }
                    val name = (rawDevice["name"] as? JsonPrimitive)?.takeIf { it.isString }?.content?.takeIf { it.isNotBlank() } ?: id
                    id to name
                }
                is JsonPrimitive -> {
                    val text = rawDevice.takeIf { it.isString }?.content?.takeIf { it.isNotBlank() }
                    null to text
                }
                else -> null to null
            }

            val reasons = mutableListOf<String>()
            val details = mutableListOf<LogReason>()
            val rawReasons = obj["reasons"] as? JsonArray
            rawReasons?.forEach { item ->
                when (item) {
                    is JsonPrimitive -> {
                        val content = item.takeIf { it.isString }?.content?.trim().orEmpty()
                        if (content.isNotBlank()) {
                            reasons.add(content)
                            details.add(LogReason(id = content, name = content))
                        }
                    }
                    is JsonObject -> {
                        val rawId = (item["id"] as? JsonPrimitive)?.takeIf { it.isString }?.content?.takeIf { it.isNotBlank() }
                        val rawName = (item["name"] as? JsonPrimitive)?.takeIf { it.isString }?.content?.takeIf { it.isNotBlank() }
                        val display = rawName ?: rawId
                        val resolvedId = rawId ?: rawName
                        if (!display.isNullOrBlank() && !resolvedId.isNullOrBlank()) {
                            reasons.add(display)
                            details.add(LogReason(id = resolvedId, name = display))
                        }
                    }
                    else -> Unit
                }
            }

            return DnsLogEntry(
                domain = str("domain") ?: "-",
                status = str("status") ?: "default",
                timestamp = str("timestamp"),
                root = str("root"),
                protocol = str("protocol"),
                clientIp = str("clientIp"),
                deviceId = deviceId,
                deviceName = deviceName,
                reasons = reasons,
                reasonDetails = details,
                encrypted = bool("encrypted"),
                matched = str("matched"),
                tracker = str("tracker"),
                queryType = str("type"),
                dnssec = bool("dnssec"),
                client = str("client"),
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
        get() = if (totalQueries <= 0L) 0 else ((blockedQueries * 100.0) / totalQueries).toInt()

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
                val status = (obj["status"] as? JsonPrimitive)?.content?.lowercase(java.util.Locale.ROOT) ?: ""
                val count = extractQueriesLong(obj)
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

        fun parseTopDomains(array: JsonArray?): List<TopDomainStat> {
            if (array == null) return emptyList()
            val out = mutableListOf<TopDomainStat>()
            array.forEach { item ->
                val obj = item as? JsonObject ?: return@forEach
                val domain = (obj["domain"] as? JsonPrimitive)?.content
                    ?: (obj["root"] as? JsonPrimitive)?.content
                    ?: return@forEach
                val queries = extractQueriesLong(obj)
                out.add(TopDomainStat(domain = domain, queries = queries))
            }
            return out
        }
    }
}

data class StatusSeriesBucket(
    val index: Int,
    val defaultCount: Long,
    val blockedCount: Long,
    val allowedCount: Long,
) {
    val total: Long get() = defaultCount + blockedCount + allowedCount
}

data class AnalyticsMetricItem(
    val id: String,
    val name: String,
    val queries: Long,
)

data class DetailedAnalytics(
    val range: AnalyticsRange = AnalyticsRange.LAST_24H,
    val summary: AnalyticsStatusSummary = AnalyticsStatusSummary.EMPTY,
    val series: List<StatusSeriesBucket> = emptyList(),
    val topReasons: List<AnalyticsMetricItem> = emptyList(),
    val devices: List<AnalyticsMetricItem> = emptyList(),
    val protocols: List<AnalyticsMetricItem> = emptyList(),
    val encryptedQueries: Long = 0L,
    val unencryptedQueries: Long = 0L,
    val dnssecValidatedQueries: Long = 0L,
    val dnssecNotValidatedQueries: Long = 0L,
    val gafamDestinations: List<AnalyticsMetricItem> = emptyList(),
) {
    val encryptedPercent: Int
        get() {
            val total = encryptedQueries + unencryptedQueries
            return if (total <= 0L) 0 else ((encryptedQueries * 100.0) / total).toInt()
        }

    val dnssecPercent: Int
        get() {
            val total = dnssecValidatedQueries + dnssecNotValidatedQueries
            return if (total <= 0L) 0 else ((dnssecValidatedQueries * 100.0) / total).toInt()
        }

    val hasAnyData: Boolean
        get() = summary.totalQueries > 0L || series.any { it.total > 0L } || topReasons.isNotEmpty() || devices.isNotEmpty()

    companion object {
        const val FREE_TIER_MONTHLY_QUOTA = 300_000L
        val EMPTY = DetailedAnalytics()

        fun parseStatusSeries(seriesArray: JsonArray?): List<StatusSeriesBucket> {
            if (seriesArray == null || seriesArray.isEmpty()) return emptyList()
            val byStatus = mutableMapOf<String, List<Long>>()
            var maxLen = 0
            for (item in seriesArray) {
                val obj = item as? JsonObject ?: continue
                val status = (obj["status"] as? JsonPrimitive)?.content?.lowercase(java.util.Locale.ROOT) ?: continue
                val queriesArr = obj["queries"] as? JsonArray ?: continue
                val values = queriesArr.map { elem ->
                    val prim = elem as? JsonPrimitive
                    prim?.longOrNull ?: prim?.intOrNull?.toLong() ?: 0L
                }
                if (values.size > maxLen) maxLen = values.size
                byStatus[status] = values
            }
            if (maxLen == 0) return emptyList()
            val defaultSeries = byStatus["default"].orEmpty()
            val blockedSeries = byStatus["blocked"].orEmpty()
            val allowedSeries = byStatus["allowed"].orEmpty()
            return List(maxLen) { idx ->
                StatusSeriesBucket(
                    index = idx,
                    defaultCount = defaultSeries.getOrElse(idx) { 0L }.coerceAtLeast(0L),
                    blockedCount = blockedSeries.getOrElse(idx) { 0L }.coerceAtLeast(0L),
                    allowedCount = allowedSeries.getOrElse(idx) { 0L }.coerceAtLeast(0L),
                )
            }
        }

        fun parseMetricItems(
            array: JsonArray?,
            idKeys: List<String> = listOf("id", "protocol", "company", "name"),
            nameKeys: List<String> = listOf("name", "protocol", "company", "id"),
        ): List<AnalyticsMetricItem> {
            if (array == null) return emptyList()
            val out = mutableListOf<AnalyticsMetricItem>()
            for (item in array) {
                val obj = item as? JsonObject ?: continue
                val id = idKeys.firstNotNullOfOrNull { key ->
                    (obj[key] as? JsonPrimitive)?.content?.takeIf { it.isNotBlank() }
                } ?: continue
                val name = nameKeys.firstNotNullOfOrNull { key ->
                    (obj[key] as? JsonPrimitive)?.content?.takeIf { it.isNotBlank() }
                } ?: id
                val queries = extractQueriesLong(obj)
                if (queries >= 0L) {
                    out += AnalyticsMetricItem(id = id, name = name, queries = queries)
                }
            }
            return out.sortedByDescending { it.queries }
        }

        fun parseBooleanSplit(array: JsonArray?, flagKey: String): Pair<Long, Long> {
            if (array == null) return 0L to 0L
            var truthy = 0L
            var falsy = 0L
            for (item in array) {
                val obj = item as? JsonObject ?: continue
                val prim = obj[flagKey] as? JsonPrimitive ?: continue
                val isTrue = prim.booleanOrNull
                    ?: prim.content.equals("true", ignoreCase = true)
                val queries = extractQueriesLong(obj)
                if (isTrue) truthy += queries else falsy += queries
            }
            return truthy to falsy
        }
    }
}

private fun extractQueriesLong(obj: JsonObject): Long {
    val prim = obj["queries"] as? JsonPrimitive ?: return 0L
    return prim.longOrNull ?: prim.intOrNull?.toLong() ?: 0L
}
