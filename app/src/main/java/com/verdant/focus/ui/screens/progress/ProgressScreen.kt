package com.verdant.focus.ui.screens.progress

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.verdant.focus.data.db.AchievementEntity
import com.verdant.focus.data.db.CustomRewardEntity
import com.verdant.focus.data.db.FocusSessionEntity
import com.verdant.focus.data.model.AppUsageInfo
import com.verdant.focus.data.model.ProgressSummary
import com.verdant.focus.data.preferences.AppSettings
import com.verdant.focus.domain.achievements.AchievementEngine
import com.verdant.focus.ui.components.VerdantCard
import com.verdant.focus.ui.components.WeeklyFocusBarChart
import com.verdant.focus.ui.components.formatMinutesReadable
import com.verdant.focus.ui.theme.EmeraldGreen
import com.verdant.focus.ui.theme.SoftGreen

@Composable
fun ProgressScreen(
    summary: ProgressSummary,
    settings: AppSettings,
    unlockedAchievements: List<AchievementEntity>,
    rewards: List<CustomRewardEntity>,
    recentSessions: List<FocusSessionEntity>,
    hasUsageAccess: Boolean,
    appUsageToday: List<AppUsageInfo>,
    onToggleStreakPause: (Boolean) -> Unit,
    onAddReward: (String) -> Unit,
    onToggleReward: (CustomRewardEntity) -> Unit,
    onDeleteReward: (CustomRewardEntity) -> Unit,
    onGrantUsageAccess: () -> Unit
) {
    var showAddRewardDialog by remember { mutableStateOf(false) }
    val unlockedMap = remember(unlockedAchievements) { unlockedAchievements.associateBy { it.id } }
    val totalScreenToday = appUsageToday.sumOf { it.usageMinutes }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = "Progress & Wellbeing",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground
        )

        // Daily / Weekly / Monthly overview
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            StatMiniCard("Today", formatMinutesReadable(summary.todayMinutes), "${summary.todaySessions} sess.", Modifier.weight(1f))
            StatMiniCard("7 Days", formatMinutesReadable(summary.weeklyMinutes), "${summary.weeklySessions} sess.", Modifier.weight(1f))
            StatMiniCard("Month", formatMinutesReadable(summary.monthlyMinutes), "${summary.monthlySessions} sess.", Modifier.weight(1f))
        }

        // Weekly chart
        VerdantCard {
            Text("Weekly Focus Rhythm", style = MaterialTheme.typography.titleMedium)
            Text(
                "Goal: ${formatMinutesReadable(settings.weeklyGoalMinutes)} per week",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(12.dp))
            WeeklyFocusBarChart(
                points = summary.weeklyChart,
                goalMinutes = settings.dailyGoalMinutes
            )
        }

        // Gentle streak / consistency tracker
        VerdantCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (settings.streakPaused) "Consistency paused (Rest mode)"
                        else "${summary.currentStreakDays}-day gentle rhythm",
                        style = MaterialTheme.typography.titleMedium,
                        color = SoftGreen
                    )
                    Text(
                        "Rest days are healthy. Pause streak counting anytime.",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = settings.streakPaused,
                    onCheckedChange = onToggleStreakPause
                )
            }
        }

        // Digital Wellbeing & App Usage
        VerdantCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.PhoneAndroid, null, tint = SoftGreen)
                Spacer(Modifier.width(8.dp))
                Text("Digital Wellbeing (On-Device)", style = MaterialTheme.typography.titleMedium)
            }
            Spacer(Modifier.height(8.dp))
            if (!hasUsageAccess) {
                Text(
                    "To display today's screen time and compare it with your focus time, Android requires manual Usage Access permission. All data stays strictly on your phone.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                Button(onClick = onGrantUsageAccess) {
                    Text("Enable Usage Access")
                }
            } else {
                Text(
                    "Focus vs Screen Time Today: ${formatMinutesReadable(summary.todayMinutes)} focused · ${formatMinutesReadable(totalScreenToday)} screen time",
                    style = MaterialTheme.typography.bodyMedium,
                    color = SoftGreen
                )
                Spacer(Modifier.height(8.dp))
                if (appUsageToday.isEmpty()) {
                    Text("No app usage recorded yet today.", style = MaterialTheme.typography.labelMedium)
                } else {
                    val maxApp = appUsageToday.maxOfOrNull { it.usageMinutes }?.coerceAtLeast(1) ?: 1
                    appUsageToday.forEach { usage ->
                        Column(modifier = Modifier.padding(vertical = 4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(usage.appName, style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    formatMinutesReadable(usage.usageMinutes),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            LinearProgressIndicator(
                                progress = { (usage.usageMinutes.toFloat() / maxApp.toFloat()).coerceIn(0f, 1f) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                                color = EmeraldGreen,
                                trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                            )
                        }
                    }
                }
            }
        }

        // Personal self-rewards
        VerdantCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Personal Rewards", style = MaterialTheme.typography.titleMedium)
                IconButton(onClick = { showAddRewardDialog = true }) {
                    Icon(Icons.Rounded.Add, "Add Reward", tint = SoftGreen)
                }
            }
            Text(
                "Optional self-reward ideas when you reach a daily goal.",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(6.dp))
            rewards.forEach { reward ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        IconButton(onClick = { onToggleReward(reward) }) {
                            Icon(
                                if (reward.isCompletedToday) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                contentDescription = "Toggle reward",
                                tint = if (reward.isCompletedToday) SoftGreen else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(reward.title, style = MaterialTheme.typography.bodyMedium)
                    }
                    IconButton(onClick = { onDeleteReward(reward) }) {
                        Icon(Icons.Rounded.Delete, "Delete reward", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        // Trophy Room
        Text("Trophy Room (${unlockedAchievements.size}/${AchievementEngine.catalog.size})", style = MaterialTheme.typography.titleMedium, color = SoftGreen)
        AchievementEngine.catalog.forEach { def ->
            val unlocked = unlockedMap[def.id]
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (unlocked != null) Icons.Rounded.EmojiEvents else Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = if (unlocked != null) SoftGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(26.dp)
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            def.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = if (unlocked != null) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            def.description + if (def.rewardNote.isNotEmpty()) " · ${def.rewardNote}" else "",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (unlocked != null) {
                        Text(unlocked.dateKey, style = MaterialTheme.typography.labelMedium, color = SoftGreen)
                    }
                }
            }
        }

        // Recent session history
        if (recentSessions.isNotEmpty()) {
            Text("Recent Sessions", style = MaterialTheme.typography.titleMedium, color = SoftGreen)
            VerdantCard {
                recentSessions.take(10).forEach { sess ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("${sess.dateKey} · ${sess.label}", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            formatMinutesReadable(sess.durationMinutes),
                            style = MaterialTheme.typography.bodyMedium,
                            color = SoftGreen,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))
    }

    if (showAddRewardDialog) {
        var text by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddRewardDialog = false },
            title = { Text("Add Personal Reward") },
            text = {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    placeholder = { Text("e.g., 20 min reading a novel") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onAddReward(text)
                    showAddRewardDialog = false
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showAddRewardDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun StatMiniCard(title: String, value: String, subtitle: String, modifier: Modifier = Modifier) {
    VerdantCard(modifier = modifier, elevation = 2.dp) {
        Text(title, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(4.dp))
        Text(value, style = MaterialTheme.typography.titleMedium, color = SoftGreen, fontWeight = FontWeight.Bold)
        Text(subtitle, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
