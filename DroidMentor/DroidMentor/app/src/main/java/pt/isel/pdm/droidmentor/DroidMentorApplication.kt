package pt.isel.pdm.droidmentor

import android.app.Activity
import android.app.Application
import io.ktor.client.HttpClient
import io.ktor.client.engine.cio.CIO
import pt.isel.pdm.droidmentor.data.gemini.GeminiMentorService
import pt.isel.pdm.droidmentor.data.gemini.createGeminiHttpClient
import pt.isel.pdm.droidmentor.data.network.AndroidConnectivityChecker
import pt.isel.pdm.droidmentor.data.room.DroidMentorDatabase
import pt.isel.pdm.droidmentor.data.room.RoomConversationRepository
import pt.isel.pdm.droidmentor.data.settings.DataStoreSettingsRepository
import pt.isel.pdm.droidmentor.data.settings.settingsDataStore
import pt.isel.pdm.droidmentor.services.ConnectivityChecker
import pt.isel.pdm.droidmentor.services.ConversationRepository
import pt.isel.pdm.droidmentor.services.MentorService
import pt.isel.pdm.droidmentor.services.SettingsRepository

/**
 * Contract for the application's dependencies. Activities only depend on this interface,
 * so implementations can be replaced (e.g. by fakes in tests) without Hilt/Dagger.
 */
interface DependenciesContainer {
    val conversationRepository: ConversationRepository
    val mentorService: MentorService
    val settingsRepository: SettingsRepository
    val connectivityChecker: ConnectivityChecker
}

/**
 * Service locator. Each dependency is created once (lazily) and shared by all screens.
 *
 * - Conversations: Room (offline-first, single source of truth)
 * - Mentor: Gemini API through Ktor + Kotlinx Serialization (stateless variant)
 * - API key: DataStore
 * - Network availability: ConnectivityManager
 */
class DroidMentorApplication : Application(), DependenciesContainer {

    private val database: DroidMentorDatabase by lazy {
        DroidMentorDatabase.create(this)
    }

    private val httpClient: HttpClient by lazy {
        createGeminiHttpClient(CIO.create())
    }

    override val conversationRepository: ConversationRepository by lazy {
        RoomConversationRepository(database)
    }

    override val settingsRepository: SettingsRepository by lazy {
        DataStoreSettingsRepository(settingsDataStore)
    }

    override val mentorService: MentorService by lazy {
        GeminiMentorService(httpClient, settingsRepository)
    }

    override val connectivityChecker: ConnectivityChecker by lazy {
        AndroidConnectivityChecker(this)
    }
}

/**
 * Shortcut used by the activities to reach the service locator.
 */
val Activity.dependencies: DependenciesContainer
    get() = application as DependenciesContainer
