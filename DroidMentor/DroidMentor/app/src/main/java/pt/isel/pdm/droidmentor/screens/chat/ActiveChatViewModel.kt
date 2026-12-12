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
import kotlinx.coroutines.flow.filterNotNull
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
    /** The user message being edited (conversation rewrite), or null when writing a new message. */
    val editingMessageId: Long? = null,
) {
    /** A new message can only be sent when online and no reply is pending. */
    val canSend: Boolean get() = isOnline && !isAwaitingReply

    val isEditing: Boolean get() = editingMessageId != null

    /** User messages can be edited while no reply is pending. */
    val canEdit: Boolean get() = !isAwaitingReply
}

/** State that belongs to the screen itself (not to the repository), combined into [ActiveChatUiState]. */
private data class LocalChatState(
    val isAwaitingReply: Boolean,
    val error: ChatError?,
    val editingMessageId: Long?,
)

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
    private val editingMessageId = MutableStateFlow<Long?>(null)

    val state: StateFlow<ActiveChatUiState> = combine(
        conversationId.flatMapLatest { id ->
            if (id == null) flowOf(null) else repository.getConversation(id)
        },
        conversationId.flatMapLatest { id ->
            if (id == null) flowOf(emptyList()) else repository.getMessages(id)
        },
        combine(isAwaitingReply, error, editingMessageId) { awaiting, currentError, editing ->
            LocalChatState(awaiting, currentError, editing)
        },
        connectivity.online,
    ) { conversation, messages, local, online ->
        ActiveChatUiState(
            title = conversation?.title,
            messages = messages,
            isAwaitingReply = local.isAwaitingReply,
            error = local.error,
            isOnline = online,
            editingMessageId = local.editingMessageId,
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, ActiveChatUiState())

    init {
        // While this chat is open, its conversation is the active one: if the application is
        // terminated without the user leaving the chat, it is reopened on the next launch.
        // A new chat only becomes active once its first message creates the conversation.
        viewModelScope.launch {
            conversationId.filterNotNull().collect { id -> settings.setActiveConversation(id) }
        }
    }

    /**
     * Sends a user message and asks the mentor for a reply.
     *
     * When a message is being edited ([startEditing]), this is a conversation rewrite: the edited
     * message replaces the original and every exchange after it is removed and replaced by the new reply.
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

                val editedId = editingMessageId.value
                val id = if (editedId != null) {
                    // Conversation rewrite: the following exchanges are removed and replaced by the new reply
                    repository.rewriteFrom(editedId, content)
                    editingMessageId.value = null
                    checkNotNull(conversationId.value)
                } else {
                    val existingOrNew = conversationId.value
                        ?: repository.createConversation(titleFrom(content)).also { conversationId.value = it }
                    repository.addMessage(existingOrNew, Role.USER, content)
                    existingOrNew
                }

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

    /**
     * Starts editing the user message [messageId]: the next [send] rewrites the conversation from it.
     * Mentor messages cannot be edited, and nothing can be edited while a reply is pending.
     */
    fun startEditing(messageId: Long) {
        if (isAwaitingReply.value) return
        val message = state.value.messages.find { it.id == messageId } ?: return
        if (message.role != Role.USER) return
        editingMessageId.value = messageId
        error.value = null
    }

    /** Stops editing; the next [send] adds a new message at the end, as usual. */
    fun cancelEditing() {
        editingMessageId.value = null
    }

    /**
     * Called when the user explicitly leaves the chat (back button or arrow):
     * the conversation is no longer active, so it is not reopened on the next launch.
     * It suspends until the change is saved, so the activity can finish right after.
     */
    suspend fun close() {
        settings.setActiveConversation(null)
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
