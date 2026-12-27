package com.verdant.focus.domain.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.concurrent.thread
import kotlin.math.PI
import kotlin.math.sin

data class BinauralState(
    val isPlaying: Boolean = false,
    val carrierHz: Float = 200f,     // Base tone in left ear
    val beatDiffHz: Float = 10f,     // Difference between right & left ear (Alpha default)
    val volume: Float = 0.25f        // Comfortable conservative default
)

class BinauralEngine {
    private val sampleRate = 44100
    @Volatile private var running = false
    @Volatile private var carrierHz = 200f
    @Volatile private var beatDiffHz = 10f
    @Volatile private var volume = 0.25f
    private var workerThread: Thread? = null

    private val _state = MutableStateFlow(BinauralState())
    val state: StateFlow<BinauralState> = _state.asStateFlow()

    fun updateParams(carrier: Float, beat: Float, vol: Float) {
        carrierHz = carrier.coerceIn(100f, 500f)
        beatDiffHz = beat.coerceIn(4f, 30f)
        volume = vol.coerceIn(0f, 0.7f)
        _state.value = _state.value.copy(
            carrierHz = carrierHz,
            beatDiffHz = beatDiffHz,
            volume = volume
        )
    }

    fun start() {
        if (running) return
        running = true
        _state.value = _state.value.copy(isPlaying = true)

        workerThread = thread(start = true, name = "VerdantBinauralAudio") {
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_STEREO,
                AudioFormat.ENCODING_PCM_16BIT
            )
            val bufferSamples = maxOf(minBuf / 4, 2048)
            val buffer = ShortArray(bufferSamples * 2) // Interleaved L/R

            val track = runCatching {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                            .build()
                    )
                    .setBufferSizeInBytes(buffer.size * 2)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
            }.getOrNull() ?: run {
                running = false
                _state.value = _state.value.copy(isPlaying = false)
                return@thread
            }

            var phaseL = 0.0
            var phaseR = 0.0
            var currentGain = 0.0f // Smooth fade-in to avoid clicks

            try {
                track.play()
                while (running) {
                    val leftFreq = carrierHz.toDouble()
                    val rightFreq = (carrierHz + beatDiffHz).toDouble()
                    val targetGain = volume * 0.45f // Safe comfortable headroom
                    val stepL = 2.0 * PI * leftFreq / sampleRate
                    val stepR = 2.0 * PI * rightFreq / sampleRate

                    for (i in 0 until bufferSamples) {
                        currentGain += (targetGain - currentGain) * 0.002f
                        val l = (sin(phaseL) * currentGain * Short.MAX_VALUE).toInt()
                            .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                        val r = (sin(phaseR) * currentGain * Short.MAX_VALUE).toInt()
                            .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                        buffer[i * 2] = l
                        buffer[i * 2 + 1] = r
                        phaseL += stepL
                        phaseR += stepR
                        if (phaseL > 2.0 * PI) phaseL -= 2.0 * PI
                        if (phaseR > 2.0 * PI) phaseR -= 2.0 * PI
                    }
                    track.write(buffer, 0, buffer.size)
                }
            } catch (_: Throwable) {
            } finally {
                runCatching {
                    track.pause()
                    track.flush()
                    track.stop()
                    track.release()
                }
            }
        }
    }

    fun stop() {
        running = false
        _state.value = _state.value.copy(isPlaying = false)
        workerThread?.interrupt()
        workerThread = null
    }
}
