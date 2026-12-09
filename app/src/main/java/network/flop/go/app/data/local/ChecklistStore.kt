package network.flop.go.app.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.time.LocalDate

/**
 * Daily checklist + streak storage. Tasks are keyed by epoch day so state survives
 * process death; streak = consecutive days (ending today or yesterday) with >= 4 tasks done.
 */
class ChecklistStore(private val context: Context) {

    private val Context.checklistDataStore by preferencesDataStore(name = "flopgo_checklist")

    private fun key(taskId: String, epochDay: Long) = booleanPreferencesKey("$epochDay|$taskId")
    private fun dayKey(epochDay: Long) = longPreferencesKey("done_count|$epochDay")
    private fun lastDoneKey() = stringPreferencesKey("last_done_day")

    companion object {
        const val STREAK_MIN_TASKS = 4
        val TASK_IDS = listOf("follow_x", "claim_faucet", "spend_inference", "check_voucher", "check_limits")
    }

    suspend fun loadTasks(epochDay: Long): List<Pair<String, Boolean>> = withContext(Dispatchers.IO) {
        val p = context.checklistDataStore.data.first()
        TASK_IDS.map { id -> id to (p[key(id, epochDay)] ?: false) }
    }

    suspend fun setTaskDone(taskId: String, done: Boolean, epochDay: Long) = withContext(Dispatchers.IO) {
        context.checklistDataStore.edit { p ->
            p[key(taskId, epochDay)] = done
            val current = TASK_IDS.count { id -> p[key(id, epochDay)] == true }
            p[dayKey(epochDay)] = current.toLong()
            if (current >= STREAK_MIN_TASKS) p[lastDoneKey()] = epochDay.toString()
            // prune task entries older than 8 days to keep storage bounded
            val cutoff = epochDay - 8
            // prune task keys older than cutoff (pattern "<day>|<taskId>")
            val staleTaskKeys = p.asMap().keys.filterIsInstance<androidx.datastore.preferences.core.Preferences.Key<String>>()
                .filter { k ->
                    val day = k.name.split("|").getOrNull(0)?.toLongOrNull()
                    day != null && day < cutoff && day > 0
                }
            staleTaskKeys.forEach { p.remove(it) }
            // (dayKey "done_count|<day>" uses a different type; pruned below)
            val staleCountKeys = p.asMap().keys.filterIsInstance<androidx.datastore.preferences.core.Preferences.Key<Long>>()
                .filter { k -> k.name.startsWith("done_count|") }
                .filter { k -> k.name.removePrefix("done_count|").toLongOrNull()?.let { it < cutoff } == true }
            staleCountKeys.forEach { p.remove(it) }
        }
    }

    suspend fun streak(): Int = withContext(Dispatchers.IO) {
        val p = context.checklistDataStore.data.first()
        val today = LocalDate.now().toEpochDay()
        val yesterday = today - 1
        // a day counts if >= STREAK_MIN_TASKS tasks done
        fun dayCount(epochDay: Long): Int =
            TASK_IDS.count { id -> p[key(id, epochDay)] == true }
        var streak = 0
        var day = if (dayCount(today) >= STREAK_MIN_TASKS) today else yesterday
        while (dayCount(day) >= STREAK_MIN_TASKS) {
            streak++
            day--
        }
        streak
    }

    suspend fun last7DaysCounts(): List<Pair<LocalDate, Int>> = withContext(Dispatchers.IO) {
        val p = context.checklistDataStore.data.first()
        val today = LocalDate.now()
        (6 downTo 0).map { d ->
            val day = today.minusDays(d.toLong()).toEpochDay()
            val count = TASK_IDS.count { id -> p[key(id, day)] == true }
            LocalDate.ofEpochDay(day) to count
        }
    }

    /** Emits today's tasks as a flow so the dashboard updates reactively. */
    fun tasksFlow(epochDay: Long): Flow<List<Pair<String, Boolean>>> =
        context.checklistDataStore.data.map { p ->
            TASK_IDS.map { id -> id to (p[key(id, epochDay)] ?: false) }
        }
}
