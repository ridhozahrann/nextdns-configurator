package id.ridhozahrann.nextdns.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.ui.graphics.Color
import id.ridhozahrann.nextdns.core.health.ProfileHealthAuditor
import id.ridhozahrann.nextdns.core.i18n.AppStrings
import id.ridhozahrann.nextdns.core.i18n.LocalStrings
import id.ridhozahrann.nextdns.core.util.formatClockTime
import id.ridhozahrann.nextdns.core.util.hasLeadingWildcard
import id.ridhozahrann.nextdns.core.util.normalizeDomainInput
import id.ridhozahrann.nextdns.core.util.parseBulkDomains
import id.ridhozahrann.nextdns.core.util.validateDomain
import id.ridhozahrann.nextdns.data.guide.YokoffingDomainPack
import id.ridhozahrann.nextdns.data.model.DomainListType
import id.ridhozahrann.nextdns.data.model.DomainRule
import id.ridhozahrann.nextdns.ui.components.DomainPackRow
import id.ridhozahrann.nextdns.ui.components.GroupDivider
import id.ridhozahrann.nextdns.ui.components.GroupedListRow
import id.ridhozahrann.nextdns.ui.components.SkeletonList
import id.ridhozahrann.nextdns.ui.components.TonalGroup
import id.ridhozahrann.nextdns.ui.components.verticalLazyScrollbar
import id.ridhozahrann.nextdns.ui.state.AppUiState
import id.ridhozahrann.nextdns.ui.theme.NextDnsThemeTokens
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ListsScreen(
    state: AppUiState,
    onSelectListType: (DomainListType) -> Unit,
    onSearchChange: (String) -> Unit,
    onRefresh: () -> Unit,
    onAddDomain: (DomainListType, String, onError: (String) -> Unit, onSuccess: () -> Unit) -> Unit,
    onAddDomainsBulk: (DomainListType, String, onError: (String) -> Unit, onSuccess: () -> Unit) -> Unit = onAddDomain,
    onToggleDomain: (DomainListType, String, Boolean) -> Unit,
    onDeleteDomain: (DomainListType, String) -> Unit,
    onApplyDomainPack: (YokoffingDomainPack, Boolean) -> Unit,
    onCopyDomain: (String) -> Unit = {},
    onSearchInLogs: (String) -> Unit = {},
    listState: LazyListState = rememberLazyListState(),
) {
    val strings = LocalStrings.current
    val isEnglish = strings.isEnglish
    val canEdit = state.activeProfile?.canEditSettings != false

    var showAddDialog by remember { mutableStateOf(false) }
    var packsExpanded by remember { mutableStateOf(false) }

    val activeType = state.activeListType
    val allRules = if (activeType == DomainListType.DENYLIST) state.denylist else state.allowlist
    val oppositeRules = if (activeType == DomainListType.DENYLIST) state.allowlist else state.denylist
    val oppositeActiveLower = remember(oppositeRules) {
        oppositeRules.filter { it.active }.map { it.id.lowercase(Locale.ROOT) }.toSet()
    }
    val filteredRules = remember(allRules, state.listSearchQuery) {
        val q = state.listSearchQuery.trim()
        if (q.isEmpty()) allRules else allRules.filter { it.id.contains(q, ignoreCase = true) }
    }
    val relevantPacks = remember(state.yokoffingGuide, activeType) {
        if (activeType == DomainListType.DENYLIST) {
            state.yokoffingGuide.denylistPacks
        } else {
            state.yokoffingGuide.allowlistPacks
        }
    }
    val activeDomainSet = remember(allRules) {
        allRules.filter { it.active }.map { it.id.lowercase(Locale.ROOT) }.toSet()
    }
    val rulesByLower = remember(allRules) {
        allRules.associateBy { it.id.lowercase(Locale.ROOT) }
    }

    LaunchedEffect(activeType) {
        if (listState.firstVisibleItemIndex > 0) {
            listState.scrollToItem(0)
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            if (canEdit) {
                FloatingActionButton(
                    onClick = { showAddDialog = true },
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ) {
                    Icon(imageVector = Icons.Rounded.Add, contentDescription = strings.addDomainButton)
                }
            }
        },
    ) { innerPadding ->
        PullToRefreshBox(
            isRefreshing = state.isLoadingLists && allRules.isNotEmpty(),
            onRefresh = onRefresh,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .verticalLazyScrollbar(listState, draggable = true),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.Top,
            ) {
                item(key = "lists_segmented") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        val types = DomainListType.entries
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            types.forEachIndexed { idx, type ->
                                val count = if (type == DomainListType.DENYLIST) {
                                    state.denylist.size
                                } else {
                                    state.allowlist.size
                                }
                                SegmentedButton(
                                    shape = SegmentedButtonDefaults.itemShape(idx, types.size),
                                    selected = activeType == type,
                                    onClick = { onSelectListType(type) },
                                    label = {
                                        Text(
                                            text = "${type.shortLabel(isEnglish)} · $count",
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    },
                                )
                            }
                        }
                        Text(
                            text = if (activeType == DomainListType.DENYLIST) {
                                strings.listsExplainerDenylist
                            } else {
                                strings.listsExplainerAllowlist
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 4.dp),
                        )
                        formatClockTime(state.lastLoadedAtMillis)?.let { clockTime ->
                            Text(
                                text = String.format(Locale.ROOT, strings.lastUpdatedTimeFormat, clockTime),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 4.dp),
                            )
                        }
                    }
                }

                item(key = "lists_search") {
                    OutlinedTextField(
                        value = state.listSearchQuery,
                        onValueChange = onSearchChange,
                        placeholder = {
                            Text("${strings.searchDomainPlaceholderPrefix} ${activeType.localizedLabel(isEnglish)}...")
                        },
                        leadingIcon = {
                            Icon(imageVector = Icons.Rounded.Search, contentDescription = null)
                        },
                        trailingIcon = {
                            if (state.listSearchQuery.isNotEmpty()) {
                                IconButton(onClick = { onSearchChange("") }) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = strings.clearSearchDesc,
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp),
                    )
                }

                if (relevantPacks.isNotEmpty()) {
                    item(key = "lists_packs") {
                        TonalGroup(modifier = Modifier.padding(bottom = 14.dp)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { packsExpanded = !packsExpanded }
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (activeType == DomainListType.DENYLIST) {
                                            strings.quickPacksHeader
                                        } else {
                                            strings.troubleshootingPacksHeader
                                        },
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    Text(
                                        text = if (activeType == DomainListType.DENYLIST) {
                                            strings.quickPacksSubtitle
                                        } else {
                                            strings.troubleshootingPacksSubtitle
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Icon(
                                    imageVector = if (packsExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                    contentDescription = null,
                                )
                            }

                            AnimatedVisibility(visible = packsExpanded) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    relevantPacks.forEach { pack ->
                                        GroupDivider()
                                        DomainPackRow(
                                            pack = pack,
                                            activeDomainSet = activeDomainSet,
                                            onTogglePack = { onApplyDomainPack(pack, it) },
                                            onToggleSingleDomain = { domain, enable ->
                                                val existing = rulesByLower[domain.lowercase(Locale.ROOT)]
                                                if (enable) {
                                                    if (existing != null) {
                                                        onToggleDomain(activeType, existing.id, true)
                                                    } else {
                                                        onAddDomain(activeType, domain, {}, {})
                                                    }
                                                } else if (existing != null) {
                                                    onToggleDomain(activeType, existing.id, false)
                                                }
                                            },
                                            onCopyDomain = onCopyDomain,
                                            enabled = canEdit,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                when {
                    state.isLoadingLists && allRules.isEmpty() -> {
                        item(key = "lists_skeleton") { SkeletonList(count = 4) }
                    }

                    filteredRules.isEmpty() -> {
                        item(key = "lists_empty") {
                            TonalGroup {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text(
                                        text = "${strings.emptyListTitlePrefix} ${activeType.localizedLabel(isEnglish)}",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Medium,
                                    )
                                    Text(
                                        text = when {
                                            state.listSearchQuery.isNotBlank() -> strings.noDomainMatch
                                            activeType == DomainListType.DENYLIST -> strings.emptyDenylistHint
                                            else -> strings.emptyAllowlistHint
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    if (state.listSearchQuery.isNotBlank()) {
                                        FilledTonalButton(onClick = { onSearchChange("") }) {
                                            Text(strings.clearSearchAction)
                                        }
                                    } else if (canEdit) {
                                        FilledTonalButton(onClick = { showAddDialog = true }) {
                                            Text("${strings.addDomainButton} (${activeType.localizedLabel(isEnglish)})")
                                        }
                                    }
                                }
                            }
                        }
                    }

                    else -> {
                        itemsIndexed(
                            items = filteredRules,
                            key = { _, rule -> "${activeType.name}:${rule.id}" },
                            contentType = { _, _ -> "domain_rule" },
                        ) { idx, rule ->
                            val hasConflict = activeType == DomainListType.DENYLIST &&
                                rule.active &&
                                rule.id.lowercase(Locale.ROOT) in oppositeActiveLower
                            GroupedListRow(index = idx, count = filteredRules.size) {
                                DomainRuleRow(
                                    rule = rule,
                                    listType = activeType,
                                    hasAllowlistConflict = hasConflict,
                                    canEdit = canEdit,
                                    strings = strings,
                                    onToggleActive = { onToggleDomain(activeType, rule.id, it) },
                                    onDelete = { onDeleteDomain(activeType, rule.id) },
                                    onCopy = { onCopyDomain(rule.id) },
                                    onSearchInLogs = { onSearchInLogs(rule.id) },
                                )
                            }
                        }
                    }
                }

                item(key = "lists_bottom_spacer") {
                    Spacer(modifier = Modifier.height(72.dp))
                }
            }
        }
    }

    if (showAddDialog) {
        AddDomainDialog(
            listType = activeType,
            oppositeActiveDomainsLower = oppositeActiveLower,
            strings = strings,
            onDismiss = { showAddDialog = false },
            onAdd = { rawDomain, onError, onSuccess ->
                onAddDomainsBulk(activeType, rawDomain, onError, onSuccess)
            },
            onCloseAfterSuccess = { showAddDialog = false },
        )
    }
}

@Composable
private fun DomainRuleRow(
    rule: DomainRule,
    listType: DomainListType,
    hasAllowlistConflict: Boolean,
    canEdit: Boolean,
    strings: AppStrings,
    onToggleActive: (Boolean) -> Unit,
    onDelete: () -> Unit,
    onCopy: () -> Unit,
    onSearchInLogs: () -> Unit,
) {
    var menuExpanded by remember(rule.id) { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { menuExpanded = true }
            .padding(start = 16.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(modifier = Modifier.weight(1f)) {
            Column(
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = rule.id,
                    style = MaterialTheme.typography.bodyLarge,
                    fontFamily = FontFamily.Monospace,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val statusDesc = when {
                    !rule.active -> strings.pausedNotDeleted
                    listType == DomainListType.DENYLIST -> strings.activeBlocked
                    else -> strings.activeAllowed
                }
                Text(
                    text = statusDesc,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (hasAllowlistConflict) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.65f),
                    ) {
                        Text(
                            text = strings.listConflictBadge,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                }
            }

            DropdownMenu(
                expanded = menuExpanded,
                onDismissRequest = { menuExpanded = false },
            ) {
                DropdownMenuItem(
                    text = { Text(strings.copy) },
                    leadingIcon = { Icon(Icons.Rounded.ContentCopy, contentDescription = null) },
                    onClick = {
                        menuExpanded = false
                        onCopy()
                    },
                )
                DropdownMenuItem(
                    text = { Text(strings.searchInLogsAction) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    onClick = {
                        menuExpanded = false
                        onSearchInLogs()
                    },
                )
                if (canEdit) {
                    DropdownMenuItem(
                        text = { Text(strings.delete, color = MaterialTheme.colorScheme.error) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onDelete()
                        },
                    )
                }
            }
        }
        Switch(
            checked = rule.active,
            enabled = canEdit,
            onCheckedChange = onToggleActive,
        )
        IconButton(
            onClick = onDelete,
            enabled = canEdit,
        ) {
            Icon(
                imageVector = Icons.Rounded.DeleteOutline,
                contentDescription = strings.deleteDomainDesc,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun AddDomainDialog(
    listType: DomainListType,
    oppositeActiveDomainsLower: Set<String>,
    strings: AppStrings,
    onDismiss: () -> Unit,
    onAdd: (rawDomain: String, onError: (String) -> Unit, onSuccess: () -> Unit) -> Unit,
    onCloseAfterSuccess: () -> Unit,
) {
    val isEnglish = strings.isEnglish
    var rawInput by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isSubmitting by remember { mutableStateOf(false) }

    val parsedBulk = remember(rawInput) { parseBulkDomains(rawInput) }
    val isBulkMode = parsedBulk.size > 1
    val safetyHint = remember(rawInput, listType, oppositeActiveDomainsLower, isBulkMode) {
        if (isBulkMode) {
            null
        } else {
            ProfileHealthAuditor.analyzeDomainInput(rawInput, listType, oppositeActiveDomainsLower)
        }
    }

    AlertDialog(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        title = { Text("${strings.addToTitlePrefix} ${listType.localizedLabel(isEnglish)}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = if (listType == DomainListType.DENYLIST) {
                        strings.addDenylistHint
                    } else {
                        strings.addAllowlistHint
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = rawInput,
                    onValueChange = {
                        rawInput = it
                        errorMessage = null
                    },
                    enabled = !isSubmitting,
                    label = { Text(strings.domainFieldLabel) },
                    placeholder = { Text(strings.domainFieldPlaceholder) },
                    isError = errorMessage != null,
                    supportingText = errorMessage?.let { msg -> { Text(msg) } } ?: { Text(strings.bulkAddHint) },
                    singleLine = false,
                    minLines = 1,
                    maxLines = 5,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                if (isBulkMode) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Info,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = String.format(Locale.ROOT, strings.bulkDomainsDetectedFormat, parsedBulk.size),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                    }
                } else {
                    val normalizedPreview = remember(rawInput) { normalizeDomainInput(rawInput) }
                    val isWildcardInput = remember(rawInput) { hasLeadingWildcard(rawInput) }
                    if (isWildcardInput && normalizedPreview.isNotEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.Top,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Info,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = String.format(
                                        Locale.ROOT,
                                        strings.wildcardStrippedHintFormat,
                                        normalizedPreview,
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    } else if (normalizedPreview.isNotEmpty() &&
                        rawInput.trim().lowercase(Locale.ROOT) != normalizedPreview
                    ) {
                        Text(
                            text = "${strings.normalizedPreviewPrefix} $normalizedPreview",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = FontFamily.Monospace,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                if (safetyHint != null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (safetyHint.isWarning) {
                            MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.5f)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Top,
                        ) {
                            val semantic = NextDnsThemeTokens.semantic
                            Icon(
                                imageVector = if (safetyHint.isWarning) Icons.Rounded.WarningAmber else Icons.Rounded.Info,
                                contentDescription = null,
                                tint = if (safetyHint.isWarning) semantic.warning else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = safetyHint.localizedMessage(isEnglish),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !isSubmitting,
                onClick = {
                    val allowBareTld = (listType == DomainListType.DENYLIST)
                    val clientError = if (parsedBulk.size > 1) {
                        parsedBulk.firstNotNullOfOrNull { domain ->
                            validateDomain(
                                input = domain,
                                isEnglish = isEnglish,
                                allowBareTld = allowBareTld,
                            )?.let { "$domain: $it" }
                        }
                    } else {
                        validateDomain(
                            input = rawInput,
                            isEnglish = isEnglish,
                            allowBareTld = allowBareTld,
                        )
                    }
                    if (clientError != null) {
                        errorMessage = clientError
                    } else {
                        isSubmitting = true
                        onAdd(
                            rawInput,
                            { serverOrDupError ->
                                isSubmitting = false
                                errorMessage = serverOrDupError
                            },
                            {
                                isSubmitting = false
                                onCloseAfterSuccess()
                            },
                        )
                    }
                },
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                    )
                } else {
                    Text(strings.addAction)
                }
            }
        },
        dismissButton = {
            TextButton(
                enabled = !isSubmitting,
                onClick = onDismiss,
            ) {
                Text(strings.cancel)
            }
        },
    )
}
