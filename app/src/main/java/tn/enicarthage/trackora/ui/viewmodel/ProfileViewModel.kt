package tn.enicarthage.trackora.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import tn.enicarthage.trackora.TrackoraApp
import tn.enicarthage.trackora.data.model.Personnel
import tn.enicarthage.trackora.data.repository.PersonnelRepository
import tn.enicarthage.trackora.data.repository.UserSession
import tn.enicarthage.trackora.util.Constants

data class ProfileUiState(
    val personnel: Personnel? = null,
    val loading: Boolean = true,
    val saving: Boolean = false,
    val error: String? = null,
    val toast: String? = null,
    val passwordSaved: Boolean = false,
    val infoSaved: Boolean = false
)

class ProfileViewModel(
    private val auth: FirebaseAuth,
    private val firestore: FirebaseFirestore,
    private val personnelRepository: PersonnelRepository,
    private val session: UserSession
) : ViewModel() {

    private val _state = MutableStateFlow(ProfileUiState())
    val state: StateFlow<ProfileUiState> = _state.asStateFlow()

    init { load() }

    private fun load() {
        val id = session.current?.idpers
        if (id.isNullOrBlank()) {
            _state.value = _state.value.copy(loading = false, error = "Session invalide")
            return
        }
        viewModelScope.launch {
            try {
                val p = personnelRepository.getById(id)
                _state.value = _state.value.copy(personnel = p, loading = false)
            } catch (e: Exception) {
                _state.value = _state.value.copy(loading = false, error = e.message ?: "Erreur de chargement")
            }
        }
    }

    fun saveInfos(adresse: String, ville: String, telephone: String) {
        val id = session.current?.idpers ?: return
        _state.value = _state.value.copy(saving = true, error = null)
        viewModelScope.launch {
            personnelRepository.updatePersonnel(
                id,
                mapOf(
                    "adrpers" to adresse,
                    "villepers" to ville,
                    "telpers" to telephone
                )
            ).fold(
                onSuccess = {
                    _state.value = _state.value.copy(
                        saving = false,
                        toast = "Informations mises à jour",
                        infoSaved = true
                    )
                    load()
                },
                onFailure = { e ->
                    _state.value = _state.value.copy(saving = false, error = e.message ?: "Erreur d'enregistrement")
                }
            )
        }
    }

    fun changePassword(oldPwd: String, newPwd: String, confirm: String) {
        if (newPwd.length < 6) {
            _state.value = _state.value.copy(error = "Le nouveau mot de passe doit faire au moins 6 caractères")
            return
        }
        if (newPwd != confirm) {
            _state.value = _state.value.copy(error = "Les nouveaux mots de passe ne correspondent pas")
            return
        }
        val firebaseUser = auth.currentUser
        val idpers = session.current?.idpers
        val login = session.current?.login
        if (firebaseUser == null || idpers.isNullOrBlank() || login.isNullOrBlank()) {
            _state.value = _state.value.copy(error = "Session invalide")
            return
        }
        _state.value = _state.value.copy(saving = true, error = null)
        viewModelScope.launch {
            try {
                val email = "${login.trim().lowercase()}${Constants.EMAIL_DOMAIN}"
                val cred = EmailAuthProvider.getCredential(email, oldPwd)
                firebaseUser.reauthenticate(cred).await()
                firebaseUser.updatePassword(newPwd).await()
                firestore.collection("personnel").document(idpers)
                    .update("motP", newPwd).await()
                _state.value = _state.value.copy(
                    saving = false,
                    toast = "Mot de passe modifié avec succès",
                    passwordSaved = true
                )
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    saving = false,
                    error = "Ancien mot de passe incorrect ou erreur réseau"
                )
            }
        }
    }

    fun consumeToast() { _state.value = _state.value.copy(toast = null) }
    fun consumeError() { _state.value = _state.value.copy(error = null) }
    fun consumeInfoSaved() { _state.value = _state.value.copy(infoSaved = false) }
    fun consumePasswordSaved() { _state.value = _state.value.copy(passwordSaved = false) }

    companion object {
        val Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                val c = TrackoraApp.get().container
                return ProfileViewModel(c.auth, c.firestore, c.personnelRepository, c.session) as T
            }
        }
    }
}
