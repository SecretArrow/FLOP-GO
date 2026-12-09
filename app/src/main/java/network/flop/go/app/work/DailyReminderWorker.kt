package network.flop.go.app.work

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import network.flop.go.app.notify.Notifier
import network.flop.go.app.ui.settings.SettingsStore

/**
 * Checks whether the current hour matches the user's preferred reminder hour
 * (within a tolerance window) and posts the daily farming reminder.
 * Runs periodically every 6h; fires at most once per day (stores last-fired day).
 */
class DailyReminderWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val graph = (applicationContext as? network.flop.go.app.FlopApplication)?.graph
            ?: return Result.failure()
        val settings = SettingsStore(applicationContext)
        val hour = settings.reminderHourOnce()
        val today = java.time.LocalDate.now().toEpochDay()
        val firedToday = settings.lastReminderDay() == today
        val nowHour = java.time.LocalTime.now().hour
        val matched = nowHour in hour..(hour + 5) // tolerance: window of 6h coverage
        if (!firedToday && matched) {
            val streak = graph.repository.state.value.streak
            Notifier.notifyDailyReminder(applicationContext, streak)
            settings.setLastReminderDay(today)
        }
        return Result.success()
    }
}
