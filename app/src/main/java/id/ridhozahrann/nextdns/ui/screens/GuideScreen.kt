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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import id.ridhozahrann.nextdns.core.util.formatLocationLabel
import id.ridhozahrann.nextdns.core.util.formatRelativeSyncTime
import id.ridhozahrann.nextdns.core.util.formatUnknownApiKey
import id.ridhozahrann.nextdns.core.util.openUrlInBrowser
import id.ridhozahrann.nextdns.data.guide.GuideSource
import id.ridhozahrann.nextdns.data.guide.YokoffingDomainPack
import id.ridhozahrann.nextdns.data.guide.YokoffingGuideData
import id.ridhozahrann.nextdns.data.guide.YokoffingTier
import id.ridhozahrann.nextdns.data.guide.YokoffingToggleItem
import id.ridhozahrann.nextdns.data.model.DomainListType
import id.ridhozahrann.nextdns.data.model.FeatureMetadata
import id.ridhozahrann.nextdns.data.model.RiskLevel
import id.ridhozahrann.nextdns.ui.components.ConfirmChangeDialog
import id.ridhozahrann.nextdns.ui.components.SkeletonList
import id.ridhozahrann.nextdns.ui.state.AppUiState

private enum class GuideFilter(val label: String) {
    ALL("Semua"),
    DIFF("Belum Sesuai"),
    OPTIONAL("Opsional"),
    LISTS_AND_TLDS("Daftar & TLD"),
}

