package pt.isel.pdm.droidmentor.services.fake

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import pt.isel.pdm.droidmentor.services.SettingsRepository

/**
 * In-memory implementation of [SettingsRepository], used in unit tests (the app uses DataStore since milestone 3).
 */
class FakeSettingsRepository(
    initialKey: String? = null,
    initialActiveConversation: Long? = null,
) : SettingsRepository {

    private val storedKey = MutableStateFlow(initialKey)
    private val storedActiveConversation = MutableStateFlow(initialActiveConversation)

    override val apiKey: Flow<String?> = storedKey.asStateFlow()

    override suspend fun saveApiKey(key: String) {
        storedKey.value = key.trim()
    }

    override suspend fun clearApiKey() {
        storedKey.value = null
    }

    override val activeConversationId: Flow<Long?> = storedActiveConversation.asStateFlow()

    override suspend fun setActiveConversation(id: Long?) {
        storedActiveConversation.value = id
    }
}
