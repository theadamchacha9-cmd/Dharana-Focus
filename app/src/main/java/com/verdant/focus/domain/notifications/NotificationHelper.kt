package com.verdant.focus.domain.notifications

import android.Manifest
import android.app.Notification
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
import com.verdant.focus.MainActivity
import com.verdant.focus.R

object NotificationHelper {
    const val CHANNEL_TIMER = "verdant_timer_channel"
    const val CHANNEL_ALERTS = "verdant_alerts_channel"
    const val CHANNEL_AUDIO = "verdant_audio_channel"

    const val ID_TIMER_FOREGROUND = 1001
    const val ID_AUDIO_FOREGROUND = 1002
    const val ID_SESSION_COMPLETE = 2001
    const val ID_ACHIEVEMENT = 2002
    const val ID_LEAVE_REMINDER = 2003

    fun createChannels(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val timerChannel = NotificationChannel(
            CHANNEL_TIMER,
            "Active Focus Timer",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Shows your running focus countdown calmly"
            setShowBadge(false)
        }

        val audioChannel = NotificationChannel(
            CHANNEL_AUDIO,
            "Ambient Sound Playback",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Controls background focus audio and binaural beats"
            setShowBadge(false)
        }

        val alertsChannel = NotificationChannel(
            CHANNEL_ALERTS,
            "Session & Achievement Alerts",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Notifies when sessions finish, breaks start, or trophies unlock"
        }

        manager.createNotificationChannels(listOf(timerChannel, audioChannel, alertsChannel))
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun buildOpenAppIntent(context: Context): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun buildTimerNotification(
        context: Context,
        title: String,
        content: String,
        pauseOrResumeAction: NotificationCompat.Action? = null,
        stopAction: NotificationCompat.Action? = null
    ): Notification {
        val builder = NotificationCompat.Builder(context, CHANNEL_TIMER)
            .setSmallIcon(R.drawable.ic_notification_leaf)
            .setContentTitle(title)
            .setContentText(content)
            .setContentIntent(buildOpenAppIntent(context))
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setColor(0xFF168A58.toInt())

        pauseOrResumeAction?.let { builder.addAction(it) }
        stopAction?.let { builder.addAction(it) }
        return builder.build()
    }

    fun postAlert(context: Context, notificationId: Int, title: String, text: String) {
        if (!hasNotificationPermission(context)) return
        val notification = NotificationCompat.Builder(context, CHANNEL_ALERTS)
            .setSmallIcon(R.drawable.ic_notification_leaf)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(buildOpenAppIntent(context))
            .setAutoCancel(true)
            .setColor(0xFF168A58.toInt())
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
        }
    }
}
