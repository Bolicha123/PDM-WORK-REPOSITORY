package pt.isel.pdm.droidmentor.screens.title

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import pt.isel.pdm.droidmentor.screens.about.AboutActivity
import pt.isel.pdm.droidmentor.screens.history.ChatHistoryActivity
import pt.isel.pdm.droidmentor.screens.settings.SettingsActivity
import pt.isel.pdm.droidmentor.ui.theme.DroidMentorTheme

/**
 * Entry point of the application: the main menu.
 */
class TitleActivity : ComponentActivity() {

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
    }
}
