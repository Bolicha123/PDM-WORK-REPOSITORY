package pt.isel.pdm.droidmentor.services

import kotlinx.coroutines.flow.Flow

/**
 * Tells whether the device has network access.
 *
 * The enunciation requires network availability to be verified before every new API call,
 * and the UI to clearly show when new model interactions are unavailable.
 */
interface ConnectivityChecker {

    /** Current state, checked right before each request. */
    fun isOnline(): Boolean

    /** Emits whenever the connectivity changes, so the UI can react (offline banner). */
    val online: Flow<Boolean>
}
