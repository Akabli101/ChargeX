package com.akabli.chargex

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat

class ChargingReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val manager = context.getSystemService(NotificationManager::class.java)

        if (intent.action == Intent.ACTION_POWER_DISCONNECTED) {
            manager.cancel(42)
            return
        }
        if (intent.action != Intent.ACTION_POWER_CONNECTED) return

        val channelId = "chargex_charging"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            // HIGH importance allows a heads-up notification; Android decides whether
            // a full-screen launch is appropriate for the current device state.
            manager.createNotificationChannel(
                NotificationChannel(
                    channelId,
                    "Charging animation",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "ChargeX charging session alerts"
                    lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
                }
            )
        }

        val screen = Intent(context, ChargingActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        val pending = PendingIntent.getActivity(
            context,
            42,
            screen,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(android.R.drawable.ic_lock_idle_charging)
            .setContentTitle("ChargeX is ready ⚡")
            .setContentText("Your charging animation is waiting")
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setFullScreenIntent(pending, true)
            .setContentIntent(pending)
            .setAutoCancel(true)
            .setOngoing(false)
            .build()

        manager.notify(42, notification)
    }
}