package id.ridhozahrann.nextdns.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.FamilyRestroom
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import id.ridhozahrann.nextdns.core.util.formatUnknownApiKey
import id.ridhozahrann.nextdns.data.model.CatalogOption
import id.ridhozahrann.nextdns.data.model.FeatureMetadata
import id.ridhozahrann.nextdns.data.model.RecreationWindow
import id.ridhozahrann.nextdns.ui.components.BetaBadge
import id.ridhozahrann.nextdns.ui.components.ConfirmChangeDialog
import id.ridhozahrann.nextdns.ui.components.DynamicFallbackSection
import id.ridhozahrann.nextdns.ui.components.FeatureToggleCard
import id.ridhozahrann.nextdns.ui.components.SkeletonList
import id.ridhozahrann.nextdns.ui.components.verticalLazyScrollbar
import id.ridhozahrann.nextdns.ui.state.AppUiState
import java.util.Locale

private val dayLabels = listOf(
    "monday" to "Senin",
    "tuesday" to "Selasa",
    "wednesday" to "Rabu",
    "thursday" to "Kamis",
    "friday" to "Jumat",
    "saturday" to "Sabtu",
    "sunday" to "Minggu",
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProtectionScreen(
    state: AppUiState,
    onRefresh: () -> Unit,
    onEnableAdvancedMode: () -> Unit,
    onToggleSectionBool: (section: String, key: String, newValue: Boolean, title: String) -> Unit,
    onToggleBlocklist: (id: String, enabled: Boolean, title: String) -> Unit,
    onToggleNative: (id: String, enabled: Boolean, title: String) -> Unit,
    onToggleCategory: (id: String, active: Boolean, title: String) -> Unit,
    onToggleService: (id: String, active: Boolean, title: String) -> Unit,
    onUpdateRecreation: (dayKey: String, window: RecreationWindow?) -> Unit,
    onApplySafePreset: () -> Unit,
) {
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var showSafePresetConfirm by remember { mutableStateOf(false) }

    if (showSafePresetConfirm) {
        ConfirmChangeDialog(
            title = "Terapkan Setelan Aman Bawaan?",
            message = "Mengaktifkan perlindungan keamanan utama (phishing, malware, cryptojacking, homograph, CSAM), pelacak terselubung, Cache Boost, serta menonaktifkan filter ketat berisiko tinggi (NRD, DDNS, Block Bypass).",
            confirmLabel = "Terapkan Sekarang",
            onConfirm = {
                showSafePresetConfirm = false
                onApplySafePreset()
            },
            onDismiss = { showSafePresetConfirm = false },
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        PrimaryTabRow(selectedTabIndex = selectedTab) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("Keamanan") },
                icon = { Icon(Icons.Rounded.Security, contentDescription = null) },
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("Privasi") },
                icon = { Icon(Icons.Rounded.PrivacyTip, contentDescription = null) },
            )
            Tab(
                selected = selectedTab == 2,
                onClick = { selectedTab = 2 },
                text = { Text("Orang Tua") },
                icon = { Icon(Icons.Rounded.FamilyRestroom, contentDescription = null) },
            )
        }

        if (!state.hasLoadedProfileData && state.isLoadingConfig) {
            SkeletonList(count = 4)
            return@Column
        }

        if (!state.hasLoadedProfileData && !state.configError.isNullOrBlank()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = state.configError,
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    Button(onClick = onRefresh) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.padding(end = 6.dp))
                        Text("Muat Ulang")
                    }
                }
            }
            return@Column
        }

        PullToRefreshBox(
            isRefreshing = state.isLoadingConfig,
            onRefresh = onRefresh,
            modifier = Modifier.fillMaxSize(),
        ) {
            when (selectedTab) {
                0 -> SecurityTab(
                    state = state,
                    onEnableAdvancedMode = onEnableAdvancedMode,
                    onToggle = { k, v, t -> onToggleSectionBool("security", k, v, t) },
                    onOpenSafePreset = { showSafePresetConfirm = true },
                )
                1 -> PrivacyTab(
                    state = state,
                    onEnableAdvancedMode = onEnableAdvancedMode,
                    onToggleBool = { k, v, t -> onToggleSectionBool("privacy", k, v, t) },
                    onToggleBlocklist = onToggleBlocklist,
                    onToggleNative = onToggleNative,
                )
                2 -> ParentalTab(
                    state = state,
                    onEnableAdvancedMode = onEnableAdvancedMode,
                    onToggleBool = { k, v, t -> onToggleSectionBool("parentalControl", k, v, t) },
                    onToggleCategory = onToggleCategory,
                    onToggleService = onToggleService,
                    onUpdateRecreation = onUpdateRecreation,
                )
            }
        }
    }
}

