package network.flop.go.app.ui.settings

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

/** App settings (theme, reminder hour, notification toggles, onboarding flag). */
private val Context.settingsDataStore by preferencesDataStore(name = "flopgo_settings")

class SettingsStore(private val context: Context) {

    private object Keys {
        val THEME = stringPreferencesKey("theme")            // "system" | "dark" | "light"
        val REMINDER_HOUR = intPreferencesKey("reminder_hour")
        val NOTIF_DAILY = intPreferencesKey("notif_daily")   // 0/1
        val NOTIF_FAUCET = intPreferencesKey("notif_faucet")
        val NOTIF_VOUCHER = intPreferencesKey("notif_voucher")
        val ONBOARDED = intPreferencesKey("onboarded")
        val LAST_REMINDER_DAY = longPreferencesKey("last_reminder_day")
    }

    // ---- flows ----
    fun themeFlow(): Flow<String> = context.settingsDataStore.data.map { it[Keys.THEME] ?: "system" }
    fun reminderHourFlow(): Flow<Int> = context.settingsDataStore.data.map { it[Keys.REMINDER_HOUR] ?: 9 }
    fun notifDailyFlow(): Flow<Boolean> = context.settingsDataStore.data.map { (it[Keys.NOTIF_DAILY] ?: 1) == 1 }
    fun notifFaucetFlow(): Flow<Boolean> = context.settingsDataStore.data.map { (it[Keys.NOTIF_FAUCET] ?: 1) == 1 }
    fun notifVoucherFlow(): Flow<Boolean> = context.settingsDataStore.data.map { (it[Keys.NOTIF_VOUCHER] ?: 1) == 1 }
    fun onboardedFlow(): Flow<Boolean> = context.settingsDataStore.data.map { (it[Keys.ONBOARDED] ?: 0) == 1 }

    // ---- one-shot reads (workers) ----
    suspend fun reminderHourOnce(): Int = withContext(Dispatchers.IO) { reminderHourFlow().first() }

    suspend fun lastReminderDay(): Long = withContext(Dispatchers.IO) {
        context.settingsDataStore.data.first()[Keys.LAST_REMINDER_DAY] ?: 0L
    }

    suspend fun setLastReminderDay(epochDay: Long) = withContext(Dispatchers.IO) {
        context.settingsDataStore.edit { it[Keys.LAST_REMINDER_DAY] = epochDay }
    }

    // ---- writes ----
    suspend fun setTheme(theme: String) = withContext(Dispatchers.IO) {
        context.settingsDataStore.edit { it[Keys.THEME] = theme }
    }

    suspend fun setReminderHour(hour: Int) = withContext(Dispatchers.IO) {
        context.settingsDataStore.edit { it[Keys.REMINDER_HOUR] = hour.coerceIn(1, 23) }
    }

    suspend fun setNotifDaily(on: Boolean) = withContext(Dispatchers.IO) {
        context.settingsDataStore.edit { it[Keys.NOTIF_DAILY] = if (on) 1 else 0 }
    }

    suspend fun setNotifFaucet(on: Boolean) = withContext(Dispatchers.IO) {
        context.settingsDataStore.edit { it[Keys.NOTIF_FAUCET] = if (on) 1 else 0 }
    }

    suspend fun setNotifVoucher(on: Boolean) = withContext(Dispatchers.IO) {
        context.settingsDataStore.edit { it[Keys.NOTIF_VOUCHER] = if (on) 1 else 0 }
    }

    suspend fun setOnboarded(done: Boolean) = withContext(Dispatchers.IO) {
        context.settingsDataStore.edit { it[Keys.ONBOARDED] = if (done) 1 else 0 }
    }
}
