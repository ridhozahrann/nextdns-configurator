package id.ridhozahrann.nextdns.ui.screens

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import id.ridhozahrann.nextdns.core.i18n.AppStrings
import id.ridhozahrann.nextdns.core.i18n.LocalStrings
import id.ridhozahrann.nextdns.core.util.formatLocationLabel
import id.ridhozahrann.nextdns.core.util.formatRetentionLabel
import id.ridhozahrann.nextdns.core.util.validateDomain
import id.ridhozahrann.nextdns.core.util.validateRewriteTarget
import id.ridhozahrann.nextdns.data.guide.RegionalBlocklistRegistry
import id.ridhozahrann.nextdns.data.model.DnsRewrite
import id.ridhozahrann.nextdns.data.model.FeatureMetadata
import id.ridhozahrann.nextdns.data.model.RecreationWindow
import id.ridhozahrann.nextdns.ui.components.BetaBadge
import id.ridhozahrann.nextdns.ui.components.ConfirmChangeDialog
import id.ridhozahrann.nextdns.ui.components.DynamicFallbackSection
import id.ridhozahrann.nextdns.ui.components.FeatureToggleCard
import id.ridhozahrann.nextdns.ui.components.GroupDivider
import id.ridhozahrann.nextdns.ui.components.GroupedListRow
import id.ridhozahrann.nextdns.ui.components.RegionalBlocklistSection
import id.ridhozahrann.nextdns.ui.components.SectionHeader
import id.ridhozahrann.nextdns.ui.components.TonalGroup
import id.ridhozahrann.nextdns.ui.components.verticalLazyScrollbar
import id.ridhozahrann.nextdns.ui.state.AppUiState
import id.ridhozahrann.nextdns.ui.state.UiEvent
import id.ridhozahrann.nextdns.ui.theme.NextDnsThemeTokens
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.collectLatest
import java.util.Locale
import kotlin.math.roundToInt

enum class ProfileControlCategory {
    SECURITY,
    PRIVACY,
    PARENTAL,
    NEXTDNS_SETTINGS,
    REWRITES,
}

private data class PendingConfirm(
    val title: String,
    val message: String,
    val confirmLabel: String,
    val isDestructive: Boolean,
    val onConfirm: () -> Unit,
)

private data class DayDescriptor(
    val key: String,
    val labelEn: String,
    val labelId: String,
)

private val WEEK_DAYS = listOf(
    DayDescriptor("monday", "Monday", "Senin"),
    DayDescriptor("tuesday", "Tuesday", "Selasa"),
    DayDescriptor("wednesday", "Wednesday", "Rabu"),
    DayDescriptor("thursday", "Thursday", "Kamis"),
    DayDescriptor("friday", "Friday", "Jumat"),
    DayDescriptor("saturday", "Saturday", "Sabtu"),
    DayDescriptor("sunday", "Sunday", "Minggu"),
)

private val WEEKDAY_KEYS = listOf("monday", "tuesday", "wednesday", "thursday", "friday")
private val WEEKEND_KEYS = listOf("saturday", "sunday")

private val COMMON_TIMEZONES = listOf(
    "Asia/Jakarta",
    "Asia/Makassar",
    "Asia/Jayapura",
    "Asia/Singapore",
    "UTC",
    "Europe/London",
    "Europe/Berlin",
    "America/New_York",
    "America/Los_Angeles",
    "Asia/Tokyo",
    "Australia/Sydney",
)

private val RETENTION_OPTIONS = listOf(
    3600, 21600, 86400, 604800, 2592000, 7776000, 15552000, 31536000, 63072000,
)

private val LOCATION_OPTIONS = listOf("ch", "eu", "us")

internal fun FeatureMetadata.isTechnicalProfileControl(): Boolean =
    isBeta || !isSimple || (section == "settings" && key.startsWith("performance."))

internal fun FeatureMetadata.isVisibleInProfileControls(
    advanced: Boolean,
    modeEnabled: Boolean,
    betaEnabled: Boolean,
): Boolean =
    isTechnicalProfileControl() == advanced &&
        (!isBeta || betaEnabled) &&
        (isSimple || (advanced && modeEnabled))

