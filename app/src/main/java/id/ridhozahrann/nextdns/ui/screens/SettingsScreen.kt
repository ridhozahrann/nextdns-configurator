package id.ridhozahrann.nextdns.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import id.ridhozahrann.nextdns.core.storage.AppThemeMode
import id.ridhozahrann.nextdns.core.util.buildDohUrl
import id.ridhozahrann.nextdns.core.util.buildPrivateDnsHostname
import id.ridhozahrann.nextdns.core.util.copyTextToClipboard
import id.ridhozahrann.nextdns.core.util.formatLocationLabel
import id.ridhozahrann.nextdns.core.util.formatRetentionLabel
import id.ridhozahrann.nextdns.core.util.openNetworkSettings
import id.ridhozahrann.nextdns.ui.components.ConfirmChangeDialog
import id.ridhozahrann.nextdns.ui.components.DynamicFallbackSection
import id.ridhozahrann.nextdns.ui.components.FeatureToggleCard
import id.ridhozahrann.nextdns.ui.components.SkeletonList
import id.ridhozahrann.nextdns.ui.components.verticalLazyScrollbar
import id.ridhozahrann.nextdns.ui.state.AppUiState

private val retentionOptions = listOf(
    3600 to "1 Jam",
    21600 to "6 Jam",
    86400 to "1 Hari (24 Jam)",
    604800 to "7 Hari",
    2592000 to "30 Hari",
    7776000 to "90 Hari (3 Bulan)",
    31536000 to "1 Tahun",
    63072000 to "2 Tahun",
)

