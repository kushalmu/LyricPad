package com.example.lyricpad.audio

import android.media.AudioAttributes
import android.media.MediaPlayer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class BackingTrackState(
    val activeDraftId: String? = null,
    val fileName: String? = null,
    val isPlaying: Boolean = false,
    val volume: Float = 0.65f,
    val syncWithRecord: Boolean = true
)

class BackingTrackPlayer(
    private val audioFileStore: AudioFileStore
) {
    private val _state = MutableStateFlow(BackingTrackState())
    val state: StateFlow<BackingTrackState> = _state.asStateFlow()

    private var player: MediaPlayer? = null
    private var loadedFile: String? = null

    fun toggleBeat(draftId: String, fileName: String, volume: Float) {
        val current = _state.value
        if (current.activeDraftId == draftId && loadedFile == fileName && player != null) {
            if (current.isPlaying) {
                pause()
            } else {
                runCatching {
                    player?.setVolume(volume, volume)
                    player?.start()
                    _state.value = _state.value.copy(isPlaying = true, volume = volume)
                }
            }
            return
        }
        startBeat(draftId, fileName, volume)
    }

    fun startBeatFromBeginningIfEnabled(draftId: String, fileName: String?, volume: Float) {
        if (fileName.isNullOrBlank() || !_state.value.syncWithRecord) return
        startBeat(draftId, fileName, volume)
    }

    fun playSyncedBeatIfEnabled(draftId: String, fileName: String?, volume: Float, positionMs: Long = 0L) {
        if (fileName.isNullOrBlank() || !_state.value.syncWithRecord) return
        val current = _state.value
        val existing = player
        if (current.activeDraftId == draftId && loadedFile == fileName && existing != null) {
            runCatching {
                val dur = existing.duration.toLong().coerceAtLeast(1L)
                existing.seekTo((positionMs % dur).toInt().coerceAtLeast(0))
                existing.setVolume(volume.coerceIn(0f, 1f), volume.coerceIn(0f, 1f))
                if (!existing.isPlaying) existing.start()
                _state.value = _state.value.copy(isPlaying = true, volume = volume.coerceIn(0f, 1f))
            }
        } else {
            startBeat(draftId, fileName, volume, initialPositionMs = positionMs)
        }
    }

    fun pauseBeatIfSynced() {
        if (_state.value.syncWithRecord && _state.value.isPlaying) {
            pause()
        }
    }

    fun seekBeatIfPlaying(positionMs: Long) {
        val existing = player ?: return
        if (!_state.value.syncWithRecord || !_state.value.isPlaying) return
        runCatching {
            val dur = existing.duration.toLong().coerceAtLeast(1L)
            existing.seekTo((positionMs % dur).toInt().coerceAtLeast(0))
        }
    }

    fun toggleSyncWithRecord() {
        _state.value = _state.value.copy(syncWithRecord = !_state.value.syncWithRecord)
    }

    fun setVolume(volume: Float) {
        val clamped = volume.coerceIn(0f, 1f)
        runCatching { player?.setVolume(clamped, clamped) }
        _state.value = _state.value.copy(volume = clamped)
    }

    fun pause() {
        runCatching {
            if (player?.isPlaying == true) player?.pause()
        }
        _state.value = _state.value.copy(isPlaying = false)
    }

    fun stop() {
        runCatching { player?.release() }
        player = null
        loadedFile = null
        _state.value = BackingTrackState(
            volume = _state.value.volume,
            syncWithRecord = _state.value.syncWithRecord
        )
    }

    private fun startBeat(draftId: String, fileName: String, volume: Float, initialPositionMs: Long = 0L) {
        stop()
        val file = audioFileStore.getAudioFile(fileName)
        if (!file.exists()) return
        val clampedVol = volume.coerceIn(0f, 1f)
        val mp = MediaPlayer()
        try {
            mp.setAudioAttributes(
                AudioAttributes.Builder()
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .build()
            )
            mp.setDataSource(file.absolutePath)
            mp.isLooping = true
            mp.setVolume(clampedVol, clampedVol)
            mp.prepare()
            if (initialPositionMs > 0L) {
                val dur = mp.duration.toLong().coerceAtLeast(1L)
                mp.seekTo((initialPositionMs % dur).toInt().coerceAtLeast(0))
            }
            mp.start()
            player = mp
            loadedFile = fileName
            _state.value = _state.value.copy(
                activeDraftId = draftId,
                fileName = fileName,
                isPlaying = true,
                volume = clampedVol
            )
        } catch (_: Exception) {
            runCatching { mp.release() }
        }
    }
}
