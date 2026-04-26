package tn.enicarthage.trackora.ui.screens.controleur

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
import androidx.compose.material.icons.automirrored.filled.Message
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import tn.enicarthage.trackora.data.model.EtatLivraison
import tn.enicarthage.trackora.ui.components.LoadingBox
import tn.enicarthage.trackora.ui.components.StatusBadge
import tn.enicarthage.trackora.ui.theme.LocalStatusPalette
import tn.enicarthage.trackora.ui.viewmodel.DeliveryDetailViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeliveryDetailScreen(
    nocde: String,
    onBack: () -> Unit,
    onContactLivreur: (String) -> Unit,
    onEdit: (String) -> Unit = {},
    viewModel: DeliveryDetailViewModel = viewModel(
        factory = DeliveryDetailViewModel.Factory,
        key = "delivery-controleur-$nocde"
    )
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current
    val palette = LocalStatusPalette.current
    var pendingEditConfirm by remember { mutableStateOf(false) }

    LaunchedEffect(state.savedToast) {
        state.savedToast?.let { snackbar.showSnackbar(it); viewModel.consumeToast() }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Livraison ${state.nocde}") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Retour")
                    }
                },
                actions = {
                    val currentEtat = state.livraison?.let {
                        EtatLivraison.fromRaw(it.etatliv)
                    }
                    IconButton(onClick = {
                        if (currentEtat?.isTerminal == true) pendingEditConfirm = true
                        else onEdit(state.nocde)
                    }) {
                        Icon(Icons.Filled.Edit, contentDescription = "Modifier")
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbar) }
    ) { padding: PaddingValues ->
        if (state.loading) { LoadingBox(); return@Scaffold }
        val liv = state.livraison
        if (liv == null) {
            Column(Modifier.fillMaxSize().padding(padding).padding(24.dp)) {
                Text("Livraison introuvable", color = MaterialTheme.colorScheme.error)
            }
            return@Scaffold
        }
        val etat = EtatLivraison.fromRaw(liv.etatliv)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (etat.requiresReason && liv.remarques.isNotBlank()) {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = palette.urgent.copy(alpha = 0.12f)
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            Icons.Filled.WarningAmber, contentDescription = null,
                            tint = palette.urgent, modifier = Modifier.size(28.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                "Livraison ${etat.label.lowercase()}",
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.urgent
                            )
                            Text(
                                liv.remarques,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                StatusBadge(etat = etat, big = true)
                Spacer(Modifier.width(12.dp))
                Text(
                    text = liv.nocde,
                    style = MaterialTheme.typography.headlineMedium
                )
            }

            SectionCard("Commande") {
                state.commandeWithArticles?.let { cwa ->
                    KvRow("Date commande", cwa.commande.datecde)
                    KvRow("État commande", cwa.commande.etatcde)
                    Spacer(Modifier.height(8.dp))
                    Text("Articles", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(4.dp))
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
                            Text(
                                "%.2f DT".format((art?.prixV ?: 0.0) * line.qtecde),
                                style = MaterialTheme.typography.bodyMedium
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
                }
            }

            SectionCard("Livraison") {
                KvRow("Livreur", state.livreur?.fullName ?: liv.livreur)
                KvRow("Date livraison", liv.dateliv)
                KvRow("Mode de paiement", liv.modepay)
            }

            state.client?.let { client ->
                SectionCard("Client") {
                    KvRow("Nom", client.fullName)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.Phone, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = client.telclt,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .weight(1f)
                        )
                        Button(onClick = {
                            val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${client.telclt}"))
                            context.startActivity(intent)
                        }) { Text("Appeler") }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.LocationOn, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "${client.adrclt}, ${client.villeclt} ${client.code_postal}",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                    if (client.adrmail.isNotBlank()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Email, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(client.adrmail, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }

            Button(
                onClick = { onContactLivreur(liv.livreur) },
                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)
            ) {
                Icon(Icons.AutoMirrored.Filled.Message, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Contacter le livreur")
            }
            Spacer(Modifier.height(12.dp))
        }

        if (pendingEditConfirm) {
            AlertDialog(
                onDismissRequest = { pendingEditConfirm = false },
                title = { Text("Livraison terminée") },
                text = { Text("Cette livraison est terminée. Modifier quand même ?") },
                confirmButton = {
                    TextButton(onClick = {
                        pendingEditConfirm = false
                        onEdit(state.nocde)
                    }) { Text("Modifier") }
                },
                dismissButton = {
                    TextButton(onClick = { pendingEditConfirm = false }) { Text("Annuler") }
                }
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
            Text(
                title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.height(4.dp))
            content()
        }
    }
}

@Composable
private fun KvRow(key: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(key, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyMedium)
    }
}
