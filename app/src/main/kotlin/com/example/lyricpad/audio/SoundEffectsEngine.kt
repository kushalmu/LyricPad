package com.example.lyricpad.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.example.lyricpad.data.PreferencesStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.math.sin

enum class UiSound {
    TAP,
    POP,
    REC_START,
    REC_STOP,
    SAVE_CHIME,
    SWIPE_SNAP,
    STARTUP
}

class SoundEffectsEngine(
    private val preferencesStore: PreferencesStore
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val buffers: Map<UiSound, ShortArray> by lazy {
        mapOf(
            UiSound.TAP to synthTone(freqStart = 720.0, freqEnd = 520.0, durationMs = 14, gain = 0.14f, decay = 240.0),
            UiSound.POP to synthTone(freqStart = 540.0, freqEnd = 860.0, durationMs = 24, gain = 0.18f, decay = 150.0),
            UiSound.REC_START to synthTwoStep(f1 = 587.33, f2 = 880.0, stepMs = 34, gain = 0.24f),
            UiSound.REC_STOP to synthTwoStep(f1 = 880.0, f2 = 587.33, stepMs = 38, gain = 0.22f),
            UiSound.SAVE_CHIME to synthTwoStep(f1 = 659.25, f2 = 987.77, stepMs = 45, gain = 0.20f),
            UiSound.SWIPE_SNAP to synthTone(freqStart = 420.0, freqEnd = 680.0, durationMs = 20, gain = 0.16f, decay = 170.0),
            UiSound.STARTUP to synthTwoStep(f1 = 440.0, f2 = 659.25, stepMs = 75, gain = 0.18f)
        )
    }

    fun play(sound: UiSound) {
        if (!preferencesStore.state.value.soundEffectsEnabled) return
        val rawPcm = buffers[sound] ?: return
        scope.launch {
            runCatching {
                val minBytes = AudioTrack.getMinBufferSize(
                    SAMPLE_RATE,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                ).coerceAtLeast(rawPcm.size * 2)
                val paddedShorts = maxOf(rawPcm.size, (minBytes + 1) / 2)
                val pcm = if (paddedShorts > rawPcm.size) rawPcm.copyOf(paddedShorts) else rawPcm

                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(SAMPLE_RATE)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(pcm.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                track.write(pcm, 0, pcm.size)
                track.play()
                delay((rawPcm.size * 1000L / SAMPLE_RATE) + 60L)
                runCatching {
                    track.stop()
                    track.release()
                }
            }
        }
    }

    private fun synthTone(
        freqStart: Double,
        freqEnd: Double,
        durationMs: Int,
        gain: Float,
        decay: Double
    ): ShortArray {
        val count = (SAMPLE_RATE * durationMs) / 1000
        var phase = 0.0
        return ShortArray(count) { i ->
            val progress = i.toDouble() / count.coerceAtLeast(1).toDouble()
            val freq = freqStart + (freqEnd - freqStart) * progress
            val t = i.toDouble() / SAMPLE_RATE.toDouble()
            phase += 2.0 * PI * freq / SAMPLE_RATE.toDouble()
            val env = exp(-t * decay) * (1.0 - exp(-t * 800.0))
            val sample = sin(phase) * env * gain
            (sample * Short.MAX_VALUE).roundToInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                .toShort()
        }
    }

    private fun synthTwoStep(f1: Double, f2: Double, stepMs: Int, gain: Float): ShortArray {
        val part1 = synthTone(f1, f1 * 1.01, stepMs, gain, decay = 48.0)
        val part2 = synthTone(f2, f2 * 1.01, stepMs + 25, gain * 0.9f, decay = 36.0)
        return part1 + part2
    }

    companion object {
        private const val SAMPLE_RATE = 22_050
    }
}
