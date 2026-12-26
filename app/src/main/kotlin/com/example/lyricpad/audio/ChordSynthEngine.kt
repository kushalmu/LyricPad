package com.example.lyricpad.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.math.sin

data class ChordProgression(
    val name: String,
    val chords: List<String>
)

class ChordSynthEngine {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val _activeChord = MutableStateFlow<String?>(null)
    val activeChord: StateFlow<String?> = _activeChord.asStateFlow()

    private var progressionJob: Job? = null

    fun playChord(chordName: String) {
        val freqs = CHORD_FREQS[chordName] ?: return
        _activeChord.value = chordName
        scope.launch {
            playTriadPcm(freqs, durationMs = 900)
            if (_activeChord.value == chordName) {
                _activeChord.value = null
            }
        }
    }

    fun playProgression(chords: List<String>, bpm: Int) {
        progressionJob?.cancel()
        val beatMs = (60_000L / bpm.coerceIn(50, 180)).coerceAtLeast(350L)
        progressionJob = scope.launch {
            for (chord in chords) {
                if (!isActive) break
                val freqs = CHORD_FREQS[chord] ?: continue
                _activeChord.value = chord
                launch { playTriadPcm(freqs, durationMs = (beatMs * 2).toInt().coerceIn(500, 1400)) }
                delay(beatMs * 2)
            }
            _activeChord.value = null
        }
    }

    fun stop() {
        progressionJob?.cancel()
        progressionJob = null
        _activeChord.value = null
    }

    private suspend fun playTriadPcm(freqs: List<Double>, durationMs: Int) {
        val count = (SAMPLE_RATE * durationMs) / 1000
        val pcm = ShortArray(count) { i ->
            val t = i.toDouble() / SAMPLE_RATE.toDouble()
            val attack = (t / 0.035).coerceIn(0.0, 1.0)
            val decay = exp(-t * 2.6)
            var sum = 0.0
            freqs.forEachIndexed { idx, f ->
                val weight = if (idx == 0) 0.45 else 0.30
                // Warm fundamental + gentle 2nd harmonic
                sum += weight * (sin(2.0 * PI * f * t) + 0.18 * sin(4.0 * PI * f * t))
            }
            val sample = sum * attack * decay * 0.42
            (sample * Short.MAX_VALUE).roundToInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                .toShort()
        }

        runCatching {
            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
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
            delay(durationMs.toLong() + 60L)
            runCatching {
                track.stop()
                track.release()
            }
        }
    }

    companion object {
        private const val SAMPLE_RATE = 22_050

        private val CHORD_FREQS = mapOf(
            "C" to listOf(261.63, 329.63, 392.00),
            "Dm" to listOf(293.66, 349.23, 440.00),
            "Em" to listOf(329.63, 392.00, 493.88),
            "F" to listOf(349.23, 440.00, 523.25),
            "G" to listOf(196.00, 246.94, 293.66, 392.00),
            "Am" to listOf(220.00, 261.63, 329.63),
            "Bm" to listOf(246.94, 293.66, 369.99),
            "D" to listOf(293.66, 369.99, 440.00),
            "E" to listOf(329.63, 415.30, 493.88),
            "A" to listOf(220.00, 277.18, 329.63),
            "F#m" to listOf(185.00, 220.00, 277.18),
            "Bb" to listOf(233.08, 293.66, 349.23)
        )

        fun progressionsForKey(key: String): List<ChordProgression> = when (key) {
            "C" -> listOf(
                ChordProgression("Pop Classic", listOf("C", "G", "Am", "F")),
                ChordProgression("Soulful", listOf("Dm", "G", "C", "Am"))
            )
            "G" -> listOf(
                ChordProgression("Anthem", listOf("G", "D", "Em", "C")),
                ChordProgression("Indie Drift", listOf("Em", "C", "G", "D"))
            )
            "D" -> listOf(
                ChordProgression("Acoustic", listOf("D", "A", "Bm", "G")),
                ChordProgression("Lift", listOf("Bm", "G", "D", "A"))
            )
            "Em" -> listOf(
                ChordProgression("Moody", listOf("Em", "C", "G", "D")),
                ChordProgression("Dark Ballad", listOf("Em", "Am", "D", "G"))
            )
            "F#m" -> listOf(
                ChordProgression("Sufi / Late Night", listOf("F#m", "D", "A", "E")),
                ChordProgression("Dreamy", listOf("D", "E", "F#m", "A"))
            )
            else -> listOf(
                ChordProgression("Late Night", listOf("Am", "F", "C", "G")),
                ChordProgression("Sufi / Lo-Fi", listOf("Am", "G", "F", "Em"))
            )
        }
    }
}
