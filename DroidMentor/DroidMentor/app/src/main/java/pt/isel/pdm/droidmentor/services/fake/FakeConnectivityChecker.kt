package pt.isel.pdm.droidmentor.services.fake

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import pt.isel.pdm.droidmentor.services.ConnectivityChecker

/**
 * Connectivity that can be switched on and off by tests.
 */
class FakeConnectivityChecker(initiallyOnline: Boolean = true) : ConnectivityChecker {

    private val state = MutableStateFlow(initiallyOnline)

    override fun isOnline(): Boolean = state.value

    override val online: Flow<Boolean> = state.asStateFlow()

    fun setOnline(value: Boolean) {
        state.value = value
    }
}
