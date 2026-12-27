package com.verdant.focus.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.verdant.focus.data.model.TimerPhase
import com.verdant.focus.data.model.TimerSnapshot
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "verdant_prefs")

data class AppSettings(
    val dailyGoalMinutes: Int = 120,
    val weeklyGoalMinutes: Int = 600,
    val monthlyGoalMinutes: Int = 2400,
    val themeId: String = "forest_dark",
    val animationIntensity: Float = 1.0f, // 0f = minimal, 0.5f = calm, 1f = full
    val soundVolume: Float = 0.65f,
    val completionSoundEnabled: Boolean = true,
    val notificationsEnabled: Boolean = true,
    val notifyOnStart: Boolean = true,
    val notifyOnComplete: Boolean = true,
    val notifyBreakReminder: Boolean = true,
    val notifyAchievement: Boolean = true,
    val notifyDailyReminder: Boolean = false,
    val breakReminderEnabled: Boolean = true,
    val streakPaused: Boolean = false,
    val leaveFocusReminderEnabled: Boolean = true,
    val defaultFocusMinutes: Int = 25,
    val defaultBreakMinutes: Int = 5
)

class UserPreferences(private val context: Context) {

    private object Keys {
        val DAILY_GOAL = intPreferencesKey("daily_goal_minutes")
        val WEEKLY_GOAL = intPreferencesKey("weekly_goal_minutes")
        val MONTHLY_GOAL = intPreferencesKey("monthly_goal_minutes")
        val THEME_ID = stringPreferencesKey("theme_id")
        val ANIM_INTENSITY = floatPreferencesKey("anim_intensity")
        val SOUND_VOLUME = floatPreferencesKey("sound_volume")
        val COMPLETION_SOUND = booleanPreferencesKey("completion_sound")
        val NOTIFICATIONS = booleanPreferencesKey("notifications_enabled")
        val NOTIFY_START = booleanPreferencesKey("notify_start")
        val NOTIFY_COMPLETE = booleanPreferencesKey("notify_complete")
        val NOTIFY_BREAK = booleanPreferencesKey("notify_break")
        val NOTIFY_ACHIEVEMENT = booleanPreferencesKey("notify_achievement")
        val NOTIFY_DAILY = booleanPreferencesKey("notify_daily")
        val BREAK_REMINDER = booleanPreferencesKey("break_reminder_enabled")
        val STREAK_PAUSED = booleanPreferencesKey("streak_paused")
        val LEAVE_FOCUS_REMINDER = booleanPreferencesKey("leave_focus_reminder")
        val DEFAULT_FOCUS_MIN = intPreferencesKey("default_focus_min")
        val DEFAULT_BREAK_MIN = intPreferencesKey("default_break_min")

        // Timer persistence keys for drift-free recovery after kill/reboot
        val TIMER_PHASE = stringPreferencesKey("timer_phase")
        val TIMER_TOTAL_SEC = intPreferencesKey("timer_total_sec")
        val TIMER_REMAINING_SEC = intPreferencesKey("timer_remaining_sec")
        val TIMER_FOCUS_SEC = intPreferencesKey("timer_focus_sec")
        val TIMER_BREAK_SEC = intPreferencesKey("timer_break_sec")
        val TIMER_AUTO_BREAK = booleanPreferencesKey("timer_auto_break")
        val TIMER_END_EPOCH = longPreferencesKey("timer_end_epoch_ms")
        val TIMER_SESSION_ID = stringPreferencesKey("timer_session_id")
    }

    val settingsFlow: Flow<AppSettings> = context.dataStore.data.map { p ->
        AppSettings(
            dailyGoalMinutes = p[Keys.DAILY_GOAL] ?: 120,
            weeklyGoalMinutes = p[Keys.WEEKLY_GOAL] ?: 600,
            monthlyGoalMinutes = p[Keys.MONTHLY_GOAL] ?: 2400,
            themeId = p[Keys.THEME_ID] ?: "forest_dark",
            animationIntensity = p[Keys.ANIM_INTENSITY] ?: 1.0f,
            soundVolume = p[Keys.SOUND_VOLUME] ?: 0.65f,
            completionSoundEnabled = p[Keys.COMPLETION_SOUND] ?: true,
            notificationsEnabled = p[Keys.NOTIFICATIONS] ?: true,
            notifyOnStart = p[Keys.NOTIFY_START] ?: true,
            notifyOnComplete = p[Keys.NOTIFY_COMPLETE] ?: true,
            notifyBreakReminder = p[Keys.NOTIFY_BREAK] ?: true,
            notifyAchievement = p[Keys.NOTIFY_ACHIEVEMENT] ?: true,
            notifyDailyReminder = p[Keys.NOTIFY_DAILY] ?: false,
            breakReminderEnabled = p[Keys.BREAK_REMINDER] ?: true,
            streakPaused = p[Keys.STREAK_PAUSED] ?: false,
            leaveFocusReminderEnabled = p[Keys.LEAVE_FOCUS_REMINDER] ?: true,
            defaultFocusMinutes = p[Keys.DEFAULT_FOCUS_MIN] ?: 25,
            defaultBreakMinutes = p[Keys.DEFAULT_BREAK_MIN] ?: 5
        )
    }

