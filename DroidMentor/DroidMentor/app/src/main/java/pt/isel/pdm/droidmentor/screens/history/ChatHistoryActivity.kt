package pt.isel.pdm.droidmentor.screens.history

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
import pt.isel.pdm.droidmentor.screens.chat.ActiveChatActivity
import pt.isel.pdm.droidmentor.ui.theme.DroidMentorTheme

class ChatHistoryActivity : ComponentActivity() {

    companion object {
        fun navigateTo(origin: Context) {
            origin.startActivity(Intent(origin, ChatHistoryActivity::class.java))
        }
    }

    private val viewModel by viewModels<ChatHistoryViewModel> {
        ChatHistoryViewModel.factory(dependencies.conversationRepository)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            DroidMentorTheme {
                val state by viewModel.state.collectAsStateWithLifecycle()
                ChatHistoryScreen(
                    state = state,
                    onConversationSelected = { ActiveChatActivity.navigateTo(this@ChatHistoryActivity, it.id) },
                    onNewConversation = { ActiveChatActivity.navigateTo(this@ChatHistoryActivity) },
                    onDeleteConversation = viewModel::deleteConversation,
                    onNavigateBack = { finish() },
                )
            }
        }
    }
}
