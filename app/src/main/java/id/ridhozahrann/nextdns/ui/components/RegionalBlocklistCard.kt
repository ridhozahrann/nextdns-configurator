package id.ridhozahrann.nextdns.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import id.ridhozahrann.nextdns.core.i18n.AppStrings
import id.ridhozahrann.nextdns.data.guide.RegionDetectionSource
import id.ridhozahrann.nextdns.data.guide.RegionalBlocklistRegistry
import id.ridhozahrann.nextdns.ui.theme.NextDnsThemeTokens
import java.util.Locale

@Composable
fun RegionalBlocklistSection(
    regionalOverrideCode: String?,
    activeBlocklistIds: Set<String>,
    guideNote: String?,
    canEdit: Boolean,
    strings: AppStrings,
    onSelectRegionCode: (String?) -> Unit,
    onToggleBlocklist: (id: String, enabled: Boolean, title: String) -> Unit,
    modifier: Modifier = Modifier,
    showHeaderLabel: Boolean = true,
) {
    val isEnglish = strings.isEnglish
    val semantic = NextDnsThemeTokens.semantic
    val resolved = remember(regionalOverrideCode, isEnglish) {
        RegionalBlocklistRegistry.resolve(
            overrideCode = regionalOverrideCode,
            preferIndonesianFallback = !isEnglish,
        )
    }

    var menuExpanded by remember { mutableStateOf(false) }

    val pillText = when (resolved.source) {
        RegionDetectionSource.MANUAL_GLOBAL -> "${strings.regionalSelectorButtonPrefix}: Global"
        RegionDetectionSource.MANUAL_PRESET -> {
            val label = resolved.preset?.localizedName(isEnglish) ?: "Global"
            "${strings.regionalSelectorButtonPrefix}: $label"
        }
        RegionDetectionSource.DEVICE_LOCALE,
        RegionDetectionSource.DEVICE_TIMEZONE,
        -> {
            val label = resolved.preset?.localizedName(isEnglish) ?: "Global"
            val autoPrefix = if (isEnglish) "Auto" else "Otomatis"
            "$autoPrefix · $label"
        }
        RegionDetectionSource.GLOBAL_FALLBACK -> {
            val autoPrefix = if (isEnglish) "Auto" else "Otomatis"
            "$autoPrefix · Global"
        }
    }

    val privacyNote = when (resolved.source) {
        RegionDetectionSource.MANUAL_PRESET,
        RegionDetectionSource.MANUAL_GLOBAL,
        -> strings.regionalPrivacyManual
        RegionDetectionSource.DEVICE_LOCALE -> {
            val signal = resolved.matchedSignal ?: Locale.getDefault().country.ifBlank { "ID" }
            String.format(Locale.ROOT, strings.regionalPrivacyAutoLocaleFormat, signal)
        }
        RegionDetectionSource.DEVICE_TIMEZONE -> {
            val signal = resolved.matchedSignal ?: "UTC"
            String.format(Locale.ROOT, strings.regionalPrivacyAutoTimezoneFormat, signal)
        }
        RegionDetectionSource.GLOBAL_FALLBACK -> strings.regionalPrivacyAutoGlobal
    }

    val resolvedNote = when {
        !guideNote.isNullOrBlank() -> guideNote
        resolved.preset == null -> strings.regionalGlobalEnoughNote
        else -> String.format(
            Locale.ROOT,
            strings.regionalYokoffingCountryFormat,
            resolved.preset.localizedName(isEnglish),
        )
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            if (showHeaderLabel) {
                Text(
                    text = strings.regionalBlocklistNoteHeader,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            } else {
                Text(
                    text = strings.regionalSelectorButtonPrefix,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Box {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier.clickable { menuExpanded = true },
                ) {
                    Row(
                        modifier = Modifier.padding(start = 10.dp, end = 6.dp, top = 5.dp, bottom = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = pillText,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Icon(
                            imageVector = Icons.Rounded.ArrowDropDown,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }

                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                    modifier = Modifier.heightIn(max = 340.dp),
                ) {
                    DropdownMenuItem(
                        text = { Text(strings.regionalSelectorAuto) },
                        trailingIcon = if (regionalOverrideCode.isNullOrBlank()) {
                            { Icon(imageVector = Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                        } else {
                            null
                        },
                        onClick = {
                            menuExpanded = false
                            onSelectRegionCode(null)
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(strings.regionalSelectorGlobal) },
                        trailingIcon = if (regionalOverrideCode.equals(RegionalBlocklistRegistry.MANUAL_GLOBAL_CODE, ignoreCase = true)) {
                            { Icon(imageVector = Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                        } else {
                            null
                        },
                        onClick = {
                            menuExpanded = false
                            onSelectRegionCode(RegionalBlocklistRegistry.MANUAL_GLOBAL_CODE)
                        },
                    )
                    HorizontalDivider()
                    RegionalBlocklistRegistry.presets.forEach { preset ->
                        val isSelected = regionalOverrideCode.equals(preset.code, ignoreCase = true)
                        DropdownMenuItem(
                            text = { Text(preset.localizedName(isEnglish)) },
                            trailingIcon = if (isSelected) {
                                { Icon(imageVector = Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                            } else {
                                null
                            },
                            onClick = {
                                menuExpanded = false
                                onSelectRegionCode(preset.code)
                            },
                        )
                    }
                }
            }
        }

        Text(
            text = resolvedNote,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Row(
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.VerifiedUser,
                contentDescription = null,
                tint = semantic.success,
                modifier = Modifier
                    .padding(top = 1.dp)
                    .size(14.dp),
            )
            Text(
                text = privacyNote,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        resolved.preset?.blocklists?.forEach { entry ->
            val isEnabled = entry.id in activeBlocklistIds
            val title = entry.localizedName(isEnglish)
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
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
                        checked = isEnabled,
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
