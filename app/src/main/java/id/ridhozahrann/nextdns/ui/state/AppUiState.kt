package id.ridhozahrann.nextdns.ui.state

import id.ridhozahrann.nextdns.core.backup.ProfileSnapshotSummary
import id.ridhozahrann.nextdns.core.storage.AppLockTimeout
import id.ridhozahrann.nextdns.core.storage.AppThemeMode
import id.ridhozahrann.nextdns.core.storage.StoredAccountSummary
import id.ridhozahrann.nextdns.core.util.AndroidPrivateDnsStatus
import id.ridhozahrann.nextdns.core.util.UpdateCheckState
import id.ridhozahrann.nextdns.data.guide.GuideReferenceRepo
import id.ridhozahrann.nextdns.data.guide.YokoffingGuideData
import id.ridhozahrann.nextdns.data.guide.YokoffingTier
import id.ridhozahrann.nextdns.data.model.AnalyticsRange
import id.ridhozahrann.nextdns.data.model.AnalyticsStatusSummary
import id.ridhozahrann.nextdns.data.model.DetailedAnalytics
import id.ridhozahrann.nextdns.data.model.DnsConnectionTestResult
import id.ridhozahrann.nextdns.data.model.DnsLogEntry
import id.ridhozahrann.nextdns.data.model.DnsRewrite
import id.ridhozahrann.nextdns.data.model.DomainListType
import id.ridhozahrann.nextdns.data.model.DomainRule
import id.ridhozahrann.nextdns.data.model.FeatureCatalog
import id.ridhozahrann.nextdns.data.model.HomeQueryRange
import id.ridhozahrann.nextdns.data.model.LiveLogRefreshInterval
import id.ridhozahrann.nextdns.data.model.LogReason
import id.ridhozahrann.nextdns.data.model.LogStatusFilter
import id.ridhozahrann.nextdns.data.model.NextDnsProfile
import id.ridhozahrann.nextdns.data.model.ParentalControlConfig
import id.ridhozahrann.nextdns.data.model.PrivacyConfig
import id.ridhozahrann.nextdns.data.model.ProfileFullConfig
import id.ridhozahrann.nextdns.data.model.SecurityConfig
import id.ridhozahrann.nextdns.data.model.SettingsConfig
import id.ridhozahrann.nextdns.data.model.TopDomainStat
import java.net.URLDecoder
import java.net.URLEncoder

enum class AuthStage {
    INITIALIZING,
    UNAUTHENTICATED,
    CONNECTION_ERROR,
    NO_PROFILES,
    AUTHENTICATED,
}

sealed interface SyncStatus {
    data object Idle : SyncStatus
    data object Saving : SyncStatus
    data class Saved(val label: String = "Tersimpan") : SyncStatus
    data class Error(val message: String) : SyncStatus
}

sealed interface UiEvent {
    data class ShowSnackbar(
        val message: String,
        val actionLabel: String? = null,
        val onAction: (() -> Unit)? = null,
    ) : UiEvent
}

