package network.flop.go.app.ui.voucher

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import network.flop.go.app.FlopApplication
import network.flop.go.app.ui.settings.SettingsStore
import network.flop.go.app.ui.theme.FLOPGoTheme

/** Voucher snapshot screen (FLOPScan-backed). */
class VoucherActivity : ComponentActivity() {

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
                val vm: VoucherViewModel = viewModel(
                    factory = VoucherViewModel.Factory(repository)
                )
                VoucherScreen(vm)
            }
        }
    }
}
