package pt.isel.pdm.droidmentor.screens.title

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import pt.isel.pdm.droidmentor.dependencies
import pt.isel.pdm.droidmentor.screens.about.AboutActivity
import pt.isel.pdm.droidmentor.screens.chat.ActiveChatActivity
import pt.isel.pdm.droidmentor.screens.history.ChatHistoryActivity
import pt.isel.pdm.droidmentor.screens.settings.SettingsActivity
import pt.isel.pdm.droidmentor.ui.theme.DroidMentorTheme

/**
 * Entry point of the application: the main menu.
 *
 * When the application is launched and the user was previously engaged in a conversation
 * (they did not explicitly leave it before the application was terminated),
 * the user is taken straight back to that conversation.
 */
class TitleActivity : ComponentActivity() {

    private val viewModel by viewModels<TitleViewModel> {
        TitleViewModel.factory(dependencies.settingsRepository, dependencies.conversationRepository)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            DroidMentorTheme {
                TitleScreen(
                    onChatsRequested = { ChatHistoryActivity.navigateTo(this@TitleActivity) },
                    onSettingsRequested = { SettingsActivity.navigateTo(this@TitleActivity) },
                    onAboutRequested = { AboutActivity.navigateTo(this@TitleActivity) },
                )
            }
        }

        // Only on a fresh launch: not after a configuration change (e.g. rotation)
        if (savedInstanceState == null) resumeActiveConversation()
    }

    private fun resumeActiveConversation() {
        lifecycleScope.launch {
            val id = viewModel.conversationToResume() ?: return@launch
            // Chat history is placed below the chat, so "back" follows the usual navigation:
            // Active Chat -> Chat History -> Title
            startActivities(
                arrayOf(
                    Intent(this@TitleActivity, ChatHistoryActivity::class.java),
                    ActiveChatActivity.intentFor(this@TitleActivity, id),
                ),
            )
        }
    }
}
