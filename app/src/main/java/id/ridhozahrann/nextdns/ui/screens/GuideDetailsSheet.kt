package id.ridhozahrann.nextdns.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.ridhozahrann.nextdns.core.i18n.AppStrings
import id.ridhozahrann.nextdns.core.util.formatLocationLabel
import id.ridhozahrann.nextdns.core.util.formatRelativeSyncTime
import id.ridhozahrann.nextdns.core.util.formatRetentionLabel
import id.ridhozahrann.nextdns.data.guide.GuideReferenceRepo
import id.ridhozahrann.nextdns.data.guide.YokoffingDomainPack
import id.ridhozahrann.nextdns.data.guide.YokoffingTier
import id.ridhozahrann.nextdns.data.model.DomainListType
import id.ridhozahrann.nextdns.ui.components.DomainPackRow
import id.ridhozahrann.nextdns.ui.components.GroupDivider
import id.ridhozahrann.nextdns.ui.components.RegionalBlocklistSection
import id.ridhozahrann.nextdns.ui.components.SectionHeader
import id.ridhozahrann.nextdns.ui.components.TonalGroup
import id.ridhozahrann.nextdns.ui.components.verticalLazyScrollbar
import id.ridhozahrann.nextdns.ui.state.AppUiState
import id.ridhozahrann.nextdns.ui.theme.NextDnsThemeTokens
import java.util.Locale

private enum class GuideDetailsFilter {
    ALL,
    DIFFERS,
    LISTS,
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun GuideDetailsSheet(
    state: AppUiState,
    tier: YokoffingTier,
    evaluation: GuideEvaluationSummary,
    strings: AppStrings,
    onToggleSectionBoolean: (String, String, Boolean, String?) -> Unit,
    onToggleBlocklist: (String, Boolean, String) -> Unit,
    onApplyBlocklistTier: (YokoffingTier) -> Unit,
    onUpdateLogLocation: (String) -> Unit,
    onUpdateLogRetention: (Int) -> Unit,
    onToggleParentalCategory: (String, Boolean, String) -> Unit,
    onApplyTldPack: (List<String>, Boolean) -> Unit,
    onToggleTld: (String, Boolean) -> Unit,
    onApplyDomainPack: (YokoffingDomainPack, Boolean) -> Unit,
    onToggleSinglePackDomain: (DomainListType, String, Boolean) -> Unit,
    onCopyDomain: (String) -> Unit,
    onSyncGuide: () -> Unit,
    onSelectGuideRepo: (GuideReferenceRepo) -> Unit = {},
    onOpenRollback: () -> Unit = {},
    onSelectRegionalBlocklistCode: (String?) -> Unit = {},
    onOpenCleanGuideExtras: () -> Unit = {},
    onDismiss: () -> Unit,
) {
    val isEnglish = strings.isEnglish
    val canEdit = state.activeProfile?.canEditSettings != false
    val semantic = NextDnsThemeTokens.semantic
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false)
    val listState = rememberLazyListState()
    LaunchedEffect(Unit) {
        sheetState.expand()
    }
    var filter by remember { mutableStateOf(GuideDetailsFilter.ALL) }
    var searchQuery by remember { mutableStateOf("") }

    val visibleToggles = remember(
        evaluation.evaluatedToggles,
        state.catalog,
        state.isAdvancedMode,
        state.showBetaFeatures,
    ) {
        evaluation.evaluatedToggles.filter { eval ->
            val keys = buildList {
                eval.resolvedKey?.let(::add)
                eval.item.apiKey?.let(::add)
                addAll(eval.item.candidateApiKeys)
            }
            val metadata = keys.firstNotNullOfOrNull { key ->
                state.catalog.features.firstOrNull { it.key == key }
            }
            metadata == null || metadata.isVisibleInCurrentMode(
                isAdvancedMode = state.isAdvancedMode,
                betaEnabled = state.showBetaFeatures,
            )
        }
    }

