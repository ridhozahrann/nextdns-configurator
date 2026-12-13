package id.ridhozahrann.nextdns.ui.components

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.CompareArrows
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import id.ridhozahrann.nextdns.core.i18n.AppStrings
import id.ridhozahrann.nextdns.core.i18n.LocalStrings
import id.ridhozahrann.nextdns.core.storage.StoredAccountSummary
import id.ridhozahrann.nextdns.core.util.buildPrivateDnsHostname
import id.ridhozahrann.nextdns.data.model.NextDnsProfile
import id.ridhozahrann.nextdns.data.model.ProfileRole

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileSwitcherSheet(
    profiles: List<NextDnsProfile>,
    activeProfile: NextDnsProfile?,
    deviceName: String = "",
    isMutating: Boolean = false,
    onSelectProfile: (NextDnsProfile) -> Unit,
    onCopyHostname: (String) -> Unit,
    onCreateProfile: (name: String, onError: (String) -> Unit, onSuccess: () -> Unit) -> Unit = { _, _, _ -> },
    onRenameProfile: (profile: NextDnsProfile, name: String, onError: (String) -> Unit, onSuccess: () -> Unit) -> Unit = { _, _, _, _ -> },
    onDeleteProfile: (profile: NextDnsProfile, onSuccess: () -> Unit) -> Unit = { _, _ -> },
    accounts: List<StoredAccountSummary> = emptyList(),
    activeAccountId: String? = null,
    isSwitchingAccount: Boolean = false,
    onSwitchAccount: (accountId: String, onDone: () -> Unit) -> Unit = { _, done -> done() },
    onAddAccount: (label: String, apiKey: String, onError: (String) -> Unit, onSuccess: () -> Unit) -> Unit = { _, _, _, _ -> },
    onCompareProfiles: (() -> Unit)? = null,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val strings = LocalStrings.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val listState = rememberLazyListState()

    var showCreateDialog by remember { mutableStateOf(false) }
    var showAddAccountDialog by remember { mutableStateOf(false) }
    var renamingProfile by remember { mutableStateOf<NextDnsProfile?>(null) }
    var deletingProfile by remember { mutableStateOf<NextDnsProfile?>(null) }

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
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.selectProfileTitle,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.semantics { heading() },
                    )
                    Text(
                        text = strings.selectProfileSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (isMutating || isSwitchingAccount) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                    )
                }
            }

            if (accounts.isNotEmpty()) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    itemsIndexed(accounts, key = { _, acc -> acc.id }) { index, acc ->
                        val isSelectedAccount = acc.id == activeAccountId
                        FilterChip(
                            selected = isSelectedAccount,
                            enabled = !isSwitchingAccount && !isMutating,
                            onClick = { onSwitchAccount(acc.id) {} },
                            leadingIcon = if (isSelectedAccount) {
                                {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            } else {
                                null
                            },
                            label = {
                                Text(
                                    text = accountDisplayLabel(acc, index, accounts.size, strings),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            },
                        )
                    }
                    item(key = "add_account") {
                        AssistChip(
                            enabled = !isSwitchingAccount && !isMutating,
                            onClick = { showAddAccountDialog = true },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                            },
                            label = {
                                Text(
                                    text = strings.addAccountChipLabel,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            },
                        )
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp)
                    .clip(RoundedCornerShape(20.dp)),
            ) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalLazyScrollbar(listState),
                ) {
                    itemsIndexed(profiles, key = { _, p -> p.id }) { index, profile ->
                        val isSelected = profile.id == activeProfile?.id
                        val hostname = buildPrivateDnsHostname(profile.id, deviceName)
                        var menuExpanded by remember(profile.id) { mutableStateOf(false) }

                        Surface(
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.secondaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerLow
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = !isMutating) {
                                    onSelectProfile(profile)
                                    onDismiss()
                                },
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 16.dp, end = 6.dp, top = 14.dp, bottom = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                    )
                                } else {
                                    StatusDot(
                                        color = MaterialTheme.colorScheme.outlineVariant,
                                        modifier = Modifier.padding(horizontal = 8.dp),
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Text(
                                            text = profile.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false),
                                        )
                                        if (profile.role != ProfileRole.OWNER) {
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                                            ) {
                                                Text(
                                                    text = if (profile.role == ProfileRole.EDITOR) {
                                                        strings.roleEditor
                                                    } else {
                                                        strings.roleViewer
                                                    },
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        text = hostname,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontFamily = FontFamily.Monospace,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                IconButton(onClick = { onCopyHostname(hostname) }) {
                                    Icon(
                                        imageVector = Icons.Rounded.ContentCopy,
                                        contentDescription = strings.copy,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                                Box {
                                    IconButton(
                                        onClick = { menuExpanded = true },
                                        enabled = !isMutating,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.MoreVert,
                                            contentDescription = strings.quickActionsDesc,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                    DropdownMenu(
                                        expanded = menuExpanded,
                                        onDismissRequest = { menuExpanded = false },
                                    ) {
                                        if (profile.isOwner) {
                                            DropdownMenuItem(
                                                text = { Text(strings.renameProfileAction) },
                                                leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
                                                onClick = {
                                                    menuExpanded = false
                                                    renamingProfile = profile
                                                },
                                            )
                                        }
                                        DropdownMenuItem(
                                            text = { Text(strings.copy) },
                                            leadingIcon = { Icon(Icons.Rounded.ContentCopy, contentDescription = null) },
                                            onClick = {
                                                menuExpanded = false
                                                onCopyHostname(hostname)
                                            },
                                        )
                                        val canRemoveProfile = !profile.isOwner || profiles.size > 1
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    text = if (profile.isOwner) {
                                                        strings.deleteProfileAction
                                                    } else {
                                                        strings.leaveProfileAction
                                                    },
                                                    color = if (canRemoveProfile) {
                                                        MaterialTheme.colorScheme.error
                                                    } else {
                                                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                                                    },
                                                )
                                            },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = Icons.Rounded.DeleteOutline,
                                                    contentDescription = null,
                                                    tint = if (canRemoveProfile) {
                                                        MaterialTheme.colorScheme.error
                                                    } else {
                                                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                                                    },
                                                )
                                            },
                                            enabled = canRemoveProfile,
                                            onClick = {
                                                menuExpanded = false
                                                deletingProfile = profile
                                            },
                                        )
                                    }
                                }
                            }
                        }
                        if (index < profiles.lastIndex) {
                            GroupDivider()
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(2.dp))

            FilledTonalButton(
                onClick = { showCreateDialog = true },
                enabled = !isMutating,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(strings.newProfileAction)
            }

            if (profiles.size >= 2 && onCompareProfiles != null) {
                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onCompareProfiles()
                    },
                    enabled = !isMutating,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.CompareArrows,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(strings.compareProfilesAction)
                }
            }

            OutlinedButton(
                onClick = {
                    openNetworkSettings(context)
                    onDismiss()
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                    contentDescription = null,
                    modifier = Modifier.padding(end = 8.dp),
                )
                Text(strings.openPhoneDnsSettings)
            }
        }
    }

    if (showCreateDialog) {
        ProfileNameDialog(
            title = strings.createProfileTitle,
            initialName = "",
            confirmLabel = strings.createAction,
            isBusy = isMutating,
            strings = strings,
            onDismiss = { showCreateDialog = false },
            onConfirm = { name, onErr ->
                onCreateProfile(name, onErr) {
                    showCreateDialog = false
                    onDismiss()
                }
            },
        )
    }

    renamingProfile?.let { target ->
        ProfileNameDialog(
            title = strings.renameProfileTitle,
            initialName = target.name,
            confirmLabel = strings.save,
            isBusy = isMutating,
            strings = strings,
            onDismiss = { renamingProfile = null },
            onConfirm = { name, onErr ->
                onRenameProfile(target, name, onErr) {
                    renamingProfile = null
                }
            },
        )
    }

    deletingProfile?.let { target ->
        AlertDialog(
            onDismissRequest = { if (!isMutating) deletingProfile = null },
            title = {
                Text(if (target.isOwner) strings.deleteProfileTitle else strings.leaveProfileTitle)
            },
            text = {
                val msgPrefix = if (target.isOwner) strings.deleteProfileMessagePrefix else strings.leaveProfileMessagePrefix
                val msgSuffix = if (target.isOwner) strings.deleteProfileMessageSuffix else strings.leaveProfileMessageSuffix
                Text("$msgPrefix \"${target.name}\" (${target.id})? $msgSuffix")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteProfile(target) {
                            deletingProfile = null
                        }
                    },
                    enabled = !isMutating,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError,
                    ),
                ) {
                    Text(if (target.isOwner) strings.delete else strings.leaveAction)
                }
            },
        dismissButton = {
                TextButton(
                    onClick = { deletingProfile = null },
                    enabled = !isMutating,
                ) {
                    Text(strings.cancel)
                }
            },
        )
    }

    if (showAddAccountDialog) {
        AddAccountDialog(
            isBusy = isSwitchingAccount,
            onDismiss = { showAddAccountDialog = false },
            onConfirm = onAddAccount,
        )
    }
}

