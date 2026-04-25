package tn.enicarthage.trackora.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface LivraisonDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<LivraisonEntity>)

    @Update
    suspend fun update(item: LivraisonEntity)

    @Query("SELECT * FROM livraisons WHERE dateliv = :date ORDER BY ordreLiv ASC")
    fun getByDate(date: String): Flow<List<LivraisonEntity>>

    @Query("SELECT * FROM livraisons WHERE livreur = :livreur AND dateliv = :date ORDER BY ordreLiv ASC")
    fun getByLivreur(livreur: String, date: String): Flow<List<LivraisonEntity>>

    @Query("SELECT * FROM livraisons WHERE nocde = :nocde LIMIT 1")
    suspend fun getById(nocde: String): LivraisonEntity?

    @Query("UPDATE livraisons SET etatliv = :etat, remarques = :remarques WHERE nocde = :nocde")
    suspend fun updateStatus(nocde: String, etat: String, remarques: String)

    @Query("DELETE FROM livraisons WHERE livreur = :livreur AND dateliv = :date")
    suspend fun clearForLivreurDate(livreur: String, date: String)
}

@Dao
interface CommandeDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<CommandeEntity>)

    @Query("SELECT * FROM commandes WHERE nocde = :nocde LIMIT 1")
    suspend fun getById(nocde: String): CommandeEntity?
}

@Dao
interface ClientDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<ClientEntity>)

    @Query("SELECT * FROM clients WHERE noclt = :noclt LIMIT 1")
    suspend fun getById(noclt: String): ClientEntity?
}

@Dao
interface LigCdeDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<LigCdeEntity>)

    @Query("SELECT * FROM ligcdes WHERE nocde = :nocde")
    suspend fun getByCommande(nocde: String): List<LigCdeEntity>
}

@Dao
interface PendingUpdateDao {
    @Insert
    suspend fun insert(item: PendingUpdateEntity): Long

    @Query("SELECT * FROM pending_updates ORDER BY timestamp ASC")
    suspend fun getAll(): List<PendingUpdateEntity>

    @Query("SELECT COUNT(*) FROM pending_updates")
    fun getCount(): Flow<Int>

    @Delete
    suspend fun delete(item: PendingUpdateEntity)

    @Query("DELETE FROM pending_updates")
    suspend fun clear()
}
