package com.verdant.focus.data.model

import com.verdant.focus.R

enum class TimerPhase {
    IDLE,
    FOCUS,
    BREAK,
    PAUSED
}

enum class SoundCategory(val displayName: String) {
    AMBIENT("Natural & Ambient"),
    FLUTE("Flute & Instrumental"),
    NOISE("Noise Colors"),
    FREQUENCY("Frequency-Inspired"),
    IMPORTED("Imported Audio")
}

data class SoundTrack(
    val id: String,
    val title: String,
    val subtitle: String,
    val category: SoundCategory,
    val rawResId: Int? = null,
    val customUri: String? = null,
    val unlockMinutesRequired: Int = 0
)

object BuiltInSounds {
    val all: List<SoundTrack> = listOf(
        SoundTrack(
            id = "rain",
            title = "Rain Ambience",
            subtitle = "Soft steady rainfall",
            category = SoundCategory.AMBIENT,
            rawResId = R.raw.rain_ambience
        ),
        SoundTrack(
            id = "forest_wind",
            title = "Forest Breeze",
            subtitle = "Gentle wind through leaves",
            category = SoundCategory.AMBIENT,
            rawResId = R.raw.forest_wind
        ),
        SoundTrack(
            id = "ocean",
            title = "Ocean Waves",
            subtitle = "Slow rolling shoreline",
            category = SoundCategory.AMBIENT,
            rawResId = R.raw.ocean_waves
        ),
        SoundTrack(
            id = "fireplace",
            title = "Fireplace Warmth",
            subtitle = "Cozy hearth & soft crackle",
            category = SoundCategory.AMBIENT,
            rawResId = R.raw.fireplace_warmth
        ),
        SoundTrack(
            id = "indian_flute",
            title = "Peaceful Indian Flute",
            subtitle = "Original pentatonic bansuri loop",
            category = SoundCategory.FLUTE,
            rawResId = R.raw.indian_flute_meditation
        ),
        SoundTrack(
            id = "krishna_flute",
            title = "Krishna Flute Calm",
            subtitle = "Original warm bansuri with tonic drone",
            category = SoundCategory.FLUTE,
            rawResId = R.raw.krishna_flute_calm,
            unlockMinutesRequired = 30
        ),
        SoundTrack(
            id = "brown_noise",
            title = "Brown Noise",
            subtitle = "Low-frequency-weighted noise",
            category = SoundCategory.NOISE,
            rawResId = R.raw.brown_noise
        ),
        SoundTrack(
            id = "pink_noise",
            title = "Pink Noise",
            subtitle = "Balanced warm noise spectrum",
            category = SoundCategory.NOISE,
            rawResId = R.raw.pink_noise
        ),
        SoundTrack(
            id = "white_noise",
            title = "White Noise",
            subtitle = "Softened broadband masking",
            category = SoundCategory.NOISE,
            rawResId = R.raw.white_noise
        ),
        SoundTrack(
            id = "solfeggio_528",
            title = "528 Hz Inspired Pad",
            subtitle = "Optional calm harmonic drone (not a medical treatment)",
            category = SoundCategory.FREQUENCY,
            rawResId = R.raw.solfeggio_528
        )
    )
}

enum class BinauralBand(
    val label: String,
    val rangeDesc: String,
    val defaultBeatHz: Float,
    val defaultCarrierHz: Float
) {
    THETA("Theta", "4–8 Hz range (calm/wind-down audio)", 6f, 180f),
    ALPHA("Alpha", "8–12 Hz range (relaxed listening)", 10f, 200f),
    BETA("Beta", "13–30 Hz range (active tonal backdrop)", 18f, 220f)
}

enum class AchievementPeriod { DAILY, WEEKLY, MONTHLY, TROPHY }

data class AchievementDef(
    val id: String,
    val title: String,
    val description: String,
    val period: AchievementPeriod,
    val targetMinutes: Int,
    val isTrophy: Boolean = false,
    val rewardNote: String = ""
)

data class AppThemeOption(
    val id: String,
    val name: String,
    val description: String,
    val unlockMinutesRequired: Int = 0
)

object ThemeOptions {
    val all = listOf(
        AppThemeOption("forest_dark", "Deep Forest (Default)", "Calm dark forest green"),
        AppThemeOption("light_sage", "Morning Sage", "Crisp light white and green"),
        AppThemeOption("emerald_night", "Emerald Canopy", "Deeper emerald accent", unlockMinutesRequired = 120)
    )
}

data class DailyChartPoint(
    val label: String,
    val minutes: Int
)

data class ProgressSummary(
    val todayMinutes: Int = 0,
    val todaySessions: Int = 0,
    val weeklyMinutes: Int = 0,
    val weeklySessions: Int = 0,
    val monthlyMinutes: Int = 0,
    val monthlySessions: Int = 0,
    val totalMinutes: Int = 0,
    val currentStreakDays: Int = 0,
    val weeklyChart: List<DailyChartPoint> = emptyList()
)

data class AppUsageInfo(
    val packageName: String,
    val appName: String,
    val usageMinutes: Int
)

data class TimerSnapshot(
    val phase: TimerPhase = TimerPhase.IDLE,
    val totalDurationSec: Int = 25 * 60,
    val remainingSec: Int = 25 * 60,
    val focusDurationSec: Int = 25 * 60,
    val breakDurationSec: Int = 5 * 60,
    val autoBreakEnabled: Boolean = false,
    val targetEndEpochMs: Long = 0L,
    val sessionId: String = ""
)
