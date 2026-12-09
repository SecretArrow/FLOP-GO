package network.flop.go.app.ui

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import network.flop.go.app.FlopApplication
import network.flop.go.app.ui.claim.FaucetClaimActivity
import network.flop.go.app.ui.guide.GuideActivity
import network.flop.go.app.ui.onboarding.OnboardingScreen
import network.flop.go.app.ui.onboarding.OnboardingViewModel
import network.flop.go.app.ui.settings.SettingsActivity
import network.flop.go.app.ui.settings.SettingsStore
import network.flop.go.app.ui.theme.FLOPGoTheme
import network.flop.go.app.ui.voucher.VoucherActivity
import network.flop.go.app.ui.wallet.WalletActivity

/**
 * Launcher activity. Routes between onboarding (first run) and dashboard,
 * applying the persisted theme mode.
 */
class MainActivity : ComponentActivity() {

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
                Root(
                    settings = settings,
                    mainVm = viewModel(factory = MainViewModel.factory(repository)),
                    onboardingVm = viewModel(
                        factory = OnboardingViewModel.factory(settings)
                    ),
                    onOpenWallet = { startActivity(Intent(this, WalletActivity::class.java)) },
                    onOpenClaim = { startActivity(Intent(this, FaucetClaimActivity::class.java)) },
                    onOpenVoucher = { startActivity(Intent(this, VoucherActivity::class.java)) },
                    onOpenGuide = { startActivity(Intent(this, GuideActivity::class.java)) },
                    onOpenSettings = { startActivity(Intent(this, SettingsActivity::class.java)) }
                )
            }
        }
    }
}

@Composable
private fun Root(
    settings: SettingsStore,
    mainVm: MainViewModel,
    onboardingVm: OnboardingViewModel,
    onOpenWallet: () -> Unit,
    onOpenClaim: () -> Unit,
    onOpenVoucher: () -> Unit,
    onOpenGuide: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val onboarded by settings.onboardedFlow().collectAsStateWithLifecycle(initialValue = true)
    Crossfade(targetState = onboarded, label = "root") { done ->
        if (done) {
            DashboardScreen(
                viewModel = mainVm,
                onOpenWallet = onOpenWallet,
                onOpenClaim = onOpenClaim,
                onOpenVoucher = onOpenVoucher,
                onOpenGuide = onOpenGuide,
                onOpenSettings = onOpenSettings
            )
        } else {
            OnboardingScreen(viewModel = onboardingVm)
        }
    }
}
