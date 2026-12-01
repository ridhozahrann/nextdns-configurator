package id.ridhozahrann.nextdns.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import id.ridhozahrann.nextdns.core.util.buildPrivateDnsHostname
import id.ridhozahrann.nextdns.core.util.copyTextToClipboard
import id.ridhozahrann.nextdns.core.util.openNetworkSettings
import id.ridhozahrann.nextdns.data.model.NextDnsProfile

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileSwitcherSheet(
    profiles: List<NextDnsProfile>,
    activeProfile: NextDnsProfile?,
    deviceName: String,
    isManagingProfile: Boolean,
    onSelect: (NextDnsProfile) -> Unit,
    onCreateProfile: (name: String, onError: (String) -> Unit) -> Unit,
    onRenameProfile: (profile: NextDnsProfile, newName: String, onError: (String) -> Unit) -> Unit,
    onDeleteProfile: (NextDnsProfile) -> Unit,
    onCopyHostname: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    var showCreateDialog by remember { mutableStateOf(false) }
    var renamingProfile by remember { mutableStateOf<NextDnsProfile?>(null) }
    var deletingProfile by remember { mutableStateOf<NextDnsProfile?>(null) }

    if (showCreateDialog) {
        ProfileNameDialog(
            title = "Buat Profil NextDNS Baru",
            subtitle = "Profil baru cocok untuk memisahkan aturan (mis. HP Pribadi, Anak, atau Router Rumah).",
            initialName = "",
            confirmLabel = "Buat Profil",
            onDismiss = { showCreateDialog = false },
            onSubmit = { name, onError ->
                var hadError = false
                onCreateProfile(name) { msg ->
                    hadError = true
                    onError(msg)
                }
                if (!hadError) {
                    showCreateDialog = false
                }
            },
        )
    }

    renamingProfile?.let { target ->
        ProfileNameDialog(
            title = "Ganti Nama Profil",
            subtitle = "ID profil (${target.id}) dan hostname Private DNS tidak berubah.",
            initialName = target.name,
            confirmLabel = "Simpan Nama",
            onDismiss = { renamingProfile = null },
            onSubmit = { newName, onError ->
                var hadError = false
                onRenameProfile(target, newName) { msg ->
                    hadError = true
                    onError(msg)
                }
                if (!hadError) {
                    renamingProfile = null
                }
            },
        )
    }

    deletingProfile?.let { target ->
        ConfirmChangeDialog(
            title = "Hapus Profil \"${target.name}\"?",
            message = "Profil ${target.id} beserta seluruh setelan, Denylist/Allowlist, dan log-nya akan dihapus permanen dari akun NextDNS Anda. Tindakan ini tidak dapat dibatalkan.",
            confirmLabel = "Hapus Permanen",
            isDestructive = true,
            onConfirm = {
                deletingProfile = null
                onDeleteProfile(target)
            },
            onDismiss = { deletingProfile = null },
        )
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Pilih & Kelola Profil",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                )
                if (isManagingProfile) {
                    CircularProgressIndicator(
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            Text(
                text = "Perubahan konfigurasi di aplikasi diterapkan ke profil cloud yang dipilih.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 8.dp),
            )

            Spacer(modifier = Modifier.height(4.dp))

            profiles.forEach { profile ->
                val isSelected = profile.id == activeProfile?.id
                val hostname = buildPrivateDnsHostname(profile.id, deviceName)
                var menuOpen by remember(profile.id) { mutableStateOf(false) }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (isSelected) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                    } else {
                        MaterialTheme.colorScheme.surface
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            onSelect(profile)
                            onDismiss()
                        },
                ) {
                    ListItem(
                        headlineContent = {
                            Text(
                                text = profile.name,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            )
                        },
                        supportingContent = {
                            Text("ID: ${profile.id} • $hostname")
                        },
                        leadingContent = {
                            Icon(
                                imageVector = if (isSelected) Icons.Rounded.CheckCircle else Icons.Rounded.Dns,
                                contentDescription = null,
                                tint = if (isSelected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                            )
                        },
                        trailingContent = {
                            Box {
                                IconButton(
                                    onClick = { menuOpen = true },
                                    enabled = !isManagingProfile,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.MoreVert,
                                        contentDescription = "Menu profil",
                                    )
                                }
                                DropdownMenu(
                                    expanded = menuOpen,
                                    onDismissRequest = { menuOpen = false },
                                ) {
                                    DropdownMenuItem(
                                        text = { Text("Salin Private DNS") },
                                        leadingIcon = { Icon(Icons.Rounded.ContentCopy, contentDescription = null) },
                                        onClick = {
                                            menuOpen = false
                                            copyTextToClipboard(context, "Private DNS Hostname", hostname)
                                            onCopyHostname(hostname)
                                        },
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Ganti Nama") },
                                        leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
                                        onClick = {
                                            menuOpen = false
                                            renamingProfile = profile
                                        },
                                    )
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = "Hapus Profil",
                                                color = if (profiles.size > 1) {
                                                    MaterialTheme.colorScheme.error
                                                } else {
                                                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                                                },
                                            )
                                        },
                                        enabled = profiles.size > 1,
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Rounded.DeleteOutline,
                                                contentDescription = null,
                                                tint = if (profiles.size > 1) {
                                                    MaterialTheme.colorScheme.error
                                                } else {
                                                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                                                },
                                            )
                                        },
                                        onClick = {
                                            menuOpen = false
                                            deletingProfile = profile
                                        },
                                    )
                                }
                            }
                        },
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Button(
                    onClick = { showCreateDialog = true },
                    enabled = !isManagingProfile,
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        modifier = Modifier.padding(end = 6.dp),
                    )
                    Text("Profil Baru")
                }
                if (activeProfile != null) {
                    OutlinedButton(onClick = { openNetworkSettings(context) }) {
                        Icon(
                            Icons.AutoMirrored.Rounded.OpenInNew,
                            contentDescription = null,
                            modifier = Modifier.padding(end = 6.dp),
                        )
                        Text("DNS HP")
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfileNameDialog(
    title: String,
    subtitle: String,
    initialName: String,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onSubmit: (name: String, onError: (String) -> Unit) -> Unit,
) {
    var nameInput by rememberSaveable(initialName) { mutableStateOf(initialName) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = nameInput,
                    onValueChange = {
                        nameInput = it
                        errorMessage = null
                    },
                    label = { Text("Nama Profil") },
                    placeholder = { Text("contoh: HP Pribadi, Keluarga, Router") },
                    isError = errorMessage != null,
                    supportingText = errorMessage?.let { msg -> { Text(msg) } },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            onSubmit(nameInput) { err -> errorMessage = err }
                        },
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSubmit(nameInput) { err -> errorMessage = err }
                },
            ) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal")
            }
        },
    )
}
