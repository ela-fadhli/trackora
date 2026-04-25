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
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import tn.enicarthage.trackora.ui.viewmodel.SearchViewModel
import tn.enicarthage.trackora.util.DateUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(
    onOpenDelivery: (String) -> Unit,
    onOpenAbout: () -> Unit,
    viewModel: SearchViewModel = viewModel(factory = SearchViewModel.Factory)
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var livreurMenuOpen by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Recherche") },
                actions = {
                    IconButton(onClick = onOpenAbout) {
                        Icon(Icons.Filled.Info, contentDescription = "À propos")
                    }
                }
            )
        }
    ) { padding: PaddingValues ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            OutlinedTextField(
                value = state.query,
                onValueChange = viewModel::onQueryChange,
                placeholder = { Text("Numéro commande, client ou livreur") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                trailingIcon = {
                    if (state.query.isNotBlank()) {
                        IconButton(onClick = { viewModel.onQueryChange("") }) {
                            Icon(Icons.Filled.Clear, contentDescription = "Effacer")
                        }
                    }
                },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DatePickerField(
                    value = state.date ?: DateUtils.today(),
                    onValueChange = { viewModel.setDate(it) }
                )
                IconButton(onClick = { livreurMenuOpen = true }) {
                    Icon(Icons.Filled.Search, contentDescription = "Livreur")
                }
                DropdownMenu(expanded = livreurMenuOpen, onDismissRequest = { livreurMenuOpen = false }) {
                    DropdownMenuItem(
                        text = { Text("Tous les livreurs") },
                        onClick = { viewModel.setLivreur(null); livreurMenuOpen = false }
                    )
                    state.livreurs.forEach { p ->
                        DropdownMenuItem(
                            text = { Text(p.fullName) },
                            onClick = { viewModel.setLivreur(p.idpers); livreurMenuOpen = false }
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = state.etatFilter == null,
                    onClick = { viewModel.setEtat(null) },
                    label = { Text("Tous états") }
                )
                EtatLivraison.entries.forEach { etat ->
                    FilterChip(
                        selected = state.etatFilter == etat,
                        onClick = { viewModel.setEtat(etat) },
                        label = { Text(etat.label) }
                    )
                }
            }

            if (state.results.isEmpty() && !state.loading) {
                EmptyState(
                    icon = Icons.Filled.Search,
                    title = "Aucun résultat",
                    subtitle = "From dispatch to doorstep — connected."
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(state.results, key = { it.livraison.nocde }) { row ->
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
