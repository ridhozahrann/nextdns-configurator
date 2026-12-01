package id.ridhozahrann.nextdns.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FactCheck
import androidx.compose.material.icons.automirrored.rounded.Rule
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import id.ridhozahrann.nextdns.core.util.buildPrivateDnsHostname
import id.ridhozahrann.nextdns.ui.components.ProfileSwitcherSheet
import id.ridhozahrann.nextdns.ui.components.SyncStatusBanner
import id.ridhozahrann.nextdns.ui.state.AppUiState
import id.ridhozahrann.nextdns.ui.state.MainViewModel
import id.ridhozahrann.nextdns.ui.state.UiEvent
import kotlinx.coroutines.launch

private data class NavDestination(
    val label: String,
    val icon: ImageVector,
)

private val destinations = listOf(
    NavDestination("Perlindungan", Icons.Rounded.Shield),
    NavDestination("Panduan", Icons.AutoMirrored.Rounded.FactCheck),
    NavDestination("Daftar", Icons.AutoMirrored.Rounded.Rule),
    NavDestination("Log", Icons.Rounded.History),
    NavDestination("Setelan", Icons.Rounded.Settings),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeShell(
    state: AppUiState,
    viewModel: MainViewModel,
) {
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var showProfileSheet by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is UiEvent.ShowSnackbar -> {
                    snackbarHostState.currentSnackbarData?.dismiss()
                    val result = snackbarHostState.showSnackbar(
                        message = event.message,
                        actionLabel = event.actionLabel,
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

    if (showProfileSheet) {
        ProfileSwitcherSheet(
            profiles = state.profiles,
            activeProfile = state.activeProfile,
            deviceName = state.privateDnsDeviceName,
            isManagingProfile = state.isManagingProfile,
            onSelect = viewModel::selectProfile,
            onCreateProfile = viewModel::createProfile,
            onRenameProfile = viewModel::renameProfile,
            onDeleteProfile = viewModel::deleteProfile,
            onCopyHostname = { host ->
                scope.launch {
                    snackbarHostState.showSnackbar("Disalin: $host")
                }
            },
            onDismiss = { showProfileSheet = false },
        )
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                TopAppBar(
                    title = {
                        TextButton(onClick = { showProfileSheet = true }) {
                            Column(horizontalAlignment = Alignment.Start) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = state.activeProfile?.name ?: "Profil NextDNS",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Icon(Icons.Rounded.ArrowDropDown, contentDescription = "Ganti profil")
                                }
                                state.activeProfile?.let { prof ->
                                    Text(
                                        text = buildPrivateDnsHostname(prof.id, state.privateDnsDeviceName),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    },
                    actions = {
                        FilterChip(
                            selected = state.isAdvancedMode,
                            onClick = { viewModel.setAdvancedMode(!state.isAdvancedMode) },
                            label = {
                                Text(if (state.isAdvancedMode) "Lanjutan" else "Sederhana")
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Tune,
                                    contentDescription = null,
                                    modifier = Modifier.padding(start = 2.dp),
                                )
                            },
                            modifier = Modifier.padding(end = 12.dp),
                        )
                    },
                )
            },
            bottomBar = {
                if (!useNavRail) {
                    NavigationBar {
                        destinations.forEachIndexed { idx, dest ->
                            NavigationBarItem(
                                selected = selectedTab == idx,
                                onClick = { selectedTab = idx },
                                icon = { Icon(dest.icon, contentDescription = dest.label) },
                                label = {
                                    Text(
                                        text = dest.label,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                },
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useNavRail) {
                    NavigationRail(modifier = Modifier.fillMaxHeight()) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(top = 8.dp),
                        ) {
                            destinations.forEachIndexed { idx, dest ->
                                NavigationRailItem(
                                    selected = selectedTab == idx,
                                    onClick = { selectedTab = idx },
                                    icon = { Icon(dest.icon, contentDescription = dest.label) },
                                    label = {
                                        Text(
                                            text = dest.label,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    },
                                )
                            }
                        }
                    }
                }

                Column(modifier = Modifier.fillMaxSize()) {
                    SyncStatusBanner(syncStatus = state.syncStatus)
                    Box(modifier = Modifier.weight(1f)) {
                        when (selectedTab) {
                            0 -> ProtectionScreen(
                                state = state,
                                onRefresh = viewModel::refreshProfileData,
                                onEnableAdvancedMode = { viewModel.setAdvancedMode(true) },
                                onToggleSectionBool = { sec, k, v, t ->
                                    viewModel.toggleSectionBoolean(sec, k, v, t)
                                },
                                onToggleBlocklist = viewModel::toggleBlocklist,
                                onToggleNative = viewModel::toggleNativeTracker,
                                onToggleCategory = viewModel::toggleParentalCategory,
                                onToggleService = viewModel::toggleParentalService,
                                onUpdateRecreation = viewModel::updateRecreationSchedule,
                                onApplySafePreset = viewModel::applySafePreset,
                            )
                            1 -> GuideScreen(
                                state = state,
                                onRefreshProfile = viewModel::refreshProfileData,
                                onAutoSyncGuideIfStale = viewModel::syncYokoffingGuideIfStale,
                                onSyncGuideFromGitHub = { viewModel.syncYokoffingGuide(force = true) },
                                onSelectTier = viewModel::setYokoffingTier,
                                onToggleSectionBool = { sec, k, v, t ->
                                    viewModel.toggleSectionBoolean(sec, k, v, t)
                                },
                                onToggleBlocklist = viewModel::toggleBlocklist,
                                onToggleNative = viewModel::toggleNativeTracker,
                                onUpdateLogLocation = viewModel::updateLogLocation,
                                onToggleTld = { tld, blocked -> viewModel.toggleTld(tld, blocked) },
                                onApplyTldPack = viewModel::applyTldPack,
                                onApplyDomainPack = viewModel::applyDomainPack,
                                onApplyBlocklistTier = viewModel::applyYokoffingBlocklistTier,
                                onApplyFullGuide = viewModel::applyFullYokoffingGuide,
                            )
                            2 -> ListsScreen(
                                state = state,
                                onSelectListType = viewModel::setActiveListType,
                                onSearchChange = viewModel::updateListSearch,
                                onRefresh = viewModel::refreshProfileData,
                                onAddDomain = viewModel::addDomain,
                                onToggleDomain = viewModel::toggleDomainActive,
                                onDeleteDomain = viewModel::deleteDomain,
                            )
                            3 -> LogsScreen(
                                state = state,
                                onSelectStatusFilter = viewModel::setLogStatusFilter,
                                onSearchChange = viewModel::updateLogSearchQuery,
                                onSelectDeviceFilter = viewModel::setLogDeviceFilter,
                                onSelectReasonFilter = viewModel::setLogReasonFilter,
                                onToggleDetailedAnalytics = viewModel::toggleDetailedAnalyticsExpanded,
                                onSelectAnalyticsRange = viewModel::setAnalyticsRange,
                                onRefresh = viewModel::reloadLogs,
                                onLoadMore = viewModel::loadMoreLogs,
                                onQuickAddDomain = { type, domain ->
                                    viewModel.addDomain(type, domain) { msg ->
                                        scope.launch { snackbarHostState.showSnackbar(msg) }
                                    }
                                },
                            )
                            4 -> SettingsScreen(
                                state = state,
                                onRefresh = viewModel::refreshProfileData,
                                onToggleSectionBool = { sec, k, v, t ->
                                    viewModel.toggleSectionBoolean(sec, k, v, t)
                                },
                                onUpdateRetention = viewModel::updateLogRetention,
                                onUpdateLocation = viewModel::updateLogLocation,
                                onSetDeviceName = viewModel::setPrivateDnsDeviceName,
                                onSetAdvancedMode = viewModel::setAdvancedMode,
                                onSetShowBeta = viewModel::setShowBetaFeatures,
                                onSetThemeMode = viewModel::setThemeMode,
                                onApplySafePreset = viewModel::applySafePreset,
                                onCopyHostname = { host ->
                                    scope.launch {
                                        snackbarHostState.showSnackbar("Disalin: $host")
                                    }
                                },
                                onLogout = viewModel::logout,
                            )
                        }
                    }
                }
            }
        }
    }
}
