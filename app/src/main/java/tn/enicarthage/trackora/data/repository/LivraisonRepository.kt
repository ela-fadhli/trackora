package tn.enicarthage.trackora.data.repository

import android.util.Log
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.async
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.tasks.await
import tn.enicarthage.trackora.data.local.AppDatabase
import tn.enicarthage.trackora.data.local.ClientEntity
import tn.enicarthage.trackora.data.local.CommandeEntity
import tn.enicarthage.trackora.data.local.LigCdeEntity
import tn.enicarthage.trackora.data.local.LivraisonEntity
import tn.enicarthage.trackora.data.local.PendingUpdateEntity
import tn.enicarthage.trackora.data.model.Article
import tn.enicarthage.trackora.data.model.Client
import tn.enicarthage.trackora.data.model.Commande
import tn.enicarthage.trackora.data.model.EtatLivraison
import tn.enicarthage.trackora.data.model.LigCde
import tn.enicarthage.trackora.data.model.LivraisonCom
import tn.enicarthage.trackora.util.DateUtils

data class LivraisonSummary(
    val livraison: LivraisonCom,
    val commande: Commande?,
    val client: Client?,
    val total: Double
)

class LivraisonRepository(
    private val firestore: FirebaseFirestore,
    private val db: AppDatabase
) {
    private val col = firestore.collection("livraisons")

    suspend fun getAll(dateFrom: String, dateTo: String): List<LivraisonCom> {
        val snap = col
            .whereGreaterThanOrEqualTo("dateliv", dateFrom)
            .whereLessThanOrEqualTo("dateliv", dateTo)
            .get()
            .await()
        return snap.documents.mapNotNull { d ->
            d.toObject(LivraisonCom::class.java)?.also { it.nocde = d.id }
        }
    }

    fun observeForDate(date: String): Flow<List<LivraisonCom>> = callbackFlow {
        val reg: ListenerRegistration = col
            .whereEqualTo("dateliv", date)
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    // Don't kill the flow; the listener auto-recovers when Firestore does.
                    Log.w("LivraisonRepository", "observeForDate listener error: ${err.message}", err)
                    trySend(emptyList()); return@addSnapshotListener
                }
                val list = snap?.documents?.mapNotNull { d ->
                    d.toObject(LivraisonCom::class.java)?.also { it.nocde = d.id }
                } ?: emptyList()
                trySend(list.sortedBy { it.ordreLiv })
            }
        awaitClose { reg.remove() }
    }

    /** Real-time listener on a date range. Stays alive across transient
     *  Firestore errors (auth not ready yet, network blip, ...) so the
     *  list is never stuck on a forever-loading state. */
    fun observeRange(from: String, to: String): Flow<List<LivraisonCom>> = callbackFlow {
        val reg: ListenerRegistration = col
            .whereGreaterThanOrEqualTo("dateliv", from)
            .whereLessThanOrEqualTo("dateliv", to)
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    Log.w("LivraisonRepository", "observeRange listener error: ${err.message}", err)
                    trySend(emptyList()); return@addSnapshotListener
                }
                val list = snap?.documents?.mapNotNull { d ->
                    d.toObject(LivraisonCom::class.java)?.also { it.nocde = d.id }
                } ?: emptyList()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    fun observeForLivreurToday(livreurId: String): Flow<List<LivraisonCom>> = callbackFlow {
        val today = DateUtils.today()
        val reg = col
            .whereEqualTo("livreur", livreurId)
            .whereEqualTo("dateliv", today)
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    Log.w("LivraisonRepository", "observeForLivreurToday listener error: ${err.message}", err)
                    trySend(emptyList()); return@addSnapshotListener
                }
                val list = snap?.documents?.mapNotNull { d ->
                    d.toObject(LivraisonCom::class.java)?.also { it.nocde = d.id }
                } ?: emptyList()
                trySend(list.sortedBy { it.ordreLiv })
            }
        awaitClose { reg.remove() }
    }

    suspend fun getById(nocde: String): LivraisonCom? {
        val d = col.document(nocde).get().await()
        return d.toObject(LivraisonCom::class.java)?.also { it.nocde = d.id }
    }

    suspend fun create(livraison: LivraisonCom): Result<Unit> = runCatching {
        require(livraison.nocde.isNotBlank()) { "Numéro de commande requis" }
        require(livraison.livreur.isNotBlank()) { "Livreur requis" }
        require(livraison.dateliv.isNotBlank()) { "Date de livraison requise" }
        val existing = col.document(livraison.nocde).get().await()
        require(!existing.exists()) { "Une livraison existe déjà pour cette commande" }
        val etat = EtatLivraison.fromRaw(livraison.etatliv)
        require(!etat.requiresReason || livraison.remarques.isNotBlank()) {
            "Une raison est obligatoire pour ce statut"
        }
        col.document(livraison.nocde).set(
            mapOf(
                "dateliv" to livraison.dateliv,
                "livreur" to livraison.livreur,
                "modepay" to livraison.modepay,
                "etatliv" to livraison.etatliv.ifBlank { EtatLivraison.EN_ATTENTE.raw },
                "remarques" to (if (etat.requiresReason) livraison.remarques else ""),
                "ordreLiv" to livraison.ordreLiv
            )
        ).await()
    }

    suspend fun updateMeta(
        nocde: String,
        livreurId: String,
        dateliv: String,
        modepay: String,
        ordreLiv: Int,
        etat: EtatLivraison,
        remarques: String
    ): Result<Unit> = runCatching {
        require(nocde.isNotBlank()) { "Numéro de commande requis" }
        require(livreurId.isNotBlank()) { "Livreur requis" }
        require(dateliv.isNotBlank()) { "Date de livraison requise" }
        require(!etat.requiresReason || remarques.isNotBlank()) {
            "Une raison est obligatoire pour ce statut"
        }
        col.document(nocde).update(
            mapOf(
                "livreur" to livreurId,
                "dateliv" to dateliv,
                "modepay" to modepay,
                "ordreLiv" to ordreLiv,
                "etatliv" to etat.raw,
                "remarques" to (if (etat.requiresReason) remarques else "")
            )
        ).await()
    }

    suspend fun maxOrdreFor(livreurId: String, date: String): Int {
        val snap = col
            .whereEqualTo("livreur", livreurId)
            .whereEqualTo("dateliv", date)
            .get().await()
        return snap.documents.mapNotNull { it.getLong("ordreLiv")?.toInt() }.maxOrNull() ?: 0
    }

    suspend fun updateStatus(nocde: String, etat: EtatLivraison, remarques: String): Result<Unit> = runCatching {
        require(!etat.requiresReason || remarques.isNotBlank()) {
            "Une raison est obligatoire pour ce statut"
        }
        col.document(nocde).update(
            mapOf(
                "etatliv" to etat.raw,
                "remarques" to (if (etat.requiresReason) remarques else "")
            )
        ).await()
    }

    suspend fun searchAndFilter(
        date: String? = null,
        livreurId: String? = null,
        etat: String? = null,
        nocdeQuery: String? = null
    ): List<LivraisonCom> {
        var q: com.google.firebase.firestore.Query = col
        if (!date.isNullOrBlank()) q = q.whereEqualTo("dateliv", date)
        if (!livreurId.isNullOrBlank()) q = q.whereEqualTo("livreur", livreurId)
        if (!etat.isNullOrBlank()) q = q.whereEqualTo("etatliv", etat)
        val snap = q.get().await()
        var list = snap.documents.mapNotNull { d ->
            d.toObject(LivraisonCom::class.java)?.also { it.nocde = d.id }
        }
        if (!nocdeQuery.isNullOrBlank()) {
            val needle = nocdeQuery.trim().uppercase()
            list = list.filter { it.nocde.uppercase().contains(needle) }
        }
        return list
    }

    suspend fun syncToRoom(livreurId: String) = coroutineScope {
        val today = DateUtils.today()

        // Fetch livraisons + all reference data in parallel (4 round-trips total).
        val livraisonsAsync = async {
            col.whereEqualTo("livreur", livreurId)
                .whereEqualTo("dateliv", today)
                .get().await()
                .documents.mapNotNull { d ->
                    d.toObject(LivraisonCom::class.java)?.also { it.nocde = d.id }
                }
        }
        val commandesAsync = async {
            firestore.collection("commandes").get().await()
                .documents.mapNotNull { d ->
                    d.toObject(Commande::class.java)?.also { it.nocde = d.id }
                }.associateBy { it.nocde }
        }
        val articlesAsync = async {
            firestore.collection("articles").get().await()
                .documents.mapNotNull { d ->
                    d.toObject(Article::class.java)?.also { it.refart = d.id }
                }.associateBy { it.refart }
        }
        val ligByCmdAsync = async {
            firestore.collection("ligcdes").get().await()
                .documents.mapNotNull { d ->
                    d.toObject(LigCde::class.java)?.also { it.id = d.id }
                }.groupBy { it.nocde }
        }
        val clientsAsync = async {
            firestore.collection("clients").get().await()
                .documents.mapNotNull { d ->
                    d.toObject(Client::class.java)?.also { it.noclt = d.id }
                }.associateBy { it.noclt }
        }

        val livraisons = livraisonsAsync.await()
        val commandesById = commandesAsync.await()
        val articlesById = articlesAsync.await()
        val ligByCmd = ligByCmdAsync.await()
        val clientsById = clientsAsync.await()

        db.livraisonDao().clearForLivreurDate(livreurId, today)
        db.livraisonDao().insertAll(livraisons.map { it.toEntity() })

        val commandeIds = livraisons.map { it.nocde }.toSet()
        val commandes = commandeIds.mapNotNull { commandesById[it] }
        val clientIds = commandes.map { it.noclt }.toSet()

        val ligEntities = commandeIds.flatMap { cmdId ->
            ligByCmd[cmdId].orEmpty().map { l ->
                val art = articlesById[l.refart]
                LigCdeEntity(
                    nocde = cmdId, refart = l.refart,
                    designation = art?.designation.orEmpty(),
                    prixV = art?.prixV ?: 0.0,
                    qtecde = l.qtecde
                )
            }
        }
        db.commandeDao().insertAll(commandes.map {
            CommandeEntity(it.nocde, it.noclt, it.datecde, it.etatcde)
        })
        db.ligCdeDao().insertAll(ligEntities)

        val clientList = clientIds.mapNotNull { clientsById[it] }.map { c ->
            ClientEntity(
                c.noclt, c.nomclt, c.prenomclt, c.adrclt, c.villeclt,
                c.code_postal, c.telclt, c.adrmail
            )
        }
        db.clientDao().insertAll(clientList)
    }

    suspend fun queueOfflineUpdate(nocde: String, etat: EtatLivraison, remarques: String) {
        require(!etat.requiresReason || remarques.isNotBlank()) {
            "Une raison est obligatoire pour ce statut"
        }
        db.livraisonDao().updateStatus(nocde, etat.raw, if (etat.requiresReason) remarques else "")
        db.pendingUpdateDao().insert(
            PendingUpdateEntity(
                nocde = nocde,
                newEtat = etat.raw,
                remarques = if (etat.requiresReason) remarques else "",
                timestamp = System.currentTimeMillis()
            )
        )
    }

    suspend fun pushPendingUpdates(): Int {
        val pending = db.pendingUpdateDao().getAll()
        var pushed = 0
        for (p in pending) {
            try {
                col.document(p.nocde).update(
                    mapOf("etatliv" to p.newEtat, "remarques" to p.remarques)
                ).await()
                db.pendingUpdateDao().delete(p)
                pushed++
            } catch (_: Exception) {
                break
            }
        }
        return pushed
    }
}

private fun LivraisonCom.toEntity() = LivraisonEntity(
    nocde = nocde,
    dateliv = dateliv,
    livreur = livreur,
    modepay = modepay,
    etatliv = etatliv,
    remarques = remarques,
    ordreLiv = ordreLiv
)
