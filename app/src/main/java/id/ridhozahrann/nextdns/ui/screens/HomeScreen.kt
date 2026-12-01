package id.ridhozahrann.nextdns.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import id.ridhozahrann.nextdns.core.i18n.AppStrings
import id.ridhozahrann.nextdns.core.i18n.LocalStrings
import id.ridhozahrann.nextdns.core.util.formatLocationLabel
import id.ridhozahrann.nextdns.core.util.formatLogTimestamp
import id.ridhozahrann.nextdns.core.util.formatRelativeSyncTime
import id.ridhozahrann.nextdns.data.guide.YokoffingBlocklistTierPlan
import id.ridhozahrann.nextdns.data.guide.YokoffingDomainPack
import id.ridhozahrann.nextdns.data.guide.YokoffingGuideData
import id.ridhozahrann.nextdns.data.guide.YokoffingTier
import id.ridhozahrann.nextdns.data.guide.YokoffingToggleItem
import id.ridhozahrann.nextdns.ui.components.GroupDivider
import id.ridhozahrann.nextdns.ui.components.SectionHeader
import id.ridhozahrann.nextdns.ui.components.SkeletonList
import id.ridhozahrann.nextdns.ui.components.StatusDot
import id.ridhozahrann.nextdns.ui.components.TonalGroup
import id.ridhozahrann.nextdns.ui.components.verticalLazyScrollbar
import id.ridhozahrann.nextdns.ui.state.AppUiState
import java.text.NumberFormat
import java.util.Locale

private enum class GuideDetailsFilter {
    ALL,
    DIFFERS,
    LISTS,
}

private data class EvaluatedToggle(
    val item: YokoffingToggleItem,
    val resolvedKey: String?,
    val currentValue: Boolean?,
    val targetValue: Boolean,
) {
    val isSupportedByApi: Boolean get() = resolvedKey != null
    val isMatched: Boolean get() = currentValue != null && currentValue == targetValue
}

