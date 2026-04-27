package tn.enicarthage.trackora.data.repository

import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.tasks.await
import tn.enicarthage.trackora.data.model.Article
import tn.enicarthage.trackora.data.model.Commande
import tn.enicarthage.trackora.data.model.LigCde

data class CommandeWithArticles(
    val commande: Commande,
    val lignes: List<LigCde>,
    val articles: Map<String, Article>
) {
    val total: Double
        get() = lignes.sumOf { line ->
            val price = articles[line.refart]?.prixV ?: 0.0
            price * line.qtecde
        }
}

class CommandeRepository(private val firestore: FirebaseFirestore) {

    suspend fun getById(nocde: String): Commande? {
        val doc = firestore.collection("commandes").document(nocde).get().await()
        return doc.toObject(Commande::class.java)?.also { it.nocde = doc.id }
    }

    suspend fun getWithArticles(nocde: String): CommandeWithArticles? = coroutineScope {
        val cmdAsync = async { getById(nocde) }
        val lignesAsync = async {
            firestore.collection("ligcdes")
                .whereEqualTo("nocde", nocde)
                .get().await()
                .documents.mapNotNull { d ->
                    d.toObject(LigCde::class.java)?.also { it.id = d.id }
                }
        }
        val cmd = cmdAsync.await() ?: return@coroutineScope null
        val lignes = lignesAsync.await()
        val refs = lignes.map { it.refart }.distinct()
        val articles = refs.map { ref ->
            async {
                val a = firestore.collection("articles").document(ref).get().await()
                    .toObject(Article::class.java)
                if (a != null) { a.refart = ref; ref to a } else null
            }
        }.mapNotNull { it.await() }.toMap()
        CommandeWithArticles(cmd, lignes, articles)
    }

    suspend fun computeTotal(nocde: String): Double = getWithArticles(nocde)?.total ?: 0.0

    suspend fun all(): List<Commande> {
        val snap = firestore.collection("commandes").get().await()
        return snap.documents.mapNotNull { d ->
            d.toObject(Commande::class.java)?.also { it.nocde = d.id }
        }
    }

    suspend fun allArticles(): Map<String, Article> {
        val snap = firestore.collection("articles").get().await()
        return snap.documents.mapNotNull { d ->
            d.toObject(Article::class.java)?.also { it.refart = d.id }
        }.associateBy { it.refart }
    }

    /** Toutes les lignes de commande, regroupées par nocde. Une seule lecture Firestore. */
    suspend fun allLignesByCommande(): Map<String, List<LigCde>> {
        val snap = firestore.collection("ligcdes").get().await()
        return snap.documents.mapNotNull { d ->
            d.toObject(LigCde::class.java)?.also { it.id = d.id }
        }.groupBy { it.nocde }
    }

    suspend fun commandesWithoutLivraison(): List<Commande> = coroutineScope {
        val allAsync = async { all() }
        val livIdsAsync = async {
            firestore.collection("livraisons").get().await()
                .documents.map { it.id }.toSet()
        }
        allAsync.await().filter { it.nocde !in livIdsAsync.await() }
    }
}
