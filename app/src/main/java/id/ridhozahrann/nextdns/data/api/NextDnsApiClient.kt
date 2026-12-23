package id.ridhozahrann.nextdns.data.api

import id.ridhozahrann.nextdns.core.errors.NextDnsException
import id.ridhozahrann.nextdns.data.model.AnalyticsRange
import id.ridhozahrann.nextdns.data.model.AnalyticsStatusSummary
import id.ridhozahrann.nextdns.data.model.DetailedAnalytics
import id.ridhozahrann.nextdns.data.model.DnsConnectionTestResult
import id.ridhozahrann.nextdns.data.model.DnsRewrite
import id.ridhozahrann.nextdns.data.model.DomainListType
import id.ridhozahrann.nextdns.data.model.DomainRule
import id.ridhozahrann.nextdns.data.model.LogsPage
import id.ridhozahrann.nextdns.data.model.NextDnsProfile
import id.ridhozahrann.nextdns.data.model.ParentalControlConfig
import id.ridhozahrann.nextdns.data.model.PrivacyConfig
import id.ridhozahrann.nextdns.data.model.ProfileFullConfig
import id.ridhozahrann.nextdns.data.model.RecreationConfig
import id.ridhozahrann.nextdns.data.model.SecurityConfig
import id.ridhozahrann.nextdns.data.model.SettingsConfig
import id.ridhozahrann.nextdns.data.model.TopDomainStat
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject
import okhttp3.Call
import okhttp3.Callback
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.time.ZoneId
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

interface NextDnsRepository {
    suspend fun getProfiles(apiKey: String): List<NextDnsProfile>
    suspend fun getProfileFull(apiKey: String, profileId: String, locale: String? = null): ProfileFullConfig? = null
    suspend fun createProfile(apiKey: String, name: String): NextDnsProfile
    suspend fun renameProfile(apiKey: String, profileId: String, name: String)
    suspend fun deleteProfile(apiKey: String, profileId: String)

    suspend fun getSecurity(apiKey: String, profileId: String): SecurityConfig
    suspend fun patchSecurity(apiKey: String, profileId: String, updates: Map<String, Boolean>)
    suspend fun setTldBlocked(apiKey: String, profileId: String, tld: String, blocked: Boolean)

    suspend fun getPrivacy(apiKey: String, profileId: String): PrivacyConfig
    suspend fun patchPrivacy(apiKey: String, profileId: String, updates: Map<String, Boolean>)
    suspend fun setBlocklistEnabled(apiKey: String, profileId: String, blocklistId: String, enabled: Boolean)
    suspend fun setNativeTrackerEnabled(apiKey: String, profileId: String, nativeId: String, enabled: Boolean)

    suspend fun getParentalControl(apiKey: String, profileId: String): ParentalControlConfig
    suspend fun patchParentalControl(apiKey: String, profileId: String, updates: Map<String, Boolean>)
    suspend fun setParentalService(
        apiKey: String,
        profileId: String,
        serviceId: String,
        active: Boolean,
        recreation: Boolean = false,
    )
    suspend fun setParentalCategory(
        apiKey: String,
        profileId: String,
        categoryId: String,
        active: Boolean,
        recreation: Boolean = false,
    )
    suspend fun patchRecreation(apiKey: String, profileId: String, recreation: RecreationConfig)

    suspend fun getDomainList(apiKey: String, profileId: String, type: DomainListType): List<DomainRule>
    suspend fun addDomain(apiKey: String, profileId: String, type: DomainListType, domain: String)
    suspend fun patchDomainActive(apiKey: String, profileId: String, type: DomainListType, domain: String, active: Boolean)
    suspend fun deleteDomain(apiKey: String, profileId: String, type: DomainListType, domain: String)

