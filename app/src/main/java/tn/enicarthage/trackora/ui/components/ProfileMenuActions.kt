package tn.enicarthage.trackora.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import tn.enicarthage.trackora.TrackoraApp
import tn.enicarthage.trackora.data.repository.ThemeMode
import androidx.lifecycle.compose.collectAsStateWithLifecycle

data class ProfileMenuActions(
    val isControleur: Boolean,
    val onMyProfile: () -> Unit,
    val onEditMyInfo: () -> Unit,
    val onChangePassword: () -> Unit,
    val onManageLivreurs: () -> Unit,
    val onLogout: () -> Unit
)

val LocalProfileMenuActions = staticCompositionLocalOf<ProfileMenuActions?> { null }

@Composable
fun TopBarProfileMenu() {
    val actions = LocalProfileMenuActions.current ?: return
    val session = TrackoraApp.get().container.session
    val theme by session.themeMode.collectAsStateWithLifecycle()
    ProfileMenu(
        isControleur = actions.isControleur,
        currentTheme = theme,
        onMyProfile = actions.onMyProfile,
        onEditMyInfo = actions.onEditMyInfo,
        onChangePassword = actions.onChangePassword,
        onSetTheme = session::setThemeMode,
        onManageLivreurs = actions.onManageLivreurs,
        onLogout = actions.onLogout
    )
}
