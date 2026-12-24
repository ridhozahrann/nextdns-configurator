package id.ridhozahrann.nextdns.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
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
import id.ridhozahrann.nextdns.data.guide.YokoffingBlocklistTierPlan
import id.ridhozahrann.nextdns.data.guide.YokoffingGuideData
import id.ridhozahrann.nextdns.data.guide.YokoffingTier
import id.ridhozahrann.nextdns.ui.components.ProtectionReferences
import id.ridhozahrann.nextdns.ui.components.SectionHeader
import id.ridhozahrann.nextdns.ui.components.TonalGroup
import id.ridhozahrann.nextdns.ui.state.AppUiState
import id.ridhozahrann.nextdns.ui.theme.NextDnsThemeTokens
import kotlinx.coroutines.CancellationException

internal data class CustomComparisonValue(
    val text: String,
    val enabled: Boolean? = null,
)

internal data class CustomComparisonRow(
    val section: String,
    val title: String,
    val values: List<CustomComparisonValue>,
    val differs: Boolean,
    val impact: String? = null,
)

internal fun compareCustomProtection(
    state: AppUiState,
    guides: Map<GuideReferenceRepo, YokoffingGuideData>,
    strings: AppStrings,
): List<CustomComparisonRow> {
    val tier = YokoffingTier.SET_AND_FORGET
    val yokoffing = guides[GuideReferenceRepo.YOKOFFING]
    val khanh = guides[GuideReferenceRepo.KHANH]

    fun <T> comparisonRow(
        section: String,
        title: String,
        current: T?,
        yokoffingTarget: T?,
        khanhTarget: T?,
        format: (T) -> String,
        impact: String? = null,
    ): CustomComparisonRow {
        fun value(value: T?, missing: String) =
            CustomComparisonValue(value?.let(format) ?: missing, value as? Boolean)
        val targets = listOfNotNull(yokoffingTarget, khanhTarget)
        return CustomComparisonRow(
            section = section,
            title = title,
            values = listOf(
                value(current, strings.customCompareUnavailable),
                value(yokoffingTarget, if (yokoffing == null) strings.customCompareUnavailable else strings.customCompareNotSpecified),
                value(khanhTarget, if (khanh == null) strings.customCompareUnavailable else strings.customCompareNotSpecified),
            ),
            differs = (current != null && targets.any { it != current }) || targets.distinct().size > 1,
            impact = impact,
        )
    }

    fun toggles(guide: YokoffingGuideData?): Map<Pair<String, String>, EvaluatedToggle> =
        guide?.let { evaluateGuideProfile(state, tier, it) }?.evaluatedToggles.orEmpty()
            .mapNotNull { item -> item.resolvedKey?.let { key -> (item.item.section to key) to item } }
            .toMap()

    val yokoffingToggles = toggles(yokoffing)
    val khanhToggles = toggles(khanh)
    fun listValue(ids: Set<String>): String =
        ids.sorted().joinToString("\n").ifEmpty { strings.noneLabel }

    val yokoffingPlan = yokoffing?.blocklistPlanFor(tier)
    val khanhPlan = khanh?.blocklistPlanFor(tier)
    fun blocklistTarget(plan: YokoffingBlocklistTierPlan?, id: String): Boolean? = when {
        plan == null -> null
        id in plan.recommendedBlocklistIds -> true
        (plan.removeNextDnsRecommended && id == "nextdns-recommended") ||
            id in plan.omittedBlocklistIds ||
            id in YokoffingGuideData.MANAGED_HAGEZI_AND_DEFAULT_BLOCKLISTS -> false
        else -> null
    }
    val blocklistIds = buildSet {
        addAll(state.privacy.activeBlocklistIds)
        listOfNotNull(yokoffingPlan, khanhPlan).forEach { plan ->
            addAll(plan.recommendedBlocklistIds)
            addAll(plan.omittedBlocklistIds)
            if (plan.removeNextDnsRecommended) add("nextdns-recommended")
        }
    }.sortedBy { YokoffingGuideData.formatShortBlocklistName(it) }
    val formatBoolean: (Boolean) -> String = { if (it) strings.customCompareOn else strings.customCompareOff }

    return buildList {
        blocklistIds.forEach { id ->
            add(comparisonRow(
                section = strings.blocklistsHeader,
                title = YokoffingGuideData.formatShortBlocklistName(id),
                current = id in state.privacy.activeBlocklistIds,
                yokoffingTarget = blocklistTarget(yokoffingPlan, id),
                khanhTarget = blocklistTarget(khanhPlan, id),
                format = formatBoolean,
            ))
        }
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
            val sectionTitle = when (section) {
                "security" -> strings.compareSectionSecurity
                "privacy" -> strings.compareSectionPrivacy
                "parentalControl" -> strings.compareSectionParental
                else -> strings.compareSectionSettings
            }
            add(comparisonRow(
                section = sectionTitle,
                title = metadata?.localizedTitle(strings.isEnglish) ?: item.title,
                current = current,
                yokoffingTarget = left?.targetValue,
                khanhTarget = right?.targetValue,
                format = formatBoolean,
                impact = metadata?.localizedImpact(strings.isEnglish)?.takeIf(String::isNotBlank)
                    ?: item.localizedRationale(strings.isEnglish).takeIf(String::isNotBlank),
            ))
        }
        add(comparisonRow(
            strings.compareSectionSettings,
            strings.logRetentionHeader,
            state.settings.logRetention,
            yokoffing?.recommendedLogRetention,
            khanh?.recommendedLogRetention,
            format = { formatRetentionLabel(it, strings.isEnglish) },
        ))
        add(comparisonRow(
            strings.compareSectionSettings,
            strings.logLocationHeader,
            state.settings.logLocation,
            yokoffing?.recommendedLogLocation,
            khanh?.recommendedLogLocation,
            format = { it },
        ))
        add(comparisonRow(
            strings.compareSectionParental,
            strings.parentalCategoriesHeader,
            state.parentalControl.categories.filterValues { it }.keys,
            yokoffing?.recommendedParentalCategories?.get(tier)?.toSet(),
            khanh?.recommendedParentalCategories?.get(tier)?.toSet(),
            format = ::listValue,
        ))
        add(comparisonRow(
            strings.compareSectionPrivacy,
            strings.nativeTrackingTitle,
            state.privacy.activeNativeIds,
            yokoffing?.takeIf { it.clearNativeTrackingWhenApplying }?.let { emptySet() },
            khanh?.takeIf { it.clearNativeTrackingWhenApplying }?.let { emptySet() },
            format = ::listValue,
        ))
        add(comparisonRow(
            strings.compareSectionParental,
            strings.applyDialogParentalServiceUnit,
            state.parentalControl.services.filterValues { it }.keys,
            yokoffing?.takeIf { it.clearParentalServicesWhenApplying }?.let { emptySet() },
            khanh?.takeIf { it.clearParentalServicesWhenApplying }?.let { emptySet() },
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
    var differencesOnly by remember { mutableStateOf(false) }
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
    val rowsBySection = visibleRows.groupBy { it.section }
    val sections = listOf(
        strings.compareSectionSecurity,
        strings.blocklistsHeader,
        strings.compareSectionPrivacy,
        strings.compareSectionParental,
        strings.compareSectionSettings,
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        modifier = Modifier.statusBarsPadding(),
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxWidth().testTag("custom-protection-comparison"),
            contentPadding = PaddingValues(
                start = NextDnsThemeTokens.screenHorizontal,
                end = NextDnsThemeTokens.screenHorizontal,
                bottom = NextDnsThemeTokens.sheetBottom,
            ),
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
                            FilterChip(!differencesOnly, { differencesOnly = false }, { Text(strings.customCompareAll) })
                            FilterChip(differencesOnly, { differencesOnly = true }, { Text(strings.customCompareDifferences) })
                        }
                    }
                }
                if (availableGuides.isNotEmpty()) {
                    if (visibleRows.isEmpty()) {
                        item { Text(strings.customCompareNoDifferences, style = MaterialTheme.typography.bodyMedium) }
                    }
                    sections.forEach { section ->
                        val sectionRows = rowsBySection[section].orEmpty()
                        if (sectionRows.isNotEmpty()) {
                            item { SectionHeader(section) }
                            items(sectionRows) { row ->
                                CustomComparisonCard(row, strings)
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CustomComparisonCard(row: CustomComparisonRow, strings: AppStrings) {
    val labels = listOf(
        strings.customProtectionTitle,
        GuideReferenceRepo.YOKOFFING.displayName,
        GuideReferenceRepo.KHANH.displayName,
    )
    TonalGroup(modifier = Modifier.testTag("custom-comparison-row:${row.title}")) {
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
                    labels.zip(row.values).forEach { (label, value) ->
                        if (compact) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    label,
                                    modifier = Modifier.weight(1f),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Box(modifier = Modifier.weight(1f)) { ComparisonValue(value) }
                            }
                        } else {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                ComparisonValue(value)
                            }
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

@Composable
private fun ComparisonValue(value: CustomComparisonValue) {
    val enabled = value.enabled
    if (enabled == null) {
        Text(value.text, style = MaterialTheme.typography.bodyMedium)
    } else {
        val semantic = NextDnsThemeTokens.semantic
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = if (enabled) semantic.successContainer else semantic.offContainer,
            contentColor = if (enabled) semantic.onSuccessContainer else semantic.onOffContainer,
        ) {
            Text(
                text = value.text,
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            )
        }
    }
}
