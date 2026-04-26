package tn.enicarthage.trackora.data.model

import com.google.firebase.firestore.DocumentId

data class Personnel(
    @DocumentId var idpers: String = "",
    var nompers: String = "",
    var prenompers: String = "",
    var adrpers: String = "",
    var villepers: String = "",
    var telpers: String = "",
    var d_embauche: String = "",
    var login: String = "",
    var motP: String = "",
    var codeposte: String = "",
    var active: Boolean = true
) {
    val fullName: String get() = "$prenompers $nompers".trim()
}
