package network.flop.go.app.ui.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.launch
import network.flop.go.app.ui.settings.SettingsStore

/** Onboarding ViewModel: persists the onboarded flag. */
class OnboardingViewModel(private val settings: SettingsStore) : ViewModel() {

    fun completeOnboarding() {
        viewModelScope.launch {
            settings.setOnboarded(true)
        }
    }

    companion object {
        fun factory(settings: SettingsStore) = viewModelFactory {
            initializer { OnboardingViewModel(settings) }
        }
    }
}
