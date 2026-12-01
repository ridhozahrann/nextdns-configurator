package id.ridhozahrann.nextdns.core.util

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val camelBoundaryRegex = Regex("([a-z0-9])([A-Z])")
private val acronymBoundaryRegex = Regex("([A-Z]+)([A-Z][a-z])")
private val whitespaceRegex = Regex("\\s+")
private val labelRegex = Regex("^[a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?$")
private val digitsOnlyRegex = Regex("^\\d+$")
private val logTimeFormatter = DateTimeFormatter.ofPattern("dd MMM HH:mm:ss", Locale("id", "ID"))

/**
 * Formats unknown API keys (camelCase, snake_case, dotted) into readable titles.
 * Example: `newSecurityToggle` -> `New Security Toggle`
 */
fun formatUnknownApiKey(rawKey: String): String {
    val trimmed = rawKey.trim()
    if (trimmed.isEmpty()) return "Fitur Baru"

    val normalized = trimmed
        .replace('.', ' ')
        .replace('_', ' ')
        .replace('-', ' ')
        .replace(camelBoundaryRegex, "$1 $2")
        .replace(acronymBoundaryRegex, "$1 $2")

    val formatted = normalized
        .split(whitespaceRegex)
        .filter { it.isNotEmpty() }
        .joinToString(" ") { word ->
            if (word.length <= 3 && word == word.uppercase(Locale.ROOT)) {
                word
            } else {
                word.lowercase(Locale.ROOT).replaceFirstChar {
                    it.titlecase(Locale.ROOT)
                }
            }
        }

    return formatted.ifEmpty { rawKey }
}

/**
 * Cleans domain input (trims whitespace, removes accidental scheme/path/trailing dot).
 */
fun normalizeDomainInput(input: String): String {
    var value = input.trim().lowercase(Locale.ROOT)
    if (value.startsWith("https://")) {
        value = value.removePrefix("https://")
    } else if (value.startsWith("http://")) {
        value = value.removePrefix("http://")
    }
    val slashIdx = value.indexOf('/')
    if (slashIdx != -1) {
        value = value.substring(0, slashIdx)
    }
    if (value.endsWith('.')) {
        value = value.dropLast(1)
    }
    return value
}

/**
 * Validates domain format for Denylist / Allowlist.
 * Returns an Indonesian error message if invalid, or `null` when valid.
 */
fun validateDomain(input: String): String? {
    val domain = normalizeDomainInput(input)
    if (domain.isEmpty()) {
        return "Nama domain tidak boleh kosong."
    }
    if (domain.length > 253) {
        return "Nama domain terlalu panjang (maksimal 253 karakter)."
    }
    if (domain.contains(' ')) {
        return "Nama domain tidak boleh mengandung spasi."
    }
    val checkTarget = if (domain.startsWith("*.")) domain.removePrefix("*.") else domain
    if (!checkTarget.contains('.')) {
        return "Masukkan domain lengkap, misalnya example.com."
    }
    val labels = checkTarget.split('.')
    for (label in labels) {
        if (label.isEmpty() || !labelRegex.matches(label)) {
            return "Format domain tidak valid (contoh valid: ads.example.com)."
        }
    }
    val tld = labels.last()
    if (tld.length < 2 || digitsOnlyRegex.matches(tld)) {
        return "Akhiran domain (TLD) tidak valid."
    }
    return null
}

fun formatRetentionLabel(seconds: Int?): String = when (seconds) {
    3600 -> "1 Jam"
    21600 -> "6 Jam"
    86400 -> "1 Hari (24 Jam)"
    604800 -> "7 Hari"
    2592000 -> "30 Hari"
    7776000 -> "90 Hari (3 Bulan)"
    31536000 -> "1 Tahun"
    63072000 -> "2 Tahun"
    null -> "Bawaan"
    else -> "${(seconds / 86400.0).toInt().coerceAtLeast(1)} Hari"
}

