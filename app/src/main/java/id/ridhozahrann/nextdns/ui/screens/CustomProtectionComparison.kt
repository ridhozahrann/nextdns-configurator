package id.ridhozahrann.nextdns.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import id.ridhozahrann.nextdns.core.i18n.AppStrings
import id.ridhozahrann.nextdns.core.i18n.LocalStrings
import id.ridhozahrann.nextdns.core.util.formatRetentionLabel
import id.ridhozahrann.nextdns.data.guide.GuideReferenceRepo
import id.ridhozahrann.nextdns.data.guide.YokoffingGuideData
import id.ridhozahrann.nextdns.data.guide.YokoffingTier
import id.ridhozahrann.nextdns.ui.components.ProtectionReferences
import id.ridhozahrann.nextdns.ui.components.TonalGroup
import id.ridhozahrann.nextdns.ui.state.AppUiState
import kotlinx.coroutines.CancellationException

internal data class CustomComparisonRow(
    val title: String,
    val values: List<String>,
    val differs: Boolean,
    val impact: String? = null,
)

private fun <T> comparisonRow(
    title: String,
    current: T?,
    yokoffing: T?,
    khanh: T?,
    strings: AppStrings,
    format: (T) -> String,
    impact: String? = null,
): CustomComparisonRow {
    val targets = listOfNotNull(yokoffing, khanh)
    return CustomComparisonRow(
        title = title,
        values = listOf(
            current?.let(format) ?: strings.customCompareUnavailable,
            yokoffing?.let(format) ?: strings.customCompareNotSpecified,
            khanh?.let(format) ?: strings.customCompareNotSpecified,
        ),
        differs = (current != null && targets.any { it != current }) || targets.distinct().size > 1,
        impact = impact,
    )
}

