package tn.enicarthage.trackora.ui.screens.livreur

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import tn.enicarthage.trackora.data.model.EtatLivraison
import tn.enicarthage.trackora.ui.components.LoadingBox
import tn.enicarthage.trackora.ui.components.ReasonPickerSheet
import tn.enicarthage.trackora.ui.components.StatusBadge
import tn.enicarthage.trackora.ui.theme.LocalStatusPalette
import tn.enicarthage.trackora.ui.viewmodel.DeliveryDetailViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LivreurDeliveryDetailScreen(
    nocde: String,
    onBack: () -> Unit,
    onUrgentChat: (String) -> Unit,
    viewModel: DeliveryDetailViewModel = viewModel(
        factory = DeliveryDetailViewModel.Factory,
        key = "delivery-livreur-$nocde"
    )
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current
    val palette = LocalStatusPalette.current

    var selectedEtat by remember { mutableStateOf<EtatLivraison?>(null) }
    var pendingReason by remember { mutableStateOf("") }
    var showReasonSheet by remember { mutableStateOf(false) }

    LaunchedEffect(state.livraison) {
        state.livraison?.let {
            if (selectedEtat == null) {
                selectedEtat = EtatLivraison.fromRaw(it.etatliv)
                pendingReason = it.remarques
            }
        }
    }

    LaunchedEffect(state.savedToast) {
        state.savedToast?.let {
            snackbar.showSnackbar(it)
            viewModel.consumeToast()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Livraison ${state.nocde}") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Retour")
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { onUrgentChat(state.nocde) },
                icon = { Icon(Icons.Filled.WarningAmber, contentDescription = null) },
                text = { Text("Urgence") },
                containerColor = MaterialTheme.colorScheme.error,
                contentColor = MaterialTheme.colorScheme.onError
            )
        }
    ) { padding: PaddingValues ->
        if (state.loading) { LoadingBox(modifier = Modifier.padding(padding)); return@Scaffold }
        val liv = state.livraison
        if (liv == null) {
            Column(
                Modifier.fillMaxSize().padding(padding).padding(24.dp)
            ) { Text("Livraison introuvable", color = MaterialTheme.colorScheme.error) }
            return@Scaffold
        }

        val currentEtat = EtatLivraison.fromRaw(liv.etatliv)
        val chosen = selectedEtat ?: currentEtat
        val reasonRequired = chosen.requiresReason
        val reasonOk = !reasonRequired || pendingReason.isNotBlank()
        val canSave = chosen != currentEtat || (reasonRequired && pendingReason != liv.remarques)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Client section
            state.client?.let { client ->
                SectionCard("Client") {
                    Text(
                        client.fullName,
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.LocationOn, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "${client.adrclt}, ${client.villeclt} ${client.code_postal}",
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${client.telclt}"))
                                context.startActivity(intent)
                            },
                            modifier = Modifier.weight(1f).heightIn(min = 52.dp)
                        ) {
                            Icon(Icons.Filled.Phone, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Appeler")
                        }
                        OutlinedButton(
                            onClick = {
                                val q = "${client.adrclt}, ${client.villeclt}, ${client.code_postal}"
                                val uri = Uri.parse("geo:0,0?q=" + Uri.encode(q))
                                val intent = Intent(Intent.ACTION_VIEW, uri).apply {
                                    setPackage("com.google.android.apps.maps")
                                }
                                runCatching { context.startActivity(intent) }
                                    .onFailure {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, uri))
                                    }
                            },
                            modifier = Modifier.weight(1f).heightIn(min = 52.dp)
                        ) {
                            Icon(Icons.Filled.Map, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Itinéraire")
                        }
                    }
                }
            }

            // Commande section
            state.commandeWithArticles?.let { cwa ->
                SectionCard("Commande ${liv.nocde}") {
                    cwa.lignes.forEach { line ->
                        val art = cwa.articles[line.refart]
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                "${art?.designation ?: line.refart} × ${line.qtecde}",
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Total", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "%.2f DT".format(cwa.total),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Text(
                        "Mode de paiement : ${liv.modepay}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // État section
            SectionCard("État de la livraison") {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    StatusBadge(etat = currentEtat, big = true)
                }
                Spacer(Modifier.height(8.dp))
                Text("Changer le statut :", style = MaterialTheme.typography.bodyMedium)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    EtatLivraison.livreurChoices.forEach { etat ->
                        FilterChip(
                            selected = chosen == etat,
                            onClick = {
                                selectedEtat = etat
                                if (etat.requiresReason) {
                                    showReasonSheet = true
                                } else {
                                    pendingReason = ""
                                }
                            },
                            label = { Text(etat.label) }
                        )
                    }
                }
                if (reasonRequired && pendingReason.isNotBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = palette.urgent.copy(alpha = 0.1f)
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Filled.WarningAmber, contentDescription = null,
                                tint = palette.urgent, modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                pendingReason,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                "Modifier",
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.urgent,
                                modifier = Modifier
                            )
                        }
                    }
                }

                if (reasonRequired && pendingReason.isBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Veuillez sélectionner une raison.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.urgent,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = { viewModel.saveStatus(chosen, pendingReason) },
                    enabled = canSave && reasonOk && !state.saving,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)
                ) {
                    Text(if (state.saving) "Enregistrement..." else "Enregistrer")
                }
            }
            Spacer(Modifier.height(72.dp))
        }

        if (showReasonSheet) {
            ReasonPickerSheet(
                onConfirm = { reason ->
                    pendingReason = reason
                    showReasonSheet = false
                },
                onDismiss = { showReasonSheet = false }
            )
        }
    }
}

@Composable
private fun SectionCard(title: String, content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(4.dp))
            content()
        }
    }
}
