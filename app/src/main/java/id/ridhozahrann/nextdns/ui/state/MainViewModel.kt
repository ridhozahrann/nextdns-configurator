package id.ridhozahrann.nextdns.ui.state

import android.content.Context
import androidx.lifecycle.ViewModel
import java.net.URLDecoder
import java.net.URLEncoder
import androidx.lifecycle.ViewModelProvider
import id.ridhozahrann.nextdns.BuildConfig
import id.ridhozahrann.nextdns.core.backup.ProfileBackupManager
import id.ridhozahrann.nextdns.core.backup.ProfileConfigDiffSummary
import id.ridhozahrann.nextdns.core.backup.ProfileSnapshotRecord
import id.ridhozahrann.nextdns.core.backup.ProfileSnapshotSummary
import id.ridhozahrann.nextdns.core.errors.NextDnsException
import id.ridhozahrann.nextdns.core.i18n.AppStrings
import id.ridhozahrann.nextdns.core.storage.AccountsReadResult
import id.ridhozahrann.nextdns.core.storage.AndroidKeystoreApiKeyStore
import id.ridhozahrann.nextdns.core.storage.ApiKeyReadResult
import id.ridhozahrann.nextdns.core.storage.ApiKeyStore
import id.ridhozahrann.nextdns.core.storage.AppLockTimeout
import id.ridhozahrann.nextdns.core.storage.AppThemeMode
import id.ridhozahrann.nextdns.core.storage.PreferencesStore
import id.ridhozahrann.nextdns.core.storage.SharedPreferencesStore
import id.ridhozahrann.nextdns.core.storage.StoredAccountSummary
import id.ridhozahrann.nextdns.core.storage.StoredApiAccount
import id.ridhozahrann.nextdns.core.util.AndroidConnectivityPrivateDnsInspector
import id.ridhozahrann.nextdns.core.util.AndroidPrivateDnsStatus
import id.ridhozahrann.nextdns.core.util.AppUpdateChecker
import id.ridhozahrann.nextdns.core.util.GitHubAppUpdateChecker
import id.ridhozahrann.nextdns.core.util.KeyedDebouncer
import id.ridhozahrann.nextdns.core.util.NoopPrivateDnsInspector
import id.ridhozahrann.nextdns.core.util.PrivateDnsInspector
import id.ridhozahrann.nextdns.core.util.UpdateCheckResult
import id.ridhozahrann.nextdns.core.util.UpdateCheckState
import id.ridhozahrann.nextdns.core.util.normalizeDomainInput
import id.ridhozahrann.nextdns.core.util.parseBulkDomains
import id.ridhozahrann.nextdns.core.util.validateDomain
import id.ridhozahrann.nextdns.core.util.validateRewriteTarget
import id.ridhozahrann.nextdns.data.api.NextDnsApiClient
import id.ridhozahrann.nextdns.data.api.NextDnsRepository
import id.ridhozahrann.nextdns.data.guide.GuideReferenceRepo
import id.ridhozahrann.nextdns.data.guide.GuideSyncResult
import id.ridhozahrann.nextdns.data.guide.MultiRepoGuideRepository
import id.ridhozahrann.nextdns.data.guide.StaticYokoffingGuideRepository
import id.ridhozahrann.nextdns.data.guide.YokoffingDomainPack
import id.ridhozahrann.nextdns.data.guide.YokoffingGuideData
import id.ridhozahrann.nextdns.data.guide.YokoffingGuideRepository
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
import id.ridhozahrann.nextdns.data.model.HealthFixAction
import id.ridhozahrann.nextdns.data.model.HomeQueryRange
import id.ridhozahrann.nextdns.data.model.LiveLogRefreshInterval
import id.ridhozahrann.nextdns.data.model.LogReason
import id.ridhozahrann.nextdns.data.model.LogStatusFilter
import id.ridhozahrann.nextdns.data.model.NextDnsProfile
import id.ridhozahrann.nextdns.data.model.ParentalControlConfig
import id.ridhozahrann.nextdns.data.model.PrivacyConfig
import id.ridhozahrann.nextdns.data.model.ProfileFullConfig
import id.ridhozahrann.nextdns.data.model.RecreationConfig
import id.ridhozahrann.nextdns.data.model.RecreationWindow
import id.ridhozahrann.nextdns.data.model.SecurityConfig
import id.ridhozahrann.nextdns.data.model.SettingsConfig
import id.ridhozahrann.nextdns.data.model.TopDomainStat
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.cancel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import java.util.UUID
import java.util.concurrent.TimeUnit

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
    val isAdvancedMode: Boolean = false,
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

