package id.ridhozahrann.nextdns.data.guide

import java.time.ZoneId
import java.util.Locale

data class RegionalBlocklistEntry(
    val id: String,
    val nameEn: String,
    val nameId: String,
    val subtitleEn: String,
    val subtitleId: String,
) {
    fun localizedName(isEnglish: Boolean): String = if (isEnglish) nameEn else nameId
    fun localizedSubtitle(isEnglish: Boolean): String = if (isEnglish) subtitleEn else subtitleId
}

data class RegionalBlocklistPreset(
    val code: String,
    val countryCodes: Set<String>,
    val timezoneIds: Set<String>,
    val nameEn: String,
    val nameId: String,
    val blocklists: List<RegionalBlocklistEntry>,
) {
    fun localizedName(isEnglish: Boolean): String = if (isEnglish) nameEn else nameId
}

enum class RegionDetectionSource {
    MANUAL_PRESET,
    MANUAL_GLOBAL,
    DEVICE_LOCALE,
    DEVICE_TIMEZONE,
    GLOBAL_FALLBACK,
}

data class ResolvedRegionalBlocklist(
    val preset: RegionalBlocklistPreset?,
    val source: RegionDetectionSource,
    val matchedSignal: String?,
)

/**
 * Pure offline catalog of official NextDNS regional blocklists resolved strictly from
 * user override or on-device OS locale/timezone settings — zero GPS, zero location permission,
 * and zero network/IP geolocation calls.
 */
object RegionalBlocklistRegistry {

    const val MANUAL_GLOBAL_CODE = "GLOBAL"

