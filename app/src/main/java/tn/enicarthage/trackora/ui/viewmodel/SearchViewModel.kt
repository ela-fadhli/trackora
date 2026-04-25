package tn.enicarthage.trackora.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import tn.enicarthage.trackora.TrackoraApp
import tn.enicarthage.trackora.data.model.EtatLivraison
import tn.enicarthage.trackora.data.model.Personnel
import tn.enicarthage.trackora.data.repository.ClientRepository
import tn.enicarthage.trackora.data.repository.CommandeRepository
import tn.enicarthage.trackora.data.repository.LivraisonRepository
import tn.enicarthage.trackora.data.repository.PersonnelRepository

data class SearchUiState(
    val query: String = "",
    val date: String? = null,
    val livreurFilter: String? = null,
    val etatFilter: EtatLivraison? = null,
    val livreurs: List<Personnel> = emptyList(),
    val results: List<LivraisonRow> = emptyList(),
    val loading: Boolean = false,
    val error: String? = null
)

class SearchViewModel(
    private val livraisonRepository: LivraisonRepository,
    private val personnelRepository: PersonnelRepository,
    private val commandeRepository: CommandeRepository,
    private val clientRepository: ClientRepository
) : ViewModel() {

    private val _state = MutableStateFlow(SearchUiState())
    val state: StateFlow<SearchUiState> = _state.asStateFlow()

    private var job: Job? = null

    init {
        viewModelScope.launch {
            try { _state.value = _state.value.copy(livreurs = personnelRepository.getLivreurs()) } catch (_: Exception) {}
        }
        triggerSearch()
    }

    fun onQueryChange(v: String) {
        _state.value = _state.value.copy(query = v)
        debounceSearch()
    }
    fun setDate(date: String?) {
        _state.value = _state.value.copy(date = date)
        triggerSearch()
    }
    fun setLivreur(id: String?) {
        _state.value = _state.value.copy(livreurFilter = id)
        triggerSearch()
    }
    fun setEtat(etat: EtatLivraison?) {
        _state.value = _state.value.copy(etatFilter = etat)
        triggerSearch()
    }

    private fun debounceSearch() {
        job?.cancel()
        job = viewModelScope.launch {
            delay(300)
            triggerSearch()
        }
    }

    private fun triggerSearch() {
        job?.cancel()
        job = viewModelScope.launch {
            val s = _state.value
            _state.value = s.copy(loading = true, error = null)
            try {
                val livraisons = livraisonRepository.searchAndFilter(
                    date = s.date,
                    livreurId = s.livreurFilter,
                    etat = s.etatFilter?.raw,
                    nocdeQuery = s.query.ifBlank { null }
                )
                val needle = s.query.trim().lowercase()
                val rows = livraisons.map { liv ->
                    val livreur = personnelRepository.getById(liv.livreur)
                    val withArt = commandeRepository.getWithArticles(liv.nocde)
                    val client = withArt?.commande?.noclt?.let { clientRepository.getById(it) }
                    LivraisonRow(
                        livraison = liv,
                        livreurName = livreur?.fullName ?: liv.livreur,
                        clientName = client?.fullName ?: "",
                        clientCity = client?.villeclt ?: "",
                        total = withArt?.total ?: 0.0
                    )
                }.let { all ->
                    if (needle.isBlank()) all else all.filter { row ->
                        row.livraison.nocde.lowercase().contains(needle) ||
                                row.clientName.lowercase().contains(needle) ||
                                row.livreurName.lowercase().contains(needle)
                    }
                }
                _state.value = _state.value.copy(results = rows, loading = false)
            } catch (e: Exception) {
                _state.value = _state.value.copy(loading = false, error = e.message ?: "Erreur de recherche")
            }
        }
    }

    companion object {
        val Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                val c = TrackoraApp.get().container
                return SearchViewModel(
                    c.livraisonRepository, c.personnelRepository,
                    c.commandeRepository, c.clientRepository
                ) as T
            }
        }
    }
}
