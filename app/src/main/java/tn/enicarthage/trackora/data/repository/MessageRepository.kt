package tn.enicarthage.trackora.data.repository

import android.util.Log
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.catch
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
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    Log.w("MessageRepository", "listener error: ${err.message}", err)
                    trySend(emptyList()); return@addSnapshotListener
                }
                val list = snap?.documents?.mapNotNull { d ->
                    d.toObject(Message::class.java)?.also { it.id = d.id }
                }?.filter {
                    (it.senderId == userA && it.receiverId == userB) ||
                            (it.senderId == userB && it.receiverId == userA)
                }?.sortedBy { it.timestamp } ?: emptyList()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }.catchAndLog("observeConversation")

    fun observeIncoming(userId: String): Flow<List<Message>> = callbackFlow {
        if (userId.isBlank()) { trySend(emptyList()); awaitClose { }; return@callbackFlow }
        val reg = col
            .whereEqualTo("receiverId", userId)
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    Log.w("MessageRepository", "listener error: ${err.message}", err)
                    trySend(emptyList()); return@addSnapshotListener
                }
                val list = snap?.documents?.mapNotNull { d ->
                    d.toObject(Message::class.java)?.also { it.id = d.id }
                }?.sortedByDescending { it.timestamp } ?: emptyList()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }.catchAndLog("observeIncoming")

    fun observeAllForUser(userId: String): Flow<List<Message>> = callbackFlow {
        if (userId.isBlank()) { trySend(emptyList()); awaitClose { }; return@callbackFlow }
        val reg = col.addSnapshotListener { snap, err ->
            if (err != null) { close(err); return@addSnapshotListener }
            val list = snap?.documents?.mapNotNull { d ->
                d.toObject(Message::class.java)?.also { it.id = d.id }
            }?.filter { it.senderId == userId || it.receiverId == userId }
                ?.sortedByDescending { it.timestamp } ?: emptyList()
            trySend(list)
        }
        awaitClose { reg.remove() }
    }.catchAndLog("observeAllForUser")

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

private fun <T> Flow<T>.catchAndLog(tag: String): Flow<T> = catch { e ->
    Log.w("MessageRepository", "$tag failed: ${e.message}", e)
}
