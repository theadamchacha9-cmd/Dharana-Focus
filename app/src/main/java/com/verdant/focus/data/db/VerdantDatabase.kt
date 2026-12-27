package com.verdant.focus.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        FocusSessionEntity::class,
        AchievementEntity::class,
        CustomRewardEntity::class,
        ImportedAudioEntity::class
    ],
    version = 1,
    exportSchema = true
)
abstract class VerdantDatabase : RoomDatabase() {
    abstract fun focusSessionDao(): FocusSessionDao
    abstract fun achievementDao(): AchievementDao
    abstract fun customRewardDao(): CustomRewardDao
    abstract fun importedAudioDao(): ImportedAudioDao

    companion object {
        @Volatile
        private var INSTANCE: VerdantDatabase? = null

        fun getInstance(context: Context): VerdantDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    VerdantDatabase::class.java,
                    "verdant_focus.db"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
