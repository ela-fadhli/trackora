package tn.enicarthage.trackora.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import tn.enicarthage.trackora.TrackoraApp
import tn.enicarthage.trackora.data.model.Personnel
import tn.enicarthage.trackora.data.repository.PersonnelRepository

data class LivreursUiState(
    val livreurs: List<Personnel> = emptyList(),
    val loading: Boolean = true,
    val error: String? = null,
    val toast: String? = null
)

class LivreursViewModel(
    private val personnelRepository: PersonnelRepository
) : ViewModel() {

    private val _state = MutableStateFlow(LivreursUiState())
    val state: StateFlow<LivreursUiState> = _state.asStateFlow()

    init { refresh() }

    fun refresh() {
        _state.value = _state.value.copy(loading = true, error = null)
        viewModelScope.launch {
            try {
                val list = personnelRepository.getAllLivreurs().sortedBy { it.fullName }
                _state.value = _state.value.copy(livreurs = list, loading = false)
            } catch (e: Exception) {
                _state.value = _state.value.copy(loading = false, error = e.message ?: "Erreur de chargement")
            }
        }
    }

    fun toggleActive(livreur: Personnel) {
        viewModelScope.launch {
            personnelRepository.setActive(livreur.idpers, !livreur.active).fold(
                onSuccess = {
                    _state.value = _state.value.copy(
                        toast = if (!livreur.active) "${livreur.fullName} activé" else "${livreur.fullName} désactivé"
                    )
                    refresh()
                },
                onFailure = { e -> _state.value = _state.value.copy(toast = e.message ?: "Erreur") }
            )
        }
    }

    fun consumeToast() { _state.value = _state.value.copy(toast = null) }

    companion object {
        val Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return LivreursViewModel(TrackoraApp.get().container.personnelRepository) as T
            }
        }
    }
}
