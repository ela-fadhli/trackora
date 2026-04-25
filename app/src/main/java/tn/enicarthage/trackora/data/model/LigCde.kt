package tn.enicarthage.trackora.data.model

import com.google.firebase.firestore.DocumentId

data class LigCde(
    @DocumentId var id: String = "",
    var nocde: String = "",
    var refart: String = "",
    var qtecde: Int = 0
)
