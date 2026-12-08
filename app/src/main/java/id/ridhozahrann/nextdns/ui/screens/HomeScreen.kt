package id.ridhozahrann.nextdns.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.ridhozahrann.nextdns.core.health.ProfileHealthAuditor
import id.ridhozahrann.nextdns.core.i18n.AppStrings
import id.ridhozahrann.nextdns.core.i18n.LocalStrings
import id.ridhozahrann.nextdns.core.util.formatLocationLabel
import id.ridhozahrann.nextdns.core.util.formatLogTimestamp
import id.ridhozahrann.nextdns.core.util.formatRelativeSyncTime
import id.ridhozahrann.nextdns.core.util.formatRetentionLabel
import id.ridhozahrann.nextdns.data.guide.GuideReferenceRepo
import id.ridhozahrann.nextdns.data.guide.YokoffingBlocklistTierPlan
import id.ridhozahrann.nextdns.data.guide.YokoffingDomainPack
import id.ridhozahrann.nextdns.data.guide.YokoffingGuideData
import id.ridhozahrann.nextdns.data.guide.YokoffingTier
import id.ridhozahrann.nextdns.data.guide.YokoffingToggleItem
import id.ridhozahrann.nextdns.data.model.DomainListType
import id.ridhozahrann.nextdns.data.model.HealthFixAction
import id.ridhozahrann.nextdns.data.model.ProfileHealthReport
import id.ridhozahrann.nextdns.ui.components.DomainPackRow
import id.ridhozahrann.nextdns.ui.components.GroupDivider
import id.ridhozahrann.nextdns.ui.components.HealthCheckSheet
import id.ridhozahrann.nextdns.ui.components.RegionalBlocklistSection
import id.ridhozahrann.nextdns.ui.components.RollbackSnapshotsSheet
import id.ridhozahrann.nextdns.ui.components.SectionHeader
import id.ridhozahrann.nextdns.ui.components.SkeletonList
import id.ridhozahrann.nextdns.ui.components.TonalGroup
import id.ridhozahrann.nextdns.ui.components.verticalLazyScrollbar
import id.ridhozahrann.nextdns.ui.state.AppUiState
import id.ridhozahrann.nextdns.ui.theme.NextDnsThemeTokens
import java.text.NumberFormat
import java.util.Locale

private enum class GuideDetailsFilter {
    ALL,
    DIFFERS,
    LISTS,
}

internal data class EvaluatedToggle(
    val item: YokoffingToggleItem,
    val resolvedKey: String?,
    val currentValue: Boolean?,
    val targetValue: Boolean,
) {
    val isSupportedByApi: Boolean get() = resolvedKey != null
    val isMatched: Boolean get() = currentValue != null && currentValue == targetValue
}

