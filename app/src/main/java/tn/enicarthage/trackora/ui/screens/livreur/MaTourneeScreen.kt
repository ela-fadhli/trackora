package tn.enicarthage.trackora.ui.screens.livreur

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.InputChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import tn.enicarthage.trackora.data.model.EtatLivraison
import tn.enicarthage.trackora.ui.components.EmptyState
import tn.enicarthage.trackora.ui.components.LivraisonCard
import tn.enicarthage.trackora.ui.components.OfflineBanner
import tn.enicarthage.trackora.ui.components.ReasonPickerSheet
import tn.enicarthage.trackora.ui.components.SwipeableLivraisonCard
import tn.enicarthage.trackora.ui.components.TopBarProfileMenu
import tn.enicarthage.trackora.ui.viewmodel.MaTourneeViewModel
import tn.enicarthage.trackora.ui.viewmodel.TourneeSortMode
import tn.enicarthage.trackora.util.DateUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MaTourneeScreen(
    onOpenDelivery: (String) -> Unit,
    onOpenUrgentChat: () -> Unit,
    viewModel: MaTourneeViewModel = viewModel(factory = MaTourneeViewModel.Factory)
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val rows = viewModel.visibleRows()
    val snackbar = remember { SnackbarHostState() }
    var pendingReasonFor by remember { mutableStateOf<String?>(null) }
    var filtersOpen by remember { mutableStateOf(false) }

    LaunchedEffect(state.toast) {
        state.toast?.let {
            snackbar.showSnackbar(it)
            viewModel.consumeToast()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Ma tournée", style = MaterialTheme.typography.titleMedium)
                        Text(
                            DateUtils.formatDisplay(DateUtils.today()),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    BadgedBox(badge = {
                        if (state.activeFilterCount > 0) {
                            Badge { Text(state.activeFilterCount.toString()) }
                        }
                    }) {
                        IconButton(onClick = { filtersOpen = true }) {
                            Icon(Icons.Filled.FilterList, contentDescription = "Filtres")
                        }
                    }
                    TopBarProfileMenu()
                }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onOpenUrgentChat,
                icon = { Icon(Icons.Filled.WarningAmber, contentDescription = null) },
                text = { Text("Message urgent") },
                containerColor = MaterialTheme.colorScheme.error,
                contentColor = MaterialTheme.colorScheme.onError
            )
        },
        snackbarHost = { SnackbarHost(snackbar) }
    ) { padding: PaddingValues ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            if (!state.isOnline) OfflineBanner(pendingCount = state.pendingCount)

            ActiveFilterRow(
                state = state,
                onToggleEtat = viewModel::toggleEtat,
                onClearAll = viewModel::clearAll
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${rows.size} livraison${if (rows.size > 1) "s" else ""}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    Icons.AutoMirrored.Filled.Sort,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    state.sortMode.label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            PullToRefreshBox(
                isRefreshing = state.syncing,
                onRefresh = viewModel::refresh,
                modifier = Modifier.fillMaxSize()
            ) {
                if (rows.isEmpty() && !state.loading) {
                    if (state.filtersActive) {
                        EmptyState(
                            icon = Icons.Filled.SearchOff,
                            title = "Aucun résultat trouvé",
                            subtitle = "From dispatch to doorstep - connected."
                        )
                    } else {
                        EmptyState(
                            icon = Icons.AutoMirrored.Filled.Assignment,
                            title = "Aucune livraison aujourd'hui",
                            subtitle = "Where delivery meets visibility."
                        )
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(rows, key = { it.livraison.nocde }) { row ->
                            SwipeableLivraisonCard(
                                key = row.livraison.nocde,
                                onSwipeLivree = { viewModel.quickMarkLivree(row.livraison.nocde) },
                                onSwipeFailed = { pendingReasonFor = row.livraison.nocde }
                            ) {
                                LivraisonCard(
                                    livraison = row.livraison,
                                    livreurName = "",
                                    clientName = row.clientName,
                                    clientCity = row.clientCity,
                                    montantTotal = null,
                                    showOrdre = true,
                                    onClick = { onOpenDelivery(row.livraison.nocde) }
                                )
                            }
                        }
                    }
                }
            }
        }

        if (pendingReasonFor != null) {
            ReasonPickerSheet(
                onConfirm = { reason ->
                    viewModel.markFailed(pendingReasonFor!!, EtatLivraison.NON_LIVREE, reason)
                    pendingReasonFor = null
                },
                onDismiss = { pendingReasonFor = null }
            )
        }
    }

    if (filtersOpen) {
        TourneeFilterSheet(
            state = state,
            onDismiss = { filtersOpen = false },
            onToggleEtat = viewModel::toggleEtat,
            onClearEtats = viewModel::clearEtats,
            onSetSort = viewModel::setSort,
            onClearAll = viewModel::clearAll
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ActiveFilterRow(
    state: tn.enicarthage.trackora.ui.viewmodel.TourneeUiState,
    onToggleEtat: (EtatLivraison) -> Unit,
    onClearAll: () -> Unit
) {
    if (state.activeFilterCount == 0) return
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        state.etatFilters.forEach { etat ->
            InputChip(
                selected = true,
                onClick = { onToggleEtat(etat) },
                label = { Text(etat.label, style = MaterialTheme.typography.labelMedium) },
                trailingIcon = {
                    Icon(Icons.Filled.Close, contentDescription = "Retirer",
                        modifier = Modifier.size(16.dp))
                },
                colors = InputChipDefaults.inputChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            )
        }
        Spacer(Modifier.width(4.dp))
        AssistChip(
            onClick = onClearAll,
            label = { Text("Tout effacer") },
            leadingIcon = {
                Icon(Icons.Filled.Close, contentDescription = null,
                    modifier = Modifier.size(16.dp))
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun TourneeFilterSheet(
    state: tn.enicarthage.trackora.ui.viewmodel.TourneeUiState,
    onDismiss: () -> Unit,
    onToggleEtat: (EtatLivraison) -> Unit,
    onClearEtats: () -> Unit,
    onSetSort: (TourneeSortMode) -> Unit,
    onClearAll: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Filtres et tri", style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f))
                if (state.activeFilterCount > 0) {
                    OutlinedButton(onClick = onClearAll) {
                        Text("Réinitialiser")
                    }
                }
            }

            Section("État") {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = state.etatFilters.isEmpty(),
                        onClick = onClearEtats,
                        label = { Text("Tous") }
                    )
                    EtatLivraison.livreurChoices.forEach { etat ->
                        FilterChip(
                            selected = etat in state.etatFilters,
                            onClick = { onToggleEtat(etat) },
                            label = { Text(etat.label) }
                        )
                    }
                }
            }

            HorizontalDivider()

            Section("Trier par") {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TourneeSortMode.entries.forEach { mode ->
                        FilterChip(
                            selected = state.sortMode == mode,
                            onClick = { onSetSort(mode) },
                            label = { Text(mode.label) }
                        )
                    }
                }
            }

            Spacer(Modifier.size(8.dp))
            Button(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
                Text("Fermer")
            }
            Spacer(Modifier.size(8.dp))
        }
    }
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary
        )
        content()
    }
}
