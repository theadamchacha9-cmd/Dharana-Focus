# VERDANT — Focus & Wellbeing (Android)

An offline-first, privacy-respecting Focus Timer, Ambient Sound Mixer, Binaural Audio Generator, Habit/Trophy System, and On-Device Digital Wellbeing app built with **Kotlin + Jetpack Compose** for Android 13 (optimized for POCO M4 Pro 4G, 6 GB RAM).

## Privacy & Offline Guarantee
- **Zero `INTERNET` permission** — cannot transmit data off your phone.
- **No login, no ads, no paid APIs, no cloud backend.**
- All sessions, achievements, rewards, imported audio references, and settings stay locally in **Room** and **DataStore**.
- Optional `PACKAGE_USAGE_STATS` permission is used strictly on-device to show screen time vs. focus time when you manually enable it.

## Project Structure
- `.github/workflows/build-apk.yml` — Free GitHub Actions APK builder (manageable from a mobile browser)
- `gradle/libs.versions.toml` — Pinned, compatible AGP 8.5.2 / Kotlin 2.0.0 / Compose BOM 2024.06.00 / Room 2.6.1 / Media3 1.3.1 versions
- `app/src/main/res/raw/` — 11 original, royalty-free offline audio files (rain, forest breeze, ocean waves, fireplace, brown/pink/white noise, peaceful Indian flute, Krishna flute calm, 528 Hz pad, completion chime)
- `app/src/main/java/com/verdant/focus/`
  - `VerdantApplication.kt` — Singleton dependency wiring & timer recovery on launch
  - `MainActivity.kt` — Single-activity Compose host with 4-tab bottom navigation, SAF audio import, and Android 13 notification permission
  - `data/model/Models.kt` — Timer, sound, binaural, achievement, theme, and analytics models
  - `data/db/` — Room database (`Entities.kt`, `Daos.kt`, `VerdantDatabase.kt`) with duplicate-session protection
  - `data/preferences/UserPreferences.kt` — DataStore preferences & timer snapshot persistence
  - `data/repository/FocusRepository.kt` — Aggregated stats, achievement evaluation, default rewards, JSON backup export
  - `domain/timer/TimerController.kt` — Drift-free end-timestamp timer engine with pause/resume/reset/break & recovery
  - `domain/audio/AmbientAudioMixer.kt` — Media3 ExoPlayer multi-track ambient loop mixer + completion chime
  - `domain/audio/BinauralEngine.kt` — Real-time stereo Left/Right `AudioTrack` PCM sine generator (Theta/Alpha/Beta)
  - `domain/achievements/AchievementEngine.kt` — Daily, weekly, monthly milestones & trophy room
  - `domain/wellbeing/UsageStatsHelper.kt` — Transparent `UsageStatsManager` wrapper
  - `domain/notifications/NotificationHelper.kt` — Channels & builders
  - `service/FocusTimerService.kt` — Foreground service (`specialUse`) with Pause/Stop actions
  - `service/FocusAudioService.kt` — Foreground service (`mediaPlayback`) for background audio
  - `receiver/BootReceiver.kt` — Restores unfinished timer state after device restart
  - `ui/theme/Theme.kt` — Deep Forest Green, Morning Sage (Light), and Emerald Canopy themes
  - `ui/components/VerdantComponents.kt` — Breathing circular focus ring, spring buttons, layered cards, weekly green bar chart
  - `ui/screens/` — `home/HomeScreen.kt`, `sounds/SoundsScreen.kt`, `progress/ProgressScreen.kt`, `settings/SettingsScreen.kt`

## Option A: Build the APK for FREE via GitHub Actions (No Computer Needed)
1. Create a free GitHub account and create a new **private** repository named `verdant-focus`.
2. Extract `VERDANT-Focus-Android-Project.zip` on your phone (e.g., using ZArchiver or Files).
3. Upload all extracted files (including the `.github` folder!) to the repository.
4. Open the repository's **Actions** tab in your mobile browser.
5. Tap **Build VERDANT Android APK** -> **Run workflow** (or wait for the automatic push run).
6. When it completes (~3–5 minutes), scroll to **Artifacts** and download `VERDANT-Focus-Debug-APK`.

## Option B: Build Locally in Android Studio
1. Open the extracted `VerdantApp` folder in **Android Studio Koala (2024.1+)** with JDK 17.
2. Wait for Gradle Sync to download dependencies.
3. Click **Build -> Build Bundle(s) / APK(s) -> Build APK(s)**.
4. Copy `app/build/outputs/apk/debug/app-debug.apk` to your phone.

## Install on POCO M4 Pro 4G (Android 13 / MIUI)
1. Open the downloaded `app-debug.apk` on your phone.
2. Allow **Install unknown apps** for your file manager/browser if prompted.
3. Install and launch **VERDANT**.
4. Grant **Notifications** when prompted so timer alerts work reliably.
5. **Recommended MIUI Battery Tip:** Go to *Settings -> Apps -> Manage apps -> VERDANT -> Battery saver* and choose **No restrictions** so MIUI does not kill the background timer/audio service during long sessions.

## Testing Checklist
- [ ] Start a 25-minute timer, pause, resume, minimize app, lock screen, reopen app
- [ ] Confirm timer stays accurate (no drift) and records exactly once when complete
- [ ] Play Rain + Indian Flute while the timer runs; lock screen and confirm audio continues
- [ ] Test Binaural Beat Generator with stereo headphones (adjust carrier & beat difference)
- [ ] Import a local audio file and delete it
- [ ] Restart phone mid-session or after completion and verify saved progress
- [ ] Check Daily, Weekly, and Monthly charts & Trophy Room unlocks
- [ ] Enable/disable Usage Access and verify transparent permission handling
- [ ] Test offline mode (Airplane mode) — verify everything functions

## Fixing Future Errors
- **Gradle sync error:** Ensure JDK 17 is selected in Android Studio (`Settings -> Build, Execution, Deployment -> Build Tools -> Gradle`).
- **MIUI kills timer/audio in background:** Set Battery Saver for VERDANT to *No restrictions* and lock VERDANT in the Recents tray.
- **No UsageStats shown:** Open *Progress -> Enable Usage Access*, locate VERDANT, and toggle Permit usage access ON.
