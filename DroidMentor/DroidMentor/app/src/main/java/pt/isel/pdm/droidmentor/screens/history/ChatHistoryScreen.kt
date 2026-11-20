package pt.isel.pdm.droidmentor.screens.history

import android.text.format.DateUtils
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import pt.isel.pdm.droidmentor.R
import pt.isel.pdm.droidmentor.domain.Conversation
import pt.isel.pdm.droidmentor.ui.common.DroidMentorTopBar
import pt.isel.pdm.droidmentor.ui.theme.DroidMentorTheme

const val NewConversationButtonTag = "history_new_conversation_button"
const val ConversationListTag = "history_conversation_list"
const val EmptyHistoryTag = "history_empty"

fun conversationItemTag(id: Long) = "history_conversation_$id"

@Composable
fun ChatHistoryScreen(
    state: ChatHistoryUiState,
    onConversationSelected: (Conversation) -> Unit,
    onNewConversation: () -> Unit,
    onNavigateBack: () -> Unit,
) {
    Scaffold(
        topBar = {
            DroidMentorTopBar(
                title = stringResource(R.string.history_title),
                onNavigateBack = onNavigateBack,
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onNewConversation,
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text(stringResource(R.string.history_new)) },
                modifier = Modifier.testTag(NewConversationButtonTag),
            )
        },
    ) { innerPadding ->
        when (state) {
            ChatHistoryUiState.Loading -> Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator()
            }

            is ChatHistoryUiState.Loaded -> if (state.conversations.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(32.dp)
                        .testTag(EmptyHistoryTag),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.history_empty),
                        style = MaterialTheme.typography.bodyLarge,
                        textAlign = TextAlign.Center,
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag(ConversationListTag),
                    contentPadding = PaddingValues(
                        top = innerPadding.calculateTopPadding(),
                        // Leaves room so the last item is not hidden behind the FAB
                        bottom = innerPadding.calculateBottomPadding() + 88.dp,
                    ),
                ) {
                    items(state.conversations, key = { it.id }) { conversation ->
                        ConversationItem(
                            conversation = conversation,
                            onClick = { onConversationSelected(conversation) },
                        )
                        HorizontalDivider()
                    }
                }
            }
        }
    }
}

@Composable
private fun ConversationItem(
    conversation: Conversation,
    onClick: () -> Unit,
) {
    ListItem(
        headlineContent = {
            Text(text = conversation.title, maxLines = 1, overflow = TextOverflow.Ellipsis)
        },
        supportingContent = {
            Text(
                text = DateUtils.getRelativeTimeSpanString(
                    conversation.updatedAt,
                    System.currentTimeMillis(),
                    DateUtils.MINUTE_IN_MILLIS,
                ).toString(),
            )
        },
        modifier = Modifier
            .clickable(onClick = onClick)
            .testTag(conversationItemTag(conversation.id)),
    )
}

@Preview(showBackground = true)
@Composable
private fun ChatHistoryScreenPreview() {
    val now = System.currentTimeMillis()
    DroidMentorTheme {
        ChatHistoryScreen(
            state = ChatHistoryUiState.Loaded(
                listOf(
                    Conversation(1, "Room ou DataStore?", now - 3 * 60 * 60 * 1000L),
                    Conversation(2, "Quando usar um ViewModel?", now - 2 * 24 * 60 * 60 * 1000L),
                ),
            ),
            onConversationSelected = {},
            onNewConversation = {},
            onNavigateBack = {},
        )
    }
}
