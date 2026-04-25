package tn.enicarthage.trackora.data.repository

import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import tn.enicarthage.trackora.data.model.Client

class ClientRepository(private val firestore: FirebaseFirestore) {

    private val cache = mutableMapOf<String, Client>()

    suspend fun getById(noclt: String): Client? {
        cache[noclt]?.let { return it }
        val doc = firestore.collection("clients").document(noclt).get().await()
        return doc.toObject(Client::class.java)?.also {
            it.noclt = doc.id
            cache[noclt] = it
        }
    }

    suspend fun getAll(): List<Client> {
        val snap = firestore.collection("clients").get().await()
        return snap.documents.mapNotNull { d ->
            d.toObject(Client::class.java)?.also { it.noclt = d.id; cache[d.id] = it }
        }
    }
}
