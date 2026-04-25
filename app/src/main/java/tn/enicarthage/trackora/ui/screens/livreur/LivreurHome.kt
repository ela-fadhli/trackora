package tn.enicarthage.trackora.ui.screens.livreur

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import tn.enicarthage.trackora.ui.navigation.LivreurTabs
import tn.enicarthage.trackora.ui.navigation.Route
import tn.enicarthage.trackora.ui.navigation.TrackoraBottomNav
import tn.enicarthage.trackora.ui.screens.PlaceholderScreen

@Composable
fun LivreurHome(
    onOpenDelivery: (String) -> Unit,
    onOpenChat: (String) -> Unit,
    onOpenUrgentChat: () -> Unit,
    onOpenAbout: () -> Unit
) {
    val tabNav: NavHostController = rememberNavController()
    Scaffold(
        bottomBar = { TrackoraBottomNav(tabNav, LivreurTabs) }
    ) { padding: PaddingValues ->
        NavHost(
            navController = tabNav,
            startDestination = Route.LivreurRoute.path,
            modifier = Modifier.padding(padding)
        ) {
            composable(Route.LivreurRoute.path) {
                MaTourneeScreen(
                    onOpenDelivery = onOpenDelivery,
                    onOpenUrgentChat = onOpenUrgentChat,
                    onOpenAbout = onOpenAbout
                )
            }
            composable(Route.LivreurMessages.path) {
                LivreurChatList(
                    onOpenChat = onOpenChat,
                    onOpenAbout = onOpenAbout
                )
            }
        }
    }
}

@Composable
internal fun MaTourneeScreen(
    onOpenDelivery: (String) -> Unit,
    onOpenUrgentChat: () -> Unit,
    onOpenAbout: () -> Unit
) {
    PlaceholderScreen("Ma tournée (Phase 5)")
}

@Composable
internal fun LivreurChatList(onOpenChat: (String) -> Unit, onOpenAbout: () -> Unit) {
    PlaceholderScreen("Messages (Phase 6)")
}
