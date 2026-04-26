package tn.enicarthage.trackora.data.repository

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import tn.enicarthage.trackora.data.model.Personnel
import tn.enicarthage.trackora.util.Constants

class PersonnelRepository(
    private val firestore: FirebaseFirestore,
    private val auth: FirebaseAuth
) {

    private val cache = mutableMapOf<String, Personnel>()

    /** Active livreurs only - what dropdowns and assignment lists use. */
    suspend fun getLivreurs(): List<Personnel> = fetchByPoste(Constants.POSTE_LIVREUR, activeOnly = true)

    /** All livreurs (active + disabled) for the management list. */
    suspend fun getAllLivreurs(): List<Personnel> = fetchByPoste(Constants.POSTE_LIVREUR, activeOnly = false)

    suspend fun getControleurs(): List<Personnel> = fetchByPoste(Constants.POSTE_CONTROLEUR, activeOnly = true)

    private suspend fun fetchByPoste(poste: String, activeOnly: Boolean): List<Personnel> {
        val snap = firestore.collection("personnel")
            .whereEqualTo("codeposte", poste)
            .get().await()
        return snap.documents.mapNotNull { d ->
            d.toObject(Personnel::class.java)?.also { it.idpers = d.id; cache[d.id] = it }
        }.filter { !activeOnly || it.active }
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

    /** Generates the next available "Pxxx" id by scanning current personnel docs. */
    suspend fun nextPersonnelId(): String {
        val snap = firestore.collection("personnel").get().await()
        val maxNum = snap.documents.map { it.id }
            .mapNotNull { id -> id.removePrefix("P").toIntOrNull() }
            .maxOrNull() ?: 0
        return "P%03d".format(maxNum + 1)
    }

    suspend fun createLivreur(personnel: Personnel, password: String): Result<String> = runCatching {
        require(personnel.login.isNotBlank()) { "Identifiant requis" }
        require(personnel.nompers.isNotBlank() && personnel.prenompers.isNotBlank()) { "Nom et prénom requis" }
        require(password.length >= 6) { "Le mot de passe doit faire au moins 6 caractères" }

        val email = "${personnel.login.trim().lowercase()}${Constants.EMAIL_DOMAIN}"
        try {
            auth.createUserWithEmailAndPassword(email, password).await()
        } catch (e: Exception) {
            // If the auth user already exists we still want the Firestore write to succeed,
            // but otherwise re-throw so the caller can show the error.
            if (e !is com.google.firebase.auth.FirebaseAuthUserCollisionException) throw e
        }

        val id = personnel.idpers.ifBlank { nextPersonnelId() }
        firestore.collection("personnel").document(id).set(
            mapOf(
                "nompers" to personnel.nompers,
                "prenompers" to personnel.prenompers,
                "adrpers" to personnel.adrpers,
                "villepers" to personnel.villepers,
                "telpers" to personnel.telpers,
                "d_embauche" to personnel.d_embauche.ifBlank {
                    tn.enicarthage.trackora.util.DateUtils.today()
                },
                "login" to personnel.login.trim(),
                "motP" to password,
                "codeposte" to Constants.POSTE_LIVREUR,
                "active" to true
            )
        ).await()
        cache.remove(id)
        id
    }

    suspend fun updatePersonnel(idpers: String, fields: Map<String, Any>): Result<Unit> = runCatching {
        require(idpers.isNotBlank()) { "Identifiant personnel requis" }
        firestore.collection("personnel").document(idpers).update(fields).await()
        cache.remove(idpers)
    }

    suspend fun setActive(idpers: String, active: Boolean): Result<Unit> = runCatching {
        firestore.collection("personnel").document(idpers).update("active", active).await()
        cache.remove(idpers)
    }
}