class MainViewModel(
    override val repository: NextDnsRepository,
    private val keyStore: ApiKeyStore,
    override val prefsStore: PreferencesStore,
    catalog: FeatureCatalog,
    override val guideRepository: YokoffingGuideRepository = StaticYokoffingGuideRepository(),
    private val privateDnsInspector: PrivateDnsInspector = NoopPrivateDnsInspector,
    private val updateChecker: AppUpdateChecker = GitHubAppUpdateChecker(),
    private val enableAutoUpdateCheck: Boolean = false,
    debounceMillis: Long = 350L,
    dispatcher: CoroutineDispatcher = Dispatchers.Main.immediate,
    override val clockMillis: () -> Long = { System.currentTimeMillis() },
) : ViewModel(), MainViewModelHost {

    override val scope = CoroutineScope(SupervisorJob() + dispatcher)
    override val debouncer = KeyedDebouncer(scope, debounceMillis)
    override val pendingBaselines = mutableMapOf<String, Boolean>()

    private var currentApiKey: String? = null
    private var storedAccounts: List<StoredApiAccount> = emptyList()
    private var restoreSessionJob: Job? = null
    private var accountSwitchJob: Job? = null
    private var profileCrudJob: Job? = null
    private var lastBackgroundedAtMillis: Long? = null
    private var profileSessionId: Long = 0L
    private var syncClearJob: Job? = null
    private var profileLoadJob: Job? = null
    private var dnsTestJob: Job? = null
    private var updateCheckJob: Job? = null
    private val activeMutationJobs = mutableSetOf<Job>()

    private val initialGuideRepo = GuideReferenceRepo.fromId(prefsStore.selectedGuideRepoId)

    private val _uiState = MutableStateFlow(
        AppUiState(
            privateDnsDeviceName = prefsStore.privateDnsDeviceName,
            isAdvancedMode = prefsStore.isAdvancedMode,
            showBetaFeatures = prefsStore.showBetaFeatures,
            themeMode = prefsStore.themeMode,
            homeQueryRange = HomeQueryRange.fromId(prefsStore.homeQueryRangeId),
            liveLogRefreshInterval = LiveLogRefreshInterval.fromId(prefsStore.liveLogRefreshIntervalId),
            catalog = catalog,
            selectedGuideRepo = initialGuideRepo,
            isCustomProtection = prefsStore.isCustomProtection,
            yokoffingGuide = guideRepository.loadInitialGuide(initialGuideRepo),
            selectedYokoffingTier = YokoffingTier.fromId(prefsStore.selectedYokoffingTierId),
            regionalBlocklistCode = prefsStore.regionalBlocklistCode,
            appLockEnabled = prefsStore.appLockEnabled,
            appLockTimeout = AppLockTimeout.fromId(prefsStore.appLockTimeoutId),
            hideAppPreview = prefsStore.hideAppPreview,
            isAppLocked = prefsStore.appLockEnabled,
            showHomeQuerySummary = prefsStore.showHomeQuerySummary,
            showHomeProtectionMode = prefsStore.showHomeProtectionMode,
            showHomeTroubleshooter = prefsStore.showHomeTroubleshooter,
        ),
    )
    override val uiStateFlow: MutableStateFlow<AppUiState> get() = _uiState
    val uiState: StateFlow<AppUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<UiEvent>(extraBufferCapacity = 16)
    override val eventsFlow: MutableSharedFlow<UiEvent> get() = _events
    val events: SharedFlow<UiEvent> = _events.asSharedFlow()

    private val logsController = LogsAnalyticsController(this)
    private val domainListController = DomainListController(this)
    private val backupCoordinator = BackupSnapshotCoordinator(this)
    private val guideController = GuideApplyCoordinator(this)

    init {
        restoreSession()
    }

    fun restoreSession() {
        restoreSessionJob?.cancel()
        restoreSessionJob = scope.launch {
            _uiState.update { it.copy(authStage = AuthStage.INITIALIZING, authError = null) }
            when (val read = keyStore.readAccountsDetailed()) {
                is AccountsReadResult.Found -> {
                    if (!prefsStore.onboardingCompleted) {
                        prefsStore.onboardingCompleted = true
                    }
                    storedAccounts = read.accounts
                    val primary = read.accounts.firstOrNull { it.id == read.activeAccountId }
                        ?: read.accounts.first()
                    _uiState.update {
                        it.copy(
                            accounts = accountSummaries(),
                            activeAccountId = primary.id,
                        )
                    }
                    try {
                        val profiles = repository.getProfiles(primary.apiKey)
                        activateAccountSession(primary, profiles, isInitialLoad = true)
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: NextDnsException) {
                        if (e.isUnauthorized) {
                            if (storedAccounts.size <= 1) {
                                keyStore.deleteApiKey()
                                storedAccounts = emptyList()
                                currentApiKey = null
                                _uiState.update {
                                    it.copy(
                                        authStage = AuthStage.UNAUTHENTICATED,
                                        isAuthenticating = false,
                                        accounts = emptyList(),
                                        activeAccountId = null,
                                        authError = e.localizedMessage(isEn()),
                                    )
                                }
                            } else {
                                var recovered: Pair<StoredApiAccount, List<NextDnsProfile>>? = null
                                for (candidate in storedAccounts.filterNot { it.id == primary.id }) {
                                    val candidateProfiles = runCatchingCancellable {
                                        repository.getProfiles(candidate.apiKey)
                                    }.getOrNull()
                                    if (candidateProfiles != null) {
                                        recovered = candidate to candidateProfiles
                                        break
                                    }
                                }
                                if (recovered != null) {
                                    val (fallback, fallbackProfiles) = recovered
                                    keyStore.saveAccounts(storedAccounts, fallback.id)
                                    activateAccountSession(fallback, fallbackProfiles, isInitialLoad = true)
                                    _events.tryEmit(
                                        UiEvent.ShowSnackbar(
                                            if (isEn()) {
                                                "API key for \"${displayNameFor(primary)}\" was unauthorized. Switched to \"${displayNameFor(fallback)}\"."
                                            } else {
                                                "API Key akun \"${displayNameFor(primary)}\" tidak valid. Beralih ke \"${displayNameFor(fallback)}\"."
                                            },
                                        ),
                                    )
                                } else {
                                    _uiState.update {
                                        it.copy(
                                            authStage = AuthStage.UNAUTHENTICATED,
                                            isAuthenticating = false,
                                            authError = e.localizedMessage(isEn()),
                                        )
                                    }
                                }
                            }
                        } else {
                            _uiState.update {
                                it.copy(
                                    authStage = AuthStage.CONNECTION_ERROR,
                                    isAuthenticating = false,
                                    authError = e.localizedMessage(true),
                                )
                            }
                        }
                    } catch (_: Exception) {
                        _uiState.update {
                            it.copy(
                                authStage = AuthStage.CONNECTION_ERROR,
                                isAuthenticating = false,
                                authError = s().sessionCheckFailedBody,
                            )
                        }
                    }
                }

                AccountsReadResult.NotFound -> {
                    storedAccounts = emptyList()
                    _uiState.update {
                        it.copy(
                            authStage = AuthStage.UNAUTHENTICATED,
                            accounts = emptyList(),
                            activeAccountId = null,
                            authError = null,
                        )
                    }
                }

                AccountsReadResult.CorruptedOrReset -> {
                    storedAccounts = emptyList()
                    _uiState.update {
                        it.copy(
                            authStage = AuthStage.UNAUTHENTICATED,
                            accounts = emptyList(),
                            activeAccountId = null,
                            authError = s().authKeystoreCorrupted,
                        )
                    }
                }

                AccountsReadResult.TransientError -> {
                    _uiState.update {
                        it.copy(
                            authStage = AuthStage.CONNECTION_ERROR,
                            isAuthenticating = false,
                            authError = s().authKeystoreTransientError,
                        )
                    }
                }
            }
        }
    }

    fun loginWithApiKey(rawKey: String, rawLabel: String = "") {
        val cleaned = rawKey.filterNot { it.isWhitespace() }
        val cleanedLabel = rawLabel.trim().take(32)
        if (cleaned.isEmpty()) {
            _uiState.update {
                it.copy(
                    authError = if (isEn()) "Enter your X-Api-Key first." else "Masukkan X-Api-Key terlebih dahulu.",
                )
            }
            return
        }
        scope.launch {
            _uiState.update { it.copy(isAuthenticating = true, authError = null) }
            try {
                val profiles = repository.getProfiles(cleaned)
                val existing = storedAccounts.firstOrNull { it.apiKey == cleaned }
                val targetAccount = if (existing != null) {
                    val updated = if (cleanedLabel.isNotEmpty()) existing.copy(label = cleanedLabel) else existing
                    storedAccounts = storedAccounts.map { if (it.id == existing.id) updated else it }
                    updated
                } else {
                    val created = StoredApiAccount(
                        id = generateAccountId(),
                        label = cleanedLabel,
                        apiKey = cleaned,
                    )
                    storedAccounts = storedAccounts + created
                    created
                }
                keyStore.saveAccounts(storedAccounts, targetAccount.id)
                activateAccountSession(targetAccount, profiles, isInitialLoad = true)
                if (profiles.isNotEmpty() && !prefsStore.onboardingCompleted) {
                    _uiState.update { it.copy(showOnboardingWizard = true) }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: NextDnsException) {
                _uiState.update {
                    it.copy(
                        authStage = AuthStage.UNAUTHENTICATED,
                        isAuthenticating = false,
                        authError = e.localizedMessage(isEn()),
                    )
                }
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(
                        authStage = AuthStage.UNAUTHENTICATED,
                        isAuthenticating = false,
                        authError = if (isEn()) {
                            "Could not verify API key. Check your internet connection."
                        } else {
                            "Gagal memverifikasi API Key. Periksa koneksi Anda."
                        },
                    )
                }
            }
        }
    }

    fun addAccount(
        rawLabel: String,
        rawApiKey: String,
        onError: (String) -> Unit = {},
        onSuccess: () -> Unit = {},
    ) {
        val cleanedKey = rawApiKey.filterNot { it.isWhitespace() }
        val cleanedLabel = rawLabel.trim().take(32)
        if (cleanedKey.length < 16) {
            onError(s().authApiKeyTooShort)
            return
        }
        val duplicate = storedAccounts.firstOrNull { it.apiKey == cleanedKey }
        if (duplicate != null) {
            val dupName = displayNameFor(duplicate)
            onError(
                if (isEn()) {
                    "This API key is already saved under \"$dupName\"."
                } else {
                    "API Key ini sudah tersimpan pada akun \"$dupName\"."
                },
            )
            return
        }

        accountSwitchJob?.cancel()
        accountSwitchJob = scope.launch {
            _uiState.update { it.copy(isSwitchingAccount = true) }
            try {
                val profiles = repository.getProfiles(cleanedKey)
                val newAccount = StoredApiAccount(
                    id = generateAccountId(),
                    label = cleanedLabel,
                    apiKey = cleanedKey,
                )
                storedAccounts = storedAccounts + newAccount
                keyStore.saveAccounts(storedAccounts, newAccount.id)
                activateAccountSession(newAccount, profiles, isInitialLoad = false)
                onSuccess()
                val addedName = displayNameFor(newAccount)
                _events.tryEmit(
                    UiEvent.ShowSnackbar(
                        if (isEn()) {
                            "Account \"$addedName\" added & active"
                        } else {
                            "Akun \"$addedName\" ditambahkan & aktif"
                        },
                    ),
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: NextDnsException) {
                _uiState.update { it.copy(isSwitchingAccount = false) }
                onError(e.localizedMessage(isEn()))
            } catch (_: Exception) {
                _uiState.update { it.copy(isSwitchingAccount = false) }
                onError(
                    if (isEn()) {
                        "Could not verify API key. Check your internet connection."
                    } else {
                        "Gagal memverifikasi API Key. Periksa koneksi Anda."
                    },
                )
            }
        }
    }

    fun switchAccount(
        accountId: String,
        onDone: () -> Unit = {},
    ) {
        if (_uiState.value.activeAccountId == accountId &&
            _uiState.value.authStage == AuthStage.AUTHENTICATED
        ) {
            onDone()
            return
        }
        val target = storedAccounts.firstOrNull { it.id == accountId } ?: return
        accountSwitchJob?.cancel()
        accountSwitchJob = scope.launch {
            _uiState.update { it.copy(isSwitchingAccount = true) }
            try {
                val profiles = repository.getProfiles(target.apiKey)
                keyStore.saveAccounts(storedAccounts, target.id)
                activateAccountSession(target, profiles, isInitialLoad = false)
                onDone()
                val switchedName = displayNameFor(target)
                _events.tryEmit(
                    UiEvent.ShowSnackbar(
                        if (isEn()) {
                            "Switched to \"$switchedName\""
                        } else {
                            "Beralih ke akun \"$switchedName\""
                        },
                    ),
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: NextDnsException) {
                _uiState.update { it.copy(isSwitchingAccount = false) }
                val targetName = displayNameFor(target)
                _events.tryEmit(
                    UiEvent.ShowSnackbar(
                        if (e.isUnauthorized) {
                            if (isEn()) {
                                "API key for \"$targetName\" is unauthorized or revoked."
                            } else {
                                "API Key akun \"$targetName\" tidak valid atau dicabut."
                            }
                        } else {
                            e.localizedMessage(isEn())
                        },
                    ),
                )
            } catch (_: Exception) {
                _uiState.update { it.copy(isSwitchingAccount = false) }
                _events.tryEmit(
                    UiEvent.ShowSnackbar(
                        if (isEn()) {
                            "Could not switch account. Check your connection."
                        } else {
                            "Gagal berpindah akun. Periksa koneksi Anda."
                        },
                    ),
                )
            }
        }
    }

    fun renameAccount(
        accountId: String,
        rawLabel: String,
        onError: (String) -> Unit = {},
        onSuccess: () -> Unit = {},
    ) {
        val cleaned = rawLabel.trim().take(32)
        if (cleaned.isEmpty()) {
            onError(s().accountLabelEmptyError)
            return
        }
        if (storedAccounts.none { it.id == accountId }) return
        storedAccounts = storedAccounts.map { if (it.id == accountId) it.copy(label = cleaned) else it }
        _uiState.update { it.copy(accounts = accountSummaries()) }
        scope.launch {
            keyStore.saveAccounts(storedAccounts, _uiState.value.activeAccountId)
            onSuccess()
            _events.tryEmit(
                UiEvent.ShowSnackbar(
                    if (isEn()) "Account renamed to \"$cleaned\"" else "Nama akun diubah menjadi \"$cleaned\"",
                ),
            )
        }
    }

    fun removeAccount(
        accountId: String,
        onDone: () -> Unit = {},
    ) {
        val target = storedAccounts.firstOrNull { it.id == accountId } ?: return
        val removedName = displayNameFor(target)
        val remaining = storedAccounts.filterNot { it.id == accountId }
        val wasActive = _uiState.value.activeAccountId == accountId
        prefsStore.writeActiveProfileIdForAccount(accountId, null)
        if (wasActive) rememberActiveProfileForTile(null)

        if (remaining.isEmpty()) {
            onDone()
            logout()
            return
        }

        if (!wasActive) {
            storedAccounts = remaining
            _uiState.update { it.copy(accounts = accountSummaries()) }
            scope.launch {
                keyStore.saveAccounts(remaining, _uiState.value.activeAccountId)
                onDone()
                _events.tryEmit(
                    UiEvent.ShowSnackbar(
                        if (isEn()) "Account \"$removedName\" removed" else "Akun \"$removedName\" dihapus",
                    ),
                )
            }
            return
        }

        profileSessionId++
        logsController.bumpQueryVersion()
        cancelActiveProfileJobs()
        profileCrudJob?.cancel()
        accountSwitchJob?.cancel()
        val next = remaining.first()
        storedAccounts = remaining
        currentApiKey = null
        accountSwitchJob = scope.launch {
            _uiState.update { it.copy(isSwitchingAccount = true) }
            keyStore.saveAccounts(remaining, next.id)
            try {
                val profiles = repository.getProfiles(next.apiKey)
                activateAccountSession(next, profiles, isInitialLoad = false)
                onDone()
                val nextName = displayNameFor(next)
                _events.tryEmit(
                    UiEvent.ShowSnackbar(
                        if (isEn()) {
                            "Removed \"$removedName\" · switched to \"$nextName\""
                        } else {
                            "Akun \"$removedName\" dihapus · beralih ke \"$nextName\""
                        },
                    ),
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: NextDnsException) {
                _uiState.update {
                    it.copy(
                        authStage = AuthStage.UNAUTHENTICATED,
                        isSwitchingAccount = false,
                        accounts = accountSummaries(),
                        activeAccountId = next.id,
                        profiles = emptyList(),
                        activeProfile = null,
                        authError = e.localizedMessage(isEn()),
                    )
                }
                onDone()
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(
                        authStage = AuthStage.UNAUTHENTICATED,
                        isSwitchingAccount = false,
                        accounts = accountSummaries(),
                        activeAccountId = next.id,
                        profiles = emptyList(),
                        activeProfile = null,
                        authError = if (isEn()) {
                            "Removed \"$removedName\", but could not connect to \"${displayNameFor(next)}\"."
                        } else {
                            "Akun \"$removedName\" dihapus, tetapi gagal terhubung ke \"${displayNameFor(next)}\"."
                        },
                    )
                }
                onDone()
            }
        }
    }

    fun clearAuthError() {
        if (_uiState.value.authError != null) {
            _uiState.update { it.copy(authError = null) }
        }
    }

    override fun currentApiKey(): String? = currentApiKey
    override fun currentProfileSessionId(): Long = profileSessionId
    override fun isEn(): Boolean = true
    override fun apiLocale(): String = "en"
    override fun s(): AppStrings = AppStrings.En

    private fun accountSummaries(): List<StoredAccountSummary> = storedAccounts.map { it.toSummary() }

    private fun generateAccountId(): String =
        "acct_${UUID.randomUUID().toString().replace("-", "").take(12)}"

    private fun displayNameFor(account: StoredApiAccount): String {
        if (account.label.isNotBlank()) return account.label
        if (storedAccounts.size <= 1) return s().defaultAccountLabel
        val idx = storedAccounts.indexOfFirst { it.id == account.id }.coerceAtLeast(0)
        return "${s().accountLabelPrefix} ${idx + 1}"
    }

    override fun requireEditableProfile(): NextDnsProfile? {
        val profile = _uiState.value.activeProfile ?: return null
        val state = _uiState.value
        if (!state.hasLoadedProfileData && (state.isLoadingConfig || state.configError != null)) {
            _events.tryEmit(UiEvent.ShowSnackbar(state.configError ?: s().profileHealthLoading))
            return null
        }
        if (!profile.canEditSettings) {
            _events.tryEmit(UiEvent.ShowSnackbar(s().viewerReadOnlyActionBlocked))
            return null
        }
        return profile
    }

    override fun launchProfileMutation(block: suspend CoroutineScope.() -> Unit): Job {
        lateinit var job: Job
        job = scope.launch(block = block)
        activeMutationJobs.add(job)
        job.invokeOnCompletion { activeMutationJobs.remove(job) }
        return job
    }

    private fun cancelActiveProfileJobs() {
        debouncer.cancelAll()
        pendingBaselines.clear()
        profileLoadJob?.cancel()
        logsController.cancelJobs()
        dnsTestJob?.cancel()
        dnsTestJob = null
        domainListController.cancelJobs()
        backupCoordinator.cancelJobs()
        activeMutationJobs.toList().forEach { it.cancel() }
        activeMutationJobs.clear()
    }

    private fun activateAccountSession(
        account: StoredApiAccount,
        profiles: List<NextDnsProfile>,
        isInitialLoad: Boolean = false,
    ) {
        cancelActiveProfileJobs()
        profileCrudJob?.cancel()
        profileSessionId++
        logsController.bumpQueryVersion()
        currentApiKey = account.apiKey

        if (profiles.isEmpty()) {
            prefsStore.writeActiveProfileIdForAccount(account.id, null)
            rememberActiveProfileForTile(null)
            _uiState.update {
                it.copy(
                    authStage = AuthStage.NO_PROFILES,
                    isAuthenticating = false,
                    isSwitchingAccount = false,
                    authError = null,
                    accounts = accountSummaries(),
                    activeAccountId = account.id,
                    profiles = emptyList(),
                    activeProfile = null,
                    isMutatingProfile = false,
                    isTestingDnsConnection = false,
                    lastChangeTitle = null,
                    lastChangeEnabled = null,
                    lastChangeAtMillis = null,
                    syncStatus = SyncStatus.Idle,
                    hasLoadedProfileData = false,
                    lastLoadedAtMillis = null,
                    partialLoadWarning = null,
                    isApplyingGuidePreset = false,
                    applyProgressLabel = null,
                    configError = null,
                    security = SecurityConfig.EMPTY,
                    privacy = PrivacyConfig.EMPTY,
                    parentalControl = ParentalControlConfig.EMPTY,
                    settings = SettingsConfig.EMPTY,
                    denylist = emptyList(),
                    allowlist = emptyList(),
                    rewrites = emptyList(),
                    activeListType = DomainListType.DENYLIST,
                    listSearchQuery = "",
                    logStatusFilter = LogStatusFilter.ALL,
                    logSearchQuery = "",
                    logs = emptyList(),
                    nextCursor = null,
                    lastLogsLoadedAtMillis = null,
                    isLoadingLogs = false,
                    isLoadingMoreLogs = false,
                    logsLoadError = null,
                    logsLoadMoreError = null,
                    logsCapReached = false,
                    logDeviceFilterId = null,
                    logDeviceFilterLabel = null,
                    logReasonFilter = null,
                    topDomainsByReason = emptyList(),
                    isLoadingTopDomainsByReason = false,
                    analytics = AnalyticsStatusSummary.EMPTY,
                    analyticsLoadedAtMillis = null,
                    deviceAnalytics = null,
                    deviceAnalyticsLoadedAtMillis = null,
                    isLoadingHomeAnalytics = false,
                    detailedAnalytics = DetailedAnalytics.EMPTY,
                    isLoadingDetailedAnalytics = false,
                    hasLoadedDetailedAnalytics = false,
                    detailedAnalyticsError = null,
                    recentBlockedLogs = emptyList(),
                    isLoadingRecentBlocked = false,
                    recentBlockedLoadError = null,
                    compareLeftProfileId = null,
                    compareRightProfileId = null,
                    compareLeftConfig = null,
                    compareRightConfig = null,
                    isLoadingProfileComparison = false,
                    profileComparisonError = null,
                    dnsConnectionTest = null,
                    dnsConnectionError = null,
                    dnsConnectionCheckedAtMillis = null,
                )
            }
            if (isInitialLoad) {
                syncYokoffingGuideIfStale()
                checkForAppUpdatesIfStale()
            }
            return
        }

        val savedProfileId = prefsStore.readActiveProfileIdForAccount(account.id)
        val selected = profiles.firstOrNull { it.id == savedProfileId } ?: profiles.first()
        prefsStore.writeActiveProfileIdForAccount(account.id, selected.id)
        rememberActiveProfileForTile(selected)
        val nextSnapshots = backupCoordinator.loadSnapshotSummariesFor(selected.id)
        val lastChange = lastChangeFor(account.id, selected.id)

        _uiState.update {
            it.copy(
                authStage = AuthStage.AUTHENTICATED,
                isAuthenticating = false,
                isSwitchingAccount = false,
                authError = null,
                accounts = accountSummaries(),
                activeAccountId = account.id,
                profiles = profiles,
                activeProfile = selected,
                isMutatingProfile = false,
                isTestingDnsConnection = false,
                lastChangeTitle = lastChange?.title,
                lastChangeEnabled = lastChange?.enabled,
                lastChangeAtMillis = lastChange?.atMillis,
                syncStatus = SyncStatus.Idle,
                hasLoadedProfileData = false,
                lastLoadedAtMillis = null,
                partialLoadWarning = null,
                isApplyingGuidePreset = false,
                applyProgressLabel = null,
                configError = null,
                security = SecurityConfig.EMPTY,
                privacy = PrivacyConfig.EMPTY,
                parentalControl = ParentalControlConfig.EMPTY,
                settings = SettingsConfig.EMPTY,
                denylist = emptyList(),
                allowlist = emptyList(),
                rewrites = emptyList(),
                activeListType = DomainListType.DENYLIST,
                listSearchQuery = "",
                logStatusFilter = LogStatusFilter.ALL,
                logSearchQuery = "",
                logs = emptyList(),
                nextCursor = null,
                lastLogsLoadedAtMillis = null,
                isLoadingLogs = false,
                isLoadingMoreLogs = false,
                logsLoadError = null,
                logsLoadMoreError = null,
                logsCapReached = false,
                logDeviceFilterId = null,
                logDeviceFilterLabel = null,
                logReasonFilter = null,
                topDomainsByReason = emptyList(),
                isLoadingTopDomainsByReason = false,
                analytics = AnalyticsStatusSummary.EMPTY,
                analyticsLoadedAtMillis = null,
                deviceAnalytics = null,
                deviceAnalyticsLoadedAtMillis = null,
                isLoadingHomeAnalytics = false,
                detailedAnalytics = DetailedAnalytics.EMPTY,
                isLoadingDetailedAnalytics = false,
                hasLoadedDetailedAnalytics = false,
                detailedAnalyticsError = null,
                recentBlockedLogs = emptyList(),
                isLoadingRecentBlocked = false,
                recentBlockedLoadError = null,
                compareLeftProfileId = null,
                compareRightProfileId = null,
                compareLeftConfig = null,
                compareRightConfig = null,
                isLoadingProfileComparison = false,
                profileComparisonError = null,
                profileSnapshots = nextSnapshots,
                dnsConnectionTest = null,
                dnsConnectionError = null,
                dnsConnectionCheckedAtMillis = null,
                androidPrivateDns = privateDnsInspector.inspect(),
            )
        }
        loadAllForActiveProfile()
        ensureHomeAnalyticsLoaded()
        if (isInitialLoad) {
            syncYokoffingGuideIfStale()
            checkForAppUpdatesIfStale()
        }
    }

    fun selectProfile(profile: NextDnsProfile) {
        if (_uiState.value.activeProfile?.id == profile.id &&
            _uiState.value.authStage == AuthStage.AUTHENTICATED
        ) return
        profileSessionId++
        logsController.bumpQueryVersion()
        cancelActiveProfileJobs()
        val currentAccId = _uiState.value.activeAccountId
        if (currentAccId != null) {
            prefsStore.writeActiveProfileIdForAccount(currentAccId, profile.id)
        } else {
            prefsStore.activeProfileId = profile.id
        }
        rememberActiveProfileForTile(profile)
        val nextSnapshots = backupCoordinator.loadSnapshotSummariesFor(profile.id)
        val lastChange = lastChangeFor(currentAccId, profile.id)
        _uiState.update {
            it.copy(
                authStage = AuthStage.AUTHENTICATED,
                activeProfile = profile,
                isTestingDnsConnection = false,
                lastChangeTitle = lastChange?.title,
                lastChangeEnabled = lastChange?.enabled,
                lastChangeAtMillis = lastChange?.atMillis,
                syncStatus = SyncStatus.Idle,
                hasLoadedProfileData = false,
                lastLoadedAtMillis = null,
                partialLoadWarning = null,
                isApplyingGuidePreset = false,
                applyProgressLabel = null,
                configError = null,
                security = SecurityConfig.EMPTY,
                privacy = PrivacyConfig.EMPTY,
                parentalControl = ParentalControlConfig.EMPTY,
                settings = SettingsConfig.EMPTY,
                denylist = emptyList(),
                allowlist = emptyList(),
                rewrites = emptyList(),
                activeListType = DomainListType.DENYLIST,
                listSearchQuery = "",
                logStatusFilter = LogStatusFilter.ALL,
                logSearchQuery = "",
                logs = emptyList(),
                nextCursor = null,
                lastLogsLoadedAtMillis = null,
                isLoadingLogs = false,
                isLoadingMoreLogs = false,
                logsLoadError = null,
                logsLoadMoreError = null,
                logsCapReached = false,
                logDeviceFilterId = null,
                logDeviceFilterLabel = null,
                logReasonFilter = null,
                topDomainsByReason = emptyList(),
                isLoadingTopDomainsByReason = false,
                analytics = AnalyticsStatusSummary.EMPTY,
                analyticsLoadedAtMillis = null,
                deviceAnalytics = null,
                deviceAnalyticsLoadedAtMillis = null,
                isLoadingHomeAnalytics = false,
                detailedAnalytics = DetailedAnalytics.EMPTY,
                isLoadingDetailedAnalytics = false,
                hasLoadedDetailedAnalytics = false,
                detailedAnalyticsError = null,
                recentBlockedLogs = emptyList(),
                isLoadingRecentBlocked = false,
                recentBlockedLoadError = null,
                compareLeftProfileId = null,
                compareRightProfileId = null,
                compareLeftConfig = null,
                compareRightConfig = null,
                isLoadingProfileComparison = false,
                profileComparisonError = null,
                profileSnapshots = nextSnapshots,
                androidPrivateDns = privateDnsInspector.inspect(),
            )
        }
        loadAllForActiveProfile()
        ensureHomeAnalyticsLoaded()
    }

    fun createProfile(
        rawName: String,
        onError: (String) -> Unit = {},
        onSuccess: () -> Unit = {},
    ) {
        val name = rawName.trim()
        if (name.isEmpty()) {
            onError(s().profileNameEmptyError)
            return
        }
        val apiKey = currentApiKey ?: return
        if (_uiState.value.isMutatingProfile) return

        profileCrudJob = scope.launch {
            _uiState.update { it.copy(isMutatingProfile = true) }
            markSaving()
            try {
                val created = repository.createProfile(apiKey, name)
                if (!isActive) return@launch
                val updatedProfiles = _uiState.value.profiles + created
                _uiState.update {
                    it.copy(
                        isMutatingProfile = false,
                        profiles = updatedProfiles,
                    )
                }
                markSaved(if (isEn()) "Profile created" else "Profil dibuat")
                onSuccess()
                selectProfile(created)
                _events.tryEmit(
                    UiEvent.ShowSnackbar(
                        if (isEn()) "Profile \"${created.name}\" created" else "Profil \"${created.name}\" berhasil dibuat",
                    ),
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: NextDnsException) {
                if (!isActive) return@launch
                _uiState.update { it.copy(isMutatingProfile = false) }
                markError()
                val msg = e.localizedMessage(isEn())
                onError(msg)
                _events.tryEmit(UiEvent.ShowSnackbar(msg))
            } catch (_: Exception) {
                if (!isActive) return@launch
                _uiState.update { it.copy(isMutatingProfile = false) }
                markError()
                val msg = if (isEn()) "Failed to create profile." else "Gagal membuat profil baru."
                onError(msg)
                _events.tryEmit(UiEvent.ShowSnackbar(msg))
            }
        }
    }

    fun renameProfile(
        profile: NextDnsProfile,
        rawName: String,
        onError: (String) -> Unit = {},
        onSuccess: () -> Unit = {},
    ) {
        if (!profile.isOwner) {
            val msg = s().ownerOnlyRenameProfile
            onError(msg)
            _events.tryEmit(UiEvent.ShowSnackbar(msg))
            return
        }
        val name = rawName.trim()
        if (name.isEmpty()) {
            onError(s().profileNameEmptyError)
            return
        }
        if (name == profile.name) {
            onSuccess()
            return
        }
        val apiKey = currentApiKey ?: return
        if (_uiState.value.isMutatingProfile) return

        profileCrudJob = scope.launch {
            _uiState.update { it.copy(isMutatingProfile = true) }
            markSaving()
            try {
                repository.renameProfile(apiKey, profile.id, name)
                if (!isActive) return@launch
                val renamed = profile.copy(name = name)
                if (_uiState.value.activeProfile?.id == profile.id) {
                    prefsStore.activeProfileName = name
                }
                _uiState.update { state ->
                    state.copy(
                        isMutatingProfile = false,
                        profiles = state.profiles.map { if (it.id == profile.id) renamed else it },
                        activeProfile = if (state.activeProfile?.id == profile.id) renamed else state.activeProfile,
                    )
                }
                markSaved(if (isEn()) "Profile renamed" else "Nama profil diperbarui")
                onSuccess()
                _events.tryEmit(
                    UiEvent.ShowSnackbar(
                        if (isEn()) "Renamed profile to \"$name\"" else "Nama profil diubah menjadi \"$name\"",
                    ),
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: NextDnsException) {
                if (!isActive) return@launch
                _uiState.update { it.copy(isMutatingProfile = false) }
                markError()
                val msg = e.localizedMessage(isEn())
                onError(msg)
                _events.tryEmit(UiEvent.ShowSnackbar(msg))
            } catch (_: Exception) {
                if (!isActive) return@launch
                _uiState.update { it.copy(isMutatingProfile = false) }
                markError()
                val msg = if (isEn()) "Failed to rename profile." else "Gagal mengubah nama profil."
                onError(msg)
                _events.tryEmit(UiEvent.ShowSnackbar(msg))
            }
        }
    }

    fun deleteProfile(
        profile: NextDnsProfile,
        onSuccess: () -> Unit = {},
    ) {
        val currentProfiles = _uiState.value.profiles
        if (profile.isOwner && currentProfiles.size <= 1) {
            _events.tryEmit(UiEvent.ShowSnackbar(s().cannotDeleteLastProfile))
            return
        }
        val apiKey = currentApiKey ?: return
        if (_uiState.value.isMutatingProfile) return

        profileCrudJob = scope.launch {
            _uiState.update { it.copy(isMutatingProfile = true) }
            markSaving()
            try {
                repository.deleteProfile(apiKey, profile.id)
                if (!isActive) return@launch
                val remaining = _uiState.value.profiles.filterNot { it.id == profile.id }
                val wasActive = _uiState.value.activeProfile?.id == profile.id
                prefsStore.writeProfileSnapshotsJson(profile.id, null)
                if (remaining.isEmpty()) {
                    profileSessionId++
                    logsController.bumpQueryVersion()
                    cancelActiveProfileJobs()
                    val currentAccId = _uiState.value.activeAccountId
                    if (currentAccId != null) {
                        prefsStore.writeActiveProfileIdForAccount(currentAccId, null)
                    } else {
                        prefsStore.activeProfileId = null
                    }
                    rememberActiveProfileForTile(null)
                    onSuccess()
                    _uiState.update {
                        AppUiState(
                            authStage = AuthStage.NO_PROFILES,
                            authError = if (isEn()) {
                                "Left shared profile \"${profile.name}\". This account has no remaining profiles."
                            } else {
                                "Keluar dari profil bersama \"${profile.name}\". Akun ini belum memiliki profil lain."
                            },
                            accounts = it.accounts,
                            activeAccountId = it.activeAccountId,
                            privateDnsDeviceName = it.privateDnsDeviceName,
                            isAdvancedMode = it.isAdvancedMode,
                            showBetaFeatures = it.showBetaFeatures,
                            themeMode = it.themeMode,
                            homeQueryRange = it.homeQueryRange,
                            liveLogRefreshInterval = it.liveLogRefreshInterval,
                            catalog = it.catalog,
                            selectedGuideRepo = it.selectedGuideRepo,
                            isCustomProtection = it.isCustomProtection,
                            yokoffingGuide = it.yokoffingGuide,
                            selectedYokoffingTier = it.selectedYokoffingTier,
                            regionalBlocklistCode = it.regionalBlocklistCode,
                            appLockEnabled = it.appLockEnabled,
                            appLockTimeout = it.appLockTimeout,
                            hideAppPreview = it.hideAppPreview,
                            showHomeQuerySummary = it.showHomeQuerySummary,
                            showHomeProtectionMode = it.showHomeProtectionMode,
                            showHomeTroubleshooter = it.showHomeTroubleshooter,
                        )
                    }
                    return@launch
                }
                _uiState.update { state ->
                    state.copy(
                        isMutatingProfile = false,
                        profiles = remaining,
                    )
                }
                if (_uiState.value.compareLeftProfileId == profile.id ||
                    _uiState.value.compareRightProfileId == profile.id
                ) {
                    backupCoordinator.clearProfileComparison()
                }
                markSaved(
                    if (profile.isOwner) {
                        if (isEn()) "Profile deleted" else "Profil dihapus"
                    } else {
                        if (isEn()) "Left profile" else "Keluar dari profil"
                    },
                )
                onSuccess()
                if (wasActive) {
                    selectProfile(remaining.first())
                }
                _events.tryEmit(
                    UiEvent.ShowSnackbar(
                        if (profile.isOwner) {
                            if (isEn()) "Profile \"${profile.name}\" deleted" else "Profil \"${profile.name}\" dihapus"
                        } else {
                            if (isEn()) "Left shared profile \"${profile.name}\"" else "Keluar dari profil \"${profile.name}\""
                        },
                    ),
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: NextDnsException) {
                if (!isActive) return@launch
                _uiState.update { it.copy(isMutatingProfile = false) }
                markError()
                _events.tryEmit(UiEvent.ShowSnackbar(e.localizedMessage(isEn())))
            } catch (_: Exception) {
                if (!isActive) return@launch
                _uiState.update { it.copy(isMutatingProfile = false) }
                markError()
                _events.tryEmit(
                    UiEvent.ShowSnackbar(
                        if (isEn()) "Failed to delete profile." else "Gagal menghapus profil.",
                    ),
                )
            }
        }
    }

    fun logout() {
        profileSessionId++
        logsController.bumpQueryVersion()
        cancelActiveProfileJobs()
        restoreSessionJob?.cancel()
        accountSwitchJob?.cancel()
        profileCrudJob?.cancel()
        guideController.cancelJobs()
        lastBackgroundedAtMillis = null
        val accountsToClear = storedAccounts
        storedAccounts = emptyList()
        currentApiKey = null
        prefsStore.lastChangeEncoded = null
        scope.launch {
            keyStore.deleteApiKey()
            accountsToClear.forEach { prefsStore.writeActiveProfileIdForAccount(it.id, null) }
            rememberActiveProfileForTile(null)
            _uiState.update {
                AppUiState(
                    authStage = AuthStage.UNAUTHENTICATED,
                    privateDnsDeviceName = it.privateDnsDeviceName,
                    isAdvancedMode = it.isAdvancedMode,
                    showBetaFeatures = it.showBetaFeatures,
                    themeMode = it.themeMode,
                    homeQueryRange = it.homeQueryRange,
                    liveLogRefreshInterval = it.liveLogRefreshInterval,
                    catalog = it.catalog,
                    selectedGuideRepo = it.selectedGuideRepo,
                    isCustomProtection = it.isCustomProtection,
                    yokoffingGuide = it.yokoffingGuide,
                    selectedYokoffingTier = it.selectedYokoffingTier,
                    regionalBlocklistCode = it.regionalBlocklistCode,
                    appLockEnabled = it.appLockEnabled,
                    appLockTimeout = it.appLockTimeout,
                    hideAppPreview = it.hideAppPreview,
                    isAppLocked = false,
                    showHomeQuerySummary = it.showHomeQuerySummary,
                    showHomeProtectionMode = it.showHomeProtectionMode,
                    showHomeTroubleshooter = it.showHomeTroubleshooter,
                )
            }
        }
    }

    fun setPrivateDnsDeviceName(rawName: String) {
        val cleaned = rawName.take(64)
        prefsStore.privateDnsDeviceName = cleaned
        _uiState.update { it.copy(privateDnsDeviceName = cleaned) }
    }

    fun setAdvancedMode(enabled: Boolean) {
        prefsStore.isAdvancedMode = enabled
        _uiState.update { it.copy(isAdvancedMode = enabled) }
    }

    fun setShowHomeQuerySummary(visible: Boolean) {
        prefsStore.showHomeQuerySummary = visible
        _uiState.update { it.copy(showHomeQuerySummary = visible) }
    }

    fun setShowHomeProtectionMode(visible: Boolean) {
        prefsStore.showHomeProtectionMode = visible
        _uiState.update { it.copy(showHomeProtectionMode = visible) }
    }

    fun setShowHomeTroubleshooter(visible: Boolean) {
        prefsStore.showHomeTroubleshooter = visible
        _uiState.update { it.copy(showHomeTroubleshooter = visible) }
    }

    private fun rememberActiveProfileForTile(profile: NextDnsProfile?) {
        prefsStore.activeProfileId = profile?.id
        prefsStore.activeProfileName = profile?.name
    }

    private fun lastChangeFor(accountId: String?, profileId: String?): LastChangeRecord? {
        if (accountId == null || profileId == null) return null
        return decodeLastChange(prefsStore.lastChangeEncoded)
            ?.takeIf { it.accountId == accountId && it.profileId == profileId }
    }

    override fun recordLastChange(kind: String, id: String, enabled: Boolean, title: String) {
        val state = _uiState.value
        val accountId = state.activeAccountId ?: return
        val profileId = state.activeProfile?.id ?: return
        val now = clockMillis()
        prefsStore.lastChangeEncoded = encodeLastChange(
            LastChangeRecord(kind, id, enabled, now, title, accountId, profileId)
        )
        _uiState.update {
            it.copy(lastChangeTitle = title, lastChangeEnabled = enabled, lastChangeAtMillis = now)
        }
    }

    override fun clearLastChange() {
        prefsStore.lastChangeEncoded = null
        _uiState.update {
            it.copy(lastChangeTitle = null, lastChangeEnabled = null, lastChangeAtMillis = null)
        }
    }

    fun undoLastChange() {
        val profile = requireEditableProfile() ?: return
        val record = lastChangeFor(_uiState.value.activeAccountId, profile.id) ?: return
        prefsStore.lastChangeEncoded = null
        _uiState.update {
            it.copy(lastChangeTitle = null, lastChangeEnabled = null, lastChangeAtMillis = null)
        }
        val inverse = !record.enabled
        when (record.kind) {
            "section" -> {
                val section = record.id.substringBefore(":")
                val key = record.id.substringAfter(":", missingDelimiterValue = "")
                if (key.isNotEmpty()) {
                    toggleSectionBoolean(section, key, inverse, record.title, fromUndo = true)
                }
            }
            "blocklist" -> toggleBlocklist(record.id, inverse, record.title, fromUndo = true)
            "native" -> toggleNativeTracker(record.id, inverse, record.title, fromUndo = true)
            "parentalCategory" -> toggleParentalCategory(record.id, inverse, record.title, fromUndo = true)
            "parentalService" -> toggleParentalService(record.id, inverse, record.title, fromUndo = true)
            "tld" -> toggleTld(record.id, inverse, fromUndo = true)
            "domainAdd" -> decodeDomainChangeId(record.id)?.let { (type, domain) ->
                domainListController.deleteDomain(type, domain, fromUndo = true)
            }
            "domainDelete" -> decodeDomainChangeId(record.id)?.let { (type, domain) ->
                domainListController.restoreDomain(type, domain, record.enabled)
            }
            "domainActive" -> decodeDomainChangeId(record.id)?.let { (type, domain) ->
                domainListController.toggleDomainActive(type, domain, inverse, fromUndo = true)
            }
        }
    }

    fun setShowBetaFeatures(enabled: Boolean) {
        prefsStore.showBetaFeatures = enabled
        _uiState.update { it.copy(showBetaFeatures = enabled) }
    }

    fun setThemeMode(mode: AppThemeMode) {
        prefsStore.themeMode = mode
        _uiState.update { it.copy(themeMode = mode) }
    }

    fun setLiveLogRefreshInterval(interval: LiveLogRefreshInterval) {
        prefsStore.liveLogRefreshIntervalId = interval.id
        _uiState.update { it.copy(liveLogRefreshInterval = interval) }
    }

    fun setAppLockEnabled(enabled: Boolean) {
        prefsStore.appLockEnabled = enabled
        lastBackgroundedAtMillis = null
        _uiState.update { it.copy(appLockEnabled = enabled, isAppLocked = false) }
        _events.tryEmit(
            UiEvent.ShowSnackbar(
                if (enabled) s().appLockEnabledToast else s().appLockDisabledToast,
            ),
        )
    }

    fun setAppLockTimeout(timeout: AppLockTimeout) {
        prefsStore.appLockTimeoutId = timeout.id
        _uiState.update { it.copy(appLockTimeout = timeout) }
    }

    fun setHideAppPreview(enabled: Boolean) {
        prefsStore.hideAppPreview = enabled
        _uiState.update { it.copy(hideAppPreview = enabled) }
    }

    fun unlockApp() {
        lastBackgroundedAtMillis = null
        if (_uiState.value.isAppLocked) {
            _uiState.update { it.copy(isAppLocked = false) }
        }
    }

    fun onAppBackgrounded(elapsedRealtimeMillis: Long) {
        if (!_uiState.value.appLockEnabled) {
            lastBackgroundedAtMillis = null
            return
        }
        lastBackgroundedAtMillis = elapsedRealtimeMillis
    }

    fun onAppForegrounded(
        elapsedRealtimeMillis: Long,
        biometricStillAvailable: Boolean = true,
    ) {
        val state = _uiState.value
        if (!state.appLockEnabled || !biometricStillAvailable) {
            lastBackgroundedAtMillis = null
            if (state.isAppLocked) {
                _uiState.update { it.copy(isAppLocked = false) }
            }
            return
        }
        if (state.isAppLocked) return
        val bgAt = lastBackgroundedAtMillis
        lastBackgroundedAtMillis = null
        if (bgAt != null) {
            val elapsed = (elapsedRealtimeMillis - bgAt).coerceAtLeast(0L)
            if (elapsed >= state.appLockTimeout.timeoutMillis) {
                _uiState.update { it.copy(isAppLocked = true) }
            }
        }
    }

    fun setRegionalBlocklistCode(code: String?) {
        val cleaned = code?.trim()?.takeIf { it.isNotEmpty() }
        prefsStore.regionalBlocklistCode = cleaned
        _uiState.update { it.copy(regionalBlocklistCode = cleaned) }
    }

    private fun checkForAppUpdatesIfStale(nowMillis: Long = System.currentTimeMillis()) {
        if (!enableAutoUpdateCheck) return
        val lastChecked = prefsStore.lastUpdateCheckMillis ?: 0L
        if (lastChecked > 0L && (nowMillis - lastChecked) < AUTO_UPDATE_CHECK_INTERVAL_MS) return
        checkForAppUpdates(silent = true)
    }

    fun checkForAppUpdates(
        currentVersion: String = BuildConfig.VERSION_NAME,
        silent: Boolean = false,
    ) {
        if (silent && _uiState.value.updateCheckState is UpdateCheckState.UpdateAvailable) return
        updateCheckJob?.cancel()
        updateCheckJob = scope.launch {
            if (!silent) {
                _uiState.update { it.copy(updateCheckState = UpdateCheckState.Checking) }
            }
            try {
                val res = updateChecker.checkLatestRelease(currentVersion)
                prefsStore.lastUpdateCheckMillis = System.currentTimeMillis()
                when (res) {
                    is UpdateCheckResult.UpToDate -> {
                        if (!silent) {
                            _uiState.update {
                                it.copy(updateCheckState = UpdateCheckState.UpToDate(res.currentVersion))
                            }
                        }
                    }
                    is UpdateCheckResult.UpdateAvailable -> {
                        _uiState.update {
                            it.copy(updateCheckState = UpdateCheckState.UpdateAvailable(res.release))
                        }
                    }
                    is UpdateCheckResult.Failed -> {
                        if (!silent) {
                            _uiState.update {
                                it.copy(
                                    updateCheckState = UpdateCheckState.Error(
                                        messageId = res.messageId,
                                        messageEn = res.messageEn,
                                    ),
                                )
                            }
                        }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                if (!silent) {
                    _uiState.update {
                        it.copy(
                            updateCheckState = UpdateCheckState.Error(
                                messageId = "Gagal memeriksa pembaruan.",
                                messageEn = "Failed to check for updates.",
                            ),
                        )
                    }
                }
            }
        }
    }

    fun setActiveListType(type: DomainListType) {
        _uiState.update { it.copy(activeListType = type) }
    }

    fun updateListSearch(query: String) {
        _uiState.update { it.copy(listSearchQuery = query) }
    }

    fun showAllowlistRule(domain: String) {
        _uiState.update { it.copy(activeListType = DomainListType.ALLOWLIST, listSearchQuery = domain) }
    }

    fun refreshProfileData() {
        loadAllForActiveProfile()
        ensureHomeAnalyticsLoaded(force = true)
    }

    fun refreshProfileConfig() = loadAllForActiveProfile()

    fun ensureHomeAnalyticsLoaded(force: Boolean = false) {
        if (_uiState.value.showHomeQuerySummary) {
            logsController.loadHomeAnalytics(force = force)
        }
    }

    fun ensureLogsLoaded() = logsController.ensureLogsLoaded()

    override fun invalidateLogData() = logsController.invalidateLogData()

    private fun isCurrentProfile(profileId: String): Boolean =
        _uiState.value.activeProfile?.id == profileId

    override fun isCurrentSession(profileId: String, sessionId: Long): Boolean =
        profileSessionId == sessionId && _uiState.value.activeProfile?.id == profileId

    override fun cancelTroubleshooterJobs() {
        domainListController.cancelJobs()
    }

    override fun loadAllForActiveProfile() {
        val apiKey = currentApiKey ?: return
        val profileId = _uiState.value.activeProfile?.id ?: return
        val sessionId = profileSessionId
        val locale = apiLocale()
        profileLoadJob?.cancel()
        _uiState.update {
            it.copy(
                isLoadingConfig = true,
                isLoadingLists = true,
                configError = null,
            )
        }
        profileLoadJob = scope.launch {
            try {
                coroutineScope {
                    val fullProfile = repository.getProfileFull(apiKey, profileId, locale = locale)
                    val sec: SecurityConfig
                    val priv: PrivacyConfig
                    val par: ParentalControlConfig
                    val set: SettingsConfig
                    val denyRules: List<DomainRule>
                    val allowRules: List<DomainRule>
                    val rewriteRules: List<DnsRewrite>

                    if (fullProfile != null) {
                        sec = fullProfile.security
                        priv = fullProfile.privacy
                        par = fullProfile.parentalControl
                        set = fullProfile.settings
                        denyRules = fullProfile.denylist
                        allowRules = fullProfile.allowlist
                        rewriteRules = fullProfile.rewrites
                    } else {
                        val secDeferred = async { repository.getSecurity(apiKey, profileId) }
                        val privDeferred = async { repository.getPrivacy(apiKey, profileId) }
                        val parDeferred = async { repository.getParentalControl(apiKey, profileId) }
                        val setDeferred = async { repository.getSettings(apiKey, profileId) }
                        val denyDeferred = async { repository.getDomainList(apiKey, profileId, DomainListType.DENYLIST) }
                        val allowDeferred = async { repository.getDomainList(apiKey, profileId, DomainListType.ALLOWLIST) }
                        val rewritesDeferred = async { repository.getRewrites(apiKey, profileId) }
                        sec = secDeferred.await()
                        priv = privDeferred.await()
                        par = parDeferred.await()
                        set = setDeferred.await()
                        denyRules = denyDeferred.await()
                        allowRules = allowDeferred.await()
                        rewriteRules = rewritesDeferred.await()
                    }

                    if (!isActive || !isCurrentSession(profileId, sessionId)) return@coroutineScope

                    val loadedAt = clockMillis()
                    val previous = _uiState.value
                    val logSettingsChanged = previous.hasLoadedProfileData && (
                        previous.settings.logLocation != set.logLocation ||
                            previous.settings.logRetention != set.logRetention ||
                            previous.settings.boolToggles.filterKeys { it.startsWith("logs.") } !=
                            set.boolToggles.filterKeys { it.startsWith("logs.") }
                    )

                    _uiState.update {
                        it.copy(
                            hasLoadedProfileData = true,
                            lastLoadedAtMillis = loadedAt,
                            isLoadingConfig = false,
                            isLoadingLists = false,
                            security = sec,
                            privacy = priv,
                            parentalControl = par,
                            settings = set,
                            denylist = denyRules,
                            allowlist = allowRules,
                            rewrites = rewriteRules,
                        )
                    }
                    if (logSettingsChanged) invalidateLogData()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: NextDnsException) {
                if (!isActive || !isCurrentSession(profileId, sessionId)) return@launch
                _uiState.update {
                    it.copy(
                        isLoadingConfig = false,
                        isLoadingLists = false,
                        configError = e.localizedMessage(isEn()),
                    )
                }
            } catch (_: Exception) {
                if (!isActive || !isCurrentSession(profileId, sessionId)) return@launch
                _uiState.update {
                    it.copy(
                        isLoadingConfig = false,
                        isLoadingLists = false,
                        configError = if (isEn()) {
                            "Could not load profile configuration. Pull down to retry."
                        } else {
                            "Gagal memuat konfigurasi profil. Tarik untuk mencoba lagi."
                        },
                    )
                }
            }
        }
    }

    /**
     * Optimistic toggle + keyed debounce + baseline rollback on error + optional Undo Snackbar.
     * Supports both curated features and dynamically detected unknown boolean keys.
     */
    fun toggleSectionBoolean(
        section: String,
        key: String,
        newValue: Boolean,
        displayTitle: String? = null,
        fromUndo: Boolean = false,
    ) {
        if (section == "security" && key in SecurityConfig.RETIRED_TOGGLE_KEYS) return
        val apiKey = currentApiKey ?: return
        val profileId = requireEditableProfile()?.id ?: return
        val sessionId = profileSessionId

        val debounceKey = "$profileId:$section:$key"
        val baseline = pendingBaselines.getOrPut(debounceKey) { currentSectionBoolValue(section, key) }
        applySectionBoolInMemory(section, key, newValue)
        markSaving()

        debouncer.run(debounceKey) {
            pendingBaselines.remove(debounceKey)
            if (newValue == baseline) {
                clearSavingIfIdle()
                return@run
            }
            try {
                when (section) {
                    "security" -> repository.patchSecurity(apiKey, profileId, mapOf(key to newValue))
                    "privacy" -> repository.patchPrivacy(apiKey, profileId, mapOf(key to newValue))
                    "parentalControl" -> repository.patchParentalControl(apiKey, profileId, mapOf(key to newValue))
                    "settings" -> repository.patchSettingsKey(apiKey, profileId, key, newValue)
                }
                if (!isCurrentSession(profileId, sessionId)) return@run
                if (section == "settings" && key.startsWith("logs.")) invalidateLogData()
                markSaved()
                if (!fromUndo) {
                    recordLastChange("section", "$section:$key", newValue, displayTitle ?: key)
                }
                if (!fromUndo && displayTitle != null) {
                    val statusWord = if (isEn()) {
                        if (newValue) "enabled" else "disabled"
                    } else {
                        if (newValue) "diaktifkan" else "dimatikan"
                    }
                    _events.tryEmit(
                        UiEvent.ShowSnackbar(
                            message = "$displayTitle $statusWord",
                            actionLabel = s().undo,
                            onAction = profileAction(profileId, sessionId) {
                                toggleSectionBoolean(
                                    section = section,
                                    key = key,
                                    newValue = baseline,
                                    displayTitle = displayTitle,
                                    fromUndo = true,
                                )
                            },
                        ),
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: NextDnsException) {
                if (!isCurrentSession(profileId, sessionId)) return@run
                applySectionBoolInMemory(section, key, baseline)
                markError()
                _events.tryEmit(
                    UiEvent.ShowSnackbar(
                        if (isEn()) {
                            "Failed to save — setting unchanged (${e.localizedMessage(true)})"
                        } else {
                            "Gagal disimpan — setelan tidak berubah (${e.userMessage})"
                        },
                    ),
                )
            } catch (_: Exception) {
                if (!isCurrentSession(profileId, sessionId)) return@run
                applySectionBoolInMemory(section, key, baseline)
                markError()
                _events.tryEmit(UiEvent.ShowSnackbar(s().saveFailedUnchanged))
            }
        }
    }

    fun toggleBlocklist(
        blocklistId: String,
        enabled: Boolean,
        title: String,
        fromUndo: Boolean = false,
    ) {
        val apiKey = currentApiKey ?: return
        val profileId = requireEditableProfile()?.id ?: return
        val sessionId = profileSessionId
        val debounceKey = "$profileId:blocklist:$blocklistId"
        val baseline = pendingBaselines.getOrPut(debounceKey) {
            blocklistId in _uiState.value.privacy.activeBlocklistIds
        }

        applyBlocklistInMemory(blocklistId, enabled)
        markSaving()

        debouncer.run(debounceKey) {
            pendingBaselines.remove(debounceKey)
            if (enabled == baseline) {
                clearSavingIfIdle()
                return@run
            }
            try {
                repository.setBlocklistEnabled(apiKey, profileId, blocklistId, enabled)
                if (!isCurrentSession(profileId, sessionId)) return@run
                markSaved()
                if (!fromUndo) {
                    recordLastChange("blocklist", blocklistId, enabled, title)
                    _events.tryEmit(
                        UiEvent.ShowSnackbar(
                            message = if (isEn()) {
                                "$title ${if (enabled) "enabled" else "disabled"}"
                            } else {
                                "$title ${if (enabled) "diaktifkan" else "dinonaktifkan"}"
                            },
                            actionLabel = s().undo,
                            onAction = profileAction(profileId, sessionId) { toggleBlocklist(blocklistId, baseline, title, fromUndo = true) },
                        ),
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                if (!isCurrentSession(profileId, sessionId)) return@run
                applyBlocklistInMemory(blocklistId, baseline)
                markError()
                _events.tryEmit(UiEvent.ShowSnackbar(s().saveFailedUnchanged))
            }
        }
    }

    fun toggleNativeTracker(
        nativeId: String,
        enabled: Boolean,
        title: String,
        fromUndo: Boolean = false,
    ) {
        val apiKey = currentApiKey ?: return
        val profileId = requireEditableProfile()?.id ?: return
        val sessionId = profileSessionId
        val debounceKey = "$profileId:native:$nativeId"
        val baseline = pendingBaselines.getOrPut(debounceKey) {
            nativeId in _uiState.value.privacy.activeNativeIds
        }

        applyNativeInMemory(nativeId, enabled)
        markSaving()

        debouncer.run(debounceKey) {
            pendingBaselines.remove(debounceKey)
            if (enabled == baseline) {
                clearSavingIfIdle()
                return@run
            }
            try {
                repository.setNativeTrackerEnabled(apiKey, profileId, nativeId, enabled)
                if (!isCurrentSession(profileId, sessionId)) return@run
                markSaved()
                if (!fromUndo) {
                    recordLastChange("native", nativeId, enabled, title)
                    _events.tryEmit(
                        UiEvent.ShowSnackbar(
                            message = if (isEn()) {
                                "$title protection ${if (enabled) "enabled" else "disabled"}"
                            } else {
                                "Proteksi $title ${if (enabled) "aktif" else "nonaktif"}"
                            },
                            actionLabel = s().undo,
                            onAction = profileAction(profileId, sessionId) { toggleNativeTracker(nativeId, baseline, title, fromUndo = true) },
                        ),
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                if (!isCurrentSession(profileId, sessionId)) return@run
                applyNativeInMemory(nativeId, baseline)
                markError()
                _events.tryEmit(UiEvent.ShowSnackbar(s().saveFailedUnchanged))
            }
        }
    }

    fun toggleParentalCategory(
        categoryId: String,
        active: Boolean,
        title: String,
        fromUndo: Boolean = false,
    ) {
        val apiKey = currentApiKey ?: return
        val profileId = requireEditableProfile()?.id ?: return
        val sessionId = profileSessionId
        val debounceKey = "$profileId:category:$categoryId"
        val baseline = pendingBaselines.getOrPut(debounceKey) {
            _uiState.value.parentalControl.categories[categoryId] == true
        }
        val preserveRecreation = _uiState.value.parentalControl.categoryRecreation[categoryId] == true

        applyParentalCategoryInMemory(categoryId, active)
        markSaving()

        debouncer.run(debounceKey) {
            pendingBaselines.remove(debounceKey)
            if (active == baseline) {
                clearSavingIfIdle()
                return@run
            }
            try {
                repository.setParentalCategory(
                    apiKey = apiKey,
                    profileId = profileId,
                    categoryId = categoryId,
                    active = active,
                    recreation = preserveRecreation,
                )
                if (!isCurrentSession(profileId, sessionId)) return@run
                markSaved()
                if (!fromUndo) {
                    recordLastChange("parentalCategory", categoryId, active, title)
                    _events.tryEmit(
                        UiEvent.ShowSnackbar(
                            message = if (isEn()) {
                                "$title category ${if (active) "blocked" else "allowed"}"
                            } else {
                                "Kategori $title ${if (active) "diblokir" else "dibuka"}"
                            },
                            actionLabel = s().undo,
                            onAction = profileAction(profileId, sessionId) { toggleParentalCategory(categoryId, baseline, title, fromUndo = true) },
                        ),
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                if (!isCurrentSession(profileId, sessionId)) return@run
                applyParentalCategoryInMemory(categoryId, baseline)
                markError()
                _events.tryEmit(UiEvent.ShowSnackbar(s().saveFailedUnchanged))
            }
        }
    }

    fun toggleParentalService(
        serviceId: String,
        active: Boolean,
        title: String,
        fromUndo: Boolean = false,
    ) {
        val apiKey = currentApiKey ?: return
        val profileId = requireEditableProfile()?.id ?: return
        val sessionId = profileSessionId
        val debounceKey = "$profileId:service:$serviceId"
        val baseline = pendingBaselines.getOrPut(debounceKey) {
            _uiState.value.parentalControl.services[serviceId] == true
        }
        val preserveRecreation = _uiState.value.parentalControl.serviceRecreation[serviceId] == true

        applyParentalServiceInMemory(serviceId, active)
        markSaving()

        debouncer.run(debounceKey) {
            pendingBaselines.remove(debounceKey)
            if (active == baseline) {
                clearSavingIfIdle()
                return@run
            }
            try {
                repository.setParentalService(
                    apiKey = apiKey,
                    profileId = profileId,
                    serviceId = serviceId,
                    active = active,
                    recreation = preserveRecreation,
                )
                if (!isCurrentSession(profileId, sessionId)) return@run
                markSaved()
                if (!fromUndo) {
                    recordLastChange("parentalService", serviceId, active, title)
                    _events.tryEmit(
                        UiEvent.ShowSnackbar(
                            message = if (isEn()) {
                                "$title ${if (active) "blocked" else "allowed"}"
                            } else {
                                "Layanan $title ${if (active) "diblokir" else "diizinkan"}"
                            },
                            actionLabel = s().undo,
                            onAction = profileAction(profileId, sessionId) { toggleParentalService(serviceId, baseline, title, fromUndo = true) },
                        ),
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                if (!isCurrentSession(profileId, sessionId)) return@run
                applyParentalServiceInMemory(serviceId, baseline)
                markError()
                _events.tryEmit(UiEvent.ShowSnackbar(s().saveFailedUnchanged))
            }
        }
    }

    fun updateRecreationSchedule(dayKey: String, window: RecreationWindow?) {
        val apiKey = currentApiKey ?: return
        val profileId = requireEditableProfile()?.id ?: return
        val sessionId = profileSessionId
        val prevPar = _uiState.value.parentalControl
        val prevRec = prevPar.recreation
        val normalizedWindow = window?.normalizedForApi()
        val nextTimes = if (normalizedWindow == null) {
            prevRec.times - dayKey
        } else {
            prevRec.times + (dayKey to normalizedWindow)
        }
        val nextRec = prevRec.copy(times = nextTimes)
        val nextPar = if (nextTimes.isEmpty()) {
            prevPar.copy(
                recreation = nextRec,
                serviceRecreation = prevPar.serviceRecreation.mapValues { false },
                categoryRecreation = prevPar.categoryRecreation.mapValues { false },
            )
        } else {
            prevPar.copy(recreation = nextRec)
        }

        _uiState.update { it.copy(parentalControl = nextPar) }
        markSaving()

        launchProfileMutation {
            try {
                repository.patchRecreation(apiKey, profileId, nextRec)
                if (!isCurrentSession(profileId, sessionId)) return@launchProfileMutation
                markSaved()
                clearLastChange()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                if (!isCurrentSession(profileId, sessionId)) return@launchProfileMutation
                _uiState.update { it.copy(parentalControl = prevPar) }
                markError()
                _events.tryEmit(
                    UiEvent.ShowSnackbar(
                        if (isEn()) "Failed to save recreation schedule" else "Gagal menyimpan jadwal rekreasi",
                    ),
                )
            }
        }
    }

    fun updateRecreationTimezone(timezone: String) {
        val trimmed = timezone.trim()
        if (trimmed.isEmpty()) return
        val apiKey = currentApiKey ?: return
        val profileId = requireEditableProfile()?.id ?: return
        val sessionId = profileSessionId
        val prevPar = _uiState.value.parentalControl
        val prevRec = prevPar.recreation
        if (prevRec.timezone == trimmed) return
        val nextRec = prevRec.copy(timezone = trimmed)
        _uiState.update { it.copy(parentalControl = prevPar.copy(recreation = nextRec)) }
        markSaving()

        launchProfileMutation {
            try {
                repository.patchRecreation(apiKey, profileId, nextRec)
                if (!isCurrentSession(profileId, sessionId)) return@launchProfileMutation
                markSaved()
                clearLastChange()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                if (!isCurrentSession(profileId, sessionId)) return@launchProfileMutation
                _uiState.update { it.copy(parentalControl = prevPar) }
                markError()
                _events.tryEmit(
                    UiEvent.ShowSnackbar(
                        if (isEn()) "Failed to save schedule timezone" else "Gagal menyimpan zona waktu jadwal",
                    ),
                )
            }
        }
    }

    fun applyRecreationScheduleMap(times: Map<String, RecreationWindow>) {
        val apiKey = currentApiKey ?: return
        val profileId = requireEditableProfile()?.id ?: return
        val sessionId = profileSessionId
        val prevPar = _uiState.value.parentalControl
        val prevRec = prevPar.recreation
        val normalizedTimes = times.mapValues { (_, w) -> w.normalizedForApi() }
        val nextRec = prevRec.copy(times = normalizedTimes)
        val nextPar = if (normalizedTimes.isEmpty()) {
            prevPar.copy(
                recreation = nextRec,
                serviceRecreation = prevPar.serviceRecreation.mapValues { false },
                categoryRecreation = prevPar.categoryRecreation.mapValues { false },
            )
        } else {
            prevPar.copy(recreation = nextRec)
        }
        _uiState.update { it.copy(parentalControl = nextPar) }
        markSaving()

        launchProfileMutation {
            try {
                repository.patchRecreation(apiKey, profileId, nextRec)
                if (!isCurrentSession(profileId, sessionId)) return@launchProfileMutation
                markSaved()
                clearLastChange()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                if (!isCurrentSession(profileId, sessionId)) return@launchProfileMutation
                _uiState.update { it.copy(parentalControl = prevPar) }
                markError()
                _events.tryEmit(
                    UiEvent.ShowSnackbar(
                        if (isEn()) "Failed to update recreation schedule" else "Gagal memperbarui jadwal rekreasi",
                    ),
                )
            }
        }
    }

    fun updateLogRetention(retentionSeconds: Int) {
        val apiKey = currentApiKey ?: return
        val profileId = requireEditableProfile()?.id ?: return
        val sessionId = profileSessionId
        val prev = _uiState.value.settings.logRetention
        if (prev == retentionSeconds) return
        _uiState.update { it.copy(settings = it.settings.copy(logRetention = retentionSeconds)) }
        markSaving()

        launchProfileMutation {
            try {
                repository.patchLogMetadata(apiKey, profileId, retention = retentionSeconds)
                if (!isCurrentSession(profileId, sessionId)) return@launchProfileMutation
                invalidateLogData()
                markSaved()
                clearLastChange()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                if (!isCurrentSession(profileId, sessionId)) return@launchProfileMutation
                _uiState.update { it.copy(settings = it.settings.copy(logRetention = prev)) }
                markError()
                _events.tryEmit(
                    UiEvent.ShowSnackbar(
                        if (isEn()) "Failed to save log retention" else "Gagal menyimpan retensi log",
                    ),
                )
            }
        }
    }

    fun updateLogLocation(location: String) {
        val apiKey = currentApiKey ?: return
        val profileId = requireEditableProfile()?.id ?: return
        val sessionId = profileSessionId
        val normalized = location.trim().lowercase(Locale.ROOT)
        if (normalized !in NextDnsApiClient.VALID_LOG_LOCATIONS) return
        val prev = _uiState.value.settings.logLocation
        if (normalized.equals(prev, ignoreCase = true)) return
        _uiState.update { it.copy(settings = it.settings.copy(logLocation = normalized)) }
        markSaving()

        launchProfileMutation {
            try {
                repository.patchLogMetadata(apiKey, profileId, location = normalized)
                if (!isCurrentSession(profileId, sessionId)) return@launchProfileMutation
                invalidateLogData()
                markSaved()
                clearLastChange()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                if (!isCurrentSession(profileId, sessionId)) return@launchProfileMutation
                _uiState.update { it.copy(settings = it.settings.copy(logLocation = prev)) }
                markError()
                _events.tryEmit(
                    UiEvent.ShowSnackbar(
                        if (isEn()) "Failed to save log storage location" else "Gagal menyimpan lokasi penyimpanan log",
                    ),
                )
            }
        }
    }

    /**
     * Unified safe recovery preset: applies the safest baseline tier (SET_AND_FORGET)
     * of whichever reference guide the user currently selected (Yokoffing Set & Forget or khanh0209q Phone & Laptop).
     */
    fun applySafePreset() {
        if (_uiState.value.isApplyingGuidePreset) return
        if (requireEditableProfile() == null) return
        setYokoffingTier(YokoffingTier.SET_AND_FORGET)
        applyFullYokoffingGuide(
            tier = YokoffingTier.SET_AND_FORGET,
            includeTlds = false,
            includeEssentialAllowlist = true,
        )
    }

    fun checkDnsConnectionIfStale(maxAgeMillis: Long = DNS_CHECK_STALE_MILLIS) {
        val inspected = privateDnsInspector.inspect()
        val settingsChanged = _uiState.value.androidPrivateDns != inspected
        if (settingsChanged) {
            _uiState.update {
                it.copy(
                    androidPrivateDns = inspected,
                    dnsConnectionTest = null,
                    dnsConnectionCheckedAtMillis = null,
                    dnsConnectionError = null,
                )
            }
        }
        val current = _uiState.value
        if (current.authStage != AuthStage.AUTHENTICATED || (current.isTestingDnsConnection && !settingsChanged)) return
        val lastChecked = current.dnsConnectionCheckedAtMillis
        if (lastChecked == null || (clockMillis() - lastChecked) >= maxAgeMillis) {
            checkDnsConnection()
        }
    }

    fun checkDnsConnection() {
        dnsTestJob?.cancel()
        val androidDns = privateDnsInspector.inspect()
        dnsTestJob = scope.launch {
            _uiState.update {
                it.copy(
                    isTestingDnsConnection = true,
                    dnsConnectionError = null,
                    androidPrivateDns = androidDns,
                )
            }
            try {
                val result = repository.testDnsConnection()
                if (!isActive) return@launch
                val checkedAt = clockMillis()
                _uiState.update {
                    it.copy(
                        isTestingDnsConnection = false,
                        dnsConnectionTest = result,
                        dnsConnectionCheckedAtMillis = checkedAt,
                        androidPrivateDns = privateDnsInspector.inspect() ?: androidDns,
                        dnsConnectionError = null,
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: NextDnsException) {
                if (!isActive) return@launch
                _uiState.update {
                    it.copy(
                        isTestingDnsConnection = false,
                        dnsConnectionError = e.localizedMessage(isEn()),
                    )
                }
            } catch (_: Exception) {
                if (!isActive) return@launch
                _uiState.update {
                    it.copy(
                        isTestingDnsConnection = false,
                        dnsConnectionError = if (isEn()) {
                            "Could not check DNS connection. Check your internet."
                        } else {
                            "Gagal memeriksa koneksi DNS. Periksa internet Anda."
                        },
                    )
                }
            }
        }
    }

    fun applyHealthFix(action: HealthFixAction) {
        if (requireEditableProfile() == null) return
        when (action) {
            is HealthFixAction.EnableToggle -> {
                toggleSectionBoolean(action.section, action.key, true, action.displayTitle)
            }
            is HealthFixAction.DisableToggle -> {
                toggleSectionBoolean(action.section, action.key, false, action.displayTitle)
            }
            HealthFixAction.ApplySafeBlocklists -> {
                if (_uiState.value.isApplyingGuidePreset) return
                setYokoffingTier(YokoffingTier.SET_AND_FORGET)
                applyYokoffingBlocklistTier(YokoffingTier.SET_AND_FORGET)
            }
            HealthFixAction.AllowNextDnsDomain -> {
                domainListController.allowDomainQuick("nextdns.io")
            }
            is HealthFixAction.RemoveFromDenylist -> {
                domainListController.removeDomainsBatch(DomainListType.DENYLIST, action.domains)
            }
            is HealthFixAction.PauseInAllowlist -> {
                domainListController.pauseDomainsBatch(DomainListType.ALLOWLIST, action.domains)
            }
        }
    }

    fun loadRecentBlockedForTroubleshooter() =
        domainListController.loadRecentBlockedForTroubleshooter()

    fun allowDomainQuick(domain: String) =
        domainListController.allowDomainQuick(domain)

    fun setGuideReferenceRepo(repo: GuideReferenceRepo) {
        setProtectionCustom(false)
        guideController.setGuideReferenceRepo(repo)
    }

    fun selectProtectionReference(repo: GuideReferenceRepo?) {
        if (repo == null) {
            setProtectionCustom(true)
        } else {
            setGuideReferenceRepo(repo)
        }
    }

    private fun setProtectionCustom(custom: Boolean) {
        if (_uiState.value.isCustomProtection == custom) return
        prefsStore.isCustomProtection = custom
        _uiState.update { it.copy(isCustomProtection = custom) }
    }

    suspend fun loadComparisonGuides(): Map<GuideReferenceRepo, YokoffingGuideData> =
        withContext(Dispatchers.IO) {
            GuideReferenceRepo.entries.associateWith { repo -> guideRepository.loadInitialGuide(repo) }
        }

    fun setYokoffingTier(tier: YokoffingTier) =
        guideController.setYokoffingTier(tier)

    fun syncYokoffingGuideIfStale() =
        guideController.syncYokoffingGuideIfStale()

    fun syncYokoffingGuide(force: Boolean = true) =
        guideController.syncYokoffingGuide(force)

    fun toggleTld(
        tld: String,
        blocked: Boolean,
        fromUndo: Boolean = false,
    ) = guideController.toggleTld(tld, blocked, fromUndo)

    fun applyTldPack(
        tlds: List<String>,
        blockAll: Boolean,
        fromUndo: Boolean = false,
    ) = guideController.applyTldPack(tlds, blockAll, fromUndo)

    fun applyDomainPack(
        pack: YokoffingDomainPack,
        enable: Boolean,
        fromUndo: Boolean = false,
    ) = guideController.applyDomainPack(pack, enable, fromUndo)

    fun applyYokoffingBlocklistTier(tier: YokoffingTier) =
        guideController.applyYokoffingBlocklistTier(tier)

    fun applyFullYokoffingGuide(
        tier: YokoffingTier,
        includeTlds: Boolean,
        includeEssentialAllowlist: Boolean,
        cleanExtraDomainLists: Boolean = false,
        cleanGuideExtras: Boolean = false,
    ) = guideController.applyFullYokoffingGuide(
        tier = tier,
        includeTlds = includeTlds,
        includeEssentialAllowlist = includeEssentialAllowlist,
        cleanExtraDomainLists = cleanExtraDomainLists,
        cleanGuideExtras = cleanGuideExtras,
    )

    fun addDomain(
        type: DomainListType,
        rawDomain: String,
        onValidationError: (String) -> Unit = {},
        onSuccess: () -> Unit = {},
    ) = domainListController.addDomain(type, rawDomain, onValidationError, onSuccess)

    fun addDomainsBulk(
        type: DomainListType,
        rawInput: String,
        onValidationError: (String) -> Unit = {},
        onSuccess: () -> Unit = {},
    ) = domainListController.addDomainsBulk(type, rawInput, onValidationError, onSuccess)

    fun addRewrite(
        rawName: String,
        rawContent: String,
        onValidationError: (String) -> Unit = {},
        onSuccess: () -> Unit = {},
    ) = domainListController.addRewrite(rawName, rawContent, onValidationError, onSuccess)

    fun deleteRewrite(rewrite: DnsRewrite) =
        domainListController.deleteRewrite(rewrite)

    fun toggleDomainActive(type: DomainListType, domain: String, active: Boolean) =
        domainListController.toggleDomainActive(type, domain, active)

    fun deleteDomain(type: DomainListType, domain: String) =
        domainListController.deleteDomain(type, domain)

    fun setLogStatusFilter(filter: LogStatusFilter) =
        logsController.setLogStatusFilter(filter)

    fun updateLogSearchQuery(query: String) =
        logsController.updateLogSearchQuery(query)

    fun setLogDeviceFilter(deviceId: String?, deviceLabel: String? = null) =
        logsController.setLogDeviceFilter(deviceId, deviceLabel)

    fun setLogReasonFilter(reason: LogReason?) =
        logsController.setLogReasonFilter(reason)

    fun clearLogFilters() =
        logsController.clearLogFilters()

    fun openTroubleshooterLogs(query: String, deviceId: String?, deviceLabel: String?) =
        logsController.openLogs(LogStatusFilter.BLOCKED, query, deviceId, deviceLabel)

    fun openDomainLogs(domain: String) =
        logsController.openLogs(LogStatusFilter.ALL, domain, null, null)

    fun toggleDetailedAnalyticsExpanded() =
        logsController.toggleDetailedAnalyticsExpanded()

    fun setHomeQueryRange(range: HomeQueryRange) =
        logsController.setHomeQueryRange(range)

    fun setAnalyticsRange(range: AnalyticsRange) =
        logsController.setAnalyticsRange(range)

    fun loadDetailedAnalytics() =
        logsController.loadDetailedAnalytics()

    fun clearProfileLogs() =
        logsController.clearProfileLogs()

    fun reloadLogs(
        refreshDetailedAnalytics: Boolean = false,
        silent: Boolean = false,
    ) = logsController.reloadLogs(refreshDetailedAnalytics, silent)

    fun loadMoreLogs() =
        logsController.loadMoreLogs()

    override fun domainListFor(type: DomainListType): List<DomainRule> = when (type) {
        DomainListType.DENYLIST -> _uiState.value.denylist
        DomainListType.ALLOWLIST -> _uiState.value.allowlist
    }

    override fun setDomainListFor(type: DomainListType, rules: List<DomainRule>) {
        _uiState.update {
            when (type) {
                DomainListType.DENYLIST -> it.copy(denylist = rules)
                DomainListType.ALLOWLIST -> it.copy(allowlist = rules)
            }
        }
    }

    override fun applyDomainActiveInMemory(type: DomainListType, domain: String, active: Boolean) {
        setDomainListFor(
            type,
            domainListFor(type).map { if (it.id == domain) it.copy(active = active) else it },
        )
    }

    private fun applyBlocklistInMemory(blocklistId: String, enabled: Boolean) {
        _uiState.update { state ->
            val current = state.privacy.activeBlocklistIds
            val next = if (enabled) current + blocklistId else current - blocklistId
            state.copy(privacy = state.privacy.copy(activeBlocklistIds = next))
        }
    }

    private fun applyNativeInMemory(nativeId: String, enabled: Boolean) {
        _uiState.update { state ->
            val current = state.privacy.activeNativeIds
            val next = if (enabled) current + nativeId else current - nativeId
            state.copy(privacy = state.privacy.copy(activeNativeIds = next))
        }
    }

    private fun applyParentalCategoryInMemory(categoryId: String, active: Boolean) {
        _uiState.update { state ->
            val current = state.parentalControl.categories
            val next = if (active) current + (categoryId to true) else current - categoryId
            state.copy(parentalControl = state.parentalControl.copy(categories = next))
        }
    }

    fun exportActiveProfileBackupJson(): String? =
        backupCoordinator.exportActiveProfileBackupJson()

    fun notifyBackupExportResult(success: Boolean) =
        backupCoordinator.notifyBackupExportResult(success)

    fun notifyBackupImportError(message: String) =
        backupCoordinator.notifyBackupImportError(message)

    fun importProfileBackup(
        rawJson: String,
        selectedSections: Set<String>? = null,
        onError: (String) -> Unit = {},
        onSuccess: () -> Unit = {},
    ) = backupCoordinator.importProfileBackup(rawJson, selectedSections, onError, onSuccess)

    fun previewSnapshotDiff(snapshotId: String): ProfileConfigDiffSummary? =
        backupCoordinator.previewSnapshotDiff(snapshotId)

    fun rollbackToSnapshot(
        snapshotId: String,
        onSuccess: () -> Unit = {},
    ) = backupCoordinator.rollbackToSnapshot(snapshotId, onSuccess)

    fun deleteSnapshot(snapshotId: String) =
        backupCoordinator.deleteSnapshot(snapshotId)

    fun compareProfiles(leftProfileId: String, rightProfileId: String) =
        backupCoordinator.compareProfiles(leftProfileId, rightProfileId)

    fun clearProfileComparison() =
        backupCoordinator.clearProfileComparison()

    fun syncProfileFromComparison(
        sourceProfileId: String,
        sourceProfileName: String,
        sourceConfig: ProfileFullConfig,
        onError: (String) -> Unit = {},
        onSuccess: () -> Unit = {},
    ) = backupCoordinator.syncProfileFromComparison(
        sourceProfileId = sourceProfileId,
        sourceProfileName = sourceProfileName,
        sourceConfig = sourceConfig,
        onError = onError,
        onSuccess = onSuccess,
    )

    fun openOnboardingWizard() {
        _uiState.update { it.copy(showOnboardingWizard = true) }
    }

    fun completeOnboardingWizard() {
        prefsStore.onboardingCompleted = true
        _uiState.update { it.copy(showOnboardingWizard = false) }
    }

    override fun recordPreApplySnapshot(
        profileId: String,
        labelId: String,
        labelEn: String,
        config: ProfileFullConfig,
    ): List<ProfileSnapshotSummary> =
        backupCoordinator.recordPreApplySnapshot(profileId, labelId, labelEn, config)

    override suspend fun executeResilientMutation(block: suspend () -> Unit) {
        // HTTP-layer retry and Retry-After handling live in NextDnsApiClient.executeUrl
        block()
    }

    private fun applyParentalServiceInMemory(serviceId: String, active: Boolean) {
        _uiState.update { state ->
            val current = state.parentalControl.services
            val next = if (active) current + (serviceId to true) else current - serviceId
            state.copy(parentalControl = state.parentalControl.copy(services = next))
        }
    }

    override fun currentSectionBoolValue(section: String, key: String): Boolean {
        val state = _uiState.value
        return when (section) {
            "security" -> state.security.valueFor(key)
            "privacy" -> state.privacy.valueFor(key)
            "parentalControl" -> state.parentalControl.valueFor(key)
            "settings" -> state.settings.valueFor(key)
            else -> false
        }
    }

    private fun applySectionBoolInMemory(section: String, key: String, value: Boolean) {
        _uiState.update { state ->
            when (section) {
                "security" -> {
                    val nextSec = state.security.copyWithToggle(key, value)
                    val nextSet = if (key == "csam") state.settings.copyWithToggle("csam", value) else state.settings
                    state.copy(security = nextSec, settings = nextSet)
                }
                "privacy" -> state.copy(privacy = state.privacy.copyWithToggle(key, value))
                "parentalControl" -> state.copy(
                    parentalControl = state.parentalControl.copyWithToggle(key, value),
                )
                "settings" -> {
                    val nextSet = state.settings.copyWithToggle(key, value)
                    val nextSec = if (key == "csam") state.security.copyWithToggle("csam", value) else state.security
                    state.copy(settings = nextSet, security = nextSec)
                }
                else -> state
            }
        }
    }

    override fun markSaving() {
        syncClearJob?.cancel()
        _uiState.update { it.copy(syncStatus = SyncStatus.Saving) }
    }

    override fun clearSavingIfIdle() {
        if (pendingBaselines.isEmpty()) {
            _uiState.update {
                if (it.syncStatus is SyncStatus.Saving) it.copy(syncStatus = SyncStatus.Idle) else it
            }
        }
    }

    override fun markSaved(label: String?) {
        syncClearJob?.cancel()
        val resolved = label ?: s().savedDefault
        _uiState.update { it.copy(syncStatus = SyncStatus.Saved(resolved)) }
        syncClearJob = scope.launch {
            delay(2500L)
            _uiState.update {
                if (it.syncStatus is SyncStatus.Saved) it.copy(syncStatus = SyncStatus.Idle) else it
            }
        }
    }

    override fun markError() {
        syncClearJob?.cancel()
        _uiState.update {
            it.copy(syncStatus = SyncStatus.Error(s().saveFailedUnchanged))
        }
        syncClearJob = scope.launch {
            delay(4000L)
            _uiState.update {
                if (it.syncStatus is SyncStatus.Error) it.copy(syncStatus = SyncStatus.Idle) else it
            }
        }
    }

    override fun onCleared() {
        dispose()
        super.onCleared()
    }

    fun dispose() {
        debouncer.cancelAll()
        pendingBaselines.clear()
        activeMutationJobs.clear()
        scope.cancel()
    }

    class Factory(private val appContext: Context) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            val catalog = FeatureCatalog.loadFromAssets(appContext)
            val prefsStore = SharedPreferencesStore(appContext)
            val sharedClient = NextDnsApiClient.defaultOkHttpClient()
            val guideClient = sharedClient.newBuilder()
                .connectTimeout(12, TimeUnit.SECONDS)
                .readTimeout(12, TimeUnit.SECONDS)
                .build()
            val guideRepository = MultiRepoGuideRepository.forAndroid(
                appContext = appContext,
                prefsStore = prefsStore,
                client = guideClient,
            )
            return MainViewModel(
                repository = NextDnsApiClient(client = sharedClient),
                keyStore = AndroidKeystoreApiKeyStore(appContext),
                prefsStore = prefsStore,
                catalog = catalog,
                guideRepository = guideRepository,
                privateDnsInspector = AndroidConnectivityPrivateDnsInspector(appContext),
                updateChecker = GitHubAppUpdateChecker(client = guideClient),
                enableAutoUpdateCheck = true,
            ) as T
        }
    }

    companion object {
        const val MAX_LOADED_LOGS = 2_000
        const val DNS_CHECK_STALE_MILLIS = 5L * 60L * 1000L
        private const val AUTO_UPDATE_CHECK_INTERVAL_MS = 24L * 60L * 60L * 1000L
    }
}
