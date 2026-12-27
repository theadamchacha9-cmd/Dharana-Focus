package com.verdant.focus.domain.achievements

import com.verdant.focus.data.model.AchievementDef
import com.verdant.focus.data.model.AchievementPeriod
import com.verdant.focus.data.model.ProgressSummary

object AchievementEngine {

    val catalog: List<AchievementDef> = listOf(
        // Daily milestones
        AchievementDef("d_first", "First Step", "Complete your first focus session today.", AchievementPeriod.DAILY, 1),
        AchievementDef("d_30m", "Steady Start", "30 minutes of focused time today.", AchievementPeriod.DAILY, 30, rewardNote = "Unlocks Krishna Flute Calm"),
        AchievementDef("d_1h", "Focused Hour", "1 hour of focused time today.", AchievementPeriod.DAILY, 60),
        AchievementDef("d_2h", "Deep Flow", "2 hours of focused time today.", AchievementPeriod.DAILY, 120, rewardNote = "Unlocks Emerald Canopy Theme"),
        AchievementDef("d_3h", "Summit Day", "3 hours of focused time today.", AchievementPeriod.DAILY, 180),

        // Weekly milestones
        AchievementDef("w_5h", "Weekly Rhythm", "5 hours focused in the past 7 days.", AchievementPeriod.WEEKLY, 300),
        AchievementDef("w_10h", "Consistent Week", "10 hours focused in the past 7 days.", AchievementPeriod.WEEKLY, 600),
        AchievementDef("w_20h", "Dedicated Craft", "20 hours focused in the past 7 days.", AchievementPeriod.WEEKLY, 1200),
        AchievementDef("w_30h", "Remarkable Week", "30 hours focused in the past 7 days.", AchievementPeriod.WEEKLY, 1800),
        AchievementDef("w_40h", "Mastery Week", "40 hours focused in the past 7 days.", AchievementPeriod.WEEKLY, 2400),

        // Monthly milestones
        AchievementDef("m_10h", "Monthly Sprout", "10 hours focused this month.", AchievementPeriod.MONTHLY, 600),
        AchievementDef("m_25h", "Growing Canopy", "25 hours focused this month.", AchievementPeriod.MONTHLY, 1500),
        AchievementDef("m_50h", "Deep Roots", "50 hours focused this month.", AchievementPeriod.MONTHLY, 3000),
        AchievementDef("m_75h", "Evergreen Month", "75 hours focused this month.", AchievementPeriod.MONTHLY, 4500),
        AchievementDef("m_100h", "Century Focus", "100+ hours focused this month.", AchievementPeriod.MONTHLY, 6000),

        // Trophy room (cumulative lifetime focus & consistency)
        AchievementDef("t_bronze", "Bronze Focus Trophy", "Complete 2 total hours of mindful focus.", AchievementPeriod.TROPHY, 120, isTrophy = true),
        AchievementDef("t_silver", "Silver Focus Trophy", "Complete 10 total hours of mindful focus.", AchievementPeriod.TROPHY, 600, isTrophy = true),
        AchievementDef("t_gold", "Gold Focus Trophy", "Complete 25 total hours of mindful focus.", AchievementPeriod.TROPHY, 1500, isTrophy = true),
        AchievementDef("t_emerald", "Emerald Trophy", "Complete 50 total hours of mindful focus.", AchievementPeriod.TROPHY, 3000, isTrophy = true),
        AchievementDef("t_diamond", "Diamond Trophy", "Complete 100 total hours of mindful focus.", AchievementPeriod.TROPHY, 6000, isTrophy = true),
        AchievementDef("t_master", "Focus Master", "Complete 200 total hours of mindful focus.", AchievementPeriod.TROPHY, 12000, isTrophy = true),
        AchievementDef("t_grandmaster", "Grandmaster", "Complete 500 total hours of mindful focus.", AchievementPeriod.TROPHY, 30000, isTrophy = true),
        AchievementDef("t_consistency", "Consistency Champion", "Reach a gentle 7-day focus rhythm.", AchievementPeriod.TROPHY, 7, isTrophy = true)
    )

    fun evaluateNewUnlocks(
        summary: ProgressSummary,
        alreadyUnlockedIds: Set<String>
    ): List<AchievementDef> {
        return catalog.filter { def ->
            if (def.id in alreadyUnlockedIds) return@filter false
            when (def.id) {
                "d_first" -> summary.todaySessions >= 1
                "t_consistency" -> summary.currentStreakDays >= 7
                else -> when (def.period) {
                    AchievementPeriod.DAILY -> summary.todayMinutes >= def.targetMinutes
                    AchievementPeriod.WEEKLY -> summary.weeklyMinutes >= def.targetMinutes
                    AchievementPeriod.MONTHLY -> summary.monthlyMinutes >= def.targetMinutes
                    AchievementPeriod.TROPHY -> summary.totalMinutes >= def.targetMinutes
                }
            }
        }
    }

    fun getLevelTitle(totalMinutes: Int): String = when {
        totalMinutes >= 30000 -> "Grandmaster"
        totalMinutes >= 12000 -> "Focus Master"
        totalMinutes >= 6000 -> "Diamond"
        totalMinutes >= 3000 -> "Emerald"
        totalMinutes >= 1500 -> "Gold"
        totalMinutes >= 600 -> "Silver"
        totalMinutes >= 120 -> "Bronze"
        else -> "Seedling"
    }
}
