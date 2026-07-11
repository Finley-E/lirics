package com.example.data

import android.content.Context
import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "user_logs")
data class UserMetric(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val timestamp: Long = System.currentTimeMillis(),
    val energyLevel: Float = 0.5f,        // 0.0 to 1.0
    val mood: String = "STABLE",          // THRIVING, STABLE, STRUGGLING, CRITICAL
    val questProgress: Float = 0.0f,      // 0.0 to 1.0
    val sleepHours: Float = 8.0f,         // numeric sleep hours
    val focusLevel: Float = 0.5f,         // 0.0 to 1.0
    val stressLevel: Float = 0.5f,        // 0.0 to 1.0
    val cash: Float = 50.0f,               // custom metric
    val drift: Boolean = false,           // lost/aimless indicator
    val activeQuest: String = "Complete job search preparation"
)

@Dao
interface UserMetricDao {
    @Query("SELECT * FROM user_logs ORDER BY timestamp DESC")
    fun getAllLogs(): Flow<List<UserMetric>>

    @Query("SELECT * FROM user_logs ORDER BY timestamp DESC LIMIT 1")
    fun getLatestLogFlow(): Flow<UserMetric?>

    @Query("SELECT * FROM user_logs ORDER BY timestamp DESC LIMIT 1")
    suspend fun getLatestLog(): UserMetric?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: UserMetric)

    @Query("DELETE FROM user_logs")
    suspend fun clearAll()
}

@Database(entities = [UserMetric::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun userMetricDao(): UserMetricDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "hud_database"
                )
                .fallbackToDestructiveMigration()
                .build()
                INSTANCE = instance
                instance
            }
        }
    }
}

class UserMetricRepository(private val dao: UserMetricDao) {
    val allLogs: Flow<List<UserMetric>> = dao.getAllLogs()
    val latestLog: Flow<UserMetric?> = dao.getLatestLogFlow()

    suspend fun getLatest(): UserMetric? = dao.getLatestLog()
    suspend fun insert(log: UserMetric) = dao.insertLog(log)
    suspend fun clear() = dao.clearAll()
}
