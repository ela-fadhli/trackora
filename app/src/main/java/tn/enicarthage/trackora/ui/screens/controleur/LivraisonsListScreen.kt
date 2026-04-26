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
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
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
import tn.enicarthage.trackora.ui.components.LivraisonCard
import tn.enicarthage.trackora.ui.viewmodel.LivraisonsListViewModel
import tn.enicarthage.trackora.ui.viewmodel.SortMode

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LivraisonsListScreen(
    onOpenDelivery: (String) -> Unit,
    onOpenAbout: () -> Unit,
    onCreateNew: () -> Unit = {},
    viewModel: LivraisonsListViewModel = viewModel(factory = LivraisonsListViewModel.Factory)
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var sortMenuOpen by remember { mutableStateOf(false) }
    var livreurMenuOpen by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Trackora — Livraisons") },
                actions = {
                    IconButton(onClick = { sortMenuOpen = true }) {
                        Icon(Icons.Filled.Sort, contentDescription = "Trier")
                    }
                    DropdownMenu(expanded = sortMenuOpen, onDismissRequest = { sortMenuOpen = false }) {
                        SortMode.values().forEach { mode ->
                            DropdownMenuItem(
                                text = { Text("Trier par ${mode.label.lowercase()}") },
                                onClick = {
                                    viewModel.setSort(mode); sortMenuOpen = false
                                }
                            )
                        }
                    }
                    IconButton(onClick = onOpenAbout) {
                        Icon(Icons.Filled.Info, contentDescription = "À propos")
                    }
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
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DatePickerField(
                    value = state.date,
                    onValueChange = viewModel::setDate
                )
                IconButton(onClick = { livreurMenuOpen = true }) {
                    Icon(Icons.Filled.Sort, contentDescription = "Filtrer livreur")
                }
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
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = state.etatFilter == null,
                    onClick = { viewModel.setEtatFilter(null) },
                    label = { Text("Tous") }
                )
                EtatLivraison.entries.forEach { etat ->
                    FilterChip(
                        selected = state.etatFilter == etat,
                        onClick = { viewModel.setEtatFilter(etat) },
                        label = { Text(etat.label) }
                    )
                }
            }

            state.error?.let { msg ->
                tn.enicarthage.trackora.ui.components.ErrorRow(
                    message = msg,
                    onRetry = viewModel::refresh
                )
            }
            val rows = viewModel.visibleRows()
            PullToRefreshBox(
                isRefreshing = state.loading,
                onRefresh = viewModel::refresh,
                modifier = Modifier.fillMaxSize()
            ) {
                if (rows.isEmpty() && !state.loading) {
                    EmptyState(
                        icon = Icons.Filled.Inventory2,
                        title = "Aucune livraison pour cette date",
                        subtitle = "Where delivery meets visibility."
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(rows, key = { it.livraison.nocde }) { row ->
                            LivraisonCard(
                                livraison = row.livraison,
                                livreurName = row.livreurName,
                                clientName = row.clientName,
                                clientCity = row.clientCity,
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
