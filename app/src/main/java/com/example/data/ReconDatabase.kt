package com.example.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "recon_history")
data class ReconHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val targetQuery: String,
    val modeName: String,
    val engineName: String,
    val foundPlatformCount: Int,
    val generatedDorkCount: Int,
    val summarySnippet: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "custom_dork_addons")
data class CustomDorkAddonEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val description: String,
    val modeName: String,
    val categoryTag: String,
    val queryTemplate: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Dao
interface ReconDao {
    @Query("SELECT * FROM recon_history ORDER BY timestamp DESC")
    fun getAllHistory(): Flow<List<ReconHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHistory(item: ReconHistoryEntity)

    @Query("DELETE FROM recon_history WHERE id = :id")
    suspend fun deleteHistoryById(id: Long)

    @Query("DELETE FROM recon_history")
    suspend fun clearAllHistory()

    @Query("SELECT * FROM custom_dork_addons ORDER BY createdAt DESC")
    fun getAllCustomAddons(): Flow<List<CustomDorkAddonEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCustomAddon(addon: CustomDorkAddonEntity)

    @Query("DELETE FROM custom_dork_addons WHERE id = :id")
    suspend fun deleteCustomAddonById(id: Long)
}

@Database(
    entities = [ReconHistoryEntity::class, CustomDorkAddonEntity::class],
    version = 1,
    exportSchema = false
)
abstract class ReconDatabase : RoomDatabase() {
    abstract fun reconDao(): ReconDao

    companion object {
        @Volatile
        private var INSTANCE: ReconDatabase? = null

        fun getInstance(context: Context): ReconDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    ReconDatabase::class.java,
                    "reconpulse_osint.db"
                ).fallbackToDestructiveMigration(dropAllTables = true).build()
                INSTANCE = instance
                instance
            }
        }
    }
}
