package tn.enicarthage.trackora.data.model

import com.google.firebase.firestore.DocumentId

data class Client(
    @DocumentId var noclt: String = "",
    var nomclt: String = "",
    var prenomclt: String = "",
    var adrclt: String = "",
    var villeclt: String = "",
    var code_postal: String = "",
    var telclt: String = "",
    var adrmail: String = ""
) {
    val fullName: String get() = "$prenomclt $nomclt".trim()
}
