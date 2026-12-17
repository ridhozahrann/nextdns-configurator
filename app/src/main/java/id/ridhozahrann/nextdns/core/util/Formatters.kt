package id.ridhozahrann.nextdns.core.util

import java.net.IDN
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val camelBoundaryRegex = Regex("([a-z0-9])([A-Z])")
private val acronymBoundaryRegex = Regex("([A-Z]+)([A-Z][a-z])")
private val whitespaceRegex = Regex("\\s+")
private val labelRegex = Regex("^[a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?$")
private val nonTldLabelRegex = Regex("^[a-z0-9_](?:[a-z0-9_-]{0,61}[a-z0-9_])?$")
private val digitsOnlyRegex = Regex("^\\d+$")
private val ipv4Regex = Regex("^(\\d{1,3})\\.(\\d{1,3})\\.(\\d{1,3})\\.(\\d{1,3})$")
private val ipv6CharsRegex = Regex("^[0-9a-fA-F:]+$")
private val bulkSplitRegex = Regex("[\\s,;]+")
private val allowedDnsDeviceCharsRegex = Regex("[^A-Za-z0-9-]")
private val urlTokenRegex = Regex("https?://[^\\s<>\"'()]+", RegexOption.IGNORE_CASE)
private val logTimeFormatterId = DateTimeFormatter.ofPattern("dd MMM HH:mm:ss", Locale.forLanguageTag("id-ID"))
private val logTimeFormatterEn = DateTimeFormatter.ofPattern("MMM dd HH:mm:ss", Locale.ENGLISH)
private val clockTimeFormatter = DateTimeFormatter.ofPattern("HH:mm", Locale.ROOT)

/**
 * Formats unknown API keys (camelCase, snake_case, dotted) into readable titles.
 * Example: `newSecurityToggle` -> `New Security Toggle`
 */
