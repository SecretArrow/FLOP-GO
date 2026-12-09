package network.flop.go.app.work

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit

/** Schedules the app's periodic workers with unique names (no duplicate jobs). */
object SyncScheduler {

    const val WORK_SYNC = "flopgo_sync_6h"
    const val WORK_DAILY = "flopgo_daily_reminder"

    fun scheduleAll(context: Context) {
        val wm = WorkManager.getInstance(context)

        val sync = PeriodicWorkRequestBuilder<SyncWorker>(6, TimeUnit.HOURS)
            .setConstraints(
                Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .build()
            )
            .build()
        wm.enqueueUniquePeriodicWork(WORK_SYNC, ExistingPeriodicWorkPolicy.KEEP, sync)

        val daily = PeriodicWorkRequestBuilder<DailyReminderWorker>(6, TimeUnit.HOURS)
            .build() // worker itself checks hour-of-day match to avoid drift
        wm.enqueueUniquePeriodicWork(WORK_DAILY, ExistingPeriodicWorkPolicy.KEEP, daily)
    }
}
