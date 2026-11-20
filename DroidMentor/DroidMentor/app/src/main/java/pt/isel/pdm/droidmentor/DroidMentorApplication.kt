package pt.isel.pdm.droidmentor

import android.app.Activity
import android.app.Application
import pt.isel.pdm.droidmentor.services.ConversationRepository
import pt.isel.pdm.droidmentor.services.MentorService
import pt.isel.pdm.droidmentor.services.SettingsRepository
import pt.isel.pdm.droidmentor.services.fake.FakeConversationRepository
import pt.isel.pdm.droidmentor.services.fake.FakeMentorService
import pt.isel.pdm.droidmentor.services.fake.FakeSettingsRepository

/**
 * Contract for the application's dependencies. Activities only depend on this interface,
 * so implementations can be replaced (e.g. by fakes in tests) without Hilt/Dagger.
 */
interface DependenciesContainer {
    val conversationRepository: ConversationRepository
    val mentorService: MentorService
    val settingsRepository: SettingsRepository
}

/**
 * Service locator.
 *
 * Milestone 2: every dependency is a fake, in-memory implementation.
 * Milestone 3: replaced by Room ([ConversationRepository]), Ktor + Gemini API ([MentorService])
 * and DataStore ([SettingsRepository]). Only this class changes; screens stay untouched.
 */
class DroidMentorApplication : Application(), DependenciesContainer {

    override val conversationRepository: ConversationRepository by lazy {
        FakeConversationRepository()
    }

    override val mentorService: MentorService by lazy {
        FakeMentorService()
    }

    override val settingsRepository: SettingsRepository by lazy {
        FakeSettingsRepository()
    }
}

/**
 * Shortcut used by the activities to reach the service locator.
 */
val Activity.dependencies: DependenciesContainer
    get() = application as DependenciesContainer
