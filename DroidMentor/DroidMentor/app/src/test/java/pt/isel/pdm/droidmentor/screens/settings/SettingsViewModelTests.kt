package pt.isel.pdm.droidmentor.screens.settings

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import pt.isel.pdm.droidmentor.MainDispatcherRule
import pt.isel.pdm.droidmentor.services.fake.FakeSettingsRepository

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTests {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun `initially there is no key`() = runTest {
        val sut = SettingsViewModel(FakeSettingsRepository())
        advanceUntilIdle()

        assertFalse(sut.state.value.isLoading)
        assertFalse(sut.state.value.hasKey)
    }

    @Test
    fun `saving a key trims it and stores it`() = runTest {
        val sut = SettingsViewModel(FakeSettingsRepository())

        sut.saveApiKey("  AIzaKey123456  ")
        advanceUntilIdle()

        assertEquals("AIzaKey123456", sut.state.value.apiKey)
        assertTrue(sut.state.value.hasKey)
    }

    @Test
    fun `saving a blank key is ignored`() = runTest {
        val sut = SettingsViewModel(FakeSettingsRepository(initialKey = "existente"))

        sut.saveApiKey("   ")
        advanceUntilIdle()

        assertEquals("existente", sut.state.value.apiKey)
    }

    @Test
    fun `clearing the key removes it`() = runTest {
        val sut = SettingsViewModel(FakeSettingsRepository(initialKey = "existente"))

        sut.clearApiKey()
        advanceUntilIdle()

        assertNull(sut.state.value.apiKey)
        assertFalse(sut.state.value.hasKey)
    }
}
