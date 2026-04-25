package tn.enicarthage.trackora.data.model

import com.google.firebase.firestore.DocumentId

data class LivraisonCom(
    @DocumentId var nocde: String = "",
    var dateliv: String = "",
    var livreur: String = "",
    var modepay: String = "",
    var etatliv: String = "",
    var remarques: String = "",
    var ordreLiv: Int = 0
)
