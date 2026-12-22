package id.ridhozahrann.nextdns.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FamilyRestroom
import androidx.compose.material.icons.automirrored.rounded.CompareArrows
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Http
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Policy
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import id.ridhozahrann.nextdns.BuildConfig
import id.ridhozahrann.nextdns.core.backup.ProfileBackupManager
import id.ridhozahrann.nextdns.core.backup.ProfileConfigDiffSummary
import id.ridhozahrann.nextdns.core.i18n.LocalStrings
import id.ridhozahrann.nextdns.core.security.BiometricAvailability
import id.ridhozahrann.nextdns.core.storage.AppLockTimeout
import id.ridhozahrann.nextdns.core.storage.AppThemeMode
import id.ridhozahrann.nextdns.core.storage.StoredAccountSummary
import id.ridhozahrann.nextdns.core.util.GitHubAppUpdateChecker
import id.ridhozahrann.nextdns.core.util.UpdateCheckState
import id.ridhozahrann.nextdns.core.util.buildDohUrl
import id.ridhozahrann.nextdns.core.util.buildPrivateDnsHostname
import id.ridhozahrann.nextdns.core.util.formatRelativeSyncTime
import id.ridhozahrann.nextdns.data.model.DnsRewrite
import id.ridhozahrann.nextdns.data.model.ProfileFullConfig
import id.ridhozahrann.nextdns.data.model.RecreationWindow
import id.ridhozahrann.nextdns.data.model.SecurityConfig
import id.ridhozahrann.nextdns.ui.components.AddAccountDialog
import id.ridhozahrann.nextdns.ui.components.GroupDivider
import id.ridhozahrann.nextdns.ui.components.ActionButton
import id.ridhozahrann.nextdns.ui.components.RemoveAccountConfirmDialog
import id.ridhozahrann.nextdns.ui.components.RenameAccountDialog
import id.ridhozahrann.nextdns.ui.components.RollbackSnapshotsSheet
import id.ridhozahrann.nextdns.ui.components.SectionHeader
import id.ridhozahrann.nextdns.ui.components.TonalGroup
import id.ridhozahrann.nextdns.ui.components.accountDisplayLabel
import id.ridhozahrann.nextdns.ui.components.openNetworkSettings
import id.ridhozahrann.nextdns.ui.components.verticalLazyScrollbar
import id.ridhozahrann.nextdns.ui.state.AppUiState
import id.ridhozahrann.nextdns.ui.state.UiEvent
import id.ridhozahrann.nextdns.ui.theme.NextDnsThemeTokens
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.util.Locale

fun settingsMatchesQuery(query: String, vararg terms: String): Boolean {
    val q = query.trim()
    if (q.isEmpty()) return true
    val tokens = q.split(Regex("\\s+")).filter { it.isNotBlank() }
    return tokens.all { token ->
        terms.any { it.contains(token, ignoreCase = true) }
    }
}

private enum class SettingsPage {
    PROFILE, BACKUP, DEVICE, PREFERENCES, ACCOUNT, APP_LOCK, ADVANCED, ABOUT,
}

private data class ProfileControlDestination(
    val category: ProfileControlCategory,
    val advanced: Boolean = false,
)

