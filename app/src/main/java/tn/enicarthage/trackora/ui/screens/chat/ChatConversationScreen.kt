package tn.enicarthage.trackora.ui.screens.chat

import androidx.compose.runtime.Composable
import tn.enicarthage.trackora.ui.screens.PlaceholderScreen

@Composable
fun ChatConversationScreen(
    otherId: String,
    initialCommandeRef: String = "",
    initialClientTel: String = "",
    initialUrgent: Boolean = false,
    onBack: () -> Unit
) {
    PlaceholderScreen("Conversation avec $otherId (Phase 6)")
}
