package com.verdant.focus.data.repository

import android.content.Context
import com.google.gson.GsonBuilder
import com.verdant.focus.data.db.AchievementEntity
import com.verdant.focus.data.db.CustomRewardEntity
import com.verdant.focus.data.db.FocusSessionEntity
import com.verdant.focus.data.db.ImportedAudioEntity
import com.verdant.focus.data.db.VerdantDatabase
import com.verdant.focus.data.model.AchievementDef
import com.verdant.focus.data.model.DailyChartPoint
import com.verdant.focus.data.model.ProgressSummary
import com.verdant.focus.data.model.TimerSnapshot
import com.verdant.focus.data.preferences.AppSettings
import com.verdant.focus.data.preferences.UserPreferences
import com.verdant.focus.domain.achievements.AchievementEngine
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class FocusRepository(private val context: Context) {
    private val db = VerdantDatabase.getInstance(context)
    private val sessionDao = db.focusSessionDao()
    private val achievementDao = db.achievementDao()
    private val rewardDao = db.customRewardDao()
    private val importedAudioDao = db.importedAudioDao()
    val preferences = UserPreferences(context)

    private val dateFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    private val monthFmt = SimpleDateFormat("yyyy-MM", Locale.US)
    private val shortDayFmt = SimpleDateFormat("EEE", Locale.US)

    fun todayKey(): String = dateFmt.format(Date())
    fun currentMonthKey(): String = monthFmt.format(Date())

    val settingsFlow: Flow<AppSettings> = preferences.settingsFlow
    val allSessionsFlow: Flow<List<FocusSessionEntity>> = sessionDao.observeAllSessions()
    val unlockedAchievementsFlow: Flow<List<AchievementEntity>> = achievementDao.observeUnlocked()
    val rewardsFlow: Flow<List<CustomRewardEntity>> = rewardDao.observeRewards()
    val importedAudioFlow: Flow<List<ImportedAudioEntity>> = importedAudioDao.observeAll()

    val progressSummaryFlow: Flow<ProgressSummary> = combine(
        allSessionsFlow,
        preferences.settingsFlow
    ) { sessions, settings ->
        computeSummary(sessions, settings.streakPaused)
    }

    private fun computeSummary(sessions: List<FocusSessionEntity>, streakPaused: Boolean): ProgressSummary {
        val completed = sessions.filter { it.completed }
        val today = todayKey()
        val month = currentMonthKey()

        val todayList = completed.filter { it.dateKey == today }
        val todayMin = todayList.sumOf { it.durationMinutes }

        val cal = Calendar.getInstance()
        val last7Keys = mutableListOf<Pair<String, String>>()
        for (i in 6 downTo 0) {
            val c = cal.clone() as Calendar
            c.add(Calendar.DAY_OF_YEAR, -i)
            last7Keys.add(dateFmt.format(c.time) to shortDayFmt.format(c.time))
        }
        val keySet7 = last7Keys.map { it.first }.toSet()
        val weeklyList = completed.filter { it.dateKey in keySet7 }
        val weeklyMin = weeklyList.sumOf { it.durationMinutes }

        val chartPoints = last7Keys.map { (key, dayLabel) ->
            val mins = weeklyList.filter { it.dateKey == key }.sumOf { it.durationMinutes }
            DailyChartPoint(dayLabel, mins)
        }

        val monthlyList = completed.filter { it.monthKey == month }
        val monthlyMin = monthlyList.sumOf { it.durationMinutes }
        val totalMin = completed.sumOf { it.durationMinutes }

        val streak = if (streakPaused) {
            0
        } else {
            val activeDates = completed.map { it.dateKey }.toSet()
            var count = 0
            val c = Calendar.getInstance()
            // Allow today or yesterday as start so gentle rest doesn't falsely break mid-day
            if (dateFmt.format(c.time) !in activeDates) {
                c.add(Calendar.DAY_OF_YEAR, -1)
            }
            while (dateFmt.format(c.time) in activeDates) {
                count++
                c.add(Calendar.DAY_OF_YEAR, -1)
            }
            count
        }

        return ProgressSummary(
            todayMinutes = todayMin,
            todaySessions = todayList.size,
            weeklyMinutes = weeklyMin,
            weeklySessions = weeklyList.size,
            monthlyMinutes = monthlyMin,
            monthlySessions = monthlyList.size,
            totalMinutes = totalMin,
            currentStreakDays = streak,
            weeklyChart = chartPoints
        )
    }

    suspend fun recordCompletedSession(
        sessionId: String,
        startEpochMs: Long,
        endEpochMs: Long,
        durationSeconds: Int,
        label: String = "Focus Session"
    ): List<AchievementDef> {
        if (durationSeconds < 60) return emptyList()
        val mins = (durationSeconds / 60).coerceAtLeast(1)
        val endDate = Date(endEpochMs)
        val entity = FocusSessionEntity(
            sessionId = sessionId,
            startEpochMs = startEpochMs,
            endEpochMs = endEpochMs,
            durationMinutes = mins,
            durationSeconds = durationSeconds,
            completed = true,
            dateKey = dateFmt.format(endDate),
            monthKey = monthFmt.format(endDate),
            label = label
        )
        val insertedId = sessionDao.insertSession(entity)
        if (insertedId == -1L) {
            // Already recorded (duplicate protection)
            return emptyList()
        }

        // Check and unlock achievements
        val sessions = sessionDao.getAllCompletedSessions()
        val settings = preferences.getSettings()
        val summary = computeSummary(sessions, settings.streakPaused)
        val unlockedIds = achievementDao.getAllUnlocked().map { it.id }.toSet()
        val newUnlocks = AchievementEngine.evaluateNewUnlocks(summary, unlockedIds)

        val now = System.currentTimeMillis()
        val dateKey = todayKey()
        newUnlocks.forEach { def ->
            achievementDao.unlock(
                AchievementEntity(id = def.id, unlockedAtEpochMs = now, dateKey = dateKey)
            )
        }
        return newUnlocks
    }

    suspend fun ensureDefaultRewards() {
        val current = rewardDao.observeRewards().first()
        if (current.isEmpty()) {
            listOf(
                "30 minutes of favorite entertainment",
                "Listen to favorite music",
                "Take a relaxing tea or coffee break",
                "Enjoy a short walk outdoors",
                "Spend time on a hobby"
            ).forEach { rewardDao.insert(CustomRewardEntity(title = it)) }
        }
    }

    suspend fun addReward(title: String) {
        if (title.isNotBlank()) rewardDao.insert(CustomRewardEntity(title = title.trim()))
    }

    suspend fun deleteReward(reward: CustomRewardEntity) = rewardDao.delete(reward)

    suspend fun toggleReward(reward: CustomRewardEntity) {
        rewardDao.setCompleted(reward.id, !reward.isCompletedToday, todayKey())
    }

    suspend fun addImportedAudio(id: String, title: String, uriString: String) {
        importedAudioDao.insert(
            ImportedAudioEntity(
                id = id,
                title = title,
                uriString = uriString,
                addedAtEpochMs = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteImportedAudio(audio: ImportedAudioEntity) = importedAudioDao.delete(audio)

    suspend fun saveTimerSnapshot(snapshot: TimerSnapshot) = preferences.saveTimerSnapshot(snapshot)
    suspend fun getTimerSnapshot(): TimerSnapshot = preferences.getTimerSnapshot()

    suspend fun exportBackupJson(): String {
        val sessions = sessionDao.getAllCompletedSessions()
        val achievements = achievementDao.getAllUnlocked()
        val payload = mapOf(
            "app" to "VERDANT Focus & Wellbeing",
            "exportedAt" to todayKey(),
            "sessions" to sessions,
            "achievements" to achievements
        )
        return GsonBuilder().setPrettyPrinting().create().toJson(payload)
    }

    suspend fun clearAllData() {
        sessionDao.clearAll()
        achievementDao.clearAll()
        rewardDao.clearAll()
        importedAudioDao.clearAll()
        preferences.clearAllPreferences()
        ensureDefaultRewards()
    }
}
