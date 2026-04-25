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
import tn.enicarthage.trackora.data.model.Client
import tn.enicarthage.trackora.data.model.Commande
import tn.enicarthage.trackora.data.model.EtatLivraison
import tn.enicarthage.trackora.data.model.LivraisonCom
import tn.enicarthage.trackora.data.model.Personnel
import tn.enicarthage.trackora.data.repository.ClientRepository
import tn.enicarthage.trackora.data.repository.CommandeRepository
import tn.enicarthage.trackora.data.repository.CommandeWithArticles
import tn.enicarthage.trackora.data.repository.LivraisonRepository
import tn.enicarthage.trackora.data.repository.MessageRepository
import tn.enicarthage.trackora.data.repository.PersonnelRepository
import tn.enicarthage.trackora.data.repository.SyncManager
import tn.enicarthage.trackora.data.repository.UserSession
import tn.enicarthage.trackora.data.remote.NetworkMonitor
import tn.enicarthage.trackora.util.Constants

data class DeliveryDetailUiState(
    val nocde: String = "",
    val livraison: LivraisonCom? = null,
    val commandeWithArticles: CommandeWithArticles? = null,
    val client: Client? = null,
    val livreur: Personnel? = null,
    val loading: Boolean = true,
    val saving: Boolean = false,
    val error: String? = null,
    val savedToast: String? = null
)

class DeliveryDetailViewModel(
    savedStateHandle: SavedStateHandle,
    private val livraisonRepository: LivraisonRepository,
    private val commandeRepository: CommandeRepository,
    private val clientRepository: ClientRepository,
    private val personnelRepository: PersonnelRepository,
    private val messageRepository: MessageRepository,
    private val networkMonitor: NetworkMonitor,
    private val session: UserSession,
    private val syncManager: SyncManager
) : ViewModel() {

    private val _state = MutableStateFlow(DeliveryDetailUiState())
    val state: StateFlow<DeliveryDetailUiState> = _state.asStateFlow()

    init {
        val nocde = savedStateHandle.get<String>("nocde").orEmpty()
        _state.value = _state.value.copy(nocde = nocde)
        load()
    }

    fun load() {
        val nocde = _state.value.nocde
        if (nocde.isBlank()) return
        _state.value = _state.value.copy(loading = true, error = null)
        viewModelScope.launch {
            try {
                val liv = livraisonRepository.getById(nocde)
                val cwa = commandeRepository.getWithArticles(nocde)
                val client = cwa?.commande?.noclt?.let { clientRepository.getById(it) }
                val livreur = liv?.livreur?.let { personnelRepository.getById(it) }
                _state.value = _state.value.copy(
                    livraison = liv,
                    commandeWithArticles = cwa,
                    client = client,
                    livreur = livreur,
                    loading = false
                )
            } catch (e: Exception) {
                _state.value = _state.value.copy(loading = false, error = e.message ?: "Erreur de chargement")
            }
        }
    }

    fun saveStatus(etat: EtatLivraison, remarques: String) {
        val nocde = _state.value.nocde
        if (nocde.isBlank()) return
        _state.value = _state.value.copy(saving = true, error = null)
        viewModelScope.launch {
            try {
                if (networkMonitor.isOnline()) {
                    livraisonRepository.updateStatus(nocde, etat, remarques).getOrThrow()
                    if (etat == EtatLivraison.NON_LIVREE) sendUrgentMessage(nocde, remarques)
                    _state.value = _state.value.copy(
                        saving = false,
                        savedToast = "Statut mis à jour",
                        livraison = _state.value.livraison?.copy(
                            etatliv = etat.raw,
                            remarques = if (etat.requiresReason) remarques else ""
                        )
                    )
                } else {
                    livraisonRepository.queueOfflineUpdate(nocde, etat, remarques)
                    _state.value = _state.value.copy(
                        saving = false,
                        savedToast = "Mise à jour enregistrée hors ligne",
                        livraison = _state.value.livraison?.copy(
                            etatliv = etat.raw,
                            remarques = if (etat.requiresReason) remarques else ""
                        )
                    )
                }
            } catch (e: Exception) {
                _state.value = _state.value.copy(saving = false, error = e.message ?: "Erreur d'enregistrement")
            }
        }
    }

    private suspend fun sendUrgentMessage(nocde: String, remarques: String) {
        val sender = session.current?.idpers ?: return
        val controleurId = personnelRepository.firstControleurId() ?: return
        if (sender == controleurId) return
        val tel = _state.value.client?.telclt.orEmpty()
        messageRepository.send(
            senderId = sender,
            receiverId = controleurId,
            content = "Commande $nocde non livrée : $remarques",
            type = Constants.MESSAGE_TYPE_URGENCE,
            commandeRef = nocde,
            clientTel = tel
        )
    }

    fun consumeToast() { _state.value = _state.value.copy(savedToast = null) }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val handle = createSavedStateHandle()
                val c = TrackoraApp.get().container
                DeliveryDetailViewModel(
                    handle, c.livraisonRepository, c.commandeRepository,
                    c.clientRepository, c.personnelRepository, c.messageRepository,
                    c.networkMonitor, c.session, c.syncManager
                )
            }
        }
    }
}