internal fun compareCustomProtection(
    state: AppUiState,
    guides: Map<GuideReferenceRepo, YokoffingGuideData>,
    strings: AppStrings,
): List<CustomComparisonRow> {
    val tier = YokoffingTier.SET_AND_FORGET
    val yokoffing = guides[GuideReferenceRepo.YOKOFFING]
    val khanh = guides[GuideReferenceRepo.KHANH]
    fun toggles(guide: YokoffingGuideData?): Map<Pair<String, String>, EvaluatedToggle> =
        guide?.let { evaluateGuideProfile(state, tier, it) }?.evaluatedToggles.orEmpty()
            .mapNotNull { item -> item.resolvedKey?.let { key -> (item.item.section to key) to item } }
            .toMap()

    val yokoffingToggles = toggles(yokoffing)
    val khanhToggles = toggles(khanh)
    fun listValue(ids: Set<String>): String =
        ids.sorted().joinToString("\n").ifEmpty { strings.noneLabel }

    return buildList {
        add(comparisonRow(
            title = strings.blocklistsHeader,
            current = state.privacy.activeBlocklistIds,
            yokoffing = yokoffing?.blocklistPlanFor(tier)?.recommendedBlocklistIds?.toSet(),
            khanh = khanh?.blocklistPlanFor(tier)?.recommendedBlocklistIds?.toSet(),
            strings = strings,
            format = { ids -> listValue(ids.map { YokoffingGuideData.formatShortBlocklistName(it) }.toSet()) },
        ))
        (yokoffingToggles.keys + khanhToggles.keys).forEach { (section, key) ->
            val left = yokoffingToggles[section to key]
            val right = khanhToggles[section to key]
            val item = (left ?: checkNotNull(right)).item
            val metadata = state.catalog.findFeature(section, key)
            val current = when (section) {
                "security" -> state.security.boolToggles[key]
                "privacy" -> state.privacy.boolToggles[key]
                "parentalControl" -> state.parentalControl.boolToggles[key]
                "settings" -> state.settings.boolToggles[key]
                else -> null
            }
            add(comparisonRow(
                title = metadata?.localizedTitle(strings.isEnglish) ?: item.title,
                current = current,
                yokoffing = left?.targetValue,
                khanh = right?.targetValue,
                strings = strings,
                format = { if (it) strings.customCompareOn else strings.customCompareOff },
                impact = metadata?.localizedImpact(strings.isEnglish)?.takeIf(String::isNotBlank)
                    ?: item.localizedRationale(strings.isEnglish).takeIf(String::isNotBlank),
            ))
        }
        add(comparisonRow(
            strings.logRetentionHeader,
            state.settings.logRetention,
            yokoffing?.recommendedLogRetention,
            khanh?.recommendedLogRetention,
            strings,
            format = { formatRetentionLabel(it, strings.isEnglish) },
        ))
        add(comparisonRow(
            strings.logLocationHeader,
            state.settings.logLocation,
            yokoffing?.recommendedLogLocation,
            khanh?.recommendedLogLocation,
            strings,
            format = { it },
        ))
        add(comparisonRow(
            strings.parentalCategoriesHeader,
            state.parentalControl.categories.filterValues { it }.keys,
            yokoffing?.recommendedParentalCategories?.get(tier)?.toSet(),
            khanh?.recommendedParentalCategories?.get(tier)?.toSet(),
            strings,
            format = ::listValue,
        ))
        add(comparisonRow(
            strings.nativeTrackingTitle,
            state.privacy.activeNativeIds,
            yokoffing?.takeIf { it.clearNativeTrackingWhenApplying }?.let { emptySet() },
            khanh?.takeIf { it.clearNativeTrackingWhenApplying }?.let { emptySet() },
            strings,
            format = ::listValue,
        ))
        add(comparisonRow(
            strings.applyDialogParentalServiceUnit,
            state.parentalControl.services.filterValues { it }.keys,
            yokoffing?.takeIf { it.clearParentalServicesWhenApplying }?.let { emptySet() },
            khanh?.takeIf { it.clearParentalServicesWhenApplying }?.let { emptySet() },
            strings,
            format = ::listValue,
        ))
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun CustomProtectionSheet(
    state: AppUiState,
    loadComparisonGuides: suspend () -> Map<GuideReferenceRepo, YokoffingGuideData>,
    onSelectGuideRepo: (GuideReferenceRepo) -> Unit,
    onOpenProfileSettings: () -> Unit,
    onDismiss: () -> Unit,
) {
    val strings = LocalStrings.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var guides by remember { mutableStateOf<Map<GuideReferenceRepo, YokoffingGuideData>?>(null) }
    var differencesOnly by remember { mutableStateOf(true) }
    var showReferences by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        guides = try {
            loadComparisonGuides().filter { (repo, guide) -> guide.repo == repo && guide.toggles.isNotEmpty() }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            emptyMap()
        }
    }
    val availableGuides = guides.orEmpty()
    val rows = remember(
        state.security, state.privacy, state.parentalControl, state.settings, state.catalog, availableGuides, strings,
    ) {
        compareCustomProtection(state, availableGuides, strings)
    }
    val visibleRows = if (differencesOnly) rows.filter { it.differs } else rows

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        LazyColumn(
            modifier = Modifier.fillMaxWidth().testTag("custom-protection-comparison"),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(strings.customCompareTitle, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                    TextButton(onClick = { showReferences = !showReferences }) {
                        Text(strings.changeAction)
                    }
                }
                Text(strings.customCompareBody, style = MaterialTheme.typography.bodySmall)
            }
            if (showReferences) {
                item {
                    ProtectionReferences(selectedReference = null) { repo ->
                        showReferences = false
                        if (repo != null) onSelectGuideRepo(repo)
                    }
                }
            }
            item {
                OutlinedButton(
                    onClick = onOpenProfileSettings,
                    modifier = Modifier.fillMaxWidth(),
                ) { Text(strings.customCompareEdit) }
            }
            if (guides == null) {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        CircularProgressIndicator()
                        Text(strings.customCompareLoading)
                    }
                }
            } else {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        GuideReferenceRepo.entries.forEach { repo ->
                            val tier = YokoffingTier.SET_AND_FORGET.localizedLabel(strings.isEnglish, repo)
                            val source = availableGuides[repo]?.source?.localizedLabel(strings.isEnglish)
                                ?: strings.customCompareUnavailable
                            Text("${repo.displayName} · $tier · $source", style = MaterialTheme.typography.labelMedium)
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(differencesOnly, { differencesOnly = true }, { Text(strings.customCompareDifferences) })
                            FilterChip(!differencesOnly, { differencesOnly = false }, { Text(strings.customCompareAll) })
                        }
                    }
                }
                if (availableGuides.isNotEmpty()) {
                    if (visibleRows.isEmpty()) {
                        item { Text(strings.customCompareNoDifferences, style = MaterialTheme.typography.bodyMedium) }
                    }
                    items(visibleRows) { row ->
                        TonalGroup {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(row.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                BoxWithConstraints {
                                    val compact = maxWidth < 300.dp || LocalDensity.current.fontScale >= 1.3f
                                    FlowRow(
                                        modifier = Modifier.fillMaxWidth(),
                                        maxItemsInEachRow = if (compact) 1 else 3,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        listOf(strings.customProtectionTitle, GuideReferenceRepo.YOKOFFING.displayName, GuideReferenceRepo.KHANH.displayName)
                                            .zip(row.values).forEach { (label, value) ->
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                    Text(value, style = MaterialTheme.typography.bodyMedium)
                                                }
                                            }
                                    }
                                }
                                row.impact?.let {
                                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
