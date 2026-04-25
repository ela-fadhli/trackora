package tn.enicarthage.trackora.ui.screens.controleur

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import tn.enicarthage.trackora.TrackoraApp
import tn.enicarthage.trackora.ui.navigation.ControleurTabs
import tn.enicarthage.trackora.ui.navigation.Route
import tn.enicarthage.trackora.ui.navigation.TrackoraBottomNav
import tn.enicarthage.trackora.ui.screens.PlaceholderScreen

@Composable
fun ControleurHome(
    onOpenDelivery: (String) -> Unit,
    onOpenChat: (String) -> Unit,
    onOpenAbout: () -> Unit
) {
    val tabNav: NavHostController = rememberNavController()
    val container = TrackoraApp.get().container
    val unread by container.session.user.collectAsState()

    Scaffold(
        bottomBar = { TrackoraBottomNav(tabNav, ControleurTabs) }
    ) { padding: PaddingValues ->
        NavHost(
            navController = tabNav,
            startDestination = Route.ControleurLivraisons.path,
            modifier = Modifier.padding(padding)
        ) {
            composable(Route.ControleurLivraisons.path) {
                LivraisonsListScreen(
                    onOpenDelivery = onOpenDelivery,
                    onOpenAbout = onOpenAbout
                )
            }
            composable(Route.ControleurSearch.path) {
                SearchScreen(
                    onOpenDelivery = onOpenDelivery,
                    onOpenAbout = onOpenAbout
                )
            }
            composable(Route.ControleurDashboard.path) {
                DashboardScreen(onOpenAbout = onOpenAbout)
            }
            composable(Route.ControleurMessages.path) {
                ChatListScreen(
                    onOpenChat = onOpenChat,
                    onOpenAbout = onOpenAbout
                )
            }
        }
    }
    // Suppress unused warning
    @Suppress("UNUSED_EXPRESSION") unread
}

@Composable
internal fun LivraisonsListScreen(onOpenDelivery: (String) -> Unit, onOpenAbout: () -> Unit) {
    PlaceholderScreen("Livraisons (Phase 4)")
}

@Composable
internal fun SearchScreen(onOpenDelivery: (String) -> Unit, onOpenAbout: () -> Unit) {
    PlaceholderScreen("Recherche (Phase 4)")
}

@Composable
internal fun DashboardScreen(onOpenAbout: () -> Unit) {
    PlaceholderScreen("Tableau de bord (Phase 4)")
}

@Composable
internal fun ChatListScreen(onOpenChat: (String) -> Unit, onOpenAbout: () -> Unit) {
    PlaceholderScreen("Messages (Phase 6)")
}
