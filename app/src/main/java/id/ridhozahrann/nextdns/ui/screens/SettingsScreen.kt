package id.ridhozahrann.nextdns.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FamilyRestroom
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Http
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import id.ridhozahrann.nextdns.core.backup.ProfileBackupManager
import id.ridhozahrann.nextdns.core.backup.ProfileConfigDiffSummary
import id.ridhozahrann.nextdns.core.i18n.LocalStrings
import id.ridhozahrann.nextdns.core.storage.AppLanguage
import id.ridhozahrann.nextdns.core.storage.AppThemeMode
import id.ridhozahrann.nextdns.core.util.buildDohUrl
import id.ridhozahrann.nextdns.core.util.buildPrivateDnsHostname
import id.ridhozahrann.nextdns.core.util.formatLocationLabel
import id.ridhozahrann.nextdns.core.util.formatRetentionLabel
import id.ridhozahrann.nextdns.data.model.RecreationWindow
import id.ridhozahrann.nextdns.data.model.SecurityConfig
import id.ridhozahrann.nextdns.ui.components.GroupDivider
import id.ridhozahrann.nextdns.ui.components.RollbackSnapshotsSheet
import id.ridhozahrann.nextdns.ui.components.SectionHeader
import id.ridhozahrann.nextdns.ui.components.TonalGroup
import id.ridhozahrann.nextdns.ui.components.openNetworkSettings
import id.ridhozahrann.nextdns.ui.components.verticalLazyScrollbar
import id.ridhozahrann.nextdns.ui.state.AppUiState
import id.ridhozahrann.nextdns.ui.theme.NextDnsThemeTokens
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.util.Locale

