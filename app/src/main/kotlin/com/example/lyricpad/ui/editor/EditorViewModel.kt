package com.example.lyricpad.ui.editor

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.lyricpad.audio.AudioPlayerController
import com.example.lyricpad.audio.AudioRecorderController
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

data class EditorUiState(
    val draft: Draft = Draft(),
    val title: String = "",
    val lyrics: String = "",
    val isLoaded: Boolean = false,
    val saveStatus: SaveStatus = SaveStatus.IDLE,
    val recordingState: RecordingState = RecordingState(),
    val playbackState: PlaybackState = PlaybackState(),
    val showReplaceAudioDialog: Boolean = false,
    val showDeleteAudioDialog: Boolean = false,
    val showDeleteDraftDialog: Boolean = false
)

class EditorViewModel(
    private val draftId: String,
    private val repository: DraftRepository,
    private val recorder: AudioRecorderController,
    private val player: AudioPlayerController,
    private val autosaveDebounceMs: Long = 500L
) : ViewModel() {

    private data class LocalEditorFields(
        val draft: Draft = Draft(),
        val title: String = "",
        val lyrics: String = "",
        val isLoaded: Boolean = false,
        val saveStatus: SaveStatus = SaveStatus.IDLE,
        val showReplaceAudioDialog: Boolean = false,
        val showDeleteAudioDialog: Boolean = false,
        val showDeleteDraftDialog: Boolean = false
    )

    private val fields = MutableStateFlow(LocalEditorFields(draft = Draft(id = draftId)))
    private var autosaveJob: Job? = null
    private var isDeletedByUser = false

    val uiState: StateFlow<EditorUiState> = combine(
        fields,
        recorder.state,
        player.state
    ) { local, recState, playState ->
        EditorUiState(
            draft = local.draft,
            title = local.title,
            lyrics = local.lyrics,
            isLoaded = local.isLoaded,
            saveStatus = local.saveStatus,
            recordingState = recState,
            playbackState = playState,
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
            fields.value = fields.value.copy(
                draft = loaded,
                title = loaded.title,
                lyrics = loaded.lyrics,
                isLoaded = true,
                saveStatus = if (loaded.isMeaningfullyEmpty()) SaveStatus.IDLE else SaveStatus.SAVED
            )
        }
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

    fun onTogglePin() {
        viewModelScope.launch {
            flushSaveInternal()
            val updated = repository.togglePin(draftId)
                ?: fields.value.draft.copy(isPinned = !fields.value.draft.isPinned).also {
                    val saved = repository.saveTextDraft(it, fields.value.title, fields.value.lyrics)
                    fields.value = fields.value.copy(draft = saved, saveStatus = SaveStatus.SAVED)
                    return@launch
                }
            fields.value = fields.value.copy(draft = updated)
        }
    }

    fun onRecordButtonClick() {
        val currentRec = recorder.state.value
        if (currentRec.isRecording && currentRec.draftId == draftId) {
            stopAndCommitRecording()
            return
        }
        if (fields.value.draft.hasAudio) {
            fields.value = fields.value.copy(showReplaceAudioDialog = true)
        } else {
            startRecordingInternal()
        }
    }

    fun dismissReplaceAudioDialog() {
        fields.value = fields.value.copy(showReplaceAudioDialog = false)
    }

    fun confirmReplaceAudio() {
        fields.value = fields.value.copy(showReplaceAudioDialog = false)
        startRecordingInternal()
    }

    fun onPlayPauseClick() {
        val current = fields.value.draft
        val fileName = current.audioFileName ?: return
        if (recorder.state.value.isRecording) return
        player.togglePlayPause(current.id, fileName, current.audioDurationMs)
    }

    fun onSeekToFraction(fraction: Float) {
        val current = fields.value.draft
        val fileName = current.audioFileName ?: return
        if (recorder.state.value.isRecording) return
        player.seekToFraction(fraction, current.id, fileName, current.audioDurationMs)
    }

    fun onToggleLoop() {
        player.toggleLoop()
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
            val updated = repository.clearAudio(base)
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
        if (recorder.state.value.isRecording && recorder.state.value.draftId == draftId) {
            stopAndCommitRecording()
        } else {
            viewModelScope.launch { flushSaveInternal() }
        }
    }

    fun onNavigateBack(onReadyToExit: () -> Unit) {
        if (isDeletedByUser) {
            onReadyToExit()
            return
        }
        viewModelScope.launch {
            if (recorder.state.value.isRecording && recorder.state.value.draftId == draftId) {
                val take = recorder.stopRecording()
                val savedText = flushSaveInternal()
                if (take != null) {
                    val updated = repository.attachAudio(
                        draft = savedText,
                        audioFileName = take.fileName,
                        durationMs = take.durationMs,
                        waveformSamples = take.waveformSamples
                    )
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
        viewModelScope.launch {
            val base = flushSaveInternal()
            val updated = repository.attachAudio(
                draft = base,
                audioFileName = take.fileName,
                durationMs = take.durationMs,
                waveformSamples = take.waveformSamples
            )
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
            lyrics = snapshot.lyrics
        )
        fields.value = fields.value.copy(
            draft = saved,
            saveStatus = if (saved.isMeaningfullyEmpty()) SaveStatus.IDLE else SaveStatus.SAVED
        )
        return saved
    }
}
