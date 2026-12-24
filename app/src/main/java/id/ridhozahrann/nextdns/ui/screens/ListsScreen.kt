package id.ridhozahrann.nextdns.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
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
import id.ridhozahrann.nextdns.core.util.hasLeadingWildcard
import id.ridhozahrann.nextdns.core.util.normalizeDomainInput
import id.ridhozahrann.nextdns.core.util.parseBulkDomains
import id.ridhozahrann.nextdns.core.util.validateDomain
import id.ridhozahrann.nextdns.data.guide.YokoffingDomainPack
import id.ridhozahrann.nextdns.data.model.DomainListType
import id.ridhozahrann.nextdns.data.model.DomainRule
import id.ridhozahrann.nextdns.data.model.DomainSafetyLevel
import id.ridhozahrann.nextdns.ui.components.DomainPackRow
import id.ridhozahrann.nextdns.ui.components.ActionButton
import id.ridhozahrann.nextdns.ui.components.ActionButtonStyle
import id.ridhozahrann.nextdns.ui.components.GroupDivider
import id.ridhozahrann.nextdns.ui.components.GroupedListRow
import id.ridhozahrann.nextdns.ui.components.SkeletonList
import id.ridhozahrann.nextdns.ui.components.TonalGroup
import id.ridhozahrann.nextdns.ui.components.verticalLazyScrollbar
import id.ridhozahrann.nextdns.ui.state.AppUiState
import id.ridhozahrann.nextdns.ui.theme.NextDnsThemeTokens
import java.util.Locale

enum class ListRuleFilter {
    ALL,
    ACTIVE,
    PAUSED,
    CONFLICT,
}

enum class ListRuleSort {
    DEFAULT,
    NAME_ASC,
    NAME_DESC,
}

