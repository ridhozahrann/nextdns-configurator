package id.ridhozahrann.nextdns.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import id.ridhozahrann.nextdns.data.model.DomainListType
import id.ridhozahrann.nextdns.ui.components.SkeletonList
import id.ridhozahrann.nextdns.ui.components.verticalLazyScrollbar
import id.ridhozahrann.nextdns.ui.state.AppUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ListsScreen(
    state: AppUiState,
    onSelectListType: (DomainListType) -> Unit,
    onSearchChange: (String) -> Unit,
    onRefresh: () -> Unit,
    onAddDomain: (type: DomainListType, domain: String, onError: (String) -> Unit) -> Unit,
    onToggleDomain: (type: DomainListType, domain: String, active: Boolean) -> Unit,
    onDeleteDomain: (type: DomainListType, domain: String) -> Unit,
) {
    var showAddDialog by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    LaunchedEffect(state.activeListType) {
        listState.scrollToItem(0)
    }

    if (showAddDialog) {
        AddDomainDialog(
            listType = state.activeListType,
            onDismiss = { showAddDialog = false },
            onSubmit = { domain, onError ->
                var hadError = false
                onAddDomain(state.activeListType, domain) { msg ->
                    hadError = true
                    onError(msg)
                }
                if (!hadError) {
                    showAddDialog = false
                }
            },
        )
    }

    val sourceList = when (state.activeListType) {
        DomainListType.DENYLIST -> state.denylist
        DomainListType.ALLOWLIST -> state.allowlist
    }
    val filteredList = remember(sourceList, state.listSearchQuery) {
        val q = state.listSearchQuery.trim()
        if (q.isEmpty()) sourceList
        else sourceList.filter { it.id.contains(q, ignoreCase = true) }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showAddDialog = true },
                icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                text = { Text("Tambah Domain") },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    DomainListType.entries.forEachIndexed { idx, type ->
                        SegmentedButton(
                            selected = state.activeListType == type,
                            onClick = { onSelectListType(type) },
                            shape = SegmentedButtonDefaults.itemShape(
                                index = idx,
                                count = DomainListType.entries.size,
                            ),
                            icon = {
                                Icon(
                                    imageVector = if (type == DomainListType.DENYLIST) {
                                        Icons.Rounded.Block
                                    } else {
                                        Icons.Rounded.CheckCircleOutline
                                    },
                                    contentDescription = null,
                                )
                            },
                        ) {
                            Text(
                                text = if (type == DomainListType.DENYLIST) {
                                    "Denylist (${state.denylist.size})"
                                } else {
                                    "Allowlist (${state.allowlist.size})"
                                },
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = state.listSearchQuery,
                    onValueChange = onSearchChange,
                    placeholder = { Text("Cari domain di ${state.activeListType.label}...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (state.listSearchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchChange("") }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Bersihkan")
                            }
                        }
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            if (state.isLoadingLists && sourceList.isEmpty()) {
                SkeletonList(count = 4)
                return@Column
            }

            PullToRefreshBox(
                isRefreshing = state.isLoadingLists,
                onRefresh = onRefresh,
                modifier = Modifier.fillMaxSize(),
            ) {
                if (filteredList.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(24.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = if (state.listSearchQuery.isBlank()) {
                                    "Belum ada domain di ${state.activeListType.label}"
                                } else {
                                    "Tidak ditemukan domain yang cocok"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Medium,
                            )
                            Text(
                                text = if (state.activeListType == DomainListType.DENYLIST) {
                                    "Tambahkan domain iklan atau situs yang ingin diblokir khusus."
                                } else {
                                    "Tambahkan domain tepercaya agar tidak ikut terblokir oleh filter lain."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalLazyScrollbar(listState),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            bottom = 88.dp,
                        ),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(filteredList, key = { "${state.activeListType.name}_${it.id}" }) { rule ->
                            OutlinedCard(shape = RoundedCornerShape(14.dp)) {
                                ListItem(
                                    headlineContent = {
                                        Text(
                                            text = rule.id,
                                            fontWeight = FontWeight.Medium,
                                        )
                                    },
                                    supportingContent = {
                                        Text(
                                            text = if (rule.active) {
                                                if (state.activeListType == DomainListType.DENYLIST) {
                                                    "Aktif diblokir"
                                                } else {
                                                    "Aktif diizinkan"
                                                }
                                            } else {
                                                "Dijeda sementara (tidak dihapus)"
                                            },
                                            color = if (rule.active) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                        )
                                    },
                                    trailingContent = {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Switch(
                                                checked = rule.active,
                                                onCheckedChange = {
                                                    onToggleDomain(state.activeListType, rule.id, it)
                                                },
                                            )
                                            IconButton(
                                                onClick = {
                                                    onDeleteDomain(state.activeListType, rule.id)
                                                },
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.DeleteOutline,
                                                    contentDescription = "Hapus domain",
                                                    tint = MaterialTheme.colorScheme.error,
                                                )
                                            }
                                        }
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AddDomainDialog(
    listType: DomainListType,
    onDismiss: () -> Unit,
    onSubmit: (domain: String, onError: (String) -> Unit) -> Unit,
) {
    var domainInput by rememberSaveable { mutableStateOf("") }
    var validationError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Tambah ke ${listType.label}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = if (listType == DomainListType.DENYLIST) {
                        "Masukkan nama domain yang ingin selalu diblokir (mendukung wildcard seperti *.ads.example.com)."
                    } else {
                        "Masukkan nama domain yang ingin selalu diizinkan walaupun tercantum di blocklist."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = domainInput,
                    onValueChange = {
                        domainInput = it
                        validationError = null
                    },
                    label = { Text("Nama Domain") },
                    placeholder = { Text("contoh: tracker.example.com") },
                    isError = validationError != null,
                    supportingText = validationError?.let { msg -> { Text(msg) } },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            onSubmit(domainInput) { err -> validationError = err }
                        },
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSubmit(domainInput) { err -> validationError = err }
                },
            ) {
                Text("Tambahkan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal")
            }
        },
    )
}
