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
import id.ridhozahrann.nextdns.data.model.AnalyticsStatusSummary
import id.ridhozahrann.nextdns.data.model.DnsLogEntry
import id.ridhozahrann.nextdns.data.model.DomainListType
import id.ridhozahrann.nextdns.data.model.DomainRule
import id.ridhozahrann.nextdns.data.model.FeatureCatalog
import id.ridhozahrann.nextdns.data.model.LogStatusFilter
import id.ridhozahrann.nextdns.data.model.NextDnsProfile
import id.ridhozahrann.nextdns.data.model.ParentalControlConfig
import id.ridhozahrann.nextdns.data.model.PrivacyConfig
import id.ridhozahrann.nextdns.data.model.RecreationConfig
import id.ridhozahrann.nextdns.data.model.RecreationWindow
import id.ridhozahrann.nextdns.data.model.SecurityConfig
import id.ridhozahrann.nextdns.data.model.SettingsConfig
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
    val analytics: AnalyticsStatusSummary = AnalyticsStatusSummary.EMPTY,
    val catalog: FeatureCatalog = FeatureCatalog.EMPTY,
)

class MainViewModel(
    private val repository: NextDnsRepository,
    private val keyStore: ApiKeyStore,
    private val prefsStore: PreferencesStore,
    catalog: FeatureCatalog,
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

    private val _uiState = MutableStateFlow(
        AppUiState(
            isAdvancedMode = prefsStore.isAdvancedMode,
            showBetaFeatures = prefsStore.showBetaFeatures,
            themeMode = prefsStore.themeMode,
            catalog = catalog,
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
                analytics = AnalyticsStatusSummary.EMPTY,
            )
        }
        loadAllForActiveProfile()
    }

    fun logout() {
        debouncer.cancelAll()
        pendingBaselines.clear()
        profileLoadJob?.cancel()
        logsLoadJob?.cancel()
        scope.launch {
            keyStore.deleteApiKey()
            prefsStore.activeProfileId = null
            currentApiKey = null
            _uiState.update {
                AppUiState(
                    authStage = AuthStage.UNAUTHENTICATED,
                    isAdvancedMode = it.isAdvancedMode,
                    showBetaFeatures = it.showBetaFeatures,
                    themeMode = it.themeMode,
                    catalog = it.catalog,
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
                            repository.getLogs(
                                apiKey = apiKey,
                                profileId = profileId,
                                status = _uiState.value.logStatusFilter.apiValue,
                                search = _uiState.value.logSearchQuery,
                            )
                        }
                    }
                    val analyticsDeferred = async {
                        runCatchingCancellable {
                            repository.getAnalyticsSummary(apiKey, profileId)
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
        if (existing.any { it.id.equals(domain, ignoreCase = true) }) {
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
                )
                val analytics = runCatchingCancellable {
                    repository.getAnalyticsSummary(apiKey, profileId)
                }.getOrDefault(_uiState.value.analytics)

                if (!isCurrentProfile(profileId)) return@launch

                _uiState.update {
                    it.copy(
                        isLoadingLogs = false,
                        logs = page.entries,
                        nextCursor = page.nextCursor,
                        analytics = analytics,
                    )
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
            return MainViewModel(
                repository = NextDnsApiClient(),
                keyStore = AndroidKeystoreApiKeyStore(appContext),
                prefsStore = SharedPreferencesStore(appContext),
                catalog = catalog,
            ) as T
        }
    }
}
