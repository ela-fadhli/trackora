package tn.enicarthage.trackora.util

object Constants {
    const val EMAIL_DOMAIN = "@trackora.app"
    const val POSTE_CONTROLEUR = "CTR"
    const val POSTE_LIVREUR = "LIV"

    const val DATE_PATTERN = "yyyy-MM-dd"
    const val TIME_PATTERN = "HH:mm"
    const val DATETIME_PATTERN = "yyyy-MM-dd HH:mm"

    const val MESSAGE_TYPE_INFO = "info"
    const val MESSAGE_TYPE_URGENCE = "urgence"

    const val ETATLIV_EN_ATTENTE = "en_attente"
    const val ETATLIV_CONFIRMEE = "confirmee"
    const val ETATLIV_EN_COURS = "en_cours"
    const val ETATLIV_LIVREE = "livree"
    const val ETATLIV_NON_LIVREE = "non_livree"
    const val ETATLIV_REPORTEE = "reportee"
    const val ETATLIV_ANNULEE = "annulee"

    const val SYNC_INTERVAL_MS = 15L * 60L * 1000L
}
