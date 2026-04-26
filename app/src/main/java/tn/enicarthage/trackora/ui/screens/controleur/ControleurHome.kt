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
import tn.enicarthage.trackora.ui.screens.chat.ChatListScreen

@Composable
fun ControleurHome(
    onOpenDelivery: (String) -> Unit,
    onOpenChat: (String) -> Unit,
    onOpenAbout: () -> Unit,
    onCreateDelivery: () -> Unit,
    onAddLivreur: () -> Unit,
    onEditLivreur: (String) -> Unit
) {
    val tabNav: NavHostController = rememberNavController()
    val container = TrackoraApp.get().container
    val unreadState by container.messageRepository
        .observeIncoming(container.session.current?.idpers.orEmpty())
        .collectAsState(initial = emptyList())
    val unread = unreadState.count { !it.read }

    Scaffold(
        bottomBar = { TrackoraBottomNav(tabNav, ControleurTabs, unreadCount = unread) }
    ) { padding: PaddingValues ->
        NavHost(
            navController = tabNav,
            startDestination = Route.ControleurLivraisons.path,
            modifier = Modifier.padding(padding)
        ) {
            composable(Route.ControleurLivraisons.path) {
                LivraisonsListScreen(
                    onOpenDelivery = onOpenDelivery,
                    onOpenAbout = onOpenAbout,
                    onCreateNew = onCreateDelivery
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
            composable(Route.ControleurLivreurs.path) {
                LivreursManagementScreen(
                    onAddLivreur = onAddLivreur,
                    onEditLivreur = onEditLivreur,
                    onOpenAbout = onOpenAbout
                )
            }
        }
    }
}
