package com.example.lyricpad.ui.editor

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.lyricpad.audio.AudioPlayerController
import com.example.lyricpad.audio.AudioRecorderController
import com.example.lyricpad.audio.MetronomeEngine
import com.example.lyricpad.audio.MetronomeState
import com.example.lyricpad.audio.PlaybackState
import com.example.lyricpad.audio.RecordingState
import com.example.lyricpad.data.DraftRepository
import com.example.lyricpad.data.model.Draft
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

enum class EditorTab {
    WRITE,
    STUDIO
}

data class EditorUiState(
    val draft: Draft = Draft(),
    val title: String = "",
    val lyrics: String = "",
    val bpm: Int = 96,
    val isLoaded: Boolean = false,
    val saveStatus: SaveStatus = SaveStatus.IDLE,
    val activeTab: EditorTab = EditorTab.WRITE,
    val showSyllables: Boolean = false,
    val recordingState: RecordingState = RecordingState(),
    val playbackState: PlaybackState = PlaybackState(),
    val metronomeState: MetronomeState = MetronomeState(),
    val showReplaceAudioDialog: Boolean = false,
    val showDeleteAudioDialog: Boolean = false,
    val showDeleteDraftDialog: Boolean = false
)

class EditorViewModel(
    private val draftId: String,
    private val repository: DraftRepository,
    private val recorder: AudioRecorderController,
    private val player: AudioPlayerController,
    private val metronome: MetronomeEngine = MetronomeEngine(),
    private val autosaveDebounceMs: Long = 500L
) : ViewModel() {

    private data class LocalEditorFields(
        val draft: Draft = Draft(),
        val title: String = "",
        val lyrics: String = "",
        val bpm: Int = 96,
        val isLoaded: Boolean = false,
        val saveStatus: SaveStatus = SaveStatus.IDLE,
        val activeTab: EditorTab = EditorTab.WRITE,
        val showSyllables: Boolean = false,
        val showReplaceAudioDialog: Boolean = false,
        val showDeleteAudioDialog: Boolean = false,
        val showDeleteDraftDialog: Boolean = false
    )

    private val fields = MutableStateFlow(LocalEditorFields(draft = Draft(id = draftId)))
    private var autosaveJob: Job? = null
    private var isDeletedByUser = false
    private var replaceActiveOnNextRecord = false

    val uiState: StateFlow<EditorUiState> = combine(
        fields,
        recorder.state,
        player.state,
        metronome.state
    ) { local, recState, playState, metroState ->
        EditorUiState(
            draft = local.draft,
            title = local.title,
            lyrics = local.lyrics,
            bpm = local.bpm,
            isLoaded = local.isLoaded,
            saveStatus = local.saveStatus,
            activeTab = local.activeTab,
            showSyllables = local.showSyllables,
            recordingState = recState,
            playbackState = playState,
            metronomeState = metroState,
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
        viewModelScope.launch {
            val loaded = repository.createOrLoadDraft(draftId)
            metronome.setBpm(loaded.bpm)
            fields.value = fields.value.copy(
                draft = loaded,
                title = loaded.title,
                lyrics = loaded.lyrics,
                bpm = loaded.bpm,
                isLoaded = true,
                saveStatus = if (loaded.isMeaningfullyEmpty()) SaveStatus.IDLE else SaveStatus.SAVED
            )
        }
    }

    fun onTabChange(tab: EditorTab) {
        fields.value = fields.value.copy(activeTab = tab)
    }

    fun onToggleSyllables() {
        fields.value = fields.value.copy(showSyllables = !fields.value.showSyllables)
    }

    fun onTitleChange(newTitle: String) {
        if (!fields.value.isLoaded) return
        fields.value = fields.value.copy(title = newTitle, saveStatus = SaveStatus.SAVING)
        scheduleAutosave()
    }

    fun onLyricsChange(newLyrics: String) {
        if (!fields.value.isLoaded) return
        fields.value = fields.value.copy(lyrics = newLyrics, saveStatus = SaveStatus.SAVING)
        scheduleAutosave()
    }

    fun onInsertSectionTag(tag: String) {
        if (!fields.value.isLoaded) return
        val current = fields.value.lyrics
        val prefix = when {
            current.isEmpty() -> ""
            current.endsWith("\n\n") -> ""
            current.endsWith("\n") -> "\n"
            else -> "\n\n"
        }
        onLyricsChange("$current$prefix[$tag]\n")
    }

    fun onAdjustBpm(delta: Int) {
        val next = (fields.value.bpm + delta).coerceIn(MetronomeEngine.MIN_BPM, MetronomeEngine.MAX_BPM)
        metronome.setBpm(next)
        fields.value = fields.value.copy(bpm = next, saveStatus = SaveStatus.SAVING)
        scheduleAutosave()
    }

    fun onTapTempo() {
        val next = metronome.recordTap()
        fields.value = fields.value.copy(bpm = next, saveStatus = SaveStatus.SAVING)
        scheduleAutosave()
    }

    fun onToggleMetronome() {
        metronome.toggle(fields.value.bpm)
    }

    fun onTogglePin() {
        viewModelScope.launch {
            val saved = persistCurrentFields()
            val updated = repository.togglePin(draftId)
                ?: saved.copy(isPinned = !saved.isPinned).also {
                    val persisted = repository.saveTextDraft(it, fields.value.title, fields.value.lyrics, fields.value.bpm)
                    fields.value = fields.value.copy(draft = persisted, saveStatus = SaveStatus.SAVED)
                    return@launch
                }
            fields.value = fields.value.copy(draft = updated)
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
        player.togglePlayPause(current.id, fileName, current.effectiveAudioDurationMs)
    }

    fun onSeekToFraction(fraction: Float) {
        val current = fields.value.draft
        val fileName = current.effectiveAudioFileName ?: return
        if (recorder.state.value.isRecording) return
        player.seekToFraction(fraction, current.id, fileName, current.effectiveAudioDurationMs)
    }

    fun onToggleLoop() {
        player.toggleLoop()
    }

    fun onCycleSpeed() {
        player.cyclePlaybackSpeed()
    }

    fun onRequestDeleteAudio() {
        if (fields.value.draft.hasAudio) {
            fields.value = fields.value.copy(showDeleteAudioDialog = true)
        }
    }

    fun dismissDeleteAudioDialog() {
        fields.value = fields.value.copy(showDeleteAudioDialog = false)
    }

    fun confirmDeleteAudio() {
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
        }
    }

    fun onRequestDeleteDraft() {
        fields.value = fields.value.copy(showDeleteDraftDialog = true)
    }

    fun dismissDeleteDraftDialog() {
        fields.value = fields.value.copy(showDeleteDraftDialog = false)
    }

    fun confirmDeleteDraft(onDeleted: () -> Unit) {
        isDeletedByUser = true
        autosaveJob?.cancel()
        metronome.stop()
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
        if (recorder.state.value.isRecording && recorder.state.value.draftId == draftId) {
            stopAndCommitRecording()
        } else {
            viewModelScope.launch { flushSaveInternal() }
        }
    }

    fun onNavigateBack(onReadyToExit: () -> Unit) {
        metronome.stop()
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
        recorder.startRecording(draftId)
    }

    private fun stopAndCommitRecording() {
        val take = recorder.stopRecording() ?: return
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
            fields.value = fields.value.copy(
                draft = updated,
                saveStatus = SaveStatus.SAVED
            )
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
            bpm = snapshot.bpm
        )
        fields.value = fields.value.copy(
            draft = saved,
            saveStatus = if (saved.isMeaningfullyEmpty()) SaveStatus.IDLE else SaveStatus.SAVED
        )
        return saved
    }

    override fun onCleared() {
        metronome.stop()
        super.onCleared()
    }
}
