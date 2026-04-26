package tn.enicarthage.trackora.data.repository

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import tn.enicarthage.trackora.data.model.Personnel
import tn.enicarthage.trackora.util.Constants

class AuthRepository(
    private val auth: FirebaseAuth,
    private val firestore: FirebaseFirestore,
    private val session: UserSession
) {
    init {
        auth.addAuthStateListener { fa ->
            if (fa.currentUser == null && session.current != null) {
                session.clear()
            }
        }
    }

    suspend fun login(login: String, password: String): Result<Personnel> = runCatching {
        val email = login.trim().lowercase() + Constants.EMAIL_DOMAIN
        auth.signInWithEmailAndPassword(email, password).await()
        val snap = firestore.collection("personnel")
            .whereEqualTo("login", login.trim())
            .limit(1)
            .get()
            .await()
        val doc = snap.documents.firstOrNull()
            ?: error("Compte trouvé mais profil personnel introuvable")
        val personnel = doc.toObject(Personnel::class.java)
            ?: error("Profil personnel invalide")
        personnel.idpers = doc.id
        if (!personnel.active) {
            auth.signOut()
            session.clear()
            throw IllegalStateException("Votre compte a été désactivé. Contactez votre responsable.")
        }
        session.setUser(personnel)
        personnel
    }

    fun logout() {
        auth.signOut()
        session.clear()
    }

    fun isLoggedIn(): Boolean = auth.currentUser != null && session.current != null
}
