package pt.isel.pdm.droidmentor.screens.about

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import pt.isel.pdm.droidmentor.ui.theme.DroidMentorTheme

class AboutActivity : ComponentActivity() {

    companion object {
        fun navigateTo(origin: Context) {
            origin.startActivity(Intent(origin, AboutActivity::class.java))
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val versionName = packageManager.getPackageInfo(packageName, 0).versionName.orEmpty()
        setContent {
            DroidMentorTheme {
                AboutScreen(
                    versionName = versionName,
                    onNavigateBack = { finish() },
                )
            }
        }
    }
}
