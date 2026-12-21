package id.ridhozahrann.nextdns.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import id.ridhozahrann.nextdns.core.i18n.AppStrings
import id.ridhozahrann.nextdns.core.util.formatLocationLabel
import id.ridhozahrann.nextdns.core.util.formatRetentionLabel
import id.ridhozahrann.nextdns.data.guide.GuideReferenceRepo
import id.ridhozahrann.nextdns.data.guide.YokoffingTier
import id.ridhozahrann.nextdns.data.model.FeatureCatalog
import id.ridhozahrann.nextdns.data.model.RiskLevel
import id.ridhozahrann.nextdns.ui.theme.NextDnsThemeTokens
import id.ridhozahrann.nextdns.ui.components.ActionButton
import java.util.Locale

internal fun EvaluatedToggle.mayAffectAppAccess(): Boolean {
    if (!isSupportedByApi || isMatched) return false
    return when (resolvedKey) {
        "allowAffiliate" -> !targetValue
        "blockPage.enabled", "performance.cnameFlattening" -> targetValue
        else -> targetValue && item.section in setOf("security", "privacy", "parentalControl")
    }
}

@Composable
internal fun ApplyYokoffingDialog(
    repo: GuideReferenceRepo,
    tier: YokoffingTier,
    evaluation: GuideEvaluationSummary,
    catalog: FeatureCatalog,
    recommendedTldCount: Int,
    tldsToAdd: List<String>,
    allowToAddOrActivate: List<String>,
    extraDenyCount: Int,
    extraAllowCount: Int,
    extraNativeCount: Int,
    extraParentalServiceCount: Int,
    defaultCleanLists: Boolean = false,
    defaultCleanGuideExtras: Boolean = false,
    isEnglish: Boolean,
    strings: AppStrings,
    onDismiss: () -> Unit,
    onConfirm: (
        includeTlds: Boolean,
        includeAllowlist: Boolean,
        cleanExtraLists: Boolean,
        cleanGuideExtras: Boolean,
    ) -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    val semantic = NextDnsThemeTokens.semantic
    val blocklistById = remember(catalog) { catalog.blocklists.associateBy { it.id } }
    val parentalCatById = remember(catalog) { catalog.parentalCategories.associateBy { it.id } }
    val nativeById = remember(catalog) { catalog.natives.associateBy { it.id } }
    val parentalSvcById = remember(catalog) { catalog.parentalServices.associateBy { it.id } }
    var includeTlds by remember(repo, tier, recommendedTldCount) {
        mutableStateOf(recommendedTldCount > 0 && tier == YokoffingTier.STRICT)
    }
    var includeAllowlist by remember { mutableStateOf(true) }
    val hasExtraLists = extraDenyCount > 0 || extraAllowCount > 0
    val hasGuideExtras = extraNativeCount > 0 || extraParentalServiceCount > 0
    var cleanExtraLists by remember(repo, tier, defaultCleanLists, hasExtraLists) {
        mutableStateOf(defaultCleanLists && hasExtraLists)
    }
    var cleanGuideExtras by remember(repo, tier, defaultCleanLists, defaultCleanGuideExtras, hasGuideExtras, hasExtraLists) {
        mutableStateOf(hasGuideExtras && (defaultCleanGuideExtras || (defaultCleanLists && !hasExtraLists)))
    }
    var showDiffPreview by remember { mutableStateOf(false) }
    var showApplyOptions by remember(defaultCleanLists, defaultCleanGuideExtras) {
        mutableStateOf(defaultCleanLists || defaultCleanGuideExtras)
    }

    val effectiveIncludeTlds = recommendedTldCount > 0 && includeTlds
    val effectiveCleanLists = hasExtraLists && cleanExtraLists
    val effectiveCleanExtras = hasGuideExtras && cleanGuideExtras

    val diffToggles = remember(evaluation) {
        evaluation.evaluatedToggles.filter { it.isSupportedByApi && !it.isMatched }
    }
    val parentalAdditions = evaluation.missingParentalCategories.map {
        parentalCatById[it]?.localizedName(isEnglish) ?: it.replace('-', ' ')
    } + diffToggles.filter { it.item.section == "parentalControl" && it.targetValue }
        .map { it.item.title }
    val accessToggles = diffToggles.filter { it.mayAffectAppAccess() }
    val accessImpactByToggle = accessToggles.associateWith { toggle ->
        val metadata = toggle.resolvedKey?.let { catalog.findFeature(toggle.item.section, it) }
        if (toggle.resolvedKey == "allowAffiliate" && !toggle.targetValue) {
            strings.presetTrackingLinksDisabledImpact
        } else {
            metadata?.localizedImpact(isEnglish)?.takeIf(String::isNotBlank)
                ?: toggle.item.localizedRationale(isEnglish).takeIf(String::isNotBlank)
        }
    }
    val accessImpacts = accessImpactByToggle.mapNotNull { (toggle, impact) ->
        val metadata = toggle.resolvedKey?.let { catalog.findFeature(toggle.item.section, it) }
        val targetLabel = if (toggle.targetValue) strings.enable else strings.disable
        if (impact == null) null else Triple(
            "${metadata?.localizedTitle(isEnglish) ?: toggle.item.title} → $targetLabel",
            impact,
            metadata?.riskLevel ?: RiskLevel.SAFE,
        )
    }.sortedByDescending { it.third }
    val changesAppFiltering = evaluation.missingBlocklists.isNotEmpty() ||
        (effectiveIncludeTlds && tldsToAdd.isNotEmpty()) ||
        (effectiveCleanLists && extraAllowCount > 0) ||
        accessToggles.any { it.item.section != "parentalControl" }
    val plannedChangeCount = remember(
        evaluation,
        diffToggles,
        effectiveIncludeTlds,
        tldsToAdd,
        includeAllowlist,
        allowToAddOrActivate,
        effectiveCleanLists,
        extraDenyCount,
        extraAllowCount,
        effectiveCleanExtras,
        extraNativeCount,
        extraParentalServiceCount,
    ) {
        diffToggles.size +
            evaluation.missingBlocklists.size +
            evaluation.extraManagedBlocklists.size +
            evaluation.missingParentalCategories.size +
            evaluation.extraManagedParentalCategories.size +
            (if (evaluation.targetLogLocation != null) 1 else 0) +
            (if (evaluation.targetLogRetention != null) 1 else 0) +
            (if (effectiveIncludeTlds) tldsToAdd.size else 0) +
            (if (includeAllowlist) allowToAddOrActivate.size else 0) +
            (if (effectiveCleanLists) extraDenyCount + extraAllowCount else 0) +
            (if (effectiveCleanExtras) extraNativeCount + extraParentalServiceCount else 0)
    }

    val plannedSummaryParts = remember(
        evaluation,
        diffToggles,
        effectiveIncludeTlds,
        tldsToAdd,
        includeAllowlist,
        allowToAddOrActivate,
        effectiveCleanLists,
        extraDenyCount,
        extraAllowCount,
        effectiveCleanExtras,
        extraNativeCount,
        extraParentalServiceCount,
        strings,
    ) {
        val diffBySection = diffToggles.groupingBy { it.item.section }.eachCount()
        buildList {
            val secCount = diffBySection["security"] ?: 0
            if (secCount > 0) add("${strings.summarySecurityPrefix} ($secCount)")
            val privCount = (diffBySection["privacy"] ?: 0) +
                evaluation.missingBlocklists.size +
                evaluation.extraManagedBlocklists.size
            if (privCount > 0) add("${strings.summaryPrivacyBlocklistsPrefix} ($privCount)")
            val parCount = (diffBySection["parentalControl"] ?: 0) +
                evaluation.missingParentalCategories.size +
                evaluation.extraManagedParentalCategories.size
            if (parCount > 0) add("${strings.summaryParentalPrefix} ($parCount)")
            val setCount = (diffBySection["settings"] ?: 0) +
                (if (evaluation.targetLogLocation != null) 1 else 0) +
                (if (evaluation.targetLogRetention != null) 1 else 0)
            if (setCount > 0) add("${strings.summarySettingsLogsPrefix} ($setCount)")
            if (effectiveIncludeTlds && tldsToAdd.isNotEmpty()) {
                add("${strings.summaryTldsPrefix} (+${tldsToAdd.size})")
            }
            if (includeAllowlist && allowToAddOrActivate.isNotEmpty()) {
                add("${strings.summaryAllowlistPrefix} (+${allowToAddOrActivate.size})")
            }
            if (effectiveCleanLists && (extraDenyCount + extraAllowCount) > 0) {
                add("${strings.summaryListCleanupPrefix} (-${extraDenyCount + extraAllowCount})")
            }
            if (effectiveCleanExtras && (extraNativeCount + extraParentalServiceCount) > 0) {
                add("${strings.summaryGuideExtrasPrefix} (-${extraNativeCount + extraParentalServiceCount})")
            }
        }
    }

    val previewLines = remember(
        diffToggles,
        evaluation,
        effectiveIncludeTlds,
        tldsToAdd,
        includeAllowlist,
        allowToAddOrActivate,
        effectiveCleanLists,
        extraDenyCount,
        extraAllowCount,
        effectiveCleanExtras,
        catalog,
        isEnglish,
        strings,
    ) {
        buildList {
            diffToggles.forEach { eval ->
                val stateLabel = if (eval.targetValue) strings.enable else strings.disable
                val metadata = eval.resolvedKey?.let { catalog.findFeature(eval.item.section, it) }
                val title = metadata?.localizedTitle(isEnglish) ?: eval.item.title
                val impact = accessImpactByToggle[eval]
                add("~" to listOfNotNull("$title → $stateLabel", impact).joinToString("\n"))
            }
            evaluation.missingBlocklists.forEach { id ->
                val label = blocklistById[id]?.localizedName(isEnglish) ?: id
                add("+" to "Blocklist: $label")
            }
            evaluation.extraManagedBlocklists.forEach { id ->
                val label = blocklistById[id]?.localizedName(isEnglish) ?: id
                add("-" to "Blocklist: $label")
            }
            evaluation.missingParentalCategories.forEach { id ->
                val label = parentalCatById[id]?.localizedName(isEnglish) ?: id
                add("+" to "${strings.summaryParentalPrefix}: $label")
            }
            evaluation.extraManagedParentalCategories.forEach { id ->
                val label = parentalCatById[id]?.localizedName(isEnglish) ?: id
                add("-" to "${strings.summaryParentalPrefix}: $label")
            }
            evaluation.targetLogLocation?.let {
                add("~" to "${strings.logLocationHeader}: ${formatLocationLabel(it, isEnglish)}")
            }
            evaluation.targetLogRetention?.let {
                add("~" to "${strings.logRetentionHeader}: ${formatRetentionLabel(it, isEnglish)}")
            }
            if (effectiveIncludeTlds && tldsToAdd.isNotEmpty()) {
                val sample = tldsToAdd.take(4).joinToString(", ") { ".$it" }
                val rest = if (tldsToAdd.size > 4) " (+${tldsToAdd.size - 4})" else ""
                add("+" to "${strings.summaryTldsPrefix} (${tldsToAdd.size}): $sample$rest")
            }
            if (includeAllowlist && allowToAddOrActivate.isNotEmpty()) {
                add("+" to "${strings.summaryAllowlistPrefix}: ${allowToAddOrActivate.joinToString(", ")}")
            }
            if (effectiveCleanLists) {
                if (extraDenyCount > 0) add("-" to "$extraDenyCount Denylist")
                if (extraAllowCount > 0) add("-" to "$extraAllowCount ${strings.applyDialogExtraAllowUnit}")
            }
            if (effectiveCleanExtras) {
                evaluation.extraGuideNativeIds.forEach { id ->
                    val label = nativeById[id]?.localizedName(isEnglish) ?: id
                    add("-" to "${strings.applyDialogNativeTrackerUnit}: $label")
                }
                evaluation.extraGuideParentalServiceIds.forEach { id ->
                    val label = parentalSvcById[id]?.localizedName(isEnglish) ?: id
                    add("-" to "${strings.applyDialogParentalServiceUnit}: $label")
                }
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("${strings.applyDialogTitle}: ${tier.localizedLabel(isEnglish, repo)}")
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (parentalAdditions.isNotEmpty() || changesAppFiltering) {
                    Surface(
                        color = semantic.warningContainer,
                        contentColor = semantic.onWarningContainer,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = strings.presetAppAccessTitle,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                            if (parentalAdditions.isNotEmpty()) {
                                Text(
                                    text = String.format(Locale.ROOT, strings.presetParentalBlocksFormat, parentalAdditions.distinct().joinToString(", ")),
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            }
                            if (changesAppFiltering) {
                                Text(strings.presetFilterImpact, style = MaterialTheme.typography.bodySmall)
                            }
                            if (evaluation.missingBlocklists.isNotEmpty()) {
                                val names = evaluation.missingBlocklists.joinToString(", ") {
                                    blocklistById[it]?.localizedName(isEnglish) ?: it
                                }
                                Text(
                                    String.format(Locale.ROOT, strings.presetNewBlocklistsFormat, names),
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            }
                            if (effectiveIncludeTlds && tldsToAdd.isNotEmpty()) {
                                Text(
                                    String.format(Locale.ROOT, strings.presetTldAccessFormat, tldsToAdd.size),
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            }
                            if (effectiveCleanLists && extraAllowCount > 0) {
                                Text(
                                    String.format(Locale.ROOT, strings.presetAllowlistCleanupFormat, extraAllowCount),
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            }
                            accessImpacts.take(3).forEach { (title, impact) ->
                                Text("$title — $impact", style = MaterialTheme.typography.bodySmall)
                            }
                            if (accessImpacts.size > 3) {
                                Text(
                                    String.format(Locale.ROOT, strings.presetMoreImpactFormat, accessImpacts.size - 3),
                                    style = MaterialTheme.typography.labelSmall,
                                )
                            }
                        }
                    }
                }

                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = strings.applyDialogSummaryHeader,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = if (plannedSummaryParts.isNotEmpty()) {
                                plannedSummaryParts.joinToString(" · ")
                            } else {
                                strings.applyDialogNoChangesSelected
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (previewLines.isNotEmpty()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { showDiffPreview = !showDiffPreview }
                                    .padding(top = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = "${strings.applyDialogPreviewToggle} ($plannedChangeCount)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Medium,
                                )
                                Icon(
                                    imageVector = if (showDiffPreview) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                            AnimatedVisibility(visible = showDiffPreview) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 4.dp),
                                    verticalArrangement = Arrangement.spacedBy(3.dp),
                                ) {
                                    previewLines.forEach { (op, detail) ->
                                        val opColor = when (op) {
                                            "+" -> semantic.success
                                            "-" -> MaterialTheme.colorScheme.error
                                            else -> MaterialTheme.colorScheme.primary
                                        }
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalAlignment = Alignment.Top,
                                        ) {
                                            Text(
                                                text = op,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontFamily = FontFamily.Monospace,
                                                fontWeight = FontWeight.Bold,
                                                color = opColor,
                                            )
                                            Text(
                                                text = detail,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (!effectiveCleanLists) {
                    Text(
                        text = strings.applyDialogCleanListsNote,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(
                    text = strings.presetRecoveryHint,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                TextButton(onClick = { showApplyOptions = !showApplyOptions }) {
                    Text(if (showApplyOptions) strings.presetHideAdjustments else strings.presetAdjustChanges)
                }

                if (showApplyOptions && recommendedTldCount > 0) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { includeTlds = !includeTlds }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Checkbox(
                            checked = includeTlds,
                            onCheckedChange = { includeTlds = it },
                        )
                        Column(modifier = Modifier.padding(start = 6.dp, top = 8.dp)) {
                            Text(
                                text = "$recommendedTldCount ${strings.applyDialogTldTitleSuffix}",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                            )
                            Text(
                                text = strings.applyDialogTldSubtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                if (showApplyOptions) Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { includeAllowlist = !includeAllowlist }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Checkbox(
                        checked = includeAllowlist,
                        onCheckedChange = { includeAllowlist = it },
                    )
                    Column(modifier = Modifier.padding(start = 6.dp, top = 8.dp)) {
                        Text(
                            text = strings.applyDialogAllowTitle,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                        )
                        Text(
                            text = strings.applyDialogAllowSubtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                if (showApplyOptions && hasExtraLists) {
                    val countPhrase = buildList {
                        if (extraDenyCount > 0) add("$extraDenyCount Denylist")
                        if (extraAllowCount > 0) {
                            add("$extraAllowCount ${strings.applyDialogExtraAllowUnit}")
                        }
                    }.joinToString(" & ")
                    val cleanSummary = "${strings.applyDialogRemovesPrefix} $countPhrase ${strings.applyDialogRemovesSuffixPrefix} ${repo.displayName} (${strings.undo})."
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { cleanExtraLists = !cleanExtraLists }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Checkbox(
                            checked = cleanExtraLists,
                            onCheckedChange = { cleanExtraLists = it },
                        )
                        Column(modifier = Modifier.padding(start = 6.dp, top = 8.dp)) {
                            Text(
                                text = strings.applyDialogCleanListsTitle,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                            )
                            Text(
                                text = cleanSummary,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                if (showApplyOptions && hasGuideExtras) {
                    val guideExtrasPhrase = buildList {
                        if (extraNativeCount > 0) {
                            add("$extraNativeCount ${strings.applyDialogNativeTrackerUnit}")
                        }
                        if (extraParentalServiceCount > 0) {
                            add("$extraParentalServiceCount ${strings.applyDialogParentalServiceUnit}")
                        }
                    }.joinToString(" & ")
                    val cleanGuideSummary = "${strings.applyDialogDisablesPrefix} $guideExtrasPhrase ${strings.applyDialogDisablesSuffixPrefix} ${repo.displayName} (${strings.undo})."
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { cleanGuideExtras = !cleanGuideExtras }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Checkbox(
                            checked = cleanGuideExtras,
                            onCheckedChange = { cleanGuideExtras = it },
                        )
                        Column(modifier = Modifier.padding(start = 6.dp, top = 8.dp)) {
                            Text(
                                text = strings.applyDialogCleanGuideExtrasTitle,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                            )
                            Text(
                                text = cleanGuideSummary,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

            }
        },
        confirmButton = {
            ActionButton(
                text = if (plannedChangeCount > 0) "${strings.applyNow} ($plannedChangeCount)" else strings.applyNow,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onConfirm(
                        effectiveIncludeTlds,
                        includeAllowlist,
                        effectiveCleanLists,
                        effectiveCleanExtras,
                    )
                },
                enabled = plannedChangeCount > 0,
                leadingIcon = Icons.Rounded.CheckCircleOutline,
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancel)
            }
        },
    )
}
