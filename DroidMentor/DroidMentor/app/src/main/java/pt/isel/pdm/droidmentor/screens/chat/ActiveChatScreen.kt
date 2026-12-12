package pt.isel.pdm.droidmentor.screens.chat

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import pt.isel.pdm.droidmentor.R
import pt.isel.pdm.droidmentor.domain.Message
import pt.isel.pdm.droidmentor.domain.Role
import pt.isel.pdm.droidmentor.ui.common.DroidMentorTopBar
import pt.isel.pdm.droidmentor.ui.theme.DroidMentorTheme

const val MessagesListTag = "chat_messages_list"
const val ChatInputTag = "chat_input"
const val SendButtonTag = "chat_send_button"
const val TypingIndicatorTag = "chat_typing_indicator"
const val ErrorBannerTag = "chat_error_banner"
const val DismissErrorButtonTag = "chat_dismiss_error_button"
const val OfflineBannerTag = "chat_offline_banner"
const val EmptyChatTag = "chat_empty"
const val UserMessageTag = "chat_user_message"
const val ModelMessageTag = "chat_model_message"
const val EditMessageButtonTag = "chat_edit_message_button"
const val EditingBannerTag = "chat_editing_banner"
const val CancelEditButtonTag = "chat_cancel_edit_button"

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ActiveChatScreen(
    state: ActiveChatUiState,
    onSend: (String) -> Unit,
    onDismissError: () -> Unit,
    onNavigateBack: () -> Unit,
    onEditMessage: (Message) -> Unit = {},
    onCancelEdit: () -> Unit = {},
) {
    // Text being written; rememberSaveable keeps it across rotations
    var input by rememberSaveable { mutableStateOf("") }
    val listState = rememberLazyListState()
    val itemCount = state.messages.size + if (state.isAwaitingReply) 1 else 0

    // Scrolls to the last item whenever a message (or the typing indicator) appears
    LaunchedEffect(itemCount) {
        if (itemCount > 0) listState.animateScrollToItem(itemCount - 1)
    }

    Scaffold(
        topBar = {
            DroidMentorTopBar(
                title = state.title ?: stringResource(R.string.chat_new_title),
                onNavigateBack = onNavigateBack,
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .imePadding(),
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                if (itemCount == 0) {
                    EmptyChat(enabled = state.canSend, onSuggestionSelected = onSend)
                } else {
                    LazyColumn(
                        state = listState,
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag(MessagesListTag),
                    ) {
                        items(state.messages, key = { it.id }) { message ->
                            MessageBubble(
                                message = message,
                                isBeingEdited = message.id == state.editingMessageId,
                                canEdit = state.canEdit,
                                onEdit = {
                                    // The original text goes to the input, where the user changes it
                                    input = message.text
                                    onEditMessage(message)
                                },
                            )
                        }
                        if (state.isAwaitingReply) {
                            item(key = "typing") { TypingIndicator() }
                        }
                    }
                }
            }

            // Offline: conversations can still be read, but new interactions are unavailable
            if (!state.isOnline) OfflineBanner()

            state.error?.let { ErrorBanner(error = it, onDismiss = onDismissError) }

            if (state.isEditing) {
                EditingBanner(
                    onCancel = {
                        input = ""
                        onCancelEdit()
                    },
                )
            }

            MessageInput(
                value = input,
                onValueChange = { input = it },
                sendEnabled = state.canSend && input.isNotBlank(),
                onSend = {
                    onSend(input.trim())
                    input = ""
                },
            )
        }
    }
}

@Composable
private fun EmptyChat(enabled: Boolean, onSuggestionSelected: (String) -> Unit) {
    val suggestions = listOf(
        stringResource(R.string.chat_suggestion_1),
        stringResource(R.string.chat_suggestion_2),
        stringResource(R.string.chat_suggestion_3),
    )
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp)
            .testTag(EmptyChatTag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = stringResource(R.string.chat_empty),
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(16.dp))
        suggestions.forEach { suggestion ->
            SuggestionChip(
                onClick = { onSuggestionSelected(suggestion) },
                label = { Text(suggestion) },
                enabled = enabled,
            )
        }
    }
}

