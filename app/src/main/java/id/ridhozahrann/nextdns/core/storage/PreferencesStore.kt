package id.ridhozahrann.nextdns.core.storage

import android.content.Context

enum class AppThemeMode(val labelId: String, val labelEn: String) {
    SYSTEM("Sistem", "System"),
    LIGHT("Terang", "Light"),
    DARK("Gelap", "Dark"),
    SHIELD_DARK("Shield Dark", "Shield Dark"),
    AMOLED("Hitam OLED", "AMOLED");

    fun label(isEnglish: Boolean): String = if (isEnglish) labelEn else labelId

    companion object {
        fun fromString(raw: String?): AppThemeMode =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: SYSTEM
    }
}

enum class AppLockTimeout(
    val id: String,
    val timeoutMillis: Long,
    val labelEn: String,
    val labelId: String,
    val subtitleEn: String,
    val subtitleId: String,
) {
    IMMEDIATE(
        id = "immediate",
        timeoutMillis = 0L,
        labelEn = "Immediately",
        labelId = "Langsung",
        subtitleEn = "Lock right away when leaving the app",
        subtitleId = "Langsung terkunci saat keluar aplikasi",
    ),
    ONE_MINUTE(
        id = "1m",
        timeoutMillis = 60_000L,
        labelEn = "1 minute",
        labelId = "1 Menit",
        subtitleEn = "Lock after 1 minute in background",
        subtitleId = "Kunci setelah 1 menit di background",
    ),
    FIVE_MINUTES(
        id = "5m",
        timeoutMillis = 5L * 60_000L,
        labelEn = "5 minutes",
        labelId = "5 Menit",
        subtitleEn = "Lock after 5 minutes in background",
        subtitleId = "Kunci setelah 5 menit di background",
    ),
    FIFTEEN_MINUTES(
        id = "15m",
        timeoutMillis = 15L * 60_000L,
        labelEn = "15 minutes",
        labelId = "15 Menit",
        subtitleEn = "Lock after 15 minutes in background",
        subtitleId = "Kunci setelah 15 menit di background",
    );

    fun localizedLabel(isEnglish: Boolean): String = if (isEnglish) labelEn else labelId
    fun localizedSubtitle(isEnglish: Boolean): String = if (isEnglish) subtitleEn else subtitleId

    companion object {
        val DEFAULT: AppLockTimeout = FIVE_MINUTES

        fun fromId(raw: String?): AppLockTimeout =
            entries.firstOrNull { it.id.equals(raw?.trim(), ignoreCase = true) } ?: DEFAULT
    }
}

interface PreferencesStore {
    var isAdvancedMode: Boolean
    var showBetaFeatures: Boolean
    var themeMode: AppThemeMode
    var activeProfileId: String?
    var activeProfileName: String?
        get() = null
        set(_) {}
    var privateDnsDeviceName: String
    var selectedGuideRepoId: String?
    var isCustomProtection: Boolean
        get() = false
        set(_) {}
    var selectedYokoffingTierId: String?
    var yokoffingGuideEtag: String?
    var yokoffingGuideSyncedAtMillis: Long?
    var khanhGuideEtag: String?
    var khanhGuideSyncedAtMillis: Long?
    var regionalBlocklistCode: String?
        get() = null
        set(_) {}
    var lastUpdateCheckMillis: Long?
        get() = null
        set(_) {}
    var homeQueryRangeId: String?
        get() = null
        set(_) {}
    var liveLogRefreshIntervalId: String?
        get() = null
        set(_) {}
    var appLockEnabled: Boolean
        get() = false
        set(_) {}
    var appLockTimeoutId: String?
        get() = null
        set(_) {}
    var hideAppPreview: Boolean
        get() = true
        set(_) {}
    var onboardingCompleted: Boolean
        get() = false
        set(_) {}
    var lastChangeEncoded: String?
        get() = null
        set(_) {}
    var showHomeQuerySummary: Boolean
        get() = true
        set(_) {}
    var showHomeProtectionMode: Boolean
        get() = true
        set(_) {}
    var showHomeTroubleshooter: Boolean
        get() = true
        set(_) {}
    fun readProfileSnapshotsJson(profileId: String): String? = null
    fun writeProfileSnapshotsJson(profileId: String, json: String?) {}
    fun readActiveProfileIdForAccount(accountId: String): String? = activeProfileId
    fun writeActiveProfileIdForAccount(accountId: String, profileId: String?) {
        activeProfileId = profileId
    }
}

class SharedPreferencesStore(context: Context) : PreferencesStore {
    private val prefs = context.applicationContext
        .getSharedPreferences("nextdns_app_prefs", Context.MODE_PRIVATE)

    override var isAdvancedMode: Boolean
        get() = prefs.getBoolean("is_advanced_mode", true)
        set(value) = prefs.edit().putBoolean("is_advanced_mode", value).apply()

    override var showBetaFeatures: Boolean
        get() = prefs.getBoolean("show_beta_features", true)
        set(value) = prefs.edit().putBoolean("show_beta_features", value).apply()

