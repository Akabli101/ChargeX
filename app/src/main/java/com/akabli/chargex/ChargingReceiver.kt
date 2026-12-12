package com.akabli.chargex

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat

class ChargingReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val manager = context.getSystemService(NotificationManager::class.java)
        if (intent.action == Intent.ACTION_POWER_DISCONNECTED) {
            manager.cancel(NOTIFICATION_ID)
            return
        }
        if (intent.action != Intent.ACTION_POWER_CONNECTED) return

        val prefs = context.getSharedPreferences("chargex", Context.MODE_PRIVATE)
        if (!prefs.getBoolean("automatic_detection", false)) return

        // Android 13+ can block notifications until the user grants notification access.
        if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) return

        val channelId = CHANNEL_ID
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.createNotificationChannel(
                NotificationChannel(
                    channelId,
                    "Charging animation",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "ChargeX charging session alerts"
                    lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                }
            )
        }

        val screen = Intent(context, ChargingActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        val pending = PendingIntent.getActivity(
            context,
            NOTIFICATION_ID,
            screen,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(android.R.drawable.ic_lock_idle_charging)
            .setContentTitle("ChargeX is ready ⚡")
            .setContentText("Your charging animation is waiting")
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setContentIntent(pending)
            .setAutoCancel(true)
            .setOngoing(false)

        // Android 14+ requires the user to grant special full-screen-intent access.
        // Without it, keep the normal notification tappable instead of silently failing.
        val canUseFullScreen = Build.VERSION.SDK_INT < 34 || manager.canUseFullScreenIntent()
        if (canUseFullScreen) {
            builder.setFullScreenIntent(pending, true)
        }

        manager.notify(NOTIFICATION_ID, builder.build())
    }

    companion object {
        private const val CHANNEL_ID = "chargex_charging"
        private const val NOTIFICATION_ID = 42
    }
}
