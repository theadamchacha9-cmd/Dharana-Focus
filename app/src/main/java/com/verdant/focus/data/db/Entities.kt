package com.verdant.focus.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "focus_sessions")
data class FocusSessionEntity(
    @PrimaryKey val sessionId: String,
    val startEpochMs: Long,
    val endEpochMs: Long,
    val durationMinutes: Int,
    val durationSeconds: Int,
    val completed: Boolean,
    val dateKey: String,     // YYYY-MM-DD local date
    val monthKey: String,    // YYYY-MM local month
    val label: String = "Focus Session"
)

@Entity(tableName = "achievements")
data class AchievementEntity(
    @PrimaryKey val id: String,
    val unlockedAtEpochMs: Long,
    val dateKey: String
)

@Entity(tableName = "custom_rewards")
data class CustomRewardEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val isCompletedToday: Boolean = false,
    val lastCompletedDateKey: String = ""
)

@Entity(tableName = "imported_audio")
data class ImportedAudioEntity(
    @PrimaryKey val id: String,
    val title: String,
    val uriString: String,
    val addedAtEpochMs: Long
)
