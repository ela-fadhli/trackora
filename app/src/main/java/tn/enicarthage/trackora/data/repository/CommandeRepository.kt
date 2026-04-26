package tn.enicarthage.trackora.data.repository

import com.google.firebase.firestore.FirebaseFirestore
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

    suspend fun getWithArticles(nocde: String): CommandeWithArticles? {
        val cmd = getById(nocde) ?: return null
        val ligSnap = firestore.collection("ligcdes")
            .whereEqualTo("nocde", nocde)
            .get()
            .await()
        val lignes = ligSnap.documents.mapNotNull { d ->
            d.toObject(LigCde::class.java)?.also { it.id = d.id }
        }
        val refs = lignes.map { it.refart }.distinct()
        val articles = mutableMapOf<String, Article>()
        for (ref in refs) {
            val art = firestore.collection("articles").document(ref).get().await()
                .toObject(Article::class.java)
            if (art != null) {
                art.refart = ref
                articles[ref] = art
            }
        }
        return CommandeWithArticles(cmd, lignes, articles)
    }

    suspend fun computeTotal(nocde: String): Double = getWithArticles(nocde)?.total ?: 0.0

    suspend fun all(): List<Commande> {
        val snap = firestore.collection("commandes").get().await()
        return snap.documents.mapNotNull { d ->
            d.toObject(Commande::class.java)?.also { it.nocde = d.id }
        }
    }

    suspend fun commandesWithoutLivraison(): List<Commande> {
        val all = all()
        val livIds = firestore.collection("livraisons").get().await()
            .documents.map { it.id }.toSet()
        return all.filter { it.nocde !in livIds }
    }
}
