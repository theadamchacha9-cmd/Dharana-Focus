package com.verdant.focus.service

import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.verdant.focus.VerdantApplication
import com.verdant.focus.data.model.TimerPhase
import com.verdant.focus.domain.notifications.NotificationHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class FocusTimerService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var collectJob: Job? = null

    companion object {
        const val ACTION_PAUSE = "com.verdant.focus.ACTION_PAUSE"
        const val ACTION_RESUME = "com.verdant.focus.ACTION_RESUME"
        const val ACTION_STOP = "com.verdant.focus.ACTION_STOP"
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val app = application as VerdantApplication
        when (intent?.action) {
            ACTION_PAUSE -> {
                app.timerController.pause()
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_RESUME -> app.timerController.resume()
            ACTION_STOP -> {
                app.timerController.reset()
                stopSelf()
                return START_NOT_STICKY
            }
        }

        val initialNotif = NotificationHelper.buildTimerNotification(
            this,
            "VERDANT Focus",
            "Timer running..."
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NotificationHelper.ID_TIMER_FOREGROUND,
                initialNotif,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NotificationHelper.ID_TIMER_FOREGROUND, initialNotif)
        }

        collectJob?.cancel()
        collectJob = serviceScope.launch {
            app.timerController.snapshot.collectLatest { snap ->
                if (snap.phase == TimerPhase.IDLE) {
                    stopSelf()
                    return@collectLatest
                }
                val title = if (snap.phase == TimerPhase.BREAK) "Resting — Break Time" else "VERDANT — Focusing"
                val timeText = formatSeconds(snap.remainingSec)
                val pauseIntent = Intent(this@FocusTimerService, FocusTimerService::class.java).apply {
                    action = if (snap.phase == TimerPhase.PAUSED) ACTION_RESUME else ACTION_PAUSE
                }
                val stopIntent = Intent(this@FocusTimerService, FocusTimerService::class.java).apply {
                    action = ACTION_STOP
                }
                val pausePending = PendingIntent.getService(
                    this@FocusTimerService, 11, pauseIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                val stopPending = PendingIntent.getService(
                    this@FocusTimerService, 12, stopIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                val notif = NotificationHelper.buildTimerNotification(
                    this@FocusTimerService,
                    title,
                    "$timeText remaining",
                    NotificationCompat.Action(0, if (snap.phase == TimerPhase.PAUSED) "Resume" else "Pause", pausePending),
                    NotificationCompat.Action(0, "Stop", stopPending)
                )
                val nm = getSystemService(NOTIFICATION_SERVICE) as android.app.NotificationManager
                nm.notify(NotificationHelper.ID_TIMER_FOREGROUND, notif)
            }
        }

        return START_STICKY
    }

    override fun onDestroy() {
        collectJob?.cancel()
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun formatSeconds(totalSec: Int): String {
        val h = totalSec / 3600
        val m = (totalSec % 3600) / 60
        val s = totalSec % 60
        return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%02d:%02d".format(m, s)
    }
}
