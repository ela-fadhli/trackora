package tn.enicarthage.trackora.ui.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import tn.enicarthage.trackora.TrackoraApp
import tn.enicarthage.trackora.ui.components.LocalProfileMenuActions
import tn.enicarthage.trackora.ui.components.ProfileMenuActions
import tn.enicarthage.trackora.ui.screens.auth.LoginScreen
import tn.enicarthage.trackora.ui.screens.chat.ChatConversationScreen
import tn.enicarthage.trackora.ui.screens.controleur.ControleurHome
import tn.enicarthage.trackora.ui.screens.controleur.DeliveryDetailScreen
import tn.enicarthage.trackora.ui.screens.controleur.DeliveryFormScreen
import tn.enicarthage.trackora.ui.screens.controleur.LivreurFormScreen
import tn.enicarthage.trackora.ui.screens.livreur.LivreurDeliveryDetailScreen
import tn.enicarthage.trackora.ui.screens.livreur.LivreurHome
import tn.enicarthage.trackora.ui.screens.profile.ChangePasswordScreen
import tn.enicarthage.trackora.ui.screens.profile.EditMyInfoScreen
import tn.enicarthage.trackora.ui.screens.profile.MyProfileScreen
import tn.enicarthage.trackora.ui.screens.splash.SplashScreen
import tn.enicarthage.trackora.util.Constants

