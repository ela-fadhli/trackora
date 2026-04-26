package tn.enicarthage.trackora.data.repository

import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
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
                    close(err); return@addSnapshotListener
                }
                val list = snap?.documents?.mapNotNull { d ->
                    d.toObject(LivraisonCom::class.java)?.also { it.nocde = d.id }
                } ?: emptyList()
                trySend(list.sortedBy { it.ordreLiv })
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
                    close(err); return@addSnapshotListener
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

    suspend fun syncToRoom(livreurId: String) {
        val today = DateUtils.today()
        val livraisons = col
            .whereEqualTo("livreur", livreurId)
            .whereEqualTo("dateliv", today)
            .get().await()
            .documents
            .mapNotNull { d ->
                d.toObject(LivraisonCom::class.java)?.also { it.nocde = d.id }
            }

        db.livraisonDao().clearForLivreurDate(livreurId, today)
        db.livraisonDao().insertAll(livraisons.map { it.toEntity() })

        val commandeIds = livraisons.map { it.nocde }
        val commandes = mutableListOf<Commande>()
        val ligEntities = mutableListOf<LigCdeEntity>()
        val clientIds = mutableSetOf<String>()
        val articleCache = mutableMapOf<String, Article>()

        for (id in commandeIds) {
            val cmdDoc = firestore.collection("commandes").document(id).get().await()
            val cmd = cmdDoc.toObject(Commande::class.java)?.also { it.nocde = cmdDoc.id }
            if (cmd != null) {
                commandes.add(cmd)
                clientIds.add(cmd.noclt)
            }
            val ligSnap = firestore.collection("ligcdes")
                .whereEqualTo("nocde", id).get().await()
            for (lDoc in ligSnap.documents) {
                val l = lDoc.toObject(LigCde::class.java) ?: continue
                val art = articleCache.getOrPut(l.refart) {
                    val a = firestore.collection("articles").document(l.refart).get().await()
                        .toObject(Article::class.java) ?: Article(refart = l.refart)
                    a.refart = l.refart
                    a
                }
                ligEntities += LigCdeEntity(
                    nocde = id, refart = l.refart,
                    designation = art.designation, prixV = art.prixV,
                    qtecde = l.qtecde
                )
            }
        }
        db.commandeDao().insertAll(commandes.map {
            CommandeEntity(it.nocde, it.noclt, it.datecde, it.etatcde)
        })
        db.ligCdeDao().insertAll(ligEntities)

        val clientList = mutableListOf<ClientEntity>()
        for (cid in clientIds) {
            val c = firestore.collection("clients").document(cid).get().await()
                .toObject(Client::class.java)
            if (c != null) {
                clientList += ClientEntity(
                    cid, c.nomclt, c.prenomclt, c.adrclt, c.villeclt,
                    c.code_postal, c.telclt, c.adrmail
                )
            }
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
