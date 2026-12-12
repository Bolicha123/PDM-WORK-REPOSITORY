package pt.isel.pdm.droidmentor.data.room

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ConversationDao {

    @Query("SELECT * FROM conversations ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<ConversationEntity>>

    @Query("SELECT * FROM conversations WHERE id = :id")
    fun observe(id: Long): Flow<ConversationEntity?>

    @Query("SELECT EXISTS(SELECT 1 FROM conversations WHERE id = :id)")
    suspend fun exists(id: Long): Boolean

    @Insert
    suspend fun insert(conversation: ConversationEntity): Long

    @Query("UPDATE conversations SET updatedAt = :updatedAt WHERE id = :id")
    suspend fun touch(id: Long, updatedAt: Long)

    @Query("UPDATE conversations SET title = :title WHERE id = :id")
    suspend fun updateTitle(id: Long, title: String)

    @Query("DELETE FROM conversations WHERE id = :id")
    suspend fun delete(id: Long)
}

@Dao
interface MessageDao {

    @Query("SELECT * FROM messages WHERE conversationId = :conversationId ORDER BY position")
    fun observe(conversationId: Long): Flow<List<MessageEntity>>

    /** Position of the last message of the conversation, or -1 if it has none. */
    @Query("SELECT COALESCE(MAX(position), -1) FROM messages WHERE conversationId = :conversationId")
    suspend fun lastPosition(conversationId: Long): Int

    @Insert
    suspend fun insert(message: MessageEntity): Long

    @Query("DELETE FROM messages WHERE conversationId = :conversationId")
    suspend fun deleteAll(conversationId: Long)

    @Query("SELECT * FROM messages WHERE id = :id")
    suspend fun find(id: Long): MessageEntity?

    @Query("UPDATE messages SET text = :text, timestamp = :timestamp WHERE id = :id")
    suspend fun updateText(id: Long, text: String, timestamp: Long)

    /** Removes the messages that come after [position] in the conversation (conversation rewrite). */
    @Query("DELETE FROM messages WHERE conversationId = :conversationId AND position > :position")
    suspend fun deleteAfter(conversationId: Long, position: Int)
}
