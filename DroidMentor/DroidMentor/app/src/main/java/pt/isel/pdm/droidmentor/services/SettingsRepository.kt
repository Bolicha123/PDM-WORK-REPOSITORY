package pt.isel.pdm.droidmentor.services

import kotlinx.coroutines.flow.Flow

/**
 * User settings, namely the Gemini API key (BYOK).
 *
 * Milestone 2: in-memory fake. Milestone 3: DataStore.
 */
interface SettingsRepository {

    /** The stored API key, or null if none was configured. */
    val apiKey: Flow<String?>

    suspend fun saveApiKey(key: String)

    suspend fun clearApiKey()
}