    suspend fun getSettings(): AppSettings = settingsFlow.first()

    suspend fun updateDailyGoal(minutes: Int) = context.dataStore.edit {
        it[Keys.DAILY_GOAL] = minutes.coerceIn(10, 480)
    }

    suspend fun updateWeeklyGoal(minutes: Int) = context.dataStore.edit {
        it[Keys.WEEKLY_GOAL] = minutes.coerceIn(60, 3000)
    }

    suspend fun updateMonthlyGoal(minutes: Int) = context.dataStore.edit {
        it[Keys.MONTHLY_GOAL] = minutes.coerceIn(120, 12000)
    }

    suspend fun updateTheme(themeId: String) = context.dataStore.edit {
        it[Keys.THEME_ID] = themeId
    }

    suspend fun updateAnimationIntensity(value: Float) = context.dataStore.edit {
        it[Keys.ANIM_INTENSITY] = value.coerceIn(0f, 1f)
    }

    suspend fun updateSoundVolume(value: Float) = context.dataStore.edit {
        it[Keys.SOUND_VOLUME] = value.coerceIn(0f, 1f)
    }

    suspend fun updateToggle(key: String, value: Boolean) = context.dataStore.edit {
        when (key) {
            "completionSound" -> it[Keys.COMPLETION_SOUND] = value
            "notifications" -> it[Keys.NOTIFICATIONS] = value
            "notifyStart" -> it[Keys.NOTIFY_START] = value
            "notifyComplete" -> it[Keys.NOTIFY_COMPLETE] = value
            "notifyBreak" -> it[Keys.NOTIFY_BREAK] = value
            "notifyAchievement" -> it[Keys.NOTIFY_ACHIEVEMENT] = value
            "notifyDaily" -> it[Keys.NOTIFY_DAILY] = value
            "breakReminder" -> it[Keys.BREAK_REMINDER] = value
            "streakPaused" -> it[Keys.STREAK_PAUSED] = value
            "leaveFocusReminder" -> it[Keys.LEAVE_FOCUS_REMINDER] = value
        }
    }

    suspend fun updateIntervalDefaults(focusMin: Int, breakMin: Int) = context.dataStore.edit {
        it[Keys.DEFAULT_FOCUS_MIN] = focusMin.coerceIn(5, 300)
        it[Keys.DEFAULT_BREAK_MIN] = breakMin.coerceIn(1, 60)
    }

    suspend fun saveTimerSnapshot(snapshot: TimerSnapshot) = context.dataStore.edit {
        it[Keys.TIMER_PHASE] = snapshot.phase.name
        it[Keys.TIMER_TOTAL_SEC] = snapshot.totalDurationSec
        it[Keys.TIMER_REMAINING_SEC] = snapshot.remainingSec
        it[Keys.TIMER_FOCUS_SEC] = snapshot.focusDurationSec
        it[Keys.TIMER_BREAK_SEC] = snapshot.breakDurationSec
        it[Keys.TIMER_AUTO_BREAK] = snapshot.autoBreakEnabled
        it[Keys.TIMER_END_EPOCH] = snapshot.targetEndEpochMs
        it[Keys.TIMER_SESSION_ID] = snapshot.sessionId
    }

    suspend fun getTimerSnapshot(): TimerSnapshot {
        val p = context.dataStore.data.first()
        val phaseName = p[Keys.TIMER_PHASE] ?: TimerPhase.IDLE.name
        val phase = runCatching { TimerPhase.valueOf(phaseName) }.getOrDefault(TimerPhase.IDLE)
        return TimerSnapshot(
            phase = phase,
            totalDurationSec = p[Keys.TIMER_TOTAL_SEC] ?: (25 * 60),
            remainingSec = p[Keys.TIMER_REMAINING_SEC] ?: (25 * 60),
            focusDurationSec = p[Keys.TIMER_FOCUS_SEC] ?: (25 * 60),
            breakDurationSec = p[Keys.TIMER_BREAK_SEC] ?: (5 * 60),
            autoBreakEnabled = p[Keys.TIMER_AUTO_BREAK] ?: false,
            targetEndEpochMs = p[Keys.TIMER_END_EPOCH] ?: 0L,
            sessionId = p[Keys.TIMER_SESSION_ID] ?: ""
        )
    }

    suspend fun clearAllPreferences() = context.dataStore.edit { it.clear() }
}