    override var themeMode: AppThemeMode
        get() = AppThemeMode.fromString(prefs.getString("theme_mode", null))
        set(value) = prefs.edit().putString("theme_mode", value.name).apply()

    override var activeProfileId: String?
        get() = prefs.getString("active_profile_id", null)
        set(value) {
            if (value == null) {
                prefs.edit().remove("active_profile_id").apply()
            } else {
                prefs.edit().putString("active_profile_id", value).apply()
            }
        }

    override var activeProfileName: String?
        get() = prefs.getString("active_profile_name", null)
        set(value) {
            if (value.isNullOrBlank()) {
                prefs.edit().remove("active_profile_name").apply()
            } else {
                prefs.edit().putString("active_profile_name", value.trim()).apply()
            }
        }

    override var privateDnsDeviceName: String
        get() = prefs.getString("private_dns_device_name", "") ?: ""
        set(value) = prefs.edit().putString("private_dns_device_name", value.trim()).apply()

    override var selectedGuideRepoId: String?
        get() = prefs.getString("selected_guide_repo_id", null)
        set(value) {
            if (value == null) {
                prefs.edit().remove("selected_guide_repo_id").apply()
            } else {
                prefs.edit().putString("selected_guide_repo_id", value).apply()
            }
        }

    override var isCustomProtection: Boolean
        get() = prefs.getBoolean("custom_protection", false)
        set(value) = prefs.edit().putBoolean("custom_protection", value).apply()

    override var selectedYokoffingTierId: String?
        get() = prefs.getString("yokoffing_tier_id", null)
        set(value) {
            if (value == null) {
                prefs.edit().remove("yokoffing_tier_id").apply()
            } else {
                prefs.edit().putString("yokoffing_tier_id", value).apply()
            }
        }

    override var yokoffingGuideEtag: String?
        get() = prefs.getString("yokoffing_guide_etag", null)
        set(value) {
            if (value == null) {
                prefs.edit().remove("yokoffing_guide_etag").apply()
            } else {
                prefs.edit().putString("yokoffing_guide_etag", value).apply()
            }
        }

    override var yokoffingGuideSyncedAtMillis: Long?
        get() = if (prefs.contains("yokoffing_guide_synced_at")) {
            prefs.getLong("yokoffing_guide_synced_at", 0L).takeIf { it > 0L }
        } else {
            null
        }
        set(value) {
            if (value == null) {
                prefs.edit().remove("yokoffing_guide_synced_at").apply()
            } else {
                prefs.edit().putLong("yokoffing_guide_synced_at", value).apply()
            }
        }

    override var khanhGuideEtag: String?
        get() = prefs.getString("khanh_guide_etag", null)
        set(value) {
            if (value == null) {
                prefs.edit().remove("khanh_guide_etag").apply()
            } else {
                prefs.edit().putString("khanh_guide_etag", value).apply()
            }
        }

    override var khanhGuideSyncedAtMillis: Long?
        get() = if (prefs.contains("khanh_guide_synced_at")) {
            prefs.getLong("khanh_guide_synced_at", 0L).takeIf { it > 0L }
        } else {
            null
        }
        set(value) {
            if (value == null) {
                prefs.edit().remove("khanh_guide_synced_at").apply()
            } else {
                prefs.edit().putLong("khanh_guide_synced_at", value).apply()
            }
        }

    override var regionalBlocklistCode: String?
        get() = prefs.getString("regional_blocklist_code", null)
        set(value) {
            if (value.isNullOrBlank()) {
                prefs.edit().remove("regional_blocklist_code").apply()
            } else {
                prefs.edit().putString("regional_blocklist_code", value.trim()).apply()
            }
        }

    override var lastChangeEncoded: String?
        get() = prefs.getString("last_change_encoded", null)
        set(value) {
            if (value.isNullOrBlank()) {
                prefs.edit().remove("last_change_encoded").apply()
            } else {
                prefs.edit().putString("last_change_encoded", value).apply()
            }
        }

    override var lastUpdateCheckMillis: Long?
        get() = if (prefs.contains("last_update_check_millis")) {
            prefs.getLong("last_update_check_millis", 0L).takeIf { it > 0L }
        } else {
            null
        }
        set(value) {
            if (value == null) {
                prefs.edit().remove("last_update_check_millis").apply()
            } else {
                prefs.edit().putLong("last_update_check_millis", value).apply()
            }
        }

    override var homeQueryRangeId: String?
        get() = prefs.getString("home_query_range_id", null)
        set(value) {
            if (value.isNullOrBlank()) {
                prefs.edit().remove("home_query_range_id").apply()
            } else {
                prefs.edit().putString("home_query_range_id", value.trim()).apply()
            }
        }

    override var liveLogRefreshIntervalId: String?
        get() = prefs.getString("live_log_refresh_interval_id", null)
        set(value) {
            if (value.isNullOrBlank()) {
                prefs.edit().remove("live_log_refresh_interval_id").apply()
            } else {
                prefs.edit().putString("live_log_refresh_interval_id", value.trim()).apply()
            }
        }

