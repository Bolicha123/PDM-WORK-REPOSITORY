package pt.isel.pdm.droidmentor.services.fake

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import pt.isel.pdm.droidmentor.domain.Conversation
import pt.isel.pdm.droidmentor.domain.Message
import pt.isel.pdm.droidmentor.domain.Role
import pt.isel.pdm.droidmentor.domain.titleFrom
import pt.isel.pdm.droidmentor.services.ConversationRepository
import java.util.concurrent.atomic.AtomicLong

/**
 * In-memory implementation of [ConversationRepository], used in unit tests
 * (the app uses Room since milestone 3). Data is lost when the process ends.
 *
 * @param seed when true, starts with two sample conversations (useful for the demo).
 * @param clock source of timestamps, injectable so tests are deterministic.
 */
class FakeConversationRepository(
    seed: Boolean = true,
    private val clock: () -> Long = System::currentTimeMillis,
) : ConversationRepository {

    private val nextId = AtomicLong(1)
    private val conversations = MutableStateFlow<List<Conversation>>(emptyList())
    private val messages = MutableStateFlow<List<Message>>(emptyList())

    init {
        if (seed) seedSampleData()
    }

    override fun getConversations(): Flow<List<Conversation>> =
        conversations
            .map { list -> list.sortedByDescending { it.updatedAt } }
            .distinctUntilChanged()

    override fun getConversation(id: Long): Flow<Conversation?> =
        conversations
            .map { list -> list.find { it.id == id } }
            .distinctUntilChanged()

    override fun getMessages(conversationId: Long): Flow<List<Message>> =
        messages
            .map { list -> list.filter { it.conversationId == conversationId } }
            .distinctUntilChanged()

    override suspend fun createConversation(title: String): Long {
        val conversation = Conversation(nextId.getAndIncrement(), title, clock())
        conversations.update { it + conversation }
        return conversation.id
    }

    override suspend fun addMessage(conversationId: Long, role: Role, text: String): Message {
        require(conversations.value.any { it.id == conversationId }) {
            "Unknown conversation $conversationId"
        }
        val now = clock()
        val message = Message(nextId.getAndIncrement(), conversationId, role, text, now)
        messages.update { it + message }
        conversations.update { list ->
            list.map { if (it.id == conversationId) it.copy(updatedAt = now) else it }
        }
        return message
    }

    override suspend fun deleteConversation(id: Long) {
        conversations.update { list -> list.filterNot { it.id == id } }
        messages.update { list -> list.filterNot { it.conversationId == id } }
    }

    override suspend fun rewriteFrom(messageId: Long, newText: String) {
        val message = requireNotNull(messages.value.find { it.id == messageId }) { "Unknown message $messageId" }
        require(message.role == Role.USER) { "Only user messages can be edited" }
        val now = clock()
        // Messages are kept in insertion order, so "after" means a later index in the same conversation
        val conversationMessages = messages.value.filter { it.conversationId == message.conversationId }
        val position = conversationMessages.indexOf(message)
        val removedIds = conversationMessages.drop(position + 1).map { it.id }.toSet()
        messages.update { list ->
            list.filterNot { it.id in removedIds }
                .map { if (it.id == messageId) it.copy(text = newText, timestamp = now) else it }
        }
        conversations.update { list ->
            list.map {
                if (it.id != message.conversationId) it
                else it.copy(title = if (position == 0) titleFrom(newText) else it.title, updatedAt = now)
            }
        }
    }

    private fun seedSampleData() {
        val now = clock()
        val day = 24 * 60 * 60 * 1000L
        val hour = 60 * 60 * 1000L

        val samples = listOf(
            Triple(
                "Quando usar um ViewModel?",
                now - 2 * day,
                listOf(
                    Role.USER to "Quando usar um ViewModel?",
                    Role.MODEL to "Usa um ViewModel sempre que um ecrã tem estado que deve sobreviver a " +
                        "mudanças de configuração, como a rotação. O ViewModel guarda o estado da UI e " +
                        "expõe-no através de um StateFlow; a Activity ou o Composable apenas o observam.",
                ),
            ),
            Triple(
                "Room ou DataStore?",
                now - 3 * hour,
                listOf(
                    Role.USER to "Room ou DataStore?",
                    Role.MODEL to "Depende do tipo de dados. Room é para dados estruturados e relacionais, " +
                        "com consultas (por exemplo, um histórico de conversas). DataStore é para pares " +
                        "chave-valor simples ou preferências (por exemplo, uma chave de API).",
                    Role.USER to "E posso usar os dois na mesma app?",
                    Role.MODEL to "Sim, e é comum. Cada um resolve um problema diferente.",
                ),
            ),
        )

        for ((title, updatedAt, exchange) in samples) {
            val conversationId = nextId.getAndIncrement()
            conversations.update { it + Conversation(conversationId, title, updatedAt) }
            exchange.forEachIndexed { index, (role, text) ->
                val message = Message(
                    id = nextId.getAndIncrement(),
                    conversationId = conversationId,
                    role = role,
                    text = text,
                    timestamp = updatedAt - (exchange.size - 1 - index) * 60_000L,
                )
                messages.update { it + message }
            }
        }
    }
}
