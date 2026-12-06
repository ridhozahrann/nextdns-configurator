package id.ridhozahrann.nextdns.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import id.ridhozahrann.nextdns.core.i18n.LocalStrings
import id.ridhozahrann.nextdns.data.model.DomainListType
import id.ridhozahrann.nextdns.data.model.LogStatusFilter
import id.ridhozahrann.nextdns.data.model.ProfileRole
import id.ridhozahrann.nextdns.ui.components.ProfileSwitcherSheet
import id.ridhozahrann.nextdns.ui.components.SyncStatusBanner
import id.ridhozahrann.nextdns.ui.state.AppUiState
import id.ridhozahrann.nextdns.ui.state.MainViewModel
import id.ridhozahrann.nextdns.ui.state.UiEvent
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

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
) {
    val context = LocalContext.current
    val strings = LocalStrings.current
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    var selectedTab by rememberSaveable { mutableStateOf(HomeTab.HOME) }
    var showProfileSheet by remember { mutableStateOf(false) }

    val homeListState = rememberLazyListState()
    val logsListState = rememberLazyListState()
    val listsListState = rememberLazyListState()
    val settingsListState = rememberLazyListState()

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

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    val activeProfile = state.activeProfile
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.clickable(enabled = state.profiles.isNotEmpty()) {
                            showProfileSheet = true
                        },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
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
                                        style = MaterialTheme.typography.titleSmall,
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
                                }
                                if (activeProfile != null) {
                                    val sub = if (state.privateDnsDeviceName.isNotBlank()) {
                                        "${activeProfile.id} · ${state.privateDnsDeviceName}"
                                    } else {
                                        activeProfile.id
                                    }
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
                            if (state.profiles.isNotEmpty()) {
                                Icon(
                                    imageVector = Icons.Rounded.ArrowDropDown,
                                    contentDescription = strings.switchProfileDesc,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                },
                actions = {
                    IconButton(
                        onClick = { viewModel.refreshProfileData() },
                        enabled = !state.isLoadingConfig,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = strings.refresh,
                        )
                    }
                },
            )
        },
        bottomBar = {
            NavigationBar {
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
                                selectedTab = tab
                            }
                        },
                        icon = { Icon(imageVector = tab.icon, contentDescription = label) },
                        label = { Text(label) },
                    )
                }
            }
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            SyncStatusBanner(syncStatus = state.syncStatus)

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
                    when (tab) {
                        HomeTab.HOME -> HomeScreen(
                            state = state,
                            onRefresh = viewModel::refreshProfileData,
                            onSelectGuideRepo = viewModel::setGuideReferenceRepo,
                            onSelectTier = viewModel::setYokoffingTier,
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
                                selectedTab = HomeTab.LOGS
                            },
                            onPreviewSnapshotDiff = viewModel::previewSnapshotDiff,
                            onRestoreSnapshot = { id, onDone ->
                                viewModel.rollbackToSnapshot(id, onSuccess = onDone)
                            },
                            onDeleteSnapshot = viewModel::deleteSnapshot,
                            listState = homeListState,
                            onSelectRegionalBlocklistCode = viewModel::setRegionalBlocklistCode,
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
                        )

                        HomeTab.LISTS -> ListsScreen(
                            state = state,
                            onSelectListType = viewModel::setActiveListType,
                            onSearchChange = viewModel::updateListSearch,
                            onRefresh = viewModel::refreshProfileData,
                            onAddDomain = { type, domain, onErr, onSuccess ->
                                viewModel.addDomain(type, domain, onValidationError = onErr, onSuccess = onSuccess)
                            },
                            onToggleDomain = viewModel::toggleDomainActive,
                            onDeleteDomain = viewModel::deleteDomain,
                            onApplyDomainPack = { pack, enable ->
                                viewModel.applyDomainPack(pack, enable)
                            },
                            onCopyDomain = ::copyToClipboard,
                            listState = listsListState,
                        )

                        HomeTab.SETTINGS -> SettingsScreen(
                            state = state,
                            onSelectLanguage = viewModel::setAppLanguage,
                            onSetThemeMode = viewModel::setThemeMode,
                            onSetShowBeta = viewModel::setShowBetaFeatures,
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
                            listState = settingsListState,
                            events = viewModel.events,
                            onUpdateRecreationTimezone = viewModel::updateRecreationTimezone,
                            onApplyRecreationPresets = viewModel::applyRecreationScheduleMap,
                            onCheckForUpdates = { viewModel.checkForAppUpdates() },
                            onSelectRegionalBlocklistCode = viewModel::setRegionalBlocklistCode,
                        )
                    }
                }
            }
        }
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
            onDismiss = { showProfileSheet = false },
        )
    }
}
