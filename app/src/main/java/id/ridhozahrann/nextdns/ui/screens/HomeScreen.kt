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
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.LocalContext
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
import id.ridhozahrann.nextdns.core.util.formatCompactCount
import id.ridhozahrann.nextdns.core.util.openNetworkSettings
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
    openTroubleshooterToken: Int = 0,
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
    val canEdit = state.activeProfile?.canEditSettings != false

    var showProtectionSheet by remember { mutableStateOf(false) }
    var showApplyDialog by remember { mutableStateOf(false) }
    var defaultCleanListsInDialog by remember { mutableStateOf(false) }
    var defaultCleanGuideExtrasInDialog by remember { mutableStateOf(false) }
    var showTroubleshooterSheet by remember { mutableStateOf(false) }
    var showGuideDetailsSheet by remember { mutableStateOf(false) }
    var showHealthSheet by remember { mutableStateOf(false) }
    var showRollbackSheet by remember { mutableStateOf(false) }

    LaunchedEffect(openTroubleshooterToken) {
        if (openTroubleshooterToken > 0) {
            showTroubleshooterSheet = true
        }
    }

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

    val detected = remember(
        state.selectedGuideRepo,
        state.yokoffingGuide,
        state.security,
        state.privacy,
        state.parentalControl,
        state.settings,
    ) {
        detectProfileTier(state)
    }

    var previewTier by remember { mutableStateOf(detected.tier) }
    val previewEvaluation = remember(
        state.selectedGuideRepo,
        state.yokoffingGuide,
        state.security,
        state.privacy,
        state.parentalControl,
        state.settings,
        previewTier,
    ) {
        evaluateGuideProfile(state, previewTier)
    }

    val healthReport = remember(
        state.security,
        state.privacy,
        state.parentalControl,
        state.settings,
        state.denylist,
        state.allowlist,
        state.selectedGuideRepo,
        detected.tier,
        state.yokoffingGuide,
    ) {
        ProfileHealthAuditor.audit(
            security = state.security,
            privacy = state.privacy,
            parentalControl = state.parentalControl,
            settings = state.settings,
            denylist = state.denylist,
            allowlist = state.allowlist,
            guideRepo = state.selectedGuideRepo,
            guideTier = detected.tier,
            guideExemptDomains = ProfileHealthAuditor.guideExemptDomainSet(state.yokoffingGuide.denylistPacks),
        )
    }

    val deviceState = resolveDeviceDnsVerificationState(
        activeProfile = state.activeProfile,
        dnsTest = state.dnsConnectionTest,
        androidDns = state.androidPrivateDns,
        isTesting = state.isTestingDnsConnection,
        error = state.dnsConnectionError,
        allProfiles = state.profiles,
    )
    val overallStatus = resolveOverallProtectionStatus(deviceState, healthReport)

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
                        QuietStatusSection(
                            state = state,
                            detected = detected,
                            deviceState = deviceState,
                            overallStatus = overallStatus,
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
                        ProtectionModeRow(
                            detected = detected,
                            repo = state.selectedGuideRepo,
                            isEnglish = isEnglish,
                            strings = strings,
                            onClick = {
                                previewTier = detected.tier
                                showProtectionSheet = true
                            },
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

    if (showProtectionSheet) {
        ProtectionModeSheet(
            state = state,
            previewTier = previewTier,
            detected = detected,
            evaluation = previewEvaluation,
            extraListCount = extraListCount,
            strings = strings,
            onPreviewTier = { previewTier = it },
            onSelectGuideRepo = onSelectGuideRepo,
            onApplyClick = {
                showProtectionSheet = false
                defaultCleanListsInDialog = false
                defaultCleanGuideExtrasInDialog = false
                showApplyDialog = true
            },
            onOpenCleanListsClick = {
                showProtectionSheet = false
                defaultCleanListsInDialog = true
                defaultCleanGuideExtrasInDialog = false
                showApplyDialog = true
            },
            onOpenDetails = {
                showProtectionSheet = false
                showGuideDetailsSheet = true
            },
            onSyncGuide = onSyncGuide,
            onDismiss = { showProtectionSheet = false },
        )
    }

    if (showApplyDialog) {
        ApplyYokoffingDialog(
            repo = state.selectedGuideRepo,
            guide = state.yokoffingGuide,
            tier = previewTier,
            evaluation = previewEvaluation,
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
                showProtectionSheet = false
                onSelectTier(previewTier)
                onApplyFullGuide(previewTier, includeTlds, includeAllow, cleanExtraLists, cleanGuideExtras)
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
            tier = previewTier,
            evaluation = previewEvaluation,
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
            onSelectGuideRepo = onSelectGuideRepo,
            onOpenRollback = {
                showGuideDetailsSheet = false
                showRollbackSheet = true
            },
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
        val detectedShortLabel = detected.tier.localizedShortLabel(isEnglish, state.selectedGuideRepo)
        val detectedLabel = if (detected.isCustom) {
            String.format(Locale.ROOT, strings.customModeFormat, detectedShortLabel)
        } else {
            detectedShortLabel
        }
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
            activeGuideLabel = "${state.selectedGuideRepo.displayName} · $detectedLabel",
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
    detected: DetectedProfileTier,
    deviceState: DeviceDnsVerificationState,
    overallStatus: OverallProtectionStatus,
    healthReport: ProfileHealthReport,
    strings: AppStrings,
    onSelectHomeQueryRange: (HomeQueryRange) -> Unit,
    onOpenLogs: (blockedOnly: Boolean) -> Unit,
    onOpenHealthCheck: () -> Unit,
) {
    val isEnglish = strings.isEnglish
    val semantic = NextDnsThemeTokens.semantic
    val context = LocalContext.current
    val statusColor = when (overallStatus) {
        OverallProtectionStatus.PROTECTED -> semantic.success
        OverallProtectionStatus.NEEDS_ATTENTION,
        OverallProtectionStatus.NOT_ACTIVE_ON_DEVICE, -> semantic.warning
        OverallProtectionStatus.CHECKING -> MaterialTheme.colorScheme.primary
        OverallProtectionStatus.UNVERIFIED -> MaterialTheme.colorScheme.onSurfaceVariant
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

    val heroTitle = when (overallStatus) {
        OverallProtectionStatus.PROTECTED -> strings.overallStatusProtected
        OverallProtectionStatus.NEEDS_ATTENTION -> strings.overallStatusNeedsAttention
        OverallProtectionStatus.NOT_ACTIVE_ON_DEVICE -> strings.overallStatusNotActiveOnDevice
        OverallProtectionStatus.CHECKING -> strings.overallStatusChecking
        OverallProtectionStatus.UNVERIFIED -> strings.overallStatusUnverified
    }

    val tierShortLabel = detected.tier.localizedShortLabel(isEnglish, state.selectedGuideRepo)
    val heroSubtitle = when (overallStatus) {
        OverallProtectionStatus.PROTECTED -> if (detected.isCustom) {
            String.format(Locale.ROOT, strings.customModeFormat, tierShortLabel)
        } else {
            String.format(Locale.ROOT, strings.modeDetectedFormat, tierShortLabel)
        }
        OverallProtectionStatus.NEEDS_ATTENTION ->
            criticalHealthItems(healthReport).firstOrNull()?.localizedTitle(isEnglish) ?: deviceStatusText
        OverallProtectionStatus.NOT_ACTIVE_ON_DEVICE,
        OverallProtectionStatus.CHECKING,
        OverallProtectionStatus.UNVERIFIED, -> deviceStatusText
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
        // 1. Unified protection status header (tappable -> HealthCheckSheet)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .semantics(mergeDescendants = true) {
                    stateDescription = "$heroTitle. $heroSubtitle"
                }
                .clickable(onClick = onOpenHealthCheck)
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
                    when (overallStatus) {
                        OverallProtectionStatus.CHECKING -> {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = statusColor,
                            )
                        }
                        OverallProtectionStatus.PROTECTED -> {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = heroTitle,
                                tint = statusColor,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        OverallProtectionStatus.NEEDS_ATTENTION,
                        OverallProtectionStatus.NOT_ACTIVE_ON_DEVICE, -> {
                            Icon(
                                imageVector = Icons.Rounded.WarningAmber,
                                contentDescription = heroTitle,
                                tint = statusColor,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        OverallProtectionStatus.UNVERIFIED -> {
                            Icon(
                                imageVector = Icons.Rounded.Info,
                                contentDescription = heroTitle,
                                tint = statusColor,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = heroTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = heroSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            val heroActionLabel = when (overallStatus) {
                OverallProtectionStatus.NOT_ACTIVE_ON_DEVICE,
                OverallProtectionStatus.NEEDS_ATTENTION, -> strings.fixAction
                OverallProtectionStatus.UNVERIFIED -> strings.troubleshooterOpenAction
                OverallProtectionStatus.PROTECTED,
                OverallProtectionStatus.CHECKING, -> null
            }
            if (heroActionLabel != null) {
                Surface(
                    modifier = if (overallStatus == OverallProtectionStatus.NOT_ACTIVE_ON_DEVICE) {
                        Modifier.clickable { openNetworkSettings(context) }
                    } else {
                        Modifier
                    },
                    shape = RoundedCornerShape(999.dp),
                    color = statusColor.copy(alpha = 0.14f),
                ) {
                    Text(
                        text = heroActionLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = statusColor,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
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

        // 3. Full-width clickable DNS query stats strip + visual blocked ratio bar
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
        }

        }
    }
}

@Composable
private fun ProtectionModeRow(
    detected: DetectedProfileTier,
    repo: GuideReferenceRepo,
    isEnglish: Boolean,
    strings: AppStrings,
    onClick: () -> Unit,
) {
    val semantic = NextDnsThemeTokens.semantic
    val tierShortLabel = detected.tier.localizedShortLabel(isEnglish, repo)
    val valueText = if (detected.isCustom) {
        String.format(Locale.ROOT, strings.customModeFormat, tierShortLabel)
    } else {
        tierShortLabel
    }

    TonalGroup {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.10f),
                modifier = Modifier.size(36.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = strings.protectionModeLabel,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = valueText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (!detected.isCustom && detected.tier == YokoffingTier.SET_AND_FORGET) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = semantic.success.copy(alpha = 0.12f),
                ) {
                    Text(
                        text = strings.recommendedBadge,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = semantic.success,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
            } else {
                Text(
                    text = strings.changeAction,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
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

