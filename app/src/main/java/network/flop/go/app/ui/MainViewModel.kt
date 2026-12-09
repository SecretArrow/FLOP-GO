package network.flop.go.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import network.flop.go.app.data.AppState
import network.flop.go.app.data.FaucetLimits
import network.flop.go.app.data.FlopRepository
import network.flop.go.app.data.FlopWallet
import network.flop.go.app.data.NetworkStats
import network.flop.go.app.data.UiState
import network.flop.go.app.data.VoucherSnapshot

/** Lean dashboard view state mapped from repository [AppState]. */
data class DashboardUiState(
    val wallet: FlopWallet? = null,
    val limits: UiState<FaucetLimits> = UiState.Loading,
    val vouchers: UiState<VoucherSnapshot> = UiState.Loading,
    val stats: UiState<NetworkStats> = UiState.Loading,
    val checklist: List<Pair<String, Boolean>> = emptyList(),
    val streak: Int = 0,
    val lastSyncAt: Long = 0
)

/**
 * Dashboard ViewModel: maps repository state to a lean UI state and exposes
 * refresh + checklist toggle actions.
 */
class MainViewModel(private val repository: FlopRepository) : ViewModel() {

    val uiState: StateFlow<DashboardUiState> = repository.state
        .map { s: AppState ->
            DashboardUiState(
                wallet = s.wallet,
                limits = s.limits,
                vouchers = s.vouchers,
                stats = s.stats,
                checklist = s.checklist,
                streak = s.streak,
                lastSyncAt = s.lastSyncAt
            )
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DashboardUiState())

    init {
        refresh()
    }

    /** Full refresh: local data first (fast), then network-backed snapshots. */
    fun refresh() {
        viewModelScope.launch {
            repository.refreshLocal()
            repository.refreshLimits()
            repository.refreshVouchers()
            repository.refreshStats()
        }
    }

    fun toggleTask(id: String, done: Boolean) {
        viewModelScope.launch {
            repository.setTaskDone(id, done)
        }
    }

    companion object {
        fun factory(repository: FlopRepository) = viewModelFactory {
            initializer { MainViewModel(repository) }
        }
    }
}