    suspend fun getRewrites(apiKey: String, profileId: String): List<DnsRewrite> = emptyList()
    suspend fun addRewrite(apiKey: String, profileId: String, name: String, content: String): DnsRewrite =
        DnsRewrite(id = name, name = name, content = content)
    suspend fun deleteRewrite(apiKey: String, profileId: String, rewriteId: String) = Unit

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
        locale: String? = null,
    ): LogsPage

    suspend fun clearLogs(apiKey: String, profileId: String) = Unit

    suspend fun getAnalyticsSummary(
        apiKey: String,
        profileId: String,
        from: String? = null,
        device: String? = null,
        locale: String? = null,
    ): AnalyticsStatusSummary

    suspend fun getAnalyticsStatusSummary(
        apiKey: String,
        profileId: String,
        from: String? = null,
        device: String? = null,
        locale: String? = null,
    ): AnalyticsStatusSummary = getAnalyticsSummary(apiKey, profileId, from, device, locale)

    suspend fun getTopDomainsByReason(
        apiKey: String,
        profileId: String,
        reasonId: String,
        from: String? = "-7d",
        device: String? = null,
        limit: Int = 10,
        locale: String? = null,
    ): List<TopDomainStat>

    suspend fun getDetailedAnalytics(
        apiKey: String,
        profileId: String,
        range: AnalyticsRange,
        device: String? = null,
        locale: String? = null,
    ): DetailedAnalytics

    suspend fun testDnsConnection(): DnsConnectionTestResult =
        DnsConnectionTestResult(status = "unknown")
}

