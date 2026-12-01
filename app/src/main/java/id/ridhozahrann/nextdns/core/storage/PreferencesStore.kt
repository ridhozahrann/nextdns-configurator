package id.ridhozahrann.nextdns.core.storage

import android.content.Context

enum class AppThemeMode(val label: String) {
    SYSTEM("Sistem"),
    LIGHT("Terang"),
    DARK("Gelap");

    companion object {
        fun fromString(raw: String?): AppThemeMode =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: SYSTEM
    }
}

interface PreferencesStore {
    var isAdvancedMode: Boolean
    var showBetaFeatures: Boolean
    var themeMode: AppThemeMode
    var activeProfileId: String?
    var selectedYokoffingTierId: String?
    var yokoffingGuideEtag: String?
    var yokoffingGuideSyncedAtMillis: Long?
    var privateDnsDeviceName: String?
}

class SharedPreferencesStore(context: Context) : PreferencesStore {
    private val prefs = context.applicationContext
        .getSharedPreferences("nextdns_app_prefs", Context.MODE_PRIVATE)

    override var isAdvancedMode: Boolean
        get() = prefs.getBoolean("is_advanced_mode", false)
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

    override var privateDnsDeviceName: String?
        get() = prefs.getString("private_dns_device_name", null)
        set(value) {
            val cleaned = value?.trim().orEmpty()
            if (cleaned.isEmpty()) {
                prefs.edit().remove("private_dns_device_name").apply()
            } else {
                prefs.edit().putString("private_dns_device_name", cleaned).apply()
            }
        }
}

class InMemoryPreferencesStore(
    override var isAdvancedMode: Boolean = false,
    override var showBetaFeatures: Boolean = true,
    override var themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    override var activeProfileId: String? = null,
    override var selectedYokoffingTierId: String? = null,
    override var yokoffingGuideEtag: String? = null,
    override var yokoffingGuideSyncedAtMillis: Long? = null,
    override var privateDnsDeviceName: String? = null,
) : PreferencesStore
