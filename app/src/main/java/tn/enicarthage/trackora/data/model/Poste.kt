package tn.enicarthage.trackora.data.model

import com.google.firebase.firestore.DocumentId

data class Poste(
    @DocumentId var codeposte: String = "",
    var libelle: String = "",
    var indice: Int = 0
)