fun filterAndSortDomainRules(
    rules: List<DomainRule>,
    query: String,
    filter: ListRuleFilter,
    sort: ListRuleSort,
    listType: DomainListType,
    oppositeActiveLower: Set<String>,
): List<DomainRule> {
    val q = query.trim()
    val filtered = rules.filter { rule ->
        val matchesQuery = q.isEmpty() || rule.id.contains(q, ignoreCase = true)
        val matchesFilter = when (filter) {
            ListRuleFilter.ALL -> true
            ListRuleFilter.ACTIVE -> rule.active
            ListRuleFilter.PAUSED -> !rule.active
            ListRuleFilter.CONFLICT ->
                listType == DomainListType.DENYLIST &&
                    rule.active &&
                    rule.id.lowercase(Locale.ROOT) in oppositeActiveLower
        }
        matchesQuery && matchesFilter
    }
    return when (sort) {
        ListRuleSort.DEFAULT -> filtered
        ListRuleSort.NAME_ASC -> filtered.sortedBy { it.id.lowercase(Locale.ROOT) }
        ListRuleSort.NAME_DESC -> filtered.sortedByDescending { it.id.lowercase(Locale.ROOT) }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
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
    snackbarHost: @Composable () -> Unit = {},
    openRuleDomain: String? = null,
    onConsumeOpenRule: () -> Unit = {},
) {
    val strings = LocalStrings.current
    val isEnglish = strings.isEnglish
    val hasInitialLoadProblem = !state.hasLoadedProfileData && (state.isLoadingConfig || state.configError != null)
    val canEdit = state.activeProfile?.canEditSettings != false && !hasInitialLoadProblem

    val activeType = state.activeListType
    val activeListLabel = activeType.shortLabel(isEnglish)
    val addToListLabel = "${strings.addToTitlePrefix} $activeListLabel"
    var showAddDialog by remember(state.activeProfile?.id, activeType, canEdit) { mutableStateOf(false) }
    var packsExpanded by remember { mutableStateOf(false) }
    var activeFilter by rememberSaveable(activeType) { mutableStateOf(ListRuleFilter.ALL) }
    var activeSort by rememberSaveable { mutableStateOf(ListRuleSort.DEFAULT) }

    val allRules = if (activeType == DomainListType.DENYLIST) state.denylist else state.allowlist
    val oppositeRules = if (activeType == DomainListType.DENYLIST) state.allowlist else state.denylist
    val oppositeActiveLower = remember(oppositeRules) {
        oppositeRules.filter { it.active }.map { it.id.lowercase(Locale.ROOT) }.toSet()
    }
    val conflictCount = remember(allRules, activeType, oppositeActiveLower) {
        if (activeType != DomainListType.DENYLIST) {
            0
        } else {
            allRules.count { it.active && it.id.lowercase(Locale.ROOT) in oppositeActiveLower }
        }
    }
    val filteredRules = remember(allRules, state.listSearchQuery, activeFilter, activeSort, activeType, oppositeActiveLower) {
        filterAndSortDomainRules(
            rules = allRules,
            query = state.listSearchQuery,
            filter = activeFilter,
            sort = activeSort,
            listType = activeType,
            oppositeActiveLower = oppositeActiveLower,
        )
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

    var previousType by rememberSaveable { mutableStateOf(activeType) }
    LaunchedEffect(activeType) {
        if (activeType != previousType && openRuleDomain == null) {
            listState.scrollToItem(0)
        }
        previousType = activeType
    }

    LaunchedEffect(openRuleDomain, activeType, activeFilter, state.listSearchQuery, state.isLoadingLists, filteredRules) {
        if (openRuleDomain != null &&
            activeType == DomainListType.ALLOWLIST &&
            state.listSearchQuery == openRuleDomain &&
            !(state.isLoadingLists && allRules.isEmpty())
        ) {
            if (activeFilter != ListRuleFilter.ALL) {
                activeFilter = ListRuleFilter.ALL
            } else {
                val index = filteredRules.indexOfFirst { it.id.equals(openRuleDomain, ignoreCase = true) }
                // The controls and optional packs precede the rule rows.
                val ruleOffset = 1 + if (relevantPacks.isNotEmpty()) 1 else 0
                listState.scrollToItem(if (index >= 0) index + ruleOffset else 0)
                onConsumeOpenRule()
            }
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = snackbarHost,
        floatingActionButton = {
            if (canEdit) {
                ExtendedFloatingActionButton(
                    onClick = { showAddDialog = true },
                    text = { Text(addToListLabel, fontWeight = FontWeight.SemiBold) },
                    icon = { Icon(imageVector = Icons.Rounded.Add, contentDescription = null) },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.semantics { contentDescription = addToListLabel },
                )
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            Surface(
                color = MaterialTheme.colorScheme.background,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    val types = DomainListType.entries
                    SlidingListSegmentedControl(
                        types = types,
                        activeType = activeType,
                        isEnglish = isEnglish,
                        onSelectListType = onSelectListType,
                    )
                    Text(
                        text = if (activeType == DomainListType.DENYLIST) strings.denylistPurpose else strings.allowlistPurpose,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                }
            }

            if (listState.canScrollBackward) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            }

            PullToRefreshBox(
                isRefreshing = state.isLoadingLists && allRules.isNotEmpty(),
                onRefresh = onRefresh,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalLazyScrollbar(listState, draggable = true),
                    contentPadding = PaddingValues(horizontal = NextDnsThemeTokens.screenHorizontal, vertical = NextDnsThemeTokens.screenVertical),
                    verticalArrangement = Arrangement.Top,
                ) {
                    item(key = "lists_controls_header") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedTextField(
                                value = state.listSearchQuery,
                                onValueChange = onSearchChange,
                                label = {
                                    Text("${strings.searchDomainPlaceholderPrefix} $activeListLabel")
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
                                modifier = Modifier.fillMaxWidth(),
                            )

                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                val filterOptions = buildList {
                                    add(ListRuleFilter.ALL to strings.listFilterAll)
                                    add(ListRuleFilter.ACTIVE to strings.listFilterActive)
                                    add(ListRuleFilter.PAUSED to strings.listFilterPaused)
                                    if (conflictCount > 0) {
                                        add(ListRuleFilter.CONFLICT to "${strings.listFilterConflict} ($conflictCount)")
                                    }
                                }
                                filterOptions.forEach { (option, label) ->
                                    FilterChip(
                                        selected = activeFilter == option,
                                        onClick = { activeFilter = option },
                                        label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                    )
                                }

                                val sortLabel = when (activeSort) {
                                    ListRuleSort.DEFAULT -> strings.listSortDefault
                                    ListRuleSort.NAME_ASC -> strings.listSortAsc
                                    ListRuleSort.NAME_DESC -> strings.listSortDesc
                                }
                                var sortMenuExpanded by remember { mutableStateOf(false) }
                                Box {
                                    AssistChip(
                                        onClick = { sortMenuExpanded = true },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Rounded.SwapVert,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp),
                                            )
                                        },
                                        trailingIcon = {
                                            Icon(
                                                imageVector = Icons.Rounded.ArrowDropDown,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp),
                                            )
                                        },
                                        label = { Text("${strings.listSortLabel}: $sortLabel", maxLines = 1) },
                                    )
                                    DropdownMenu(
                                        expanded = sortMenuExpanded,
                                        onDismissRequest = { sortMenuExpanded = false },
                                    ) {
                                        val sortOptions = listOf(
                                            ListRuleSort.DEFAULT to strings.listSortDefault,
                                            ListRuleSort.NAME_ASC to strings.listSortAsc,
                                            ListRuleSort.NAME_DESC to strings.listSortDesc,
                                        )
                                        sortOptions.forEach { (option, label) ->
                                            DropdownMenuItem(
                                                text = { Text(label) },
                                                trailingIcon = if (option == activeSort) {
                                                    {
                                                        Icon(
                                                            imageVector = Icons.Rounded.Check,
                                                            contentDescription = null,
                                                        )
                                                    }
                                                } else {
                                                    null
                                                },
                                                onClick = {
                                                    activeSort = option
                                                    sortMenuExpanded = false
                                                },
                                            )
                                        }
                                    }
                                }
                            }
                        }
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

                    !state.hasLoadedProfileData && state.configError != null -> {
                        item(key = "lists_load_error") {
                            TonalGroup {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text(state.configError, style = MaterialTheme.typography.bodyMedium)
                                    FilledTonalButton(onClick = onRefresh) { Text(strings.retryAction) }
                                }
                            }
                        }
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
                                    val hasFilterOrSearch = state.listSearchQuery.isNotBlank() || activeFilter != ListRuleFilter.ALL
                                    Text(
                                        text = if (hasFilterOrSearch) {
                                            strings.noDomainMatch
                                        } else {
                                            "${strings.emptyListTitlePrefix} $activeListLabel"
                                        },
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Medium,
                                    )
                                    if (hasFilterOrSearch) {
                                        Text(
                                            text = strings.listNoMatchingRulesHint,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        ActionButton(
                                            text = strings.clearFiltersAction,
                                            onClick = {
                                                onSearchChange("")
                                                activeFilter = ListRuleFilter.ALL
                                            },
                                            style = ActionButtonStyle.TONAL,
                                        )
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
                            GroupedListRow(
                                index = idx,
                                count = filteredRules.size,
                                modifier = Modifier.animateItem(),
                            ) {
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
    }

    if (canEdit && showAddDialog) {
        AddDomainDialog(
            listType = activeType,
            oppositeActiveDomainsLower = oppositeActiveLower,
            guideExemptDomains = remember(state.yokoffingGuide) {
                ProfileHealthAuditor.guideExemptDomainSet(state.yokoffingGuide.denylistPacks)
            },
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
    val haptic = LocalHapticFeedback.current
    var menuExpanded by remember(rule.id) { mutableStateOf(false) }
    val status = when {
        !rule.active -> strings.pausedNotDeleted
        hasAllowlistConflict -> strings.listConflictBadge
        listType == DomainListType.DENYLIST -> strings.activeBlocked
        else -> strings.activeAllowed
    }
    val statusColor = if (hasAllowlistConflict) {
        NextDnsThemeTokens.semantic.warning
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier
                .weight(1f)
                .clickable(onClickLabel = strings.quickActionsDesc) { menuExpanded = true },
        ) {
            Text(
                text = rule.id,
                style = MaterialTheme.typography.bodyMedium,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Medium,
                color = if (rule.active) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = status,
                style = MaterialTheme.typography.labelMedium,
                color = statusColor,
            )
        }
        Switch(
            checked = rule.active,
            enabled = canEdit,
            onCheckedChange = { next ->
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onToggleActive(next)
            },
            modifier = Modifier.semantics {
                contentDescription = String.format(Locale.ROOT, strings.domainRuleSwitchFormat, rule.id)
                stateDescription = status
            },
        )
        Box {
            IconButton(onClick = { menuExpanded = true }) {
                Icon(
                    imageVector = Icons.Rounded.MoreVert,
                    contentDescription = strings.quickActionsDesc,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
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
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onDelete()
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun AddDomainDialog(
    listType: DomainListType,
    oppositeActiveDomainsLower: Set<String>,
    guideExemptDomains: Set<String> = emptySet(),
    strings: AppStrings,
    onDismiss: () -> Unit,
    onAdd: (rawDomain: String, onError: (String) -> Unit, onSuccess: () -> Unit) -> Unit,
    onCloseAfterSuccess: () -> Unit,
) {
    val isEnglish = strings.isEnglish
    val haptic = LocalHapticFeedback.current
    var rawInput by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isSubmitting by remember { mutableStateOf(false) }
    var confirmText by remember { mutableStateOf("") }
    var bulkUnderstand by remember { mutableStateOf(false) }

    val parsedBulk = remember(rawInput) { parseBulkDomains(rawInput) }
    val isBulkMode = parsedBulk.size > 1
    val safetyByDomain = remember(parsedBulk, listType, oppositeActiveDomainsLower, guideExemptDomains) {
        parsedBulk.associateWith { domain ->
            ProfileHealthAuditor.analyzeDomainInput(domain, listType, oppositeActiveDomainsLower, guideExemptDomains)
        }
    }
    val safetyHint = if (isBulkMode) null else safetyByDomain.values.firstOrNull()
    val bulkHardBlocked = parsedBulk.filter {
        safetyByDomain[it]?.level == DomainSafetyLevel.HARD_BLOCK
    }
    val bulkCritical = parsedBulk.filter {
        safetyByDomain[it]?.level == DomainSafetyLevel.CRITICAL
    }
    val bulkSafeCount = parsedBulk.size - bulkCritical.size - bulkHardBlocked.size
    val singleNormalized = parsedBulk.firstOrNull().orEmpty()
    val singleNeedsConfirm = !isBulkMode && safetyHint?.level == DomainSafetyLevel.CRITICAL
    val singleHardBlocked = !isBulkMode && safetyHint?.level == DomainSafetyLevel.HARD_BLOCK
    val confirmMatches = confirmText.trim().equals(singleNormalized, ignoreCase = true)
    val inputError = errorMessage ?: strings.domainInputRequired.takeIf {
        rawInput.isNotBlank() && parsedBulk.isEmpty()
    }

    fun submitDomains(domainsToSubmit: List<String>) {
        val allowBareTld = (listType == DomainListType.DENYLIST)
        val clientError = domainsToSubmit.firstNotNullOfOrNull { domain ->
            validateDomain(
                input = domain,
                isEnglish = isEnglish,
                allowBareTld = allowBareTld,
            )?.let { "$domain: $it" }
        }
        if (clientError != null) {
            errorMessage = clientError
        } else {
            isSubmitting = true
            onAdd(
                domainsToSubmit.joinToString("\n"),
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
    }

    AlertDialog(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        title = { Text("${strings.addToTitlePrefix} ${listType.shortLabel(isEnglish)}") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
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
                        confirmText = ""
                        bulkUnderstand = false
                    },
                    enabled = !isSubmitting,
                    label = { Text(strings.domainFieldLabel) },
                    placeholder = { Text(strings.domainFieldPlaceholder) },
                    isError = inputError != null,
                    supportingText = { Text(inputError ?: strings.bulkAddHint) },
                    keyboardOptions = KeyboardOptions(autoCorrectEnabled = false),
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
                    if (bulkCritical.isNotEmpty() || bulkHardBlocked.isNotEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.5f),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.Top,
                                ) {
                                    val semantic = NextDnsThemeTokens.semantic
                                    Icon(
                                        imageVector = Icons.Rounded.WarningAmber,
                                        contentDescription = null,
                                        tint = semantic.warning,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    val cappedNames = { domains: List<String>, prefix: String ->
                                        if (domains.isEmpty()) {
                                            ""
                                        } else {
                                            prefix + domains.take(3).joinToString(", ") +
                                                if (domains.size > 3) " +${domains.size - 3} more" else ""
                                        }
                                    }
                                    Text(
                                        text = String.format(
                                            Locale.ROOT,
                                            strings.bulkSafetySummaryFormat,
                                            bulkSafeCount,
                                            bulkCritical.size,
                                            bulkHardBlocked.size,
                                        ) + cappedNames(bulkCritical, " — ") + cappedNames(bulkHardBlocked, " · "),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        fontWeight = FontWeight.Medium,
                                    )
                                }
                                if (bulkCritical.isNotEmpty()) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable(enabled = !isSubmitting) { bulkUnderstand = !bulkUnderstand }
                                            .padding(vertical = 2.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Checkbox(
                                            checked = bulkUnderstand,
                                            onCheckedChange = null,
                                        )
                                        Text(
                                            text = strings.bulkUnderstandRisksLabel,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                    }
                                }
                            }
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
                    if (singleNeedsConfirm) {
                        OutlinedTextField(
                            value = confirmText,
                            onValueChange = { confirmText = it },
                            enabled = !isSubmitting,
                            label = { Text(strings.typeToConfirmLabel) },
                            placeholder = {
                                Text(
                                    String.format(
                                        Locale.ROOT,
                                        strings.typeDomainToConfirmFormat,
                                        singleNormalized,
                                    )
                                )
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        },
        confirmButton = {
            val canSubmit = when {
                isSubmitting || parsedBulk.isEmpty() -> false
                singleHardBlocked -> false
                singleNeedsConfirm -> confirmMatches
                isBulkMode && bulkHardBlocked.isNotEmpty() -> bulkSafeCount > 0
                isBulkMode && bulkCritical.isNotEmpty() -> bulkUnderstand
                else -> true
            }
            ActionButton(
                text = when {
                    isSubmitting -> strings.savingChanges
                    singleHardBlocked -> strings.domainNotAllowedAction
                    isBulkMode && bulkHardBlocked.isNotEmpty() -> strings.addSafeOnlyAction
                    isBulkMode && bulkCritical.isNotEmpty() -> strings.addAllAction
                    singleNeedsConfirm -> strings.blockAnywayAction
                    isBulkMode -> strings.addMultipleDomainsAction
                    listType == DomainListType.DENYLIST -> strings.blockDomainAction
                    else -> strings.allowDomainAction
                },
                enabled = canSubmit,
                loading = isSubmitting,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    when {
                        isBulkMode && bulkHardBlocked.isNotEmpty() -> submitDomains(
                            parsedBulk.filter {
                                safetyByDomain[it]?.level != DomainSafetyLevel.HARD_BLOCK &&
                                    safetyByDomain[it]?.level != DomainSafetyLevel.CRITICAL
                            }
                        )
                        isBulkMode && bulkCritical.isNotEmpty() -> submitDomains(
                            parsedBulk.filter {
                                safetyByDomain[it]?.level != DomainSafetyLevel.HARD_BLOCK
                            }
                        )
                        else -> submitDomains(parsedBulk)
                    }
                },
            )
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

@Composable
private fun SlidingListSegmentedControl(
    types: List<DomainListType>,
    activeType: DomainListType,
    isEnglish: Boolean,
    onSelectListType: (DomainListType) -> Unit,
) {
    val isAmoled = NextDnsThemeTokens.isAmoled
    val selectedIndex = types.indexOf(activeType).coerceAtLeast(0)
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(
            width = 0.75.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(
                alpha = if (isAmoled) 0.5f else 0.3f,
            ),
        ),
        tonalElevation = 0.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp)
                .height(40.dp),
        ) {
            val segmentWidth = maxWidth / types.size
            val indicatorOffset by animateDpAsState(
                targetValue = segmentWidth * selectedIndex,
                animationSpec = spring(
                    stiffness = Spring.StiffnessMediumLow,
                    dampingRatio = Spring.DampingRatioNoBouncy,
                ),
                label = "listsSegmentOffset",
            )
            Box(
                modifier = Modifier
                    .offset(x = indicatorOffset)
                    .width(segmentWidth)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(999.dp))
                    .background(
                        if (isAmoled) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.secondaryContainer
                        },
                    ),
            )
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .selectableGroup(),
            ) {
                types.forEach { type ->
                    val selected = activeType == type
                    val textColor = when {
                        selected && isAmoled -> MaterialTheme.colorScheme.onPrimary
                        selected -> MaterialTheme.colorScheme.onSecondaryContainer
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(999.dp))
                            .selectable(
                                selected = selected,
                                role = Role.Tab,
                                onClick = { onSelectListType(type) },
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = type.shortLabel(isEnglish),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            color = textColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}
