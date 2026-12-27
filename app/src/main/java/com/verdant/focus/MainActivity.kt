package com.verdant.focus

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.OpenableColumns
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.verdant.focus.data.model.AchievementDef
import com.verdant.focus.data.model.ProgressSummary
import com.verdant.focus.data.model.TimerPhase
import com.verdant.focus.data.preferences.AppSettings
import com.verdant.focus.domain.notifications.NotificationHelper
import com.verdant.focus.domain.timer.TimerEvent
import com.verdant.focus.domain.wellbeing.UsageStatsHelper
import com.verdant.focus.service.FocusAudioService
import com.verdant.focus.ui.navigation.VerdantTab
import com.verdant.focus.ui.screens.home.HomeScreen
import com.verdant.focus.ui.screens.progress.ProgressScreen
import com.verdant.focus.ui.screens.settings.SettingsScreen
import com.verdant.focus.ui.screens.sounds.SoundsScreen
import com.verdant.focus.ui.theme.EmeraldGreen
import com.verdant.focus.ui.theme.SoftGreen
import com.verdant.focus.ui.theme.VerdantTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.UUID

class MainActivity : ComponentActivity() {

    private lateinit var app: VerdantApplication

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        app = application as VerdantApplication

        setContent {
            val settings by app.repository.settingsFlow.collectAsState(initial = AppSettings())
            val snapshot by app.timerController.snapshot.collectAsState()
            val summary by app.repository.progressSummaryFlow.collectAsState(initial = ProgressSummary())
            val activeTracks by app.audioMixer.activeTracks.collectAsState()
            val masterVolume by app.audioMixer.masterVolume.collectAsState()
            val isMasterPaused by app.audioMixer.isMasterPaused.collectAsState()
            val binauralState by app.binauralEngine.state.collectAsState()
            val unlockedAchievements by app.repository.unlockedAchievementsFlow.collectAsState(initial = emptyList())
            val rewards by app.repository.rewardsFlow.collectAsState(initial = emptyList())
            val recentSessions by app.repository.allSessionsFlow.collectAsState(initial = emptyList())
            val importedAudio by app.repository.importedAudioFlow.collectAsState(initial = emptyList())

            var currentTab by remember { mutableStateOf(VerdantTab.HOME) }
            var celebrationDialog by remember { mutableStateOf<Pair<Int, List<AchievementDef>>?>(null) }
            val scope = rememberCoroutineScope()

            // Request Android 13+ notification permission cleanly on first launch
            val notifPermLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.RequestPermission()
            ) { }
            LaunchedEffect(Unit) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    !NotificationHelper.hasNotificationPermission(this@MainActivity)
                ) {
                    notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }

            // Local audio import via Storage Access Framework (no storage permission needed)
            val importAudioLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.OpenDocument()
            ) { uri: Uri? ->
                if (uri != null) {
                    runCatching {
                        contentResolver.takePersistableUriPermission(
                            uri,
                            Intent.FLAG_GRANT_READ_URI_PERMISSION
                        )
                    }
                    val displayName = resolveDisplayName(uri) ?: "Imported Audio"
                    scope.launch(Dispatchers.IO) {
                        app.repository.addImportedAudio(
                            id = "imp_${UUID.randomUUID()}",
                            title = displayName,
                            uriString = uri.toString()
                        )
                    }
                }
            }

            // Listen for completed sessions & trophy unlocks
            LaunchedEffect(Unit) {
                app.timerController.events.collect { event ->
                    if (event is TimerEvent.SessionCompleted) {
                        celebrationDialog = event.minutes to event.newAchievements
                    }
                }
            }

            // Keep foreground audio service synced when audio or binaural is playing
            LaunchedEffect(activeTracks.size, binauralState.isPlaying) {
                if (activeTracks.isNotEmpty() || binauralState.isPlaying) {
                    runCatching {
                        ContextCompat.startForegroundService(
                            this@MainActivity,
                            Intent(this@MainActivity, FocusAudioService::class.java)
                        )
                    }
                } else {
                    runCatching {
                        stopService(Intent(this@MainActivity, FocusAudioService::class.java))
                    }
                }
            }

            val hasUsageAccess = UsageStatsHelper.hasUsageAccess(this)
            val appUsageToday = remember(hasUsageAccess, currentTab) {
                if (hasUsageAccess && currentTab == VerdantTab.PROGRESS) {
                    UsageStatsHelper.getTodayUsage(this)
                } else emptyList()
            }

            VerdantTheme(themeId = settings.themeId) {
                Scaffold(
                    containerColor = MaterialTheme.colorScheme.background,
                    bottomBar = {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface
                        ) {
                            VerdantTab.entries.forEach { tab ->
                                NavigationBarItem(
                                    selected = currentTab == tab,
                                    onClick = { currentTab = tab },
                                    icon = { Icon(tab.icon, contentDescription = tab.label) },
                                    label = { Text(tab.label) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = SoftGreen,
                                        selectedTextColor = SoftGreen,
                                        indicatorColor = EmeraldGreen.copy(alpha = 0.25f)
                                    )
                                )
                            }
                        }
                    }
                ) { paddingValues ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(paddingValues)
                    ) {
                        Crossfade(targetState = currentTab, label = "tab_transition") { tab ->
                            when (tab) {
                                VerdantTab.HOME -> HomeScreen(
                                    snapshot = snapshot,
                                    summary = summary,
                                    settings = settings,
                                    activeAudioCount = activeTracks.size + (if (binauralState.isPlaying) 1 else 0),
                                    onSelectDuration = { f, b -> app.timerController.selectDuration(f, b) },
                                    onToggleAutoBreak = { app.timerController.setAutoBreak(it) },
                                    onStart = { app.timerController.startFocus() },
                                    onPause = { app.timerController.pause() },
                                    onResume = { app.timerController.resume() },
                                    onReset = { app.timerController.reset() },
                                    onOpenSounds = { currentTab = VerdantTab.SOUNDS }
                                )

                                VerdantTab.SOUNDS -> SoundsScreen(
                                    activeTracks = activeTracks,
                                    masterVolume = masterVolume,
                                    isMasterPaused = isMasterPaused,
                                    binauralState = binauralState,
                                    importedAudio = importedAudio,
                                    totalFocusMinutes = summary.totalMinutes,
                                    onToggleTrack = { app.audioMixer.toggleTrack(it) },
                                    onSetTrackVolume = { id, v -> app.audioMixer.setTrackVolume(id, v) },
                                    onSetMasterVolume = {
                                        app.audioMixer.setMasterVolume(it)
                                        scope.launch(Dispatchers.IO) { app.repository.preferences.updateSoundVolume(it) }
                                    },
                                    onTogglePauseAll = {
                                        if (isMasterPaused) app.audioMixer.resumeAll() else app.audioMixer.pauseAll()
                                    },
                                    onStopAll = {
                                        app.audioMixer.stopAll()
                                        app.binauralEngine.stop()
                                    },
                                    onToggleBinaural = { on ->
                                        if (on) app.binauralEngine.start() else app.binauralEngine.stop()
                                    },
                                    onUpdateBinaural = { c, b, v -> app.binauralEngine.updateParams(c, b, v) },
                                    onImportAudioClick = { importAudioLauncher.launch(arrayOf("audio/*")) },
                                    onDeleteImportedAudio = { audio ->
                                        app.audioMixer.stopTrack(audio.id)
                                        scope.launch(Dispatchers.IO) { app.repository.deleteImportedAudio(audio) }
                                    }
                                )

                                VerdantTab.PROGRESS -> ProgressScreen(
                                    summary = summary,
                                    settings = settings,
                                    unlockedAchievements = unlockedAchievements,
                                    rewards = rewards,
                                    recentSessions = recentSessions,
                                    hasUsageAccess = hasUsageAccess,
                                    appUsageToday = appUsageToday,
                                    onToggleStreakPause = { scope.launch(Dispatchers.IO) { app.repository.preferences.updateToggle("streakPaused", it) } },
                                    onAddReward = { scope.launch(Dispatchers.IO) { app.repository.addReward(it) } },
                                    onToggleReward = { scope.launch(Dispatchers.IO) { app.repository.toggleReward(it) } },
                                    onDeleteReward = { scope.launch(Dispatchers.IO) { app.repository.deleteReward(it) } },
                                    onGrantUsageAccess = { UsageStatsHelper.openUsageAccessSettings(this@MainActivity) }
                                )

                                VerdantTab.SETTINGS -> SettingsScreen(
                                    settings = settings,
                                    totalFocusMinutes = summary.totalMinutes,
                                    onUpdateDailyGoal = { scope.launch(Dispatchers.IO) { app.repository.preferences.updateDailyGoal(it) } },
                                    onUpdateWeeklyGoal = { scope.launch(Dispatchers.IO) { app.repository.preferences.updateWeeklyGoal(it) } },
                                    onUpdateTheme = { scope.launch(Dispatchers.IO) { app.repository.preferences.updateTheme(it) } },
                                    onUpdateAnimIntensity = { scope.launch(Dispatchers.IO) { app.repository.preferences.updateAnimationIntensity(it) } },
                                    onUpdateSoundVolume = {
                                        app.audioMixer.setMasterVolume(it)
                                        scope.launch(Dispatchers.IO) { app.repository.preferences.updateSoundVolume(it) }
                                    },
                                    onUpdateToggle = { k, v -> scope.launch(Dispatchers.IO) { app.repository.preferences.updateToggle(k, v) } },
                                    onImportAudioClick = { importAudioLauncher.launch(arrayOf("audio/*")) },
                                    onExportBackupClick = {
                                        scope.launch(Dispatchers.IO) {
                                            val json = app.repository.exportBackupJson()
                                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                                type = "application/json"
                                                putExtra(Intent.EXTRA_SUBJECT, "VERDANT Focus Backup")
                                                putExtra(Intent.EXTRA_TEXT, json)
                                            }
                                            startActivity(Intent.createChooser(shareIntent, "Export VERDANT Backup"))
                                        }
                                    },
                                    onResetAllData = {
                                        app.timerController.reset()
                                        app.audioMixer.stopAll()
                                        app.binauralEngine.stop()
                                        scope.launch(Dispatchers.IO) { app.repository.clearAllData() }
                                    }
                                )
                            }
                        }
                    }
                }

                celebrationDialog?.let { (minutes, newUnlocks) ->
                    AlertDialog(
                        onDismissRequest = { celebrationDialog = null },
                        title = { Text("Session Complete!") },
                        text = {
                            Text(
                                buildString {
                                    append("You focused for $minutes minutes. ")
                                    if (newUnlocks.isNotEmpty()) {
                                        append("

Unlocked:
")
                                        newUnlocks.forEach { append("• ${it.title}
") }
                                    }
                                    append("
Enjoy a calm break or one of your personal rewards.")
                                }
                            )
                        },
                        confirmButton = {
                            TextButton(onClick = { celebrationDialog = null }) { Text("Wonderful") }
                        }
                    )
                }
            }
        }
    }

    override fun onStop() {
        super.onStop()
        // Optional gentle reminder when user leaves the app while a focus session is running
        val snap = app.timerController.snapshot.value
        if (snap.phase == TimerPhase.FOCUS && !isChangingConfigurations) {
            app.appScope.launch(Dispatchers.IO) {
                val s = app.repository.preferences.getSettings()
                if (s.notificationsEnabled && s.leaveFocusReminderEnabled) {
                    NotificationHelper.postAlert(
                        this@MainActivity,
                        NotificationHelper.ID_LEAVE_REMINDER,
                        "Still focusing",
                        "VERDANT is keeping time in the background. Return whenever you're ready."
                    )
                }
            }
        }
    }

    private fun resolveDisplayName(uri: Uri): String? {
        return runCatching {
            contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (cursor.moveToFirst() && nameIndex >= 0) cursor.getString(nameIndex) else null
            }
        }.getOrNull()
    }
}
