package pt.isel.pdm.droidmentor.data.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import pt.isel.pdm.droidmentor.services.SettingsRepository
import java.io.IOException

/** The app's DataStore, saved in the app's private storage (file "settings.preferences_pb"). */
val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

private val API_KEY = stringPreferencesKey("gemini_api_key")
private val ACTIVE_CONVERSATION_ID = longPreferencesKey("active_conversation_id")

/**
 * [SettingsRepository] that stores the Gemini API key (BYOK) and the active conversation with DataStore,
 * in the app's private storage, which other apps cannot read.
 */
class DataStoreSettingsRepository(
    private val dataStore: DataStore<Preferences>,
) : SettingsRepository {

    private val preferences: Flow<Preferences> = dataStore.data
        .catch { e ->
            // A corrupted or unreadable file behaves as "nothing stored"
            if (e is IOException) emit(emptyPreferences()) else throw e
        }

    override val apiKey: Flow<String?> = preferences.map { it[API_KEY] }

    override suspend fun saveApiKey(key: String) {
        dataStore.edit { preferences -> preferences[API_KEY] = key.trim() }
    }

    override suspend fun clearApiKey() {
        dataStore.edit { preferences -> preferences.remove(API_KEY) }
    }

    override val activeConversationId: Flow<Long?> = preferences.map { it[ACTIVE_CONVERSATION_ID] }

    override suspend fun setActiveConversation(id: Long?) {
        dataStore.edit { preferences ->
            if (id == null) preferences.remove(ACTIVE_CONVERSATION_ID)
            else preferences[ACTIVE_CONVERSATION_ID] = id
        }
    }
}
