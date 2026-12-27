package com.verdant.focus.ui.screens.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.verdant.focus.data.model.ThemeOptions
import com.verdant.focus.data.preferences.AppSettings
import com.verdant.focus.ui.components.VerdantCard
import com.verdant.focus.ui.components.formatMinutesReadable
import com.verdant.focus.ui.theme.EmeraldGreen
import com.verdant.focus.ui.theme.SoftGreen

@Composable
fun SettingsScreen(
    settings: AppSettings,
    totalFocusMinutes: Int,
    onUpdateDailyGoal: (Int) -> Unit,
    onUpdateWeeklyGoal: (Int) -> Unit,
    onUpdateTheme: (String) -> Unit,
    onUpdateAnimIntensity: (Float) -> Unit,
    onUpdateSoundVolume: (Float) -> Unit,
    onUpdateToggle: (String, Boolean) -> Unit,
    onImportAudioClick: () -> Unit,
    onExportBackupClick: () -> Unit,
    onResetAllData: () -> Unit
) {
    var showResetConfirm by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = "Settings",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground
        )

        // Goals
        VerdantCard {
            Text("Focus Goals", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            Text("Daily goal: ${formatMinutesReadable(settings.dailyGoalMinutes)}", style = MaterialTheme.typography.labelMedium, color = SoftGreen)
            Slider(
                value = settings.dailyGoalMinutes.toFloat(),
                onValueChange = { onUpdateDailyGoal(it.toInt()) },
                valueRange = 15f..360f,
                colors = SliderDefaults.colors(thumbColor = EmeraldGreen, activeTrackColor = EmeraldGreen)
            )
            Text("Weekly goal: ${formatMinutesReadable(settings.weeklyGoalMinutes)}", style = MaterialTheme.typography.labelMedium, color = SoftGreen)
            Slider(
                value = settings.weeklyGoalMinutes.toFloat(),
                onValueChange = { onUpdateWeeklyGoal(it.toInt()) },
                valueRange = 60f..2400f,
                colors = SliderDefaults.colors(thumbColor = EmeraldGreen, activeTrackColor = EmeraldGreen)
            )
        }

        // Appearance & Animation
        VerdantCard {
            Text("Theme & Motion", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                ThemeOptions.all.forEach { option ->
                    val unlocked = totalFocusMinutes >= option.unlockMinutesRequired
                    FilterChip(
                        selected = settings.themeId == option.id,
                        enabled = unlocked,
                        onClick = { onUpdateTheme(option.id) },
                        label = {
                            Text(
                                if (unlocked) option.name
                                else "${option.name} (unlocks at ${option.unlockMinutesRequired}m)"
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = EmeraldGreen,
                            selectedLabelColor = Color.White
                        )
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Text("Animation intensity: ${(settings.animationIntensity * 100).toInt()}%", style = MaterialTheme.typography.labelMedium)
            Slider(
                value = settings.animationIntensity,
                onValueChange = onUpdateAnimIntensity,
                colors = SliderDefaults.colors(thumbColor = EmeraldGreen, activeTrackColor = EmeraldGreen)
            )
        }

        // Sound Preferences
        VerdantCard {
            Text("Sound Preferences", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(6.dp))
            Text("Default sound volume: ${(settings.soundVolume * 100).toInt()}%", style = MaterialTheme.typography.labelMedium)
            Slider(
                value = settings.soundVolume,
                onValueChange = onUpdateSoundVolume,
                colors = SliderDefaults.colors(thumbColor = EmeraldGreen, activeTrackColor = EmeraldGreen)
            )
            ToggleRow("Timer completion chime", settings.completionSoundEnabled) {
                onUpdateToggle("completionSound", it)
            }
            OutlinedButton(onClick = onImportAudioClick, modifier = Modifier.fillMaxWidth()) {
                Text("Import Local Audio File")
            }
        }

        // Notifications & Reminders
        VerdantCard {
            Text("Notifications & Wellbeing", style = MaterialTheme.typography.titleMedium)
            ToggleRow("Enable notifications", settings.notificationsEnabled) {
                onUpdateToggle("notifications", it)
            }
            ToggleRow("Session started alert", settings.notifyOnStart) {
                onUpdateToggle("notifyStart", it)
            }
            ToggleRow("Session completed alert", settings.notifyOnComplete) {
                onUpdateToggle("notifyComplete", it)
            }
            ToggleRow("Break reminders", settings.notifyBreakReminder) {
                onUpdateToggle("notifyBreak", it)
            }
            ToggleRow("Achievement unlocks", settings.notifyAchievement) {
                onUpdateToggle("notifyAchievement", it)
            }
            ToggleRow("Gentle reminder when leaving focus", settings.leaveFocusReminderEnabled) {
                onUpdateToggle("leaveFocusReminder", it)
            }
            ToggleRow("Pause streak counting (Rest Mode)", settings.streakPaused) {
                onUpdateToggle("streakPaused", it)
            }
        }

        // Data & Privacy
        VerdantCard {
            Text("Data Backup & Privacy", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(6.dp))
            Text(
                "VERDANT is strictly offline-first. It requests no INTERNET permission, shows no ads, uses no analytics SDKs, and keeps all focus sessions and optional UsageStats locally on your phone.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(10.dp))
            OutlinedButton(onClick = onExportBackupClick, modifier = Modifier.fillMaxWidth()) {
                Text("Export Backup (JSON)")
            }
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = { showResetConfirm = true },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Reset All Local Data")
            }
        }

        Spacer(Modifier.height(16.dp))
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text("Reset all data?") },
            text = { Text("This deletes all saved focus sessions, trophies, custom rewards, and preferences from this device.") },
            confirmButton = {
                TextButton(onClick = {
                    onResetAllData()
                    showResetConfirm = false
                }) { Text("Reset", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
