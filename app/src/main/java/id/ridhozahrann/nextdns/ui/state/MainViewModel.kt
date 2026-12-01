package id.ridhozahrann.nextdns.ui.state

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import id.ridhozahrann.nextdns.core.errors.NextDnsException
import id.ridhozahrann.nextdns.core.storage.AndroidKeystoreApiKeyStore
import id.ridhozahrann.nextdns.core.storage.ApiKeyStore
import id.ridhozahrann.nextdns.core.storage.AppThemeMode
import id.ridhozahrann.nextdns.core.storage.PreferencesStore
import id.ridhozahrann.nextdns.core.storage.SharedPreferencesStore
import id.ridhozahrann.nextdns.core.util.KeyedDebouncer
import id.ridhozahrann.nextdns.core.util.normalizeDomainInput
import id.ridhozahrann.nextdns.core.util.validateDomain
import id.ridhozahrann.nextdns.data.api.NextDnsApiClient
import id.ridhozahrann.nextdns.data.api.NextDnsRepository
import id.ridhozahrann.nextdns.data.guide.GitHubYokoffingGuideRepository
import id.ridhozahrann.nextdns.data.guide.GuideSyncResult
import id.ridhozahrann.nextdns.data.guide.StaticYokoffingGuideRepository
import id.ridhozahrann.nextdns.data.guide.YokoffingDomainPack
import id.ridhozahrann.nextdns.data.guide.YokoffingGuideData
import id.ridhozahrann.nextdns.data.guide.YokoffingGuideRepository
import id.ridhozahrann.nextdns.data.guide.YokoffingTier
import id.ridhozahrann.nextdns.data.model.AnalyticsRange
import id.ridhozahrann.nextdns.data.model.AnalyticsStatusSummary
import id.ridhozahrann.nextdns.data.model.DetailedAnalytics
import id.ridhozahrann.nextdns.data.model.DnsLogEntry
import id.ridhozahrann.nextdns.data.model.DomainListType
import id.ridhozahrann.nextdns.data.model.DomainRule
import id.ridhozahrann.nextdns.data.model.FeatureCatalog
import id.ridhozahrann.nextdns.data.model.LogReason
import id.ridhozahrann.nextdns.data.model.LogStatusFilter
import id.ridhozahrann.nextdns.data.model.NextDnsProfile
import id.ridhozahrann.nextdns.data.model.ParentalControlConfig
import id.ridhozahrann.nextdns.data.model.PrivacyConfig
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

enum class AuthStage {
    INITIALIZING,
    UNAUTHENTICATED,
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
    val authError: String? = null,
    val profiles: List<NextDnsProfile> = emptyList(),
    val activeProfile: NextDnsProfile? = null,
    val isManagingProfile: Boolean = false,
    val privateDnsDeviceName: String = "",
    val isAdvancedMode: Boolean = false,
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
    val isLoadingLists: Boolean = false,
    val listSearchQuery: String = "",
    val logs: List<DnsLogEntry> = emptyList(),
    val nextCursor: String? = null,
    val isLoadingLogs: Boolean = false,
    val isLoadingMoreLogs: Boolean = false,
    val logStatusFilter: LogStatusFilter = LogStatusFilter.ALL,
    val logSearchQuery: String = "",
    val selectedLogDeviceId: String? = null,
    val selectedLogDeviceName: String? = null,
    val selectedLogReason: LogReason? = null,
    val reasonTopDomains: List<TopDomainStat> = emptyList(),
    val analytics: AnalyticsStatusSummary = AnalyticsStatusSummary.EMPTY,
    val analyticsRange: AnalyticsRange = AnalyticsRange.LAST_24H,
    val detailedAnalytics: DetailedAnalytics = DetailedAnalytics.EMPTY,
    val isLoadingDetailedAnalytics: Boolean = false,
    val isDetailedAnalyticsExpanded: Boolean = false,
    val catalog: FeatureCatalog = FeatureCatalog.EMPTY,
    val yokoffingGuide: YokoffingGuideData = YokoffingGuideData.EMPTY,
    val selectedYokoffingTier: YokoffingTier = YokoffingTier.RECOMMENDED,
    val isSyncingGuide: Boolean = false,
    val isApplyingGuidePreset: Boolean = false,
)