private data class EvaluatedToggle(
    val item: YokoffingToggleItem,
    val resolvedApiKey: String?,
    val catalogMetadata: FeatureMetadata?,
    val targetValue: Boolean,
    val currentValue: Boolean?,
) {
    val isActionable: Boolean get() = resolvedApiKey != null
    val isMatched: Boolean get() = currentValue != null && currentValue == targetValue
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun GuideScreen(
    state: AppUiState,
    onRefreshProfile: () -> Unit,
    onAutoSyncGuideIfStale: () -> Unit,
    onSyncGuideFromGitHub: () -> Unit,
    onSelectTier: (YokoffingTier) -> Unit,
    onToggleSectionBool: (section: String, key: String, newValue: Boolean, title: String) -> Unit,
    onToggleBlocklist: (id: String, enabled: Boolean, title: String) -> Unit,
    onToggleNative: (id: String, enabled: Boolean, title: String) -> Unit,
    onUpdateLogLocation: (String) -> Unit,
    onToggleTld: (tld: String, blocked: Boolean) -> Unit,
    onApplyTldPack: (tlds: List<String>, blockAll: Boolean) -> Unit,
    onApplyDomainPack: (pack: YokoffingDomainPack, enable: Boolean) -> Unit,
    onApplyBlocklistTier: (YokoffingTier) -> Unit,
    onApplyFullGuide: (tier: YokoffingTier, includeTlds: Boolean, includeEssentialAllowlist: Boolean) -> Unit,
) {
    val context = LocalContext.current
    val guide = state.yokoffingGuide
    val tier = state.selectedYokoffingTier

    var selectedFilter by rememberSaveable { mutableStateOf(GuideFilter.ALL) }
    var showApplyAllDialog by remember { mutableStateOf(false) }
    var expandTlds by rememberSaveable { mutableStateOf(false) }
    var expandTroubleshootingPacks by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        onAutoSyncGuideIfStale()
    }

    if (!state.hasLoadedProfileData && state.isLoadingConfig) {
        SkeletonList(count = 4)
        return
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
                Text(text = state.configError, style = MaterialTheme.typography.bodyLarge)
                Button(onClick = onRefreshProfile) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.padding(end = 6.dp))
                    Text("Muat Ulang")
                }
            }
        }
        return
    }

    // Evaluate all toggles against live profile state
    val evaluatedToggles = remember(
        guide.toggles,
        tier,
        state.catalog,
        state.security,
        state.privacy,
        state.parentalControl,
        state.settings,
    ) {
        val claimedKeysBySection = guide.toggles
            .filter { !it.apiKey.isNullOrBlank() }
            .groupBy { it.section }
            .mapValues { (_, items) -> items.mapNotNull { it.apiKey }.toSet() }

        guide.toggles.map { item ->
            val liveKeys = when (item.section) {
                "security" -> state.security.boolToggles.keys
                "privacy" -> state.privacy.boolToggles.keys
                "parentalControl" -> state.parentalControl.boolToggles.keys
                "settings" -> state.settings.boolToggles.keys
                else -> emptySet()
            }
            val claimed = claimedKeysBySection[item.section].orEmpty()
            val excluded = if (item.apiKey.isNullOrBlank()) claimed else emptySet()
            val resolvedKey = item.resolveApiKey(liveKeys, excluded)
            val currentVal = if (resolvedKey != null) {
                when (item.section) {
                    "security" -> state.security.valueFor(resolvedKey)
                    "privacy" -> state.privacy.valueFor(resolvedKey)
                    "parentalControl" -> state.parentalControl.valueFor(resolvedKey)
                    "settings" -> state.settings.valueFor(resolvedKey)
                    else -> null
                }
            } else {
                null
            }
            val catalogMeta = resolvedKey?.let { state.catalog.findFeature(item.section, it) }
            EvaluatedToggle(
                item = item,
                resolvedApiKey = resolvedKey,
                catalogMetadata = catalogMeta,
                targetValue = item.targetValueFor(tier),
                currentValue = currentVal,
            )
        }
    }

    val blocklistPlan = guide.blocklistPlanFor(tier)
    val activeBlocklists = state.privacy.activeBlocklistIds
    val conflictingManagedBlocklists = remember(activeBlocklists, blocklistPlan) {
        activeBlocklists.filter { id ->
            id !in blocklistPlan.recommendedBlocklistIds && (
                (blocklistPlan.removeNextDnsRecommended && id == "nextdns-recommended") ||
                    id in YokoffingGuideData.MANAGED_HAGEZI_AND_DEFAULT_BLOCKLISTS
                )
        }.sorted()
    }
    val blocklistsMatched = blocklistPlan.recommendedBlocklistIds.all { it in activeBlocklists } &&
        conflictingManagedBlocklists.isEmpty()

    val recommendedLoc = guide.recommendedLogLocation
    val logLocationMatched = recommendedLoc == null ||
        recommendedLoc.equals(state.settings.logLocation, ignoreCase = true)

    val actionableToggles = evaluatedToggles.filter { it.isActionable }
    val matchedToggleCount = actionableToggles.count { it.isMatched }
    val totalScoreItems = actionableToggles.size + 1 + (if (recommendedLoc != null) 1 else 0)
    val matchedScoreItems = matchedToggleCount +
        (if (blocklistsMatched) 1 else 0) +
        (if (recommendedLoc != null && logLocationMatched) 1 else 0)
    val mismatchCount = (totalScoreItems - matchedScoreItems).coerceAtLeast(0)

    val activeTldSet = state.security.normalizedTldSet()
    val blockedGuideTldCount = guide.recommendedTlds.count { it in activeTldSet }

    val dashboardUrl = state.activeProfile?.id?.let { "https://my.nextdns.io/$it" } ?: "https://my.nextdns.io"

    if (showApplyAllDialog) {
        ApplyYokoffingDialog(
            tier = tier,
            mismatchCount = mismatchCount,
            recommendedLogLocation = recommendedLoc,
            tldCount = guide.recommendedTlds.size,
            blockedTldCount = blockedGuideTldCount,
            hasEssentialAllowlist = guide.allowlistPacks.any { it.isEssential },
            onConfirm = { includeTlds, includeAllow ->
                showApplyAllDialog = false
                onApplyFullGuide(tier, includeTlds, includeAllow)
            },
            onDismiss = { showApplyAllDialog = false },
        )
    }

    val visibleToggles = remember(evaluatedToggles, selectedFilter) {
        when (selectedFilter) {
            GuideFilter.ALL -> evaluatedToggles
            GuideFilter.DIFF -> evaluatedToggles.filter { it.isActionable && !it.isMatched }
            GuideFilter.OPTIONAL -> evaluatedToggles.filter { it.item.isOptional }
            GuideFilter.LISTS_AND_TLDS -> emptyList()
        }
    }

    val sectionOrder = listOf(
        "security" to "Keamanan (Security)",
        "privacy" to "Privasi (Privacy)",
        "parentalControl" to "Kontrol Orang Tua (Parental Control)",
        "settings" to "Setelan (Settings)",
    )

    val essentialPacks = remember(guide.allowlistPacks, guide.denylistPacks) {
        guide.allowlistPacks.filter { it.isEssential } + guide.denylistPacks
    }
    val troubleshootingPacks = remember(guide.allowlistPacks) {
        guide.allowlistPacks.filterNot { it.isEssential }
    }

    PullToRefreshBox(
        isRefreshing = state.isLoadingConfig || state.isSyncingGuide,
        onRefresh = {
            onRefreshProfile()
            onSyncGuideFromGitHub()
        },
        modifier = Modifier.fillMaxSize(),
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // 1. Header Card: GitHub Sync Status + Compliance Score + Tier Selector + 1-Tap Apply
            item(key = "hero_card") {
                OutlinedCard(shape = RoundedCornerShape(18.dp)) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top,
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = "Panduan Yokoffing",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    val isOnlineSource = guide.source != GuideSource.BUNDLED
                                    Icon(
                                        imageVector = if (isOnlineSource) Icons.Rounded.CloudDone else Icons.Rounded.CloudOff,
                                        contentDescription = null,
                                        tint = if (isOnlineSource) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(15.dp),
                                    )
                                    Text(
                                        text = "${guide.source.label} • ${formatRelativeSyncTime(guide.lastSyncedAtMillis)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                OutlinedButton(
                                    onClick = onSyncGuideFromGitHub,
                                    enabled = !state.isSyncingGuide,
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                ) {
                                    if (state.isSyncingGuide) {
                                        CircularProgressIndicator(
                                            strokeWidth = 2.dp,
                                            modifier = Modifier
                                                .padding(end = 6.dp)
                                                .size(14.dp),
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Rounded.Sync,
                                            contentDescription = null,
                                            modifier = Modifier
                                                .padding(end = 4.dp)
                                                .size(16.dp),
                                        )
                                    }
                                    Text("Update", style = MaterialTheme.typography.labelMedium)
                                }
                                TextButton(
                                    onClick = { openUrlInBrowser(context, guide.repoUrl) },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                        contentDescription = "Buka GitHub Yokoffing",
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                        }

                        // Compliance progress
                        val progress = if (totalScoreItems > 0) {
                            matchedScoreItems.toFloat() / totalScoreItems.toFloat()
                        } else {
                            0f
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "Kesesuaian Profil (${tier.label})",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    text = "$matchedScoreItems / $totalScoreItems sesuai",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = if (mismatchCount == 0) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.tertiary
                                    },
                                )
                            }
                            LinearProgressIndicator(
                                progress = { progress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp),
                            )
                        }

                        // Tier selector
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            YokoffingTier.entries.forEachIndexed { index, itemTier ->
                                SegmentedButton(
                                    selected = tier == itemTier,
                                    onClick = { onSelectTier(itemTier) },
                                    shape = SegmentedButtonDefaults.itemShape(
                                        index = index,
                                        count = YokoffingTier.entries.size,
                                    ),
                                ) {
                                    Text(itemTier.shortLabel, maxLines = 1)
                                }
                            }
                        }

                        Text(
                            text = tier.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )

                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.Top,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Info,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier
                                        .padding(top = 1.dp)
                                        .size(16.dp),
                                )
                                Text(
                                    text = "Tenang, tier Aman (Set & Forget) menjaga WhatsApp & notifikasi harian tetap lancar. Jika suatu aplikasi terganggu, buka tab Log > Diblokir lalu izinkan dalam 1 ketukan.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }

                        Button(
                            onClick = { showApplyAllDialog = true },
                            enabled = !state.isApplyingGuidePreset,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            if (state.isApplyingGuidePreset) {
                                CircularProgressIndicator(
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier
                                        .padding(end = 8.dp)
                                        .size(16.dp),
                                )
                                Text("Menerapkan Rekomendasi...")
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.AutoFixHigh,
                                    contentDescription = null,
                                    modifier = Modifier
                                        .padding(end = 8.dp)
                                        .size(18.dp),
                                )
                                Text(
                                    if (mismatchCount > 0) {
                                        "Terapkan Rekomendasi ($mismatchCount opsi)"
                                    } else {
                                        "Profil Sudah Sesuai • Terapkan Opsi Lain"
                                    },
                                )
                            }
                        }
                    }
                }
            }

            // 2. Filter Chips
            item(key = "filter_chips") {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(GuideFilter.entries.size) { idx ->
                        val filter = GuideFilter.entries[idx]
                        val label = if (filter == GuideFilter.DIFF && mismatchCount > 0) {
                            "${filter.label} ($mismatchCount)"
                        } else {
                            filter.label
                        }
                        FilterChip(
                            selected = selectedFilter == filter,
                            onClick = { selectedFilter = filter },
                            label = { Text(label) },
                        )
                    }
                }
            }

            // 3. Blocklists Section (shown in ALL, LISTS_AND_TLDS, or DIFF if mismatched)
            val showBlocklistCard = selectedFilter == GuideFilter.ALL ||
                selectedFilter == GuideFilter.LISTS_AND_TLDS ||
                (selectedFilter == GuideFilter.DIFF && !blocklistsMatched)

            if (showBlocklistCard) {
                item(key = "blocklist_card") {
                    BlocklistRecommendationCard(
                        tier = tier,
                        recommendedIds = blocklistPlan.recommendedBlocklistIds,
                        conflictingIds = conflictingManagedBlocklists,
                        removeNextDnsRecommended = blocklistPlan.removeNextDnsRecommended,
                        rationale = blocklistPlan.rationale,
                        activeBlocklistIds = activeBlocklists,
                        blocklistsMatched = blocklistsMatched,
                        catalogNames = state.catalog.blocklists.associate { it.id to it.name },
                        onToggleBlocklist = onToggleBlocklist,
                        onApplyTierBlocklists = { onApplyBlocklistTier(tier) },
                    )
                }
            }

            // 4. Toggle Sections
            if (selectedFilter != GuideFilter.LISTS_AND_TLDS) {
                for ((sectionKey, sectionTitle) in sectionOrder) {
                    val sectionItems = visibleToggles.filter { it.item.section == sectionKey }
                    val showLogLocCard = sectionKey == "settings" &&
                        recommendedLoc != null &&
                        (selectedFilter == GuideFilter.ALL ||
                            (selectedFilter == GuideFilter.DIFF && !logLocationMatched))

                    if (sectionItems.isEmpty() && !showLogLocCard) continue

                    item(key = "sec_header_$sectionKey") {
                        Text(
                            text = sectionTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(top = 6.dp),
                        )
                    }

                    if (showLogLocCard) {
                        item(key = "log_location_card") {
                            LogLocationRecommendationCard(
                                currentLocation = state.settings.logLocation,
                                recommendedLocation = recommendedLoc!!,
                                matched = logLocationMatched,
                                onApply = { onUpdateLogLocation(recommendedLoc) },
                            )
                        }
                    }

                    items(sectionItems.size, key = { "gt_${sectionItems[it].item.id}" }) { idx ->
                        val evaluated = sectionItems[idx]
                        YokoffingToggleCard(
                            evaluated = evaluated,
                            onToggle = { target ->
                                evaluated.resolvedApiKey?.let { key ->
                                    onToggleSectionBool(evaluated.item.section, key, target, evaluated.item.title)
                                }
                            },
                            onOpenWebDashboard = { openUrlInBrowser(context, dashboardUrl) },
                        )
                    }
                }
            }

            // 5. TLDs, Native Tracking, Denylist & Allowlist Packs
            val showListsAndTlds = selectedFilter == GuideFilter.ALL ||
                selectedFilter == GuideFilter.LISTS_AND_TLDS ||
                selectedFilter == GuideFilter.OPTIONAL

            if (showListsAndTlds) {
                // 24 Abused TLDs
                if (guide.recommendedTlds.isNotEmpty()) {
                    item(key = "tlds_card") {
                        TldPackCard(
                            tlds = guide.recommendedTlds,
                            activeTlds = activeTldSet,
                            expanded = expandTlds,
                            onToggleExpand = { expandTlds = !expandTlds },
                            onToggleTld = onToggleTld,
                            onApplyAll = { blockAll -> onApplyTldPack(guide.recommendedTlds, blockAll) },
                        )
                    }
                }

                // Native Tracking Brands (Optional)
                if (guide.recommendedNativeBrands.isNotEmpty()) {
                    item(key = "native_brands_card") {
                        NativeBrandsCard(
                            brandIds = guide.recommendedNativeBrands,
                            activeNativeIds = state.privacy.activeNativeIds,
                            catalogNames = state.catalog.natives.associate { it.id to it.name },
                            onToggleNative = onToggleNative,
                        )
                    }
                }

                // Essential Allowlist & Denylist Packs
                if (essentialPacks.isNotEmpty()) {
                    item(key = "header_essential_packs") {
                        Text(
                            text = "Paket Denylist & Allowlist Utama",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(top = 6.dp),
                        )
                    }
                    items(essentialPacks.size, key = { "ep_${essentialPacks[it].id}" }) { idx ->
                        val pack = essentialPacks[idx]
                        val activeDomains = when (pack.listType) {
                            DomainListType.DENYLIST -> state.denylist
                            DomainListType.ALLOWLIST -> state.allowlist
                        }.filter { it.active }.map { it.id.lowercase() }.toSet()

                        DomainPackCard(
                            pack = pack,
                            activeDomainsLower = activeDomains,
                            onTogglePack = { enable -> onApplyDomainPack(pack, enable) },
                        )
                    }
                }

                // Optional Troubleshooting Allowlist Packs (from <details> in Yokoffing README)
                if (troubleshootingPacks.isNotEmpty()) {
                    item(key = "troubleshooting_packs_header") {
                        OutlinedCard(
                            shape = RoundedCornerShape(16.dp),
                            onClick = { expandTroubleshootingPacks = !expandTroubleshootingPacks },
                        ) {
                            ListItem(
                                headlineContent = {
                                    Text(
                                        text = "Allowlist Troubleshooting (${troubleshootingPacks.size} paket)",
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                },
                                supportingContent = {
                                    Text("Aktifkan hanya jika perangkat atau aplikasi tertentu (Apple, Windows, Xiaomi, Zoom, YouTube History, dll.) terganggu blocklist ketat.")
                                },
                                trailingContent = {
                                    Icon(
                                        imageVector = if (expandTroubleshootingPacks) {
                                            Icons.Rounded.ExpandLess
                                        } else {
                                            Icons.Rounded.ExpandMore
                                        },
                                        contentDescription = null,
                                    )
                                },
                            )
                        }
                    }

                    if (expandTroubleshootingPacks) {
                        val activeAllowLower = state.allowlist
                            .filter { it.active }
                            .map { it.id.lowercase() }
                            .toSet()
                        items(troubleshootingPacks.size, key = { "tp_${troubleshootingPacks[it].id}" }) { idx ->
                            val pack = troubleshootingPacks[idx]
                            DomainPackCard(
                                pack = pack,
                                activeDomainsLower = activeAllowLower,
                                onTogglePack = { enable -> onApplyDomainPack(pack, enable) },
                            )
                        }
                    }
                }
            }

            if (selectedFilter == GuideFilter.DIFF && mismatchCount == 0) {
                item(key = "all_matched_empty") {
                    OutlinedCard(shape = RoundedCornerShape(16.dp)) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(36.dp),
                            )
                            Text(
                                text = "Semua setelan utama sudah sesuai!",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = "Profil Anda sudah mengikuti rekomendasi Yokoffing untuk tier ${tier.label}.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun YokoffingToggleCard(
    evaluated: EvaluatedToggle,
    onToggle: (Boolean) -> Unit,
    onOpenWebDashboard: () -> Unit,
) {
    val item = evaluated.item
    val targetWord = if (evaluated.targetValue) "ON" else "OFF"
    var pendingConfirmTarget by remember { mutableStateOf<Boolean?>(null) }

    pendingConfirmTarget?.let { target ->
        val meta = evaluated.catalogMetadata
        ConfirmChangeDialog(
            title = if (target) "Aktifkan ${item.title}?" else "Matikan ${item.title}?",
            message = meta?.confirmMessage
                ?: "Perubahan ini dapat memengaruhi koneksi atau keamanan internet Anda.",
            confirmLabel = if (target) "Ya, Aktifkan" else "Ya, Matikan",
            isDestructive = !target || meta?.riskLevel == RiskLevel.STRICT,
            onConfirm = {
                pendingConfirmTarget = null
                onToggle(target)
            },
            onDismiss = { pendingConfirmTarget = null },
        )
    }

    OutlinedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        StatusPill(
                            text = "Saran: $targetWord",
                            containerColor = if (evaluated.targetValue) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            },
                            contentColor = if (evaluated.targetValue) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )

                        if (evaluated.isActionable) {
                            StatusPill(
                                text = if (evaluated.isMatched) "Sesuai" else "Belum sesuai",
                                containerColor = if (evaluated.isMatched) {
                                    MaterialTheme.colorScheme.secondaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant
                                },
                                contentColor = if (evaluated.isMatched) {
                                    MaterialTheme.colorScheme.onSecondaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                            )
                        } else {
                            StatusPill(
                                text = "Manual di Web",
                                containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                            )
                        }

                        if (item.isOptional) {
                            StatusPill(
                                text = "Opsional",
                                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }

                        if (item.isNewFromGitHub) {
                            Surface(
                                color = MaterialTheme.colorScheme.tertiaryContainer,
                                contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                                shape = RoundedCornerShape(8.dp),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        modifier = Modifier.size(12.dp),
                                    )
                                    Text(
                                        text = "Baru di GitHub",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                        }
                    }
                }

                if (evaluated.isActionable && evaluated.currentValue != null) {
                    Switch(
                        checked = evaluated.currentValue,
                        onCheckedChange = { target ->
                            if (evaluated.catalogMetadata?.needsConfirmation(target) == true) {
                                pendingConfirmTarget = target
                            } else {
                                onToggle(target)
                            }
                        },
                    )
                } else {
                    OutlinedButton(
                        onClick = onOpenWebDashboard,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    ) {
                        Text("Web", style = MaterialTheme.typography.labelMedium)
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                            contentDescription = null,
                            modifier = Modifier
                                .padding(start = 4.dp)
                                .size(14.dp),
                        )
                    }
                }
            }

            Text(
                text = item.rationale,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            if (!evaluated.isActionable) {
                Text(
                    text = "Opsi ini belum tersedia di REST API NextDNS. Atur langsung di dashboard web NextDNS.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.tertiary,
                )
            }
        }
    }
}

