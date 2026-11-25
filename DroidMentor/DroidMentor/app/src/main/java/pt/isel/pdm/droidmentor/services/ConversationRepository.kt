package pt.isel.pdm.droidmentor.services

import kotlinx.coroutines.flow.Flow
import pt.isel.pdm.droidmentor.domain.Conversation
import pt.isel.pdm.droidmentor.domain.Message
import pt.isel.pdm.droidmentor.domain.Role

/**
 * Local store of conversations and their messages. It is the single source of truth
 * for the UI, which observes it through [Flow]s (offline-first).
 *
 * Implementations: Room (app) and an in-memory fake (unit tests).
 */
interface ConversationRepository {

    /** All conversations, most recently updated first. */
    fun getConversations(): Flow<List<Conversation>>

    /** The conversation with the given [id], or null if it does not exist (e.g. was deleted). */
    fun getConversation(id: Long): Flow<Conversation?>

    /** The messages of a conversation, in chronological order. */
    fun getMessages(conversationId: Long): Flow<List<Message>>

    /** Creates a conversation and returns its id. */
    suspend fun createConversation(title: String): Long

    /** Appends a message to a conversation and returns it. */
    suspend fun addMessage(conversationId: Long, role: Role, text: String): Message

    /** Removes a conversation and all its messages. */
    suspend fun deleteConversation(id: Long)
}
