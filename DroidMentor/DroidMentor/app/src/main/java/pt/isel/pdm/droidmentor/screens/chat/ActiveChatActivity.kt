package pt.isel.pdm.droidmentor.screens.chat

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import pt.isel.pdm.droidmentor.dependencies
import pt.isel.pdm.droidmentor.ui.theme.DroidMentorTheme

class ActiveChatActivity : ComponentActivity() {

    companion object {
        private const val CONVERSATION_ID_EXTRA = "conversation_id"

        /**
         * Opens the chat. Without [conversationId], a new conversation is started.
         */
        fun navigateTo(origin: Context, conversationId: Long? = null) {
            val intent = Intent(origin, ActiveChatActivity::class.java)
            if (conversationId != null) intent.putExtra(CONVERSATION_ID_EXTRA, conversationId)
            origin.startActivity(intent)
        }
    }

    private val conversationIdExtra: Long?
        get() = if (intent.hasExtra(CONVERSATION_ID_EXTRA)) intent.getLongExtra(CONVERSATION_ID_EXTRA, 0)
        else null

    private val viewModel by viewModels<ActiveChatViewModel> {
        ActiveChatViewModel.factory(
            conversationId = conversationIdExtra,
            repository = dependencies.conversationRepository,
            mentor = dependencies.mentorService,
            settings = dependencies.settingsRepository,
            connectivity = dependencies.connectivityChecker,
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            DroidMentorTheme {
                val state by viewModel.state.collectAsStateWithLifecycle()
                ActiveChatScreen(
                    state = state,
                    onSend = viewModel::send,
                    onDismissError = viewModel::dismissError,
                    onNavigateBack = { finish() },
                )
            }
        }
    }
}
