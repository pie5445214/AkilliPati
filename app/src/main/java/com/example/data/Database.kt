package com.example.data

import android.content.Context
import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "help_requests")
data class HelpRequest(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val animalType: String, // Kedi, Köpek, Kuş, Diğer
    val predictedCondition: String, // Yaralı, Enfeksiyon, Halsiz, Kayıp, Diğer
    val description: String,
    val latitude: Double,
    val longitude: Double,
    val regionName: String,
    val photoBase64: String?, // For taken photo persistence
    val timestamp: Long = System.currentTimeMillis(),
    val status: String, // "Onay Bekliyor", "Ekipler Yolda", "Müdahale Edildi"
    val reporterName: String,
    val reporterPhone: String,
    val isDuplicate: Boolean = false,
    val parentReportId: Int? = null, // If duplicate, point to main request
    val supportingUserCount: Int = 0
)

@Dao
interface HelpRequestDao {
    @Query("SELECT * FROM help_requests ORDER BY timestamp DESC")
    fun getAllrequests(): Flow<List<HelpRequest>>

    @Query("SELECT * FROM help_requests WHERE id = :id")
    suspend fun getRequestById(id: Int): HelpRequest?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRequest(request: HelpRequest): Long

    @Update
    suspend fun updateRequest(request: HelpRequest)

    @Delete
    suspend fun deleteRequest(request: HelpRequest)

    @Query("DELETE FROM help_requests")
    suspend fun clearAll()
}

@Database(entities = [HelpRequest::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun helpRequestDao(): HelpRequestDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "akillipati_database"
                )
                .fallbackToDestructiveMigration()
                .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
