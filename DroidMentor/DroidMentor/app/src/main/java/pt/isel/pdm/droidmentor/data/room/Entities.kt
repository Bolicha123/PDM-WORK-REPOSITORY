package pt.isel.pdm.droidmentor.data.room

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import pt.isel.pdm.droidmentor.domain.Conversation
import pt.isel.pdm.droidmentor.domain.Message
import pt.isel.pdm.droidmentor.domain.Role

/** Table `conversations`: one row per conversation. */
@Entity(tableName = "conversations")
data class ConversationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    /** Instant (epoch millis) of the last message; used to sort the history. */
    val updatedAt: Long,
)

/**
 * Table `messages`: one row per message.
 * [position] keeps the order inside the conversation (0, 1, 2, ...). It is what the
 * conversation rewrite (final milestone) uses to remove every message after an edited one.
 * Deleting a conversation deletes its messages (ON DELETE CASCADE).
 */
@Entity(
    tableName = "messages",
    foreignKeys = [
        ForeignKey(
            entity = ConversationEntity::class,
            parentColumns = ["id"],
            childColumns = ["conversationId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["conversationId", "position"], unique = true)],
)
data class MessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val conversationId: Long,
    val position: Int,
    /** "user" or "model", the same values used by the Gemini API. */
    val role: String,
    val text: String,
    val timestamp: Long,
)

private const val ROLE_USER_DB = "user"
private const val ROLE_MODEL_DB = "model"

fun Role.toDb(): String = if (this == Role.USER) ROLE_USER_DB else ROLE_MODEL_DB

fun roleFromDb(value: String): Role = if (value == ROLE_USER_DB) Role.USER else Role.MODEL

fun ConversationEntity.toDomain() = Conversation(id = id, title = title, updatedAt = updatedAt)

fun MessageEntity.toDomain() = Message(
    id = id,
    conversationId = conversationId,
    role = roleFromDb(role),
    text = text,
    timestamp = timestamp,
)
