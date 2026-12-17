package dev.nischal.datawatch.notify

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import dev.nischal.datawatch.MainActivity
import dev.nischal.datawatch.R
import dev.nischal.datawatch.core.Fmt
import dev.nischal.datawatch.data.Snapshot

object Notifications {
    const val CHANNEL_USAGE = "usage"
    const val CHANNEL_ALERTS = "alerts"
    const val ID_PERSISTENT = 1001

    fun ensureChannels(context: Context) {
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        val usage = NotificationChannel(
            CHANNEL_USAGE, "Ongoing usage", NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Silent status notification with today's usage and data remaining"
            setShowBadge(false)
        }
        val alerts = NotificationChannel(
            CHANNEL_ALERTS, "Data alerts", NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Alerts at 50%, 80% and 100% of your plan limit"
        }
        nm.createNotificationChannel(usage)
        nm.createNotificationChannel(alerts)
    }

    fun canPost(context: Context): Boolean =
        Build.VERSION.SDK_INT < 33 || ContextCompat.checkSelfPermission(
            context, Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED

    private fun contentIntent(context: Context): PendingIntent {
        val i = Intent(context, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        return PendingIntent.getActivity(
            context, 0, i, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    /** Silent, ongoing notification with today's usage, remaining data and a progress bar. */
    fun updatePersistent(context: Context, s: Snapshot) {
        if (!canPost(context)) return
        val pct = (s.fraction * 100f).toInt().coerceIn(0, 100)
        val text = "${Fmt.bytes(s.usedToday)} today · ${Fmt.bytes(s.remaining)} left · ${Fmt.bytes(s.budgetPerDay)}/day"
        val n = NotificationCompat.Builder(context, CHANNEL_USAGE)
            .setSmallIcon(R.drawable.ic_stat_data)
            .setContentTitle("${Fmt.bytes(s.remaining)} of ${Fmt.bytes(s.limit)} left")
            .setContentText(text)
            .setSubText(if (s.demo) "Demo data" else "Updated ${Fmt.time(s.updatedAt)}")
            .setProgress(100, pct, false)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setShowWhen(false)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(contentIntent(context))
            .build()
        runCatching { NotificationManagerCompat.from(context).notify(ID_PERSISTENT, n) }
    }

    fun cancelPersistent(context: Context) {
        runCatching { NotificationManagerCompat.from(context).cancel(ID_PERSISTENT) }
    }

    fun alert(context: Context, level: Int, message: String) {
        if (!canPost(context)) return
        val title = if (level >= 100) "Data limit reached" else "$level% of your data used"
        val n = NotificationCompat.Builder(context, CHANNEL_ALERTS)
            .setSmallIcon(R.drawable.ic_stat_data)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(contentIntent(context))
            .build()
        runCatching { NotificationManagerCompat.from(context).notify(2000 + level, n) }
    }
}
