package id.ridhozahrann.nextdns.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import id.ridhozahrann.nextdns.core.health.ProfileHealthAuditor
import id.ridhozahrann.nextdns.core.i18n.AppStrings
import id.ridhozahrann.nextdns.core.util.formatLogTimestamp
import id.ridhozahrann.nextdns.core.util.normalizeDomainInput
import id.ridhozahrann.nextdns.data.guide.YokoffingDomainPack
import id.ridhozahrann.nextdns.data.model.DomainListType
import id.ridhozahrann.nextdns.data.model.DomainSafetyHint
import id.ridhozahrann.nextdns.ui.components.DomainPackRow
import id.ridhozahrann.nextdns.ui.components.ActionButton
import id.ridhozahrann.nextdns.ui.components.ActionButtonStyle
import id.ridhozahrann.nextdns.ui.components.GroupDivider
import id.ridhozahrann.nextdns.ui.components.SectionHeader
import id.ridhozahrann.nextdns.ui.components.TonalGroup
import id.ridhozahrann.nextdns.ui.components.buildDomainBlockExplanation
import id.ridhozahrann.nextdns.ui.components.findRelatedAllowlistRule
import id.ridhozahrann.nextdns.ui.components.verticalLazyScrollbar
import id.ridhozahrann.nextdns.ui.state.AppUiState
import java.util.Locale
import id.ridhozahrann.nextdns.ui.theme.NextDnsThemeTokens

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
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
    val logsDisabled = state.hasLoadedProfileData && !state.settings.valueFor("logs.enabled", fallback = true)
    val focusManager = LocalFocusManager.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val listState = rememberLazyListState()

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
        val q = normalizeDomainInput(searchQuery)
        state.recentBlockedLogs
            .asSequence()
            .filter { entry ->
                selectedDeviceName == null ||
                    entry.deviceName?.trim().equals(selectedDeviceName, ignoreCase = true)
            }
            .filter { entry ->
                q.isEmpty() || entry.domain.contains(q, ignoreCase = true)
            }
            .distinctBy { it.domain.trim().trimEnd('.').lowercase(Locale.ROOT) }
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
        modifier = Modifier.statusBarsPadding(),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f, fill = false)
                    .fillMaxWidth()
                    .testTag("troubleshooter-list")
                    .verticalLazyScrollbar(listState),
                contentPadding = PaddingValues(
                    start = NextDnsThemeTokens.screenHorizontal,
                    end = NextDnsThemeTokens.screenHorizontal,
                    bottom = if (logsDisabled) NextDnsThemeTokens.sheetBottom else 16.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp),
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
                    FilledTonalIconButton(onClick = onRefreshRecent, enabled = !state.isLoadingRecentBlocked && !logsDisabled) {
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

                Spacer(modifier = Modifier.height(6.dp))
                ActionButton(
                    text = strings.openBlockedLogsAction,
                    onClick = { openLogs(normalizeDomainInput(searchQuery)) },
                    modifier = Modifier.fillMaxWidth(),
                    leadingIcon = Icons.Rounded.Search,
                    style = if (recentBlocked.any { it.domain.trim().trimEnd('.').lowercase(Locale.ROOT) == expandedDomainKey }) {
                        ActionButtonStyle.TONAL
                    } else {
                        ActionButtonStyle.PRIMARY
                    },
                )
                if (selectedDeviceName != null && selectedDeviceId == null) {
                    Text(
                        text = strings.troubleshooterLogsAllDevicesHint,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))

                if (logsDisabled || recentBlocked.isEmpty() || state.recentBlockedLoadError != null) {
                    TonalGroup {
                        state.recentBlockedLoadError?.let { message ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(message, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error)
                                TextButton(onClick = onRefreshRecent, enabled = !state.isLoadingRecentBlocked) {
                                    Text(strings.retryAction)
                                }
                            }
                        }
                        when {
                            logsDisabled -> {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(strings.logsDisabledTitle, style = MaterialTheme.typography.titleSmall)
                                    Text(strings.logsDisabledSubtitle, style = MaterialTheme.typography.bodySmall)
                                }
                            }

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

                            recentBlocked.isEmpty() && state.recentBlockedLoadError != null -> Unit

                            recentBlocked.isEmpty() -> {
                                val activeDevice = selectedDeviceName
                                val emptyMsg = when {
                                    searchQuery.isNotBlank() -> strings.troubleshooterNoMatch
                                    activeDevice != null -> String.format(Locale.ROOT, strings.noBlockedForDeviceFormat, activeDevice)
                                    else -> strings.noRecentBlocked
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
                            else -> Unit
                        }
                    }
                }
            }

            if (!logsDisabled) {
                items(recentBlocked, key = { it.domain.trim().trimEnd('.').lowercase(Locale.ROOT) }) { entry ->
                    TonalGroup {
                        val key = entry.domain.trim().trimEnd('.').lowercase(Locale.ROOT)
                        val relatedRule = findRelatedAllowlistRule(entry, allowlistByDomain)
                        val isExpanded = expandedDomainKey == key
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(onClickLabel = strings.whyBlockedAction) {
                                        focusManager.clearFocus()
                                        expandedDomainKey = if (isExpanded) null else key
                                    }
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = entry.domain,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontFamily = FontFamily.Monospace,
                                        maxLines = if (isExpanded) Int.MAX_VALUE else 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    val timeText = formatLogTimestamp(entry.timestamp, isEnglish)
                                    val reasonText = entry.effectiveReasonDetails().firstOrNull()?.name
                                    val deviceText = entry.deviceName?.takeIf { it.isNotBlank() }
                                    Text(
                                        text = listOfNotNull(timeText, deviceText, reasonText).joinToString(" · "),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFeatureSettings = NextDnsThemeTokens.tabularNumbersFeature,
                                        ),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = if (isExpanded) Int.MAX_VALUE else 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    if (relatedRule != null) {
                                        Text(
                                            text = "${relatedRule.id} · ${if (relatedRule.active) strings.whyBlockedAlreadyAllowed else strings.pausedNotDeleted}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                                Icon(
                                    imageVector = if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }

                            if (isExpanded) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 16.dp, end = 12.dp, bottom = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    val explanation = remember(entry, state.catalog, isEnglish) {
                                        buildDomainBlockExplanation(entry, state.catalog, isEnglish)
                                    }
                                    if (explanation.reasons.isEmpty()) {
                                        Text(strings.whyBlockedNoReasonHint, style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    } else {
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            explanation.reasons.forEach { reason ->
                                                Surface(
                                                    shape = RoundedCornerShape(8.dp),
                                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                                ) {
                                                    Text(
                                                        text = reason.title,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Medium,
                                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    if (relatedRule != null) {
                                        ActionButton(
                                            text = strings.viewInAllowlistAction,
                                            onClick = { onViewAllowlistRule(relatedRule.id) },
                                            modifier = Modifier.fillMaxWidth(),
                                        )
                                    } else if (canEdit) {
                                        ActionButton(
                                            text = String.format(Locale.ROOT, strings.whyBlockedAllowExactFormat, explanation.exactDomain),
                                            onClick = {
                                                val hint = ProfileHealthAuditor.analyzeDomainInput(
                                                    rawDomain = explanation.exactDomain,
                                                    targetList = DomainListType.ALLOWLIST,
                                                    oppositeActiveDomainsLower = activeDenyDomainsLower,
                                                    guideExemptDomains = guideExemptDomains,
                                                )
                                                if (hint != null && hint.isWarning) {
                                                    pendingGuardedDomain = explanation.exactDomain to hint
                                                } else {
                                                    onAllowDomain(explanation.exactDomain)
                                                }
                                            },
                                            modifier = Modifier.fillMaxWidth(),
                                            leadingIcon = Icons.Rounded.CheckCircleOutline,
                                        )
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        ActionButton(
                                            text = strings.searchInLogsAction,
                                            onClick = { openLogs(entry.domain) },
                                            modifier = Modifier.weight(1f),
                                            leadingIcon = Icons.Rounded.Search,
                                            style = ActionButtonStyle.OUTLINED,
                                        )
                                        IconButton(onClick = { onCopyDomain(entry.domain) }) {
                                            Icon(Icons.Rounded.ContentCopy, contentDescription = strings.copy)
                                        }
                                    }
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
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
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
                        ActionButton(
                            text = strings.resetAction,
                            onClick = onResetToSetAndForget,
                            enabled = canEdit,
                            modifier = Modifier.fillMaxWidth(),
                            style = ActionButtonStyle.OUTLINED,
                        )
                    }
                }
            }
            }

            if (!logsDisabled) {
                // One UI-style ergonomic bottom dock placing device filters and search in the thumb zone.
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
                            if (availableDevices.size > 1 || selectedDeviceName != null) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    FilterChip(
                                        selected = selectedDeviceName == null,
                                        onClick = {
                                            hasAutoSelectedDevice = true
                                            selectedDeviceName = null
                                        },
                                        label = { Text(strings.troubleshooterAllDevices) },
                                    )
                                    availableDevices.forEach { device ->
                                        val selected = selectedDeviceName.equals(device, ignoreCase = true)
                                        FilterChip(
                                            selected = selected,
                                            onClick = {
                                                hasAutoSelectedDevice = true
                                                selectedDeviceName = if (selected) null else device
                                            },
                                            label = { Text(device) },
                                        )
                                    }
                                }
                            }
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
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.fillMaxWidth(),
                            )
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
                ActionButton(
                    text = strings.allowAnywayAction,
                    onClick = {
                        onAllowDomain(domain)
                        pendingGuardedDomain = null
                    },
                )
            },
            dismissButton = {
                TextButton(onClick = { pendingGuardedDomain = null }) {
                    Text(strings.cancel)
                }
            },
        )
    }
}
