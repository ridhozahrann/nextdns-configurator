package id.ridhozahrann.nextdns.data.api

import id.ridhozahrann.nextdns.core.errors.NextDnsException
import id.ridhozahrann.nextdns.data.model.AnalyticsRange
import id.ridhozahrann.nextdns.data.model.AnalyticsStatusSummary
import id.ridhozahrann.nextdns.data.model.DetailedAnalytics
import id.ridhozahrann.nextdns.data.model.DomainListType
import id.ridhozahrann.nextdns.data.model.DomainRule
import id.ridhozahrann.nextdns.data.model.LogsPage
import id.ridhozahrann.nextdns.data.model.NextDnsProfile
import id.ridhozahrann.nextdns.data.model.ParentalControlConfig
import id.ridhozahrann.nextdns.data.model.PrivacyConfig
import id.ridhozahrann.nextdns.data.model.RecreationConfig
import id.ridhozahrann.nextdns.data.model.SecurityConfig
import id.ridhozahrann.nextdns.data.model.SettingsConfig
import id.ridhozahrann.nextdns.data.model.TopDomainStat
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.util.concurrent.TimeUnit

interface NextDnsRepository {
    suspend fun getProfiles(apiKey: String): List<NextDnsProfile>
    suspend fun createProfile(apiKey: String, name: String): NextDnsProfile =
        throw UnsupportedOperationException("createProfile not implemented")
    suspend fun renameProfile(apiKey: String, profileId: String, newName: String) = Unit
    suspend fun deleteProfile(apiKey: String, profileId: String) = Unit

    suspend fun getSecurity(apiKey: String, profileId: String): SecurityConfig
    suspend fun patchSecurity(apiKey: String, profileId: String, updates: Map<String, Boolean>)
    suspend fun setTldBlocked(apiKey: String, profileId: String, tld: String, blocked: Boolean)

    suspend fun getPrivacy(apiKey: String, profileId: String): PrivacyConfig
    suspend fun patchPrivacy(apiKey: String, profileId: String, updates: Map<String, Boolean>)
    suspend fun setBlocklistEnabled(apiKey: String, profileId: String, blocklistId: String, enabled: Boolean)
    suspend fun setNativeTrackerEnabled(apiKey: String, profileId: String, nativeId: String, enabled: Boolean)

    suspend fun getParentalControl(apiKey: String, profileId: String): ParentalControlConfig
    suspend fun patchParentalControl(apiKey: String, profileId: String, updates: Map<String, Boolean>)
    suspend fun setParentalService(apiKey: String, profileId: String, serviceId: String, active: Boolean)
    suspend fun setParentalCategory(apiKey: String, profileId: String, categoryId: String, active: Boolean)
    suspend fun patchRecreation(apiKey: String, profileId: String, recreation: RecreationConfig)

    suspend fun getDomainList(apiKey: String, profileId: String, type: DomainListType): List<DomainRule>
    suspend fun addDomain(apiKey: String, profileId: String, type: DomainListType, domain: String)
    suspend fun patchDomainActive(apiKey: String, profileId: String, type: DomainListType, domain: String, active: Boolean)
    suspend fun deleteDomain(apiKey: String, profileId: String, type: DomainListType, domain: String)

    suspend fun getSettings(apiKey: String, profileId: String): SettingsConfig
    suspend fun patchSettingsKey(apiKey: String, profileId: String, key: String, value: Boolean)
    suspend fun patchLogMetadata(apiKey: String, profileId: String, retention: Int? = null, location: String? = null)

    suspend fun getLogs(
        apiKey: String,
        profileId: String,
        status: String? = null,
        search: String? = null,
        device: String? = null,
        cursor: String? = null,
        limit: Int = 50,
    ): LogsPage

    suspend fun getAnalyticsSummary(
        apiKey: String,
        profileId: String,
        from: String? = null,
        device: String? = null,
        reason: String? = null,
    ): AnalyticsStatusSummary

