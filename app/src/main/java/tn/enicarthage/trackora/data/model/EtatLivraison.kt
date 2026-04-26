package tn.enicarthage.trackora.data.model

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import tn.enicarthage.trackora.ui.theme.LocalStatusPalette
import tn.enicarthage.trackora.util.Constants

enum class EtatLivraison(val raw: String, val label: String) {
    EN_ATTENTE(Constants.ETATLIV_EN_ATTENTE, "En attente"),
    CONFIRMEE(Constants.ETATLIV_CONFIRMEE, "Confirmée"),
    EN_COURS(Constants.ETATLIV_EN_COURS, "En cours"),
    LIVREE(Constants.ETATLIV_LIVREE, "Livrée"),
    NON_LIVREE(Constants.ETATLIV_NON_LIVREE, "Non livrée"),
    REPORTEE(Constants.ETATLIV_REPORTEE, "Reportée"),
    ANNULEE(Constants.ETATLIV_ANNULEE, "Annulée");

    val requiresReason: Boolean
        get() = this == NON_LIVREE || this == REPORTEE

    /** States the livreur is allowed to set themselves. */
    val livreurSelectable: Boolean
        get() = this != CONFIRMEE && this != ANNULEE

    val isTerminal: Boolean
        get() = this == LIVREE || this == ANNULEE

    @Composable
    fun color(): Color {
        val p = LocalStatusPalette.current
        return when (this) {
            EN_ATTENTE -> p.enAttente
            CONFIRMEE -> p.confirmee
            EN_COURS -> p.enCours
            LIVREE -> p.livree
            NON_LIVREE -> p.nonLivree
            REPORTEE -> p.reportee
            ANNULEE -> p.annulee
        }
    }

    companion object {
        fun fromRaw(raw: String?): EtatLivraison =
            entries.firstOrNull { it.raw == raw } ?: EN_ATTENTE

        /** States the livreur picker should expose. */
        val livreurChoices: List<EtatLivraison> = entries.filter { it.livreurSelectable }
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
