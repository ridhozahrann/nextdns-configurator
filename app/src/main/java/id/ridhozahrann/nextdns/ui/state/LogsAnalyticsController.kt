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
    private var homeAnalyticsJob: Job? = null
    private var logsLoadJob: Job? = null
    private var loadMoreLogsJob: Job? = null
    private var detailedAnalyticsJob: Job? = null
    private var reasonDomainsJob: Job? = null

    fun currentQueryVersion(): Long = logsQueryVersion

    fun bumpQueryVersion() {
        logsQueryVersion++
    }

    fun cancelHomeAnalyticsJob() {
        homeAnalyticsJob?.cancel()
    }

    fun cancelJobs() {
        homeAnalyticsJob?.cancel()
        logsLoadJob?.cancel()
        loadMoreLogsJob?.cancel()
        detailedAnalyticsJob?.cancel()
        reasonDomainsJob?.cancel()
    }

    fun setLogStatusFilter(filter: LogStatusFilter) {
        val clearReason = filter != LogStatusFilter.BLOCKED && filter != LogStatusFilter.ALL
        host.uiStateFlow.update {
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
        host.uiStateFlow.update { it.copy(logSearchQuery = query, logsLoadMoreError = null) }
        host.debouncer.run("logs:search") {
            reloadLogs()
        }
    }

    fun setLogDeviceFilter(deviceId: String?, deviceLabel: String? = null) {
        val normalizedId = deviceId?.trim()?.takeIf { it.isNotEmpty() }
        val normalizedLabel = deviceLabel?.trim()?.takeIf { it.isNotEmpty() } ?: normalizedId
        if (host.uiStateFlow.value.logDeviceFilterId == normalizedId) return
        host.uiStateFlow.update {
            it.copy(
                logDeviceFilterId = normalizedId,
                logDeviceFilterLabel = if (normalizedId != null) normalizedLabel else null,
            )
        }
        reloadLogs()
        if (host.uiStateFlow.value.isDetailedAnalyticsExpanded) {
            loadDetailedAnalytics()
        }
        host.uiStateFlow.value.logReasonFilter?.let { loadTopDomainsForReason(it) }
    }

    fun setLogReasonFilter(reason: LogReason?) {
        val prevStatus = host.uiStateFlow.value.logStatusFilter
        val nextStatus = if (reason != null && prevStatus != LogStatusFilter.BLOCKED) {
            LogStatusFilter.BLOCKED
        } else {
            prevStatus
        }
        host.uiStateFlow.update {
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
        val hadDevice = host.uiStateFlow.value.logDeviceFilterId != null
        host.uiStateFlow.update {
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
        if (hadDevice && host.uiStateFlow.value.isDetailedAnalyticsExpanded) {
            loadDetailedAnalytics()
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
        }
    }

    fun setHomeQueryRange(range: HomeQueryRange) {
        val alreadySelected = host.uiStateFlow.value.homeQueryRange == range
        host.prefsStore.homeQueryRangeId = range.id
        if (alreadySelected && !host.uiStateFlow.value.isLoadingHomeAnalytics) return
        host.uiStateFlow.update { it.copy(homeQueryRange = range) }

        val apiKey = host.currentApiKey() ?: return
        val profileId = host.uiStateFlow.value.activeProfile?.id ?: return
        val sessionId = host.currentProfileSessionId()
        val locale = host.apiLocale()
        val device = host.uiStateFlow.value.logDeviceFilterId
        val from = range.resolveApiFrom(Instant.ofEpochMilli(host.clockMillis()))

        homeAnalyticsJob?.cancel()
        homeAnalyticsJob = host.scope.launch {
            host.uiStateFlow.update { it.copy(isLoadingHomeAnalytics = true) }
            try {
                val summary = host.repository.getAnalyticsSummary(
                    apiKey = apiKey,
                    profileId = profileId,
                    from = from,
                    device = device,
                    locale = locale,
                )
                if (!host.isCurrentSession(profileId, sessionId) || host.uiStateFlow.value.homeQueryRange != range) {
                    return@launch
                }
                host.uiStateFlow.update {
                    it.copy(
                        analytics = summary,
                        isLoadingHomeAnalytics = false,
                        lastLoadedAtMillis = host.clockMillis(),
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: NextDnsException) {
                if (!host.isCurrentSession(profileId, sessionId)) return@launch
                host.uiStateFlow.update { it.copy(isLoadingHomeAnalytics = false) }
                host.eventsFlow.tryEmit(
                    UiEvent.ShowSnackbar(
                        if (host.isEn()) {
                            "Failed to load query stats: ${e.localizedMessage(true)}"
                        } else {
                            "Gagal memuat statistik kueri: ${e.userMessage}"
                        },
                    ),
                )
            } catch (_: Exception) {
                if (!host.isCurrentSession(profileId, sessionId)) return@launch
                host.uiStateFlow.update { it.copy(isLoadingHomeAnalytics = false) }
                host.eventsFlow.tryEmit(
                    UiEvent.ShowSnackbar(
                        if (host.isEn()) {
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
        if (host.uiStateFlow.value.analyticsRange == range && host.uiStateFlow.value.hasLoadedDetailedAnalytics) {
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
                if (!host.isCurrentSession(profileId, sessionId)) return@launch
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
                if (!host.isCurrentSession(profileId, sessionId)) return@launch
                host.uiStateFlow.update {
                    it.copy(
                        isLoadingDetailedAnalytics = false,
                        detailedAnalyticsError = e.localizedMessage(host.isEn()),
                    )
                }
            } catch (_: Exception) {
                if (!host.isCurrentSession(profileId, sessionId)) return@launch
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
        reasonDomainsJob?.cancel()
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
                if (!host.isCurrentSession(profileId, sessionId)) return@launch
                host.uiStateFlow.update {
                    it.copy(
                        isLoadingTopDomainsByReason = false,
                        topDomainsByReason = domains,
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                if (!host.isCurrentSession(profileId, sessionId)) return@launch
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
        logsQueryVersion++
        logsLoadJob?.cancel()
        loadMoreLogsJob?.cancel()
        detailedAnalyticsJob?.cancel()
        reasonDomainsJob?.cancel()
        host.cancelTroubleshooterJobs()
        host.markSaving()

        host.launchProfileMutation {
            try {
                host.repository.clearLogs(apiKey, profileId)
                if (!host.isCurrentSession(profileId, sessionId)) return@launchProfileMutation
                host.uiStateFlow.update {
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

    fun reloadLogs(
        refreshDetailedAnalytics: Boolean = false,
        silent: Boolean = false,
    ) {
        val apiKey = host.currentApiKey() ?: return
        val profileId = host.uiStateFlow.value.activeProfile?.id ?: return
        val sessionId = host.currentProfileSessionId()
        val queryVersion = ++logsQueryVersion
        val locale = host.apiLocale()
        logsLoadJob?.cancel()
        loadMoreLogsJob?.cancel()
        logsLoadJob = host.scope.launch {
            if (!silent) {
                host.uiStateFlow.update {
                    it.copy(
                        isLoadingLogs = true,
                        isLoadingMoreLogs = false,
                        logsLoadMoreError = null,
                        logsCapReached = false,
                    )
                }
            }
            try {
                val state = host.uiStateFlow.value
                val homeRange = state.homeQueryRange
                val homeAnalyticsFrom = homeRange.resolveApiFrom(Instant.ofEpochMilli(host.clockMillis()))
                val page = host.repository.getLogs(
                    apiKey = apiKey,
                    profileId = profileId,
                    status = state.logStatusFilter.apiValue,
                    search = state.logSearchQuery,
                    device = state.logDeviceFilterId,
                    locale = locale,
                )
                val analytics = runCatchingCancellable {
                    host.repository.getAnalyticsSummary(
                        apiKey = apiKey,
                        profileId = profileId,
                        from = homeAnalyticsFrom,
                        device = state.logDeviceFilterId,
                        locale = locale,
                    )
                }.getOrDefault(host.uiStateFlow.value.analytics)

                if (!host.isCurrentSession(profileId, sessionId) || logsQueryVersion != queryVersion) {
                    return@launch
                }

                val deduped = page.entries.distinctBy(::logEntryDedupeKey).take(MainViewModel.MAX_LOADED_LOGS)
                val capped = deduped.size >= MainViewModel.MAX_LOADED_LOGS && page.nextCursor != null
                host.uiStateFlow.update {
                    it.copy(
                        isLoadingLogs = false,
                        logs = deduped,
                        nextCursor = if (capped) null else page.nextCursor,
                        logsCapReached = capped,
                        logsLoadMoreError = null,
                        analytics = if (it.homeQueryRange == homeRange) analytics else it.analytics,
                    )
                }
                if (refreshDetailedAnalytics && host.uiStateFlow.value.isDetailedAnalyticsExpanded) {
                    loadDetailedAnalytics()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: NextDnsException) {
                if (!host.isCurrentSession(profileId, sessionId) || logsQueryVersion != queryVersion) {
                    return@launch
                }
                host.uiStateFlow.update { it.copy(isLoadingLogs = false) }
                if (!silent) {
                    host.eventsFlow.tryEmit(
                        UiEvent.ShowSnackbar(
                            if (host.isEn()) "Failed to load logs: ${e.localizedMessage(true)}" else "Gagal memuat log: ${e.userMessage}",
                        ),
                    )
                }
            } catch (_: Exception) {
                if (!host.isCurrentSession(profileId, sessionId) || logsQueryVersion != queryVersion) {
                    return@launch
                }
                host.uiStateFlow.update { it.copy(isLoadingLogs = false) }
                if (!silent) {
                    host.eventsFlow.tryEmit(
                        UiEvent.ShowSnackbar(
                            if (host.isEn()) "Failed to load DNS query logs" else "Gagal memuat log kueri DNS",
                        ),
                    )
                }
            }
        }
    }

    fun loadMoreLogs() {
        val state = host.uiStateFlow.value
        val cursor = state.nextCursor ?: return
        if (state.isLoadingMoreLogs || state.isLoadingLogs || state.logsCapReached) return
        val apiKey = host.currentApiKey() ?: return
        val profileId = state.activeProfile?.id ?: return
        val sessionId = host.currentProfileSessionId()
        val queryVersion = logsQueryVersion

        loadMoreLogsJob?.cancel()
        loadMoreLogsJob = host.scope.launch {
            host.uiStateFlow.update { it.copy(isLoadingMoreLogs = true, logsLoadMoreError = null) }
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
}
