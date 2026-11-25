package pt.isel.pdm.droidmentor.data.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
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

/**
 * [SettingsRepository] that stores the Gemini API key (BYOK) with DataStore,
 * in the app's private storage, which other apps cannot read.
 */
class DataStoreSettingsRepository(
    private val dataStore: DataStore<Preferences>,
) : SettingsRepository {

    override val apiKey: Flow<String?> = dataStore.data
        .catch { e ->
            // A corrupted or unreadable file behaves as "no key configured"
            if (e is IOException) emit(emptyPreferences()) else throw e
        }
        .map { preferences -> preferences[API_KEY] }

    override suspend fun saveApiKey(key: String) {
        dataStore.edit { preferences -> preferences[API_KEY] = key.trim() }
    }

    override suspend fun clearApiKey() {
        dataStore.edit { preferences -> preferences.remove(API_KEY) }
    }
}
