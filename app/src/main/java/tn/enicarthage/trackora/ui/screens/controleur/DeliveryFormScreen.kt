package tn.enicarthage.trackora.ui.screens.controleur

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import tn.enicarthage.trackora.data.model.EtatLivraison
import tn.enicarthage.trackora.ui.components.DatePickerField
import tn.enicarthage.trackora.ui.components.LoadingBox
import tn.enicarthage.trackora.ui.viewmodel.DeliveryFormViewModel

private val MODEPAYS = listOf("espèces", "chèque", "carte bancaire", "virement")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeliveryFormScreen(
    onBack: () -> Unit,
    viewModel: DeliveryFormViewModel = viewModel(factory = DeliveryFormViewModel.Factory)
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }

    LaunchedEffect(state.saved) { if (state.saved) onBack() }
    LaunchedEffect(state.error) {
        state.error?.let { snackbar.showSnackbar(it); viewModel.consumeError() }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (state.isEdit) "Modifier la livraison" else "Nouvelle livraison") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Retour")
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbar) }
    ) { padding: PaddingValues ->
        if (state.loading) { LoadingBox(modifier = Modifier.padding(padding)); return@Scaffold }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (!state.isEdit) {
                CommandeDropdown(
                    selected = state.nocde,
                    options = state.availableCommandes.map { it.nocde to "${it.nocde} (${it.datecde})" },
                    label = "Numéro de commande",
                    onSelect = viewModel::setNocde
                )
                if (state.availableCommandes.isEmpty()) {
                    Text(
                        "Toutes les commandes ont déjà une livraison.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            } else {
                OutlinedTextField(
                    value = state.nocde,
                    onValueChange = {},
                    enabled = false,
                    label = { Text("Numéro de commande") },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            CommandeDropdown(
                selected = state.livreurId,
                options = state.activeLivreurs.map { it.idpers to it.fullName },
                label = "Livreur",
                onSelect = viewModel::setLivreur
            )

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                DatePickerField(
                    value = state.dateliv,
                    onValueChange = viewModel::setDate,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = state.ordreLiv.toString(),
                    onValueChange = { v -> v.toIntOrNull()?.let(viewModel::setOrdre) },
                    label = { Text("Ordre") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            CommandeDropdown(
                selected = state.modepay,
                options = MODEPAYS.map { it to it },
                label = "Mode de paiement",
                onSelect = viewModel::setModepay
            )

            CommandeDropdown(
                selected = state.etat.raw,
                options = EtatLivraison.entries.map { it.raw to it.label },
                label = "État initial",
                onSelect = { raw -> viewModel.setEtat(EtatLivraison.fromRaw(raw)) }
            )

            if (state.etat.requiresReason) {
                OutlinedTextField(
                    value = state.remarques,
                    onValueChange = viewModel::setRemarques,
                    label = { Text("Raison (obligatoire)") },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Spacer(Modifier.height(8.dp))
            Button(
                onClick = viewModel::save,
                enabled = state.canSave && !state.saving && (state.isEdit || state.availableCommandes.isNotEmpty()),
                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)
            ) {
                Text(if (state.saving) "Enregistrement..." else "Enregistrer")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CommandeDropdown(
    selected: String,
    options: List<Pair<String, String>>,
    label: String,
    onSelect: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val displayed = options.firstOrNull { it.first == selected }?.second ?: selected

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded }
    ) {
        OutlinedTextField(
            value = displayed,
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            trailingIcon = { Icon(Icons.Filled.ArrowDropDown, contentDescription = null) },
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor()
        )
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            options.forEach { (value, label) ->
                DropdownMenuItem(
                    text = { Text(label) },
                    onClick = { onSelect(value); expanded = false }
                )
            }
        }
    }
    @Suppress("UNUSED_EXPRESSION") ExposedDropdownMenuDefaults
}
