package tn.enicarthage.trackora.data.repository

import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import tn.enicarthage.trackora.data.model.Client
import tn.enicarthage.trackora.data.model.Commande
import tn.enicarthage.trackora.data.model.EtatLivraison
import tn.enicarthage.trackora.data.model.LivraisonCom
import tn.enicarthage.trackora.data.model.Personnel
import tn.enicarthage.trackora.util.DateUtils

data class GroupStats(
    val key: String,
    val label: String,
    val countsByEtat: Map<EtatLivraison, Int>,
    val total: Int,
    val nonLivreesWithReasons: List<Pair<String, String>> = emptyList()
)

data class DashboardSnapshot(
    val total: Int,
    val livrees: Int,
    val nonLivrees: Int,
    val enCours: Int,
    val enAttente: Int,
    val reportees: Int,
    val parLivreur: List<GroupStats>,
    val parClient: List<GroupStats>
) {
    val pctLivrees: Int get() = if (total == 0) 0 else (livrees * 100 / total)
    val pctNonLivrees: Int get() = if (total == 0) 0 else (nonLivrees * 100 / total)
}

class DashboardRepository(
    private val livraisonRepository: LivraisonRepository,
    private val personnelRepository: PersonnelRepository,
    private val clientRepository: ClientRepository,
    private val commandeRepository: CommandeRepository
) {
    suspend fun snapshot(
        dateFrom: String = DateUtils.today(),
        dateTo: String = DateUtils.today()
    ): DashboardSnapshot = coroutineScope {
        // 4 parallel reads instead of N+1 sequential ones.
        val livraisonsAsync = async { livraisonRepository.getAll(dateFrom, dateTo) }
        val livreursAsync = async { personnelRepository.getAllLivreurs().associateBy { it.idpers } }
        val commandesAsync = async { commandeRepository.all().associateBy { it.nocde } }
        val clientsAsync = async { clientRepository.getAll().associateBy { it.noclt } }

        val livraisons = livraisonsAsync.await()
        val livreurs = livreursAsync.await()
        val commandes = commandesAsync.await()
        val clients = clientsAsync.await()

        val byEtat = livraisons.groupBy { EtatLivraison.fromRaw(it.etatliv) }
            .mapValues { it.value.size }

        val parLivreur = livraisons
            .groupBy { it.livreur }
            .map { (livreurId, list) -> buildGroup(livreurId, livreurs[livreurId]?.fullName ?: livreurId, list) }
            .sortedByDescending { it.total }

        val parClient = livraisons
            .mapNotNull { liv ->
                val noclt = commandes[liv.nocde]?.noclt
                noclt?.let { liv to it }
            }
            .groupBy { it.second }
            .map { (clientId, pairs) ->
                val list = pairs.map { it.first }
                buildGroup(clientId, clients[clientId]?.fullName ?: clientId, list)
            }
            .sortedByDescending { it.total }

        DashboardSnapshot(
            total = livraisons.size,
            livrees = byEtat[EtatLivraison.LIVREE] ?: 0,
            nonLivrees = byEtat[EtatLivraison.NON_LIVREE] ?: 0,
            enCours = byEtat[EtatLivraison.EN_COURS] ?: 0,
            enAttente = byEtat[EtatLivraison.EN_ATTENTE] ?: 0,
            reportees = byEtat[EtatLivraison.REPORTEE] ?: 0,
            parLivreur = parLivreur,
            parClient = parClient
        )
    }

    /** Live snapshot: re-aggregates whenever the livraisons in the range change.
     *  Reference data (livreurs / clients / commandes) is fetched once at flow start. */
    fun observe(
        dateFrom: String = DateUtils.today(),
        dateTo: String = DateUtils.today()
    ): Flow<DashboardSnapshot> = flow {
        val livreurs: Map<String, Personnel>
        val commandes: Map<String, Commande>
        val clients: Map<String, Client>
        coroutineScope {
            val l = async { personnelRepository.getAllLivreurs().associateBy { it.idpers } }
            val cm = async { commandeRepository.all().associateBy { it.nocde } }
            val cl = async { clientRepository.getAll().associateBy { it.noclt } }
            livreurs = l.await(); commandes = cm.await(); clients = cl.await()
        }
        livraisonRepository.observeRange(dateFrom, dateTo).collect { livraisons ->
            emit(aggregate(livraisons, livreurs, commandes, clients))
        }
    }

    private fun aggregate(
        livraisons: List<LivraisonCom>,
        livreurs: Map<String, Personnel>,
        commandes: Map<String, Commande>,
        clients: Map<String, Client>
    ): DashboardSnapshot {
        val byEtat = livraisons.groupBy { EtatLivraison.fromRaw(it.etatliv) }
            .mapValues { it.value.size }
        val parLivreur = livraisons.groupBy { it.livreur }
            .map { (id, list) -> buildGroup(id, livreurs[id]?.fullName ?: id, list) }
            .sortedByDescending { it.total }
        val parClient = livraisons.mapNotNull { liv ->
                commandes[liv.nocde]?.noclt?.let { liv to it }
            }.groupBy { it.second }
            .map { (id, pairs) ->
                buildGroup(id, clients[id]?.fullName ?: id, pairs.map { it.first })
            }.sortedByDescending { it.total }
        return DashboardSnapshot(
            total = livraisons.size,
            livrees = byEtat[EtatLivraison.LIVREE] ?: 0,
            nonLivrees = byEtat[EtatLivraison.NON_LIVREE] ?: 0,
            enCours = byEtat[EtatLivraison.EN_COURS] ?: 0,
            enAttente = byEtat[EtatLivraison.EN_ATTENTE] ?: 0,
            reportees = byEtat[EtatLivraison.REPORTEE] ?: 0,
            parLivreur = parLivreur,
            parClient = parClient
        )
    }

    private fun buildGroup(key: String, label: String, list: List<LivraisonCom>): GroupStats {
        val counts = list.groupBy { EtatLivraison.fromRaw(it.etatliv) }
            .mapValues { it.value.size }
        val reasons = list
            .filter { EtatLivraison.fromRaw(it.etatliv).requiresReason }
            .map { it.nocde to it.remarques }
        return GroupStats(
            key = key,
            label = label,
            countsByEtat = counts,
            total = list.size,
            nonLivreesWithReasons = reasons
        )
    }
}
