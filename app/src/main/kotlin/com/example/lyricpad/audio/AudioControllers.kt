package com.example.lyricpad.audio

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
    fun toggleLoop()
    fun cyclePlaybackSpeed()
    fun seekToFraction(fraction: Float, draftId: String, audioFileName: String, fallbackDurationMs: Long = 0L)
    fun stopIfDraft(draftId: String)
    fun pause()
    fun stop()
    fun clearError()
}
