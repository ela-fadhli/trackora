package tn.enicarthage.trackora.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import tn.enicarthage.trackora.TrackoraApp
import tn.enicarthage.trackora.data.local.AppDatabase
import tn.enicarthage.trackora.data.local.LivraisonEntity
import tn.enicarthage.trackora.data.model.EtatLivraison
import tn.enicarthage.trackora.data.model.LivraisonCom
import tn.enicarthage.trackora.data.remote.NetworkMonitor
import tn.enicarthage.trackora.data.repository.ClientRepository
import tn.enicarthage.trackora.data.repository.CommandeRepository
import tn.enicarthage.trackora.data.repository.LivraisonRepository
import tn.enicarthage.trackora.data.repository.SyncEvent
import tn.enicarthage.trackora.data.repository.SyncManager
import tn.enicarthage.trackora.data.repository.UserSession
import tn.enicarthage.trackora.util.DateUtils

data class TourneeRow(
    val livraison: LivraisonCom,
    val clientName: String,
    val clientCity: String,
    val clientTel: String
)

enum class TourneeSortMode(val label: String) {
    ORDRE("Ordre de tournée"),
    ETAT("État"),
    CLIENT("Client")
}

data class TourneeUiState(
    val rows: List<TourneeRow> = emptyList(),
    val etatFilters: Set<EtatLivraison> = emptySet(),
    val sortMode: TourneeSortMode = TourneeSortMode.ORDRE,
    val isOnline: Boolean = true,
    val pendingCount: Int = 0,
    val syncing: Boolean = false,
    val loading: Boolean = true,
    val toast: String? = null,
    val error: String? = null
) {
    val filtersActive: Boolean get() = etatFilters.isNotEmpty()
    val activeFilterCount: Int get() = if (etatFilters.isNotEmpty()) 1 else 0
}

class MaTourneeViewModel(
    private val livraisonRepository: LivraisonRepository,
    private val commandeRepository: CommandeRepository,
    private val clientRepository: ClientRepository,
    private val db: AppDatabase,
    private val networkMonitor: NetworkMonitor,
    private val session: UserSession,
    private val syncManager: SyncManager
) : ViewModel() {

    private val _state = MutableStateFlow(TourneeUiState())
    val state: StateFlow<TourneeUiState> = _state.asStateFlow()

    val isOnline: StateFlow<Boolean> = networkMonitor.online()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), networkMonitor.isOnline())

    val pendingCount: StateFlow<Int> = db.pendingUpdateDao().getCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    init {
        observe()
        viewModelScope.launch {
            syncManager.events.collect { ev ->
                when (ev) {
                    is SyncEvent.Synced -> _state.value = _state.value.copy(toast = "${ev.count} mise${if (ev.count > 1) "s" else ""} à jour synchronisée${if (ev.count > 1) "s" else ""}")
                    is SyncEvent.Error -> _state.value = _state.value.copy(toast = ev.message)
                }
            }
        }
        viewModelScope.launch { syncManager.runSync() }
    }

    fun refresh() {
        viewModelScope.launch { syncManager.runSync() }
    }

    fun consumeToast() { _state.value = _state.value.copy(toast = null) }

    fun toggleEtat(etat: EtatLivraison) {
        val current = _state.value.etatFilters
        val next = if (etat in current) current - etat else current + etat
        _state.value = _state.value.copy(etatFilters = next)
    }
    fun clearEtats() { _state.value = _state.value.copy(etatFilters = emptySet()) }
    fun setSort(mode: TourneeSortMode) { _state.value = _state.value.copy(sortMode = mode) }
    fun clearAll() { _state.value = _state.value.copy(etatFilters = emptySet()) }

    fun visibleRows(): List<TourneeRow> {
        val s = _state.value
        var rows = s.rows
        if (s.etatFilters.isNotEmpty()) {
            rows = rows.filter { EtatLivraison.fromRaw(it.livraison.etatliv) in s.etatFilters }
        }
        return when (s.sortMode) {
            TourneeSortMode.ORDRE -> rows.sortedBy { it.livraison.ordreLiv }
            TourneeSortMode.ETAT -> rows.sortedBy { it.livraison.etatliv }
            TourneeSortMode.CLIENT -> rows.sortedBy { it.clientName }
        }
    }

    private fun observe() {
        val livreurId = session.current?.idpers ?: return
        val today = DateUtils.today()

        viewModelScope.launch {
            db.livraisonDao().getByLivreur(livreurId, today).collect { entities ->
                val rows = entities.map { it.toModel() }.map { liv ->
                    val cmd = db.commandeDao().getById(liv.nocde)
                    val client = cmd?.noclt?.let { db.clientDao().getById(it) }
                    TourneeRow(
                        livraison = liv,
                        clientName = client?.let { "${it.prenomclt} ${it.nomclt}".trim() } ?: "",
                        clientCity = client?.villeclt ?: "",
                        clientTel = client?.telclt ?: ""
                    )
                }
                _state.value = _state.value.copy(rows = rows, loading = false)
            }
        }
        viewModelScope.launch {
            isOnline.collect { online ->
                _state.value = _state.value.copy(isOnline = online)
            }
        }
        viewModelScope.launch {
            pendingCount.collect { count ->
                _state.value = _state.value.copy(pendingCount = count)
            }
        }
        viewModelScope.launch {
            syncManager.syncing.collect { v ->
                _state.value = _state.value.copy(syncing = v)
            }
        }
    }

    fun quickMarkLivree(nocde: String) {
        viewModelScope.launch {
            try {
                if (networkMonitor.isOnline()) {
                    livraisonRepository.updateStatus(nocde, EtatLivraison.LIVREE, "").getOrThrow()
                    _state.value = _state.value.copy(toast = "$nocde marquée livrée")
                } else {
                    livraisonRepository.queueOfflineUpdate(nocde, EtatLivraison.LIVREE, "")
                    _state.value = _state.value.copy(toast = "Mise à jour en attente de synchronisation")
                }
            } catch (e: Exception) {
                _state.value = _state.value.copy(toast = e.message ?: "Erreur")
            }
        }
    }

    fun markFailed(nocde: String, etat: EtatLivraison, reason: String) {
        viewModelScope.launch {
            try {
                if (networkMonitor.isOnline()) {
                    livraisonRepository.updateStatus(nocde, etat, reason).getOrThrow()
                    _state.value = _state.value.copy(toast = "$nocde — ${etat.label.lowercase()}")
                } else {
                    livraisonRepository.queueOfflineUpdate(nocde, etat, reason)
                    _state.value = _state.value.copy(toast = "Mise à jour en attente de synchronisation")
                }
            } catch (e: Exception) {
                _state.value = _state.value.copy(toast = e.message ?: "Erreur")
            }
        }
    }

    companion object {
        val Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                val c = TrackoraApp.get().container
                return MaTourneeViewModel(
                    c.livraisonRepository, c.commandeRepository, c.clientRepository,
                    c.db, c.networkMonitor, c.session, c.syncManager
                ) as T
            }
        }
    }
}

private fun LivraisonEntity.toModel() = LivraisonCom(
    nocde = nocde, dateliv = dateliv, livreur = livreur,
    modepay = modepay, etatliv = etatliv, remarques = remarques,
    ordreLiv = ordreLiv
)
