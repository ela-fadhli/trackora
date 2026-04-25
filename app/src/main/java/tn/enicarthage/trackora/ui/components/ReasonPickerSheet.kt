package tn.enicarthage.trackora.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import tn.enicarthage.trackora.data.model.NonDeliveryReason

@OptIn(ExperimentalMaterial3Api::class, androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun ReasonPickerSheet(
    title: String = "Motif de non-livraison",
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var selected: NonDeliveryReason? by remember { mutableStateOf(null) }
    var customText by remember { mutableStateOf("") }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val resolvedReason: String = when {
        selected == NonDeliveryReason.AUTRE -> customText.trim()
        selected != null -> selected!!.label
        else -> ""
    }
    val canSave = resolvedReason.isNotBlank()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(title, style = MaterialTheme.typography.titleLarge)
            Text(
                "Une raison est obligatoire pour ce statut.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NonDeliveryReason.presets.forEach { reason ->
                    FilterChip(
                        selected = selected == reason,
                        onClick = { selected = reason },
                        label = { Text(reason.label) }
                    )
                }
                FilterChip(
                    selected = selected == NonDeliveryReason.AUTRE,
                    onClick = { selected = NonDeliveryReason.AUTRE },
                    label = { Text(NonDeliveryReason.AUTRE.label) }
                )
            }
            if (selected == NonDeliveryReason.AUTRE) {
                OutlinedTextField(
                    value = customText,
                    onValueChange = { customText = it },
                    label = { Text("Autre raison...") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = { onConfirm(resolvedReason) },
                enabled = canSave,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
            ) {
                Text("Confirmer")
            }
        }
    }
}
