package tn.enicarthage.trackora.ui.navigation

import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.automirrored.filled.Message
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.currentBackStackEntryAsState

data class TabItem(val route: Route, val label: String, val icon: ImageVector)

val ControleurTabs = listOf(
    TabItem(Route.ControleurLivraisons, "Livraisons", Icons.Filled.Inventory2),
    TabItem(Route.ControleurSearch, "Recherche", Icons.Filled.Search),
    TabItem(Route.ControleurDashboard, "Tableau de bord", Icons.Filled.Dashboard),
    TabItem(Route.ControleurMessages, "Messages", Icons.AutoMirrored.Filled.Message)
)

val LivreurTabs = listOf(
    TabItem(Route.LivreurRoute, "Ma tournée", Icons.AutoMirrored.Filled.Assignment),
    TabItem(Route.LivreurMessages, "Messages", Icons.AutoMirrored.Filled.Message)
)

@Composable
fun TrackoraBottomNav(
    navController: NavController,
    tabs: List<TabItem>,
    unreadCount: Int = 0
) {
    val backStack by navController.currentBackStackEntryAsState()
    val current = backStack?.destination?.route
    NavigationBar {
        for (tab in tabs) {
            val selected = current?.startsWith(tab.route.path.substringBefore("?")) == true
            NavigationBarItem(
                selected = selected,
                onClick = {
                    if (!selected) {
                        navController.navigate(tab.route.path) {
                            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                },
                icon = {
                    val isMessages = tab.route is Route.ControleurMessages || tab.route is Route.LivreurMessages
                    if (isMessages && unreadCount > 0) {
                        BadgedBox(badge = { Badge { Text(unreadCount.toString()) } }) {
                            Icon(tab.icon, contentDescription = tab.label, modifier = Modifier.size(26.dp))
                        }
                    } else {
                        Icon(tab.icon, contentDescription = tab.label, modifier = Modifier.size(26.dp))
                    }
                },
                label = { Text(tab.label) }
            )
        }
    }
}
