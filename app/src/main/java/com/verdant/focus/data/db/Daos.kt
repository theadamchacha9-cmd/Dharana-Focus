package com.verdant.focus.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface FocusSessionDao {
    // IGNORE prevents duplicate recording of the same sessionId
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertSession(session: FocusSessionEntity): Long

    @Query("SELECT * FROM focus_sessions ORDER BY endEpochMs DESC")
    fun observeAllSessions(): Flow<List<FocusSessionEntity>>

    @Query("SELECT * FROM focus_sessions WHERE completed = 1 ORDER BY endEpochMs DESC")
    suspend fun getAllCompletedSessions(): List<FocusSessionEntity>

    @Query("SELECT COALESCE(SUM(durationMinutes), 0) FROM focus_sessions WHERE dateKey = :dateKey AND completed = 1")
    fun observeMinutesForDate(dateKey: String): Flow<Int>

    @Query("SELECT COUNT(*) FROM focus_sessions WHERE dateKey = :dateKey AND completed = 1")
    fun observeSessionCountForDate(dateKey: String): Flow<Int>

    @Query("SELECT * FROM focus_sessions WHERE dateKey >= :startDateKey AND completed = 1")
    fun observeSessionsSince(startDateKey: String): Flow<List<FocusSessionEntity>>

    @Query("SELECT COALESCE(SUM(durationMinutes), 0) FROM focus_sessions WHERE monthKey = :monthKey AND completed = 1")
    fun observeMinutesForMonth(monthKey: String): Flow<Int>

    @Query("SELECT COALESCE(SUM(durationMinutes), 0) FROM focus_sessions WHERE completed = 1")
    fun observeTotalMinutes(): Flow<Int>

    @Query("DELETE FROM focus_sessions")
    suspend fun clearAll()
}

@Dao
interface AchievementDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun unlock(achievement: AchievementEntity): Long

    @Query("SELECT * FROM achievements ORDER BY unlockedAtEpochMs DESC")
    fun observeUnlocked(): Flow<List<AchievementEntity>>

    @Query("SELECT * FROM achievements")
    suspend fun getAllUnlocked(): List<AchievementEntity>

    @Query("DELETE FROM achievements")
    suspend fun clearAll()
}

@Dao
interface CustomRewardDao {
    @Query("SELECT * FROM custom_rewards ORDER BY id ASC")
    fun observeRewards(): Flow<List<CustomRewardEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(reward: CustomRewardEntity): Long

    @Delete
    suspend fun delete(reward: CustomRewardEntity)

    @Query("UPDATE custom_rewards SET isCompletedToday = :completed, lastCompletedDateKey = :dateKey WHERE id = :id")
    suspend fun setCompleted(id: Long, completed: Boolean, dateKey: String)

    @Query("DELETE FROM custom_rewards")
    suspend fun clearAll()
}

@Dao
interface ImportedAudioDao {
    @Query("SELECT * FROM imported_audio ORDER BY addedAtEpochMs DESC")
    fun observeAll(): Flow<List<ImportedAudioEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(audio: ImportedAudioEntity)

    @Delete
    suspend fun delete(audio: ImportedAudioEntity)

    @Query("DELETE FROM imported_audio")
    suspend fun clearAll()
}