data class AppUiState(
    val authStage: AuthStage = AuthStage.INITIALIZING,
    val isAuthenticating: Boolean = false,
    val isSwitchingAccount: Boolean = false,
    val authError: String? = null,
    val accounts: List<StoredAccountSummary> = emptyList(),
    val activeAccountId: String? = null,
    val profiles: List<NextDnsProfile> = emptyList(),
    val activeProfile: NextDnsProfile? = null,
    val isMutatingProfile: Boolean = false,
    val privateDnsDeviceName: String = "",
    val isAdvancedMode: Boolean = true,
    val lastChangeTitle: String? = null,
    val lastChangeEnabled: Boolean? = null,
    val lastChangeAtMillis: Long? = null,
    val showBetaFeatures: Boolean = true,
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val syncStatus: SyncStatus = SyncStatus.Idle,
    val hasLoadedProfileData: Boolean = false,
    val isLoadingConfig: Boolean = false,
    val configError: String? = null,
    val security: SecurityConfig = SecurityConfig.EMPTY,
    val privacy: PrivacyConfig = PrivacyConfig.EMPTY,
    val parentalControl: ParentalControlConfig = ParentalControlConfig.EMPTY,
    val settings: SettingsConfig = SettingsConfig.EMPTY,
    val activeListType: DomainListType = DomainListType.DENYLIST,
    val denylist: List<DomainRule> = emptyList(),
    val allowlist: List<DomainRule> = emptyList(),
    val rewrites: List<DnsRewrite> = emptyList(),
    val isLoadingLists: Boolean = false,
    val listSearchQuery: String = "",
    val logs: List<DnsLogEntry> = emptyList(),
    val nextCursor: String? = null,
    val lastLogsLoadedAtMillis: Long? = null,
    val logDataRevision: Long = 0,
    val isLoadingLogs: Boolean = false,
    val isLoadingMoreLogs: Boolean = false,
    val logsLoadError: String? = null,
    val logsLoadMoreError: String? = null,
    val logsCapReached: Boolean = false,
    val logStatusFilter: LogStatusFilter = LogStatusFilter.ALL,
    val logSearchQuery: String = "",
    val logDeviceFilterId: String? = null,
    val logDeviceFilterLabel: String? = null,
    val logReasonFilter: LogReason? = null,
    val topDomainsByReason: List<TopDomainStat> = emptyList(),
    val isLoadingTopDomainsByReason: Boolean = false,
    val analytics: AnalyticsStatusSummary = AnalyticsStatusSummary.EMPTY,
    val analyticsLoadedAtMillis: Long? = null,
    val deviceAnalytics: AnalyticsStatusSummary? = null,
    val deviceAnalyticsLoadedAtMillis: Long? = null,
    val homeQueryRange: HomeQueryRange = HomeQueryRange.DEFAULT,
    val liveLogRefreshInterval: LiveLogRefreshInterval = LiveLogRefreshInterval.DEFAULT,
    val isLoadingHomeAnalytics: Boolean = false,
    val isDetailedAnalyticsExpanded: Boolean = false,
    val analyticsRange: AnalyticsRange = AnalyticsRange.LAST_24H,
    val detailedAnalytics: DetailedAnalytics = DetailedAnalytics.EMPTY,
    val isLoadingDetailedAnalytics: Boolean = false,
    val hasLoadedDetailedAnalytics: Boolean = false,
    val detailedAnalyticsError: String? = null,
    val recentBlockedLogs: List<DnsLogEntry> = emptyList(),
    val isLoadingRecentBlocked: Boolean = false,
    val recentBlockedLoadError: String? = null,
    val catalog: FeatureCatalog = FeatureCatalog.EMPTY,
    val selectedGuideRepo: GuideReferenceRepo = GuideReferenceRepo.YOKOFFING,
    val isCustomProtection: Boolean = false,
    val yokoffingGuide: YokoffingGuideData = YokoffingGuideData.EMPTY,
    val selectedYokoffingTier: YokoffingTier = YokoffingTier.SET_AND_FORGET,
    val isSyncingGuide: Boolean = false,
    val isApplyingGuidePreset: Boolean = false,
    val applyProgressLabel: String? = null,
    val guideSyncWarning: String? = null,
    val profileSnapshots: List<ProfileSnapshotSummary> = emptyList(),
    val dnsConnectionTest: DnsConnectionTestResult? = null,
    val androidPrivateDns: AndroidPrivateDnsStatus? = null,
    val isTestingDnsConnection: Boolean = false,
    val dnsConnectionError: String? = null,
    val dnsConnectionCheckedAtMillis: Long? = null,
    val lastLoadedAtMillis: Long? = null,
    val partialLoadWarning: String? = null,
    val updateCheckState: UpdateCheckState = UpdateCheckState.Idle,
    val regionalBlocklistCode: String? = null,
    val appLockEnabled: Boolean = false,
    val appLockTimeout: AppLockTimeout = AppLockTimeout.DEFAULT,
    val hideAppPreview: Boolean = true,
    val isAppLocked: Boolean = false,
    val showOnboardingWizard: Boolean = false,
    val compareLeftProfileId: String? = null,
    val compareRightProfileId: String? = null,
    val compareLeftConfig: ProfileFullConfig? = null,
    val compareRightConfig: ProfileFullConfig? = null,
    val isLoadingProfileComparison: Boolean = false,
    val profileComparisonError: String? = null,
    val showHomeQuerySummary: Boolean = true,
    val showHomeProtectionMode: Boolean = true,
    val showHomeTroubleshooter: Boolean = true,
) {
    val activeAccount: StoredAccountSummary?
        get() = accounts.firstOrNull { it.id == activeAccountId } ?: accounts.firstOrNull()

    val logsDisabled: Boolean
        get() = hasLoadedProfileData && !settings.valueFor("logs.enabled", fallback = true)
}

internal fun encodeDomainChangeId(type: DomainListType, domain: String): String =
    "${type.name}:$domain"

internal fun decodeDomainChangeId(id: String): Pair<DomainListType, String>? {
    val typeName = id.substringBefore(":", missingDelimiterValue = "")
    val domain = id.substringAfter(":", missingDelimiterValue = "")
    if (typeName.isEmpty() || domain.isEmpty()) return null
    val type = DomainListType.entries.firstOrNull { it.name == typeName } ?: return null
    return type to domain
}

internal data class LastChangeRecord(
    val kind: String,
    val id: String,
    val enabled: Boolean,
    val atMillis: Long,
    val title: String,
    val accountId: String? = null,
    val profileId: String? = null,
)

internal fun encodeLastChange(record: LastChangeRecord): String {
    val encodedTitle = URLEncoder.encode(record.title, "UTF-8")
    val fields = listOf(record.kind, record.id, record.enabled.toString(), record.atMillis.toString(), encodedTitle)
    return if (record.accountId != null && record.profileId != null) {
        (fields + listOf(record.accountId, record.profileId)).joinToString("|")
    } else {
        fields.joinToString("|")
    }
}

internal fun decodeLastChange(raw: String?): LastChangeRecord? {
    if (raw.isNullOrBlank()) return null
    val parts = raw.split("|", limit = 7)
    if (parts.size != 5 && parts.size != 7) return null
    val enabled = parts[2].toBooleanStrictOrNull() ?: return null
    val atMillis = parts[3].toLongOrNull() ?: return null
    val title = runCatching { URLDecoder.decode(parts[4], "UTF-8") }.getOrNull() ?: return null
    return LastChangeRecord(
        kind = parts[0],
        id = parts[1],
        enabled = enabled,
        atMillis = atMillis,
        title = title,
        accountId = parts.getOrNull(5),
        profileId = parts.getOrNull(6),
    )
}
