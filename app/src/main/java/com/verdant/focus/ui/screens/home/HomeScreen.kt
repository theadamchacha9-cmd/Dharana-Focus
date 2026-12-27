package com.verdant.focus.ui.screens.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.verdant.focus.data.model.ProgressSummary
import com.verdant.focus.data.model.TimerPhase
import com.verdant.focus.data.model.TimerSnapshot
import com.verdant.focus.data.preferences.AppSettings
import com.verdant.focus.domain.achievements.AchievementEngine
import com.verdant.focus.ui.components.CircularFocusTimer
import com.verdant.focus.ui.components.SpringBounceButton
import com.verdant.focus.ui.components.VerdantCard
import com.verdant.focus.ui.components.formatMinutesReadable
import com.verdant.focus.ui.theme.DeepForestGreen
import com.verdant.focus.ui.theme.EmeraldGreen
import com.verdant.focus.ui.theme.SoftGreen
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private val presetMinutes = listOf(5, 10, 15, 20, 25, 30, 45, 50, 60, 90, 120, 180, 240, 300)

@Composable
fun HomeScreen(
    snapshot: TimerSnapshot,
    summary: ProgressSummary,
    settings: AppSettings,
    activeAudioCount: Int,
    onSelectDuration: (focusMin: Int, breakMin: Int) -> Unit,
    onToggleAutoBreak: (Boolean) -> Unit,
    onStart: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onReset: () -> Unit,
    onOpenSounds: () -> Unit
) {
    var showCustomDialog by remember { mutableStateOf(false) }
    var showIntervalDialog by remember { mutableStateOf(false) }

    val greeting = remember {
        when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
            in 4..11 -> "Good morning"
            in 12..16 -> "Good afternoon"
            else -> "Good evening"
        }
    }
    val todayLabel = remember {
        SimpleDateFormat("EEEE, d MMM", Locale.getDefault()).format(Date())
    }
    val levelTitle = AchievementEngine.getLevelTitle(summary.totalMinutes)
    val dailyRatio = (summary.todayMinutes.toFloat() / settings.dailyGoalMinutes.coerceAtLeast(1).toFloat())
        .coerceIn(0f, 1f)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        DeepForestGreen.copy(alpha = 0.25f),
                        MaterialTheme.colorScheme.background
                    )
                )
            )
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Top header: logo, name, greeting, daily progress indicator
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(EmeraldGreen.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Eco,
                        contentDescription = "VERDANT Logo",
                        tint = SoftGreen,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "VERDANT",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "$greeting · $todayLabel",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Text(
                    text = "${(dailyRatio * 100).toInt()}%",
                    style = MaterialTheme.typography.labelMedium,
                    color = SoftGreen,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Duration chips when idle
        if (snapshot.phase == TimerPhase.IDLE) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                presetMinutes.forEach { mins ->
                    val label = if (mins >= 60 && mins % 60 == 0) "${mins / 60}h" else "${mins}m"
                    val selected = (snapshot.focusDurationSec / 60) == mins
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectDuration(mins, snapshot.breakDurationSec / 60) },
                        label = { Text(label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = EmeraldGreen,
                            selectedLabelColor = Color.White
                        )
                    )
                }
                FilterChip(
                    selected = false,
                    onClick = { showCustomDialog = true },
                    label = { Text("Custom") }
                )
                FilterChip(
                    selected = false,
                    onClick = { showIntervalDialog = true },
                    label = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Tune, null, Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Intervals")
                        }
                    }
                )
            }
        } else {
            Spacer(modifier = Modifier.height(36.dp))
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Central animated circular focus timer
        CircularFocusTimer(
            remainingSec = snapshot.remainingSec,
            totalSec = snapshot.totalDurationSec,
            phase = snapshot.phase,
            animationIntensity = settings.animationIntensity
        )

        Spacer(modifier = Modifier.height(22.dp))

        // Control buttons
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (snapshot.phase != TimerPhase.IDLE) {
                IconButton(
                    onClick = onReset,
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Reset Timer",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            when (snapshot.phase) {
                TimerPhase.IDLE -> SpringBounceButton(
                    onClick = onStart,
                    modifier = Modifier.width(176.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Start Focus", fontWeight = FontWeight.SemiBold)
                    }
                }
                TimerPhase.FOCUS, TimerPhase.BREAK -> SpringBounceButton(
                    onClick = onPause,
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.width(176.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Pause, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Pause", fontWeight = FontWeight.SemiBold)
                    }
                }
                TimerPhase.PAUSED -> SpringBounceButton(
                    onClick = onResume,
                    modifier = Modifier.width(176.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Resume", fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            // Sound shortcut
            IconButton(
                onClick = onOpenSounds,
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(
                        if (activeAudioCount > 0) EmeraldGreen.copy(alpha = 0.28f)
                        else MaterialTheme.colorScheme.surfaceVariant
                    )
            ) {
                Icon(
                    imageVector = Icons.Rounded.GraphicEq,
                    contentDescription = "Focus Sounds",
                    tint = if (activeAudioCount > 0) SoftGreen else MaterialTheme.colorScheme.onSurface
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = if (activeAudioCount > 0) "$activeAudioCount ambient sound${if (activeAudioCount > 1) "s" else ""} playing"
            else "Tap the sound icon for calm ambient audio",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.clickable { onOpenSounds() }
        )

        Spacer(modifier = Modifier.height(22.dp))

        // Daily summary card
        VerdantCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Today's Focus",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = formatMinutesReadable(summary.todayMinutes),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "Level",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = levelTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = SoftGreen
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            LinearProgressIndicator(
                progress = { dailyRatio },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(8.dp)),
                color = EmeraldGreen,
                trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Goal: ${formatMinutesReadable(settings.dailyGoalMinutes)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "${summary.todaySessions} session${if (summary.todaySessions == 1) "" else "s"} completed",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Optional Break Rhythm reminder row
        VerdantCard(elevation = 2.dp) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Gentle break interval",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${snapshot.focusDurationSec / 60}m focus + ${snapshot.breakDurationSec / 60}m rest",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = snapshot.autoBreakEnabled,
                    onCheckedChange = onToggleAutoBreak
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }

    if (showCustomDialog) {
        var sliderMin by remember { mutableFloatStateOf((snapshot.focusDurationSec / 60).toFloat()) }
        AlertDialog(
            onDismissRequest = { showCustomDialog = false },
            title = { Text("Custom Focus Duration") },
            text = {
                Column {
                    Text(
                        text = "${sliderMin.toInt()} minutes (${formatMinutesReadable(sliderMin.toInt())})",
                        style = MaterialTheme.typography.titleMedium,
                        color = SoftGreen
                    )
                    Spacer(Modifier.height(12.dp))
                    Slider(
                        value = sliderMin,
                        onValueChange = { sliderMin = it },
                        valueRange = 5f..300f,
                        colors = SliderDefaults.colors(thumbColor = EmeraldGreen, activeTrackColor = EmeraldGreen)
                    )
                    Text(
                        text = "Choose any duration from 5 minutes up to 5 hours.",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    onSelectDuration(sliderMin.toInt(), snapshot.breakDurationSec / 60)
                    showCustomDialog = false
                }) { Text("Set") }
            },
            dismissButton = {
                TextButton(onClick = { showCustomDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showIntervalDialog) {
        AlertDialog(
            onDismissRequest = { showIntervalDialog = false },
            title = { Text("Focus & Rest Intervals") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        Triple(25, 5, "Classic Pomodoro (25m / 5m)"),
                        Triple(50, 10, "Deep Block (50m / 10m)"),
                        Triple(90, 15, "Ultradian Rhythm (90m / 15m)")
                    ).forEach { (f, b, label) ->
                        Surface(
                            onClick = {
                                onSelectDuration(f, b)
                                onToggleAutoBreak(true)
                                showIntervalDialog = false
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(label, modifier = Modifier.padding(14.dp))
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showIntervalDialog = false }) { Text("Close") }
            }
        )
    }
}
