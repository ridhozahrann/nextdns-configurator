package id.ridhozahrann.nextdns.ui.screens

import android.content.Context
import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import id.ridhozahrann.nextdns.core.backup.ProfileBackupManager
import id.ridhozahrann.nextdns.core.i18n.AppStrings
import id.ridhozahrann.nextdns.core.storage.AppThemeMode
import id.ridhozahrann.nextdns.data.model.ProfileFullConfig
import id.ridhozahrann.nextdns.ui.components.ActionButton
import id.ridhozahrann.nextdns.ui.state.AppUiState
import java.io.ByteArrayOutputStream

internal sealed interface BoundedReadOutcome {
    data class Success(val text: String) : BoundedReadOutcome
    data object TooLarge : BoundedReadOutcome
    data object Failed : BoundedReadOutcome
}

internal fun readBoundedUtf8Text(
    context: Context,
    uri: Uri,
    maxBytes: Int,
): BoundedReadOutcome {
    return runCatching {
        context.contentResolver.openInputStream(uri)?.use { stream ->
            val out = ByteArrayOutputStream()
            val buffer = ByteArray(8 * 1024)
            var total = 0
            while (true) {
                val read = stream.read(buffer)
                if (read == -1) break
                total += read
                if (total > maxBytes) {
                    return@use BoundedReadOutcome.TooLarge
                }
                out.write(buffer, 0, read)
            }
            BoundedReadOutcome.Success(out.toString(Charsets.UTF_8.name()))
        } ?: BoundedReadOutcome.Failed
    }.getOrElse { BoundedReadOutcome.Failed }
}

@Composable
internal fun AdvancedSettingsSwitch(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(
                value = checked,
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
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = null)
    }
}

@Composable
internal fun ProfileControlRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(
                alpha = if (enabled) 1f else 0.5f,
            ),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = if (enabled) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(
                    alpha = if (enabled) 1f else 0.7f,
                ),
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(
                alpha = if (enabled) 1f else 0.5f,
            ),
        )
    }
}

@Composable
internal fun AboutLinkRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
        )
    }
}