class NextDnsApiClient(
    private val baseUrl: String = "https://api.nextdns.io",
    private val testEndpointUrl: String = "https://test.nextdns.io",
    private val client: OkHttpClient = defaultOkHttpClient(),
) : NextDnsRepository {

    // OkHttp may retain custom headers across redirect origins. Authenticated requests
    // must stay at the configured API origin, including when a client is injected.
    private val authenticatedClient = client.newBuilder()
        .followRedirects(false)
        .followSslRedirects(false)
        .build()
    private val json = Json { ignoreUnknownKeys = true }
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    override suspend fun getProfiles(apiKey: String): List<NextDnsProfile> {
        val data = requireDataArray(executeJson(apiKey, "GET", "/profiles"))
        return data.mapNotNull { item ->
            (item as? JsonObject)?.let(NextDnsProfile::fromJsonObject)
        }.filter { it.id.isNotBlank() }
    }

    override suspend fun getProfileFull(
        apiKey: String,
        profileId: String,
        locale: String?,
    ): ProfileFullConfig? {
        val urlBuilder = "${baseUrl.trimEnd('/')}/profiles/${encodeSegment(profileId)}"
            .toHttpUrl()
            .newBuilder()
        if (!locale.isNullOrBlank()) {
            urlBuilder.addQueryParameter("locale", locale.trim())
        }
        val root = executeUrl(apiKey, "GET", urlBuilder.build().toString()) as? JsonObject ?: return null
        val data = (root["data"] as? JsonObject) ?: return null
        if (listOf("security", "privacy", "parentalControl", "settings").any { data[it] !is JsonObject } ||
            listOf("denylist", "allowlist").any { data[it] !is JsonArray } ||
            ("rewrites" in data && data["rewrites"] !is JsonArray)
        ) return null
        return ProfileFullConfig.fromJsonObject(data)
    }

    override suspend fun createProfile(apiKey: String, name: String): NextDnsProfile {
        val trimmed = name.trim()
        val body = buildJsonObject { put("name", trimmed) }
        val root = executeJson(apiKey, "POST", "/profiles", body, allowRetry = false) as? JsonObject
        val data = (root?.get("data") as? JsonObject) ?: root
        val id = (data?.get("id") as? JsonPrimitive)?.takeIf { it.isString }?.content?.trim().orEmpty()
        if (id.isEmpty()) {
            throw NextDnsException(
                userMessage = "Profil berhasil diminta, tetapi ID profil tidak dikembalikan oleh NextDNS.",
                userMessageEn = "Profile creation succeeded, but NextDNS did not return a profile ID.",
            )
        }
        val returnedName = (data?.get("name") as? JsonPrimitive)
            ?.takeIf { it.isString }
            ?.content
            ?.takeIf { it.isNotBlank() }
            ?: trimmed
        return NextDnsProfile(id = id, name = returnedName)
    }

    override suspend fun renameProfile(apiKey: String, profileId: String, name: String) {
        val body = buildJsonObject { put("name", name.trim()) }
        executeJson(apiKey, "PATCH", "/profiles/${encodeSegment(profileId)}", body)
    }

    override suspend fun deleteProfile(apiKey: String, profileId: String) {
        try {
            executeJson(apiKey, "DELETE", "/profiles/${encodeSegment(profileId)}")
        } catch (e: NextDnsException) {
            if (isNotFoundError(e)) return
            throw e
        }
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
        val supportedUpdates = updates.filterKeys { it !in SecurityConfig.RETIRED_TOGGLE_KEYS }
        if (supportedUpdates.isEmpty()) return
        val body = buildJsonObject {
            supportedUpdates.forEach { (k, v) -> put(k, v) }
        }
        executeJson(apiKey, "PATCH", "/profiles/${encodeSegment(profileId)}/security", body)
    }

    override suspend fun setTldBlocked(
        apiKey: String,
        profileId: String,
        tld: String,
        blocked: Boolean,
    ) {
        val normalized = tld.trim().lowercase(Locale.ROOT).removePrefix(".")
        if (normalized.isEmpty()) return
        val p = encodeSegment(profileId)
        val t = encodeSegment(normalized)
        if (blocked) {
            val body = buildJsonObject { put("id", normalized) }
            try {
                executeJson(apiKey, "POST", "/profiles/$p/security/tlds", body)
            } catch (e: NextDnsException) {
                if (isDuplicateError(e)) return
                throw e
            }
        } else {
            try {
                executeJson(apiKey, "DELETE", "/profiles/$p/security/tlds/$t")
            } catch (e: NextDnsException) {
                if (isNotFoundError(e)) return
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
                if (isDuplicateError(e)) return
                throw e
            }
        } else {
            try {
                executeJson(apiKey, "DELETE", "/profiles/$p/privacy/blocklists/$b")
            } catch (e: NextDnsException) {
                if (isNotFoundError(e)) return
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
                if (isDuplicateError(e)) return
                throw e
            }
        } else {
            try {
                executeJson(apiKey, "DELETE", "/profiles/$p/privacy/natives/$n")
            } catch (e: NextDnsException) {
                if (isNotFoundError(e)) return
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
        recreation: Boolean,
    ) {
        setParentalItem(apiKey, profileId, "services", serviceId, active, recreation)
    }

    override suspend fun setParentalCategory(
        apiKey: String,
        profileId: String,
        categoryId: String,
        active: Boolean,
        recreation: Boolean,
    ) {
        setParentalItem(apiKey, profileId, "categories", categoryId, active, recreation)
    }

    private suspend fun setParentalItem(
        apiKey: String,
        profileId: String,
        subPath: String,
        itemId: String,
        active: Boolean,
        recreation: Boolean,
    ) {
        val p = encodeSegment(profileId)
        val encodedItem = encodeSegment(itemId)
        if (active) {
            val postBody = buildJsonObject {
                put("id", itemId)
                put("active", true)
                put("recreation", recreation)
            }
            try {
                executeJson(apiKey, "POST", "/profiles/$p/parentalControl/$subPath", postBody)
            } catch (e: NextDnsException) {
                if (e.statusCode == 400 || isDuplicateError(e)) {
                    val patchBody = buildJsonObject {
                        put("active", true)
                        put("recreation", recreation)
                    }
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
                if (isNotFoundError(e)) return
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
                if (recreation.times.isEmpty()) {
                    putJsonObject("times") {}
                } else {
                    put("timezone", recreation.timezone)
                    putJsonObject("times") {
                        recreation.times.forEach { (day, window) ->
                            val normalized = window.normalizedForApi()
                            putJsonObject(day) {
                                put("start", normalized.start)
                                put("end", normalized.end)
                            }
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
        )
        val data = requireDataArray(root)
        return data.mapNotNull { item ->
            (item as? JsonObject)?.let(DomainRule::fromJsonObject)
        }.distinctBy { it.id.lowercase(Locale.ROOT) }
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
            if (isDuplicateError(e)) {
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
            if (isNotFoundError(e)) return
            throw e
        }
    }

    override suspend fun getRewrites(apiKey: String, profileId: String): List<DnsRewrite> {
        val root = executeJson(
            apiKey,
            "GET",
            "/profiles/${encodeSegment(profileId)}/rewrites",
        )
        val data = requireDataArray(root)
        return data.mapNotNull { item ->
            (item as? JsonObject)?.let(DnsRewrite::fromJsonObject)
        }
    }

    override suspend fun addRewrite(
        apiKey: String,
        profileId: String,
        name: String,
        content: String,
    ): DnsRewrite {
        val cleanName = name.trim()
        val cleanContent = content.trim()
        val body = buildJsonObject {
            put("name", cleanName)
            put("content", cleanContent)
        }
        val root = executeJson(
            apiKey,
            "POST",
            "/profiles/${encodeSegment(profileId)}/rewrites",
            body,
            allowRetry = false,
        ) as? JsonObject
        val data = (root?.get("data") as? JsonObject) ?: root
        val parsed = data?.let(DnsRewrite::fromJsonObject)
        val parsedId = (data?.get("id") as? JsonPrimitive)?.takeIf { it.isString }?.content?.trim()
            ?.takeIf { it.isNotEmpty() }
            ?: parsed?.id?.takeIf { it.isNotBlank() }
        if (parsedId.isNullOrBlank()) {
            throw NextDnsException(
                userMessage = "Aturan DNS rewrite dibuat, tetapi ID tidak dikembalikan oleh NextDNS.",
                userMessageEn = "DNS rewrite was requested, but NextDNS did not return a rewrite ID.",
            )
        }
        return DnsRewrite(
            id = parsedId,
            name = parsed?.name ?: cleanName,
            content = parsed?.content ?: cleanContent,
        )
    }

    override suspend fun deleteRewrite(
        apiKey: String,
        profileId: String,
        rewriteId: String,
    ) {
        try {
            executeJson(
                apiKey,
                "DELETE",
                "/profiles/${encodeSegment(profileId)}/rewrites/${encodeSegment(rewriteId)}",
            )
        } catch (e: NextDnsException) {
            if (isNotFoundError(e)) return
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
        val validLocation = location
            ?.trim()
            ?.lowercase(Locale.ROOT)
            ?.takeIf { it in VALID_LOG_LOCATIONS }
        if (retention == null && validLocation == null) return

        val body = buildJsonObject {
            retention?.let { put("retention", it) }
            validLocation?.let { put("location", it) }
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
        locale: String?,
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
            urlBuilder.addQueryParameter("device", device.trim())
        }
        if (!cursor.isNullOrBlank()) {
            urlBuilder.addQueryParameter("cursor", cursor)
        }
        if (!locale.isNullOrBlank()) {
            urlBuilder.addQueryParameter("locale", locale.trim())
        }

        val root = executeUrl(apiKey, "GET", urlBuilder.build().toString()) as? JsonObject
            ?: throw invalidResponse()
        requireDataArray(root)
        return LogsPage.fromJsonObject(root)
    }

    override suspend fun clearLogs(apiKey: String, profileId: String) {
        executeJson(apiKey, "DELETE", "/profiles/${encodeSegment(profileId)}/logs")
    }

    override suspend fun getAnalyticsSummary(
        apiKey: String,
        profileId: String,
        from: String?,
        device: String?,
        locale: String?,
    ): AnalyticsStatusSummary {
        val statusData = getAnalyticsStatusData(apiKey, profileId, from, device, locale)
        val topBlockedArray = runCatchingCancellable {
            val domainsUrl = buildAnalyticsUrl(
                profileId = profileId,
                endpoint = "domains",
                from = from,
                device = device,
                locale = locale,
                extra = mapOf("status" to "blocked", "limit" to "5"),
            )
            val domainsRoot = executeUrl(apiKey, "GET", domainsUrl) as? JsonObject
            domainsRoot?.get("data") as? JsonArray
        }.getOrNull()

        return AnalyticsStatusSummary.fromJsonArrays(
            statusArray = statusData,
            topBlockedArray = topBlockedArray,
        )
    }

    override suspend fun getAnalyticsStatusSummary(
        apiKey: String,
        profileId: String,
        from: String?,
        device: String?,
        locale: String?,
    ): AnalyticsStatusSummary =
        AnalyticsStatusSummary.fromJsonArrays(getAnalyticsStatusData(apiKey, profileId, from, device, locale))

    private suspend fun getAnalyticsStatusData(
        apiKey: String,
        profileId: String,
        from: String?,
        device: String?,
        locale: String?,
    ): JsonArray {
        val statusUrl = buildAnalyticsUrl(
            profileId = profileId,
            endpoint = "status",
            from = from,
            device = device,
            locale = locale,
        )
        return requireDataArray(executeUrl(apiKey, "GET", statusUrl))
    }

    override suspend fun getTopDomainsByReason(
        apiKey: String,
        profileId: String,
        reasonId: String,
        from: String?,
        device: String?,
        limit: Int,
        locale: String?,
    ): List<TopDomainStat> {
        val url = buildAnalyticsUrl(
            profileId = profileId,
            endpoint = "domains",
            from = from,
            device = device,
            locale = locale,
            extra = mapOf(
                "status" to "blocked",
                "reason" to reasonId,
                "limit" to limit.toString(),
            ),
        )
        val root = executeUrl(apiKey, "GET", url) as? JsonObject ?: return emptyList()
        return AnalyticsStatusSummary.parseTopDomains(root["data"] as? JsonArray)
    }

    override suspend fun getDetailedAnalytics(
        apiKey: String,
        profileId: String,
        range: AnalyticsRange,
        device: String?,
        locale: String?,
    ): DetailedAnalytics = coroutineScope {
        val from = range.apiFrom
        val timezoneId = runCatching { ZoneId.systemDefault().id }.getOrDefault("UTC")
        val sem = Semaphore(4)
        val summaryDeferred = async {
            sem.withPermit {
                runCatchingCancellable {
                    getAnalyticsSummary(apiKey, profileId, from = from, device = device, locale = locale)
                }
            }
        }
        val seriesDeferred = async {
            sem.withPermit {
                runCatchingCancellable {
                    val url = buildAnalyticsUrl(
                        profileId = profileId,
                        endpoint = "status;series",
                        from = from,
                        device = device,
                        locale = locale,
                        extra = mapOf(
                            "interval" to range.seriesInterval,
                            "alignment" to "clock",
                            "timezone" to timezoneId,
                            "partials" to "end",
                        ),
                    )
                    val root = executeUrl(apiKey, "GET", url) as? JsonObject
                    DetailedAnalytics.parseStatusSeries(root?.get("data") as? JsonArray)
                }
            }
        }
        val reasonsDeferred = async {
            sem.withPermit {
                runCatchingCancellable {
                    val url = buildAnalyticsUrl(
                        profileId = profileId,
                        endpoint = "reasons",
                        from = from,
                        device = device,
                        locale = locale,
                        extra = mapOf("limit" to "8"),
                    )
                    val root = executeUrl(apiKey, "GET", url) as? JsonObject
                    DetailedAnalytics.parseMetricItems(root?.get("data") as? JsonArray)
                }
            }
        }
        val devicesDeferred = async {
            sem.withPermit {
                runCatchingCancellable {
                    val url = buildAnalyticsUrl(
                        profileId = profileId,
                        endpoint = "devices",
                        from = from,
                        device = null,
                        locale = locale,
                        extra = mapOf("limit" to "8"),
                    )
                    val root = executeUrl(apiKey, "GET", url) as? JsonObject
                    DetailedAnalytics.parseMetricItems(root?.get("data") as? JsonArray)
                }
            }
        }
        val protocolsDeferred = async {
            sem.withPermit {
                runCatchingCancellable {
                    val url = buildAnalyticsUrl(
                        profileId = profileId,
                        endpoint = "protocols",
                        from = from,
                        device = device,
                        locale = locale,
                    )
                    val root = executeUrl(apiKey, "GET", url) as? JsonObject
                    DetailedAnalytics.parseMetricItems(
                        root?.get("data") as? JsonArray,
                        idKeys = listOf("protocol", "id", "name"),
                        nameKeys = listOf("protocol", "name", "id"),
                    )
                }
            }
        }
        val encryptionDeferred = async {
            sem.withPermit {
                runCatchingCancellable {
                    val url = buildAnalyticsUrl(
                        profileId = profileId,
                        endpoint = "encryption",
                        from = from,
                        device = device,
                        locale = locale,
                    )
                    val root = executeUrl(apiKey, "GET", url) as? JsonObject
                    DetailedAnalytics.parseBooleanSplit(root?.get("data") as? JsonArray, "encrypted")
                }
            }
        }
        val dnssecDeferred = async {
            sem.withPermit {
                runCatchingCancellable {
                    val url = buildAnalyticsUrl(
                        profileId = profileId,
                        endpoint = "dnssec",
                        from = from,
                        device = device,
                        locale = locale,
                    )
                    val root = executeUrl(apiKey, "GET", url) as? JsonObject
                    DetailedAnalytics.parseBooleanSplit(root?.get("data") as? JsonArray, "validated")
                }
            }
        }
        val gafamDeferred = async {
            sem.withPermit {
                runCatchingCancellable {
                    val url = buildAnalyticsUrl(
                        profileId = profileId,
                        endpoint = "destinations",
                        from = from,
                        device = device,
                        locale = locale,
                        extra = mapOf("type" to "gafam"),
                    )
                    val root = executeUrl(apiKey, "GET", url) as? JsonObject
                    DetailedAnalytics.parseMetricItems(
                        root?.get("data") as? JsonArray,
                        idKeys = listOf("company", "id", "name"),
                        nameKeys = listOf("company", "name", "id"),
                    )
                }
            }
        }

        val summaryRes = summaryDeferred.await()
        val seriesRes = seriesDeferred.await()
        val reasonsRes = reasonsDeferred.await()
        val devicesRes = devicesDeferred.await()
        val protocolsRes = protocolsDeferred.await()
        val encryptionRes = encryptionDeferred.await()
        val dnssecRes = dnssecDeferred.await()
        val gafamRes = gafamDeferred.await()

        val allResults = listOf(
            summaryRes,
            seriesRes,
            reasonsRes,
            devicesRes,
            protocolsRes,
            encryptionRes,
            dnssecRes,
            gafamRes,
        )
        val fatalAuth = allResults.firstNotNullOfOrNull { res ->
            (res.exceptionOrNull() as? NextDnsException)?.takeIf { it.isUnauthorized }
        }
        if (fatalAuth != null) {
            throw fatalAuth
        }
        if (allResults.all { it.isFailure }) {
            allResults.firstNotNullOfOrNull { it.exceptionOrNull() }?.let { throw it }
        }

        val (enc, unenc) = encryptionRes.getOrDefault(0L to 0L)
        val (dnssecOk, dnssecNo) = dnssecRes.getOrDefault(0L to 0L)

        DetailedAnalytics(
            range = range,
            summary = summaryRes.getOrDefault(AnalyticsStatusSummary.EMPTY),
            series = seriesRes.getOrDefault(emptyList()),
            topReasons = reasonsRes.getOrDefault(emptyList()),
            devices = devicesRes.getOrDefault(emptyList()),
            protocols = protocolsRes.getOrDefault(emptyList()),
            encryptedQueries = enc,
            unencryptedQueries = unenc,
            dnssecValidatedQueries = dnssecOk,
            dnssecNotValidatedQueries = dnssecNo,
            gafamDestinations = gafamRes.getOrDefault(emptyList()),
        )
    }

    override suspend fun testDnsConnection(): DnsConnectionTestResult = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url(testEndpointUrl)
            .header("Accept", "application/json")
            .header("Cache-Control", "no-cache")
            .get()
            .build()
        try {
            client.newCall(request).await().use { response ->
                val rawBody = response.body?.string().orEmpty()
                if (response.code !in 200..299 || rawBody.isBlank()) {
                    throw NextDnsException(
                        statusCode = response.code,
                        userMessage = "Gagal memeriksa status koneksi DNS (HTTP ${response.code}).",
                        userMessageEn = "Failed to check DNS connection status (HTTP ${response.code}).",
                    )
                }
                val parsed = runCatching {
                    json.parseToJsonElement(rawBody) as? JsonObject
                }.getOrNull() ?: throw NextDnsException(
                    statusCode = response.code,
                    userMessage = "Respons test.nextdns.io tidak dapat dibaca.",
                    userMessageEn = "Could not parse test.nextdns.io response.",
                )
                DnsConnectionTestResult.fromJsonObject(parsed)
            }
        } catch (e: NextDnsException) {
            throw e
        } catch (e: SocketTimeoutException) {
            throw NextDnsException(
                userMessage = "Pemeriksaan koneksi DNS habis waktu. Periksa internet Anda.",
                userMessageEn = "DNS connection check timed out. Check your internet connection.",
                cause = e,
            )
        } catch (e: IOException) {
            throw NextDnsException(
                userMessage = "Tidak dapat menjangkau test.nextdns.io. Periksa internet Anda.",
                userMessageEn = "Could not reach test.nextdns.io. Check your internet connection.",
                cause = e,
            )
        }
    }

    private fun buildAnalyticsUrl(
        profileId: String,
        endpoint: String,
        from: String? = null,
        device: String? = null,
        locale: String? = null,
        extra: Map<String, String> = emptyMap(),
    ): String {
        val builder = "${baseUrl.trimEnd('/')}/profiles/${encodeSegment(profileId)}/analytics/$endpoint"
            .toHttpUrl()
            .newBuilder()
        if (!from.isNullOrBlank()) {
            builder.addQueryParameter("from", from)
        }
        if (!device.isNullOrBlank()) {
            builder.addQueryParameter("device", device)
        }
        if (!locale.isNullOrBlank()) {
            builder.addQueryParameter("locale", locale.trim())
        }
        extra.forEach { (k, v) -> builder.addQueryParameter(k, v) }
        return builder.build().toString()
    }

    private fun isDuplicateError(e: NextDnsException): Boolean =
        e.errorCode.equals("duplicate", ignoreCase = true)

    private fun isNotFoundError(e: NextDnsException): Boolean =
        e.statusCode == 404 || e.errorCode.equals("notFound", ignoreCase = true)

    private suspend inline fun <T> runCatchingCancellable(block: () -> T): Result<T> = try {
        Result.success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (t: Throwable) {
        Result.failure(t)
    }

    private suspend fun executeDataObject(
        apiKey: String,
        method: String,
        path: String,
    ): JsonObject {
        val root = executeJson(apiKey, method, path) as? JsonObject ?: throw invalidResponse()
        return if ("data" in root) root["data"] as? JsonObject ?: throw invalidResponse() else root
    }

    private fun requireDataArray(root: JsonElement?): JsonArray =
        (root as? JsonObject)?.get("data") as? JsonArray ?: throw invalidResponse()

    private fun invalidResponse() = NextDnsException(
        userMessage = "Respons dari NextDNS tidak lengkap. Coba lagi.",
        userMessageEn = "Incomplete response from NextDNS. Try again.",
    )

    private suspend fun executeJson(
        apiKey: String,
        method: String,
        path: String,
        body: JsonObject? = null,
        allowRetry: Boolean = true,
    ): JsonElement? {
        val normalizedBase = baseUrl.trimEnd('/')
        val normalizedPath = if (path.startsWith("/")) path else "/$path"
        return executeUrl(apiKey, method, "$normalizedBase$normalizedPath", body, allowRetry = allowRetry)
    }

    private suspend fun executeUrl(
        apiKey: String,
        method: String,
        fullUrl: String,
        body: JsonObject? = null,
        allowRetry: Boolean = true,
    ): JsonElement? = withContext(Dispatchers.IO) {
        val maxAttempts = if (allowRetry) 3 else 1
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
                authenticatedClient.newCall(requestBuilder.build()).await().use { response ->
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
                                userMessageEn = "Unable to parse response from NextDNS.",
                                cause = it,
                            )
                        }
                        // NextDNS REST API can report user/validation errors inside HTTP 200 OK `{"errors":[...]}`.
                        val errorsArr = (parsed as? JsonObject)?.get("errors") as? JsonArray
                        if (errorsArr != null && errorsArr.isNotEmpty()) {
                            throw NextDnsException.fromResponse(statusCode, rawBody)
                        }
                        return@withContext parsed
                    }

                    val retryAfterHeader = response.header("Retry-After")?.trim()?.toLongOrNull()
                    val err = NextDnsException.fromResponse(statusCode, rawBody, retryAfterHeader)
                    lastException = err
                    val canAutoRetry = err.isRetryable &&
                        attempt < maxAttempts &&
                        (retryAfterHeader == null || retryAfterHeader in 0..10)
                    if (canAutoRetry) {
                        retryDelayMs = if (retryAfterHeader != null && retryAfterHeader in 0..10) {
                            retryAfterHeader * 1000L
                        } else {
                            800L * attempt
                        }
                    } else {
                        throw err
                    }
                }
                val waitMs = retryDelayMs
                if (waitMs != null) {
                    delay(waitMs)
                    continue
                }
            } catch (e: NextDnsException) {
                throw e
            } catch (e: SocketTimeoutException) {
                val err = NextDnsException(
                    userMessage = "Koneksi ke NextDNS habis waktu. Periksa internet Anda dan coba lagi.",
                    userMessageEn = "Connection to NextDNS timed out. Check your internet and try again.",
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
                    userMessageEn = "Could not reach NextDNS servers. Check your internet connection.",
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

        throw lastException ?: NextDnsException(
            userMessage = "Terjadi kesalahan tak terduga.",
            userMessageEn = "An unexpected error occurred.",
        )
    }

    private suspend fun Call.await(): Response = suspendCancellableCoroutine { cont ->
        cont.invokeOnCancellation {
            runCatching { cancel() }
        }
        enqueue(
            object : Callback {
                override fun onFailure(call: Call, e: IOException) {
                    if (!cont.isCancelled) {
                        cont.resumeWithException(e)
                    }
                }

                override fun onResponse(call: Call, response: Response) {
                    if (cont.isCancelled) {
                        response.close()
                    } else {
                        cont.resume(response)
                    }
                }
            },
        )
    }

    private fun encodeSegment(value: String): String =
        URLEncoder.encode(value, StandardCharsets.UTF_8.toString()).replace("+", "%20")

    companion object {
        val VALID_LOG_LOCATIONS = setOf("us", "eu", "ch")

        fun defaultOkHttpClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
            .build()
    }
}
