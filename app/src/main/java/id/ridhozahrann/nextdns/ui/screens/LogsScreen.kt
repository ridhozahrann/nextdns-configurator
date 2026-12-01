package id.ridhozahrann.nextdns.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FilterAlt
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import id.ridhozahrann.nextdns.core.util.formatCompactCount
import id.ridhozahrann.nextdns.core.util.formatLogTimestamp
import id.ridhozahrann.nextdns.data.model.AnalyticsRange
import id.ridhozahrann.nextdns.data.model.AnalyticsStatusSummary
import id.ridhozahrann.nextdns.data.model.DetailedAnalytics
import id.ridhozahrann.nextdns.data.model.DnsLogEntry
import id.ridhozahrann.nextdns.data.model.DomainListType
import id.ridhozahrann.nextdns.data.model.LogReason
import id.ridhozahrann.nextdns.data.model.LogStatusFilter
import id.ridhozahrann.nextdns.data.model.TimeSeriesBucket
import id.ridhozahrann.nextdns.data.model.TopDomainStat
import id.ridhozahrann.nextdns.ui.components.SkeletonList
import id.ridhozahrann.nextdns.ui.components.verticalLazyScrollbar
import id.ridhozahrann.nextdns.ui.state.AppUiState
import java.util.Locale

private const val FREE_TIER_MONTHLY_QUOTA = 300_000L

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun LogsScreen(
    state: AppUiState,
    onSelectStatusFilter: (LogStatusFilter) -> Unit,
    onSearchChange: (String) -> Unit,
    onSelectDeviceFilter: (deviceId: String?, deviceName: String?) -> Unit,
    onSelectReasonFilter: (LogReason?) -> Unit,
    onToggleDetailedAnalytics: () -> Unit,
    onSelectAnalyticsRange: (AnalyticsRange) -> Unit,
    onRefresh: () -> Unit,
    onLoadMore: () -> Unit,
    onQuickAddDomain: (DomainListType, String) -> Unit,
) {
    val listState = rememberLazyListState()

    LaunchedEffect(state.logStatusFilter, state.selectedLogDeviceId, state.selectedLogReason) {
        listState.scrollToItem(0)
    }

    val displayedLogs = remember(state.logs, state.selectedLogReason) {
        val reason = state.selectedLogReason
        if (reason == null) state.logs
        else state.logs.filter { it.matchesReason(reason) }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedTextField(
                value = state.logSearchQuery,
                onValueChange = onSearchChange,
                placeholder = { Text("Cari domain di log DNS...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (state.logSearchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchChange("") }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Bersihkan")
                        }
                    }
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                LogStatusFilter.entries.forEach { filter ->
                    FilterChip(
                        selected = state.logStatusFilter == filter,
                        onClick = { onSelectStatusFilter(filter) },
                        label = { Text(filter.label) },
                    )
                }
            }

            // Active Reason / Device Filter Chips (Feature #7)
            if (state.selectedLogReason != null || state.selectedLogDeviceId != null) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    state.selectedLogReason?.let { reason ->
                        InputChip(
                            selected = true,
                            onClick = { onSelectReasonFilter(null) },
                            label = {
                                Text(
                                    text = "Alasan: ${reason.name}",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.FilterAlt,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                            },
                            trailingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Hapus filter alasan",
                                    modifier = Modifier.size(16.dp),
                                )
                            },
                        )
                    }
                    state.selectedLogDeviceId?.let {
                        InputChip(
                            selected = true,
                            onClick = { onSelectDeviceFilter(null, null) },
                            label = {
                                Text(
                                    text = "Perangkat: ${state.selectedLogDeviceName ?: it}",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Devices,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                            },
                            trailingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Hapus filter perangkat",
                                    modifier = Modifier.size(16.dp),
                                )
                            },
                        )
                    }
                }
            }
        }

        if (state.isLoadingLogs && state.logs.isEmpty()) {
            SkeletonList(count = 4)
            return@Column
        }

        PullToRefreshBox(
            isRefreshing = state.isLoadingLogs,
            onRefresh = onRefresh,
            modifier = Modifier.fillMaxSize(),
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .verticalLazyScrollbar(listState),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                item(key = "analytics_summary") {
                    AnalyticsSummaryCard(
                        summary = state.analytics,
                        range = state.analyticsRange,
                        detailed = state.detailedAnalytics,
                        isExpanded = state.isDetailedAnalyticsExpanded,
                        isLoadingDetailed = state.isLoadingDetailedAnalytics,
                        selectedDeviceId = state.selectedLogDeviceId,
                        selectedReason = state.selectedLogReason,
                        onToggleExpanded = onToggleDetailedAnalytics,
                        onSelectRange = onSelectAnalyticsRange,
                        onSelectReason = onSelectReasonFilter,
                        onSelectDevice = onSelectDeviceFilter,
                    )
                }

                if (state.selectedLogReason != null && state.reasonTopDomains.isNotEmpty()) {
                    item(key = "reason_top_domains") {
                        ReasonTopDomainsCard(
                            reason = state.selectedLogReason,
                            domains = state.reasonTopDomains,
                            onQuickAllow = { domain ->
                                onQuickAddDomain(DomainListType.ALLOWLIST, domain)
                            },
                            onClearReason = { onSelectReasonFilter(null) },
                        )
                    }
                }

                if (displayedLogs.isEmpty()) {
                    item(key = "empty_logs") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 32.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = if (state.selectedLogReason != null && state.logs.isNotEmpty()) {
                                        "Belum ada entri di halaman ini untuk alasan \"${state.selectedLogReason.name}\""
                                    } else {
                                        "Belum ada log yang cocok"
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                )
                                Text(
                                    text = if (state.selectedLogReason != null && !state.nextCursor.isNullOrBlank()) {
                                        "Ketuk \"Muat Lebih Banyak\" untuk mengecek halaman log lebih lama atau cek kartu domain teratas di atas."
                                    } else {
                                        "Pastikan pencatatan log aktif di Setelan atau ubah filter pencarian."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                if (state.selectedLogReason != null || state.selectedLogDeviceId != null) {
                                    TextButton(
                                        onClick = {
                                            onSelectReasonFilter(null)
                                            onSelectDeviceFilter(null, null)
                                        },
                                    ) {
                                        Text("Reset Filter Alasan & Perangkat")
                                    }
                                }
                            }
                        }
                    }
                } else {
                    items(displayedLogs.size, key = { idx ->
                        val entry = displayedLogs[idx]
                        "${idx}_${entry.domain}_${entry.timestamp}"
                    }) { idx ->
                        LogEntryCard(
                            entry = displayedLogs[idx],
                            onQuickAddDomain = onQuickAddDomain,
                            onFilterByReason = onSelectReasonFilter,
                            onFilterByDevice = onSelectDeviceFilter,
                        )
                    }
                }

                if (!state.nextCursor.isNullOrBlank()) {
                    item(key = "load_more_logs") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            OutlinedButton(
                                onClick = onLoadMore,
                                enabled = !state.isLoadingMoreLogs,
                            ) {
                                if (state.isLoadingMoreLogs) {
                                    CircularProgressIndicator(
                                        modifier = Modifier
                                            .padding(end = 8.dp)
                                            .size(16.dp),
                                        strokeWidth = 2.dp,
                                    )
                                    Text("Memuat...")
                                } else {
                                    Text("Muat Lebih Banyak")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AnalyticsSummaryCard(
    summary: AnalyticsStatusSummary,
    range: AnalyticsRange,
    detailed: DetailedAnalytics,
    isExpanded: Boolean,
    isLoadingDetailed: Boolean,
    selectedDeviceId: String?,
    selectedReason: LogReason?,
    onToggleExpanded: () -> Unit,
    onSelectRange: (AnalyticsRange) -> Unit,
    onSelectReason: (LogReason?) -> Unit,
    onSelectDevice: (String?, String?) -> Unit,
) {
    OutlinedCard(shape = RoundedCornerShape(16.dp)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.BarChart,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = "Analitik (${range.label})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                TextButton(
                    onClick = onToggleExpanded,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                ) {
                    Text(if (isExpanded) "Ringkas" else "Detail")
                    Icon(
                        imageVector = if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = null,
                        modifier = Modifier
                            .padding(start = 2.dp)
                            .size(18.dp),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                StatPill(
                    label = "Total Kueri",
                    value = formatCompactCount(summary.totalQueries),
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.weight(1f),
                )
                StatPill(
                    label = "Diblokir (${summary.blockedPercent}%)",
                    value = formatCompactCount(summary.blockedQueries),
                    containerColor = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.weight(1f),
                )
                StatPill(
                    label = "Normal/Izin",
                    value = formatCompactCount(summary.allowedQueries + summary.defaultQueries),
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.weight(1f),
                )
            }

            // Free-tier 300k monthly quota indicator when viewing 30-day range
            if (range == AnalyticsRange.LAST_30D && summary.totalQueries > 0L) {
                val quotaRatio = (summary.totalQueries.toFloat() / FREE_TIER_MONTHLY_QUOTA.toFloat()).coerceIn(0f, 1f)
                val quotaPercent = ((summary.totalQueries * 100.0) / FREE_TIER_MONTHLY_QUOTA).toInt()
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "Estimasi Kuota Gratis (300rb / 30 hari)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = "$quotaPercent%",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (quotaPercent >= 85) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.primary
                            },
                        )
                    }
                    LinearProgressIndicator(
                        progress = { quotaRatio },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp),
                        color = if (quotaPercent >= 85) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.primary
                        },
                    )
                }
            }

            if (summary.topBlockedDomains.isNotEmpty() && selectedReason == null) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Domain Paling Sering Diblokir",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        summary.topBlockedDomains.forEach { stat ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                            ) {
                                Text(
                                    text = "${stat.domain} (${formatCompactCount(stat.queries)})",
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                )
                            }
                        }
                    }
                }
            }

            AnimatedVisibility(visible = isExpanded) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    HorizontalDivider()

                    // Time range selector
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        AnalyticsRange.entries.forEachIndexed { index, item ->
                            SegmentedButton(
                                selected = range == item,
                                onClick = { onSelectRange(item) },
                                shape = SegmentedButtonDefaults.itemShape(
                                    index = index,
                                    count = AnalyticsRange.entries.size,
                                ),
                            ) {
                                Text(item.label)
                            }
                        }
                    }

                    if (isLoadingDetailed) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Memuat detail analitik...",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    } else {
                        // 1. Time Series Stacked Bar Chart
                        if (detailed.timeSeries.isNotEmpty()) {
                            TimeSeriesChartSection(buckets = detailed.timeSeries)
                        }

                        // 2. Encryption, DNSSEC & Protocols
                        if (detailed.encryptedPercent != null ||
                            detailed.dnssecPercent != null ||
                            detailed.protocols.isNotEmpty()
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "Keamanan Koneksi & Protokol",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    detailed.encryptedPercent?.let { pct ->
                                        MetricChip(
                                            icon = Icons.Rounded.Lock,
                                            label = "Terenkripsi $pct%",
                                        )
                                    }
                                    detailed.dnssecPercent?.let { pct ->
                                        MetricChip(
                                            icon = Icons.Rounded.VerifiedUser,
                                            label = "DNSSEC $pct%",
                                        )
                                    }
                                    detailed.protocols.take(4).forEach { proto ->
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = MaterialTheme.colorScheme.surfaceVariant,
                                        ) {
                                            Text(
                                                text = "${proto.protocol}: ${formatCompactCount(proto.queries)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // 3. Top Blocking Reasons (tappable -> Feature #7!)
                        if (detailed.reasons.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "Alasan Pemblokiran Teratas (ketuk untuk filter)",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                val maxReason = detailed.reasons.maxOf { it.queries }.coerceAtLeast(1L)
                                detailed.reasons.take(6).forEach { reason ->
                                    val isSelected = selectedReason?.id.equals(reason.id, ignoreCase = true)
                                    AnalyticsBarRow(
                                        label = reason.name,
                                        countLabel = formatCompactCount(reason.queries),
                                        ratio = reason.queries.toFloat() / maxReason.toFloat(),
                                        selected = isSelected,
                                        barColor = MaterialTheme.colorScheme.error,
                                        onClick = {
                                            if (isSelected) onSelectReason(null)
                                            else onSelectReason(reason.toLogReason())
                                        },
                                    )
                                }
                            }
                        }

                        // 4. Active Devices (tappable -> filter by device!)
                        if (detailed.devices.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "Perangkat Aktif (ketuk untuk filter)",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                val maxDev = detailed.devices.maxOf { it.queries }.coerceAtLeast(1L)
                                detailed.devices.take(6).forEach { dev ->
                                    val isSelected = selectedDeviceId == dev.id
                                    AnalyticsBarRow(
                                        label = dev.name,
                                        countLabel = formatCompactCount(dev.queries),
                                        ratio = dev.queries.toFloat() / maxDev.toFloat(),
                                        selected = isSelected,
                                        barColor = MaterialTheme.colorScheme.primary,
                                        onClick = {
                                            if (isSelected) onSelectDevice(null, null)
                                            else onSelectDevice(dev.id, dev.name)
                                        },
                                    )
                                }
                            }
                        }

                        // 5. GAFAM Destinations
                        if (detailed.gafam.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "Distribusi Tujuan (GAFAM)",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                val totalGafam = detailed.gafam.sumOf { it.queries }.coerceAtLeast(1L)
                                detailed.gafam.take(6).forEach { g ->
                                    val pct = ((g.queries * 100.0) / totalGafam).toInt()
                                    val title = g.company.replaceFirstChar { it.titlecase(Locale.ROOT) }
                                    AnalyticsBarRow(
                                        label = title,
                                        countLabel = "$pct% (${formatCompactCount(g.queries)})",
                                        ratio = g.queries.toFloat() / totalGafam.toFloat(),
                                        selected = false,
                                        barColor = MaterialTheme.colorScheme.tertiary,
                                        onClick = null,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TimeSeriesChartSection(buckets: List<TimeSeriesBucket>) {
    val normalColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.78f)
    val blockedColor = MaterialTheme.colorScheme.error.copy(alpha = 0.85f)
    val trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
    val maxTotal = buckets.maxOfOrNull { it.totalQueries }?.coerceAtLeast(1L) ?: 1L

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Tren Kueri DNS",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                LegendDot(color = normalColor, label = "Normal")
                LegendDot(color = blockedColor, label = "Diblokir")
            }
        }

        Surface(
            color = trackColor,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(92.dp)
                    .padding(horizontal = 10.dp, vertical = 10.dp),
            ) {
                val count = buckets.size
                if (count == 0) return@Canvas
                val gap = if (count > 20) 2.dp.toPx() else 4.dp.toPx()
                val totalGap = gap * (count - 1).coerceAtLeast(0)
                val barWidth = ((size.width - totalGap) / count.toFloat()).coerceAtLeast(2f)
                val radius = CornerRadius(3.dp.toPx(), 3.dp.toPx())

                buckets.forEachIndexed { idx, bucket ->
                    val x = idx * (barWidth + gap)
                    val totalH = (bucket.totalQueries.toFloat() / maxTotal.toFloat()) * size.height
                    val blockedH = (bucket.blockedQueries.toFloat() / maxTotal.toFloat()) * size.height
                    val normalH = (totalH - blockedH).coerceAtLeast(0f)

                    if (totalH > 0.5f) {
                        // Draw total bar (normal base)
                        drawRoundRect(
                            color = normalColor,
                            topLeft = Offset(x, size.height - totalH),
                            size = Size(barWidth, totalH),
                            cornerRadius = radius,
                        )
                        // Overlay blocked portion at the bottom
                        if (blockedH > 0.5f) {
                            drawRoundRect(
                                color = blockedColor,
                                topLeft = Offset(x, size.height - blockedH),
                                size = Size(barWidth, blockedH),
                                cornerRadius = radius,
                            )
                        }
                    } else if (normalH == 0f) {
                        // Subtle baseline dot for zero buckets
                        drawRoundRect(
                            color = normalColor.copy(alpha = 0.18f),
                            topLeft = Offset(x, size.height - 2.dp.toPx()),
                            size = Size(barWidth, 2.dp.toPx()),
                            cornerRadius = radius,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LegendDot(
    color: androidx.compose.ui.graphics.Color,
    label: String,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(
            color = color,
            shape = RoundedCornerShape(3.dp),
            modifier = Modifier.size(8.dp),
        ) {}
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun MetricChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(13.dp))
            Text(text = label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
private fun AnalyticsBarRow(
    label: String,
    countLabel: String,
    ratio: Float,
    selected: Boolean,
    barColor: androidx.compose.ui.graphics.Color,
    onClick: (() -> Unit)?,
) {
    val bgColor = if (selected) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
    } else {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
    }
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = bgColor,
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp),
                )
                Text(
                    text = countLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            LinearProgressIndicator(
                progress = { ratio.coerceIn(0.02f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp),
                color = barColor,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReasonTopDomainsCard(
    reason: LogReason,
    domains: List<TopDomainStat>,
    onQuickAllow: (String) -> Unit,
    onClearReason: () -> Unit,
) {
    OutlinedCard(shape = RoundedCornerShape(16.dp)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Top Diblokir oleh ${reason.name}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = "Ketuk domain untuk langsung mengizinkannya di Allowlist.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                TextButton(onClick = onClearReason) {
                    Text("Tutup")
                }
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                domains.forEach { stat ->
                    FilterChip(
                        selected = false,
                        onClick = { onQuickAllow(stat.domain) },
                        label = { Text("${stat.domain} (${formatCompactCount(stat.queries)})") },
                    )
                }
            }
        }
    }
}

@Composable
private fun StatPill(
    label: String,
    value: String,
    containerColor: androidx.compose.ui.graphics.Color,
    contentColor: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = containerColor,
        contentColor = contentColor,
        shape = RoundedCornerShape(12.dp),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LogEntryCard(
    entry: DnsLogEntry,
    onQuickAddDomain: (DomainListType, String) -> Unit,
    onFilterByReason: (LogReason) -> Unit,
    onFilterByDevice: (String?, String?) -> Unit,
) {
    var menuExpanded by remember { mutableStateOf(false) }

    val (badgeColor, badgeTextColor, badgeLabel) = when {
        entry.isBlocked -> Triple(
            MaterialTheme.colorScheme.errorContainer,
            MaterialTheme.colorScheme.onErrorContainer,
            "Diblokir",
        )
        entry.isAllowed -> Triple(
            MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.onPrimaryContainer,
            "Diizinkan",
        )
        else -> Triple(
            MaterialTheme.colorScheme.surfaceVariant,
            MaterialTheme.colorScheme.onSurfaceVariant,
            "Normal",
        )
    }

    OutlinedCard(shape = RoundedCornerShape(14.dp)) {
        ListItem(
            headlineContent = {
                Text(
                    text = entry.domain,
                    fontWeight = FontWeight.Medium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            },
            supportingContent = {
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    val metaParts = buildList {
                        add(formatLogTimestamp(entry.timestamp))
                        entry.deviceName?.let { add(it) }
                        entry.protocol?.let { add(it) }
                    }
                    Text(
                        text = metaParts.joinToString(" • "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (entry.reasonItems.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            entry.reasonItems.forEach { reason ->
                                Surface(
                                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.65f),
                                    contentColor = MaterialTheme.colorScheme.onErrorContainer,
                                    shape = RoundedCornerShape(6.dp),
                                    modifier = Modifier.clickable { onFilterByReason(reason) },
                                ) {
                                    Text(
                                        text = "Alasan: ${reason.name}",
                                        style = MaterialTheme.typography.labelSmall,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            },
            leadingContent = {
                Surface(
                    color = badgeColor,
                    contentColor = badgeTextColor,
                    shape = RoundedCornerShape(8.dp),
                ) {
                    Text(
                        text = badgeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            },
            trailingContent = {
                if (entry.domain.isNotBlank() && entry.domain != "-") {
                    Box {
                        IconButton(onClick = { menuExpanded = true }) {
                            Icon(
                                imageVector = Icons.Rounded.MoreVert,
                                contentDescription = "Aksi cepat domain",
                            )
                        }
                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false },
                        ) {
                            DropdownMenuItem(
                                text = { Text("Izinkan di Allowlist") },
                                leadingIcon = { Icon(Icons.Rounded.CheckCircleOutline, contentDescription = null) },
                                onClick = {
                                    menuExpanded = false
                                    onQuickAddDomain(DomainListType.ALLOWLIST, entry.domain)
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("Blokir di Denylist") },
                                leadingIcon = { Icon(Icons.Rounded.Block, contentDescription = null) },
                                onClick = {
                                    menuExpanded = false
                                    onQuickAddDomain(DomainListType.DENYLIST, entry.domain)
                                },
                            )
                            if (!entry.deviceId.isNullOrBlank()) {
                                DropdownMenuItem(
                                    text = { Text("Filter perangkat ${entry.deviceName ?: entry.deviceId}") },
                                    leadingIcon = { Icon(Icons.Rounded.Devices, contentDescription = null) },
                                    onClick = {
                                        menuExpanded = false
                                        onFilterByDevice(entry.deviceId, entry.deviceName)
                                    },
                                )
                            }
                        }
                    }
                }
            },
        )
    }
}