class MainViewModel(
    private val repository: NextDnsRepository,
    private val keyStore: ApiKeyStore,
    private val prefsStore: PreferencesStore,
    catalog: FeatureCatalog,
    private val guideRepository: YokoffingGuideRepository = StaticYokoffingGuideRepository(),
    debounceMillis: Long = 350L,
    dispatcher: CoroutineDispatcher = Dispatchers.Main.immediate,
) : ViewModel() {

    private val scope = CoroutineScope(SupervisorJob() + dispatcher)
    private val debouncer = KeyedDebouncer(scope, debounceMillis)
    private val pendingBaselines = mutableMapOf<String, Boolean>()

    private var currentApiKey: String? = null
    private var syncClearJob: Job? = null
    private var profileLoadJob: Job? = null
    private var logsLoadJob: Job? = null
    private var detailedAnalyticsJob: Job? = null
    private var guideSyncJob: Job? = null

    private val _uiState = MutableStateFlow(
        AppUiState(
            privateDnsDeviceName = prefsStore.privateDnsDeviceName.orEmpty(),
            isAdvancedMode = prefsStore.isAdvancedMode,
            showBetaFeatures = prefsStore.showBetaFeatures,
            themeMode = prefsStore.themeMode,
            catalog = catalog,
            yokoffingGuide = guideRepository.loadInitialGuide(),
            selectedYokoffingTier = YokoffingTier.fromId(prefsStore.selectedYokoffingTierId),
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
            val savedKey = keyStore.readApiKey()?.trim()
            if (savedKey.isNullOrEmpty()) {
                _uiState.update { it.copy(authStage = AuthStage.UNAUTHENTICATED) }
                return@launch
            }
            authenticateAndLoad(savedKey, persistKey = false)
        }
    }

    fun loginWithApiKey(rawKey: String) {
        val trimmed = rawKey.trim()
        if (trimmed.isEmpty()) {
            _uiState.update { it.copy(authError = "Masukkan X-Api-Key terlebih dahulu.") }
            return
        }
        scope.launch {
            _uiState.update { it.copy(isAuthenticating = true, authError = null) }
            authenticateAndLoad(trimmed, persistKey = true)
        }
    }

    private suspend fun authenticateAndLoad(apiKey: String, persistKey: Boolean) {
        try {
            val profiles = repository.getProfiles(apiKey)
            if (profiles.isEmpty()) {
                _uiState.update {
                    it.copy(
                        authStage = AuthStage.UNAUTHENTICATED,
                        isAuthenticating = false,
                        authError = "Akun ini belum memiliki profil NextDNS.",
                    )
                }
                return
            }

            if (persistKey) {
                keyStore.writeApiKey(apiKey)
            }
            currentApiKey = apiKey

            val savedProfileId = prefsStore.activeProfileId
            val selected = profiles.firstOrNull { it.id == savedProfileId } ?: profiles.first()
            prefsStore.activeProfileId = selected.id

            _uiState.update {
                it.copy(
                    authStage = AuthStage.AUTHENTICATED,
                    isAuthenticating = false,
                    authError = null,
                    profiles = profiles,
                    activeProfile = selected,
                )
            }
            loadAllForActiveProfile()
        } catch (e: CancellationException) {
            throw e
        } catch (e: NextDnsException) {
            if (!persistKey && e.isUnauthorized) {
                keyStore.deleteApiKey()
            }
            _uiState.update {
                it.copy(
                    authStage = AuthStage.UNAUTHENTICATED,
                    isAuthenticating = false,
                    authError = e.userMessage,
                )
            }
        } catch (_: Exception) {
            _uiState.update {
                it.copy(
                    authStage = AuthStage.UNAUTHENTICATED,
                    isAuthenticating = false,
                    authError = "Gagal memverifikasi API Key. Periksa koneksi Anda.",
                )
            }
        }
    }

    fun selectProfile(profile: NextDnsProfile) {
        if (_uiState.value.activeProfile?.id == profile.id) return
        debouncer.cancelAll()
        pendingBaselines.clear()
        profileLoadJob?.cancel()
        logsLoadJob?.cancel()
        detailedAnalyticsJob?.cancel()
        prefsStore.activeProfileId = profile.id
        _uiState.update {
            it.copy(
                activeProfile = profile,
                syncStatus = SyncStatus.Idle,
                hasLoadedProfileData = false,
                configError = null,
                security = SecurityConfig.EMPTY,
                privacy = PrivacyConfig.EMPTY,
                parentalControl = ParentalControlConfig.EMPTY,
                settings = SettingsConfig.EMPTY,
                denylist = emptyList(),
                allowlist = emptyList(),
                logs = emptyList(),
                nextCursor = null,
                selectedLogDeviceId = null,
                selectedLogDeviceName = null,
                selectedLogReason = null,
                reasonTopDomains = emptyList(),
                analytics = AnalyticsStatusSummary.EMPTY,
                detailedAnalytics = DetailedAnalytics.EMPTY,
                isLoadingDetailedAnalytics = false,
                isApplyingGuidePreset = false,
            )
        }
        loadAllForActiveProfile()
    }

    fun createProfile(rawName: String, onError: (String) -> Unit = {}) {
        val apiKey = currentApiKey ?: return
        val name = rawName.trim()
        if (name.isEmpty()) {
            onError("Nama profil tidak boleh kosong.")
            return
        }
        if (_uiState.value.profiles.any { it.name.equals(name, ignoreCase = true) }) {
            onError("Profil dengan nama \"$name\" sudah ada.")
            return
        }

        scope.launch {
            _uiState.update { it.copy(isManagingProfile = true) }
            try {
                val created = repository.createProfile(apiKey, name)
                val updatedProfiles = _uiState.value.profiles + created
                _uiState.update {
                    it.copy(
                        isManagingProfile = false,
                        profiles = updatedProfiles,
                    )
                }
                selectProfile(created)
                _events.tryEmit(UiEvent.ShowSnackbar("Profil \"${created.name}\" berhasil dibuat"))
            } catch (e: CancellationException) {
                throw e
            } catch (e: NextDnsException) {
                _uiState.update { it.copy(isManagingProfile = false) }
                onError(e.userMessage)
            } catch (_: Exception) {
                _uiState.update { it.copy(isManagingProfile = false) }
                onError("Gagal membuat profil baru. Periksa koneksi Anda.")
            }
        }
    }

    fun renameProfile(profile: NextDnsProfile, rawNewName: String, onError: (String) -> Unit = {}) {
        val apiKey = currentApiKey ?: return
        val newName = rawNewName.trim()
        if (newName.isEmpty()) {
            onError("Nama profil tidak boleh kosong.")
            return
        }
        if (newName == profile.name) return
        if (_uiState.value.profiles.any { it.id != profile.id && it.name.equals(newName, ignoreCase = true) }) {
            onError("Sudah ada profil lain bernama \"$newName\".")
            return
        }

        scope.launch {
            _uiState.update { it.copy(isManagingProfile = true) }
            try {
                repository.renameProfile(apiKey, profile.id, newName)
                val renamed = profile.copy(name = newName)
                _uiState.update { state ->
                    state.copy(
                        isManagingProfile = false,
                        profiles = state.profiles.map { if (it.id == profile.id) renamed else it },
                        activeProfile = if (state.activeProfile?.id == profile.id) renamed else state.activeProfile,
                    )
                }
                _events.tryEmit(UiEvent.ShowSnackbar("Profil diubah menjadi \"$newName\""))
            } catch (e: CancellationException) {
                throw e
            } catch (e: NextDnsException) {
                _uiState.update { it.copy(isManagingProfile = false) }
                onError(e.userMessage)
            } catch (_: Exception) {
                _uiState.update { it.copy(isManagingProfile = false) }
                onError("Gagal mengganti nama profil.")
            }
        }
    }

    fun deleteProfile(profile: NextDnsProfile) {
        val apiKey = currentApiKey ?: return
        val currentProfiles = _uiState.value.profiles
        if (currentProfiles.size <= 1) {
            _events.tryEmit(UiEvent.ShowSnackbar("Tidak dapat menghapus satu-satunya profil di akun Anda."))
            return
        }

        scope.launch {
            _uiState.update { it.copy(isManagingProfile = true) }
            try {
                repository.deleteProfile(apiKey, profile.id)
                val remaining = _uiState.value.profiles.filterNot { it.id == profile.id }
                val deletedWasActive = _uiState.value.activeProfile?.id == profile.id
                _uiState.update {
                    it.copy(
                        isManagingProfile = false,
                        profiles = remaining,
                    )
                }
                if (deletedWasActive && remaining.isNotEmpty()) {
                    selectProfile(remaining.first())
                }
                _events.tryEmit(UiEvent.ShowSnackbar("Profil \"${profile.name}\" dihapus"))
            } catch (e: CancellationException) {
                throw e
            } catch (e: NextDnsException) {
                _uiState.update { it.copy(isManagingProfile = false) }
                _events.tryEmit(UiEvent.ShowSnackbar("Gagal menghapus profil: ${e.userMessage}"))
            } catch (_: Exception) {
                _uiState.update { it.copy(isManagingProfile = false) }
                _events.tryEmit(UiEvent.ShowSnackbar("Gagal menghapus profil"))
            }
        }
    }

    fun setPrivateDnsDeviceName(rawName: String) {
        val capped = rawName.take(48)
        prefsStore.privateDnsDeviceName = capped
        _uiState.update { it.copy(privateDnsDeviceName = capped) }
    }

    fun logout() {
        debouncer.cancelAll()
        pendingBaselines.clear()
        profileLoadJob?.cancel()
        logsLoadJob?.cancel()
        detailedAnalyticsJob?.cancel()
        scope.launch {
            keyStore.deleteApiKey()
            prefsStore.activeProfileId = null
            currentApiKey = null
            _uiState.update {
                AppUiState(
                    authStage = AuthStage.UNAUTHENTICATED,
                    privateDnsDeviceName = it.privateDnsDeviceName,
                    isAdvancedMode = it.isAdvancedMode,
                    showBetaFeatures = it.showBetaFeatures,
                    themeMode = it.themeMode,
                    catalog = it.catalog,
                    yokoffingGuide = it.yokoffingGuide,
                    selectedYokoffingTier = it.selectedYokoffingTier,
                )
            }
        }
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

    fun setActiveListType(type: DomainListType) {
        _uiState.update { it.copy(activeListType = type) }
    }

    fun updateListSearch(query: String) {
        _uiState.update { it.copy(listSearchQuery = query) }
    }

    fun refreshProfileData() {
        loadAllForActiveProfile()
    }

    private fun isCurrentProfile(profileId: String): Boolean =
        _uiState.value.activeProfile?.id == profileId

    private fun loadAllForActiveProfile() {
        val apiKey = currentApiKey ?: return
        val profileId = _uiState.value.activeProfile?.id ?: return
        profileLoadJob?.cancel()
        profileLoadJob = scope.launch {
            _uiState.update {
                it.copy(
                    isLoadingConfig = true,
                    isLoadingLists = true,
                    isLoadingLogs = true,
                    configError = null,
                )
            }
            try {
                coroutineScope {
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
                    val logsDeferred = async {
                        runCatchingCancellable {
                            val st = _uiState.value
                            repository.getLogs(
                                apiKey = apiKey,
                                profileId = profileId,
                                status = st.logStatusFilter.apiValue,
                                search = st.logSearchQuery,
                                device = st.selectedLogDeviceId,
                            )
                        }
                    }
                    val analyticsDeferred = async {
                        runCatchingCancellable {
                            val st = _uiState.value
                            repository.getAnalyticsSummary(
                                apiKey = apiKey,
                                profileId = profileId,
                                from = st.analyticsRange.apiFrom,
                                device = st.selectedLogDeviceId,
                                reason = st.selectedLogReason?.id,
                            )
                        }
                    }

                    val sec = secDeferred.await()
                    val priv = privDeferred.await()
                    val par = parDeferred.await()
                    val set = setDeferred.await()
                    val deny = denyDeferred.await()
                    val allow = allowDeferred.await()
                    val logsPage = logsDeferred.await()
                    val analytics = analyticsDeferred.await()

                    if (!isCurrentProfile(profileId)) return@coroutineScope

                    _uiState.update {
                        it.copy(
                            hasLoadedProfileData = true,
                            isLoadingConfig = false,
                            isLoadingLists = false,
                            isLoadingLogs = false,
                            security = sec,
                            privacy = priv,
                            parentalControl = par,
                            settings = set,
                            denylist = deny.getOrDefault(it.denylist),
                            allowlist = allow.getOrDefault(it.allowlist),
                            logs = logsPage.getOrNull()?.entries ?: it.logs,
                            nextCursor = logsPage.getOrNull()?.nextCursor,
                            analytics = analytics.getOrDefault(AnalyticsStatusSummary.EMPTY),
                        )
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: NextDnsException) {
                if (!isCurrentProfile(profileId)) return@launch
                _uiState.update {
                    it.copy(
                        isLoadingConfig = false,
                        isLoadingLists = false,
                        isLoadingLogs = false,
                        configError = e.userMessage,
                    )
                }
            } catch (_: Exception) {
                if (!isCurrentProfile(profileId)) return@launch
                _uiState.update {
                    it.copy(
                        isLoadingConfig = false,
                        isLoadingLists = false,
                        isLoadingLogs = false,
                        configError = "Gagal memuat konfigurasi profil. Tarik untuk mencoba lagi.",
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
        val profileId = _uiState.value.activeProfile?.id ?: return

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
                if (!isCurrentProfile(profileId)) return@run
                markSaved()
                if (!fromUndo && displayTitle != null) {
                    val statusWord = if (newValue) "diaktifkan" else "dimatikan"
                    _events.tryEmit(
                        UiEvent.ShowSnackbar(
                            message = "$displayTitle $statusWord",
                            actionLabel = "Urungkan",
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
                if (!isCurrentProfile(profileId)) return@run
                applySectionBoolInMemory(section, key, baseline)
                markError()
                _events.tryEmit(
                    UiEvent.ShowSnackbar("Gagal disimpan — setelan tidak berubah (${e.userMessage})"),
                )
            } catch (_: Exception) {
                if (!isCurrentProfile(profileId)) return@run
                applySectionBoolInMemory(section, key, baseline)
                markError()
                _events.tryEmit(UiEvent.ShowSnackbar("Gagal disimpan — setelan tidak berubah"))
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
        val profileId = _uiState.value.activeProfile?.id ?: return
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
                if (!isCurrentProfile(profileId)) return@run
                markSaved()
                if (!fromUndo) {
                    _events.tryEmit(
                        UiEvent.ShowSnackbar(
                            message = "$title ${if (enabled) "diaktifkan" else "dinonaktifkan"}",
                            actionLabel = "Urungkan",
                            onAction = { toggleBlocklist(blocklistId, baseline, title, fromUndo = true) },
                        ),
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                if (!isCurrentProfile(profileId)) return@run
                applyBlocklistInMemory(blocklistId, baseline)
                markError()
                _events.tryEmit(UiEvent.ShowSnackbar("Gagal disimpan — setelan tidak berubah"))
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
        val profileId = _uiState.value.activeProfile?.id ?: return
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
                if (!isCurrentProfile(profileId)) return@run
                markSaved()
                if (!fromUndo) {
                    _events.tryEmit(
                        UiEvent.ShowSnackbar(
                            message = "Proteksi $title ${if (enabled) "aktif" else "nonaktif"}",
                            actionLabel = "Urungkan",
                            onAction = { toggleNativeTracker(nativeId, baseline, title, fromUndo = true) },
                        ),
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                if (!isCurrentProfile(profileId)) return@run
                applyNativeInMemory(nativeId, baseline)
                markError()
                _events.tryEmit(UiEvent.ShowSnackbar("Gagal disimpan — setelan tidak berubah"))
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
        val profileId = _uiState.value.activeProfile?.id ?: return
        val debounceKey = "$profileId:category:$categoryId"
        val baseline = pendingBaselines.getOrPut(debounceKey) {
            _uiState.value.parentalControl.categories[categoryId] == true
        }

        applyParentalCategoryInMemory(categoryId, active)
        markSaving()

        debouncer.run(debounceKey) {
            pendingBaselines.remove(debounceKey)
            if (active == baseline) {
                clearSavingIfIdle()
                return@run
            }
            try {
                repository.setParentalCategory(apiKey, profileId, categoryId, active)
                if (!isCurrentProfile(profileId)) return@run
                markSaved()
                if (!fromUndo) {
                    _events.tryEmit(
                        UiEvent.ShowSnackbar(
                            message = "Kategori $title ${if (active) "diblokir" else "dibuka"}",
                            actionLabel = "Urungkan",
                            onAction = { toggleParentalCategory(categoryId, baseline, title, fromUndo = true) },
                        ),
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                if (!isCurrentProfile(profileId)) return@run
                applyParentalCategoryInMemory(categoryId, baseline)
                markError()
                _events.tryEmit(UiEvent.ShowSnackbar("Gagal disimpan — setelan tidak berubah"))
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
        val profileId = _uiState.value.activeProfile?.id ?: return
        val debounceKey = "$profileId:service:$serviceId"
        val baseline = pendingBaselines.getOrPut(debounceKey) {
            _uiState.value.parentalControl.services[serviceId] == true
        }

        applyParentalServiceInMemory(serviceId, active)
        markSaving()

        debouncer.run(debounceKey) {
            pendingBaselines.remove(debounceKey)
            if (active == baseline) {
                clearSavingIfIdle()
                return@run
            }
            try {
                repository.setParentalService(apiKey, profileId, serviceId, active)
                if (!isCurrentProfile(profileId)) return@run
                markSaved()
                if (!fromUndo) {
                    _events.tryEmit(
                        UiEvent.ShowSnackbar(
                            message = "Layanan $title ${if (active) "diblokir" else "diizinkan"}",
                            actionLabel = "Urungkan",
                            onAction = { toggleParentalService(serviceId, baseline, title, fromUndo = true) },
                        ),
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                if (!isCurrentProfile(profileId)) return@run
                applyParentalServiceInMemory(serviceId, baseline)
                markError()
                _events.tryEmit(UiEvent.ShowSnackbar("Gagal disimpan — setelan tidak berubah"))
            }
        }
    }

    fun updateRecreationSchedule(dayKey: String, window: RecreationWindow?) {
        val apiKey = currentApiKey ?: return
        val profileId = _uiState.value.activeProfile?.id ?: return
        val prevRec = _uiState.value.parentalControl.recreation
        val nextTimes = if (window == null) prevRec.times - dayKey else prevRec.times + (dayKey to window)
        val nextRec = prevRec.copy(times = nextTimes)

        _uiState.update { it.copy(parentalControl = it.parentalControl.copy(recreation = nextRec)) }
        markSaving()

        scope.launch {
            try {
                repository.patchRecreation(apiKey, profileId, nextRec)
                if (!isCurrentProfile(profileId)) return@launch
                markSaved()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                if (!isCurrentProfile(profileId)) return@launch
                _uiState.update { it.copy(parentalControl = it.parentalControl.copy(recreation = prevRec)) }
                markError()
                _events.tryEmit(UiEvent.ShowSnackbar("Gagal menyimpan jadwal rekreasi"))
            }
        }
    }

    fun updateLogRetention(retentionSeconds: Int) {
        val apiKey = currentApiKey ?: return
        val profileId = _uiState.value.activeProfile?.id ?: return
        val prev = _uiState.value.settings.logRetention
        _uiState.update { it.copy(settings = it.settings.copy(logRetention = retentionSeconds)) }
        markSaving()

        scope.launch {
            try {
                repository.patchLogMetadata(apiKey, profileId, retention = retentionSeconds)
                if (!isCurrentProfile(profileId)) return@launch
                markSaved()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                if (!isCurrentProfile(profileId)) return@launch
                _uiState.update { it.copy(settings = it.settings.copy(logRetention = prev)) }
                markError()
                _events.tryEmit(UiEvent.ShowSnackbar("Gagal menyimpan retensi log"))
            }
        }
    }

    fun updateLogLocation(location: String) {
        val apiKey = currentApiKey ?: return
        val profileId = _uiState.value.activeProfile?.id ?: return
        val prev = _uiState.value.settings.logLocation
        _uiState.update { it.copy(settings = it.settings.copy(logLocation = location)) }
        markSaving()

        scope.launch {
            try {
                repository.patchLogMetadata(apiKey, profileId, location = location)
                if (!isCurrentProfile(profileId)) return@launch
                markSaved()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                if (!isCurrentProfile(profileId)) return@launch
                _uiState.update { it.copy(settings = it.settings.copy(logLocation = prev)) }
                markError()
                _events.tryEmit(UiEvent.ShowSnackbar("Gagal menyimpan lokasi penyimpanan log"))
            }
        }
    }

    /**
     * Applies balanced Safe Preset values across Security, Privacy, Parental Control, and Settings.
     */
    fun applySafePreset() {
        val apiKey = currentApiKey ?: return
        val profileId = _uiState.value.activeProfile?.id ?: return
        debouncer.cancelAll()
        pendingBaselines.clear()
        val prevSec = _uiState.value.security
        val prevPriv = _uiState.value.privacy
        val prevPar = _uiState.value.parentalControl
        val prevSet = _uiState.value.settings

        val securityUpdates = linkedMapOf<String, Boolean>()
        val privacyUpdates = linkedMapOf<String, Boolean>()
        val parentalUpdates = linkedMapOf<String, Boolean>()
        val settingsUpdates = linkedMapOf<String, Boolean>()

        for (feat in _uiState.value.catalog.features) {
            val preset = feat.safePresetValue ?: continue
            when (feat.section) {
                "security" -> securityUpdates[feat.key] = preset
                "privacy" -> privacyUpdates[feat.key] = preset
                "parentalControl" -> parentalUpdates[feat.key] = preset
                "settings" -> settingsUpdates[feat.key] = preset
            }
        }

        _uiState.update {
            it.copy(
                security = it.security.copy(boolToggles = it.security.boolToggles + securityUpdates),
                privacy = it.privacy.copy(boolToggles = it.privacy.boolToggles + privacyUpdates),
                parentalControl = it.parentalControl.copy(
                    boolToggles = it.parentalControl.boolToggles + parentalUpdates,
                ),
                settings = it.settings.copy(boolToggles = it.settings.boolToggles + settingsUpdates),
            )
        }
        markSaving()

        scope.launch {
            try {
                if (securityUpdates.isNotEmpty()) {
                    repository.patchSecurity(apiKey, profileId, securityUpdates)
                }
                if (privacyUpdates.isNotEmpty()) {
                    repository.patchPrivacy(apiKey, profileId, privacyUpdates)
                }
                if (parentalUpdates.isNotEmpty()) {
                    repository.patchParentalControl(apiKey, profileId, parentalUpdates)
                }
                for ((key, value) in settingsUpdates) {
                    repository.patchSettingsKey(apiKey, profileId, key, value)
                }
                if (!isCurrentProfile(profileId)) return@launch
                markSaved("Setelan Aman diterapkan")
                _events.tryEmit(UiEvent.ShowSnackbar("Setelan Aman Bawaan berhasil diterapkan"))
            } catch (e: CancellationException) {
                throw e
            } catch (e: NextDnsException) {
                if (!isCurrentProfile(profileId)) return@launch
                _uiState.update {
                    it.copy(
                        security = prevSec,
                        privacy = prevPriv,
                        parentalControl = prevPar,
                        settings = prevSet,
                    )
                }
                markError()
                _events.tryEmit(UiEvent.ShowSnackbar("Gagal menerapkan Setelan Aman (${e.userMessage})"))
                loadAllForActiveProfile()
            } catch (_: Exception) {
                if (!isCurrentProfile(profileId)) return@launch
                _uiState.update {
                    it.copy(
                        security = prevSec,
                        privacy = prevPriv,
                        parentalControl = prevPar,
                        settings = prevSet,
                    )
                }
                markError()
                _events.tryEmit(UiEvent.ShowSnackbar("Gagal menerapkan Setelan Aman"))
                loadAllForActiveProfile()
            }
        }
    }

    fun setYokoffingTier(tier: YokoffingTier) {
        prefsStore.selectedYokoffingTierId = tier.id
        _uiState.update { it.copy(selectedYokoffingTier = tier) }
    }

    fun syncYokoffingGuideIfStale() {
        if (!guideRepository.isCacheStale()) return
        syncYokoffingGuide(force = false)
    }

    fun syncYokoffingGuide(force: Boolean = true) {
        if (_uiState.value.isSyncingGuide) return
        guideSyncJob?.cancel()
        guideSyncJob = scope.launch {
            _uiState.update { it.copy(isSyncingGuide = true) }
            try {
                when (val result = guideRepository.syncFromGitHub(force = force)) {
                    is GuideSyncResult.Updated -> {
                        _uiState.update {
                            it.copy(
                                isSyncingGuide = false,
                                yokoffingGuide = result.guide,
                            )
                        }
                        if (force) {
                            _events.tryEmit(
                                UiEvent.ShowSnackbar("Panduan Yokoffing berhasil diperbarui dari GitHub"),
                            )
                        }
                    }
                    is GuideSyncResult.UpToDate -> {
                        _uiState.update {
                            it.copy(
                                isSyncingGuide = false,
                                yokoffingGuide = result.guide,
                            )
                        }
                        if (force) {
                            _events.tryEmit(
                                UiEvent.ShowSnackbar("Panduan Yokoffing sudah versi terbaru"),
                            )
                        }
                    }
                    is GuideSyncResult.Failed -> {
                        _uiState.update {
                            it.copy(
                                isSyncingGuide = false,
                                yokoffingGuide = result.fallbackGuide,
                            )
                        }
                        if (force) {
                            _events.tryEmit(UiEvent.ShowSnackbar(result.message))
                        }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _uiState.update { it.copy(isSyncingGuide = false) }
                if (force) {
                    _events.tryEmit(UiEvent.ShowSnackbar("Gagal memeriksa pembaruan dari GitHub"))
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
        val profileId = _uiState.value.activeProfile?.id ?: return
        val normalized = tld.trim().lowercase().removePrefix(".")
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
                if (!isCurrentProfile(profileId)) return@run
                markSaved()
                if (!fromUndo) {
                    _events.tryEmit(
                        UiEvent.ShowSnackbar(
                            message = "TLD .$normalized ${if (blocked) "diblokir" else "dibuka"}",
                            actionLabel = "Urungkan",
                            onAction = { toggleTld(normalized, baseline, fromUndo = true) },
                        ),
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                if (!isCurrentProfile(profileId)) return@run
                _uiState.update { it.copy(security = it.security.copyWithTld(normalized, baseline)) }
                markError()
                _events.tryEmit(UiEvent.ShowSnackbar("Gagal mengubah blokir TLD .$normalized"))
            }
        }
    }

    fun applyTldPack(tlds: List<String>, blockAll: Boolean) {
        val apiKey = currentApiKey ?: return
        val profileId = _uiState.value.activeProfile?.id ?: return
        val normalizedTargets = tlds.mapNotNull {
            it.trim().lowercase().removePrefix(".").takeIf(String::isNotBlank)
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
                    if (blockAll) "Semua TLD rekomendasi sudah aktif" else "Semua TLD rekomendasi sudah nonaktif",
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

        scope.launch {
            try {
                for (tld in toChange) {
                    repository.setTldBlocked(apiKey, profileId, tld, blockAll)
                }
                if (!isCurrentProfile(profileId)) return@launch
                _uiState.update { it.copy(isApplyingGuidePreset = false) }
                markSaved(if (blockAll) "${toChange.size} TLD diblokir" else "${toChange.size} TLD dibuka")
                _events.tryEmit(
                    UiEvent.ShowSnackbar(
                        message = if (blockAll) {
                            "${toChange.size} TLD rekomendasi Yokoffing diblokir"
                        } else {
                            "${toChange.size} TLD rekomendasi Yokoffing dibuka"
                        },
                        actionLabel = "Urungkan",
                        onAction = { applyTldPack(toChange, !blockAll) },
                    ),
                )
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                if (!isCurrentProfile(profileId)) return@launch
                _uiState.update { it.copy(security = prevSec, isApplyingGuidePreset = false) }
                markError()
                _events.tryEmit(UiEvent.ShowSnackbar("Gagal memperbarui paket TLD"))
                loadAllForActiveProfile()
            }
        }
    }

    fun applyDomainPack(pack: YokoffingDomainPack, enable: Boolean) {
        val apiKey = currentApiKey ?: return
        val profileId = _uiState.value.activeProfile?.id ?: return
        val prevList = domainListFor(pack.listType)
        val existingByLower = prevList.associateBy { it.id.lowercase() }

        val toAdd = mutableListOf<String>()
        val toPatch = mutableListOf<Pair<String, Boolean>>()

        for (rawDomain in pack.domains) {
            val domain = normalizeDomainInput(rawDomain)
            val existing = existingByLower[domain.lowercase()]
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

        scope.launch {
            try {
                for (domain in toAdd) {
                    repository.addDomain(apiKey, profileId, pack.listType, domain)
                }
                for ((domain, active) in toPatch) {
                    repository.patchDomainActive(apiKey, profileId, pack.listType, domain, active)
                }
                if (!isCurrentProfile(profileId)) return@launch
                markSaved()
                _events.tryEmit(
                    UiEvent.ShowSnackbar(
                        message = "Paket ${pack.title} ${if (enable) "diaktifkan" else "dinonaktifkan"} di ${pack.listType.label}",
                        actionLabel = "Urungkan",
                        onAction = { applyDomainPack(pack, !enable) },
                    ),
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: NextDnsException) {
                if (!isCurrentProfile(profileId)) return@launch
                setDomainListFor(pack.listType, prevList)
                markError()
                _events.tryEmit(UiEvent.ShowSnackbar("Gagal memperbarui paket ${pack.title}: ${e.userMessage}"))
                loadAllForActiveProfile()
            } catch (_: Exception) {
                if (!isCurrentProfile(profileId)) return@launch
                setDomainListFor(pack.listType, prevList)
                markError()
                _events.tryEmit(UiEvent.ShowSnackbar("Gagal memperbarui paket ${pack.title}"))
                loadAllForActiveProfile()
            }
        }
    }

    fun applyYokoffingBlocklistTier(tier: YokoffingTier) {
        val apiKey = currentApiKey ?: return
        val profileId = _uiState.value.activeProfile?.id ?: return
        val guide = _uiState.value.yokoffingGuide
        val plan = guide.blocklistPlanFor(tier)
        val prevPriv = _uiState.value.privacy

        val desired = plan.recommendedBlocklistIds.toSet()
        val toEnable = desired.filterNot { it in prevPriv.activeBlocklistIds }
        val toDisable = prevPriv.activeBlocklistIds.filter { id ->
            id !in desired && (
                (plan.removeNextDnsRecommended && id == "nextdns-recommended") ||
                    id in YokoffingGuideData.MANAGED_HAGEZI_AND_DEFAULT_BLOCKLISTS
                )
        }

        if (toEnable.isEmpty() && toDisable.isEmpty()) {
            _events.tryEmit(UiEvent.ShowSnackbar("Blocklist sudah sesuai tier ${tier.label}"))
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

        scope.launch {
            try {
                for (id in toEnable) {
                    repository.setBlocklistEnabled(apiKey, profileId, id, true)
                }
                for (id in toDisable) {
                    repository.setBlocklistEnabled(apiKey, profileId, id, false)
                }
                if (!isCurrentProfile(profileId)) return@launch
                _uiState.update { it.copy(isApplyingGuidePreset = false) }
                markSaved("Blocklist ${tier.shortLabel} diterapkan")
                _events.tryEmit(
                    UiEvent.ShowSnackbar(
                        message = "Blocklist disesuaikan ke tier ${tier.label}",
                        actionLabel = "Urungkan",
                        onAction = { restoreBlocklists(prevPriv.activeBlocklistIds) },
                    ),
                )
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                if (!isCurrentProfile(profileId)) return@launch
                _uiState.update { it.copy(privacy = prevPriv, isApplyingGuidePreset = false) }
                markError()
                _events.tryEmit(UiEvent.ShowSnackbar("Gagal menyesuaikan blocklist Yokoffing"))
                loadAllForActiveProfile()
            }
        }
    }

    private fun restoreBlocklists(targetIds: Set<String>) {
        val apiKey = currentApiKey ?: return
        val profileId = _uiState.value.activeProfile?.id ?: return
        val current = _uiState.value.privacy.activeBlocklistIds
        val toEnable = targetIds - current
        val toDisable = current - targetIds
        if (toEnable.isEmpty() && toDisable.isEmpty()) return

        _uiState.update { it.copy(privacy = it.privacy.copy(activeBlocklistIds = targetIds)) }
        markSaving()

        scope.launch {
            try {
                for (id in toEnable) repository.setBlocklistEnabled(apiKey, profileId, id, true)
                for (id in toDisable) repository.setBlocklistEnabled(apiKey, profileId, id, false)
                if (!isCurrentProfile(profileId)) return@launch
                markSaved("Blocklist dikembalikan")
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                if (!isCurrentProfile(profileId)) return@launch
                markError()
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
    ) {
        val apiKey = currentApiKey ?: return
        val profileId = _uiState.value.activeProfile?.id ?: return
        debouncer.cancelAll()
        pendingBaselines.clear()
        val state = _uiState.value
        val guide = state.yokoffingGuide

        val prevSec = state.security
        val prevPriv = state.privacy
        val prevPar = state.parentalControl
        val prevSet = state.settings
        val prevAllow = state.allowlist

        val securityUpdates = linkedMapOf<String, Boolean>()
        val privacyUpdates = linkedMapOf<String, Boolean>()
        val parentalUpdates = linkedMapOf<String, Boolean>()
        val settingsUpdates = linkedMapOf<String, Boolean>()

        for (item in guide.toggles) {
            val liveKeys = when (item.section) {
                "security" -> prevSec.boolToggles.keys
                "privacy" -> prevPriv.boolToggles.keys
                "parentalControl" -> prevPar.boolToggles.keys
                "settings" -> prevSet.boolToggles.keys
                else -> emptySet()
            }
            val resolvedKey = item.resolveApiKey(liveKeys) ?: continue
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
                    id in YokoffingGuideData.MANAGED_HAGEZI_AND_DEFAULT_BLOCKLISTS
                )
        }

        val targetLogLocation = guide.recommendedLogLocation
            ?.takeIf { !it.equals(prevSet.logLocation, ignoreCase = true) }

        val currentTldSet = prevSec.normalizedTldSet()
        val tldsToAdd = if (includeTlds) {
            guide.recommendedTlds.filterNot { it in currentTldSet }
        } else {
            emptyList()
        }

        val essentialAllowDomains = if (includeEssentialAllowlist) {
            guide.allowlistPacks.filter { it.isEssential }.flatMap { it.domains }.distinct()
        } else {
            emptyList()
        }
        val existingAllowByLower = prevAllow.associateBy { it.id.lowercase() }
        val allowToAdd = mutableListOf<String>()
        val allowToActivate = mutableListOf<String>()
        for (d in essentialAllowDomains) {
            val existing = existingAllowByLower[d.lowercase()]
            when {
                existing == null -> allowToAdd += d
                !existing.active -> allowToActivate += existing.id
            }
        }

        val totalChanges = securityUpdates.size + privacyUpdates.size + parentalUpdates.size +
            settingsUpdates.size + blocklistsToEnable.size + blocklistsToDisable.size +
            (if (targetLogLocation != null) 1 else 0) + tldsToAdd.size +
            allowToAdd.size + allowToActivate.size

        if (totalChanges == 0) {
            _events.tryEmit(UiEvent.ShowSnackbar("Profil Anda sudah sesuai panduan Yokoffing (${tier.label})"))
            return
        }

        // Optimistic update
        var nextSec = prevSec.copy(boolToggles = prevSec.boolToggles + securityUpdates)
        for (tld in tldsToAdd) {
            nextSec = nextSec.copyWithTld(tld, true)
        }
        val nextBlocklistIds = (prevPriv.activeBlocklistIds - blocklistsToDisable.toSet()) + blocklistsToEnable.toSet()
        val nextPriv = prevPriv.copy(
            boolToggles = prevPriv.boolToggles + privacyUpdates,
            activeBlocklistIds = nextBlocklistIds,
        )
        val nextPar = prevPar.copy(boolToggles = prevPar.boolToggles + parentalUpdates)
        val nextSet = prevSet.copy(
            boolToggles = prevSet.boolToggles + settingsUpdates,
            logLocation = targetLogLocation ?: prevSet.logLocation,
        )
        val activateSet = allowToActivate.toSet()
        val nextAllow = allowToAdd.map { DomainRule(id = it, active = true) } +
            prevAllow.map { if (it.id in activateSet) it.copy(active = true) else it }

        _uiState.update {
            it.copy(
                security = nextSec,
                privacy = nextPriv,
                parentalControl = nextPar,
                settings = nextSet,
                allowlist = nextAllow,
                isApplyingGuidePreset = true,
            )
        }
        markSaving()

        scope.launch {
            try {
                if (securityUpdates.isNotEmpty()) {
                    repository.patchSecurity(apiKey, profileId, securityUpdates)
                }
                if (privacyUpdates.isNotEmpty()) {
                    repository.patchPrivacy(apiKey, profileId, privacyUpdates)
                }
                if (parentalUpdates.isNotEmpty()) {
                    repository.patchParentalControl(apiKey, profileId, parentalUpdates)
                }
                for ((key, value) in settingsUpdates) {
                    repository.patchSettingsKey(apiKey, profileId, key, value)
                }
                if (targetLogLocation != null) {
                    repository.patchLogMetadata(apiKey, profileId, location = targetLogLocation)
                }
                for (id in blocklistsToEnable) {
                    repository.setBlocklistEnabled(apiKey, profileId, id, true)
                }
                for (id in blocklistsToDisable) {
                    repository.setBlocklistEnabled(apiKey, profileId, id, false)
                }
                for (tld in tldsToAdd) {
                    repository.setTldBlocked(apiKey, profileId, tld, true)
                }
                for (domain in allowToAdd) {
                    repository.addDomain(apiKey, profileId, DomainListType.ALLOWLIST, domain)
                }
                for (domain in allowToActivate) {
                    repository.patchDomainActive(apiKey, profileId, DomainListType.ALLOWLIST, domain, true)
                }

                if (!isCurrentProfile(profileId)) return@launch
                _uiState.update { it.copy(isApplyingGuidePreset = false) }
                markSaved("Panduan Yokoffing diterapkan")
                _events.tryEmit(
                    UiEvent.ShowSnackbar(
                        message = "Panduan Yokoffing (${tier.label}) diterapkan ($totalChanges perubahan)",
                        actionLabel = "Urungkan",
                        onAction = {
                            restoreYokoffingSnapshot(
                                prevSec = prevSec,
                                prevPriv = prevPriv,
                                prevPar = prevPar,
                                prevSet = prevSet,
                                prevAllow = prevAllow,
                                changedSecKeys = securityUpdates.keys,
                                changedPrivKeys = privacyUpdates.keys,
                                changedParKeys = parentalUpdates.keys,
                                changedSetKeys = settingsUpdates.keys,
                                addedTlds = tldsToAdd,
                                addedAllowDomains = allowToAdd,
                                activatedAllowDomains = allowToActivate,
                                prevLogLocation = if (targetLogLocation != null) prevSet.logLocation else null,
                            )
                        },
                    ),
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: NextDnsException) {
                if (!isCurrentProfile(profileId)) return@launch
                _uiState.update {
                    it.copy(
                        security = prevSec,
                        privacy = prevPriv,
                        parentalControl = prevPar,
                        settings = prevSet,
                        allowlist = prevAllow,
                        isApplyingGuidePreset = false,
                    )
                }
                markError()
                _events.tryEmit(UiEvent.ShowSnackbar("Gagal menerapkan panduan Yokoffing (${e.userMessage})"))
                loadAllForActiveProfile()
            } catch (_: Exception) {
                if (!isCurrentProfile(profileId)) return@launch
                _uiState.update {
                    it.copy(
                        security = prevSec,
                        privacy = prevPriv,
                        parentalControl = prevPar,
                        settings = prevSet,
                        allowlist = prevAllow,
                        isApplyingGuidePreset = false,
                    )
                }
                markError()
                _events.tryEmit(UiEvent.ShowSnackbar("Gagal menerapkan panduan Yokoffing"))
                loadAllForActiveProfile()
            }
        }
    }

    private fun restoreYokoffingSnapshot(
        prevSec: SecurityConfig,
        prevPriv: PrivacyConfig,
        prevPar: ParentalControlConfig,
        prevSet: SettingsConfig,
        prevAllow: List<DomainRule>,
        changedSecKeys: Set<String>,
        changedPrivKeys: Set<String>,
        changedParKeys: Set<String>,
        changedSetKeys: Set<String>,
        addedTlds: List<String>,
        addedAllowDomains: List<String>,
        activatedAllowDomains: List<String>,
        prevLogLocation: String?,
    ) {
        val apiKey = currentApiKey ?: return
        val profileId = _uiState.value.activeProfile?.id ?: return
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
                allowlist = prevAllow,
                isApplyingGuidePreset = true,
            )
        }
        markSaving()

        scope.launch {
            try {
                if (secRestore.isNotEmpty()) repository.patchSecurity(apiKey, profileId, secRestore)
                if (privRestore.isNotEmpty()) repository.patchPrivacy(apiKey, profileId, privRestore)
                if (parRestore.isNotEmpty()) repository.patchParentalControl(apiKey, profileId, parRestore)
                for ((k, v) in setRestore) repository.patchSettingsKey(apiKey, profileId, k, v)
                if (!prevLogLocation.isNullOrBlank()) {
                    repository.patchLogMetadata(apiKey, profileId, location = prevLogLocation)
                }
                for (id in blToEnable) repository.setBlocklistEnabled(apiKey, profileId, id, true)
                for (id in blToDisable) repository.setBlocklistEnabled(apiKey, profileId, id, false)
                for (tld in addedTlds) repository.setTldBlocked(apiKey, profileId, tld, false)
                for (domain in addedAllowDomains) {
                    repository.deleteDomain(apiKey, profileId, DomainListType.ALLOWLIST, domain)
                }
                for (domain in activatedAllowDomains) {
                    repository.patchDomainActive(apiKey, profileId, DomainListType.ALLOWLIST, domain, false)
                }

                if (!isCurrentProfile(profileId)) return@launch
                _uiState.update { it.copy(isApplyingGuidePreset = false) }
                markSaved("Perubahan dibatalkan")
                _events.tryEmit(UiEvent.ShowSnackbar("Konfigurasi dikembalikan ke posisi sebelumnya"))
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                if (!isCurrentProfile(profileId)) return@launch
                _uiState.update { it.copy(isApplyingGuidePreset = false) }
                markError()
                loadAllForActiveProfile()
            }
        }
    }

    fun addDomain(type: DomainListType, rawDomain: String, onValidationError: (String) -> Unit = {}) {
        val error = validateDomain(rawDomain)
        if (error != null) {
            onValidationError(error)
            return
        }
        val domain = normalizeDomainInput(rawDomain)
        addDomainInternal(type = type, domain = domain, active = true, onDuplicateError = onValidationError)
    }

    private fun addDomainInternal(
        type: DomainListType,
        domain: String,
        active: Boolean,
        onDuplicateError: (String) -> Unit = {},
    ) {
        val apiKey = currentApiKey ?: return
        val profileId = _uiState.value.activeProfile?.id ?: return

        val existing = domainListFor(type)
        val existingRule = existing.firstOrNull { it.id.equals(domain, ignoreCase = true) }
        if (existingRule != null) {
            if (!existingRule.active && active) {
                // Re-activate paused domain instead of rejecting as duplicate
                applyDomainActiveInMemory(type, existingRule.id, true)
                markSaving()
                scope.launch {
                    try {
                        repository.patchDomainActive(apiKey, profileId, type, existingRule.id, true)
                        if (!isCurrentProfile(profileId)) return@launch
                        markSaved()
                        _events.tryEmit(UiEvent.ShowSnackbar("${existingRule.id} diaktifkan kembali di ${type.label}"))
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Exception) {
                        if (!isCurrentProfile(profileId)) return@launch
                        applyDomainActiveInMemory(type, existingRule.id, false)
                        markError()
                        _events.tryEmit(UiEvent.ShowSnackbar("Gagal mengaktifkan kembali ${existingRule.id}"))
                    }
                }
                return
            }
            onDuplicateError("$domain sudah ada di ${type.label}.")
            return
        }

        val optimistic = listOf(DomainRule(id = domain, active = active)) + existing
        setDomainListFor(type, optimistic)
        markSaving()

        scope.launch {
            try {
                repository.addDomain(apiKey, profileId, type, domain)
                if (!active) {
                    repository.patchDomainActive(apiKey, profileId, type, domain, false)
                }
                if (!isCurrentProfile(profileId)) return@launch
                markSaved()
                _events.tryEmit(UiEvent.ShowSnackbar("$domain ditambahkan ke ${type.label}"))
            } catch (e: CancellationException) {
                throw e
            } catch (e: NextDnsException) {
                if (!isCurrentProfile(profileId)) return@launch
                setDomainListFor(type, domainListFor(type).filterNot { it.id.equals(domain, ignoreCase = true) })
                markError()
                _events.tryEmit(UiEvent.ShowSnackbar("Gagal menambah domain: ${e.userMessage}"))
            } catch (_: Exception) {
                if (!isCurrentProfile(profileId)) return@launch
                setDomainListFor(type, domainListFor(type).filterNot { it.id.equals(domain, ignoreCase = true) })
                markError()
                _events.tryEmit(UiEvent.ShowSnackbar("Gagal menambah domain"))
            }
        }
    }

    fun toggleDomainActive(type: DomainListType, domain: String, active: Boolean) {
        val apiKey = currentApiKey ?: return
        val profileId = _uiState.value.activeProfile?.id ?: return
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
                if (!isCurrentProfile(profileId)) return@run
                markSaved()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                if (!isCurrentProfile(profileId)) return@run
                applyDomainActiveInMemory(type, domain, baseline)
                markError()
                _events.tryEmit(UiEvent.ShowSnackbar("Gagal mengubah status $domain"))
            }
        }
    }

    fun deleteDomain(type: DomainListType, domain: String) {
        val apiKey = currentApiKey ?: return
        val profileId = _uiState.value.activeProfile?.id ?: return
        val existing = domainListFor(type)
        val removedIndex = existing.indexOfFirst { it.id == domain }
        val removedRule = existing.getOrNull(removedIndex) ?: return

        setDomainListFor(type, existing.filterNot { it.id == domain })
        markSaving()

        scope.launch {
            try {
                repository.deleteDomain(apiKey, profileId, type, domain)
                if (!isCurrentProfile(profileId)) return@launch
                markSaved()
                _events.tryEmit(
                    UiEvent.ShowSnackbar(
                        message = "$domain dihapus dari ${type.label}",
                        actionLabel = "Urungkan",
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
                if (!isCurrentProfile(profileId)) return@launch
                val current = domainListFor(type)
                if (current.none { it.id == removedRule.id }) {
                    val restored = current.toMutableList().apply {
                        add(removedIndex.coerceIn(0, size), removedRule)
                    }
                    setDomainListFor(type, restored)
                }
                markError()
                _events.tryEmit(UiEvent.ShowSnackbar("Gagal menghapus $domain"))
            }
        }
    }

    fun setLogStatusFilter(filter: LogStatusFilter) {
        _uiState.update { it.copy(logStatusFilter = filter) }
        reloadLogs()
    }

    fun updateLogSearchQuery(query: String) {
        _uiState.update { it.copy(logSearchQuery = query) }
        debouncer.run("logs:search") {
            reloadLogs()
        }
    }

    fun setLogDeviceFilter(deviceId: String?, deviceName: String?) {
        _uiState.update {
            it.copy(
                selectedLogDeviceId = deviceId,
                selectedLogDeviceName = if (deviceId == null) null else (deviceName ?: deviceId),
            )
        }
        reloadLogs()
        if (_uiState.value.isDetailedAnalyticsExpanded) {
            loadDetailedAnalytics()
        }
    }

    fun setLogReasonFilter(reason: LogReason?) {
        _uiState.update { state ->
            val nextStatus = if (reason != null &&
                (state.logStatusFilter == LogStatusFilter.DEFAULT || state.logStatusFilter == LogStatusFilter.ALLOWED)
            ) {
                LogStatusFilter.BLOCKED
            } else {
                state.logStatusFilter
            }
            state.copy(
                selectedLogReason = reason,
                logStatusFilter = nextStatus,
                reasonTopDomains = if (reason == null) emptyList() else state.reasonTopDomains,
            )
        }
        reloadLogs()
    }

    fun toggleDetailedAnalyticsExpanded() {
        val nextExpanded = !_uiState.value.isDetailedAnalyticsExpanded
        _uiState.update { it.copy(isDetailedAnalyticsExpanded = nextExpanded) }
        if (nextExpanded) {
            loadDetailedAnalytics()
        }
    }

    fun setAnalyticsRange(range: AnalyticsRange) {
        if (_uiState.value.analyticsRange == range) return
        _uiState.update { it.copy(analyticsRange = range) }
        reloadLogs()
        if (_uiState.value.isDetailedAnalyticsExpanded) {
            loadDetailedAnalytics()
        }
    }

    fun loadDetailedAnalytics() {
        val apiKey = currentApiKey ?: return
        val profileId = _uiState.value.activeProfile?.id ?: return
        val state = _uiState.value
        detailedAnalyticsJob?.cancel()
        detailedAnalyticsJob = scope.launch {
            _uiState.update { it.copy(isLoadingDetailedAnalytics = true) }
            try {
                val detail = repository.getDetailedAnalytics(
                    apiKey = apiKey,
                    profileId = profileId,
                    range = state.analyticsRange,
                    device = state.selectedLogDeviceId,
                )
                if (!isCurrentProfile(profileId)) return@launch
                _uiState.update {
                    it.copy(
                        isLoadingDetailedAnalytics = false,
                        detailedAnalytics = detail,
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                if (!isCurrentProfile(profileId)) return@launch
                _uiState.update { it.copy(isLoadingDetailedAnalytics = false) }
            }
        }
    }

    fun reloadLogs() {
        val apiKey = currentApiKey ?: return
        val profileId = _uiState.value.activeProfile?.id ?: return
        logsLoadJob?.cancel()
        logsLoadJob = scope.launch {
            _uiState.update { it.copy(isLoadingLogs = true) }
            try {
                val state = _uiState.value
                val page = repository.getLogs(
                    apiKey = apiKey,
                    profileId = profileId,
                    status = state.logStatusFilter.apiValue,
                    search = state.logSearchQuery,
                    device = state.selectedLogDeviceId,
                )
                val analytics = runCatchingCancellable {
                    repository.getAnalyticsSummary(
                        apiKey = apiKey,
                        profileId = profileId,
                        from = state.analyticsRange.apiFrom,
                        device = state.selectedLogDeviceId,
                        reason = state.selectedLogReason?.id,
                    )
                }.getOrDefault(_uiState.value.analytics)

                val reasonDomains = state.selectedLogReason?.let { reason ->
                    runCatchingCancellable {
                        repository.getTopDomainsByReason(
                            apiKey = apiKey,
                            profileId = profileId,
                            reasonId = reason.id,
                            from = state.analyticsRange.apiFrom,
                            device = state.selectedLogDeviceId,
                        )
                    }.getOrDefault(emptyList())
                }.orEmpty()

                if (!isCurrentProfile(profileId)) return@launch

                _uiState.update {
                    it.copy(
                        isLoadingLogs = false,
                        logs = page.entries,
                        nextCursor = page.nextCursor,
                        analytics = analytics,
                        reasonTopDomains = reasonDomains,
                    )
                }
                if (_uiState.value.isDetailedAnalyticsExpanded) {
                    loadDetailedAnalytics()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: NextDnsException) {
                if (!isCurrentProfile(profileId)) return@launch
                _uiState.update { it.copy(isLoadingLogs = false) }
                _events.tryEmit(UiEvent.ShowSnackbar("Gagal memuat log: ${e.userMessage}"))
            } catch (_: Exception) {
                if (!isCurrentProfile(profileId)) return@launch
                _uiState.update { it.copy(isLoadingLogs = false) }
                _events.tryEmit(UiEvent.ShowSnackbar("Gagal memuat log kueri DNS"))
            }
        }
    }

    fun loadMoreLogs() {
        val state = _uiState.value
        val cursor = state.nextCursor ?: return
        if (state.isLoadingMoreLogs || state.isLoadingLogs) return
        val apiKey = currentApiKey ?: return
        val profileId = state.activeProfile?.id ?: return

        scope.launch {
            _uiState.update { it.copy(isLoadingMoreLogs = true) }
            try {
                val page = repository.getLogs(
                    apiKey = apiKey,
                    profileId = profileId,
                    status = state.logStatusFilter.apiValue,
                    search = state.logSearchQuery,
                    device = state.selectedLogDeviceId,
                    cursor = cursor,
                )
                if (!isCurrentProfile(profileId)) return@launch
                _uiState.update {
                    it.copy(
                        isLoadingMoreLogs = false,
                        logs = it.logs + page.entries,
                        nextCursor = page.nextCursor,
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: NextDnsException) {
                if (!isCurrentProfile(profileId)) return@launch
                _uiState.update { it.copy(isLoadingMoreLogs = false) }
                _events.tryEmit(UiEvent.ShowSnackbar("Gagal memuat halaman log berikutnya: ${e.userMessage}"))
            } catch (_: Exception) {
                if (!isCurrentProfile(profileId)) return@launch
                _uiState.update { it.copy(isLoadingMoreLogs = false) }
            }
        }
    }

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
                "security" -> state.copy(security = state.security.copyWithToggle(key, value))
                "privacy" -> state.copy(privacy = state.privacy.copyWithToggle(key, value))
                "parentalControl" -> state.copy(
                    parentalControl = state.parentalControl.copyWithToggle(key, value),
                )
                "settings" -> state.copy(settings = state.settings.copyWithToggle(key, value))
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

    private fun markSaved(label: String = "Tersimpan") {
        syncClearJob?.cancel()
        _uiState.update { it.copy(syncStatus = SyncStatus.Saved(label)) }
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
            it.copy(syncStatus = SyncStatus.Error("Gagal disimpan — setelan tidak berubah"))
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
        scope.cancel()
    }

    class Factory(private val appContext: Context) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            val catalog = FeatureCatalog.loadFromAssets(appContext)
            val prefsStore = SharedPreferencesStore(appContext)
            val guideRepository = GitHubYokoffingGuideRepository.forAndroid(
                appContext = appContext,
                prefsStore = prefsStore,
            )
            return MainViewModel(
                repository = NextDnsApiClient(),
                keyStore = AndroidKeystoreApiKeyStore(appContext),
                prefsStore = prefsStore,
                catalog = catalog,
                guideRepository = guideRepository,
            ) as T
        }
    }
}
