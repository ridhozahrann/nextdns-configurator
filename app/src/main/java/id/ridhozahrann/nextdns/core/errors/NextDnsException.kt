package id.ridhozahrann.nextdns.core.errors

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonPrimitive

class NextDnsException(
    val statusCode: Int? = null,
    val errorCode: String? = null,
    val detail: String? = null,
    val userMessage: String,
    cause: Throwable? = null,
) : Exception(userMessage, cause) {

    val isUnauthorized: Boolean
        get() = statusCode == 401 || statusCode == 403

    val isRateLimited: Boolean
        get() = statusCode == 429

    val isRetryable: Boolean
        get() = statusCode == 429 || statusCode == 502 || statusCode == 503 || statusCode == 504

    override fun toString(): String =
        "NextDnsException(statusCode=$statusCode, errorCode=$errorCode, userMessage=$userMessage)"

    companion object {
        private val lenientJson = Json { ignoreUnknownKeys = true }

        fun fromResponse(statusCode: Int, responseBody: String?): NextDnsException {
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
                                code = first["code"]?.jsonPrimitive?.content
                                detail = first["detail"]?.jsonPrimitive?.content
                            }
                        }
                        if (code == null) {
                            code = element["code"]?.jsonPrimitive?.content
                        }
                        if (detail == null) {
                            detail = element["message"]?.jsonPrimitive?.content
                        }
                    }
                }
            }

            return NextDnsException(
                statusCode = statusCode,
                errorCode = code,
                detail = detail,
                userMessage = mapStatusMessage(statusCode, code, detail),
            )
        }

        private fun mapStatusMessage(
            statusCode: Int,
            code: String?,
            detail: String?,
        ): String {
            if (code == "listLimitExceeded") {
                return "Batas maksimum 5.000 domain pada daftar telah tercapai."
            }
            if (code == "duplicate") {
                return "Item tersebut sudah terdaftar di profil NextDNS."
            }
            return when (statusCode) {
                200, 400 -> if (!detail.isNullOrBlank()) {
                    "Permintaan ditolak NextDNS ($detail). Periksa input Anda."
                } else {
                    "Data yang dikirim tidak valid. Periksa kembali format isian."
                }
                401 -> "API Key tidak valid atau sudah dicabut. Silakan periksa X-Api-Key Anda."
                403 -> "Akses ditolak. Pastikan API Key memiliki izin ke profil ini."
                404 -> "Profil atau setelan tidak ditemukan di NextDNS."
                429 -> "Terlalu banyak permintaan dalam waktu singkat. Tunggu beberapa detik lalu coba lagi."
                in 500..599 -> "Server NextDNS sedang mengalami gangguan sementara ($statusCode). Coba lagi sebentar."
                else -> "Gagal berkomunikasi dengan NextDNS (kode $statusCode)."
            }
        }
    }
}