@Composable
private fun ProfileNameDialog(
    title: String,
    initialName: String,
    confirmLabel: String,
    isBusy: Boolean,
    strings: AppStrings,
    onDismiss: () -> Unit,
    onConfirm: (name: String, onError: (String) -> Unit) -> Unit,
) {
    var nameInput by remember(initialName) { mutableStateOf(initialName) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = { if (!isBusy) onDismiss() },
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = nameInput,
                onValueChange = {
                    nameInput = it.take(64)
                    errorMessage = null
                },
                label = { Text(strings.profileNameLabel) },
                placeholder = { Text(strings.profileNamePlaceholder) },
                isError = errorMessage != null,
                supportingText = errorMessage?.let { msg -> { Text(msg) } },
                singleLine = true,
                enabled = !isBusy,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmed = nameInput.trim()
                    if (trimmed.isEmpty()) {
                        errorMessage = strings.profileNameEmptyError
                    } else {
                        onConfirm(trimmed) { err -> errorMessage = err }
                    }
                },
                enabled = !isBusy,
            ) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isBusy,
            ) {
                Text(strings.cancel)
            }
        },
    )
}

fun openNetworkSettings(context: android.content.Context) {
    val intent = Intent(Settings.ACTION_WIRELESS_SETTINGS).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(intent) }.onFailure {
        val fallback = Intent(Settings.ACTION_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(fallback) }
    }
}
