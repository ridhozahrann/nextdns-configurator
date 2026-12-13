package id.ridhozahrann.nextdns.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.ridhozahrann.nextdns.core.backup.ProfileConfigDiffSummary
import id.ridhozahrann.nextdns.core.health.ProfileHealthAuditor
import id.ridhozahrann.nextdns.core.i18n.AppStrings
import id.ridhozahrann.nextdns.core.i18n.LocalStrings
import id.ridhozahrann.nextdns.core.util.formatClockTime
import id.ridhozahrann.nextdns.core.util.formatCompactCount
import id.ridhozahrann.nextdns.core.util.formatRelativeSyncTime
import id.ridhozahrann.nextdns.data.guide.GuideReferenceRepo
import id.ridhozahrann.nextdns.data.guide.YokoffingDomainPack
import id.ridhozahrann.nextdns.data.guide.YokoffingTier
import id.ridhozahrann.nextdns.data.model.DeviceDnsVerificationState
import id.ridhozahrann.nextdns.data.model.DomainListType
import id.ridhozahrann.nextdns.data.model.HealthFixAction
import id.ridhozahrann.nextdns.data.model.HomeQueryRange
import id.ridhozahrann.nextdns.data.model.ProfileHealthReport
import id.ridhozahrann.nextdns.data.model.resolveDeviceDnsVerificationState
import id.ridhozahrann.nextdns.ui.components.GroupDivider
import id.ridhozahrann.nextdns.ui.components.HealthCheckSheet
import id.ridhozahrann.nextdns.ui.components.RollbackSnapshotsSheet
import id.ridhozahrann.nextdns.ui.components.SkeletonList
import id.ridhozahrann.nextdns.ui.components.TonalGroup
import id.ridhozahrann.nextdns.ui.components.verticalLazyScrollbar
import id.ridhozahrann.nextdns.ui.state.AppUiState
import id.ridhozahrann.nextdns.ui.theme.NextDnsThemeTokens
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    state: AppUiState,
    onRefresh: () -> Unit,
    onSelectHomeQueryRange: (HomeQueryRange) -> Unit = {},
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
    onPreviewSnapshotDiff: (snapshotId: String) -> ProfileConfigDiffSummary? = { null },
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
                            onSelectHomeQueryRange = onSelectHomeQueryRange,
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
            catalog = state.catalog,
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
    onSelectHomeQueryRange: (HomeQueryRange) -> Unit,
    onOpenLogs: (blockedOnly: Boolean) -> Unit,
    onOpenHealthCheck: () -> Unit,
) {
    val isEnglish = strings.isEnglish
    val semantic = NextDnsThemeTokens.semantic
    val isAligned = totalDiffCount == 0
    val statusColor = if (isAligned) {
        semantic.success
    } else {
        MaterialTheme.colorScheme.primary
    }

    var rangeMenuExpanded by remember { mutableStateOf(false) }
    val rangeArrowRotation by animateFloatAsState(
        targetValue = if (rangeMenuExpanded) 180f else 0f,
        animationSpec = tween(durationMillis = 180),
        label = "homeRangeArrowRotation",
    )
    val statsAlpha by animateFloatAsState(
        targetValue = if (state.isLoadingHomeAnalytics) 0.45f else 1f,
        animationSpec = tween(durationMillis = 160),
        label = "homeStatsAlpha",
    )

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

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = strings.profileStatusHeader,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .weight(1f)
                    .semantics { heading() },
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )

            Box {
                Surface(
                    onClick = { rangeMenuExpanded = true },
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = RoundedCornerShape(999.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(start = 12.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        if (state.isLoadingHomeAnalytics) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(12.dp),
                                strokeWidth = 1.75.dp,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                        }
                        Text(
                            text = state.homeQueryRange.localizedLabel(isEnglish),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Icon(
                            imageVector = Icons.Rounded.ArrowDropDown,
                            contentDescription = strings.homeQueryRangeDesc,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier
                                .size(16.dp)
                                .rotate(rangeArrowRotation),
                        )
                    }
                }

                DropdownMenu(
                    expanded = rangeMenuExpanded,
                    onDismissRequest = { rangeMenuExpanded = false },
                ) {
                    HomeQueryRange.entries.forEach { range ->
                        val isSelected = range == state.homeQueryRange
                        DropdownMenuItem(
                            text = {
                                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                    Text(
                                        text = range.localizedLabel(isEnglish),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                    )
                                    Text(
                                        text = range.localizedSubtitle(isEnglish),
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
                                rangeMenuExpanded = false
                                onSelectHomeQueryRange(range)
                            },
                        )
                    }
                }
            }
        }

        TonalGroup(
            border = BorderStroke(1.dp, statusColor.copy(alpha = 0.24f)),
        ) {
        // 1. Clean full-width protection status header (never squished)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = statusColor.copy(alpha = 0.14f),
                modifier = Modifier.size(40.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (isAligned) Icons.Rounded.CheckCircle else Icons.Rounded.Tune,
                        contentDescription = if (isAligned) strings.statusProtected else strings.statusCustom,
                        tint = statusColor,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                val baseSubtitle = "${state.selectedGuideRepo.displayName} · ${selectedTier.localizedLabel(isEnglish, state.selectedGuideRepo)}"
                val configSubtitle = if (isAligned) {
                    baseSubtitle
                } else {
                    "$baseSubtitle · ${String.format(Locale.ROOT, strings.changesCountFormat, totalDiffCount)}"
                }
                Text(
                    text = if (isAligned) strings.statusProtected else strings.statusCustom,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = configSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        GroupDivider()

        // 1b. Live device Private DNS verification status
        val deviceState = resolveDeviceDnsVerificationState(
            activeProfile = state.activeProfile,
            dnsTest = state.dnsConnectionTest,
            androidDns = state.androidPrivateDns,
            isTesting = state.isTestingDnsConnection,
            error = state.dnsConnectionError,
            allProfiles = state.profiles,
        )
        val deviceStatusText = when (deviceState) {
            DeviceDnsVerificationState.Checking -> strings.deviceStatusChecking
            DeviceDnsVerificationState.VerifiedActiveProfile -> strings.deviceStatusVerified
            DeviceDnsVerificationState.ReversedHostname -> strings.deviceStatusReversedHostname
            is DeviceDnsVerificationState.DifferentProfile -> {
                val label = deviceState.detectedProfileLabel
                if (!label.isNullOrBlank()) {
                    "${strings.deviceStatusDifferentProfile} ($label)"
                } else {
                    strings.deviceStatusDifferentProfile
                }
            }
            DeviceDnsVerificationState.PrivateDnsOff -> strings.deviceStatusPrivateDnsOff
            DeviceDnsVerificationState.NotUsingNextDns -> strings.deviceStatusNotUsingNextDns
            DeviceDnsVerificationState.CheckFailed -> strings.deviceStatusCheckFailed
            DeviceDnsVerificationState.Unverified -> strings.deviceStatusUnverified
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .semantics(mergeDescendants = true) {
                    stateDescription = deviceStatusText
                }
                .clickable(onClick = onOpenHealthCheck)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            when (deviceState) {
                DeviceDnsVerificationState.Checking -> {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                    )
                }
                DeviceDnsVerificationState.VerifiedActiveProfile -> {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = semantic.success,
                        modifier = Modifier.size(18.dp),
                    )
                }
                DeviceDnsVerificationState.Unverified -> {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
                DeviceDnsVerificationState.ReversedHostname,
                is DeviceDnsVerificationState.DifferentProfile,
                DeviceDnsVerificationState.PrivateDnsOff,
                DeviceDnsVerificationState.NotUsingNextDns,
                DeviceDnsVerificationState.CheckFailed, -> {
                    Icon(
                        imageVector = Icons.Rounded.WarningAmber,
                        contentDescription = null,
                        tint = semantic.warning,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = "${strings.thisDeviceLabel}: $deviceStatusText",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                val checkedAt = state.dnsConnectionCheckedAtMillis
                if (checkedAt != null && deviceState !is DeviceDnsVerificationState.Checking) {
                    Text(
                        text = "${strings.checkedTimePrefix} ${formatRelativeSyncTime(checkedAt, isEnglish = isEnglish)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = strings.healthCheckSheetTitle,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
        }

        GroupDivider()

        // 2. Full-width clickable DNS query stats strip + visual blocked ratio bar
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .alpha(statsAlpha)
                .clickable { onOpenLogs(state.analytics.blockedQueries > 0) }
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                HeroStatColumn(
                    label = strings.queriesLabel,
                    value = formatCompactCount(state.analytics.totalQueries, isEnglish),
                    modifier = Modifier.weight(1f),
                )
                HeroStatColumn(
                    label = strings.blockedLabel,
                    value = formatCompactCount(state.analytics.blockedQueries, isEnglish),
                    valueColor = MaterialTheme.colorScheme.error,
                    modifier = Modifier.weight(1f),
                )
                HeroStatColumn(
                    label = strings.blockRateLabel,
                    value = "${state.analytics.blockedPercent}%",
                    valueColor = if (state.analytics.blockedPercent > 0) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    modifier = Modifier.weight(1f),
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = strings.navLogs,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
            }

            if (state.analytics.totalQueries > 0L) {
                val blockedFrac = (state.analytics.blockedQueries.toFloat() / state.analytics.totalQueries.toFloat())
                    .coerceIn(0.02f, 1f)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(semantic.success.copy(alpha = 0.35f)),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(blockedFrac)
                            .background(MaterialTheme.colorScheme.error.copy(alpha = 0.85f)),
                    )
                }
            }

            formatClockTime(state.lastLoadedAtMillis)?.let { clockTime ->
                Text(
                    text = String.format(Locale.ROOT, strings.lastUpdatedTimeFormat, clockTime),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        GroupDivider()

        // 3. Daily apps safety check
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

        // 4. Health check entry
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
                maxLines = 2,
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
}

@Composable
private fun HeroStatColumn(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.SemiBold,
            color = valueColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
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
                modifier = Modifier
                    .weight(1f)
                    .semantics { heading() },
                maxLines = 2,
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
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (canEdit && extraListCount > 0) {
                                TextButton(
                                    onClick = onOpenCleanListsClick,
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                ) {
                                    Text(
                                        text = String.format(Locale.ROOT, strings.cleanExtraItemsFormat, extraListCount),
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }

                    else -> {
                        val changesLabel = String.format(Locale.ROOT, strings.changesCountFormat, diffCount)
                        Button(
                            onClick = onApplyClick,
                            enabled = canEdit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 46.dp),
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            Text(
                                text = "${strings.applyPresetPrefix} ${selectedTier.localizedLabel(isEnglish, selectedRepo)} · $changesLabel",
                                maxLines = 2,
                                textAlign = TextAlign.Center,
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
                    maxLines = 2,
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
