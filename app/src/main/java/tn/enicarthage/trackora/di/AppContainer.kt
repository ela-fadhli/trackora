package tn.enicarthage.trackora.di

import android.content.Context
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.firestoreSettings
import com.google.firebase.firestore.persistentCacheSettings
import tn.enicarthage.trackora.data.local.AppDatabase
import tn.enicarthage.trackora.data.remote.NetworkMonitor
import tn.enicarthage.trackora.data.repository.AuthRepository
import tn.enicarthage.trackora.data.repository.ClientRepository
import tn.enicarthage.trackora.data.repository.CommandeRepository
import tn.enicarthage.trackora.data.repository.DashboardRepository
import tn.enicarthage.trackora.data.repository.LivraisonRepository
import tn.enicarthage.trackora.data.repository.MessageRepository
import tn.enicarthage.trackora.data.repository.PersonnelRepository
import tn.enicarthage.trackora.data.repository.SyncManager
import tn.enicarthage.trackora.data.repository.UserSession

class AppContainer(context: Context) {
    val auth: FirebaseAuth = FirebaseAuth.getInstance()
    val firestore: FirebaseFirestore = FirebaseFirestore.getInstance().apply {
        // Persistent cache makes repeat reads instant and lets Firestore serve
        // queries from disk while a fresh network response is in flight.
        firestoreSettings = firestoreSettings {
            setLocalCacheSettings(
                persistentCacheSettings { }
            )
        }
    }
    val db: AppDatabase = AppDatabase.get(context)
    val session = UserSession(context)
    val networkMonitor = NetworkMonitor(context)

    val personnelRepository = PersonnelRepository(firestore, auth)
    val clientRepository = ClientRepository(firestore)
    val commandeRepository = CommandeRepository(firestore)
    val livraisonRepository = LivraisonRepository(firestore, db)
    val messageRepository = MessageRepository(firestore)
    val authRepository = AuthRepository(auth, firestore, session)
    val dashboardRepository = DashboardRepository(
        livraisonRepository, personnelRepository, clientRepository, commandeRepository
    )
    val syncManager = SyncManager(livraisonRepository, networkMonitor, session)
}
