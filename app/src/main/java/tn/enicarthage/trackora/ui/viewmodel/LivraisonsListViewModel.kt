package tn.enicarthage.trackora.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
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
import tn.enicarthage.trackora.data.repository.LivraisonRepository
import tn.enicarthage.trackora.data.repository.PersonnelRepository
import tn.enicarthage.trackora.util.DateUtils

enum class SortMode(val label: String) {
    DATE("Date"), ETAT("État"), LIVREUR("Livreur"), ORDRE("Ordre")
}

data class LivraisonRow(
    val livraison: LivraisonCom,
    val livreurName: String,
    val clientName: String,
    val clientCity: String,
    val total: Double
)

data class LivraisonsListUiState(
    val date: String = DateUtils.today(),
    val livraisons: List<LivraisonRow> = emptyList(),
    val livreurs: List<Personnel> = emptyList(),
    val etatFilter: EtatLivraison? = null,
    val livreurFilter: String? = null,
    val clientFilter: String? = null,
    val sortMode: SortMode = SortMode.DATE,
    val loading: Boolean = false,
    val error: String? = null
)

class LivraisonsListViewModel(
    private val livraisonRepository: LivraisonRepository,
    private val personnelRepository: PersonnelRepository,
    private val commandeRepository: CommandeRepository,
    private val clientRepository: ClientRepository
) : ViewModel() {

    private val _state = MutableStateFlow(LivraisonsListUiState())
    val state: StateFlow<LivraisonsListUiState> = _state.asStateFlow()

    private var observeJob: Job? = null

    init {
        viewModelScope.launch {
            try {
                val livreurs = personnelRepository.getLivreurs()
                _state.value = _state.value.copy(livreurs = livreurs)
            } catch (_: Exception) { }
        }
        observeForDate(_state.value.date)
    }

    fun setDate(date: String) {
        if (date == _state.value.date) return
        _state.value = _state.value.copy(date = date, livraisons = emptyList(), loading = true)
        observeForDate(date)
    }

    fun setEtatFilter(etat: EtatLivraison?) { _state.value = _state.value.copy(etatFilter = etat) }
    fun setLivreurFilter(id: String?) { _state.value = _state.value.copy(livreurFilter = id) }
    fun setSort(mode: SortMode) { _state.value = _state.value.copy(sortMode = mode) }

    fun refresh() { observeForDate(_state.value.date) }

    private fun observeForDate(date: String) {
        observeJob?.cancel()
        _state.value = _state.value.copy(loading = true, error = null)
        observeJob = viewModelScope.launch {
            try {
                livraisonRepository.observeForDate(date).collect { list ->
                    val rows = list.map { liv -> hydrate(liv) }
                    _state.value = _state.value.copy(livraisons = rows, loading = false)
                }
            } catch (e: Exception) {
                _state.value = _state.value.copy(loading = false, error = e.message ?: "Erreur de chargement")
            }
        }
    }

    private suspend fun hydrate(liv: LivraisonCom): LivraisonRow {
        val livreur = personnelRepository.getById(liv.livreur)
        val withArt = commandeRepository.getWithArticles(liv.nocde)
        val client = withArt?.commande?.noclt?.let { clientRepository.getById(it) }
        return LivraisonRow(
            livraison = liv,
            livreurName = livreur?.fullName ?: liv.livreur,
            clientName = client?.fullName ?: "",
            clientCity = client?.villeclt ?: "",
            total = withArt?.total ?: 0.0
        )
    }

    fun visibleRows(): List<LivraisonRow> {
        val s = _state.value
        var rows = s.livraisons
        s.etatFilter?.let { f -> rows = rows.filter { EtatLivraison.fromRaw(it.livraison.etatliv) == f } }
        s.livreurFilter?.let { f -> rows = rows.filter { it.livraison.livreur == f } }
        return when (s.sortMode) {
            SortMode.DATE -> rows.sortedBy { it.livraison.dateliv }
            SortMode.ETAT -> rows.sortedBy { it.livraison.etatliv }
            SortMode.LIVREUR -> rows.sortedBy { it.livreurName }
            SortMode.ORDRE -> rows.sortedBy { it.livraison.ordreLiv }
        }
    }

    companion object {
        val Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                val c = TrackoraApp.get().container
                return LivraisonsListViewModel(
                    c.livraisonRepository, c.personnelRepository,
                    c.commandeRepository, c.clientRepository
                ) as T
            }
        }
    }
}
