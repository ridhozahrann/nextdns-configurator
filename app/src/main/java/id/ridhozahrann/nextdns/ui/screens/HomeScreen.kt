package id.ridhozahrann.nextdns.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.ridhozahrann.nextdns.core.backup.ProfileConfigDiffSummary
import id.ridhozahrann.nextdns.core.health.ProfileHealthAuditor
import id.ridhozahrann.nextdns.core.i18n.AppStrings
import id.ridhozahrann.nextdns.core.i18n.LocalStrings
import id.ridhozahrann.nextdns.core.util.formatCompactCount
import id.ridhozahrann.nextdns.data.guide.GuideReferenceRepo
import id.ridhozahrann.nextdns.data.guide.YokoffingDomainPack
import id.ridhozahrann.nextdns.data.guide.YokoffingGuideData
import id.ridhozahrann.nextdns.data.guide.YokoffingTier
import id.ridhozahrann.nextdns.data.model.DomainListType
import id.ridhozahrann.nextdns.data.model.HealthFixAction
import id.ridhozahrann.nextdns.data.model.HomeQueryRange
import id.ridhozahrann.nextdns.data.model.resolveDeviceDnsVerificationState
import id.ridhozahrann.nextdns.ui.components.GroupDivider
import id.ridhozahrann.nextdns.ui.components.HealthCheckSection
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
    onSelectCustomProtection: () -> Unit = {},
    loadComparisonGuides: suspend () -> Map<GuideReferenceRepo, YokoffingGuideData> = { emptyMap() },
    onOpenProfileSettings: () -> Unit = {},
    onOpenTroubleshooterLogs: (String, String?, String?) -> Unit = { _, _, _ -> },
    onViewAllowlistRule: (String) -> Unit = {},
    onConsumeTroubleshooterToken: () -> Unit = {},
    onSetShowHomeQuerySummary: (Boolean) -> Unit = {},
    onSetShowHomeProtectionMode: (Boolean) -> Unit = {},
    onSetShowHomeTroubleshooter: (Boolean) -> Unit = {},
    reviewPresetRequested: Boolean = false,
    onConsumePresetReview: () -> Unit = {},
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
    var healthCheckSection by remember(state.activeProfile?.id) { mutableStateOf<HealthCheckSection?>(null) }
    var showRollbackSheet by remember { mutableStateOf(false) }
    var showCustomizeHomeSheet by remember { mutableStateOf(false) }

    LaunchedEffect(openTroubleshooterToken) {
        if (openTroubleshooterToken > 0) {
            showTroubleshooterSheet = true
            onConsumeTroubleshooterToken()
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
    LaunchedEffect(reviewPresetRequested, state.hasLoadedProfileData, state.showOnboardingWizard) {
        if (reviewPresetRequested && state.hasLoadedProfileData && !state.showOnboardingWizard) {
            previewTier = state.selectedYokoffingTier
            showProtectionSheet = true
            onConsumePresetReview()
        }
    }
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
        state.isCustomProtection,
    ) {
        ProfileHealthAuditor.audit(
            security = state.security,
            privacy = state.privacy,
            parentalControl = state.parentalControl,
            settings = state.settings,
            denylist = state.denylist,
            allowlist = state.allowlist,
            guideRepo = state.selectedGuideRepo.takeUnless { state.isCustomProtection },
            guideTier = detected.tier,
            guideExemptDomains = if (state.isCustomProtection) {
                emptySet()
            } else {
                ProfileHealthAuditor.guideExemptDomainSet(state.yokoffingGuide.denylistPacks)
            },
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
    val criticalIssues = criticalHealthItems(healthReport)
    val profileHealth = resolveProfileHealthStatus(
        hasLoaded = state.hasLoadedProfileData,
        hasError = state.configError != null,
        report = healthReport,
    )

    PullToRefreshBox(
        isRefreshing = state.isLoadingConfig && state.hasLoadedProfileData,
        onRefresh = onRefresh,
        modifier = Modifier.fillMaxSize(),
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .verticalLazyScrollbar(listState, draggable = true),
            contentPadding = PaddingValues(horizontal = NextDnsThemeTokens.screenHorizontal, vertical = NextDnsThemeTokens.screenVertical),
            verticalArrangement = Arrangement.spacedBy(NextDnsThemeTokens.sectionGap),
        ) {
            item(key = "home_status") {
                HomeStatusSection(
                    device = deviceState,
                    profile = profileHealth,
                    profileIssue = criticalIssues.firstOrNull()?.localizedTitle(isEnglish),
                    profileError = state.configError,
                    onOpenDeviceDetails = { healthCheckSection = HealthCheckSection.DEVICE },
                    onOpenProfileDetails = { healthCheckSection = HealthCheckSection.PROFILE },
                    onCheckConnection = onCheckDnsConnection,
                    onRetryProfile = onRefresh,
                )
            }

            if (state.hasLoadedProfileData) {
                if (state.showHomeQuerySummary) {
                    item(key = "home_queries") {
                        HomeQuerySummary(
                            state = state,
                            strings = strings,
                            onSelectHomeQueryRange = onSelectHomeQueryRange,
                            onOpenLogs = onOpenLogs,
                        )
                    }
                }

                if (state.showHomeProtectionMode) {
                    item(key = "home_protection_mode") {
                        ProtectionModeRow(
                            detected = detected,
                            repo = state.selectedGuideRepo,
                            isCustomProtection = state.isCustomProtection,
                            isEnglish = isEnglish,
                            strings = strings,
                            onClick = {
                                previewTier = detected.tier
                                showProtectionSheet = true
                            },
                        )
                    }
                }

                if (state.showHomeTroubleshooter) {
                    item(key = "home_troubleshooter") {
                        TroubleshooterEntryCard(
                            strings = strings,
                            onClick = {
                                onOpenTroubleshooter()
                                showTroubleshooterSheet = true
                            },
                        )
                    }
                }

                item(key = "home_customize") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        TextButton(
                            onClick = { showCustomizeHomeSheet = true },
                            modifier = Modifier.alpha(0.75f),
                        ) {
                            Text(
                                text = strings.customizeHomeAction,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            } else if (state.isLoadingConfig) {
                item(key = "home_loading") { SkeletonList(count = 2) }
            }
        }
    }

    if (showProtectionSheet && state.isCustomProtection) {
        CustomProtectionSheet(
            state = state,
            loadComparisonGuides = loadComparisonGuides,
            onSelectGuideRepo = onSelectGuideRepo,
            onOpenProfileSettings = {
                showProtectionSheet = false
                onOpenProfileSettings()
            },
            onDismiss = { showProtectionSheet = false },
        )
    } else if (showProtectionSheet) {
        ProtectionModeSheet(
            state = state,
            previewTier = previewTier,
            detected = detected,
            evaluation = previewEvaluation,
            extraListCount = extraListCount,
            strings = strings,
            onPreviewTier = { previewTier = it },
            onSelectGuideRepo = onSelectGuideRepo,
            onSelectCustomProtection = onSelectCustomProtection,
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
            onDismiss = {
                showApplyDialog = false
                if (defaultCleanGuideExtrasInDialog) {
                    showGuideDetailsSheet = true
                } else {
                    showProtectionSheet = true
                }
            },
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
            onOpenLogs = { query, deviceId, deviceLabel ->
                showTroubleshooterSheet = false
                onOpenTroubleshooterLogs(query, deviceId, deviceLabel)
            },
            onViewAllowlistRule = { domain ->
                showTroubleshooterSheet = false
                onViewAllowlistRule(domain)
            },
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

    healthCheckSection?.let { section ->
        val detectedShortLabel = detected.tier.localizedShortLabel(isEnglish, state.selectedGuideRepo)
        val detectedLabel = if (detected.isCustom) {
            String.format(Locale.ROOT, strings.customModeFormat, detectedShortLabel)
        } else {
            detectedShortLabel
        }
        HealthCheckSheet(
            section = section,
            state = state,
            report = healthReport.copy(items = healthReport.items.sortedBy { it !in criticalIssues }),
            onRetestConnection = onCheckDnsConnection,
            onApplyFix = onApplyHealthFix,
            onCopyHostname = onCopyDomain,
            onResetToSetAndForget = {
                healthCheckSection = null
                onResetToSetAndForget()
            },
            onDismiss = { healthCheckSection = null },
            activeGuideLabel = if (state.isCustomProtection) {
                strings.customProtectionTitle
            } else {
                "${state.selectedGuideRepo.displayName} · $detectedLabel"
            },
            onOpenProtectionMode = {
                healthCheckSection = null
                previewTier = detected.tier
                showProtectionSheet = true
            },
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

    if (showCustomizeHomeSheet) {
        CustomizeHomeSheet(
            showQuerySummary = state.showHomeQuerySummary,
            showProtectionMode = state.showHomeProtectionMode,
            showTroubleshooter = state.showHomeTroubleshooter,
            strings = strings,
            onToggleQuerySummary = onSetShowHomeQuerySummary,
            onToggleProtectionMode = onSetShowHomeProtectionMode,
            onToggleTroubleshooter = onSetShowHomeTroubleshooter,
            onDismiss = { showCustomizeHomeSheet = false },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HomeQuerySummary(
    state: AppUiState,
    strings: AppStrings,
    onSelectHomeQueryRange: (HomeQueryRange) -> Unit,
    onOpenLogs: (blockedOnly: Boolean) -> Unit,
) {
    val isEnglish = strings.isEnglish
    val semantic = NextDnsThemeTokens.semantic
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

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = strings.querySummaryTitle,
                style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 0.5.sp),
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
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

        // Swiss flat segmented Bento telemetry strip (no nested card-inside-card).
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .alpha(statsAlpha)
                .clip(RoundedCornerShape(NextDnsThemeTokens.cardRadius))
                .clickable { onOpenLogs(state.analytics.blockedQueries > 0) },
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val compact = maxWidth < 260.dp || LocalDensity.current.fontScale >= 1.3f
                val metrics = listOf(
                    Triple(
                        strings.queriesLabel,
                        formatCompactCount(state.analytics.totalQueries, isEnglish),
                        MaterialTheme.colorScheme.onSurface,
                    ),
                    Triple(
                        strings.blockedLabel,
                        formatCompactCount(state.analytics.blockedQueries, isEnglish),
                        MaterialTheme.colorScheme.error,
                    ),
                    Triple(
                        strings.blockRateLabel,
                        "${state.analytics.blockedPercent}%",
                        if (state.analytics.blockedPercent > 0) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                    ),
                )
                if (compact) {
                    Column(verticalArrangement = Arrangement.spacedBy(NextDnsThemeTokens.rowGap)) {
                        metrics.forEachIndexed { index, (label, value, color) ->
                            val shape = when (index) {
                                0 -> RoundedCornerShape(
                                    topStart = NextDnsThemeTokens.cardRadius,
                                    topEnd = NextDnsThemeTokens.cardRadius,
                                    bottomStart = NextDnsThemeTokens.innerRadius,
                                    bottomEnd = NextDnsThemeTokens.innerRadius,
                                )
                                metrics.lastIndex -> RoundedCornerShape(
                                    topStart = NextDnsThemeTokens.innerRadius,
                                    topEnd = NextDnsThemeTokens.innerRadius,
                                    bottomStart = NextDnsThemeTokens.cardRadius,
                                    bottomEnd = NextDnsThemeTokens.cardRadius,
                                )
                                else -> RoundedCornerShape(NextDnsThemeTokens.innerRadius)
                            }
                            HeroStatColumn(
                                label = label,
                                value = value,
                                valueColor = color,
                                shape = shape,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(NextDnsThemeTokens.rowGap),
                    ) {
                        metrics.forEachIndexed { index, (label, value, color) ->
                            val shape = when (index) {
                                0 -> RoundedCornerShape(
                                    topStart = NextDnsThemeTokens.cardRadius,
                                    bottomStart = NextDnsThemeTokens.cardRadius,
                                    topEnd = NextDnsThemeTokens.innerRadius,
                                    bottomEnd = NextDnsThemeTokens.innerRadius,
                                )
                                metrics.lastIndex -> RoundedCornerShape(
                                    topStart = NextDnsThemeTokens.innerRadius,
                                    bottomStart = NextDnsThemeTokens.innerRadius,
                                    topEnd = NextDnsThemeTokens.cardRadius,
                                    bottomEnd = NextDnsThemeTokens.cardRadius,
                                )
                                else -> RoundedCornerShape(NextDnsThemeTokens.innerRadius)
                            }
                            HeroStatColumn(
                                label = label,
                                value = value,
                                valueColor = color,
                                shape = shape,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }

            if (state.analytics.totalQueries > 0L) {
                val blockedFrac = (state.analytics.blockedQueries.toFloat() / state.analytics.totalQueries.toFloat())
                    .coerceIn(0.02f, 1f)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(semantic.success.copy(alpha = 0.28f)),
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

@Composable
private fun ProtectionModeRow(
    detected: DetectedProfileTier,
    repo: GuideReferenceRepo,
    isCustomProtection: Boolean,
    isEnglish: Boolean,
    strings: AppStrings,
    onClick: () -> Unit,
) {
    val semantic = NextDnsThemeTokens.semantic
    val tierShortLabel = detected.tier.localizedShortLabel(isEnglish, repo)
    val valueText = when {
        isCustomProtection -> strings.customProtectionTitle
        detected.isCustom -> "${repo.displayName} · ${strings.customProtectionTitle}"
        else -> "${repo.displayName} · $tierShortLabel"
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
            if (!isCustomProtection && !detected.isCustom && detected.tier == YokoffingTier.SET_AND_FORGET) {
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CustomizeHomeSheet(
    showQuerySummary: Boolean,
    showProtectionMode: Boolean,
    showTroubleshooter: Boolean,
    strings: AppStrings,
    onToggleQuerySummary: (Boolean) -> Unit,
    onToggleProtectionMode: (Boolean) -> Unit,
    onToggleTroubleshooter: (Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        modifier = Modifier.statusBarsPadding(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = NextDnsThemeTokens.screenHorizontal)
                .padding(bottom = NextDnsThemeTokens.sheetBottom),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = strings.customizeHomeTitle,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                text = strings.customizeHomeSubtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            TonalGroup {
                CustomizeHomeToggleRow(
                    title = "${strings.devicePrivateDnsTitle} & ${strings.profileHealthTitle}",
                    subtitle = strings.customizeHomeStatusPinned,
                    checked = true,
                    enabled = false,
                    onCheckedChange = {},
                )
                GroupDivider()
                CustomizeHomeToggleRow(
                    title = strings.querySummaryTitle,
                    subtitle = strings.customizeHomeQuerySummaryDesc,
                    checked = showQuerySummary,
                    enabled = true,
                    onCheckedChange = onToggleQuerySummary,
                )
                GroupDivider()
                CustomizeHomeToggleRow(
                    title = strings.protectionModeLabel,
                    subtitle = strings.customizeHomeProtectionModeDesc,
                    checked = showProtectionMode,
                    enabled = true,
                    onCheckedChange = onToggleProtectionMode,
                )
                GroupDivider()
                CustomizeHomeToggleRow(
                    title = strings.troubleshooterTitle,
                    subtitle = strings.customizeHomeTroubleshooterDesc,
                    checked = showTroubleshooter,
                    enabled = true,
                    onCheckedChange = onToggleTroubleshooter,
                )
            }

            if (!showProtectionMode) {
                Text(
                    text = strings.customizeHomeProtectionHiddenHint,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun CustomizeHomeToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled) { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled,
        )
    }
}

@Composable
private fun HeroStatColumn(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    shape: RoundedCornerShape = RoundedCornerShape(NextDnsThemeTokens.cardRadius),
    valueColor: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface,
) {
    Surface(
        modifier = modifier,
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            width = NextDnsThemeTokens.hairlineBorder,
            color = MaterialTheme.colorScheme.outlineVariant.copy(
                alpha = if (NextDnsThemeTokens.isAmoled) 0.52f else 0.40f,
            ),
        ),
        tonalElevation = 0.dp,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 11.sp,
                    letterSpacing = 0.3.sp,
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFeatureSettings = NextDnsThemeTokens.tabularNumbersFeature,
                ),
                fontWeight = FontWeight.SemiBold,
                color = valueColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

