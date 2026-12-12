package pt.isel.pdm.droidmentor.screens.chat

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import pt.isel.pdm.droidmentor.domain.Message
import pt.isel.pdm.droidmentor.domain.Role
import pt.isel.pdm.droidmentor.ui.theme.DroidMentorTheme

@RunWith(AndroidJUnit4::class)
class ActiveChatScreenTests {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val sentMessages = mutableListOf<String>()
    private var errorDismissed = false
    private val editedMessages = mutableListOf<Message>()
    private var editCancelled = false

    private fun setScreen(state: ActiveChatUiState) {
        composeTestRule.setContent {
            DroidMentorTheme {
                ActiveChatScreen(
                    state = state,
                    onSend = { sentMessages += it },
                    onDismissError = { errorDismissed = true },
                    onNavigateBack = {},
                    onEditMessage = { editedMessages += it },
                    onCancelEdit = { editCancelled = true },
                )
            }
        }
    }

    @Test
    fun new_chat_shows_empty_state_and_send_is_disabled() {
        setScreen(ActiveChatUiState())

        composeTestRule.onNodeWithTag(EmptyChatTag).assertIsDisplayed()
        composeTestRule.onNodeWithTag(SendButtonTag).assertIsNotEnabled()
    }

    @Test
    fun typing_and_sending_delivers_the_text_and_clears_the_input() {
        setScreen(ActiveChatUiState())

        composeTestRule.onNodeWithTag(ChatInputTag).performTextInput("Olá mentor")
        composeTestRule.onNodeWithTag(SendButtonTag).assertIsEnabled().performClick()

        assertEquals(listOf("Olá mentor"), sentMessages)
        composeTestRule.onNodeWithTag(SendButtonTag).assertIsNotEnabled()
    }

    @Test
    fun messages_from_user_and_model_are_shown() {
        setScreen(
            ActiveChatUiState(
                title = "Teste",
                messages = listOf(
                    Message(1, 1, Role.USER, "Pergunta", 0),
                    Message(2, 1, Role.MODEL, "Resposta", 0),
                ),
            ),
        )

        composeTestRule.onAllNodesWithTag(UserMessageTag).assertCountEquals(1)
        composeTestRule.onAllNodesWithTag(ModelMessageTag).assertCountEquals(1)
        // The text is a child of the bubble, so look for it inside the model bubble
        composeTestRule
            .onNode(hasText("Resposta") and hasAnyAncestor(hasTestTag(ModelMessageTag)))
            .assertIsDisplayed()
    }

    @Test
    fun while_awaiting_reply_typing_indicator_is_shown_and_send_is_disabled() {
        setScreen(
            ActiveChatUiState(
                messages = listOf(Message(1, 1, Role.USER, "Pergunta", 0)),
                isAwaitingReply = true,
            ),
        )

        composeTestRule.onNodeWithTag(TypingIndicatorTag).assertIsDisplayed()
        composeTestRule.onNodeWithTag(ChatInputTag).performTextInput("Outra")
        composeTestRule.onNodeWithTag(SendButtonTag).assertIsNotEnabled()
    }

    @Test
    fun offline_banner_is_shown_and_send_is_disabled_when_offline() {
        setScreen(ActiveChatUiState(isOnline = false))

        composeTestRule.onNodeWithTag(OfflineBannerTag).assertIsDisplayed()
        composeTestRule.onNodeWithTag(ChatInputTag).performTextInput("Olá")
        composeTestRule.onNodeWithTag(SendButtonTag).assertIsNotEnabled()
    }

    @Test
    fun error_banner_is_shown_and_can_be_dismissed() {
        setScreen(ActiveChatUiState(error = ChatError.UNKNOWN))

        composeTestRule.onNodeWithTag(ErrorBannerTag).assertIsDisplayed()
        composeTestRule.onNodeWithTag(DismissErrorButtonTag).performClick()

        assertTrue(errorDismissed)
    }

    // --- Conversation rewrite ---

    private val exchange = listOf(
        Message(1, 1, Role.USER, "Pergunta", 0),
        Message(2, 1, Role.MODEL, "Resposta", 0),
    )

    @Test
    fun only_user_messages_have_an_edit_button() {
        setScreen(ActiveChatUiState(title = "Teste", messages = exchange))

        composeTestRule.onAllNodesWithTag(EditMessageButtonTag).assertCountEquals(1)
    }

    @Test
    fun editing_a_message_puts_its_text_in_the_input() {
        setScreen(ActiveChatUiState(title = "Teste", messages = exchange))

        composeTestRule.onNodeWithTag(EditMessageButtonTag).performClick()

        assertEquals(listOf(exchange[0]), editedMessages)
        composeTestRule.onNodeWithTag(ChatInputTag).assertTextContains("Pergunta")
    }

    @Test
    fun while_editing_the_banner_is_shown_and_can_be_cancelled() {
        setScreen(ActiveChatUiState(title = "Teste", messages = exchange, editingMessageId = 1))

        composeTestRule.onNodeWithTag(EditingBannerTag).assertIsDisplayed()
        composeTestRule.onNodeWithTag(CancelEditButtonTag).performClick()

        assertTrue(editCancelled)
    }

    @Test
    fun messages_cannot_be_edited_while_waiting_for_a_reply() {
        setScreen(ActiveChatUiState(title = "Teste", messages = exchange, isAwaitingReply = true))

        composeTestRule.onNodeWithTag(EditMessageButtonTag).assertIsNotEnabled()
    }
}

