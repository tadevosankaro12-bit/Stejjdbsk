package com.example.data

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "custom_prankers")
data class CustomPranker(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val phoneNumber: String,
    val avatarEmoji: String = "🎭",
    val welcomeText: String,
    val systemPrompt: String
)

@Entity(tableName = "prank_call_logs")
data class PrankCallLog(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val prankerName: String,
    val durationSeconds: Int,
    val timestamp: Long = System.currentTimeMillis(),
    val outcome: String, // "Разговор состоялся", "Сброшен", "Завершен досрочно"
    val scenarioName: String,
    val targetPhoneNumber: String = "",
    val isBotCall: Boolean = false,
    val recordedConversationText: String = "",
    val botSoundName: String = ""
)

@Dao
interface PrankDao {
    @Query("SELECT * FROM custom_prankers ORDER BY id DESC")
    fun getAllCustomPrankers(): Flow<List<CustomPranker>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCustomPranker(pranker: CustomPranker)

    @Query("DELETE FROM custom_prankers WHERE id = :id")
    suspend fun deleteCustomPrankerById(id: Int)

    @Query("SELECT * FROM prank_call_logs ORDER BY timestamp DESC")
    fun getAllCallLogs(): Flow<List<PrankCallLog>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCallLog(log: PrankCallLog)

    @Query("DELETE FROM prank_call_logs")
    suspend fun clearAllLogs()
}

@Database(entities = [CustomPranker::class, PrankCallLog::class], version = 1, exportSchema = false)
abstract class PrankDatabase : RoomDatabase() {
    abstract fun prankDao(): PrankDao
}