    val presets: List<RegionalBlocklistPreset> = listOf(
        RegionalBlocklistPreset(
            code = "ID",
            countryCodes = setOf("ID"),
            timezoneIds = setOf("Asia/Jakarta", "Asia/Pontianak", "Asia/Makassar", "Asia/Jayapura"),
            nameEn = "Indonesia",
            nameId = "Indonesia",
            blocklists = listOf(
                RegionalBlocklistEntry(
                    id = "abpindo",
                    nameEn = "ABPindo (Indonesian filter)",
                    nameId = "ABPindo (Filter Indonesia)",
                    subtitleEn = "Optional regional supplement for Indonesian ads & pop-ups.",
                    subtitleId = "Pelengkap regional opsional untuk iklan & pop-up situs Indonesia.",
                ),
            ),
        ),
        RegionalBlocklistPreset(
            code = "VN",
            countryCodes = setOf("VN"),
            timezoneIds = setOf("Asia/Ho_Chi_Minh", "Asia/Saigon"),
            nameEn = "Vietnam",
            nameId = "Vietnam",
            blocklists = listOf(
                RegionalBlocklistEntry(
                    id = "abpvn-list",
                    nameEn = "ABPVN List",
                    nameId = "ABPVN List",
                    subtitleEn = "Popular Vietnamese ad & pop-up blocklist (recommended by khanh0209q).",
                    subtitleId = "Daftar blokir iklan & pop-up Vietnam populer (saran khanh0209q).",
                ),
                RegionalBlocklistEntry(
                    id = "hostsvn",
                    nameEn = "hostsVN",
                    nameId = "hostsVN",
                    subtitleEn = "Complements ABPVN for Vietnamese trackers & scam redirects.",
                    subtitleId = "Pelengkap ABPVN untuk pelacak & redirect lokal Vietnam.",
                ),
            ),
        ),
        RegionalBlocklistPreset(
            code = "JP",
            countryCodes = setOf("JP"),
            timezoneIds = setOf("Asia/Tokyo"),
            nameEn = "Japan",
            nameId = "Jepang",
            blocklists = listOf(
                RegionalBlocklistEntry(
                    id = "280blocker",
                    nameEn = "280blocker",
                    nameId = "280blocker",
                    subtitleEn = "Widely used filter for Japanese websites & mobile ads.",
                    subtitleId = "Filter populer untuk iklan web & aplikasi lokal Jepang.",
                ),
                RegionalBlocklistEntry(
                    id = "ad-wars",
                    nameEn = "Ad-Wars",
                    nameId = "Ad-Wars",
                    subtitleEn = "Additional Japanese host filter for stubborn local ad networks.",
                    subtitleId = "Daftar host tambahan untuk jaringan iklan lokal Jepang.",
                ),
            ),
        ),
        RegionalBlocklistPreset(
            code = "KR",
            countryCodes = setOf("KR"),
            timezoneIds = setOf("Asia/Seoul"),
            nameEn = "South Korea",
            nameId = "Korea Selatan",
            blocklists = listOf(
                RegionalBlocklistEntry(
                    id = "youslist",
                    nameEn = "YousList",
                    nameId = "YousList",
                    subtitleEn = "Regional ad & tracker filter for Korean websites.",
                    subtitleId = "Filter iklan & pelacak regional untuk situs berbahasa Korea.",
                ),
            ),
        ),
        RegionalBlocklistPreset(
            code = "CN",
            countryCodes = setOf("CN", "TW", "HK", "MO"),
            timezoneIds = setOf(
                "Asia/Shanghai",
                "Asia/Chongqing",
                "Asia/Harbin",
                "Asia/Urumqi",
                "Asia/Taipei",
                "Asia/Hong_Kong",
                "Asia/Macau",
            ),
            nameEn = "China / Taiwan / HK",
            nameId = "Tiongkok / Taiwan / HK",
            blocklists = listOf(
                RegionalBlocklistEntry(
                    id = "easylist-china",
                    nameEn = "EasyList China",
                    nameId = "EasyList China",
                    subtitleEn = "Official EasyList regional supplement for Chinese sites.",
                    subtitleId = "Pelengkap regional EasyList untuk situs berbahasa Mandarin.",
                ),
                RegionalBlocklistEntry(
                    id = "anti-ad",
                    nameEn = "anti-AD",
                    nameId = "anti-AD",
                    subtitleEn = "Broad Chinese ad & telemetry domain list.",
                    subtitleId = "Daftar domain iklan & telemetri Tiongkok yang luas.",
                ),
            ),
        ),
        RegionalBlocklistPreset(
            code = "DE",
            countryCodes = setOf("DE", "AT", "CH"),
            timezoneIds = setOf("Europe/Berlin", "Europe/Vienna", "Europe/Zurich"),
            nameEn = "Germany / Austria / CH",
            nameId = "Jerman / Austria / Swiss",
            blocklists = listOf(
                RegionalBlocklistEntry(
                    id = "easylist-germany",
                    nameEn = "EasyList Germany",
                    nameId = "EasyList Germany",
                    subtitleEn = "Regional ad filter for German-language sites.",
                    subtitleId = "Filter iklan regional untuk situs berbahasa Jerman.",
                ),
            ),
        ),
        RegionalBlocklistPreset(
            code = "FR",
            countryCodes = setOf("FR", "BE"),
            timezoneIds = setOf("Europe/Paris", "Europe/Brussels"),
            nameEn = "France / Belgium",
            nameId = "Prancis / Belgia",
            blocklists = listOf(
                RegionalBlocklistEntry(
                    id = "liste-fr",
                    nameEn = "Liste FR",
                    nameId = "Liste FR",
                    subtitleEn = "Regional ad filter for French-language websites.",
                    subtitleId = "Filter iklan regional untuk situs berbahasa Prancis.",
                ),
            ),
        ),
        RegionalBlocklistPreset(
            code = "NL",
            countryCodes = setOf("NL"),
            timezoneIds = setOf("Europe/Amsterdam"),
            nameEn = "Netherlands",
            nameId = "Belanda",
            blocklists = listOf(
                RegionalBlocklistEntry(
                    id = "easylist-dutch",
                    nameEn = "EasyList Dutch",
                    nameId = "EasyList Dutch",
                    subtitleEn = "Regional ad filter for Dutch websites.",
                    subtitleId = "Filter iklan regional untuk situs berbahasa Belanda.",
                ),
            ),
        ),
        RegionalBlocklistPreset(
            code = "IT",
            countryCodes = setOf("IT"),
            timezoneIds = setOf("Europe/Rome"),
            nameEn = "Italy",
            nameId = "Italia",
            blocklists = listOf(
                RegionalBlocklistEntry(
                    id = "easylist-italy",
                    nameEn = "EasyList Italy",
                    nameId = "EasyList Italy",
                    subtitleEn = "Regional ad filter for Italian websites.",
                    subtitleId = "Filter iklan regional untuk situs berbahasa Italia.",
                ),
            ),
        ),
        RegionalBlocklistPreset(
            code = "PL",
            countryCodes = setOf("PL"),
            timezoneIds = setOf("Europe/Warsaw"),
            nameEn = "Poland",
            nameId = "Polandia",
            blocklists = listOf(
                RegionalBlocklistEntry(
                    id = "certyficateit",
                    nameEn = "Polish CERT / Adblock",
                    nameId = "Polish CERT / Adblock",
                    subtitleEn = "Polish security & regional ad filter list.",
                    subtitleId = "Daftar keamanan & iklan regional Polandia.",
                ),
            ),
        ),
        RegionalBlocklistPreset(
            code = "TR",
            countryCodes = setOf("TR"),
            timezoneIds = setOf("Europe/Istanbul"),
            nameEn = "Türkiye",
            nameId = "Turki",
            blocklists = listOf(
                RegionalBlocklistEntry(
                    id = "bkrucarci-turk-adlist",
                    nameEn = "Turkish Ad Hosts",
                    nameId = "Turkish Ad Hosts",
                    subtitleEn = "Regional ad filter for Turkish websites.",
                    subtitleId = "Filter iklan regional untuk situs berbahasa Turki.",
                ),
            ),
        ),
        RegionalBlocklistPreset(
            code = "RU",
            countryCodes = setOf("RU", "BY", "KZ"),
            timezoneIds = setOf("Europe/Moscow", "Europe/Minsk", "Asia/Almaty"),
            nameEn = "Russia / CIS",
            nameId = "Rusia / CIS",
            blocklists = listOf(
                RegionalBlocklistEntry(
                    id = "adguard-russian-filter",
                    nameEn = "AdGuard Russian Filter",
                    nameId = "AdGuard Russian Filter",
                    subtitleEn = "AdGuard regional filter for Russian-language sites.",
                    subtitleId = "Filter regional AdGuard untuk situs berbahasa Rusia.",
                ),
                RegionalBlocklistEntry(
                    id = "ru-adlist",
                    nameEn = "RU AdList",
                    nameId = "RU AdList",
                    subtitleEn = "Community Russian regional ad filter list.",
                    subtitleId = "Daftar filter iklan komunitas berbahasa Rusia.",
                ),
            ),
        ),
        RegionalBlocklistPreset(
            code = "SE",
            countryCodes = setOf("SE"),
            timezoneIds = setOf("Europe/Stockholm"),
            nameEn = "Sweden",
            nameId = "Swedia",
            blocklists = listOf(
                RegionalBlocklistEntry(
                    id = "frellwit-swedish",
                    nameEn = "Frellwit's Swedish Hosts",
                    nameId = "Frellwit's Swedish Hosts",
                    subtitleEn = "Regional ad & scam list for Sweden.",
                    subtitleId = "Daftar iklan & penipuan regional Swedia.",
                ),
            ),
        ),
        RegionalBlocklistPreset(
            code = "FI",
            countryCodes = setOf("FI"),
            timezoneIds = setOf("Europe/Helsinki"),
            nameEn = "Finland",
            nameId = "Finlandia",
            blocklists = listOf(
                RegionalBlocklistEntry(
                    id = "finnish-easylist-addition",
                    nameEn = "Finnish EasyList Addition",
                    nameId = "Finnish EasyList Addition",
                    subtitleEn = "Regional EasyList supplement for Finland.",
                    subtitleId = "Pelengkap EasyList regional untuk Finlandia.",
                ),
            ),
        ),
        RegionalBlocklistPreset(
            code = "CZ",
            countryCodes = setOf("CZ", "SK"),
            timezoneIds = setOf("Europe/Prague", "Europe/Bratislava"),
            nameEn = "Czechia / Slovakia",
            nameId = "Ceko / Slovakia",
            blocklists = listOf(
                RegionalBlocklistEntry(
                    id = "easylist-czech-slovak",
                    nameEn = "EasyList Czech & Slovak",
                    nameId = "EasyList Czech & Slovak",
                    subtitleEn = "Regional ad filter for Czech & Slovak sites.",
                    subtitleId = "Filter iklan regional untuk situs Ceko & Slovakia.",
                ),
            ),
        ),
        RegionalBlocklistPreset(
            code = "HU",
            countryCodes = setOf("HU"),
            timezoneIds = setOf("Europe/Budapest"),
            nameEn = "Hungary",
            nameId = "Hungaria",
            blocklists = listOf(
                RegionalBlocklistEntry(
                    id = "hufilter",
                    nameEn = "hufilter",
                    nameId = "hufilter",
                    subtitleEn = "Regional ad filter for Hungarian websites.",
                    subtitleId = "Filter iklan regional untuk situs Hungaria.",
                ),
            ),
        ),
        RegionalBlocklistPreset(
            code = "IL",
            countryCodes = setOf("IL"),
            timezoneIds = setOf("Asia/Jerusalem", "Asia/Tel_Aviv"),
            nameEn = "Israel",
            nameId = "Israel",
            blocklists = listOf(
                RegionalBlocklistEntry(
                    id = "easylist-hebrew",
                    nameEn = "EasyList Hebrew",
                    nameId = "EasyList Hebrew",
                    subtitleEn = "Regional ad filter for Hebrew websites.",
                    subtitleId = "Filter iklan regional untuk situs berbahasa Ibrani.",
                ),
            ),
        ),
        RegionalBlocklistPreset(
            code = "LT",
            countryCodes = setOf("LT"),
            timezoneIds = setOf("Europe/Vilnius"),
            nameEn = "Lithuania",
            nameId = "Lituania",
            blocklists = listOf(
                RegionalBlocklistEntry(
                    id = "easylist-lithuania",
                    nameEn = "EasyList Lithuania",
                    nameId = "EasyList Lithuania",
                    subtitleEn = "Regional ad filter for Lithuanian websites.",
                    subtitleId = "Filter iklan regional untuk situs Lituania.",
                ),
            ),
        ),
        RegionalBlocklistPreset(
            code = "LV",
            countryCodes = setOf("LV"),
            timezoneIds = setOf("Europe/Riga"),
            nameEn = "Latvia",
            nameId = "Latvia",
            blocklists = listOf(
                RegionalBlocklistEntry(
                    id = "latvian-list",
                    nameEn = "Latvian List",
                    nameId = "Latvian List",
                    subtitleEn = "Regional ad filter for Latvian websites.",
                    subtitleId = "Filter iklan regional untuk situs Latvia.",
                ),
            ),
        ),
        RegionalBlocklistPreset(
            code = "ARAB",
            countryCodes = setOf(
                "SA",
                "AE",
                "EG",
                "QA",
                "KW",
                "BH",
                "OM",
                "JO",
                "LB",
                "MA",
                "DZ",
                "TN",
                "IQ",
            ),
            timezoneIds = setOf(
                "Asia/Riyadh",
                "Asia/Dubai",
                "Africa/Cairo",
                "Asia/Qatar",
                "Asia/Kuwait",
                "Asia/Bahrain",
                "Asia/Muscat",
                "Asia/Amman",
                "Asia/Beirut",
                "Africa/Casablanca",
                "Africa/Algiers",
                "Africa/Tunis",
                "Asia/Baghdad",
            ),
            nameEn = "Arabic / Middle East",
            nameId = "Arab / Timur Tengah",
            blocklists = listOf(
                RegionalBlocklistEntry(
                    id = "liste-ar",
                    nameEn = "Liste AR",
                    nameId = "Liste AR",
                    subtitleEn = "Regional ad filter for Arabic-language websites.",
                    subtitleId = "Filter iklan regional untuk situs berbahasa Arab.",
                ),
            ),
        ),
    )