private data class GuideEvaluationSummary(
    val evaluatedToggles: List<EvaluatedToggle>,
    val blocklistPlan: YokoffingBlocklistTierPlan,
    val missingBlocklists: List<String>,
    val extraManagedBlocklists: List<String>,
    val targetLogLocation: String?,
    val toggleDiffCount: Int,
    val matchedToggleCount: Int,
    val actionableToggleCount: Int,
) {
    val isBlocklistMatched: Boolean
        get() = missingBlocklists.isEmpty() && extraManagedBlocklists.isEmpty()

    val isLogLocationMatched: Boolean
        get() = targetLogLocation == null

    val totalDiffCount: Int
        get() = toggleDiffCount +
            missingBlocklists.size +
            extraManagedBlocklists.size +
            (if (targetLogLocation != null) 1 else 0)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    state: AppUiState,
    onRefresh: () -> Unit,
    onSelectTier: (YokoffingTier) -> Unit,
    onApplyFullGuide: (YokoffingTier, Boolean, Boolean) -> Unit,
    onSyncGuide: () -> Unit,
    onToggleSectionBoolean: (String, String, Boolean, String?) -> Unit,
    onApplyBlocklistTier: (YokoffingTier) -> Unit,
    onUpdateLogLocation: (String) -> Unit,
    onApplyTldPack: (List<String>, Boolean) -> Unit,
    onToggleTld: (String, Boolean) -> Unit,
    onApplyDomainPack: (YokoffingDomainPack, Boolean) -> Unit,
    onOpenTroubleshooter: () -> Unit,
    onAllowDomainQuick: (String) -> Unit,
    onResetToSetAndForget: () -> Unit,
) {
    val strings = LocalStrings.current
    val isEnglish = strings.isEnglish
    val selectedTier = state.selectedYokoffingTier
    val listState = rememberLazyListState()

    var showApplyDialog by remember { mutableStateOf(false) }
    var showTroubleshooterSheet by remember { mutableStateOf(false) }
    var showGuideDetailsSheet by remember { mutableStateOf(false) }

    val evaluation = remember(
        state.yokoffingGuide,
        state.security,
        state.privacy,
        state.parentalControl,
        state.settings,
        selectedTier,
    ) {
        evaluateGuideProfile(state, selectedTier)
    }

    PullToRefreshBox(
        isRefreshing = state.isLoadingConfig && state.hasLoadedProfileData,
        onRefresh = onRefresh,
        modifier = Modifier.fillMaxSize(),
    ) {
        when {
            state.configError != null && !state.hasLoadedProfileData -> {
                HomeErrorState(
                    message = state.configError,
                    reloadLabel = strings.reload,
                    onRetry = onRefresh,
                )
            }

            state.isLoadingConfig && !state.hasLoadedProfileData -> {
                SkeletonList(count = 3)
            }

            else -> {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalLazyScrollbar(listState),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(20.dp),
                ) {
                    item {
                        QuietStatusSection(
                            state = state,
                            selectedTier = selectedTier,
                            totalDiffCount = evaluation.totalDiffCount,
                            strings = strings,
                        )
                    }

                    item {
                        ProtectionLevelSection(
                            state = state,
                            selectedTier = selectedTier,
                            evaluation = evaluation,
                            strings = strings,
                            onSelectTier = onSelectTier,
                            onApplyClick = { showApplyDialog = true },
                            onOpenDetails = { showGuideDetailsSheet = true },
                            onSyncGuide = onSyncGuide,
                        )
                    }

                    item {
                        TroubleshooterEntryCard(
                            strings = strings,
                            onClick = {
                                onOpenTroubleshooter()
                                showTroubleshooterSheet = true
                            },
                        )
                    }

                    item {
                        Spacer(modifier = Modifier.height(12.dp))
                    }
                }
            }
        }
    }

    if (showApplyDialog) {
        ApplyYokoffingDialog(
            tier = selectedTier,
            recommendedTldCount = state.yokoffingGuide.recommendedTlds.size,
            isEnglish = isEnglish,
            strings = strings,
            onDismiss = { showApplyDialog = false },
            onConfirm = { includeTlds, includeAllow ->
                showApplyDialog = false
                onApplyFullGuide(selectedTier, includeTlds, includeAllow)
            },
        )
    }

    if (showTroubleshooterSheet) {
        TroubleshooterSheet(
            state = state,
            strings = strings,
            onAllowDomain = onAllowDomainQuick,
            onApplyDomainPack = onApplyDomainPack,
            onResetToSetAndForget = {
                showTroubleshooterSheet = false
                onResetToSetAndForget()
            },
            onRefreshRecent = onOpenTroubleshooter,
            onDismiss = { showTroubleshooterSheet = false },
        )
    }

    if (showGuideDetailsSheet) {
        GuideDetailsSheet(
            state = state,
            tier = selectedTier,
            evaluation = evaluation,
            strings = strings,
            onToggleSectionBoolean = onToggleSectionBoolean,
            onApplyBlocklistTier = onApplyBlocklistTier,
            onUpdateLogLocation = onUpdateLogLocation,
            onApplyTldPack = onApplyTldPack,
            onToggleTld = onToggleTld,
            onApplyDomainPack = onApplyDomainPack,
            onSyncGuide = onSyncGuide,
            onDismiss = { showGuideDetailsSheet = false },
        )
    }
}

@Composable
private fun HomeErrorState(
    message: String,
    reloadLabel: String,
    onRetry: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        TonalGroup {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.ErrorOutline,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(32.dp),
                )
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Button(onClick = onRetry) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(reloadLabel)
                }
            }
        }
    }
}

