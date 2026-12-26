package id.ridhozahrann.nextdns.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarDefaults
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.movableContentOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import id.ridhozahrann.nextdns.core.health.ProfileHealthAuditor
import id.ridhozahrann.nextdns.core.i18n.LocalStrings
import id.ridhozahrann.nextdns.core.security.BiometricAvailability
import id.ridhozahrann.nextdns.core.util.UpdateCheckState
import id.ridhozahrann.nextdns.core.util.formatClockTime
import id.ridhozahrann.nextdns.data.model.DomainListType
import id.ridhozahrann.nextdns.data.model.LogStatusFilter
import id.ridhozahrann.nextdns.data.model.ProfileRole
import id.ridhozahrann.nextdns.ui.components.OnboardingWizardSheet
import id.ridhozahrann.nextdns.ui.components.ActionButton
import id.ridhozahrann.nextdns.ui.components.ProfileCompareSheet
import id.ridhozahrann.nextdns.ui.components.ProfileSwitcherSheet
import id.ridhozahrann.nextdns.ui.components.SyncStatusBanner
import id.ridhozahrann.nextdns.ui.components.accountDisplayLabel
import id.ridhozahrann.nextdns.ui.state.AppUiState
import id.ridhozahrann.nextdns.ui.state.MainViewModel
import id.ridhozahrann.nextdns.ui.state.UiEvent
import id.ridhozahrann.nextdns.ui.theme.NextDnsThemeTokens
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.util.Locale

private enum class HomeTab(val icon: ImageVector) {
    HOME(Icons.Rounded.Home),
    LOGS(Icons.Rounded.History),
    LISTS(Icons.Rounded.Checklist),
    SETTINGS(Icons.Rounded.Settings),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeShell(
    state: AppUiState,
    viewModel: MainViewModel,
    biometricAvailability: BiometricAvailability = BiometricAvailability.UNAVAILABLE,
    openTroubleshooterRequest: Boolean = false,
    onConsumeOpenTroubleshooter: () -> Unit = {},
    sharedDomainRequest: String? = null,
    onConsumeSharedDomain: () -> Unit = {},
    onToggleAppLock: (Boolean) -> Unit = {},
    onOpenSecuritySettings: () -> Unit = {},
) {
    val context = LocalContext.current
    val strings = LocalStrings.current
    val snackbarHostState = remember { SnackbarHostState() }
    val snackbarHost = remember(snackbarHostState) {
        movableContentOf {
            SnackbarHost(hostState = snackbarHostState) { data ->
                Snackbar(
                    snackbarData = data,
                    actionOnNewLine = LocalDensity.current.fontScale >= 1.2f ||
                        LocalConfiguration.current.screenWidthDp <= 360,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                    shape = RoundedCornerShape(16.dp),
                )
            }
        }
    }
    val coroutineScope = rememberCoroutineScope()

    var selectedTab by rememberSaveable { mutableStateOf(HomeTab.HOME) }
    var showProfileSheet by remember { mutableStateOf(false) }
    var showCompareSheet by remember { mutableStateOf(false) }
    var troubleshooterRequestToken by remember { mutableStateOf(0) }
    var openProfileSettingsRequest by remember { mutableStateOf(false) }
    var reviewPresetRequested by remember(state.activeAccountId, state.activeProfile?.id) { mutableStateOf(false) }
    var pendingAllowlistRule by remember(state.activeAccountId, state.activeProfile?.id) { mutableStateOf<String?>(null) }
    var returnToLogsFromAllowlist by rememberSaveable(state.activeAccountId, state.activeProfile?.id) {
        mutableStateOf(false)
    }

    val tabStates = key(state.activeAccountId, state.activeProfile?.id) { rememberSaveableStateHolder() }
    val homeListState = key(state.activeAccountId, state.activeProfile?.id) { rememberLazyListState() }
    val logsListState = key(state.activeAccountId, state.activeProfile?.id) { rememberLazyListState() }
    val listsListState = key(state.activeAccountId, state.activeProfile?.id) { rememberLazyListState() }
    val settingsListState = key(state.activeAccountId, state.activeProfile?.id) { rememberLazyListState() }
    val topAppBarScrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()

    fun navigateToTab(tab: HomeTab) {
        returnToLogsFromAllowlist = false
        if (tab != HomeTab.LISTS) pendingAllowlistRule = null
        selectedTab = tab
    }

    fun openAllowlistRule(domain: String) {
        returnToLogsFromAllowlist = selectedTab == HomeTab.LOGS
        pendingAllowlistRule = domain
        viewModel.showAllowlistRule(domain)
        selectedTab = HomeTab.LISTS
    }

    BackHandler(enabled = selectedTab != HomeTab.HOME) {
        navigateToTab(if (selectedTab == HomeTab.LISTS && returnToLogsFromAllowlist) HomeTab.LOGS else HomeTab.HOME)
    }

    LaunchedEffect(state.activeAccountId, state.activeProfile?.id) {
        viewModel.checkDnsConnectionIfStale()
    }

    LaunchedEffect(state.activeAccountId, state.activeProfile?.id) {
        snackbarHostState.currentSnackbarData?.dismiss()
    }

    LaunchedEffect(
        selectedTab,
        state.activeAccountId,
        state.activeProfile?.id,
        state.logDataRevision,
        state.isApplyingGuidePreset,
        state.showHomeQuerySummary,
    ) {
        if (state.isApplyingGuidePreset) return@LaunchedEffect
        when (selectedTab) {
            HomeTab.HOME -> if (state.showHomeQuerySummary) viewModel.ensureHomeAnalyticsLoaded()
            HomeTab.LOGS -> viewModel.ensureLogsLoaded()
            else -> Unit
        }
    }

    LaunchedEffect(openTroubleshooterRequest, state.isAppLocked) {
        if (openTroubleshooterRequest && !state.isAppLocked) {
            navigateToTab(HomeTab.HOME)
            viewModel.loadRecentBlockedForTroubleshooter()
            troubleshooterRequestToken++
            onConsumeOpenTroubleshooter()
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.events.collectLatest { event ->
            when (event) {
                is UiEvent.ShowSnackbar -> {
                    snackbarHostState.currentSnackbarData?.dismiss()
                    val result = snackbarHostState.showSnackbar(
                        message = event.message,
                        actionLabel = event.actionLabel,
                        withDismissAction = event.actionLabel != null,
                        duration = if (event.actionLabel != null) {
                            SnackbarDuration.Long
                        } else {
                            SnackbarDuration.Short
                        },
                    )
                    if (result == SnackbarResult.ActionPerformed) {
                        event.onAction?.invoke()
                    }
                }
            }
        }
    }

    fun copyToClipboard(text: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("nextdns", text))
        if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.S_V2) {
            coroutineScope.launch {
                snackbarHostState.showSnackbar("${strings.copiedPrefix} $text")
            }
        }
    }