    private val entryByBlocklistId: Map<String, RegionalBlocklistEntry> = presets
        .flatMap { it.blocklists }
        .associateBy { it.id.lowercase(Locale.ROOT) }

    fun findPresetByCode(code: String?): RegionalBlocklistPreset? {
        val norm = code?.trim()?.uppercase(Locale.ROOT)?.takeIf { it.isNotEmpty() } ?: return null
        return presets.firstOrNull { it.code.equals(norm, ignoreCase = true) || norm in it.countryCodes }
    }

    fun findEntryByBlocklistId(blocklistId: String): RegionalBlocklistEntry? =
        entryByBlocklistId[blocklistId.trim().lowercase(Locale.ROOT)]

    fun resolve(
        overrideCode: String?,
        localeCountry: String = Locale.getDefault().country,
        timezoneId: String = runCatching { ZoneId.systemDefault().id }.getOrDefault("UTC"),
        preferIndonesianFallback: Boolean = false,
    ): ResolvedRegionalBlocklist {
        val normOverride = overrideCode?.trim()?.uppercase(Locale.ROOT)?.takeIf { it.isNotEmpty() }
        if (normOverride == MANUAL_GLOBAL_CODE) {
            return ResolvedRegionalBlocklist(
                preset = null,
                source = RegionDetectionSource.MANUAL_GLOBAL,
                matchedSignal = null,
            )
        }
        if (normOverride != null) {
            findPresetByCode(normOverride)?.let { manualPreset ->
                return ResolvedRegionalBlocklist(
                    preset = manualPreset,
                    source = RegionDetectionSource.MANUAL_PRESET,
                    matchedSignal = manualPreset.code,
                )
            }
        }

        val normCountry = localeCountry.trim().uppercase(Locale.ROOT)
        if (normCountry.isNotEmpty()) {
            presets.firstOrNull { normCountry in it.countryCodes }?.let { byLocale ->
                return ResolvedRegionalBlocklist(
                    preset = byLocale,
                    source = RegionDetectionSource.DEVICE_LOCALE,
                    matchedSignal = normCountry,
                )
            }
        }

        val normTz = timezoneId.trim()
        if (normTz.isNotEmpty()) {
            presets.firstOrNull { normTz in it.timezoneIds }?.let { byTz ->
                return ResolvedRegionalBlocklist(
                    preset = byTz,
                    source = RegionDetectionSource.DEVICE_TIMEZONE,
                    matchedSignal = normTz,
                )
            }
        }

        if (preferIndonesianFallback) {
            findPresetByCode("ID")?.let { idPreset ->
                return ResolvedRegionalBlocklist(
                    preset = idPreset,
                    source = RegionDetectionSource.DEVICE_LOCALE,
                    matchedSignal = "ID",
                )
            }
        }

        return ResolvedRegionalBlocklist(
            preset = null,
            source = RegionDetectionSource.GLOBAL_FALLBACK,
            matchedSignal = null,
        )
    }
}
