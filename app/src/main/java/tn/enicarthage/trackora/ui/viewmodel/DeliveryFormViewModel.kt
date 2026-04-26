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
import tn.enicarthage.trackora.data.model.Commande
import tn.enicarthage.trackora.data.model.EtatLivraison
import tn.enicarthage.trackora.data.model.LivraisonCom
import tn.enicarthage.trackora.data.model.Personnel
import tn.enicarthage.trackora.data.repository.CommandeRepository
import tn.enicarthage.trackora.data.repository.LivraisonRepository
import tn.enicarthage.trackora.data.repository.PersonnelRepository
import tn.enicarthage.trackora.util.DateUtils

data class DeliveryFormUiState(
    val nocde: String = "",
    val isEdit: Boolean = false,
    val livreurId: String = "",
    val dateliv: String = DateUtils.daysFromNow(1),
    val modepay: String = "espèces",
    val ordreLiv: Int = 1,
    val etat: EtatLivraison = EtatLivraison.EN_ATTENTE,
    val remarques: String = "",
    val availableCommandes: List<Commande> = emptyList(),
    val activeLivreurs: List<Personnel> = emptyList(),
    val loading: Boolean = true,
    val saving: Boolean = false,
    val error: String? = null,
    val saved: Boolean = false
) {
    val nocdeRequired: Boolean get() = !isEdit
    val canSave: Boolean
        get() = nocde.isNotBlank() && livreurId.isNotBlank() &&
                dateliv.isNotBlank() && modepay.isNotBlank() &&
                (!etat.requiresReason || remarques.isNotBlank())
}

class DeliveryFormViewModel(
    savedStateHandle: SavedStateHandle,
    private val livraisonRepository: LivraisonRepository,
    private val commandeRepository: CommandeRepository,
    private val personnelRepository: PersonnelRepository
) : ViewModel() {

    private val _state = MutableStateFlow(DeliveryFormUiState())
    val state: StateFlow<DeliveryFormUiState> = _state.asStateFlow()

    init {
        val editNocde = savedStateHandle.get<String>("nocde").orEmpty()
        val isEdit = editNocde.isNotBlank()
        _state.value = _state.value.copy(isEdit = isEdit, nocde = editNocde)
        load(editNocde, isEdit)
    }

    private fun load(editNocde: String, isEdit: Boolean) {
        viewModelScope.launch {
            try {
                val livreurs = personnelRepository.getLivreurs()
                if (isEdit) {
                    val liv = livraisonRepository.getById(editNocde)
                    if (liv != null) {
                        _state.value = _state.value.copy(
                            activeLivreurs = livreurs,
                            livreurId = liv.livreur,
                            dateliv = liv.dateliv,
                            modepay = liv.modepay,
                            ordreLiv = liv.ordreLiv,
                            etat = EtatLivraison.fromRaw(liv.etatliv),
                            remarques = liv.remarques,
                            loading = false
                        )
                    } else {
                        _state.value = _state.value.copy(loading = false, error = "Livraison introuvable")
                    }
                } else {
                    val available = commandeRepository.commandesWithoutLivraison()
                    _state.value = _state.value.copy(
                        activeLivreurs = livreurs,
                        availableCommandes = available,
                        nocde = available.firstOrNull()?.nocde.orEmpty(),
                        livreurId = livreurs.firstOrNull()?.idpers.orEmpty(),
                        loading = false
                    )
                }
            } catch (e: Exception) {
                _state.value = _state.value.copy(loading = false, error = e.message ?: "Erreur de chargement")
            }
        }
    }

    fun setNocde(v: String) { _state.value = _state.value.copy(nocde = v); refreshOrdreSuggestion() }
    fun setLivreur(id: String) { _state.value = _state.value.copy(livreurId = id); refreshOrdreSuggestion() }
    fun setDate(d: String) { _state.value = _state.value.copy(dateliv = d); refreshOrdreSuggestion() }
    fun setModepay(v: String) { _state.value = _state.value.copy(modepay = v) }
    fun setOrdre(v: Int) { _state.value = _state.value.copy(ordreLiv = v.coerceAtLeast(1)) }
    fun setEtat(e: EtatLivraison) {
        _state.value = _state.value.copy(
            etat = e,
            remarques = if (!e.requiresReason) "" else _state.value.remarques
        )
    }
    fun setRemarques(v: String) { _state.value = _state.value.copy(remarques = v) }

    private fun refreshOrdreSuggestion() {
        val s = _state.value
        if (s.isEdit) return
        if (s.livreurId.isBlank() || s.dateliv.isBlank()) return
        viewModelScope.launch {
            try {
                val next = livraisonRepository.maxOrdreFor(s.livreurId, s.dateliv) + 1
                _state.value = _state.value.copy(ordreLiv = next)
            } catch (_: Exception) {}
        }
    }

    fun save() {
        val s = _state.value
        if (!s.canSave) return
        _state.value = s.copy(saving = true, error = null)
        viewModelScope.launch {
            val result = if (s.isEdit) {
                livraisonRepository.updateMeta(
                    nocde = s.nocde,
                    livreurId = s.livreurId,
                    dateliv = s.dateliv,
                    modepay = s.modepay,
                    ordreLiv = s.ordreLiv,
                    etat = s.etat,
                    remarques = s.remarques
                )
            } else {
                livraisonRepository.create(
                    LivraisonCom(
                        nocde = s.nocde,
                        dateliv = s.dateliv,
                        livreur = s.livreurId,
                        modepay = s.modepay,
                        etatliv = s.etat.raw,
                        remarques = s.remarques,
                        ordreLiv = s.ordreLiv
                    )
                )
            }
            result.fold(
                onSuccess = { _state.value = _state.value.copy(saving = false, saved = true) },
                onFailure = { e -> _state.value = _state.value.copy(saving = false, error = e.message ?: "Erreur d'enregistrement") }
            )
        }
    }

    fun consumeError() { _state.value = _state.value.copy(error = null) }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val handle = createSavedStateHandle()
                val c = TrackoraApp.get().container
                DeliveryFormViewModel(
                    handle, c.livraisonRepository, c.commandeRepository, c.personnelRepository
                )
            }
        }
    }
}
