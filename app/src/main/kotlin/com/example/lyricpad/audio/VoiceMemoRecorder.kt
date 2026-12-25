package com.example.lyricpad.audio

import android.content.Context
import android.media.MediaRecorder
import android.os.Build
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
import java.io.File
import kotlin.math.roundToInt
import kotlin.math.sqrt

data class RecordingState(
    val isRecording: Boolean = false,
    val draftId: String? = null,
    val elapsedMs: Long = 0L,
    val liveLevels: List<Int> = emptyList(),
    val errorMessage: String? = null
)

data class RecordedTake(
    val fileName: String,
    val durationMs: Long,
    val waveformSamples: List<Int>
)

class VoiceMemoRecorder(
    private val context: Context,
    private val audioFileStore: AudioFileStore
) : AudioRecorderController {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _state = MutableStateFlow(RecordingState())
    override val state: StateFlow<RecordingState> = _state.asStateFlow()

    private var mediaRecorder: MediaRecorder? = null
    private var activeTempFile: File? = null
    private var activeDraftId: String? = null
    private var startTimeMs: Long = 0L
    private var meterJob: Job? = null
    private val rawSamples = mutableListOf<Int>()

    override fun startRecording(draftId: String): Boolean {
        if (_state.value.isRecording) return false

        val tempFile = audioFileStore.createPendingTempFile()
        val recorder = createMediaRecorder()

        return try {
            recorder.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioSamplingRate(44_100)
                setAudioEncodingBitRate(128_000)
                setAudioChannels(1)
                setOutputFile(tempFile.absolutePath)
                prepare()
                start()
            }

            mediaRecorder = recorder
            activeTempFile = tempFile
            activeDraftId = draftId
            startTimeMs = System.currentTimeMillis()
            rawSamples.clear()

            _state.value = RecordingState(
                isRecording = true,
                draftId = draftId,
                elapsedMs = 0L,
                liveLevels = emptyList(),
                errorMessage = null
            )

            meterJob?.cancel()
            meterJob = scope.launch {
                while (isActive && _state.value.isRecording) {
                    val amplitude = runCatching { mediaRecorder?.maxAmplitude ?: 0 }.getOrDefault(0)
                    val normalized = normalizeAmplitude(amplitude)
                    rawSamples.add(normalized)
                    val elapsed = (System.currentTimeMillis() - startTimeMs).coerceAtLeast(0L)
                    _state.value = _state.value.copy(
                        elapsedMs = elapsed,
                        liveLevels = rawSamples.takeLast(44)
                    )
                    delay(65L)
                }
            }
            true
        } catch (e: Exception) {
            runCatching { recorder.release() }
            tempFile.delete()
            mediaRecorder = null
            activeTempFile = null
            activeDraftId = null
            _state.value = RecordingState(
                errorMessage = e.localizedMessage ?: "Unable to start microphone recording"
            )
            false
        }
    }

    override fun stopRecording(): RecordedTake? {
        if (!_state.value.isRecording) return null

        meterJob?.cancel()
        meterJob = null

        val recorder = mediaRecorder
        val tempFile = activeTempFile
        val draftId = activeDraftId
        val durationMs = (System.currentTimeMillis() - startTimeMs).coerceAtLeast(0L)

        mediaRecorder = null
        activeTempFile = null
        activeDraftId = null

        val stoppedCleanly = try {
            recorder?.stop()
            true
        } catch (_: Exception) {
            false
        } finally {
            runCatching { recorder?.release() }
        }

        val samplesCopy = downsampleWaveform(rawSamples, targetBars = 48)
        rawSamples.clear()
        _state.value = RecordingState()

        if (!stoppedCleanly || tempFile == null || draftId == null) {
            tempFile?.delete()
            return null
        }

        val committedName = audioFileStore.commitTempRecording(tempFile, draftId) ?: return null
        return RecordedTake(
            fileName = committedName,
            durationMs = durationMs.coerceAtLeast(500L),
            waveformSamples = samplesCopy
        )
    }

    override fun clearError() {
        if (_state.value.errorMessage != null) {
            _state.value = _state.value.copy(errorMessage = null)
        }
    }

    private fun createMediaRecorder(): MediaRecorder =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MediaRecorder(context)
        } else {
            @Suppress("DEPRECATION")
            MediaRecorder()
        }

    private fun normalizeAmplitude(maxAmplitude: Int): Int {
        if (maxAmplitude <= 0) return 10
        val ratio = (maxAmplitude.toDouble() / 32767.0).coerceIn(0.0, 1.0)
        // Square-root curve keeps soft humming clearly visible in the waveform.
        return (12 + (sqrt(ratio) * 88.0)).roundToInt().coerceIn(10, 100)
    }

    companion object {
        fun downsampleWaveform(samples: List<Int>, targetBars: Int = 48): List<Int> {
            if (samples.isEmpty()) return List(targetBars) { 20 }
            if (samples.size <= targetBars) return samples

            val result = ArrayList<Int>(targetBars)
            val step = samples.size.toDouble() / targetBars.toDouble()
            for (i in 0 until targetBars) {
                val start = (i * step).toInt().coerceIn(0, samples.lastIndex)
                val end = (((i + 1) * step).toInt()).coerceIn(start + 1, samples.size)
                var peak = 12
                for (j in start until end) {
                    if (samples[j] > peak) peak = samples[j]
                }
                result.add(peak)
            }
            return result
        }
    }
}
