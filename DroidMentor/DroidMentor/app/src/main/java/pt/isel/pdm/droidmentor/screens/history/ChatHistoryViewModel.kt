package pt.isel.pdm.droidmentor.screens.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import pt.isel.pdm.droidmentor.domain.Conversation
import pt.isel.pdm.droidmentor.services.ConversationRepository

sealed interface ChatHistoryUiState {
    data object Loading : ChatHistoryUiState
    data class Loaded(val conversations: List<Conversation>) : ChatHistoryUiState
}

class ChatHistoryViewModel(
    repository: ConversationRepository,
) : ViewModel() {

    val state: StateFlow<ChatHistoryUiState> = repository.getConversations()
        .map<List<Conversation>, ChatHistoryUiState> { ChatHistoryUiState.Loaded(it) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, ChatHistoryUiState.Loading)

    companion object {
        fun factory(repository: ConversationRepository): ViewModelProvider.Factory =
            viewModelFactory { initializer { ChatHistoryViewModel(repository) } }
    }
}
