package com.ammar.examfocus

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat

object Notifications {
    const val CH_TIMER = "focus_timer"
    const val CH_ALERTS = "focus_alerts"
    const val CH_CHECKIN = "checkins"

    const val ID_TIMER = 1001
    const val ID_DONE = 1002
    const val ID_NUDGE = 1003
    const val ID_CHECKIN = 1004

    const val EXTRA_ROUTE = "route"
    const val EXTRA_START_FOCUS = "start_focus"

    fun createChannels(context: Context) {
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        nm.createNotificationChannels(
            listOf(
                NotificationChannel(CH_TIMER, "Focus timer", NotificationManager.IMPORTANCE_LOW).apply {
                    description = "Shows the running study timer"
                    setShowBadge(false)
                },
                NotificationChannel(CH_ALERTS, "Session updates", NotificationManager.IMPORTANCE_DEFAULT).apply {
                    description = "Session finished, break over, and focus nudges"
                },
                NotificationChannel(CH_CHECKIN, "Gentle check-ins", NotificationManager.IMPORTANCE_DEFAULT).apply {
                    description = "Occasional, kind reminders during exam season"
                },
            )
        )
    }

    fun canPost(context: Context) = NotificationManagerCompat.from(context).areNotificationsEnabled()

    @SuppressLint("MissingPermission") // guarded by areNotificationsEnabled()
    fun show(context: Context, id: Int, notification: Notification) {
        if (!canPost(context)) return
        try {
            NotificationManagerCompat.from(context).notify(id, notification)
        } catch (_: SecurityException) {
        }
    }

    fun openApp(context: Context, route: String?, startFocus: Boolean = false, requestCode: Int = 0): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_ROUTE, route)
            putExtra(EXTRA_START_FOCUS, startFocus)
        }
        return PendingIntent.getActivity(
            context, requestCode, intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
    }

    fun simple(
        context: Context,
        channel: String,
        title: String,
        text: String,
        contentIntent: PendingIntent,
        action: NotificationCompat.Action? = null,
    ): Notification = NotificationCompat.Builder(context, channel)
        .setSmallIcon(R.drawable.ic_stat_focus)
        .setContentTitle(title)
        .setContentText(text)
        .setStyle(NotificationCompat.BigTextStyle().bigText(text))
        .setContentIntent(contentIntent)
        .setAutoCancel(true)
        .apply { if (action != null) addAction(action) }
        .build()

    fun nudge(context: Context, appLabel: String) {
        show(
            context, ID_NUDGE,
            simple(
                context, CH_ALERTS,
                "$appLabel can wait 🌱",
                "You're in a focus session. Tap to head back to your timer.",
                openApp(context, "focus", requestCode = 3)
            )
        )
    }
}
