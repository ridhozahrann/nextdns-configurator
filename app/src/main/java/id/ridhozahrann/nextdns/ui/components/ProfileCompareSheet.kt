package id.ridhozahrann.nextdns.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.CompareArrows
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import id.ridhozahrann.nextdns.core.backup.ProfileCompareEngine
import id.ridhozahrann.nextdns.core.backup.ProfileDiffItem
import id.ridhozahrann.nextdns.core.backup.ProfileDiffKind
import id.ridhozahrann.nextdns.core.backup.ProfileDiffSectionId
import id.ridhozahrann.nextdns.core.i18n.AppStrings
import id.ridhozahrann.nextdns.core.i18n.LocalStrings
import id.ridhozahrann.nextdns.data.model.FeatureCatalog
import id.ridhozahrann.nextdns.data.model.NextDnsProfile
import id.ridhozahrann.nextdns.data.model.ProfileFullConfig
import id.ridhozahrann.nextdns.ui.theme.NextDnsThemeTokens
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ProfileCompareSheet(
    profiles: List<NextDnsProfile>,
    activeProfile: NextDnsProfile?,
    leftProfileId: String?,
    rightProfileId: String?,
    leftConfig: ProfileFullConfig?,
    rightConfig: ProfileFullConfig?,
    isLoading: Boolean,
    errorMessage: String?,
    catalog: FeatureCatalog,
    canEditActiveProfile: Boolean = false,
    isSyncing: Boolean = false,
    onSelectProfiles: (leftId: String, rightId: String) -> Unit,
    onSyncToActiveProfile: ((sourceProfile: NextDnsProfile, sourceConfig: ProfileFullConfig, onDone: () -> Unit) -> Unit)? = null,
    onDismiss: () -> Unit,
) {
    val strings = LocalStrings.current
    val isEnglish = strings.isEnglish
    val semantic = NextDnsThemeTokens.semantic
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val profileIds = remember(profiles) { profiles.map { it.id }.toSet() }
    val validLeftId = leftProfileId?.takeIf { it in profileIds }
    val validRightId = rightProfileId?.takeIf { it in profileIds }
    val defaultLeft = validLeftId
        ?: activeProfile?.id?.takeIf { it in profileIds }
        ?: profiles.firstOrNull()?.id
    val defaultRight = validRightId?.takeIf { it != defaultLeft }
        ?: profiles.firstOrNull { it.id != defaultLeft }?.id

    var selectedSectionFilter by remember { mutableStateOf<ProfileDiffSectionId?>(null) }
    var showSyncConfirmDialog by remember { mutableStateOf(false) }

    LaunchedEffect(profiles.size, defaultLeft, defaultRight) {
        if (profiles.size >= 2 && defaultLeft != null && defaultRight != null) {
            val needsLoad = leftProfileId != defaultLeft ||
                rightProfileId != defaultRight ||
                (leftConfig == null && rightConfig == null && !isLoading && errorMessage == null)
            if (needsLoad) {
                onSelectProfiles(defaultLeft, defaultRight)
            }
        }
    }

    val leftProfile = profiles.firstOrNull { it.id == (validLeftId ?: defaultLeft) }
    val rightProfile = profiles.firstOrNull { it.id == (validRightId ?: defaultRight) }

    val comparison = remember(leftConfig, rightConfig, catalog, isEnglish) {
        if (leftConfig != null && rightConfig != null) {
            ProfileCompareEngine.compare(
                left = leftConfig,
                right = rightConfig,
                catalog = catalog,
                isEnglish = isEnglish,
            )
        } else {
            null
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.CompareArrows,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.compareProfilesTitle,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.semantics { heading() },
                    )
                    Text(
                        text = strings.compareProfilesSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (profiles.size < 2 || defaultLeft == null || defaultRight == null) {
                TonalGroup {
                    Text(
                        text = strings.compareNeedTwoProfiles,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                    )
                }
                return@Column
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ProfilePickerButton(
                    label = strings.compareLeftProfileLabel,
                    selected = leftProfile,
                    profiles = profiles,
                    enabled = !isLoading,
                    onPick = { chosen ->
                        val nextRight = if (chosen.id == defaultRight) {
                            leftProfile?.id?.takeIf { it != chosen.id }
                                ?: profiles.firstOrNull { it.id != chosen.id }?.id
                                ?: return@ProfilePickerButton
                        } else {
                            defaultRight
                        }
                        onSelectProfiles(chosen.id, nextRight)
                    },
                    modifier = Modifier.weight(1f),
                )

                IconButton(
                    enabled = !isLoading,
                    onClick = {
                        if (leftProfile != null && rightProfile != null) {
                            onSelectProfiles(rightProfile.id, leftProfile.id)
                        }
                    },
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SwapHoriz,
                        contentDescription = strings.compareSwapProfilesDesc,
                    )
                }

                ProfilePickerButton(
                    label = strings.compareRightProfileLabel,
                    selected = rightProfile,
                    profiles = profiles,
                    enabled = !isLoading,
                    onPick = { chosen ->
                        val nextLeft = if (chosen.id == defaultLeft) {
                            rightProfile?.id?.takeIf { it != chosen.id }
                                ?: profiles.firstOrNull { it.id != chosen.id }?.id
                                ?: return@ProfilePickerButton
                        } else {
                            defaultLeft
                        }
                        onSelectProfiles(nextLeft, chosen.id)
                    },
                    modifier = Modifier.weight(1f),
                )
            }

            when {
                isLoading -> {
                    TonalGroup {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                            )
                            Text(
                                text = strings.compareLoadingMessage,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                errorMessage != null -> {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = errorMessage,
                                style = MaterialTheme.typography.bodySmall,
                            )
                            FilledTonalButton(
                                onClick = { onSelectProfiles(defaultLeft, defaultRight) },
                            ) {
                                Text(strings.retryAction)
                            }
                        }
                    }
                }

                comparison != null && comparison.totalDifferences == 0 -> {
                    TonalGroup {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = semantic.success,
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = strings.compareIdenticalTitle,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    text = strings.compareIdenticalSubtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }

                comparison != null -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FilterChip(
                            selected = selectedSectionFilter == null,
                            onClick = { selectedSectionFilter = null },
                            label = {
                                val badge = String.format(
                                    Locale.ROOT,
                                    strings.compareDiffCountFormat,
                                    comparison.totalDifferences,
                                )
                                Text("${strings.compareAllFilter} ($badge)")
                            },
                        )
                        comparison.sections.forEach { sec ->
                            FilterChip(
                                selected = selectedSectionFilter == sec.id,
                                onClick = {
                                    selectedSectionFilter = if (selectedSectionFilter == sec.id) null else sec.id
                                },
                                label = { Text("${sec.id.localizedLabel(strings)} (${sec.items.size})") },
                            )
                        }
                    }

                    val visibleSections = remember(comparison, selectedSectionFilter) {
                        if (selectedSectionFilter == null) {
                            comparison.sections
                        } else {
                            comparison.sections.filter { it.id == selectedSectionFilter }
                        }
                    }

                    val syncSource = remember(
                        canEditActiveProfile,
                        onSyncToActiveProfile,
                        activeProfile,
                        leftProfile,
                        rightProfile,
                        leftConfig,
                        rightConfig,
                    ) {
                        if (!canEditActiveProfile || onSyncToActiveProfile == null || activeProfile == null) {
                            null
                        } else if (leftProfile?.id == activeProfile.id && rightProfile != null && rightConfig != null) {
                            rightProfile to rightConfig
                        } else if (rightProfile?.id == activeProfile.id && leftProfile != null && leftConfig != null) {
                            leftProfile to leftConfig
                        } else {
                            null
                        }
                    }

                    if (comparison.totalDifferences > 0 && syncSource != null && activeProfile != null) {
                        val (srcProfile, _) = syncSource
                        FilledTonalButton(
                            onClick = { showSyncConfirmDialog = true },
                            enabled = !isSyncing,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.CompareArrows,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = String.format(
                                    Locale.ROOT,
                                    strings.compareSyncActionFormat,
                                    srcProfile.name,
                                    activeProfile.name,
                                ),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 360.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        visibleSections.forEach { section ->
                            item(key = "header_${section.id.name}") {
                                Text(
                                    text = section.id.localizedLabel(strings),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                            itemsIndexed(
                                items = section.items,
                                key = { idx, item -> "${section.id.name}_${idx}_${item.label}" },
                            ) { idx, item ->
                                GroupedListRow(
                                    index = idx,
                                    count = section.items.size,
                                ) {
                                    ProfileDiffRow(
                                        item = item,
                                        leftName = leftProfile?.name ?: strings.compareLeftProfileLabel,
                                        rightName = rightProfile?.name ?: strings.compareRightProfileLabel,
                                    )
                                }
                            }
                        }
                    }

                    if (showSyncConfirmDialog && syncSource != null && activeProfile != null) {
                        val (srcProfile, srcConfig) = syncSource
                        AlertDialog(
                            onDismissRequest = { if (!isSyncing) showSyncConfirmDialog = false },
                            title = { Text(strings.compareSyncDialogTitle) },
                            text = {
                                Text(
                                    String.format(
                                        Locale.ROOT,
                                        strings.compareSyncDialogMessageFormat,
                                        comparison.totalDifferences,
                                        srcProfile.name,
                                        activeProfile.name,
                                        activeProfile.name,
                                    ),
                                )
                            },
                            confirmButton = {
                                Button(
                                    enabled = !isSyncing,
                                    onClick = {
                                        onSyncToActiveProfile?.invoke(srcProfile, srcConfig) {
                                            showSyncConfirmDialog = false
                                        }
                                    },
                                ) {
                                    Text(strings.compareSyncConfirmAction)
                                }
                            },
                            dismissButton = {
                                TextButton(
                                    enabled = !isSyncing,
                                    onClick = { showSyncConfirmDialog = false },
                                ) {
                                    Text(strings.cancel)
                                }
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfilePickerButton(
    label: String,
    selected: NextDnsProfile?,
    profiles: List<NextDnsProfile>,
    enabled: Boolean,
    onPick: (NextDnsProfile) -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }
    Box(modifier = modifier) {
        OutlinedButton(
            onClick = { expanded = true },
            enabled = enabled,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = selected?.name ?: "—",
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(modifier = Modifier.width(4.dp))
            Icon(
                imageVector = Icons.Rounded.ArrowDropDown,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            profiles.forEach { p ->
                DropdownMenuItem(
                    text = {
                        Text(
                            text = "${p.name} (${p.id})",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    onClick = {
                        expanded = false
                        onPick(p)
                    },
                )
            }
        }
    }
}

@Composable
private fun ProfileDiffRow(
    item: ProfileDiffItem,
    leftName: String,
    rightName: String,
) {
    val semantic = NextDnsThemeTokens.semantic
    val leftColor = when (item.kind) {
        ProfileDiffKind.ONLY_RIGHT -> MaterialTheme.colorScheme.onSurfaceVariant
        ProfileDiffKind.ONLY_LEFT -> semantic.success
        ProfileDiffKind.CHANGED -> MaterialTheme.colorScheme.primary
    }
    val rightColor = when (item.kind) {
        ProfileDiffKind.ONLY_LEFT -> MaterialTheme.colorScheme.onSurfaceVariant
        ProfileDiffKind.ONLY_RIGHT -> semantic.success
        ProfileDiffKind.CHANGED -> MaterialTheme.colorScheme.tertiary
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = item.label,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = leftName,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = item.leftValue,
                    style = MaterialTheme.typography.labelMedium,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.SemiBold,
                    color = leftColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = rightName,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = item.rightValue,
                    style = MaterialTheme.typography.labelMedium,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.SemiBold,
                    color = rightColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

private fun ProfileDiffSectionId.localizedLabel(strings: AppStrings): String = when (this) {
    ProfileDiffSectionId.SECURITY -> strings.compareSectionSecurity
    ProfileDiffSectionId.PRIVACY -> strings.compareSectionPrivacy
    ProfileDiffSectionId.PARENTAL -> strings.compareSectionParental
    ProfileDiffSectionId.SETTINGS -> strings.compareSectionSettings
    ProfileDiffSectionId.DENYLIST -> strings.compareSectionDenylist
    ProfileDiffSectionId.ALLOWLIST -> strings.compareSectionAllowlist
    ProfileDiffSectionId.REWRITES -> strings.compareSectionRewrites
}
