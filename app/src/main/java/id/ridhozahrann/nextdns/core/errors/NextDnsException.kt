package id.ridhozahrann.nextdns.core.errors

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonPrimitive

class NextDnsException(
    val statusCode: Int? = null,
    val errorCode: String? = null,
    val detail: String? = null,
    val userMessage: String,
    val userMessageEn: String = userMessage,
    val retryAfterSeconds: Long? = null,
    cause: Throwable? = null,
) : Exception(userMessage, cause) {

    val isUnauthorized: Boolean
        get() = statusCode == 401 ||
            (statusCode == 403 && !errorCode.equals("insufficientRole", ignoreCase = true))

    val isRateLimited: Boolean
        get() = statusCode == 429

    val isRetryable: Boolean
        get() = statusCode == 429 || statusCode == 502 || statusCode == 503 || statusCode == 504

    fun localizedMessage(isEnglish: Boolean): String = if (isEnglish) userMessageEn else userMessage

    override fun toString(): String =
        "NextDnsException(statusCode=$statusCode, errorCode=$errorCode, userMessage=$userMessage)"

    companion object {
        private val lenientJson = Json { ignoreUnknownKeys = true }

        fun fromResponse(
            statusCode: Int,
            responseBody: String?,
            retryAfterSeconds: Long? = null,
        ): NextDnsException {
            var code: String? = null
            var detail: String? = null

            if (!responseBody.isNullOrBlank()) {
                runCatching {
                    val element = lenientJson.parseToJsonElement(responseBody)
                    if (element is JsonObject) {
                        val errors = element["errors"]
                        if (errors is JsonArray && errors.isNotEmpty()) {
                            val first = errors.firstOrNull() as? JsonObject
                            if (first != null) {
                                code = (first["code"] as? JsonPrimitive)?.takeIf { it.isString }?.content
                                detail = (first["detail"] as? JsonPrimitive)?.takeIf { it.isString }?.content
                                if (detail.isNullOrBlank()) {
                                    val source = first["source"] as? JsonObject
                                    detail = (source?.get("parameter") as? JsonPrimitive)?.takeIf { it.isString }?.content
                                        ?: (source?.get("pointer") as? JsonPrimitive)?.takeIf { it.isString }?.content
                                }
                            }
                        }
                        if (code == null) {
                            code = (element["code"] as? JsonPrimitive)?.takeIf { it.isString }?.content
                        }
                        if (detail == null) {
                            detail = (element["message"] as? JsonPrimitive)?.takeIf { it.isString }?.content
                        }
                    }
                }
            }

            return NextDnsException(
                statusCode = statusCode,
                errorCode = code,
                detail = detail,
                userMessage = mapStatusMessage(statusCode, code, detail, retryAfterSeconds, isEnglish = false),
                userMessageEn = mapStatusMessage(statusCode, code, detail, retryAfterSeconds, isEnglish = true),
                retryAfterSeconds = retryAfterSeconds,
            )
        }

        private fun mapStatusMessage(
            statusCode: Int,
            code: String?,
            detail: String?,
            retryAfterSeconds: Long?,
            isEnglish: Boolean,
        ): String {
            when (code) {
                "listLimitExceeded" -> return if (isEnglish) {
                    "Maximum limit of 5,000 domains in this list has been reached."
                } else {
                    "Batas maksimum 5.000 domain pada daftar telah tercapai."
                }
                "duplicate" -> return if (isEnglish) {
                    "This entry already exists on NextDNS."
                } else {
                    "Data tersebut sudah ada di NextDNS."
                }
                "notFound" -> return if (isEnglish) {
                    "Profile or setting was not found on NextDNS."
                } else {
                    "Profil atau setelan tidak ditemukan di NextDNS."
                }
                "authRequired" -> return if (isEnglish) {
                    "Invalid or revoked API key. Please check your X-Api-Key."
                } else {
                    "API Key tidak valid atau sudah dicabut. Silakan periksa X-Api-Key Anda."
                }
                "insufficientRole" -> return if (isEnglish) {
                    "Your role on this profile does not allow this action."
                } else {
                    "Peran Anda pada profil ini tidak mengizinkan tindakan tersebut."
                }
                "contentTooLarge" -> return if (isEnglish) {
                    "Request exceeds NextDNS's 1 MiB payload limit."
                } else {
                    "Ukuran permintaan melebihi batas 1 MiB dari NextDNS."
                }
                "conflictingCsamValues" -> return if (isEnglish) {
                    "Conflicting CSAM values in the request."
                } else {
                    "Nilai CSAM pada permintaan saling bertentangan."
                }
                "conflictingTldValues" -> return if (isEnglish) {
                    "Conflicting TLD values between denylist and legacy TLDs."
                } else {
                    "Daftar TLD bertentangan dengan isi Denylist."
                }
                "conflict" -> return if (isEnglish) {
                    "Request conflicts with the current profile state on NextDNS."
                } else {
                    "Permintaan bentrok dengan kondisi profil saat ini di NextDNS."
                }
                "rateLimit" -> return rateLimitMessage(retryAfterSeconds, isEnglish)
                "timeout" -> return if (isEnglish) {
                    "NextDNS timed out before sending a response. Please try again."
                } else {
                    "Server NextDNS kehabisan waktu merespons (504). Silakan coba lagi."
                }
                "ipv4Only" -> return if (isEnglish) {
                    "This action must be performed over an IPv4 connection."
                } else {
                    "Tindakan ini hanya dapat dilakukan melalui koneksi IPv4."
                }
                "different" -> return if (isEnglish) {
                    "Hostname IP address does not match your current public IPv4."
                } else {
                    "Alamat IP hostname tidak cocok dengan IPv4 publik Anda saat ini."
                }
                "invalid" -> return if (!detail.isNullOrBlank()) {
                    if (isEnglish) "Invalid value ($detail). Check your input."
                    else "Nilai tidak valid ($detail). Periksa kembali isian Anda."
                } else {
                    if (isEnglish) "Invalid request value. Check your input."
                    else "Format data yang dikirim tidak valid. Periksa kembali isian Anda."
                }
            }
            return when (statusCode) {
                200, 400 -> if (!detail.isNullOrBlank()) {
                    if (isEnglish) "Invalid request ($detail). Check your input."
                    else "Permintaan tidak valid ($detail). Periksa input Anda."
                } else {
                    if (isEnglish) "Invalid request payload. Check your input."
                    else "Data yang dikirim tidak valid. Periksa kembali format isian."
                }
                401 -> if (isEnglish) {
                    "Invalid or revoked API key. Please check your X-Api-Key."
                } else {
                    "API Key tidak valid atau sudah dicabut. Silakan periksa X-Api-Key Anda."
                }
                403 -> if (isEnglish) {
                    "Access denied. Make sure this API key can access the profile."
                } else {
                    "Akses ditolak. Pastikan API Key memiliki izin ke profil ini."
                }
                404 -> if (isEnglish) {
                    "Profile or setting was not found on NextDNS."
                } else {
                    "Profil atau setelan tidak ditemukan di NextDNS."
                }
                409 -> if (isEnglish) {
                    "Request conflicts with the current profile state on NextDNS."
                } else {
                    "Permintaan bentrok dengan kondisi profil saat ini di NextDNS."
                }
                413 -> if (isEnglish) {
                    "Request exceeds NextDNS's 1 MiB payload limit."
                } else {
                    "Ukuran permintaan melebihi batas 1 MiB dari NextDNS."
                }
                429 -> rateLimitMessage(retryAfterSeconds, isEnglish)
                in 500..599 -> if (isEnglish) {
                    "NextDNS servers are temporarily unavailable ($statusCode). Try again shortly."
                } else {
                    "Server NextDNS sedang mengalami gangguan sementara ($statusCode). Coba lagi sebentar."
                }
                else -> if (isEnglish) {
                    "Failed to communicate with NextDNS (HTTP $statusCode)."
                } else {
                    "Gagal berkomunikasi dengan NextDNS (kode $statusCode)."
                }
            }
        }

        private fun rateLimitMessage(retryAfterSeconds: Long?, isEnglish: Boolean): String {
            return if (retryAfterSeconds != null && retryAfterSeconds > 0L) {
                if (isEnglish) {
                    "NextDNS rate limit reached. Please try again in ${retryAfterSeconds}s."
                } else {
                    "NextDNS membatasi permintaan sementara. Coba lagi dalam $retryAfterSeconds detik."
                }
            } else {
                if (isEnglish) {
                    "Too many requests. Wait a few seconds and try again."
                } else {
                    "Terlalu banyak permintaan dalam waktu singkat. Tunggu beberapa detik lalu coba lagi."
                }
            }
        }
    }
}