internal fun FeatureMetadata.isVisibleInCurrentMode(
    isAdvancedMode: Boolean,
    betaEnabled: Boolean,
): Boolean =
    isVisibleInProfileControls(
        advanced = false,
        modeEnabled = isAdvancedMode,
        betaEnabled = betaEnabled,
    ) || (
        isAdvancedMode && isVisibleInProfileControls(
            advanced = true,
            modeEnabled = isAdvancedMode,
            betaEnabled = betaEnabled,
        )
    )

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ProfileControlsSheet(
    category: ProfileControlCategory,
    state: AppUiState,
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
    events: SharedFlow<UiEvent>? = null,
    onUpdateRecreationTimezone: (String) -> Unit = {},
    onApplyRecreationPresets: (Map<String, RecreationWindow>) -> Unit = {},
    onSelectRegionalBlocklistCode: (String?) -> Unit = {},
    onAddRewrite: (name: String, content: String, onError: (String) -> Unit, onSuccess: () -> Unit) -> Unit = { _, _, _, _ -> },
    onDeleteRewrite: (DnsRewrite) -> Unit = {},
    onCopyText: (String) -> Unit = {},
    advancedOnly: Boolean = false,
    onDismiss: () -> Unit,
) {
    val strings = LocalStrings.current
    val isEnglish = strings.isEnglish
    val canEdit = state.activeProfile?.canEditSettings != false
    val advancedMode = advancedOnly && state.isAdvancedMode
    val listState = rememberLazyListState()
    val snackbarHostState = remember { SnackbarHostState() }
    var pendingConfirm by remember { mutableStateOf<PendingConfirm?>(null) }
    var editingDay by remember { mutableStateOf<DayDescriptor?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    val query = searchQuery.trim()
    fun matchesQuery(vararg fields: String?): Boolean =
        query.isEmpty() || fields.any { it?.contains(query, ignoreCase = true) == true }
    var tldInput by remember { mutableStateOf("") }
    var tldError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(events) {
        events?.collectLatest { event ->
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

    val categoryTitle = when (category) {
        ProfileControlCategory.SECURITY -> strings.controlSecurity
        ProfileControlCategory.PRIVACY -> strings.controlPrivacy
        ProfileControlCategory.PARENTAL -> strings.controlParental
        ProfileControlCategory.NEXTDNS_SETTINGS -> if (advancedOnly) {
            strings.advancedLogSettingsTitle
        } else {
            strings.profileLoggingTitle
        }
        ProfileControlCategory.REWRITES -> strings.controlRewrites
    }
    val sheetTitle = if (advancedOnly) "${strings.sectionAdvancedSettings} · $categoryTitle" else categoryTitle

    fun visibleFeatures(section: String): List<FeatureMetadata> =
        state.catalog.featuresForSection(section).filter { feature ->
            feature.isVisibleInProfileControls(advancedOnly, state.isAdvancedMode, state.showBetaFeatures) &&
                matchesQuery(
                    feature.localizedTitle(isEnglish),
                    feature.localizedDescription(isEnglish),
                    feature.key,
                )
        }

    fun requestFeatureToggle(
        section: String,
        meta: FeatureMetadata,
        currentValue: Boolean,
        newValue: Boolean,
    ) {
        if (!canEdit) return
        val title = meta.localizedTitle(isEnglish)
        if (meta.needsConfirmation(newValue)) {
            val actionVerb = if (newValue) strings.confirmEnablePrefix else strings.confirmDisablePrefix
            pendingConfirm = PendingConfirm(
                title = "$actionVerb $title?",
                message = meta.localizedConfirmMessage(isEnglish) ?: strings.confirmDialogFallback,
                confirmLabel = if (newValue) strings.yesEnable else strings.yesDisable,
                isDestructive = !newValue && meta.confirmOnDisable,
                onConfirm = { onToggleSectionBoolean(section, meta.key, newValue, title) },
            )
        } else {
            onToggleSectionBoolean(section, meta.key, newValue, title)
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        Scaffold(
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        scrolledContainerColor = if (NextDnsThemeTokens.isAmoled) {
                            Color(0xFF0A0A0A)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainer
                        },
                    ),
                    title = {
                        Text(
                            text = sheetTitle,
                            fontWeight = FontWeight.SemiBold,
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = onDismiss) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = strings.navigateBack,
                            )
                        }
                    },
                )
            },
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        ) { innerPadding ->
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalLazyScrollbar(listState, draggable = true),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(0.dp),
            ) {
                item(key = "profile_controls_search") {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text(strings.profileControlsSearchPlaceholder) },
                        leadingIcon = {
                            Icon(imageVector = Icons.Rounded.Search, contentDescription = null)
                        },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = strings.clearSearchDesc,
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp, bottom = 12.dp),
                    )
                }
                when (category) {
                    ProfileControlCategory.SECURITY -> {
                        val features = visibleFeatures("security")
                        if (features.isNotEmpty()) {
                            item {
                                TonalGroup {
                                    features.forEachIndexed { idx, meta ->
                                        val checked = state.security.valueFor(meta.key)
                                        FeatureToggleCard(
                                            metadata = meta,
                                            checked = checked,
                                            isAdvancedMode = advancedMode,
                                            onCheckedChange = { next ->
                                                requestFeatureToggle("security", meta, checked, next)
                                            },
                                            showDivider = idx < features.lastIndex,
                                            enabled = canEdit,
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(16.dp))
                            }
                        }

                        val tlds = state.security.tlds
                        val visibleTlds = if (query.isEmpty()) {
                            tlds
                        } else {
                            tlds.filter { matchesQuery(it, ".$it") }
                        }
                        val showTldsSection = advancedMode && (
                            query.isEmpty() ||
                                visibleTlds.isNotEmpty() ||
                                matchesQuery(strings.customTldsHeader)
                        )
                        if (showTldsSection) {
                        item {
                            SectionHeader(title = "${strings.customTldsHeader} (${tlds.size})")
                            Spacer(modifier = Modifier.height(6.dp))
                            TonalGroup {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    if (canEdit) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.Top,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            OutlinedTextField(
                                                value = tldInput,
                                                onValueChange = {
                                                    tldInput = it
                                                    tldError = null
                                                },
                                                label = { Text(strings.addTldLabel) },
                                                placeholder = { Text(strings.addTldPlaceholder) },
                                                isError = tldError != null,
                                                supportingText = tldError?.let { msg -> { Text(msg) } },
                                                singleLine = true,
                                                shape = RoundedCornerShape(14.dp),
                                                modifier = Modifier.weight(1f),
                                            )
                                            FilledTonalButton(
                                                onClick = {
                                                    val trimmed = tldInput.trim().lowercase(Locale.ROOT).removePrefix(".")
                                                    val domainErr = validateDomain(trimmed, isEnglish, allowBareTld = true)
                                                    when {
                                                        trimmed.isEmpty() || domainErr != null -> {
                                                            tldError = domainErr ?: strings.addTldLabel
                                                        }
                                                        '.' in trimmed -> {
                                                            tldError = if (isEnglish) {
                                                                "Enter a single TLD without dots (e.g. zip)."
                                                            } else {
                                                                "Masukkan satu TLD saja tanpa titik (mis. zip)."
                                                            }
                                                        }
                                                        else -> {
                                                            tldInput = ""
                                                            tldError = null
                                                            onToggleTld(trimmed, true)
                                                        }
                                                    }
                                                },
                                                enabled = tldInput.isNotBlank(),
                                                modifier = Modifier.padding(top = 6.dp),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Add,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp),
                                                )
                                                Spacer(modifier = Modifier.size(4.dp))
                                                Text(strings.addTldAction)
                                            }
                                        }
                                    }

                                    if (tlds.isEmpty()) {
                                        Text(
                                            text = strings.emptyTldsHint,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    } else {
                                        FlowRow(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            visibleTlds.forEach { tld ->
                                                InputChip(
                                                    selected = true,
                                                    enabled = canEdit,
                                                    onClick = { onToggleTld(tld, false) },
                                                    label = {
                                                        Text(
                                                            text = ".$tld",
                                                            fontFamily = FontFamily.Monospace,
                                                        )
                                                    },
                                                    trailingIcon = {
                                                        Icon(
                                                            imageVector = Icons.Rounded.Close,
                                                            contentDescription = strings.delete,
                                                            modifier = Modifier.size(16.dp),
                                                        )
                                                    },
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(16.dp))
                        }
                        }

                        val unknown = state.security.unknownBooleanKeys(
                        state.catalog.knownKeysForSection("security"),
                    ).associateWith { state.security.valueFor(it) }
                    if (advancedMode && unknown.isNotEmpty()) {
                        item {
                            DynamicFallbackSection(
                                title = strings.experimentalSectionTitle,
                                subtitle = strings.experimentalSectionSubtitle,
                                unknownBooleans = unknown,
                                onToggleUnknown = { key, next ->
                                    onToggleSectionBoolean("security", key, next, key)
                                },
                                enabled = canEdit,
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                        }
                    }
                    if (query.isNotEmpty() && features.isEmpty() && !showTldsSection && !(advancedMode && unknown.isNotEmpty())) {
                        item {
                            TonalGroup {
                                Text(
                                    text = strings.listNoMatchingRulesHint,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(16.dp),
                                )
                            }
                        }
                    }
                }

                ProfileControlCategory.PRIVACY -> {
                    val features = visibleFeatures("privacy")
                    if (features.isNotEmpty()) {
                        item {
                            TonalGroup {
                                features.forEachIndexed { idx, meta ->
                                    val checked = state.privacy.valueFor(meta.key)
                                    FeatureToggleCard(
                                        metadata = meta,
                                        checked = checked,
                                        isAdvancedMode = advancedMode,
                                        onCheckedChange = { next ->
                                            requestFeatureToggle("privacy", meta, checked, next)
                                        },
                                        showDivider = idx < features.lastIndex,
                                        enabled = canEdit,
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(16.dp))
                        }
                    }

                    val blocklists = state.catalog.blocklists.filter {
                        it.isBeta == advancedOnly &&
                            (!it.isBeta || state.showBetaFeatures) &&
                            matchesQuery(it.localizedName(isEnglish), it.localizedImpact(isEnglish), it.id)
                    }
                    if (blocklists.isNotEmpty()) {
                        item {
                            SectionHeader(
                                title = strings.blocklistsHeader,
                                subtitle = strings.blocklistTapToInspectHint,
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            TonalGroup {
                                blocklists.forEachIndexed { idx, bl ->
                                    val enabled = bl.id in state.privacy.activeBlocklistIds
                                    val title = bl.localizedName(isEnglish)
                                    val impact = bl.localizedImpact(isEnglish)
                                    id.ridhozahrann.nextdns.ui.components.BlocklistExpandableRow(
                                        option = bl,
                                        enabled = enabled,
                                        strings = strings,
                                        onToggle = { next ->
                                            if (next && bl.confirmOnEnable) {
                                                pendingConfirm = PendingConfirm(
                                                    title = "${strings.confirmEnablePrefix} $title?",
                                                    message = impact.ifBlank { strings.confirmDialogFallback },
                                                    confirmLabel = strings.yesEnable,
                                                    isDestructive = false,
                                                    onConfirm = { onToggleBlocklist(bl.id, true, title) },
                                                )
                                            } else {
                                                onToggleBlocklist(bl.id, next, title)
                                            }
                                        },
                                        switchEnabled = canEdit,
                                    )
                                    if (idx < blocklists.lastIndex) GroupDivider()
                                }
                            }
                            Spacer(modifier = Modifier.height(16.dp))
                        }
                    }

                    if (!advancedOnly) item {
                        val resolvedRegional = RegionalBlocklistRegistry.resolve(
                            overrideCode = state.regionalBlocklistCode,
                            preferIndonesianFallback = !isEnglish,
                        )
                        val catalogBlocklistIds = remember(state.catalog.blocklists) {
                            state.catalog.blocklists.map { it.id }.toSet()
                        }
                        val displayedRegionalIds = remember(resolvedRegional) {
                            resolvedRegional.preset?.blocklists?.map { it.id }?.toSet().orEmpty()
                        }
                        val otherActiveRegional = remember(
                            state.privacy.activeBlocklistIds,
                            displayedRegionalIds,
                            catalogBlocklistIds,
                        ) {
                            state.privacy.activeBlocklistIds
                                .filter { id -> id !in displayedRegionalIds && id !in catalogBlocklistIds }
                                .mapNotNull { id -> RegionalBlocklistRegistry.findEntryByBlocklistId(id) }
                        }

                        SectionHeader(
                            title = strings.regionalSectionTitle,
                            subtitle = strings.regionalSectionSubtitle,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        TonalGroup {
                            RegionalBlocklistSection(
                                regionalOverrideCode = state.regionalBlocklistCode,
                                activeBlocklistIds = state.privacy.activeBlocklistIds,
                                guideNote = null,
                                canEdit = canEdit,
                                strings = strings,
                                onSelectRegionCode = onSelectRegionalBlocklistCode,
                                onToggleBlocklist = onToggleBlocklist,
                                showHeaderLabel = false,
                            )
                            if (otherActiveRegional.isNotEmpty()) {
                                GroupDivider()
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text(
                                        text = strings.regionalOtherActiveHeader,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    otherActiveRegional.forEach { entry ->
                                        val title = entry.localizedName(isEnglish)
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = title,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.Medium,
                                                )
                                                Text(
                                                    text = entry.localizedSubtitle(isEnglish),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                            Switch(
                                                checked = entry.id in state.privacy.activeBlocklistIds,
                                                enabled = canEdit,
                                                onCheckedChange = { next ->
                                                    onToggleBlocklist(entry.id, next, title)
                                                },
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                    }

                    val natives = state.catalog.natives.filter {
                        matchesQuery(it.localizedName(isEnglish), it.localizedDescription(isEnglish), it.id)
                    }
                    if (advancedOnly && natives.isNotEmpty()) {
                        item {
                            SectionHeader(title = strings.nativeTrackingEditorTitle)
                            Spacer(modifier = Modifier.height(6.dp))
                            TonalGroup {
                                natives.forEachIndexed { idx, native ->
                                    val enabled = native.id in state.privacy.activeNativeIds
                                    val title = native.localizedName(isEnglish)
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = title,
                                                style = MaterialTheme.typography.bodyLarge,
                                                fontWeight = FontWeight.Medium,
                                            )
                                            Text(
                                                text = native.localizedDescription(isEnglish),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        Switch(
                                            checked = enabled,
                                            enabled = canEdit,
                                            onCheckedChange = { next ->
                                                onToggleNative(native.id, next, title)
                                            },
                                        )
                                    }
                                    if (idx < natives.lastIndex) GroupDivider()
                                }
                            }
                            Spacer(modifier = Modifier.height(16.dp))
                        }
                    }

                    val unknown = state.privacy.unknownBooleanKeys(
                        state.catalog.knownKeysForSection("privacy"),
                    ).associateWith { state.privacy.valueFor(it) }
                    if (advancedMode && unknown.isNotEmpty()) {
                        item {
                            DynamicFallbackSection(
                                title = strings.experimentalSectionTitle,
                                subtitle = strings.experimentalSectionSubtitle,
                                unknownBooleans = unknown,
                                onToggleUnknown = { key, next ->
                                    onToggleSectionBoolean("privacy", key, next, key)
                                },
                                enabled = canEdit,
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                        }
                    }
                    if (query.isNotEmpty() && features.isEmpty() && blocklists.isEmpty() && (!advancedOnly || natives.isEmpty())) {
                        item {
                            TonalGroup {
                                Text(
                                    text = strings.listNoMatchingRulesHint,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(16.dp),
                                )
                            }
                        }
                    }
                }

                ProfileControlCategory.PARENTAL -> {
                    val features = visibleFeatures("parentalControl")
                    if (features.isNotEmpty()) {
                        item {
                            TonalGroup {
                                features.forEachIndexed { idx, meta ->
                                    val checked = state.parentalControl.valueFor(meta.key)
                                    FeatureToggleCard(
                                        metadata = meta,
                                        checked = checked,
                                        isAdvancedMode = advancedMode,
                                        onCheckedChange = { next ->
                                            requestFeatureToggle("parentalControl", meta, checked, next)
                                        },
                                        showDivider = idx < features.lastIndex,
                                        enabled = canEdit,
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(16.dp))
                        }
                    }

                    val categories = state.catalog.parentalCategories.filter {
                        matchesQuery(it.localizedName(isEnglish), it.localizedDescription(isEnglish), it.id)
                    }
                    if (!advancedOnly && categories.isNotEmpty()) {
                        item {
                            SectionHeader(title = strings.categoriesHeader)
                            Spacer(modifier = Modifier.height(6.dp))
                            TonalGroup {
                                categories.forEachIndexed { idx, cat ->
                                    val active = state.parentalControl.categories[cat.id] == true
                                    val title = cat.localizedName(isEnglish)
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = title,
                                                style = MaterialTheme.typography.bodyLarge,
                                                fontWeight = FontWeight.Medium,
                                            )
                                            Text(
                                                text = cat.localizedDescription(isEnglish),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        Switch(
                                            checked = active,
                                            enabled = canEdit,
                                            onCheckedChange = { next ->
                                                if (next && cat.confirmOnEnable) {
                                                    pendingConfirm = PendingConfirm(
                                                        title = "${strings.confirmBlockCategoryPrefix} $title?",
                                                        message = cat.localizedImpact(isEnglish).ifBlank { strings.confirmDialogFallback },
                                                        confirmLabel = strings.blockCategoryConfirm,
                                                        isDestructive = false,
                                                        onConfirm = { onToggleParentalCategory(cat.id, true, title) },
                                                    )
                                                } else {
                                                    onToggleParentalCategory(cat.id, next, title)
                                                }
                                            },
                                        )
                                    }
                                    if (idx < categories.lastIndex) GroupDivider()
                                }
                            }
                            Spacer(modifier = Modifier.height(16.dp))
                        }
                    }

                    val filteredServices = state.catalog.parentalServices.filter { svc ->
                        matchesQuery(svc.localizedName(isEnglish), svc.id)
                    }
                    if (!advancedOnly && state.catalog.parentalServices.isNotEmpty()) {
                        item {
                            SectionHeader(title = strings.servicesHeader)
                            Spacer(modifier = Modifier.height(6.dp))
                        }

                        if (filteredServices.isEmpty()) {
                            item {
                                TonalGroup {
                                    Text(
                                        text = strings.noServiceMatch,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(16.dp),
                                    )
                                }
                            }
                        } else {
                            itemsIndexed(
                                items = filteredServices,
                                key = { _, svc -> svc.id },
                                contentType = { _, _ -> "parental_service" },
                            ) { idx, svc ->
                                val active = state.parentalControl.services[svc.id] == true
                                val title = svc.localizedName(isEnglish)
                                GroupedListRow(index = idx, count = filteredServices.size) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        Text(
                                            text = title,
                                            style = MaterialTheme.typography.bodyLarge,
                                            fontWeight = FontWeight.Medium,
                                            modifier = Modifier.weight(1f),
                                        )
                                        Switch(
                                            checked = active,
                                            enabled = canEdit,
                                            onCheckedChange = { next ->
                                                if (next && svc.confirmOnEnable) {
                                                    pendingConfirm = PendingConfirm(
                                                        title = "${strings.confirmBlockServicePrefix} $title?",
                                                        message = svc.localizedImpact(isEnglish).ifBlank { strings.confirmDialogFallback },
                                                        confirmLabel = strings.blockServiceConfirm,
                                                        isDestructive = false,
                                                        onConfirm = { onToggleParentalService(svc.id, true, title) },
                                                    )
                                                } else {
                                                    onToggleParentalService(svc.id, next, title)
                                                }
                                            },
                                        )
                                    }
                                }
                            }
                        }

                        item {
                            Spacer(modifier = Modifier.height(16.dp))
                        }
                    }

                    if (advancedOnly) item {
                        SectionHeader(
                            title = "${strings.recreationHeader} (${state.parentalControl.recreation.timezone})",
                            subtitle = strings.recreationSubtitle,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        val currentTz = state.parentalControl.recreation.timezone
                        val timezoneOptions = remember(currentTz) {
                            (listOf(currentTz) + COMMON_TIMEZONES)
                                .map { it.trim() }
                                .filter { it.isNotEmpty() }
                                .distinct()
                                .map { it to it }
                        }
                        LogMetadataDropdown(
                            label = strings.recreationTimezoneLabel,
                            currentDisplay = currentTz,
                            options = timezoneOptions,
                            enabled = canEdit,
                            onSelect = onUpdateRecreationTimezone,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            AssistChip(
                                onClick = {
                                    val nextTimes = state.parentalControl.recreation.times.toMutableMap().apply {
                                        val window = RecreationWindow("16:00:00", "19:00:00")
                                        WEEKDAY_KEYS.forEach { put(it, window) }
                                    }
                                    onApplyRecreationPresets(nextTimes)
                                },
                                enabled = canEdit,
                                label = { Text(strings.recreationPresetWeekdays) },
                            )
                            AssistChip(
                                onClick = {
                                    val nextTimes = state.parentalControl.recreation.times.toMutableMap().apply {
                                        val window = RecreationWindow("09:00:00", "21:00:00")
                                        WEEKEND_KEYS.forEach { put(it, window) }
                                    }
                                    onApplyRecreationPresets(nextTimes)
                                },
                                enabled = canEdit,
                                label = { Text(strings.recreationPresetWeekend) },
                            )
                            if (state.parentalControl.recreation.times.isNotEmpty()) {
                                AssistChip(
                                    onClick = { onApplyRecreationPresets(emptyMap()) },
                                    enabled = canEdit,
                                    label = { Text(strings.recreationClearAll) },
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        TonalGroup {
                            WEEK_DAYS.forEachIndexed { idx, day ->
                                val window = state.parentalControl.recreation.times[day.key]
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable(enabled = canEdit) { editingDay = day }
                                        .padding(horizontal = 16.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = if (isEnglish) day.labelEn else day.labelId,
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.Medium,
                                    )
                                    Text(
                                        text = window?.displayShort() ?: "—",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontFamily = FontFamily.Monospace,
                                        color = if (window != null) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                    )
                                }
                                if (idx < WEEK_DAYS.lastIndex) GroupDivider()
                            }
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                    }

                    val unknown = state.parentalControl.unknownBooleanKeys(
                        state.catalog.knownKeysForSection("parentalControl"),
                    ).associateWith { state.parentalControl.valueFor(it) }
                    if (advancedMode && unknown.isNotEmpty()) {
                        item {
                            DynamicFallbackSection(
                                title = strings.experimentalSectionTitle,
                                subtitle = strings.experimentalSectionSubtitle,
                                unknownBooleans = unknown,
                                onToggleUnknown = { key, next ->
                                    onToggleSectionBoolean("parentalControl", key, next, key)
                                },
                                enabled = canEdit,
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                        }
                    }
                }

                ProfileControlCategory.NEXTDNS_SETTINGS -> {
                    val features = visibleFeatures("settings")
                    if (features.isNotEmpty()) {
                        item {
                            TonalGroup {
                                features.forEachIndexed { idx, meta ->
                                    val checked = state.settings.valueFor(meta.key)
                                    FeatureToggleCard(
                                        metadata = meta,
                                        checked = checked,
                                        isAdvancedMode = advancedMode,
                                        onCheckedChange = { next ->
                                            requestFeatureToggle("settings", meta, checked, next)
                                        },
                                        showDivider = idx < features.lastIndex,
                                        enabled = canEdit,
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(16.dp))
                        }
                    }

                    if (advancedMode) {
                    item {
                        SectionHeader(title = strings.logRetentionTitle)
                        Spacer(modifier = Modifier.height(6.dp))
                        LogMetadataDropdown(
                            label = strings.logRetentionTitle,
                            currentDisplay = formatRetentionLabel(state.settings.logRetention, isEnglish),
                            options = RETENTION_OPTIONS.map { sec ->
                                sec to formatRetentionLabel(sec, isEnglish)
                            },
                            enabled = canEdit,
                            onSelect = onUpdateLogRetention,
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                    }

                    item {
                        SectionHeader(title = strings.logLocationTitle)
                        Spacer(modifier = Modifier.height(6.dp))
                        LogMetadataDropdown(
                            label = strings.logLocationTitle,
                            currentDisplay = formatLocationLabel(state.settings.logLocation, isEnglish),
                            options = LOCATION_OPTIONS.map { code ->
                                code to formatLocationLabel(code, isEnglish)
                            },
                            enabled = canEdit,
                            onSelect = { selected ->
                                if (!selected.equals(state.settings.logLocation, ignoreCase = true)) {
                                    pendingConfirm = PendingConfirm(
                                        title = strings.logLocationChangeTitle,
                                        message = strings.logLocationChangeMessage,
                                        confirmLabel = strings.change,
                                        isDestructive = true,
                                        onConfirm = { onUpdateLogLocation(selected) },
                                    )
                                }
                            },
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                    }
                    }

                    if (advancedOnly && canEdit) {
                        item {
                            TonalGroup {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error,
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = strings.clearLogsTitle,
                                            style = MaterialTheme.typography.bodyLarge,
                                            fontWeight = FontWeight.Medium,
                                        )
                                        Text(
                                            text = strings.clearLogsSubtitle,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    TextButton(
                                        onClick = {
                                            pendingConfirm = PendingConfirm(
                                                title = strings.clearLogsDialogTitle,
                                                message = strings.clearLogsDialogMessage,
                                                confirmLabel = strings.clearLogsConfirm,
                                                isDestructive = true,
                                                onConfirm = onClearLogs,
                                            )
                                        },
                                    ) {
                                        Text(
                                            text = strings.clearLogsAction,
                                            color = MaterialTheme.colorScheme.error,
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(16.dp))
                        }
                    }

                    val unknown = state.settings.unknownBooleanKeys(
                        state.catalog.knownKeysForSection("settings"),
                    ).associateWith { state.settings.valueFor(it) }
                        if (advancedMode && unknown.isNotEmpty()) {
                        item {
                            DynamicFallbackSection(
                                title = strings.experimentalSectionTitle,
                                subtitle = strings.experimentalSectionSubtitle,
                                unknownBooleans = unknown,
                                onToggleUnknown = { key, next ->
                                    onToggleSectionBoolean("settings", key, next, key)
                                },
                                enabled = canEdit,
                            )
                        }
                    }
                    if (query.isNotEmpty() && features.isEmpty() && !advancedMode && !(advancedOnly && canEdit) && !(advancedMode && unknown.isNotEmpty())) {
                        item {
                            TonalGroup {
                                Text(
                                    text = strings.listNoMatchingRulesHint,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(16.dp),
                                )
                            }
                        }
                    }
                }

                ProfileControlCategory.REWRITES -> {
                    item {
                        var domainInput by remember { mutableStateOf("") }
                        var targetInput by remember { mutableStateOf("") }
                        var rewriteError by remember { mutableStateOf<String?>(null) }

                        SectionHeader(
                            title = strings.controlRewrites,
                            subtitle = strings.rewritesSubtitle,
                        )
                        Spacer(modifier = Modifier.height(6.dp))

                        if (canEdit) {
                            TonalGroup {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Text(
                                        text = strings.addRewriteTitle,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    OutlinedTextField(
                                        value = domainInput,
                                        onValueChange = {
                                            domainInput = it
                                            rewriteError = null
                                        },
                                        label = { Text(strings.rewriteDomainLabel) },
                                        placeholder = { Text(strings.rewriteDomainPlaceholder) },
                                        singleLine = true,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                    OutlinedTextField(
                                        value = targetInput,
                                        onValueChange = {
                                            targetInput = it
                                            rewriteError = null
                                        },
                                        label = { Text(strings.rewriteTargetLabel) },
                                        placeholder = { Text(strings.rewriteTargetPlaceholder) },
                                        singleLine = true,
                                        isError = rewriteError != null,
                                        supportingText = rewriteError?.let { msg -> { Text(msg) } },
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                    Button(
                                        onClick = {
                                            val domErr = validateDomain(domainInput, isEnglish = isEnglish, allowBareTld = false)
                                            val tgtErr = validateRewriteTarget(targetInput, isEnglish = isEnglish)
                                            if (domErr != null) {
                                                rewriteError = domErr
                                            } else if (tgtErr != null) {
                                                rewriteError = tgtErr
                                            } else {
                                                onAddRewrite(
                                                    domainInput,
                                                    targetInput,
                                                    { err -> rewriteError = err },
                                                    {
                                                        domainInput = ""
                                                        targetInput = ""
                                                        rewriteError = null
                                                    },
                                                )
                                            }
                                        },
                                        enabled = domainInput.isNotBlank() && targetInput.isNotBlank(),
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Add,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Spacer(modifier = Modifier.size(6.dp))
                                        Text(strings.addAction)
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(14.dp))
                        }

                        if (state.rewrites.isEmpty()) {
                            TonalGroup {
                                Text(
                                    text = strings.emptyRewritesHint,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(16.dp),
                                )
                            }
                        } else {
                            val filteredRewrites = state.rewrites.filter { rw ->
                                matchesQuery(rw.name, rw.content)
                            }
                            if (filteredRewrites.isEmpty()) {
                                TonalGroup {
                                    Text(
                                        text = strings.listNoMatchingRulesHint,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(16.dp),
                                    )
                                }
                            } else TonalGroup {
                                filteredRewrites.forEachIndexed { idx, rw ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { onCopyText(rw.name) }
                                            .padding(start = 16.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(2.dp),
                                        ) {
                                            Text(
                                                text = rw.name,
                                                style = MaterialTheme.typography.bodyLarge,
                                                fontFamily = FontFamily.Monospace,
                                                fontWeight = FontWeight.Medium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Text(
                                                text = "→ ${rw.content}",
                                                style = MaterialTheme.typography.bodySmall,
                                                fontFamily = FontFamily.Monospace,
                                                color = MaterialTheme.colorScheme.primary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                        if (canEdit) {
                                            IconButton(onClick = { onDeleteRewrite(rw) }) {
                                                Icon(
                                                    imageVector = Icons.Rounded.DeleteOutline,
                                                    contentDescription = strings.deleteRewriteDesc,
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                        }
                                    }
                                    if (idx < filteredRewrites.lastIndex) {
                                        GroupDivider()
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    }

    pendingConfirm?.let { confirm ->
        ConfirmChangeDialog(
            title = confirm.title,
            message = confirm.message,
            confirmLabel = confirm.confirmLabel,
            isDestructive = confirm.isDestructive,
            onConfirm = {
                confirm.onConfirm()
                pendingConfirm = null
            },
            onDismiss = { pendingConfirm = null },
        )
    }

    editingDay?.let { day ->
        RecreationTimeDialog(
            dayLabel = if (isEnglish) day.labelEn else day.labelId,
            current = state.parentalControl.recreation.times[day.key],
            strings = strings,
            onSave = { window ->
                onUpdateRecreationSchedule(day.key, window)
                editingDay = null
            },
            onCopyToWeekdays = { window ->
                val nextTimes = state.parentalControl.recreation.times.toMutableMap().apply {
                    WEEKDAY_KEYS.forEach { put(it, window) }
                }
                onApplyRecreationPresets(nextTimes)
                editingDay = null
            },
            onDismiss = { editingDay = null },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun <T> LogMetadataDropdown(
    label: String,
    currentDisplay: String,
    options: List<Pair<T, String>>,
    enabled: Boolean = true,
    onSelect: (T) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }

    ExposedDropdownMenuBox(
        expanded = expanded && enabled,
        onExpandedChange = { if (enabled) expanded = it },
    ) {
        OutlinedTextField(
            value = currentDisplay,
            onValueChange = {},
            readOnly = true,
            enabled = enabled,
            label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded && enabled) },
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(MenuAnchorType.PrimaryNotEditable),
        )
        ExposedDropdownMenu(
            expanded = expanded && enabled,
            onDismissRequest = { expanded = false },
        ) {
            options.forEach { (value, display) ->
                DropdownMenuItem(
                    text = { Text(display) },
                    onClick = {
                        onSelect(value)
                        expanded = false
                    },
                )
            }
        }
    }
}

@Composable
private fun RecreationTimeDialog(
    dayLabel: String,
    current: RecreationWindow?,
    strings: AppStrings,
    onSave: (RecreationWindow?) -> Unit,
    onCopyToWeekdays: ((RecreationWindow) -> Unit)? = null,
    onDismiss: () -> Unit,
) {
    fun parseHalfHourSlot(raw: String?, fallbackSlot: Int, isEnd: Boolean): Int {
        if (raw.isNullOrBlank()) return fallbackSlot
        val parts = raw.trim().split(":")
        val h = parts.getOrNull(0)?.toIntOrNull()?.coerceIn(0, 24) ?: return fallbackSlot
        val m = parts.getOrNull(1)?.toIntOrNull()?.coerceIn(0, 59) ?: 0
        if (h == 24) return if (isEnd) 48 else 0
        val slot = ((h * 60 + m) / 30.0).roundToInt().coerceIn(0, 48)
        return if (isEnd && slot == 0) 48 else slot.coerceIn(if (isEnd) 1 else 0, if (isEnd) 48 else 47)
    }

    var startSlot by remember(dayLabel, current) {
        mutableIntStateOf(parseHalfHourSlot(current?.start, fallbackSlot = 32, isEnd = false))
    }
    var endSlot by remember(dayLabel, current) {
        mutableIntStateOf(parseHalfHourSlot(current?.end, fallbackSlot = 40, isEnd = true))
    }
    val hasError = (startSlot % 48) == (endSlot % 48)

    fun formatDisplay(slot: Int, isEnd: Boolean): String {
        if (isEnd && slot == 48) return strings.recreationMidnightLabel
        val norm = slot % 48
        val h = norm / 2
        val m = if (norm % 2 == 0) 0 else 30
        return String.format(Locale.ROOT, "%02d:%02d", h, m)
    }

    fun formatApi(slot: Int): String {
        val norm = slot % 48
        val h = norm / 2
        val m = if (norm % 2 == 0) 0 else 30
        return String.format(Locale.ROOT, "%02d:%02d:00", h, m)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${strings.recreationDialogTitlePrefix} $dayLabel") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("${strings.recreationStartPrefix}: ${formatDisplay(startSlot, isEnd = false)}", fontFamily = FontFamily.Monospace)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TextButton(onClick = { startSlot = (startSlot + 47) % 48 }) { Text("-30m") }
                        TextButton(onClick = { startSlot = (startSlot + 1) % 48 }) { Text("+30m") }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("${strings.recreationEndPrefix}: ${formatDisplay(endSlot, isEnd = true)}", fontFamily = FontFamily.Monospace)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TextButton(onClick = { endSlot = if (endSlot <= 1) 48 else endSlot - 1 }) { Text("-30m") }
                        TextButton(onClick = { endSlot = if (endSlot >= 48) 1 else endSlot + 1 }) { Text("+30m") }
                    }
                }
                if (hasError) {
                    Text(
                        text = strings.recreationSameTimeError,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (onCopyToWeekdays != null) {
                        TextButton(
                            onClick = { onCopyToWeekdays(RecreationWindow(formatApi(startSlot), formatApi(endSlot))) },
                            enabled = !hasError,
                        ) {
                            Text(strings.recreationCopyWeekdays)
                        }
                    } else {
                        Spacer(modifier = Modifier.size(1.dp))
                    }
                    if (current != null) {
                        TextButton(
                            onClick = { onSave(null) },
                        ) {
                            Text(strings.delete, color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(RecreationWindow(formatApi(startSlot), formatApi(endSlot))) },
                enabled = !hasError,
            ) {
                Text(strings.save)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancel)
            }
        },
    )
}
