package id.ridhozahrann.nextdns.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import id.ridhozahrann.nextdns.core.i18n.LocalStrings
import id.ridhozahrann.nextdns.data.model.FeatureMetadata
import id.ridhozahrann.nextdns.data.model.RiskLevel

@Composable
fun FeatureToggleCard(
    metadata: FeatureMetadata,
    checked: Boolean,
    isAdvancedMode: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    showDivider: Boolean = false,
    enabled: Boolean = true,
) {
    val strings = LocalStrings.current
    val isEnglish = strings.isEnglish
    val haptic = LocalHapticFeedback.current

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .semantics(mergeDescendants = true) {
                    stateDescription = if (checked) {
                        if (isEnglish) "On" else "Aktif"
                    } else {
                        if (isEnglish) "Off" else "Nonaktif"
                    }
                }
                .toggleable(
                    value = checked,
                    enabled = enabled,
                    role = Role.Switch,
                    onValueChange = { next ->
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onCheckedChange(next)
                    },
                )
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = metadata.localizedTitle(isEnglish),
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (metadata.isBeta) {
                        BetaBadge()
                    }
                    if (metadata.riskLevel != RiskLevel.SAFE) {
                        RiskBadge(riskLevel = metadata.riskLevel, isEnglish = isEnglish)
                    }
                }

                Text(
                    text = metadata.localizedDescription(isEnglish),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                val impactWarning = metadata.localizedImpact(isEnglish).takeIf { it.isNotBlank() }
                AnimatedVisibility(visible = impactWarning != null && (checked || isAdvancedMode)) {
                    if (impactWarning != null) {
                        Text(
                            text = impactWarning,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (metadata.riskLevel == RiskLevel.STRICT) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                }
            }

            Switch(
                checked = checked,
                enabled = enabled,
                onCheckedChange = null,
            )
        }

        if (showDivider) {
            GroupDivider()
        }
    }
}

@Composable
fun RiskBadge(riskLevel: RiskLevel, isEnglish: Boolean = false) {
    val (bgColor, fgColor) = when (riskLevel) {
        RiskLevel.SAFE -> MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
        RiskLevel.CAUTION -> MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
        RiskLevel.STRICT -> MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.onErrorContainer
    }
    Surface(
        color = bgColor,
        contentColor = fgColor,
        shape = RoundedCornerShape(6.dp),
    ) {
        Text(
            text = riskLevel.localizedLabel(isEnglish),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
        )
    }
}

@Composable
fun BetaBadge() {
    Surface(
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        shape = RoundedCornerShape(6.dp),
    ) {
        Text(
            text = "BETA",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
        )
    }
}

@Composable
fun DynamicFallbackSection(
    title: String,
    subtitle: String,
    unknownBooleans: Map<String, Boolean>,
    onToggleUnknown: (String, Boolean) -> Unit,
    enabled: Boolean = true,
) {
    val strings = LocalStrings.current
    val isEnglish = strings.isEnglish
    if (unknownBooleans.isEmpty()) return

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        SectionHeader(title = title, subtitle = subtitle)
        TonalGroup {
            val entries = unknownBooleans.entries.sortedBy { it.key }
            entries.forEachIndexed { index, (key, value) ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .semantics(mergeDescendants = true) {
                            stateDescription = if (value) {
                                if (isEnglish) "On" else "Aktif"
                            } else {
                                if (isEnglish) "Off" else "Nonaktif"
                            }
                        }
                        .toggleable(
                            value = value,
                            enabled = enabled,
                            role = Role.Switch,
                            onValueChange = { onToggleUnknown(key, it) },
                        )
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = humanizeKey(key),
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium,
                        )
                        Text(
                            text = strings.betaNote,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = value,
                        enabled = enabled,
                        onCheckedChange = null,
                    )
                }
                if (index < entries.lastIndex) {
                    GroupDivider()
                }
            }
        }
    }
}

@Composable
fun ConfirmChangeDialog(
    title: String,
    message: String,
    confirmLabel: String,
    isDestructive: Boolean = false,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val strings = LocalStrings.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = title) },
        text = { Text(text = message) },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = if (isDestructive) {
                    ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError,
                    )
                } else {
                    ButtonDefaults.buttonColors()
                },
            ) {
                Text(text = confirmLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = strings.cancel)
            }
        },
    )
}

private fun humanizeKey(key: String): String {
    return key.replace(Regex("([a-z])([A-Z])"), "$1 $2")
        .replaceFirstChar { it.uppercaseChar() }
}
