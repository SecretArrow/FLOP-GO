package network.flop.go.app.ui.settings

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import network.flop.go.app.FlopApplication
import network.flop.go.app.ui.theme.FLOPGoTheme

/** App settings: theme, reminder hour, notification toggles, chain check, about. */
class SettingsActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val repository = (application as FlopApplication).graph.repository
        val settings = SettingsStore(applicationContext)
        setContent {
            val themeMode by settings.themeFlow().collectAsStateWithLifecycle(initialValue = "system")
            val dark = when (themeMode) {
                "dark" -> true
                "light" -> false
                else -> isSystemInDarkTheme()
            }
            FLOPGoTheme(darkTheme = dark) {
                val vm: SettingsViewModel = viewModel(
                    factory = SettingsViewModel.Factory(settings, repository)
                )
                SettingsScreen(vm)
            }
        }
    }
}
