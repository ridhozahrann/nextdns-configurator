package id.ridhozahrann.nextdns.ui.state

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import id.ridhozahrann.nextdns.BuildConfig
import id.ridhozahrann.nextdns.core.backup.ProfileBackupManager
import id.ridhozahrann.nextdns.core.backup.ProfileConfigDiffSummary
import id.ridhozahrann.nextdns.core.backup.ProfileSnapshotRecord
import id.ridhozahrann.nextdns.core.backup.ProfileSnapshotSummary
import id.ridhozahrann.nextdns.core.errors.NextDnsException
import id.ridhozahrann.nextdns.core.i18n.AppStrings
import id.ridhozahrann.nextdns.core.i18n.stringsFor
import id.ridhozahrann.nextdns.core.storage.AccountsReadResult
import id.ridhozahrann.nextdns.core.storage.AndroidKeystoreApiKeyStore
import id.ridhozahrann.nextdns.core.storage.ApiKeyReadResult
import id.ridhozahrann.nextdns.core.storage.ApiKeyStore
import id.ridhozahrann.nextdns.core.storage.AppLanguage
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
import kotlinx.coroutines.launch
import java.time.Instant
import java.util.Locale
import java.util.UUID
import java.util.concurrent.TimeUnit

enum class AuthStage {
    INITIALIZING,
    UNAUTHENTICATED,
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
    val showBetaFeatures: Boolean = true,
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val appLanguage: AppLanguage = AppLanguage.SYSTEM,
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
    val isLoadingLogs: Boolean = false,
    val isLoadingMoreLogs: Boolean = false,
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
    val homeQueryRange: HomeQueryRange = HomeQueryRange.DEFAULT,
    val isLoadingHomeAnalytics: Boolean = false,
    val isDetailedAnalyticsExpanded: Boolean = false,
    val analyticsRange: AnalyticsRange = AnalyticsRange.LAST_24H,
    val detailedAnalytics: DetailedAnalytics = DetailedAnalytics.EMPTY,
    val isLoadingDetailedAnalytics: Boolean = false,
    val hasLoadedDetailedAnalytics: Boolean = false,
    val detailedAnalyticsError: String? = null,
    val recentBlockedLogs: List<DnsLogEntry> = emptyList(),
    val isLoadingRecentBlocked: Boolean = false,
    val catalog: FeatureCatalog = FeatureCatalog.EMPTY,
    val selectedGuideRepo: GuideReferenceRepo = GuideReferenceRepo.YOKOFFING,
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
) {
    val activeAccount: StoredAccountSummary?
        get() = accounts.firstOrNull { it.id == activeAccountId } ?: accounts.firstOrNull()
}

