package com.verdant.focus.domain.timer

import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import com.verdant.focus.data.model.AchievementDef
import com.verdant.focus.data.model.TimerPhase
import com.verdant.focus.data.model.TimerSnapshot
import com.verdant.focus.data.repository.FocusRepository
import com.verdant.focus.domain.audio.AmbientAudioMixer
import com.verdant.focus.domain.notifications.NotificationHelper
import com.verdant.focus.service.FocusTimerService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.UUID

sealed class TimerEvent {
    data class SessionCompleted(val minutes: Int, val newAchievements: List<AchievementDef>) : TimerEvent()
    data object BreakCompleted : TimerEvent()
}

class TimerController(
    private val context: Context,
    private val repository: FocusRepository,
    private val audioMixer: AmbientAudioMixer,
    private val scope: CoroutineScope
) {
    private val _snapshot = MutableStateFlow(TimerSnapshot())
    val snapshot: StateFlow<TimerSnapshot> = _snapshot.asStateFlow()

    private val _events = MutableSharedFlow<TimerEvent>(extraBufferCapacity = 4)
    val events: SharedFlow<TimerEvent> = _events.asSharedFlow()

    private var tickJob: Job? = null
    private var pausedFromPhase: TimerPhase = TimerPhase.FOCUS

    suspend fun restoreState() {
        val saved = repository.getTimerSnapshot()
        if (saved.phase == TimerPhase.FOCUS || saved.phase == TimerPhase.BREAK) {
            val now = System.currentTimeMillis()
            val rem = ((saved.targetEndEpochMs - now) / 1000L).toInt()
            if (rem > 0) {
                _snapshot.value = saved.copy(remainingSec = rem)
                startTickLoop()
                startServiceIfAllowed()
            } else {
                // Timer expired while app was closed / phone restarted
                _snapshot.value = saved.copy(remainingSec = 0)
                handleCompletion(saved)
            }
        } else {
            _snapshot.value = saved
        }
    }

    fun selectDuration(focusMinutes: Int, breakMinutes: Int = _snapshot.value.breakDurationSec / 60) {
        if (_snapshot.value.phase != TimerPhase.IDLE) return
        val focusSec = (focusMinutes.coerceIn(5, 300)) * 60
        val breakSec = (breakMinutes.coerceIn(1, 60)) * 60
        val updated = _snapshot.value.copy(
            totalDurationSec = focusSec,
            remainingSec = focusSec,
            focusDurationSec = focusSec,
            breakDurationSec = breakSec
        )
        _snapshot.value = updated
        persist(updated)
    }

    fun setAutoBreak(enabled: Boolean) {
        val updated = _snapshot.value.copy(autoBreakEnabled = enabled)
        _snapshot.value = updated
        persist(updated)
    }

    fun startFocus() {
        val cur = _snapshot.value
        val now = System.currentTimeMillis()
        val durationSec = cur.focusDurationSec.coerceAtLeast(60)
        val sessionId = UUID.randomUUID().toString()
        val updated = cur.copy(
            phase = TimerPhase.FOCUS,
            totalDurationSec = durationSec,
            remainingSec = durationSec,
            targetEndEpochMs = now + durationSec * 1000L,
            sessionId = sessionId
        )
        pausedFromPhase = TimerPhase.FOCUS
        _snapshot.value = updated
        persist(updated)
        startTickLoop()
        startServiceIfAllowed()

        scope.launch(Dispatchers.IO) {
            val s = repository.preferences.getSettings()
            if (s.notificationsEnabled && s.notifyOnStart) {
                NotificationHelper.postAlert(
                    context,
                    NotificationHelper.ID_TIMER_FOREGROUND,
                    "Focus session started",
                    "Staying present for ${durationSec / 60} minutes."
                )
            }
        }
    }

    fun startBreak() {
        val cur = _snapshot.value
        val now = System.currentTimeMillis()
        val durationSec = cur.breakDurationSec.coerceAtLeast(60)
        val updated = cur.copy(
            phase = TimerPhase.BREAK,
            totalDurationSec = durationSec,
            remainingSec = durationSec,
            targetEndEpochMs = now + durationSec * 1000L,
            sessionId = "break_${UUID.randomUUID()}"
        )
        pausedFromPhase = TimerPhase.BREAK
        _snapshot.value = updated
        persist(updated)
        startTickLoop()
        startServiceIfAllowed()
    }

    fun pause() {
        val cur = _snapshot.value
        if (cur.phase != TimerPhase.FOCUS && cur.phase != TimerPhase.BREAK) return
        pausedFromPhase = cur.phase
        val rem = ((cur.targetEndEpochMs - System.currentTimeMillis()) / 1000L).toInt().coerceAtLeast(0)
        tickJob?.cancel()
        val updated = cur.copy(phase = TimerPhase.PAUSED, remainingSec = rem)
        _snapshot.value = updated
        persist(updated)
        stopService()
    }

    fun resume() {
        val cur = _snapshot.value
        if (cur.phase != TimerPhase.PAUSED) return
        val now = System.currentTimeMillis()
        val rem = cur.remainingSec.coerceAtLeast(1)
        val updated = cur.copy(
            phase = pausedFromPhase,
            targetEndEpochMs = now + rem * 1000L
        )
        _snapshot.value = updated
        persist(updated)
        startTickLoop()
        startServiceIfAllowed()
    }

    fun reset() {
        tickJob?.cancel()
        val cur = _snapshot.value
        val updated = cur.copy(
            phase = TimerPhase.IDLE,
            totalDurationSec = cur.focusDurationSec,
            remainingSec = cur.focusDurationSec,
            targetEndEpochMs = 0L,
            sessionId = ""
        )
        _snapshot.value = updated
        persist(updated)
        stopService()
    }

    private fun startTickLoop() {
        tickJob?.cancel()
        tickJob = scope.launch {
            while (true) {
                val cur = _snapshot.value
                if (cur.phase != TimerPhase.FOCUS && cur.phase != TimerPhase.BREAK) break
                val rem = ((cur.targetEndEpochMs - System.currentTimeMillis()) / 1000L).toInt()
                if (rem <= 0) {
                    _snapshot.value = cur.copy(remainingSec = 0)
                    handleCompletion(cur)
                    break
                } else {
                    if (rem != cur.remainingSec) {
                        _snapshot.value = cur.copy(remainingSec = rem)
                    }
                    delay(250L)
                }
            }
        }
    }

    private suspend fun handleCompletion(completed: TimerSnapshot) {
        tickJob?.cancel()
        stopService()

        val settings = repository.preferences.getSettings()
        if (settings.completionSoundEnabled) {
            audioMixer.playCompletionChime()
        }

        if (completed.phase == TimerPhase.FOCUS) {
            val endEpoch = completed.targetEndEpochMs.takeIf { it > 0L } ?: System.currentTimeMillis()
            val startEpoch = endEpoch - completed.focusDurationSec * 1000L
            val newAchievements = repository.recordCompletedSession(
                sessionId = completed.sessionId.ifBlank { UUID.randomUUID().toString() },
                startEpochMs = startEpoch,
                endEpochMs = endEpoch,
                durationSeconds = completed.focusDurationSec
            )

            if (settings.notificationsEnabled && settings.notifyOnComplete) {
                val mins = completed.focusDurationSec / 60
                NotificationHelper.postAlert(
                    context,
                    NotificationHelper.ID_SESSION_COMPLETE,
                    "Focus session complete",
                    "Great job completing $mins minutes. Take a gentle rest."
                )
            }
            if (settings.notificationsEnabled && settings.notifyAchievement && newAchievements.isNotEmpty()) {
                val titles = newAchievements.joinToString(", ") { it.title }
                NotificationHelper.postAlert(
                    context,
                    NotificationHelper.ID_ACHIEVEMENT,
                    "New Achievement Unlocked!",
                    titles
                )
            }

            _events.emit(TimerEvent.SessionCompleted(completed.focusDurationSec / 60, newAchievements))

            if (completed.autoBreakEnabled) {
                startBreak()
            } else {
                val resetState = completed.copy(
                    phase = TimerPhase.IDLE,
                    totalDurationSec = completed.focusDurationSec,
                    remainingSec = completed.focusDurationSec,
                    targetEndEpochMs = 0L,
                    sessionId = ""
                )
                _snapshot.value = resetState
                persist(resetState)
            }
        } else {
            if (settings.notificationsEnabled && settings.notifyBreakReminder) {
                NotificationHelper.postAlert(
                    context,
                    NotificationHelper.ID_SESSION_COMPLETE,
                    "Break complete",
                    "Ready whenever you want to focus again."
                )
            }
            _events.emit(TimerEvent.BreakCompleted)
            val resetState = completed.copy(
                phase = TimerPhase.IDLE,
                totalDurationSec = completed.focusDurationSec,
                remainingSec = completed.focusDurationSec,
                targetEndEpochMs = 0L,
                sessionId = ""
            )
            _snapshot.value = resetState
            persist(resetState)
        }
    }

    private fun persist(snapshot: TimerSnapshot) {
        scope.launch(Dispatchers.IO) {
            repository.saveTimerSnapshot(snapshot)
        }
    }

    private fun startServiceIfAllowed() {
        runCatching {
            val intent = Intent(context, FocusTimerService::class.java)
            ContextCompat.startForegroundService(context, intent)
        }
    }

    private fun stopService() {
        runCatching {
            context.stopService(Intent(context, FocusTimerService::class.java))
        }
    }
}
