package tn.enicarthage.trackora.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "livraisons")
data class LivraisonEntity(
    @PrimaryKey val nocde: String,
    val dateliv: String,
    val livreur: String,
    val modepay: String,
    val etatliv: String,
    val remarques: String,
    val ordreLiv: Int
)

@Entity(tableName = "commandes")
data class CommandeEntity(
    @PrimaryKey val nocde: String,
    val noclt: String,
    val datecde: String,
    val etatcde: String
)

@Entity(tableName = "clients")
data class ClientEntity(
    @PrimaryKey val noclt: String,
    val nomclt: String,
    val prenomclt: String,
    val adrclt: String,
    val villeclt: String,
    val code_postal: String,
    val telclt: String,
    val adrmail: String
)

@Entity(tableName = "ligcdes", primaryKeys = ["nocde", "refart"])
data class LigCdeEntity(
    val nocde: String,
    val refart: String,
    val designation: String,
    val prixV: Double,
    val qtecde: Int
)

@Entity(tableName = "pending_updates")
data class PendingUpdateEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nocde: String,
    val newEtat: String,
    val remarques: String,
    val timestamp: Long
)