class MainViewModel(
    private val repository: NextDnsRepository,
    private val keyStore: ApiKeyStore,
    private val prefsStore: PreferencesStore,
    catalog: FeatureCatalog,
    private val guideRepository: YokoffingGuideRepository = StaticYokoffingGuideRepository(),
    private val privateDnsInspector: PrivateDnsInspector = NoopPrivateDnsInspector,
    private val updateChecker: AppUpdateChecker = GitHubAppUpdateChecker(),
    private val enableAutoUpdateCheck: Boolean = false,
    debounceMillis: Long = 350L,
    dispatcher: CoroutineDispatcher = Dispatchers.Main.immediate,
    private val clockMillis: () -> Long = { System.currentTimeMillis() },
) : ViewModel() {

    private val scope = CoroutineScope(SupervisorJob() + dispatcher)
    private val debouncer = KeyedDebouncer(scope, debounceMillis)
    private val pendingBaselines = mutableMapOf<String, Boolean>()

    private var currentApiKey: String? = null
    private var storedAccounts: List<StoredApiAccount> = emptyList()
    private var accountSwitchJob: Job? = null
    private var lastBackgroundedAtMillis: Long? = null
    private var profileSessionId: Long = 0L
    private var logsQueryVersion: Long = 0L
    private var syncClearJob: Job? = null
    private var profileLoadJob: Job? = null
    private var homeAnalyticsJob: Job? = null
    private var logsLoadJob: Job? = null
    private var loadMoreLogsJob: Job? = null
    private var detailedAnalyticsJob: Job? = null
    private var reasonDomainsJob: Job? = null
    private var dnsTestJob: Job? = null
    private var troubleshooterLoadJob: Job? = null
    private var guideSyncJob: Job? = null
    private var updateCheckJob: Job? = null
    private val activeMutationJobs = mutableSetOf<Job>()

    private val initialGuideRepo = GuideReferenceRepo.fromId(prefsStore.selectedGuideRepoId)

    private val _uiState = MutableStateFlow(
        AppUiState(
            privateDnsDeviceName = prefsStore.privateDnsDeviceName,
            isAdvancedMode = prefsStore.isAdvancedMode,
            showBetaFeatures = prefsStore.showBetaFeatures,
            themeMode = prefsStore.themeMode,
            appLanguage = prefsStore.appLanguage,
            homeQueryRange = HomeQueryRange.fromId(prefsStore.homeQueryRangeId),
            catalog = catalog,
            selectedGuideRepo = initialGuideRepo,
            yokoffingGuide = guideRepository.loadInitialGuide(initialGuideRepo),
            selectedYokoffingTier = YokoffingTier.fromId(prefsStore.selectedYokoffingTierId),
            regionalBlocklistCode = prefsStore.regionalBlocklistCode,
            appLockEnabled = prefsStore.appLockEnabled,
            appLockTimeout = AppLockTimeout.fromId(prefsStore.appLockTimeoutId),
            hideAppPreview = prefsStore.hideAppPreview,
            isAppLocked = prefsStore.appLockEnabled,
        ),
    )
    val uiState: StateFlow<AppUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<UiEvent>(extraBufferCapacity = 16)
    val events: SharedFlow<UiEvent> = _events.asSharedFlow()

    init {
        restoreSession()
    }

    fun restoreSession() {
        scope.launch {
            _uiState.update { it.copy(authStage = AuthStage.INITIALIZING, authError = null) }
            when (val read = keyStore.readAccountsDetailed()) {
                is AccountsReadResult.Found -> {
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
                                    authStage = AuthStage.UNAUTHENTICATED,
                                    isAuthenticating = false,
                                    authError = e.localizedMessage(isEn()),
                                )
                            }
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
                    storedAccounts = emptyList()
                    _uiState.update {
                        it.copy(
                            authStage = AuthStage.UNAUTHENTICATED,
                            accounts = emptyList(),
                            activeAccountId = null,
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
        logsQueryVersion++
        cancelActiveProfileJobs()
        accountSwitchJob?.cancel()
        val next = remaining.first()
        storedAccounts = remaining
        currentApiKey = next.apiKey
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

    private fun isEn(): Boolean = _uiState.value.appLanguage.isEnglish()
    private fun apiLocale(): String = if (isEn()) "en" else "id"
    private fun s(): AppStrings = stringsFor(_uiState.value.appLanguage)

    private fun accountSummaries(): List<StoredAccountSummary> = storedAccounts.map { it.toSummary() }

    private fun generateAccountId(): String =
        "acct_${UUID.randomUUID().toString().replace("-", "").take(12)}"

    private fun displayNameFor(account: StoredApiAccount): String {
        if (account.label.isNotBlank()) return account.label
        if (storedAccounts.size <= 1) return s().defaultAccountLabel
        val idx = storedAccounts.indexOfFirst { it.id == account.id }.coerceAtLeast(0)
        return "${s().accountLabelPrefix} ${idx + 1}"
    }

    private fun requireEditableProfile(): NextDnsProfile? {
        val profile = _uiState.value.activeProfile ?: return null
        if (!profile.canEditSettings) {
            _events.tryEmit(UiEvent.ShowSnackbar(s().viewerReadOnlyActionBlocked))
            return null
        }
        return profile
    }

    private fun launchProfileMutation(block: suspend CoroutineScope.() -> Unit): Job {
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
        homeAnalyticsJob?.cancel()
        logsLoadJob?.cancel()
        loadMoreLogsJob?.cancel()
        detailedAnalyticsJob?.cancel()
        reasonDomainsJob?.cancel()
        dnsTestJob?.cancel()
        troubleshooterLoadJob?.cancel()
        activeMutationJobs.toList().forEach { it.cancel() }
        activeMutationJobs.clear()
    }

    private fun activateAccountSession(
        account: StoredApiAccount,
        profiles: List<NextDnsProfile>,
        isInitialLoad: Boolean = false,
    ) {
        val keepExpanded = !isInitialLoad && _uiState.value.isDetailedAnalyticsExpanded
        cancelActiveProfileJobs()
        profileSessionId++
        logsQueryVersion++
        currentApiKey = account.apiKey

        if (profiles.isEmpty()) {
            prefsStore.writeActiveProfileIdForAccount(account.id, null)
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
                    logs = emptyList(),
                    nextCursor = null,
                    logsLoadMoreError = null,
                    logsCapReached = false,
                    logDeviceFilterId = null,
                    logDeviceFilterLabel = null,
                    logReasonFilter = null,
                    topDomainsByReason = emptyList(),
                    isLoadingTopDomainsByReason = false,
                    analytics = AnalyticsStatusSummary.EMPTY,
                    isLoadingHomeAnalytics = false,
                    detailedAnalytics = DetailedAnalytics.EMPTY,
                    isLoadingDetailedAnalytics = false,
                    hasLoadedDetailedAnalytics = false,
                    detailedAnalyticsError = null,
                    recentBlockedLogs = emptyList(),
                    isLoadingRecentBlocked = false,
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
        val nextSnapshots = loadSnapshotSummariesFor(selected.id)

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
                logs = emptyList(),
                nextCursor = null,
                logsLoadMoreError = null,
                logsCapReached = false,
                logDeviceFilterId = null,
                logDeviceFilterLabel = null,
                logReasonFilter = null,
                topDomainsByReason = emptyList(),
                isLoadingTopDomainsByReason = false,
                analytics = AnalyticsStatusSummary.EMPTY,
                isLoadingHomeAnalytics = false,
                detailedAnalytics = DetailedAnalytics.EMPTY,
                isLoadingDetailedAnalytics = false,
                hasLoadedDetailedAnalytics = false,
                detailedAnalyticsError = null,
                recentBlockedLogs = emptyList(),
                isLoadingRecentBlocked = false,
                profileSnapshots = nextSnapshots,
                dnsConnectionTest = null,
                dnsConnectionError = null,
                dnsConnectionCheckedAtMillis = null,
                androidPrivateDns = privateDnsInspector.inspect(),
            )
        }
        loadAllForActiveProfile()
        if (isInitialLoad) {
            syncYokoffingGuideIfStale()
            checkForAppUpdatesIfStale()
        } else if (keepExpanded) {
            loadDetailedAnalytics()
        }
    }

    fun selectProfile(profile: NextDnsProfile) {
        if (_uiState.value.activeProfile?.id == profile.id &&
            _uiState.value.authStage == AuthStage.AUTHENTICATED
        ) return
        profileSessionId++
        logsQueryVersion++
        cancelActiveProfileJobs()
        val currentAccId = _uiState.value.activeAccountId
        if (currentAccId != null) {
            prefsStore.writeActiveProfileIdForAccount(currentAccId, profile.id)
        } else {
            prefsStore.activeProfileId = profile.id
        }
        val keepExpanded = _uiState.value.isDetailedAnalyticsExpanded
        val nextSnapshots = loadSnapshotSummariesFor(profile.id)
        _uiState.update {
            it.copy(
                authStage = AuthStage.AUTHENTICATED,
                activeProfile = profile,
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
                logs = emptyList(),
                nextCursor = null,
                logsLoadMoreError = null,
                logsCapReached = false,
                logDeviceFilterId = null,
                logDeviceFilterLabel = null,
                logReasonFilter = null,
                topDomainsByReason = emptyList(),
                isLoadingTopDomainsByReason = false,
                analytics = AnalyticsStatusSummary.EMPTY,
                isLoadingHomeAnalytics = false,
                detailedAnalytics = DetailedAnalytics.EMPTY,
                isLoadingDetailedAnalytics = false,
                hasLoadedDetailedAnalytics = false,
                detailedAnalyticsError = null,
                recentBlockedLogs = emptyList(),
                isLoadingRecentBlocked = false,
                profileSnapshots = nextSnapshots,
                androidPrivateDns = privateDnsInspector.inspect(),
            )
        }
        loadAllForActiveProfile()
        if (keepExpanded) {
            loadDetailedAnalytics()
        }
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

        scope.launch {
            _uiState.update { it.copy(isMutatingProfile = true) }
            markSaving()
            try {
                val created = repository.createProfile(apiKey, name)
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
                _uiState.update { it.copy(isMutatingProfile = false) }
                markError()
                val msg = e.localizedMessage(isEn())
                onError(msg)
                _events.tryEmit(UiEvent.ShowSnackbar(msg))
            } catch (_: Exception) {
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

        scope.launch {
            _uiState.update { it.copy(isMutatingProfile = true) }
            markSaving()
            try {
                repository.renameProfile(apiKey, profile.id, name)
                val renamed = profile.copy(name = name)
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
                _uiState.update { it.copy(isMutatingProfile = false) }
                markError()
                val msg = e.localizedMessage(isEn())
                onError(msg)
                _events.tryEmit(UiEvent.ShowSnackbar(msg))
            } catch (_: Exception) {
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

        scope.launch {
            _uiState.update { it.copy(isMutatingProfile = true) }
            markSaving()
            try {
                repository.deleteProfile(apiKey, profile.id)
                val remaining = _uiState.value.profiles.filterNot { it.id == profile.id }
                val wasActive = _uiState.value.activeProfile?.id == profile.id
                prefsStore.writeProfileSnapshotsJson(profile.id, null)
                if (remaining.isEmpty()) {
                    profileSessionId++
                    logsQueryVersion++
                    cancelActiveProfileJobs()
                    val currentAccId = _uiState.value.activeAccountId
                    if (currentAccId != null) {
                        prefsStore.writeActiveProfileIdForAccount(currentAccId, null)
                    } else {
                        prefsStore.activeProfileId = null
                    }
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
                            appLanguage = it.appLanguage,
                            homeQueryRange = it.homeQueryRange,
                            catalog = it.catalog,
                            selectedGuideRepo = it.selectedGuideRepo,
                            yokoffingGuide = it.yokoffingGuide,
                            selectedYokoffingTier = it.selectedYokoffingTier,
                            regionalBlocklistCode = it.regionalBlocklistCode,
                            appLockEnabled = it.appLockEnabled,
                            appLockTimeout = it.appLockTimeout,
                            hideAppPreview = it.hideAppPreview,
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
                _uiState.update { it.copy(isMutatingProfile = false) }
                markError()
                _events.tryEmit(UiEvent.ShowSnackbar(e.localizedMessage(isEn())))
            } catch (_: Exception) {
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
        logsQueryVersion++
        cancelActiveProfileJobs()
        accountSwitchJob?.cancel()
        guideSyncJob?.cancel()
        lastBackgroundedAtMillis = null
        val accountsToClear = storedAccounts
        storedAccounts = emptyList()
        currentApiKey = null
        scope.launch {
            keyStore.deleteApiKey()
            accountsToClear.forEach { prefsStore.writeActiveProfileIdForAccount(it.id, null) }
            prefsStore.activeProfileId = null
            _uiState.update {
                AppUiState(
                    authStage = AuthStage.UNAUTHENTICATED,
                    privateDnsDeviceName = it.privateDnsDeviceName,
                    isAdvancedMode = it.isAdvancedMode,
                    showBetaFeatures = it.showBetaFeatures,
                    themeMode = it.themeMode,
                    appLanguage = it.appLanguage,
                    homeQueryRange = it.homeQueryRange,
                    catalog = it.catalog,
                    selectedGuideRepo = it.selectedGuideRepo,
                    yokoffingGuide = it.yokoffingGuide,
                    selectedYokoffingTier = it.selectedYokoffingTier,
                    regionalBlocklistCode = it.regionalBlocklistCode,
                    appLockEnabled = it.appLockEnabled,
                    appLockTimeout = it.appLockTimeout,
                    hideAppPreview = it.hideAppPreview,
                    isAppLocked = false,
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

    fun setShowBetaFeatures(enabled: Boolean) {
        prefsStore.showBetaFeatures = enabled
        _uiState.update { it.copy(showBetaFeatures = enabled) }
    }

    fun setThemeMode(mode: AppThemeMode) {
        prefsStore.themeMode = mode
        _uiState.update { it.copy(themeMode = mode) }
    }

    fun setAppLanguage(language: AppLanguage) {
        prefsStore.appLanguage = language
        _uiState.update { it.copy(appLanguage = language) }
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

    fun refreshProfileData() {
        loadAllForActiveProfile()
        if (_uiState.value.isDetailedAnalyticsExpanded) {
            loadDetailedAnalytics()
        }
    }

    private fun isCurrentProfile(profileId: String): Boolean =
        _uiState.value.activeProfile?.id == profileId

    private fun isCurrentSession(profileId: String, sessionId: Long): Boolean =
        profileSessionId == sessionId && _uiState.value.activeProfile?.id == profileId

    private fun loadAllForActiveProfile() {
        val apiKey = currentApiKey ?: return
        val profileId = _uiState.value.activeProfile?.id ?: return
        val sessionId = profileSessionId
        val locale = apiLocale()
        val homeRange = _uiState.value.homeQueryRange
        val homeAnalyticsFrom = homeRange.resolveApiFrom(Instant.ofEpochMilli(clockMillis()))
        profileLoadJob?.cancel()
        homeAnalyticsJob?.cancel()
        profileLoadJob = scope.launch {
            _uiState.update {
                it.copy(
                    isLoadingConfig = true,
                    isLoadingLists = true,
                    isLoadingLogs = true,
                    isLoadingHomeAnalytics = false,
                    configError = null,
                    partialLoadWarning = null,
                )
            }
            try {
                coroutineScope {
                    val logsDeferred = async {
                        runCatchingCancellable {
                            repository.getLogs(
                                apiKey = apiKey,
                                profileId = profileId,
                                status = _uiState.value.logStatusFilter.apiValue,
                                search = _uiState.value.logSearchQuery,
                                device = _uiState.value.logDeviceFilterId,
                                locale = locale,
                            )
                        }
                    }
                    val analyticsDeferred = async {
                        runCatchingCancellable {
                            repository.getAnalyticsSummary(
                                apiKey = apiKey,
                                profileId = profileId,
                                from = homeAnalyticsFrom,
                                device = _uiState.value.logDeviceFilterId,
                                locale = locale,
                            )
                        }
                    }

                    val fullProfile = repository.getProfileFull(apiKey, profileId, locale = locale)
                    val sec: SecurityConfig
                    val priv: PrivacyConfig
                    val par: ParentalControlConfig
                    val set: SettingsConfig
                    val denyRules: List<DomainRule>?
                    val allowRules: List<DomainRule>?
                    val rewriteRules: List<DnsRewrite>?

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
                        val denyDeferred = async {
                            runCatchingCancellable {
                                repository.getDomainList(apiKey, profileId, DomainListType.DENYLIST)
                            }
                        }
                        val allowDeferred = async {
                            runCatchingCancellable {
                                repository.getDomainList(apiKey, profileId, DomainListType.ALLOWLIST)
                            }
                        }
                        val rewritesDeferred = async {
                            runCatchingCancellable {
                                repository.getRewrites(apiKey, profileId)
                            }
                        }
                        sec = secDeferred.await()
                        priv = privDeferred.await()
                        par = parDeferred.await()
                        set = setDeferred.await()
                        denyRules = denyDeferred.await().getOrNull()
                        allowRules = allowDeferred.await().getOrNull()
                        rewriteRules = rewritesDeferred.await().getOrNull()
                    }

                    val logsPage = logsDeferred.await()
                    val analytics = analyticsDeferred.await()

                    if (!isCurrentSession(profileId, sessionId)) return@coroutineScope

                    val partialFailed = logsPage.isFailure || analytics.isFailure
                    val loadedAt = clockMillis()

                    _uiState.update {
                        it.copy(
                            hasLoadedProfileData = true,
                            lastLoadedAtMillis = loadedAt,
                            partialLoadWarning = if (partialFailed) {
                                if (isEn()) {
                                    "Configuration loaded, but logs or analytics could not be refreshed."
                                } else {
                                    "Konfigurasi termuat, tetapi log atau analitik gagal disegarkan."
                                }
                            } else {
                                null
                            },
                            isLoadingConfig = false,
                            isLoadingLists = false,
                            isLoadingLogs = false,
                            isLoadingHomeAnalytics = if (it.homeQueryRange == homeRange) false else it.isLoadingHomeAnalytics,
                            security = sec,
                            privacy = priv,
                            parentalControl = par,
                            settings = set,
                            denylist = denyRules ?: it.denylist,
                            allowlist = allowRules ?: it.allowlist,
                            rewrites = rewriteRules ?: it.rewrites,
                            logs = logsPage.getOrNull()?.entries ?: it.logs,
                            nextCursor = if (logsPage.isSuccess) {
                                logsPage.getOrNull()?.nextCursor
                            } else {
                                it.nextCursor
                            },
                            analytics = if (it.homeQueryRange == homeRange) analytics.getOrDefault(it.analytics) else it.analytics,
                        )
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: NextDnsException) {
                if (!isCurrentSession(profileId, sessionId)) return@launch
                _uiState.update {
                    it.copy(
                        isLoadingConfig = false,
                        isLoadingLists = false,
                        isLoadingLogs = false,
                        configError = e.localizedMessage(isEn()),
                    )
                }
            } catch (_: Exception) {
                if (!isCurrentSession(profileId, sessionId)) return@launch
                _uiState.update {
                    it.copy(
                        isLoadingConfig = false,
                        isLoadingLists = false,
                        isLoadingLogs = false,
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
                markSaved()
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
                            onAction = {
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
                    _events.tryEmit(
                        UiEvent.ShowSnackbar(
                            message = if (isEn()) {
                                "$title ${if (enabled) "enabled" else "disabled"}"
                            } else {
                                "$title ${if (enabled) "diaktifkan" else "dinonaktifkan"}"
                            },
                            actionLabel = s().undo,
                            onAction = { toggleBlocklist(blocklistId, baseline, title, fromUndo = true) },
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
                    _events.tryEmit(
                        UiEvent.ShowSnackbar(
                            message = if (isEn()) {
                                "$title protection ${if (enabled) "enabled" else "disabled"}"
                            } else {
                                "Proteksi $title ${if (enabled) "aktif" else "nonaktif"}"
                            },
                            actionLabel = s().undo,
                            onAction = { toggleNativeTracker(nativeId, baseline, title, fromUndo = true) },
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
                    _events.tryEmit(
                        UiEvent.ShowSnackbar(
                            message = if (isEn()) {
                                "$title category ${if (active) "blocked" else "allowed"}"
                            } else {
                                "Kategori $title ${if (active) "diblokir" else "dibuka"}"
                            },
                            actionLabel = s().undo,
                            onAction = { toggleParentalCategory(categoryId, baseline, title, fromUndo = true) },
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
                    _events.tryEmit(
                        UiEvent.ShowSnackbar(
                            message = if (isEn()) {
                                "$title ${if (active) "blocked" else "allowed"}"
                            } else {
                                "Layanan $title ${if (active) "diblokir" else "diizinkan"}"
                            },
                            actionLabel = s().undo,
                            onAction = { toggleParentalService(serviceId, baseline, title, fromUndo = true) },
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
        _uiState.update { it.copy(settings = it.settings.copy(logRetention = retentionSeconds)) }
        markSaving()

        launchProfileMutation {
            try {
                repository.patchLogMetadata(apiKey, profileId, retention = retentionSeconds)
                if (!isCurrentSession(profileId, sessionId)) return@launchProfileMutation
                markSaved()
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
                markSaved()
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

    fun refreshAndroidPrivateDns() {
        val inspected = privateDnsInspector.inspect()
        _uiState.update { it.copy(androidPrivateDns = inspected) }
    }

    fun checkDnsConnectionIfStale(maxAgeMillis: Long = DNS_CHECK_STALE_MILLIS) {
        refreshAndroidPrivateDns()
        val current = _uiState.value
        if (current.authStage != AuthStage.AUTHENTICATED || current.isTestingDnsConnection) return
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
                _uiState.update {
                    it.copy(
                        isTestingDnsConnection = false,
                        dnsConnectionError = e.localizedMessage(isEn()),
                    )
                }
            } catch (_: Exception) {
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
                allowDomainQuick("nextdns.io")
            }
            is HealthFixAction.RemoveFromDenylist -> {
                removeDomainsBatch(DomainListType.DENYLIST, action.domains)
            }
            is HealthFixAction.PauseInAllowlist -> {
                pauseDomainsBatch(DomainListType.ALLOWLIST, action.domains)
            }
        }
    }

    private fun removeDomainsBatch(type: DomainListType, domains: List<String>) {
        if (domains.size <= 1) {
            domains.firstOrNull()?.let { deleteDomain(type, it) }
            return
        }
        val apiKey = currentApiKey ?: return
        val profileId = requireEditableProfile()?.id ?: return
        val sessionId = profileSessionId
        val targetLower = domains.map { it.lowercase(Locale.ROOT) }.toSet()
        val prevList = domainListFor(type)
        val removed = prevList.filter { it.id.lowercase(Locale.ROOT) in targetLower }
        if (removed.isEmpty()) return

        setDomainListFor(type, prevList.filterNot { it.id.lowercase(Locale.ROOT) in targetLower })
        markSaving()

        launchProfileMutation {
            try {
                for (rule in removed) {
                    repository.deleteDomain(apiKey, profileId, type, rule.id)
                }
                if (!isCurrentSession(profileId, sessionId)) return@launchProfileMutation
                markSaved()
                val label = type.localizedLabel(isEn())
                _events.tryEmit(
                    UiEvent.ShowSnackbar(
                        if (isEn()) {
                            "Removed ${removed.size} domains from $label"
                        } else {
                            "${removed.size} domain dihapus dari $label"
                        },
                    ),
                )
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                if (!isCurrentSession(profileId, sessionId)) return@launchProfileMutation
                setDomainListFor(type, prevList)
                markError()
                _events.tryEmit(UiEvent.ShowSnackbar(s().saveFailedUnchanged))
                loadAllForActiveProfile()
            }
        }
    }

    private fun pauseDomainsBatch(type: DomainListType, domains: List<String>) {
        if (domains.size <= 1) {
            domains.firstOrNull()?.let { toggleDomainActive(type, it, false) }
            return
        }
        val apiKey = currentApiKey ?: return
        val profileId = requireEditableProfile()?.id ?: return
        val sessionId = profileSessionId
        val targetLower = domains.map { it.lowercase(Locale.ROOT) }.toSet()
        val prevList = domainListFor(type)
        val toPause = prevList.filter { it.active && it.id.lowercase(Locale.ROOT) in targetLower }
        if (toPause.isEmpty()) return

        setDomainListFor(
            type,
            prevList.map { if (it.id.lowercase(Locale.ROOT) in targetLower) it.copy(active = false) else it },
        )
        markSaving()

        launchProfileMutation {
            try {
                for (rule in toPause) {
                    repository.patchDomainActive(apiKey, profileId, type, rule.id, false)
                }
                if (!isCurrentSession(profileId, sessionId)) return@launchProfileMutation
                markSaved()
                val label = type.localizedLabel(isEn())
                _events.tryEmit(
                    UiEvent.ShowSnackbar(
                        if (isEn()) {
                            "Paused ${toPause.size} domains in $label"
                        } else {
                            "${toPause.size} domain dijeda di $label"
                        },
                    ),
                )
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                if (!isCurrentSession(profileId, sessionId)) return@launchProfileMutation
                setDomainListFor(type, prevList)
                markError()
                _events.tryEmit(UiEvent.ShowSnackbar(s().saveFailedUnchanged))
                loadAllForActiveProfile()
            }
        }
    }

    fun loadRecentBlockedForTroubleshooter() {
        val apiKey = currentApiKey ?: return
        val profileId = _uiState.value.activeProfile?.id ?: return
        val sessionId = profileSessionId
        troubleshooterLoadJob?.cancel()
        troubleshooterLoadJob = scope.launch {
            _uiState.update { it.copy(isLoadingRecentBlocked = true) }
            try {
                val page = repository.getLogs(
                    apiKey = apiKey,
                    profileId = profileId,
                    status = "blocked",
                    limit = 25,
                    locale = apiLocale(),
                )
                if (!isCurrentSession(profileId, sessionId)) return@launch
                val unique = page.entries
                    .filter { it.domain.isNotBlank() && it.domain != "-" }
                    .distinctBy { it.domain.lowercase(Locale.ROOT) }
                    .take(12)
                _uiState.update {
                    it.copy(
                        isLoadingRecentBlocked = false,
                        recentBlockedLogs = unique,
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                if (!isCurrentSession(profileId, sessionId)) return@launch
                _uiState.update { it.copy(isLoadingRecentBlocked = false) }
            }
        }
    }

    fun allowDomainQuick(domain: String) {
        if (requireEditableProfile() == null) return
        val normalized = normalizeDomainInput(domain)
        if (validateDomain(normalized, isEn()) != null) return
        val existing = _uiState.value.allowlist.firstOrNull { it.id.equals(normalized, ignoreCase = true) }
        if (existing != null) {
            if (!existing.active) {
                toggleDomainActive(DomainListType.ALLOWLIST, existing.id, true)
            } else {
                _events.tryEmit(
                    UiEvent.ShowSnackbar(
                        if (isEn()) "$normalized is already allowed" else "$normalized sudah ada di Allowlist",
                    ),
                )
            }
            return
        }
        addDomainInternal(
            type = DomainListType.ALLOWLIST,
            domain = normalized,
            active = true,
        )
    }

    fun setGuideReferenceRepo(repo: GuideReferenceRepo) {
        if (repo == _uiState.value.selectedGuideRepo) return
        guideSyncJob?.cancel()
        prefsStore.selectedGuideRepoId = repo.id
        val initialGuide = guideRepository.loadInitialGuide(repo)
        _uiState.update {
            it.copy(
                selectedGuideRepo = repo,
                yokoffingGuide = initialGuide,
                isSyncingGuide = false,
                guideSyncWarning = null,
            )
        }
        syncYokoffingGuideIfStale()
    }

    fun setYokoffingTier(tier: YokoffingTier) {
        prefsStore.selectedYokoffingTierId = tier.id
        _uiState.update { it.copy(selectedYokoffingTier = tier) }
    }

    fun syncYokoffingGuideIfStale() {
        val targetRepo = _uiState.value.selectedGuideRepo
        if (!guideRepository.isCacheStale(targetRepo)) return
        syncYokoffingGuide(force = false)
    }

    fun syncYokoffingGuide(force: Boolean = true) {
        if (_uiState.value.isSyncingGuide) return
        val targetRepo = _uiState.value.selectedGuideRepo
        val repoLabel = targetRepo.displayName
        guideSyncJob?.cancel()
        guideSyncJob = scope.launch {
            _uiState.update { it.copy(isSyncingGuide = true) }
            try {
                when (val result = guideRepository.syncFromGitHub(targetRepo, force = force)) {
                    is GuideSyncResult.Updated -> {
                        if (_uiState.value.selectedGuideRepo != targetRepo) return@launch
                        _uiState.update {
                            it.copy(
                                isSyncingGuide = false,
                                yokoffingGuide = result.guide,
                                guideSyncWarning = null,
                            )
                        }
                        if (force) {
                            _events.tryEmit(
                                UiEvent.ShowSnackbar(
                                    if (isEn()) {
                                        "$repoLabel guide updated from GitHub"
                                    } else {
                                        "Panduan $repoLabel berhasil diperbarui dari GitHub"
                                    },
                                ),
                            )
                        }
                    }
                    is GuideSyncResult.UpToDate -> {
                        if (_uiState.value.selectedGuideRepo != targetRepo) return@launch
                        _uiState.update {
                            it.copy(
                                isSyncingGuide = false,
                                yokoffingGuide = result.guide,
                                guideSyncWarning = null,
                            )
                        }
                        if (force) {
                            _events.tryEmit(
                                UiEvent.ShowSnackbar(
                                    if (isEn()) {
                                        "$repoLabel guide is already up to date"
                                    } else {
                                        "Panduan $repoLabel sudah versi terbaru"
                                    },
                                ),
                            )
                        }
                    }
                    is GuideSyncResult.Failed -> {
                        if (_uiState.value.selectedGuideRepo != targetRepo) return@launch
                        val warningMsg = result.localizedMessage(isEn())
                        _uiState.update {
                            it.copy(
                                isSyncingGuide = false,
                                yokoffingGuide = result.fallbackGuide,
                                guideSyncWarning = warningMsg,
                            )
                        }
                        if (force) {
                            _events.tryEmit(
                                UiEvent.ShowSnackbar(warningMsg),
                            )
                        }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                if (_uiState.value.selectedGuideRepo != targetRepo) return@launch
                val warningMsg = if (isEn()) {
                    "Failed to check GitHub for updates."
                } else {
                    "Gagal memeriksa pembaruan dari GitHub."
                }
                _uiState.update { it.copy(isSyncingGuide = false, guideSyncWarning = warningMsg) }
                if (force) {
                    _events.tryEmit(
                        UiEvent.ShowSnackbar(warningMsg),
                    )
                }
            }
        }
    }

    fun toggleTld(
        tld: String,
        blocked: Boolean,
        fromUndo: Boolean = false,
    ) {
        val apiKey = currentApiKey ?: return
        val profileId = requireEditableProfile()?.id ?: return
        val sessionId = profileSessionId
        val normalized = tld.trim().lowercase(Locale.ROOT).removePrefix(".")
        if (normalized.isEmpty()) return

        val debounceKey = "$profileId:tld:$normalized"
        val baseline = pendingBaselines.getOrPut(debounceKey) {
            normalized in _uiState.value.security.normalizedTldSet()
        }

        _uiState.update { it.copy(security = it.security.copyWithTld(normalized, blocked)) }
        markSaving()

        debouncer.run(debounceKey) {
            pendingBaselines.remove(debounceKey)
            if (blocked == baseline) {
                clearSavingIfIdle()
                return@run
            }
            try {
                repository.setTldBlocked(apiKey, profileId, normalized, blocked)
                if (!isCurrentSession(profileId, sessionId)) return@run
                markSaved()
                if (!fromUndo) {
                    _events.tryEmit(
                        UiEvent.ShowSnackbar(
                            message = if (isEn()) {
                                "TLD .$normalized ${if (blocked) "blocked" else "unblocked"}"
                            } else {
                                "TLD .$normalized ${if (blocked) "diblokir" else "dibuka"}"
                            },
                            actionLabel = s().undo,
                            onAction = { toggleTld(normalized, baseline, fromUndo = true) },
                        ),
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                if (!isCurrentSession(profileId, sessionId)) return@run
                _uiState.update { it.copy(security = it.security.copyWithTld(normalized, baseline)) }
                markError()
                _events.tryEmit(
                    UiEvent.ShowSnackbar(
                        if (isEn()) {
                            "Failed to update block for TLD .$normalized"
                        } else {
                            "Gagal mengubah blokir TLD .$normalized"
                        },
                    ),
                )
            }
        }
    }

    fun applyTldPack(
        tlds: List<String>,
        blockAll: Boolean,
        fromUndo: Boolean = false,
    ) {
        if (_uiState.value.isApplyingGuidePreset) return
        val apiKey = currentApiKey ?: return
        val profileId = requireEditableProfile()?.id ?: return
        val sessionId = profileSessionId
        val repoName = _uiState.value.selectedGuideRepo.displayName
        val normalizedTargets = tlds.mapNotNull {
            it.trim().lowercase(Locale.ROOT).removePrefix(".").takeIf(String::isNotBlank)
        }.distinct()
        if (normalizedTargets.isEmpty()) return

        val prevSec = _uiState.value.security
        val currentSet = prevSec.normalizedTldSet()
        val toChange = if (blockAll) {
            normalizedTargets.filterNot { it in currentSet }
        } else {
            normalizedTargets.filter { it in currentSet }
        }
        if (toChange.isEmpty()) {
            _events.tryEmit(
                UiEvent.ShowSnackbar(
                    if (isEn()) {
                        if (blockAll) "All recommended TLDs are already blocked" else "All recommended TLDs are already unblocked"
                    } else {
                        if (blockAll) "Semua TLD rekomendasi sudah aktif" else "Semua TLD rekomendasi sudah nonaktif"
                    },
                ),
            )
            return
        }

        var nextSec = prevSec
        for (tld in toChange) {
            nextSec = nextSec.copyWithTld(tld, blockAll)
        }
        _uiState.update { it.copy(security = nextSec, isApplyingGuidePreset = true) }
        markSaving()

        launchProfileMutation {
            try {
                for (tld in toChange) {
                    repository.setTldBlocked(apiKey, profileId, tld, blockAll)
                }
                if (!isCurrentSession(profileId, sessionId)) return@launchProfileMutation
                _uiState.update { it.copy(isApplyingGuidePreset = false) }
                markSaved(
                    if (isEn()) {
                        if (blockAll) "${toChange.size} TLDs blocked" else "${toChange.size} TLDs unblocked"
                    } else {
                        if (blockAll) "${toChange.size} TLD diblokir" else "${toChange.size} TLD dibuka"
                    },
                )
                if (!fromUndo) {
                    _events.tryEmit(
                        UiEvent.ShowSnackbar(
                            message = if (isEn()) {
                                if (blockAll) {
                                    "${toChange.size} $repoName recommended TLDs blocked"
                                } else {
                                    "${toChange.size} $repoName recommended TLDs unblocked"
                                }
                            } else {
                                if (blockAll) {
                                    "${toChange.size} TLD rekomendasi $repoName diblokir"
                                } else {
                                    "${toChange.size} TLD rekomendasi $repoName dibuka"
                                }
                            },
                            actionLabel = s().undo,
                            onAction = { applyTldPack(toChange, !blockAll, fromUndo = true) },
                        ),
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                if (!isCurrentSession(profileId, sessionId)) return@launchProfileMutation
                _uiState.update { it.copy(security = prevSec, isApplyingGuidePreset = false) }
                markError()
                _events.tryEmit(
                    UiEvent.ShowSnackbar(
                        if (isEn()) "Failed to update TLD pack" else "Gagal memperbarui paket TLD",
                    ),
                )
                loadAllForActiveProfile()
            }
        }
    }

    fun applyDomainPack(
        pack: YokoffingDomainPack,
        enable: Boolean,
        fromUndo: Boolean = false,
    ) {
        val apiKey = currentApiKey ?: return
        val profileId = requireEditableProfile()?.id ?: return
        val sessionId = profileSessionId
        val prevList = domainListFor(pack.listType)
        val existingByLower = prevList.associateBy { it.id.lowercase(Locale.ROOT) }

        val toAdd = mutableListOf<String>()
        val toPatch = mutableListOf<Pair<String, Boolean>>()

        for (rawDomain in pack.domains) {
            val domain = normalizeDomainInput(rawDomain)
            val existing = existingByLower[domain.lowercase(Locale.ROOT)]
            if (enable) {
                when {
                    existing == null -> toAdd += domain
                    !existing.active -> toPatch += existing.id to true
                }
            } else {
                if (existing != null && existing.active) {
                    toPatch += existing.id to false
                }
            }
        }

        if (toAdd.isEmpty() && toPatch.isEmpty()) return

        // Optimistic update
        val patchMap = toPatch.toMap()
        val updatedExisting = prevList.map { rule ->
            val nextActive = patchMap[rule.id]
            if (nextActive != null) rule.copy(active = nextActive) else rule
        }
        val addedRules = toAdd.map { DomainRule(id = it, active = true) }
        setDomainListFor(pack.listType, addedRules + updatedExisting)
        markSaving()

        launchProfileMutation {
            try {
                for (domain in toAdd) {
                    repository.addDomain(apiKey, profileId, pack.listType, domain)
                }
                for ((domain, active) in toPatch) {
                    repository.patchDomainActive(apiKey, profileId, pack.listType, domain, active)
                }
                if (!isCurrentSession(profileId, sessionId)) return@launchProfileMutation
                markSaved()
                if (!fromUndo) {
                    val packTitle = pack.localizedTitle(isEn())
                    val listLabel = pack.listType.localizedLabel(isEn())
                    _events.tryEmit(
                        UiEvent.ShowSnackbar(
                            message = if (isEn()) {
                                "$packTitle ${if (enable) "enabled" else "disabled"} in $listLabel"
                            } else {
                                "Paket $packTitle ${if (enable) "diaktifkan" else "dinonaktifkan"} di $listLabel"
                            },
                            actionLabel = s().undo,
                            onAction = {
                                undoDomainPackChanges(
                                    listType = pack.listType,
                                    addedDomains = toAdd,
                                    patchedDomains = toPatch,
                                    prevList = prevList,
                                )
                            },
                        ),
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: NextDnsException) {
                if (!isCurrentSession(profileId, sessionId)) return@launchProfileMutation
                setDomainListFor(pack.listType, prevList)
                markError()
                val packTitle = pack.localizedTitle(isEn())
                _events.tryEmit(
                    UiEvent.ShowSnackbar(
                        if (isEn()) {
                            "Failed to update $packTitle: ${e.localizedMessage(true)}"
                        } else {
                            "Gagal memperbarui paket $packTitle: ${e.userMessage}"
                        },
                    ),
                )
                loadAllForActiveProfile()
            } catch (_: Exception) {
                if (!isCurrentSession(profileId, sessionId)) return@launchProfileMutation
                setDomainListFor(pack.listType, prevList)
                markError()
                val packTitle = pack.localizedTitle(isEn())
                _events.tryEmit(
                    UiEvent.ShowSnackbar(
                        if (isEn()) "Failed to update $packTitle" else "Gagal memperbarui paket $packTitle",
                    ),
                )
                loadAllForActiveProfile()
            }
        }
    }

    private fun undoDomainPackChanges(
        listType: DomainListType,
        addedDomains: List<String>,
        patchedDomains: List<Pair<String, Boolean>>,
        prevList: List<DomainRule>,
    ) {
        val apiKey = currentApiKey ?: return
        val profileId = requireEditableProfile()?.id ?: return
        val sessionId = profileSessionId
        if (addedDomains.isEmpty() && patchedDomains.isEmpty()) return

        setDomainListFor(listType, prevList)
        markSaving()

        launchProfileMutation {
            try {
                for (domain in addedDomains) {
                    repository.deleteDomain(apiKey, profileId, listType, domain)
                }
                for ((domain, newActive) in patchedDomains) {
                    repository.patchDomainActive(apiKey, profileId, listType, domain, !newActive)
                }
                if (!isCurrentSession(profileId, sessionId)) return@launchProfileMutation
                markSaved(if (isEn()) "Changes undone" else "Perubahan dibatalkan")
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                if (!isCurrentSession(profileId, sessionId)) return@launchProfileMutation
                markError()
                _events.tryEmit(UiEvent.ShowSnackbar(s().undoFailedMessage))
                loadAllForActiveProfile()
            }
        }
    }

    fun applyYokoffingBlocklistTier(tier: YokoffingTier) {
        if (_uiState.value.isApplyingGuidePreset) return
        val apiKey = currentApiKey ?: return
        val profileId = requireEditableProfile()?.id ?: return
        val sessionId = profileSessionId
        val guide = _uiState.value.yokoffingGuide
        val plan = guide.blocklistPlanFor(tier)
        val prevPriv = _uiState.value.privacy

        val desired = plan.recommendedBlocklistIds.toSet()
        val toEnable = desired.filterNot { it in prevPriv.activeBlocklistIds }
        val toDisable = prevPriv.activeBlocklistIds.filter { id ->
            id !in desired && (
                (plan.removeNextDnsRecommended && id == "nextdns-recommended") ||
                    id in plan.omittedBlocklistIds ||
                    id in YokoffingGuideData.MANAGED_HAGEZI_AND_DEFAULT_BLOCKLISTS
                )
        }

        if (toEnable.isEmpty() && toDisable.isEmpty()) {
            val tierLabel = tier.localizedLabel(isEn(), _uiState.value.selectedGuideRepo)
            _events.tryEmit(
                UiEvent.ShowSnackbar(
                    if (isEn()) {
                        "Blocklists already match $tierLabel tier"
                    } else {
                        "Blocklist sudah sesuai tier $tierLabel"
                    },
                ),
            )
            return
        }

        val nextIds = (prevPriv.activeBlocklistIds - toDisable.toSet()) + toEnable.toSet()
        _uiState.update {
            it.copy(
                privacy = it.privacy.copy(activeBlocklistIds = nextIds),
                isApplyingGuidePreset = true,
            )
        }
        markSaving()

        val selectedRepo = _uiState.value.selectedGuideRepo
        val repoName = selectedRepo.displayName

        launchProfileMutation {
            try {
                for (id in toEnable) {
                    repository.setBlocklistEnabled(apiKey, profileId, id, true)
                }
                for (id in toDisable) {
                    repository.setBlocklistEnabled(apiKey, profileId, id, false)
                }
                if (!isCurrentSession(profileId, sessionId)) return@launchProfileMutation
                _uiState.update { it.copy(isApplyingGuidePreset = false) }
                val tierShort = tier.localizedShortLabel(isEn(), selectedRepo)
                val tierLabel = tier.localizedLabel(isEn(), selectedRepo)
                markSaved(if (isEn()) "$tierShort blocklists applied" else "Blocklist $tierShort diterapkan")
                _events.tryEmit(
                    UiEvent.ShowSnackbar(
                        message = if (isEn()) {
                            "Blocklists updated to $tierLabel tier"
                        } else {
                            "Blocklist disesuaikan ke tier $tierLabel"
                        },
                        actionLabel = s().undo,
                        onAction = { restoreBlocklists(prevPriv.activeBlocklistIds) },
                    ),
                )
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                if (!isCurrentSession(profileId, sessionId)) return@launchProfileMutation
                _uiState.update { it.copy(privacy = prevPriv, isApplyingGuidePreset = false) }
                markError()
                _events.tryEmit(
                    UiEvent.ShowSnackbar(
                        if (isEn()) "Failed to update $repoName blocklists" else "Gagal menyesuaikan blocklist $repoName",
                    ),
                )
                loadAllForActiveProfile()
            }
        }
    }

    private fun restoreBlocklists(targetIds: Set<String>) {
        val apiKey = currentApiKey ?: return
        val profileId = requireEditableProfile()?.id ?: return
        val sessionId = profileSessionId
        val current = _uiState.value.privacy.activeBlocklistIds
        val toEnable = targetIds - current
        val toDisable = current - targetIds
        if (toEnable.isEmpty() && toDisable.isEmpty()) return

        _uiState.update { it.copy(privacy = it.privacy.copy(activeBlocklistIds = targetIds)) }
        markSaving()

        launchProfileMutation {
            try {
                for (id in toEnable) repository.setBlocklistEnabled(apiKey, profileId, id, true)
                for (id in toDisable) repository.setBlocklistEnabled(apiKey, profileId, id, false)
                if (!isCurrentSession(profileId, sessionId)) return@launchProfileMutation
                markSaved(if (isEn()) "Blocklists restored" else "Blocklist dikembalikan")
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                if (!isCurrentSession(profileId, sessionId)) return@launchProfileMutation
                markError()
                _events.tryEmit(UiEvent.ShowSnackbar(s().undoFailedMessage))
                loadAllForActiveProfile()
            }
        }
    }

    /**
     * Applies the full Yokoffing NextDNS configuration guide for the chosen tier:
     * - API-supported boolean toggles across Security, Privacy, Parental Control, and Settings
     * - Recommended HaGeZi / OISD blocklist tier (removing redundant default/other HaGeZi tiers)
     * - Recommended log storage location (Switzerland / `ch`)
     * - Optional 24 abused TLDs and essential `nextdns.io` allowlist entry
     */
    fun applyFullYokoffingGuide(
        tier: YokoffingTier,
        includeTlds: Boolean,
        includeEssentialAllowlist: Boolean,
        cleanExtraDomainLists: Boolean = false,
        cleanGuideExtras: Boolean = false,
    ) {
        if (_uiState.value.isApplyingGuidePreset) return
        val apiKey = currentApiKey ?: return
        val profileId = requireEditableProfile()?.id ?: return
        val sessionId = profileSessionId
        debouncer.cancelAll()
        pendingBaselines.clear()
        val state = _uiState.value
        val guide = state.yokoffingGuide

        val prevSec = state.security
        val prevPriv = state.privacy
        val prevPar = state.parentalControl
        val prevSet = state.settings
        val prevDeny = state.denylist
        val prevAllow = state.allowlist

        val securityUpdates = linkedMapOf<String, Boolean>()
        val privacyUpdates = linkedMapOf<String, Boolean>()
        val parentalUpdates = linkedMapOf<String, Boolean>()
        val settingsUpdates = linkedMapOf<String, Boolean>()

        val claimedKeysBySection = guide.toggles
            .filter { !it.apiKey.isNullOrBlank() }
            .groupBy { it.section }
            .mapValues { (_, items) -> items.mapNotNull { it.apiKey }.toSet() }

        for (item in guide.toggles) {
            val liveKeys = when (item.section) {
                "security" -> prevSec.boolToggles.keys
                "privacy" -> prevPriv.boolToggles.keys
                "parentalControl" -> prevPar.boolToggles.keys
                "settings" -> prevSet.boolToggles.keys
                else -> emptySet()
            }
            val claimedInSection = claimedKeysBySection[item.section].orEmpty()
            val excluded = if (item.apiKey.isNullOrBlank()) claimedInSection else emptySet()
            val resolvedKey = item.resolveApiKey(liveKeys, excluded) ?: continue
            val target = item.targetValueFor(tier)
            val current = currentSectionBoolValue(item.section, resolvedKey)
            if (current != target) {
                when (item.section) {
                    "security" -> securityUpdates[resolvedKey] = target
                    "privacy" -> privacyUpdates[resolvedKey] = target
                    "parentalControl" -> parentalUpdates[resolvedKey] = target
                    "settings" -> settingsUpdates[resolvedKey] = target
                }
            }
        }

        val blocklistPlan = guide.blocklistPlanFor(tier)
        val desiredBlocklists = blocklistPlan.recommendedBlocklistIds.toSet()
        val blocklistsToEnable = desiredBlocklists.filterNot { it in prevPriv.activeBlocklistIds }
        val blocklistsToDisable = prevPriv.activeBlocklistIds.filter { id ->
            id !in desiredBlocklists && (
                (blocklistPlan.removeNextDnsRecommended && id == "nextdns-recommended") ||
                    id in blocklistPlan.omittedBlocklistIds ||
                    id in YokoffingGuideData.MANAGED_HAGEZI_AND_DEFAULT_BLOCKLISTS
                )
        }

        val nativesToDisable = if (cleanGuideExtras && guide.clearNativeTrackingWhenApplying) {
            prevPriv.activeNativeIds.toList()
        } else {
            emptyList()
        }

        val targetLogLocation = guide.recommendedLogLocation
            ?.takeIf { !it.equals(prevSet.logLocation, ignoreCase = true) }
        val targetLogRetention = guide.recommendedLogRetention
            ?.takeIf { it != prevSet.logRetention }

        val recommendedCategories = guide.parentalCategoriesFor(tier)
        val managedCategories = guide.managedParentalCategories()
        val categoriesToEnable = recommendedCategories.filter { prevPar.categories[it] != true }
        val categoriesToDisable = managedCategories.filter { id ->
            id !in recommendedCategories && prevPar.categories[id] == true
        }
        val servicesToDisable = if (cleanGuideExtras && guide.clearParentalServicesWhenApplying) {
            prevPar.services.filter { it.value }.keys.toList()
        } else {
            emptyList()
        }

        val currentTldSet = prevSec.normalizedTldSet()
        val tldsToAdd = if (includeTlds) {
            guide.recommendedTlds.filterNot { it in currentTldSet }
        } else {
            emptyList()
        }

        val guideEssentialAllowDomains = guide.allowlistPacks
            .filter { it.isEssential }
            .flatMap { it.domains }
            .distinct()
        val guideEssentialAllowLower = guideEssentialAllowDomains.map { it.lowercase(Locale.ROOT) }.toSet()
        val essentialAllowDomains = if (includeEssentialAllowlist) guideEssentialAllowDomains else emptyList()
        val existingAllowByLower = prevAllow.associateBy { it.id.lowercase(Locale.ROOT) }
        val allowToAdd = mutableListOf<String>()
        val allowToActivate = mutableListOf<String>()
        for (d in essentialAllowDomains) {
            val existing = existingAllowByLower[d.lowercase(Locale.ROOT)]
            when {
                existing == null -> allowToAdd += d
                !existing.active -> allowToActivate += existing.id
            }
        }

        val denyToDelete = if (cleanExtraDomainLists) prevDeny else emptyList()
        val allowToDelete = if (cleanExtraDomainLists) {
            prevAllow.filter { it.id.lowercase(Locale.ROOT) !in guideEssentialAllowLower }
        } else {
            emptyList()
        }

        val secChanges = securityUpdates.size + tldsToAdd.size
        val privChanges = privacyUpdates.size + blocklistsToEnable.size + blocklistsToDisable.size + nativesToDisable.size
        val parChanges = parentalUpdates.size + categoriesToEnable.size + categoriesToDisable.size + servicesToDisable.size
        val setChanges = settingsUpdates.size + (if (targetLogLocation != null) 1 else 0) + (if (targetLogRetention != null) 1 else 0)
        val listChanges = allowToAdd.size + allowToActivate.size + denyToDelete.size + allowToDelete.size

        val totalChanges = secChanges + privChanges + parChanges + setChanges + listChanges

        val selectedRepo = state.selectedGuideRepo
        val repoName = selectedRepo.displayName
        val tierLabel = tier.localizedLabel(isEn(), selectedRepo)

        if (totalChanges == 0) {
            _events.tryEmit(
                UiEvent.ShowSnackbar(
                    if (isEn()) {
                        "Your profile already matches the $repoName ($tierLabel) guide"
                    } else {
                        "Profil Anda sudah sesuai panduan $repoName ($tierLabel)"
                    },
                ),
            )
            return
        }

        val sectionParts = buildList {
            if (secChanges > 0) add("${if (isEn()) "Security" else "Keamanan"} $secChanges")
            if (privChanges > 0) add("${if (isEn()) "Privacy" else "Privasi"} $privChanges")
            if (parChanges > 0) add("Parental $parChanges")
            if (setChanges > 0) add("${if (isEn()) "Settings" else "Setelan"} $setChanges")
            if (listChanges > 0) add("${if (isEn()) "Lists" else "Daftar"} $listChanges")
        }.joinToString(" · ")

        // Optimistic update
        var nextSec = prevSec.copy(boolToggles = prevSec.boolToggles + securityUpdates)
        for (tld in tldsToAdd) {
            nextSec = nextSec.copyWithTld(tld, true)
        }
        val nextBlocklistIds = (prevPriv.activeBlocklistIds - blocklistsToDisable.toSet()) + blocklistsToEnable.toSet()
        val nextNativeIds = prevPriv.activeNativeIds - nativesToDisable.toSet()
        val nextPriv = prevPriv.copy(
            boolToggles = prevPriv.boolToggles + privacyUpdates,
            activeBlocklistIds = nextBlocklistIds,
            activeNativeIds = nextNativeIds,
        )
        val nextCategories = prevPar.categories.toMutableMap().apply {
            categoriesToEnable.forEach { put(it, true) }
            categoriesToDisable.forEach { remove(it) }
        }
        val nextServices = prevPar.services.toMutableMap().apply {
            servicesToDisable.forEach { remove(it) }
        }
        val nextPar = prevPar.copy(
            boolToggles = prevPar.boolToggles + parentalUpdates,
            categories = nextCategories,
            services = nextServices,
        )
        val nextSet = prevSet.copy(
            boolToggles = prevSet.boolToggles + settingsUpdates,
            logLocation = targetLogLocation ?: prevSet.logLocation,
            logRetention = targetLogRetention ?: prevSet.logRetention,
        )
        val activateSet = allowToActivate.toSet()
        val deletedAllowIds = allowToDelete.map { it.id.lowercase(Locale.ROOT) }.toSet()
        val nextDeny = if (cleanExtraDomainLists) emptyList() else prevDeny
        val nextAllow = allowToAdd.map { DomainRule(id = it, active = true) } +
            prevAllow
                .filterNot { it.id.lowercase(Locale.ROOT) in deletedAllowIds }
                .map { if (it.id in activateSet) it.copy(active = true) else it }

        val tierLabelEn = tier.localizedLabel(true, selectedRepo)
        val tierLabelId = tier.localizedLabel(false, selectedRepo)
        val updatedSnapshots = recordPreApplySnapshot(
            profileId = profileId,
            labelId = "Sebelum $repoName ($tierLabelId)",
            labelEn = "Before $repoName ($tierLabelEn)",
            config = ProfileFullConfig(
                security = prevSec,
                privacy = prevPriv,
                parentalControl = prevPar,
                settings = prevSet,
                denylist = prevDeny,
                allowlist = prevAllow,
                rewrites = _uiState.value.rewrites,
            ),
        )

        _uiState.update {
            it.copy(
                security = nextSec,
                privacy = nextPriv,
                parentalControl = nextPar,
                settings = nextSet,
                denylist = nextDeny,
                allowlist = nextAllow,
                isApplyingGuidePreset = true,
                applyProgressLabel = if (isEn()) "Preparing changes..." else "Menyiapkan perubahan...",
                profileSnapshots = updatedSnapshots,
            )
        }
        markSaving()

        launchProfileMutation {
            var completedOps = 0
            var failedOps = 0
            var lastErrorMsg: String? = null
            var rateLimitStopped = false

            suspend fun runStep(op: suspend () -> Unit): Boolean {
                return try {
                    executeResilientMutation(op)
                    completedOps++
                    true
                } catch (e: CancellationException) {
                    throw e
                } catch (e: NextDnsException) {
                    failedOps++
                    lastErrorMsg = e.localizedMessage(isEn())
                    if (e.isRateLimited || e.isUnauthorized) {
                        rateLimitStopped = true
                    }
                    false
                } catch (_: Exception) {
                    failedOps++
                    lastErrorMsg = if (isEn()) "Failed to apply one or more items" else "Gagal menerapkan sebagian item"
                    false
                }
            }

            fun setStep(labelId: String, labelEn: String) {
                if (isCurrentSession(profileId, sessionId)) {
                    _uiState.update { it.copy(applyProgressLabel = if (isEn()) labelEn else labelId) }
                }
            }

            try {
                if (securityUpdates.isNotEmpty() || tldsToAdd.isNotEmpty()) {
                    setStep("Keamanan (1/5)", "Security (1/5)")
                    if (securityUpdates.isNotEmpty() && !rateLimitStopped) {
                        runStep { repository.patchSecurity(apiKey, profileId, securityUpdates) }
                    }
                    for (tld in tldsToAdd) {
                        if (rateLimitStopped) break
                        runStep { repository.setTldBlocked(apiKey, profileId, tld, true) }
                    }
                }

                if (!rateLimitStopped && (privacyUpdates.isNotEmpty() || blocklistsToEnable.isNotEmpty() || blocklistsToDisable.isNotEmpty() || nativesToDisable.isNotEmpty())) {
                    setStep("Privasi & Blocklist (2/5)", "Privacy & Blocklists (2/5)")
                    if (privacyUpdates.isNotEmpty()) {
                        runStep { repository.patchPrivacy(apiKey, profileId, privacyUpdates) }
                    }
                    for (id in blocklistsToEnable) {
                        if (rateLimitStopped) break
                        runStep { repository.setBlocklistEnabled(apiKey, profileId, id, true) }
                    }
                    for (id in blocklistsToDisable) {
                        if (rateLimitStopped) break
                        runStep { repository.setBlocklistEnabled(apiKey, profileId, id, false) }
                    }
                    for (nativeId in nativesToDisable) {
                        if (rateLimitStopped) break
                        runStep { repository.setNativeTrackerEnabled(apiKey, profileId, nativeId, false) }
                    }
                }

                if (!rateLimitStopped && (parentalUpdates.isNotEmpty() || categoriesToEnable.isNotEmpty() || categoriesToDisable.isNotEmpty() || servicesToDisable.isNotEmpty())) {
                    setStep("Kontrol Orang Tua (3/5)", "Parental Control (3/5)")
                    if (parentalUpdates.isNotEmpty()) {
                        runStep { repository.patchParentalControl(apiKey, profileId, parentalUpdates) }
                    }
                    for (cat in categoriesToEnable) {
                        if (rateLimitStopped) break
                        runStep { repository.setParentalCategory(apiKey, profileId, cat, true) }
                    }
                    for (cat in categoriesToDisable) {
                        if (rateLimitStopped) break
                        runStep { repository.setParentalCategory(apiKey, profileId, cat, false) }
                    }
                    for (svc in servicesToDisable) {
                        if (rateLimitStopped) break
                        runStep { repository.setParentalService(apiKey, profileId, svc, false) }
                    }
                }

                if (!rateLimitStopped && (settingsUpdates.isNotEmpty() || targetLogLocation != null || targetLogRetention != null)) {
                    setStep("Setelan & Log (4/5)", "Settings & Logs (4/5)")
                    for ((key, value) in settingsUpdates) {
                        if (rateLimitStopped) break
                        runStep { repository.patchSettingsKey(apiKey, profileId, key, value) }
                    }
                    if (!rateLimitStopped && (targetLogLocation != null || targetLogRetention != null)) {
                        runStep {
                            repository.patchLogMetadata(
                                apiKey = apiKey,
                                profileId = profileId,
                                retention = targetLogRetention,
                                location = targetLogLocation,
                            )
                        }
                    }
                }

                if (!rateLimitStopped && (allowToAdd.isNotEmpty() || allowToActivate.isNotEmpty() || denyToDelete.isNotEmpty() || allowToDelete.isNotEmpty())) {
                    setStep("Denylist & Allowlist (5/5)", "Denylist & Allowlist (5/5)")
                    for (domain in allowToAdd) {
                        if (rateLimitStopped) break
                        runStep { repository.addDomain(apiKey, profileId, DomainListType.ALLOWLIST, domain) }
                    }
                    for (domain in allowToActivate) {
                        if (rateLimitStopped) break
                        runStep { repository.patchDomainActive(apiKey, profileId, DomainListType.ALLOWLIST, domain, true) }
                    }
                    for (rule in denyToDelete) {
                        if (rateLimitStopped) break
                        runStep { repository.deleteDomain(apiKey, profileId, DomainListType.DENYLIST, rule.id) }
                    }
                    for (rule in allowToDelete) {
                        if (rateLimitStopped) break
                        runStep { repository.deleteDomain(apiKey, profileId, DomainListType.ALLOWLIST, rule.id) }
                    }
                }

                if (!isCurrentSession(profileId, sessionId)) return@launchProfileMutation

                if (failedOps == 0) {
                    _uiState.update { it.copy(isApplyingGuidePreset = false, applyProgressLabel = null) }
                    markSaved(if (isEn()) "$repoName guide applied" else "Panduan $repoName diterapkan")
                    _events.tryEmit(
                        UiEvent.ShowSnackbar(
                            message = "$repoName ($tierLabel): $sectionParts",
                            actionLabel = s().undo,
                            onAction = {
                                restoreYokoffingSnapshot(
                                    prevSec = prevSec,
                                    prevPriv = prevPriv,
                                    prevPar = prevPar,
                                    prevSet = prevSet,
                                    prevDeny = prevDeny,
                                    prevAllow = prevAllow,
                                    changedSecKeys = securityUpdates.keys,
                                    changedPrivKeys = privacyUpdates.keys,
                                    changedParKeys = parentalUpdates.keys,
                                    changedSetKeys = settingsUpdates.keys,
                                    enabledCategories = categoriesToEnable,
                                    disabledCategories = categoriesToDisable,
                                    disabledNativeIds = nativesToDisable,
                                    disabledServices = servicesToDisable,
                                    addedTlds = tldsToAdd,
                                    addedAllowDomains = allowToAdd,
                                    activatedAllowDomains = allowToActivate,
                                    deletedDenyRules = denyToDelete,
                                    deletedAllowRules = allowToDelete,
                                    prevLogLocation = if (targetLogLocation != null) prevSet.logLocation else null,
                                    prevLogRetention = if (targetLogRetention != null) prevSet.logRetention else null,
                                )
                            },
                        ),
                    )
                } else {
                    _uiState.update {
                        if (completedOps == 0) {
                            it.copy(
                                security = prevSec,
                                privacy = prevPriv,
                                parentalControl = prevPar,
                                settings = prevSet,
                                denylist = prevDeny,
                                allowlist = prevAllow,
                                isApplyingGuidePreset = false,
                                applyProgressLabel = null,
                            )
                        } else {
                            it.copy(isApplyingGuidePreset = false, applyProgressLabel = null)
                        }
                    }
                    markError()
                    val summaryMsg = if (completedOps > 0) {
                        if (isEn()) {
                            "Partially applied ($completedOps succeeded, $failedOps failed). ${lastErrorMsg.orEmpty()}".trim()
                        } else {
                            "Sebagian diterapkan ($completedOps berhasil, $failedOps gagal). ${lastErrorMsg.orEmpty()}".trim()
                        }
                    } else {
                        lastErrorMsg ?: if (isEn()) "Failed to apply $repoName guide" else "Gagal menerapkan panduan $repoName"
                    }
                    loadAllForActiveProfile()
                    _events.tryEmit(
                        UiEvent.ShowSnackbar(
                            message = summaryMsg,
                            actionLabel = s().retryAction,
                            onAction = {
                                applyFullYokoffingGuide(
                                    tier = tier,
                                    includeTlds = includeTlds,
                                    includeEssentialAllowlist = includeEssentialAllowlist,
                                    cleanExtraDomainLists = cleanExtraDomainLists,
                                    cleanGuideExtras = cleanGuideExtras,
                                )
                            },
                        ),
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: NextDnsException) {
                if (!isCurrentSession(profileId, sessionId)) return@launchProfileMutation
                _uiState.update {
                    it.copy(
                        security = prevSec,
                        privacy = prevPriv,
                        parentalControl = prevPar,
                        settings = prevSet,
                        denylist = prevDeny,
                        allowlist = prevAllow,
                        isApplyingGuidePreset = false,
                        applyProgressLabel = null,
                    )
                }
                markError()
                _events.tryEmit(
                    UiEvent.ShowSnackbar(
                        if (isEn()) {
                            "Failed to apply $repoName guide (${e.localizedMessage(true)})"
                        } else {
                            "Gagal menerapkan panduan $repoName (${e.userMessage})"
                        },
                    ),
                )
                loadAllForActiveProfile()
            } catch (_: Exception) {
                if (!isCurrentSession(profileId, sessionId)) return@launchProfileMutation
                _uiState.update {
                    it.copy(
                        security = prevSec,
                        privacy = prevPriv,
                        parentalControl = prevPar,
                        settings = prevSet,
                        denylist = prevDeny,
                        allowlist = prevAllow,
                        isApplyingGuidePreset = false,
                        applyProgressLabel = null,
                    )
                }
                markError()
                _events.tryEmit(
                    UiEvent.ShowSnackbar(
                        if (isEn()) "Failed to apply $repoName guide" else "Gagal menerapkan panduan $repoName",
                    ),
                )
                loadAllForActiveProfile()
            }
        }
    }

    private fun restoreYokoffingSnapshot(
        prevSec: SecurityConfig,
        prevPriv: PrivacyConfig,
        prevPar: ParentalControlConfig,
        prevSet: SettingsConfig,
        prevDeny: List<DomainRule>,
        prevAllow: List<DomainRule>,
        changedSecKeys: Set<String>,
        changedPrivKeys: Set<String>,
        changedParKeys: Set<String>,
        changedSetKeys: Set<String>,
        enabledCategories: List<String>,
        disabledCategories: List<String>,
        disabledNativeIds: List<String> = emptyList(),
        disabledServices: List<String> = emptyList(),
        addedTlds: List<String>,
        addedAllowDomains: List<String>,
        activatedAllowDomains: List<String>,
        deletedDenyRules: List<DomainRule>,
        deletedAllowRules: List<DomainRule>,
        prevLogLocation: String?,
        prevLogRetention: Int?,
    ) {
        if (_uiState.value.isApplyingGuidePreset) return
        val apiKey = currentApiKey ?: return
        val profileId = requireEditableProfile()?.id ?: return
        val sessionId = profileSessionId
        debouncer.cancelAll()
        pendingBaselines.clear()
        val currentPrivIds = _uiState.value.privacy.activeBlocklistIds

        val secRestore = changedSecKeys.associateWith { prevSec.valueFor(it) }
        val privRestore = changedPrivKeys.associateWith { prevPriv.valueFor(it) }
        val parRestore = changedParKeys.associateWith { prevPar.valueFor(it) }
        val setRestore = changedSetKeys.associateWith { prevSet.valueFor(it) }
        val blToEnable = prevPriv.activeBlocklistIds - currentPrivIds
        val blToDisable = currentPrivIds - prevPriv.activeBlocklistIds

        _uiState.update {
            it.copy(
                security = prevSec,
                privacy = prevPriv,
                parentalControl = prevPar,
                settings = prevSet,
                denylist = prevDeny,
                allowlist = prevAllow,
                isApplyingGuidePreset = true,
            )
        }
        markSaving()

        launchProfileMutation {
            try {
                if (secRestore.isNotEmpty()) repository.patchSecurity(apiKey, profileId, secRestore)
                if (privRestore.isNotEmpty()) repository.patchPrivacy(apiKey, profileId, privRestore)
                if (parRestore.isNotEmpty()) repository.patchParentalControl(apiKey, profileId, parRestore)
                for (cat in enabledCategories) {
                    repository.setParentalCategory(apiKey, profileId, cat, false)
                }
                for (cat in disabledCategories) {
                    repository.setParentalCategory(
                        apiKey = apiKey,
                        profileId = profileId,
                        categoryId = cat,
                        active = true,
                        recreation = prevPar.categoryRecreation[cat] == true,
                    )
                }
                for (svc in disabledServices) {
                    repository.setParentalService(
                        apiKey = apiKey,
                        profileId = profileId,
                        serviceId = svc,
                        active = true,
                        recreation = prevPar.serviceRecreation[svc] == true,
                    )
                }
                for ((k, v) in setRestore) repository.patchSettingsKey(apiKey, profileId, k, v)
                if (!prevLogLocation.isNullOrBlank() || prevLogRetention != null) {
                    repository.patchLogMetadata(
                        apiKey = apiKey,
                        profileId = profileId,
                        retention = prevLogRetention,
                        location = prevLogLocation,
                    )
                }
                for (id in blToEnable) repository.setBlocklistEnabled(apiKey, profileId, id, true)
                for (id in blToDisable) repository.setBlocklistEnabled(apiKey, profileId, id, false)
                for (nativeId in disabledNativeIds) {
                    repository.setNativeTrackerEnabled(apiKey, profileId, nativeId, true)
                }
                for (tld in addedTlds) repository.setTldBlocked(apiKey, profileId, tld, false)
                for (domain in addedAllowDomains) {
                    repository.deleteDomain(apiKey, profileId, DomainListType.ALLOWLIST, domain)
                }
                for (domain in activatedAllowDomains) {
                    repository.patchDomainActive(apiKey, profileId, DomainListType.ALLOWLIST, domain, false)
                }
                for (rule in deletedDenyRules) {
                    repository.addDomain(apiKey, profileId, DomainListType.DENYLIST, rule.id)
                    if (!rule.active) {
                        repository.patchDomainActive(apiKey, profileId, DomainListType.DENYLIST, rule.id, false)
                    }
                }
                for (rule in deletedAllowRules) {
                    repository.addDomain(apiKey, profileId, DomainListType.ALLOWLIST, rule.id)
                    if (!rule.active) {
                        repository.patchDomainActive(apiKey, profileId, DomainListType.ALLOWLIST, rule.id, false)
                    }
                }

                if (!isCurrentSession(profileId, sessionId)) return@launchProfileMutation
                _uiState.update { it.copy(isApplyingGuidePreset = false) }
                markSaved(if (isEn()) "Changes undone" else "Perubahan dibatalkan")
                _events.tryEmit(
                    UiEvent.ShowSnackbar(
                        if (isEn()) {
                            "Configuration restored to previous state"
                        } else {
                            "Konfigurasi dikembalikan ke posisi sebelumnya"
                        },
                    ),
                )
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                if (!isCurrentSession(profileId, sessionId)) return@launchProfileMutation
                _uiState.update { it.copy(isApplyingGuidePreset = false) }
                markError()
                _events.tryEmit(UiEvent.ShowSnackbar(s().undoFailedMessage))
                loadAllForActiveProfile()
            }
        }
    }

    fun addDomain(
        type: DomainListType,
        rawDomain: String,
        onValidationError: (String) -> Unit = {},
        onSuccess: () -> Unit = {},
    ) {
        if (requireEditableProfile() == null) {
            onValidationError(s().viewerReadOnlyActionBlocked)
            return
        }
        val error = validateDomain(
            input = rawDomain,
            isEnglish = isEn(),
            allowBareTld = (type == DomainListType.DENYLIST),
        )
        if (error != null) {
            onValidationError(error)
            return
        }
        val domain = normalizeDomainInput(rawDomain)
        addDomainInternal(
            type = type,
            domain = domain,
            active = true,
            onDuplicateError = onValidationError,
            onSuccess = onSuccess,
        )
    }

    fun addDomainsBulk(
        type: DomainListType,
        rawInput: String,
        onValidationError: (String) -> Unit = {},
        onSuccess: () -> Unit = {},
    ) {
        if (requireEditableProfile() == null) {
            onValidationError(s().viewerReadOnlyActionBlocked)
            return
        }
        val domains = parseBulkDomains(rawInput)
        if (domains.isEmpty()) {
            val emptyErr = validateDomain(
                input = "",
                isEnglish = isEn(),
                allowBareTld = (type == DomainListType.DENYLIST),
            ) ?: if (isEn()) "Domain name cannot be empty." else "Nama domain tidak boleh kosong."
            onValidationError(emptyErr)
            return
        }
        if (domains.size == 1) {
            addDomain(type, domains.first(), onValidationError, onSuccess)
            return
        }
        val allowBareTld = type == DomainListType.DENYLIST
        for (domain in domains) {
            val err = validateDomain(
                input = domain,
                isEnglish = isEn(),
                allowBareTld = allowBareTld,
            )
            if (err != null) {
                onValidationError("$domain: $err")
                return
            }
        }
        val apiKey = currentApiKey
        if (apiKey == null) {
            onValidationError(if (isEn()) "Session expired" else "Sesi berakhir")
            return
        }
        val profileId = requireEditableProfile()?.id
        if (profileId == null) {
            onValidationError(s().viewerReadOnlyActionBlocked)
            return
        }
        val sessionId = profileSessionId
        markSaving()

        launchProfileMutation {
            var addedCount = 0
            var reactivatedCount = 0
            var skippedCount = 0
            var failedCount = 0
            var lastError: String? = null

            for (domain in domains) {
                if (!isCurrentSession(profileId, sessionId)) return@launchProfileMutation
                val existing = domainListFor(type).firstOrNull { it.id.equals(domain, ignoreCase = true) }
                if (existing != null) {
                    if (existing.active) {
                        skippedCount++
                        continue
                    }
                    try {
                        repository.patchDomainActive(apiKey, profileId, type, existing.id, true)
                        if (!isCurrentSession(profileId, sessionId)) return@launchProfileMutation
                        applyDomainActiveInMemory(type, existing.id, true)
                        reactivatedCount++
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: NextDnsException) {
                        failedCount++
                        lastError = e.localizedMessage(isEn())
                        if (e.isRateLimited || e.isUnauthorized) break
                    } catch (_: Exception) {
                        failedCount++
                    }
                    continue
                }

                try {
                    repository.addDomain(apiKey, profileId, type, domain)
                    if (!isCurrentSession(profileId, sessionId)) return@launchProfileMutation
                    val currentList = domainListFor(type)
                    if (currentList.none { it.id.equals(domain, ignoreCase = true) }) {
                        setDomainListFor(type, listOf(DomainRule(id = domain, active = true)) + currentList)
                    }
                    addedCount++
                } catch (e: CancellationException) {
                    throw e
                } catch (e: NextDnsException) {
                    failedCount++
                    lastError = e.localizedMessage(isEn())
                    if (e.isRateLimited || e.isUnauthorized) break
                } catch (_: Exception) {
                    failedCount++
                }
            }

            if (!isCurrentSession(profileId, sessionId)) return@launchProfileMutation
            val changedCount = addedCount + reactivatedCount
            val label = type.localizedLabel(isEn())
            if (failedCount == 0) {
                markSaved()
                onSuccess()
                val msg = when {
                    changedCount == 0 && skippedCount > 0 -> if (isEn()) {
                        "All $skippedCount domains are already active in $label"
                    } else {
                        "Semua $skippedCount domain sudah aktif di $label"
                    }
                    skippedCount > 0 -> if (isEn()) {
                        "Added $changedCount domains to $label ($skippedCount already active)"
                    } else {
                        "$changedCount domain ditambahkan ke $label ($skippedCount sudah aktif)"
                    }
                    else -> if (isEn()) {
                        "Added $changedCount domains to $label"
                    } else {
                        "$changedCount domain ditambahkan ke $label"
                    }
                }
                _events.tryEmit(UiEvent.ShowSnackbar(msg))
            } else if (changedCount > 0) {
                markError()
                onSuccess()
                val msg = if (isEn()) {
                    "Added $changedCount domains to $label ($failedCount failed)"
                } else {
                    "$changedCount domain ditambahkan ke $label ($failedCount gagal)"
                }
                _events.tryEmit(UiEvent.ShowSnackbar(msg))
            } else {
                markError()
                val errMsg = lastError ?: if (isEn()) "Failed to add domains" else "Gagal menambah domain"
                onValidationError(errMsg)
                _events.tryEmit(UiEvent.ShowSnackbar(errMsg))
            }
        }
    }

    fun addRewrite(
        rawName: String,
        rawContent: String,
        onValidationError: (String) -> Unit = {},
        onSuccess: () -> Unit = {},
    ) {
        if (requireEditableProfile() == null) {
            onValidationError(s().viewerReadOnlyActionBlocked)
            return
        }
        val nameError = validateDomain(rawName, isEnglish = isEn(), allowBareTld = false)
        if (nameError != null) {
            onValidationError(nameError)
            return
        }
        val contentError = validateRewriteTarget(rawContent, isEnglish = isEn())
        if (contentError != null) {
            onValidationError(contentError)
            return
        }
        val normalizedName = normalizeDomainInput(rawName)
        val cleanContent = rawContent.trim()
        val duplicate = _uiState.value.rewrites.any {
            it.name.equals(normalizedName, ignoreCase = true) &&
                it.content.equals(cleanContent, ignoreCase = true)
        }
        if (duplicate) {
            onValidationError(
                if (isEn()) {
                    "Rewrite $normalizedName -> $cleanContent already exists."
                } else {
                    "Rewrite $normalizedName -> $cleanContent sudah ada."
                },
            )
            return
        }
        val apiKey = currentApiKey
        if (apiKey == null) {
            onValidationError(if (isEn()) "Session expired" else "Sesi berakhir")
            return
        }
        val profileId = requireEditableProfile()?.id ?: return
        val sessionId = profileSessionId
        markSaving()

        launchProfileMutation {
            try {
                val created = repository.addRewrite(apiKey, profileId, normalizedName, cleanContent)
                if (!isCurrentSession(profileId, sessionId)) return@launchProfileMutation
                _uiState.update { state ->
                    val filtered = state.rewrites.filterNot { it.id == created.id }
                    state.copy(rewrites = listOf(created) + filtered)
                }
                markSaved()
                onSuccess()
                _events.tryEmit(
                    UiEvent.ShowSnackbar(
                        if (isEn()) {
                            "Added rewrite ${created.name} -> ${created.content}"
                        } else {
                            "Rewrite ditambahkan: ${created.name} -> ${created.content}"
                        },
                    ),
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: NextDnsException) {
                if (!isCurrentSession(profileId, sessionId)) return@launchProfileMutation
                markError()
                val msg = e.localizedMessage(isEn())
                onValidationError(msg)
                _events.tryEmit(UiEvent.ShowSnackbar(msg))
            } catch (_: Exception) {
                if (!isCurrentSession(profileId, sessionId)) return@launchProfileMutation
                markError()
                val msg = if (isEn()) "Failed to add DNS rewrite." else "Gagal menambah DNS rewrite."
                onValidationError(msg)
                _events.tryEmit(UiEvent.ShowSnackbar(msg))
            }
        }
    }

    fun deleteRewrite(rewrite: DnsRewrite) {
        val apiKey = currentApiKey ?: return
        val profileId = requireEditableProfile()?.id ?: return
        val sessionId = profileSessionId
        val existing = _uiState.value.rewrites
        val removedIndex = existing.indexOfFirst { it.id == rewrite.id }
        if (removedIndex < 0) return

        _uiState.update { state ->
            state.copy(rewrites = state.rewrites.filterNot { it.id == rewrite.id })
        }
        markSaving()

        launchProfileMutation {
            try {
                repository.deleteRewrite(apiKey, profileId, rewrite.id)
                if (!isCurrentSession(profileId, sessionId)) return@launchProfileMutation
                markSaved()
                _events.tryEmit(
                    UiEvent.ShowSnackbar(
                        message = if (isEn()) {
                            "Removed rewrite ${rewrite.name}"
                        } else {
                            "Rewrite ${rewrite.name} dihapus"
                        },
                        actionLabel = s().undo,
                        onAction = {
                            addRewrite(rewrite.name, rewrite.content)
                        },
                    ),
                )
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                if (!isCurrentSession(profileId, sessionId)) return@launchProfileMutation
                _uiState.update { state ->
                    if (state.rewrites.none { it.id == rewrite.id }) {
                        val restored = state.rewrites.toMutableList().apply {
                            add(removedIndex.coerceIn(0, size), rewrite)
                        }
                        state.copy(rewrites = restored)
                    } else {
                        state
                    }
                }
                markError()
                _events.tryEmit(
                    UiEvent.ShowSnackbar(
                        if (isEn()) "Failed to delete rewrite ${rewrite.name}" else "Gagal menghapus rewrite ${rewrite.name}",
                    ),
                )
            }
        }
    }

    private fun addDomainInternal(
        type: DomainListType,
        domain: String,
        active: Boolean,
        onDuplicateError: (String) -> Unit = {},
        onSuccess: () -> Unit = {},
    ) {
        val apiKey = currentApiKey
        if (apiKey == null) {
            onDuplicateError(if (isEn()) "Session expired" else "Sesi berakhir")
            return
        }
        val profileId = requireEditableProfile()?.id
        if (profileId == null) {
            onDuplicateError(s().viewerReadOnlyActionBlocked)
            return
        }
        val sessionId = profileSessionId

        val existing = domainListFor(type)
        val existingRule = existing.firstOrNull { it.id.equals(domain, ignoreCase = true) }
        if (existingRule != null) {
            if (!existingRule.active && active) {
                toggleDomainActive(type, existingRule.id, true)
                val label = type.localizedLabel(isEn())
                _events.tryEmit(
                    UiEvent.ShowSnackbar(
                        if (isEn()) "Reactivated ${existingRule.id} in $label" else "${existingRule.id} diaktifkan kembali di $label",
                    ),
                )
                onSuccess()
                return
            }
            val label = type.localizedLabel(isEn())
            onDuplicateError(
                if (isEn()) "$domain is already in $label." else "$domain sudah ada di $label.",
            )
            return
        }

        val optimistic = listOf(DomainRule(id = domain, active = active)) + existing
        setDomainListFor(type, optimistic)
        markSaving()

        launchProfileMutation {
            try {
                repository.addDomain(apiKey, profileId, type, domain)
                if (!active) {
                    repository.patchDomainActive(apiKey, profileId, type, domain, false)
                }
                if (!isCurrentSession(profileId, sessionId)) return@launchProfileMutation
                markSaved()
                onSuccess()
                val label = type.localizedLabel(isEn())
                _events.tryEmit(
                    UiEvent.ShowSnackbar(
                        if (isEn()) "Added $domain to $label" else "$domain ditambahkan ke $label",
                    ),
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: NextDnsException) {
                if (!isCurrentSession(profileId, sessionId)) return@launchProfileMutation
                setDomainListFor(type, domainListFor(type).filterNot { it.id.equals(domain, ignoreCase = true) })
                markError()
                val msg = if (isEn()) {
                    "Failed to add domain: ${e.localizedMessage(true)}"
                } else {
                    "Gagal menambah domain: ${e.userMessage}"
                }
                onDuplicateError(msg)
                _events.tryEmit(UiEvent.ShowSnackbar(msg))
            } catch (_: Exception) {
                if (!isCurrentSession(profileId, sessionId)) return@launchProfileMutation
                setDomainListFor(type, domainListFor(type).filterNot { it.id.equals(domain, ignoreCase = true) })
                markError()
                val msg = if (isEn()) "Failed to add domain" else "Gagal menambah domain"
                onDuplicateError(msg)
                _events.tryEmit(UiEvent.ShowSnackbar(msg))
            }
        }
    }

    fun toggleDomainActive(type: DomainListType, domain: String, active: Boolean) {
        val apiKey = currentApiKey ?: return
        val profileId = requireEditableProfile()?.id ?: return
        val sessionId = profileSessionId
        val debounceKey = "$profileId:${type.endpointSegment}:$domain"
        val baseline = pendingBaselines.getOrPut(debounceKey) {
            domainListFor(type).firstOrNull { it.id == domain }?.active ?: true
        }

        applyDomainActiveInMemory(type, domain, active)
        markSaving()

        debouncer.run(debounceKey) {
            pendingBaselines.remove(debounceKey)
            if (active == baseline) {
                clearSavingIfIdle()
                return@run
            }
            try {
                repository.patchDomainActive(apiKey, profileId, type, domain, active)
                if (!isCurrentSession(profileId, sessionId)) return@run
                markSaved()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                if (!isCurrentSession(profileId, sessionId)) return@run
                applyDomainActiveInMemory(type, domain, baseline)
                markError()
                _events.tryEmit(
                    UiEvent.ShowSnackbar(
                        if (isEn()) "Failed to update status for $domain" else "Gagal mengubah status $domain",
                    ),
                )
            }
        }
    }

    fun deleteDomain(type: DomainListType, domain: String) {
        val apiKey = currentApiKey ?: return
        val profileId = requireEditableProfile()?.id ?: return
        val sessionId = profileSessionId
        val existing = domainListFor(type)
        val removedIndex = existing.indexOfFirst { it.id == domain }
        val removedRule = existing.getOrNull(removedIndex) ?: return

        setDomainListFor(type, existing.filterNot { it.id == domain })
        markSaving()

        launchProfileMutation {
            try {
                repository.deleteDomain(apiKey, profileId, type, domain)
                if (!isCurrentSession(profileId, sessionId)) return@launchProfileMutation
                markSaved()
                val label = type.localizedLabel(isEn())
                _events.tryEmit(
                    UiEvent.ShowSnackbar(
                        message = if (isEn()) {
                            "Removed $domain from $label"
                        } else {
                            "$domain dihapus dari $label"
                        },
                        actionLabel = s().undo,
                        onAction = {
                            addDomainInternal(
                                type = type,
                                domain = removedRule.id,
                                active = removedRule.active,
                            )
                        },
                    ),
                )
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                if (!isCurrentSession(profileId, sessionId)) return@launchProfileMutation
                val current = domainListFor(type)
                if (current.none { it.id == removedRule.id }) {
                    val restored = current.toMutableList().apply {
                        add(removedIndex.coerceIn(0, size), removedRule)
                    }
                    setDomainListFor(type, restored)
                }
                markError()
                _events.tryEmit(
                    UiEvent.ShowSnackbar(
                        if (isEn()) "Failed to delete $domain" else "Gagal menghapus $domain",
                    ),
                )
            }
        }
    }

    fun setLogStatusFilter(filter: LogStatusFilter) {
        val clearReason = filter != LogStatusFilter.BLOCKED && filter != LogStatusFilter.ALL
        _uiState.update {
            it.copy(
                logStatusFilter = filter,
                logReasonFilter = if (clearReason) null else it.logReasonFilter,
                topDomainsByReason = if (clearReason) emptyList() else it.topDomainsByReason,
            )
        }
        reloadLogs()
    }

    fun updateLogSearchQuery(query: String) {
        logsQueryVersion++
        loadMoreLogsJob?.cancel()
        _uiState.update { it.copy(logSearchQuery = query, logsLoadMoreError = null) }
        debouncer.run("logs:search") {
            reloadLogs()
        }
    }

    fun setLogDeviceFilter(deviceId: String?, deviceLabel: String? = null) {
        val normalizedId = deviceId?.trim()?.takeIf { it.isNotEmpty() }
        val normalizedLabel = deviceLabel?.trim()?.takeIf { it.isNotEmpty() } ?: normalizedId
        if (_uiState.value.logDeviceFilterId == normalizedId) return
        _uiState.update {
            it.copy(
                logDeviceFilterId = normalizedId,
                logDeviceFilterLabel = if (normalizedId != null) normalizedLabel else null,
            )
        }
        reloadLogs()
        if (_uiState.value.isDetailedAnalyticsExpanded) {
            loadDetailedAnalytics()
        }
        _uiState.value.logReasonFilter?.let { loadTopDomainsForReason(it) }
    }

    fun setLogReasonFilter(reason: LogReason?) {
        val prevStatus = _uiState.value.logStatusFilter
        val nextStatus = if (reason != null && prevStatus != LogStatusFilter.BLOCKED) {
            LogStatusFilter.BLOCKED
        } else {
            prevStatus
        }
        _uiState.update {
            it.copy(
                logReasonFilter = reason,
                logStatusFilter = nextStatus,
                topDomainsByReason = if (reason == null) emptyList() else it.topDomainsByReason,
                isLoadingTopDomainsByReason = reason != null,
            )
        }
        if (nextStatus != prevStatus) {
            reloadLogs()
        }
        if (reason != null) {
            loadTopDomainsForReason(reason)
        } else {
            reasonDomainsJob?.cancel()
        }
    }

    fun clearLogFilters() {
        reasonDomainsJob?.cancel()
        val hadDevice = _uiState.value.logDeviceFilterId != null
        _uiState.update {
            it.copy(
                logStatusFilter = LogStatusFilter.ALL,
                logSearchQuery = "",
                logDeviceFilterId = null,
                logDeviceFilterLabel = null,
                logReasonFilter = null,
                topDomainsByReason = emptyList(),
                isLoadingTopDomainsByReason = false,
            )
        }
        reloadLogs()
        if (hadDevice && _uiState.value.isDetailedAnalyticsExpanded) {
            loadDetailedAnalytics()
        }
    }

    fun toggleDetailedAnalyticsExpanded() {
        val nextExpanded = !_uiState.value.isDetailedAnalyticsExpanded
        _uiState.update { it.copy(isDetailedAnalyticsExpanded = nextExpanded) }
        if (nextExpanded && !_uiState.value.hasLoadedDetailedAnalytics && !_uiState.value.isLoadingDetailedAnalytics) {
            loadDetailedAnalytics()
        }
    }

    fun setHomeQueryRange(range: HomeQueryRange) {
        val alreadySelected = _uiState.value.homeQueryRange == range
        prefsStore.homeQueryRangeId = range.id
        if (alreadySelected && !_uiState.value.isLoadingHomeAnalytics) return
        _uiState.update { it.copy(homeQueryRange = range) }

        val apiKey = currentApiKey ?: return
        val profileId = _uiState.value.activeProfile?.id ?: return
        val sessionId = profileSessionId
        val locale = apiLocale()
        val device = _uiState.value.logDeviceFilterId
        val from = range.resolveApiFrom(Instant.ofEpochMilli(clockMillis()))

        homeAnalyticsJob?.cancel()
        homeAnalyticsJob = scope.launch {
            _uiState.update { it.copy(isLoadingHomeAnalytics = true) }
            try {
                val summary = repository.getAnalyticsSummary(
                    apiKey = apiKey,
                    profileId = profileId,
                    from = from,
                    device = device,
                    locale = locale,
                )
                if (!isCurrentSession(profileId, sessionId) || _uiState.value.homeQueryRange != range) return@launch
                _uiState.update {
                    it.copy(
                        analytics = summary,
                        isLoadingHomeAnalytics = false,
                        lastLoadedAtMillis = clockMillis(),
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: NextDnsException) {
                if (!isCurrentSession(profileId, sessionId)) return@launch
                _uiState.update { it.copy(isLoadingHomeAnalytics = false) }
                _events.tryEmit(
                    UiEvent.ShowSnackbar(
                        if (isEn()) {
                            "Failed to load query stats: ${e.localizedMessage(true)}"
                        } else {
                            "Gagal memuat statistik kueri: ${e.userMessage}"
                        },
                    ),
                )
            } catch (_: Exception) {
                if (!isCurrentSession(profileId, sessionId)) return@launch
                _uiState.update { it.copy(isLoadingHomeAnalytics = false) }
                _events.tryEmit(
                    UiEvent.ShowSnackbar(
                        if (isEn()) {
                            "Failed to load query stats."
                        } else {
                            "Gagal memuat statistik kueri."
                        },
                    ),
                )
            }
        }
    }

    fun setAnalyticsRange(range: AnalyticsRange) {
        if (_uiState.value.analyticsRange == range && _uiState.value.hasLoadedDetailedAnalytics) return
        _uiState.update { it.copy(analyticsRange = range) }
        loadDetailedAnalytics()
        _uiState.value.logReasonFilter?.let { loadTopDomainsForReason(it) }
    }

    fun loadDetailedAnalytics() {
        val apiKey = currentApiKey ?: return
        val profileId = _uiState.value.activeProfile?.id ?: return
        val sessionId = profileSessionId
        val range = _uiState.value.analyticsRange
        val device = _uiState.value.logDeviceFilterId
        detailedAnalyticsJob?.cancel()
        detailedAnalyticsJob = scope.launch {
            _uiState.update {
                it.copy(
                    isLoadingDetailedAnalytics = true,
                    detailedAnalyticsError = null,
                )
            }
            try {
                val detailed = repository.getDetailedAnalytics(
                    apiKey = apiKey,
                    profileId = profileId,
                    range = range,
                    device = device,
                    locale = apiLocale(),
                )
                if (!isCurrentSession(profileId, sessionId)) return@launch
                _uiState.update {
                    it.copy(
                        isLoadingDetailedAnalytics = false,
                        hasLoadedDetailedAnalytics = true,
                        detailedAnalytics = detailed,
                        detailedAnalyticsError = null,
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: NextDnsException) {
                if (!isCurrentSession(profileId, sessionId)) return@launch
                _uiState.update {
                    it.copy(
                        isLoadingDetailedAnalytics = false,
                        detailedAnalyticsError = e.localizedMessage(isEn()),
                    )
                }
            } catch (_: Exception) {
                if (!isCurrentSession(profileId, sessionId)) return@launch
                _uiState.update {
                    it.copy(
                        isLoadingDetailedAnalytics = false,
                        detailedAnalyticsError = s().analyticsLoadError,
                    )
                }
            }
        }
    }

    private fun loadTopDomainsForReason(reason: LogReason) {
        val apiKey = currentApiKey ?: return
        val profileId = _uiState.value.activeProfile?.id ?: return
        val sessionId = profileSessionId
        val from = _uiState.value.analyticsRange.apiFrom
        val device = _uiState.value.logDeviceFilterId
        reasonDomainsJob?.cancel()
        reasonDomainsJob = scope.launch {
            _uiState.update { it.copy(isLoadingTopDomainsByReason = true) }
            try {
                val domains = repository.getTopDomainsByReason(
                    apiKey = apiKey,
                    profileId = profileId,
                    reasonId = reason.id,
                    from = from,
                    device = device,
                    limit = 10,
                    locale = apiLocale(),
                )
                if (!isCurrentSession(profileId, sessionId)) return@launch
                _uiState.update {
                    it.copy(
                        isLoadingTopDomainsByReason = false,
                        topDomainsByReason = domains,
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                if (!isCurrentSession(profileId, sessionId)) return@launch
                _uiState.update {
                    it.copy(
                        isLoadingTopDomainsByReason = false,
                        topDomainsByReason = emptyList(),
                    )
                }
            }
        }
    }

    fun clearProfileLogs() {
        val apiKey = currentApiKey ?: return
        val profile = _uiState.value.activeProfile ?: return
        if (!profile.canEditSettings) {
            _events.tryEmit(
                UiEvent.ShowSnackbar(
                    if (isEn()) "Viewer role cannot clear profile logs" else "Peran Viewer tidak dapat menghapus log profil",
                ),
            )
            return
        }
        val profileId = profile.id
        val sessionId = profileSessionId
        logsQueryVersion++
        logsLoadJob?.cancel()
        loadMoreLogsJob?.cancel()
        detailedAnalyticsJob?.cancel()
        reasonDomainsJob?.cancel()
        troubleshooterLoadJob?.cancel()
        markSaving()

        launchProfileMutation {
            try {
                repository.clearLogs(apiKey, profileId)
                if (!isCurrentSession(profileId, sessionId)) return@launchProfileMutation
                _uiState.update {
                    it.copy(
                        logs = emptyList(),
                        nextCursor = null,
                        logsLoadMoreError = null,
                        logsCapReached = false,
                        recentBlockedLogs = emptyList(),
                        analytics = AnalyticsStatusSummary.EMPTY,
                        detailedAnalytics = DetailedAnalytics.EMPTY,
                        hasLoadedDetailedAnalytics = false,
                        detailedAnalyticsError = null,
                        topDomainsByReason = emptyList(),
                    )
                }
                markSaved(if (isEn()) "Logs cleared" else "Log dihapus")
                _events.tryEmit(
                    UiEvent.ShowSnackbar(
                        if (isEn()) "All query logs and analytics cleared" else "Semua log kueri & analitik dihapus",
                    ),
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: NextDnsException) {
                if (!isCurrentSession(profileId, sessionId)) return@launchProfileMutation
                markError()
                _events.tryEmit(UiEvent.ShowSnackbar(e.localizedMessage(isEn())))
            } catch (_: Exception) {
                if (!isCurrentSession(profileId, sessionId)) return@launchProfileMutation
                markError()
                _events.tryEmit(
                    UiEvent.ShowSnackbar(
                        if (isEn()) "Failed to clear logs" else "Gagal menghapus log",
                    ),
                )
            }
        }
    }

    fun reloadLogs(
        refreshDetailedAnalytics: Boolean = false,
        silent: Boolean = false,
    ) {
        val apiKey = currentApiKey ?: return
        val profileId = _uiState.value.activeProfile?.id ?: return
        val sessionId = profileSessionId
        val queryVersion = ++logsQueryVersion
        val locale = apiLocale()
        logsLoadJob?.cancel()
        loadMoreLogsJob?.cancel()
        logsLoadJob = scope.launch {
            if (!silent) {
                _uiState.update {
                    it.copy(
                        isLoadingLogs = true,
                        isLoadingMoreLogs = false,
                        logsLoadMoreError = null,
                        logsCapReached = false,
                    )
                }
            }
            try {
                val state = _uiState.value
                val homeRange = state.homeQueryRange
                val homeAnalyticsFrom = homeRange.resolveApiFrom(Instant.ofEpochMilli(clockMillis()))
                val page = repository.getLogs(
                    apiKey = apiKey,
                    profileId = profileId,
                    status = state.logStatusFilter.apiValue,
                    search = state.logSearchQuery,
                    device = state.logDeviceFilterId,
                    locale = locale,
                )
                val analytics = runCatchingCancellable {
                    repository.getAnalyticsSummary(
                        apiKey = apiKey,
                        profileId = profileId,
                        from = homeAnalyticsFrom,
                        device = state.logDeviceFilterId,
                        locale = locale,
                    )
                }.getOrDefault(_uiState.value.analytics)

                if (!isCurrentSession(profileId, sessionId) || logsQueryVersion != queryVersion) return@launch

                val deduped = page.entries.distinctBy(::logEntryDedupeKey).take(MAX_LOADED_LOGS)
                val capped = deduped.size >= MAX_LOADED_LOGS && page.nextCursor != null
                _uiState.update {
                    it.copy(
                        isLoadingLogs = false,
                        logs = deduped,
                        nextCursor = if (capped) null else page.nextCursor,
                        logsCapReached = capped,
                        logsLoadMoreError = null,
                        analytics = if (it.homeQueryRange == homeRange) analytics else it.analytics,
                    )
                }
                if (refreshDetailedAnalytics && _uiState.value.isDetailedAnalyticsExpanded) {
                    loadDetailedAnalytics()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: NextDnsException) {
                if (!isCurrentSession(profileId, sessionId) || logsQueryVersion != queryVersion) return@launch
                _uiState.update { it.copy(isLoadingLogs = false) }
                if (!silent) {
                    _events.tryEmit(
                        UiEvent.ShowSnackbar(
                            if (isEn()) "Failed to load logs: ${e.localizedMessage(true)}" else "Gagal memuat log: ${e.userMessage}",
                        ),
                    )
                }
            } catch (_: Exception) {
                if (!isCurrentSession(profileId, sessionId) || logsQueryVersion != queryVersion) return@launch
                _uiState.update { it.copy(isLoadingLogs = false) }
                if (!silent) {
                    _events.tryEmit(
                        UiEvent.ShowSnackbar(
                            if (isEn()) "Failed to load DNS query logs" else "Gagal memuat log kueri DNS",
                        ),
                    )
                }
            }
        }
    }

    fun loadMoreLogs() {
        val state = _uiState.value
        val cursor = state.nextCursor ?: return
        if (state.isLoadingMoreLogs || state.isLoadingLogs || state.logsCapReached) return
        val apiKey = currentApiKey ?: return
        val profileId = state.activeProfile?.id ?: return
        val sessionId = profileSessionId
        val queryVersion = logsQueryVersion

        loadMoreLogsJob?.cancel()
        loadMoreLogsJob = scope.launch {
            _uiState.update { it.copy(isLoadingMoreLogs = true, logsLoadMoreError = null) }
            try {
                val page = repository.getLogs(
                    apiKey = apiKey,
                    profileId = profileId,
                    status = state.logStatusFilter.apiValue,
                    search = state.logSearchQuery,
                    device = state.logDeviceFilterId,
                    cursor = cursor,
                    locale = apiLocale(),
                )
                if (!isCurrentSession(profileId, sessionId) || logsQueryVersion != queryVersion) return@launch
                _uiState.update { current ->
                    val merged = (current.logs + page.entries).distinctBy(::logEntryDedupeKey)
                    val capped = merged.size >= MAX_LOADED_LOGS
                    val bounded = if (capped) merged.take(MAX_LOADED_LOGS) else merged
                    current.copy(
                        isLoadingMoreLogs = false,
                        logsLoadMoreError = null,
                        logs = bounded,
                        nextCursor = if (capped) null else page.nextCursor,
                        logsCapReached = capped && page.nextCursor != null,
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: NextDnsException) {
                if (!isCurrentSession(profileId, sessionId) || logsQueryVersion != queryVersion) return@launch
                val msg = if (isEn()) {
                    "Failed to load next page: ${e.localizedMessage(true)}"
                } else {
                    "Gagal memuat halaman log berikutnya: ${e.userMessage}"
                }
                _uiState.update { it.copy(isLoadingMoreLogs = false, logsLoadMoreError = msg) }
                _events.tryEmit(UiEvent.ShowSnackbar(msg))
            } catch (_: Exception) {
                if (!isCurrentSession(profileId, sessionId) || logsQueryVersion != queryVersion) return@launch
                val msg = if (isEn()) {
                    "Failed to load next page. Check your connection."
                } else {
                    "Gagal memuat halaman log berikutnya. Periksa koneksi Anda."
                }
                _uiState.update { it.copy(isLoadingMoreLogs = false, logsLoadMoreError = msg) }
            }
        }
    }

    private fun logEntryDedupeKey(entry: DnsLogEntry): String =
        "${entry.timestamp}|${entry.domain}|${entry.status}|${entry.deviceId.orEmpty()}|${entry.protocol.orEmpty()}"

    private suspend inline fun <T> runCatchingCancellable(block: () -> T): Result<T> {
        return try {
            Result.success(block())
        } catch (e: CancellationException) {
            throw e
        } catch (t: Throwable) {
            Result.failure(t)
        }
    }

    private fun domainListFor(type: DomainListType): List<DomainRule> = when (type) {
        DomainListType.DENYLIST -> _uiState.value.denylist
        DomainListType.ALLOWLIST -> _uiState.value.allowlist
    }

    private fun setDomainListFor(type: DomainListType, rules: List<DomainRule>) {
        _uiState.update {
            when (type) {
                DomainListType.DENYLIST -> it.copy(denylist = rules)
                DomainListType.ALLOWLIST -> it.copy(allowlist = rules)
            }
        }
    }

    private fun applyDomainActiveInMemory(type: DomainListType, domain: String, active: Boolean) {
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

    fun exportActiveProfileBackupJson(): String? {
        val state = _uiState.value
        val profile = state.activeProfile ?: return null
        return ProfileBackupManager.exportToJson(
            profileName = profile.name,
            profileId = profile.id,
            config = ProfileFullConfig(
                security = state.security,
                privacy = state.privacy,
                parentalControl = state.parentalControl,
                settings = state.settings,
                denylist = state.denylist,
                allowlist = state.allowlist,
                rewrites = state.rewrites,
            ),
        )
    }

    fun notifyBackupExportResult(success: Boolean) {
        _events.tryEmit(
            UiEvent.ShowSnackbar(
                if (success) s().backupExportedSuccess else s().backupExportFailed,
            ),
        )
    }

    fun notifyBackupImportError(message: String) {
        _events.tryEmit(UiEvent.ShowSnackbar(message))
    }

    fun importProfileBackup(
        rawJson: String,
        selectedSections: Set<String>? = null,
        onError: (String) -> Unit = {},
        onSuccess: () -> Unit = {},
    ) {
        if (requireEditableProfile() == null) {
            onError(s().viewerReadOnlyActionBlocked)
            return
        }
        val parsed = ProfileBackupManager.parseBackupJson(rawJson).getOrElse {
            val msg = s().importInvalidJsonError
            onError(msg)
            _events.tryEmit(UiEvent.ShowSnackbar(msg))
            return
        }
        val effectiveSections = if (selectedSections != null) {
            parsed.includedSections intersect selectedSections
        } else {
            parsed.includedSections
        }
        if (effectiveSections.isEmpty()) {
            val msg = s().importSelectAtLeastOneSection
            onError(msg)
            _events.tryEmit(UiEvent.ShowSnackbar(msg))
            return
        }
        val srcLabel = parsed.sourceProfileName?.takeIf { it.isNotBlank() }
            ?: parsed.sourceProfileId?.takeIf { it.isNotBlank() }
        val successMsg = if (srcLabel != null) {
            if (isEn()) "Restored backup from \"$srcLabel\"" else "Backup dari \"$srcLabel\" dipulihkan"
        } else {
            if (isEn()) "Backup restored to active profile" else "Backup dipulihkan ke profil aktif"
        }
        applyFullTargetConfig(
            target = parsed.config,
            includedSections = effectiveSections,
            snapshotLabelId = if (srcLabel != null) "Sebelum impor \"$srcLabel\"" else "Sebelum impor JSON",
            snapshotLabelEn = if (srcLabel != null) "Before import \"$srcLabel\"" else "Before JSON import",
            successMessage = successMsg,
            savedStatusLabel = if (isEn()) "Backup restored" else "Backup dipulihkan",
            onError = onError,
            onSuccess = onSuccess,
        )
    }

    fun previewSnapshotDiff(snapshotId: String): ProfileConfigDiffSummary? {
        val state = _uiState.value
        val profileId = state.activeProfile?.id ?: return null
        val record = readSnapshotRecordsFor(profileId).firstOrNull { it.id == snapshotId } ?: return null
        val parsed = ProfileBackupManager.parseBackupJson(record.backupJson).getOrNull() ?: return null
        val current = ProfileFullConfig(
            security = state.security,
            privacy = state.privacy,
            parentalControl = state.parentalControl,
            settings = state.settings,
            denylist = state.denylist,
            allowlist = state.allowlist,
            rewrites = state.rewrites,
        )
        return ProfileBackupManager.computeDiffSummary(
            current = current,
            target = parsed.config,
            includedSections = parsed.includedSections,
        )
    }

    fun rollbackToSnapshot(
        snapshotId: String,
        onSuccess: () -> Unit = {},
    ) {
        val profileId = requireEditableProfile()?.id ?: return
        val record = readSnapshotRecordsFor(profileId).firstOrNull { it.id == snapshotId } ?: return
        val parsed = ProfileBackupManager.parseBackupJson(record.backupJson).getOrElse {
            _events.tryEmit(UiEvent.ShowSnackbar(s().undoFailedMessage))
            return
        }
        val label = if (isEn()) record.labelEn else record.labelId
        applyFullTargetConfig(
            target = parsed.config,
            includedSections = parsed.includedSections,
            snapshotLabelId = null,
            snapshotLabelEn = null,
            successMessage = if (isEn()) {
                "Restored snapshot: $label"
            } else {
                "Dipulihkan ke snapshot: $label"
            },
            savedStatusLabel = if (isEn()) "Snapshot restored" else "Snapshot dipulihkan",
            onSuccess = onSuccess,
        )
    }

    fun deleteSnapshot(snapshotId: String) {
        val profileId = requireEditableProfile()?.id ?: return
        val remaining = readSnapshotRecordsFor(profileId).filterNot { it.id == snapshotId }
        val serialized = if (remaining.isEmpty()) null else ProfileBackupManager.serializeHistory(remaining)
        prefsStore.writeProfileSnapshotsJson(profileId, serialized)
        _uiState.update { it.copy(profileSnapshots = remaining.map(ProfileSnapshotRecord::toSummary)) }
    }

    private fun readSnapshotRecordsFor(profileId: String): List<ProfileSnapshotRecord> =
        ProfileBackupManager.parseHistory(prefsStore.readProfileSnapshotsJson(profileId))

    private fun loadSnapshotSummariesFor(profileId: String): List<ProfileSnapshotSummary> =
        readSnapshotRecordsFor(profileId).map(ProfileSnapshotRecord::toSummary)

    private fun recordPreApplySnapshot(
        profileId: String,
        labelId: String,
        labelEn: String,
        config: ProfileFullConfig,
    ): List<ProfileSnapshotSummary> {
        val profile = _uiState.value.profiles.firstOrNull { it.id == profileId }
            ?: _uiState.value.activeProfile
        val json = ProfileBackupManager.exportToJson(
            profileName = profile?.name,
            profileId = profileId,
            config = config,
        )
        val existing = readSnapshotRecordsFor(profileId)
        val now = System.currentTimeMillis()
        val entry = ProfileSnapshotRecord(
            id = "${now}_${System.nanoTime()}",
            timestampMillis = now,
            labelId = labelId,
            labelEn = labelEn,
            backupJson = json,
        )
        val updated = (listOf(entry) + existing).take(ProfileBackupManager.MAX_SNAPSHOTS_PER_PROFILE)
        prefsStore.writeProfileSnapshotsJson(profileId, ProfileBackupManager.serializeHistory(updated))
        return updated.map(ProfileSnapshotRecord::toSummary)
    }

    private suspend fun executeResilientMutation(block: suspend () -> Unit) {
        // HTTP-layer retry and Retry-After handling live in NextDnsApiClient.executeUrl
        block()
    }

    private fun applyFullTargetConfig(
        target: ProfileFullConfig,
        includedSections: Set<String>,
        snapshotLabelId: String?,
        snapshotLabelEn: String?,
        successMessage: String,
        savedStatusLabel: String,
        onError: (String) -> Unit = {},
        onSuccess: () -> Unit = {},
    ) {
        if (_uiState.value.isApplyingGuidePreset) return
        val apiKey = currentApiKey ?: return
        val profileId = requireEditableProfile()?.id ?: return
        val sessionId = profileSessionId
        debouncer.cancelAll()
        pendingBaselines.clear()

        val state = _uiState.value
        val prevSec = state.security
        val prevPriv = state.privacy
        val prevPar = state.parentalControl
        val prevSet = state.settings
        val prevDeny = state.denylist
        val prevAllow = state.allowlist
        val prevRewrites = state.rewrites

        val hasSec = "security" in includedSections
        val hasPriv = "privacy" in includedSections
        val hasPar = "parentalControl" in includedSections
        val hasSet = "settings" in includedSections
        val hasDeny = "denylist" in includedSections
        val hasAllow = "allowlist" in includedSections
        val hasRewrites = "rewrites" in includedSections

        val secToggleUpdates = if (hasSec) {
            ProfileBackupManager.computeToggleDiff(
                current = prevSec.boolToggles,
                target = target.security.boolToggles,
                excludedKeys = SecurityConfig.DEPRECATED_NOOP_KEYS,
            )
        } else {
            emptyMap()
        }
        val prevTlds = prevSec.normalizedTldSet()
        val targetTlds = target.security.normalizedTldSet()
        val tldsToAdd = if (hasSec) (targetTlds - prevTlds).sorted() else emptyList()
        val tldsToRemove = if (hasSec) (prevTlds - targetTlds).sorted() else emptyList()

        val privToggleUpdates = if (hasPriv) {
            ProfileBackupManager.computeToggleDiff(prevPriv.boolToggles, target.privacy.boolToggles)
        } else {
            emptyMap()
        }
        val blToAdd = if (hasPriv) (target.privacy.activeBlocklistIds - prevPriv.activeBlocklistIds).sorted() else emptyList()
        val blToRemove = if (hasPriv) (prevPriv.activeBlocklistIds - target.privacy.activeBlocklistIds).sorted() else emptyList()
        val nativeToAdd = if (hasPriv) (target.privacy.activeNativeIds - prevPriv.activeNativeIds).sorted() else emptyList()
        val nativeToRemove = if (hasPriv) (prevPriv.activeNativeIds - target.privacy.activeNativeIds).sorted() else emptyList()

        val parToggleUpdates = if (hasPar) {
            ProfileBackupManager.computeToggleDiff(prevPar.boolToggles, target.parentalControl.boolToggles)
        } else {
            emptyMap()
        }
        val prevActiveCats = prevPar.categories.filterValues { it }.keys
        val targetActiveCats = target.parentalControl.categories.filterValues { it }.keys
        val catsToEnableOrUpdate = if (hasPar) {
            targetActiveCats.filter { id ->
                id !in prevActiveCats ||
                    (target.parentalControl.categoryRecreation[id] == true) != (prevPar.categoryRecreation[id] == true)
            }.sorted()
        } else {
            emptyList()
        }
        val catsToDisable = if (hasPar) (prevActiveCats - targetActiveCats).sorted() else emptyList()

        val prevActiveSvcs = prevPar.services.filterValues { it }.keys
        val targetActiveSvcs = target.parentalControl.services.filterValues { it }.keys
        val svcsToEnableOrUpdate = if (hasPar) {
            targetActiveSvcs.filter { id ->
                id !in prevActiveSvcs ||
                    (target.parentalControl.serviceRecreation[id] == true) != (prevPar.serviceRecreation[id] == true)
            }.sorted()
        } else {
            emptyList()
        }
        val svcsToDisable = if (hasPar) (prevActiveSvcs - targetActiveSvcs).sorted() else emptyList()
        val shouldPatchRecreation = hasPar && target.parentalControl.recreation != prevPar.recreation

        val setToggleUpdates = if (hasSet) {
            ProfileBackupManager.computeToggleDiff(prevSet.boolToggles, target.settings.boolToggles)
        } else {
            emptyMap()
        }
        val newLogLocation = if (hasSet) {
            target.settings.logLocation?.takeIf { !it.equals(prevSet.logLocation, ignoreCase = true) }
        } else {
            null
        }
        val newLogRetention = if (hasSet) {
            target.settings.logRetention?.takeIf { it != prevSet.logRetention }
        } else {
            null
        }

        val prevDenyByLower = prevDeny.associateBy { it.id.lowercase(Locale.ROOT) }
        val targetDenyByLower = target.denylist.associateBy { it.id.lowercase(Locale.ROOT) }
        val denyToAdd = if (hasDeny) target.denylist.filter { it.id.lowercase(Locale.ROOT) !in prevDenyByLower } else emptyList()
        val denyToDelete = if (hasDeny) prevDeny.filter { it.id.lowercase(Locale.ROOT) !in targetDenyByLower } else emptyList()
        val denyToPatch = if (hasDeny) {
            target.denylist.mapNotNull { t ->
                val p = prevDenyByLower[t.id.lowercase(Locale.ROOT)]
                if (p != null && p.active != t.active) p.id to t.active else null
            }
        } else {
            emptyList()
        }

        val prevAllowByLower = prevAllow.associateBy { it.id.lowercase(Locale.ROOT) }
        val targetAllowByLower = target.allowlist.associateBy { it.id.lowercase(Locale.ROOT) }
        val allowToAdd = if (hasAllow) target.allowlist.filter { it.id.lowercase(Locale.ROOT) !in prevAllowByLower } else emptyList()
        val allowToDelete = if (hasAllow) prevAllow.filter { it.id.lowercase(Locale.ROOT) !in targetAllowByLower } else emptyList()
        val allowToPatch = if (hasAllow) {
            target.allowlist.mapNotNull { t ->
                val p = prevAllowByLower[t.id.lowercase(Locale.ROOT)]
                if (p != null && p.active != t.active) p.id to t.active else null
            }
        } else {
            emptyList()
        }

        val prevRewriteKeys = prevRewrites.map {
            it.name.lowercase(Locale.ROOT) to it.content.lowercase(Locale.ROOT)
        }.toSet()
        val targetRewriteKeys = target.rewrites.map {
            it.name.lowercase(Locale.ROOT) to it.content.lowercase(Locale.ROOT)
        }.toSet()
        val rewritesToAdd = if (hasRewrites) {
            target.rewrites.filter {
                (it.name.lowercase(Locale.ROOT) to it.content.lowercase(Locale.ROOT)) !in prevRewriteKeys
            }
        } else {
            emptyList()
        }
        val rewritesToDelete = if (hasRewrites) {
            prevRewrites.filter {
                (it.name.lowercase(Locale.ROOT) to it.content.lowercase(Locale.ROOT)) !in targetRewriteKeys
            }
        } else {
            emptyList()
        }

        val totalOps = secToggleUpdates.size + tldsToAdd.size + tldsToRemove.size +
            privToggleUpdates.size + blToAdd.size + blToRemove.size + nativeToAdd.size + nativeToRemove.size +
            parToggleUpdates.size + catsToEnableOrUpdate.size + catsToDisable.size +
            svcsToEnableOrUpdate.size + svcsToDisable.size + (if (shouldPatchRecreation) 1 else 0) +
            setToggleUpdates.size + (if (newLogLocation != null) 1 else 0) + (if (newLogRetention != null) 1 else 0) +
            denyToAdd.size + denyToDelete.size + denyToPatch.size +
            allowToAdd.size + allowToDelete.size + allowToPatch.size +
            rewritesToAdd.size + rewritesToDelete.size

        if (totalOps == 0) {
            onSuccess()
            _events.tryEmit(
                UiEvent.ShowSnackbar(
                    if (isEn()) "Active profile already matches this configuration" else "Profil aktif sudah sama dengan konfigurasi ini",
                ),
            )
            return
        }

        val updatedSnapshots = if (snapshotLabelId != null && snapshotLabelEn != null) {
            recordPreApplySnapshot(
                profileId = profileId,
                labelId = snapshotLabelId,
                labelEn = snapshotLabelEn,
                config = ProfileFullConfig(
                    security = prevSec,
                    privacy = prevPriv,
                    parentalControl = prevPar,
                    settings = prevSet,
                    denylist = prevDeny,
                    allowlist = prevAllow,
                    rewrites = prevRewrites,
                ),
            )
        } else {
            state.profileSnapshots
        }

        val nextSec = if (hasSec) {
            SecurityConfig(
                boolToggles = prevSec.boolToggles + secToggleUpdates,
                tlds = targetTlds.sorted(),
            )
        } else {
            prevSec
        }
        val nextPriv = if (hasPriv) {
            PrivacyConfig(
                boolToggles = prevPriv.boolToggles + privToggleUpdates,
                activeBlocklistIds = target.privacy.activeBlocklistIds,
                activeNativeIds = target.privacy.activeNativeIds,
            )
        } else {
            prevPriv
        }
        val nextPar = if (hasPar) {
            target.parentalControl.copy(
                boolToggles = prevPar.boolToggles + parToggleUpdates,
            )
        } else {
            prevPar
        }
        val nextSet = if (hasSet) {
            SettingsConfig(
                boolToggles = prevSet.boolToggles + setToggleUpdates,
                logRetention = newLogRetention ?: prevSet.logRetention,
                logLocation = newLogLocation ?: prevSet.logLocation,
            )
        } else {
            prevSet
        }
        val nextDeny = if (hasDeny) target.denylist else prevDeny
        val nextAllow = if (hasAllow) target.allowlist else prevAllow
        val nextRewrites = if (hasRewrites) target.rewrites else prevRewrites

        _uiState.update {
            it.copy(
                security = nextSec,
                privacy = nextPriv,
                parentalControl = nextPar,
                settings = nextSet,
                denylist = nextDeny,
                allowlist = nextAllow,
                rewrites = nextRewrites,
                isApplyingGuidePreset = true,
                applyProgressLabel = if (isEn()) "Preparing changes..." else "Menyiapkan perubahan...",
                profileSnapshots = updatedSnapshots,
            )
        }
        markSaving()

        launchProfileMutation {
            var completedOps = 0
            var failedOps = 0
            var lastErrorMsg: String? = null
            var rateLimitStopped = false

            suspend fun runStep(op: suspend () -> Unit): Boolean {
                return try {
                    executeResilientMutation(op)
                    completedOps++
                    true
                } catch (e: CancellationException) {
                    throw e
                } catch (e: NextDnsException) {
                    failedOps++
                    lastErrorMsg = e.localizedMessage(isEn())
                    if (e.isRateLimited || e.isUnauthorized) {
                        rateLimitStopped = true
                    }
                    false
                } catch (_: Exception) {
                    failedOps++
                    lastErrorMsg = if (isEn()) "Failed to apply one or more items" else "Gagal menerapkan sebagian item"
                    false
                }
            }

            fun setStep(labelId: String, labelEn: String) {
                if (isCurrentSession(profileId, sessionId)) {
                    _uiState.update { it.copy(applyProgressLabel = if (isEn()) labelEn else labelId) }
                }
            }

            try {
                if (secToggleUpdates.isNotEmpty() || tldsToAdd.isNotEmpty() || tldsToRemove.isNotEmpty()) {
                    setStep("Keamanan (1/5)", "Security (1/5)")
                    if (secToggleUpdates.isNotEmpty() && !rateLimitStopped) {
                        runStep { repository.patchSecurity(apiKey, profileId, secToggleUpdates) }
                    }
                    for (tld in tldsToAdd) {
                        if (rateLimitStopped) break
                        runStep { repository.setTldBlocked(apiKey, profileId, tld, true) }
                    }
                    for (tld in tldsToRemove) {
                        if (rateLimitStopped) break
                        runStep { repository.setTldBlocked(apiKey, profileId, tld, false) }
                    }
                }

                if (!rateLimitStopped && (privToggleUpdates.isNotEmpty() || blToAdd.isNotEmpty() || blToRemove.isNotEmpty() || nativeToAdd.isNotEmpty() || nativeToRemove.isNotEmpty())) {
                    setStep("Privasi & Blocklist (2/5)", "Privacy & Blocklists (2/5)")
                    if (privToggleUpdates.isNotEmpty()) {
                        runStep { repository.patchPrivacy(apiKey, profileId, privToggleUpdates) }
                    }
                    for (id in blToAdd) {
                        if (rateLimitStopped) break
                        runStep { repository.setBlocklistEnabled(apiKey, profileId, id, true) }
                    }
                    for (id in blToRemove) {
                        if (rateLimitStopped) break
                        runStep { repository.setBlocklistEnabled(apiKey, profileId, id, false) }
                    }
                    for (id in nativeToAdd) {
                        if (rateLimitStopped) break
                        runStep { repository.setNativeTrackerEnabled(apiKey, profileId, id, true) }
                    }
                    for (id in nativeToRemove) {
                        if (rateLimitStopped) break
                        runStep { repository.setNativeTrackerEnabled(apiKey, profileId, id, false) }
                    }
                }

                if (!rateLimitStopped && (parToggleUpdates.isNotEmpty() || catsToEnableOrUpdate.isNotEmpty() || catsToDisable.isNotEmpty() || svcsToEnableOrUpdate.isNotEmpty() || svcsToDisable.isNotEmpty() || shouldPatchRecreation)) {
                    setStep("Kontrol Orang Tua (3/5)", "Parental Control (3/5)")
                    if (parToggleUpdates.isNotEmpty()) {
                        runStep { repository.patchParentalControl(apiKey, profileId, parToggleUpdates) }
                    }
                    for (cat in catsToEnableOrUpdate) {
                        if (rateLimitStopped) break
                        runStep {
                            repository.setParentalCategory(
                                apiKey = apiKey,
                                profileId = profileId,
                                categoryId = cat,
                                active = true,
                                recreation = target.parentalControl.categoryRecreation[cat] == true,
                            )
                        }
                    }
                    for (cat in catsToDisable) {
                        if (rateLimitStopped) break
                        runStep { repository.setParentalCategory(apiKey, profileId, cat, false) }
                    }
                    for (svc in svcsToEnableOrUpdate) {
                        if (rateLimitStopped) break
                        runStep {
                            repository.setParentalService(
                                apiKey = apiKey,
                                profileId = profileId,
                                serviceId = svc,
                                active = true,
                                recreation = target.parentalControl.serviceRecreation[svc] == true,
                            )
                        }
                    }
                    for (svc in svcsToDisable) {
                        if (rateLimitStopped) break
                        runStep { repository.setParentalService(apiKey, profileId, svc, false) }
                    }
                    if (!rateLimitStopped && shouldPatchRecreation) {
                        runStep { repository.patchRecreation(apiKey, profileId, target.parentalControl.recreation) }
                    }
                }

                if (!rateLimitStopped && (setToggleUpdates.isNotEmpty() || newLogLocation != null || newLogRetention != null)) {
                    setStep("Setelan & Log (4/5)", "Settings & Logs (4/5)")
                    for ((k, v) in setToggleUpdates) {
                        if (rateLimitStopped) break
                        runStep { repository.patchSettingsKey(apiKey, profileId, k, v) }
                    }
                    if (!rateLimitStopped && (newLogLocation != null || newLogRetention != null)) {
                        runStep {
                            repository.patchLogMetadata(
                                apiKey = apiKey,
                                profileId = profileId,
                                retention = newLogRetention,
                                location = newLogLocation,
                            )
                        }
                    }
                }

                if (!rateLimitStopped && (denyToDelete.isNotEmpty() || denyToAdd.isNotEmpty() || denyToPatch.isNotEmpty() || allowToDelete.isNotEmpty() || allowToAdd.isNotEmpty() || allowToPatch.isNotEmpty())) {
                    setStep("Denylist & Allowlist (5/5)", "Denylist & Allowlist (5/5)")
                    for (rule in denyToDelete) {
                        if (rateLimitStopped) break
                        runStep { repository.deleteDomain(apiKey, profileId, DomainListType.DENYLIST, rule.id) }
                    }
                    for (rule in denyToAdd) {
                        if (rateLimitStopped) break
                        runStep {
                            repository.addDomain(apiKey, profileId, DomainListType.DENYLIST, rule.id)
                            if (!rule.active) {
                                repository.patchDomainActive(apiKey, profileId, DomainListType.DENYLIST, rule.id, false)
                            }
                        }
                    }
                    for ((id, active) in denyToPatch) {
                        if (rateLimitStopped) break
                        runStep { repository.patchDomainActive(apiKey, profileId, DomainListType.DENYLIST, id, active) }
                    }

                    for (rule in allowToDelete) {
                        if (rateLimitStopped) break
                        runStep { repository.deleteDomain(apiKey, profileId, DomainListType.ALLOWLIST, rule.id) }
                    }
                    for (rule in allowToAdd) {
                        if (rateLimitStopped) break
                        runStep {
                            repository.addDomain(apiKey, profileId, DomainListType.ALLOWLIST, rule.id)
                            if (!rule.active) {
                                repository.patchDomainActive(apiKey, profileId, DomainListType.ALLOWLIST, rule.id, false)
                            }
                        }
                    }
                    for ((id, active) in allowToPatch) {
                        if (rateLimitStopped) break
                        runStep { repository.patchDomainActive(apiKey, profileId, DomainListType.ALLOWLIST, id, active) }
                    }
                    for (rw in rewritesToDelete) {
                        if (rateLimitStopped) break
                        if (rw.id.isNotBlank()) {
                            runStep { repository.deleteRewrite(apiKey, profileId, rw.id) }
                        }
                    }
                    val createdRewrites = mutableListOf<DnsRewrite>()
                    for (rw in rewritesToAdd) {
                        if (rateLimitStopped) break
                        runStep {
                            val created = repository.addRewrite(apiKey, profileId, rw.name, rw.content)
                            createdRewrites += created
                        }
                    }
                    if (createdRewrites.isNotEmpty() && isCurrentSession(profileId, sessionId)) {
                        val retained = prevRewrites.filterNot { rw -> rw in rewritesToDelete }
                        _uiState.update { state ->
                            state.copy(rewrites = createdRewrites + retained)
                        }
                    }
                }

                if (!isCurrentSession(profileId, sessionId)) return@launchProfileMutation

                if (failedOps == 0) {
                    _uiState.update { it.copy(isApplyingGuidePreset = false, applyProgressLabel = null) }
                    markSaved(savedStatusLabel)
                    onSuccess()
                    _events.tryEmit(UiEvent.ShowSnackbar(successMessage))
                } else {
                    _uiState.update {
                        if (completedOps == 0) {
                            it.copy(
                                security = prevSec,
                                privacy = prevPriv,
                                parentalControl = prevPar,
                                settings = prevSet,
                                denylist = prevDeny,
                                allowlist = prevAllow,
                                rewrites = prevRewrites,
                                isApplyingGuidePreset = false,
                                applyProgressLabel = null,
                            )
                        } else {
                            it.copy(isApplyingGuidePreset = false, applyProgressLabel = null)
                        }
                    }
                    markError()
                    val summaryMsg = if (completedOps > 0) {
                        if (isEn()) {
                            "Partially applied ($completedOps succeeded, $failedOps failed). ${lastErrorMsg.orEmpty()}".trim()
                        } else {
                            "Sebagian diterapkan ($completedOps berhasil, $failedOps gagal). ${lastErrorMsg.orEmpty()}".trim()
                        }
                    } else {
                        lastErrorMsg ?: if (isEn()) "Failed to restore configuration" else "Gagal memulihkan konfigurasi"
                    }
                    onError(summaryMsg)
                    loadAllForActiveProfile()
                    _events.tryEmit(
                        UiEvent.ShowSnackbar(
                            message = summaryMsg,
                            actionLabel = s().retryAction,
                            onAction = {
                                applyFullTargetConfig(
                                    target = target,
                                    includedSections = includedSections,
                                    snapshotLabelId = null,
                                    snapshotLabelEn = null,
                                    successMessage = successMessage,
                                    savedStatusLabel = savedStatusLabel,
                                )
                            },
                        ),
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (!isCurrentSession(profileId, sessionId)) return@launchProfileMutation
                _uiState.update {
                    it.copy(
                        security = prevSec,
                        privacy = prevPriv,
                        parentalControl = prevPar,
                        settings = prevSet,
                        denylist = prevDeny,
                        allowlist = prevAllow,
                        rewrites = prevRewrites,
                        isApplyingGuidePreset = false,
                        applyProgressLabel = null,
                    )
                }
                markError()
                val msg = (e as? NextDnsException)?.localizedMessage(isEn())
                    ?: if (isEn()) "Failed to restore configuration" else "Gagal memulihkan konfigurasi"
                onError(msg)
                _events.tryEmit(UiEvent.ShowSnackbar(msg))
                loadAllForActiveProfile()
            }
        }
    }

    private fun applyParentalServiceInMemory(serviceId: String, active: Boolean) {
        _uiState.update { state ->
            val current = state.parentalControl.services
            val next = if (active) current + (serviceId to true) else current - serviceId
            state.copy(parentalControl = state.parentalControl.copy(services = next))
        }
    }

    private fun currentSectionBoolValue(section: String, key: String): Boolean {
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

    private fun markSaving() {
        syncClearJob?.cancel()
        _uiState.update { it.copy(syncStatus = SyncStatus.Saving) }
    }

    private fun clearSavingIfIdle() {
        if (pendingBaselines.isEmpty()) {
            _uiState.update {
                if (it.syncStatus is SyncStatus.Saving) it.copy(syncStatus = SyncStatus.Idle) else it
            }
        }
    }

    private fun markSaved(label: String? = null) {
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

    private fun markError() {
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
