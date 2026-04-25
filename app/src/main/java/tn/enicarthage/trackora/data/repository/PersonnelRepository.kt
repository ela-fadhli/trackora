package tn.enicarthage.trackora.data.repository

import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import tn.enicarthage.trackora.data.model.Personnel
import tn.enicarthage.trackora.util.Constants

class PersonnelRepository(private val firestore: FirebaseFirestore) {

    private val cache = mutableMapOf<String, Personnel>()

    suspend fun getLivreurs(): List<Personnel> {
        val snap = firestore.collection("personnel")
            .whereEqualTo("codeposte", Constants.POSTE_LIVREUR)
            .get()
            .await()
        return snap.documents.mapNotNull { d ->
            d.toObject(Personnel::class.java)?.also { it.idpers = d.id; cache[d.id] = it }
        }
    }

    suspend fun getControleurs(): List<Personnel> {
        val snap = firestore.collection("personnel")
            .whereEqualTo("codeposte", Constants.POSTE_CONTROLEUR)
            .get()
            .await()
        return snap.documents.mapNotNull { d ->
            d.toObject(Personnel::class.java)?.also { it.idpers = d.id; cache[d.id] = it }
        }
    }

    suspend fun getById(idpers: String): Personnel? {
        cache[idpers]?.let { return it }
        val doc = firestore.collection("personnel").document(idpers).get().await()
        return doc.toObject(Personnel::class.java)?.also {
            it.idpers = doc.id
            cache[idpers] = it
        }
    }

    suspend fun firstControleurId(): String? = getControleurs().firstOrNull()?.idpers
}
