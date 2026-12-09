package network.flop.go.app.ui.guide

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import network.flop.go.app.ui.settings.SettingsStore
import network.flop.go.app.ui.theme.FLOPGoTheme

/** Farming guide + fair rules + anti-scam. */
class GuideActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val settings = SettingsStore(applicationContext)
        setContent {
            val themeMode by settings.themeFlow().collectAsStateWithLifecycle(initialValue = "system")
            val dark = when (themeMode) {
                "dark" -> true
                "light" -> false
                else -> isSystemInDarkTheme()
            }
            FLOPGoTheme(darkTheme = dark) {
                GuideScreen()
            }
        }
    }
}
