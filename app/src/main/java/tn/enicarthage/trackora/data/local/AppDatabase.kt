package tn.enicarthage.trackora.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        LivraisonEntity::class,
        CommandeEntity::class,
        ClientEntity::class,
        LigCdeEntity::class,
        PendingUpdateEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun livraisonDao(): LivraisonDao
    abstract fun commandeDao(): CommandeDao
    abstract fun clientDao(): ClientDao
    abstract fun ligCdeDao(): LigCdeDao
    abstract fun pendingUpdateDao(): PendingUpdateDao

    companion object {
        @Volatile
        private var instance: AppDatabase? = null

        fun get(context: Context): AppDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(
                context.applicationContext,
                AppDatabase::class.java,
                "trackora.db"
            ).fallbackToDestructiveMigration().build().also { instance = it }
        }
    }
}