private val locationOptions = listOf(
    "us" to "Amerika Serikat / Global (US)",
    "eu" to "Eropa (EU)",
    "ch" to "Swiss (CH)",
    "gb" to "Inggris (GB)",
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    state: AppUiState,
    onRefresh: () -> Unit,
    onToggleSectionBool: (section: String, key: String, newValue: Boolean, title: String) -> Unit,
    onUpdateRetention: (Int) -> Unit,
    onUpdateLocation: (String) -> Unit,
    onSetDeviceName: (String) -> Unit,
    onSetAdvancedMode: (Boolean) -> Unit,
    onSetShowBeta: (Boolean) -> Unit,
    onSetThemeMode: (AppThemeMode) -> Unit,
    onApplySafePreset: () -> Unit,
    onCopyHostname: (String) -> Unit,
    onLogout: () -> Unit,
) {
    val context = LocalContext.current
    val listState = rememberLazyListState()

    var showSafePresetConfirm by remember { mutableStateOf(false) }
    var showLogoutConfirm by remember { mutableStateOf(false) }
    var retentionMenuOpen by remember { mutableStateOf(false) }
    var locationMenuOpen by remember { mutableStateOf(false) }

    if (showSafePresetConfirm) {
        ConfirmChangeDialog(
            title = "Pulihkan Setelan Aman Bawaan?",
            message = "Akan menyalakan proteksi keamanan utama, pelacak terselubung, Cache Boost, serta mematikan opsi berisiko tinggi (NRD, DDNS, Block Bypass).",
            confirmLabel = "Pulihkan",
            onConfirm = {
                showSafePresetConfirm = false
                onApplySafePreset()
            },
            onDismiss = { showSafePresetConfirm = false },
        )
    }

    if (showLogoutConfirm) {
        ConfirmChangeDialog(
            title = "Hapus API Key & Keluar?",
            message = "X-Api-Key akan dihapus dari penyimpanan terenkripsi perangkat ini. Anda dapat masuk kembali kapan saja.",
            confirmLabel = "Hapus & Keluar",
            isDestructive = true,
            onConfirm = {
                showLogoutConfirm = false
                onLogout()
            },
            onDismiss = { showLogoutConfirm = false },
        )
    }

    if (!state.hasLoadedProfileData && state.isLoadingConfig) {
        SkeletonList(count = 4)
        return
    }

    val allSettings = state.catalog.featuresForSection("settings")
    val visibleSettings = allSettings.filter { meta ->
        (state.isAdvancedMode || meta.isSimple) && (state.showBetaFeatures || !meta.isBeta)
    }
    val unknownKeys = if (state.showBetaFeatures) {
        state.settings.unknownBooleanKeys(state.catalog.knownKeysForSection("settings"))
    } else {
        emptyList()
    }

    PullToRefreshBox(
        isRefreshing = state.isLoadingConfig,
        onRefresh = onRefresh,
        modifier = Modifier.fillMaxSize(),
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .verticalLazyScrollbar(listState),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            state.activeProfile?.let { profile ->
                val dotHostname = buildPrivateDnsHostname(profile.id, state.privateDnsDeviceName)
                val dohUrl = buildDohUrl(profile.id, state.privateDnsDeviceName)
                item(key = "private_dns_card") {
                    OutlinedCard(shape = RoundedCornerShape(16.dp)) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(Icons.Rounded.Dns, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Text(
                                    text = "Private DNS Perangkat",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                            Text(
                                text = "Tambahkan nama perangkat opsional agar HP ini teridentifikasi terpisah di Log & Analitik NextDNS (spasi otomatis diubah menjadi --).",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            OutlinedTextField(
                                value = state.privateDnsDeviceName,
                                onValueChange = onSetDeviceName,
                                label = { Text("Nama Perangkat (Opsional)") },
                                placeholder = { Text("contoh: HP Ridho, Pixel 8") },
                                leadingIcon = { Icon(Icons.Rounded.Smartphone, contentDescription = null) },
                                trailingIcon = {
                                    if (state.privateDnsDeviceName.isNotEmpty()) {
                                        IconButton(onClick = { onSetDeviceName("") }) {
                                            Icon(Icons.Rounded.Close, contentDescription = "Hapus nama")
                                        }
                                    }
                                },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Text(
                                text = dotHostname,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            if (state.isAdvancedMode) {
                                Text(
                                    text = "DoH: $dohUrl",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        copyTextToClipboard(
                                            context,
                                            "Private DNS Hostname",
                                            dotHostname,
                                        )
                                        onCopyHostname(dotHostname)
                                    },
                                ) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.padding(end = 6.dp))
                                    Text("Salin DoT")
                                }
                                if (state.isAdvancedMode) {
                                    OutlinedButton(
                                        onClick = {
                                            copyTextToClipboard(
                                                context,
                                                "NextDNS DoH URL",
                                                dohUrl,
                                            )
                                            onCopyHostname(dohUrl)
                                        },
                                    ) {
                                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.padding(end = 6.dp))
                                        Text("Salin DoH")
                                    }
                                }
                                OutlinedButton(onClick = { openNetworkSettings(context) }) {
                                    Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.padding(end = 6.dp))
                                    Text("Setelan HP")
                                }
                            }
                        }
                    }
                }
            }

            item {
                Text(
                    text = "Setelan Profil NextDNS",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }

            items(visibleSettings.size, key = { visibleSettings[it].key }) { idx ->
                val meta = visibleSettings[idx]
                FeatureToggleCard(
                    metadata = meta,
                    checked = state.settings.valueFor(meta.key),
                    onToggle = { newVal -> onToggleSectionBool("settings", meta.key, newVal, meta.title) },
                )
            }

            if (state.isAdvancedMode) {
                item {
                    OutlinedCard(shape = RoundedCornerShape(16.dp)) {
                        Column {
                            ListItem(
                                headlineContent = { Text("Masa Simpan Log (Retention)") },
                                supportingContent = { Text(formatRetentionLabel(state.settings.logRetention)) },
                                trailingContent = {
                                    Box {
                                        TextButton(onClick = { retentionMenuOpen = true }) {
                                            Text("Ubah")
                                        }
                                        DropdownMenu(
                                            expanded = retentionMenuOpen,
                                            onDismissRequest = { retentionMenuOpen = false },
                                        ) {
                                            retentionOptions.forEach { (seconds, label) ->
                                                DropdownMenuItem(
                                                    text = { Text(label) },
                                                    onClick = {
                                                        retentionMenuOpen = false
                                                        onUpdateRetention(seconds)
                                                    },
                                                )
                                            }
                                        }
                                    }
                                },
                            )

                            ListItem(
                                headlineContent = { Text("Lokasi Server Penyimpanan Log") },
                                supportingContent = { Text(formatLocationLabel(state.settings.logLocation)) },
                                trailingContent = {
                                    Box {
                                        TextButton(onClick = { locationMenuOpen = true }) {
                                            Text("Ubah")
                                        }
                                        DropdownMenu(
                                            expanded = locationMenuOpen,
                                            onDismissRequest = { locationMenuOpen = false },
                                        ) {
                                            locationOptions.forEach { (code, label) ->
                                                DropdownMenuItem(
                                                    text = { Text(label) },
                                                    onClick = {
                                                        locationMenuOpen = false
                                                        onUpdateLocation(code)
                                                    },
                                                )
                                            }
                                        }
                                    }
                                },
                            )
                        }
                    }
                }
            }

            if (unknownKeys.isNotEmpty()) {
                item {
                    DynamicFallbackSection(
                        unknownKeys = unknownKeys,
                        valueProvider = { state.settings.valueFor(it) },
                        onToggle = { k, v, t -> onToggleSectionBool("settings", k, v, t) },
                    )
                }
            }

            item {
                OutlinedCard(shape = RoundedCornerShape(16.dp)) {
                    ListItem(
                        headlineContent = {
                            Text("Setelan Aman Bawaan (Safe Preset)", fontWeight = FontWeight.SemiBold)
                        },
                        supportingContent = {
                            Text("Kembalikan profil ke konfigurasi yang seimbang apabila akses terasa terlalu ketat.")
                        },
                        leadingContent = {
                            Icon(Icons.Rounded.AutoFixHigh, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        },
                        trailingContent = {
                            Button(onClick = { showSafePresetConfirm = true }) {
                                Text("Pulihkan")
                            }
                        },
                    )
                }
            }

            item {
                Text(
                    text = "Preferensi Aplikasi & Akun",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }

            item {
                OutlinedCard(shape = RoundedCornerShape(16.dp)) {
                    Column(modifier = Modifier.padding(bottom = 12.dp)) {
                        ListItem(
                            headlineContent = { Text("Mode Lanjutan (Advanced Mode)") },
                            supportingContent = {
                                Text("Menampilkan seluruh kategori teknis, daftar blocklist, jadwal rekreasi, dan retensi log.")
                            },
                            trailingContent = {
                                Switch(
                                    checked = state.isAdvancedMode,
                                    onCheckedChange = onSetAdvancedMode,
                                )
                            },
                        )
                        ListItem(
                            headlineContent = { Text("Tampilkan Fitur Beta & Eksperimental") },
                            supportingContent = {
                                Text("Menampilkan fitur berlabel BETA serta toggle baru yang terdeteksi otomatis dari API.")
                            },
                            trailingContent = {
                                Switch(
                                    checked = state.showBetaFeatures,
                                    onCheckedChange = onSetShowBeta,
                                )
                            },
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = "Tema Tampilan (Material 3)",
                                style = MaterialTheme.typography.bodyLarge,
                            )
                            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                                AppThemeMode.entries.forEachIndexed { idx, mode ->
                                    SegmentedButton(
                                        selected = state.themeMode == mode,
                                        onClick = { onSetThemeMode(mode) },
                                        shape = SegmentedButtonDefaults.itemShape(
                                            index = idx,
                                            count = AppThemeMode.entries.size,
                                        ),
                                    ) {
                                        Text(mode.label)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                OutlinedCard(shape = RoundedCornerShape(16.dp)) {
                    ListItem(
                        headlineContent = { Text("Kelola X-Api-Key") },
                        supportingContent = {
                            Text("Tersimpan terenkripsi di Android Keystore. Ganti atau hapus kunci kapan saja.")
                        },
                        leadingContent = {
                            Icon(Icons.Rounded.Key, contentDescription = null)
                        },
                        trailingContent = {
                            OutlinedButton(onClick = { showLogoutConfirm = true }) {
                                Icon(
                                    Icons.AutoMirrored.Rounded.Logout,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.padding(end = 6.dp),
                                )
                                Text("Ganti / Hapus", color = MaterialTheme.colorScheme.error)
                            }
                        },
                    )
                }
            }
        }
    }
}
