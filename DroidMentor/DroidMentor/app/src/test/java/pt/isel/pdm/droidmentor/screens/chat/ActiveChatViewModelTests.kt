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
import pt.isel.pdm.droidmentor.domain.MentorException
import pt.isel.pdm.droidmentor.domain.Message
import pt.isel.pdm.droidmentor.domain.Role
import pt.isel.pdm.droidmentor.services.ConnectivityChecker
import pt.isel.pdm.droidmentor.services.ConversationRepository
import pt.isel.pdm.droidmentor.services.MentorService
import pt.isel.pdm.droidmentor.services.SettingsRepository
import pt.isel.pdm.droidmentor.services.fake.FakeConnectivityChecker
import pt.isel.pdm.droidmentor.services.fake.FakeConversationRepository
import pt.isel.pdm.droidmentor.services.fake.FakeSettingsRepository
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

    private fun createViewModel(
        repository: ConversationRepository = FakeConversationRepository(seed = false),
        mentor: MentorService = StubMentorService(),
        conversationId: Long? = null,
        settings: SettingsRepository = FakeSettingsRepository(initialKey = "AIzaTestKey123456"),
        connectivity: ConnectivityChecker = FakeConnectivityChecker(initiallyOnline = true),
    ) = ActiveChatViewModel(conversationId, repository, mentor, settings, connectivity)

    @Test
    fun `sending in a new chat creates the conversation and stores both messages`() = runTest {
        val repository = FakeConversationRepository(seed = false)
        val mentor = StubMentorService(reply = "Usa um ViewModel.")
        val sut = createViewModel(repository, mentor)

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

        val sut = createViewModel(repository, conversationId = id)
        advanceUntilIdle()

        assertEquals("Room", sut.state.value.title)
        assertEquals(listOf("Room?", "Sim."), sut.state.value.messages.map { it.text })
    }

    @Test
    fun `the whole history is sent to the mentor on each message`() = runTest {
        val mentor = StubMentorService()
        val sut = createViewModel(mentor = mentor)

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
        val sut = createViewModel(repository, mentor)

        sut.send("   ")
        advanceUntilIdle()

        assertTrue(sut.state.value.messages.isEmpty())
        assertTrue(mentor.receivedHistories.isEmpty())
        assertTrue(repository.getConversations().first().isEmpty())
    }

    @Test
    fun `an unexpected mentor failure shows an error and keeps the user message`() = runTest {
        val sut = createViewModel(mentor = StubMentorService(failure = IOException("boom")))

        sut.send("Olá")
        advanceUntilIdle()

        val state = sut.state.value
        assertEquals(ChatError.UNKNOWN, state.error)
        assertEquals(listOf(Role.USER), state.messages.map { it.role })
        assertFalse(state.isAwaitingReply)
    }

    @Test
    fun `dismissError clears the error`() = runTest {
        val sut = createViewModel(mentor = StubMentorService(failure = IOException()))
        sut.send("Olá")
        advanceUntilIdle()

        sut.dismissError()
        advanceUntilIdle()

        assertNull(sut.state.value.error)
    }

    @Test
    fun `while waiting for a reply the state says so and new messages are ignored`() = runTest {
        val pendingReply = CompletableDeferred<String>()
        val slowMentor = object : MentorService {
            override suspend fun generateReply(history: List<Message>) = pendingReply.await()
        }
        val sut = createViewModel(mentor = slowMentor)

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

    // ---- Milestone 3: connectivity, API key and HTTP errors ----

    @Test
    fun `when offline nothing is stored, the mentor is not called and the error is OFFLINE`() = runTest {
        val repository = FakeConversationRepository(seed = false)
        val mentor = StubMentorService()
        val sut = createViewModel(repository, mentor, connectivity = FakeConnectivityChecker(initiallyOnline = false))

        sut.send("Olá")
        advanceUntilIdle()

        assertEquals(ChatError.OFFLINE, sut.state.value.error)
        assertTrue(mentor.receivedHistories.isEmpty())
        assertTrue(repository.getConversations().first().isEmpty())
    }

    @Test
    fun `the state follows connectivity changes and sending is disabled while offline`() = runTest {
        val connectivity = FakeConnectivityChecker(initiallyOnline = true)
        val sut = createViewModel(connectivity = connectivity)
        advanceUntilIdle()
        assertTrue(sut.state.value.isOnline)
        assertTrue(sut.state.value.canSend)

        connectivity.setOnline(false)
        advanceUntilIdle()

        assertFalse(sut.state.value.isOnline)
        assertFalse(sut.state.value.canSend)
    }

    @Test
    fun `without an API key nothing is stored and the error is NO_API_KEY`() = runTest {
        val repository = FakeConversationRepository(seed = false)
        val mentor = StubMentorService()
        val sut = createViewModel(repository, mentor, settings = FakeSettingsRepository(initialKey = null))

        sut.send("Olá")
        advanceUntilIdle()

        assertEquals(ChatError.NO_API_KEY, sut.state.value.error)
        assertTrue(mentor.receivedHistories.isEmpty())
        assertTrue(repository.getConversations().first().isEmpty())
        assertFalse(sut.state.value.isAwaitingReply)
    }

    @Test
    fun `each mentor failure is shown with its own error`() = runTest {
        val cases = mapOf(
            MentorException.InvalidApiKey("bad key") to ChatError.INVALID_API_KEY,
            MentorException.RateLimited() to ChatError.RATE_LIMITED,
            MentorException.ServerError(500) to ChatError.SERVER,
            MentorException.Network(IOException("timeout")) to ChatError.NETWORK,
            MentorException.Unexpected("empty") to ChatError.UNKNOWN,
        )

        for ((failure, expected) in cases) {
            val sut = createViewModel(mentor = StubMentorService(failure = failure))
            sut.send("Olá")
            advanceUntilIdle()
            assertEquals("for ${failure::class.simpleName}", expected, sut.state.value.error)
            assertFalse(sut.state.value.isAwaitingReply)
        }
    }

    // --- Active conversation (resumed when the app is launched again) ---

    @Test
    fun `opening an existing conversation marks it as the active one`() = runTest {
        val repository = FakeConversationRepository(seed = false)
        val id = repository.createConversation("Room")
        val settings = FakeSettingsRepository(initialKey = "AIzaTestKey123456")

        createViewModel(repository, conversationId = id, settings = settings)
        advanceUntilIdle()

        assertEquals(id, settings.activeConversationId.first())
    }

    @Test
    fun `a new chat only becomes active when its first message creates the conversation`() = runTest {
        val repository = FakeConversationRepository(seed = false)
        val settings = FakeSettingsRepository(initialKey = "AIzaTestKey123456")
        val sut = createViewModel(repository, settings = settings)
        advanceUntilIdle()
        assertNull(settings.activeConversationId.first())

        sut.send("Olá")
        advanceUntilIdle()

        val created = repository.getConversations().first().single().id
        assertEquals(created, settings.activeConversationId.first())
    }

    @Test
    fun `closing the chat clears the active conversation`() = runTest {
        val repository = FakeConversationRepository(seed = false)
        val id = repository.createConversation("Room")
        val settings = FakeSettingsRepository(initialKey = "AIzaTestKey123456")
        val sut = createViewModel(repository, conversationId = id, settings = settings)
        advanceUntilIdle()

        sut.close()

        assertNull(settings.activeConversationId.first())
    }

    // --- Conversation rewrite (edit a message and replace the following exchanges) ---

    /** A conversation with two exchanges: "a" -> "r1", "b" -> "r2". */
    private suspend fun twoExchanges(repository: FakeConversationRepository): List<Message> {
        val id = repository.createConversation("a")
        return listOf(
            repository.addMessage(id, Role.USER, "a"),
            repository.addMessage(id, Role.MODEL, "r1"),
            repository.addMessage(id, Role.USER, "b"),
            repository.addMessage(id, Role.MODEL, "r2"),
        )
    }

    @Test
    fun `editing the first message replaces it and every exchange after it`() = runTest {
        val repository = FakeConversationRepository(seed = false)
        val (a) = twoExchanges(repository)
        val mentor = StubMentorService(reply = "nova resposta")
        val sut = createViewModel(repository, mentor, conversationId = a.conversationId)
        advanceUntilIdle()

        sut.startEditing(a.id)
        assertEquals(a.id, sut.state.value.editingMessageId)
        sut.send("a editada")
        advanceUntilIdle()

        assertEquals(listOf("a editada", "nova resposta"), sut.state.value.messages.map { it.text })
        assertEquals(listOf("a editada"), mentor.receivedHistories.single().map { it.text })
        assertEquals("a editada", sut.state.value.title)
        assertNull(sut.state.value.editingMessageId)
    }

    @Test
    fun `editing a message in the middle keeps the exchanges before it`() = runTest {
        val repository = FakeConversationRepository(seed = false)
        val (a, _, b) = twoExchanges(repository)
        val mentor = StubMentorService(reply = "nova resposta")
        val sut = createViewModel(repository, mentor, conversationId = a.conversationId)
        advanceUntilIdle()

        sut.startEditing(b.id)
        sut.send("b editada")
        advanceUntilIdle()

        assertEquals(listOf("a", "r1", "b editada", "nova resposta"), sut.state.value.messages.map { it.text })
        // The mentor receives the history only up to the edited message
        assertEquals(listOf("a", "r1", "b editada"), mentor.receivedHistories.single().map { it.text })
        assertEquals("a", sut.state.value.title)
    }

    @Test
    fun `mentor messages cannot be edited`() = runTest {
        val repository = FakeConversationRepository(seed = false)
        val (a, r1) = twoExchanges(repository)
        val sut = createViewModel(repository, conversationId = a.conversationId)
        advanceUntilIdle()

        sut.startEditing(r1.id)

        assertNull(sut.state.value.editingMessageId)
    }

    @Test
    fun `cancelling the edit makes the next message a normal one at the end`() = runTest {
        val repository = FakeConversationRepository(seed = false)
        val (a) = twoExchanges(repository)
        val sut = createViewModel(repository, conversationId = a.conversationId)
        advanceUntilIdle()

        sut.startEditing(a.id)
        sut.cancelEditing()
        assertFalse(sut.state.value.isEditing)
        sut.send("c")
        advanceUntilIdle()

        assertEquals(listOf("a", "r1", "b", "r2", "c", "reply"), sut.state.value.messages.map { it.text })
    }

    @Test
    fun `editing while offline changes nothing and keeps the edit open`() = runTest {
        val repository = FakeConversationRepository(seed = false)
        val (a) = twoExchanges(repository)
        val mentor = StubMentorService()
        val sut = createViewModel(
            repository,
            mentor,
            conversationId = a.conversationId,
            connectivity = FakeConnectivityChecker(initiallyOnline = false),
        )
        advanceUntilIdle()

        sut.startEditing(a.id)
        sut.send("a editada")
        advanceUntilIdle()

        assertEquals(ChatError.OFFLINE, sut.state.value.error)
        assertEquals(listOf("a", "r1", "b", "r2"), sut.state.value.messages.map { it.text })
        assertEquals(a.id, sut.state.value.editingMessageId)
        assertTrue(mentor.receivedHistories.isEmpty())
    }
}