@Composable
private fun MessageBubble(
    message: Message,
    isBeingEdited: Boolean = false,
    canEdit: Boolean = false,
    onEdit: () -> Unit = {},
) {
    val isUser = message.role == Role.USER
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Only the user's own messages can be edited (conversation rewrite)
        if (isUser) {
            IconButton(
                onClick = onEdit,
                enabled = canEdit,
                modifier = Modifier
                    .size(36.dp)
                    .testTag(EditMessageButtonTag),
            ) {
                Icon(
                    imageVector = Icons.Filled.Edit,
                    contentDescription = stringResource(R.string.chat_edit_message),
                    modifier = Modifier.size(18.dp),
                )
            }
        }
        Surface(
            color = when {
                isBeingEdited -> MaterialTheme.colorScheme.tertiaryContainer
                isUser -> MaterialTheme.colorScheme.primaryContainer
                else -> MaterialTheme.colorScheme.surfaceVariant
            },
            shape = RoundedCornerShape(
                topStart = 16.dp,
                topEnd = 16.dp,
                bottomStart = if (isUser) 16.dp else 4.dp,
                bottomEnd = if (isUser) 4.dp else 16.dp,
            ),
            modifier = Modifier
                .widthIn(max = 320.dp)
                .testTag(if (isUser) UserMessageTag else ModelMessageTag),
        ) {
            // Allows the user to select and copy text (e.g. code from the mentor)
            SelectionContainer {
                Text(
                    text = message.text,
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                )
            }
        }
    }
}

@Composable
private fun TypingIndicator() {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .padding(vertical = 4.dp)
            .testTag(TypingIndicatorTag),
    ) {
        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = stringResource(R.string.chat_typing),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun ErrorBanner(error: ChatError, onDismiss: () -> Unit) {
    val text = when (error) {
        ChatError.OFFLINE -> stringResource(R.string.chat_error_offline)
        ChatError.NO_API_KEY -> stringResource(R.string.chat_error_no_api_key)
        ChatError.INVALID_API_KEY -> stringResource(R.string.chat_error_invalid_api_key)
        ChatError.RATE_LIMITED -> stringResource(R.string.chat_error_rate_limited)
        ChatError.SERVER -> stringResource(R.string.chat_error_server)
        ChatError.NETWORK -> stringResource(R.string.chat_error_network)
        ChatError.UNKNOWN -> stringResource(R.string.chat_error_unknown)
    }
    Surface(
        color = MaterialTheme.colorScheme.errorContainer,
        modifier = Modifier
            .fillMaxWidth()
            .testTag(ErrorBannerTag),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(start = 16.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
        ) {
            Icon(imageVector = Icons.Filled.Warning, contentDescription = null)
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = onDismiss, modifier = Modifier.testTag(DismissErrorButtonTag)) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = stringResource(R.string.action_dismiss),
                )
            }
        }
    }
}

@Composable
private fun EditingBanner(onCancel: () -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.tertiaryContainer,
        modifier = Modifier
            .fillMaxWidth()
            .testTag(EditingBannerTag),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(start = 16.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
        ) {
            Icon(imageVector = Icons.Filled.Edit, contentDescription = null)
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = stringResource(R.string.chat_editing),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = onCancel, modifier = Modifier.testTag(CancelEditButtonTag)) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = stringResource(R.string.action_cancel),
                )
            }
        }
    }
}

@Composable
private fun OfflineBanner() {
    Surface(
        color = MaterialTheme.colorScheme.secondaryContainer,
        modifier = Modifier
            .fillMaxWidth()
            .testTag(OfflineBannerTag),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
        ) {
            Icon(imageVector = Icons.Filled.Info, contentDescription = null)
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = stringResource(R.string.chat_offline),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

@Composable
private fun MessageInput(
    value: String,
    onValueChange: (String) -> Unit,
    sendEnabled: Boolean,
    onSend: () -> Unit,
) {
    Surface(tonalElevation = 2.dp) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
        ) {
            OutlinedTextField(
                value = value,
                onValueChange = onValueChange,
                placeholder = { Text(stringResource(R.string.chat_input_hint)) },
                maxLines = 5,
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag(ChatInputTag),
            )
            Spacer(modifier = Modifier.width(4.dp))
            IconButton(
                onClick = onSend,
                enabled = sendEnabled,
                modifier = Modifier.testTag(SendButtonTag),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Send,
                    contentDescription = stringResource(R.string.chat_send),
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun ActiveChatScreenPreview() {
    DroidMentorTheme {
        ActiveChatScreen(
            state = ActiveChatUiState(
                title = "Room ou DataStore?",
                messages = listOf(
                    Message(1, 1, Role.USER, "Room ou DataStore?", 0),
                    Message(2, 1, Role.MODEL, "Room para dados estruturados; DataStore para preferências.", 0),
                ),
                isAwaitingReply = true,
            ),
            onSend = {},
            onDismissError = {},
            onNavigateBack = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun EmptyActiveChatScreenPreview() {
    DroidMentorTheme {
        ActiveChatScreen(
            state = ActiveChatUiState(error = ChatError.RATE_LIMITED, isOnline = false),
            onSend = {},
            onDismissError = {},
            onNavigateBack = {},
        )
    }
}
