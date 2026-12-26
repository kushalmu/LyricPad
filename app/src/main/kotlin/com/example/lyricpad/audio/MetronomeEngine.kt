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

data class MetronomeState(
    val isRunning: Boolean = false,
    val bpm: Int = 96,
    val currentBeat: Int = 0
)

class MetronomeEngine {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val _state = MutableStateFlow(MetronomeState())
    val state: StateFlow<MetronomeState> = _state.asStateFlow()

    private var loopJob: Job? = null
    private val tapTimestamps = ArrayDeque<Long>()

    private val accentClick = generateClickPcm(freqHz = 1260.0, durationMs = 24, gain = 0.7f)
    private val subClick = generateClickPcm(freqHz = 880.0, durationMs = 18, gain = 0.48f)

    fun setBpm(bpm: Int) {
        _state.value = _state.value.copy(bpm = bpm.coerceIn(MIN_BPM, MAX_BPM))
    }

    fun recordTap(nowMs: Long = System.currentTimeMillis()): Int {
        if (tapTimestamps.isNotEmpty() && nowMs - tapTimestamps.last() > 2_000L) {
            tapTimestamps.clear()
        }
        tapTimestamps.addLast(nowMs)
        while (tapTimestamps.size > 6) {
            tapTimestamps.removeFirst()
        }
        val computed = calculateBpmFromTaps(tapTimestamps)
        if (computed != null) {
            _state.value = _state.value.copy(bpm = computed)
        }
        return _state.value.bpm
    }

    fun toggle(bpm: Int = _state.value.bpm) {
        if (_state.value.isRunning) {
            stop()
        } else {
            start(bpm)
        }
    }

    fun start(bpm: Int = _state.value.bpm) {
        stop()
        val clamped = bpm.coerceIn(MIN_BPM, MAX_BPM)
        _state.value = MetronomeState(isRunning = true, bpm = clamped, currentBeat = 1)
        loopJob = scope.launch {
            var beatIndex = 0
            while (isActive) {
                val activeBpm = _state.value.bpm
                val beatNumber = (beatIndex % 4) + 1
                _state.value = _state.value.copy(currentBeat = beatNumber)
                playClick(isAccent = beatNumber == 1)
                beatIndex++
                val intervalMs = (60_000L / activeBpm).coerceAtLeast(220L)
                delay(intervalMs)
            }
        }
    }

    fun stop() {
        loopJob?.cancel()
        loopJob = null
        _state.value = _state.value.copy(isRunning = false, currentBeat = 0)
    }

    private fun playClick(isAccent: Boolean) {
        val rawPcm = if (isAccent) accentClick else subClick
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
                        .setUsage(AudioAttributes.USAGE_MEDIA)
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
            scope.launch {
                delay(90L)
                runCatching {
                    track.stop()
                    track.release()
                }
            }
        }
    }

    companion object {
        const val MIN_BPM = 45
        const val MAX_BPM = 200
        private const val SAMPLE_RATE = 22_050

        fun calculateBpmFromTaps(taps: List<Long>): Int? {
            if (taps.size < 2) return null
            var sumIntervals = 0L
            for (i in 1 until taps.size) {
                sumIntervals += (taps[i] - taps[i - 1]).coerceAtLeast(1L)
            }
            val avgInterval = sumIntervals.toDouble() / (taps.size - 1).toDouble()
            if (avgInterval <= 0.0) return null
            return (60_000.0 / avgInterval).roundToInt().coerceIn(MIN_BPM, MAX_BPM)
        }

        private fun generateClickPcm(freqHz: Double, durationMs: Int, gain: Float): ShortArray {
            val count = (SAMPLE_RATE * durationMs) / 1000
            return ShortArray(count) { i ->
                val t = i.toDouble() / SAMPLE_RATE.toDouble()
                val envelope = exp(-t * 140.0)
                val sample = sin(2.0 * PI * freqHz * t) * envelope * gain
                (sample * Short.MAX_VALUE).roundToInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
        }
    }
}
