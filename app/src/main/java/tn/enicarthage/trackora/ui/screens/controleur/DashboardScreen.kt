package tn.enicarthage.trackora.ui.screens.controleur

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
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
import tn.enicarthage.trackora.ui.theme.LocalStatusPalette
import tn.enicarthage.trackora.ui.viewmodel.DashboardViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    onOpenAbout: () -> Unit,
    viewModel: DashboardViewModel = viewModel(factory = DashboardViewModel.Factory)
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val palette = LocalStatusPalette.current
    val snap = state.snapshot

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Tableau de bord") },
                actions = {
                    IconButton(onClick = onOpenAbout) {
                        Icon(Icons.Filled.Info, contentDescription = "À propos")
                    }
                }
            )
        }
    ) { padding: PaddingValues ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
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
                GroupSection(
                    title = "Livraisons par livreur",
                    groups = snap?.parLivreur ?: emptyList()
                )
            }

            item {
                GroupSection(
                    title = "Livraisons par client",
                    groups = snap?.parClient ?: emptyList()
                )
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
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(16.dp).fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                color = color,
                textAlign = TextAlign.Center
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun GroupSection(title: String, groups: List<GroupStats>) {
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
            }
            groups.forEachIndexed { index, g ->
                if (index > 0) {
                    Spacer(Modifier.height(8.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                    )
                    Spacer(Modifier.height(8.dp))
                }
                GroupRow(g)
            }
        }
    }
}

@Composable
private fun GroupRow(g: GroupStats) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = g.label,
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "Total : ${g.total}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            EtatLivraison.entries.forEach { etat ->
                val count = g.countsByEtat[etat] ?: 0
                if (count > 0) {
                    EtatChip(label = "${etat.label} $count", color = etat.color())
                }
            }
        }
        if (g.nonLivreesWithReasons.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            g.nonLivreesWithReasons.forEach { (cmd, reason) ->
                Row(
                    modifier = Modifier.padding(top = 4.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        Icons.Filled.WarningAmber, contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = LocalStatusPalette.current.urgent
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "$cmd — $reason",
                        style = MaterialTheme.typography.bodySmall,
                        color = LocalStatusPalette.current.urgent
                    )
                }
            }
        }
    }
}

@Composable
private fun EtatChip(label: String, color: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(color)
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = Color.White)
    }
}

@Suppress("unused") private val _circleShape = CircleShape
