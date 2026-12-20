package id.ridhozahrann.nextdns.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import id.ridhozahrann.nextdns.core.health.ProfileHealthAuditor
import id.ridhozahrann.nextdns.core.i18n.AppStrings
import id.ridhozahrann.nextdns.core.util.formatLogTimestamp
import id.ridhozahrann.nextdns.data.guide.YokoffingDomainPack
import id.ridhozahrann.nextdns.data.model.DomainListType
import id.ridhozahrann.nextdns.data.model.DomainSafetyHint
import id.ridhozahrann.nextdns.ui.components.DomainPackRow
import id.ridhozahrann.nextdns.ui.components.GroupDivider
import id.ridhozahrann.nextdns.ui.components.SectionHeader
import id.ridhozahrann.nextdns.ui.components.TonalGroup
import id.ridhozahrann.nextdns.ui.components.findRelatedAllowlistRule
import id.ridhozahrann.nextdns.ui.components.verticalLazyScrollbar
import id.ridhozahrann.nextdns.ui.state.AppUiState
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TroubleshooterSheet(
    state: AppUiState,
    strings: AppStrings,
    onAllowDomain: (String) -> Unit,
    onApplyDomainPack: (YokoffingDomainPack, Boolean) -> Unit,
    onToggleSinglePackDomain: (DomainListType, String, Boolean) -> Unit,
    onCopyDomain: (String) -> Unit,
    onResetToSetAndForget: () -> Unit,
    onRefreshRecent: () -> Unit,
    onDismiss: () -> Unit,
    onOpenLogs: (String, String?, String?) -> Unit = { _, _, _ -> },
    onViewAllowlistRule: (String) -> Unit = {},
) {
    val isEnglish = strings.isEnglish
    val canEdit = state.activeProfile?.canEditSettings != false
    val haptic = LocalHapticFeedback.current
    val focusManager = LocalFocusManager.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false)
    val listState = rememberLazyListState()
    LaunchedEffect(Unit) {
        sheetState.expand()
    }

    var searchQuery by remember { mutableStateOf("") }
    var selectedDeviceName by remember { mutableStateOf<String?>(null) }
    var expandedDomainKey by remember { mutableStateOf<String?>(null) }
    var pendingGuardedDomain by remember { mutableStateOf<Pair<String, DomainSafetyHint>?>(null) }

    val activeDenyDomainsLower = remember(state.denylist) {
        state.denylist.filter { it.active }.map { it.id.lowercase(Locale.ROOT) }.toSet()
    }
    val guideExemptDomains = remember(state.yokoffingGuide) {
        ProfileHealthAuditor.guideExemptDomainSet(state.yokoffingGuide.denylistPacks)
    }

    val availableDevices = remember(state.recentBlockedLogs) {
        state.recentBlockedLogs
            .mapNotNull { it.deviceName?.trim()?.takeIf(String::isNotBlank) }
            .distinct()
    }
    val thisDeviceName = remember(state.dnsConnectionTest?.deviceName, state.privateDnsDeviceName) {
        state.dnsConnectionTest?.deviceName?.trim()?.takeIf(String::isNotBlank)
            ?: state.privateDnsDeviceName.trim().takeIf(String::isNotBlank)
    }
    var hasAutoSelectedDevice by remember { mutableStateOf(false) }
    LaunchedEffect(availableDevices, thisDeviceName) {
        if (!hasAutoSelectedDevice && selectedDeviceName == null && thisDeviceName != null) {
            val match = availableDevices.firstOrNull { it.equals(thisDeviceName, ignoreCase = true) }
            if (match != null) {
                selectedDeviceName = match
                hasAutoSelectedDevice = true
            }
        }
    }
    val recentBlocked = remember(state.recentBlockedLogs, searchQuery, selectedDeviceName) {
        val q = searchQuery.trim()
        state.recentBlockedLogs
            .asSequence()
            .filter { entry ->
                selectedDeviceName == null ||
                    entry.deviceName?.trim().equals(selectedDeviceName, ignoreCase = true)
            }
            .filter { entry ->
                q.isEmpty() || entry.domain.contains(q, ignoreCase = true)
            }
            .distinctBy { it.domain.lowercase(Locale.ROOT) }
            .take(15)
            .toList()
    }
    val selectedDeviceId = remember(state.recentBlockedLogs, selectedDeviceName) {
        selectedDeviceName?.let { name ->
            state.recentBlockedLogs
                .filter { it.deviceName?.trim().equals(name, ignoreCase = true) }
                .map { it.deviceId?.trim()?.takeIf(String::isNotEmpty) }
                .distinct()
                .singleOrNull()
        }
    }
    val allowPacks = state.yokoffingGuide.allowlistPacks
    val activeAllowDomains = remember(state.allowlist) {
        state.allowlist.filter { it.active }.map { it.id.lowercase(Locale.ROOT) }.toSet()
    }
    val allowlistByDomain = remember(state.allowlist) {
        state.allowlist.associateBy { it.id.lowercase(Locale.ROOT) }
    }

    fun openLogs(query: String) {
        focusManager.clearFocus()
        onOpenLogs(query, selectedDeviceId, selectedDeviceName)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("troubleshooter-list")
                .verticalLazyScrollbar(listState),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = strings.troubleshooterSheetTitle,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = strings.troubleshooterSheetSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    SectionHeader(
                        title = strings.recentBlockedHeader,
                        subtitle = if (state.recentBlockedLogs.isNotEmpty()) strings.tapToExpandOrCopyHint else null,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = onRefreshRecent, enabled = !state.isLoadingRecentBlocked) {
                        if (state.isLoadingRecentBlocked) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = strings.refresh,
                            )
                        }
                    }
                }

                if (state.recentBlockedLogs.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text(strings.troubleshooterSearchPlaceholder) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                        },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = strings.clearSearchDesc,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (availableDevices.size > 1) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            FilterChip(
                                selected = selectedDeviceName == null,
                                onClick = { selectedDeviceName = null },
                                label = { Text(strings.troubleshooterAllDevices) },
                            )
                            availableDevices.forEach { device ->
                                val selected = selectedDeviceName.equals(device, ignoreCase = true)
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        selectedDeviceName = if (selected) null else device
                                    },
                                    label = { Text(device) },
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
                FilledTonalButton(
                    onClick = { openLogs(searchQuery.trim()) },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(strings.openBlockedLogsAction)
                }
                if (selectedDeviceName != null && selectedDeviceId == null) {
                    Text(
                        text = strings.troubleshooterLogsAllDevicesHint,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))

                TonalGroup {
                    when {
                        state.isLoadingRecentBlocked && recentBlocked.isEmpty() -> {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                horizontalArrangement = Arrangement.Center,
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp,
                                )
                            }
                        }

                        recentBlocked.isEmpty() -> {
                            val activeDevice = selectedDeviceName
                            val emptyMsg = if (activeDevice != null && searchQuery.isBlank()) {
                                String.format(Locale.ROOT, strings.noBlockedForDeviceFormat, activeDevice)
                            } else {
                                strings.noRecentBlocked
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = emptyMsg,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f),
                                )
                                if (activeDevice != null || searchQuery.isNotBlank()) {
                                    TextButton(
                                        onClick = {
                                            searchQuery = ""
                                            selectedDeviceName = null
                                        },
                                    ) {
                                        Text(
                                            if (searchQuery.isNotBlank()) {
                                                strings.clearFiltersAction
                                            } else {
                                                strings.showAllDevicesAction
                                            },
                                        )
                                    }
                                }
                            }
                        }

                        else -> {
                            recentBlocked.forEachIndexed { index, entry ->
                                val key = entry.domain.trim().trimEnd('.').lowercase(Locale.ROOT)
                                val exactRule = allowlistByDomain[key]
                                val relatedRule = findRelatedAllowlistRule(entry, allowlistByDomain)
                                val isExpanded = expandedDomainKey == key
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            expandedDomainKey = if (isExpanded) null else key
                                        },
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = entry.domain,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontFamily = FontFamily.Monospace,
                                                maxLines = if (isExpanded) Int.MAX_VALUE else 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            val timeText = formatLogTimestamp(entry.timestamp, isEnglish)
                                            val reasonText = entry.reasons.firstOrNull()
                                            val deviceText = entry.deviceName?.takeIf { it.isNotBlank() }
                                            Text(
                                                text = listOfNotNull(timeText, deviceText, reasonText).joinToString(" · "),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = if (isExpanded) Int.MAX_VALUE else 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            if (exactRule != null) {
                                                Text(
                                                    text = if (exactRule.active) strings.whyBlockedAlreadyAllowed else strings.pausedNotDeleted,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                        }

                                        if (exactRule != null) {
                                            TextButton(
                                                onClick = { onViewAllowlistRule(exactRule.id) },
                                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                            ) {
                                                Text(strings.viewInAllowlistAction, style = MaterialTheme.typography.labelMedium)
                                            }
                                        } else {
                                            FilledTonalButton(
                                                onClick = {
                                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    val hint = ProfileHealthAuditor.analyzeDomainInput(
                                                        rawDomain = entry.domain,
                                                        targetList = DomainListType.ALLOWLIST,
                                                        oppositeActiveDomainsLower = activeDenyDomainsLower,
                                                        guideExemptDomains = guideExemptDomains,
                                                    )
                                                    if (hint != null && hint.isWarning) {
                                                        pendingGuardedDomain = entry.domain to hint
                                                    } else {
                                                        onAllowDomain(entry.domain)
                                                    }
                                                },
                                                enabled = canEdit,
                                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                            ) {
                                                Text(
                                                    text = strings.allow,
                                                    style = MaterialTheme.typography.labelMedium,
                                                )
                                            }
                                        }
                                    }

                                    AnimatedVisibility(visible = isExpanded) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(start = 16.dp, end = 12.dp, bottom = 10.dp),
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                modifier = Modifier.fillMaxWidth(),
                                            ) {
                                                TextButton(onClick = { openLogs(entry.domain) }) {
                                                    Text(strings.searchInLogsAction)
                                                }
                                                IconButton(onClick = { onCopyDomain(entry.domain) }) {
                                                    Icon(Icons.Rounded.ContentCopy, contentDescription = strings.copy)
                                                }
                                            }
                                            if (exactRule == null && relatedRule != null) {
                                                Text(
                                                    text = "${relatedRule.id} · ${if (relatedRule.active) strings.whyBlockedAlreadyAllowed else strings.pausedNotDeleted}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                )
                                                TextButton(onClick = { onViewAllowlistRule(relatedRule.id) }) {
                                                    Text(strings.viewInAllowlistAction)
                                                }
                                            }
                                        }
                                    }
                                }
                                if (index < recentBlocked.lastIndex) {
                                    GroupDivider()
                                }
                            }
                        }
                    }
                }
            }

            if (allowPacks.isNotEmpty()) {
                item {
                    SectionHeader(
                        title = strings.commonAppFixesHeader,
                        subtitle = strings.troubleshootingPacksSubtitle,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    TonalGroup {
                        allowPacks.forEachIndexed { index, pack ->
                            DomainPackRow(
                                pack = pack,
                                activeDomainSet = activeAllowDomains,
                                enabled = canEdit,
                                onTogglePack = { onApplyDomainPack(pack, it) },
                                onToggleSingleDomain = { domain, enable ->
                                    onToggleSinglePackDomain(pack.listType, domain, enable)
                                },
                                onCopyDomain = onCopyDomain,
                            )
                            if (index < allowPacks.lastIndex) {
                                GroupDivider()
                            }
                        }
                    }
                }
            }

            if (!state.isCustomProtection) item {
                TonalGroup {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.resetToSetAndForgetTitle,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = "${strings.resetToSetAndForgetSubtitle} (${state.selectedGuideRepo.displayName})",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        FilledTonalButton(
                            onClick = onResetToSetAndForget,
                            enabled = canEdit,
                        ) {
                            Text(strings.resetAction)
                        }
                    }
                }
            }
        }
    }

    pendingGuardedDomain?.let { (domain, hint) ->
        AlertDialog(
            onDismissRequest = { pendingGuardedDomain = null },
            title = { Text(strings.allowDomainWarningTitle) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = domain,
                        style = MaterialTheme.typography.bodyMedium,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = hint.localizedMessage(isEnglish),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onAllowDomain(domain)
                        pendingGuardedDomain = null
                    },
                ) {
                    Text(strings.allowAnywayAction)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingGuardedDomain = null }) {
                    Text(strings.cancel)
                }
            },
        )
    }
}
