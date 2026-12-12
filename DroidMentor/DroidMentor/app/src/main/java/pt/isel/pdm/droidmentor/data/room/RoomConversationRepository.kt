package pt.isel.pdm.droidmentor.data.room

import androidx.room.withTransaction
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import pt.isel.pdm.droidmentor.domain.Conversation
import pt.isel.pdm.droidmentor.domain.Message
import pt.isel.pdm.droidmentor.domain.Role
import pt.isel.pdm.droidmentor.domain.titleFrom
import pt.isel.pdm.droidmentor.services.ConversationRepository

/**
 * [ConversationRepository] backed by Room. It is the single source of truth: the screens
 * observe its Flows, so every conversation is available without network (offline-first).
 *
 * @param clock source of timestamps, injectable so tests are deterministic.
 */
class RoomConversationRepository(
    private val database: DroidMentorDatabase,
    private val clock: () -> Long = System::currentTimeMillis,
) : ConversationRepository {

    private val conversationDao = database.conversationDao()
    private val messageDao = database.messageDao()

    override fun getConversations(): Flow<List<Conversation>> =
        conversationDao.observeAll().map { list -> list.map { it.toDomain() } }

    override fun getConversation(id: Long): Flow<Conversation?> =
        conversationDao.observe(id).map { it?.toDomain() }

    override fun getMessages(conversationId: Long): Flow<List<Message>> =
        messageDao.observe(conversationId).map { list -> list.map { it.toDomain() } }

    override suspend fun createConversation(title: String): Long =
        conversationDao.insert(ConversationEntity(title = title, updatedAt = clock()))

    override suspend fun addMessage(conversationId: Long, role: Role, text: String): Message =
        database.withTransaction {
            require(conversationDao.exists(conversationId)) { "Unknown conversation $conversationId" }
            val now = clock()
            val entity = MessageEntity(
                conversationId = conversationId,
                position = messageDao.lastPosition(conversationId) + 1,
                role = role.toDb(),
                text = text,
                timestamp = now,
            )
            val id = messageDao.insert(entity)
            conversationDao.touch(conversationId, now)
            entity.copy(id = id).toDomain()
        }

    override suspend fun deleteConversation(id: Long) {
        database.withTransaction {
            // Messages would also be removed by ON DELETE CASCADE; deleting them explicitly keeps it obvious
            messageDao.deleteAll(id)
            conversationDao.delete(id)
        }
    }

    override suspend fun rewriteFrom(messageId: Long, newText: String) {
        // A single transaction: the edit and the removal of the following messages happen together or not at all
        database.withTransaction {
            val message = requireNotNull(messageDao.find(messageId)) { "Unknown message $messageId" }
            require(roleFromDb(message.role) == Role.USER) { "Only user messages can be edited" }
            val now = clock()
            messageDao.deleteAfter(message.conversationId, message.position)
            messageDao.updateText(messageId, newText, now)
            // The title comes from the first message, so it follows that message when it is edited
            if (message.position == 0) conversationDao.updateTitle(message.conversationId, titleFrom(newText))
            conversationDao.touch(message.conversationId, now)
        }
    }
}