@Composable
private fun SimpleModeHintCard(
    hiddenCount: Int,
    onSwitchToAdvanced: () -> Unit,
) {
    if (hiddenCount <= 0) return
    Surface(
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Tune,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = "Mode Sederhana aktif ($hiddenCount setelan lanjutan disembunyikan).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                )
            }
            TextButton(onClick = onSwitchToAdvanced) {
                Text("Buka Lanjutan")
            }
        }
    }
}

private fun filterCuratedFeatures(
    features: List<FeatureMetadata>,
    isAdvancedMode: Boolean,
    showBeta: Boolean,
): List<FeatureMetadata> = features.filter { meta ->
    (isAdvancedMode || meta.isSimple) && (showBeta || !meta.isBeta)
}

@Composable
private fun SecurityTab(
    state: AppUiState,
    onEnableAdvancedMode: () -> Unit,
    onToggle: (String, Boolean, String) -> Unit,
    onOpenSafePreset: () -> Unit,
) {
    val allSecurity = state.catalog.featuresForSection("security")
    val visible = filterCuratedFeatures(allSecurity, state.isAdvancedMode, state.showBetaFeatures)
    val unknownKeys = if (state.showBetaFeatures) {
        state.security.unknownBooleanKeys(state.catalog.knownKeysForSection("security"))
    } else {
        emptyList()
    }

    val listState = rememberLazyListState()

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .verticalLazyScrollbar(listState),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (!state.isAdvancedMode) {
            item {
                SimpleModeHintCard(
                    hiddenCount = allSecurity.size - visible.size,
                    onSwitchToAdvanced = onEnableAdvancedMode,
                )
            }
        }

        item {
            OutlinedCard(shape = RoundedCornerShape(16.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = "Bingung atau internet terasa terlalu ketat?",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = "Pulihkan profil ke kombinasi aman & seimbang dalam satu ketukan.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    OutlinedButton(onClick = onOpenSafePreset) {
                        Icon(
                            Icons.Rounded.AutoFixHigh,
                            contentDescription = null,
                            modifier = Modifier
                                .padding(end = 6.dp)
                                .size(16.dp),
                        )
                        Text("Setelan Aman")
                    }
                }
            }
        }

        items(visible.size, key = { visible[it].key }) { idx ->
            val meta = visible[idx]
            FeatureToggleCard(
                metadata = meta,
                checked = state.security.valueFor(meta.key),
                onToggle = { newVal -> onToggle(meta.key, newVal, meta.title) },
            )
        }

        if (unknownKeys.isNotEmpty()) {
            item {
                DynamicFallbackSection(
                    unknownKeys = unknownKeys,
                    valueProvider = { state.security.valueFor(it) },
                    onToggle = onToggle,
                )
            }
        }
    }
}

