package tn.enicarthage.trackora.data.model

import com.google.firebase.firestore.DocumentId

data class Message(
    @DocumentId var id: String = "",
    var senderId: String = "",
    var receiverId: String = "",
    var content: String = "",
    var timestamp: Long = 0L,
    var type: String = "info",
    var commandeRef: String = "",
    var clientTel: String = "",
    var read: Boolean = false
)
