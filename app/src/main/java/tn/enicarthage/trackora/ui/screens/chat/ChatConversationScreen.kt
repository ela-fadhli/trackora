package tn.enicarthage.trackora.ui.screens.chat

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import tn.enicarthage.trackora.data.model.Message
import tn.enicarthage.trackora.ui.theme.LocalStatusPalette
import tn.enicarthage.trackora.ui.viewmodel.ChatConversationViewModel
import tn.enicarthage.trackora.util.Constants
import tn.enicarthage.trackora.util.DateUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatConversationScreen(
    otherId: String,
    initialCommandeRef: String = "",
    initialClientTel: String = "",
    initialUrgent: Boolean = false,
    onBack: () -> Unit,
    viewModel: ChatConversationViewModel = viewModel(
        factory = ChatConversationViewModel.Factory,
        key = "chat-$otherId-$initialCommandeRef-$initialUrgent"
    )
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()

    LaunchedEffect(state.messages.size) {
        if (state.messages.isNotEmpty()) {
            listState.animateScrollToItem(state.messages.size - 1)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(state.other?.fullName ?: "Conversation",
                            style = MaterialTheme.typography.titleMedium)
                        if (state.other != null) {
                            Text(
                                if (state.other!!.codeposte == "CTR") "Contrôleur" else "Livreur",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Retour")
                    }
                }
            )
        }
    ) { padding: PaddingValues ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            LazyColumn(
                modifier = Modifier.fillMaxWidth().weight(1f),
                state = listState,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(state.messages, key = { it.id }) { msg ->
                    MessageBubble(msg = msg, isMine = msg.senderId == state.me)
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        Icons.Filled.WarningAmber,
                        contentDescription = null,
                        tint = if (state.urgent) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        "Message urgent",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (state.urgent) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.weight(1f))
                    Switch(
                        checked = state.urgent,
                        onCheckedChange = viewModel::setUrgent
                    )
                }
                if (state.urgent && (state.commandeRef.isNotBlank() || state.clientTel.isNotBlank())) {
                    Text(
                        buildString {
                            if (state.commandeRef.isNotBlank()) append("Commande : ${state.commandeRef}")
                            if (state.commandeRef.isNotBlank() && state.clientTel.isNotBlank()) append(" · ")
                            if (state.clientTel.isNotBlank()) append("Client : ${state.clientTel}")
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error
                    )
                    Spacer(Modifier.height(4.dp))
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = state.draft,
                        onValueChange = viewModel::setDraft,
                        placeholder = { Text("Écrire un message...") },
                        modifier = Modifier.weight(1f).heightIn(min = 56.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    IconButton(
                        onClick = viewModel::send,
                        enabled = state.draft.isNotBlank() && !state.sending,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.Send,
                            contentDescription = "Envoyer",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MessageBubble(msg: Message, isMine: Boolean) {
    val palette = LocalStatusPalette.current
    val urgent = msg.type == Constants.MESSAGE_TYPE_URGENCE
    val context = LocalContext.current

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 320.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(
                    if (isMine) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.surfaceVariant
                )
                .let { m ->
                    if (urgent) m.border(2.dp, palette.urgent, RoundedCornerShape(14.dp)) else m
                }
                .padding(12.dp)
        ) {
            if (urgent) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Filled.WarningAmber, contentDescription = null,
                        tint = palette.urgent, modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        "URGENT",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = palette.urgent
                    )
                }
                Spacer(Modifier.height(4.dp))
            }
            Text(
                msg.content,
                style = MaterialTheme.typography.bodyMedium,
                color = if (isMine) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
            )
            if (urgent && (msg.commandeRef.isNotBlank() || msg.clientTel.isNotBlank())) {
                Spacer(Modifier.height(4.dp))
                if (msg.commandeRef.isNotBlank()) {
                    Text(
                        "Commande : ${msg.commandeRef}",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isMine) MaterialTheme.colorScheme.onPrimary else palette.urgent
                    )
                }
                if (msg.clientTel.isNotBlank()) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color.Transparent),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Filled.Phone, contentDescription = null,
                            modifier = Modifier.size(14.dp),
                            tint = if (isMine) MaterialTheme.colorScheme.onPrimary else palette.urgent
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            msg.clientTel,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isMine) MaterialTheme.colorScheme.onPrimary else palette.urgent,
                            modifier = Modifier.clip(RoundedCornerShape(4.dp))
                        )
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
            Text(
                DateUtils.formatTime(msg.timestamp),
                style = MaterialTheme.typography.labelSmall,
                color = if (isMine) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.7f)
                       else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
    @Suppress("UNUSED_EXPRESSION") context
}
