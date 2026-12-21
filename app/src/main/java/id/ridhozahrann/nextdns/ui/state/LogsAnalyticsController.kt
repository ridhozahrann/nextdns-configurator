package id.ridhozahrann.nextdns.ui.state

import id.ridhozahrann.nextdns.core.errors.NextDnsException
import id.ridhozahrann.nextdns.data.model.AnalyticsRange
import id.ridhozahrann.nextdns.data.model.AnalyticsStatusSummary
import id.ridhozahrann.nextdns.data.model.DetailedAnalytics
import id.ridhozahrann.nextdns.data.model.DnsLogEntry
import id.ridhozahrann.nextdns.data.model.HomeQueryRange
import id.ridhozahrann.nextdns.data.model.LogReason
import id.ridhozahrann.nextdns.data.model.LogStatusFilter
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Instant

/**
 * Coordinates DNS log queries, search, filtering, pagination, and analytics loading.
 */
internal class LogsAnalyticsController(
    private val host: MainViewModelHost,
) {
    private var logsQueryVersion: Long = 0L
    private var homeAnalyticsVersion: Long = 0L
    private var deviceAnalyticsVersion: Long = 0L
    private var detailedAnalyticsVersion: Long = 0L
    private var reasonDomainsVersion: Long = 0L
    private var homeAnalyticsJob: Job? = null
    private var deviceAnalyticsJob: Job? = null
    private var logsLoadJob: Job? = null
    private var loadMoreLogsJob: Job? = null
    private var detailedAnalyticsJob: Job? = null
    private var reasonDomainsJob: Job? = null
    private var hasLoadedMoreLogs = false

    fun bumpQueryVersion() {
        logsQueryVersion++
    }

    private fun cancelHomeAnalytics() {
        homeAnalyticsVersion++
        homeAnalyticsJob?.cancel()
    }

    private fun cancelDeviceAnalytics() {
        deviceAnalyticsVersion++
        deviceAnalyticsJob?.cancel()
    }

    private fun cancelReasonDomains() {
        reasonDomainsVersion++
        reasonDomainsJob?.cancel()
    }

    fun cancelJobs() {
        cancelHomeAnalytics()
        cancelDeviceAnalytics()
        logsLoadJob?.cancel()
        loadMoreLogsJob?.cancel()
        detailedAnalyticsVersion++
        detailedAnalyticsJob?.cancel()
        cancelReasonDomains()
        hasLoadedMoreLogs = false
    }

    fun setLogStatusFilter(filter: LogStatusFilter) {
        if (host.uiStateFlow.value.logStatusFilter == filter) {
            ensureLogsLoaded()
            return
        }
        val clearReason = filter != LogStatusFilter.BLOCKED && filter != LogStatusFilter.ALL
        if (clearReason) cancelReasonDomains()
        updateLogQuery {
            it.copy(
                logStatusFilter = filter,
                logReasonFilter = if (clearReason) null else it.logReasonFilter,
                topDomainsByReason = if (clearReason) emptyList() else it.topDomainsByReason,
                isLoadingTopDomainsByReason = if (clearReason) false else it.isLoadingTopDomainsByReason,
            )
        }
        reloadLogs()
    }

    fun updateLogSearchQuery(query: String) {
        if (host.uiStateFlow.value.logSearchQuery == query) return
        updateLogQuery { it.copy(logSearchQuery = query) }
        host.debouncer.run("logs:search") {
            reloadLogs()
        }
        if (query.isBlank()) ensureVisibleAnalytics()
    }

    fun setLogDeviceFilter(deviceId: String?, deviceLabel: String? = null) {
        val normalizedId = deviceId?.trim()?.takeIf { it.isNotEmpty() }
        val normalizedLabel = deviceLabel?.trim()?.takeIf { it.isNotEmpty() } ?: normalizedId
        if (host.uiStateFlow.value.logDeviceFilterId == normalizedId) return
        invalidateDeviceAnalytics()
        updateLogQuery {
            it.copy(
                logDeviceFilterId = normalizedId,
                logDeviceFilterLabel = if (normalizedId != null) normalizedLabel else null,
            )
        }
        reloadLogs()
        ensureVisibleAnalytics()
        host.uiStateFlow.value.logReasonFilter?.let { loadTopDomainsForReason(it) }
    }

    fun setLogReasonFilter(reason: LogReason?) {
        val prevStatus = host.uiStateFlow.value.logStatusFilter
        val nextStatus = if (reason != null && prevStatus != LogStatusFilter.BLOCKED) {
            LogStatusFilter.BLOCKED
        } else {
            prevStatus
        }
        val updateReason: (AppUiState) -> AppUiState = {
            it.copy(
                logReasonFilter = reason,
                logStatusFilter = nextStatus,
                topDomainsByReason = if (reason == null) emptyList() else it.topDomainsByReason,
                isLoadingTopDomainsByReason = reason != null,
            )
        }
        if (nextStatus != prevStatus) {
            updateLogQuery(updateReason)
            reloadLogs()
        } else {
            host.uiStateFlow.update(updateReason)
        }
        if (reason != null) {
            loadTopDomainsForReason(reason)
        } else {
            cancelReasonDomains()
        }
    }

    fun clearLogFilters() {
        openLogs(LogStatusFilter.ALL, "", null, null)
    }

    fun openLogs(filter: LogStatusFilter, query: String, deviceId: String?, deviceLabel: String?) {
        val normalizedId = deviceId?.trim()?.takeIf(String::isNotEmpty)
        val normalizedLabel = normalizedId?.let { deviceLabel?.trim()?.takeIf(String::isNotEmpty) ?: it }
        val current = host.uiStateFlow.value
        val deviceChanged = current.logDeviceFilterId != normalizedId
        if (!deviceChanged && current.logStatusFilter == filter &&
            current.logSearchQuery == query.trim() && current.logReasonFilter == null
        ) {
            ensureLogsLoaded()
            return
        }
        cancelReasonDomains()
        if (deviceChanged) invalidateDeviceAnalytics()
        updateLogQuery {
            it.copy(
                logStatusFilter = filter,
                logSearchQuery = query.trim(),
                logDeviceFilterId = normalizedId,
                logDeviceFilterLabel = normalizedLabel,
                logReasonFilter = null,
                topDomainsByReason = emptyList(),
                isLoadingTopDomainsByReason = false,
            )
        }
        reloadLogs()
        ensureVisibleAnalytics()
    }

    private fun invalidateDeviceAnalytics() {
        cancelDeviceAnalytics()
        detailedAnalyticsVersion++
        detailedAnalyticsJob?.cancel()
        host.uiStateFlow.update {
            it.copy(
                deviceAnalytics = null,
                deviceAnalyticsLoadedAtMillis = null,
                detailedAnalytics = DetailedAnalytics.EMPTY,
                hasLoadedDetailedAnalytics = false,
                isLoadingDetailedAnalytics = false,
                detailedAnalyticsError = null,
            )
        }
    }

    private fun updateLogQuery(transform: (AppUiState) -> AppUiState) {
        bumpQueryVersion()
        logsLoadJob?.cancel()
        loadMoreLogsJob?.cancel()
        hasLoadedMoreLogs = false
        val hasApiKey = host.currentApiKey() != null
        host.uiStateFlow.update { state ->
            transform(state).copy(
                logs = emptyList(),
                nextCursor = null,
                lastLogsLoadedAtMillis = null,
                logsLoadError = null,
                isLoadingLogs = hasApiKey && state.activeProfile != null,
                isLoadingMoreLogs = false,
                logsLoadMoreError = null,
                logsCapReached = false,
            )
        }
    }

    fun toggleDetailedAnalyticsExpanded() {
        val nextExpanded = !host.uiStateFlow.value.isDetailedAnalyticsExpanded
        host.uiStateFlow.update { it.copy(isDetailedAnalyticsExpanded = nextExpanded) }
        if (nextExpanded &&
            !host.uiStateFlow.value.hasLoadedDetailedAnalytics &&
            !host.uiStateFlow.value.isLoadingDetailedAnalytics
        ) {
            loadDetailedAnalytics()
        } else if (!nextExpanded) {
            ensureVisibleAnalytics()
        }
    }

    fun setHomeQueryRange(range: HomeQueryRange) {
        val alreadySelected = host.uiStateFlow.value.homeQueryRange == range
        host.prefsStore.homeQueryRangeId = range.id
        if (!alreadySelected) {
            cancelHomeAnalytics()
            cancelDeviceAnalytics()
            host.uiStateFlow.update {
                it.copy(
                    homeQueryRange = range,
                    analyticsLoadedAtMillis = null,
                    isLoadingHomeAnalytics = false,
                    deviceAnalytics = null,
                    deviceAnalyticsLoadedAtMillis = null,
                )
            }
        }
        loadHomeAnalytics(force = !alreadySelected, notifyFailure = true)
    }

    fun loadHomeAnalytics(force: Boolean = false, notifyFailure: Boolean = false) {
        val state = host.uiStateFlow.value
        if (homeAnalyticsJob?.isActive == true || (!force && isFresh(state.analyticsLoadedAtMillis))) return
        val apiKey = host.currentApiKey() ?: return
        val profileId = state.activeProfile?.id ?: return
        val sessionId = host.currentProfileSessionId()
        val range = state.homeQueryRange
        val from = range.resolveApiFrom(Instant.ofEpochMilli(host.clockMillis()))
        val version = ++homeAnalyticsVersion

        host.uiStateFlow.update { it.copy(isLoadingHomeAnalytics = true) }
        homeAnalyticsJob = host.scope.launch {
            try {
                val summary = host.repository.getAnalyticsStatusSummary(
                    apiKey = apiKey,
                    profileId = profileId,
                    from = from,
                    locale = host.apiLocale(),
                )
                if (!host.isCurrentSession(profileId, sessionId) || homeAnalyticsVersion != version) {
                    return@launch
                }
                host.uiStateFlow.update {
                    it.copy(
                        analytics = summary,
                        isLoadingHomeAnalytics = false,
                        analyticsLoadedAtMillis = host.clockMillis(),
                        partialLoadWarning = null,
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (!host.isCurrentSession(profileId, sessionId) || homeAnalyticsVersion != version) return@launch
                host.uiStateFlow.update {
                    it.copy(isLoadingHomeAnalytics = false, partialLoadWarning = host.s().homeAnalyticsLoadWarning)
                }
                if (notifyFailure) {
                    val detail = (e as? NextDnsException)?.localizedMessage(host.isEn())
                    host.eventsFlow.tryEmit(UiEvent.ShowSnackbar(
                        if (detail != null) "${host.s().homeAnalyticsLoadWarning} $detail"
                        else host.s().homeAnalyticsLoadWarning,
                    ))
                }
            }
        }
    }

    private fun loadDeviceAnalytics(force: Boolean) {
        val state = host.uiStateFlow.value
        val device = state.logDeviceFilterId ?: return
        if (deviceAnalyticsJob?.isActive == true || (!force && isFresh(state.deviceAnalyticsLoadedAtMillis))) return
        val apiKey = host.currentApiKey() ?: return
        val profileId = state.activeProfile?.id ?: return
        val sessionId = host.currentProfileSessionId()
        val from = state.homeQueryRange.resolveApiFrom(Instant.ofEpochMilli(host.clockMillis()))
        val version = ++deviceAnalyticsVersion

        deviceAnalyticsJob = host.scope.launch {
            try {
                val summary = host.repository.getAnalyticsStatusSummary(
                    apiKey, profileId, from = from, device = device, locale = host.apiLocale(),
                )
                if (!host.isCurrentSession(profileId, sessionId) || deviceAnalyticsVersion != version) return@launch
                host.uiStateFlow.update {
                    it.copy(deviceAnalytics = summary, deviceAnalyticsLoadedAtMillis = host.clockMillis())
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                if (!host.isCurrentSession(profileId, sessionId) || deviceAnalyticsVersion != version) return@launch
                host.eventsFlow.tryEmit(UiEvent.ShowSnackbar(host.s().homeAnalyticsLoadWarning))
            }
        }
    }

    private fun isFresh(loadedAtMillis: Long?): Boolean =
        loadedAtMillis != null && host.clockMillis() - loadedAtMillis in 0L until CACHE_FRESHNESS_MILLIS

    private fun ensureVisibleAnalytics(force: Boolean = false) {
        val state = host.uiStateFlow.value
        if (state.logSearchQuery.isNotBlank()) return
        if (state.isDetailedAnalyticsExpanded) {
            if ((force || !state.hasLoadedDetailedAnalytics) && !state.isLoadingDetailedAnalytics) {
                loadDetailedAnalytics()
            }
        } else if (state.logDeviceFilterId == null) {
            loadHomeAnalytics(force)
        } else {
            loadDeviceAnalytics(force)
        }
    }

    fun ensureLogsLoaded() {
        val state = host.uiStateFlow.value
        if (!state.isLoadingLogs && !state.isLoadingMoreLogs && logsLoadJob?.isActive != true &&
            (!isFresh(state.lastLogsLoadedAtMillis) || state.logsLoadError != null)
        ) {
            if (state.lastLogsLoadedAtMillis == null && state.logSearchQuery.isBlank()) {
                state.logReasonFilter?.let { loadTopDomainsForReason(it) }
            }
            reloadLogs(silent = state.logs.isNotEmpty() && state.logsLoadError == null)
        }
        ensureVisibleAnalytics()
    }

    fun setAnalyticsRange(range: AnalyticsRange) {
        val state = host.uiStateFlow.value
        if (state.analyticsRange == range && (state.hasLoadedDetailedAnalytics || state.isLoadingDetailedAnalytics)) {
            return
        }
        host.uiStateFlow.update { it.copy(analyticsRange = range) }
        loadDetailedAnalytics()
        host.uiStateFlow.value.logReasonFilter?.let { loadTopDomainsForReason(it) }
    }

    fun loadDetailedAnalytics() {
        val apiKey = host.currentApiKey() ?: return
        val profileId = host.uiStateFlow.value.activeProfile?.id ?: return
        val sessionId = host.currentProfileSessionId()
        val range = host.uiStateFlow.value.analyticsRange
        val device = host.uiStateFlow.value.logDeviceFilterId
        val version = ++detailedAnalyticsVersion
        detailedAnalyticsJob?.cancel()
        detailedAnalyticsJob = host.scope.launch {
            host.uiStateFlow.update {
                it.copy(
                    isLoadingDetailedAnalytics = true,
                    detailedAnalyticsError = null,
                )
            }
            try {
                val detailed = host.repository.getDetailedAnalytics(
                    apiKey = apiKey,
                    profileId = profileId,
                    range = range,
                    device = device,
                    locale = host.apiLocale(),
                )
                if (!host.isCurrentSession(profileId, sessionId) || detailedAnalyticsVersion != version) return@launch
                host.uiStateFlow.update {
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
                if (!host.isCurrentSession(profileId, sessionId) || detailedAnalyticsVersion != version) return@launch
                host.uiStateFlow.update {
                    it.copy(
                        isLoadingDetailedAnalytics = false,
                        detailedAnalyticsError = e.localizedMessage(host.isEn()),
                    )
                }
            } catch (_: Exception) {
                if (!host.isCurrentSession(profileId, sessionId) || detailedAnalyticsVersion != version) return@launch
                host.uiStateFlow.update {
                    it.copy(
                        isLoadingDetailedAnalytics = false,
                        detailedAnalyticsError = host.s().analyticsLoadError,
                    )
                }
            }
        }
    }

    private fun loadTopDomainsForReason(reason: LogReason) {
        val apiKey = host.currentApiKey() ?: return
        val profileId = host.uiStateFlow.value.activeProfile?.id ?: return
        val sessionId = host.currentProfileSessionId()
        val from = host.uiStateFlow.value.analyticsRange.apiFrom
        val device = host.uiStateFlow.value.logDeviceFilterId
        cancelReasonDomains()
        val version = reasonDomainsVersion
        reasonDomainsJob = host.scope.launch {
            host.uiStateFlow.update { it.copy(isLoadingTopDomainsByReason = true) }
            try {
                val domains = host.repository.getTopDomainsByReason(
                    apiKey = apiKey,
                    profileId = profileId,
                    reasonId = reason.id,
                    from = from,
                    device = device,
                    limit = 10,
                    locale = host.apiLocale(),
                )
                if (!host.isCurrentSession(profileId, sessionId) || reasonDomainsVersion != version) return@launch
                host.uiStateFlow.update {
                    it.copy(
                        isLoadingTopDomainsByReason = false,
                        topDomainsByReason = domains,
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                if (!host.isCurrentSession(profileId, sessionId) || reasonDomainsVersion != version) return@launch
                host.uiStateFlow.update {
                    it.copy(
                        isLoadingTopDomainsByReason = false,
                        topDomainsByReason = emptyList(),
                    )
                }
            }
        }
    }

    fun clearProfileLogs() {
        val apiKey = host.currentApiKey() ?: return
        val profile = host.uiStateFlow.value.activeProfile ?: return
        if (!profile.canEditSettings) {
            host.eventsFlow.tryEmit(
                UiEvent.ShowSnackbar(
                    if (host.isEn()) "Viewer role cannot clear profile logs" else "Peran Viewer tidak dapat menghapus log profil",
                ),
            )
            return
        }
        val profileId = profile.id
        val sessionId = host.currentProfileSessionId()
        cancelCachedReads()
        host.uiStateFlow.update {
            it.copy(
                isLoadingLogs = false,
                isLoadingMoreLogs = false,
                isLoadingHomeAnalytics = false,
                isLoadingDetailedAnalytics = false,
            )
        }
        host.markSaving()

        host.launchProfileMutation {
            try {
                host.repository.clearLogs(apiKey, profileId)
                if (!host.isCurrentSession(profileId, sessionId)) return@launchProfileMutation
                cancelCachedReads()
                host.uiStateFlow.update {
                    it.copy(
                        logs = emptyList(),
                        nextCursor = null,
                        lastLogsLoadedAtMillis = host.clockMillis(),
                        isLoadingLogs = false,
                        isLoadingMoreLogs = false,
                        logsLoadError = null,
                        logsLoadMoreError = null,
                        logsCapReached = false,
                        recentBlockedLogs = emptyList(),
                        isLoadingRecentBlocked = false,
                        recentBlockedLoadError = null,
                        analytics = AnalyticsStatusSummary.EMPTY,
                        analyticsLoadedAtMillis = host.clockMillis(),
                        isLoadingHomeAnalytics = false,
                        deviceAnalytics = if (it.logDeviceFilterId != null) AnalyticsStatusSummary.EMPTY else null,
                        deviceAnalyticsLoadedAtMillis = if (it.logDeviceFilterId != null) host.clockMillis() else null,
                        partialLoadWarning = null,
                        detailedAnalytics = DetailedAnalytics.EMPTY,
                        hasLoadedDetailedAnalytics = false,
                        isLoadingDetailedAnalytics = false,
                        detailedAnalyticsError = null,
                        topDomainsByReason = emptyList(),
                        isLoadingTopDomainsByReason = false,
                    )
                }
                host.markSaved(if (host.isEn()) "Logs cleared" else "Log dihapus")
                host.eventsFlow.tryEmit(
                    UiEvent.ShowSnackbar(
                        if (host.isEn()) "All query logs and analytics cleared" else "Semua log kueri & analitik dihapus",
                    ),
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: NextDnsException) {
                if (!host.isCurrentSession(profileId, sessionId)) return@launchProfileMutation
                host.markError()
                host.eventsFlow.tryEmit(UiEvent.ShowSnackbar(e.localizedMessage(host.isEn())))
            } catch (_: Exception) {
                if (!host.isCurrentSession(profileId, sessionId)) return@launchProfileMutation
                host.markError()
                host.eventsFlow.tryEmit(
                    UiEvent.ShowSnackbar(
                        if (host.isEn()) "Failed to clear logs" else "Gagal menghapus log",
                    ),
                )
            }
        }
    }

    private fun cancelCachedReads() {
        bumpQueryVersion()
        host.debouncer.cancel("logs:search")
        cancelJobs()
        host.cancelTroubleshooterJobs()
    }

    fun invalidateLogData() {
        cancelCachedReads()
        host.uiStateFlow.update {
            it.copy(
                logDataRevision = it.logDataRevision + 1,
                logs = emptyList(),
                nextCursor = null,
                lastLogsLoadedAtMillis = null,
                isLoadingLogs = false,
                isLoadingMoreLogs = false,
                logsLoadError = null,
                logsLoadMoreError = null,
                logsCapReached = false,
                analytics = AnalyticsStatusSummary.EMPTY,
                analyticsLoadedAtMillis = null,
                isLoadingHomeAnalytics = false,
                deviceAnalytics = null,
                deviceAnalyticsLoadedAtMillis = null,
                detailedAnalytics = DetailedAnalytics.EMPTY,
                hasLoadedDetailedAnalytics = false,
                isLoadingDetailedAnalytics = false,
                detailedAnalyticsError = null,
                topDomainsByReason = emptyList(),
                isLoadingTopDomainsByReason = false,
                recentBlockedLogs = emptyList(),
                isLoadingRecentBlocked = false,
                recentBlockedLoadError = null,
                partialLoadWarning = null,
            )
        }
    }

    fun reloadLogs(
        refreshDetailedAnalytics: Boolean = false,
        silent: Boolean = false,
    ) {
        val query = host.uiStateFlow.value
        if (silent && (query.isLoadingLogs || logsLoadJob?.isActive == true || loadMoreLogsJob?.isActive == true)) {
            return
        }
        if (!silent && query.isLoadingLogs && logsLoadJob?.isActive == true) {
            if (refreshDetailedAnalytics) ensureVisibleAnalytics(force = true)
            return
        }
        val apiKey = host.currentApiKey() ?: return
        val profileId = query.activeProfile?.id ?: return
        val sessionId = host.currentProfileSessionId()
        val queryVersion = ++logsQueryVersion
        val locale = host.apiLocale()
        if (!silent) {
            host.debouncer.cancel("logs:search")
            logsLoadJob?.cancel()
            loadMoreLogsJob?.cancel()
            host.uiStateFlow.update {
                it.copy(
                    isLoadingLogs = true,
                    isLoadingMoreLogs = false,
                    logsLoadError = null,
                )
            }
        }
        logsLoadJob = host.scope.launch {
            try {
                val page = host.repository.getLogs(
                    apiKey = apiKey,
                    profileId = profileId,
                    status = query.logStatusFilter.apiValue,
                    search = query.logSearchQuery,
                    device = query.logDeviceFilterId,
                    locale = locale,
                )
                if (!host.isCurrentSession(profileId, sessionId) || logsQueryVersion != queryVersion) {
                    return@launch
                }

                val previous = host.uiStateFlow.value
                // Reuse the older cursor only if the refreshed page connects to the loaded history.
                val oldestIncomingKey = page.entries.lastOrNull()?.let(::logEntryDedupeKey)
                val overlapIndex = if (
                    silent && hasLoadedMoreLogs && page.nextCursor != null && oldestIncomingKey != null
                ) {
                    previous.logs.indexOfFirst { logEntryDedupeKey(it) == oldestIncomingKey }
                } else {
                    -1
                }
                val keepHistory = overlapIndex >= 0
                val entries = if (keepHistory) page.entries + previous.logs.drop(overlapIndex + 1) else page.entries
                val deduped = entries.distinctBy(::logEntryDedupeKey)
                val nextCursor = if (keepHistory) previous.nextCursor else page.nextCursor
                val capped = deduped.size > MainViewModel.MAX_LOADED_LOGS ||
                    (deduped.size == MainViewModel.MAX_LOADED_LOGS && nextCursor != null) ||
                    (keepHistory && previous.logsCapReached)
                hasLoadedMoreLogs = keepHistory
                host.uiStateFlow.update {
                    it.copy(
                        isLoadingLogs = false,
                        logsLoadError = null,
                        logs = deduped.take(MainViewModel.MAX_LOADED_LOGS),
                        nextCursor = if (capped) null else nextCursor,
                        lastLogsLoadedAtMillis = host.clockMillis(),
                        logsCapReached = capped,
                        logsLoadMoreError = if (keepHistory && !capped) it.logsLoadMoreError else null,
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (!host.isCurrentSession(profileId, sessionId) || logsQueryVersion != queryVersion) {
                    return@launch
                }
                if (!silent) {
                    val message = (e as? NextDnsException)?.localizedMessage(host.isEn()) ?: host.s().logsLoadError
                    host.uiStateFlow.update { it.copy(isLoadingLogs = false, logsLoadError = message) }
                }
            }
        }
        if (refreshDetailedAnalytics) ensureVisibleAnalytics(force = true)
    }

    fun loadMoreLogs() {
        val state = host.uiStateFlow.value
        val cursor = state.nextCursor ?: return
        if (state.isLoadingMoreLogs || state.isLoadingLogs || state.logsCapReached) return
        val apiKey = host.currentApiKey() ?: return
        val profileId = state.activeProfile?.id ?: return
        val sessionId = host.currentProfileSessionId()
        val queryVersion = ++logsQueryVersion

        logsLoadJob?.cancel()
        host.uiStateFlow.update { it.copy(isLoadingMoreLogs = true, logsLoadMoreError = null) }
        loadMoreLogsJob = host.scope.launch {
            try {
                val page = host.repository.getLogs(
                    apiKey = apiKey,
                    profileId = profileId,
                    status = state.logStatusFilter.apiValue,
                    search = state.logSearchQuery,
                    device = state.logDeviceFilterId,
                    cursor = cursor,
                    locale = host.apiLocale(),
                )
                if (!host.isCurrentSession(profileId, sessionId) || logsQueryVersion != queryVersion) {
                    return@launch
                }
                hasLoadedMoreLogs = true
                host.uiStateFlow.update { current ->
                    val merged = (current.logs + page.entries).distinctBy(::logEntryDedupeKey)
                    val capped = merged.size >= MainViewModel.MAX_LOADED_LOGS
                    val bounded = if (capped) merged.take(MainViewModel.MAX_LOADED_LOGS) else merged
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
                if (!host.isCurrentSession(profileId, sessionId) || logsQueryVersion != queryVersion) {
                    return@launch
                }
                val msg = if (host.isEn()) {
                    "Failed to load next page: ${e.localizedMessage(true)}"
                } else {
                    "Gagal memuat halaman log berikutnya: ${e.userMessage}"
                }
                host.uiStateFlow.update { it.copy(isLoadingMoreLogs = false, logsLoadMoreError = msg) }
                host.eventsFlow.tryEmit(UiEvent.ShowSnackbar(msg))
            } catch (_: Exception) {
                if (!host.isCurrentSession(profileId, sessionId) || logsQueryVersion != queryVersion) {
                    return@launch
                }
                val msg = if (host.isEn()) {
                    "Failed to load next page. Check your connection."
                } else {
                    "Gagal memuat halaman log berikutnya. Periksa koneksi Anda."
                }
                host.uiStateFlow.update { it.copy(isLoadingMoreLogs = false, logsLoadMoreError = msg) }
            }
        }
    }

    fun logEntryDedupeKey(entry: DnsLogEntry): String =
        "${entry.timestamp}|${entry.domain}|${entry.status}|${entry.deviceId.orEmpty()}|${entry.protocol.orEmpty()}"

    companion object {
        private const val CACHE_FRESHNESS_MILLIS = 60_000L
    }
}