internal data class GuideEvaluationSummary(
    val evaluatedToggles: List<EvaluatedToggle>,
    val blocklistPlan: YokoffingBlocklistTierPlan,
    val missingBlocklists: List<String>,
    val extraManagedBlocklists: List<String>,
    val hasRecommendedLogLocation: Boolean,
    val targetLogLocation: String?,
    val hasRecommendedLogRetention: Boolean,
    val targetLogRetention: Int?,
    val hasParentalCategoriesCheck: Boolean,
    val missingParentalCategories: List<String>,
    val extraManagedParentalCategories: List<String>,
    val requiresTldPack: Boolean,
    val missingRequiredTlds: List<String>,
    val hasGuideExtrasCheck: Boolean,
    val extraGuideNativeIds: List<String>,
    val extraGuideParentalServiceIds: List<String>,
    val toggleDiffCount: Int,
    val matchedToggleCount: Int,
    val actionableToggleCount: Int,
) {
    val isBlocklistMatched: Boolean
        get() = missingBlocklists.isEmpty() && extraManagedBlocklists.isEmpty()

    val isLogLocationMatched: Boolean
        get() = targetLogLocation == null

    val isLogRetentionMatched: Boolean
        get() = targetLogRetention == null

    val isParentalCategoriesMatched: Boolean
        get() = missingParentalCategories.isEmpty() && extraManagedParentalCategories.isEmpty()

    val isRequiredTldPackMatched: Boolean
        get() = !requiresTldPack || missingRequiredTlds.isEmpty()

    val isGuideExtrasMatched: Boolean
        get() = extraGuideNativeIds.isEmpty() && extraGuideParentalServiceIds.isEmpty()

    val coreDiffCount: Int
        get() = toggleDiffCount +
            missingBlocklists.size +
            extraManagedBlocklists.size +
            (if (targetLogLocation != null) 1 else 0) +
            (if (targetLogRetention != null) 1 else 0) +
            missingParentalCategories.size +
            extraManagedParentalCategories.size +
            (if (!isRequiredTldPackMatched) 1 else 0)

    val guideExtrasDiffCount: Int
        get() = extraGuideNativeIds.size + extraGuideParentalServiceIds.size

    val totalDiffCount: Int
        get() = coreDiffCount + guideExtrasDiffCount

    val notMatchedItemCount: Int
        get() = toggleDiffCount +
            (if (!isBlocklistMatched) 1 else 0) +
            (if (!isLogLocationMatched) 1 else 0) +
            (if (!isLogRetentionMatched) 1 else 0) +
            (if (!isParentalCategoriesMatched) 1 else 0) +
            (if (!isRequiredTldPackMatched) 1 else 0) +
            (if (!isGuideExtrasMatched) 1 else 0)

    val totalCheckCount: Int
        get() = actionableToggleCount +
            1 +
            (if (hasRecommendedLogLocation) 1 else 0) +
            (if (hasRecommendedLogRetention) 1 else 0) +
            (if (hasParentalCategoriesCheck) 1 else 0) +
            (if (requiresTldPack) 1 else 0) +
            (if (hasGuideExtrasCheck) 1 else 0)

    val matchedCheckCount: Int
        get() = (totalCheckCount - notMatchedItemCount).coerceAtLeast(0)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    state: AppUiState,
    onRefresh: () -> Unit,
    onSelectGuideRepo: (GuideReferenceRepo) -> Unit = {},
    onSelectTier: (YokoffingTier) -> Unit,
    onApplyFullGuide: (YokoffingTier, Boolean, Boolean, Boolean, Boolean) -> Unit,
    onSyncGuide: () -> Unit,
    onToggleSectionBoolean: (String, String, Boolean, String?) -> Unit,
    onToggleBlocklist: (String, Boolean, String) -> Unit = { _, _, _ -> },
    onApplyBlocklistTier: (YokoffingTier) -> Unit,
    onUpdateLogLocation: (String) -> Unit,
    onUpdateLogRetention: (Int) -> Unit = {},
    onToggleParentalCategory: (String, Boolean, String) -> Unit = { _, _, _ -> },
    onApplyTldPack: (List<String>, Boolean) -> Unit,
    onToggleTld: (String, Boolean) -> Unit,
    onApplyDomainPack: (YokoffingDomainPack, Boolean) -> Unit,
    onOpenTroubleshooter: () -> Unit,
    onAllowDomainQuick: (String) -> Unit,
    onResetToSetAndForget: () -> Unit,
    onToggleSinglePackDomain: (DomainListType, String, Boolean) -> Unit = { _, _, _ -> },
    onCopyDomain: (String) -> Unit = {},
    onCheckDnsConnection: () -> Unit = {},
    onApplyHealthFix: (HealthFixAction) -> Unit = {},
    onOpenLogs: (blockedOnly: Boolean) -> Unit = {},
    onPreviewSnapshotDiff: (snapshotId: String) -> id.ridhozahrann.nextdns.core.backup.ProfileConfigDiffSummary? = { null },
    onRestoreSnapshot: (snapshotId: String, onDone: () -> Unit) -> Unit = { _, _ -> },
    onDeleteSnapshot: (snapshotId: String) -> Unit = {},
    listState: LazyListState = rememberLazyListState(),
    onSelectRegionalBlocklistCode: (String?) -> Unit = {},
) {
    val strings = LocalStrings.current
    val isEnglish = strings.isEnglish
    val selectedTier = state.selectedYokoffingTier
    val canEdit = state.activeProfile?.canEditSettings != false

    var showApplyDialog by remember { mutableStateOf(false) }
    var defaultCleanListsInDialog by remember { mutableStateOf(false) }
    var defaultCleanGuideExtrasInDialog by remember { mutableStateOf(false) }
    var showTroubleshooterSheet by remember { mutableStateOf(false) }
    var showGuideDetailsSheet by remember { mutableStateOf(false) }
    var showHealthSheet by remember { mutableStateOf(false) }
    var showRollbackSheet by remember { mutableStateOf(false) }

    val essentialAllowDomains = remember(state.yokoffingGuide) {
        state.yokoffingGuide.allowlistPacks
            .filter { it.isEssential }
            .flatMap { it.domains }
            .distinct()
    }
    val essentialAllowLower = remember(essentialAllowDomains) {
        essentialAllowDomains.map { it.lowercase(Locale.ROOT) }.toSet()
    }
    val extraDenyCount = state.denylist.size
    val extraAllowCount = remember(state.allowlist, essentialAllowLower) {
        state.allowlist.count { it.id.lowercase(Locale.ROOT) !in essentialAllowLower }
    }
    val extraNativeCount = remember(
        state.privacy.activeNativeIds,
        state.yokoffingGuide.clearNativeTrackingWhenApplying,
    ) {
        if (state.yokoffingGuide.clearNativeTrackingWhenApplying) state.privacy.activeNativeIds.size else 0
    }
    val extraParentalServiceCount = remember(
        state.parentalControl.services,
        state.yokoffingGuide.clearParentalServicesWhenApplying,
    ) {
        if (state.yokoffingGuide.clearParentalServicesWhenApplying) {
            state.parentalControl.services.count { it.value }
        } else {
            0
        }
    }
    val extraListCount = extraDenyCount + extraAllowCount + extraNativeCount + extraParentalServiceCount

    val tldsToAdd = remember(state.yokoffingGuide.recommendedTlds, state.security.tlds) {
        val currentTlds = state.security.normalizedTldSet()
        state.yokoffingGuide.recommendedTlds.filterNot { it in currentTlds }
    }
    val allowToAddOrActivate = remember(essentialAllowDomains, state.allowlist) {
        val existingAllowByLower = state.allowlist.associateBy { it.id.lowercase(Locale.ROOT) }
        essentialAllowDomains.filter { d ->
            val existing = existingAllowByLower[d.lowercase(Locale.ROOT)]
            existing == null || !existing.active
        }
    }

    val evaluation = remember(
        state.selectedGuideRepo,
        state.yokoffingGuide,
        state.security,
        state.privacy,
        state.parentalControl,
        state.settings,
        selectedTier,
    ) {
        evaluateGuideProfile(state, selectedTier)
    }

    val healthReport = remember(
        state.security,
        state.privacy,
        state.parentalControl,
        state.settings,
        state.denylist,
        state.allowlist,
        state.selectedGuideRepo,
        selectedTier,
    ) {
        ProfileHealthAuditor.audit(
            security = state.security,
            privacy = state.privacy,
            parentalControl = state.parentalControl,
            settings = state.settings,
            denylist = state.denylist,
            allowlist = state.allowlist,
            guideRepo = state.selectedGuideRepo,
            guideTier = selectedTier,
        )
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
                        .verticalLazyScrollbar(listState, draggable = true),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(20.dp),
                ) {
                    item {
                        val expectsNrdOn = evaluation.evaluatedToggles
                            .firstOrNull { it.resolvedKey == "nrd" || it.item.apiKey == "nrd" }
                            ?.targetValue
                            ?: (state.selectedGuideRepo == GuideReferenceRepo.YOKOFFING &&
                                (selectedTier == YokoffingTier.RECOMMENDED || selectedTier == YokoffingTier.STRICT))
                        QuietStatusSection(
                            state = state,
                            selectedTier = selectedTier,
                            expectsNrdOn = expectsNrdOn,
                            totalDiffCount = evaluation.totalDiffCount,
                            healthReport = healthReport,
                            strings = strings,
                            onOpenLogs = onOpenLogs,
                            onOpenHealthCheck = {
                                onCheckDnsConnection()
                                showHealthSheet = true
                            },
                        )
                    }

                    item {
                        ProtectionLevelSection(
                            state = state,
                            selectedTier = selectedTier,
                            evaluation = evaluation,
                            extraListCount = extraListCount,
                            strings = strings,
                            onSelectGuideRepo = onSelectGuideRepo,
                            onSelectTier = onSelectTier,
                            onApplyClick = {
                                defaultCleanListsInDialog = false
                                defaultCleanGuideExtrasInDialog = false
                                showApplyDialog = true
                            },
                            onOpenCleanListsClick = {
                                defaultCleanListsInDialog = true
                                defaultCleanGuideExtrasInDialog = false
                                showApplyDialog = true
                            },
                            onOpenDetails = { showGuideDetailsSheet = true },
                            onSyncGuide = onSyncGuide,
                            onOpenRollback = { showRollbackSheet = true },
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
                        Spacer(modifier = Modifier.height(20.dp))
                    }
                }
            }
        }
    }

    if (showApplyDialog) {
        ApplyYokoffingDialog(
            repo = state.selectedGuideRepo,
            guide = state.yokoffingGuide,
            tier = selectedTier,
            evaluation = evaluation,
            recommendedTldCount = state.yokoffingGuide.recommendedTlds.size,
            tldsToAdd = tldsToAdd,
            allowToAddOrActivate = allowToAddOrActivate,
            extraDenyCount = extraDenyCount,
            extraAllowCount = extraAllowCount,
            extraNativeCount = extraNativeCount,
            extraParentalServiceCount = extraParentalServiceCount,
            defaultCleanLists = defaultCleanListsInDialog,
            defaultCleanGuideExtras = defaultCleanGuideExtrasInDialog,
            isEnglish = isEnglish,
            strings = strings,
            onDismiss = { showApplyDialog = false },
            onConfirm = { includeTlds, includeAllow, cleanExtraLists, cleanGuideExtras ->
                showApplyDialog = false
                onApplyFullGuide(selectedTier, includeTlds, includeAllow, cleanExtraLists, cleanGuideExtras)
            },
        )
    }

    if (showTroubleshooterSheet) {
        TroubleshooterSheet(
            state = state,
            strings = strings,
            onAllowDomain = onAllowDomainQuick,
            onApplyDomainPack = onApplyDomainPack,
            onToggleSinglePackDomain = onToggleSinglePackDomain,
            onCopyDomain = onCopyDomain,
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
            onToggleBlocklist = onToggleBlocklist,
            onApplyBlocklistTier = onApplyBlocklistTier,
            onUpdateLogLocation = onUpdateLogLocation,
            onUpdateLogRetention = onUpdateLogRetention,
            onToggleParentalCategory = onToggleParentalCategory,
            onApplyTldPack = onApplyTldPack,
            onToggleTld = onToggleTld,
            onApplyDomainPack = onApplyDomainPack,
            onToggleSinglePackDomain = onToggleSinglePackDomain,
            onCopyDomain = onCopyDomain,
            onSyncGuide = onSyncGuide,
            onSelectRegionalBlocklistCode = onSelectRegionalBlocklistCode,
            onOpenCleanGuideExtras = {
                showGuideDetailsSheet = false
                defaultCleanListsInDialog = false
                defaultCleanGuideExtrasInDialog = true
                showApplyDialog = true
            },
            onDismiss = { showGuideDetailsSheet = false },
        )
    }

    if (showHealthSheet) {
        HealthCheckSheet(
            state = state,
            report = healthReport,
            onRetestConnection = onCheckDnsConnection,
            onApplyFix = onApplyHealthFix,
            onCopyHostname = onCopyDomain,
            onResetToSetAndForget = {
                showHealthSheet = false
                onResetToSetAndForget()
            },
            onDismiss = { showHealthSheet = false },
        )
    }

    if (showRollbackSheet) {
        RollbackSnapshotsSheet(
            snapshots = state.profileSnapshots,
            canEdit = canEdit,
            isBusy = state.isApplyingGuidePreset,
            onPreviewSnapshotDiff = onPreviewSnapshotDiff,
            onRestoreSnapshot = onRestoreSnapshot,
            onDeleteSnapshot = onDeleteSnapshot,
            onDismiss = { showRollbackSheet = false },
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
    expectsNrdOn: Boolean,
    totalDiffCount: Int,
    healthReport: ProfileHealthReport,
    strings: AppStrings,
    onOpenLogs: (blockedOnly: Boolean) -> Unit,
    onOpenHealthCheck: () -> Unit,
) {
    val isEnglish = strings.isEnglish
    val semantic = NextDnsThemeTokens.semantic
    val numberFmt = remember(isEnglish) {
        NumberFormat.getIntegerInstance(
            if (isEnglish) Locale.ENGLISH else Locale.forLanguageTag("id-ID"),
        )
    }
    val isAligned = totalDiffCount == 0
    val statusColor = if (isAligned) {
        semantic.success
    } else {
        MaterialTheme.colorScheme.tertiary
    }

    val breakageWarnings = remember(
        state.security,
        state.privacy,
        state.settings,
        state.parentalControl,
        expectsNrdOn,
        strings,
    ) {
        buildList {
            if (state.security.valueFor("nrd") && !expectsNrdOn) add(strings.warningNrdLabel)
            if (state.privacy.valueFor("disguisedTrackers")) add(strings.warningDisguisedTrackersLabel)
            if (state.settings.valueFor("blockPage.enabled")) add(strings.warningBlockPageLabel)
            if (state.parentalControl.valueFor("blockBypass")) add(strings.warningBlockBypassLabel)
        }
    }

    val (healthColor, healthLabel) = when {
        healthReport.warningCount == 0 && healthReport.score >= 90 ->
            semantic.success to strings.healthScoreGoodLabel
        healthReport.warningCount == 0 ->
            MaterialTheme.colorScheme.primary to strings.healthScoreFairLabel
        else ->
            semantic.warning to strings.healthScoreNeedsAttentionLabel
    }

    TonalGroup {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = statusColor.copy(alpha = 0.14f),
                modifier = Modifier.size(36.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (isAligned) Icons.Rounded.CheckCircle else Icons.Rounded.Tune,
                        contentDescription = if (isAligned) strings.statusProtected else strings.statusCustom,
                        tint = statusColor,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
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
                    text = "${state.selectedGuideRepo.displayName} · ${selectedTier.localizedLabel(isEnglish, state.selectedGuideRepo)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Surface(
                onClick = { onOpenLogs(state.analytics.blockedQueries > 0) },
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
            ) {
                Column(
                    horizontalAlignment = Alignment.End,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                ) {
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
        }

        GroupDivider()

        val appsSafe = breakageWarnings.isEmpty()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(enabled = !appsSafe, onClick = onOpenHealthCheck)
                .padding(horizontal = 16.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                imageVector = if (appsSafe) Icons.Rounded.CheckCircle else Icons.Rounded.WarningAmber,
                contentDescription = if (appsSafe) strings.dailyAppsSafe else strings.dailyAppsCheckWarningPrefix,
                tint = if (appsSafe) semantic.success else semantic.warning,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = if (appsSafe) {
                    strings.dailyAppsSafe
                } else {
                    "${strings.dailyAppsCheckWarningPrefix}: ${breakageWarnings.joinToString(", ")}"
                },
                style = MaterialTheme.typography.bodySmall,
                lineHeight = 18.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            if (!appsSafe) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = strings.healthCheckEntryTitle,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
            }
        }

        GroupDivider()

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onOpenHealthCheck)
                .padding(horizontal = 16.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.VerifiedUser,
                contentDescription = null,
                tint = healthColor,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = strings.healthCheckEntryTitle,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = healthColor.copy(alpha = 0.12f),
            ) {
                Text(
                    text = "${healthReport.score}/100 · $healthLabel",
                    style = MaterialTheme.typography.labelSmall,
                    color = healthColor,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
private fun ProtectionLevelSection(
    state: AppUiState,
    selectedTier: YokoffingTier,
    evaluation: GuideEvaluationSummary,
    extraListCount: Int,
    strings: AppStrings,
    onSelectGuideRepo: (GuideReferenceRepo) -> Unit,
    onSelectTier: (YokoffingTier) -> Unit,
    onApplyClick: () -> Unit,
    onOpenCleanListsClick: () -> Unit,
    onOpenDetails: () -> Unit,
    onSyncGuide: () -> Unit,
    onOpenRollback: () -> Unit,
) {
    val isEnglish = strings.isEnglish
    val semantic = NextDnsThemeTokens.semantic
    val selectedRepo = state.selectedGuideRepo
    val repos = GuideReferenceRepo.entries
    val tiers = YokoffingTier.entries
    var repoMenuExpanded by remember { mutableStateOf(false) }
    val arrowRotation by animateFloatAsState(
        targetValue = if (repoMenuExpanded) 180f else 0f,
        animationSpec = tween(durationMillis = 180),
        label = "repoArrowRotation",
    )
    val presetSummary = remember(state.yokoffingGuide, selectedTier, isEnglish) {
        state.yokoffingGuide.presetSummaryFor(selectedTier, isEnglish)
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = strings.protectionLevelHeader,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            Box {
                Surface(
                    onClick = { repoMenuExpanded = true },
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = RoundedCornerShape(999.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(start = 12.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = selectedRepo.displayName,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Icon(
                            imageVector = Icons.Rounded.ArrowDropDown,
                            contentDescription = strings.guideReferenceLabel,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier
                                .size(16.dp)
                                .rotate(arrowRotation),
                        )
                    }
                }

                DropdownMenu(
                    expanded = repoMenuExpanded,
                    onDismissRequest = { repoMenuExpanded = false },
                ) {
                    repos.forEach { repo ->
                        val isSelected = repo == selectedRepo
                        DropdownMenuItem(
                            text = {
                                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                    Text(
                                        text = repo.displayName,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                    )
                                    Text(
                                        text = repo.repoSlug,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            },
                            trailingIcon = if (isSelected) {
                                {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            } else {
                                null
                            },
                            onClick = {
                                repoMenuExpanded = false
                                onSelectGuideRepo(repo)
                            },
                        )
                    }
                }
            }
        }

        TonalGroup {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .animateContentSize(animationSpec = spring(stiffness = Spring.StiffnessMediumLow))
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
                            icon = {},
                            label = {
                                Text(
                                    text = tier.localizedShortLabel(isEnglish, selectedRepo),
                                    style = MaterialTheme.typography.labelMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            },
                        )
                    }
                }

                AnimatedContent(
                    targetState = presetSummary,
                    transitionSpec = {
                        fadeIn(animationSpec = tween(180)) togetherWith fadeOut(animationSpec = tween(120))
                    },
                    label = "presetSummaryTransition",
                ) { summary ->
                    Text(
                        text = buildAnnotatedString {
                            if (summary.techHighlights.isNotBlank()) {
                                withStyle(
                                    SpanStyle(
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    ),
                                ) {
                                    append(summary.techHighlights)
                                }
                                append(" · ")
                            }
                            append(summary.roleSummary)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        lineHeight = 18.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                val syncWarning = state.guideSyncWarning
                if (!syncWarning.isNullOrBlank()) {
                    Surface(
                        color = semantic.warningContainer,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.WarningAmber,
                                contentDescription = null,
                                tint = semantic.warning,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = "${strings.guideFallbackNoticePrefix} $syncWarning",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(
                                onClick = onSyncGuide,
                                enabled = !state.isSyncingGuide,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            ) {
                                Text(
                                    text = strings.guideRetrySyncAction,
                                    style = MaterialTheme.typography.labelSmall,
                                )
                            }
                        }
                    }
                }

                val canEdit = state.activeProfile?.canEditSettings != false
                val diffCount = evaluation.totalDiffCount
                when {
                    state.isApplyingGuidePreset -> {
                        Button(
                            onClick = {},
                            enabled = false,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 46.dp),
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(state.applyProgressLabel ?: strings.applyingPreset)
                        }
                    }

                    diffCount == 0 -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = semantic.success,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = strings.profileAlreadyMatches,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (canEdit && extraListCount > 0) {
                                TextButton(
                                    onClick = onOpenCleanListsClick,
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                ) {
                                    Text(
                                        text = String.format(java.util.Locale.ROOT, strings.cleanExtraItemsFormat, extraListCount),
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }

                    else -> {
                        Button(
                            onClick = onApplyClick,
                            enabled = canEdit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 46.dp),
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            Text(
                                text = "${strings.applyPresetPrefix} ${selectedTier.localizedLabel(isEnglish, selectedRepo)} ($diffCount)",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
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
                    .padding(start = 16.dp, end = 12.dp, top = 13.dp, bottom = 13.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Tune,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = strings.reviewGuideDetails,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val allChecksMatched = evaluation.totalCheckCount > 0 &&
                    evaluation.matchedCheckCount == evaluation.totalCheckCount
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (allChecksMatched) {
                        semantic.success.copy(alpha = 0.12f)
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    },
                ) {
                    Text(
                        text = "${evaluation.matchedCheckCount}/${evaluation.totalCheckCount}",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.SemiBold,
                        color = if (allChecksMatched) {
                            semantic.success
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        maxLines = 1,
                    )
                }
                if (state.profileSnapshots.isNotEmpty()) {
                    IconButton(
                        onClick = onOpenRollback,
                        enabled = !state.isApplyingGuidePreset,
                        modifier = Modifier.size(32.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.History,
                            contentDescription = strings.rollbackHistoryTitle,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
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
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.10f),
                modifier = Modifier.size(36.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.HealthAndSafety,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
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
                    lineHeight = 18.sp,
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
    repo: GuideReferenceRepo,
    guide: YokoffingGuideData,
    tier: YokoffingTier,
    evaluation: GuideEvaluationSummary,
    recommendedTldCount: Int,
    tldsToAdd: List<String>,
    allowToAddOrActivate: List<String>,
    extraDenyCount: Int,
    extraAllowCount: Int,
    extraNativeCount: Int,
    extraParentalServiceCount: Int,
    defaultCleanLists: Boolean = false,
    defaultCleanGuideExtras: Boolean = false,
    isEnglish: Boolean,
    strings: AppStrings,
    onDismiss: () -> Unit,
    onConfirm: (
        includeTlds: Boolean,
        includeAllowlist: Boolean,
        cleanExtraLists: Boolean,
        cleanGuideExtras: Boolean,
    ) -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    val semantic = NextDnsThemeTokens.semantic
    var includeTlds by remember(repo, tier, recommendedTldCount) {
        mutableStateOf(recommendedTldCount > 0 && tier == YokoffingTier.STRICT)
    }
    var includeAllowlist by remember { mutableStateOf(true) }
    val hasExtraLists = extraDenyCount > 0 || extraAllowCount > 0
    val hasGuideExtras = extraNativeCount > 0 || extraParentalServiceCount > 0
    var cleanExtraLists by remember(repo, tier, defaultCleanLists, hasExtraLists) {
        mutableStateOf(defaultCleanLists && hasExtraLists)
    }
    var cleanGuideExtras by remember(repo, tier, defaultCleanLists, defaultCleanGuideExtras, hasGuideExtras, evaluation.coreDiffCount) {
        mutableStateOf(hasGuideExtras && (defaultCleanGuideExtras || (defaultCleanLists && !hasExtraLists) || evaluation.coreDiffCount == 0))
    }
    var showDiffPreview by remember { mutableStateOf(false) }

    val effectiveIncludeTlds = recommendedTldCount > 0 && includeTlds
    val effectiveCleanLists = hasExtraLists && cleanExtraLists
    val effectiveCleanExtras = hasGuideExtras && cleanGuideExtras

    val diffToggles = remember(evaluation) {
        evaluation.evaluatedToggles.filter { it.isSupportedByApi && !it.isMatched }
    }
    val plannedChangeCount = remember(
        evaluation,
        diffToggles,
        effectiveIncludeTlds,
        tldsToAdd,
        includeAllowlist,
        allowToAddOrActivate,
        effectiveCleanLists,
        extraDenyCount,
        extraAllowCount,
        effectiveCleanExtras,
        extraNativeCount,
        extraParentalServiceCount,
    ) {
        diffToggles.size +
            evaluation.missingBlocklists.size +
            evaluation.extraManagedBlocklists.size +
            evaluation.missingParentalCategories.size +
            evaluation.extraManagedParentalCategories.size +
            (if (evaluation.targetLogLocation != null) 1 else 0) +
            (if (evaluation.targetLogRetention != null) 1 else 0) +
            (if (effectiveIncludeTlds) tldsToAdd.size else 0) +
            (if (includeAllowlist) allowToAddOrActivate.size else 0) +
            (if (effectiveCleanLists) extraDenyCount + extraAllowCount else 0) +
            (if (effectiveCleanExtras) extraNativeCount + extraParentalServiceCount else 0)
    }

    val plannedSummaryParts = remember(
        evaluation,
        diffToggles,
        effectiveIncludeTlds,
        tldsToAdd,
        includeAllowlist,
        allowToAddOrActivate,
        effectiveCleanLists,
        extraDenyCount,
        extraAllowCount,
        effectiveCleanExtras,
        extraNativeCount,
        extraParentalServiceCount,
        strings,
    ) {
        val diffBySection = diffToggles.groupingBy { it.item.section }.eachCount()
        buildList {
            val secCount = diffBySection["security"] ?: 0
            if (secCount > 0) add("${strings.summarySecurityPrefix} ($secCount)")
            val privCount = (diffBySection["privacy"] ?: 0) +
                evaluation.missingBlocklists.size +
                evaluation.extraManagedBlocklists.size
            if (privCount > 0) add("${strings.summaryPrivacyBlocklistsPrefix} ($privCount)")
            val parCount = (diffBySection["parentalControl"] ?: 0) +
                evaluation.missingParentalCategories.size +
                evaluation.extraManagedParentalCategories.size
            if (parCount > 0) add("${strings.summaryParentalPrefix} ($parCount)")
            val setCount = (diffBySection["settings"] ?: 0) +
                (if (evaluation.targetLogLocation != null) 1 else 0) +
                (if (evaluation.targetLogRetention != null) 1 else 0)
            if (setCount > 0) add("${strings.summarySettingsLogsPrefix} ($setCount)")
            if (effectiveIncludeTlds && tldsToAdd.isNotEmpty()) {
                add("${strings.summaryTldsPrefix} (+${tldsToAdd.size})")
            }
            if (includeAllowlist && allowToAddOrActivate.isNotEmpty()) {
                add("${strings.summaryAllowlistPrefix} (+${allowToAddOrActivate.size})")
            }
            if (effectiveCleanLists && (extraDenyCount + extraAllowCount) > 0) {
                add("${strings.summaryListCleanupPrefix} (-${extraDenyCount + extraAllowCount})")
            }
            if (effectiveCleanExtras && (extraNativeCount + extraParentalServiceCount) > 0) {
                add("${strings.summaryGuideExtrasPrefix} (-${extraNativeCount + extraParentalServiceCount})")
            }
        }
    }

    val previewLines = remember(
        diffToggles,
        evaluation,
        effectiveIncludeTlds,
        tldsToAdd,
        includeAllowlist,
        allowToAddOrActivate,
        effectiveCleanLists,
        extraDenyCount,
        extraAllowCount,
        effectiveCleanExtras,
        isEnglish,
        strings,
    ) {
        buildList {
            diffToggles.forEach { eval ->
                val stateLabel = if (eval.targetValue) strings.enable else strings.disable
                add("~" to "${eval.item.title} -> $stateLabel")
            }
            evaluation.missingBlocklists.forEach { add("+" to "Blocklist: $it") }
            evaluation.extraManagedBlocklists.forEach { add("-" to "Blocklist: $it") }
            evaluation.missingParentalCategories.forEach { add("+" to "${strings.summaryParentalPrefix}: $it") }
            evaluation.extraManagedParentalCategories.forEach { add("-" to "${strings.summaryParentalPrefix}: $it") }
            evaluation.targetLogLocation?.let {
                add("~" to "${strings.logLocationHeader}: ${formatLocationLabel(it, isEnglish)}")
            }
            evaluation.targetLogRetention?.let {
                add("~" to "${strings.logRetentionHeader}: ${formatRetentionLabel(it, isEnglish)}")
            }
            if (effectiveIncludeTlds && tldsToAdd.isNotEmpty()) {
                val sample = tldsToAdd.take(4).joinToString(", ") { ".$it" }
                val rest = if (tldsToAdd.size > 4) " (+${tldsToAdd.size - 4})" else ""
                add("+" to "${strings.summaryTldsPrefix} (${tldsToAdd.size}): $sample$rest")
            }
            if (includeAllowlist && allowToAddOrActivate.isNotEmpty()) {
                add("+" to "${strings.summaryAllowlistPrefix}: ${allowToAddOrActivate.joinToString(", ")}")
            }
            if (effectiveCleanLists) {
                if (extraDenyCount > 0) add("-" to "$extraDenyCount Denylist")
                if (extraAllowCount > 0) add("-" to "$extraAllowCount ${strings.applyDialogExtraAllowUnit}")
            }
            if (effectiveCleanExtras) {
                evaluation.extraGuideNativeIds.forEach { add("-" to "${strings.applyDialogNativeTrackerUnit}: $it") }
                evaluation.extraGuideParentalServiceIds.forEach { add("-" to "${strings.applyDialogParentalServiceUnit}: $it") }
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("${strings.applyDialogTitle}: ${repo.displayName} — ${tier.localizedLabel(isEnglish, repo)}")
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                val presetSummary = remember(guide, tier, isEnglish) {
                    guide.presetSummaryFor(tier, isEnglish)
                }
                Text(
                    text = buildAnnotatedString {
                        if (presetSummary.techHighlights.isNotBlank()) {
                            withStyle(
                                SpanStyle(
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                ),
                            ) {
                                append(presetSummary.techHighlights)
                            }
                            append(" · ")
                        }
                        append(presetSummary.roleSummary)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    lineHeight = 18.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = strings.applyDialogSummaryHeader,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = if (plannedSummaryParts.isNotEmpty()) {
                                plannedSummaryParts.joinToString(" · ")
                            } else {
                                strings.applyDialogNoChangesSelected
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (previewLines.isNotEmpty()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { showDiffPreview = !showDiffPreview }
                                    .padding(top = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = "${strings.applyDialogPreviewToggle} ($plannedChangeCount)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Medium,
                                )
                                Icon(
                                    imageVector = if (showDiffPreview) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                            AnimatedVisibility(visible = showDiffPreview) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 4.dp),
                                    verticalArrangement = Arrangement.spacedBy(3.dp),
                                ) {
                                    previewLines.forEach { (op, detail) ->
                                        val opColor = when (op) {
                                            "+" -> semantic.success
                                            "-" -> MaterialTheme.colorScheme.error
                                            else -> MaterialTheme.colorScheme.primary
                                        }
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalAlignment = Alignment.Top,
                                        ) {
                                            Text(
                                                text = op,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontFamily = FontFamily.Monospace,
                                                fontWeight = FontWeight.Bold,
                                                color = opColor,
                                            )
                                            Text(
                                                text = detail,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (recommendedTldCount > 0) {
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

                if (hasExtraLists) {
                    val countPhrase = buildList {
                        if (extraDenyCount > 0) add("$extraDenyCount Denylist")
                        if (extraAllowCount > 0) {
                            add("$extraAllowCount ${strings.applyDialogExtraAllowUnit}")
                        }
                    }.joinToString(" & ")
                    val cleanSummary = "${strings.applyDialogRemovesPrefix} $countPhrase ${strings.applyDialogRemovesSuffixPrefix} ${repo.displayName} (${strings.undo})."
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { cleanExtraLists = !cleanExtraLists }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Checkbox(
                            checked = cleanExtraLists,
                            onCheckedChange = { cleanExtraLists = it },
                        )
                        Column(modifier = Modifier.padding(start = 6.dp, top = 8.dp)) {
                            Text(
                                text = strings.applyDialogCleanListsTitle,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                            )
                            Text(
                                text = cleanSummary,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                } else {
                    Text(
                        text = strings.applyDialogCleanListsNote,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                if (hasGuideExtras) {
                    val guideExtrasPhrase = buildList {
                        if (extraNativeCount > 0) {
                            add("$extraNativeCount ${strings.applyDialogNativeTrackerUnit}")
                        }
                        if (extraParentalServiceCount > 0) {
                            add("$extraParentalServiceCount ${strings.applyDialogParentalServiceUnit}")
                        }
                    }.joinToString(" & ")
                    val cleanGuideSummary = "${strings.applyDialogDisablesPrefix} $guideExtrasPhrase ${strings.applyDialogDisablesSuffixPrefix} ${repo.displayName} (${strings.undo})."
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { cleanGuideExtras = !cleanGuideExtras }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Checkbox(
                            checked = cleanGuideExtras,
                            onCheckedChange = { cleanGuideExtras = it },
                        )
                        Column(modifier = Modifier.padding(start = 6.dp, top = 8.dp)) {
                            Text(
                                text = strings.applyDialogCleanGuideExtrasTitle,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                            )
                            Text(
                                text = cleanGuideSummary,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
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
            Button(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onConfirm(
                        effectiveIncludeTlds,
                        includeAllowlist,
                        effectiveCleanLists,
                        effectiveCleanExtras,
                    )
                },
                enabled = plannedChangeCount > 0,
            ) {
                Text(
                    if (plannedChangeCount > 0) {
                        "${strings.applyNow} ($plannedChangeCount)"
                    } else {
                        strings.applyNow
                    },
                )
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
    onToggleSinglePackDomain: (DomainListType, String, Boolean) -> Unit,
    onCopyDomain: (String) -> Unit,
    onResetToSetAndForget: () -> Unit,
    onRefreshRecent: () -> Unit,
    onDismiss: () -> Unit,
) {
    val isEnglish = strings.isEnglish
    val canEdit = state.activeProfile?.canEditSettings != false
    val haptic = LocalHapticFeedback.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false)
    val listState = rememberLazyListState()
    LaunchedEffect(Unit) {
        sheetState.expand()
    }
    val recentBlocked = remember(state.recentBlockedLogs) {
        state.recentBlockedLogs.distinctBy { it.domain.lowercase(Locale.ROOT) }.take(8)
    }
    val allowPacks = state.yokoffingGuide.allowlistPacks
    val activeAllowDomains = remember(state.allowlist) {
        state.allowlist.filter { it.active }.map { it.id.lowercase(Locale.ROOT) }.toSet()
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
                                val alreadyAllowed = entry.domain.lowercase(Locale.ROOT) in activeAllowDomains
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

                                    if (alreadyAllowed) {
                                        val semantic = NextDnsThemeTokens.semantic
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.CheckCircle,
                                                contentDescription = null,
                                                tint = semantic.success,
                                                modifier = Modifier.size(16.dp),
                                            )
                                            Text(
                                                text = strings.logStatusAllowed,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = semantic.success,
                                            )
                                        }
                                    } else {
                                        FilledTonalButton(
                                            onClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                onAllowDomain(entry.domain)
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
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun GuideDetailsSheet(
    state: AppUiState,
    tier: YokoffingTier,
    evaluation: GuideEvaluationSummary,
    strings: AppStrings,
    onToggleSectionBoolean: (String, String, Boolean, String?) -> Unit,
    onToggleBlocklist: (String, Boolean, String) -> Unit,
    onApplyBlocklistTier: (YokoffingTier) -> Unit,
    onUpdateLogLocation: (String) -> Unit,
    onUpdateLogRetention: (Int) -> Unit,
    onToggleParentalCategory: (String, Boolean, String) -> Unit,
    onApplyTldPack: (List<String>, Boolean) -> Unit,
    onToggleTld: (String, Boolean) -> Unit,
    onApplyDomainPack: (YokoffingDomainPack, Boolean) -> Unit,
    onToggleSinglePackDomain: (DomainListType, String, Boolean) -> Unit,
    onCopyDomain: (String) -> Unit,
    onSyncGuide: () -> Unit,
    onSelectRegionalBlocklistCode: (String?) -> Unit = {},
    onOpenCleanGuideExtras: () -> Unit = {},
    onDismiss: () -> Unit,
) {
    val isEnglish = strings.isEnglish
    val canEdit = state.activeProfile?.canEditSettings != false
    val semantic = NextDnsThemeTokens.semantic
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false)
    val listState = rememberLazyListState()
    LaunchedEffect(Unit) {
        sheetState.expand()
    }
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
                val relativeSync = formatRelativeSyncTime(
                    epochMillis = state.yokoffingGuide.lastSyncedAtMillis,
                    isEnglish = isEnglish,
                )
                val etagShort = state.yokoffingGuide.etag
                    ?.removePrefix("W/")
                    ?.trim('"')
                    ?.take(7)
                    ?.takeIf { it.isNotBlank() }
                val metaSuffix = if (etagShort != null) " · #$etagShort" else ""
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = "${state.selectedGuideRepo.displayName} (${tier.localizedLabel(isEnglish, state.selectedGuideRepo)})",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = state.selectedGuideRepo.repoSlug,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = "${state.yokoffingGuide.source.localizedLabel(isEnglish)} · $relativeSync$metaSuffix",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    FilledTonalIconButton(onClick = onSyncGuide, enabled = !state.isSyncingGuide) {
                        if (state.isSyncingGuide) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Sync,
                                contentDescription = strings.refresh,
                            )
                        }
                    }
                }
            }

            item {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    FilterChip(
                        selected = filter == GuideDetailsFilter.ALL,
                        onClick = { filter = GuideDetailsFilter.ALL },
                        label = { Text(strings.guideDetailsFilterAll) },
                    )
                    FilterChip(
                        selected = filter == GuideDetailsFilter.DIFFERS,
                        onClick = { filter = GuideDetailsFilter.DIFFERS },
                        label = { Text("${strings.guideDetailsFilterDiff} (${evaluation.notMatchedItemCount})") },
                    )
                    FilterChip(
                        selected = filter == GuideDetailsFilter.LISTS,
                        onClick = { filter = GuideDetailsFilter.LISTS },
                        label = { Text(strings.guideDetailsFilterLists) },
                    )
                }
            }

            if (filter != GuideDetailsFilter.LISTS) {
                if (filter == GuideDetailsFilter.DIFFERS && evaluation.notMatchedItemCount == 0) {
                    item {
                        TonalGroup {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = semantic.success,
                                    modifier = Modifier.size(20.dp),
                                )
                                Text(
                                    text = strings.profileAlreadyMatches,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }
                itemsIndexed(
                    items = filteredToggles,
                    key = { _, item -> item.item.id },
                ) { _, eval ->
                    GuideToggleCard(
                        eval = eval,
                        isEnglish = isEnglish,
                        canEdit = canEdit,
                        strings = strings,
                        onToggleSectionBoolean = onToggleSectionBoolean,
                    )
                }
            }

            if (filter != GuideDetailsFilter.DIFFERS || !evaluation.isBlocklistMatched) {
                item {
                    var blocklistsExpanded by remember(tier) { mutableStateOf(false) }
                    val catalogById = remember(state.catalog.blocklists) {
                        state.catalog.blocklists.associateBy { it.id }
                    }
                    SectionHeader(
                        title = strings.blocklistsHeader,
                        subtitle = strings.blocklistTapToInspectHint,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    TonalGroup {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { blocklistsExpanded = !blocklistsExpanded }
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text(
                                        text = evaluation.blocklistPlan.recommendedBlocklistIds.joinToString(" + "),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Medium,
                                        modifier = Modifier.weight(1f, fill = false),
                                    )
                                    Icon(
                                        imageVector = if (blocklistsExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                                Text(
                                    text = evaluation.blocklistPlan.localizedRationale(isEnglish),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                if (!evaluation.isBlocklistMatched) {
                                    if (evaluation.missingBlocklists.isNotEmpty()) {
                                        Text(
                                            text = "${strings.blocklistMissingPrefix}: ${evaluation.missingBlocklists.joinToString(", ")}",
                                            style = MaterialTheme.typography.labelSmall,
                                            lineHeight = 16.sp,
                                            color = semantic.warning,
                                        )
                                    }
                                    if (evaluation.extraManagedBlocklists.isNotEmpty()) {
                                        Text(
                                            text = "${strings.blocklistExtraPrefix}: ${evaluation.extraManagedBlocklists.joinToString(", ")}",
                                            style = MaterialTheme.typography.labelSmall,
                                            lineHeight = 16.sp,
                                            color = semantic.warning,
                                        )
                                    }
                                }
                            }
                            FilledTonalButton(
                                onClick = { onApplyBlocklistTier(tier) },
                                enabled = canEdit && !evaluation.isBlocklistMatched && !state.isApplyingGuidePreset,
                            ) {
                                Text(
                                    if (evaluation.isBlocklistMatched) strings.matchedStatus else strings.apply,
                                )
                            }
                        }

                        AnimatedVisibility(visible = blocklistsExpanded) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                evaluation.blocklistPlan.recommendedBlocklistIds.forEach { blId ->
                                    GroupDivider()
                                    val opt = catalogById[blId]
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 12.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Text(
                                            text = opt?.localizedName(isEnglish) ?: blId,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                        val scopeText = opt?.localizedScope(isEnglish)
                                        if (!scopeText.isNullOrBlank()) {
                                            Text(
                                                text = "${strings.blocklistScopeLabel}: $scopeText",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        val impactText = opt?.localizedImpact(isEnglish)
                                        if (!impactText.isNullOrBlank()) {
                                            Text(
                                                text = impactText,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        if (opt != null && opt.sampleDomains.isNotEmpty()) {
                                            Text(
                                                text = strings.blocklistSampleDomainsLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                            FlowRow(
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                            ) {
                                                opt.sampleDomains.forEach { sample ->
                                                    Surface(
                                                        shape = RoundedCornerShape(8.dp),
                                                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                                    ) {
                                                        Text(
                                                            text = sample,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            fontFamily = FontFamily.Monospace,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                        val srcUrl = opt?.sourceUrl
                                        if (!srcUrl.isNullOrBlank()) {
                                            TextButton(
                                                onClick = {
                                                    runCatching {
                                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(srcUrl)))
                                                    }
                                                },
                                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(15.dp),
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(strings.blocklistOpenSource, style = MaterialTheme.typography.labelMedium)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (filter != GuideDetailsFilter.DIFFERS) {
                            GroupDivider()
                            RegionalBlocklistSection(
                                regionalOverrideCode = state.regionalBlocklistCode,
                                activeBlocklistIds = state.privacy.activeBlocklistIds,
                                guideNote = evaluation.blocklistPlan.localizedRegionalNote(isEnglish),
                                canEdit = canEdit,
                                strings = strings,
                                onSelectRegionCode = onSelectRegionalBlocklistCode,
                                onToggleBlocklist = onToggleBlocklist,
                            )
                        }
                    }
                }
            }

            val targetLoc = state.yokoffingGuide.recommendedLogLocation
            if (!targetLoc.isNullOrBlank() && (filter != GuideDetailsFilter.DIFFERS || !evaluation.isLogLocationMatched)) {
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
                                enabled = canEdit && !evaluation.isLogLocationMatched,
                            ) {
                                Text(
                                    if (evaluation.isLogLocationMatched) strings.matchedStatus else strings.apply,
                                )
                            }
                        }
                    }
                }
            }

            val targetRet = state.yokoffingGuide.recommendedLogRetention
            if (targetRet != null && (filter != GuideDetailsFilter.DIFFERS || !evaluation.isLogRetentionMatched)) {
                item {
                    SectionHeader(title = strings.logRetentionHeader)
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
                                    text = formatRetentionLabel(targetRet, isEnglish),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                )
                                Text(
                                    text = formatRetentionLabel(state.settings.logRetention, isEnglish),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            FilledTonalButton(
                                onClick = { onUpdateLogRetention(targetRet) },
                                enabled = canEdit && !evaluation.isLogRetentionMatched,
                            ) {
                                Text(
                                    if (evaluation.isLogRetentionMatched) strings.matchedStatus else strings.apply,
                                )
                            }
                        }
                    }
                }
            }

            val recCats = state.yokoffingGuide.parentalCategoriesFor(tier)
            val displayCats = (recCats + evaluation.extraManagedParentalCategories).distinct()
            if (displayCats.isNotEmpty() && (filter != GuideDetailsFilter.DIFFERS || !evaluation.isParentalCategoriesMatched)) {
                item {
                    val catLookup = remember(state.catalog) {
                        state.catalog.parentalCategories.associateBy { it.id }
                    }
                    SectionHeader(title = strings.parentalCategoriesHeader)
                    Spacer(modifier = Modifier.height(6.dp))
                    TonalGroup {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            if (evaluation.extraManagedParentalCategories.isNotEmpty()) {
                                val extraLabels = evaluation.extraManagedParentalCategories.map { catId ->
                                    catLookup[catId]?.name
                                        ?: catId.replace('-', ' ').replaceFirstChar { it.uppercase(Locale.ROOT) }
                                }
                                Text(
                                    text = "${strings.parentalExtraHintPrefix}: ${extraLabels.joinToString(", ")}",
                                    style = MaterialTheme.typography.labelSmall,
                                    lineHeight = 16.sp,
                                    color = semantic.warning,
                                )
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                displayCats.forEach { catId ->
                                    val isActive = state.parentalControl.categories[catId] == true
                                    val label = catLookup[catId]?.name
                                        ?: catId.replace('-', ' ').replaceFirstChar { it.uppercase(Locale.ROOT) }
                                    FilterChip(
                                        selected = isActive,
                                        enabled = canEdit,
                                        onClick = { onToggleParentalCategory(catId, !isActive, label) },
                                        label = { Text(label) },
                                    )
                                }
                            }
                        }
                    }
                }
            }

            val recTlds = state.yokoffingGuide.recommendedTlds
            if (recTlds.isNotEmpty() && (filter != GuideDetailsFilter.DIFFERS || !evaluation.isRequiredTldPackMatched)) {
                item {
                    val blockedSet = state.security.normalizedTldSet()
                    val activeCount = recTlds.count { it in blockedSet }
                    val tldHint = if (evaluation.requiresTldPack) {
                        strings.tldPackStrictSubtitleSuffix
                    } else {
                        strings.tldPackSubtitleSuffix
                    }
                    SectionHeader(
                        title = "${strings.tldPackTitlePrefix} (${recTlds.size})",
                        subtitle = "$activeCount/${recTlds.size} · $tldHint",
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
                                    enabled = canEdit && activeCount < recTlds.size && !state.isApplyingGuidePreset,
                                ) {
                                    Text(strings.blockAll)
                                }
                                TextButton(
                                    onClick = { onApplyTldPack(recTlds, false) },
                                    enabled = canEdit && activeCount > 0 && !state.isApplyingGuidePreset,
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
                                        enabled = canEdit,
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

            if (!evaluation.isGuideExtrasMatched) {
                item {
                    SectionHeader(
                        title = strings.guideExtrasNotMatchedTitle,
                        subtitle = strings.guideExtrasNotMatchedSubtitle,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    TonalGroup {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                if (evaluation.extraGuideNativeIds.isNotEmpty()) {
                                    Text(
                                        text = "${strings.applyDialogNativeTrackerUnit}: ${evaluation.extraGuideNativeIds.joinToString(", ")}",
                                        style = MaterialTheme.typography.bodySmall,
                                        lineHeight = 18.sp,
                                        color = semantic.warning,
                                    )
                                }
                                if (evaluation.extraGuideParentalServiceIds.isNotEmpty()) {
                                    Text(
                                        text = "${strings.applyDialogParentalServiceUnit}: ${evaluation.extraGuideParentalServiceIds.joinToString(", ")}",
                                        style = MaterialTheme.typography.bodySmall,
                                        lineHeight = 18.sp,
                                        color = semantic.warning,
                                    )
                                }
                            }
                            FilledTonalButton(
                                onClick = onOpenCleanGuideExtras,
                                enabled = canEdit && !state.isApplyingGuidePreset,
                            ) {
                                Text(strings.guideExtrasCleanAction)
                            }
                        }
                    }
                }
            }

            if (filter != GuideDetailsFilter.DIFFERS) {
                if (state.yokoffingGuide.denylistPacks.isNotEmpty()) {
                    item {
                        val activeDeny = state.denylist.filter { it.active }.map { it.id.lowercase(Locale.ROOT) }.toSet()
                        SectionHeader(
                            title = strings.quickPacksHeader,
                            subtitle = strings.quickPacksSubtitle,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        TonalGroup {
                            state.yokoffingGuide.denylistPacks.forEachIndexed { idx, pack ->
                                DomainPackRow(
                                    pack = pack,
                                    activeDomainSet = activeDeny,
                                    enabled = canEdit,
                                    onTogglePack = { onApplyDomainPack(pack, it) },
                                    onToggleSingleDomain = { domain, enable ->
                                        onToggleSinglePackDomain(pack.listType, domain, enable)
                                    },
                                    onCopyDomain = onCopyDomain,
                                )
                                if (idx < state.yokoffingGuide.denylistPacks.lastIndex) {
                                    GroupDivider()
                                }
                            }
                        }
                    }
                }

                if (state.yokoffingGuide.allowlistPacks.isNotEmpty()) {
                    item {
                        val activeAllow = state.allowlist.filter { it.active }.map { it.id.lowercase(Locale.ROOT) }.toSet()
                        SectionHeader(
                            title = strings.troubleshootingPacksHeader,
                            subtitle = strings.troubleshootingPacksSubtitle,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        TonalGroup {
                            state.yokoffingGuide.allowlistPacks.forEachIndexed { idx, pack ->
                                DomainPackRow(
                                    pack = pack,
                                    activeDomainSet = activeAllow,
                                    enabled = canEdit,
                                    onTogglePack = { onApplyDomainPack(pack, it) },
                                    onToggleSingleDomain = { domain, enable ->
                                        onToggleSinglePackDomain(pack.listType, domain, enable)
                                    },
                                    onCopyDomain = onCopyDomain,
                                )
                                if (idx < state.yokoffingGuide.allowlistPacks.lastIndex) {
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
                    Text("${strings.openGitHubRepo} (${state.selectedGuideRepo.repoSlug})")
                }
            }
        }
    }
}

internal fun evaluateGuideProfile(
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
                id in blocklistPlan.omittedBlocklistIds ||
                id in YokoffingGuideData.MANAGED_HAGEZI_AND_DEFAULT_BLOCKLISTS
            )
    }
    val hasRecommendedLogLocation = !guide.recommendedLogLocation.isNullOrBlank()
    val targetLogLocation = guide.recommendedLogLocation
        ?.takeIf { !it.equals(state.settings.logLocation, ignoreCase = true) }
    val hasRecommendedLogRetention = guide.recommendedLogRetention != null
    val targetLogRetention = guide.recommendedLogRetention
        ?.takeIf { it != state.settings.logRetention }
    val recommendedCategories = guide.parentalCategoriesFor(tier)
    val managedCategories = guide.managedParentalCategories()
    val missingParentalCategories = recommendedCategories.filter {
        state.parentalControl.categories[it] != true
    }
    val extraManagedParentalCategories = managedCategories.filter { id ->
        id !in recommendedCategories && state.parentalControl.categories[id] == true
    }
    val hasParentalCategoriesCheck = recommendedCategories.isNotEmpty() || extraManagedParentalCategories.isNotEmpty()

    val requiresTldPack = guide.repo == GuideReferenceRepo.YOKOFFING &&
        tier == YokoffingTier.STRICT &&
        guide.recommendedTlds.isNotEmpty()
    val blockedTldSet = state.security.normalizedTldSet()
    val missingRequiredTlds = if (requiresTldPack) {
        guide.recommendedTlds.filterNot { it in blockedTldSet }
    } else {
        emptyList()
    }

    val hasGuideExtrasCheck = guide.clearNativeTrackingWhenApplying || guide.clearParentalServicesWhenApplying
    val extraGuideNativeIds = if (guide.clearNativeTrackingWhenApplying) {
        state.privacy.activeNativeIds.sorted()
    } else {
        emptyList()
    }
    val extraGuideParentalServiceIds = if (guide.clearParentalServicesWhenApplying) {
        state.parentalControl.services.filterValues { it }.keys.sorted()
    } else {
        emptyList()
    }

    return GuideEvaluationSummary(
        evaluatedToggles = evaluated,
        blocklistPlan = blocklistPlan,
        missingBlocklists = missingBlocklists,
        extraManagedBlocklists = extraManagedBlocklists,
        hasRecommendedLogLocation = hasRecommendedLogLocation,
        targetLogLocation = targetLogLocation,
        hasRecommendedLogRetention = hasRecommendedLogRetention,
        targetLogRetention = targetLogRetention,
        hasParentalCategoriesCheck = hasParentalCategoriesCheck,
        missingParentalCategories = missingParentalCategories,
        extraManagedParentalCategories = extraManagedParentalCategories,
        requiresTldPack = requiresTldPack,
        missingRequiredTlds = missingRequiredTlds,
        hasGuideExtrasCheck = hasGuideExtrasCheck,
        extraGuideNativeIds = extraGuideNativeIds,
        extraGuideParentalServiceIds = extraGuideParentalServiceIds,
        toggleDiffCount = diffToggles,
        matchedToggleCount = matched,
        actionableToggleCount = actionable.size,
    )
}

@Composable
private fun GuideToggleCard(
    eval: EvaluatedToggle,
    isEnglish: Boolean,
    canEdit: Boolean,
    strings: AppStrings,
    onToggleSectionBoolean: (String, String, Boolean, String?) -> Unit,
) {
    val semantic = NextDnsThemeTokens.semantic
    var expanded by remember(eval.item.id) { mutableStateOf(false) }
    var isRationaleTruncated by remember(eval.item.id) { mutableStateOf(false) }
    val crossNote = eval.item.localizedCrossGuideNote(isEnglish)
    val canExpand = !crossNote.isNullOrBlank() || isRationaleTruncated

    val (badgeColor, statusText) = when {
        !eval.isSupportedByApi -> MaterialTheme.colorScheme.onSurfaceVariant to strings.manualOnWebStatus
        eval.isMatched -> semantic.success to strings.matchedStatus
        else -> semantic.warning to "${strings.suggestionPrefix}: ${
            if (eval.targetValue) strings.enable else strings.disable
        }"
    }
    val badgeBg = when {
        !eval.isSupportedByApi -> MaterialTheme.colorScheme.surfaceContainerHigh
        else -> badgeColor.copy(alpha = 0.14f)
    }

    TonalGroup {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(enabled = canExpand) { expanded = !expanded }
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = eval.item.title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = badgeBg,
                ) {
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.labelSmall,
                        color = badgeColor,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
                Text(
                    text = eval.item.localizedRationale(isEnglish),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = if (expanded) Int.MAX_VALUE else 2,
                    overflow = TextOverflow.Ellipsis,
                    onTextLayout = { result ->
                        if (!expanded) {
                            isRationaleTruncated = result.hasVisualOverflow
                        }
                    },
                )
                AnimatedVisibility(visible = expanded && !crossNote.isNullOrBlank()) {
                    if (!crossNote.isNullOrBlank()) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 2.dp),
                        ) {
                            Text(
                                text = crossNote,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            )
                        }
                    }
                }
                if (canExpand) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = if (expanded) strings.guideNotesCollapseHint else strings.guideNotesExpandHint,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Medium,
                        )
                        Icon(
                            imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
            if (eval.resolvedKey != null && eval.currentValue != null) {
                Switch(
                    checked = eval.currentValue,
                    enabled = canEdit,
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
