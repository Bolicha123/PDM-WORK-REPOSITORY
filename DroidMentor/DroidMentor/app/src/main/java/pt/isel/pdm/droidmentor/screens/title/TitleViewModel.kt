package pt.isel.pdm.droidmentor.screens.title

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.flow.first
import pt.isel.pdm.droidmentor.services.ConversationRepository
import pt.isel.pdm.droidmentor.services.SettingsRepository

/**
 * Decides, when the application is launched, whether the user should go straight back
 * to the conversation they were engaged in.
 */
class TitleViewModel(
    private val settings: SettingsRepository,
    private val repository: ConversationRepository,
) : ViewModel() {

    /**
     * The conversation to reopen, or null when the user explicitly closed their last conversation.
     * If the active conversation no longer exists (e.g. it was deleted), it is forgotten.
     */
    suspend fun conversationToResume(): Long? {
        val id = settings.activeConversationId.first() ?: return null
        if (repository.getConversation(id).first() == null) {
            settings.setActiveConversation(null)
            return null
        }
        return id
    }

    companion object {
        fun factory(
            settings: SettingsRepository,
            repository: ConversationRepository,
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer { TitleViewModel(settings, repository) }
        }
    }
}
