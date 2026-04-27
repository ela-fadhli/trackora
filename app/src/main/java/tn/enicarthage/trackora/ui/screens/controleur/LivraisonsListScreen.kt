package tn.enicarthage.trackora.ui.screens.controleur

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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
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
    val rows = viewModel.visibleRows()
    var sortMenuOpen by remember { mutableStateOf(false) }
    var filtersOpen by remember { mutableStateOf(false) }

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
                    BadgedBox(
                        badge = {
                            if (state.activeFilterCount > 0) {
                                Badge { Text(state.activeFilterCount.toString()) }
                            }
                        }
                    ) {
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
                onClick = onCreateNew,
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text("Nouvelle livraison") }
            )
        }
    ) { padding: PaddingValues ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {

            // ---- Search bar (always visible, slim) ----
            OutlinedTextField(
                value = state.query,
                onValueChange = viewModel::setQuery,
                placeholder = { Text("Rechercher une livraison, un client, un livreur...") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                trailingIcon = {
                    if (state.query.isNotBlank()) {
                        IconButton(onClick = { viewModel.setQuery("") }) {
                            Icon(Icons.Filled.Clear, contentDescription = "Effacer")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            )

            // ---- Recent searches (only when query is empty and we have history) ----
            if (state.query.isBlank() && state.recent.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Récent :",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    state.recent.forEach { q ->
                        AssistChip(
                            onClick = { viewModel.pickRecent(q) },
                            label = { Text(q) }
                        )
                    }
                }
            }

            // ---- Active filter chips (concise summary, dismissible) ----
            if (state.activeFilterCount > 0) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (state.rangeMode != DateRangeMode.TODAY) {
                        ActiveFilterChip(
                            icon = Icons.Filled.CalendarToday,
                            label = state.rangeMode.label,
                            onClear = { viewModel.setRange(DateRangeMode.TODAY) }
                        )
                    }
                    state.etatFilters.forEach { etat ->
                        ActiveFilterChip(
                            label = etat.label,
                            onClear = { viewModel.toggleEtat(etat) }
                        )
                    }
                    state.livreurFilter?.let { id ->
                        val name = state.livreurs.firstOrNull { it.idpers == id }?.fullName ?: id
                        ActiveFilterChip(
                            icon = Icons.Filled.Person,
                            label = name,
                            onClear = { viewModel.setLivreurFilter(null) }
                        )
                    }
                    state.modepayFilter?.let { mp ->
                        ActiveFilterChip(
                            icon = Icons.Filled.Payments,
                            label = mp,
                            onClear = { viewModel.setModepayFilter(null) }
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                    AssistChip(
                        onClick = viewModel::clearAllFilters,
                        label = { Text("Réinitialiser") },
                        leadingIcon = { Icon(Icons.Filled.Close, contentDescription = null,
                            modifier = Modifier.size(16.dp)) }
                    )
                }
            }

            // ---- Result count when filtering ----
            if (state.filtersActive) {
                Text(
                    text = "${rows.size} résultat${if (rows.size > 1) "s" else ""}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                )
            }

            state.error?.let { msg ->
                ErrorRow(message = msg, onRetry = viewModel::refresh)
            }

            // ---- The list takes the rest ----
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

    if (filtersOpen) {
        FilterSheet(
            state = state,
            onDismiss = { filtersOpen = false },
            onToggleEtat = viewModel::toggleEtat,
            onClearEtats = viewModel::clearEtatFilters,
            onSetLivreur = viewModel::setLivreurFilter,
            onSetModepay = viewModel::setModepayFilter,
            onSetRange = viewModel::setRange,
            onSetCustomRange = viewModel::setCustomRange,
            onClearAll = viewModel::clearAllFilters
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ActiveFilterChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    onClear: () -> Unit
) {
    InputChip(
        selected = true,
        onClick = onClear,
        label = { Text(label, style = MaterialTheme.typography.labelMedium) },
        leadingIcon = icon?.let {
            { Icon(it, contentDescription = null, modifier = Modifier.size(16.dp)) }
        },
        trailingIcon = {
            Icon(Icons.Filled.Close, contentDescription = "Retirer le filtre",
                modifier = Modifier.size(16.dp))
        },
        colors = InputChipDefaults.inputChipColors(
            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
        )
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun FilterSheet(
    state: tn.enicarthage.trackora.ui.viewmodel.LivraisonsListUiState,
    onDismiss: () -> Unit,
    onToggleEtat: (EtatLivraison) -> Unit,
    onClearEtats: () -> Unit,
    onSetLivreur: (String?) -> Unit,
    onSetModepay: (String?) -> Unit,
    onSetRange: (DateRangeMode) -> Unit,
    onSetCustomRange: (String, String) -> Unit,
    onClearAll: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Filtres", style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f))
                if (state.activeFilterCount > 0) {
                    OutlinedButton(onClick = onClearAll) {
                        Text("Réinitialiser")
                    }
                }
            }

            FilterSection("Période") {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DateRangeMode.entries.forEach { mode ->
                        FilterChip(
                            selected = state.rangeMode == mode,
                            onClick = { onSetRange(mode) },
                            label = { Text(mode.label) }
                        )
                    }
                }
                if (state.rangeMode == DateRangeMode.CUSTOM) {
                    Spacer(Modifier.height(4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DatePickerField(
                            value = state.customFrom,
                            onValueChange = { onSetCustomRange(it, state.customTo) },
                            modifier = Modifier.weight(1f)
                        )
                        DatePickerField(
                            value = state.customTo,
                            onValueChange = { onSetCustomRange(state.customFrom, it) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            HorizontalDivider()

            FilterSection("État") {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = state.etatFilters.isEmpty(),
                        onClick = onClearEtats,
                        label = { Text("Tous") }
                    )
                    EtatLivraison.entries.forEach { etat ->
                        FilterChip(
                            selected = etat in state.etatFilters,
                            onClick = { onToggleEtat(etat) },
                            label = { Text(etat.label) }
                        )
                    }
                }
            }

            HorizontalDivider()

            FilterSection("Livreur") {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = state.livreurFilter == null,
                        onClick = { onSetLivreur(null) },
                        label = { Text("Tous") }
                    )
                    state.livreurs.forEach { p ->
                        FilterChip(
                            selected = state.livreurFilter == p.idpers,
                            onClick = { onSetLivreur(p.idpers) },
                            label = { Text(p.fullName) }
                        )
                    }
                }
            }

            HorizontalDivider()

            FilterSection("Mode de paiement") {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = state.modepayFilter == null,
                        onClick = { onSetModepay(null) },
                        label = { Text("Tous") }
                    )
                    MODEPAYS.forEach { mp ->
                        FilterChip(
                            selected = state.modepayFilter == mp,
                            onClick = { onSetModepay(mp) },
                            label = { Text(mp) }
                        )
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
            Button(
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Fermer")
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun FilterSection(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary
        )
        content()
    }
}
