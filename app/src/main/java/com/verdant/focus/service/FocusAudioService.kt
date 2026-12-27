package com.verdant.focus.service

import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.verdant.focus.R
import com.verdant.focus.VerdantApplication
import com.verdant.focus.domain.notifications.NotificationHelper

class FocusAudioService : Service() {

    companion object {
        const val ACTION_STOP_ALL = "com.verdant.focus.AUDIO_STOP_ALL"
        const val ACTION_TOGGLE_PAUSE = "com.verdant.focus.AUDIO_TOGGLE_PAUSE"
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val app = application as VerdantApplication
        when (intent?.action) {
            ACTION_STOP_ALL -> {
                app.audioMixer.stopAll()
                app.binauralEngine.stop()
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_TOGGLE_PAUSE -> {
                if (app.audioMixer.isMasterPaused.value) {
                    app.audioMixer.resumeAll()
                } else {
                    app.audioMixer.pauseAll()
                }
            }
        }

        val pauseIntent = Intent(this, FocusAudioService::class.java).apply { action = ACTION_TOGGLE_PAUSE }
        val stopIntent = Intent(this, FocusAudioService::class.java).apply { action = ACTION_STOP_ALL }
        val pausePi = PendingIntent.getService(this, 21, pauseIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val stopPi = PendingIntent.getService(this, 22, stopIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

        val paused = app.audioMixer.isMasterPaused.value
        val activeCount = app.audioMixer.activeTracks.value.size
        val binauralOn = app.binauralEngine.state.value.isPlaying
        val desc = buildString {
            if (activeCount > 0) append("$activeCount ambient layer${if (activeCount > 1) "s" else ""}")
            if (binauralOn) {
                if (isNotEmpty()) append(" + ")
                append("Binaural tone")
            }
            if (isEmpty()) append("Ambient audio ready")
        }

        val notification = NotificationCompat.Builder(this, NotificationHelper.CHANNEL_AUDIO)
            .setSmallIcon(R.drawable.ic_notification_leaf)
            .setContentTitle("VERDANT Soundscape")
            .setContentText(desc)
            .setContentIntent(NotificationHelper.buildOpenAppIntent(this))
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setColor(0xFF168A58.toInt())
            .addAction(0, if (paused) "Resume" else "Pause", pausePi)
            .addAction(0, "Stop", stopPi)
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NotificationHelper.ID_AUDIO_FOREGROUND,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
            )
        } else {
            startForeground(NotificationHelper.ID_AUDIO_FOREGROUND, notification)
        }

        return START_STICKY
    }
}