    val filteredToggles = remember(visibleToggles, filter, searchQuery) {
        val query = searchQuery.trim()
        val matching = if (query.isEmpty()) {
            visibleToggles
        } else {
            visibleToggles.filter { eval ->
                eval.item.title.contains(query, ignoreCase = true) ||
                    eval.item.heading.contains(query, ignoreCase = true) ||
                    eval.item.localizedRationale(isEnglish).contains(query, ignoreCase = true)
            }
        }
        when (filter) {
            GuideDetailsFilter.ALL -> matching
            GuideDetailsFilter.DIFFERS -> matching.filter {
                it.isSupportedByApi && !it.isMatched
            }
            GuideDetailsFilter.LISTS -> emptyList()
        }
    }
    val visibleNotMatchedCount = remember(visibleToggles, evaluation) {
        visibleToggles.count { it.isSupportedByApi && !it.isMatched } +
            (evaluation.notMatchedItemCount - evaluation.toggleDiffCount).coerceAtLeast(0)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        modifier = Modifier.statusBarsPadding(),
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxWidth()
                .verticalLazyScrollbar(listState),
            contentPadding = PaddingValues(
                start = NextDnsThemeTokens.screenHorizontal,
                end = NextDnsThemeTokens.screenHorizontal,
                bottom = NextDnsThemeTokens.sheetBottom,
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                val relativeSync = formatRelativeSyncTime(
                    epochMillis = state.yokoffingGuide.lastSyncedAtMillis,
                    isEnglish = isEnglish,
                )
                val etagShort = state.yokoffingGuide.etag
                    ?.removePrefix("W/")
                    ?.trim('"')
                    ?.take(7)
                    ?.takeIf { it.isNotBlank() }
                val metaSuffix = if (etagShort != null) " · #$etagShort" else ""
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = "${state.selectedGuideRepo.displayName} (${tier.localizedLabel(isEnglish, state.selectedGuideRepo)})",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = state.selectedGuideRepo.repoSlug,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = "${state.yokoffingGuide.source.localizedLabel(isEnglish)} · $relativeSync$metaSuffix",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            if (state.profileSnapshots.isNotEmpty()) {
                                IconButton(
                                    onClick = onOpenRollback,
                                    enabled = !state.isApplyingGuidePreset,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.History,
                                        contentDescription = strings.rollbackHistoryTitle,
                                    )
                                }
                            }
                            FilledTonalIconButton(onClick = onSyncGuide, enabled = !state.isSyncingGuide) {
                                if (state.isSyncingGuide) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.Sync,
                                        contentDescription = strings.refresh,
                                    )
                                }
                            }
                        }
                    }

                    val repos = GuideReferenceRepo.entries
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        repos.forEachIndexed { idx, repo ->
                            SegmentedButton(
                                shape = SegmentedButtonDefaults.itemShape(idx, repos.size),
                                selected = repo == state.selectedGuideRepo,
                                onClick = { onSelectGuideRepo(repo) },
                                icon = {},
                                label = {
                                    Text(
                                        text = repo.displayName,
                                        style = MaterialTheme.typography.labelMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                },
                            )
                        }
                    }
                }
            }

            item {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    FilterChip(
                        selected = filter == GuideDetailsFilter.ALL,
                        onClick = { filter = GuideDetailsFilter.ALL },
                        label = { Text(strings.guideDetailsFilterAll) },
                    )
                    FilterChip(
                        selected = filter == GuideDetailsFilter.DIFFERS,
                        onClick = { filter = GuideDetailsFilter.DIFFERS },
                        label = { Text("${strings.guideDetailsFilterDiff} ($visibleNotMatchedCount)") },
                    )
                    FilterChip(
                        selected = filter == GuideDetailsFilter.LISTS,
                        onClick = { filter = GuideDetailsFilter.LISTS },
                        label = { Text(strings.guideDetailsFilterLists) },
                    )
                }
            }

            if (filter != GuideDetailsFilter.LISTS) {
                item {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text(strings.guideDetailsSearchPlaceholder) },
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
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            if (filter != GuideDetailsFilter.LISTS) {
                if (filter == GuideDetailsFilter.DIFFERS && visibleNotMatchedCount == 0) {
                    item {
                        TonalGroup {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = semantic.success,
                                    modifier = Modifier.size(20.dp),
                                )
                                Text(
                                    text = strings.profileAlreadyMatches,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }
                if (filteredToggles.isNotEmpty()) {
                    item(key = "guide_toggles_group") {
                        TonalGroup {
                            filteredToggles.forEachIndexed { idx, eval ->
                                GuideToggleCard(
                                    eval = eval,
                                    isEnglish = isEnglish,
                                    canEdit = canEdit,
                                    strings = strings,
                                    onToggleSectionBoolean = onToggleSectionBoolean,
                                )
                                if (idx < filteredToggles.lastIndex) {
                                    GroupDivider()
                                }
                            }
                        }
                    }
                } else if (searchQuery.isNotBlank() && !(filter == GuideDetailsFilter.DIFFERS && visibleNotMatchedCount == 0)) {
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

            if (filter != GuideDetailsFilter.DIFFERS || !evaluation.isBlocklistMatched) {
                item {
                    var blocklistsExpanded by remember(tier) { mutableStateOf(false) }
                    val catalogById = remember(state.catalog.blocklists) {
                        state.catalog.blocklists.associateBy { it.id }
                    }
                    SectionHeader(
                        title = strings.blocklistsHeader,
                        subtitle = strings.blocklistTapToInspectHint,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    TonalGroup {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { blocklistsExpanded = !blocklistsExpanded }
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text(
                                        text = evaluation.blocklistPlan.recommendedBlocklistIds.joinToString(" + "),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Medium,
                                        modifier = Modifier.weight(1f, fill = false),
                                    )
                                    Icon(
                                        imageVector = if (blocklistsExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                                Text(
                                    text = evaluation.blocklistPlan.localizedRationale(isEnglish),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                if (!evaluation.isBlocklistMatched) {
                                    if (evaluation.missingBlocklists.isNotEmpty()) {
                                        val missingNames = evaluation.missingBlocklists.joinToString(", ") { id ->
                                            catalogById[id]?.localizedName(isEnglish) ?: id
                                        }
                                        Text(
                                            text = "${strings.blocklistMissingPrefix}: $missingNames",
                                            style = MaterialTheme.typography.labelSmall,
                                            lineHeight = 16.sp,
                                            color = semantic.warning,
                                        )
                                    }
                                    if (evaluation.extraManagedBlocklists.isNotEmpty()) {
                                        val extraNames = evaluation.extraManagedBlocklists.joinToString(", ") { id ->
                                            catalogById[id]?.localizedName(isEnglish) ?: id
                                        }
                                        Text(
                                            text = "${strings.blocklistExtraPrefix}: $extraNames",
                                            style = MaterialTheme.typography.labelSmall,
                                            lineHeight = 16.sp,
                                            color = semantic.warning,
                                        )
                                    }
                                }
                            }
                            FilledTonalButton(
                                onClick = { onApplyBlocklistTier(tier) },
                                enabled = canEdit && !evaluation.isBlocklistMatched && !state.isApplyingGuidePreset,
                            ) {
                                Text(
                                    if (evaluation.isBlocklistMatched) strings.matchedStatus else strings.apply,
                                )
                            }
                        }

                        AnimatedVisibility(visible = blocklistsExpanded) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                evaluation.blocklistPlan.recommendedBlocklistIds.forEach { blId ->
                                    GroupDivider()
                                    val opt = catalogById[blId]
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 12.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Text(
                                            text = opt?.localizedName(isEnglish) ?: blId,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                        val scopeText = opt?.localizedScope(isEnglish)
                                        if (!scopeText.isNullOrBlank()) {
                                            Text(
                                                text = "${strings.blocklistScopeLabel}: $scopeText",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        val impactText = opt?.localizedImpact(isEnglish)
                                        if (!impactText.isNullOrBlank()) {
                                            Text(
                                                text = impactText,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        if (opt != null && opt.sampleDomains.isNotEmpty()) {
                                            Text(
                                                text = strings.blocklistSampleDomainsLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                            FlowRow(
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                            ) {
                                                opt.sampleDomains.forEach { sample ->
                                                    Surface(
                                                        shape = RoundedCornerShape(8.dp),
                                                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                                    ) {
                                                        Text(
                                                            text = sample,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            fontFamily = FontFamily.Monospace,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                        val srcUrl = opt?.sourceUrl
                                        if (!srcUrl.isNullOrBlank()) {
                                            TextButton(
                                                onClick = {
                                                    runCatching {
                                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(srcUrl)))
                                                    }
                                                },
                                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(15.dp),
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(strings.blocklistOpenSource, style = MaterialTheme.typography.labelMedium)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (filter != GuideDetailsFilter.DIFFERS) {
                            GroupDivider()
                            RegionalBlocklistSection(
                                regionalOverrideCode = state.regionalBlocklistCode,
                                activeBlocklistIds = state.privacy.activeBlocklistIds,
                                guideNote = evaluation.blocklistPlan.localizedRegionalNote(isEnglish),
                                canEdit = canEdit,
                                strings = strings,
                                onSelectRegionCode = onSelectRegionalBlocklistCode,
                                onToggleBlocklist = onToggleBlocklist,
                            )
                        }
                    }
                }
            }

            val targetLoc = state.yokoffingGuide.recommendedLogLocation
            if (!targetLoc.isNullOrBlank() && (filter != GuideDetailsFilter.DIFFERS || !evaluation.isLogLocationMatched)) {
                item {
                    SectionHeader(title = strings.logLocationHeader)
                    Spacer(modifier = Modifier.height(6.dp))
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
                                    text = formatLocationLabel(targetLoc, isEnglish),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                )
                                Text(
                                    text = formatLocationLabel(state.settings.logLocation, isEnglish),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            FilledTonalButton(
                                onClick = { onUpdateLogLocation(targetLoc) },
                                enabled = canEdit && !evaluation.isLogLocationMatched,
                            ) {
                                Text(
                                    if (evaluation.isLogLocationMatched) strings.matchedStatus else strings.apply,
                                )
                            }
                        }
                    }
                }
            }

            val targetRet = state.yokoffingGuide.recommendedLogRetention
            if (targetRet != null && (filter != GuideDetailsFilter.DIFFERS || !evaluation.isLogRetentionMatched)) {
                item {
                    SectionHeader(title = strings.logRetentionHeader)
                    Spacer(modifier = Modifier.height(6.dp))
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
                                    text = formatRetentionLabel(targetRet, isEnglish),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                )
                                Text(
                                    text = formatRetentionLabel(state.settings.logRetention, isEnglish),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            FilledTonalButton(
                                onClick = { onUpdateLogRetention(targetRet) },
                                enabled = canEdit && !evaluation.isLogRetentionMatched,
                            ) {
                                Text(
                                    if (evaluation.isLogRetentionMatched) strings.matchedStatus else strings.apply,
                                )
                            }
                        }
                    }
                }
            }

            val recCats = state.yokoffingGuide.parentalCategoriesFor(tier)
            val displayCats = (recCats + evaluation.extraManagedParentalCategories).distinct()
            if (displayCats.isNotEmpty() && (filter != GuideDetailsFilter.DIFFERS || !evaluation.isParentalCategoriesMatched)) {
                item {
                    val catLookup = remember(state.catalog) {
                        state.catalog.parentalCategories.associateBy { it.id }
                    }
                    SectionHeader(title = strings.parentalCategoriesHeader)
                    Spacer(modifier = Modifier.height(6.dp))
                    TonalGroup {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            if (evaluation.extraManagedParentalCategories.isNotEmpty()) {
                                val extraLabels = evaluation.extraManagedParentalCategories.map { catId ->
                                    catLookup[catId]?.localizedName(isEnglish)
                                        ?: catId.replace('-', ' ').replaceFirstChar { it.uppercase(Locale.ROOT) }
                                }
                                Text(
                                    text = "${strings.parentalExtraHintPrefix}: ${extraLabels.joinToString(", ")}",
                                    style = MaterialTheme.typography.labelSmall,
                                    lineHeight = 16.sp,
                                    color = semantic.warning,
                                )
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                displayCats.forEach { catId ->
                                    val isActive = state.parentalControl.categories[catId] == true
                                    val label = catLookup[catId]?.localizedName(isEnglish)
                                        ?: catId.replace('-', ' ').replaceFirstChar { it.uppercase(Locale.ROOT) }
                                    FilterChip(
                                        selected = isActive,
                                        enabled = canEdit,
                                        onClick = { onToggleParentalCategory(catId, !isActive, label) },
                                        label = { Text(label) },
                                    )
                                }
                            }
                        }
                    }
                }
            }

            val recTlds = state.yokoffingGuide.recommendedTlds
            if (recTlds.isNotEmpty() && (filter != GuideDetailsFilter.DIFFERS || !evaluation.isRequiredTldPackMatched)) {
                item {
                    val blockedSet = state.security.normalizedTldSet()
                    val activeCount = recTlds.count { it in blockedSet }
                    val tldHint = if (evaluation.requiresTldPack) {
                        strings.tldPackStrictSubtitleSuffix
                    } else {
                        strings.tldPackSubtitleSuffix
                    }
                    SectionHeader(
                        title = "${strings.tldPackTitlePrefix} (${recTlds.size})",
                        subtitle = "$activeCount/${recTlds.size} · $tldHint",
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    TonalGroup {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilledTonalButton(
                                    onClick = { onApplyTldPack(recTlds, true) },
                                    enabled = canEdit && activeCount < recTlds.size && !state.isApplyingGuidePreset,
                                ) {
                                    Text(strings.blockAll)
                                }
                                TextButton(
                                    onClick = { onApplyTldPack(recTlds, false) },
                                    enabled = canEdit && activeCount > 0 && !state.isApplyingGuidePreset,
                                ) {
                                    Text(strings.unblockAll)
                                }
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                recTlds.forEach { tld ->
                                    val isBlocked = tld in blockedSet
                                    FilterChip(
                                        selected = isBlocked,
                                        enabled = canEdit,
                                        onClick = { onToggleTld(tld, !isBlocked) },
                                        label = {
                                            Text(
                                                text = ".$tld",
                                                fontFamily = FontFamily.Monospace,
                                            )
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (!evaluation.isGuideExtrasMatched) {
                item {
                    SectionHeader(
                        title = strings.guideExtrasNotMatchedTitle,
                        subtitle = strings.guideExtrasNotMatchedSubtitle,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    TonalGroup {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                if (evaluation.extraGuideNativeIds.isNotEmpty()) {
                                    Text(
                                        text = "${strings.applyDialogNativeTrackerUnit}: ${evaluation.extraGuideNativeIds.joinToString(", ")}",
                                        style = MaterialTheme.typography.bodySmall,
                                        lineHeight = 18.sp,
                                        color = semantic.warning,
                                    )
                                }
                                if (evaluation.extraGuideParentalServiceIds.isNotEmpty()) {
                                    Text(
                                        text = "${strings.applyDialogParentalServiceUnit}: ${evaluation.extraGuideParentalServiceIds.joinToString(", ")}",
                                        style = MaterialTheme.typography.bodySmall,
                                        lineHeight = 18.sp,
                                        color = semantic.warning,
                                    )
                                }
                            }
                            FilledTonalButton(
                                onClick = onOpenCleanGuideExtras,
                                enabled = canEdit && !state.isApplyingGuidePreset,
                            ) {
                                Text(strings.guideExtrasCleanAction)
                            }
                        }
                    }
                }
            }

            if (filter != GuideDetailsFilter.DIFFERS) {
                if (state.yokoffingGuide.denylistPacks.isNotEmpty()) {
                    item {
                        val activeDeny = state.denylist.filter { it.active }.map { it.id.lowercase(Locale.ROOT) }.toSet()
                        SectionHeader(
                            title = strings.quickPacksHeader,
                            subtitle = strings.quickPacksSubtitle,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        TonalGroup {
                            state.yokoffingGuide.denylistPacks.forEachIndexed { idx, pack ->
                                DomainPackRow(
                                    pack = pack,
                                    activeDomainSet = activeDeny,
                                    enabled = canEdit,
                                    onTogglePack = { onApplyDomainPack(pack, it) },
                                    onToggleSingleDomain = { domain, enable ->
                                        onToggleSinglePackDomain(pack.listType, domain, enable)
                                    },
                                    onCopyDomain = onCopyDomain,
                                )
                                if (idx < state.yokoffingGuide.denylistPacks.lastIndex) {
                                    GroupDivider()
                                }
                            }
                        }
                    }
                }

                if (state.yokoffingGuide.allowlistPacks.isNotEmpty()) {
                    item {
                        val activeAllow = state.allowlist.filter { it.active }.map { it.id.lowercase(Locale.ROOT) }.toSet()
                        SectionHeader(
                            title = strings.troubleshootingPacksHeader,
                            subtitle = strings.troubleshootingPacksSubtitle,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        TonalGroup {
                            state.yokoffingGuide.allowlistPacks.forEachIndexed { idx, pack ->
                                DomainPackRow(
                                    pack = pack,
                                    activeDomainSet = activeAllow,
                                    enabled = canEdit,
                                    onTogglePack = { onApplyDomainPack(pack, it) },
                                    onToggleSingleDomain = { domain, enable ->
                                        onToggleSinglePackDomain(pack.listType, domain, enable)
                                    },
                                    onCopyDomain = onCopyDomain,
                                )
                                if (idx < state.yokoffingGuide.allowlistPacks.lastIndex) {
                                    GroupDivider()
                                }
                            }
                        }
                    }
                }
            }

            item {
                TextButton(
                    onClick = {
                        runCatching {
                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(state.yokoffingGuide.repoUrl))
                            context.startActivity(intent)
                        }
                    },
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("${strings.openGitHubRepo} (${state.selectedGuideRepo.repoSlug})")
                }
            }
        }
    }
}

@Composable
private fun GuideToggleCard(
    eval: EvaluatedToggle,
    isEnglish: Boolean,
    canEdit: Boolean,
    strings: AppStrings,
    onToggleSectionBoolean: (String, String, Boolean, String?) -> Unit,
) {
    val semantic = NextDnsThemeTokens.semantic
    var expanded by remember(eval.item.id) { mutableStateOf(false) }
    var isRationaleTruncated by remember(eval.item.id) { mutableStateOf(false) }
    val crossNote = eval.item.localizedCrossGuideNote(isEnglish)
    val canExpand = !crossNote.isNullOrBlank() || isRationaleTruncated

    val (badgeColor, statusText) = when {
        !eval.isSupportedByApi -> MaterialTheme.colorScheme.onSurfaceVariant to strings.manualOnWebStatus
        eval.isMatched -> semantic.success to strings.matchedStatus
        else -> semantic.warning to "${strings.suggestionPrefix}: ${
            if (eval.targetValue) strings.enable else strings.disable
        }"
    }
    val badgeBg = when {
        !eval.isSupportedByApi -> MaterialTheme.colorScheme.surfaceContainerHigh
        else -> badgeColor.copy(alpha = 0.14f)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = canExpand) { expanded = !expanded }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = eval.item.title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f, fill = false),
                )
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = badgeBg,
                ) {
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.labelSmall,
                        color = badgeColor,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
            }
            Text(
                text = eval.item.localizedRationale(isEnglish),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = if (expanded) Int.MAX_VALUE else 2,
                overflow = TextOverflow.Ellipsis,
                onTextLayout = { result ->
                    if (!expanded) {
                        isRationaleTruncated = result.hasVisualOverflow
                    }
                },
            )
            AnimatedVisibility(visible = expanded && !crossNote.isNullOrBlank()) {
                if (!crossNote.isNullOrBlank()) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 2.dp),
                    ) {
                        Text(
                            text = crossNote,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        )
                    }
                }
            }
            if (canExpand) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = if (expanded) strings.guideNotesCollapseHint else strings.guideNotesExpandHint,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Medium,
                    )
                    Icon(
                        imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
        if (eval.resolvedKey != null && eval.currentValue != null) {
            Switch(
                checked = eval.currentValue,
                enabled = canEdit,
                onCheckedChange = { next ->
                    onToggleSectionBoolean(
                        eval.item.section,
                        eval.resolvedKey,
                        next,
                        eval.item.title,
                    )
                },
            )
        }
    }
}
