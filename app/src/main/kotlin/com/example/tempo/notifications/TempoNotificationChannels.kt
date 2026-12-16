package com.example.tempo.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.core.content.getSystemService

/** One channel per notification type (section 3.8), so users can control them separately in system settings. */
object TempoNotificationChannels {
    const val WINDOW_OPEN_CHANNEL_ID = "workout_window_open"
    const val CLOSING_SOON_CHANNEL_ID = "window_closing_soon"

    fun ensureCreated(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService<NotificationManager>() ?: return
        manager.createNotificationChannel(
            NotificationChannel(
                WINDOW_OPEN_CHANNEL_ID,
                "Workout window open",
                NotificationManager.IMPORTANCE_DEFAULT,
            ),
        )
        manager.createNotificationChannel(
            NotificationChannel(
                CLOSING_SOON_CHANNEL_ID,
                "Window closing soon",
                NotificationManager.IMPORTANCE_DEFAULT,
            ),
        )
    }
}
