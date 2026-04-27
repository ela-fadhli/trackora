package tn.enicarthage.trackora.ui.viewmodel

import android.content.Context
import androidx.core.content.edit
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import tn.enicarthage.trackora.TrackoraApp
import tn.enicarthage.trackora.data.model.Article
import tn.enicarthage.trackora.data.model.Client
import tn.enicarthage.trackora.data.model.Commande
import tn.enicarthage.trackora.data.model.EtatLivraison
import tn.enicarthage.trackora.data.model.LigCde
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

enum class DateRangeMode(val label: String) {
    TODAY("Aujourd'hui"),
    THIS_WEEK("Cette semaine"),
    CUSTOM("Personnalisée")
}

data class EnrichedLivraison(
    val livraison: LivraisonCom,
    val livreur: Personnel?,
    val client: Client?,
    val commande: Commande?,
    val total: Double
)

data class LivraisonsListUiState(
    val rangeMode: DateRangeMode = DateRangeMode.TODAY,
    val customFrom: String = DateUtils.today(),
    val customTo: String = DateUtils.today(),
    val query: String = "",
    val etatFilters: Set<EtatLivraison> = emptySet(),
    val livreurFilter: String? = null,
    val modepayFilter: String? = null,
    val sortMode: SortMode = SortMode.DATE,
    val livraisons: List<EnrichedLivraison> = emptyList(),
    val livreurs: List<Personnel> = emptyList(),
    val recent: List<String> = emptyList(),
    val loading: Boolean = false,
    val error: String? = null
) {
    val filtersActive: Boolean
        get() = query.isNotBlank() || etatFilters.isNotEmpty() ||
                livreurFilter != null || modepayFilter != null ||
                rangeMode != DateRangeMode.TODAY

    /** Number of non-default filters (excluding the search query). Used for the
     *  badge on the filter icon. */
    val activeFilterCount: Int
        get() = (if (etatFilters.isNotEmpty()) 1 else 0) +
                (if (livreurFilter != null) 1 else 0) +
                (if (modepayFilter != null) 1 else 0) +
                (if (rangeMode != DateRangeMode.TODAY) 1 else 0)
}

