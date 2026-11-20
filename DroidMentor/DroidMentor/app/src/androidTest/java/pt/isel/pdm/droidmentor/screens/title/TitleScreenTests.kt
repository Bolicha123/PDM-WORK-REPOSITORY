package pt.isel.pdm.droidmentor.screens.title

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import pt.isel.pdm.droidmentor.ui.theme.DroidMentorTheme

@RunWith(AndroidJUnit4::class)
class TitleScreenTests {

    @get:Rule
    val composeTestRule = createComposeRule()

    private var requested: String? = null

    private fun setScreen() {
        composeTestRule.setContent {
            DroidMentorTheme {
                TitleScreen(
                    onChatsRequested = { requested = "chats" },
                    onSettingsRequested = { requested = "settings" },
                    onAboutRequested = { requested = "about" },
                )
            }
        }
    }

    @Test
    fun clicking_chats_requests_chat_history() {
        setScreen()
        composeTestRule.onNodeWithTag(ChatsButtonTag).performClick()
        assertEquals("chats", requested)
    }

    @Test
    fun clicking_settings_requests_settings() {
        setScreen()
        composeTestRule.onNodeWithTag(SettingsButtonTag).performClick()
        assertEquals("settings", requested)
    }

    @Test
    fun clicking_about_requests_about() {
        setScreen()
        composeTestRule.onNodeWithTag(AboutButtonTag).performClick()
        assertEquals("about", requested)
    }
}
