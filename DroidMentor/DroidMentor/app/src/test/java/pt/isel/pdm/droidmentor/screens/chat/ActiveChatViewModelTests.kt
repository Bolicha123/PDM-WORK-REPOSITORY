package pt.isel.pdm.droidmentor.screens.chat

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import pt.isel.pdm.droidmentor.MainDispatcherRule
import pt.isel.pdm.droidmentor.domain.Message
import pt.isel.pdm.droidmentor.domain.Role
import pt.isel.pdm.droidmentor.services.MentorService
import pt.isel.pdm.droidmentor.services.fake.FakeConversationRepository
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class ActiveChatViewModelTests {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    /** Mentor that answers immediately (or fails) and records the histories it received. */
    private class StubMentorService(
        var reply: String = "reply",
        var failure: Exception? = null,
    ) : MentorService {
        val receivedHistories = mutableListOf<List<Message>>()

        override suspend fun generateReply(history: List<Message>): String {
            receivedHistories += history
            failure?.let { throw it }
            return reply
        }
    }

    @Test
    fun `sending in a new chat creates the conversation and stores both messages`() = runTest {
        val repository = FakeConversationRepository(seed = false)
        val mentor = StubMentorService(reply = "Usa um ViewModel.")
        val sut = ActiveChatViewModel(null, repository, mentor)

        sut.send("O que é um ViewModel?")
        advanceUntilIdle()

        val state = sut.state.value
        assertEquals(listOf(Role.USER, Role.MODEL), state.messages.map { it.role })
        assertEquals(listOf("O que é um ViewModel?", "Usa um ViewModel."), state.messages.map { it.text })
        assertEquals("O que é um ViewModel?", state.title)
        assertFalse(state.isAwaitingReply)
        assertNull(state.error)
        assertEquals(1, repository.getConversations().first().size)
    }

    @Test
    fun `opening an existing conversation shows its messages`() = runTest {
        val repository = FakeConversationRepository(seed = false)
        val id = repository.createConversation("Room")
        repository.addMessage(id, Role.USER, "Room?")
        repository.addMessage(id, Role.MODEL, "Sim.")

        val sut = ActiveChatViewModel(id, repository, StubMentorService())
        advanceUntilIdle()

        assertEquals("Room", sut.state.value.title)
        assertEquals(listOf("Room?", "Sim."), sut.state.value.messages.map { it.text })
    }

    @Test
    fun `the whole history is sent to the mentor on each message`() = runTest {
        val repository = FakeConversationRepository(seed = false)
        val mentor = StubMentorService()
        val sut = ActiveChatViewModel(null, repository, mentor)

        sut.send("primeira")
        advanceUntilIdle()
        sut.send("segunda")
        advanceUntilIdle()

        // Stateless API: the second request carries user, model and user messages
        val secondHistory = mentor.receivedHistories[1]
        assertEquals(listOf(Role.USER, Role.MODEL, Role.USER), secondHistory.map { it.role })
        assertEquals(listOf("primeira", "reply", "segunda"), secondHistory.map { it.text })
    }

    @Test
    fun `blank messages are ignored`() = runTest {
        val repository = FakeConversationRepository(seed = false)
        val mentor = StubMentorService()
        val sut = ActiveChatViewModel(null, repository, mentor)

        sut.send("   ")
        advanceUntilIdle()

        assertTrue(sut.state.value.messages.isEmpty())
        assertTrue(mentor.receivedHistories.isEmpty())
        assertTrue(repository.getConversations().first().isEmpty())
    }

    @Test
    fun `a mentor failure shows an error and keeps the user message`() = runTest {
        val repository = FakeConversationRepository(seed = false)
        val mentor = StubMentorService(failure = IOException("offline"))
        val sut = ActiveChatViewModel(null, repository, mentor)

        sut.send("Olá")
        advanceUntilIdle()

        val state = sut.state.value
        assertEquals(ChatError.UNKNOWN, state.error)
        assertEquals(listOf(Role.USER), state.messages.map { it.role })
        assertFalse(state.isAwaitingReply)
    }

    @Test
    fun `dismissError clears the error`() = runTest {
        val sut = ActiveChatViewModel(
            null,
            FakeConversationRepository(seed = false),
            StubMentorService(failure = IOException()),
        )
        sut.send("Olá")
        advanceUntilIdle()

        sut.dismissError()
        advanceUntilIdle()

        assertNull(sut.state.value.error)
    }

    @Test
    fun `while waiting for a reply the state says so and new messages are ignored`() = runTest {
        val repository = FakeConversationRepository(seed = false)
        val pendingReply = CompletableDeferred<String>()
        val slowMentor = object : MentorService {
            override suspend fun generateReply(history: List<Message>) = pendingReply.await()
        }
        val sut = ActiveChatViewModel(null, repository, slowMentor)

        sut.send("primeira")
        advanceUntilIdle()
        assertTrue(sut.state.value.isAwaitingReply)
        assertFalse(sut.state.value.canSend)

        sut.send("ignorada")
        pendingReply.complete("resposta")
        advanceUntilIdle()

        assertFalse(sut.state.value.isAwaitingReply)
        assertEquals(listOf("primeira", "resposta"), sut.state.value.messages.map { it.text })
    }
}