class LivraisonsListViewModel(
    private val livraisonRepository: LivraisonRepository,
    private val personnelRepository: PersonnelRepository,
    private val commandeRepository: CommandeRepository,
    private val clientRepository: ClientRepository,
    private val context: Context
) : ViewModel() {

    private val _state = MutableStateFlow(LivraisonsListUiState())
    val state: StateFlow<LivraisonsListUiState> = _state.asStateFlow()

    private val recentPrefs = context.getSharedPreferences("trackora_recent", Context.MODE_PRIVATE)
    private var queryDebounceJob: Job? = null
    private var observeJob: Job? = null

    // Lookup tables loaded once at startup; refreshed only on pull-to-refresh.
    private var clientsById: Map<String, Client> = emptyMap()
    private var articlesById: Map<String, Article> = emptyMap()
    private var commandesById: Map<String, Commande> = emptyMap()
    private var ligByCmd: Map<String, List<LigCde>> = emptyMap()
    private var livreursById: Map<String, Personnel> = emptyMap()

    init {
        _state.value = _state.value.copy(recent = loadRecent())
        viewModelScope.launch { loadLookups() }
        startObserving()
    }

    fun setRange(mode: DateRangeMode) {
        _state.value = _state.value.copy(rangeMode = mode)
        startObserving()
    }

    fun setCustomRange(from: String, to: String) {
        _state.value = _state.value.copy(rangeMode = DateRangeMode.CUSTOM, customFrom = from, customTo = to)
        startObserving()
    }

    fun setQuery(q: String) {
        _state.value = _state.value.copy(query = q)
        queryDebounceJob?.cancel()
        queryDebounceJob = viewModelScope.launch {
            delay(300)
            if (q.isNotBlank()) saveRecent(q.trim())
        }
    }

    fun toggleEtat(etat: EtatLivraison) {
        val current = _state.value.etatFilters
        val next = if (etat in current) current - etat else current + etat
        _state.value = _state.value.copy(etatFilters = next)
    }

    fun clearEtatFilters() { _state.value = _state.value.copy(etatFilters = emptySet()) }

    fun setLivreurFilter(id: String?) { _state.value = _state.value.copy(livreurFilter = id) }
    fun setModepayFilter(v: String?) { _state.value = _state.value.copy(modepayFilter = v) }
    fun setSort(mode: SortMode) { _state.value = _state.value.copy(sortMode = mode) }

    /** Resets every filter (and the date range) but keeps the search query so
     *  the user can clear filters and continue typing. */
    fun clearAllFilters() {
        val previousRange = _state.value.rangeMode
        _state.value = _state.value.copy(
            etatFilters = emptySet(),
            livreurFilter = null,
            modepayFilter = null,
            rangeMode = DateRangeMode.TODAY
        )
        if (previousRange != DateRangeMode.TODAY) startObserving()
    }

    fun refresh() {
        viewModelScope.launch { loadLookups() }
        startObserving()
    }

    fun pickRecent(q: String) {
        _state.value = _state.value.copy(query = q)
    }

    /** Load all reference data in parallel. ~5 round-trips total, regardless of list size. */
    private suspend fun loadLookups() = coroutineScope {
        try {
            val livreursAsync = async { personnelRepository.getAllLivreurs() }
            val clientsAsync = async { clientRepository.getAll() }
            val commandesAsync = async { commandeRepository.all() }
            val articlesAsync = async { commandeRepository.allArticles() }
            val ligAsync = async { commandeRepository.allLignesByCommande() }

            val livreurs = livreursAsync.await()
            livreursById = livreurs.associateBy { it.idpers }
            clientsById = clientsAsync.await().associateBy { it.noclt }
            commandesById = commandesAsync.await().associateBy { it.nocde }
            articlesById = articlesAsync.await()
            ligByCmd = ligAsync.await()

            _state.value = _state.value.copy(livreurs = livreurs.filter { it.active })
            // Re-enrich whatever rows are currently shown with the fresh lookup data.
            val current = _state.value.livraisons.map { it.livraison }
            if (current.isNotEmpty()) {
                _state.value = _state.value.copy(livraisons = enrich(current))
            }
        } catch (e: Exception) {
            _state.value = _state.value.copy(error = e.message ?: "Erreur de chargement")
        }
    }

    private fun startObserving() {
        observeJob?.cancel()
        val (from, to) = currentRange()
        _state.value = _state.value.copy(loading = true, error = null)
        observeJob = viewModelScope.launch {
            try {
                livraisonRepository.observeRange(from, to).collect { list ->
                    _state.value = _state.value.copy(
                        livraisons = enrich(list),
                        loading = false
                    )
                }
            } catch (e: Exception) {
                _state.value = _state.value.copy(loading = false, error = e.message ?: "Erreur de chargement")
            }
        }
    }

    private fun enrich(list: List<LivraisonCom>): List<EnrichedLivraison> = list.map { liv ->
        val cmd = commandesById[liv.nocde]
        val client = cmd?.noclt?.let { clientsById[it] }
        val total = ligByCmd[liv.nocde].orEmpty().sumOf { l ->
            (articlesById[l.refart]?.prixV ?: 0.0) * l.qtecde
        }
        EnrichedLivraison(
            livraison = liv,
            livreur = livreursById[liv.livreur],
            client = client,
            commande = cmd,
            total = total
        )
    }

    private fun currentRange(): Pair<String, String> = when (_state.value.rangeMode) {
        DateRangeMode.TODAY -> DateUtils.today() to DateUtils.today()
        DateRangeMode.THIS_WEEK -> DateUtils.daysAgo(6) to DateUtils.daysFromNow(0)
        DateRangeMode.CUSTOM -> _state.value.customFrom to _state.value.customTo
    }

    fun visibleRows(): List<EnrichedLivraison> {
        val s = _state.value
        var rows = s.livraisons
        if (s.etatFilters.isNotEmpty()) {
            rows = rows.filter { EtatLivraison.fromRaw(it.livraison.etatliv) in s.etatFilters }
        }
        s.livreurFilter?.let { f -> rows = rows.filter { it.livraison.livreur == f } }
        s.modepayFilter?.let { f -> rows = rows.filter { it.livraison.modepay == f } }
        if (s.query.isNotBlank()) {
            val needle = s.query.trim().lowercase()
            rows = rows.filter { row ->
                row.livraison.nocde.lowercase().contains(needle) ||
                        (row.client?.nomclt.orEmpty().lowercase().contains(needle)) ||
                        (row.client?.prenomclt.orEmpty().lowercase().contains(needle)) ||
                        (row.client?.villeclt.orEmpty().lowercase().contains(needle)) ||
                        (row.livreur?.nompers.orEmpty().lowercase().contains(needle)) ||
                        (row.livreur?.prenompers.orEmpty().lowercase().contains(needle))
            }
        }
        return when (s.sortMode) {
            SortMode.DATE -> rows.sortedWith(compareByDescending<EnrichedLivraison> { it.livraison.dateliv }
                .thenBy { it.livraison.ordreLiv })
            SortMode.ETAT -> rows.sortedBy { it.livraison.etatliv }
            SortMode.LIVREUR -> rows.sortedBy { it.livreur?.fullName ?: it.livraison.livreur }
            SortMode.ORDRE -> rows.sortedBy { it.livraison.ordreLiv }
        }
    }

    private fun loadRecent(): List<String> =
        recentPrefs.getString("queries", null)?.split("|")?.filter { it.isNotBlank() }
            ?: emptyList()

    private fun saveRecent(q: String) {
        val current = loadRecent().toMutableList()
        current.remove(q)
        current.add(0, q)
        val trimmed = current.take(5)
        recentPrefs.edit { putString("queries", trimmed.joinToString("|")) }
        _state.value = _state.value.copy(recent = trimmed)
    }

    companion object {
        val Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                val app = TrackoraApp.get()
                val c = app.container
                return LivraisonsListViewModel(
                    c.livraisonRepository, c.personnelRepository,
                    c.commandeRepository, c.clientRepository,
                    app.applicationContext
                ) as T
            }
        }
    }
}
