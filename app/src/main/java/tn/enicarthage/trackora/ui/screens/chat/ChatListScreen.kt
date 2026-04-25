package tn.enicarthage.trackora.ui.screens.chat

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Message
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Badge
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import tn.enicarthage.trackora.ui.components.EmptyState
import tn.enicarthage.trackora.ui.theme.LocalStatusPalette
import tn.enicarthage.trackora.ui.viewmodel.ChatListViewModel
import tn.enicarthage.trackora.ui.viewmodel.Conversation
import tn.enicarthage.trackora.util.Constants
import tn.enicarthage.trackora.util.DateUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatListScreen(
    onOpenChat: (String) -> Unit,
    onOpenAbout: () -> Unit,
    viewModel: ChatListViewModel = viewModel(factory = ChatListViewModel.Factory)
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Messages") },
                actions = {
                    IconButton(onClick = onOpenAbout) {
                        Icon(Icons.Filled.Info, contentDescription = "À propos")
                    }
                }
            )
        }
    ) { padding: PaddingValues ->
        if (state.conversations.isEmpty() && !state.loading) {
            EmptyState(
                icon = Icons.AutoMirrored.Filled.Message,
                title = "Aucun message",
                subtitle = "Stay in sync. Stay in control.",
                modifier = Modifier.fillMaxSize().padding(padding)
            )
            return@Scaffold
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(state.conversations, key = { it.otherId }) { conv ->
                ConversationRow(conv = conv, onClick = { onOpenChat(conv.otherId) })
            }
        }
    }
}

@Composable
private fun ConversationRow(conv: Conversation, onClick: () -> Unit) {
    val palette = LocalStatusPalette.current
    val urgent = conv.lastMessage.type == Constants.MESSAGE_TYPE_URGENCE

    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (urgent) {
                Icon(
                    Icons.Filled.WarningAmber, contentDescription = null,
                    tint = palette.urgent, modifier = Modifier.size(24.dp).padding(end = 4.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = conv.otherName,
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "  · ${conv.otherRole}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = conv.lastMessage.content,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (urgent) palette.urgent else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = DateUtils.formatTime(conv.lastMessage.timestamp),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (conv.unreadCount > 0) {
                    Badge { Text(conv.unreadCount.toString()) }
                }
            }
        }
    }
}