    override var appLockEnabled: Boolean
        get() = prefs.getBoolean("app_lock_enabled", false)
        set(value) = prefs.edit().putBoolean("app_lock_enabled", value).apply()

    override var appLockTimeoutId: String?
        get() = prefs.getString("app_lock_timeout_id", null)
        set(value) {
            if (value.isNullOrBlank()) {
                prefs.edit().remove("app_lock_timeout_id").apply()
            } else {
                prefs.edit().putString("app_lock_timeout_id", value.trim()).apply()
            }
        }

    override var hideAppPreview: Boolean
        get() = prefs.getBoolean("hide_app_preview", true)
        set(value) = prefs.edit().putBoolean("hide_app_preview", value).apply()

    override var onboardingCompleted: Boolean
        get() = prefs.getBoolean("onboarding_completed", false)
        set(value) = prefs.edit().putBoolean("onboarding_completed", value).apply()

    override var showHomeQuerySummary: Boolean
        get() = prefs.getBoolean("show_home_query_summary", true)
        set(value) = prefs.edit().putBoolean("show_home_query_summary", value).apply()

    override var showHomeProtectionMode: Boolean
        get() = prefs.getBoolean("show_home_protection_mode", true)
        set(value) = prefs.edit().putBoolean("show_home_protection_mode", value).apply()

    override var showHomeTroubleshooter: Boolean
        get() = prefs.getBoolean("show_home_troubleshooter", true)
        set(value) = prefs.edit().putBoolean("show_home_troubleshooter", value).apply()

    override fun readProfileSnapshotsJson(profileId: String): String? =
        prefs.getString("profile_snapshots_$profileId", null)

    override fun writeProfileSnapshotsJson(profileId: String, json: String?) {
        val key = "profile_snapshots_$profileId"
        if (json.isNullOrBlank()) {
            prefs.edit().remove(key).apply()
        } else {
            prefs.edit().putString(key, json).apply()
        }
    }

    override fun readActiveProfileIdForAccount(accountId: String): String? =
        prefs.getString("active_profile_id_$accountId", null)
            ?: if (accountId == LEGACY_ACCOUNT_ID) activeProfileId else null

    override fun writeActiveProfileIdForAccount(accountId: String, profileId: String?) {
        val key = "active_profile_id_$accountId"
        if (profileId.isNullOrBlank()) {
            prefs.edit().remove(key).apply()
        } else {
            prefs.edit().putString(key, profileId).apply()
            activeProfileId = profileId
        }
    }
}

class InMemoryPreferencesStore(
    override var isAdvancedMode: Boolean = true,
    override var showBetaFeatures: Boolean = true,
    override var themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    override var activeProfileId: String? = null,
    override var activeProfileName: String? = null,
    override var privateDnsDeviceName: String = "",
    override var selectedGuideRepoId: String? = null,
    override var isCustomProtection: Boolean = false,
    override var selectedYokoffingTierId: String? = null,
    override var yokoffingGuideEtag: String? = null,
    override var yokoffingGuideSyncedAtMillis: Long? = null,
    override var khanhGuideEtag: String? = null,
    override var khanhGuideSyncedAtMillis: Long? = null,
    override var regionalBlocklistCode: String? = null,
    override var lastUpdateCheckMillis: Long? = null,
    override var homeQueryRangeId: String? = null,
    override var liveLogRefreshIntervalId: String? = null,
    override var appLockEnabled: Boolean = false,
    override var appLockTimeoutId: String? = null,
    override var hideAppPreview: Boolean = true,
    override var onboardingCompleted: Boolean = true,
    override var lastChangeEncoded: String? = null,
    override var showHomeQuerySummary: Boolean = true,
    override var showHomeProtectionMode: Boolean = true,
    override var showHomeTroubleshooter: Boolean = true,
) : PreferencesStore {
    private val snapshotsByProfile = mutableMapOf<String, String>()
    private val activeProfileByAccount = mutableMapOf<String, String>()

    override fun readProfileSnapshotsJson(profileId: String): String? =
        snapshotsByProfile[profileId]

    override fun writeProfileSnapshotsJson(profileId: String, json: String?) {
        if (json.isNullOrBlank()) {
            snapshotsByProfile.remove(profileId)
        } else {
            snapshotsByProfile[profileId] = json
        }
    }

    override fun readActiveProfileIdForAccount(accountId: String): String? =
        activeProfileByAccount[accountId]
            ?: if (accountId == LEGACY_ACCOUNT_ID) activeProfileId else null

    override fun writeActiveProfileIdForAccount(accountId: String, profileId: String?) {
        if (profileId.isNullOrBlank()) {
            activeProfileByAccount.remove(accountId)
        } else {
            activeProfileByAccount[accountId] = profileId
            activeProfileId = profileId
        }
    }
}
