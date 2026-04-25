package tn.enicarthage.trackora.data.model

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import tn.enicarthage.trackora.ui.theme.LocalStatusPalette
import tn.enicarthage.trackora.util.Constants

enum class EtatLivraison(val raw: String, val label: String) {
    EN_ATTENTE(Constants.ETATLIV_EN_ATTENTE, "En attente"),
    EN_COURS(Constants.ETATLIV_EN_COURS, "En cours"),
    LIVREE(Constants.ETATLIV_LIVREE, "Livrée"),
    NON_LIVREE(Constants.ETATLIV_NON_LIVREE, "Non livrée"),
    REPORTEE(Constants.ETATLIV_REPORTEE, "Reportée");

    val requiresReason: Boolean
        get() = this == NON_LIVREE || this == REPORTEE

    @Composable
    fun color(): Color {
        val p = LocalStatusPalette.current
        return when (this) {
            EN_ATTENTE -> p.enAttente
            EN_COURS -> p.enCours
            LIVREE -> p.livree
            NON_LIVREE -> p.nonLivree
            REPORTEE -> p.reportee
        }
    }

    companion object {
        fun fromRaw(raw: String?): EtatLivraison =
            entries.firstOrNull { it.raw == raw } ?: EN_ATTENTE
    }
}

enum class NonDeliveryReason(val label: String) {
    INJOIGNABLE("Client injoignable par téléphone"),
    REFUS("Client a refusé la livraison"),
    ADRESSE("Adresse erronée / introuvable"),
    ABSENT("Client absent"),
    ENDOMMAGE("Marchandise endommagée"),
    AUTRE("Autre");

    companion object {
        val presets: List<NonDeliveryReason> = entries.filter { it != AUTRE }
    }
}