@Composable
fun TrackoraNavHost() {
    val navController = rememberNavController()
    val container = TrackoraApp.get().container
    val user by container.session.user.collectAsState()

    // Session expiry: if Firebase auth drops mid-session, route back to login
    androidx.compose.runtime.LaunchedEffect(user) {
        val current = navController.currentBackStackEntry?.destination?.route
        if (user == null && current != null &&
            current != Route.Login.path && current != Route.Splash.path) {
            navController.navigate(Route.Login.path) { popUpTo(0) { inclusive = true } }
        }
    }

    val profileActions = ProfileMenuActions(
        isControleur = user?.codeposte == Constants.POSTE_CONTROLEUR,
        onMyProfile = { navController.navigate(Route.MyProfile.path) },
        onEditMyInfo = { navController.navigate(Route.EditMyInfo.path) },
        onChangePassword = { navController.navigate(Route.ChangePassword.path) },
        onManageLivreurs = { navController.navigate(Route.ControleurLivreurs.path) },
        onLogout = {
            container.authRepository.logout()
            navController.navigate(Route.Login.path) {
                popUpTo(0) { inclusive = true }
            }
        }
    )

    CompositionLocalProvider(LocalProfileMenuActions provides profileActions) {
    NavHost(
        navController = navController,
        startDestination = Route.Splash.path,
        enterTransition = {
            slideIntoContainer(
                AnimatedContentTransitionScope.SlideDirection.Left,
                animationSpec = tween(280)
            )
        },
        exitTransition = {
            slideOutOfContainer(
                AnimatedContentTransitionScope.SlideDirection.Left,
                animationSpec = tween(280)
            )
        },
        popEnterTransition = {
            slideIntoContainer(
                AnimatedContentTransitionScope.SlideDirection.Right,
                animationSpec = tween(280)
            )
        },
        popExitTransition = {
            slideOutOfContainer(
                AnimatedContentTransitionScope.SlideDirection.Right,
                animationSpec = tween(280)
            )
        }
    ) {
        composable(Route.Splash.path) {
            SplashScreen(onDone = {
                val dest = when (user?.codeposte) {
                    Constants.POSTE_CONTROLEUR -> Route.ControleurHome.path
                    Constants.POSTE_LIVREUR -> Route.LivreurHome.path
                    else -> Route.Login.path
                }
                navController.navigate(dest) {
                    popUpTo(Route.Splash.path) { inclusive = true }
                }
            })
        }

        composable(Route.Login.path) {
            LoginScreen(onSignedIn = { p ->
                val dest = when (p.codeposte) {
                    Constants.POSTE_CONTROLEUR -> Route.ControleurHome.path
                    Constants.POSTE_LIVREUR -> Route.LivreurHome.path
                    else -> Route.Login.path
                }
                navController.navigate(dest) {
                    popUpTo(Route.Login.path) { inclusive = true }
                }
            })
        }

        composable(Route.ControleurHome.path) {
            ControleurHome(
                onOpenDelivery = { id ->
                    navController.navigate(Route.DeliveryDetail.build(id))
                },
                onOpenChat = { otherId ->
                    navController.navigate(Route.ChatConversation.build(otherId))
                },
                onCreateDelivery = { navController.navigate(Route.DeliveryNew.path) },
                onAddLivreur = { navController.navigate(Route.LivreurNew.path) },
                onEditLivreur = { id -> navController.navigate(Route.LivreurEdit.build(id)) }
            )
        }

        composable(Route.LivreurHome.path) {
            LivreurHome(
                onOpenDelivery = { id ->
                    navController.navigate(Route.DeliveryDetail.build(id))
                },
                onOpenChat = { otherId ->
                    navController.navigate(Route.ChatConversation.build(otherId))
                },
                onOpenUrgentChat = {
                    val controleurId = "P001"
                    navController.navigate(
                        Route.ChatConversation.build(controleurId, urgent = true)
                    )
                }
            )
        }

        composable(
            route = Route.DeliveryDetail.path,
            arguments = listOf(navArgument(Route.DeliveryDetail.ARG) { type = NavType.StringType })
        ) { entry ->
            val nocde = entry.arguments?.getString(Route.DeliveryDetail.ARG).orEmpty()
            val role = user?.codeposte
            if (role == Constants.POSTE_LIVREUR) {
                LivreurDeliveryDetailScreen(
                    nocde = nocde,
                    onBack = { navController.popBackStack() },
                    onUrgentChat = { commandeRef ->
                        navController.navigate(
                            Route.ChatConversation.build("P001", commandeRef = commandeRef, urgent = true)
                        )
                    }
                )
            } else {
                DeliveryDetailScreen(
                    nocde = nocde,
                    onBack = { navController.popBackStack() },
                    onContactLivreur = { livreurId ->
                        navController.navigate(
                            Route.ChatConversation.build(livreurId, commandeRef = nocde)
                        )
                    },
                    onEdit = { id -> navController.navigate(Route.DeliveryEdit.build(id)) }
                )
            }
        }

        composable(Route.DeliveryNew.path) {
            DeliveryFormScreen(onBack = { navController.popBackStack() })
        }

        composable(
            route = Route.DeliveryEdit.path,
            arguments = listOf(navArgument(Route.DeliveryEdit.ARG) { type = NavType.StringType })
        ) {
            DeliveryFormScreen(onBack = { navController.popBackStack() })
        }

        composable(Route.LivreurNew.path) {
            LivreurFormScreen(onBack = { navController.popBackStack() })
        }

        composable(
            route = Route.LivreurEdit.path,
            arguments = listOf(navArgument(Route.LivreurEdit.ARG) { type = NavType.StringType })
        ) {
            LivreurFormScreen(onBack = { navController.popBackStack() })
        }

        composable(
            route = Route.ChatConversation.path,
            arguments = listOf(
                navArgument(Route.ChatConversation.ARG_OTHER) { type = NavType.StringType },
                navArgument(Route.ChatConversation.ARG_COMMANDE) {
                    type = NavType.StringType; defaultValue = ""
                },
                navArgument(Route.ChatConversation.ARG_TEL) {
                    type = NavType.StringType; defaultValue = ""
                },
                navArgument(Route.ChatConversation.ARG_URGENT) {
                    type = NavType.BoolType; defaultValue = false
                }
            )
        ) { entry ->
            val args = entry.arguments
            ChatConversationScreen(
                otherId = args?.getString(Route.ChatConversation.ARG_OTHER).orEmpty(),
                initialCommandeRef = java.net.URLDecoder.decode(
                    args?.getString(Route.ChatConversation.ARG_COMMANDE).orEmpty(), "UTF-8"
                ),
                initialClientTel = java.net.URLDecoder.decode(
                    args?.getString(Route.ChatConversation.ARG_TEL).orEmpty(), "UTF-8"
                ),
                initialUrgent = args?.getBoolean(Route.ChatConversation.ARG_URGENT) ?: false,
                onBack = { navController.popBackStack() }
            )
        }

        composable(Route.MyProfile.path) {
            MyProfileScreen(onBack = { navController.popBackStack() })
        }
        composable(Route.EditMyInfo.path) {
            EditMyInfoScreen(onBack = { navController.popBackStack() })
        }
        composable(Route.ChangePassword.path) {
            ChangePasswordScreen(onBack = { navController.popBackStack() })
        }
    }
    }
}
