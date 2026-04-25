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
        val personnel = listOf(
            mapOf(
                "nompers" to "Benali", "prenompers" to "Karim", "adrpers" to "12 Av. Habib Bourguiba",
                "villepers" to "Tunis", "telpers" to "+216 71 234 567",
                "d_embauche" to "2022-01-15",
                "login" to "karim.b", "motP" to "pass123", "codeposte" to "CTR"
            ) to "P001",
            mapOf(
                "nompers" to "Trabelsi", "prenompers" to "Ahmed", "adrpers" to "5 Rue de Carthage",
                "villepers" to "Ariana", "telpers" to "+216 70 345 678",
                "d_embauche" to "2023-03-10",
                "login" to "ahmed.t", "motP" to "pass123", "codeposte" to "LIV"
            ) to "P002",
            mapOf(
                "nompers" to "Mansouri", "prenompers" to "Yassine", "adrpers" to "8 Rue Ibn Khaldoun",
                "villepers" to "Ben Arous", "telpers" to "+216 79 456 789",
                "d_embauche" to "2023-06-01",
                "login" to "yassine.m", "motP" to "pass123", "codeposte" to "LIV"
            ) to "P003",
            mapOf(
                "nompers" to "Bouazizi", "prenompers" to "Mehdi", "adrpers" to "3 Rue de la République",
                "villepers" to "Manouba", "telpers" to "+216 52 567 890",
                "d_embauche" to "2024-02-20",
                "login" to "mehdi.b", "motP" to "pass123", "codeposte" to "LIV"
            ) to "P004"
        )
        for ((data, id) in personnel) {
            firestore.collection("personnel").document(id).set(data).await(); written++
            val email = "${data["login"]}${Constants.EMAIL_DOMAIN}"
            val password = data["motP"] as String
            try {
                auth.createUserWithEmailAndPassword(email, password).await()
            } catch (_: Exception) {
                // Already exists
            }
        }

        // 3. Clients
        val clients = listOf(
            mapOf("nomclt" to "Khelifi", "prenomclt" to "Sami", "adrclt" to "15 Av. de Paris",
                "villeclt" to "Tunis", "code_postal" to "1000", "telclt" to "+216 71 111 222",
                "adrmail" to "sami.khelifi@email.tn") to "C001",
            mapOf("nomclt" to "Ferchichi", "prenomclt" to "Leila", "adrclt" to "22 Rue de la Liberté",
                "villeclt" to "Ariana", "code_postal" to "2080", "telclt" to "+216 70 222 333",
                "adrmail" to "leila.ferchichi@email.tn") to "C002",
            mapOf("nomclt" to "Hamdi", "prenomclt" to "Nour", "adrclt" to "7 Rue des Jasmins",
                "villeclt" to "La Marsa", "code_postal" to "2078", "telclt" to "+216 71 333 444",
                "adrmail" to "nour.hamdi@email.tn") to "C003",
            mapOf("nomclt" to "Brahim", "prenomclt" to "Sofiane", "adrclt" to "11 Av. Bourguiba",
                "villeclt" to "Carthage", "code_postal" to "2016", "telclt" to "+216 71 444 555",
                "adrmail" to "sofiane.brahim@email.tn") to "C004",
            mapOf("nomclt" to "Saidi", "prenomclt" to "Amira", "adrclt" to "30 Rue de Sfax",
                "villeclt" to "Sousse", "code_postal" to "4000", "telclt" to "+216 73 555 666",
                "adrmail" to "amira.saidi@email.tn") to "C005",
            mapOf("nomclt" to "Riahi", "prenomclt" to "Hatem", "adrclt" to "9 Av. Mohamed V",
                "villeclt" to "Sfax", "code_postal" to "3000", "telclt" to "+216 74 666 777",
                "adrmail" to "hatem.riahi@email.tn") to "C006",
            mapOf("nomclt" to "Gharbi", "prenomclt" to "Salma", "adrclt" to "18 Rue d'Espagne",
                "villeclt" to "Nabeul", "code_postal" to "8000", "telclt" to "+216 72 777 888",
                "adrmail" to "salma.gharbi@email.tn") to "C007",
            mapOf("nomclt" to "Jelassi", "prenomclt" to "Anis", "adrclt" to "4 Av. de la Plage",
                "villeclt" to "Hammamet", "code_postal" to "8050", "telclt" to "+216 72 888 999",
                "adrmail" to "anis.jelassi@email.tn") to "C008",
            mapOf("nomclt" to "Nasri", "prenomclt" to "Rania", "adrclt" to "1 Rue de la Marine",
                "villeclt" to "Bizerte", "code_postal" to "7000", "telclt" to "+216 72 999 000",
                "adrmail" to "rania.nasri@email.tn") to "C009",
            mapOf("nomclt" to "Belhadj", "prenomclt" to "Walid", "adrclt" to "25 Rue Charles de Gaulle",
                "villeclt" to "Ben Arous", "code_postal" to "2013", "telclt" to "+216 71 121 213",
                "adrmail" to "walid.belhadj@email.tn") to "C010"
        )
        for ((data, id) in clients) {
            firestore.collection("clients").document(id).set(data).await(); written++
        }

        // 4. Articles
        val articles = listOf(
            "ART001" to mapOf("designation" to "Écran LED 24 pouces", "prixA" to 450.0, "prixV" to 599.0,
                "codetva" to 0.19, "categorie" to "Informatique", "qtestk" to 25),
            "ART002" to mapOf("designation" to "Clavier mécanique", "prixA" to 85.0, "prixV" to 129.0,
                "codetva" to 0.19, "categorie" to "Informatique", "qtestk" to 50),
            "ART003" to mapOf("designation" to "Souris sans fil", "prixA" to 25.0, "prixV" to 45.0,
                "codetva" to 0.19, "categorie" to "Informatique", "qtestk" to 100),
            "ART004" to mapOf("designation" to "Casque Bluetooth", "prixA" to 120.0, "prixV" to 189.0,
                "codetva" to 0.19, "categorie" to "Audio", "qtestk" to 35),
            "ART005" to mapOf("designation" to "Imprimante laser", "prixA" to 380.0, "prixV" to 520.0,
                "codetva" to 0.19, "categorie" to "Informatique", "qtestk" to 15),
            "ART006" to mapOf("designation" to "Tablette 10 pouces", "prixA" to 550.0, "prixV" to 749.0,
                "codetva" to 0.19, "categorie" to "Informatique", "qtestk" to 20),
            "ART007" to mapOf("designation" to "Disque dur externe 1To", "prixA" to 95.0, "prixV" to 149.0,
                "codetva" to 0.19, "categorie" to "Stockage", "qtestk" to 60),
            "ART008" to mapOf("designation" to "Webcam HD", "prixA" to 55.0, "prixV" to 89.0,
                "codetva" to 0.19, "categorie" to "Informatique", "qtestk" to 45)
        )
        for ((id, data) in articles) {
            firestore.collection("articles").document(id).set(data).await(); written++
        }

        // 5. Commandes (mix of past 7 days + today)
        val today = DateUtils.today()
        val commandes = listOf(
            "CDE001" to Triple("C001", DateUtils.daysAgo(7), "expediee"),
            "CDE002" to Triple("C002", DateUtils.daysAgo(6), "expediee"),
            "CDE003" to Triple("C003", DateUtils.daysAgo(5), "expediee"),
            "CDE004" to Triple("C004", DateUtils.daysAgo(4), "expediee"),
            "CDE005" to Triple("C005", DateUtils.daysAgo(3), "expediee"),
            "CDE006" to Triple("C006", DateUtils.daysAgo(2), "expediee"),
            "CDE007" to Triple("C007", DateUtils.daysAgo(1), "expediee"),
            "CDE008" to Triple("C008", today, "confirmee"),
            "CDE009" to Triple("C009", today, "confirmee"),
            "CDE010" to Triple("C010", today, "confirmee"),
            "CDE011" to Triple("C001", today, "confirmee"),
            "CDE012" to Triple("C002", today, "confirmee"),
            "CDE013" to Triple("C003", today, "confirmee"),
            "CDE014" to Triple("C004", today, "confirmee"),
            "CDE015" to Triple("C005", today, "confirmee"),
            "CDE016" to Triple("C006", today, "confirmee"),
            "CDE017" to Triple("C007", today, "confirmee"),
            "CDE018" to Triple("C008", today, "confirmee"),
            "CDE019" to Triple("C009", today, "en_preparation"),
            "CDE020" to Triple("C010", today, "en_preparation")
        )
        for ((id, t) in commandes) {
            firestore.collection("commandes").document(id).set(
                mapOf("noclt" to t.first, "datecde" to t.second, "etatcde" to t.third)
            ).await(); written++
        }

        // 6. LigCdes
        data class L(val nocde: String, val refart: String, val qte: Int)
        val ligs = listOf(
            L("CDE001", "ART001", 1), L("CDE001", "ART003", 2),
            L("CDE002", "ART002", 1), L("CDE002", "ART004", 1),
            L("CDE003", "ART005", 1),
            L("CDE004", "ART006", 1), L("CDE004", "ART007", 2),
            L("CDE005", "ART003", 3), L("CDE005", "ART008", 1),
            L("CDE006", "ART001", 2),
            L("CDE007", "ART004", 1), L("CDE007", "ART002", 1),
            L("CDE008", "ART006", 1), L("CDE008", "ART003", 2), L("CDE008", "ART008", 1),
            L("CDE009", "ART001", 1),
            L("CDE010", "ART005", 1), L("CDE010", "ART007", 1),
            L("CDE011", "ART002", 2), L("CDE011", "ART003", 1),
            L("CDE012", "ART004", 1),
            L("CDE013", "ART006", 1), L("CDE013", "ART001", 1),
            L("CDE014", "ART008", 2),
            L("CDE015", "ART003", 4),
            L("CDE016", "ART007", 1), L("CDE016", "ART002", 1),
            L("CDE017", "ART005", 1),
            L("CDE018", "ART001", 1), L("CDE018", "ART004", 1),
            L("CDE019", "ART006", 1),
            L("CDE020", "ART003", 2), L("CDE020", "ART008", 1)
        )
        for (l in ligs) {
            firestore.collection("ligcdes").document("${l.nocde}_${l.refart}").set(
                mapOf("nocde" to l.nocde, "refart" to l.refart, "qtecde" to l.qte)
            ).await(); written++
        }

        // 7. Livraisons
        data class Liv(
            val nocde: String, val date: String, val livreur: String,
            val modepay: String, val etat: String, val remarques: String = "",
            val ordre: Int = 0
        )
        val livraisons = listOf(
            // Past
            Liv("CDE001", DateUtils.daysAgo(7), "P002", "espèces", "livree"),
            Liv("CDE002", DateUtils.daysAgo(6), "P003", "carte bancaire", "livree"),
            Liv("CDE003", DateUtils.daysAgo(5), "P002", "espèces", "non_livree", "Client injoignable par téléphone"),
            Liv("CDE004", DateUtils.daysAgo(4), "P004", "chèque", "livree"),
            Liv("CDE005", DateUtils.daysAgo(3), "P003", "espèces", "livree"),
            Liv("CDE006", DateUtils.daysAgo(2), "P002", "carte bancaire", "non_livree", "Client a refusé la livraison"),
            Liv("CDE007", DateUtils.daysAgo(1), "P004", "espèces", "livree"),
            // Today — P002 (4 deliveries)
            Liv("CDE008", today, "P002", "espèces", "en_attente", ordre = 1),
            Liv("CDE009", today, "P002", "carte bancaire", "en_cours", ordre = 2),
            Liv("CDE010", today, "P002", "espèces", "livree", ordre = 3),
            Liv("CDE011", today, "P002", "chèque", "non_livree", "Client injoignable par téléphone", ordre = 4),
            // Today — P003 (4 deliveries)
            Liv("CDE012", today, "P003", "carte bancaire", "non_livree", "Client a refusé la livraison", ordre = 1),
            Liv("CDE013", today, "P003", "espèces", "en_cours", ordre = 2),
            Liv("CDE014", today, "P003", "virement", "en_attente", ordre = 3),
            Liv("CDE015", today, "P003", "espèces", "livree", ordre = 4),
            // Today — P004 (4 deliveries)
            Liv("CDE016", today, "P004", "espèces", "en_attente", ordre = 1),
            Liv("CDE017", today, "P004", "carte bancaire", "en_cours", ordre = 2),
            Liv("CDE018", today, "P004", "espèces", "livree", ordre = 3),
            Liv("CDE019", today, "P004", "chèque", "reportee", "Adresse erronée / introuvable", ordre = 4),
            // Today extra
            Liv("CDE020", today, "P002", "espèces", "en_attente", ordre = 5)
        )
        for (l in livraisons) {
            firestore.collection("livraisons").document(l.nocde).set(
                mapOf(
                    "dateliv" to l.date, "livreur" to l.livreur,
                    "modepay" to l.modepay, "etatliv" to l.etat,
                    "remarques" to l.remarques, "ordreLiv" to l.ordre
                )
            ).await(); written++
        }

        // 8. Messages
        val now = System.currentTimeMillis()
        val msgs = listOf(
            mapOf("senderId" to "P001", "receiverId" to "P002",
                "content" to "Merci de prioriser la commande CDE008, client pressé.",
                "timestamp" to (now - 6 * 3600 * 1000), "type" to "info",
                "commandeRef" to "", "clientTel" to "", "read" to true),
            mapOf("senderId" to "P002", "receiverId" to "P001",
                "content" to "Bien noté, je m'en occupe.",
                "timestamp" to (now - 5 * 3600 * 1000), "type" to "info",
                "commandeRef" to "", "clientTel" to "", "read" to true),
            mapOf("senderId" to "P001", "receiverId" to "P003",
                "content" to "Commande CDE008 reportée à demain, ne pas livrer.",
                "timestamp" to (now - 4 * 3600 * 1000), "type" to "info",
                "commandeRef" to "CDE008", "clientTel" to "", "read" to true),
            mapOf("senderId" to "P002", "receiverId" to "P001",
                "content" to "Client CDE003 ne répond pas au téléphone, que faire ?",
                "timestamp" to (now - 3 * 3600 * 1000), "type" to "urgence",
                "commandeRef" to "CDE003", "clientTel" to "+216 71 333 444", "read" to false),
            mapOf("senderId" to "P004", "receiverId" to "P001",
                "content" to "Client refuse la commande CDE012, marchandise endommagée.",
                "timestamp" to (now - 30 * 60 * 1000), "type" to "urgence",
                "commandeRef" to "CDE012", "clientTel" to "+216 70 222 333", "read" to false)
        )
        for (m in msgs) {
            firestore.collection("messages").add(m).await(); written++
        }

        written
    }
}
