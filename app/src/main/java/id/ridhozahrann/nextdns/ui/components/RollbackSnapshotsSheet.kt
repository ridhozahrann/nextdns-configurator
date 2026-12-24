package id.ridhozahrann.nextdns.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import id.ridhozahrann.nextdns.core.backup.ProfileConfigDiffSummary
import id.ridhozahrann.nextdns.core.backup.ProfileSnapshotSummary
import id.ridhozahrann.nextdns.core.i18n.LocalStrings
import id.ridhozahrann.nextdns.core.util.formatRelativeSyncTime
import java.text.DateFormat
import java.util.Date
import java.util.Locale
import id.ridhozahrann.nextdns.ui.theme.NextDnsThemeTokens

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RollbackSnapshotsSheet(
    snapshots: List<ProfileSnapshotSummary>,
    canEdit: Boolean,
    isBusy: Boolean,
    onPreviewSnapshotDiff: (snapshotId: String) -> ProfileConfigDiffSummary? = { null },
    onRestoreSnapshot: (snapshotId: String, onDone: () -> Unit) -> Unit,
    onDeleteSnapshot: (snapshotId: String) -> Unit,
    onDismiss: () -> Unit,
) {
    val strings = LocalStrings.current
    val isEnglish = strings.isEnglish
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val listState = rememberLazyListState()
    var confirmingSnapshot by remember { mutableStateOf<ProfileSnapshotSummary?>(null) }

    val dateFormatter = remember(isEnglish) {
        DateFormat.getDateTimeInstance(
            DateFormat.MEDIUM,
            DateFormat.SHORT,
            if (isEnglish) Locale.ENGLISH else Locale.forLanguageTag("id-ID"),
        )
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
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = strings.rollbackSheetTitle,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.semantics { heading() },
                    )
                    Text(
                        text = strings.rollbackSheetSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (snapshots.isEmpty()) {
                item {
                    TonalGroup {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.History,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(28.dp),
                            )
                            Text(
                                text = strings.rollbackHistorySubtitleEmpty,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            } else {
                item {
                    TonalGroup {
                        snapshots.forEachIndexed { idx, snapshot ->
                            val relTime = formatRelativeSyncTime(snapshot.timestampMillis, isEnglish = isEnglish)
                            val absTime = dateFormatter.format(Date(snapshot.timestampMillis))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 16.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Text(
                                        text = snapshot.localizedLabel(isEnglish),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    Text(
                                        text = "$absTime · $relTime",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                FilledTonalButton(
                                    onClick = { confirmingSnapshot = snapshot },
                                    enabled = canEdit && !isBusy,
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                ) {
                                    Text(
                                        text = strings.rollbackRestoreAction,
                                        style = MaterialTheme.typography.labelMedium,
                                    )
                                }
                                if (canEdit) {
                                    IconButton(
                                        onClick = { onDeleteSnapshot(snapshot.id) },
                                        enabled = !isBusy,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = strings.delete,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                }
                            }
                            if (idx < snapshots.lastIndex) {
                                GroupDivider()
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(8.dp)) }
        }
    }

    confirmingSnapshot?.let { target ->
        val diff = remember(target.id) { onPreviewSnapshotDiff(target.id) }
        val diffLines = remember(diff, isEnglish) {
            if (diff == null) {
                emptyList()
            } else {
                buildList {
                    val secTotal = diff.securityToggleChanges + diff.tldAdds + diff.tldRemoves
                    if (secTotal > 0) {
                        add(
                            if (isEnglish) {
                                "Security: ${diff.securityToggleChanges} toggles, +${diff.tldAdds}/-${diff.tldRemoves} TLDs"
                            } else {
                                "Keamanan: ${diff.securityToggleChanges} toggle, +${diff.tldAdds}/-${diff.tldRemoves} TLD"
                            },
                        )
                    }
                    val privTotal = diff.privacyToggleChanges + diff.blocklistAdds + diff.blocklistRemoves + diff.nativeAdds + diff.nativeRemoves
                    if (privTotal > 0) {
                        add(
                            if (isEnglish) {
                                "Privacy: ${diff.privacyToggleChanges} toggles, +${diff.blocklistAdds}/-${diff.blocklistRemoves} blocklists"
                            } else {
                                "Privasi: ${diff.privacyToggleChanges} toggle, +${diff.blocklistAdds}/-${diff.blocklistRemoves} blocklist"
                            },
                        )
                    }
                    if (diff.parentalChanges > 0) {
                        add(
                            if (isEnglish) "Parental Control: ${diff.parentalChanges} changes" else "Kontrol Orang Tua: ${diff.parentalChanges} perubahan",
                        )
                    }
                    if (diff.settingsChanges > 0) {
                        add(
                            if (isEnglish) "Settings & Logs: ${diff.settingsChanges} changes" else "Setelan & Log: ${diff.settingsChanges} perubahan",
                        )
                    }
                    val denyTotal = diff.denylistAdds + diff.denylistRemoves + diff.denylistToggles
                    if (denyTotal > 0) {
                        add("Denylist: +${diff.denylistAdds} / -${diff.denylistRemoves} / ~${diff.denylistToggles}")
                    }
                    val allowTotal = diff.allowlistAdds + diff.allowlistRemoves + diff.allowlistToggles
                    if (allowTotal > 0) {
                        add("Allowlist: +${diff.allowlistAdds} / -${diff.allowlistRemoves} / ~${diff.allowlistToggles}")
                    }
                }
            }
        }

        AlertDialog(
            onDismissRequest = { confirmingSnapshot = null },
            title = { Text(strings.rollbackConfirmTitle) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("${strings.rollbackConfirmMessagePrefix} \"${target.localizedLabel(isEnglish)}\"?")
                    if (diff != null) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = strings.rollbackDiffHeader,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                if (diffLines.isEmpty()) {
                                    Text(
                                        text = strings.rollbackDiffNoChanges,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                } else {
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
            },
            confirmButton = {
                ActionButton(
                    text = strings.rollbackRestoreAction,
                    onClick = {
                        confirmingSnapshot = null
                        onRestoreSnapshot(target.id) {
                            onDismiss()
                        }
                    },
                )
            },
            dismissButton = {
                TextButton(onClick = { confirmingSnapshot = null }) {
                    Text(strings.cancel)
                }
            },
        )
    }
}