@Composable
private fun PrivacyTab(
    state: AppUiState,
    onEnableAdvancedMode: () -> Unit,
    onToggleBool: (String, Boolean, String) -> Unit,
    onToggleBlocklist: (String, Boolean, String) -> Unit,
    onToggleNative: (String, Boolean, String) -> Unit,
) {
    val allPrivacy = state.catalog.featuresForSection("privacy")
    val visible = filterCuratedFeatures(allPrivacy, state.isAdvancedMode, state.showBetaFeatures)
    val unknownKeys = if (state.showBetaFeatures) {
        state.privacy.unknownBooleanKeys(state.catalog.knownKeysForSection("privacy"))
    } else {
        emptyList()
    }

    val listState = rememberLazyListState()

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .verticalLazyScrollbar(listState),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (!state.isAdvancedMode) {
            item {
                SimpleModeHintCard(
                    hiddenCount = (allPrivacy.size - visible.size) + 2,
                    onSwitchToAdvanced = onEnableAdvancedMode,
                )
            }
        }

        items(visible.size, key = { visible[it].key }) { idx ->
            val meta = visible[idx]
            FeatureToggleCard(
                metadata = meta,
                checked = state.privacy.valueFor(meta.key),
                onToggle = { newVal -> onToggleBool(meta.key, newVal, meta.title) },
            )
        }

        if (state.isAdvancedMode) {
            val catalogBlocklistIds = state.catalog.blocklists.map { it.id }.toSet()
            val extraBlocklists = state.privacy.activeBlocklistIds
                .filterNot { it in catalogBlocklistIds }
                .sorted()
                .map { id ->
                    CatalogOption(
                        id = id,
                        name = formatUnknownApiKey(id),
                        description = "Daftar blokir aktif dari akun NextDNS (ID: $id).",
                        impact = "Terdeteksi otomatis dari profil Anda.",
                    )
                }
            val allBlocklists = state.catalog.blocklists + extraBlocklists

            item {
                Text(
                    text = "Daftar Blokir Iklan & Pelacak (Blocklists)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
            items(allBlocklists.size, key = { "bl_${allBlocklists[it].id}" }) { idx ->
                val item = allBlocklists[idx]
                val active = item.id in state.privacy.activeBlocklistIds
                CatalogOptionToggleCard(
                    option = item,
                    checked = active,
                    onToggle = { newVal -> onToggleBlocklist(item.id, newVal, item.name) },
                )
            }

            val catalogNativeIds = state.catalog.natives.map { it.id }.toSet()
            val extraNatives = state.privacy.activeNativeIds
                .filterNot { it in catalogNativeIds }
                .sorted()
                .map { id ->
                    CatalogOption(
                        id = id,
                        name = formatUnknownApiKey(id),
                        description = "Proteksi telemetri aktif dari akun NextDNS (ID: $id).",
                        impact = "Terdeteksi otomatis dari profil Anda.",
                    )
                }
            val natives = (state.catalog.natives + extraNatives)
                .filter { state.showBetaFeatures || !it.isBeta }

            item {
                Text(
                    text = "Proteksi Pelacakan Bawaan (Native Tracking)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
            items(natives.size, key = { "nat_${natives[it].id}" }) { idx ->
                val item = natives[idx]
                val active = item.id in state.privacy.activeNativeIds
                CatalogOptionToggleCard(
                    option = item,
                    checked = active,
                    onToggle = { newVal -> onToggleNative(item.id, newVal, item.name) },
                )
            }
        }

        if (unknownKeys.isNotEmpty()) {
            item {
                DynamicFallbackSection(
                    unknownKeys = unknownKeys,
                    valueProvider = { state.privacy.valueFor(it) },
                    onToggle = onToggleBool,
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ParentalTab(
    state: AppUiState,
    onEnableAdvancedMode: () -> Unit,
    onToggleBool: (String, Boolean, String) -> Unit,
    onToggleCategory: (String, Boolean, String) -> Unit,
    onToggleService: (String, Boolean, String) -> Unit,
    onUpdateRecreation: (dayKey: String, window: RecreationWindow?) -> Unit,
) {
    val allParental = state.catalog.featuresForSection("parentalControl")
    val visible = filterCuratedFeatures(allParental, state.isAdvancedMode, state.showBetaFeatures)
    val unknownKeys = if (state.showBetaFeatures) {
        state.parentalControl.unknownBooleanKeys(state.catalog.knownKeysForSection("parentalControl"))
    } else {
        emptyList()
    }

    var serviceQuery by rememberSaveable { mutableStateOf("") }
    var pendingConfirmCategory by remember { mutableStateOf<CatalogOption?>(null) }
    var pendingConfirmService by remember { mutableStateOf<CatalogOption?>(null) }
    var editingDay by remember { mutableStateOf<Pair<String, String>?>(null) }

    pendingConfirmCategory?.let { cat ->
        ConfirmChangeDialog(
            title = "Blokir Kategori ${cat.name}?",
            message = "${cat.description}\n\nDampak: ${cat.impact}",
            confirmLabel = "Blokir Kategori",
            onConfirm = {
                pendingConfirmCategory = null
                onToggleCategory(cat.id, true, cat.name)
            },
            onDismiss = { pendingConfirmCategory = null },
        )
    }

    pendingConfirmService?.let { svc ->
        ConfirmChangeDialog(
            title = "Blokir ${svc.name}?",
            message = "${svc.description}\n\nDampak: ${svc.impact}",
            confirmLabel = "Blokir Layanan",
            onConfirm = {
                pendingConfirmService = null
                onToggleService(svc.id, true, svc.name)
            },
            onDismiss = { pendingConfirmService = null },
        )
    }

    editingDay?.let { (dayKey, dayLabel) ->
        RecreationTimeDialog(
            dayLabel = dayLabel,
            existing = state.parentalControl.recreation.times[dayKey],
            onSave = { window ->
                editingDay = null
                onUpdateRecreation(dayKey, window)
            },
            onClear = {
                editingDay = null
                onUpdateRecreation(dayKey, null)
            },
            onDismiss = { editingDay = null },
        )
    }

    val catalogCategoryIds = remember(state.catalog.parentalCategories) {
        state.catalog.parentalCategories.map { it.id }.toSet()
    }
    val allCategories = remember(state.catalog.parentalCategories, state.parentalControl.categories) {
        val extras = state.parentalControl.categories
            .filter { (id, active) -> active && id !in catalogCategoryIds }
            .keys
            .sorted()
            .map { id ->
                CatalogOption(
                    id = id,
                    name = formatUnknownApiKey(id),
                    description = "Kategori aktif dari akun NextDNS (ID: $id).",
                    impact = "Terdeteksi otomatis dari profil Anda.",
                )
            }
        state.catalog.parentalCategories + extras
    }

    val catalogServiceIds = remember(state.catalog.parentalServices) {
        state.catalog.parentalServices.map { it.id }.toSet()
    }
    val allServices = remember(state.catalog.parentalServices, state.parentalControl.services) {
        val extras = state.parentalControl.services
            .filter { (id, active) -> active && id !in catalogServiceIds }
            .keys
            .sorted()
            .map { id ->
                CatalogOption(
                    id = id,
                    name = formatUnknownApiKey(id),
                    description = "Layanan aktif dari akun NextDNS.",
                    impact = "Akses ke layanan $id diblokir.",
                )
            }
        state.catalog.parentalServices + extras
    }

    val filteredServices = remember(allServices, serviceQuery) {
        val q = serviceQuery.trim()
        if (q.isEmpty()) allServices
        else allServices.filter {
            it.name.contains(q, ignoreCase = true) || it.id.contains(q, ignoreCase = true)
        }
    }

    val listState = rememberLazyListState()

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .verticalLazyScrollbar(listState),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (!state.isAdvancedMode) {
            item {
                SimpleModeHintCard(
                    hiddenCount = (allParental.size - visible.size) + 1,
                    onSwitchToAdvanced = onEnableAdvancedMode,
                )
            }
        }

        items(visible.size, key = { visible[it].key }) { idx ->
            val meta = visible[idx]
            FeatureToggleCard(
                metadata = meta,
                checked = state.parentalControl.valueFor(meta.key),
                onToggle = { newVal -> onToggleBool(meta.key, newVal, meta.title) },
            )
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Blokir Kategori Konten",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(top = 4.dp),
                )
                Text(
                    text = "Pilih kategori situs yang ingin diblokir pada profil ini.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    allCategories.forEach { cat ->
                        val active = state.parentalControl.categories[cat.id] == true
                        FilterChip(
                            selected = active,
                            onClick = {
                                if (!active && cat.confirmOnEnable) {
                                    pendingConfirmCategory = cat
                                } else {
                                    onToggleCategory(cat.id, !active, cat.name)
                                }
                            },
                            label = { Text(cat.name) },
                        )
                    }
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Blokir Aplikasi & Layanan Spesifik",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(top = 6.dp),
                )
                OutlinedTextField(
                    value = serviceQuery,
                    onValueChange = { serviceQuery = it },
                    placeholder = { Text("Cari aplikasi (mis. TikTok, YouTube, Roblox)...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        items(filteredServices.size, key = { "svc_${filteredServices[it].id}" }) { idx ->
            val svc = filteredServices[idx]
            val active = state.parentalControl.services[svc.id] == true
            OutlinedCard(shape = RoundedCornerShape(14.dp)) {
                ListItem(
                    headlineContent = { Text(svc.name, fontWeight = FontWeight.Medium) },
                    supportingContent = { Text(svc.impact) },
                    trailingContent = {
                        Switch(
                            checked = active,
                            onCheckedChange = { target ->
                                if (target && svc.confirmOnEnable) {
                                    pendingConfirmService = svc
                                } else {
                                    onToggleService(svc.id, target, svc.name)
                                }
                            },
                        )
                    },
                )
            }
        }

        if (state.isAdvancedMode) {
            item {
                OutlinedCard(shape = RoundedCornerShape(16.dp)) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Rounded.Schedule, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text(
                                text = "Jadwal Waktu Bebas (Recreation Time)",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                        Text(
                            text = "Tentukan jam tertentu saat layanan/kategori yang diblokir tetap boleh diakses (zona waktu: ${state.parentalControl.recreation.timezone}).",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            dayLabels.forEach { (key, label) ->
                                val window = state.parentalControl.recreation.times[key]
                                FilterChip(
                                    selected = window != null,
                                    onClick = { editingDay = key to label },
                                    label = {
                                        Text(
                                            if (window != null) "$label ${window.start}-${window.end}" else label,
                                        )
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }

        if (unknownKeys.isNotEmpty()) {
            item {
                DynamicFallbackSection(
                    unknownKeys = unknownKeys,
                    valueProvider = { state.parentalControl.valueFor(it) },
                    onToggle = onToggleBool,
                )
            }
        }
    }
}

@Composable
private fun CatalogOptionToggleCard(
    option: CatalogOption,
    checked: Boolean,
    onToggle: (Boolean) -> Unit,
) {
    OutlinedCard(shape = RoundedCornerShape(14.dp)) {
        ListItem(
            headlineContent = {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(option.name, fontWeight = FontWeight.Medium)
                    if (option.isBeta) {
                        BetaBadge()
                    }
                }
            },
            supportingContent = {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(option.description)
                    if (option.impact.isNotBlank()) {
                        Text(
                            text = option.impact,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            },
            trailingContent = {
                Switch(
                    checked = checked,
                    onCheckedChange = onToggle,
                )
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RecreationTimeDialog(
    dayLabel: String,
    existing: RecreationWindow?,
    onSave: (RecreationWindow) -> Unit,
    onClear: () -> Unit,
    onDismiss: () -> Unit,
) {
    fun parseHourMinute(raw: String?, fallbackHour: Int, fallbackMinute: Int): Pair<Int, Int> {
        if (raw == null || !raw.contains(':')) return fallbackHour to fallbackMinute
        val parts = raw.split(':')
        val h = parts.getOrNull(0)?.toIntOrNull() ?: fallbackHour
        val m = parts.getOrNull(1)?.toIntOrNull() ?: fallbackMinute
        return h.coerceIn(0, 23) to m.coerceIn(0, 59)
    }

    val (sH, sM) = parseHourMinute(existing?.start, 16, 0)
    val (eH, eM) = parseHourMinute(existing?.end, 20, 0)

    val startPicker = rememberTimePickerState(initialHour = sH, initialMinute = sM, is24Hour = true)
    val endPicker = rememberTimePickerState(initialHour = eH, initialMinute = eM, is24Hour = true)
    var editingStart by remember { mutableStateOf(true) }
    var timeValidationError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Jadwal Bebas — $dayLabel") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = editingStart,
                        onClick = {
                            editingStart = true
                            timeValidationError = null
                        },
                        label = {
                            Text(
                                String.format(
                                    Locale.US,
                                    "Mulai %02d:%02d",
                                    startPicker.hour,
                                    startPicker.minute,
                                ),
                            )
                        },
                    )
                    FilterChip(
                        selected = !editingStart,
                        onClick = {
                            editingStart = false
                            timeValidationError = null
                        },
                        label = {
                            Text(
                                String.format(
                                    Locale.US,
                                    "Selesai %02d:%02d",
                                    endPicker.hour,
                                    endPicker.minute,
                                ),
                            )
                        },
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                if (editingStart) {
                    TimePicker(state = startPicker)
                } else {
                    TimePicker(state = endPicker)
                }
                timeValidationError?.let { msg ->
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val startStr = String.format(Locale.US, "%02d:%02d", startPicker.hour, startPicker.minute)
                    val endStr = String.format(Locale.US, "%02d:%02d", endPicker.hour, endPicker.minute)
                    if (startStr == endStr) {
                        timeValidationError = "Jam mulai dan selesai tidak boleh sama."
                        return@Button
                    }
                    onSave(RecreationWindow(start = startStr, end = endStr))
                },
            ) {
                Text("Simpan")
            }
        },
        dismissButton = {
            Row {
                if (existing != null) {
                    TextButton(onClick = onClear) {
                        Text("Hapus")
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text("Batal")
                }
            }
        },
    )
}
