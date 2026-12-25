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
    private val recorderLock = Any()

    private val _state = MutableStateFlow(RecordingState())
    override val state: StateFlow<RecordingState> = _state.asStateFlow()

    @Volatile
    private var mediaRecorder: MediaRecorder? = null
    private var activeTempFile: File? = null
    private var activeDraftId: String? = null
    private var startTimeMs: Long = 0L
    private var meterJob: Job? = null
    private val rawSamples = mutableListOf<Int>()

    override fun startRecording(draftId: String): Boolean {
        synchronized(recorderLock) {
            if (_state.value.isRecording) return false

            val tempFile = audioFileStore.createPendingTempFile()
            val recorder = createMediaRecorder()

            return try {
                recorder.apply {
                    setAudioSource(MediaRecorder.AudioSource.MIC)
                    setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                    setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                    setAudioSamplingRate(44_100)
                    setAudioEncodingBitRate(96_000)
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
                    liveLevels = List(36) { 12 },
                    errorMessage = null
                )

                meterJob?.cancel()
                meterJob = scope.launch {
                    while (isActive && _state.value.isRecording) {
                        val amplitude = synchronized(recorderLock) {
                            runCatching { mediaRecorder?.maxAmplitude ?: 0 }.getOrDefault(0)
                        }
                        val normalized = normalizeAmplitude(amplitude)
                        synchronized(recorderLock) {
                            rawSamples.add(normalized)
                            val elapsed = (System.currentTimeMillis() - startTimeMs).coerceAtLeast(0L)
                            _state.value = _state.value.copy(
                                elapsedMs = elapsed,
                                liveLevels = rawSamples.takeLast(44)
                            )
                        }
                        delay(60L)
                    }
                }
                true
            } catch (e: Exception) {
                runCatching { recorder.reset() }
                runCatching { recorder.release() }
                runCatching { tempFile.delete() }
                mediaRecorder = null
                activeTempFile = null
                activeDraftId = null
                _state.value = RecordingState(
                    errorMessage = e.localizedMessage ?: "Unable to start microphone recording"
                )
                false
            }
        }
    }

    override fun stopRecording(): RecordedTake? {
        meterJob?.cancel()
        meterJob = null

        val recorder: MediaRecorder?
        val tempFile: File?
        val draftId: String?
        val durationMs: Long
        val samplesCopy: List<Int>

        synchronized(recorderLock) {
            if (!_state.value.isRecording) return null
            recorder = mediaRecorder
            tempFile = activeTempFile
            draftId = activeDraftId
            durationMs = (System.currentTimeMillis() - startTimeMs).coerceAtLeast(0L)
            samplesCopy = downsampleWaveform(rawSamples, targetBars = 48)

            mediaRecorder = null
            activeTempFile = null
            activeDraftId = null
            rawSamples.clear()
        }

        val stoppedCleanly = try {
            recorder?.stop()
            true
        } catch (_: RuntimeException) {
            // Very short clips (<300ms) can throw RuntimeException on MediaRecorder.stop().
            false
        } catch (_: Exception) {
            false
        } finally {
            runCatching { recorder?.reset() }
            runCatching { recorder?.release() }
        }

        if (!stoppedCleanly || tempFile == null || draftId == null) {
            runCatching { tempFile?.delete() }
            _state.value = RecordingState(
                errorMessage = "Recording too short — hold at least 1 second to save."
            )
            return null
        }

        val committedName = runCatching {
            audioFileStore.commitTempRecording(tempFile, draftId)
        }.getOrNull()

        if (committedName == null) {
            runCatching { tempFile.delete() }
            _state.value = RecordingState(
                errorMessage = "Could not finalize audio file on device storage."
            )
            return null
        }

        _state.value = RecordingState()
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
        return (12 + (sqrt(ratio) * 88.0)).roundToInt().coerceIn(10, 100)
    }

    companion object {
        fun downsampleWaveform(samples: List<Int>, targetBars: Int = 48): List<Int> {
            if (samples.isEmpty()) return List(targetBars) { 20 }
            if (samples.size <= targetBars) {
                if (samples.size == targetBars) return samples
                val padded = ArrayList<Int>(targetBars)
                for (i in 0 until targetBars) {
                    val idx = ((i.toFloat() / targetBars) * samples.size).toInt().coerceIn(0, samples.lastIndex)
                    padded.add(samples[idx])
                }
                return padded
            }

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
