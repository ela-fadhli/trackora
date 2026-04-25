package tn.enicarthage.trackora.ui.viewmodel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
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
import tn.enicarthage.trackora.util.Constants

data class ChatConversationUiState(
    val me: String = "",
    val other: Personnel? = null,
    val messages: List<Message> = emptyList(),
    val draft: String = "",
    val urgent: Boolean = false,
    val commandeRef: String = "",
    val clientTel: String = "",
    val loading: Boolean = true,
    val sending: Boolean = false,
    val error: String? = null
)

class ChatConversationViewModel(
    savedStateHandle: SavedStateHandle,
    private val messageRepository: MessageRepository,
    private val personnelRepository: PersonnelRepository,
    private val session: UserSession
) : ViewModel() {

    private val _state = MutableStateFlow(ChatConversationUiState())
    val state: StateFlow<ChatConversationUiState> = _state.asStateFlow()

    init {
        val otherId = savedStateHandle.get<String>("otherId").orEmpty()
        val cmd = savedStateHandle.get<String>("commandeRef").orEmpty()
        val tel = savedStateHandle.get<String>("clientTel").orEmpty()
        val urgent = savedStateHandle.get<Boolean>("urgent") ?: false
        val me = session.current?.idpers.orEmpty()

        _state.value = _state.value.copy(
            me = me,
            commandeRef = java.net.URLDecoder.decode(cmd, "UTF-8"),
            clientTel = java.net.URLDecoder.decode(tel, "UTF-8"),
            urgent = urgent
        )

        viewModelScope.launch {
            try {
                val other = personnelRepository.getById(otherId)
                _state.value = _state.value.copy(other = other)
            } catch (_: Exception) {}
        }
        viewModelScope.launch {
            try {
                messageRepository.observeConversation(me, otherId).collect { msgs ->
                    _state.value = _state.value.copy(messages = msgs, loading = false)
                }
            } catch (e: Exception) {
                _state.value = _state.value.copy(loading = false, error = e.message ?: "Erreur de chargement")
            }
        }
        viewModelScope.launch {
            try { messageRepository.markConversationRead(me, otherId) } catch (_: Exception) {}
        }
    }

    fun setDraft(v: String) { _state.value = _state.value.copy(draft = v) }
    fun setUrgent(v: Boolean) { _state.value = _state.value.copy(urgent = v) }

    fun send() {
        val s = _state.value
        val text = s.draft.trim()
        val other = s.other ?: return
        if (text.isBlank()) return
        _state.value = s.copy(sending = true)
        viewModelScope.launch {
            try {
                messageRepository.send(
                    senderId = s.me,
                    receiverId = other.idpers,
                    content = text,
                    type = if (s.urgent) Constants.MESSAGE_TYPE_URGENCE else Constants.MESSAGE_TYPE_INFO,
                    commandeRef = if (s.urgent) s.commandeRef else "",
                    clientTel = if (s.urgent) s.clientTel else ""
                ).getOrThrow()
                _state.value = _state.value.copy(sending = false, draft = "", urgent = false)
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    sending = false,
                    error = e.message ?: "Échec de l'envoi"
                )
            }
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val handle = createSavedStateHandle()
                val c = TrackoraApp.get().container
                ChatConversationViewModel(handle, c.messageRepository, c.personnelRepository, c.session)
            }
        }
    }
}
