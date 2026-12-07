package com.example.data.local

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

@Entity(tableName = "local_records")
data class LocalRecordEntity(
    @PrimaryKey val recordKey: String,
    val collection: String,
    val docId: String,
    val payloadJson: String,
    val updatedAtMs: Long = System.currentTimeMillis()
)

@Dao
interface LocalRecordDao {
    @Query("SELECT * FROM local_records WHERE collection = :collection ORDER BY updatedAtMs DESC")
    fun observeCollection(collection: String): Flow<List<LocalRecordEntity>>

    @Query("SELECT * FROM local_records WHERE recordKey = :recordKey LIMIT 1")
    fun observeSingle(recordKey: String): Flow<LocalRecordEntity?>

    @Query("SELECT * FROM local_records WHERE collection = :collection")
    suspend fun getCollectionOnce(collection: String): List<LocalRecordEntity>

    @Query("SELECT * FROM local_records WHERE recordKey = :recordKey LIMIT 1")
    suspend fun getSingleOnce(recordKey: String): LocalRecordEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(record: LocalRecordEntity)

    @Query("DELETE FROM local_records WHERE recordKey = :recordKey")
    suspend fun deleteByKey(recordKey: String)

    @Query("SELECT COUNT(*) FROM local_records WHERE collection != 'settings'")
    suspend fun countBusinessRecords(): Int
}

@Database(entities = [LocalRecordEntity::class], version = 1, exportSchema = false)
abstract class LocalSwarnaDatabase : RoomDatabase() {
    abstract fun localRecordDao(): LocalRecordDao

    companion object {
        @Volatile
        private var instance: LocalSwarnaDatabase? = null

        fun getInstance(context: Context): LocalSwarnaDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    LocalSwarnaDatabase::class.java,
                    "swarnadesk_offline.db"
                ).build().also { instance = it }
            }
        }
    }
}
