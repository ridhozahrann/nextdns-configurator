package id.ridhozahrann.nextdns.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import id.ridhozahrann.nextdns.core.i18n.AppStrings
import id.ridhozahrann.nextdns.core.i18n.LocalStrings
import id.ridhozahrann.nextdns.core.util.formatLogTimestamp
import id.ridhozahrann.nextdns.data.model.AnalyticsStatusSummary
import id.ridhozahrann.nextdns.data.model.DnsLogEntry
import id.ridhozahrann.nextdns.data.model.DomainListType
import id.ridhozahrann.nextdns.data.model.LogStatusFilter
import id.ridhozahrann.nextdns.ui.components.GroupDivider
import id.ridhozahrann.nextdns.ui.components.SectionHeader
import id.ridhozahrann.nextdns.ui.components.SkeletonList
import id.ridhozahrann.nextdns.ui.components.StatusDot
import id.ridhozahrann.nextdns.ui.components.TonalGroup
import id.ridhozahrann.nextdns.ui.state.AppUiState
import java.text.NumberFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LogsScreen(
    state: AppUiState,
    onSearchChange: (String) -> Unit,
    onSelectStatus: (LogStatusFilter) -> Unit,
    onRefresh: () -> Unit,
    onLoadMore: () -> Unit,
    onQuickAddDomain: (DomainListType, String) -> Unit,
    onCopyDomain: (String) -> Unit,
) {
    val strings = LocalStrings.current
    val isEnglish = strings.isEnglish

    val activeAllowDomains = remember(state.allowlist) {
        state.allowlist.filter { it.active }.map { it.id.lowercase() }.toSet()
    }

    PullToRefreshBox(
        isRefreshing = state.isLoadingLogs && state.logs.isNotEmpty(),
        onRefresh = onRefresh,
        modifier = Modifier.fillMaxSize(),
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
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
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    LogStatusFilter.entries.forEach { filter ->
                        FilterChip(
                            selected = state.logStatusFilter == filter,
                            onClick = { onSelectStatus(filter) },
                            label = {
                                Text(
                                    text = filter.localizedLabel(isEnglish),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            },
                        )
                    }
                }
            }

            if (state.analytics.totalQueries > 0) {
                item {
                    AnalyticsSummaryGroup(analytics = state.analytics, strings = strings)
                }
            }

            when {
                state.isLoadingLogs && state.logs.isEmpty() -> {
                    item { SkeletonList(count = 4) }
                }

                state.logs.isEmpty() -> {
                    item {
                        TonalGroup {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = strings.noMatchingLogs,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Medium,
                                )
                                Text(
                                    text = strings.noMatchingLogsHint,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }

                else -> {
                    item {
                        TonalGroup {
                            state.logs.forEachIndexed { idx, entry ->
                                LogEntryRow(
                                    entry = entry,
                                    strings = strings,
                                    isAlreadyAllowed = entry.domain.lowercase() in activeAllowDomains,
                                    onQuickAllow = { onQuickAddDomain(DomainListType.ALLOWLIST, entry.domain) },
                                    onQuickBlock = { onQuickAddDomain(DomainListType.DENYLIST, entry.domain) },
                                    onCopyDomain = { onCopyDomain(entry.domain) },
                                )
                                if (idx < state.logs.lastIndex) {
                                    GroupDivider()
                                }
                            }
                        }
                    }

                    if (state.nextCursor != null) {
                        item {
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
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun AnalyticsSummaryGroup(
    analytics: AnalyticsStatusSummary,
    strings: AppStrings,
) {
    val isEnglish = strings.isEnglish
    val fmt = remember(isEnglish) {
        NumberFormat.getIntegerInstance(if (isEnglish) Locale.ENGLISH else Locale.forLanguageTag("id-ID"))
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionHeader(title = strings.querySummaryTitle)
        TonalGroup {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                MetricCol(
                    label = strings.totalQueriesLabel,
                    value = fmt.format(analytics.totalQueries),
                )
                MetricCol(
                    label = strings.blockedCountLabel,
                    value = "${fmt.format(analytics.blockedQueries)} (${analytics.blockedPercent}%)",
                    valueColor = MaterialTheme.colorScheme.error,
                )
                MetricCol(
                    label = strings.allowedNormalLabel,
                    value = fmt.format(analytics.allowedQueries + analytics.defaultQueries),
                    valueColor = Color(0xFF2E7D32),
                )
            }

            if (analytics.topBlockedDomains.isNotEmpty()) {
                GroupDivider()
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = strings.topBlockedTitle,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    analytics.topBlockedDomains.take(3).forEach { top ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = top.domain,
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = FontFamily.Monospace,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = "${fmt.format(top.queries)}×",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = FontFamily.Monospace,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricCol(
    label: String,
    value: String,
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.SemiBold,
            color = valueColor,
        )
    }
}

@Composable
private fun LogEntryRow(
    entry: DnsLogEntry,
    strings: AppStrings,
    isAlreadyAllowed: Boolean,
    onQuickAllow: () -> Unit,
    onQuickBlock: () -> Unit,
    onCopyDomain: () -> Unit,
) {
    val isEnglish = strings.isEnglish
    var menuExpanded by remember { mutableStateOf(false) }

    val (dotColor, statusText) = when {
        entry.isBlocked -> MaterialTheme.colorScheme.error to strings.logStatusBlocked
        entry.isAllowed -> Color(0xFF2E7D32) to strings.logStatusAllowed
        else -> MaterialTheme.colorScheme.outlineVariant to strings.logStatusNormal
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        StatusDot(color = dotColor)

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = entry.domain,
                style = MaterialTheme.typography.bodyMedium,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            val metaParts = listOfNotNull(
                statusText,
                formatLogTimestamp(entry.timestamp, isEnglish),
                entry.deviceName?.takeIf { it.isNotBlank() },
            )
            Text(
                text = metaParts.joinToString(" · "),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (entry.reasons.isNotEmpty()) {
                Text(
                    text = "${strings.reasonPrefix} ${entry.reasons.joinToString(", ")}",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (entry.isBlocked) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        if (entry.isBlocked && !isAlreadyAllowed) {
            FilledTonalButton(
                onClick = onQuickAllow,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
            ) {
                Text(
                    text = strings.allow,
                    style = MaterialTheme.typography.labelMedium,
                )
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
                    text = { Text(strings.allowInAllowlist) },
                    leadingIcon = { Icon(Icons.Rounded.CheckCircleOutline, contentDescription = null) },
                    onClick = {
                        menuExpanded = false
                        onQuickAllow()
                    },
                )
                DropdownMenuItem(
                    text = { Text(strings.blockInDenylist) },
                    leadingIcon = { Icon(Icons.Rounded.Block, contentDescription = null) },
                    onClick = {
                        menuExpanded = false
                        onQuickBlock()
                    },
                )
                DropdownMenuItem(
                    text = { Text(strings.copy) },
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
