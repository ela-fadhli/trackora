package tn.enicarthage.trackora.data.model

import com.google.firebase.firestore.DocumentId

data class Commande(
    @DocumentId var nocde: String = "",
    var noclt: String = "",
    var datecde: String = "",
    var etatcde: String = ""
)