    suspend fun getTopDomainsByReason(
        apiKey: String,
        profileId: String,
        reasonId: String,
        from: String? = null,
        device: String? = null,
        limit: Int = 8,
    ): List<TopDomainStat> = emptyList()

    suspend fun getDetailedAnalytics(
        apiKey: String,
        profileId: String,
        range: AnalyticsRange,
        device: String? = null,
    ): DetailedAnalytics = DetailedAnalytics.EMPTY
}

class NextDnsApiClient(
    private val baseUrl: String = "https://api.nextdns.io",
    private val client: OkHttpClient = defaultOkHttpClient(),
) : NextDnsRepository {

    private val json = Json { ignoreUnknownKeys = true }
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    override suspend fun getProfiles(apiKey: String): List<NextDnsProfile> {
        val root = executeJson(apiKey, "GET", "/profiles") as? JsonObject ?: return emptyList()
        val data = root["data"] as? JsonArray ?: return emptyList()
        return data.mapNotNull { item ->
            (item as? JsonObject)?.let(NextDnsProfile::fromJsonObject)
        }.filter { it.id.isNotBlank() }
    }

    override suspend fun createProfile(apiKey: String, name: String): NextDnsProfile {
        val trimmed = name.trim()
        val body = buildJsonObject { put("name", trimmed) }
        val root = executeJson(apiKey, "POST", "/profiles", body) as? JsonObject
        val data = (root?.get("data") as? JsonObject) ?: root
        val id = (data?.get("id") as? JsonPrimitive)?.content?.takeIf { it.isNotBlank() }
            ?: throw NextDnsException(userMessage = "NextDNS tidak mengembalikan ID profil baru.")
        return NextDnsProfile(id = id, name = trimmed.ifEmpty { id })
    }

    override suspend fun renameProfile(apiKey: String, profileId: String, newName: String) {
        val body = buildJsonObject { put("name", newName.trim()) }
        executeJson(apiKey, "PATCH", "/profiles/${encodeSegment(profileId)}", body)
    }

    override suspend fun deleteProfile(apiKey: String, profileId: String) {
        executeJson(apiKey, "DELETE", "/profiles/${encodeSegment(profileId)}")
    }

    override suspend fun getSecurity(apiKey: String, profileId: String): SecurityConfig {
        val data = executeDataObject(apiKey, "GET", "/profiles/${encodeSegment(profileId)}/security")
        return SecurityConfig.fromJsonObject(data)
    }

    override suspend fun patchSecurity(
        apiKey: String,
        profileId: String,
        updates: Map<String, Boolean>,
    ) {
        val body = buildJsonObject {
            updates.forEach { (k, v) -> put(k, v) }
        }
        executeJson(apiKey, "PATCH", "/profiles/${encodeSegment(profileId)}/security", body)
    }

    override suspend fun setTldBlocked(
        apiKey: String,
        profileId: String,
        tld: String,
        blocked: Boolean,
    ) {
        val normalized = tld.trim().lowercase().removePrefix(".")
        if (normalized.isEmpty()) return
        val p = encodeSegment(profileId)
        val t = encodeSegment(normalized)
        if (blocked) {
            val body = buildJsonObject { put("id", normalized) }
            try {
                executeJson(apiKey, "POST", "/profiles/$p/security/tlds", body)
            } catch (e: NextDnsException) {
                if (e.errorCode == "duplicate") return
                throw e
            }
        } else {
            try {
                executeJson(apiKey, "DELETE", "/profiles/$p/security/tlds/$t")
            } catch (e: NextDnsException) {
                if (e.statusCode == 404) return
                throw e
            }
        }
    }

    override suspend fun getPrivacy(apiKey: String, profileId: String): PrivacyConfig {
        val data = executeDataObject(apiKey, "GET", "/profiles/${encodeSegment(profileId)}/privacy")
        return PrivacyConfig.fromJsonObject(data)
    }

    override suspend fun patchPrivacy(
        apiKey: String,
        profileId: String,
        updates: Map<String, Boolean>,
    ) {
        val body = buildJsonObject {
            updates.forEach { (k, v) -> put(k, v) }
        }
        executeJson(apiKey, "PATCH", "/profiles/${encodeSegment(profileId)}/privacy", body)
    }

    override suspend fun setBlocklistEnabled(
        apiKey: String,
        profileId: String,
        blocklistId: String,
        enabled: Boolean,
    ) {
        val p = encodeSegment(profileId)
        val b = encodeSegment(blocklistId)
        if (enabled) {
            val body = buildJsonObject { put("id", blocklistId) }
            try {
                executeJson(apiKey, "POST", "/profiles/$p/privacy/blocklists", body)
            } catch (e: NextDnsException) {
                if (e.errorCode == "duplicate") return
                throw e
            }
        } else {
            try {
                executeJson(apiKey, "DELETE", "/profiles/$p/privacy/blocklists/$b")
            } catch (e: NextDnsException) {
                if (e.statusCode == 404) return
                throw e
            }
        }
    }

    override suspend fun setNativeTrackerEnabled(
        apiKey: String,
        profileId: String,
        nativeId: String,
        enabled: Boolean,
    ) {
        val p = encodeSegment(profileId)
        val n = encodeSegment(nativeId)
        if (enabled) {
            val body = buildJsonObject { put("id", nativeId) }
            try {
                executeJson(apiKey, "POST", "/profiles/$p/privacy/natives", body)
            } catch (e: NextDnsException) {
                if (e.errorCode == "duplicate") return
                throw e
            }
        } else {
            try {
                executeJson(apiKey, "DELETE", "/profiles/$p/privacy/natives/$n")
            } catch (e: NextDnsException) {
                if (e.statusCode == 404) return
                throw e
            }
        }
    }

    override suspend fun getParentalControl(apiKey: String, profileId: String): ParentalControlConfig {
        val data = executeDataObject(apiKey, "GET", "/profiles/${encodeSegment(profileId)}/parentalControl")
        return ParentalControlConfig.fromJsonObject(data)
    }

    override suspend fun patchParentalControl(
        apiKey: String,
        profileId: String,
        updates: Map<String, Boolean>,
    ) {
        val body = buildJsonObject {
            updates.forEach { (k, v) -> put(k, v) }
        }
        executeJson(apiKey, "PATCH", "/profiles/${encodeSegment(profileId)}/parentalControl", body)
    }

    override suspend fun setParentalService(
        apiKey: String,
        profileId: String,
        serviceId: String,
        active: Boolean,
    ) {
        setParentalItem(apiKey, profileId, "services", serviceId, active)
    }

    override suspend fun setParentalCategory(
        apiKey: String,
        profileId: String,
        categoryId: String,
        active: Boolean,
    ) {
        setParentalItem(apiKey, profileId, "categories", categoryId, active)
    }

    private suspend fun setParentalItem(
        apiKey: String,
        profileId: String,
        subPath: String,
        itemId: String,
        active: Boolean,
    ) {
        val p = encodeSegment(profileId)
        val encodedItem = encodeSegment(itemId)
        if (active) {
            val postBody = buildJsonObject {
                put("id", itemId)
                put("active", true)
            }
            try {
                executeJson(apiKey, "POST", "/profiles/$p/parentalControl/$subPath", postBody)
            } catch (e: NextDnsException) {
                if (e.statusCode == 400 || (e.statusCode == 200 && e.errorCode == "duplicate")) {
                    val patchBody = buildJsonObject { put("active", true) }
                    executeJson(
                        apiKey,
                        "PATCH",
                        "/profiles/$p/parentalControl/$subPath/$encodedItem",
                        patchBody,
                    )
                } else {
                    throw e
                }
            }
        } else {
            try {
                executeJson(apiKey, "DELETE", "/profiles/$p/parentalControl/$subPath/$encodedItem")
            } catch (e: NextDnsException) {
                if (e.statusCode == 404) return
                throw e
            }
        }
    }

    override suspend fun patchRecreation(
        apiKey: String,
        profileId: String,
        recreation: RecreationConfig,
    ) {
        val body = buildJsonObject {
            putJsonObject("recreation") {
                put("timezone", recreation.timezone)
                putJsonObject("times") {
                    recreation.times.forEach { (day, window) ->
                        putJsonObject(day) {
                            put("start", window.start)
                            put("end", window.end)
                        }
                    }
                }
            }
        }
        executeJson(apiKey, "PATCH", "/profiles/${encodeSegment(profileId)}/parentalControl", body)
    }

    override suspend fun getDomainList(
        apiKey: String,
        profileId: String,
        type: DomainListType,
    ): List<DomainRule> {
        val root = executeJson(
            apiKey,
            "GET",
            "/profiles/${encodeSegment(profileId)}/${type.endpointSegment}",
        ) as? JsonObject ?: return emptyList()
        val data = root["data"] as? JsonArray ?: return emptyList()
        return data.mapNotNull { item ->
            (item as? JsonObject)?.let(DomainRule::fromJsonObject)
        }
    }

    override suspend fun addDomain(
        apiKey: String,
        profileId: String,
        type: DomainListType,
        domain: String,
    ) {
        val body = buildJsonObject {
            put("id", domain)
            put("active", true)
        }
        try {
            executeJson(
                apiKey,
                "POST",
                "/profiles/${encodeSegment(profileId)}/${type.endpointSegment}",
                body,
            )
        } catch (e: NextDnsException) {
            if (e.errorCode == "duplicate") {
                patchDomainActive(apiKey, profileId, type, domain, true)
                return
            }
            throw e
        }
    }

    override suspend fun patchDomainActive(
        apiKey: String,
        profileId: String,
        type: DomainListType,
        domain: String,
        active: Boolean,
    ) {
        val body = buildJsonObject { put("active", active) }
        executeJson(
            apiKey,
            "PATCH",
            "/profiles/${encodeSegment(profileId)}/${type.endpointSegment}/${encodeSegment(domain)}",
            body,
        )
    }

    override suspend fun deleteDomain(
        apiKey: String,
        profileId: String,
        type: DomainListType,
        domain: String,
    ) {
        try {
            executeJson(
                apiKey,
                "DELETE",
                "/profiles/${encodeSegment(profileId)}/${type.endpointSegment}/${encodeSegment(domain)}",
            )
        } catch (e: NextDnsException) {
            if (e.statusCode == 404) return
            throw e
        }
    }

    override suspend fun getSettings(apiKey: String, profileId: String): SettingsConfig {
        val data = executeDataObject(apiKey, "GET", "/profiles/${encodeSegment(profileId)}/settings")
        return SettingsConfig.fromJsonObject(data)
    }

    override suspend fun patchSettingsKey(
        apiKey: String,
        profileId: String,
        key: String,
        value: Boolean,
    ) {
        val p = encodeSegment(profileId)
        when {
            key == "logs.enabled" -> {
                val body = buildJsonObject { put("enabled", value) }
                executeJson(apiKey, "PATCH", "/profiles/$p/settings/logs", body)
            }
            key.startsWith("logs.drop.") -> {
                val dropKey = key.removePrefix("logs.drop.")
                val body = buildJsonObject {
                    putJsonObject("drop") { put(dropKey, value) }
                }
                executeJson(apiKey, "PATCH", "/profiles/$p/settings/logs", body)
            }
            key.startsWith("logs.") -> {
                val subKey = key.removePrefix("logs.")
                val body = buildJsonObject { put(subKey, value) }
                executeJson(apiKey, "PATCH", "/profiles/$p/settings/logs", body)
            }
            key.startsWith("blockPage.") -> {
                val subKey = key.removePrefix("blockPage.")
                val body = buildJsonObject { put(subKey, value) }
                executeJson(apiKey, "PATCH", "/profiles/$p/settings/blockPage", body)
            }
            key.startsWith("performance.") -> {
                val subKey = key.removePrefix("performance.")
                val body = buildJsonObject { put(subKey, value) }
                executeJson(apiKey, "PATCH", "/profiles/$p/settings/performance", body)
            }
            else -> {
                val body = buildJsonObject { put(key, value) }
                executeJson(apiKey, "PATCH", "/profiles/$p/settings", body)
            }
        }
    }

    override suspend fun patchLogMetadata(
        apiKey: String,
        profileId: String,
        retention: Int?,
        location: String?,
    ) {
        val body = buildJsonObject {
            retention?.let { put("retention", it) }
            location?.let { put("location", it) }
        }
        executeJson(
            apiKey,
            "PATCH",
            "/profiles/${encodeSegment(profileId)}/settings/logs",
            body,
        )
    }

    override suspend fun getLogs(
        apiKey: String,
        profileId: String,
        status: String?,
        search: String?,
        device: String?,
        cursor: String?,
        limit: Int,
    ): LogsPage {
        val urlBuilder = "${baseUrl.trimEnd('/')}/profiles/${encodeSegment(profileId)}/logs"
            .toHttpUrl()
            .newBuilder()
            .addQueryParameter("limit", limit.toString())

        if (!status.isNullOrBlank()) {
            urlBuilder.addQueryParameter("status", status)
        }
        if (!search.isNullOrBlank()) {
            urlBuilder.addQueryParameter("search", search.trim())
        }
        if (!device.isNullOrBlank()) {
            urlBuilder.addQueryParameter("device", device)
        }
        if (!cursor.isNullOrBlank()) {
            urlBuilder.addQueryParameter("cursor", cursor)
        }

        val root = executeUrl(apiKey, "GET", urlBuilder.build().toString()) as? JsonObject
            ?: return LogsPage(emptyList(), null)
        return LogsPage.fromJsonObject(root)
    }

    override suspend fun getAnalyticsSummary(
        apiKey: String,
        profileId: String,
        from: String?,
        device: String?,
        reason: String?,
    ): AnalyticsStatusSummary {
        val statusUrl = buildAnalyticsUrl(
            profileId = profileId,
            subPath = "status",
            from = from,
            device = device,
        )
        val statusRoot = executeUrl(apiKey, "GET", statusUrl) as? JsonObject
        val statusData = statusRoot?.get("data") as? JsonArray ?: JsonArray(emptyList())

        val topBlockedArray = runCatching {
            val domainsUrl = buildAnalyticsUrl(
                profileId = profileId,
                subPath = "domains",
                from = from,
                device = device,
                extraParams = buildMap {
                    put("status", "blocked")
                    put("limit", "5")
                    if (!reason.isNullOrBlank()) put("reason", reason)
                },
            )
            val domainsRoot = executeUrl(apiKey, "GET", domainsUrl) as? JsonObject
            domainsRoot?.get("data") as? JsonArray
        }.getOrNull()

        return AnalyticsStatusSummary.fromJsonArrays(
            statusArray = statusData,
            topBlockedArray = topBlockedArray,
        )
    }

    override suspend fun getTopDomainsByReason(
        apiKey: String,
        profileId: String,
        reasonId: String,
        from: String?,
        device: String?,
        limit: Int,
    ): List<TopDomainStat> {
        val domainsUrl = buildAnalyticsUrl(
            profileId = profileId,
            subPath = "domains",
            from = from,
            device = device,
            extraParams = mapOf(
                "status" to "blocked",
                "reason" to reasonId,
                "limit" to limit.toString(),
            ),
        )
        val root = executeUrl(apiKey, "GET", domainsUrl) as? JsonObject ?: return emptyList()
        return AnalyticsStatusSummary.parseTopDomains(root["data"] as? JsonArray)
    }

    override suspend fun getDetailedAnalytics(
        apiKey: String,
        profileId: String,
        range: AnalyticsRange,
        device: String?,
    ): DetailedAnalytics = coroutineScope {
        val seriesDef = async {
            safeAnalyticsObject(
                apiKey,
                buildAnalyticsUrl(
                    profileId = profileId,
                    subPath = "status;series",
                    from = range.apiFrom,
                    device = device,
                    extraParams = mapOf("interval" to range.intervalHint),
                ),
            )
        }
        val devicesDef = async {
            safeAnalyticsArray(
                apiKey,
                buildAnalyticsUrl(
                    profileId = profileId,
                    subPath = "devices",
                    from = range.apiFrom,
                    extraParams = mapOf("limit" to "8"),
                ),
            )
        }
        val reasonsDef = async {
            safeAnalyticsArray(
                apiKey,
                buildAnalyticsUrl(
                    profileId = profileId,
                    subPath = "reasons",
                    from = range.apiFrom,
                    device = device,
                    extraParams = mapOf("limit" to "8"),
                ),
            )
        }
        val protocolsDef = async {
            safeAnalyticsArray(
                apiKey,
                buildAnalyticsUrl(
                    profileId = profileId,
                    subPath = "protocols",
                    from = range.apiFrom,
                    device = device,
                ),
            )
        }
        val encryptionDef = async {
            safeAnalyticsArray(
                apiKey,
                buildAnalyticsUrl(
                    profileId = profileId,
                    subPath = "encryption",
                    from = range.apiFrom,
                    device = device,
                ),
            )
        }
        val dnssecDef = async {
            safeAnalyticsArray(
                apiKey,
                buildAnalyticsUrl(
                    profileId = profileId,
                    subPath = "dnssec",
                    from = range.apiFrom,
                    device = device,
                ),
            )
        }
        val gafamDef = async {
            safeAnalyticsArray(
                apiKey,
                buildAnalyticsUrl(
                    profileId = profileId,
                    subPath = "destinations",
                    from = range.apiFrom,
                    device = device,
                    extraParams = mapOf("type" to "gafam"),
                ),
            )
        }

        val (encYes, encNo) = DetailedAnalytics.parseBooleanSplit(encryptionDef.await(), "encrypted")
        val (dnssecYes, dnssecNo) = DetailedAnalytics.parseBooleanSplit(dnssecDef.await(), "validated")

        DetailedAnalytics(
            range = range,
            timeSeries = DetailedAnalytics.parseTimeSeries(seriesDef.await()),
            devices = DetailedAnalytics.parseDevices(devicesDef.await()),
            reasons = DetailedAnalytics.parseReasons(reasonsDef.await()),
            protocols = DetailedAnalytics.parseProtocols(protocolsDef.await()),
            gafam = DetailedAnalytics.parseGafam(gafamDef.await()),
            encryptedQueries = encYes,
            unencryptedQueries = encNo,
            dnssecValidatedQueries = dnssecYes,
            dnssecUnvalidatedQueries = dnssecNo,
        )
    }

    private suspend fun safeAnalyticsObject(apiKey: String, url: String): JsonObject? {
        return try {
            executeUrl(apiKey, "GET", url) as? JsonObject
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
    }

    private suspend fun safeAnalyticsArray(apiKey: String, url: String): JsonArray? =
        safeAnalyticsObject(apiKey, url)?.get("data") as? JsonArray

    private fun buildAnalyticsUrl(
        profileId: String,
        subPath: String,
        from: String? = null,
        device: String? = null,
        extraParams: Map<String, String> = emptyMap(),
    ): String {
        val builder = "${baseUrl.trimEnd('/')}/profiles/${encodeSegment(profileId)}/analytics/$subPath"
            .toHttpUrl()
            .newBuilder()
        if (!from.isNullOrBlank()) {
            builder.addQueryParameter("from", from)
        }
        if (!device.isNullOrBlank()) {
            builder.addQueryParameter("device", device)
        }
        extraParams.forEach { (k, v) -> builder.addQueryParameter(k, v) }
        return builder.build().toString()
    }

    private suspend fun executeDataObject(
        apiKey: String,
        method: String,
        path: String,
    ): JsonObject {
        val root = executeJson(apiKey, method, path) as? JsonObject ?: return JsonObject(emptyMap())
        return (root["data"] as? JsonObject) ?: root
    }

    private suspend fun executeJson(
        apiKey: String,
        method: String,
        path: String,
        body: JsonObject? = null,
    ): JsonElement? {
        val normalizedBase = baseUrl.trimEnd('/')
        val normalizedPath = if (path.startsWith("/")) path else "/$path"
        return executeUrl(apiKey, method, "$normalizedBase$normalizedPath", body)
    }

    private suspend fun executeUrl(
        apiKey: String,
        method: String,
        fullUrl: String,
        body: JsonObject? = null,
    ): JsonElement? = withContext(Dispatchers.IO) {
        val maxAttempts = 3
        var attempt = 0
        var lastException: NextDnsException? = null

        while (attempt < maxAttempts) {
            attempt++
            val requestBuilder = Request.Builder()
                .url(fullUrl)
                .header("X-Api-Key", apiKey.trim())
                .header("Accept", "application/json")

            val requestBody = body?.toString()?.toRequestBody(jsonMediaType)
            when (method) {
                "GET" -> requestBuilder.get()
                "POST" -> requestBuilder.post(requestBody ?: "{}".toRequestBody(jsonMediaType))
                "PATCH" -> requestBuilder.patch(requestBody ?: "{}".toRequestBody(jsonMediaType))
                "DELETE" -> {
                    if (requestBody != null) requestBuilder.delete(requestBody) else requestBuilder.delete()
                }
                else -> requestBuilder.method(method, requestBody)
            }

            var retryDelayMs: Long? = null
            try {
                client.newCall(requestBuilder.build()).execute().use { response ->
                    val statusCode = response.code
                    val rawBody = response.body?.string()

                    if (statusCode in 200..299) {
                        if (statusCode == 204 || rawBody.isNullOrBlank()) {
                            return@withContext null
                        }
                        val parsed = runCatching {
                            json.parseToJsonElement(rawBody)
                        }.getOrElse {
                            throw NextDnsException(
                                statusCode = statusCode,
                                userMessage = "Respons dari NextDNS tidak dapat dibaca.",
                                cause = it,
                            )
                        }
                        val errors = (parsed as? JsonObject)?.get("errors") as? JsonArray
                        if (errors != null && errors.isNotEmpty()) {
                            throw NextDnsException.fromResponse(statusCode, rawBody)
                        }
                        return@withContext parsed
                    }

                    val err = NextDnsException.fromResponse(statusCode, rawBody)
                    lastException = err
                    if (err.isRetryable && attempt < maxAttempts) {
                        val retryAfterHeader = response.header("Retry-After")?.toLongOrNull()
                        retryDelayMs = if (retryAfterHeader != null && retryAfterHeader in 0..10) {
                            retryAfterHeader * 1000L
                        } else {
                            800L * attempt
                        }
                    } else {
                        throw err
                    }
                }
                if (retryDelayMs != null) {
                    delay(retryDelayMs!!)
                    continue
                }
            } catch (e: NextDnsException) {
                throw e
            } catch (e: SocketTimeoutException) {
                val err = NextDnsException(
                    userMessage = "Koneksi ke NextDNS habis waktu. Periksa internet Anda dan coba lagi.",
                    cause = e,
                )
                lastException = err
                if (attempt < maxAttempts) {
                    delay(600L * attempt)
                    continue
                }
                throw err
            } catch (e: IOException) {
                val err = NextDnsException(
                    userMessage = "Tidak dapat terhubung ke server NextDNS. Periksa koneksi internet Anda.",
                    cause = e,
                )
                lastException = err
                if (attempt < maxAttempts) {
                    delay(600L * attempt)
                    continue
                }
                throw err
            }
        }

        throw lastException ?: NextDnsException(userMessage = "Terjadi kesalahan tak terduga.")
    }

    private fun encodeSegment(value: String): String =
        URLEncoder.encode(value, StandardCharsets.UTF_8.toString()).replace("+", "%20")

    companion object {
        fun defaultOkHttpClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
            .build()
    }
}
