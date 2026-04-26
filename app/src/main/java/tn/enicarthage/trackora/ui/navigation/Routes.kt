package tn.enicarthage.trackora.ui.navigation

sealed class Route(val path: String) {
    data object Splash : Route("splash")
    data object Login : Route("login")

    data object ControleurHome : Route("controleur/home")
    data object ControleurLivraisons : Route("controleur/livraisons")
    data object ControleurDashboard : Route("controleur/dashboard")
    data object ControleurMessages : Route("controleur/messages")
    data object ControleurLivreurs : Route("controleur/livreurs")
    data object LivreurNew : Route("livreurs/new")
    data object LivreurEdit : Route("livreurs/{idpers}/edit") {
        fun build(idpers: String) = "livreurs/$idpers/edit"
        const val ARG = "idpers"
    }

    data object LivreurHome : Route("livreur/home")
    data object LivreurRoute : Route("livreur/route")
    data object LivreurMessages : Route("livreur/messages")

    data object DeliveryDetail : Route("delivery/{nocde}") {
        fun build(nocde: String) = "delivery/$nocde"
        const val ARG = "nocde"
    }
    data object DeliveryNew : Route("delivery/new")
    data object DeliveryEdit : Route("delivery/{nocde}/edit") {
        fun build(nocde: String) = "delivery/$nocde/edit"
        const val ARG = "nocde"
    }
    data object ChatConversation : Route("chat/{otherId}?commandeRef={commandeRef}&clientTel={clientTel}&urgent={urgent}") {
        fun build(
            otherId: String,
            commandeRef: String = "",
            clientTel: String = "",
            urgent: Boolean = false
        ): String {
            val cr = java.net.URLEncoder.encode(commandeRef, "UTF-8")
            val ct = java.net.URLEncoder.encode(clientTel, "UTF-8")
            return "chat/$otherId?commandeRef=$cr&clientTel=$ct&urgent=$urgent"
        }
        const val ARG_OTHER = "otherId"
        const val ARG_COMMANDE = "commandeRef"
        const val ARG_TEL = "clientTel"
        const val ARG_URGENT = "urgent"
    }
    data object MyProfile : Route("profile/me")
    data object EditMyInfo : Route("profile/edit")
    data object ChangePassword : Route("profile/password")
}
