package network.flop.go.app.ui.claim

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import network.flop.go.app.data.ClaimResult
import network.flop.go.app.data.FaucetLimits
import network.flop.go.app.data.FlopRepository
import network.flop.go.app.data.FlopWallet
import network.flop.go.app.data.UiState

/** Claim flow states. */
sealed interface ClaimUiState {
    data object Idle : ClaimUiState
    data object Processing : ClaimUiState
    data class Result(val outcome: ClaimResult) : ClaimUiState
}

/**
 * Faucet claim ViewModel: loads limits + wallet before claim, submits with a
 * nonce of current epoch seconds, and refreshes limits afterwards.
 */
class ClaimViewModel(private val repository: FlopRepository) : ViewModel() {

    private val _limits = MutableStateFlow<UiState<FaucetLimits>>(UiState.Loading)
    val limits: StateFlow<UiState<FaucetLimits>> = _limits.asStateFlow()

    private val _wallet = MutableStateFlow<FlopWallet?>(null)
    val wallet: StateFlow<FlopWallet?> = _wallet.asStateFlow()

    private val _claimState = MutableStateFlow<ClaimUiState>(ClaimUiState.Idle)
    val claimState: StateFlow<ClaimUiState> = _claimState.asStateFlow()

    init {
        refreshBeforeStart()
        viewModelScope.launch {
            repository.state.collect { s ->
                _wallet.value = s.wallet
                if (s.limits !is UiState.Loading) _limits.value = s.limits
            }
        }
    }

    /** Refresh limits + local wallet state when the screen opens. */
    fun refreshBeforeStart() {
        viewModelScope.launch {
            repository.refreshLocal()
            repository.refreshLimits()
        }
    }

    fun claim() {
        if (_claimState.value is ClaimUiState.Processing) return
        _claimState.value = ClaimUiState.Processing
        viewModelScope.launch {
            // nonce = current epoch seconds (decimal, <= 19 digits)
            val nonce = System.currentTimeMillis() / 1000
            val result = repository.claimFaucet(nonce)
            _claimState.value = ClaimUiState.Result(result)
        }
    }

    fun resetToIdle() {
        _claimState.value = ClaimUiState.Idle
    }

    class Factory(private val repository: FlopRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(ClaimViewModel::class.java)) {
                return ClaimViewModel(repository) as T
            }
            throw IllegalArgumentException("Unknown ViewModel: ${modelClass.name}")
        }
    }
}
