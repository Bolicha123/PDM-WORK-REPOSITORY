package pt.isel.pdm.droidmentor.services

import kotlinx.coroutines.flow.Flow

/**
 * User settings: the Gemini API key (BYOK) and the conversation the user is engaged in.
 *
 * Milestone 2: in-memory fake. Milestone 3: DataStore.
 */
interface SettingsRepository {

    /** The stored API key, or null if none was configured. */
    val apiKey: Flow<String?>

    suspend fun saveApiKey(key: String)

    suspend fun clearApiKey()

    /**
     * The conversation the user was engaged in, or null if they explicitly closed it.
     * Used to reopen that conversation when the application is launched again.
     */
    val activeConversationId: Flow<Long?>

    /** Marks [id] as the active conversation, or clears it when [id] is null. */
    suspend fun setActiveConversation(id: Long?)
}
