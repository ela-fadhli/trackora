package tn.enicarthage.trackora.ui.screens.controleur

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import tn.enicarthage.trackora.data.model.EtatLivraison
import tn.enicarthage.trackora.data.repository.GroupStats
import tn.enicarthage.trackora.ui.components.DatePickerField
import tn.enicarthage.trackora.ui.components.ShimmerBox
import tn.enicarthage.trackora.ui.components.TopBarProfileMenu
import tn.enicarthage.trackora.ui.theme.LocalStatusPalette
import tn.enicarthage.trackora.ui.viewmodel.DashboardViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    viewModel: DashboardViewModel = viewModel(factory = DashboardViewModel.Factory)
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val palette = LocalStatusPalette.current
    val snap = state.snapshot

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Tableau de bord") },
                actions = { TopBarProfileMenu() }
            )
        }
    ) { padding: PaddingValues ->
        PullToRefreshBox(
            isRefreshing = state.loading,
            onRefresh = viewModel::load,
            modifier = Modifier.fillMaxSize().padding(padding)
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        DatePickerField(
                            value = state.dateFrom,
                            onValueChange = { viewModel.setRange(it, state.dateTo) },
                            modifier = Modifier.weight(1f)
                        )
                        DatePickerField(
                            value = state.dateTo,
                            onValueChange = { viewModel.setRange(state.dateFrom, it) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                if (state.loading && snap == null) {
                    item { ShimmerStatCards() }
                    item { ShimmerTable() }
                    item { ShimmerTable() }
                } else {
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            StatCard(
                                title = "Total",
                                value = (snap?.total ?: 0).toString(),
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.weight(1f)
                            )
                            StatCard(
                                title = "Livrées",
                                value = "${snap?.pctLivrees ?: 0}%",
                                subtitle = "${snap?.livrees ?: 0}",
                                color = palette.livree,
                                modifier = Modifier.weight(1f)
                            )
                            StatCard(
                                title = "Non livrées",
                                value = "${snap?.pctNonLivrees ?: 0}%",
                                subtitle = "${snap?.nonLivrees ?: 0}",
                                color = palette.nonLivree,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    item {
                        GroupTable(
                            title = "Livraisons par livreur",
                            groups = snap?.parLivreur ?: emptyList()
                        )
                    }

                    item {
                        GroupTable(
                            title = "Livraisons par client",
                            groups = snap?.parClient ?: emptyList()
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatCard(
    title: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier,
    subtitle: String? = null
) {
    Card(
        modifier = modifier.height(120.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                textAlign = TextAlign.Center
            )
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                color = color,
                textAlign = TextAlign.Center,
                maxLines = 1,
                softWrap = false
            )
            Text(
                text = subtitle ?: "",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun GroupTable(title: String, groups: List<GroupStats>) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.height(12.dp))
            if (groups.isEmpty()) {
                Text(
                    "Aucune donnée pour la période",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                return@Column
            }
            Column(modifier = Modifier.horizontalScroll(rememberScrollState())) {
                TableHeader()
                groups.forEachIndexed { index, g ->
                    TableRow(g, alt = index % 2 == 1)
                    if (g.nonLivreesWithReasons.isNotEmpty()) {
                        Column(modifier = Modifier.padding(start = 16.dp, top = 4.dp, bottom = 4.dp)) {
                            g.nonLivreesWithReasons.forEach { (cmd, reason) ->
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        Icons.Filled.WarningAmber, contentDescription = null,
                                        modifier = Modifier.size(14.dp),
                                        tint = LocalStatusPalette.current.urgent
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        "$cmd : $reason",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = LocalStatusPalette.current.urgent
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TableHeader() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(vertical = 8.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            "Nom",
            modifier = Modifier.width(160.dp),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        EtatLivraison.entries.forEach { etat ->
            Box(
                modifier = Modifier
                    .defaultMinSize(minWidth = 64.dp)
                    .padding(horizontal = 4.dp)
                    .clip(RoundedCornerShape(50))
                    .background(etat.color())
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    etat.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun TableRow(g: GroupStats, alt: Boolean) {
    val bg = if (alt) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
    else MaterialTheme.colorScheme.surface
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(bg)
            .padding(vertical = 8.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = g.label,
            modifier = Modifier.width(160.dp),
            style = MaterialTheme.typography.bodyMedium,
            maxLines = 1
        )
        EtatLivraison.entries.forEach { etat ->
            val count = g.countsByEtat[etat] ?: 0
            Box(
                modifier = Modifier
                    .defaultMinSize(minWidth = 64.dp)
                    .padding(horizontal = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = count.toString(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (count > 0) etat.color() else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun ShimmerStatCards() {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        repeat(3) {
            ShimmerBox(modifier = Modifier.weight(1f), height = 120.dp)
        }
    }
}

@Composable
private fun ShimmerTable() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            ShimmerBox(modifier = Modifier.fillMaxWidth(0.5f), height = 18.dp)
            repeat(4) {
                ShimmerBox(modifier = Modifier.fillMaxWidth(), height = 24.dp)
            }
        }
    }
}
