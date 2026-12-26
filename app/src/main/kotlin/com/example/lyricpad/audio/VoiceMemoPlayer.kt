package com.example.lyricpad.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.PlaybackParams
import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.PresetReverb
import com.example.lyricpad.data.model.AudioFxPreset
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

data class PlaybackState(
    val activeDraftId: String? = null,
    val activeFileName: String? = null,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val isLooping: Boolean = false,
    val playbackSpeed: Float = 1.0f,
    val fxPreset: AudioFxPreset = AudioFxPreset.RAW,
    val errorMessage: String? = null
) {
    val progress: Float
        get() = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f
}

class VoiceMemoPlayer(
    context: Context,
    private val audioFileStore: AudioFileStore
) : AudioPlayerController {
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _state = MutableStateFlow(PlaybackState())
    override val state: StateFlow<PlaybackState> = _state.asStateFlow()

    private var mediaPlayer: MediaPlayer? = null
    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var presetReverb: PresetReverb? = null
    private var loadedFileName: String? = null
    private var progressJob: Job? = null
    private var focusRequest: AudioFocusRequest? = null
    private var rangeEndLimitMs: Long? = null

    private val focusChangeListener = AudioManager.OnAudioFocusChangeListener { change ->
        when (change) {
            AudioManager.AUDIOFOCUS_LOSS,
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> pause()
        }
    }

    override fun togglePlayPause(draftId: String, audioFileName: String, fallbackDurationMs: Long) {
        rangeEndLimitMs = null
        val current = _state.value
        if (current.activeDraftId == draftId && loadedFileName == audioFileName && mediaPlayer != null) {
            if (current.isPlaying) pause() else resume()
            return
        }

        val file = audioFileStore.getAudioFile(audioFileName)
        if (!file.exists()) {
            _state.value = PlaybackState(
                isLooping = current.isLooping,
                playbackSpeed = current.playbackSpeed,
                fxPreset = current.fxPreset,
                errorMessage = "Audio file not found on device"
            )
            return
        }

        startPlayingFile(draftId, audioFileName, file, fallbackDurationMs)
    }

    override fun playRange(
        draftId: String,
        audioFileName: String,
        startMs: Long,
        endMs: Long,
        fallbackDurationMs: Long
    ) {
        val clampedStart = startMs.coerceAtLeast(0L)
        val clampedEnd = endMs.coerceAtLeast(clampedStart + 250L)
        rangeEndLimitMs = clampedEnd

        val current = _state.value
        val player = mediaPlayer
        if (player != null && current.activeDraftId == draftId && loadedFileName == audioFileName) {
            val total = runCatching { player.duration.toLong() }.getOrDefault(0L)
                .takeIf { it > 0L } ?: fallbackDurationMs
            runCatching {
                player.seekTo(clampedStart.toInt().coerceAtMost(total.toInt().coerceAtLeast(0)))
                requestAudioFocus()
                player.playbackParams = PlaybackParams().setSpeed(current.playbackSpeed)
                if (!player.isPlaying) player.start()
            }
            _state.value = _state.value.copy(
                isPlaying = true,
                positionMs = clampedStart,
                durationMs = total,
                errorMessage = null
            )
            startProgressTicker()
            return
        }

        val file = audioFileStore.getAudioFile(audioFileName)
        if (!file.exists()) {
            rangeEndLimitMs = null
            _state.value = PlaybackState(
                isLooping = current.isLooping,
                playbackSpeed = current.playbackSpeed,
                fxPreset = current.fxPreset,
                errorMessage = "Audio file not found on device"
            )
            return
        }
        val baseTotal = fallbackDurationMs.coerceAtLeast(clampedEnd).coerceAtLeast(1L)
        val initialFrac = (clampedStart.toFloat() / baseTotal.toFloat()).coerceIn(0f, 1f)
        startPlayingFile(
            draftId = draftId,
            audioFileName = audioFileName,
            file = file,
            fallbackDurationMs = fallbackDurationMs,
            initialFraction = initialFrac,
            autoStart = true
        )
    }

    override fun toggleLoop() {
        val nextLooping = !_state.value.isLooping
        runCatching { mediaPlayer?.isLooping = nextLooping }
        _state.value = _state.value.copy(isLooping = nextLooping)
    }

    override fun cyclePlaybackSpeed() {
        val nextSpeed = when (_state.value.playbackSpeed) {
            0.75f -> 1.0f
            1.0f -> 1.25f
            else -> 0.75f
        }
        val player = mediaPlayer
        if (player != null) {
            val wasPlaying = runCatching { player.isPlaying }.getOrDefault(false)
            runCatching {
                player.playbackParams = PlaybackParams().setSpeed(nextSpeed)
                if (!wasPlaying && player.isPlaying) {
                    player.pause()
                }
            }
        }
        _state.value = _state.value.copy(playbackSpeed = nextSpeed)
    }

    override fun setFxPreset(preset: AudioFxPreset) {
        _state.value = _state.value.copy(fxPreset = preset)
        applyFxToActiveSession(preset)
    }

    override fun seekToFraction(fraction: Float, draftId: String, audioFileName: String, fallbackDurationMs: Long) {
        val clamped = fraction.coerceIn(0f, 1f)
        val player = mediaPlayer
        if (player != null && _state.value.activeDraftId == draftId && loadedFileName == audioFileName) {
            val total = runCatching { player.duration.toLong() }.getOrDefault(0L)
                .takeIf { it > 0L } ?: fallbackDurationMs
            val targetMs = (total * clamped).toInt().coerceAtLeast(0)
            runCatching { player.seekTo(targetMs) }
            _state.value = _state.value.copy(positionMs = targetMs.toLong(), durationMs = total)
        } else {
            val file = audioFileStore.getAudioFile(audioFileName)
            if (file.exists()) {
                startPlayingFile(
                    draftId = draftId,
                    audioFileName = audioFileName,
                    file = file,
                    fallbackDurationMs = fallbackDurationMs,
                    initialFraction = clamped,
                    autoStart = false
                )
            }
        }
    }

    override fun seekToMs(positionMs: Long, draftId: String, audioFileName: String, fallbackDurationMs: Long) {
        val total = _state.value.durationMs.takeIf { it > 0L } ?: fallbackDurationMs.coerceAtLeast(1L)
        val fraction = (positionMs.toFloat() / total.toFloat()).coerceIn(0f, 1f)
        seekToFraction(fraction, draftId, audioFileName, fallbackDurationMs)
    }

    override fun stopIfDraft(draftId: String) {
        if (_state.value.activeDraftId == draftId) {
            stop()
        }
    }

    override fun pause() {
        val player = mediaPlayer ?: return
        if (runCatching { player.isPlaying }.getOrDefault(false)) {
            runCatching { player.pause() }
        }
        progressJob?.cancel()
        _state.value = _state.value.copy(
            isPlaying = false,
            positionMs = runCatching { player.currentPosition.toLong() }.getOrDefault(_state.value.positionMs)
        )
    }

    override fun stop() {
        progressJob?.cancel()
        progressJob = null
        releaseEffects()
        releasePlayer()
        abandonAudioFocus()
        loadedFileName = null
        _state.value = PlaybackState(
            isLooping = _state.value.isLooping,
            playbackSpeed = _state.value.playbackSpeed,
            fxPreset = _state.value.fxPreset
        )
    }

    override fun clearError() {
        if (_state.value.errorMessage != null) {
            _state.value = _state.value.copy(errorMessage = null)
        }
    }

    private fun resume() {
        val player = mediaPlayer ?: return
        requestAudioFocus()
        runCatching {
            player.playbackParams = PlaybackParams().setSpeed(_state.value.playbackSpeed)
            player.start()
        }
        _state.value = _state.value.copy(isPlaying = true, errorMessage = null)
        startProgressTicker()
    }

    private fun startPlayingFile(
        draftId: String,
        audioFileName: String,
        file: File,
        fallbackDurationMs: Long,
        initialFraction: Float = 0f,
        autoStart: Boolean = true
    ) {
        progressJob?.cancel()
        releaseEffects()
        releasePlayer()

        val keepLooping = _state.value.isLooping
        val keepSpeed = _state.value.playbackSpeed
        val keepFx = _state.value.fxPreset
        val player = MediaPlayer()
        try {
            player.setAudioAttributes(
                AudioAttributes.Builder()
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .build()
            )
            player.setDataSource(file.absolutePath)
            player.isLooping = keepLooping
            player.prepare()

            val totalMs = player.duration.toLong().takeIf { it > 0L } ?: fallbackDurationMs
            val startPosMs = (totalMs * initialFraction).toInt().coerceAtLeast(0)
            if (startPosMs > 0) {
                player.seekTo(startPosMs)
            }

            player.setOnCompletionListener {
                if (!player.isLooping) {
                    progressJob?.cancel()
                    runCatching { player.seekTo(0) }
                    abandonAudioFocus()
                    _state.value = _state.value.copy(
                        isPlaying = false,
                        positionMs = 0L
                    )
                }
            }

            mediaPlayer = player
            loadedFileName = audioFileName
            attachEffects(player.audioSessionId, keepFx)

            if (autoStart) {
                requestAudioFocus()
                runCatching { player.playbackParams = PlaybackParams().setSpeed(keepSpeed) }
                player.start()
                _state.value = PlaybackState(
                    activeDraftId = draftId,
                    activeFileName = audioFileName,
                    isPlaying = true,
                    positionMs = startPosMs.toLong(),
                    durationMs = totalMs,
                    isLooping = keepLooping,
                    playbackSpeed = keepSpeed,
                    fxPreset = keepFx
                )
                startProgressTicker()
            } else {
                _state.value = PlaybackState(
                    activeDraftId = draftId,
                    activeFileName = audioFileName,
                    isPlaying = false,
                    positionMs = startPosMs.toLong(),
                    durationMs = totalMs,
                    isLooping = keepLooping,
                    playbackSpeed = keepSpeed,
                    fxPreset = keepFx
                )
            }
        } catch (e: Exception) {
            runCatching { player.release() }
            mediaPlayer = null
            loadedFileName = null
            _state.value = PlaybackState(
                isLooping = keepLooping,
                playbackSpeed = keepSpeed,
                fxPreset = keepFx,
                errorMessage = e.localizedMessage ?: "Unable to play audio clip"
            )
        }
    }

    private fun attachEffects(sessionId: Int, preset: AudioFxPreset) {
        runCatching {
            equalizer = Equalizer(0, sessionId).apply { enabled = preset != AudioFxPreset.RAW }
        }
        runCatching {
            bassBoost = BassBoost(0, sessionId).apply { enabled = false }
        }
        runCatching {
            presetReverb = PresetReverb(0, sessionId).apply { enabled = false }
        }
        applyFxToActiveSession(preset)
    }

    private fun applyFxToActiveSession(preset: AudioFxPreset) {
        val eq = equalizer
        val bass = bassBoost
        val reverb = presetReverb

        runCatching {
            when (preset) {
                AudioFxPreset.RAW -> {
                    eq?.enabled = false
                    bass?.enabled = false
                    reverb?.enabled = false
                }
                AudioFxPreset.WARM -> {
                    eq?.let {
                        it.enabled = true
                        val range = it.bandLevelRange
                        val low = (range[1] * 0.45f).toInt().toShort()
                        val high = (range[0] * 0.25f).toInt().toShort()
                        val bands = it.numberOfBands.toInt()
                        for (b in 0 until bands) {
                            val level = if (b < bands / 2) low else high
                            it.setBandLevel(b.toShort(), level)
                        }
                    }
                    bass?.let {
                        it.enabled = true
                        it.setStrength(450)
                    }
                    reverb?.let {
                        it.enabled = true
                        it.preset = PresetReverb.PRESET_SMALLROOM
                    }
                }
                AudioFxPreset.CRISP -> {
                    eq?.let {
                        it.enabled = true
                        val range = it.bandLevelRange
                        val cut = (range[0] * 0.25f).toInt().toShort()
                        val boost = (range[1] * 0.65f).toInt().toShort()
                        val bands = it.numberOfBands.toInt()
                        for (b in 0 until bands) {
                            val level = if (b == 0) cut else if (b >= bands / 2) boost else 0.toShort()
                            it.setBandLevel(b.toShort(), level)
                        }
                    }
                    bass?.enabled = false
                    reverb?.let {
                        it.enabled = true
                        it.preset = PresetReverb.PRESET_PLATE
                    }
                }
                AudioFxPreset.LOFI -> {
                    eq?.let {
                        it.enabled = true
                        val range = it.bandLevelRange
                        val cut = (range[0] * 0.75f).toInt().toShort()
                        val mid = (range[1] * 0.40f).toInt().toShort()
                        val bands = it.numberOfBands.toInt()
                        for (b in 0 until bands) {
                            val level = if (b == 0 || b == bands - 1) cut else mid
                            it.setBandLevel(b.toShort(), level)
                        }
                    }
                    bass?.enabled = false
                    reverb?.enabled = false
                }
                AudioFxPreset.HALL -> {
                    eq?.enabled = false
                    bass?.enabled = false
                    reverb?.let {
                        it.enabled = true
                        it.preset = PresetReverb.PRESET_LARGEHALL
                    }
                }
            }
        }
    }

    private fun releaseEffects() {
        runCatching { equalizer?.release() }
        runCatching { bassBoost?.release() }
        runCatching { presetReverb?.release() }
        equalizer = null
        bassBoost = null
        presetReverb = null
    }

    private fun startProgressTicker() {
        progressJob?.cancel()
        progressJob = scope.launch {
            while (isActive) {
                val player = mediaPlayer ?: break
                val playing = runCatching { player.isPlaying }.getOrDefault(false)
                val pos = runCatching { player.currentPosition.toLong() }.getOrDefault(0L)
                val dur = runCatching { player.duration.toLong() }.getOrDefault(_state.value.durationMs)
                val limitMs = rangeEndLimitMs
                if (limitMs != null && pos >= limitMs) {
                    rangeEndLimitMs = null
                    runCatching { player.pause() }
                    abandonAudioFocus()
                    _state.value = _state.value.copy(
                        isPlaying = false,
                        positionMs = limitMs.coerceAtMost(dur.coerceAtLeast(limitMs)),
                        durationMs = dur.coerceAtLeast(_state.value.durationMs)
                    )
                    break
                }
                _state.value = _state.value.copy(
                    isPlaying = playing,
                    positionMs = pos,
                    durationMs = dur.coerceAtLeast(_state.value.durationMs)
                )
                if (!playing) break
                delay(45L)
            }
        }
    }

    private fun releasePlayer() {
        runCatching { mediaPlayer?.release() }
        mediaPlayer = null
    }

    private fun requestAudioFocus() {
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
            .build()
        val request = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
            .setAudioAttributes(attrs)
            .setOnAudioFocusChangeListener(focusChangeListener)
            .build()
        focusRequest = request
        audioManager.requestAudioFocus(request)
    }

    private fun abandonAudioFocus() {
        focusRequest?.let { audioManager.abandonAudioFocusRequest(it) }
        focusRequest = null
    }
}
