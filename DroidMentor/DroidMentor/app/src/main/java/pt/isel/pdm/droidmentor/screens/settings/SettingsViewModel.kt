package pt.isel.pdm.droidmentor.screens.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import pt.isel.pdm.droidmentor.services.SettingsRepository

data class SettingsUiState(
    val isLoading: Boolean = true,
    val apiKey: String? = null,
) {
    val hasKey: Boolean get() = !apiKey.isNullOrBlank()
}

class SettingsViewModel(
    private val settings: SettingsRepository,
) : ViewModel() {

    val state: StateFlow<SettingsUiState> = settings.apiKey
        .map { SettingsUiState(isLoading = false, apiKey = it) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, SettingsUiState())

    fun saveApiKey(key: String) {
        val trimmed = key.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch { settings.saveApiKey(trimmed) }
    }

    fun clearApiKey() {
        viewModelScope.launch { settings.clearApiKey() }
    }

    companion object {
        fun factory(settings: SettingsRepository): ViewModelProvider.Factory =
            viewModelFactory { initializer { SettingsViewModel(settings) } }
    }
}