@Composable
private fun BlocklistRecommendationCard(
    tier: YokoffingTier,
    recommendedIds: List<String>,
    conflictingIds: List<String>,
    removeNextDnsRecommended: Boolean,
    rationale: String,
    activeBlocklistIds: Set<String>,
    blocklistsMatched: Boolean,
    catalogNames: Map<String, String>,
    onToggleBlocklist: (id: String, enabled: Boolean, title: String) -> Unit,
    onApplyTierBlocklists: () -> Unit,
) {
    val displayIds = buildList {
        addAll(recommendedIds)
        addAll(conflictingIds)
        if (removeNextDnsRecommended) add("nextdns-recommended")
    }.distinct()

    OutlinedCard(shape = RoundedCornerShape(16.dp)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Blocklists — ${tier.label}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = rationale,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                StatusPill(
                    text = if (blocklistsMatched) "Sesuai" else "Belum sesuai",
                    containerColor = if (blocklistsMatched) {
                        MaterialTheme.colorScheme.secondaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant
                    },
                    contentColor = if (blocklistsMatched) {
                        MaterialTheme.colorScheme.onSecondaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }

            HorizontalDivider()

            displayIds.forEach { id ->
                val active = id in activeBlocklistIds
                val shouldBeActive = id in recommendedIds
                val name = catalogNames[id] ?: formatUnknownApiKey(id)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 8.dp),
                    ) {
                        Text(text = name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                        Text(
                            text = if (shouldBeActive) {
                                "Saran Yokoffing: Aktifkan"
                            } else {
                                "Saran Yokoffing: Nonaktifkan (digantikan tier ${tier.shortLabel})"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (active == shouldBeActive) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )
                    }
                    Switch(
                        checked = active,
                        onCheckedChange = { target -> onToggleBlocklist(id, target, name) },
                    )
                }
            }

            if (!blocklistsMatched) {
                OutlinedButton(
                    onClick = onApplyTierBlocklists,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Sesuaikan Blocklist ke Tier ${tier.label}")
                }
            }
        }
    }
}

