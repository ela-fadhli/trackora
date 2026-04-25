package tn.enicarthage.trackora.ui.screens.livreur

import androidx.compose.runtime.Composable
import tn.enicarthage.trackora.ui.screens.PlaceholderScreen

@Composable
fun LivreurDeliveryDetailScreen(
    nocde: String,
    onBack: () -> Unit,
    onUrgentChat: (String) -> Unit
) {
    PlaceholderScreen("Détail livraison $nocde (Phase 5)")
}
