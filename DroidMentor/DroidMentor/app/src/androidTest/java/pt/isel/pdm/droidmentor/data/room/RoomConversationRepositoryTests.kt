package pt.isel.pdm.droidmentor.data.room

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import pt.isel.pdm.droidmentor.domain.Role

/**
 * Tests the Room repository with an in-memory database (nothing is written to the device).
 */
@RunWith(AndroidJUnit4::class)
class RoomConversationRepositoryTests {

    private lateinit var database: DroidMentorDatabase
    private lateinit var sut: RoomConversationRepository
    private var now = 1_000L

    @Before
    fun setUp() {
        database = DroidMentorDatabase.createInMemory(ApplicationProvider.getApplicationContext())
        sut = RoomConversationRepository(database, clock = { now++ })
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun created_conversation_is_listed_with_its_title() = runTest {
        val id = sut.createConversation("Room ou DataStore?")

        val conversations = sut.getConversations().first()
        assertEquals(listOf(id), conversations.map { it.id })
        assertEquals("Room ou DataStore?", conversations.single().title)
    }

    @Test
    fun messages_are_kept_in_the_order_they_were_added() = runTest {
        val id = sut.createConversation("Teste")
        sut.addMessage(id, Role.USER, "pergunta 1")
        sut.addMessage(id, Role.MODEL, "resposta 1")
        sut.addMessage(id, Role.USER, "pergunta 2")

        val messages = sut.getMessages(id).first()
        assertEquals(listOf("pergunta 1", "resposta 1", "pergunta 2"), messages.map { it.text })
        assertEquals(listOf(Role.USER, Role.MODEL, Role.USER), messages.map { it.role })
    }

    @Test
    fun adding_a_message_moves_the_conversation_to_the_top() = runTest {
        val first = sut.createConversation("Primeira")
        val second = sut.createConversation("Segunda")

        sut.addMessage(first, Role.USER, "atualiza a primeira")

        assertEquals(listOf(first, second), sut.getConversations().first().map { it.id })
    }

    @Test
    fun deleting_a_conversation_removes_it_and_its_messages() = runTest {
        val keep = sut.createConversation("Fica")
        val remove = sut.createConversation("Sai")
        sut.addMessage(remove, Role.USER, "a apagar")

        sut.deleteConversation(remove)

        assertEquals(listOf(keep), sut.getConversations().first().map { it.id })
        assertNull(sut.getConversation(remove).first())
        assertTrue(sut.getMessages(remove).first().isEmpty())
    }

    @Test
    fun data_survives_a_new_repository_on_the_same_database() = runTest {
        val id = sut.createConversation("Persistente")
        sut.addMessage(id, Role.USER, "olá")

        // A new repository (as after restarting the app) reads the same data
        val other = RoomConversationRepository(database)
        assertEquals(listOf("olá"), other.getMessages(id).first().map { it.text })
    }

    // --- Conversation rewrite ---

    @Test
    fun rewriting_a_message_replaces_its_text_and_removes_the_following_messages() = runTest {
        val id = sut.createConversation("a")
        sut.addMessage(id, Role.USER, "a")
        sut.addMessage(id, Role.MODEL, "r1")
        val b = sut.addMessage(id, Role.USER, "b")
        sut.addMessage(id, Role.MODEL, "r2")

        sut.rewriteFrom(b.id, "b editada")

        assertEquals(listOf("a", "r1", "b editada"), sut.getMessages(id).first().map { it.text })
        assertEquals("a", sut.getConversation(id).first()?.title)
    }

    @Test
    fun rewriting_the_first_message_also_updates_the_title() = runTest {
        val id = sut.createConversation("Room?")
        val first = sut.addMessage(id, Role.USER, "Room?")
        sut.addMessage(id, Role.MODEL, "Sim.")

        sut.rewriteFrom(first.id, "DataStore?")

        assertEquals(listOf("DataStore?"), sut.getMessages(id).first().map { it.text })
        assertEquals("DataStore?", sut.getConversation(id).first()?.title)
    }

    @Test
    fun new_messages_after_a_rewrite_keep_the_order() = runTest {
        val id = sut.createConversation("a")
        val a = sut.addMessage(id, Role.USER, "a")
        sut.addMessage(id, Role.MODEL, "r1")
        sut.addMessage(id, Role.USER, "b")

        sut.rewriteFrom(a.id, "a2")
        sut.addMessage(id, Role.MODEL, "nova resposta")
        sut.addMessage(id, Role.USER, "c")

        assertEquals(listOf("a2", "nova resposta", "c"), sut.getMessages(id).first().map { it.text })
    }

    @Test
    fun only_user_messages_can_be_rewritten() = runTest {
        val id = sut.createConversation("a")
        sut.addMessage(id, Role.USER, "a")
        val reply = sut.addMessage(id, Role.MODEL, "r1")

        try {
            sut.rewriteFrom(reply.id, "outra")
            fail("Expected IllegalArgumentException")
        } catch (e: IllegalArgumentException) {
            // expected
        }
        assertEquals(listOf("a", "r1"), sut.getMessages(id).first().map { it.text })
    }
}

