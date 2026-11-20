package pt.isel.pdm.droidmentor.screens.about

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import pt.isel.pdm.droidmentor.R
import pt.isel.pdm.droidmentor.ui.common.DroidMentorTopBar
import pt.isel.pdm.droidmentor.ui.theme.DroidMentorTheme

const val AuthorsTag = "about_authors"

data class Author(val name: String, val number: String)

val Authors = listOf(
    Author(name = "Guilherme Dias", number = "52977"),
    Author(name = "Miguel Almeida", number = "52565"),
)

@Composable
fun AboutScreen(
    versionName: String,
    onNavigateBack: () -> Unit,
) {
    Scaffold(
        topBar = {
            DroidMentorTopBar(
                title = stringResource(R.string.about_title),
                onNavigateBack = onNavigateBack,
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Column {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = stringResource(R.string.about_version, versionName),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Text(
                text = stringResource(R.string.about_description),
                style = MaterialTheme.typography.bodyLarge,
            )

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag(AuthorsTag),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = stringResource(R.string.about_authors),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Authors.forEach { author ->
                        Text(
                            text = "${author.name} (${author.number})",
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun AboutScreenPreview() {
    DroidMentorTheme {
        AboutScreen(versionName = "1.0", onNavigateBack = {})
    }
}
