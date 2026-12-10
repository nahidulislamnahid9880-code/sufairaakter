package com.example.data.local

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "chat_messages")
data class ChatMessageEntity(
    @PrimaryKey val id: String,
    val role: String,
    val text: String,
    val timestampMillis: Long,
    val intentSummaryBn: String?,
    val providerUsed: String?,
    val fallbackTriggered: Boolean,
    val needsClarification: Boolean,
    val stepsJson: String,
)

@Dao
interface ConversationDao {
    @Query("SELECT * FROM chat_messages ORDER BY timestampMillis ASC")
    fun observeMessages(): Flow<List<ChatMessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMessage(entity: ChatMessageEntity)

    @Query("DELETE FROM chat_messages WHERE id = :id")
    suspend fun deleteMessageById(id: String)

    @Query("DELETE FROM chat_messages")
    suspend fun clearAll()
}

@Database(entities = [ChatMessageEntity::class], version = 1, exportSchema = false)
abstract class SufairaDatabase : RoomDatabase() {
    abstract fun conversationDao(): ConversationDao
}
