package com.example.lyricpad.ui.editor

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.lyricpad.audio.AudioEditorEngine
import com.example.lyricpad.audio.AudioFileStore
import com.example.lyricpad.audio.AudioPlayerController
import com.example.lyricpad.audio.AudioRecorderController
import com.example.lyricpad.audio.BackingTrackPlayer
import com.example.lyricpad.audio.BackingTrackState
import com.example.lyricpad.audio.ChordProgression
import com.example.lyricpad.audio.ChordSynthEngine
import com.example.lyricpad.audio.MetronomeEngine
import com.example.lyricpad.audio.MetronomeState
import com.example.lyricpad.audio.PlaybackState
import com.example.lyricpad.audio.RecordingState
import com.example.lyricpad.audio.SoundEffectsEngine
import com.example.lyricpad.audio.UiSound
import com.example.lyricpad.data.AppPreferences
import com.example.lyricpad.data.DraftRepository
import com.example.lyricpad.data.EditorFontChoice
import com.example.lyricpad.data.LineSpacingChoice
import com.example.lyricpad.data.LyricAlignChoice
import com.example.lyricpad.data.PreferencesStore
import com.example.lyricpad.data.model.AudioFxPreset
import com.example.lyricpad.data.model.AudioMarker
import com.example.lyricpad.data.model.Draft
import com.example.lyricpad.data.model.formatClockDurationMs
import com.example.lyricpad.ui.theme.AppThemeStyle
import com.example.lyricpad.util.LineRhymeInfo
import com.example.lyricpad.util.OfflineRhymeSuggester
import com.example.lyricpad.util.RhymeDetector
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class SaveStatus {
    IDLE,
    SAVING,
    SAVED
}

enum class EditorTab(val label: String) {
    WRITE("Write"),
    AUDIO("Audio"),
    CRAFT("Craft")
}

data class EditorUiState(
    val draft: Draft = Draft(),
    val title: String = "",
    val lyrics: String = "",
    val bpm: Int = 96,
    val songKey: String = "Am",
    val capo: Int = 0,
    val fxPreset: AudioFxPreset = AudioFxPreset.RAW,
    val markers: List<AudioMarker> = emptyList(),
    val backingVolume: Float = 0.65f,
    val isLoaded: Boolean = false,
    val saveStatus: SaveStatus = SaveStatus.IDLE,
    val activeTab: EditorTab = EditorTab.WRITE,
    val isToolsExpanded: Boolean = true,
    val showSyllables: Boolean = false,
    val showRhymes: Boolean = false,
    val isTrimMode: Boolean = false,
    val trimStartFraction: Float = 0.08f,
    val trimEndFraction: Float = 0.92f,
    val trimErrorShakeTick: Int = 0,
    val isProcessingAudio: Boolean = false,
    val rhymeAnalysis: List<LineRhymeInfo> = emptyList(),
    val rhymeSuggestions: Pair<String, List<String>>? = null,
    val activePlayingChord: String? = null,
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    val isTeleprompterActive: Boolean = false,
    val preferences: AppPreferences = AppPreferences(),
    val recordingState: RecordingState = RecordingState(),
    val playbackState: PlaybackState = PlaybackState(),
    val backingTrackState: BackingTrackState = BackingTrackState(),
    val metronomeState: MetronomeState = MetronomeState(),
    val toastMessage: String? = null,
    val celebrationTick: Int = 0,
    val showReplaceAudioDialog: Boolean = false,
    val showDeleteAudioDialog: Boolean = false,
    val showDeleteDraftDialog: Boolean = false
)

