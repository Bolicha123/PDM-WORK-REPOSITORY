package pt.isel.pdm.droidmentor.screens.title

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import pt.isel.pdm.droidmentor.MainDispatcherRule
import pt.isel.pdm.droidmentor.services.fake.FakeConversationRepository
import pt.isel.pdm.droidmentor.services.fake.FakeSettingsRepository

@OptIn(ExperimentalCoroutinesApi::class)
class TitleViewModelTests {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun `without an active conversation nothing is resumed`() = runTest {
        val sut = TitleViewModel(FakeSettingsRepository(), FakeConversationRepository(seed = false))

        assertNull(sut.conversationToResume())
    }

    @Test
    fun `the active conversation is resumed`() = runTest {
        val repository = FakeConversationRepository(seed = false)
        val id = repository.createConversation("Room ou DataStore?")
        val sut = TitleViewModel(FakeSettingsRepository(initialActiveConversation = id), repository)

        assertEquals(id, sut.conversationToResume())
    }

    @Test
    fun `an active conversation that was deleted is not resumed and is forgotten`() = runTest {
        val repository = FakeConversationRepository(seed = false)
        val id = repository.createConversation("Apagada")
        repository.deleteConversation(id)
        val settings = FakeSettingsRepository(initialActiveConversation = id)
        val sut = TitleViewModel(settings, repository)

        assertNull(sut.conversationToResume())
        assertNull(settings.activeConversationId.first())
    }
}
