package com.example.tempo.notifications

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.tempo.MainActivity
import com.example.tempo.R
import com.example.tempo.domain.Section

/**
 * Builds and shows the two notification types (section 3.8). Tapping either opens the home screen
 * ([MainActivity]). Does nothing if notifications are disabled (covers both "permission not granted" on
 * API 33+ and the user turning notifications off for the app in system settings).
 */
class NotificationSender(private val context: Context) {
    private val manager = NotificationManagerCompat.from(context)

    fun sendWindowOpenNotification(sections: List<Section>) {
        if (sections.isEmpty() || !manager.areNotificationsEnabled()) return
        TempoNotificationChannels.ensureCreated(context)
        manager.notify(
            WINDOW_OPEN_NOTIFICATION_ID,
            buildNotification(
                channelId = TempoNotificationChannels.WINDOW_OPEN_CHANNEL_ID,
                title = context.getString(R.string.notification_window_open_title),
                text = windowOpenMessage(sections),
            ),
        )
    }

    fun sendClosingSoonNotification(sections: List<Section>) {
        if (sections.isEmpty() || !manager.areNotificationsEnabled()) return
        TempoNotificationChannels.ensureCreated(context)
        manager.notify(
            CLOSING_SOON_NOTIFICATION_ID,
            buildNotification(
                channelId = TempoNotificationChannels.CLOSING_SOON_CHANNEL_ID,
                title = context.getString(R.string.notification_closing_soon_title),
                text = closingSoonMessage(sections),
            ),
        )
    }

    /** Phase 7.2's custom reminder: always its own notification, never combined with the built-in warnings. */
    fun sendCustomClosingSoonNotification(section: Section) {
        if (!manager.areNotificationsEnabled()) return
        TempoNotificationChannels.ensureCreated(context)
        manager.notify(
            CUSTOM_CLOSING_SOON_NOTIFICATION_ID,
            buildNotification(
                channelId = TempoNotificationChannels.CLOSING_SOON_CHANNEL_ID,
                title = context.getString(R.string.notification_closing_soon_title),
                text = customClosingSoonMessage(section),
            ),
        )
    }

    private fun buildNotification(
        channelId: String,
        title: String,
        text: String,
    ): android.app.Notification {
        val contentIntent =
            PendingIntent.getActivity(
                context,
                0,
                Intent(context, MainActivity::class.java).setFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP,
                ),
                PendingIntent.FLAG_IMMUTABLE,
            )
        return NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(text)
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
            .build()
    }

    companion object {
        private const val WINDOW_OPEN_NOTIFICATION_ID = 1
        private const val CLOSING_SOON_NOTIFICATION_ID = 2
        private const val CUSTOM_CLOSING_SOON_NOTIFICATION_ID = 3
    }
}
