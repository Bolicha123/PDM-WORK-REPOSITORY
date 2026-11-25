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
import pt.isel.pdm.droidmentor.domain.MentorException
import pt.isel.pdm.droidmentor.domain.Message
import pt.isel.pdm.droidmentor.domain.Role
import pt.isel.pdm.droidmentor.domain.titleFrom
import pt.isel.pdm.droidmentor.services.ConnectivityChecker
import pt.isel.pdm.droidmentor.services.ConversationRepository
import pt.isel.pdm.droidmentor.services.MentorService
import pt.isel.pdm.droidmentor.services.SettingsRepository

/**
 * Errors shown to the user, one message each.
 */
enum class ChatError {
    /** No network when trying to send. */
    OFFLINE,

    /** No API key configured in Settings. */
    NO_API_KEY,

    /** The API key was rejected by Gemini. */
    INVALID_API_KEY,

    /** HTTP 429 Too Many Requests. */
    RATE_LIMITED,

    /** HTTP 5xx (e.g. 500 Internal Server Error). */
    SERVER,

    /** The request did not reach Gemini (connection lost, timeout). */
    NETWORK,

    /** Anything else. */
    UNKNOWN,
}

data class ActiveChatUiState(
    /** Conversation title, or null while it is a new conversation without messages. */
    val title: String? = null,
    val messages: List<Message> = emptyList(),
    val isAwaitingReply: Boolean = false,
    val error: ChatError? = null,
    /** False when there is no network: new messages cannot be sent, old ones can still be read. */
    val isOnline: Boolean = true,
) {
    /** A new message can only be sent when online and no reply is pending. */
    val canSend: Boolean get() = isOnline && !isAwaitingReply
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
    private val settings: SettingsRepository,
    private val connectivity: ConnectivityChecker,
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
        connectivity.online,
    ) { conversation, messages, awaiting, currentError, online ->
        ActiveChatUiState(
            title = conversation?.title,
            messages = messages,
            isAwaitingReply = awaiting,
            error = currentError,
            isOnline = online,
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, ActiveChatUiState())

    /**
     * Sends a user message and asks the mentor for a reply.
     *
     * Before anything is stored, it verifies that there is network and an API key,
     * so no API call is attempted when it cannot succeed.
     * The whole history (user and model messages) is sent to the mentor,
     * because the API is used in its stateless variant.
     */
    fun send(text: String) {
        val content = text.trim()
        if (content.isEmpty() || isAwaitingReply.value) return

        // Network availability is verified prior to initiating any new API call
        if (!connectivity.isOnline()) {
            error.value = ChatError.OFFLINE
            return
        }

        isAwaitingReply.value = true
        error.value = null
        viewModelScope.launch {
            try {
                if (settings.apiKey.first().isNullOrBlank()) {
                    error.value = ChatError.NO_API_KEY
                    return@launch
                }

                val id = conversationId.value
                    ?: repository.createConversation(titleFrom(content)).also { conversationId.value = it }

                repository.addMessage(id, Role.USER, content)
                val history = repository.getMessages(id).first()
                val reply = mentor.generateReply(history)
                repository.addMessage(id, Role.MODEL, reply)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                error.value = e.toChatError()
            } finally {
                isAwaitingReply.value = false
            }
        }
    }

    fun dismissError() {
        error.value = null
    }

    private fun Exception.toChatError(): ChatError = when (this) {
        is MentorException.NoApiKey -> ChatError.NO_API_KEY
        is MentorException.InvalidApiKey -> ChatError.INVALID_API_KEY
        is MentorException.RateLimited -> ChatError.RATE_LIMITED
        is MentorException.ServerError -> ChatError.SERVER
        is MentorException.Network -> ChatError.NETWORK
        else -> ChatError.UNKNOWN
    }

    companion object {
        fun factory(
            conversationId: Long?,
            repository: ConversationRepository,
            mentor: MentorService,
            settings: SettingsRepository,
            connectivity: ConnectivityChecker,
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer { ActiveChatViewModel(conversationId, repository, mentor, settings, connectivity) }
        }
    }
}
