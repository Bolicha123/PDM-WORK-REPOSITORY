package pt.isel.pdm.droidmentor.screens.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import pt.isel.pdm.droidmentor.R
import pt.isel.pdm.droidmentor.domain.maskApiKey
import pt.isel.pdm.droidmentor.ui.common.DroidMentorTopBar
import pt.isel.pdm.droidmentor.ui.theme.DroidMentorTheme

const val CurrentKeyTag = "settings_current_key"
const val ApiKeyInputTag = "settings_api_key_input"
const val SaveKeyButtonTag = "settings_save_button"
const val RemoveKeyButtonTag = "settings_remove_button"

@Composable
fun SettingsScreen(
    state: SettingsUiState,
    onSaveApiKey: (String) -> Unit,
    onClearApiKey: () -> Unit,
    onNavigateBack: () -> Unit,
) {
    var input by rememberSaveable { mutableStateOf("") }
    var showKey by rememberSaveable { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val savedMessage = stringResource(R.string.settings_saved)
    val removedMessage = stringResource(R.string.settings_removed)

    Scaffold(
        topBar = {
            DroidMentorTopBar(
                title = stringResource(R.string.settings_title),
                onNavigateBack = onNavigateBack,
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        if (state.isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator()
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = stringResource(R.string.settings_current_key),
                            style = MaterialTheme.typography.labelLarge,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = state.apiKey?.takeIf { it.isNotBlank() }?.let(::maskApiKey)
                                ?: stringResource(R.string.settings_no_key),
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.testTag(CurrentKeyTag),
                        )
                    }
                }

                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    label = { Text(stringResource(R.string.settings_new_key)) },
                    singleLine = true,
                    visualTransformation = if (showKey) VisualTransformation.None
                    else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    trailingIcon = {
                        TextButton(onClick = { showKey = !showKey }) {
                            Text(
                                stringResource(
                                    if (showKey) R.string.settings_hide_key else R.string.settings_show_key,
                                ),
                            )
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag(ApiKeyInputTag),
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            onSaveApiKey(input)
                            input = ""
                            showKey = false
                            scope.launch { snackbarHostState.showSnackbar(savedMessage) }
                        },
                        enabled = input.isNotBlank(),
                        modifier = Modifier.testTag(SaveKeyButtonTag),
                    ) {
                        Text(stringResource(R.string.settings_save))
                    }
                    OutlinedButton(
                        onClick = {
                            onClearApiKey()
                            scope.launch { snackbarHostState.showSnackbar(removedMessage) }
                        },
                        enabled = state.hasKey,
                        modifier = Modifier.testTag(RemoveKeyButtonTag),
                    ) {
                        Text(stringResource(R.string.settings_remove))
                    }
                }

                Text(
                    text = stringResource(R.string.settings_info),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun SettingsScreenPreview() {
    DroidMentorTheme {
        SettingsScreen(
            state = SettingsUiState(isLoading = false, apiKey = "AIzaSyD1234567890abcd"),
            onSaveApiKey = {},
            onClearApiKey = {},
            onNavigateBack = {},
        )
    }
}
