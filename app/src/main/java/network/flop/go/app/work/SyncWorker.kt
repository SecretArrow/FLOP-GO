package network.flop.go.app.work

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import network.flop.go.app.data.UiState
import network.flop.go.app.data.VoucherSnapshot
import network.flop.go.app.data.VoucherStream
import network.flop.go.app.notify.Notifier

/**
 * Periodic sync: refresh faucet limits + voucher snapshot + network stats.
 * Posts a voucher notification when the Agent stream total changes vs the previous snapshot.
 */
class SyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val graph = (applicationContext as? network.flop.go.app.FlopApplication)?.graph
            ?: return Result.failure()
        val before = (graph.repository.state.value.vouchers as? UiState.Success<VoucherSnapshot>)?.data
        graph.repository.refreshLimits()
        graph.repository.refreshVouchers()
        graph.repository.refreshStats()
        val after = (graph.repository.state.value.vouchers as? UiState.Success<VoucherSnapshot>)?.data
        if (before != null && after != null && before.agentVouchers != after.agentVouchers) {
            val b = before.agentVouchers.firstOrNull { it.instrument == "Agent" }
            val a = after.agentVouchers.firstOrNull { it.instrument == "Agent" }
            if (b != null && a != null && b.available != a.available) {
                Notifier.notifyVoucherChange(applicationContext, "Agent voucher", "tersedia ${a.available}")
            }
        }
        return Result.success()
    }
}
