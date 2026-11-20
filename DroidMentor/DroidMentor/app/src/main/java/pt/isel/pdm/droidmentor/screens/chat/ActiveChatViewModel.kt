package pt.isel.pdm.droidmentor.screens.chat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import pt.isel.pdm.droidmentor.domain.Message
import pt.isel.pdm.droidmentor.domain.Role
import pt.isel.pdm.droidmentor.domain.titleFrom
import pt.isel.pdm.droidmentor.services.ConversationRepository
import pt.isel.pdm.droidmentor.services.MentorService

/**
 * Errors shown to the user. Milestone 3 adds specific kinds
 * (offline, missing API key, HTTP 429, HTTP 500, ...).
 */
enum class ChatError { UNKNOWN }

data class ActiveChatUiState(
    /** Conversation title, or null while it is a new conversation without messages. */
    val title: String? = null,
    val messages: List<Message> = emptyList(),
    val isAwaitingReply: Boolean = false,
    val error: ChatError? = null,
) {
    /** A new message can only be sent when no reply is pending. */
    val canSend: Boolean get() = !isAwaitingReply
}

/**
 * @param initialConversationId the conversation to show, or null for a new conversation.
 * A new conversation is only created in the repository when the first message is sent,
 * so leaving an empty chat does not leave empty conversations in the history.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ActiveChatViewModel(
    initialConversationId: Long?,
    private val repository: ConversationRepository,
    private val mentor: MentorService,
) : ViewModel() {

    private val conversationId = MutableStateFlow(initialConversationId)
    private val isAwaitingReply = MutableStateFlow(false)
    private val error = MutableStateFlow<ChatError?>(null)

    val state: StateFlow<ActiveChatUiState> = combine(
        conversationId.flatMapLatest { id ->
            if (id == null) flowOf(null) else repository.getConversation(id)
        },
        conversationId.flatMapLatest { id ->
            if (id == null) flowOf(emptyList()) else repository.getMessages(id)
        },
        isAwaitingReply,
        error,
    ) { conversation, messages, awaiting, currentError ->
        ActiveChatUiState(
            title = conversation?.title,
            messages = messages,
            isAwaitingReply = awaiting,
            error = currentError,
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, ActiveChatUiState())

    /**
     * Sends a user message and asks the mentor for a reply.
     * The whole history (user and model messages) is sent to the mentor,
     * because the API is used in its stateless variant.
     */
    fun send(text: String) {
        val content = text.trim()
        if (content.isEmpty() || isAwaitingReply.value) return

        isAwaitingReply.value = true
        error.value = null
        viewModelScope.launch {
            try {
                val id = conversationId.value
                    ?: repository.createConversation(titleFrom(content)).also { conversationId.value = it }

                repository.addMessage(id, Role.USER, content)
                val history = repository.getMessages(id).first()
                val reply = mentor.generateReply(history)
                repository.addMessage(id, Role.MODEL, reply)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                error.value = ChatError.UNKNOWN
            } finally {
                isAwaitingReply.value = false
            }
        }
    }

    fun dismissError() {
        error.value = null
    }

    companion object {
        fun factory(
            conversationId: Long?,
            repository: ConversationRepository,
            mentor: MentorService,
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer { ActiveChatViewModel(conversationId, repository, mentor) }
        }
    }
}
