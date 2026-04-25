package tn.enicarthage.trackora.data.model

import com.google.firebase.firestore.DocumentId

data class Article(
    @DocumentId var refart: String = "",
    var designation: String = "",
    var prixA: Double = 0.0,
    var prixV: Double = 0.0,
    var codetva: Double = 0.0,
    var categorie: String = "",
    var qtestk: Int = 0
)
