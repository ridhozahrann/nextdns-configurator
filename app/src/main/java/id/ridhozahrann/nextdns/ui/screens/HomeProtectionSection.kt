package id.ridhozahrann.nextdns.ui.screens

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.ridhozahrann.nextdns.core.i18n.AppStrings
import id.ridhozahrann.nextdns.data.guide.GuideReferenceRepo
import id.ridhozahrann.nextdns.data.guide.YokoffingTier
import id.ridhozahrann.nextdns.ui.components.GroupDivider
import id.ridhozahrann.nextdns.ui.components.TonalGroup
import id.ridhozahrann.nextdns.ui.state.AppUiState
import id.ridhozahrann.nextdns.ui.theme.NextDnsThemeTokens
import java.util.Locale


@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ProtectionModeSheet(
    state: AppUiState,
    previewTier: YokoffingTier,
    detected: DetectedProfileTier,
    evaluation: GuideEvaluationSummary,
    extraListCount: Int,
    strings: AppStrings,
    onPreviewTier: (YokoffingTier) -> Unit,
    onSelectGuideRepo: (GuideReferenceRepo) -> Unit = {},
    onApplyClick: () -> Unit,
    onOpenCleanListsClick: () -> Unit,
    onOpenDetails: () -> Unit,
    onSyncGuide: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp),
        ) {
            ProtectionLevelSection(
                state = state,
                previewTier = previewTier,
                detected = detected,
                evaluation = evaluation,
                extraListCount = extraListCount,
                strings = strings,
                onPreviewTier = onPreviewTier,
                onSelectGuideRepo = onSelectGuideRepo,
                onApplyClick = onApplyClick,
                onOpenCleanListsClick = onOpenCleanListsClick,
                onOpenDetails = onOpenDetails,
                onSyncGuide = onSyncGuide,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ProtectionLevelSection(
    state: AppUiState,
    previewTier: YokoffingTier,
    detected: DetectedProfileTier,
    evaluation: GuideEvaluationSummary,
    extraListCount: Int,
    strings: AppStrings,
    onPreviewTier: (YokoffingTier) -> Unit,
    onSelectGuideRepo: (GuideReferenceRepo) -> Unit = {},
    onApplyClick: () -> Unit,
    onOpenCleanListsClick: () -> Unit,
    onOpenDetails: () -> Unit,
    onSyncGuide: () -> Unit,
) {
    val isEnglish = strings.isEnglish
    val semantic = NextDnsThemeTokens.semantic
    val selectedRepo = state.selectedGuideRepo
    val dailyTier = YokoffingTier.SET_AND_FORGET
    var showMoreOptions by remember { mutableStateOf(false) }
    var showAdvancedOptions by remember { mutableStateOf(false) }
    var showGuidePickerSheet by remember { mutableStateOf(false) }
    val visibleTiers = if (showMoreOptions) YokoffingTier.entries else listOf(dailyTier, previewTier).distinct()
    val detectedTierLabel = detected.tier.localizedShortLabel(isEnglish, selectedRepo)
    val detectedModeText = if (detected.isCustom) {
        String.format(Locale.ROOT, strings.customModeFormat, detectedTierLabel)
    } else {
        detectedTierLabel
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = strings.protectionLevelHeader,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp).semantics { heading() },
        )
        TonalGroup {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .animateContentSize(animationSpec = spring(stiffness = Spring.StiffnessMediumLow))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = String.format(Locale.ROOT, strings.currentModeFormat, detectedModeText),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Column(
                    modifier = Modifier.selectableGroup(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    visibleTiers.forEach { tier ->
                        val label = tier.localizedLabel(isEnglish, selectedRepo)
                        val impact = when (tier) {
                            YokoffingTier.SET_AND_FORGET -> strings.presetEverydayImpact
                            YokoffingTier.RECOMMENDED -> if (selectedRepo == GuideReferenceRepo.KHANH) {
                                strings.presetHomeImpact
                            } else {
                                strings.presetBalancedImpact
                            }
                            YokoffingTier.STRICT -> if (selectedRepo == GuideReferenceRepo.KHANH) {
                                strings.presetOfficeImpact
                            } else {
                                strings.presetStrictImpact
                            }
                        }
                        Surface(
                            color = if (tier == previewTier) {
                                MaterialTheme.colorScheme.secondaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainer
                            },
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .selectable(
                                        selected = tier == previewTier,
                                        role = Role.RadioButton,
                                        enabled = !state.isApplyingGuidePreset,
                                        onClick = { onPreviewTier(tier) },
                                    )
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                RadioButton(selected = tier == previewTier, onClick = null)
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(label, style = MaterialTheme.typography.titleSmall)
                                    if (tier == dailyTier) {
                                        Text(
                                            strings.recommendedBadge,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    Text(
                                        impact,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }

                TextButton(onClick = { showMoreOptions = !showMoreOptions }) {
                    Text(if (showMoreOptions) strings.protectionFewerOptions else strings.protectionMoreOptions)
                }
                if (showMoreOptions) {
                    TextButton(onClick = { showAdvancedOptions = !showAdvancedOptions }) {
                        Text(strings.protectionAdvancedOptions)
                        Icon(
                            imageVector = if (showAdvancedOptions) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    if (showAdvancedOptions) {
                        val summary = remember(state.yokoffingGuide, previewTier, isEnglish) {
                            state.yokoffingGuide.presetSummaryFor(previewTier, isEnglish)
                        }
                        TextButton(
                            onClick = { showGuidePickerSheet = true },
                            enabled = !state.isApplyingGuidePreset,
                        ) {
                            Text("${strings.guideReferenceLabel} · ${selectedRepo.displayName}")
                        }
                        Text(
                            text = listOf(summary.techHighlights, summary.roleSummary)
                                .filter { it.isNotBlank() }
                                .joinToString(" · "),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                val syncWarning = state.guideSyncWarning
                if (!syncWarning.isNullOrBlank()) {
                    Surface(
                        color = semantic.warningContainer,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.WarningAmber,
                                contentDescription = null,
                                tint = semantic.warning,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = "${strings.guideFallbackNoticePrefix} $syncWarning",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(
                                onClick = onSyncGuide,
                                enabled = !state.isSyncingGuide,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            ) {
                                Text(
                                    text = strings.guideRetrySyncAction,
                                    style = MaterialTheme.typography.labelSmall,
                                )
                            }
                        }
                    }
                }

                val canEdit = state.activeProfile?.canEditSettings != false
                val diffCount = evaluation.totalDiffCount
                when {
                    state.isApplyingGuidePreset -> {
                        Button(
                            onClick = {},
                            enabled = false,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 46.dp),
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(state.applyProgressLabel ?: strings.applyingPreset)
                        }
                    }

                    diffCount == 0 -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = semantic.success,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = strings.profileAlreadyMatches,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (canEdit && extraListCount > 0) {
                                TextButton(
                                    onClick = onOpenCleanListsClick,
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                ) {
                                    Text(
                                        text = String.format(Locale.ROOT, strings.cleanExtraItemsFormat, extraListCount),
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }

                    else -> {
                        if (previewTier != detected.tier || detected.isCustom) {
                            Text(
                                text = strings.previewNotAppliedHint,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.fillMaxWidth(),
                                textAlign = TextAlign.Center,
                            )
                        }
                        Button(
                            onClick = onApplyClick,
                            enabled = canEdit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 46.dp),
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            Text(
                                text = String.format(
                                    Locale.ROOT,
                                    strings.presetReviewFormat,
                                    previewTier.localizedLabel(isEnglish, selectedRepo),
                                ),
                                maxLines = 2,
                                textAlign = TextAlign.Center,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            GroupDivider()

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenDetails)
                    .padding(start = 16.dp, end = 12.dp, top = 13.dp, bottom = 13.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Tune,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = strings.reviewGuideDetails,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.weight(1f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                val allChecksMatched = evaluation.totalCheckCount > 0 &&
                    evaluation.matchedCheckCount == evaluation.totalCheckCount
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (allChecksMatched) {
                        semantic.success.copy(alpha = 0.12f)
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    },
                ) {
                    Text(
                        text = "${evaluation.matchedCheckCount}/${evaluation.totalCheckCount}",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.SemiBold,
                        color = if (allChecksMatched) {
                            semantic.success
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        maxLines = 1,
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }

    if (showGuidePickerSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showGuidePickerSheet = false },
            sheetState = sheetState,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = strings.guideReferenceLabel,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = strings.presetGuidePickerSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                GuideReferenceRepo.entries.forEach { repo ->
                    val isSelected = repo == selectedRepo
                    val description = when (repo) {
                        GuideReferenceRepo.YOKOFFING -> strings.presetYokoffingGuideDescription
                        GuideReferenceRepo.KHANH -> strings.presetKhanhGuideDescription
                    }
                    Surface(
                        onClick = {
                            onSelectGuideRepo(repo)
                            showGuidePickerSheet = false
                        },
                        shape = RoundedCornerShape(16.dp),
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerLow
                        },
                        border = if (isSelected) {
                            BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                        } else {
                            BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = repo.displayName,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    text = description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    lineHeight = 18.sp,
                                )
                            }
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun TroubleshooterEntryCard(
    strings: AppStrings,
    onClick: () -> Unit,
) {
    TonalGroup(
        containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.10f),
                modifier = Modifier.size(36.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.HealthAndSafety,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = strings.troubleshooterTitle,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                )
                Text(
                    text = strings.troubleshooterSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    lineHeight = 18.sp,
                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f),
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = strings.troubleshooterOpenAction,
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
            )
        }
    }
}
