package network.flop.go.app.notify

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import network.flop.go.app.R
import network.flop.go.app.data.ClaimResult
import network.flop.go.app.ui.claim.FaucetClaimActivity
import network.flop.go.app.ui.MainActivity

/**
 * System notification helper. Channels: daily (DEFAULT), faucet (HIGH), voucher (DEFAULT).
 * POST_NOTIFICATIONS checked on 33+; silently no-ops when not granted (never crashes).
 * All PendingIntents are FLAG_IMMUTABLE (android/skills security guidance).
 */
object Notifier {

    const val CHANNEL_DAILY = "flopgo.daily"
    const val CHANNEL_FAUCET = "flopgo.faucet"
    const val CHANNEL_VOUCHER = "flopgo.voucher"

    fun ensureChannels(context: Context) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        fun channel(id: String, nameRes: Int, descRes: Int, importance: Int) =
            NotificationChannel(id, context.getString(nameRes), importance).apply {
                description = context.getString(descRes)
            }
        nm.createNotificationChannel(channel(CHANNEL_DAILY, R.string.channel_daily_name, R.string.channel_daily_desc, NotificationManager.IMPORTANCE_DEFAULT))
        nm.createNotificationChannel(channel(CHANNEL_FAUCET, R.string.channel_faucet_name, R.string.channel_faucet_desc, NotificationManager.IMPORTANCE_HIGH))
        nm.createNotificationChannel(channel(CHANNEL_VOUCHER, R.string.channel_voucher_name, R.string.channel_voucher_desc, NotificationManager.IMPORTANCE_DEFAULT))
    }

    fun canNotify(context: Context): Boolean =
        Build.VERSION.SDK_INT < 33 || ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    private fun immutablePending(context: Context, intent: Intent, requestCode: Int): PendingIntent =
        PendingIntent.getActivity(
            context, requestCode, intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

    /** Daily farming reminder (channel: daily). */
    fun notifyDailyReminder(context: Context, streak: Int) {
        if (!canNotify(context)) return
        ensureChannels(context)
        val text = if (streak > 0)
            "Jaga streak ${streak}-hari kamu: klaim faucet, belanja inference, cek voucher."
        else
            "Waktunya rutinitas farming FLOP: klaim faucet, belanja inference, cek voucher."
        val notification = NotificationCompat.Builder(context, CHANNEL_DAILY)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("Rutinitas FLOP GO")
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(immutablePending(context, Intent(context, MainActivity::class.java), 1001))
            .setAutoCancel(true)
            .build()
        notify(context, 1001, notification)
    }

    /** Faucet claim result (channel: faucet). */
    fun notifyClaimResult(context: Context, result: ClaimResult) {
        if (!canNotify(context)) return
        ensureChannels(context)
        val (title, text, id) = when (result) {
            is ClaimResult.Success -> Triple(
                "Klaim faucet berhasil",
                "Diterima ${result.amountFlop} test-FLOP. Tx: ${result.txHash.take(18)}…",
                1002
            )
            is ClaimResult.Pending -> Triple("Klaim diproses", result.reason, 1003)
            is ClaimResult.Error -> Triple("Klaim gagal", result.message, 1004)
        }
        val notification = NotificationCompat.Builder(context, CHANNEL_FAUCET)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(immutablePending(context, Intent(context, FaucetClaimActivity::class.java), id))
            .setAutoCancel(true)
            .build()
        notify(context, id, notification)
    }

    /** Voucher stream change (channel: voucher). */
    fun notifyVoucherChange(context: Context, instrument: String, delta: String) {
        if (!canNotify(context)) return
        ensureChannels(context)
        val notification = NotificationCompat.Builder(context, CHANNEL_VOUCHER)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("Voucher berubah")
            .setContentText("$instrument $delta — cek FLOPScan untuk detail.")
            .setContentIntent(immutablePending(context, Intent(context, MainActivity::class.java), 1005))
            .setAutoCancel(true)
            .build()
        notify(context, 1005, notification)
    }

    private fun notify(context: Context, id: Int, notification: android.app.Notification) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(id, notification)
    }
}
