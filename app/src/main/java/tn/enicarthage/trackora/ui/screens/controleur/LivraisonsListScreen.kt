package tn.enicarthage.trackora.ui.screens.controleur

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import tn.enicarthage.trackora.data.model.EtatLivraison
import tn.enicarthage.trackora.ui.components.DatePickerField
import tn.enicarthage.trackora.ui.components.EmptyState
import tn.enicarthage.trackora.ui.components.ErrorRow
import tn.enicarthage.trackora.ui.components.LivraisonCard
import tn.enicarthage.trackora.ui.components.TopBarProfileMenu
import tn.enicarthage.trackora.ui.viewmodel.DateRangeMode
import tn.enicarthage.trackora.ui.viewmodel.LivraisonsListViewModel
import tn.enicarthage.trackora.ui.viewmodel.SortMode

private val MODEPAYS = listOf("espèces", "chèque", "carte bancaire", "virement")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LivraisonsListScreen(
    onOpenDelivery: (String) -> Unit,
    onCreateNew: () -> Unit = {},
    viewModel: LivraisonsListViewModel = viewModel(factory = LivraisonsListViewModel.Factory)
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var sortMenuOpen by remember { mutableStateOf(false) }
    var livreurMenuOpen by remember { mutableStateOf(false) }
    var modepayMenuOpen by remember { mutableStateOf(false) }
    val rows = viewModel.visibleRows()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Livraisons") },
                actions = {
                    IconButton(onClick = { sortMenuOpen = true }) {
                        Icon(Icons.AutoMirrored.Filled.Sort, contentDescription = "Trier")
                    }
                    DropdownMenu(expanded = sortMenuOpen, onDismissRequest = { sortMenuOpen = false }) {
                        SortMode.values().forEach { mode ->
                            DropdownMenuItem(
                                text = { Text("Trier par ${mode.label.lowercase()}") },
                                onClick = { viewModel.setSort(mode); sortMenuOpen = false }
                            )
                        }
                    }
                    TopBarProfileMenu()
                }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onCreateNew,
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text("Nouvelle livraison") }
            )
        }
    ) { padding: PaddingValues ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            OutlinedTextField(
                value = state.query,
                onValueChange = viewModel::setQuery,
                placeholder = { Text("Rechercher (commande, client, livreur...)") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                trailingIcon = {
                    if (state.query.isNotBlank()) {
                        IconButton(onClick = { viewModel.setQuery("") }) {
                            Icon(Icons.Filled.Clear, contentDescription = "Effacer")
                        }
                    }
                },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            )

            if (state.query.isBlank() && state.recent.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    state.recent.forEach { q ->
                        AssistChip(
                            onClick = { viewModel.pickRecent(q) },
                            label = { Text(q) },
                            colors = AssistChipDefaults.assistChipColors()
                        )
                    }
                }
            }

            // Etat multi-select
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = state.etatFilters.isEmpty(),
                    onClick = { viewModel.clearEtatFilters() },
                    label = { Text("Tous") }
                )
                EtatLivraison.entries.forEach { etat ->
                    FilterChip(
                        selected = etat in state.etatFilters,
                        onClick = { viewModel.toggleEtat(etat) },
                        label = { Text(etat.label) }
                    )
                }
            }

            // Date range
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DateRangeMode.entries.forEach { mode ->
                    FilterChip(
                        selected = state.rangeMode == mode,
                        onClick = { viewModel.setRange(mode) },
                        label = { Text(mode.label) }
                    )
                }
            }
            if (state.rangeMode == DateRangeMode.CUSTOM) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DatePickerField(
                        value = state.customFrom,
                        onValueChange = { viewModel.setCustomRange(it, state.customTo) },
                        modifier = Modifier.weight(1f)
                    )
                    DatePickerField(
                        value = state.customTo,
                        onValueChange = { viewModel.setCustomRange(state.customFrom, it) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Livreur + modepay dropdowns
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AssistChip(
                    onClick = { livreurMenuOpen = true },
                    label = {
                        Text(state.livreurs.firstOrNull { it.idpers == state.livreurFilter }?.fullName
                            ?: "Tous les livreurs")
                    }
                )
                DropdownMenu(expanded = livreurMenuOpen, onDismissRequest = { livreurMenuOpen = false }) {
                    DropdownMenuItem(
                        text = { Text("Tous les livreurs") },
                        onClick = { viewModel.setLivreurFilter(null); livreurMenuOpen = false }
                    )
                    state.livreurs.forEach { p ->
                        DropdownMenuItem(
                            text = { Text(p.fullName) },
                            onClick = { viewModel.setLivreurFilter(p.idpers); livreurMenuOpen = false }
                        )
                    }
                }
                AssistChip(
                    onClick = { modepayMenuOpen = true },
                    label = { Text(state.modepayFilter ?: "Tous les paiements") }
                )
                DropdownMenu(expanded = modepayMenuOpen, onDismissRequest = { modepayMenuOpen = false }) {
                    DropdownMenuItem(
                        text = { Text("Tous les paiements") },
                        onClick = { viewModel.setModepayFilter(null); modepayMenuOpen = false }
                    )
                    MODEPAYS.forEach { mp ->
                        DropdownMenuItem(
                            text = { Text(mp) },
                            onClick = { viewModel.setModepayFilter(mp); modepayMenuOpen = false }
                        )
                    }
                }
            }

            if (state.filtersActive) {
                Text(
                    text = "${rows.size} résultats",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                )
            }

            state.error?.let { msg ->
                ErrorRow(message = msg, onRetry = viewModel::refresh)
            }

            PullToRefreshBox(
                isRefreshing = state.loading,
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
                            icon = Icons.Filled.Inventory2,
                            title = "Aucune livraison pour cette période",
                            subtitle = "Where delivery meets visibility."
                        )
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(rows, key = { it.livraison.nocde }) { row ->
                            LivraisonCard(
                                livraison = row.livraison,
                                livreurName = row.livreur?.fullName ?: row.livraison.livreur,
                                clientName = row.client?.fullName ?: "",
                                clientCity = row.client?.villeclt ?: "",
                                montantTotal = row.total,
                                onClick = { onOpenDelivery(row.livraison.nocde) }
                            )
                        }
                    }
                }
            }
        }
    }
}