@Composable
fun SettingsScreen(
    state: AppUiState,
    onSetThemeMode: (AppThemeMode) -> Unit,
    onSetShowBeta: (Boolean) -> Unit,
    onSetAdvancedMode: (Boolean) -> Unit = {},
    onUndoLastChange: () -> Unit = {},
    onPrivateDnsDeviceNameChange: (String) -> Unit = {},
    onCopyHostname: (String) -> Unit,
    onToggleSectionBoolean: (section: String, key: String, newValue: Boolean, displayTitle: String?) -> Unit,
    onToggleBlocklist: (blocklistId: String, enabled: Boolean, title: String) -> Unit,
    onToggleNative: (nativeId: String, enabled: Boolean, title: String) -> Unit,
    onToggleTld: (tld: String, blocked: Boolean) -> Unit,
    onToggleParentalCategory: (categoryId: String, active: Boolean, title: String) -> Unit,
    onToggleParentalService: (serviceId: String, active: Boolean, title: String) -> Unit,
    onUpdateRecreationSchedule: (dayKey: String, window: RecreationWindow?) -> Unit,
    onUpdateLogRetention: (Int) -> Unit,
    onUpdateLogLocation: (String) -> Unit,
    onClearLogs: () -> Unit = {},
    onExportBackupJson: () -> String? = { null },
    onBackupExportResult: (Boolean) -> Unit = {},
    onBackupImportError: (String) -> Unit = {},
    onImportBackupJson: (rawJson: String, selectedSections: Set<String>?, onError: (String) -> Unit, onSuccess: () -> Unit) -> Unit = { _, _, _, _ -> },
    onPreviewSnapshotDiff: (snapshotId: String) -> ProfileConfigDiffSummary? = { null },
    onRestoreSnapshot: (snapshotId: String, onDone: () -> Unit) -> Unit = { _, _ -> },
    onDeleteSnapshot: (snapshotId: String) -> Unit = {},
    onLogout: () -> Unit,
    onSwitchAccount: (String) -> Unit = {},
    onAddAccount: (label: String, apiKey: String, onError: (String) -> Unit, onSuccess: () -> Unit) -> Unit = { _, _, _, _ -> },
    onRenameAccount: (accountId: String, label: String, onError: (String) -> Unit, onSuccess: () -> Unit) -> Unit = { _, _, _, _ -> },
    onRemoveAccount: (String) -> Unit = {},
    biometricAvailability: BiometricAvailability = BiometricAvailability.UNAVAILABLE,
    onToggleAppLock: (Boolean) -> Unit = {},
    onSelectAppLockTimeout: (AppLockTimeout) -> Unit = {},
    onSetHideAppPreview: (Boolean) -> Unit = {},
    onOpenSecuritySettings: () -> Unit = {},
    listState: LazyListState = rememberLazyListState(),
    events: SharedFlow<UiEvent>? = null,
    onUpdateRecreationTimezone: (String) -> Unit = {},
    onApplyRecreationPresets: (Map<String, RecreationWindow>) -> Unit = {},
    onCheckForUpdates: () -> Unit = {},
    onSelectRegionalBlocklistCode: (String?) -> Unit = {},
    onAddRewrite: (name: String, content: String, onError: (String) -> Unit, onSuccess: () -> Unit) -> Unit = { _, _, _, _ -> },
    onDeleteRewrite: (DnsRewrite) -> Unit = {},
    onOpenCompareProfiles: (() -> Unit)? = null,
    onOpenOnboardingWizard: () -> Unit = {},
    openProfileSettingsRequest: Boolean = false,
    onConsumeProfileSettingsRequest: () -> Unit = {},
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val haptic = LocalHapticFeedback.current
    val strings = LocalStrings.current
    val isEnglish = strings.isEnglish
    val semantic = NextDnsThemeTokens.semantic
    val coroutineScope = rememberCoroutineScope()
    val canEdit = state.activeProfile?.canEditSettings != false &&
        (state.hasLoadedProfileData || (!state.isLoadingConfig && state.configError == null))

    var activeControl by remember(state.activeProfile?.id) { mutableStateOf<ProfileControlDestination?>(null) }
    var showThemeDialog by remember { mutableStateOf(false) }
    var showDeviceDnsDialog by remember { mutableStateOf(false) }
    var showRestoreMethodDialog by remember { mutableStateOf(false) }
    var showLogoutDialog by remember { mutableStateOf(false) }
    var showAddAccountDialog by remember { mutableStateOf(false) }
    var renamingAccount by remember { mutableStateOf<Pair<StoredAccountSummary, String>?>(null) }
    var removingAccount by remember { mutableStateOf<Pair<StoredAccountSummary, String>?>(null) }
    var showRollbackSheet by remember { mutableStateOf(false) }
    var pendingImportJson by remember { mutableStateOf<String?>(null) }
    var showPasteJsonDialog by remember { mutableStateOf(false) }
    var settingsQuery by rememberSaveable { mutableStateOf("") }
    var settingsPage by rememberSaveable { mutableStateOf<SettingsPage?>(null) }
    var showGlossaryDialog by remember { mutableStateOf(false) }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val json = onExportBackupJson()
        if (json == null) {
            onBackupExportResult(false)
            return@rememberLauncherForActivityResult
        }
        coroutineScope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openOutputStream(uri)?.use { stream ->
                        stream.write(json.toByteArray(Charsets.UTF_8))
                        stream.flush()
                    } ?: error("Null output stream")
                }.isSuccess
            }
            onBackupExportResult(ok)
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        coroutineScope.launch {
            val readOutcome = withContext(Dispatchers.IO) {
                readBoundedUtf8Text(
                    context = context,
                    uri = uri,
                    maxBytes = ProfileBackupManager.MAX_BACKUP_BYTES,
                )
            }
            when (readOutcome) {
                is BoundedReadOutcome.Success -> {
                    if (readOutcome.text.isBlank()) {
                        onBackupImportError(strings.importInvalidJsonError)
                    } else {
                        pendingImportJson = readOutcome.text
                    }
                }
                BoundedReadOutcome.TooLarge -> onBackupImportError(strings.backupImportTooLarge)
                BoundedReadOutcome.Failed -> onBackupImportError(strings.backupImportReadFailed)
            }
        }
    }

    val profileId = state.activeProfile?.id
    val privateDnsHostname = profileId?.let {
        buildPrivateDnsHostname(it, state.privateDnsDeviceName)
    } ?: "xxxxxx.dns.nextdns.io"
    val dohUrl = profileId?.let {
        buildDohUrl(it, state.privateDnsDeviceName)
    } ?: "https://dns.nextdns.io/xxxxxx"
    val profileContext = state.activeProfile?.name?.takeIf { it.isNotBlank() }?.let {
        String.format(Locale.ROOT, strings.settingsActiveProfileFormat, it)
    }
    val (advancedSearchTerms, profileSearchTerms) = remember(state.catalog, isEnglish) {
        val (advancedFeatures, profileFeatures) = state.catalog.features.partition { it.isTechnicalProfileControl() }
        advancedFeatures.map { it.localizedTitle(isEnglish) }.toTypedArray() to
            profileFeatures.map { it.localizedTitle(isEnglish) }.toTypedArray()
    }

    val showPrefs = settingsMatchesQuery(
        settingsQuery,
        strings.sectionPreferences,
        strings.appearanceLabel,
        "theme",
        "dark",
        "light",
    )
    val showDeviceDns = settingsMatchesQuery(
        settingsQuery,
        strings.sectionDeviceDns,
        strings.deviceNameLabel,
        "private dns",
        "dot",
        "doh",
        "hostname",
        "url",
        privateDnsHostname,
    )
    val showControls = settingsMatchesQuery(
        settingsQuery,
        strings.sectionProfileControls,
        strings.sectionProfileControlsSubtitle,
        strings.controlSecurity,
        strings.controlPrivacy,
        strings.controlParental,
        strings.profileLoggingTitle,
        "security",
        "blocklist",
        "parental",
        "query logs",
        "query logging",
        "block page",
        *profileSearchTerms,
    )
    val showAdvanced = settingsMatchesQuery(
        settingsQuery,
        strings.sectionAdvancedSettings,
        strings.advancedSettingsSummary,
        strings.advancedModeTitle,
        strings.showBetaTitle,
        strings.controlRewrites,
        strings.controlNextDnsSettings,
        strings.nativeTrackingEditorTitle,
        strings.recreationHeader,
        strings.logRetentionTitle,
        strings.logLocationTitle,
        strings.clearLogsTitle,
        "beta",
        "tld",
        "ecs",
        "cname",
        "cache",
        "logs",
        "experimental",
        "web3",
        "recreation timezone",
        *advancedSearchTerms,
    )
    val showBackup = settingsMatchesQuery(
        settingsQuery,
        strings.sectionBackupAndHistory,
        strings.exportBackupTitle,
        strings.importBackupTitle,
        strings.restoreBackupRowTitle,
        strings.pasteJsonDialogTitle,
        strings.rollbackHistoryTitle,
        strings.compareProfilesTitle,
        "backup",
        "export",
        "import",
        "restore",
        "json",
        "rollback",
        "snapshot",
        "compare",
    )
    val showAccount = settingsMatchesQuery(
        settingsQuery,
        strings.sectionAccount,
        strings.addAccountAction,
        "account",
        "api key",
        "logout",
        "sign out",
    )
    val showAppSecurity = settingsMatchesQuery(
        settingsQuery,
        strings.sectionAppLock,
        strings.appLockToggleTitle,
        strings.appLockTimeoutTitle,
        strings.hideAppPreviewTitle,
        "biometric",
        "fingerprint",
        "app lock",
        "security",
        "timeout",
        "recents",
        "hide preview",
        "flag_secure",
    )
    val showAbout = settingsMatchesQuery(
        settingsQuery,
        strings.sectionAboutAndUpdates,
        strings.appVersionLabel,
        strings.onboardingReplayTitle,
        strings.checkForUpdatesTitle,
        strings.aboutRepoTitle,
        strings.aboutWikiTitle,
        strings.aboutChangelogTitle,
        strings.aboutLicenseTitle,
        "version",
        "onboarding",
        "setup",
        "wizard",
        "update",
        "github",
        "wiki",
        "changelog",
        "sha256",
        "license",
        "mit",
        "privacy",
        strings.glossaryTitle,
        "glossary",
        "terms",
    )

    // Hub mode (no page selected, no query) shows only the hub; searching or opening a
    // hub row shows the matching section(s).
    val isSearching = settingsQuery.isNotBlank()
    fun sectionVisible(page: SettingsPage, matches: Boolean): Boolean =
        settingsPage == page || (settingsPage == null && isSearching && matches)

    val visiblePrefs = sectionVisible(SettingsPage.PREFERENCES, showPrefs)
    val visibleDeviceDns = sectionVisible(SettingsPage.DEVICE, showDeviceDns)
    val visibleControls = sectionVisible(SettingsPage.PROFILE, showControls)
    val visibleBackup = sectionVisible(SettingsPage.BACKUP, showBackup)
    val visibleAccount = sectionVisible(SettingsPage.ACCOUNT, showAccount)
    val visibleAppSecurity = sectionVisible(SettingsPage.APP_LOCK, showAppSecurity)
    val visibleAdvanced = sectionVisible(SettingsPage.ADVANCED, showAdvanced)
    val visibleAbout = sectionVisible(SettingsPage.ABOUT, showAbout)

    fun openPage(page: SettingsPage?) {
        focusManager.clearFocus()
        settingsQuery = ""
        settingsPage = page
        coroutineScope.launch { listState.scrollToItem(0) }
    }

    fun openProfileControl(category: ProfileControlCategory, advanced: Boolean = false) {
        focusManager.clearFocus()
        activeControl = ProfileControlDestination(category, advanced)
    }

    LaunchedEffect(openProfileSettingsRequest) {
        if (openProfileSettingsRequest) {
            openPage(null)
            onConsumeProfileSettingsRequest()
        }
    }

    BackHandler(enabled = settingsPage != null) {
        openPage(null)
    }

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .verticalLazyScrollbar(listState, draggable = true),
        contentPadding = PaddingValues(horizontal = NextDnsThemeTokens.screenHorizontal, vertical = NextDnsThemeTokens.screenVertical),
        verticalArrangement = Arrangement.spacedBy(NextDnsThemeTokens.sectionGap),
    ) {
        item(key = "settings_search") {
            OutlinedTextField(
                value = settingsQuery,
                onValueChange = {
                    settingsQuery = it
                    if (it.isNotBlank()) settingsPage = null
                },
                label = { Text(strings.searchSettingsLabel) },
                placeholder = { Text(strings.searchSettingsPlaceholder) },
                leadingIcon = {
                    Icon(imageVector = Icons.Rounded.Search, contentDescription = null)
                },
                trailingIcon = {
                    if (settingsQuery.isNotEmpty()) {
                        IconButton(onClick = { settingsQuery = "" }) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = strings.clearSearchDesc,
                            )
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            )
        }

        if (settingsPage == null && !isSearching) {
            item(key = "settings_hub_profile") {
                TonalGroup {
                    ProfileControlRow(
                        icon = Icons.Rounded.Tune,
                        title = strings.sectionProfileControls,
                        subtitle = strings.sectionProfileControlsSubtitle,
                        onClick = { openPage(SettingsPage.PROFILE) },
                    )
                    GroupDivider()
                    ProfileControlRow(
                        icon = Icons.Rounded.History,
                        title = strings.sectionBackupAndHistory,
                        subtitle = strings.backupAndRestoreSummary,
                        onClick = { openPage(SettingsPage.BACKUP) },
                    )
                }
            }
            item(key = "settings_hub_app") {
                TonalGroup {
                    ProfileControlRow(
                        icon = Icons.Rounded.Dns,
                        title = strings.sectionDeviceDns,
                        subtitle = strings.deviceDnsHint,
                        onClick = { openPage(SettingsPage.DEVICE) },
                    )
                    GroupDivider()
                    ProfileControlRow(
                        icon = Icons.Rounded.Palette,
                        title = strings.sectionPreferences,
                        subtitle = state.themeMode.label(isEnglish),
                        onClick = { openPage(SettingsPage.PREFERENCES) },
                    )
                    GroupDivider()
                    ProfileControlRow(
                        icon = Icons.Rounded.Key,
                        title = strings.sectionAccount,
                        subtitle = strings.accountsEncryptedNote,
                        onClick = { openPage(SettingsPage.ACCOUNT) },
                    )
                    GroupDivider()
                    ProfileControlRow(
                        icon = Icons.Rounded.Lock,
                        title = strings.sectionAppLock,
                        subtitle = strings.appLockToggleTitle,
                        onClick = { openPage(SettingsPage.APP_LOCK) },
                    )
                }
            }
            item(key = "settings_hub_advanced") {
                TonalGroup {
                    ProfileControlRow(
                        icon = Icons.Rounded.Code,
                        title = strings.sectionAdvancedSettings,
                        subtitle = strings.advancedSettingsSummary,
                        onClick = { openPage(SettingsPage.ADVANCED) },
                    )
                    GroupDivider()
                    ProfileControlRow(
                        icon = Icons.Rounded.RocketLaunch,
                        title = strings.sectionAboutAndUpdates,
                        subtitle = strings.aboutPrivacyNote,
                        onClick = { openPage(SettingsPage.ABOUT) },
                    )
                }
            }
        }

        if (settingsPage != null) {
            item(key = "settings_back") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(role = Role.Button) { openPage(null) }
                        .heightIn(min = 48.dp)
                        .padding(horizontal = 4.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = strings.navigateBack,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }

        if (isSearching && !visiblePrefs && !visibleDeviceDns && !visibleControls && !visibleBackup &&
            !visibleAccount && !visibleAppSecurity && !visibleAdvanced && !visibleAbout
        ) {
            item(key = "settings_empty_search") {
                TonalGroup {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = strings.noSettingsMatchTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Medium,
                        )
                        Text(
                            text = strings.noSettingsMatchHint,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        FilledTonalButton(onClick = { openPage(null) }) {
                            Text(strings.clearSearchAction)
                        }
                    }
                }
            }
        }

        // 1. Device Private DNS
        if (visibleDeviceDns) {
            item(key = "settings_device_dns") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionHeader(title = strings.sectionDeviceDns)
                    TonalGroup {
                        val androidDns = state.androidPrivateDns
                        val androidMismatch = androidDns != null && androidDns.isSupported &&
                            androidDns.isDifferentNextDnsProfile(profileId) && !profileId.isNullOrBlank()
                        val androidReversed = androidDns != null && androidDns.isSupported &&
                            androidDns.isLikelyReversedFormat(profileId)
                        val dnsStatusSummary = when {
                            androidDns == null || !androidDns.isSupported -> null
                            androidReversed && !profileId.isNullOrBlank() ->
                                String.format(Locale.ROOT, strings.androidPrivateDnsReversedFormat, profileId)
                            androidMismatch && !androidDns.extractedProfileId.isNullOrBlank() && !profileId.isNullOrBlank() ->
                                String.format(Locale.ROOT, strings.androidPrivateDnsMismatchFormat, androidDns.extractedProfileId, profileId)
                            androidDns.matchesProfile(profileId) -> strings.deviceStatusVerified
                            androidDns.isOpportunisticMode -> strings.androidPrivateDnsAutoMode
                            androidDns.isOff -> strings.androidPrivateDnsOffMode
                            else -> null
                        }
                        val dnsStatusColor = when {
                            androidDns?.matchesProfile(profileId) == true -> semantic.success
                            androidMismatch || androidReversed -> semantic.warning
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Dns,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Text(
                                    text = strings.dotHostnameLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = privateDnsHostname,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (!dnsStatusSummary.isNullOrBlank()) {
                                    Text(
                                        text = dnsStatusSummary,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = dnsStatusColor,
                                    )
                                }
                            }
                            IconButton(
                                onClick = { onCopyHostname(privateDnsHostname) },
                                enabled = profileId != null,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ContentCopy,
                                    contentDescription = strings.copy,
                                )
                            }
                        }

                        GroupDivider()

                        ProfileControlRow(
                            icon = Icons.Rounded.Smartphone,
                            title = strings.deviceEndpointsRowTitle,
                            subtitle = if (state.privateDnsDeviceName.isNotBlank()) {
                                "${state.privateDnsDeviceName} · DoH"
                            } else {
                                strings.dohUrlLabel
                            },
                            onClick = { showDeviceDnsDialog = true },
                        )

                        GroupDivider()

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { openNetworkSettings(context) }
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = strings.androidDnsSettings,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }
            }
        }

        if (visibleControls) {
            item(key = "settings_profile_controls") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionHeader(
                    title = strings.sectionProfileControls,
                    subtitle = profileContext ?: strings.sectionProfileControlsSubtitle,
                )
                TonalGroup {
                    val secActiveCount = state.security.boolToggles
                        .filterKeys { it !in SecurityConfig.DEPRECATED_NOOP_KEYS }
                        .values
                        .count { it }
                    val secSummary = if (isEnglish) {
                        "$secActiveCount protections active"
                    } else {
                        "$secActiveCount perlindungan aktif"
                    }
                    ProfileControlRow(
                        icon = Icons.Rounded.Security,
                        title = strings.controlSecurity,
                        subtitle = secSummary,
                        onClick = { openProfileControl(ProfileControlCategory.SECURITY) },
                    )
                    GroupDivider()

                    val blCount = state.privacy.activeBlocklistIds.size
                    val privSummary = if (isEnglish) {
                        "$blCount active blocklists"
                    } else {
                        "$blCount blocklist aktif"
                    }
                    ProfileControlRow(
                        icon = Icons.Rounded.PrivacyTip,
                        title = strings.controlPrivacy,
                        subtitle = privSummary,
                        onClick = { openProfileControl(ProfileControlCategory.PRIVACY) },
                    )
                    GroupDivider()

                    val catCount = state.parentalControl.categories.values.count { it }
                    val svcCount = state.parentalControl.services.values.count { it }
                    val parSummary = if (isEnglish) {
                        "$catCount categories · $svcCount services blocked"
                    } else {
                        "$catCount kategori · $svcCount layanan diblokir"
                    }
                    ProfileControlRow(
                        icon = Icons.Rounded.FamilyRestroom,
                        title = strings.controlParental,
                        subtitle = parSummary,
                        onClick = { openProfileControl(ProfileControlCategory.PARENTAL) },
                    )
                    GroupDivider()

                    ProfileControlRow(
                        icon = Icons.Rounded.Tune,
                        title = strings.profileLoggingTitle,
                        subtitle = strings.profileLoggingSummary,
                        onClick = { openProfileControl(ProfileControlCategory.NEXTDNS_SETTINGS) },
                    )
                }
            }
        }
        }

        // 4. Backup & History
        if (visibleBackup) {
            item(key = "settings_backup") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionHeader(title = strings.sectionBackupAndHistory, subtitle = profileContext)
                TonalGroup {
                    ProfileControlRow(
                        icon = Icons.Rounded.Upload,
                        title = strings.exportBackupTitle,
                        subtitle = strings.exportBackupSubtitle,
                        enabled = profileId != null,
                        onClick = {
                            if (profileId != null) {
                                val fileName = "nextdns-${profileId}.json"
                                exportLauncher.launch(fileName)
                            }
                        },
                    )
                    GroupDivider()

                    ProfileControlRow(
                        icon = Icons.Rounded.Download,
                        title = strings.restoreBackupRowTitle,
                        subtitle = strings.restoreBackupRowSubtitle,
                        enabled = canEdit && !state.isApplyingGuidePreset,
                        onClick = { showRestoreMethodDialog = true },
                    )
                    GroupDivider()

                    val snapSubtitle = if (state.profileSnapshots.isEmpty()) {
                        strings.rollbackHistorySubtitleEmpty
                    } else {
                        val latest = state.profileSnapshots.firstOrNull()
                        val base = String.format(Locale.ROOT, strings.rollbackHistorySubtitleCountFormat, state.profileSnapshots.size)
                        if (latest != null) {
                            "$base · ${latest.localizedLabel(isEnglish)} · " +
                                formatRelativeSyncTime(latest.timestampMillis, isEnglish = isEnglish)
                        } else {
                            base
                        }
                    }
                    ProfileControlRow(
                        icon = Icons.Rounded.History,
                        title = strings.rollbackHistoryTitle,
                        subtitle = snapSubtitle,
                        onClick = { showRollbackSheet = true },
                    )
                    if (state.lastChangeTitle != null) {
                        GroupDivider()
                        val lastChangeSubtitle = listOfNotNull(
                            state.lastChangeTitle,
                            state.lastChangeAtMillis?.let { formatRelativeSyncTime(it, isEnglish = isEnglish) },
                            strings.lastChangeUndoHint,
                        ).joinToString(" · ")
                        ProfileControlRow(
                            icon = Icons.Rounded.History,
                            title = strings.lastChangeTitle,
                            subtitle = lastChangeSubtitle,
                            onClick = onUndoLastChange,
                        )
                    }
                    if (state.profiles.size >= 2 && onOpenCompareProfiles != null) {
                        GroupDivider()
                        ProfileControlRow(
                            icon = Icons.AutoMirrored.Rounded.CompareArrows,
                            title = strings.compareProfilesTitle,
                            subtitle = strings.compareProfilesSubtitle,
                            onClick = onOpenCompareProfiles,
                        )
                    }
                }
            }
        }
        }

        // 4. Preferences (App)
        if (visiblePrefs) {
            item(key = "settings_prefs") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionHeader(title = strings.sectionPreferences)
                    TonalGroup {
                        ProfileControlRow(
                            icon = Icons.Rounded.Palette,
                            title = strings.appearanceLabel,
                            subtitle = state.themeMode.label(isEnglish),
                            onClick = { showThemeDialog = true },
                        )
                    }
                }
            }
        }

        if (visibleAdvanced) {
            item(key = "settings_advanced") {
                val canOpenAdvancedSecurity = state.isAdvancedMode ||
                    state.catalog.featuresForSection("security").any {
                        it.isVisibleInProfileControls(true, state.isAdvancedMode, state.showBetaFeatures)
                    }
                val canOpenAdvancedLogs = canEdit || state.isAdvancedMode ||
                    state.catalog.featuresForSection("settings").any {
                        it.isVisibleInProfileControls(true, state.isAdvancedMode, state.showBetaFeatures)
                    }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionHeader(title = strings.sectionAdvancedSettings, subtitle = profileContext)
                    TonalGroup {
                        AdvancedSettingsSwitch(
                            title = strings.advancedModeTitle,
                            subtitle = strings.advancedModeSubtitle,
                            checked = state.isAdvancedMode,
                            onCheckedChange = onSetAdvancedMode,
                        )
                        GroupDivider()
                        AdvancedSettingsSwitch(
                            title = strings.showBetaTitle,
                            subtitle = strings.showBetaSubtitle,
                            checked = state.showBetaFeatures,
                            onCheckedChange = onSetShowBeta,
                        )
                    }
                    TonalGroup {
                        ProfileControlRow(
                            icon = Icons.Rounded.Security,
                            title = strings.controlSecurity,
                            subtitle = if (canOpenAdvancedSecurity) strings.advancedSecuritySummary else strings.advancedModeRequired,
                            enabled = canOpenAdvancedSecurity,
                            onClick = { openProfileControl(ProfileControlCategory.SECURITY, advanced = true) },
                        )
                        GroupDivider()
                        ProfileControlRow(
                            icon = Icons.Rounded.PrivacyTip,
                            title = strings.controlPrivacy,
                            subtitle = strings.advancedPrivacySummary,
                            onClick = { openProfileControl(ProfileControlCategory.PRIVACY, advanced = true) },
                        )
                        GroupDivider()
                        ProfileControlRow(
                            icon = Icons.Rounded.FamilyRestroom,
                            title = strings.controlParental,
                            subtitle = strings.advancedParentalSummary,
                            onClick = { openProfileControl(ProfileControlCategory.PARENTAL, advanced = true) },
                        )
                        GroupDivider()
                        ProfileControlRow(
                            icon = Icons.Rounded.Tune,
                            title = strings.advancedLogSettingsTitle,
                            subtitle = if (canOpenAdvancedLogs) strings.advancedLogSettingsSummary else strings.advancedModeRequired,
                            enabled = canOpenAdvancedLogs,
                            onClick = { openProfileControl(ProfileControlCategory.NEXTDNS_SETTINGS, advanced = true) },
                        )
                        GroupDivider()
                        ProfileControlRow(
                            icon = Icons.Rounded.SwapHoriz,
                            title = strings.controlRewrites,
                            subtitle = if (state.isAdvancedMode) {
                                String.format(Locale.ROOT, strings.rewritesSummaryFormat, state.rewrites.size)
                            } else {
                                strings.advancedModeRequired
                            },
                            enabled = state.isAdvancedMode,
                            onClick = { openProfileControl(ProfileControlCategory.REWRITES, advanced = true) },
                        )
                    }
                }
            }
        }

        // 5. Account
        if (visibleAccount) {
            item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionHeader(
                    title = strings.sectionAccount,
                    subtitle = strings.accountsEncryptedNote,
                )
                TonalGroup {
                    state.accounts.forEachIndexed { index, account ->
                        val isActive = account.id == state.activeAccountId
                        val label = accountDisplayLabel(account, index, state.accounts.size, strings)
                        var menuExpanded by remember(account.id) { mutableStateOf(false) }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = !isActive && !state.isSwitchingAccount) {
                                    onSwitchAccount(account.id)
                                }
                                .padding(start = 16.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Icon(
                                imageVector = if (isActive) Icons.Rounded.CheckCircle else Icons.Rounded.Key,
                                contentDescription = null,
                                tint = if (isActive) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.size(20.dp),
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Medium,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false),
                                    )
                                    if (isActive) {
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = MaterialTheme.colorScheme.primaryContainer,
                                        ) {
                                            Text(
                                                text = strings.activeAccountBadge,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                fontWeight = FontWeight.Medium,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = account.maskedKeyHint,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = FontFamily.Monospace,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Box {
                                IconButton(
                                    onClick = { menuExpanded = true },
                                    enabled = !state.isSwitchingAccount,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.MoreVert,
                                        contentDescription = null,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                                DropdownMenu(
                                    expanded = menuExpanded,
                                    onDismissRequest = { menuExpanded = false },
                                ) {
                                    DropdownMenuItem(
                                        text = { Text(strings.renameAccountAction) },
                                        leadingIcon = {
                                            Icon(Icons.Rounded.Edit, contentDescription = null)
                                        },
                                        onClick = {
                                            menuExpanded = false
                                            renamingAccount = account to label
                                        },
                                    )
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = strings.removeAccountAction,
                                                color = MaterialTheme.colorScheme.error,
                                            )
                                        },
                                        leadingIcon = {
                                            Icon(
                                                Icons.Rounded.DeleteOutline,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.error,
                                            )
                                        },
                                        onClick = {
                                            menuExpanded = false
                                            removingAccount = account to label
                                        },
                                    )
                                }
                            }
                        }
                        GroupDivider()
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        TextButton(
                            onClick = { showAddAccountDialog = true },
                            enabled = !state.isSwitchingAccount,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.addAccountAction)
                        }

                        if (state.accounts.isNotEmpty()) {
                            TextButton(
                                onClick = { showLogoutDialog = true },
                                enabled = !state.isSwitchingAccount,
                            ) {
                                Text(
                                    text = if (state.accounts.size > 1) {
                                        strings.removeAllAccountsAction
                                    } else {
                                        strings.replaceOrRemove
                                    },
                                    color = MaterialTheme.colorScheme.error,
                                )
                            }
                        }
                    }
                }
            }
        }
        }

        // 5b. App Security
        if (visibleAppSecurity) {
            item(key = "settings_app_security") {
            var timeoutMenuExpanded by remember { mutableStateOf(false) }
            val timeoutArrowRotation by animateFloatAsState(
                targetValue = if (timeoutMenuExpanded) 180f else 0f,
                animationSpec = tween(durationMillis = 180),
                label = "appLockTimeoutArrowRotation",
            )
            val isBiometricReady = biometricAvailability == BiometricAvailability.AVAILABLE

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionHeader(
                    title = strings.sectionAppLock,
                    subtitle = strings.appLockSectionSubtitle,
                )
                TonalGroup {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = isBiometricReady || state.appLockEnabled) {
                                onToggleAppLock(!state.appLockEnabled)
                            }
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Fingerprint,
                            contentDescription = null,
                            tint = if (state.appLockEnabled) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(20.dp),
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = strings.appLockToggleTitle,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Medium,
                            )
                            Text(
                                text = when (biometricAvailability) {
                                    BiometricAvailability.AVAILABLE -> strings.appLockToggleSubtitle
                                    BiometricAvailability.NOT_ENROLLED -> strings.appLockNotEnrolledHint
                                    BiometricAvailability.UNAVAILABLE -> strings.appLockUnavailableHint
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = state.appLockEnabled,
                            onCheckedChange = { next ->
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onToggleAppLock(next)
                            },
                            enabled = isBiometricReady || state.appLockEnabled,
                        )
                    }

                    if (biometricAvailability == BiometricAvailability.NOT_ENROLLED) {
                        GroupDivider()
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            TextButton(onClick = onOpenSecuritySettings) {
                                Text(strings.openSecuritySettingsAction)
                            }
                        }
                    }

                    if (state.appLockEnabled) {
                        GroupDivider()
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Text(
                                    text = strings.appLockTimeoutTitle,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Medium,
                                )
                                Text(
                                    text = strings.appLockTimeoutSubtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }

                            Box {
                                Surface(
                                    onClick = { timeoutMenuExpanded = true },
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                    shape = RoundedCornerShape(999.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(
                                            start = 12.dp,
                                            end = 8.dp,
                                            top = 6.dp,
                                            bottom = 6.dp,
                                        ),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                                    ) {
                                        Text(
                                            text = state.appLockTimeout.localizedLabel(isEnglish),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                            fontWeight = FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Icon(
                                            imageVector = Icons.Rounded.ArrowDropDown,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier
                                                .size(16.dp)
                                                .rotate(timeoutArrowRotation),
                                        )
                                    }
                                }

                                DropdownMenu(
                                    expanded = timeoutMenuExpanded,
                                    onDismissRequest = { timeoutMenuExpanded = false },
                                ) {
                                    AppLockTimeout.entries.forEach { option ->
                                        val isSelected = option == state.appLockTimeout
                                        DropdownMenuItem(
                                            text = {
                                                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                                    Text(
                                                        text = option.localizedLabel(isEnglish),
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                                    )
                                                    Text(
                                                        text = option.localizedSubtitle(isEnglish),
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
                                                timeoutMenuExpanded = false
                                                onSelectAppLockTimeout(option)
                                            },
                                        )
                                    }
                                }
                            }
                        }

                        GroupDivider()
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSetHideAppPreview(!state.hideAppPreview) }
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.VisibilityOff,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp),
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Text(
                                    text = strings.hideAppPreviewTitle,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Medium,
                                )
                                Text(
                                    text = strings.hideAppPreviewSubtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Switch(
                                checked = state.hideAppPreview,
                                onCheckedChange = { next ->
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onSetHideAppPreview(next)
                                },
                            )
                        }
                    }
                }
            }
        }
        }

        // 6. About & Updates
        if (visibleAbout) {
            item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionHeader(title = strings.sectionAboutAndUpdates)
                TonalGroup {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = strings.appVersionLabel,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium,
                        )
                        Text(
                            text = "v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                            style = MaterialTheme.typography.bodyMedium,
                            fontFamily = FontFamily.Monospace,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    GroupDivider()

                    ProfileControlRow(
                        icon = Icons.Rounded.RocketLaunch,
                        title = strings.onboardingReplayTitle,
                        subtitle = strings.onboardingReplaySubtitle,
                        onClick = onOpenOnboardingWizard,
                    )

                    GroupDivider()

                    ProfileControlRow(
                        icon = Icons.Rounded.Info,
                        title = strings.glossaryTitle,
                        subtitle = strings.glossarySubtitle,
                        onClick = { showGlossaryDialog = true },
                    )

                    GroupDivider()

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SystemUpdate,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = strings.checkForUpdatesTitle,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Medium,
                                )
                                Text(
                                    text = strings.checkForUpdatesSubtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            FilledTonalButton(
                                onClick = onCheckForUpdates,
                                enabled = state.updateCheckState !is UpdateCheckState.Checking,
                            ) {
                                Text(strings.checkAction)
                            }
                        }

                        when (val updateState = state.updateCheckState) {
                            UpdateCheckState.Idle -> Unit

                            UpdateCheckState.Checking -> {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                                    Text(
                                        text = strings.checkingUpdates,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }

                            is UpdateCheckState.UpToDate -> {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = semantic.success,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Text(
                                        text = strings.appUpToDateMessage,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = semantic.success,
                                    )
                                }
                            }

                            is UpdateCheckState.Error -> {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(
                                        text = updateState.localizedMessage(isEnglish),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                        modifier = Modifier.padding(12.dp),
                                    )
                                }
                            }

                            is UpdateCheckState.UpdateAvailable -> {
                                val release = updateState.release
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Text(
                                            text = String.format(
                                                Locale.ROOT,
                                                strings.updateAvailableTitleFormat,
                                                release.tagName,
                                            ),
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                        release.notesPreview?.takeIf { it.isNotBlank() }?.let { notes ->
                                            Text(
                                                text = notes,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        release.expectedSha256?.let { sha ->
                                            Surface(
                                                shape = RoundedCornerShape(10.dp),
                                                color = MaterialTheme.colorScheme.surfaceContainer,
                                                modifier = Modifier.fillMaxWidth(),
                                            ) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(start = 10.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                ) {
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(
                                                            text = strings.updateSha256Label,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        )
                                                        Text(
                                                            text = sha,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            fontFamily = FontFamily.Monospace,
                                                            maxLines = 2,
                                                            overflow = TextOverflow.Ellipsis,
                                                        )
                                                    }
                                                    IconButton(onClick = { onCopyHostname(sha) }) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.ContentCopy,
                                                            contentDescription = strings.copy,
                                                            modifier = Modifier.size(18.dp),
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                        val targetUrl = (release.apkDownloadUrl ?: release.htmlUrl)
                                            .takeIf { it.startsWith("https://", ignoreCase = true) }
                                        if (targetUrl != null) {
                                            Button(
                                                onClick = {
                                                    runCatching {
                                                        context.startActivity(
                                                            Intent(Intent.ACTION_VIEW, Uri.parse(targetUrl)),
                                                        )
                                                    }
                                                },
                                                shape = RoundedCornerShape(12.dp),
                                                modifier = Modifier.fillMaxWidth(),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp),
                                                )
                                                Spacer(modifier = Modifier.size(8.dp))
                                                Text(strings.downloadUpdateAction)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    GroupDivider()

                    fun openExternalUrl(url: String) {
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                        }
                    }

                    AboutLinkRow(
                        icon = Icons.Rounded.Code,
                        title = strings.aboutRepoTitle,
                        subtitle = strings.aboutRepoSubtitle,
                        onClick = { openExternalUrl("https://github.com/ridhozahrann/nextdns-configurator") },
                    )
                    GroupDivider()
                    AboutLinkRow(
                        icon = Icons.AutoMirrored.Rounded.MenuBook,
                        title = strings.aboutWikiTitle,
                        subtitle = strings.aboutWikiSubtitle,
                        onClick = { openExternalUrl("https://ridhozahrann.github.io/nextdns-configurator/") },
                    )
                    GroupDivider()
                    AboutLinkRow(
                        icon = Icons.Rounded.History,
                        title = strings.aboutChangelogTitle,
                        subtitle = strings.aboutChangelogSubtitle,
                        onClick = { openExternalUrl(GitHubAppUpdateChecker.DEFAULT_RELEASES_PAGE_URL) },
                    )
                    GroupDivider()
                    AboutLinkRow(
                        icon = Icons.Rounded.Policy,
                        title = strings.aboutLicenseTitle,
                        subtitle = strings.aboutLicenseSubtitle,
                        onClick = { openExternalUrl("https://github.com/ridhozahrann/nextdns-configurator/blob/main/LICENSE") },
                    )
                    GroupDivider()

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = strings.aboutPrivacyNote,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = strings.aboutAffiliationDisclaimer,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
        }

        item {
            Spacer(modifier = Modifier.height(20.dp))
        }
    }

    activeControl?.let { destination ->
        ProfileControlsSheet(
            category = destination.category,
            state = state,
            advancedOnly = destination.advanced,
            onToggleSectionBoolean = onToggleSectionBoolean,
            onToggleBlocklist = onToggleBlocklist,
            onToggleNative = onToggleNative,
            onToggleTld = onToggleTld,
            onToggleParentalCategory = onToggleParentalCategory,
            onToggleParentalService = onToggleParentalService,
            onUpdateRecreationSchedule = onUpdateRecreationSchedule,
            onUpdateLogRetention = onUpdateLogRetention,
            onUpdateLogLocation = onUpdateLogLocation,
            onClearLogs = onClearLogs,
            events = events,
            onUpdateRecreationTimezone = onUpdateRecreationTimezone,
            onApplyRecreationPresets = onApplyRecreationPresets,
            onSelectRegionalBlocklistCode = onSelectRegionalBlocklistCode,
            onAddRewrite = onAddRewrite,
            onDeleteRewrite = onDeleteRewrite,
            onCopyText = onCopyHostname,
            onDismiss = { activeControl = null },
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

    if (showGlossaryDialog) {
        AlertDialog(
            onDismissRequest = { showGlossaryDialog = false },
            title = { Text(strings.glossaryTitle) },
            text = { Text(strings.glossaryBody) },
            confirmButton = {
                TextButton(onClick = { showGlossaryDialog = false }) {
                    Text(strings.close)
                }
            },
        )
    }

    pendingImportJson?.let { rawJson ->
        val parsedResult = remember(rawJson) { ProfileBackupManager.parseBackupJson(rawJson) }
        val parsed = parsedResult.getOrNull()
        var selectedSections by remember(rawJson) {
            mutableStateOf(parsed?.includedSections ?: emptySet())
        }
        val currentConfig = remember(
            state.security,
            state.privacy,
            state.parentalControl,
            state.settings,
            state.denylist,
            state.allowlist,
        ) {
            ProfileFullConfig(
                security = state.security,
                privacy = state.privacy,
                parentalControl = state.parentalControl,
                settings = state.settings,
                denylist = state.denylist,
                allowlist = state.allowlist,
                rewrites = state.rewrites,
            )
        }
        val diffSummary = remember(parsed, currentConfig, selectedSections) {
            parsed?.let {
                ProfileBackupManager.computeDiffSummary(currentConfig, it.config, selectedSections)
            }
        }
        AlertDialog(
            onDismissRequest = { pendingImportJson = null },
            title = { Text(strings.importConfirmTitle) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (parsed == null) {
                        Text(
                            text = strings.importInvalidJsonError,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    } else {
                        Text(
                            text = strings.importConfirmMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        val sourceLabel = listOfNotNull(
                            parsed.sourceProfileName?.takeIf { it.isNotBlank() },
                            parsed.sourceProfileId?.takeIf { it.isNotBlank() }?.let { "($it)" },
                        ).joinToString(" ")
                        if (sourceLabel.isNotBlank() || !parsed.exportedAt.isNullOrBlank()) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    if (sourceLabel.isNotBlank()) {
                                        Text(
                                            text = "${strings.importSourceProfilePrefix}: $sourceLabel",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                    }
                                    parsed.exportedAt?.takeIf { it.isNotBlank() }?.let { ts ->
                                        Text(
                                            text = "${strings.importExportedAtPrefix}: ${ts.take(19).replace('T', ' ')}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }

                        Text(
                            text = strings.importSelectSectionsLabel,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                        )

                        val sectionOptions = remember(parsed, isEnglish) {
                            buildList {
                                if ("security" in parsed.includedSections) {
                                    val tldCount = parsed.config.security.normalizedTldSet().size
                                    add("security" to (if (isEnglish) "Security ($tldCount TLDs)" else "Keamanan ($tldCount TLD)"))
                                }
                                if ("privacy" in parsed.includedSections) {
                                    val blCount = parsed.config.privacy.activeBlocklistIds.size
                                    add("privacy" to (if (isEnglish) "Privacy ($blCount blocklists)" else "Privasi ($blCount blocklist)"))
                                }
                                if ("parentalControl" in parsed.includedSections) {
                                    add("parentalControl" to (if (isEnglish) "Parental Control" else "Kontrol Orang Tua"))
                                }
                                if ("settings" in parsed.includedSections) {
                                    add("settings" to (if (isEnglish) "Settings & Logs" else "Setelan & Log"))
                                }
                                if ("denylist" in parsed.includedSections) {
                                    add("denylist" to "Denylist (${parsed.config.denylist.size})")
                                }
                                if ("allowlist" in parsed.includedSections) {
                                    add("allowlist" to "Allowlist (${parsed.config.allowlist.size})")
                                }
                                if ("rewrites" in parsed.includedSections) {
                                    add("rewrites" to "${strings.controlRewrites} (${parsed.config.rewrites.size})")
                                }
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            sectionOptions.forEach { (key, label) ->
                                val checked = key in selectedSections
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            selectedSections = if (checked) selectedSections - key else selectedSections + key
                                        }
                                        .padding(vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Checkbox(
                                        checked = checked,
                                        onCheckedChange = { isChecked ->
                                            selectedSections = if (isChecked) selectedSections + key else selectedSections - key
                                        },
                                    )
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.bodySmall,
                                    )
                                }
                            }
                        }

                        if (diffSummary != null && selectedSections.isNotEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text(
                                        text = strings.importDiffPreviewTitle,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    if (diffSummary.totalChanges == 0) {
                                        Text(
                                            text = strings.importNoChangesHint,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    } else {
                                        val diffLines = buildList {
                                            if (diffSummary.securityToggleChanges + diffSummary.tldAdds + diffSummary.tldRemoves > 0) {
                                                add(
                                                    if (isEnglish) {
                                                        "Security: ${diffSummary.securityToggleChanges} toggles, +${diffSummary.tldAdds}/-${diffSummary.tldRemoves} TLDs"
                                                    } else {
                                                        "Keamanan: ${diffSummary.securityToggleChanges} toggle, +${diffSummary.tldAdds}/-${diffSummary.tldRemoves} TLD"
                                                    },
                                                )
                                            }
                                            if (diffSummary.privacyToggleChanges + diffSummary.blocklistAdds + diffSummary.blocklistRemoves + diffSummary.nativeAdds + diffSummary.nativeRemoves > 0) {
                                                add(
                                                    if (isEnglish) {
                                                        "Privacy: ${diffSummary.privacyToggleChanges} toggles, +${diffSummary.blocklistAdds}/-${diffSummary.blocklistRemoves} blocklists, +${diffSummary.nativeAdds}/-${diffSummary.nativeRemoves} native"
                                                    } else {
                                                        "Privasi: ${diffSummary.privacyToggleChanges} toggle, +${diffSummary.blocklistAdds}/-${diffSummary.blocklistRemoves} blocklist, +${diffSummary.nativeAdds}/-${diffSummary.nativeRemoves} pelacak"
                                                    },
                                                )
                                            }
                                            if (diffSummary.parentalChanges > 0) {
                                                add(
                                                    if (isEnglish) {
                                                        "Parental Control: ${diffSummary.parentalChanges} changes"
                                                    } else {
                                                        "Kontrol Orang Tua: ${diffSummary.parentalChanges} perubahan"
                                                    },
                                                )
                                            }
                                            if (diffSummary.settingsChanges > 0) {
                                                add(
                                                    if (isEnglish) {
                                                        "Settings: ${diffSummary.settingsChanges} changes"
                                                    } else {
                                                        "Setelan: ${diffSummary.settingsChanges} perubahan"
                                                    },
                                                )
                                            }
                                            if (diffSummary.denylistAdds + diffSummary.denylistRemoves + diffSummary.denylistToggles > 0) {
                                                add(
                                                    "Denylist: +${diffSummary.denylistAdds} / -${diffSummary.denylistRemoves} / ~${diffSummary.denylistToggles}",
                                                )
                                            }
                                            if (diffSummary.allowlistAdds + diffSummary.allowlistRemoves + diffSummary.allowlistToggles > 0) {
                                                add(
                                                    "Allowlist: +${diffSummary.allowlistAdds} / -${diffSummary.allowlistRemoves} / ~${diffSummary.allowlistToggles}",
                                                )
                                            }
                                            if (diffSummary.rewriteAdds + diffSummary.rewriteRemoves > 0) {
                                                add(
                                                    "${strings.controlRewrites}: +${diffSummary.rewriteAdds} / -${diffSummary.rewriteRemoves}",
                                                )
                                            }
                                        }
                                        diffLines.forEach { line ->
                                            Text(
                                                text = "• $line",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                ActionButton(
                    text = strings.rollbackRestoreAction,
                    enabled = parsed != null && selectedSections.isNotEmpty(),
                    onClick = {
                        val chosen = selectedSections
                        pendingImportJson = null
                        onImportBackupJson(rawJson, chosen, {}, {})
                    },
                )
            },
            dismissButton = {
                TextButton(onClick = { pendingImportJson = null }) {
                    Text(strings.cancel)
                }
            },
        )
    }

    if (showPasteJsonDialog) {
        var jsonInput by remember { mutableStateOf("") }
        var jsonError by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { showPasteJsonDialog = false },
            title = { Text(strings.pasteJsonDialogTitle) },
            text = {
                OutlinedTextField(
                    value = jsonInput,
                    onValueChange = {
                        jsonInput = it
                        jsonError = null
                    },
                    placeholder = { Text(strings.pasteJsonHint) },
                    isError = jsonError != null,
                    supportingText = jsonError?.let { msg -> { Text(msg) } },
                    maxLines = 8,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                ActionButton(
                    text = strings.reviewBackupAction,
                    onClick = {
                        if (jsonInput.toByteArray(Charsets.UTF_8).size > ProfileBackupManager.MAX_BACKUP_BYTES) {
                            jsonError = strings.backupImportTooLarge
                            return@ActionButton
                        }
                        val parsed = ProfileBackupManager.parseBackupJson(jsonInput)
                        if (parsed.isFailure) {
                            jsonError = strings.importInvalidJsonError
                        } else {
                            showPasteJsonDialog = false
                            pendingImportJson = jsonInput
                        }
                    },
                )
            },
            dismissButton = {
                TextButton(onClick = { showPasteJsonDialog = false }) {
                    Text(strings.cancel)
                }
            },
        )
    }

    if (showThemeDialog) {
        AlertDialog(
            onDismissRequest = { showThemeDialog = false },
            title = { Text(strings.appearanceLabel) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    AppThemeMode.entries.forEach { mode ->
                        val selected = state.themeMode == mode
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    showThemeDialog = false
                                    onSetThemeMode(mode)
                                }
                                .padding(vertical = 8.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            RadioButton(
                                selected = selected,
                                onClick = {
                                    showThemeDialog = false
                                    onSetThemeMode(mode)
                                },
                            )
                            Text(
                                text = mode.label(isEnglish),
                                style = MaterialTheme.typography.bodyLarge,
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showThemeDialog = false }) {
                    Text(strings.close)
                }
            },
        )
    }

    if (showDeviceDnsDialog) {
        AlertDialog(
            onDismissRequest = { showDeviceDnsDialog = false },
            title = { Text(strings.sectionDeviceDns) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    OutlinedTextField(
                        value = state.privateDnsDeviceName,
                        onValueChange = onPrivateDnsDeviceNameChange,
                        label = { Text(strings.deviceNameLabel) },
                        placeholder = { Text(strings.deviceNamePlaceholder) },
                        leadingIcon = {
                            Icon(imageVector = Icons.Rounded.Smartphone, contentDescription = null)
                        },
                        trailingIcon = {
                            if (state.privateDnsDeviceName.isNotEmpty()) {
                                IconButton(onClick = { onPrivateDnsDeviceNameChange("") }) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = strings.clearSearchDesc,
                                    )
                                }
                            }
                        },
                        supportingText = {
                            Text("${strings.deviceNameHelper} ${strings.androidPrivateDnsDeviceLabelNote}")
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Dns,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = strings.dotHostnameLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = privateDnsHostname,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontFamily = FontFamily.Monospace,
                                )
                            }
                            IconButton(
                                onClick = { onCopyHostname(privateDnsHostname) },
                                enabled = profileId != null,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ContentCopy,
                                    contentDescription = strings.copy,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Http,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = strings.dohUrlLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = dohUrl,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontFamily = FontFamily.Monospace,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            IconButton(
                                onClick = { onCopyHostname(dohUrl) },
                                enabled = profileId != null,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ContentCopy,
                                    contentDescription = strings.copy,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }

                    Text(
                        text = strings.deviceDnsHint,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showDeviceDnsDialog = false }) {
                    Text(strings.close)
                }
            },
        )
    }

    if (showRestoreMethodDialog) {
        AlertDialog(
            onDismissRequest = { showRestoreMethodDialog = false },
            title = { Text(strings.restoreBackupRowTitle) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        onClick = {
                            showRestoreMethodDialog = false
                            importLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                        },
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Download,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = strings.importBackupTitle,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                )
                                Text(
                                    text = strings.importBackupSubtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    Surface(
                        onClick = {
                            showRestoreMethodDialog = false
                            showPasteJsonDialog = true
                        },
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ContentPaste,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = strings.pasteJsonDialogTitle,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                )
                                Text(
                                    text = strings.pasteJsonSubtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showRestoreMethodDialog = false }) {
                    Text(strings.cancel)
                }
            },
        )
    }

    if (showLogoutDialog) {
        val isMulti = state.accounts.size > 1
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            title = { Text(if (isMulti) strings.removeAllAccountsTitle else strings.logoutDialogTitle) },
            text = { Text(if (isMulti) strings.removeAllAccountsMessage else strings.logoutDialogMessage) },
            confirmButton = {
                Button(
                    onClick = {
                        showLogoutDialog = false
                        onLogout()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError,
                    ),
                ) {
                    Text(if (isMulti) strings.removeAllAccountsAction else strings.logoutConfirm)
                }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutDialog = false }) {
                    Text(strings.cancel)
                }
            },
        )
    }

    if (showAddAccountDialog) {
        AddAccountDialog(
            isBusy = state.isSwitchingAccount,
            onDismiss = { showAddAccountDialog = false },
            onConfirm = onAddAccount,
        )
    }

    renamingAccount?.let { (target, displayLabel) ->
        RenameAccountDialog(
            initialLabel = target.label.ifBlank { displayLabel },
            isBusy = state.isSwitchingAccount,
            onDismiss = { renamingAccount = null },
            onConfirm = { newLabel, onErr, onDone ->
                onRenameAccount(target.id, newLabel, onErr) {
                    renamingAccount = null
                    onDone()
                }
            },
        )
    }

    removingAccount?.let { (target, displayLabel) ->
        RemoveAccountConfirmDialog(
            accountLabel = displayLabel,
            isLastAccount = state.accounts.size <= 1,
            isBusy = state.isSwitchingAccount,
            onDismiss = { removingAccount = null },
            onConfirm = {
                removingAccount = null
                onRemoveAccount(target.id)
            },
        )
    }
}

private sealed interface BoundedReadOutcome {
    data class Success(val text: String) : BoundedReadOutcome
    data object TooLarge : BoundedReadOutcome
    data object Failed : BoundedReadOutcome
}

private fun readBoundedUtf8Text(
    context: android.content.Context,
    uri: android.net.Uri,
    maxBytes: Int,
): BoundedReadOutcome {
    return runCatching {
        context.contentResolver.openInputStream(uri)?.use { stream ->
            val out = ByteArrayOutputStream()
            val buffer = ByteArray(8 * 1024)
            var total = 0
            while (true) {
                val read = stream.read(buffer)
                if (read == -1) break
                total += read
                if (total > maxBytes) {
                    return@use BoundedReadOutcome.TooLarge
                }
                out.write(buffer, 0, read)
            }
            BoundedReadOutcome.Success(out.toString(Charsets.UTF_8.name()))
        } ?: BoundedReadOutcome.Failed
    }.getOrElse { BoundedReadOutcome.Failed }
}

@Composable
private fun AdvancedSettingsSwitch(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(
                value = checked,
                role = Role.Switch,
                onValueChange = { next ->
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onCheckedChange(next)
                },
            )
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = null)
    }
}

@Composable
private fun ProfileControlRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(
                alpha = if (enabled) 1f else 0.5f,
            ),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = if (enabled) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(
                    alpha = if (enabled) 1f else 0.7f,
                ),
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(
                alpha = if (enabled) 1f else 0.5f,
            ),
        )
    }
}

@Composable
private fun AboutLinkRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
        )
    }
}
