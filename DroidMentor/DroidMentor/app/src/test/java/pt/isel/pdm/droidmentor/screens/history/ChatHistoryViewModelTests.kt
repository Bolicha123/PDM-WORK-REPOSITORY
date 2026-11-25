package pt.isel.pdm.droidmentor.screens.history

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import pt.isel.pdm.droidmentor.MainDispatcherRule
import pt.isel.pdm.droidmentor.domain.Role
import pt.isel.pdm.droidmentor.services.fake.FakeConversationRepository

@OptIn(ExperimentalCoroutinesApi::class)
class ChatHistoryViewModelTests {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun `an empty repository produces an empty list`() = runTest {
        val sut = ChatHistoryViewModel(FakeConversationRepository(seed = false))
        advanceUntilIdle()

        val state = sut.state.value
        assertTrue(state is ChatHistoryUiState.Loaded)
        assertTrue((state as ChatHistoryUiState.Loaded).conversations.isEmpty())
    }

    @Test
    fun `conversations are listed most recently updated first`() = runTest {
        var now = 0L
        val repository = FakeConversationRepository(seed = false, clock = { now++ })
        val first = repository.createConversation("Primeira")
        val second = repository.createConversation("Segunda")
        repository.addMessage(first, Role.USER, "Atualiza a primeira")

        val sut = ChatHistoryViewModel(repository)
        advanceUntilIdle()

        val state = sut.state.value as ChatHistoryUiState.Loaded
        assertEquals(listOf(first, second), state.conversations.map { it.id })
    }

    @Test
    fun `deleting a conversation removes it and its messages`() = runTest {
        val repository = FakeConversationRepository(seed = false)
        val keep = repository.createConversation("Fica")
        val remove = repository.createConversation("Sai")
        repository.addMessage(remove, Role.USER, "mensagem a apagar")
        val sut = ChatHistoryViewModel(repository)
        advanceUntilIdle()

        val toDelete = (sut.state.value as ChatHistoryUiState.Loaded).conversations.first { it.id == remove }
        sut.deleteConversation(toDelete)
        advanceUntilIdle()

        val state = sut.state.value as ChatHistoryUiState.Loaded
        assertEquals(listOf(keep), state.conversations.map { it.id })
        assertTrue(repository.getMessages(remove).first().isEmpty())
    }

    @Test
    fun `new conversations appear in the list`() = runTest {
        val repository = FakeConversationRepository(seed = false)
        val sut = ChatHistoryViewModel(repository)
        advanceUntilIdle()

        repository.createConversation("Nova")
        advanceUntilIdle()

        val state = sut.state.value as ChatHistoryUiState.Loaded
        assertEquals(listOf("Nova"), state.conversations.map { it.title })
    }
}
