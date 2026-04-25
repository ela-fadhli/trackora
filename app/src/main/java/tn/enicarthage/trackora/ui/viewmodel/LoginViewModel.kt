package tn.enicarthage.trackora.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuthException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import tn.enicarthage.trackora.TrackoraApp
import tn.enicarthage.trackora.data.model.Personnel
import tn.enicarthage.trackora.data.repository.AuthRepository

data class LoginUiState(
    val login: String = "",
    val password: String = "",
    val loading: Boolean = false,
    val error: String? = null,
    val seedingMessage: String? = null,
    val signedIn: Personnel? = null
)

class LoginViewModel(private val authRepository: AuthRepository) : ViewModel() {

    private val _state = MutableStateFlow(LoginUiState())
    val state: StateFlow<LoginUiState> = _state.asStateFlow()

    fun onLoginChange(value: String) { _state.value = _state.value.copy(login = value, error = null) }
    fun onPasswordChange(value: String) { _state.value = _state.value.copy(password = value, error = null) }
    fun consumeSeedingMessage() { _state.value = _state.value.copy(seedingMessage = null) }
    fun consumeSignedIn() { _state.value = _state.value.copy(signedIn = null) }

    fun signIn() {
        val s = _state.value
        if (s.login.isBlank() || s.password.isBlank()) {
            _state.value = s.copy(error = "Veuillez saisir votre identifiant et votre mot de passe")
            return
        }
        _state.value = s.copy(loading = true, error = null)
        viewModelScope.launch {
            authRepository.login(s.login, s.password).fold(
                onSuccess = { p ->
                    _state.value = _state.value.copy(loading = false, signedIn = p)
                },
                onFailure = { e ->
                    _state.value = _state.value.copy(
                        loading = false,
                        error = mapError(e)
                    )
                }
            )
        }
    }

    fun seed() {
        _state.value = _state.value.copy(loading = true, seedingMessage = null, error = null)
        viewModelScope.launch {
            val container = TrackoraApp.get().container
            tn.enicarthage.trackora.util.SeedData.seed(container.firestore, container.auth).fold(
                onSuccess = { count ->
                    _state.value = _state.value.copy(
                        loading = false,
                        seedingMessage = "$count documents écrits dans Firestore"
                    )
                },
                onFailure = { e ->
                    _state.value = _state.value.copy(
                        loading = false,
                        error = "Erreur lors de l'initialisation : ${e.message ?: "inconnue"}"
                    )
                }
            )
        }
    }

    private fun mapError(e: Throwable): String = when (e) {
        is FirebaseNetworkException -> "Erreur réseau, vérifiez votre connexion"
        is FirebaseAuthException -> "Identifiant ou mot de passe incorrect"
        else -> "Erreur de connexion"
    }

    companion object {
        val Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                val container = TrackoraApp.get().container
                return LoginViewModel(container.authRepository) as T
            }
        }
    }
}
