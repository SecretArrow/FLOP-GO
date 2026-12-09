package network.flop.go.app.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import network.flop.go.app.data.FlopRepository

/** Chain verification outcome for the inline banner. */
sealed interface VerifyState {
    data object Idle : VerifyState
    data object Checking : VerifyState
    data object Ok : VerifyState
    data class Failed(val message: String) : VerifyState
}

class SettingsViewModel(
    private val settings: SettingsStore,
    private val repository: FlopRepository
) : ViewModel() {

    val theme: StateFlow<String> = settings.themeFlow()
        .stateIn(viewModelScope, SharingStarted.Eagerly, "system")

    val reminderHour: StateFlow<Int> = settings.reminderHourFlow()
        .stateIn(viewModelScope, SharingStarted.Eagerly, 9)

    val notifDaily: StateFlow<Boolean> = settings.notifDailyFlow()
        .stateIn(viewModelScope, SharingStarted.Eagerly, true)

    val notifFaucet: StateFlow<Boolean> = settings.notifFaucetFlow()
        .stateIn(viewModelScope, SharingStarted.Eagerly, true)

    val notifVoucher: StateFlow<Boolean> = settings.notifVoucherFlow()
        .stateIn(viewModelScope, SharingStarted.Eagerly, true)

    private val _verify = MutableStateFlow<VerifyState>(VerifyState.Idle)
    val verify: StateFlow<VerifyState> = _verify.asStateFlow()

    fun setTheme(theme: String) {
        viewModelScope.launch { settings.setTheme(theme) }
    }

    fun setReminderHour(hour: Int) {
        viewModelScope.launch { settings.setReminderHour(hour) }
    }

    fun setNotifDaily(on: Boolean) {
        viewModelScope.launch { settings.setNotifDaily(on) }
    }

    fun setNotifFaucet(on: Boolean) {
        viewModelScope.launch { settings.setNotifFaucet(on) }
    }

    fun setNotifVoucher(on: Boolean) {
        viewModelScope.launch { settings.setNotifVoucher(on) }
    }

    /** Runs the faucet genesis-hash verification. */
    fun testFaucetConnection() {
        if (_verify.value is VerifyState.Checking) return
        _verify.value = VerifyState.Checking
        viewModelScope.launch {
            try {
                val ok = repository.verifyChain()
                _verify.value = if (ok) VerifyState.Ok else VerifyState.Failed("Genesis hash tidak cocok")
            } catch (e: Exception) {
                _verify.value = VerifyState.Failed("Verifikasi gagal")
            }
        }
    }

    class Factory(
        private val settings: SettingsStore,
        private val repository: FlopRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(SettingsViewModel::class.java)) {
                return SettingsViewModel(settings, repository) as T
            }
            throw IllegalArgumentException("Unknown ViewModel: ${modelClass.name}")
        }
    }
}
