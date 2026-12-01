package id.ridhozahrann.nextdns.ui.state

import id.ridhozahrann.nextdns.core.errors.NextDnsException
import id.ridhozahrann.nextdns.core.storage.ApiKeyStore
import id.ridhozahrann.nextdns.core.storage.AppThemeMode
import id.ridhozahrann.nextdns.core.storage.PreferencesStore
import id.ridhozahrann.nextdns.core.util.KeyedDebouncer
import id.ridhozahrann.nextdns.core.util.normalizeDomainInput
import id.ridhozahrann.nextdns.core.util.validateDomain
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
) {
    private val scope = CoroutineScope(SupervisorJob() + dispatcher)
    private val debouncer = KeyedDebouncer(scope, debounceMillis)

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
        } catch (e: Exception) {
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
        prefsStore.activeProfileId = profile.id
        _uiState.update {
            it.copy(
                activeProfile = profile,
                syncStatus = SyncStatus.Idle,
                logs = emptyList(),
                nextCursor = null,
                analytics = AnalyticsStatusSummary.EMPTY,
            )
        }
        loadAllForActiveProfile()
    }

    fun logout() {
        debouncer.cancelAll()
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
                    val denyDeferred = async { repository.getDomainList(apiKey, profileId, DomainListType.DENYLIST) }
                    val allowDeferred = async { repository.getDomainList(apiKey, profileId, DomainListType.ALLOWLIST) }
                    val logsDeferred = async {
                        repository.getLogs(
                            apiKey = apiKey,
                            profileId = profileId,
                            status = _uiState.value.logStatusFilter.apiValue,
                            search = _uiState.value.logSearchQuery,
                        )
                    }
                    val analyticsDeferred = async {
                        runCatching { repository.getAnalyticsSummary(apiKey, profileId) }
                            .getOrDefault(AnalyticsStatusSummary.EMPTY)
                    }

                    val sec = secDeferred.await()
                    val priv = privDeferred.await()
                    val par = parDeferred.await()
                    val set = setDeferred.await()
                    val deny = denyDeferred.await()
                    val allow = allowDeferred.await()
                    val logsPage = logsDeferred.await()
                    val analytics = analyticsDeferred.await()

                    _uiState.update {
                        it.copy(
                            isLoadingConfig = false,
                            isLoadingLists = false,
                            isLoadingLogs = false,
                            security = sec,
                            privacy = priv,
                            parentalControl = par,
                            settings = set,
                            denylist = deny,
                            allowlist = allow,
                            logs = logsPage.entries,
                            nextCursor = logsPage.nextCursor,
                            analytics = analytics,
                        )
                    }
                }
            } catch (e: NextDnsException) {
                _uiState.update {
                    it.copy(
                        isLoadingConfig = false,
                        isLoadingLists = false,
                        isLoadingLogs = false,
                        configError = e.userMessage,
                    )
                }
            } catch (_: Exception) {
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
     * Optimistic toggle + keyed debounce + rollback on error + optional Undo Snackbar.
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

        val previousValue = currentSectionBoolValue(section, key)
        applySectionBoolInMemory(section, key, newValue)
        markSaving()

        val debounceKey = "$profileId:$section:$key"
        debouncer.run(debounceKey) {
            try {
                when (section) {
                    "security" -> repository.patchSecurity(apiKey, profileId, mapOf(key to newValue))
                    "privacy" -> repository.patchPrivacy(apiKey, profileId, mapOf(key to newValue))
                    "parentalControl" -> repository.patchParentalControl(apiKey, profileId, mapOf(key to newValue))
                    "settings" -> repository.patchSettingsKey(apiKey, profileId, key, newValue)
                }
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
                                    newValue = previousValue,
                                    displayTitle = displayTitle,
                                    fromUndo = true,
                                )
                            },
                        ),
                    )
                }
            } catch (e: NextDnsException) {
                applySectionBoolInMemory(section, key, previousValue)
                markError(e.userMessage)
                _events.tryEmit(
                    UiEvent.ShowSnackbar("Gagal disimpan — setelan tidak berubah (${e.userMessage})"),
                )
            } catch (_: Exception) {
                applySectionBoolInMemory(section, key, previousValue)
                markError("Gagal disimpan — setelan tidak berubah")
                _events.tryEmit(UiEvent.ShowSnackbar("Gagal disimpan — setelan tidak berubah"))
            }
        }
    }

    fun toggleBlocklist(blocklistId: String, enabled: Boolean, title: String) {
        val apiKey = currentApiKey ?: return
        val profileId = _uiState.value.activeProfile?.id ?: return
        val prev = _uiState.value.privacy.activeBlocklistIds
        val next = if (enabled) prev + blocklistId else prev - blocklistId

        _uiState.update { it.copy(privacy = it.privacy.copy(activeBlocklistIds = next)) }
        markSaving()

        debouncer.run("$profileId:blocklist:$blocklistId") {
            try {
                repository.setBlocklistEnabled(apiKey, profileId, blocklistId, enabled)
                markSaved()
                _events.tryEmit(
                    UiEvent.ShowSnackbar(
                        message = "$title ${if (enabled) "diaktifkan" else "dinonaktifkan"}",
                        actionLabel = "Urungkan",
                        onAction = { toggleBlocklist(blocklistId, !enabled, title) },
                    ),
                )
            } catch (e: NextDnsException) {
                _uiState.update { it.copy(privacy = it.privacy.copy(activeBlocklistIds = prev)) }
                markError(e.userMessage)
                _events.tryEmit(UiEvent.ShowSnackbar("Gagal disimpan — setelan tidak berubah"))
            } catch (_: Exception) {
                _uiState.update { it.copy(privacy = it.privacy.copy(activeBlocklistIds = prev)) }
                markError("Gagal disimpan — setelan tidak berubah")
                _events.tryEmit(UiEvent.ShowSnackbar("Gagal disimpan — setelan tidak berubah"))
            }
        }
    }

    fun toggleNativeTracker(nativeId: String, enabled: Boolean, title: String) {
        val apiKey = currentApiKey ?: return
        val profileId = _uiState.value.activeProfile?.id ?: return
        val prev = _uiState.value.privacy.activeNativeIds
        val next = if (enabled) prev + nativeId else prev - nativeId

        _uiState.update { it.copy(privacy = it.privacy.copy(activeNativeIds = next)) }
        markSaving()

        debouncer.run("$profileId:native:$nativeId") {
            try {
                repository.setNativeTrackerEnabled(apiKey, profileId, nativeId, enabled)
                markSaved()
                _events.tryEmit(
                    UiEvent.ShowSnackbar(
                        message = "Proteksi $title ${if (enabled) "aktif" else "nonaktif"}",
                        actionLabel = "Urungkan",
                        onAction = { toggleNativeTracker(nativeId, !enabled, title) },
                    ),
                )
            } catch (e: NextDnsException) {
                _uiState.update { it.copy(privacy = it.privacy.copy(activeNativeIds = prev)) }
                markError(e.userMessage)
                _events.tryEmit(UiEvent.ShowSnackbar("Gagal disimpan — setelan tidak berubah"))
            } catch (_: Exception) {
                _uiState.update { it.copy(privacy = it.privacy.copy(activeNativeIds = prev)) }
                markError("Gagal disimpan — setelan tidak berubah")
                _events.tryEmit(UiEvent.ShowSnackbar("Gagal disimpan — setelan tidak berubah"))
            }
        }
    }

    fun toggleParentalCategory(categoryId: String, active: Boolean, title: String) {
        val apiKey = currentApiKey ?: return
        val profileId = _uiState.value.activeProfile?.id ?: return
        val prevMap = _uiState.value.parentalControl.categories
        val nextMap = if (active) prevMap + (categoryId to true) else prevMap - categoryId

        _uiState.update { it.copy(parentalControl = it.parentalControl.copy(categories = nextMap)) }
        markSaving()

        debouncer.run("$profileId:category:$categoryId") {
            try {
                repository.setParentalCategory(apiKey, profileId, categoryId, active)
                markSaved()
                _events.tryEmit(
                    UiEvent.ShowSnackbar(
                        message = "Kategori $title ${if (active) "diblokir" else "dibuka"}",
                        actionLabel = "Urungkan",
                        onAction = { toggleParentalCategory(categoryId, !active, title) },
                    ),
                )
            } catch (e: NextDnsException) {
                _uiState.update { it.copy(parentalControl = it.parentalControl.copy(categories = prevMap)) }
                markError(e.userMessage)
                _events.tryEmit(UiEvent.ShowSnackbar("Gagal disimpan — setelan tidak berubah"))
            } catch (_: Exception) {
                _uiState.update { it.copy(parentalControl = it.parentalControl.copy(categories = prevMap)) }
                markError("Gagal disimpan — setelan tidak berubah")
                _events.tryEmit(UiEvent.ShowSnackbar("Gagal disimpan — setelan tidak berubah"))
            }
        }
    }

    fun toggleParentalService(serviceId: String, active: Boolean, title: String) {
        val apiKey = currentApiKey ?: return
        val profileId = _uiState.value.activeProfile?.id ?: return
        val prevMap = _uiState.value.parentalControl.services
        val nextMap = if (active) prevMap + (serviceId to true) else prevMap - serviceId

        _uiState.update { it.copy(parentalControl = it.parentalControl.copy(services = nextMap)) }
        markSaving()

        debouncer.run("$profileId:service:$serviceId") {
            try {
                repository.setParentalService(apiKey, profileId, serviceId, active)
                markSaved()
                _events.tryEmit(
                    UiEvent.ShowSnackbar(
                        message = "Layanan $title ${if (active) "diblokir" else "diizinkan"}",
                        actionLabel = "Urungkan",
                        onAction = { toggleParentalService(serviceId, !active, title) },
                    ),
                )
            } catch (e: NextDnsException) {
                _uiState.update { it.copy(parentalControl = it.parentalControl.copy(services = prevMap)) }
                markError(e.userMessage)
                _events.tryEmit(UiEvent.ShowSnackbar("Gagal disimpan — setelan tidak berubah"))
            } catch (_: Exception) {
                _uiState.update { it.copy(parentalControl = it.parentalControl.copy(services = prevMap)) }
                markError("Gagal disimpan — setelan tidak berubah")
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
                markSaved()
            } catch (e: NextDnsException) {
                _uiState.update { it.copy(parentalControl = it.parentalControl.copy(recreation = prevRec)) }
                markError(e.userMessage)
                _events.tryEmit(UiEvent.ShowSnackbar("Gagal menyimpan jadwal rekreasi"))
            } catch (_: Exception) {
                _uiState.update { it.copy(parentalControl = it.parentalControl.copy(recreation = prevRec)) }
                markError("Gagal disimpan — setelan tidak berubah")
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
                markSaved()
            } catch (e: NextDnsException) {
                _uiState.update { it.copy(settings = it.settings.copy(logRetention = prev)) }
                markError(e.userMessage)
                _events.tryEmit(UiEvent.ShowSnackbar("Gagal menyimpan retensi log"))
            } catch (_: Exception) {
                _uiState.update { it.copy(settings = it.settings.copy(logRetention = prev)) }
                markError("Gagal disimpan — setelan tidak berubah")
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
                markSaved()
            } catch (e: NextDnsException) {
                _uiState.update { it.copy(settings = it.settings.copy(logLocation = prev)) }
                markError(e.userMessage)
                _events.tryEmit(UiEvent.ShowSnackbar("Gagal menyimpan lokasi penyimpanan log"))
            } catch (_: Exception) {
                _uiState.update { it.copy(settings = it.settings.copy(logLocation = prev)) }
                markError("Gagal disimpan — setelan tidak berubah")
            }
        }
    }

    /**
     * Applies balanced Safe Preset values across Security, Privacy, and Parental Control.
     */
    fun applySafePreset() {
        val apiKey = currentApiKey ?: return
        val profileId = _uiState.value.activeProfile?.id ?: return
        val prevSec = _uiState.value.security
        val prevPriv = _uiState.value.privacy
        val prevPar = _uiState.value.parentalControl

        val securityUpdates = linkedMapOf<String, Boolean>()
        val privacyUpdates = linkedMapOf<String, Boolean>()
        val parentalUpdates = linkedMapOf<String, Boolean>()

        for (feat in _uiState.value.catalog.features) {
            val preset = feat.safePresetValue ?: continue
            when (feat.section) {
                "security" -> securityUpdates[feat.key] = preset
                "privacy" -> privacyUpdates[feat.key] = preset
                "parentalControl" -> parentalUpdates[feat.key] = preset
            }
        }

        _uiState.update {
            it.copy(
                security = it.security.copy(boolToggles = it.security.boolToggles + securityUpdates),
                privacy = it.privacy.copy(boolToggles = it.privacy.boolToggles + privacyUpdates),
                parentalControl = it.parentalControl.copy(
                    boolToggles = it.parentalControl.boolToggles + parentalUpdates,
                ),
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
                markSaved("Setelan Aman diterapkan")
                _events.tryEmit(UiEvent.ShowSnackbar("Setelan Aman Bawaan berhasil diterapkan"))
            } catch (e: NextDnsException) {
                _uiState.update {
                    it.copy(
                        security = prevSec,
                        privacy = prevPriv,
                        parentalControl = prevPar,
                    )
                }
                markError(e.userMessage)
                _events.tryEmit(UiEvent.ShowSnackbar("Gagal menerapkan Setelan Aman (${e.userMessage})"))
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(
                        security = prevSec,
                        privacy = prevPriv,
                        parentalControl = prevPar,
                    )
                }
                markError("Gagal disimpan — setelan tidak berubah")
                _events.tryEmit(UiEvent.ShowSnackbar("Gagal menerapkan Setelan Aman"))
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
        val apiKey = currentApiKey ?: return
        val profileId = _uiState.value.activeProfile?.id ?: return

        val existing = domainListFor(type)
        if (existing.any { it.id.equals(domain, ignoreCase = true) }) {
            onValidationError("$domain sudah ada di ${type.label}.")
            return
        }

        val optimistic = listOf(DomainRule(id = domain, active = true)) + existing
        setDomainListFor(type, optimistic)
        markSaving()

        scope.launch {
            try {
                repository.addDomain(apiKey, profileId, type, domain)
                markSaved()
                _events.tryEmit(UiEvent.ShowSnackbar("$domain ditambahkan ke ${type.label}"))
            } catch (e: NextDnsException) {
                setDomainListFor(type, existing)
                markError(e.userMessage)
                _events.tryEmit(UiEvent.ShowSnackbar("Gagal menambah domain: ${e.userMessage}"))
            } catch (_: Exception) {
                setDomainListFor(type, existing)
                markError("Gagal disimpan — setelan tidak berubah")
                _events.tryEmit(UiEvent.ShowSnackbar("Gagal menambah domain"))
            }
        }
    }

    fun toggleDomainActive(type: DomainListType, domain: String, active: Boolean) {
        val apiKey = currentApiKey ?: return
        val profileId = _uiState.value.activeProfile?.id ?: return
        val existing = domainListFor(type)
        val updated = existing.map { if (it.id == domain) it.copy(active = active) else it }
        setDomainListFor(type, updated)
        markSaving()

        debouncer.run("$profileId:${type.endpointSegment}:$domain") {
            try {
                repository.patchDomainActive(apiKey, profileId, type, domain, active)
                markSaved()
            } catch (e: NextDnsException) {
                setDomainListFor(type, existing)
                markError(e.userMessage)
                _events.tryEmit(UiEvent.ShowSnackbar("Gagal mengubah status $domain"))
            } catch (_: Exception) {
                setDomainListFor(type, existing)
                markError("Gagal disimpan — setelan tidak berubah")
                _events.tryEmit(UiEvent.ShowSnackbar("Gagal mengubah status $domain"))
            }
        }
    }

    fun deleteDomain(type: DomainListType, domain: String) {
        val apiKey = currentApiKey ?: return
        val profileId = _uiState.value.activeProfile?.id ?: return
        val existing = domainListFor(type)
        val updated = existing.filterNot { it.id == domain }
        setDomainListFor(type, updated)
        markSaving()

        scope.launch {
            try {
                repository.deleteDomain(apiKey, profileId, type, domain)
                markSaved()
                _events.tryEmit(
                    UiEvent.ShowSnackbar(
                        message = "$domain dihapus dari ${type.label}",
                        actionLabel = "Urungkan",
                        onAction = { addDomain(type, domain) },
                    ),
                )
            } catch (e: NextDnsException) {
                setDomainListFor(type, existing)
                markError(e.userMessage)
                _events.tryEmit(UiEvent.ShowSnackbar("Gagal menghapus $domain"))
            } catch (_: Exception) {
                setDomainListFor(type, existing)
                markError("Gagal disimpan — setelan tidak berubah")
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
                val analytics = runCatching { repository.getAnalyticsSummary(apiKey, profileId) }
                    .getOrDefault(_uiState.value.analytics)
                _uiState.update {
                    it.copy(
                        isLoadingLogs = false,
                        logs = page.entries,
                        nextCursor = page.nextCursor,
                        analytics = analytics,
                    )
                }
            } catch (e: NextDnsException) {
                _uiState.update { it.copy(isLoadingLogs = false) }
                _events.tryEmit(UiEvent.ShowSnackbar("Gagal memuat log: ${e.userMessage}"))
            } catch (_: Exception) {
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
                _uiState.update {
                    it.copy(
                        isLoadingMoreLogs = false,
                        logs = it.logs + page.entries,
                        nextCursor = page.nextCursor,
                    )
                }
            } catch (e: NextDnsException) {
                _uiState.update { it.copy(isLoadingMoreLogs = false) }
                _events.tryEmit(UiEvent.ShowSnackbar("Gagal memuat halaman log berikutnya: ${e.userMessage}"))
            } catch (_: Exception) {
                _uiState.update { it.copy(isLoadingMoreLogs = false) }
            }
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

    private fun markError(message: String) {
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

    fun dispose() {
        debouncer.cancelAll()
        scope.cancel()
    }
}
