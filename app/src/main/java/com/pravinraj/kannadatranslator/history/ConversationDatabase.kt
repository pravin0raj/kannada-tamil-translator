package com.pravinraj.kannadatranslator.history

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase

@Entity(tableName = "conversation_history")
data class ConversationRecord(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sourceLanguage: String,
    val originalText: String,
    val translatedText: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Dao
interface ConversationDao {
    @Insert
    suspend fun insert(record: ConversationRecord)

    @Query("SELECT * FROM conversation_history ORDER BY createdAt DESC")
    suspend fun getAll(): List<ConversationRecord>

    @Query("DELETE FROM conversation_history")
    suspend fun deleteAll()

    @Query("DELETE FROM conversation_history WHERE id = :recordId")
    suspend fun deleteById(recordId: Long)
}

@Database(entities = [ConversationRecord::class], version = 1, exportSchema = false)
abstract class ConversationDatabase : RoomDatabase() {
    abstract fun conversationDao(): ConversationDao

    companion object {
        @Volatile
        private var INSTANCE: ConversationDatabase? = null

        fun getInstance(context: Context): ConversationDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    ConversationDatabase::class.java,
                    "tamil_kannada_conversations.db"
                ).build().also { INSTANCE = it }
            }
    }
}
