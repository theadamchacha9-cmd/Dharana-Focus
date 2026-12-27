package com.verdant.focus

import android.app.Application
import com.verdant.focus.data.repository.FocusRepository
import com.verdant.focus.domain.audio.AmbientAudioMixer
import com.verdant.focus.domain.audio.BinauralEngine
import com.verdant.focus.domain.notifications.NotificationHelper
import com.verdant.focus.domain.timer.TimerController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class VerdantApplication : Application() {
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    lateinit var repository: FocusRepository
        private set
    lateinit var audioMixer: AmbientAudioMixer
        private set
    lateinit var binauralEngine: BinauralEngine
        private set
    lateinit var timerController: TimerController
        private set

    override fun onCreate() {
        super.onCreate()
        NotificationHelper.createChannels(this)
        repository = FocusRepository(this)
        audioMixer = AmbientAudioMixer(this)
        binauralEngine = BinauralEngine()
        timerController = TimerController(this, repository, audioMixer, appScope)

        appScope.launch(Dispatchers.IO) {
            repository.ensureDefaultRewards()
            timerController.restoreState()
        }
    }
}