    val isAmoled = NextDnsThemeTokens.isAmoled
    Scaffold(
        modifier = Modifier.nestedScroll(topAppBarScrollBehavior.nestedScrollConnection),
        topBar = {
            TopAppBar(
                scrollBehavior = topAppBarScrollBehavior,
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    scrolledContainerColor = if (isAmoled) {
                        Color(0xFF0A0A0A)
                    } else {
                        MaterialTheme.colorScheme.surfaceContainer
                    },
                ),
                title = {
                    val activeProfile = state.activeProfile
                    val activeAccountLabel = if (state.accounts.size > 1) {
                        state.activeAccount?.let { acc ->
                            val idx = state.accounts.indexOfFirst { it.id == acc.id }.coerceAtLeast(0)
                            accountDisplayLabel(acc, idx, state.accounts.size, strings)
                        }
                    } else {
                        null
                    }
                    val canSwitch = state.profiles.isNotEmpty() || state.accounts.isNotEmpty()
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(enabled = canSwitch, role = Role.Button, onClickLabel = strings.switchProfileDesc) {
                                showProfileSheet = true
                            }
                            .heightIn(min = 48.dp)
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Column {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = activeProfile?.name ?: strings.defaultProfileName,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false),
                                )
                                if (activeProfile?.role == ProfileRole.VIEWER) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = MaterialTheme.colorScheme.secondaryContainer,
                                    ) {
                                        Text(
                                            text = strings.readOnlyShortBadge,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                                        )
                                    }
                                }
                                if (canSwitch) {
                                    Icon(
                                        imageVector = Icons.Rounded.ArrowDropDown,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                            if (activeProfile != null) {
                                val sub = buildList {
                                    if (!activeAccountLabel.isNullOrBlank()) add(activeAccountLabel)
                                    add(activeProfile.id)
                                }.joinToString(" · ")
                                Text(
                                    text = sub,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = FontFamily.Monospace,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                },
                actions = {
                    val isRefreshing = if (selectedTab == HomeTab.LOGS) state.isLoadingLogs else state.isLoadingConfig
                    IconButton(
                        onClick = {
                            when (selectedTab) {
                                HomeTab.HOME -> viewModel.refreshProfileData()
                                HomeTab.LOGS -> viewModel.reloadLogs(refreshDetailedAnalytics = true)
                                else -> viewModel.refreshProfileConfig()
                            }
                        },
                        enabled = !isRefreshing,
                    ) {
                        if (isRefreshing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = strings.refresh,
                            )
                        }
                    }
                },
            )
        },
        bottomBar = {
            Column(modifier = Modifier.fillMaxWidth()) {
                if (isAmoled) {
                    HorizontalDivider(
                        thickness = 0.5.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                    )
                }
                NavigationBar(
                    containerColor = if (isAmoled) Color.Black else NavigationBarDefaults.containerColor,
                    tonalElevation = if (isAmoled) 0.dp else NavigationBarDefaults.Elevation,
                ) {
                    HomeTab.entries.forEach { tab ->
                        val label = when (tab) {
                            HomeTab.HOME -> strings.navHome
                            HomeTab.LOGS -> strings.navLogs
                            HomeTab.LISTS -> strings.navLists
                            HomeTab.SETTINGS -> strings.navSettings
                        }
                        NavigationBarItem(
                            selected = selectedTab == tab,
                            onClick = {
                                if (selectedTab == tab) {
                                    val targetListState = when (tab) {
                                        HomeTab.HOME -> homeListState
                                        HomeTab.LOGS -> logsListState
                                        HomeTab.LISTS -> listsListState
                                        HomeTab.SETTINGS -> settingsListState
                                    }
                                    coroutineScope.launch {
                                        targetListState.animateScrollToItem(0)
                                    }
                                } else {
                                    navigateToTab(tab)
                                }
                            },
                            icon = {
                                if (tab == HomeTab.SETTINGS && state.updateCheckState is UpdateCheckState.UpdateAvailable) {
                                    BadgedBox(
                                        badge = {
                                            Badge()
                                        },
                                    ) {
                                        Icon(imageVector = tab.icon, contentDescription = label)
                                    }
                                } else {
                                    Icon(imageVector = tab.icon, contentDescription = label)
                                }
                            },
                            label = { Text(label) },
                        )
                    }
                }
            }
        },
        snackbarHost = {
            if (selectedTab != HomeTab.LISTS) snackbarHost()
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            SyncStatusBanner(syncStatus = state.syncStatus)

            if (state.configError != null &&
                (state.hasLoadedProfileData || selectedTab == HomeTab.SETTINGS || selectedTab == HomeTab.LOGS)
            ) {
                val lastLoadedClock = formatClockTime(state.lastLoadedAtMillis)
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ErrorOutline,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = if (state.hasLoadedProfileData) {
                                    "${strings.staleRefreshBannerPrefix} ${state.configError}"
                                } else {
                                    state.configError
                                },
                                style = MaterialTheme.typography.labelMedium,
                            )
                            if (lastLoadedClock != null) {
                                Text(
                                    text = String.format(Locale.ROOT, strings.showingDataFromFormat, lastLoadedClock),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.85f),
                                )
                            }
                        }
                        TextButton(
                            onClick = { viewModel.refreshProfileData() },
                            enabled = !state.isLoadingConfig,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        ) {
                            Text(strings.retryAction)
                        }
                    }
                }
            } else if (state.hasLoadedProfileData && state.partialLoadWarning != null) {
                val semantic = NextDnsThemeTokens.semantic
                Surface(
                    color = semantic.warningContainer,
                    contentColor = semantic.onWarningContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WarningAmber,
                            contentDescription = null,
                            tint = semantic.onWarningContainer,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = state.partialLoadWarning,
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(
                            onClick = { viewModel.refreshProfileData() },
                            enabled = !state.isLoadingConfig,
                            colors = ButtonDefaults.textButtonColors(contentColor = semantic.onWarningContainer),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        ) {
                            Text(strings.retryAction)
                        }
                    }
                }
            }

            if (state.activeProfile?.role == ProfileRole.VIEWER) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(16.dp),
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                            Text(
                                text = strings.readOnlyProfileBanner,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                            Text(
                                text = strings.viewerAskOwnerHint,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f),
                            )
                        }
                    }
                }
            }

            Box(modifier = Modifier.weight(1f)) {
                Crossfade(
                    targetState = selectedTab,
                    animationSpec = tween(durationMillis = 150),
                    label = "homeTab",
                ) { tab ->
                    tabStates.SaveableStateProvider(tab.name) {
                        when (tab) {
                            HomeTab.HOME -> HomeScreen(
                                state = state,
                                openTroubleshooterToken = troubleshooterRequestToken,
                                onConsumeTroubleshooterToken = { troubleshooterRequestToken = 0 },
                                onRefresh = viewModel::refreshProfileData,
                                onSelectHomeQueryRange = viewModel::setHomeQueryRange,
                                onSelectGuideRepo = viewModel::setGuideReferenceRepo,
                                onSelectCustomProtection = { viewModel.selectProtectionReference(null) },
                                loadComparisonGuides = viewModel::loadComparisonGuides,
                                onOpenProfileSettings = {
                                    openProfileSettingsRequest = true
                                    navigateToTab(HomeTab.SETTINGS)
                                },
                                onSelectTier = viewModel::setYokoffingTier,
                                reviewPresetRequested = reviewPresetRequested,
                                onConsumePresetReview = { reviewPresetRequested = false },
                                onApplyFullGuide = viewModel::applyFullYokoffingGuide,
                                onSyncGuide = { viewModel.syncYokoffingGuide(force = true) },
                                onToggleSectionBoolean = { section, key, nextVal, title ->
                                    viewModel.toggleSectionBoolean(section, key, nextVal, title)
                                },
                                onApplyBlocklistTier = viewModel::applyYokoffingBlocklistTier,
                                onToggleBlocklist = viewModel::toggleBlocklist,
                                onUpdateLogLocation = viewModel::updateLogLocation,
                                onUpdateLogRetention = viewModel::updateLogRetention,
                                onToggleParentalCategory = { id, active, title ->
                                    viewModel.toggleParentalCategory(id, active, title)
                                },
                                onApplyTldPack = { tlds, blockAll ->
                                    viewModel.applyTldPack(tlds, blockAll)
                                },
                                onToggleTld = { tld, blocked ->
                                    viewModel.toggleTld(tld, blocked)
                                },
                                onApplyDomainPack = { pack, enable ->
                                    viewModel.applyDomainPack(pack, enable)
                                },
                                onOpenTroubleshooter = viewModel::loadRecentBlockedForTroubleshooter,
                                onAllowDomainQuick = viewModel::allowDomainQuick,
                                onResetToSetAndForget = viewModel::applySafePreset,
                                onToggleSinglePackDomain = { listType, domain, enable ->
                                    val list = if (listType == DomainListType.ALLOWLIST) state.allowlist else state.denylist
                                    val existing = list.firstOrNull { it.id.equals(domain, ignoreCase = true) }
                                    if (enable) {
                                        if (existing != null) {
                                            viewModel.toggleDomainActive(listType, existing.id, true)
                                        } else {
                                            viewModel.addDomain(listType, domain)
                                        }
                                    } else if (existing != null) {
                                        viewModel.toggleDomainActive(listType, existing.id, false)
                                    }
                                },
                                onCopyDomain = ::copyToClipboard,
                                onCheckDnsConnection = viewModel::checkDnsConnection,
                                onApplyHealthFix = viewModel::applyHealthFix,
                                onOpenLogs = { blockedOnly ->
                                    if (blockedOnly) {
                                        viewModel.setLogStatusFilter(LogStatusFilter.BLOCKED)
                                    }
                                    navigateToTab(HomeTab.LOGS)
                                },
                                onOpenTroubleshooterLogs = { query, deviceId, deviceLabel ->
                                    viewModel.openTroubleshooterLogs(query, deviceId, deviceLabel)
                                    navigateToTab(HomeTab.LOGS)
                                },
                                onViewAllowlistRule = ::openAllowlistRule,
                                onPreviewSnapshotDiff = viewModel::previewSnapshotDiff,
                                onRestoreSnapshot = { id, onDone ->
                                    viewModel.rollbackToSnapshot(id, onSuccess = onDone)
                                },
                                onDeleteSnapshot = viewModel::deleteSnapshot,
                                listState = homeListState,
                                onSelectRegionalBlocklistCode = viewModel::setRegionalBlocklistCode,
                                onSetShowHomeQuerySummary = viewModel::setShowHomeQuerySummary,
                                onSetShowHomeProtectionMode = viewModel::setShowHomeProtectionMode,
                                onSetShowHomeTroubleshooter = viewModel::setShowHomeTroubleshooter,
                            )

                            HomeTab.LOGS -> LogsScreen(
                                state = state,
                                onSearchChange = viewModel::updateLogSearchQuery,
                                onSelectStatus = viewModel::setLogStatusFilter,
                                onRefresh = { viewModel.reloadLogs(refreshDetailedAnalytics = true) },
                                onLoadMore = viewModel::loadMoreLogs,
                                onQuickAddDomain = { listType, domain ->
                                    if (listType == DomainListType.ALLOWLIST) {
                                        viewModel.allowDomainQuick(domain)
                                    } else {
                                        viewModel.addDomain(listType, domain)
                                    }
                                },
                                onCopyDomain = ::copyToClipboard,
                                onToggleDetailedAnalytics = viewModel::toggleDetailedAnalyticsExpanded,
                                onSelectAnalyticsRange = viewModel::setAnalyticsRange,
                                onSelectDeviceFilter = viewModel::setLogDeviceFilter,
                                onSelectReasonFilter = viewModel::setLogReasonFilter,
                                onClearFilters = viewModel::clearLogFilters,
                                listState = logsListState,
                                onSelectLiveLogInterval = viewModel::setLiveLogRefreshInterval,
                                onSilentRefresh = {
                                    viewModel.reloadLogs(refreshDetailedAnalytics = false, silent = true)
                                },
                                onEnableLogs = {
                                    viewModel.toggleSectionBoolean(
                                        "settings",
                                        "logs.enabled",
                                        true,
                                        strings.enableLogsAction,
                                    )
                                },
                                onRetryDetailedAnalytics = viewModel::loadDetailedAnalytics,
                                onViewAllowlistRule = ::openAllowlistRule,
                            )

                            HomeTab.LISTS -> ListsScreen(
                                state = state,
                                onSelectListType = viewModel::setActiveListType,
                                onSearchChange = viewModel::updateListSearch,
                                onRefresh = viewModel::refreshProfileConfig,
                                onAddDomain = { type, domain, onErr, onSuccess ->
                                    viewModel.addDomain(type, domain, onValidationError = onErr, onSuccess = onSuccess)
                                },
                                onAddDomainsBulk = { type, rawInput, onErr, onSuccess ->
                                    viewModel.addDomainsBulk(type, rawInput, onValidationError = onErr, onSuccess = onSuccess)
                                },
                                onToggleDomain = viewModel::toggleDomainActive,
                                onDeleteDomain = viewModel::deleteDomain,
                                onApplyDomainPack = { pack, enable ->
                                    viewModel.applyDomainPack(pack, enable)
                                },
                                onCopyDomain = ::copyToClipboard,
                                onSearchInLogs = { domain ->
                                    viewModel.openDomainLogs(domain)
                                    navigateToTab(HomeTab.LOGS)
                                },
                                openRuleDomain = pendingAllowlistRule,
                                onConsumeOpenRule = { pendingAllowlistRule = null },
                                listState = listsListState,
                                snackbarHost = {
                                    if (selectedTab == HomeTab.LISTS) snackbarHost()
                                },
                            )

                            HomeTab.SETTINGS -> SettingsScreen(
                                state = state,
                                onSetThemeMode = viewModel::setThemeMode,
                                onSetShowBeta = viewModel::setShowBetaFeatures,
                                onSetAdvancedMode = viewModel::setAdvancedMode,
                                onUndoLastChange = viewModel::undoLastChange,
                                onPrivateDnsDeviceNameChange = viewModel::setPrivateDnsDeviceName,
                                onCopyHostname = ::copyToClipboard,
                                onToggleSectionBoolean = { section, key, nextVal, title ->
                                    viewModel.toggleSectionBoolean(section, key, nextVal, title)
                                },
                                onToggleBlocklist = { id, enabled, title ->
                                    viewModel.toggleBlocklist(id, enabled, title)
                                },
                                onToggleNative = { id, enabled, title ->
                                    viewModel.toggleNativeTracker(id, enabled, title)
                                },
                                onToggleTld = { tld, blocked ->
                                    viewModel.toggleTld(tld, blocked)
                                },
                                onToggleParentalCategory = { id, active, title ->
                                    viewModel.toggleParentalCategory(id, active, title)
                                },
                                onToggleParentalService = { id, active, title ->
                                    viewModel.toggleParentalService(id, active, title)
                                },
                                onUpdateRecreationSchedule = viewModel::updateRecreationSchedule,
                                onUpdateLogRetention = viewModel::updateLogRetention,
                                onUpdateLogLocation = viewModel::updateLogLocation,
                                onClearLogs = viewModel::clearProfileLogs,
                                onExportBackupJson = viewModel::exportActiveProfileBackupJson,
                                onBackupExportResult = viewModel::notifyBackupExportResult,
                                onBackupImportError = viewModel::notifyBackupImportError,
                                onImportBackupJson = viewModel::importProfileBackup,
                                onPreviewSnapshotDiff = viewModel::previewSnapshotDiff,
                                onRestoreSnapshot = { id, onDone ->
                                    viewModel.rollbackToSnapshot(id, onSuccess = onDone)
                                },
                                onDeleteSnapshot = viewModel::deleteSnapshot,
                                onLogout = viewModel::logout,
                                onSwitchAccount = { id -> viewModel.switchAccount(id) },
                                onAddAccount = viewModel::addAccount,
                                onRenameAccount = viewModel::renameAccount,
                                onRemoveAccount = { id -> viewModel.removeAccount(id) },
                                biometricAvailability = biometricAvailability,
                                onToggleAppLock = onToggleAppLock,
                                onSelectAppLockTimeout = viewModel::setAppLockTimeout,
                                onSetHideAppPreview = viewModel::setHideAppPreview,
                                onOpenSecuritySettings = onOpenSecuritySettings,
                                listState = settingsListState,
                                events = viewModel.events,
                                onUpdateRecreationTimezone = viewModel::updateRecreationTimezone,
                                onApplyRecreationPresets = viewModel::applyRecreationScheduleMap,
                                onCheckForUpdates = { viewModel.checkForAppUpdates() },
                                onSelectRegionalBlocklistCode = viewModel::setRegionalBlocklistCode,
                                onAddRewrite = { name, content, onErr, onSuccess ->
                                    viewModel.addRewrite(name, content, onValidationError = onErr, onSuccess = onSuccess)
                                },
                                onDeleteRewrite = viewModel::deleteRewrite,
                                onOpenCompareProfiles = { showCompareSheet = true },
                                onOpenOnboardingWizard = viewModel::openOnboardingWizard,
                                openProfileSettingsRequest = openProfileSettingsRequest,
                                onConsumeProfileSettingsRequest = { openProfileSettingsRequest = false },
                            )
                        }
                    }
                }
            }
        }
    }

    if (sharedDomainRequest != null && !state.isAppLocked) {
        val activeDenyLower = remember(state.denylist) {
            state.denylist.filter { it.active }.map { it.id.lowercase(Locale.ROOT) }.toSet()
        }
        val safetyHint = remember(sharedDomainRequest, activeDenyLower, state.yokoffingGuide) {
            ProfileHealthAuditor.analyzeDomainInput(
                rawDomain = sharedDomainRequest,
                targetList = DomainListType.ALLOWLIST,
                oppositeActiveDomainsLower = activeDenyLower,
                guideExemptDomains = ProfileHealthAuditor.guideExemptDomainSet(state.yokoffingGuide.denylistPacks),
            )
        }
        val semantic = NextDnsThemeTokens.semantic
        val canEdit = state.activeProfile?.canEditSettings != false
        AlertDialog(
            onDismissRequest = onConsumeSharedDomain,
            title = { Text(strings.sharedDomainDialogTitle) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = strings.sharedDomainDialogSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = sharedDomainRequest,
                        style = MaterialTheme.typography.bodyMedium,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.SemiBold,
                    )
                    if (safetyHint != null) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (safetyHint.isWarning) {
                                semantic.warningContainer
                            } else {
                                MaterialTheme.colorScheme.secondaryContainer
                            },
                        ) {
                            Text(
                                text = safetyHint.localizedMessage(strings.isEnglish),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (safetyHint.isWarning) semantic.onWarningContainer else MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            )
                        }
                    }
                }
            },
            confirmButton = {
                ActionButton(
                    text = if (safetyHint?.isWarning == true) strings.allowAnywayAction else strings.allow,
                    onClick = {
                        viewModel.allowDomainQuick(sharedDomainRequest)
                        onConsumeSharedDomain()
                    },
                    enabled = canEdit,
                )
            },
            dismissButton = {
                TextButton(onClick = onConsumeSharedDomain) {
                    Text(strings.cancel)
                }
            },
        )
    }

    if (showProfileSheet) {
        ProfileSwitcherSheet(
            profiles = state.profiles,
            activeProfile = state.activeProfile,
            deviceName = state.privateDnsDeviceName,
            isMutating = state.isMutatingProfile,
            onSelectProfile = viewModel::selectProfile,
            onCopyHostname = ::copyToClipboard,
            onCreateProfile = viewModel::createProfile,
            onRenameProfile = viewModel::renameProfile,
            onDeleteProfile = viewModel::deleteProfile,
            accounts = state.accounts,
            activeAccountId = state.activeAccountId,
            isSwitchingAccount = state.isSwitchingAccount,
            onSwitchAccount = viewModel::switchAccount,
            onAddAccount = viewModel::addAccount,
            onCompareProfiles = {
                showProfileSheet = false
                showCompareSheet = true
            },
            onDismiss = { showProfileSheet = false },
        )
    }

    if (showCompareSheet) {
        ProfileCompareSheet(
            profiles = state.profiles,
            activeProfile = state.activeProfile,
            leftProfileId = state.compareLeftProfileId,
            rightProfileId = state.compareRightProfileId,
            leftConfig = state.compareLeftConfig,
            rightConfig = state.compareRightConfig,
            isLoading = state.isLoadingProfileComparison,
            errorMessage = state.profileComparisonError,
            catalog = state.catalog,
            canEditActiveProfile = state.activeProfile?.canEditSettings != false,
            isSyncing = state.isApplyingGuidePreset,
            onSelectProfiles = { leftId, rightId ->
                viewModel.compareProfiles(leftId, rightId)
            },
            onSyncToActiveProfile = { sourceProfile, sourceConfig, onDone ->
                viewModel.syncProfileFromComparison(
                    sourceProfileId = sourceProfile.id,
                    sourceProfileName = sourceProfile.name,
                    sourceConfig = sourceConfig,
                    onError = { _ -> onDone() },
                    onSuccess = onDone,
                )
            },
            onDismiss = {
                showCompareSheet = false
                viewModel.clearProfileComparison()
            },
        )
    }

    if (state.showOnboardingWizard) {
        OnboardingWizardSheet(
            state = state,
            onDeviceNameChange = viewModel::setPrivateDnsDeviceName,
            onCopyHostname = ::copyToClipboard,
            onCheckDnsConnection = viewModel::checkDnsConnection,
            onComplete = viewModel::completeOnboardingWizard,
            onSelectReference = viewModel::selectProtectionReference,
            onSelectTier = viewModel::setYokoffingTier,
            onCompleteAndReview = {
                navigateToTab(HomeTab.HOME)
                reviewPresetRequested = true
                viewModel.completeOnboardingWizard()
            },
        )
    }
}