@Composable
fun SettingsScreen(
    state: AppUiState,
    onSelectLanguage: (AppLanguage) -> Unit,
    onSetThemeMode: (AppThemeMode) -> Unit,
    onSetShowBeta: (Boolean) -> Unit,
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
) {
    val context = LocalContext.current
    val strings = LocalStrings.current
    val isEnglish = strings.isEnglish
    val semantic = NextDnsThemeTokens.semantic
    val coroutineScope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val canEdit = state.activeProfile?.canEditSettings != false

    var activeCategory by remember { mutableStateOf<ProfileControlCategory?>(null) }
    var showLogoutDialog by remember { mutableStateOf(false) }
    var showRollbackSheet by remember { mutableStateOf(false) }
    var pendingImportJson by remember { mutableStateOf<String?>(null) }
    var showPasteJsonDialog by remember { mutableStateOf(false) }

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

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .verticalLazyScrollbar(listState),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        // 1. Preferences
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionHeader(title = strings.sectionPreferences)
                TonalGroup {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = strings.languageLabel,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium,
                        )
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            val langs = AppLanguage.entries
                            langs.forEachIndexed { idx, lang ->
                                SegmentedButton(
                                    shape = SegmentedButtonDefaults.itemShape(idx, langs.size),
                                    selected = state.appLanguage == lang,
                                    onClick = { onSelectLanguage(lang) },
                                    label = {
                                        Text(
                                            text = lang.label(isEnglish),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    },
                                )
                            }
                        }
                    }

                    GroupDivider()

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = strings.appearanceLabel,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium,
                        )
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            val modes = AppThemeMode.entries
                            modes.forEachIndexed { idx, mode ->
                                SegmentedButton(
                                    shape = SegmentedButtonDefaults.itemShape(idx, modes.size),
                                    selected = state.themeMode == mode,
                                    onClick = { onSetThemeMode(mode) },
                                    label = {
                                        Text(
                                            text = mode.label(isEnglish),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    },
                                )
                            }
                        }
                    }

                    GroupDivider()

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.showBetaTitle,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Medium,
                            )
                            Text(
                                text = strings.showBetaSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = state.showBetaFeatures,
                            onCheckedChange = onSetShowBeta,
                        )
                    }
                }
            }
        }

        // 2. Device Private DNS
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionHeader(title = strings.sectionDeviceDns)
                TonalGroup {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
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
                    }

                    val androidDns = state.androidPrivateDns
                    if (androidDns != null && androidDns.isSupported) {
                        val androidMismatch = androidDns.isDifferentNextDnsProfile(profileId) && !profileId.isNullOrBlank()
                        GroupDivider()
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Text(
                                text = strings.androidPrivateDnsActiveLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = androidDns.normalizedHostname ?: strings.androidPrivateDnsAutoOrOff,
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = if (androidDns.normalizedHostname != null) FontFamily.Monospace else FontFamily.Default,
                                fontWeight = FontWeight.Medium,
                                color = when {
                                    androidDns.matchesProfile(profileId) -> semantic.success
                                    androidMismatch -> semantic.warning
                                    else -> MaterialTheme.colorScheme.onSurface
                                },
                            )
                            if (androidMismatch && !androidDns.extractedProfileId.isNullOrBlank() && !profileId.isNullOrBlank()) {
                                Text(
                                    text = String.format(
                                        Locale.ROOT,
                                        strings.androidPrivateDnsMismatchFormat,
                                        androidDns.extractedProfileId,
                                        profileId,
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = semantic.warning,
                                )
                            }
                        }
                    }

                    GroupDivider()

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
                            )
                            Text(
                                text = strings.deviceDnsHint,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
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

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Http,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = strings.dohUrlLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = dohUrl,
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = FontFamily.Monospace,
                                maxLines = 1,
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
                            )
                        }
                    }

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

        // 3. Manual Profile Controls
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionHeader(
                    title = strings.sectionProfileControls,
                    subtitle = strings.sectionProfileControlsSubtitle,
                )
                TonalGroup {
                    val secActiveCount = state.security.boolToggles
                        .filterKeys { it !in SecurityConfig.DEPRECATED_NOOP_KEYS }
                        .values
                        .count { it }
                    val tldCount = state.security.tlds.size
                    val secSummary = if (isEnglish) {
                        "$secActiveCount active · $tldCount TLDs blocked"
                    } else {
                        "$secActiveCount aktif · $tldCount TLD diblokir"
                    }
                    ProfileControlRow(
                        icon = Icons.Rounded.Security,
                        title = strings.controlSecurity,
                        subtitle = secSummary,
                        onClick = { activeCategory = ProfileControlCategory.SECURITY },
                    )
                    GroupDivider()

                    val blCount = state.privacy.activeBlocklistIds.size
                    val natCount = state.privacy.activeNativeIds.size
                    val privSummary = if (isEnglish) {
                        "$blCount blocklists · $natCount native trackers"
                    } else {
                        "$blCount blocklist · $natCount pelacak bawaan"
                    }
                    ProfileControlRow(
                        icon = Icons.Rounded.PrivacyTip,
                        title = strings.controlPrivacy,
                        subtitle = privSummary,
                        onClick = { activeCategory = ProfileControlCategory.PRIVACY },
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
                        onClick = { activeCategory = ProfileControlCategory.PARENTAL },
                    )
                    GroupDivider()

                    val retention = formatRetentionLabel(state.settings.logRetention, isEnglish)
                    val location = formatLocationLabel(state.settings.logLocation, isEnglish)
                    ProfileControlRow(
                        icon = Icons.Rounded.Tune,
                        title = strings.controlNextDnsSettings,
                        subtitle = "$retention · $location",
                        onClick = { activeCategory = ProfileControlCategory.NEXTDNS_SETTINGS },
                    )
                }
            }
        }

        // 4. Backup & History
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionHeader(title = strings.sectionBackupAndHistory)
                TonalGroup {
                    ProfileControlRow(
                        icon = Icons.Rounded.Upload,
                        title = strings.exportBackupTitle,
                        subtitle = strings.exportBackupSubtitle,
                        onClick = {
                            if (profileId != null) {
                                val fileName = "nextdns-${profileId}.json"
                                exportLauncher.launch(fileName)
                            }
                        },
                    )
                    GroupDivider()

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = canEdit && !state.isApplyingGuidePreset) {
                                importLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                            }
                            .padding(start = 16.dp, end = 8.dp, top = 14.dp, bottom = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Download,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.importBackupTitle,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Medium,
                                color = if (canEdit) {
                                    MaterialTheme.colorScheme.onSurface
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                            )
                            Text(
                                text = strings.importBackupSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        TextButton(
                            onClick = { showPasteJsonDialog = true },
                            enabled = canEdit && !state.isApplyingGuidePreset,
                        ) {
                            Text(strings.pasteJsonFallbackAction)
                        }
                    }
                    GroupDivider()

                    val snapSubtitle = if (state.profileSnapshots.isEmpty()) {
                        strings.rollbackHistorySubtitleEmpty
                    } else {
                        String.format(Locale.ROOT, strings.rollbackHistorySubtitleCountFormat, state.profileSnapshots.size)
                    }
                    ProfileControlRow(
                        icon = Icons.Rounded.History,
                        title = strings.rollbackHistoryTitle,
                        subtitle = snapSubtitle,
                        onClick = { showRollbackSheet = true },
                    )
                }
            }
        }

        // 5. Account
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionHeader(title = strings.sectionAccount)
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
                                text = strings.manageApiKeyTitle,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Medium,
                            )
                            Text(
                                text = strings.manageApiKeySubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        TextButton(onClick = { showLogoutDialog = true }) {
                            Text(
                                text = strings.replaceOrRemove,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(12.dp))
        }
    }

    activeCategory?.let { category ->
        ProfileControlsSheet(
            category = category,
            state = state,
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
            onDismiss = { activeCategory = null },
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

    pendingImportJson?.let { rawJson ->
        val parsedResult = remember(rawJson) { ProfileBackupManager.parseBackupJson(rawJson) }
        val parsed = parsedResult.getOrNull()
        var selectedSections by remember(rawJson) {
            mutableStateOf(parsed?.includedSections ?: emptySet())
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
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = parsed != null && selectedSections.isNotEmpty(),
                    onClick = {
                        val chosen = selectedSections
                        pendingImportJson = null
                        onImportBackupJson(rawJson, chosen, {}, {})
                    },
                ) {
                    Text(strings.rollbackRestoreAction)
                }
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
                Button(
                    onClick = {
                        val parsed = ProfileBackupManager.parseBackupJson(jsonInput)
                        if (parsed.isFailure) {
                            jsonError = strings.importInvalidJsonError
                        } else {
                            showPasteJsonDialog = false
                            pendingImportJson = jsonInput
                        }
                    },
                ) {
                    Text(strings.rollbackRestoreAction)
                }
            },
            dismissButton = {
                TextButton(onClick = { showPasteJsonDialog = false }) {
                    Text(strings.cancel)
                }
            },
        )
    }

    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            title = { Text(strings.logoutDialogTitle) },
            text = { Text(strings.logoutDialogMessage) },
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
                    Text(strings.logoutConfirm)
                }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutDialog = false }) {
                    Text(strings.cancel)
                }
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
private fun ProfileControlRow(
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
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
