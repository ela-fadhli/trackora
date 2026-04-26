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
import tn.enicarthage.trackora.data.model.Personnel
import tn.enicarthage.trackora.data.repository.PersonnelRepository

data class LivreurFormUiState(
    val idpers: String = "",
    val isEdit: Boolean = false,
    val nom: String = "",
    val prenom: String = "",
    val adresse: String = "",
    val ville: String = "",
    val telephone: String = "",
    val login: String = "",
    val password: String = "",
    val passwordConfirm: String = "",
    val loading: Boolean = false,
    val saving: Boolean = false,
    val error: String? = null,
    val saved: Boolean = false
) {
    val canSave: Boolean
        get() = nom.isNotBlank() && prenom.isNotBlank() && telephone.isNotBlank() &&
                (isEdit || (login.isNotBlank() && password.length >= 6 && password == passwordConfirm))
}

class LivreurFormViewModel(
    savedStateHandle: SavedStateHandle,
    private val personnelRepository: PersonnelRepository
) : ViewModel() {

    private val _state = MutableStateFlow(LivreurFormUiState())
    val state: StateFlow<LivreurFormUiState> = _state.asStateFlow()

    init {
        val id = savedStateHandle.get<String>("idpers").orEmpty()
        if (id.isNotBlank()) {
            _state.value = _state.value.copy(isEdit = true, idpers = id, loading = true)
            viewModelScope.launch {
                try {
                    val p = personnelRepository.getById(id)
                    if (p != null) {
                        _state.value = _state.value.copy(
                            nom = p.nompers, prenom = p.prenompers,
                            adresse = p.adrpers, ville = p.villepers,
                            telephone = p.telpers, login = p.login,
                            loading = false
                        )
                    } else {
                        _state.value = _state.value.copy(loading = false, error = "Livreur introuvable")
                    }
                } catch (e: Exception) {
                    _state.value = _state.value.copy(loading = false, error = e.message ?: "Erreur de chargement")
                }
            }
        }
    }

    fun setNom(v: String) { _state.value = _state.value.copy(nom = v) }
    fun setPrenom(v: String) { _state.value = _state.value.copy(prenom = v) }
    fun setAdresse(v: String) { _state.value = _state.value.copy(adresse = v) }
    fun setVille(v: String) { _state.value = _state.value.copy(ville = v) }
    fun setTelephone(v: String) { _state.value = _state.value.copy(telephone = v) }
    fun setLogin(v: String) { _state.value = _state.value.copy(login = v) }
    fun setPassword(v: String) { _state.value = _state.value.copy(password = v) }
    fun setPasswordConfirm(v: String) { _state.value = _state.value.copy(passwordConfirm = v) }

    fun save() {
        val s = _state.value
        if (!s.canSave) return
        _state.value = s.copy(saving = true, error = null)
        viewModelScope.launch {
            val result = if (s.isEdit) {
                personnelRepository.updatePersonnel(
                    s.idpers,
                    mapOf(
                        "nompers" to s.nom,
                        "prenompers" to s.prenom,
                        "adrpers" to s.adresse,
                        "villepers" to s.ville,
                        "telpers" to s.telephone
                    )
                ).map { Unit }
            } else {
                personnelRepository.createLivreur(
                    Personnel(
                        nompers = s.nom, prenompers = s.prenom,
                        adrpers = s.adresse, villepers = s.ville,
                        telpers = s.telephone, login = s.login.trim(),
                        codeposte = "LIV", active = true
                    ),
                    s.password
                ).map { Unit }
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
                LivreurFormViewModel(handle, TrackoraApp.get().container.personnelRepository)
            }
        }
    }
}