@Composable
private fun LogLocationRecommendationCard(
    currentLocation: String?,
    recommendedLocation: String,
    matched: Boolean,
    onApply: () -> Unit,
) {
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
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = "Lokasi Penyimpanan Log",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = "Saat ini: ${formatLocationLabel(currentLocation)} • Saran Yokoffing: ${formatLocationLabel(recommendedLocation)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (matched) {
                StatusPill(
                    text = "Sesuai",
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                )
            } else {
                OutlinedButton(onClick = onApply) {
                    Text("Ubah")
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TldPackCard(
    tlds: List<String>,
    activeTlds: Set<String>,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onToggleTld: (String, Boolean) -> Unit,
    onApplyAll: (Boolean) -> Unit,
) {
    val activeCount = tlds.count { it in activeTlds }

    OutlinedCard(shape = RoundedCornerShape(16.dp)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Blokir TLD Rawan Penyalahgunaan (${tlds.size})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = "$activeCount / ${tlds.size} TLD aktif • Opsional (lewati bila ingin set-and-forget).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                TextButton(onClick = onToggleExpand) {
                    Text(if (expanded) "Tutup" else "Pilih")
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { onApplyAll(true) },
                    enabled = activeCount < tlds.size,
                    modifier = Modifier.weight(1f),
                ) {
                    Text("Blokir Semua")
                }
                OutlinedButton(
                    onClick = { onApplyAll(false) },
                    enabled = activeCount > 0,
                    modifier = Modifier.weight(1f),
                ) {
                    Text("Buka Semua")
                }
            }

            if (expanded) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    tlds.forEach { tld ->
                        val isBlocked = tld in activeTlds
                        FilterChip(
                            selected = isBlocked,
                            onClick = { onToggleTld(tld, !isBlocked) },
                            label = { Text(".$tld") },
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NativeBrandsCard(
    brandIds: List<String>,
    activeNativeIds: Set<String>,
    catalogNames: Map<String, String>,
    onToggleNative: (id: String, enabled: Boolean, title: String) -> Unit,
) {
    OutlinedCard(shape = RoundedCornerShape(16.dp)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = "Native Tracking Protection (Opsional)",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = "Pilih hanya merek perangkat yang Anda gunakan. Opsional jika sudah memakai blocklist HaGeZi.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                brandIds.forEach { id ->
                    val active = id in activeNativeIds
                    val label = catalogNames[id] ?: formatUnknownApiKey(id)
                    FilterChip(
                        selected = active,
                        onClick = { onToggleNative(id, !active, label) },
                        label = { Text(label) },
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DomainPackCard(
    pack: YokoffingDomainPack,
    activeDomainsLower: Set<String>,
    onTogglePack: (Boolean) -> Unit,
) {
    var expanded by rememberSaveable(pack.id) { mutableStateOf(false) }
    val activeCount = pack.domains.count { it.lowercase() in activeDomainsLower }
    val allActive = activeCount == pack.domains.size && pack.domains.isNotEmpty()

    OutlinedCard(shape = RoundedCornerShape(16.dp)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = pack.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        StatusPill(
                            text = pack.listType.label,
                            containerColor = if (pack.listType == DomainListType.ALLOWLIST) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.errorContainer
                            },
                            contentColor = if (pack.listType == DomainListType.ALLOWLIST) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onErrorContainer
                            },
                        )
                        StatusPill(
                            text = "$activeCount/${pack.domains.size} aktif",
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (pack.isEssential) {
                            StatusPill(
                                text = "Disarankan",
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                        }
                        if (pack.isCaution) {
                            StatusPill(
                                text = "Hati-hati",
                                containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                            )
                        }
                    }
                }
                Switch(
                    checked = allActive,
                    onCheckedChange = onTogglePack,
                )
            }

            Text(
                text = pack.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (pack.domains.size == 1) {
                        pack.domains.first()
                    } else {
                        "${pack.domains.size} domain dalam paket ini"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
                if (pack.domains.size > 1) {
                    TextButton(
                        onClick = { expanded = !expanded },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                    ) {
                        Text(if (expanded) "Sembunyikan" else "Lihat domain")
                    }
                }
            }

            if (expanded && pack.domains.size > 1) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        pack.domains.forEach { domain ->
                            val isActive = domain.lowercase() in activeDomainsLower
                            Text(
                                text = "${if (isActive) "✓" else "•"} $domain",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isActive) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ApplyYokoffingDialog(
    tier: YokoffingTier,
    mismatchCount: Int,
    recommendedLogLocation: String?,
    tldCount: Int,
    blockedTldCount: Int,
    hasEssentialAllowlist: Boolean,
    onConfirm: (includeTlds: Boolean, includeEssentialAllowlist: Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    var includeTlds by remember { mutableStateOf(tier == YokoffingTier.STRICT) }
    var includeEssentialAllow by remember { mutableStateOf(hasEssentialAllowlist) }
    val logLocText = recommendedLogLocation?.let { ", dan lokasi log ${formatLocationLabel(it)}" } ?: ""

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Rounded.AutoFixHigh,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
        },
        title = { Text("Terapkan Panduan Yokoffing?") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "Akan menyesuaikan $mismatchCount setelan (toggle Security/Privacy/Parental/Settings, blocklist tier ${tier.label}$logLocText). Anda tetap dapat menekan Urungkan (Undo) setelahnya.",
                    style = MaterialTheme.typography.bodyMedium,
                )
                if (tldCount > 0) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Checkbox(
                            checked = includeTlds,
                            onCheckedChange = { includeTlds = it },
                        )
                        Column(modifier = Modifier.padding(start = 4.dp)) {
                            Text(
                                text = "Blokir $tldCount TLD berisiko ($blockedTldCount/$tldCount aktif)",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                            )
                            Text(
                                text = "Opsional; lewati bila ingin konfigurasi set-and-forget.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                if (hasEssentialAllowlist) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Checkbox(
                            checked = includeEssentialAllow,
                            onCheckedChange = { includeEssentialAllow = it },
                        )
                        Column(modifier = Modifier.padding(start = 4.dp)) {
                            Text(
                                text = "Izinkan nextdns.io di Allowlist",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                            )
                            Text(
                                text = "Mencegah akses NextDNS ikut terblokir blocklist ketat.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    shape = RoundedCornerShape(10.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = "Fitur baru yang hanya tersedia di web dashboard NextDNS tidak diubah otomatis agar profil tetap aman.",
                            style = MaterialTheme.typography.labelSmall,
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onConfirm(includeTlds, includeEssentialAllow) }) {
                Text("Terapkan Sekarang")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal")
            }
        },
    )
}

@Composable
private fun StatusPill(
    text: String,
    containerColor: androidx.compose.ui.graphics.Color,
    contentColor: androidx.compose.ui.graphics.Color,
) {
    Surface(
        color = containerColor,
        contentColor = contentColor,
        shape = RoundedCornerShape(8.dp),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
        )
    }
}
