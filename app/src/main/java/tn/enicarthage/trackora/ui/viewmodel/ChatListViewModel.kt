package tn.enicarthage.trackora.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import tn.enicarthage.trackora.TrackoraApp
import tn.enicarthage.trackora.data.model.Message
import tn.enicarthage.trackora.data.model.Personnel
import tn.enicarthage.trackora.data.repository.MessageRepository
import tn.enicarthage.trackora.data.repository.PersonnelRepository
import tn.enicarthage.trackora.data.repository.UserSession

data class Conversation(
    val otherId: String,
    val otherName: String,
    val otherRole: String,
    val lastMessage: Message,
    val unreadCount: Int
)

data class ChatListUiState(
    val conversations: List<Conversation> = emptyList(),
    val loading: Boolean = true,
    val error: String? = null
)

class ChatListViewModel(
    private val messageRepository: MessageRepository,
    private val personnelRepository: PersonnelRepository,
    private val session: UserSession
) : ViewModel() {

    private val _state = MutableStateFlow(ChatListUiState())
    val state: StateFlow<ChatListUiState> = _state.asStateFlow()

    init {
        observe()
    }

    private fun observe() {
        val me = session.current?.idpers ?: return
        viewModelScope.launch {
            try {
                messageRepository.observeAllForUser(me).collect { messages ->
                    val byOther = messages.groupBy { msg ->
                        if (msg.senderId == me) msg.receiverId else msg.senderId
                    }
                    val conversations = byOther.mapNotNull { (otherId, msgs) ->
                        val other = personnelRepository.getById(otherId) ?: return@mapNotNull null
                        val last = msgs.maxByOrNull { it.timestamp } ?: return@mapNotNull null
                        val unread = msgs.count { it.receiverId == me && !it.read }
                        Conversation(
                            otherId = otherId,
                            otherName = other.fullName,
                            otherRole = if (other.codeposte == "CTR") "Contrôleur" else "Livreur",
                            lastMessage = last,
                            unreadCount = unread
                        )
                    }.sortedByDescending { it.lastMessage.timestamp }
                    _state.value = _state.value.copy(conversations = conversations, loading = false)
                }
            } catch (e: Exception) {
                _state.value = _state.value.copy(loading = false, error = e.message ?: "Erreur de chargement")
            }
        }
    }

    companion object {
        val Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                val c = TrackoraApp.get().container
                return ChatListViewModel(c.messageRepository, c.personnelRepository, c.session) as T
            }
        }
    }
}
