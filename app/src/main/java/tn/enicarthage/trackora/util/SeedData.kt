package tn.enicarthage.trackora.util

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

object SeedData {

    suspend fun seed(
        firestore: FirebaseFirestore,
        auth: FirebaseAuth
    ): Result<Int> = runCatching {
        var written = 0

        // 1. Postes
        val postes = listOf(
            mapOf("libelle" to "Contrôleur", "indice" to 1) to "CTR",
            mapOf("libelle" to "Livreur", "indice" to 2) to "LIV"
        )
        for ((data, id) in postes) {
            firestore.collection("postes").document(id).set(data).await(); written++
        }

        // 2. Personnel + auth accounts
        data class P(
            val id: String, val nom: String, val prenom: String, val ville: String,
            val tel: String, val login: String, val poste: String,
            val adresse: String = "", val embauche: String = "2023-01-01"
        )
        val personnel = listOf(
            P("P001", "Benali", "Karim", "Tunis", "+216 71 234 567", "karim.b", "CTR",
                "12 Av. Habib Bourguiba", "2022-01-15"),
            P("P002", "Trabelsi", "Ahmed", "Ariana", "+216 70 345 678", "ahmed.t", "LIV",
                "5 Rue de Carthage", "2023-03-10"),
            P("P003", "Mansouri", "Yassine", "Ben Arous", "+216 79 456 789", "yassine.m", "LIV",
                "8 Rue Ibn Khaldoun", "2023-06-01"),
            P("P004", "Bouazizi", "Mehdi", "Manouba", "+216 52 567 890", "mehdi.b", "LIV",
                "3 Rue de la République", "2024-02-20"),
            P("P005", "Hammami", "Nizar", "Sfax", "+216 74 678 901", "nizar.h", "LIV",
                "21 Av. Habib Thameur", "2024-07-05"),
            P("P006", "Khelil", "Fares", "Bizerte", "+216 72 789 012", "fares.k", "LIV",
                "9 Rue d'Espagne", "2025-01-12")
        )
        for (p in personnel) {
            firestore.collection("personnel").document(p.id).set(
                mapOf(
                    "nompers" to p.nom, "prenompers" to p.prenom,
                    "adrpers" to p.adresse, "villepers" to p.ville,
                    "telpers" to p.tel, "d_embauche" to p.embauche,
                    "login" to p.login, "motP" to "pass123",
                    "codeposte" to p.poste, "active" to true
                )
            ).await(); written++
            val email = "${p.login}${Constants.EMAIL_DOMAIN}"
            try { auth.createUserWithEmailAndPassword(email, "pass123").await() } catch (_: Exception) {}
        }

        // 3. Clients (15)
        data class Cl(
            val id: String, val nom: String, val prenom: String, val ville: String,
            val cp: String, val tel: String, val adresse: String
        )
        val clients = listOf(
            Cl("C001", "Khelifi", "Sami", "Tunis", "1000", "+216 71 111 222", "15 Av. de Paris"),
            Cl("C002", "Ferchichi", "Leila", "Ariana", "2080", "+216 70 222 333", "22 Rue de la Liberté"),
            Cl("C003", "Hamdi", "Nour", "La Marsa", "2078", "+216 71 333 444", "7 Rue des Jasmins"),
            Cl("C004", "Brahim", "Sofiane", "Carthage", "2016", "+216 71 444 555", "11 Av. Bourguiba"),
            Cl("C005", "Saidi", "Amira", "Sousse", "4000", "+216 73 555 666", "30 Rue de Sfax"),
            Cl("C006", "Riahi", "Hatem", "Sfax", "3000", "+216 74 666 777", "9 Av. Mohamed V"),
            Cl("C007", "Gharbi", "Salma", "Nabeul", "8000", "+216 72 777 888", "18 Rue d'Espagne"),
            Cl("C008", "Jelassi", "Anis", "Hammamet", "8050", "+216 72 888 999", "4 Av. de la Plage"),
            Cl("C009", "Nasri", "Rania", "Bizerte", "7000", "+216 72 999 000", "1 Rue de la Marine"),
            Cl("C010", "Belhadj", "Walid", "Ben Arous", "2013", "+216 71 121 213", "25 Rue Charles de Gaulle"),
            Cl("C011", "Zouari", "Imen", "Médenine", "4100", "+216 75 131 415", "10 Rue de la Médina"),
            Cl("C012", "Chaabane", "Hichem", "Gabès", "6000", "+216 75 161 718", "3 Av. Farhat Hached"),
            Cl("C013", "Mejri", "Olfa", "Kairouan", "3100", "+216 77 192 021", "8 Rue de la Grande Mosquée"),
            Cl("C014", "Hassen", "Khaled", "Monastir", "5000", "+216 73 222 324", "14 Av. de l'Environnement"),
            Cl("C015", "Sassi", "Maha", "Mahdia", "5100", "+216 73 252 627", "6 Rue Ibn Sina")
        )
        for (c in clients) {
            firestore.collection("clients").document(c.id).set(
                mapOf(
                    "nomclt" to c.nom, "prenomclt" to c.prenom,
                    "adrclt" to c.adresse, "villeclt" to c.ville,
                    "code_postal" to c.cp, "telclt" to c.tel,
                    "adrmail" to "${c.prenom.lowercase()}.${c.nom.lowercase()}@email.tn"
                )
            ).await(); written++
        }

        // 4. Articles (10)
        data class A(val id: String, val designation: String, val achat: Double, val vente: Double, val cat: String, val stock: Int)
        val articles = listOf(
            A("ART001", "Écran LED 24 pouces", 450.0, 599.0, "Informatique", 25),
            A("ART002", "Clavier mécanique", 85.0, 129.0, "Informatique", 50),
            A("ART003", "Souris sans fil", 25.0, 45.0, "Informatique", 100),
            A("ART004", "Casque Bluetooth", 120.0, 189.0, "Audio", 35),
            A("ART005", "Imprimante laser", 380.0, 520.0, "Informatique", 15),
            A("ART006", "Tablette 10 pouces", 550.0, 749.0, "Informatique", 20),
            A("ART007", "Disque dur externe 1To", 95.0, 149.0, "Stockage", 60),
            A("ART008", "Webcam HD", 55.0, 89.0, "Informatique", 45),
            A("ART009", "Câble HDMI 2m", 8.0, 19.0, "Accessoires", 200),
            A("ART010", "Routeur Wi-Fi 6", 180.0, 269.0, "Réseau", 30)
        )
        for (a in articles) {
            firestore.collection("articles").document(a.id).set(
                mapOf(
                    "designation" to a.designation, "prixA" to a.achat, "prixV" to a.vente,
                    "codetva" to 0.19, "categorie" to a.cat, "qtestk" to a.stock
                )
            ).await(); written++
        }

        // 5. Commandes (30 — 10 past, 10 today, 10 future)
        val today = DateUtils.today()
        data class Cmd(val id: String, val client: String, val date: String, val etat: String)
        val commandes = mutableListOf<Cmd>()
        var idx = 1
        // 10 past
        val pastDays = listOf(7, 6, 5, 4, 4, 3, 2, 2, 1, 1)
        pastDays.forEachIndexed { i, d ->
            commandes += Cmd("CDE%03d".format(idx++), "C%03d".format((i % 15) + 1), DateUtils.daysAgo(d), "expediee")
        }
        // 10 today
        repeat(10) { i ->
            commandes += Cmd("CDE%03d".format(idx++), "C%03d".format((i % 15) + 1), today, "confirmee")
        }
        // 10 future
        val futureDays = listOf(1, 1, 2, 2, 2, 3, 3, 4, 4, 5)
        futureDays.forEachIndexed { i, d ->
            commandes += Cmd("CDE%03d".format(idx++), "C%03d".format(((i + 5) % 15) + 1), DateUtils.daysFromNow(d), "confirmee")
        }
        for (c in commandes) {
            firestore.collection("commandes").document(c.id).set(
                mapOf("noclt" to c.client, "datecde" to c.date, "etatcde" to c.etat)
            ).await(); written++
        }

        // 6. LigCdes (1-5 articles per commande, ~80 lines total)
        val articleIds = articles.map { it.id }
        var lineCount = 0
        for ((cIdx, cmd) in commandes.withIndex()) {
            val nArticles = ((cIdx % 5) + 1) // cycles 1..5
            val used = mutableSetOf<String>()
            repeat(nArticles) { i ->
                val art = articleIds[(cIdx * 3 + i * 2) % articleIds.size]
                if (used.add(art)) {
                    val qte = ((cIdx + i) % 5) + 1
                    firestore.collection("ligcdes").document("${cmd.id}_$art").set(
                        mapOf("nocde" to cmd.id, "refart" to art, "qtecde" to qte)
                    ).await(); written++; lineCount++
                }
            }
        }
        check(lineCount >= 50) { "Seed produced only $lineCount ligne commandes (expected >= 50)" }

        // 7. Livraisons (40)
        data class Liv(
            val nocde: String, val date: String, val livreur: String,
            val modepay: String, val etat: String,
            val remarques: String = "", val ordre: Int = 0
        )
        val livreurIds = listOf("P002", "P003", "P004", "P005", "P006")
        val modepays = listOf("espèces", "chèque", "carte bancaire", "virement")
        val livraisons = mutableListOf<Liv>()

        // Past 7 days × 15: mix of livree, non_livree, reportee
        val pastReasons = listOf(
            "Client injoignable par téléphone",
            "Client a refusé la livraison",
            "Adresse erronée / introuvable",
            "Client absent",
            "Marchandise endommagée"
        )
        val pastEtats = listOf(
            "livree", "livree", "livree", "livree", "livree", "livree", "livree", "livree",
            "non_livree", "non_livree", "non_livree",
            "reportee", "reportee",
            "livree", "livree"
        )
        for (i in 0 until 15) {
            val cmd = commandes[i].id
            val date = commandes[i].date
            val livreur = livreurIds[i % livreurIds.size]
            val etat = pastEtats[i]
            val rem = if (etat == "non_livree" || etat == "reportee") pastReasons[i % pastReasons.size] else ""
            livraisons += Liv(cmd, date, livreur, modepays[i % modepays.size], etat, rem)
        }

        // Today × 15: 5 en_attente, 4 en_cours, 3 livree, 2 non_livree, 1 reportee
        val todayEtats = mutableListOf<String>().apply {
            repeat(5) { add("en_attente") }
            repeat(4) { add("en_cours") }
            repeat(3) { add("livree") }
            repeat(2) { add("non_livree") }
            add("reportee")
        }
        val ordrePerLivreur = mutableMapOf<String, Int>()
        for (i in 0 until 15) {
            val cmd = commandes[10 + i].id
            val livreur = livreurIds[i % livreurIds.size]
            val etat = todayEtats[i]
            val rem = if (etat == "non_livree" || etat == "reportee") pastReasons[(i + 1) % pastReasons.size] else ""
            val ordre = (ordrePerLivreur[livreur] ?: 0) + 1
            ordrePerLivreur[livreur] = ordre
            livraisons += Liv(cmd, today, livreur, modepays[i % modepays.size], etat, rem, ordre)
        }

        // Future × 10: all en_attente with ordreLiv
        val futureOrdre = mutableMapOf<Pair<String, String>, Int>()
        for (i in 0 until 10) {
            val cmd = commandes[20 + i].id
            val date = commandes[20 + i].date
            val livreur = livreurIds[i % livreurIds.size]
            val key = livreur to date
            val ordre = (futureOrdre[key] ?: 0) + 1
            futureOrdre[key] = ordre
            livraisons += Liv(cmd, date, livreur, modepays[i % modepays.size], "en_attente", "", ordre)
        }

        for (l in livraisons) {
            // Hard rule: non_livree/reportee always have a non-blank remarques
            check(!(l.etat == "non_livree" || l.etat == "reportee") || l.remarques.isNotBlank()) {
                "Livraison ${l.nocde} is ${l.etat} but has no remarques"
            }
            firestore.collection("livraisons").document(l.nocde).set(
                mapOf(
                    "dateliv" to l.date, "livreur" to l.livreur,
                    "modepay" to l.modepay, "etatliv" to l.etat,
                    "remarques" to l.remarques, "ordreLiv" to l.ordre
                )
            ).await(); written++
        }

        // 8. Messages (12)
        val now = System.currentTimeMillis()
        val hour = 3600 * 1000L
        val msgs = listOf(
            mapOf("senderId" to "P001", "receiverId" to "P002",
                "content" to "Bonjour Ahmed, ta tournée est prête.",
                "timestamp" to (now - 8 * hour), "type" to "info",
                "commandeRef" to "", "clientTel" to "", "read" to true),
            mapOf("senderId" to "P002", "receiverId" to "P001",
                "content" to "Reçu, je commence dans 15 minutes.",
                "timestamp" to (now - 7 * hour), "type" to "info",
                "commandeRef" to "", "clientTel" to "", "read" to true),
            mapOf("senderId" to "P001", "receiverId" to "P003",
                "content" to "Yassine, priorise la commande CDE013, client pressé.",
                "timestamp" to (now - 6 * hour), "type" to "info",
                "commandeRef" to "CDE013", "clientTel" to "", "read" to true),
            mapOf("senderId" to "P003", "receiverId" to "P001",
                "content" to "OK je m'en occupe en premier.",
                "timestamp" to (now - 5 * hour + 30 * 60 * 1000L), "type" to "info",
                "commandeRef" to "", "clientTel" to "", "read" to true),
            mapOf("senderId" to "P001", "receiverId" to "P004",
                "content" to "Mehdi, peux-tu reprogrammer CDE014 à demain ?",
                "timestamp" to (now - 5 * hour), "type" to "info",
                "commandeRef" to "CDE014", "clientTel" to "", "read" to true),
            mapOf("senderId" to "P004", "receiverId" to "P001",
                "content" to "Pas de problème, je l'ai noté.",
                "timestamp" to (now - 4 * hour - 30 * 60 * 1000L), "type" to "info",
                "commandeRef" to "", "clientTel" to "", "read" to true),
            mapOf("senderId" to "P005", "receiverId" to "P001",
                "content" to "Bien arrivé à Sfax, je commence la tournée.",
                "timestamp" to (now - 4 * hour), "type" to "info",
                "commandeRef" to "", "clientTel" to "", "read" to true),
            mapOf("senderId" to "P001", "receiverId" to "P006",
                "content" to "Fares, n'oublie pas le rapport en fin de journée.",
                "timestamp" to (now - 3 * hour), "type" to "info",
                "commandeRef" to "", "clientTel" to "", "read" to true),
            mapOf("senderId" to "P006", "receiverId" to "P001",
                "content" to "Compris, je l'envoie à 18h.",
                "timestamp" to (now - 2 * hour - 30 * 60 * 1000L), "type" to "info",
                "commandeRef" to "", "clientTel" to "", "read" to true),
            mapOf("senderId" to "P002", "receiverId" to "P001",
                "content" to "Le camion a un problème mécanique mais je continue à pied.",
                "timestamp" to (now - 90 * 60 * 1000L), "type" to "info",
                "commandeRef" to "", "clientTel" to "", "read" to true),
            mapOf("senderId" to "P003", "receiverId" to "P001",
                "content" to "Client CDE003 ne répond pas au téléphone, que faire ?",
                "timestamp" to (now - 45 * 60 * 1000L), "type" to "urgence",
                "commandeRef" to "CDE003", "clientTel" to "+216 71 333 444", "read" to false),
            mapOf("senderId" to "P004", "receiverId" to "P001",
                "content" to "Marchandise endommagée à la livraison CDE012, refus du client.",
                "timestamp" to (now - 15 * 60 * 1000L), "type" to "urgence",
                "commandeRef" to "CDE012", "clientTel" to "+216 70 222 333", "read" to false)
        )
        for (m in msgs) {
            firestore.collection("messages").add(m).await(); written++
        }

        written
    }
}
