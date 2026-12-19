package com.example.cat.data.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.core.app.NotificationCompat
import com.example.cat.R

object NotificationHelper {
    const val CHANNEL_ID = "step_counter_channel"
    const val NOTIFICATION_ID = 1001

    fun createNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Шагомер",
                NotificationManager.IMPORTANCE_LOW // LOW = не показывает звук/вибрацию
            ).apply {
                description = "Фоновый подсчёт шагов"
                setShowBadge(false)
            }
            val manager = context.getSystemService(NotificationManager::class.java)
            manager?.createNotificationChannel(channel)
        }
    }

    fun buildNotification(context: Context, steps: Int): android.app.Notification {
        return NotificationCompat.Builder(context, CHANNEL_ID)
            .setContentTitle("🐾 Cat шагомер")
            .setContentText("Шаги сегодня: $steps")
            .setSmallIcon(R.drawable.ic_launcher_foreground) // или любой другой иконки
            .setOngoing(true) // нельзя смахнуть
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }
}