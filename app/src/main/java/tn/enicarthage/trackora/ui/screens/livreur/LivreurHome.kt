package tn.enicarthage.trackora.ui.screens.livreur

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import tn.enicarthage.trackora.TrackoraApp
import tn.enicarthage.trackora.ui.navigation.LivreurTabs
import tn.enicarthage.trackora.ui.navigation.Route
import tn.enicarthage.trackora.ui.navigation.TrackoraBottomNav
import tn.enicarthage.trackora.ui.screens.chat.ChatListScreen

@Composable
fun LivreurHome(
    onOpenDelivery: (String) -> Unit,
    onOpenChat: (String) -> Unit,
    onOpenUrgentChat: () -> Unit,
    onOpenAbout: () -> Unit
) {
    val tabNav: NavHostController = rememberNavController()
    val container = TrackoraApp.get().container
    val scope = rememberCoroutineScope()
    val unreadState by container.messageRepository
        .observeIncoming(container.session.current?.idpers.orEmpty())
        .collectAsState(initial = emptyList())
    val unread = unreadState.count { !it.read }

    DisposableEffect(Unit) {
        container.syncManager.start(scope)
        onDispose { container.syncManager.stop() }
    }

    Scaffold(
        bottomBar = { TrackoraBottomNav(tabNav, LivreurTabs, unreadCount = unread) }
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
                ChatListScreen(
                    onOpenChat = onOpenChat,
                    onOpenAbout = onOpenAbout
                )
            }
        }
    }
}
