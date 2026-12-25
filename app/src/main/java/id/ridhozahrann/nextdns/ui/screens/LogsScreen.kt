package id.ridhozahrann.nextdns.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import id.ridhozahrann.nextdns.core.i18n.AppStrings
import id.ridhozahrann.nextdns.core.i18n.LocalStrings
import id.ridhozahrann.nextdns.core.util.formatLogTimestamp
import id.ridhozahrann.nextdns.data.model.AnalyticsRange
import id.ridhozahrann.nextdns.data.model.DnsLogEntry
import id.ridhozahrann.nextdns.data.model.DomainListType
import id.ridhozahrann.nextdns.data.model.LiveLogRefreshInterval
import id.ridhozahrann.nextdns.data.model.LogReason
import id.ridhozahrann.nextdns.data.model.LogStatusFilter
import id.ridhozahrann.nextdns.ui.components.GroupedListRow
import id.ridhozahrann.nextdns.ui.components.ActionButton
import id.ridhozahrann.nextdns.ui.components.ActionButtonStyle
import id.ridhozahrann.nextdns.ui.components.SkeletonList
import id.ridhozahrann.nextdns.ui.components.StatusDot
import id.ridhozahrann.nextdns.ui.components.TonalGroup
import id.ridhozahrann.nextdns.ui.components.WhyBlockedSheet
import id.ridhozahrann.nextdns.ui.components.findRelatedAllowlistRule
import id.ridhozahrann.nextdns.ui.components.verticalLazyScrollbar
import id.ridhozahrann.nextdns.ui.state.AppUiState
import id.ridhozahrann.nextdns.ui.theme.NextDnsThemeTokens
import kotlinx.coroutines.delay
import java.util.Locale

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun LogsScreen(
    state: AppUiState,
    onSearchChange: (String) -> Unit,
    onSelectStatus: (LogStatusFilter) -> Unit,
    onRefresh: () -> Unit,
    onLoadMore: () -> Unit,
    onQuickAddDomain: (DomainListType, String) -> Unit,
    onCopyDomain: (String) -> Unit,
    onToggleDetailedAnalytics: () -> Unit = {},
    onSelectAnalyticsRange: (AnalyticsRange) -> Unit = {},
    onSelectDeviceFilter: (deviceId: String?, deviceLabel: String?) -> Unit = { _, _ -> },
    onSelectReasonFilter: (LogReason?) -> Unit = {},
    onClearFilters: () -> Unit = {},
    listState: LazyListState = rememberLazyListState(),
    onSelectLiveLogInterval: (LiveLogRefreshInterval) -> Unit = {},
    onSilentRefresh: () -> Unit = {},
    onEnableLogs: () -> Unit = {},
    onRetryDetailedAnalytics: () -> Unit = {},
    onViewAllowlistRule: (String) -> Unit = {},
) {
    val strings = LocalStrings.current
    val isEnglish = strings.isEnglish
    val semantic = NextDnsThemeTokens.semantic
    val canEdit = state.activeProfile?.canEditSettings != false
    var liveMode by rememberSaveable { mutableStateOf(false) }
    var inspectedLogEntry by remember(state.activeProfile?.id) { mutableStateOf<DnsLogEntry?>(null) }
    val lifecycleOwner = LocalLifecycleOwner.current
    val focusManager = LocalFocusManager.current
    val searchQuery = state.logSearchQuery.trim()
    val hasStatusFilter = state.logStatusFilter != LogStatusFilter.ALL
    val analytics = if (state.logDeviceFilterId == null) state.analytics else state.deviceAnalytics
    val awaitingFirstPage = state.activeProfile != null && state.lastLogsLoadedAtMillis == null &&
        state.logsLoadError == null && state.logs.isEmpty()

    val activeAllowDomains = remember(state.allowlist) {
        state.allowlist.filter { it.active }.map { it.id.lowercase(Locale.ROOT) }.toSet()
    }
    val allowlistByDomain = remember(state.allowlist) {
        state.allowlist.associateBy { it.id.lowercase(Locale.ROOT) }
    }

    val displayedLogs = remember(state.logs, state.logReasonFilter) {
        val reason = state.logReasonFilter ?: return@remember state.logs
        state.logs.filter { entry ->
            entry.effectiveReasonDetails().any { detail ->
                detail.id.equals(reason.id, ignoreCase = true) ||
                    detail.name.equals(reason.name, ignoreCase = true)
            }
        }
    }

    val displayedLogEntriesWithKeys = remember(displayedLogs) {
        val seenCounts = HashMap<String, Int>(displayedLogs.size)
        displayedLogs.map { entry ->
            val baseKey = "${entry.timestamp.orEmpty()}|${entry.domain}|${entry.status}|${entry.clientIp.orEmpty()}"
            val occ = (seenCounts[baseKey] ?: 0) + 1
            seenCounts[baseKey] = occ
            entry to "$baseKey#$occ"
        }
    }

    LaunchedEffect(liveMode, state.liveLogRefreshInterval, state.activeProfile?.id, lifecycleOwner) {
        if (liveMode) {
            lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
                while (true) {
                    delay(state.liveLogRefreshInterval.intervalMillis)
                    onSilentRefresh()
                }
            }
        }
    }

    val filterKey = arrayListOf(state.logStatusFilter.name, state.logDeviceFilterId,
        state.logReasonFilter?.id, state.logReasonFilter?.name, state.logSearchQuery)
    var previousFilterKey by rememberSaveable { mutableStateOf(filterKey) }
    LaunchedEffect(filterKey) {
        if (filterKey != previousFilterKey) {
            previousFilterKey = filterKey
            listState.scrollToItem(0)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        PullToRefreshBox(
            isRefreshing = state.isLoadingLogs && state.logs.isNotEmpty(),
            onRefresh = onRefresh,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .verticalLazyScrollbar(listState, draggable = true),
                contentPadding = PaddingValues(
                    horizontal = NextDnsThemeTokens.screenHorizontal,
                    vertical = NextDnsThemeTokens.screenVertical,
                ),
                verticalArrangement = Arrangement.Top,
            ) {

            if (state.hasLoadedProfileData && !state.settings.valueFor("logs.enabled", fallback = true)) {
                item(key = "logs_disabled_banner") {
                    TonalGroup(modifier = Modifier.padding(bottom = 12.dp)) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.WarningAmber,
                                    contentDescription = null,
                                    tint = semantic.warning,
                                )
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = strings.logsDisabledTitle,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    Text(
                                        text = strings.logsDisabledSubtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            ActionButton(
                                text = strings.enableLogsAction,
                                onClick = onEnableLogs,
                                enabled = canEdit,
                                modifier = Modifier.fillMaxWidth(),
                                leadingIcon = Icons.Rounded.CheckCircleOutline,
                            )
                        }
                    }
                }
            }

            if (searchQuery.isEmpty() && (!liveMode || state.isDetailedAnalyticsExpanded) &&
                ((analytics?.totalQueries ?: 0L) > 0L || state.isDetailedAnalyticsExpanded)
            ) {
                item(key = "analytics_summary") {
                    Box(modifier = Modifier.padding(bottom = 14.dp)) {
                        AnalyticsSummaryGroup(
                            analytics = analytics,
                            lastLoadedAtMillis = if (state.logDeviceFilterId == null) state.analyticsLoadedAtMillis
                            else state.deviceAnalyticsLoadedAtMillis,
                            isExpanded = state.isDetailedAnalyticsExpanded,
                            range = state.analyticsRange,
                            detailed = state.detailedAnalytics,
                            isLoadingDetailed = state.isLoadingDetailedAnalytics,
                            hasLoadedDetailed = state.hasLoadedDetailedAnalytics,
                            detailedError = state.detailedAnalyticsError,
                            activeDeviceId = state.logDeviceFilterId,
                            activeReasonId = state.logReasonFilter?.id,
                            activeAllowDomains = activeAllowDomains,
                            canEdit = canEdit,
                            strings = strings,
                            onToggleExpanded = onToggleDetailedAnalytics,
                            onSelectRange = onSelectAnalyticsRange,
                            onSelectReason = onSelectReasonFilter,
                            onSelectDevice = onSelectDeviceFilter,
                            onRetryDetailed = onRetryDetailedAnalytics,
                            onSearchDomain = onSearchChange,
                            onAllowTopDomain = { domain ->
                                onQuickAddDomain(DomainListType.ALLOWLIST, domain)
                            },
                            onCopyTopDomain = onCopyDomain,
                        )
                    }
                }
            }

            state.logReasonFilter?.takeIf { searchQuery.isEmpty() }?.let { activeReason ->
                item(key = "top_domains_by_reason") {
                    Box(modifier = Modifier.padding(bottom = 14.dp)) {
                        TopDomainsByReasonGroup(
                            reason = activeReason,
                            domains = state.topDomainsByReason,
                            isLoading = state.isLoadingTopDomainsByReason,
                            activeAllowDomains = activeAllowDomains,
                            canEdit = canEdit,
                            strings = strings,
                            onAllowDomain = { domain ->
                                onQuickAddDomain(DomainListType.ALLOWLIST, domain)
                            },
                            onCopyDomain = onCopyDomain,
                        )
                    }
                }
            }

            if (state.logReasonFilter != null && displayedLogs.isNotEmpty()) {
                item(key = "reason_filter_loaded_hint") {
                    Text(
                        text = String.format(
                            Locale.ROOT,
                            strings.reasonFilterLoadedHintFormat,
                            state.logs.size,
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 8.dp),
                    )
                }
            }

            state.logsLoadError?.let { error ->
                item(key = "logs_load_error") {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(error, style = MaterialTheme.typography.bodySmall)
                                if (state.logs.isNotEmpty()) {
                                    Text(strings.showingLastLoadedLogs, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                            TextButton(onClick = onRefresh) { Text(strings.retryAction) }
                        }
                    }
                }
            }

            when {
                (state.isLoadingLogs || awaitingFirstPage) && state.logs.isEmpty() -> {
                    item(key = "logs_skeleton") { SkeletonList(count = 4) }
                }

                displayedLogs.isEmpty() && state.logsLoadError != null -> Unit

                displayedLogs.isEmpty() -> {
                    item(key = "logs_empty") {
                        TonalGroup(modifier = Modifier.padding(bottom = 12.dp)) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = if (searchQuery.isEmpty()) {
                                        strings.noMatchingLogs
                                    } else {
                                        String.format(Locale.ROOT, strings.noLogsForDomainFormat, searchQuery)
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Medium,
                                )
                                Text(
                                    text = when {
                                        state.logReasonFilter != null -> strings.noLogsForReasonHint
                                        searchQuery.isNotEmpty() -> strings.noLogsForDomainHint
                                        else -> strings.noMatchingLogsHint
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                if (state.logReasonFilter != null) {
                                    Text(
                                        text = String.format(
                                            Locale.ROOT,
                                            strings.reasonFilterLoadedHintFormat,
                                            state.logs.size,
                                        ),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                val hasAnyFilter = hasStatusFilter || searchQuery.isNotEmpty() ||
                                    state.logDeviceFilterId != null ||
                                    state.logReasonFilter != null
                                when {
                                    searchQuery.isNotEmpty() && hasStatusFilter && state.logReasonFilter == null -> {
                                        ActionButton(
                                            text = strings.showAllLogStatuses,
                                            onClick = { onSelectStatus(LogStatusFilter.ALL) },
                                            style = ActionButtonStyle.TONAL,
                                        )
                                    }
                                    hasAnyFilter -> ActionButton(
                                        text = strings.clearFiltersAction,
                                        onClick = onClearFilters,
                                        style = ActionButtonStyle.TONAL,
                                    )
                                    else -> ActionButton(
                                        text = strings.refresh,
                                        onClick = onRefresh,
                                        style = ActionButtonStyle.TONAL,
                                    )
                                }
                            }
                        }
                    }
                }

                else -> {
                    // Render each log row as an individual LazyColumn item with grouped tonal corners
                    // so recycling and scrollbar geometry stay silky smooth even with hundreds of logs.
                    itemsIndexed(
                        items = displayedLogEntriesWithKeys,
                        key = { _, (_, stableKey) -> stableKey },
                        contentType = { _, _ -> "log_entry" },
                    ) { idx, (entry, _) ->
                        val isLast = idx == displayedLogEntriesWithKeys.lastIndex
                        GroupedListRow(
                            index = idx,
                            count = displayedLogEntriesWithKeys.size,
                            modifier = Modifier
                                .animateItem()
                                .padding(bottom = if (isLast) 12.dp else 0.dp),
                        ) {
                            LogEntryRow(
                                entry = entry,
                                strings = strings,
                                isAlreadyAllowed = entry.domain.trim().trimEnd('.').lowercase(Locale.ROOT) in activeAllowDomains,
                                canEdit = canEdit,
                                onInspectEntry = {
                                    focusManager.clearFocus()
                                    inspectedLogEntry = entry
                                },
                                onQuickAllow = { onQuickAddDomain(DomainListType.ALLOWLIST, entry.domain) },
                                onQuickBlock = { onQuickAddDomain(DomainListType.DENYLIST, entry.domain) },
                                onViewAllowlistRule = findRelatedAllowlistRule(entry, allowlistByDomain)?.let { rule ->
                                    {
                                        focusManager.clearFocus()
                                        onViewAllowlistRule(rule.id)
                                    }
                                },
                                onCopyDomain = { onCopyDomain(entry.domain) },
                                onSelectDevice = { devId, devName ->
                                    onSelectDeviceFilter(devId, devName)
                                },
                            )
                        }
                    }
                }
            }

            if (state.logsLoadMoreError != null && state.nextCursor != null) {
                item(key = "logs_load_more_error") {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f),
                        contentColor = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = state.logsLoadMoreError,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(
                                onClick = onLoadMore,
                                enabled = !state.isLoadingMoreLogs,
                            ) {
                                Text(strings.retryAction)
                            }
                        }
                    }
                }
            } else if (state.nextCursor != null && !(state.isLoadingLogs && state.logs.isEmpty())) {
                item(key = "logs_load_more") {
                    OutlinedButton(
                        onClick = onLoadMore,
                        enabled = !state.isLoadingMoreLogs,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        if (state.isLoadingMoreLogs) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                            )
                        } else {
                            Text(strings.loadMore)
                        }
                    }
                }
            } else if (state.logsCapReached) {
                item(key = "logs_cap_reached") {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = strings.logsCapReachedNotice,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        )
                    }
                }
            }

            item(key = "logs_bottom_spacer") {
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
        }

        // One UI-style ergonomic bottom dock placing filters and search in the thumb zone.
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 0.dp,
            modifier = Modifier
                .fillMaxWidth()
                .imePadding(),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                HorizontalDivider(
                    thickness = 0.5.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(
                        alpha = if (NextDnsThemeTokens.isAmoled) 0.5f else 0.35f,
                    ),
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            horizontal = NextDnsThemeTokens.screenHorizontal,
                            vertical = 8.dp,
                        ),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (state.logDeviceFilterId != null || state.logReasonFilter != null) {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            state.logDeviceFilterId?.let {
                                InputChip(
                                    selected = true,
                                    onClick = { onSelectDeviceFilter(null, null) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Rounded.Devices,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = "${strings.filterDevicePrefix}: ${state.logDeviceFilterLabel ?: it}",
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    },
                                    trailingIcon = {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = strings.clearLogDeviceFilter,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    },
                                )
                            }
                            state.logReasonFilter?.let { reason ->
                                InputChip(
                                    selected = true,
                                    onClick = { onSelectReasonFilter(null) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Rounded.FilterList,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = "${strings.filterReasonPrefix}: ${reason.name}",
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    },
                                    trailingIcon = {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = strings.clearLogReasonFilter,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    },
                                )
                            }
                            TextButton(onClick = onClearFilters) {
                                Text(strings.clearFiltersAction)
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        LogStatusFilter.entries.forEach { filter ->
                            FilterChip(
                                selected = state.logStatusFilter == filter,
                                onClick = { onSelectStatus(filter) },
                                label = { Text(filter.localizedLabel(isEnglish)) },
                            )
                        }
                        FilterChip(
                            selected = liveMode,
                            onClick = { liveMode = !liveMode },
                            modifier = Modifier.semantics {
                                stateDescription = if (liveMode) {
                                    "${strings.liveLogToggle} ${state.liveLogRefreshInterval.localizedLabel(isEnglish)}"
                                } else {
                                    if (isEnglish) "Off" else "Nonaktif"
                                }
                            },
                            leadingIcon = {
                                StatusDot(
                                    color = if (liveMode) {
                                        semantic.success
                                    } else {
                                        MaterialTheme.colorScheme.outlineVariant
                                    },
                                )
                            },
                            label = {
                                Text(
                                    text = strings.liveLogToggle,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            },
                        )
                        if (liveMode) {
                            var intervalMenuExpanded by remember { mutableStateOf(false) }
                            Box {
                                FilterChip(
                                    selected = false,
                                    onClick = { intervalMenuExpanded = true },
                                    label = {
                                        Text(
                                            text = state.liveLogRefreshInterval.localizedLabel(isEnglish),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    },
                                    trailingIcon = {
                                        Icon(
                                            imageVector = Icons.Rounded.ArrowDropDown,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    },
                                )
                                DropdownMenu(
                                    expanded = intervalMenuExpanded,
                                    onDismissRequest = { intervalMenuExpanded = false },
                                ) {
                                    LiveLogRefreshInterval.entries.forEach { option ->
                                        DropdownMenuItem(
                                            text = { Text(option.localizedLabel(isEnglish)) },
                                            onClick = {
                                                intervalMenuExpanded = false
                                                onSelectLiveLogInterval(option)
                                            },
                                        )
                                    }
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = state.logSearchQuery,
                        onValueChange = onSearchChange,
                        placeholder = { Text(strings.searchLogsPlaceholder) },
                        leadingIcon = {
                            Icon(imageVector = Icons.Rounded.Search, contentDescription = null)
                        },
                        trailingIcon = {
                            if (state.logSearchQuery.isNotEmpty()) {
                                IconButton(onClick = { onSearchChange("") }) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = strings.clearSearchDesc,
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }

    inspectedLogEntry?.let { entry ->
        WhyBlockedSheet(
            entry = entry,
            catalog = state.catalog,
            allowlist = state.allowlist,
            canEdit = canEdit,
            onAllowDomain = { domain ->
                onQuickAddDomain(DomainListType.ALLOWLIST, domain)
            },
            onBlockDomain = { domain ->
                onQuickAddDomain(DomainListType.DENYLIST, domain)
            },
            onCopyDomain = onCopyDomain,
            onFilterByReason = { reason ->
                inspectedLogEntry = null
                onSelectReasonFilter(reason)
            },
            onDismiss = { inspectedLogEntry = null },
            onViewAllowlistRule = onViewAllowlistRule,
        )
    }
}

@Composable
private fun LogEntryRow(
    entry: DnsLogEntry,
    strings: AppStrings,
    isAlreadyAllowed: Boolean,
    canEdit: Boolean = true,
    onInspectEntry: () -> Unit,
    onQuickAllow: () -> Unit,
    onQuickBlock: () -> Unit,
    onViewAllowlistRule: (() -> Unit)?,
    onCopyDomain: () -> Unit,
    onSelectDevice: (deviceId: String, deviceName: String?) -> Unit,
) {
    val isEnglish = strings.isEnglish
    var menuExpanded by remember { mutableStateOf(false) }

    val semantic = NextDnsThemeTokens.semantic
    val (dotColor, statusText) = when {
        entry.isBlocked -> MaterialTheme.colorScheme.error to strings.logStatusBlocked
        entry.isAllowed -> semantic.success to strings.logStatusAllowed
        entry.isError -> semantic.warning to strings.logStatusError
        entry.isRewritten -> MaterialTheme.colorScheme.tertiary to strings.logStatusRewritten
        entry.isRelayed -> MaterialTheme.colorScheme.primary to strings.logStatusRelayed
        else -> MaterialTheme.colorScheme.outlineVariant to strings.logStatusNormal
    }

    val firstReason = remember(entry) { entry.effectiveReasonDetails().firstOrNull()?.name }
    val timeAndDevice = listOfNotNull(
        formatLogTimestamp(entry.timestamp, isEnglish),
        entry.deviceName?.takeIf { it.isNotBlank() },
    ).joinToString(" · ")

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .clickable(
                    onClickLabel = if (entry.isBlocked) strings.whyBlockedMenuTitle else strings.queryDetailsMenuTitle,
                    onClick = onInspectEntry,
                )
                .padding(start = 12.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Swiss precision leading status rail for instant peripheral scanning while scrolling.
            Box(
                modifier = Modifier
                    .size(width = 3.dp, height = 34.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(dotColor.copy(alpha = if (entry.isBlocked || entry.isAllowed || entry.isError) 0.9f else 0.45f)),
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = entry.domain,
                    style = MaterialTheme.typography.bodyMedium,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Medium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = dotColor.copy(alpha = 0.14f),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            StatusDot(color = dotColor, modifier = Modifier.size(6.dp))
                            Text(
                                text = statusText,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Medium,
                                color = dotColor,
                                maxLines = 1,
                            )
                        }
                    }
                    if (timeAndDevice.isNotEmpty()) {
                        Text(
                            text = timeAndDevice,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFeatureSettings = NextDnsThemeTokens.tabularNumbersFeature,
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                    }
                }
                if (!firstReason.isNullOrBlank()) {
                    Text(
                        text = firstReason,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        Box {
            IconButton(onClick = { menuExpanded = true }) {
                Icon(
                    imageVector = Icons.Rounded.MoreVert,
                    contentDescription = strings.quickActionsDesc,
                )
            }
            DropdownMenu(
                expanded = menuExpanded,
                onDismissRequest = { menuExpanded = false },
            ) {
                DropdownMenuItem(
                    text = {
                        Text(
                            if (entry.isBlocked) {
                                strings.whyBlockedMenuTitle
                            } else {
                                strings.queryDetailsMenuTitle
                            },
                        )
                    },
                    leadingIcon = { Icon(Icons.AutoMirrored.Rounded.HelpOutline, contentDescription = null) },
                    onClick = {
                        menuExpanded = false
                        onInspectEntry()
                    },
                )
                if (!isAlreadyAllowed || onViewAllowlistRule == null) {
                    DropdownMenuItem(
                        text = { Text(strings.allowInAllowlist) },
                        leadingIcon = { Icon(Icons.Rounded.CheckCircleOutline, contentDescription = null) },
                        enabled = canEdit && !isAlreadyAllowed,
                        onClick = {
                            menuExpanded = false
                            onQuickAllow()
                        },
                    )
                }
                if (onViewAllowlistRule != null) {
                    DropdownMenuItem(
                        text = { Text(strings.viewInAllowlistAction) },
                        onClick = {
                            menuExpanded = false
                            onViewAllowlistRule()
                        },
                    )
                }
                DropdownMenuItem(
                    text = { Text(strings.blockInDenylist) },
                    leadingIcon = { Icon(Icons.Rounded.Block, contentDescription = null) },
                    enabled = canEdit,
                    onClick = {
                        menuExpanded = false
                        onQuickBlock()
                    },
                )
                if (!entry.deviceId.isNullOrBlank()) {
                    DropdownMenuItem(
                        text = { Text(strings.filterByDeviceAction) },
                        leadingIcon = { Icon(Icons.Rounded.Devices, contentDescription = null) },
                        onClick = {
                            menuExpanded = false
                            onSelectDevice(entry.deviceId, entry.deviceName)
                        },
                    )
                }
                DropdownMenuItem(
                    text = { Text(strings.copyLogDomain) },
                    leadingIcon = { Icon(Icons.Rounded.ContentCopy, contentDescription = null) },
                    onClick = {
                        menuExpanded = false
                        onCopyDomain()
                    },
                )
            }
        }
    }
}
