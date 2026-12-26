package com.example.lyricpad.audio

import com.example.lyricpad.data.model.AudioFxPreset
import kotlinx.coroutines.flow.StateFlow

interface AudioRecorderController {
    val state: StateFlow<RecordingState>
    fun startRecording(draftId: String): Boolean
    fun stopRecording(): RecordedTake?
    fun clearError()
}

interface AudioPlayerController {
    val state: StateFlow<PlaybackState>
    fun togglePlayPause(draftId: String, audioFileName: String, fallbackDurationMs: Long = 0L)
    fun playRange(
        draftId: String,
        audioFileName: String,
        startMs: Long,
        endMs: Long,
        fallbackDurationMs: Long = 0L
    )
    fun toggleLoop()
    fun cyclePlaybackSpeed()
    fun setFxPreset(preset: AudioFxPreset)
    fun seekToFraction(fraction: Float, draftId: String, audioFileName: String, fallbackDurationMs: Long = 0L)
    fun seekToMs(positionMs: Long, draftId: String, audioFileName: String, fallbackDurationMs: Long = 0L)
    fun stopIfDraft(draftId: String)
    fun pause()
    fun stop()
    fun clearError()
}