fun formatLocationLabel(location: String?): String = when (location?.lowercase(Locale.ROOT)) {
    "ch" -> "Swiss (CH)"
    "eu" -> "Eropa (EU)"
    "gb" -> "Inggris (GB)"
    "us" -> "Amerika Serikat (US)"
    null, "" -> "Bawaan (Global/AS)"
    else -> location.uppercase(Locale.ROOT)
}

fun formatLogTimestamp(isoTimestamp: String?): String {
    if (isoTimestamp.isNullOrBlank()) return "-"
    return runCatching {
        val instant = Instant.parse(isoTimestamp)
        logTimeFormatter.format(instant.atZone(ZoneId.systemDefault()))
    }.getOrDefault(isoTimestamp)
}

fun formatRelativeSyncTime(
    epochMillis: Long?,
    nowMillis: Long = System.currentTimeMillis(),
): String {
    if (epochMillis == null || epochMillis <= 0L) return "Belum pernah sinkron"
    val diffSec = ((nowMillis - epochMillis) / 1000L).coerceAtLeast(0L)
    return when {
        diffSec < 60L -> "Baru saja"
        diffSec < 3600L -> "${diffSec / 60L} mnt lalu"
        diffSec < 86_400L -> "${diffSec / 3600L} jam lalu"
        else -> {
            runCatching {
                val instant = Instant.ofEpochMilli(epochMillis)
                DateTimeFormatter.ofPattern("dd MMM HH:mm", Locale("id", "ID"))
                    .format(instant.atZone(ZoneId.systemDefault()))
            }.getOrDefault("${diffSec / 86_400L} hari lalu")
        }
    }
}

private val dotIllegalCharsRegex = Regex("[^a-zA-Z0-9 -]")
private val multiSpaceRegex = Regex("\\s+")
private val excessiveHyphensRegex = Regex("-{3,}")

/**
 * Formats an Android Private DNS (DNS-over-TLS) hostname according to NextDNS rules:
 * - Allowed characters: a-z, A-Z, 0-9, and `-`
 * - Spaces are encoded as `--` (e.g. "Pixel 8" -> "Pixel--8-<id>.dns.nextdns.io")
 * - Label length stays within DNS 63-char limit.
 */
fun buildPrivateDnsHostname(profileId: String, deviceName: String?): String {
    val cleanId = profileId.trim()
    if (cleanId.isEmpty()) return ""
    val raw = deviceName?.trim().orEmpty()
    if (raw.isEmpty()) return "$cleanId.dns.nextdns.io"

    val sanitized = raw
        .replace(dotIllegalCharsRegex, "")
        .replace(multiSpaceRegex, "--")
        .replace(excessiveHyphensRegex, "--")
        .trim('-')

    if (sanitized.isEmpty()) return "$cleanId.dns.nextdns.io"
    val maxPrefixLen = (63 - 1 - cleanId.length).coerceAtLeast(1)
    val prefix = sanitized.take(maxPrefixLen).trimEnd('-')
    if (prefix.isEmpty()) return "$cleanId.dns.nextdns.io"
    return "$prefix-$cleanId.dns.nextdns.io"
}

/**
 * Formats a NextDNS DNS-over-HTTPS URL with optional URL-encoded device name.
 */
fun buildDohUrl(profileId: String, deviceName: String?): String {
    val cleanId = profileId.trim()
    if (cleanId.isEmpty()) return ""
    val raw = deviceName?.trim().orEmpty()
    if (raw.isEmpty()) return "https://dns.nextdns.io/$cleanId"
    val encoded = java.net.URLEncoder.encode(raw, "UTF-8").replace("+", "%20")
    return "https://dns.nextdns.io/$cleanId/$encoded"
}

fun formatCompactCount(value: Long): String {
    val abs = kotlin.math.abs(value)
    return when {
        abs >= 1_000_000L -> String.format(Locale.US, "%.1fjt", value / 1_000_000.0)
        abs >= 10_000L -> String.format(Locale.US, "%.1frb", value / 1_000.0)
        abs >= 1_000L -> String.format(Locale("id", "ID"), "%,d", value)
        else -> value.toString()
    }
}
