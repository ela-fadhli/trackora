package tn.enicarthage.trackora.data.repository

import android.content.Context
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import tn.enicarthage.trackora.data.model.Personnel

data class CurrentUser(
    val idpers: String,
    val login: String,
    val nom: String,
    val prenom: String,
    val codeposte: String
) {
    val fullName: String get() = "$prenom $nom".trim()
    val isControleur: Boolean get() = codeposte == "CTR"
    val isLivreur: Boolean get() = codeposte == "LIV"
}

enum class ThemeMode(val label: String) {
    LIGHT("Clair"),
    DARK("Sombre"),
    SYSTEM("Système");

    companion object {
        fun fromRaw(raw: String?): ThemeMode = entries.firstOrNull { it.name == raw } ?: SYSTEM
    }
}

class UserSession(context: Context) {
    private val prefs = context.applicationContext
        .getSharedPreferences("trackora_session", Context.MODE_PRIVATE)

    private val _user = MutableStateFlow<CurrentUser?>(load())
    val user: StateFlow<CurrentUser?> = _user.asStateFlow()

    private val _themeMode = MutableStateFlow(ThemeMode.fromRaw(prefs.getString("theme_mode", null)))
    val themeMode: StateFlow<ThemeMode> = _themeMode.asStateFlow()

    val current: CurrentUser? get() = _user.value

    fun isSeeded(): Boolean = prefs.getBoolean("data_seeded", false)
    fun markSeeded() { prefs.edit { putBoolean("data_seeded", true) } }

    fun setThemeMode(mode: ThemeMode) {
        prefs.edit { putString("theme_mode", mode.name) }
        _themeMode.value = mode
    }

    fun setUser(p: Personnel) {
        val cu = CurrentUser(
            idpers = p.idpers,
            login = p.login,
            nom = p.nompers,
            prenom = p.prenompers,
            codeposte = p.codeposte
        )
        prefs.edit {
            putString("idpers", cu.idpers)
            putString("login", cu.login)
            putString("nom", cu.nom)
            putString("prenom", cu.prenom)
            putString("codeposte", cu.codeposte)
        }
        _user.value = cu
    }

    fun clear() {
        prefs.edit { clear() }
        _user.value = null
    }

    private fun load(): CurrentUser? {
        val id = prefs.getString("idpers", null) ?: return null
        return CurrentUser(
            idpers = id,
            login = prefs.getString("login", "") ?: "",
            nom = prefs.getString("nom", "") ?: "",
            prenom = prefs.getString("prenom", "") ?: "",
            codeposte = prefs.getString("codeposte", "") ?: ""
        )
    }
}
