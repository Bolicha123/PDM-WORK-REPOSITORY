package pt.isel.pdm.droidmentor.screens.title

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import pt.isel.pdm.droidmentor.R
import pt.isel.pdm.droidmentor.ui.theme.DroidMentorTheme

const val ChatsButtonTag = "title_chats_button"
const val SettingsButtonTag = "title_settings_button"
const val AboutButtonTag = "title_about_button"

@Composable
fun TitleScreen(
    onChatsRequested: () -> Unit,
    onSettingsRequested: () -> Unit,
    onAboutRequested: () -> Unit,
) {
    Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 420.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.displaySmall,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = stringResource(R.string.title_tagline),
                    style = MaterialTheme.typography.titleMedium,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(32.dp))

                Button(
                    onClick = onChatsRequested,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag(ChatsButtonTag),
                ) {
                    ButtonContent(Icons.AutoMirrored.Filled.List, stringResource(R.string.title_chats))
                }
                OutlinedButton(
                    onClick = onSettingsRequested,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag(SettingsButtonTag),
                ) {
                    ButtonContent(Icons.Filled.Settings, stringResource(R.string.title_settings))
                }
                OutlinedButton(
                    onClick = onAboutRequested,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag(AboutButtonTag),
                ) {
                    ButtonContent(Icons.Filled.Info, stringResource(R.string.title_about))
                }
            }
        }
    }
}

@Composable
private fun ButtonContent(icon: ImageVector, text: String) {
    Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
    Spacer(modifier = Modifier.size(ButtonDefaults.IconSpacing))
    Text(text = text)
}

@Preview(showBackground = true)
@Composable
private fun TitleScreenPreview() {
    DroidMentorTheme {
        TitleScreen(onChatsRequested = {}, onSettingsRequested = {}, onAboutRequested = {})
    }
}
