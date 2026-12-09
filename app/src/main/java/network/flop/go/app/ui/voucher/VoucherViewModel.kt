package network.flop.go.app.ui.voucher

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import network.flop.go.app.data.FlopRepository
import network.flop.go.app.data.NetworkStats
import network.flop.go.app.data.UiState
import network.flop.go.app.data.VoucherSnapshot

/** Voucher screen state: snapshot + network stats. */
data class VoucherUiState(
    val snapshot: UiState<VoucherSnapshot> = UiState.Loading,
    val stats: UiState<NetworkStats> = UiState.Loading
)

class VoucherViewModel(private val repository: FlopRepository) : ViewModel() {

    private val _state = MutableStateFlow(VoucherUiState())
    val state: StateFlow<VoucherUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            repository.state.collect { s ->
                _state.value = VoucherUiState(snapshot = s.vouchers, stats = s.stats)
            }
        }
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            repository.refreshVouchers()
            repository.refreshStats()
        }
    }

    class Factory(private val repository: FlopRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(VoucherViewModel::class.java)) {
                return VoucherViewModel(repository) as T
            }
            throw IllegalArgumentException("Unknown ViewModel: ${modelClass.name}")
        }
    }
}
