package com.verdant.focus.domain.audio

import android.content.Context
import android.media.MediaPlayer
import android.net.Uri
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.verdant.focus.R
import com.verdant.focus.data.model.SoundTrack
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class MixerTrackState(
    val track: SoundTrack,
    val volume: Float = 0.6f,
    val isPlaying: Boolean = true
)

class AmbientAudioMixer(private val context: Context) {

    private val players = mutableMapOf<String, ExoPlayer>()
    private val _activeTracks = MutableStateFlow<Map<String, MixerTrackState>>(emptyMap())
    val activeTracks: StateFlow<Map<String, MixerTrackState>> = _activeTracks.asStateFlow()

    private val _masterVolume = MutableStateFlow(0.65f)
    val masterVolume: StateFlow<Float> = _masterVolume.asStateFlow()

    private val _isMasterPaused = MutableStateFlow(false)
    val isMasterPaused: StateFlow<Boolean> = _isMasterPaused.asStateFlow()

    private val audioAttrs = AudioAttributes.Builder()
        .setUsage(C.USAGE_MEDIA)
        .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
        .build()

    fun toggleTrack(track: SoundTrack) {
        val current = _activeTracks.value
        if (current.containsKey(track.id)) {
            stopTrack(track.id)
        } else {
            startTrack(track)
        }
    }

    fun startTrack(track: SoundTrack, volume: Float = 0.6f) {
        val existing = players[track.id]
        if (existing != null) {
            existing.volume = (volume * _masterVolume.value).coerceIn(0f, 1f)
            existing.playWhenReady = !_isMasterPaused.value
            return
        }

        val uri: Uri = when {
            track.customUri != null -> Uri.parse(track.customUri)
            track.rawResId != null -> Uri.parse("android.resource://${context.packageName}/${track.rawResId}")
            else -> return
        }

        val player = ExoPlayer.Builder(context)
            .build()
            .apply {
                setAudioAttributes(audioAttrs, false)
                repeatMode = Player.REPEAT_MODE_ONE
                setMediaItem(MediaItem.fromUri(uri))
                this.volume = (volume * _masterVolume.value).coerceIn(0f, 1f)
                playWhenReady = !_isMasterPaused.value
                prepare()
            }

        players[track.id] = player
        _activeTracks.value = _activeTracks.value + (track.id to MixerTrackState(track, volume, true))
    }

    fun setTrackVolume(trackId: String, volume: Float) {
        val clamped = volume.coerceIn(0f, 1f)
        val state = _activeTracks.value[trackId] ?: return
        players[trackId]?.volume = (clamped * _masterVolume.value).coerceIn(0f, 1f)
        _activeTracks.value = _activeTracks.value + (trackId to state.copy(volume = clamped))
    }

    fun setMasterVolume(volume: Float) {
        val clamped = volume.coerceIn(0f, 1f)
        _masterVolume.value = clamped
        _activeTracks.value.forEach { (id, state) ->
            players[id]?.volume = (state.volume * clamped).coerceIn(0f, 1f)
        }
    }

    fun pauseAll() {
        _isMasterPaused.value = true
        players.values.forEach { it.playWhenReady = false }
    }

    fun resumeAll() {
        _isMasterPaused.value = false
        players.values.forEach { it.playWhenReady = true }
    }

    fun stopTrack(trackId: String) {
        players.remove(trackId)?.let {
            it.stop()
            it.release()
        }
        _activeTracks.value = _activeTracks.value - trackId
    }

    fun stopAll() {
        players.values.forEach {
            runCatching {
                it.stop()
                it.release()
            }
        }
        players.clear()
        _activeTracks.value = emptyMap()
        _isMasterPaused.value = false
    }

    fun hasAnyPlaying(): Boolean = _activeTracks.value.isNotEmpty() && !_isMasterPaused.value

    fun playCompletionChime() {
        runCatching {
            val mp = MediaPlayer.create(context, R.raw.timer_complete_chime)
            mp?.setVolume(_masterVolume.value.coerceIn(0.1f, 0.9f), _masterVolume.value.coerceIn(0.1f, 0.9f))
            mp?.setOnCompletionListener { it.release() }
            mp?.start()
        }
    }
}
