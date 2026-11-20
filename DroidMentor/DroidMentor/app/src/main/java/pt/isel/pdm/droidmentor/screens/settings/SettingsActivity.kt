package pt.isel.pdm.droidmentor.screens.settings

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import pt.isel.pdm.droidmentor.dependencies
import pt.isel.pdm.droidmentor.ui.theme.DroidMentorTheme

class SettingsActivity : ComponentActivity() {

    companion object {
        fun navigateTo(origin: Context) {
            origin.startActivity(Intent(origin, SettingsActivity::class.java))
        }
    }

    private val viewModel by viewModels<SettingsViewModel> {
        SettingsViewModel.factory(dependencies.settingsRepository)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            DroidMentorTheme {
                val state by viewModel.state.collectAsStateWithLifecycle()
                SettingsScreen(
                    state = state,
                    onSaveApiKey = viewModel::saveApiKey,
                    onClearApiKey = viewModel::clearApiKey,
                    onNavigateBack = { finish() },
                )
            }
        }
    }
}