@Composable
internal fun ImportBackupConfirmDialog(
    rawJson: String,
    state: AppUiState,
    strings: AppStrings,
    onConfirm: (rawJson: String, selectedSections: Set<String>) -> Unit,
    onDismiss: () -> Unit,
) {
    val isEnglish = strings.isEnglish
    val parsedResult = remember(rawJson) { ProfileBackupManager.parseBackupJson(rawJson) }
    val parsed = parsedResult.getOrNull()
    var selectedSections by remember(rawJson) {
        mutableStateOf(parsed?.includedSections ?: emptySet())
    }
    val currentConfig = remember(
        state.security,
        state.privacy,
        state.parentalControl,
        state.settings,
        state.denylist,
        state.allowlist,
    ) {
        ProfileFullConfig(
            security = state.security,
            privacy = state.privacy,
            parentalControl = state.parentalControl,
            settings = state.settings,
            denylist = state.denylist,
            allowlist = state.allowlist,
            rewrites = state.rewrites,
        )
    }
    val diffSummary = remember(parsed, currentConfig, selectedSections) {
        parsed?.let {
            ProfileBackupManager.computeDiffSummary(currentConfig, it.config, selectedSections)
        }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.importConfirmTitle) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (parsed == null) {
                    Text(
                        text = strings.importInvalidJsonError,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                } else {
                    Text(
                        text = strings.importConfirmMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    val sourceLabel = listOfNotNull(
                        parsed.sourceProfileName?.takeIf { it.isNotBlank() },
                        parsed.sourceProfileId?.takeIf { it.isNotBlank() }?.let { "($it)" },
                    ).joinToString(" ")
                    if (sourceLabel.isNotBlank() || !parsed.exportedAt.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                if (sourceLabel.isNotBlank()) {
                                    Text(
                                        text = "${strings.importSourceProfilePrefix}: $sourceLabel",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                }
                                parsed.exportedAt?.takeIf { it.isNotBlank() }?.let { ts ->
                                    Text(
                                        text = "${strings.importExportedAtPrefix}: ${ts.take(19).replace('T', ' ')}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }

                    Text(
                        text = strings.importSelectSectionsLabel,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                    )

                    val sectionOptions = remember(parsed, isEnglish) {
                        buildList {
                            if ("security" in parsed.includedSections) {
                                val tldCount = parsed.config.security.normalizedTldSet().size
                                add("security" to (if (isEnglish) "Security ($tldCount TLDs)" else "Keamanan ($tldCount TLD)"))
                            }
                            if ("privacy" in parsed.includedSections) {
                                val blCount = parsed.config.privacy.activeBlocklistIds.size
                                add("privacy" to (if (isEnglish) "Privacy ($blCount blocklists)" else "Privasi ($blCount blocklist)"))
                            }
                            if ("parentalControl" in parsed.includedSections) {
                                add("parentalControl" to (if (isEnglish) "Parental Control" else "Kontrol Orang Tua"))
                            }
                            if ("settings" in parsed.includedSections) {
                                add("settings" to (if (isEnglish) "Settings & Logs" else "Setelan & Log"))
                            }
                            if ("denylist" in parsed.includedSections) {
                                add("denylist" to "Denylist (${parsed.config.denylist.size})")
                            }
                            if ("allowlist" in parsed.includedSections) {
                                add("allowlist" to "Allowlist (${parsed.config.allowlist.size})")
                            }
                            if ("rewrites" in parsed.includedSections) {
                                add("rewrites" to "${strings.controlRewrites} (${parsed.config.rewrites.size})")
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        sectionOptions.forEach { (key, label) ->
                            val checked = key in selectedSections
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        selectedSections = if (checked) selectedSections - key else selectedSections + key
                                    }
                                    .padding(vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Checkbox(
                                    checked = checked,
                                    onCheckedChange = { isChecked ->
                                        selectedSections = if (isChecked) selectedSections + key else selectedSections - key
                                    },
                                )
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            }
                        }
                    }

                    if (diffSummary != null && selectedSections.isNotEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = strings.importDiffPreviewTitle,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                if (diffSummary.totalChanges == 0) {
                                    Text(
                                        text = strings.importNoChangesHint,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                } else {
                                    val diffLines = buildList {
                                        if (diffSummary.securityToggleChanges + diffSummary.tldAdds + diffSummary.tldRemoves > 0) {
                                            add(
                                                if (isEnglish) {
                                                    "Security: ${diffSummary.securityToggleChanges} toggles, +${diffSummary.tldAdds}/-${diffSummary.tldRemoves} TLDs"
                                                } else {
                                                    "Keamanan: ${diffSummary.securityToggleChanges} toggle, +${diffSummary.tldAdds}/-${diffSummary.tldRemoves} TLD"
                                                },
                                            )
                                        }
                                        if (diffSummary.privacyToggleChanges + diffSummary.blocklistAdds + diffSummary.blocklistRemoves + diffSummary.nativeAdds + diffSummary.nativeRemoves > 0) {
                                            add(
                                                if (isEnglish) {
                                                    "Privacy: ${diffSummary.privacyToggleChanges} toggles, +${diffSummary.blocklistAdds}/-${diffSummary.blocklistRemoves} blocklists, +${diffSummary.nativeAdds}/-${diffSummary.nativeRemoves} native"
                                                } else {
                                                    "Privasi: ${diffSummary.privacyToggleChanges} toggle, +${diffSummary.blocklistAdds}/-${diffSummary.blocklistRemoves} blocklist, +${diffSummary.nativeAdds}/-${diffSummary.nativeRemoves} pelacak"
                                                },
                                            )
                                        }
                                        if (diffSummary.parentalChanges > 0) {
                                            add(
                                                if (isEnglish) {
                                                    "Parental Control: ${diffSummary.parentalChanges} changes"
                                                } else {
                                                    "Kontrol Orang Tua: ${diffSummary.parentalChanges} perubahan"
                                                },
                                            )
                                        }
                                        if (diffSummary.settingsChanges > 0) {
                                            add(
                                                if (isEnglish) {
                                                    "Settings: ${diffSummary.settingsChanges} changes"
                                                } else {
                                                    "Setelan: ${diffSummary.settingsChanges} perubahan"
                                                },
                                            )
                                        }
                                        if (diffSummary.denylistAdds + diffSummary.denylistRemoves + diffSummary.denylistToggles > 0) {
                                            add(
                                                "Denylist: +${diffSummary.denylistAdds} / -${diffSummary.denylistRemoves} / ~${diffSummary.denylistToggles}",
                                            )
                                        }
                                        if (diffSummary.allowlistAdds + diffSummary.allowlistRemoves + diffSummary.allowlistToggles > 0) {
                                            add(
                                                "Allowlist: +${diffSummary.allowlistAdds} / -${diffSummary.allowlistRemoves} / ~${diffSummary.allowlistToggles}",
                                            )
                                        }
                                        if (diffSummary.rewriteAdds + diffSummary.rewriteRemoves > 0) {
                                            add(
                                                "${strings.controlRewrites}: +${diffSummary.rewriteAdds} / -${diffSummary.rewriteRemoves}",
                                            )
                                        }
                                    }
                                    diffLines.forEach { line ->
                                        Text(
                                            text = "• $line",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            ActionButton(
                text = strings.rollbackRestoreAction,
                enabled = parsed != null && selectedSections.isNotEmpty(),
                onClick = { onConfirm(rawJson, selectedSections) },
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancel)
            }
        },
    )
}

@Composable
internal fun PasteJsonBackupDialog(
    strings: AppStrings,
    onReviewBackup: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var jsonInput by remember { mutableStateOf("") }
    var jsonError by remember { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.pasteJsonDialogTitle) },
        text = {
            OutlinedTextField(
                value = jsonInput,
                onValueChange = {
                    jsonInput = it
                    jsonError = null
                },
                placeholder = { Text(strings.pasteJsonHint) },
                isError = jsonError != null,
                supportingText = jsonError?.let { msg -> { Text(msg) } },
                maxLines = 8,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            ActionButton(
                text = strings.reviewBackupAction,
                onClick = {
                    if (jsonInput.toByteArray(Charsets.UTF_8).size > ProfileBackupManager.MAX_BACKUP_BYTES) {
                        jsonError = strings.backupImportTooLarge
                        return@ActionButton
                    }
                    val parsed = ProfileBackupManager.parseBackupJson(jsonInput)
                    if (parsed.isFailure) {
                        jsonError = strings.importInvalidJsonError
                    } else {
                        onReviewBackup(jsonInput)
                    }
                },
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancel)
            }
        },
    )
}

@Composable
internal fun ThemeSelectionDialog(
    currentTheme: AppThemeMode,
    strings: AppStrings,
    onSelectTheme: (AppThemeMode) -> Unit,
    onDismiss: () -> Unit,
) {
    val isEnglish = strings.isEnglish
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.appearanceLabel) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                AppThemeMode.entries.forEach { mode ->
                    val selected = currentTheme == mode
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectTheme(mode) }
                            .padding(vertical = 8.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        RadioButton(
                            selected = selected,
                            onClick = { onSelectTheme(mode) },
                        )
                        Text(
                            text = mode.label(isEnglish),
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.close)
            }
        },
    )
}