fun formatUnknownApiKey(rawKey: String): String {
    val trimmed = rawKey.trim()
    if (trimmed.isEmpty()) return "New Feature"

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
 * Returns true when raw user input starts with a `*.` wildcard prefix that will be stripped automatically.
 */
fun hasLeadingWildcard(input: String): Boolean {
    var value = input.trim().lowercase(Locale.ROOT)
    if (value.startsWith("https://")) {
        value = value.removePrefix("https://")
    } else if (value.startsWith("http://")) {
        value = value.removePrefix("http://")
    }
    return value.startsWith("*.")
}

/**
 * Cleans domain input per official NextDNS domain-list rules:
 * trims whitespace, removes scheme/path/query/port, strips leading `*.` wildcards and dots,
 * and converts IDNs to Punycode ASCII lowercase.
 */
fun normalizeDomainInput(input: String): String {
    var value = input.trim().lowercase(Locale.ROOT)
    if (value.startsWith("https://")) {
        value = value.removePrefix("https://")
    } else if (value.startsWith("http://")) {
        value = value.removePrefix("http://")
    }
    val cutIdx = value.indexOfAny(charArrayOf('/', '?', '#', ':'))
    if (cutIdx != -1) {
        value = value.substring(0, cutIdx)
    }
    if (value.startsWith("*.")) {
        value = value.removePrefix("*.")
    }
    value = value.trim('.')
    if (value.isNotEmpty() && value.any { it.code > 127 }) {
        value = runCatching {
            IDN.toASCII(value, IDN.ALLOW_UNASSIGNED).lowercase(Locale.ROOT)
        }.getOrDefault(value)
    }
    return value
}

/**
 * Extracts the first valid domain or URL host from shared text (e.g. a browser share sheet).
 */
fun extractDomainFromSharedText(rawText: String?): String? {
    val text = rawText?.trim().orEmpty()
    if (text.isEmpty()) return null
    for (match in urlTokenRegex.findAll(text)) {
        val candidate = normalizeDomainInput(match.value.trimEnd('.', ',', ';', ')', ']', '!'))
        if (candidate.contains('.') && validateDomain(candidate, isEnglish = true) == null) {
            return candidate
        }
    }
    for (token in text.split(whitespaceRegex)) {
        val cleaned = token.trim().trim('"', '\'', '<', '>', '(', ')', '[', ']', '.', ',', ';', '!')
        if (!cleaned.contains('.')) continue
        val candidate = normalizeDomainInput(cleaned)
        if (candidate.contains('.') && validateDomain(candidate, isEnglish = true) == null) {
            return candidate
        }
    }
    return null
}

/**
 * Validates domain format for Denylist / Allowlist.
 * NextDNS matches subdomains automatically, and Denylist additionally accepts bare TLDs (e.g. `zip`).
 * Non-TLD labels also permit underscores used by DNS service/verification records (e.g. `_dmarc.example.com`).
 * Returns a localized error message if invalid, or `null` when valid.
 */
fun validateDomain(
    input: String,
    isEnglish: Boolean = false,
    allowBareTld: Boolean = false,
): String? {
    val trimmedRaw = input.trim()
    if (trimmedRaw.contains('@') && !trimmedRaw.startsWith("http://") && !trimmedRaw.startsWith("https://")) {
        return if (isEnglish) {
            "Enter a domain name, not an email address."
        } else {
            "Masukkan nama domain, bukan alamat email."
        }
    }
    val domain = normalizeDomainInput(input)
    if (domain.isEmpty()) {
        return if (isEnglish) "Domain name cannot be empty." else "Nama domain tidak boleh kosong."
    }
    if (domain.length > 253) {
        return if (isEnglish) {
            "Domain name is too long (maximum 253 characters)."
        } else {
            "Nama domain terlalu panjang (maksimal 253 karakter)."
        }
    }
    if (domain.contains(' ')) {
        return if (isEnglish) {
            "Domain name cannot contain spaces."
        } else {
            "Nama domain tidak boleh mengandung spasi."
        }
    }
    if (!domain.contains('.')) {
        if (allowBareTld &&
            domain.length in 2..63 &&
            labelRegex.matches(domain) &&
            !digitsOnlyRegex.matches(domain)
        ) {
            return null
        }
        return if (isEnglish) {
            "Enter a full domain, for example example.com."
        } else {
            "Masukkan domain lengkap, misalnya example.com."
        }
    }
    val labels = domain.split('.')
    for (i in 0 until labels.lastIndex) {
        val label = labels[i]
        if (label.isEmpty() || !nonTldLabelRegex.matches(label)) {
            return if (isEnglish) {
                "Invalid domain format (example: ads.example.com)."
            } else {
                "Format domain tidak valid (contoh valid: ads.example.com)."
            }
        }
    }
    val tld = labels.last()
    if (tld.length < 2 || !labelRegex.matches(tld) || digitsOnlyRegex.matches(tld)) {
        return if (isEnglish) "Invalid domain extension (TLD)." else "Akhiran domain (TLD) tidak valid."
    }
    return null
}

/**
 * Parses multi-line / comma- / whitespace-separated domain text into normalized,
 * case-insensitively deduplicated domains, stripping `#` inline comments.
 */
fun parseBulkDomains(rawInput: String): List<String> {
    if (rawInput.isBlank()) return emptyList()
    return rawInput
        .lineSequence()
        .map { line -> line.substringBefore('#') }
        .flatMap { line -> line.splitToSequence(bulkSplitRegex) }
        .map { token -> normalizeDomainInput(token) }
        .filter { it.isNotEmpty() }
        .distinctBy { it.lowercase(Locale.ROOT) }
        .toList()
}

/**
 * Validates a DNS rewrite target (`content`): accepts IPv4, IPv6, or a valid target hostname/domain.
 * Returns a localized error message if invalid, or `null` when valid.
 */
fun validateRewriteTarget(
    input: String,
    isEnglish: Boolean = false,
): String? {
    val trimmed = input.trim()
    if (trimmed.isEmpty()) {
        return if (isEnglish) "Target IP or domain cannot be empty." else "IP atau domain tujuan tidak boleh kosong."
    }
    if (trimmed.any { it.isWhitespace() }) {
        return if (isEnglish) "Target cannot contain spaces." else "Tujuan tidak boleh mengandung spasi."
    }
    val ipv4Match = ipv4Regex.matchEntire(trimmed)
    if (ipv4Match != null) {
        val allOctetsValid = ipv4Match.groupValues.drop(1).all { part ->
            val n = part.toIntOrNull()
            n != null && n in 0..255 && (part.length == 1 || !part.startsWith("0"))
        }
        if (allOctetsValid) return null
        return if (isEnglish) "Invalid IPv4 address." else "Alamat IPv4 tidak valid."
    }
    if (':' in trimmed) {
        if (isValidIpv6Literal(trimmed)) return null
        return if (isEnglish) "Invalid IPv6 address." else "Alamat IPv6 tidak valid."
    }
    val domainErr = validateDomain(trimmed, isEnglish = isEnglish, allowBareTld = false)
    if (domainErr == null) return null
    return if (isEnglish) {
        "Enter a valid IPv4, IPv6, or target domain (e.g. 192.168.1.10)."
    } else {
        "Masukkan IPv4, IPv6, atau domain tujuan yang valid (mis. 192.168.1.10)."
    }
}

private fun isValidIpv6Literal(value: String): Boolean {
    if (!ipv6CharsRegex.matches(value)) return false
    if (value.count { it == ':' } < 2) return false
    if (":::" in value) return false
    val doubleColonCount = value.windowed(2).count { it == "::" }
    if (doubleColonCount > 1) return false
    val groups = value.split(':')
    if (doubleColonCount == 0 && groups.size != 8) return false
    if (doubleColonCount == 1 && groups.size > 8) return false
    return groups.all { it.length <= 4 }
}

/**
 * Encodes a human-friendly device name for NextDNS DoT / Private DNS hostnames:
 * spaces become `--`, disallowed characters are stripped, and total DNS label length is capped at 63 chars.
 */
fun sanitizePrivateDnsDeviceName(rawName: String, profileIdLength: Int = 6): String {
    val trimmed = rawName.trim()
    if (trimmed.isEmpty()) return ""
    val encoded = trimmed
        .replace(whitespaceRegex, "--")
        .replace(allowedDnsDeviceCharsRegex, "")
        .trim('-')
    if (encoded.isEmpty()) return ""
    val maxDeviceLen = (63 - 1 - profileIdLength.coerceAtLeast(1)).coerceAtLeast(1)
    return encoded.take(maxDeviceLen).trimEnd('-')
}

/**
 * Builds the official NextDNS DoT / Android Private DNS hostname, optionally prefixed with a device name.
 * Example: `Pixel--9-abc123.dns.nextdns.io`
 */
fun buildPrivateDnsHostname(profileId: String, deviceName: String = ""): String {
    val cleanId = profileId.trim()
    if (cleanId.isEmpty()) return "xxxxxx.dns.nextdns.io"
    val sanitizedDevice = sanitizePrivateDnsDeviceName(deviceName, cleanId.length)
    return if (sanitizedDevice.isEmpty()) {
        "$cleanId.dns.nextdns.io"
    } else {
        "$sanitizedDevice-$cleanId.dns.nextdns.io"
    }
}

/**
 * Builds the official NextDNS DNS-over-HTTPS (DoH) endpoint URL, optionally with a URL-encoded device name.
 */
fun buildDohUrl(profileId: String, deviceName: String = ""): String {
    val cleanId = profileId.trim()
    if (cleanId.isEmpty()) return "https://dns.nextdns.io/xxxxxx"
    val cleanName = deviceName.trim()
    return if (cleanName.isEmpty()) {
        "https://dns.nextdns.io/$cleanId"
    } else {
        val encoded = URLEncoder.encode(cleanName, StandardCharsets.UTF_8.toString()).replace("+", "%20")
        "https://dns.nextdns.io/$cleanId/$encoded"
    }
}

fun formatCompactCount(count: Long, isEnglish: Boolean = false): String {
    val abs = kotlin.math.abs(count)
    val locale = if (isEnglish) Locale.ENGLISH else Locale.forLanguageTag("id-ID")
    return when {
        abs >= 1_000_000L -> String.format(locale, "%.1fM", count / 1_000_000.0)
        abs >= 10_000L -> String.format(locale, "%.0fK", count / 1_000.0)
        abs >= 1_000L -> String.format(locale, "%.1fK", count / 1_000.0)
        else -> count.toString()
    }
}

fun formatRetentionLabel(seconds: Int?, isEnglish: Boolean = false): String = when (seconds) {
    3600 -> if (isEnglish) "1 Hour" else "1 Jam"
    21600 -> if (isEnglish) "6 Hours" else "6 Jam"
    86400 -> if (isEnglish) "1 Day (24 Hours)" else "1 Hari (24 Jam)"
    604800 -> if (isEnglish) "7 Days" else "7 Hari"
    2592000 -> if (isEnglish) "30 Days" else "30 Hari"
    7776000 -> if (isEnglish) "90 Days (3 Months)" else "90 Hari (3 Bulan)"
    15552000 -> if (isEnglish) "6 Months" else "6 Bulan"
    31536000 -> if (isEnglish) "1 Year" else "1 Tahun"
    63072000 -> if (isEnglish) "2 Years" else "2 Tahun"
    null -> if (isEnglish) "Default" else "Bawaan"
    else -> {
        val days = (seconds / 86400.0).toInt().coerceAtLeast(1)
        if (isEnglish) "$days Days" else "$days Hari"
    }
}

fun formatLocationLabel(location: String?, isEnglish: Boolean = false): String =
    when (location?.lowercase(Locale.ROOT)) {
        "ch" -> if (isEnglish) "Switzerland (CH)" else "Swiss (CH)"
        "eu" -> if (isEnglish) "European Union (EU)" else "Eropa (EU)"
        "gb" -> if (isEnglish) "United Kingdom (GB)" else "Inggris (GB)"
        "us" -> if (isEnglish) "United States (US)" else "Amerika Serikat (US)"
        null, "" -> if (isEnglish) "Default (US/Global)" else "Bawaan (Global/AS)"
        else -> location.uppercase(Locale.ROOT)
    }

fun formatLogTimestamp(isoTimestamp: String?, isEnglish: Boolean = false): String {
    if (isoTimestamp.isNullOrBlank()) return "-"
    return runCatching {
        val instant = Instant.parse(isoTimestamp)
        val fmt = if (isEnglish) logTimeFormatterEn else logTimeFormatterId
        fmt.format(instant.atZone(ZoneId.systemDefault()))
    }.getOrDefault(isoTimestamp)
}

fun formatRelativeSyncTime(
    epochMillis: Long?,
    nowMillis: Long = System.currentTimeMillis(),
    isEnglish: Boolean = false,
): String {
    if (epochMillis == null || epochMillis <= 0L) {
        return if (isEnglish) "Not synced yet" else "Belum pernah sinkron"
    }
    val diffSec = ((nowMillis - epochMillis) / 1000L).coerceAtLeast(0L)
    return when {
        diffSec < 60L -> if (isEnglish) "Just now" else "Baru saja"
        diffSec < 3600L -> if (isEnglish) "${diffSec / 60L}m ago" else "${diffSec / 60L} mnt lalu"
        diffSec < 86_400L -> if (isEnglish) "${diffSec / 3600L}h ago" else "${diffSec / 3600L} jam lalu"
        else -> {
            runCatching {
                val instant = Instant.ofEpochMilli(epochMillis)
                val locale = if (isEnglish) Locale.ENGLISH else Locale.forLanguageTag("id-ID")
                DateTimeFormatter.ofPattern("dd MMM HH:mm", locale)
                    .format(instant.atZone(ZoneId.systemDefault()))
            }.getOrDefault(if (isEnglish) "${diffSec / 86_400L}d ago" else "${diffSec / 86_400L} hari lalu")
        }
    }
}

fun formatClockTime(epochMillis: Long?): String? {
    if (epochMillis == null || epochMillis <= 0L) return null
    return runCatching {
        clockTimeFormatter.format(Instant.ofEpochMilli(epochMillis).atZone(ZoneId.systemDefault()))
    }.getOrNull()
}
