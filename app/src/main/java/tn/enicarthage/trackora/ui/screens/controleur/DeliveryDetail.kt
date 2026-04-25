package tn.enicarthage.trackora.ui.screens.controleur

import androidx.compose.runtime.Composable
import tn.enicarthage.trackora.ui.screens.PlaceholderScreen

@Composable
fun DeliveryDetailScreen(
    nocde: String,
    onBack: () -> Unit,
    onContactLivreur: (String) -> Unit
) {
    PlaceholderScreen("Détail livraison $nocde (Phase 4)")
}