class EditorViewModel(
    private val draftId: String,
    private val repository: DraftRepository,
    private val recorder: AudioRecorderController,
    private val player: AudioPlayerController,
    private val backingPlayer: BackingTrackPlayer? = null,
    private val audioEditor: AudioEditorEngine? = null,
    private val audioFileStore: AudioFileStore? = null,
    private val metronome: MetronomeEngine = MetronomeEngine(),
    private val chordSynth: ChordSynthEngine = ChordSynthEngine(),
    private val preferencesStore: PreferencesStore? = null,
    private val soundEffects: SoundEffectsEngine? = null,
    private val autosaveDebounceMs: Long = 500L
) : ViewModel() {

    private data class LocalEditorFields(
        val draft: Draft = Draft(),
        val title: String = "",
        val lyrics: String = "",
        val bpm: Int = 96,
        val songKey: String = "Am",
        val capo: Int = 0,
        val fxPreset: AudioFxPreset = AudioFxPreset.RAW,
        val markers: List<AudioMarker> = emptyList(),
        val backingVolume: Float = 0.65f,
        val isLoaded: Boolean = false,
        val saveStatus: SaveStatus = SaveStatus.IDLE,
        val activeTab: EditorTab = EditorTab.WRITE,
        val isToolsExpanded: Boolean = true,
        val showSyllables: Boolean = false,
        val showRhymes: Boolean = false,
        val isTrimMode: Boolean = false,
        val trimStartFraction: Float = 0.08f,
        val trimEndFraction: Float = 0.92f,
        val trimErrorShakeTick: Int = 0,
        val isProcessingAudio: Boolean = false,
        val rhymeAnalysis: List<LineRhymeInfo> = emptyList(),
        val rhymeSuggestions: Pair<String, List<String>>? = null,
        val canUndo: Boolean = false,
        val canRedo: Boolean = false,
        val isTeleprompterActive: Boolean = false,
        val toastMessage: String? = null,
        val celebrationTick: Int = 0,
        val showReplaceAudioDialog: Boolean = false,
        val showDeleteAudioDialog: Boolean = false,
        val showDeleteDraftDialog: Boolean = false
    )

    private val fields = MutableStateFlow(LocalEditorFields(draft = Draft(id = draftId)))
    private val fallbackPrefs = MutableStateFlow(AppPreferences())
    private val prefsFlow: StateFlow<AppPreferences> = preferencesStore?.state ?: fallbackPrefs
    private val fallbackBacking = MutableStateFlow(BackingTrackState())
    private val backingFlow: StateFlow<BackingTrackState> = backingPlayer?.state ?: fallbackBacking

    private var autosaveJob: Job? = null
    private var toastJob: Job? = null
    private var isDeletedByUser = false
    private var replaceActiveOnNextRecord = false

    private val undoStack = ArrayDeque<String>()
    private val redoStack = ArrayDeque<String>()

    private data class EngineSnapshot(
        val rec: RecordingState,
        val play: PlaybackState,
        val metro: MetronomeState,
        val chord: String?,
        val beat: BackingTrackState
    )

    private val engineFlow = combine(
        recorder.state,
        player.state,
        metronome.state,
        chordSynth.activeChord,
        backingFlow
    ) { rec, play, metro, chord, beat ->
        EngineSnapshot(rec, play, metro, chord, beat)
    }

    val uiState: StateFlow<EditorUiState> = combine(
        fields,
        engineFlow,
        prefsFlow
    ) { local, engine, prefs ->
        EditorUiState(
            draft = local.draft,
            title = local.title,
            lyrics = local.lyrics,
            bpm = local.bpm,
            songKey = local.songKey,
            capo = local.capo,
            fxPreset = local.fxPreset,
            markers = local.markers,
            backingVolume = local.backingVolume,
            isLoaded = local.isLoaded,
            saveStatus = local.saveStatus,
            activeTab = local.activeTab,
            isToolsExpanded = local.isToolsExpanded,
            showSyllables = local.showSyllables,
            showRhymes = local.showRhymes,
            isTrimMode = local.isTrimMode,
            trimStartFraction = local.trimStartFraction,
            trimEndFraction = local.trimEndFraction,
            trimErrorShakeTick = local.trimErrorShakeTick,
            isProcessingAudio = local.isProcessingAudio,
            rhymeAnalysis = local.rhymeAnalysis,
            rhymeSuggestions = local.rhymeSuggestions,
            activePlayingChord = engine.chord,
            canUndo = local.canUndo,
            canRedo = local.canRedo,
            isTeleprompterActive = local.isTeleprompterActive,
            preferences = prefs,
            recordingState = engine.rec,
            playbackState = engine.play,
            backingTrackState = engine.beat,
            metronomeState = engine.metro,
            toastMessage = local.toastMessage,
            celebrationTick = local.celebrationTick,
            showReplaceAudioDialog = local.showReplaceAudioDialog,
            showDeleteAudioDialog = local.showDeleteAudioDialog,
            showDeleteDraftDialog = local.showDeleteDraftDialog
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = EditorUiState()
    )

    init {
        recorder.clearError()
        player.clearError()
        viewModelScope.launch {
            val loaded = repository.createOrLoadDraft(draftId)
            metronome.setBpm(loaded.bpm)
            player.setFxPreset(loaded.fxPreset)
            fields.value = fields.value.copy(
                draft = loaded,
                title = loaded.title,
                lyrics = loaded.lyrics,
                bpm = loaded.bpm,
                songKey = loaded.songKey,
                capo = loaded.capo,
                fxPreset = loaded.fxPreset,
                markers = loaded.markers,
                backingVolume = loaded.backingVolume,
                rhymeAnalysis = RhymeDetector.analyzeLines(loaded.lyrics),
                rhymeSuggestions = OfflineRhymeSuggester.suggestForLastLine(loaded.lyrics),
                isLoaded = true,
                saveStatus = if (loaded.isMeaningfullyEmpty()) SaveStatus.IDLE else SaveStatus.SAVED
            )
        }

        // Auto-pause synced backing beat whenever active vocal playback stops or finishes a range preview
        viewModelScope.launch {
            var wasPlaying = false
            player.state.collect { st ->
                val activeHere = st.activeDraftId == draftId
                if (wasPlaying && (!st.isPlaying || !activeHere)) {
                    backingPlayer?.pauseBeatIfSynced()
                }
                wasPlaying = activeHere && st.isPlaying
            }
        }
    }

    fun onTabChange(tab: EditorTab) {
        soundEffects?.play(UiSound.TAP)
        fields.value = fields.value.copy(activeTab = tab)
    }

    fun onToggleToolsDrawer() {
        soundEffects?.play(UiSound.TAP)
        fields.value = fields.value.copy(isToolsExpanded = !fields.value.isToolsExpanded)
    }

    fun onToggleSyllables() {
        soundEffects?.play(UiSound.POP)
        fields.value = fields.value.copy(showSyllables = !fields.value.showSyllables)
    }

    fun onToggleRhymes() {
        soundEffects?.play(UiSound.POP)
        val next = !fields.value.showRhymes
        fields.value = fields.value.copy(
            showRhymes = next,
            rhymeAnalysis = if (next) RhymeDetector.analyzeLines(fields.value.lyrics) else fields.value.rhymeAnalysis,
            rhymeSuggestions = if (next) OfflineRhymeSuggester.suggestForLastLine(fields.value.lyrics) else null
        )
    }

    fun onToggleTeleprompter() {
        soundEffects?.play(UiSound.POP)
        fields.value = fields.value.copy(isTeleprompterActive = !fields.value.isTeleprompterActive)
    }

    fun onTitleChange(newTitle: String) {
        if (!fields.value.isLoaded) return
        fields.value = fields.value.copy(title = newTitle, saveStatus = SaveStatus.SAVING)
        scheduleAutosave()
    }

    fun onLyricsChange(newLyrics: String, recordHistory: Boolean = true) {
        if (!fields.value.isLoaded) return
        val current = fields.value.lyrics
        if (recordHistory && newLyrics != current) {
            if (undoStack.lastOrNull() != current) {
                undoStack.addLast(current)
                if (undoStack.size > 40) undoStack.removeFirst()
            }
            redoStack.clear()
        }
        val showRhymes = fields.value.showRhymes
        fields.value = fields.value.copy(
            lyrics = newLyrics,
            rhymeAnalysis = if (showRhymes) RhymeDetector.analyzeLines(newLyrics) else fields.value.rhymeAnalysis,
            rhymeSuggestions = if (showRhymes) OfflineRhymeSuggester.suggestForLastLine(newLyrics) else null,
            canUndo = undoStack.isNotEmpty(),
            canRedo = redoStack.isNotEmpty(),
            saveStatus = SaveStatus.SAVING
        )
        scheduleAutosave()
    }

    fun onUndo() {
        if (undoStack.isEmpty()) return
        soundEffects?.play(UiSound.TAP)
        val previous = undoStack.removeLast()
        redoStack.addLast(fields.value.lyrics)
        onLyricsChange(previous, recordHistory = false)
    }

    fun onRedo() {
        if (redoStack.isEmpty()) return
        soundEffects?.play(UiSound.TAP)
        val next = redoStack.removeLast()
        undoStack.addLast(fields.value.lyrics)
        onLyricsChange(next, recordHistory = false)
    }

    fun onInsertSectionTag(tag: String) {
        if (!fields.value.isLoaded) return
        soundEffects?.play(UiSound.POP)
        val current = fields.value.lyrics
        val prefix = when {
            current.isEmpty() -> ""
            current.endsWith("\n\n") -> ""
            current.endsWith("\n") -> "\n"
            else -> "\n\n"
        }
        onLyricsChange("$current$prefix[$tag]\n")
    }

    fun onInsertChordTag(chord: String) {
        if (!fields.value.isLoaded) return
        soundEffects?.play(UiSound.TAP)
        val current = fields.value.lyrics
        val spacer = if (current.isEmpty() || current.endsWith(" ") || current.endsWith("\n")) "" else " "
        onLyricsChange("$current$spacer[$chord] ")
    }

    fun onAppendRhymeWord(word: String) {
        if (!fields.value.isLoaded) return
        soundEffects?.play(UiSound.POP)
        val current = fields.value.lyrics
        val prefix = if (current.isEmpty() || current.endsWith("\n")) "" else "\n"
        onLyricsChange("$current$prefix$word ")
    }

    fun onPlayChordPad(chord: String) {
        chordSynth.playChord(chord)
    }

    fun onPlayProgression(progression: ChordProgression) {
        chordSynth.playProgression(progression.chords, fields.value.bpm)
    }

    fun onInsertProgression(progression: ChordProgression) {
        if (!fields.value.isLoaded) return
        soundEffects?.play(UiSound.POP)
        val line = progression.chords.joinToString("  ") { "[$it]" }
        val current = fields.value.lyrics
        val prefix = if (current.isEmpty() || current.endsWith("\n")) "" else "\n"
        onLyricsChange("$current$prefix$line\n")
        showToast("Inserted ${progression.name}")
    }

    fun onSongKeyChange(key: String) {
        soundEffects?.play(UiSound.TAP)
        chordSynth.playChord(key)
        fields.value = fields.value.copy(songKey = key, saveStatus = SaveStatus.SAVING)
        scheduleAutosave()
    }

    fun onAdjustCapo(delta: Int) {
        soundEffects?.play(UiSound.TAP)
        val next = (fields.value.capo + delta).coerceIn(0, 9)
        fields.value = fields.value.copy(capo = next, saveStatus = SaveStatus.SAVING)
        scheduleAutosave()
    }

    fun onAdjustBpm(delta: Int) {
        soundEffects?.play(UiSound.TAP)
        val next = (fields.value.bpm + delta).coerceIn(MetronomeEngine.MIN_BPM, MetronomeEngine.MAX_BPM)
        metronome.setBpm(next)
        fields.value = fields.value.copy(bpm = next, saveStatus = SaveStatus.SAVING)
        scheduleAutosave()
    }

    fun onTapTempo() {
        soundEffects?.play(UiSound.TAP)
        val next = metronome.recordTap()
        fields.value = fields.value.copy(bpm = next, saveStatus = SaveStatus.SAVING)
        scheduleAutosave()
    }

    fun onToggleMetronome() {
        soundEffects?.play(UiSound.POP)
        metronome.toggle(fields.value.bpm)
    }

    // ---- Audio Editing, Effects, Markers & Backing Beat ----

    fun onToggleTrimMode() {
        soundEffects?.play(UiSound.POP)
        fields.value = fields.value.copy(
            isTrimMode = !fields.value.isTrimMode,
            trimStartFraction = 0.08f,
            trimEndFraction = 0.92f
        )
    }

    fun onTrimRangeChange(start: Float, end: Float) {
        val s = start.coerceIn(0f, 0.94f)
        val e = end.coerceIn((s + 0.06f).coerceAtMost(1f), 1f)
        fields.value = fields.value.copy(trimStartFraction = s, trimEndFraction = e)
    }

    fun onPreviewTrimSelection() {
        val current = fields.value.draft
        val activeTake = current.activeTake ?: return
        if (recorder.state.value.isRecording || fields.value.isProcessingAudio) return
        val totalMs = activeTake.durationMs.coerceAtLeast(500L)
        val (sMs, eMs) = AudioEditorEngine.computeTrimBounds(
            totalMs,
            fields.value.trimStartFraction,
            fields.value.trimEndFraction
        )
        if (eMs - sMs < 300L) {
            soundEffects?.play(UiSound.SWIPE_SNAP)
            fields.value = fields.value.copy(trimErrorShakeTick = fields.value.trimErrorShakeTick + 1)
            showToast("Selection too short")
            return
        }
        soundEffects?.play(UiSound.POP)
        player.setFxPreset(fields.value.fxPreset)
        player.playRange(current.id, activeTake.fileName, sMs, eMs, totalMs)
        backingPlayer?.playSyncedBeatIfEnabled(
            draftId = draftId,
            fileName = current.backingFileName,
            volume = fields.value.backingVolume,
            positionMs = sMs
        )
    }

    fun onApplyTrimKeepSelection() {
        applyAudioEdit(isCutMiddle = false)
    }

    fun onApplyCutMiddle() {
        applyAudioEdit(isCutMiddle = true)
    }

    private fun applyAudioEdit(isCutMiddle: Boolean) {
        val engine = audioEditor ?: return
        val current = fields.value.draft
        val activeTake = current.activeTake ?: return
        if (fields.value.isProcessingAudio || recorder.state.value.isRecording) return

        player.stopIfDraft(draftId)
        backingPlayer?.pauseBeatIfSynced()
        fields.value = fields.value.copy(isProcessingAudio = true)

        viewModelScope.launch {
            val result = if (isCutMiddle) {
                engine.cutMiddleFromTake(
                    draftId = draftId,
                    sourceFileName = activeTake.fileName,
                    sourceDurationMs = activeTake.durationMs,
                    sourceWaveform = activeTake.waveformSamples,
                    cutStartFraction = fields.value.trimStartFraction,
                    cutEndFraction = fields.value.trimEndFraction
                )
            } else {
                engine.trimTake(
                    draftId = draftId,
                    sourceFileName = activeTake.fileName,
                    sourceDurationMs = activeTake.durationMs,
                    sourceWaveform = activeTake.waveformSamples,
                    startFraction = fields.value.trimStartFraction,
                    endFraction = fields.value.trimEndFraction
                )
            }

            result.onSuccess { edited ->
                val base = flushSaveInternal()
                // Keep original take safe by saving the edited version as a new take
                val updated = repository.addAudioTake(
                    draft = base,
                    audioFileName = edited.fileName,
                    durationMs = edited.durationMs,
                    waveformSamples = edited.waveformSamples
                )
                soundEffects?.play(UiSound.SAVE_CHIME)
                fields.value = fields.value.copy(
                    draft = updated,
                    isProcessingAudio = false,
                    isTrimMode = false,
                    saveStatus = SaveStatus.SAVED,
                    celebrationTick = fields.value.celebrationTick + 1
                )
                showToast(if (isCutMiddle) "Saved cut as new take ✓" else "Saved trim as new take ✓")
            }.onFailure { err ->
                soundEffects?.play(UiSound.SWIPE_SNAP)
                fields.value = fields.value.copy(
                    isProcessingAudio = false,
                    trimErrorShakeTick = fields.value.trimErrorShakeTick + 1
                )
                showToast(err.localizedMessage ?: "Audio edit failed")
            }
        }
    }

    fun onSelectFxPreset(preset: AudioFxPreset) {
        soundEffects?.play(UiSound.POP)
        player.setFxPreset(preset)
        fields.value = fields.value.copy(fxPreset = preset, saveStatus = SaveStatus.SAVING)
        scheduleAutosave()
        showToast("FX: ${preset.label}")
    }

    fun onDropMarker(tag: String = "Pin") {
        val current = fields.value.draft
        if (!current.hasAudio && !recorder.state.value.isRecording) return
        val posMs = when {
            recorder.state.value.isRecording -> recorder.state.value.elapsedMs
            player.state.value.activeDraftId == draftId -> player.state.value.positionMs
            else -> 0L
        }
        val cleanTag = tag.trim().ifBlank { "Pin ${fields.value.markers.size + 1}" }
        val newMarker = AudioMarker(
            positionMs = posMs,
            label = "$cleanTag · ${formatClockDurationMs(posMs)}"
        )
        val updatedMarkers = (fields.value.markers + newMarker).sortedBy { it.positionMs }
        soundEffects?.play(UiSound.POP)
        fields.value = fields.value.copy(markers = updatedMarkers, saveStatus = SaveStatus.SAVING)
        scheduleAutosave()
        showToast("Pinned $cleanTag at ${formatClockDurationMs(posMs)}")
    }

    fun onJumpToMarker(marker: AudioMarker) {
        val current = fields.value.draft
        val fileName = current.effectiveAudioFileName ?: return
        soundEffects?.play(UiSound.TAP)
        player.seekToMs(marker.positionMs, current.id, fileName, current.effectiveAudioDurationMs)
    }

    fun onRemoveMarker(markerId: String) {
        soundEffects?.play(UiSound.TAP)
        val updated = fields.value.markers.filterNot { it.id == markerId }
        fields.value = fields.value.copy(markers = updated, saveStatus = SaveStatus.SAVING)
        scheduleAutosave()
    }

    fun onImportBackingTrack(uri: Uri) {
        val store = audioFileStore ?: return
        soundEffects?.play(UiSound.POP)
        viewModelScope.launch {
            val imported = store.importBackingTrackFromUri(draftId, uri)
            if (imported == null) {
                showToast("Could not import audio track")
                return@launch
            }
            val base = flushSaveInternal()
            val updated = repository.attachBackingTrack(base, imported.first, imported.second)
            soundEffects?.play(UiSound.SAVE_CHIME)
            fields.value = fields.value.copy(
                draft = updated,
                saveStatus = SaveStatus.SAVED,
                celebrationTick = fields.value.celebrationTick + 1
            )
            showToast("Beat imported ✓")
        }
    }

    fun onToggleBackingTrack() {
        val beatFile = fields.value.draft.backingFileName ?: return
        soundEffects?.play(UiSound.TAP)
        backingPlayer?.toggleBeat(draftId, beatFile, fields.value.backingVolume)
    }

    fun onBackingVolumeChange(volume: Float) {
        val clamped = volume.coerceIn(0f, 1f)
        backingPlayer?.setVolume(clamped)
        fields.value = fields.value.copy(backingVolume = clamped, saveStatus = SaveStatus.SAVING)
        scheduleAutosave()
    }

    fun onToggleSyncBeatWithRecord() {
        soundEffects?.play(UiSound.POP)
        backingPlayer?.toggleSyncWithRecord()
    }

    fun onRemoveBackingTrack() {
        soundEffects?.play(UiSound.SWIPE_SNAP)
        backingPlayer?.stop()
        viewModelScope.launch {
            val base = flushSaveInternal()
            val updated = repository.removeBackingTrack(base)
            fields.value = fields.value.copy(
                draft = updated,
                saveStatus = if (updated.isMeaningfullyEmpty()) SaveStatus.IDLE else SaveStatus.SAVED
            )
            showToast("Backing beat removed")
        }
    }

    // ---- Theme & Typography ----

    fun onThemeStyleChange(style: AppThemeStyle) {
        soundEffects?.play(UiSound.POP)
        preferencesStore?.setThemeStyle(style)
    }

    fun onFontChoiceChange(choice: EditorFontChoice) {
        soundEffects?.play(UiSound.TAP)
        preferencesStore?.setFontChoice(choice)
    }

    fun onFontSizeChange(sizeSp: Int) {
        soundEffects?.play(UiSound.TAP)
        preferencesStore?.setFontSizeSp(sizeSp)
    }

    fun onLineSpacingChange(choice: LineSpacingChoice) {
        soundEffects?.play(UiSound.TAP)
        preferencesStore?.setLineSpacing(choice)
    }

    fun onTextAlignChange(choice: LyricAlignChoice) {
        soundEffects?.play(UiSound.TAP)
        preferencesStore?.setTextAlign(choice)
    }

    fun onToggleSoundEffects() {
        preferencesStore?.toggleSoundEffects()
        soundEffects?.play(UiSound.POP)
    }

    fun showToast(message: String) {
        toastJob?.cancel()
        fields.value = fields.value.copy(toastMessage = message)
        toastJob = viewModelScope.launch {
            delay(1_800L)
            fields.value = fields.value.copy(toastMessage = null)
        }
    }

    fun onTogglePin() {
        soundEffects?.play(UiSound.POP)
        viewModelScope.launch {
            val saved = persistCurrentFields()
            val updated = repository.togglePin(draftId)
                ?: saved.copy(isPinned = !saved.isPinned).also {
                    val persisted = repository.saveTextDraft(
                        it,
                        fields.value.title,
                        fields.value.lyrics,
                        fields.value.bpm,
                        fields.value.songKey,
                        fields.value.capo,
                        fields.value.fxPreset,
                        fields.value.markers,
                        fields.value.backingVolume
                    )
                    fields.value = fields.value.copy(draft = persisted, saveStatus = SaveStatus.SAVED)
                    showToast(if (persisted.isPinned) "Pinned to top" else "Unpinned")
                    return@launch
                }
            fields.value = fields.value.copy(draft = updated)
            showToast(if (updated.isPinned) "Pinned to top" else "Unpinned")
        }
    }

    fun onRecordButtonClick(addAsNewTake: Boolean = false) {
        val currentRec = recorder.state.value
        if (currentRec.isRecording && currentRec.draftId == draftId) {
            stopAndCommitRecording()
            return
        }
        if (addAsNewTake) {
            replaceActiveOnNextRecord = false
            startRecordingInternal()
            return
        }
        if (fields.value.draft.hasAudio) {
            soundEffects?.play(UiSound.TAP)
            fields.value = fields.value.copy(showReplaceAudioDialog = true)
        } else {
            replaceActiveOnNextRecord = false
            startRecordingInternal()
        }
    }

    fun dismissReplaceAudioDialog() {
        fields.value = fields.value.copy(showReplaceAudioDialog = false)
    }

    fun confirmReplaceAudio() {
        replaceActiveOnNextRecord = true
        fields.value = fields.value.copy(showReplaceAudioDialog = false)
        startRecordingInternal()
    }

    fun confirmAddNewTake() {
        replaceActiveOnNextRecord = false
        fields.value = fields.value.copy(showReplaceAudioDialog = false)
        startRecordingInternal()
    }

    fun onSelectTake(takeId: String) {
        if (recorder.state.value.isRecording) return
        soundEffects?.play(UiSound.POP)
        player.stopIfDraft(draftId)
        viewModelScope.launch {
            val base = flushSaveInternal()
            val updated = repository.selectActiveTake(base, takeId)
            fields.value = fields.value.copy(draft = updated, saveStatus = SaveStatus.SAVED)
        }
    }

    fun onPlayPauseClick() {
        val current = fields.value.draft
        val fileName = current.effectiveAudioFileName ?: return
        if (recorder.state.value.isRecording) return
        soundEffects?.play(UiSound.TAP)
        player.setFxPreset(fields.value.fxPreset)
        player.togglePlayPause(current.id, fileName, current.effectiveAudioDurationMs)
        val isNowPlaying = player.state.value.activeDraftId == current.id && player.state.value.isPlaying
        if (isNowPlaying) {
            val resumeMs = player.state.value.positionMs
            backingPlayer?.playSyncedBeatIfEnabled(
                draftId = draftId,
                fileName = current.backingFileName,
                volume = fields.value.backingVolume,
                positionMs = resumeMs
            )
        } else {
            backingPlayer?.pauseBeatIfSynced()
        }
    }

    fun onSeekToFraction(fraction: Float) {
        val current = fields.value.draft
        val fileName = current.effectiveAudioFileName ?: return
        if (recorder.state.value.isRecording) return
        player.seekToFraction(fraction, current.id, fileName, current.effectiveAudioDurationMs)
        val targetMs = (current.effectiveAudioDurationMs * fraction.coerceIn(0f, 1f)).toLong()
        backingPlayer?.seekBeatIfPlaying(targetMs)
    }

    fun onToggleLoop() {
        soundEffects?.play(UiSound.POP)
        player.toggleLoop()
    }

    fun onCycleSpeed() {
        soundEffects?.play(UiSound.POP)
        player.cyclePlaybackSpeed()
    }

    fun onRequestDeleteAudio() {
        if (fields.value.draft.hasAudio) {
            soundEffects?.play(UiSound.TAP)
            fields.value = fields.value.copy(showDeleteAudioDialog = true)
        }
    }

    fun dismissDeleteAudioDialog() {
        fields.value = fields.value.copy(showDeleteAudioDialog = false)
    }

    fun confirmDeleteAudio() {
        soundEffects?.play(UiSound.SWIPE_SNAP)
        fields.value = fields.value.copy(showDeleteAudioDialog = false)
        player.stopIfDraft(draftId)
        viewModelScope.launch {
            val base = flushSaveInternal()
            val activeTakeId = base.activeTake?.id ?: return@launch
            val updated = repository.deleteAudioTake(base, activeTakeId)
            fields.value = fields.value.copy(
                draft = updated,
                saveStatus = if (updated.isMeaningfullyEmpty()) SaveStatus.IDLE else SaveStatus.SAVED
            )
            showToast("Take removed")
        }
    }

    fun onRequestDeleteDraft() {
        soundEffects?.play(UiSound.TAP)
        fields.value = fields.value.copy(showDeleteDraftDialog = true)
    }

    fun dismissDeleteDraftDialog() {
        fields.value = fields.value.copy(showDeleteDraftDialog = false)
    }

    fun confirmDeleteDraft(onDeleted: () -> Unit) {
        soundEffects?.play(UiSound.SWIPE_SNAP)
        isDeletedByUser = true
        autosaveJob?.cancel()
        metronome.stop()
        chordSynth.stop()
        backingPlayer?.stop()
        fields.value = fields.value.copy(showDeleteDraftDialog = false)
        if (recorder.state.value.isRecording && recorder.state.value.draftId == draftId) {
            recorder.stopRecording()
        }
        player.stopIfDraft(draftId)
        viewModelScope.launch {
            repository.deleteDraft(draftId)
            onDeleted()
        }
    }

    fun onAppBackgrounded() {
        if (isDeletedByUser) return
        metronome.stop()
        chordSynth.stop()
        backingPlayer?.pause()
        if (recorder.state.value.isRecording && recorder.state.value.draftId == draftId) {
            stopAndCommitRecording()
        } else {
            viewModelScope.launch { flushSaveInternal() }
        }
    }

    fun onNavigateBack(onReadyToExit: () -> Unit) {
        metronome.stop()
        chordSynth.stop()
        backingPlayer?.stop()
        if (isDeletedByUser) {
            onReadyToExit()
            return
        }
        viewModelScope.launch {
            if (recorder.state.value.isRecording && recorder.state.value.draftId == draftId) {
                val take = recorder.stopRecording()
                val savedText = flushSaveInternal()
                if (take != null) {
                    val updated = if (replaceActiveOnNextRecord) {
                        repository.replaceActiveTake(savedText, take.fileName, take.durationMs, take.waveformSamples)
                    } else {
                        repository.addAudioTake(savedText, take.fileName, take.durationMs, take.waveformSamples)
                    }
                    fields.value = fields.value.copy(draft = updated, saveStatus = SaveStatus.SAVED)
                }
            } else {
                flushSaveInternal()
            }
            repository.cleanupIfEmpty(draftId)
            onReadyToExit()
        }
    }

    fun clearAudioErrors() {
        recorder.clearError()
        player.clearError()
    }

    private fun startRecordingInternal() {
        player.stop()
        chordSynth.stop()
        val started = recorder.startRecording(draftId)
        if (started) {
            soundEffects?.play(UiSound.REC_START)
            backingPlayer?.startBeatFromBeginningIfEnabled(
                draftId = draftId,
                fileName = fields.value.draft.backingFileName,
                volume = fields.value.backingVolume
            )
        }
    }

    private fun stopAndCommitRecording() {
        backingPlayer?.pause()
        val take = recorder.stopRecording() ?: return
        soundEffects?.play(UiSound.REC_STOP)
        val shouldReplace = replaceActiveOnNextRecord
        replaceActiveOnNextRecord = false

        viewModelScope.launch {
            val base = flushSaveInternal()
            val updated = if (shouldReplace) {
                repository.replaceActiveTake(
                    draft = base,
                    audioFileName = take.fileName,
                    durationMs = take.durationMs,
                    waveformSamples = take.waveformSamples
                )
            } else {
                repository.addAudioTake(
                    draft = base,
                    audioFileName = take.fileName,
                    durationMs = take.durationMs,
                    waveformSamples = take.waveformSamples
                )
            }
            soundEffects?.play(UiSound.SAVE_CHIME)
            fields.value = fields.value.copy(
                draft = updated,
                saveStatus = SaveStatus.SAVED,
                celebrationTick = fields.value.celebrationTick + 1
            )
            showToast(if (shouldReplace) "Take updated ✓" else "Take ${updated.effectiveTakes.size} saved ✓")
        }
    }

    private fun scheduleAutosave() {
        autosaveJob?.cancel()
        autosaveJob = viewModelScope.launch {
            delay(autosaveDebounceMs)
            autosaveJob = null
            persistCurrentFields()
        }
    }

    private suspend fun flushSaveInternal(): Draft {
        autosaveJob?.cancel()
        autosaveJob = null
        return persistCurrentFields()
    }

    private suspend fun persistCurrentFields(): Draft {
        val snapshot = fields.value
        if (!snapshot.isLoaded || isDeletedByUser) return snapshot.draft

        val saved = repository.saveTextDraft(
            draft = snapshot.draft,
            title = snapshot.title,
            lyrics = snapshot.lyrics,
            bpm = snapshot.bpm,
            songKey = snapshot.songKey,
            capo = snapshot.capo,
            fxPreset = snapshot.fxPreset,
            markers = snapshot.markers,
            backingVolume = snapshot.backingVolume
        )
        fields.value = fields.value.copy(
            draft = saved,
            saveStatus = if (saved.isMeaningfullyEmpty()) SaveStatus.IDLE else SaveStatus.SAVED
        )
        return saved
    }

    override fun onCleared() {
        metronome.stop()
        chordSynth.stop()
        backingPlayer?.stop()
        recorder.clearError()
        player.clearError()
        super.onCleared()
    }
}
