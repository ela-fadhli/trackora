package tn.enicarthage.trackora.data.repository

import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import tn.enicarthage.trackora.data.model.Message
import tn.enicarthage.trackora.util.Constants

class MessageRepository(private val firestore: FirebaseFirestore) {

    private val col = firestore.collection("messages")

    suspend fun send(
        senderId: String,
        receiverId: String,
        content: String,
        type: String = Constants.MESSAGE_TYPE_INFO,
        commandeRef: String = "",
        clientTel: String = ""
    ): Result<Unit> = runCatching {
        val msg = Message(
            senderId = senderId,
            receiverId = receiverId,
            content = content,
            timestamp = System.currentTimeMillis(),
            type = type,
            commandeRef = commandeRef,
            clientTel = clientTel,
            read = false
        )
        col.add(msg).await()
    }

    fun observeConversation(userA: String, userB: String): Flow<List<Message>> = callbackFlow {
        val reg = col
            .whereIn("senderId", listOf(userA, userB))
            .orderBy("timestamp", Query.Direction.ASCENDING)
            .addSnapshotListener { snap, err ->
                if (err != null) { close(err); return@addSnapshotListener }
                val list = snap?.documents?.mapNotNull { d ->
                    d.toObject(Message::class.java)?.also { it.id = d.id }
                }?.filter { (it.senderId == userA && it.receiverId == userB) ||
                            (it.senderId == userB && it.receiverId == userA) } ?: emptyList()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    fun observeIncoming(userId: String): Flow<List<Message>> = callbackFlow {
        val reg = col
            .whereEqualTo("receiverId", userId)
            .orderBy("timestamp", Query.Direction.DESCENDING)
            .addSnapshotListener { snap, err ->
                if (err != null) { close(err); return@addSnapshotListener }
                val list = snap?.documents?.mapNotNull { d ->
                    d.toObject(Message::class.java)?.also { it.id = d.id }
                } ?: emptyList()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    fun observeAllForUser(userId: String): Flow<List<Message>> = callbackFlow {
        val reg = col
            .orderBy("timestamp", Query.Direction.DESCENDING)
            .addSnapshotListener { snap, err ->
                if (err != null) { close(err); return@addSnapshotListener }
                val list = snap?.documents?.mapNotNull { d ->
                    d.toObject(Message::class.java)?.also { it.id = d.id }
                }?.filter { it.senderId == userId || it.receiverId == userId } ?: emptyList()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    suspend fun markConversationRead(userId: String, otherId: String) {
        val snap = col
            .whereEqualTo("receiverId", userId)
            .whereEqualTo("senderId", otherId)
            .whereEqualTo("read", false)
            .get().await()
        for (d in snap.documents) {
            d.reference.update("read", true)
        }
    }
}