@Composable
private fun QuietStatusSection(
    state: AppUiState,
    selectedTier: YokoffingTier,
    totalDiffCount: Int,
    strings: AppStrings,
) {
    val isEnglish = strings.isEnglish
    val numberFmt = remember(isEnglish) {
        NumberFormat.getIntegerInstance(
            if (isEnglish) Locale.ENGLISH else Locale.forLanguageTag("id-ID"),
        )
    }
    val isAligned = totalDiffCount == 0
    val statusColor = if (isAligned) {
        Color(0xFF2E7D32)
    } else {
        MaterialTheme.colorScheme.tertiary
    }

    val breakageWarnings = remember(
        state.security,
        state.privacy,
        state.settings,
        state.parentalControl,
        isEnglish,
    ) {
        buildList {
            if (state.security.valueFor("nrd")) {
                add(if (isEnglish) "Newly Registered Domains" else "Domain Baru (NRD)")
            }
            if (state.privacy.valueFor("disguisedTrackers")) {
                add(if (isEnglish) "Disguised Third-Party Trackers" else "Pelacak Tersamar")
            }
            if (state.settings.valueFor("blockPage.enabled")) {
                add(if (isEnglish) "Block Page" else "Halaman Blokir")
            }
            if (state.parentalControl.valueFor("blockBypass")) {
                add(if (isEnglish) "Block Bypass Methods" else "Blokir Metode Bypass")
            }
        }
    }

    TonalGroup {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            StatusDot(color = statusColor)
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = if (isAligned) strings.statusProtected else strings.statusCustom,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = selectedTier.localizedLabel(isEnglish),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "${numberFmt.format(state.analytics.totalQueries)} ${strings.queriesLabel}",
                    style = MaterialTheme.typography.labelLarge,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Medium,
                )
                Text(
                    text = "${numberFmt.format(state.analytics.blockedQueries)} ${strings.blockedLabel}",
                    style = MaterialTheme.typography.labelMedium,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        GroupDivider()

        val appsSafe = breakageWarnings.isEmpty()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            StatusDot(
                color = if (appsSafe) Color(0xFF2E7D32) else Color(0xFFEF6C00),
            )
            Text(
                text = if (appsSafe) {
                    strings.dailyAppsSafe
                } else {
                    "${strings.dailyAppsCheckWarningPrefix} ${breakageWarnings.joinToString(", ")}"
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun ProtectionLevelSection(
    state: AppUiState,
    selectedTier: YokoffingTier,
    evaluation: GuideEvaluationSummary,
    strings: AppStrings,
    onSelectTier: (YokoffingTier) -> Unit,
    onApplyClick: () -> Unit,
    onOpenDetails: () -> Unit,
    onSyncGuide: () -> Unit,
) {
    val isEnglish = strings.isEnglish
    val tiers = YokoffingTier.entries

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionHeader(
            title = strings.protectionLevelHeader,
            subtitle = strings.protectionLevelSubtitle,
        )

        TonalGroup {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    tiers.forEachIndexed { index, tier ->
                        SegmentedButton(
                            shape = SegmentedButtonDefaults.itemShape(
                                index = index,
                                count = tiers.size,
                            ),
                            selected = tier == selectedTier,
                            onClick = { onSelectTier(tier) },
                            label = {
                                Text(
                                    text = tier.localizedShortLabel(isEnglish),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            },
                        )
                    }
                }

                Text(
                    text = selectedTier.localizedSubtitle(isEnglish),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                val diffCount = evaluation.totalDiffCount
                when {
                    state.isApplyingGuidePreset -> {
                        Button(
                            onClick = {},
                            enabled = false,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(strings.applyingPreset)
                        }
                    }

                    diffCount == 0 -> {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = Color(0xFF2E7D32),
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = strings.profileAlreadyMatches,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }

                    else -> {
                        Button(
                            onClick = onApplyClick,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            Text(
                                text = "${strings.applyPresetPrefix} ${selectedTier.localizedLabel(isEnglish)} ($diffCount)",
                            )
                        }
                    }
                }
            }

            GroupDivider()

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenDetails)
                    .padding(start = 16.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Tune,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${strings.reviewGuideDetails} (${evaluation.matchedToggleCount}/${evaluation.actionableToggleCount})",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                    )
                    val relativeSync = formatRelativeSyncTime(
                        epochMillis = state.yokoffingGuide.lastSyncedAtMillis,
                        isEnglish = isEnglish,
                    )
                    Text(
                        text = "${state.yokoffingGuide.source.localizedLabel(isEnglish)} · ${strings.guideSyncedCaptionPrefix} $relativeSync",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(
                    onClick = onSyncGuide,
                    enabled = !state.isSyncingGuide,
                ) {
                    if (state.isSyncingGuide) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Sync,
                            contentDescription = strings.refresh,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TroubleshooterEntryCard(
    strings: AppStrings,
    onClick: () -> Unit,
) {
    TonalGroup(
        containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.HealthAndSafety,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = strings.troubleshooterTitle,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                )
                Text(
                    text = strings.troubleshooterSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f),
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = strings.troubleshooterOpenAction,
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
            )
        }
    }
}

@Composable
private fun ApplyYokoffingDialog(
    tier: YokoffingTier,
    recommendedTldCount: Int,
    isEnglish: Boolean,
    strings: AppStrings,
    onDismiss: () -> Unit,
    onConfirm: (includeTlds: Boolean, includeAllowlist: Boolean) -> Unit,
) {
    var includeTlds by remember(tier) { mutableStateOf(tier == YokoffingTier.STRICT) }
    var includeAllowlist by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("${strings.applyDialogTitle}: ${tier.localizedLabel(isEnglish)}")
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = tier.localizedSubtitle(isEnglish),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { includeTlds = !includeTlds }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Checkbox(
                        checked = includeTlds,
                        onCheckedChange = { includeTlds = it },
                    )
                    Column(modifier = Modifier.padding(start = 6.dp, top = 8.dp)) {
                        Text(
                            text = "$recommendedTldCount ${strings.applyDialogTldTitleSuffix}",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                        )
                        Text(
                            text = strings.applyDialogTldSubtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { includeAllowlist = !includeAllowlist }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Checkbox(
                        checked = includeAllowlist,
                        onCheckedChange = { includeAllowlist = it },
                    )
                    Column(modifier = Modifier.padding(start = 6.dp, top = 8.dp)) {
                        Text(
                            text = strings.applyDialogAllowTitle,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                        )
                        Text(
                            text = strings.applyDialogAllowSubtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                Text(
                    text = strings.applyDialogWebNote,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = {
            Button(onClick = { onConfirm(includeTlds, includeAllowlist) }) {
                Text(strings.applyNow)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancel)
            }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TroubleshooterSheet(
    state: AppUiState,
    strings: AppStrings,
    onAllowDomain: (String) -> Unit,
    onApplyDomainPack: (YokoffingDomainPack, Boolean) -> Unit,
    onResetToSetAndForget: () -> Unit,
    onRefreshRecent: () -> Unit,
    onDismiss: () -> Unit,
) {
    val isEnglish = strings.isEnglish
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val listState = rememberLazyListState()
    val recentBlocked = remember(state.recentBlockedLogs) {
        state.recentBlockedLogs.distinctBy { it.domain.lowercase() }.take(8)
    }
    val allowPacks = state.yokoffingGuide.allowlistPacks
    val activeAllowDomains = remember(state.allowlist) {
        state.allowlist.filter { it.active }.map { it.id.lowercase() }.toSet()
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxWidth()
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

                Spacer(modifier = Modifier.height(4.dp))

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
                            Text(
                                text = strings.noRecentBlocked,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(16.dp),
                            )
                        }

                        else -> {
                            recentBlocked.forEachIndexed { index, entry ->
                                val alreadyAllowed = entry.domain.lowercase() in activeAllowDomains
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
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        val timeText = formatLogTimestamp(entry.timestamp, isEnglish)
                                        val reasonText = entry.reasons.firstOrNull()
                                        Text(
                                            text = listOfNotNull(timeText, reasonText).joinToString(" · "),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }

                                    FilledTonalButton(
                                        onClick = { onAllowDomain(entry.domain) },
                                        enabled = !alreadyAllowed,
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    ) {
                                        Text(
                                            text = strings.allow,
                                            style = MaterialTheme.typography.labelMedium,
                                        )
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
                    SectionHeader(title = strings.commonAppFixesHeader)
                    Spacer(modifier = Modifier.height(6.dp))
                    TonalGroup {
                        allowPacks.forEachIndexed { index, pack ->
                            val enabledCount = pack.domains.count { it.lowercase() in activeAllowDomains }
                            val allEnabled = pack.domains.isNotEmpty() && enabledCount == pack.domains.size
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = pack.localizedTitle(isEnglish),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                    )
                                    Text(
                                        text = pack.localizedDescription(isEnglish),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Switch(
                                    checked = allEnabled,
                                    onCheckedChange = { onApplyDomainPack(pack, it) },
                                )
                            }
                            if (index < allowPacks.lastIndex) {
                                GroupDivider()
                            }
                        }
                    }
                }
            }

            item {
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
                                text = strings.resetToSetAndForgetSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        FilledTonalButton(onClick = onResetToSetAndForget) {
                            Text(strings.resetAction)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun GuideDetailsSheet(
    state: AppUiState,
    tier: YokoffingTier,
    evaluation: GuideEvaluationSummary,
    strings: AppStrings,
    onToggleSectionBoolean: (String, String, Boolean, String?) -> Unit,
    onApplyBlocklistTier: (YokoffingTier) -> Unit,
    onUpdateLogLocation: (String) -> Unit,
    onApplyTldPack: (List<String>, Boolean) -> Unit,
    onToggleTld: (String, Boolean) -> Unit,
    onApplyDomainPack: (YokoffingDomainPack, Boolean) -> Unit,
    onSyncGuide: () -> Unit,
    onDismiss: () -> Unit,
) {
    val isEnglish = strings.isEnglish
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val listState = rememberLazyListState()
    var filter by remember { mutableStateOf(GuideDetailsFilter.ALL) }

    val filteredToggles = remember(evaluation.evaluatedToggles, filter) {
        when (filter) {
            GuideDetailsFilter.ALL -> evaluation.evaluatedToggles
            GuideDetailsFilter.DIFFERS -> evaluation.evaluatedToggles.filter {
                it.isSupportedByApi && !it.isMatched
            }
            GuideDetailsFilter.LISTS -> emptyList()
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxWidth()
                .verticalLazyScrollbar(listState),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${strings.guideDetailsTitle} (${tier.localizedLabel(isEnglish)})",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = state.yokoffingGuide.source.localizedLabel(isEnglish),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(onClick = onSyncGuide, enabled = !state.isSyncingGuide) {
                        Icon(
                            imageVector = Icons.Rounded.Sync,
                            contentDescription = strings.refresh,
                        )
                    }
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = filter == GuideDetailsFilter.ALL,
                        onClick = { filter = GuideDetailsFilter.ALL },
                        label = { Text(strings.guideDetailsFilterAll) },
                    )
                    FilterChip(
                        selected = filter == GuideDetailsFilter.DIFFERS,
                        onClick = { filter = GuideDetailsFilter.DIFFERS },
                        label = { Text("${strings.guideDetailsFilterDiff} (${evaluation.toggleDiffCount})") },
                    )
                    FilterChip(
                        selected = filter == GuideDetailsFilter.LISTS,
                        onClick = { filter = GuideDetailsFilter.LISTS },
                        label = { Text(strings.guideDetailsFilterLists) },
                    )
                }
            }

            if (filter != GuideDetailsFilter.LISTS) {
                itemsIndexed(
                    items = filteredToggles,
                    key = { _, item -> item.item.id },
                ) { _, eval ->
                    TonalGroup {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            StatusDot(
                                color = when {
                                    !eval.isSupportedByApi -> MaterialTheme.colorScheme.outlineVariant
                                    eval.isMatched -> Color(0xFF2E7D32)
                                    else -> Color(0xFFEF6C00)
                                },
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Text(
                                    text = eval.item.title,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                )
                                Text(
                                    text = eval.item.localizedRationale(isEnglish),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                val statusText = when {
                                    !eval.isSupportedByApi -> strings.manualOnWebStatus
                                    eval.isMatched -> strings.matchedStatus
                                    else -> "${strings.differsStatus} · ${strings.suggestionPrefix} ${
                                        if (eval.targetValue) strings.enable else strings.disable
                                    }"
                                }
                                Text(
                                    text = statusText,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                            if (eval.resolvedKey != null && eval.currentValue != null) {
                                Switch(
                                    checked = eval.currentValue,
                                    onCheckedChange = { next ->
                                        onToggleSectionBoolean(
                                            eval.item.section,
                                            eval.resolvedKey,
                                            next,
                                            eval.item.title,
                                        )
                                    },
                                )
                            }
                        }
                    }
                }
            }

            if (filter != GuideDetailsFilter.DIFFERS) {
                item {
                    SectionHeader(title = strings.blocklistsHeader)
                    Spacer(modifier = Modifier.height(6.dp))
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
                                    text = evaluation.blocklistPlan.recommendedBlocklistIds.joinToString(" + "),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Medium,
                                )
                                Text(
                                    text = evaluation.blocklistPlan.localizedRationale(isEnglish),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            FilledTonalButton(
                                onClick = { onApplyBlocklistTier(tier) },
                                enabled = !evaluation.isBlocklistMatched && !state.isApplyingGuidePreset,
                            ) {
                                Text(
                                    if (evaluation.isBlocklistMatched) strings.matchedStatus else strings.apply,
                                )
                            }
                        }
                    }
                }

                val targetLoc = state.yokoffingGuide.recommendedLogLocation
                if (!targetLoc.isNullOrBlank()) {
                    item {
                        SectionHeader(title = strings.logLocationHeader)
                        Spacer(modifier = Modifier.height(6.dp))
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
                                        text = formatLocationLabel(targetLoc, isEnglish),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                    )
                                    Text(
                                        text = formatLocationLabel(state.settings.logLocation, isEnglish),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                FilledTonalButton(
                                    onClick = { onUpdateLogLocation(targetLoc) },
                                    enabled = !evaluation.isLogLocationMatched,
                                ) {
                                    Text(
                                        if (evaluation.isLogLocationMatched) strings.matchedStatus else strings.apply,
                                    )
                                }
                            }
                        }
                    }
                }

                val recTlds = state.yokoffingGuide.recommendedTlds
                if (recTlds.isNotEmpty()) {
                    item {
                        val blockedSet = state.security.normalizedTldSet()
                        val activeCount = recTlds.count { it in blockedSet }
                        SectionHeader(
                            title = "${strings.tldPackTitlePrefix} (${recTlds.size})",
                            subtitle = "$activeCount/${recTlds.size} ${strings.tldPackSubtitleSuffix}",
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        TonalGroup {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    FilledTonalButton(
                                        onClick = { onApplyTldPack(recTlds, true) },
                                        enabled = activeCount < recTlds.size && !state.isApplyingGuidePreset,
                                    ) {
                                        Text(strings.blockAll)
                                    }
                                    TextButton(
                                        onClick = { onApplyTldPack(recTlds, false) },
                                        enabled = activeCount > 0 && !state.isApplyingGuidePreset,
                                    ) {
                                        Text(strings.unblockAll)
                                    }
                                }
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    recTlds.forEach { tld ->
                                        val isBlocked = tld in blockedSet
                                        FilterChip(
                                            selected = isBlocked,
                                            onClick = { onToggleTld(tld, !isBlocked) },
                                            label = {
                                                Text(
                                                    text = ".$tld",
                                                    fontFamily = FontFamily.Monospace,
                                                )
                                            },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (state.yokoffingGuide.denylistPacks.isNotEmpty()) {
                    item {
                        val activeDeny = state.denylist.filter { it.active }.map { it.id.lowercase() }.toSet()
                        SectionHeader(
                            title = strings.nativeTrackingTitle,
                            subtitle = strings.nativeTrackingSubtitle,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        TonalGroup {
                            state.yokoffingGuide.denylistPacks.forEachIndexed { idx, pack ->
                                val enabled = pack.domains.isNotEmpty() && pack.domains.all { it.lowercase() in activeDeny }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = pack.localizedTitle(isEnglish),
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium,
                                        )
                                        Text(
                                            text = pack.localizedDescription(isEnglish),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    Switch(
                                        checked = enabled,
                                        onCheckedChange = { onApplyDomainPack(pack, it) },
                                    )
                                }
                                if (idx < state.yokoffingGuide.denylistPacks.lastIndex) {
                                    GroupDivider()
                                }
                            }
                        }
                    }
                }
            }

            item {
                TextButton(
                    onClick = {
                        runCatching {
                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(state.yokoffingGuide.repoUrl))
                            context.startActivity(intent)
                        }
                    },
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.openGitHubRepo)
                }
            }
        }
    }
}

private fun evaluateGuideProfile(
    state: AppUiState,
    tier: YokoffingTier,
): GuideEvaluationSummary {
    val guide = state.yokoffingGuide
    val claimedKeysBySection = guide.toggles
        .filter { !it.apiKey.isNullOrBlank() }
        .groupBy { it.section }
        .mapValues { (_, items) -> items.mapNotNull { it.apiKey }.toSet() }

    val evaluated = guide.toggles.map { item ->
        val liveKeys = when (item.section) {
            "security" -> state.security.boolToggles.keys
            "privacy" -> state.privacy.boolToggles.keys
            "parentalControl" -> state.parentalControl.boolToggles.keys
            "settings" -> state.settings.boolToggles.keys
            else -> emptySet()
        }
        val excluded = if (item.apiKey.isNullOrBlank()) claimedKeysBySection[item.section].orEmpty() else emptySet()
        val resolvedKey = item.resolveApiKey(liveKeys, excluded)
        val currentValue = resolvedKey?.let { key ->
            when (item.section) {
                "security" -> state.security.valueFor(key)
                "privacy" -> state.privacy.valueFor(key)
                "parentalControl" -> state.parentalControl.valueFor(key)
                "settings" -> state.settings.valueFor(key)
                else -> null
            }
        }
        EvaluatedToggle(
            item = item,
            resolvedKey = resolvedKey,
            currentValue = currentValue,
            targetValue = item.targetValueFor(tier),
        )
    }

    val actionable = evaluated.filter { it.isSupportedByApi }
    val matched = actionable.count { it.isMatched }
    val diffToggles = actionable.count { !it.isMatched }

    val blocklistPlan = guide.blocklistPlanFor(tier)
    val desiredBlocklists = blocklistPlan.recommendedBlocklistIds.toSet()
    val missingBlocklists = blocklistPlan.recommendedBlocklistIds.filterNot {
        it in state.privacy.activeBlocklistIds
    }
    val extraManagedBlocklists = state.privacy.activeBlocklistIds.filter { id ->
        id !in desiredBlocklists && (
            (blocklistPlan.removeNextDnsRecommended && id == "nextdns-recommended") ||
                id in YokoffingGuideData.MANAGED_HAGEZI_AND_DEFAULT_BLOCKLISTS
            )
    }
    val targetLogLocation = guide.recommendedLogLocation
        ?.takeIf { !it.equals(state.settings.logLocation, ignoreCase = true) }

    return GuideEvaluationSummary(
        evaluatedToggles = evaluated,
        blocklistPlan = blocklistPlan,
        missingBlocklists = missingBlocklists,
        extraManagedBlocklists = extraManagedBlocklists,
        targetLogLocation = targetLogLocation,
        toggleDiffCount = diffToggles,
        matchedToggleCount = matched,
        actionableToggleCount = actionable.size,
    )
}
