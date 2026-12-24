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

@Entity(tableName = "cached_conversations")
data class CachedConversationEntity(
    @PrimaryKey val id: String,
    val title: String,
    val type: String,
    val lastMessageText: String,
    val lastMessageEpochMs: Long,
    val unreadCount: Int
)

@Entity(tableName = "cached_messages")
data class CachedMessageEntity(
    @PrimaryKey val id: String,
    val conversationId: String,
    val senderName: String,
    val senderType: String,
    val text: String,
    val status: String,
    val createdEpochMs: Long
)

@Entity(tableName = "pending_outbox")
data class PendingOutboxEntity(
    @PrimaryKey val clientMessageId: String,
    val conversationId: String,
    val text: String,
    val messageType: String,
    val mentionsCsv: String,
    val replyToMessageId: String?,
    val replyToPreview: String?,
    val createdEpochMs: Long,
    val retryCount: Int = 0
)

@Entity(tableName = "chat_drafts")
data class ChatDraftEntity(
    @PrimaryKey val conversationId: String,
    val draftText: String,
    val updatedEpochMs: Long
)

@Dao
interface NabdhLocalDao {
    @Query("SELECT * FROM cached_conversations ORDER BY lastMessageEpochMs DESC")
    fun observeCachedConversations(): Flow<List<CachedConversationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertConversations(items: List<CachedConversationEntity>)

    @Query("SELECT * FROM cached_messages WHERE conversationId = :conversationId ORDER BY createdEpochMs ASC")
    fun observeCachedMessages(conversationId: String): Flow<List<CachedMessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMessages(items: List<CachedMessageEntity>)

    @Query("SELECT * FROM pending_outbox ORDER BY createdEpochMs ASC")
    fun observeOutbox(): Flow<List<PendingOutboxEntity>>

    @Query("SELECT * FROM pending_outbox ORDER BY createdEpochMs ASC")
    suspend fun getOutboxSnapshot(): List<PendingOutboxEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun enqueueOutbox(item: PendingOutboxEntity)

    @Query("DELETE FROM pending_outbox WHERE clientMessageId = :clientMessageId")
    suspend fun removeOutbox(clientMessageId: String)

    @Query("SELECT * FROM chat_drafts WHERE conversationId = :conversationId LIMIT 1")
    suspend fun getDraft(conversationId: String): ChatDraftEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveDraft(draft: ChatDraftEntity)

    @Query("DELETE FROM chat_drafts WHERE conversationId = :conversationId")
    suspend fun clearDraft(conversationId: String)

    @Query("DELETE FROM cached_conversations")
    suspend fun clearConversations()

    @Query("DELETE FROM cached_messages")
    suspend fun clearMessages()

    @Query("DELETE FROM chat_drafts")
    suspend fun clearAllDrafts()
}

@Database(
    entities = [
        CachedConversationEntity::class,
        CachedMessageEntity::class,
        PendingOutboxEntity::class,
        ChatDraftEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class NabdhDatabase : RoomDatabase() {
    abstract fun dao(): NabdhLocalDao

    companion object {
        @Volatile
        private var INSTANCE: NabdhDatabase? = null

        fun getInstance(context: Context): NabdhDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    NabdhDatabase::class.java,
                    "nabdh_offline_cache.db"
                ).fallbackToDestructiveMigration().build().also { INSTANCE = it }
            }
        }
    }
}
