package com.example.lyricpad

import com.example.lyricpad.audio.AudioEditorEngine
import com.example.lyricpad.audio.AudioPlayerController
import com.example.lyricpad.audio.AudioRecorderController
import com.example.lyricpad.audio.PlaybackState
import com.example.lyricpad.audio.RecordedTake
import com.example.lyricpad.audio.RecordingState
import com.example.lyricpad.data.CloudVaultManager
import com.example.lyricpad.data.DraftRepository
import com.example.lyricpad.data.InMemoryDraftStore
import com.example.lyricpad.data.model.AudioFxPreset
import com.example.lyricpad.data.model.Draft
import com.example.lyricpad.data.model.DraftFilter
import com.example.lyricpad.ui.editor.EditorTab
import com.example.lyricpad.ui.editor.EditorViewModel
import com.example.lyricpad.ui.editor.SaveStatus
import com.example.lyricpad.ui.list.DraftsListViewModel
import com.example.lyricpad.util.DraftSharer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class EndToEndUserJourneyTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun fullUserJourney_createWriteRecordEditDuplicateExportAndRestore() = runTest(testDispatcher) {
        val store = InMemoryDraftStore()
        val repository = DraftRepository(store = store, ioDispatcher = testDispatcher)
        val recorder = JourneyRecorderController()
        val player = JourneyPlayerController()

        // 1. User opens Home screen (starts empty)
        val listVm = DraftsListViewModel(repository = repository, player = player)
        val listCollect = launch { listVm.uiState.collect() }
        advanceUntilIdle()
        assertEquals(0, listVm.uiState.value.totalCount)
        assertEquals(0, listVm.uiState.value.withAudioCount)

        // 2. User taps '+' to create a new lyric page and edits title + lyrics + key + capo
        val newDraftId = listVm.newDraftId()
        val editorVm = EditorViewModel(
            draftId = newDraftId,
            repository = repository,
            recorder = recorder,
            player = player,
            autosaveDebounceMs = 500L
        )
        val editorCollect = launch { editorVm.uiState.collect() }
        advanceUntilIdle()

        editorVm.onTitleChange("राहें · Midnight")
        editorVm.onInsertSectionTag("Chorus")
        editorVm.onLyricsChange("[Chorus]\nचाँदनी रात में\nWalking in the rain")
        editorVm.onInsertChordTag("F#m")
        editorVm.onSongKeyChange("F#m")
        editorVm.onAdjustCapo(2)
        editorVm.onAdjustBpm(14) // 96 + 14 = 110 BPM
        advanceTimeBy(600L)
        advanceUntilIdle()

        assertEquals(SaveStatus.SAVED, editorVm.uiState.value.saveStatus)
        assertEquals("F#m", editorVm.uiState.value.songKey)
        assertEquals(2, editorVm.uiState.value.capo)
        assertEquals(110, editorVm.uiState.value.bpm)

        // 3. User switches to Audio tab, records Take 1, records Take 2, sets FX & Marker, and previews trim range
        editorVm.onTabChange(EditorTab.AUDIO)
        editorVm.onRecordButtonClick()
        assertTrue(recorder.state.value.isRecording)
        editorVm.onRecordButtonClick() // Stop Take 1
        advanceUntilIdle()

        editorVm.onRecordButtonClick(addAsNewTake = true)
        editorVm.onRecordButtonClick() // Stop Take 2
        advanceUntilIdle()

        assertEquals(2, editorVm.uiState.value.draft.effectiveTakes.size)

        editorVm.onSelectFxPreset(AudioFxPreset.WARM)
        editorVm.onToggleTrimMode()
        editorVm.onTrimRangeChange(0.20f, 0.70f)
        editorVm.onPreviewTrimSelection()
        assertTrue(player.state.value.isPlaying)
        val (trimStartMs, trimEndMs) = AudioEditorEngine.computeTrimBounds(20_000L, 0.20f, 0.70f)
        assertEquals(4_000L, trimStartMs)
        assertEquals(14_000L, trimEndMs)

        editorVm.onDropMarker("Hook")
        advanceTimeBy(600L)
        advanceUntilIdle()

        assertEquals(1, editorVm.uiState.value.markers.size)
        assertTrue(editorVm.uiState.value.markers.first().label.startsWith("Hook"))

        // Back out cleanly to Home
        var exited = false
        editorVm.onNavigateBack { exited = true }
        advanceUntilIdle()
        assertTrue(exited)
        editorCollect.cancel()

        // 4. Back on Home: draft appears with audio count, can be searched, filtered, pinned, and duplicated cleanly
        advanceUntilIdle()
        assertEquals(1, listVm.uiState.value.totalCount)
        assertEquals(1, listVm.uiState.value.withAudioCount)

        listVm.onSearchQueryChange("चाँदनी")
        advanceUntilIdle()
        assertEquals(1, listVm.uiState.value.drafts.size)

        listVm.onSearchQueryChange("")
        listVm.onFilterChange(DraftFilter.WITH_AUDIO)
        advanceUntilIdle()
        assertEquals(1, listVm.uiState.value.drafts.size)
        listVm.onFilterChange(DraftFilter.ALL)

        val savedDraft = listVm.uiState.value.drafts.first()
        listVm.onTogglePin(savedDraft)
        listVm.onDuplicateDraft(savedDraft)
        advanceUntilIdle()

        assertEquals(2, listVm.uiState.value.totalCount)
        val duplicated = listVm.uiState.value.drafts.first { it.id != savedDraft.id }
        assertEquals("F#m", duplicated.songKey)
        assertEquals(2, duplicated.capo)
        assertEquals(AudioFxPreset.WARM, duplicated.fxPreset)
        assertEquals(110, duplicated.bpm)
        assertEquals(1, duplicated.markers.size)

        // 5. Verify Export formatting, Unicode-safe filenames, and Cloud Vault round-trip
        val txtSheet = DraftSharer.buildTxtSheetContent(savedDraft)
        assertTrue(txtSheet.contains("राहें · Midnight"))
        assertTrue(txtSheet.contains("Key: F#m  |  Capo: 2  |  Tempo: 110 BPM"))
        assertTrue(txtSheet.contains("Exported from LyricNoter"))

        val safeName = DraftSharer.sanitizeExportFileName(savedDraft.displayTitle())
        assertTrue(safeName.contains("राहें"))
        assertFalse(safeName.contains("/"))

        val plainShare = DraftSharer.formatPlainLyrics(savedDraft)
        assertTrue(plainShare.contains("F#m · 110 BPM · Capo 2"))

        val serializedVault = CloudVaultManager.serializeDraftsCatalog(listOf(savedDraft, duplicated))
        val restored = CloudVaultManager.deserializeDraftsCatalog(serializedVault)
        assertEquals(2, restored.size)
        assertEquals(AudioFxPreset.WARM, restored.first { it.id == savedDraft.id }.fxPreset)
        assertEquals(2, restored.first { it.id == savedDraft.id }.effectiveTakes.size)

        // 6. Verify deleting empty draft cleans up and deleting real draft removes it
        val emptyDraftVm = EditorViewModel(
            draftId = "empty-draft",
            repository = repository,
            recorder = recorder,
            player = player
        )
        val emptyCollect = launch { emptyDraftVm.uiState.collect() }
        advanceUntilIdle()
        emptyDraftVm.onNavigateBack {}
        advanceUntilIdle()
        assertNull(store.getDraftById("empty-draft"))
        emptyCollect.cancel()

        listVm.onDeleteDraft(duplicated)
        advanceUntilIdle()
        assertEquals(1, listVm.uiState.value.totalCount)

        listCollect.cancel()
    }

    @Test
    fun backingTrackOnlyDraft_matchesWithAudioCountAndFilter() = runTest(testDispatcher) {
        val store = InMemoryDraftStore()
        val repo = DraftRepository(store = store, ioDispatcher = testDispatcher)
        val base = repo.saveTextDraft(Draft(id = "beat-only"), "Instrumental Idea", "")
        repo.attachBackingTrack(base, "beat_99.mp3", "lofi_beat.mp3")

        val listVm = DraftsListViewModel(repository = repo, player = JourneyPlayerController())
        val job = launch { listVm.uiState.collect() }
        advanceUntilIdle()

        assertEquals(1, listVm.uiState.value.totalCount)
        assertEquals(1, listVm.uiState.value.withAudioCount)

        listVm.onFilterChange(DraftFilter.WITH_AUDIO)
        advanceUntilIdle()
        assertEquals(1, listVm.uiState.value.drafts.size)
        job.cancel()
    }
}

private class JourneyRecorderController : AudioRecorderController {
    private val _state = MutableStateFlow(RecordingState())
    override val state: StateFlow<RecordingState> = _state
    private var counter = 0

    override fun startRecording(draftId: String): Boolean {
        _state.value = RecordingState(isRecording = true, draftId = draftId, elapsedMs = 4_000L)
        return true
    }

    override fun stopRecording(): RecordedTake? {
        if (!_state.value.isRecording) return null
        counter++
        _state.value = RecordingState()
        return RecordedTake(
            fileName = "take_$counter.m4a",
            durationMs = 20_000L,
            waveformSamples = listOf(15, 45, 70, 55, 30, 80)
        )
    }

    override fun clearError() {
        _state.value = _state.value.copy(errorMessage = null)
    }
}

private class JourneyPlayerController : AudioPlayerController {
    private val _state = MutableStateFlow(PlaybackState())
    override val state: StateFlow<PlaybackState> = _state

    override fun togglePlayPause(draftId: String, audioFileName: String, fallbackDurationMs: Long) {
        val playing = _state.value.activeDraftId == draftId && _state.value.isPlaying
        _state.value = _state.value.copy(
            activeDraftId = draftId,
            activeFileName = audioFileName,
            isPlaying = !playing,
            durationMs = fallbackDurationMs
        )
    }

    override fun playRange(draftId: String, audioFileName: String, startMs: Long, endMs: Long, fallbackDurationMs: Long) {
        _state.value = _state.value.copy(
            activeDraftId = draftId,
            activeFileName = audioFileName,
            isPlaying = true,
            positionMs = startMs,
            durationMs = fallbackDurationMs.coerceAtLeast(endMs)
        )
    }

    override fun toggleLoop() {
        _state.value = _state.value.copy(isLooping = !_state.value.isLooping)
    }

    override fun cyclePlaybackSpeed() {
        val next = if (_state.value.playbackSpeed == 1.0f) 1.25f else 1.0f
        _state.value = _state.value.copy(playbackSpeed = next)
    }

    override fun setFxPreset(preset: AudioFxPreset) {
        _state.value = _state.value.copy(fxPreset = preset)
    }

    override fun seekToFraction(fraction: Float, draftId: String, audioFileName: String, fallbackDurationMs: Long) {
        _state.value = _state.value.copy(
            activeDraftId = draftId,
            activeFileName = audioFileName,
            positionMs = (fallbackDurationMs * fraction).toLong(),
            durationMs = fallbackDurationMs
        )
    }

    override fun seekToMs(positionMs: Long, draftId: String, audioFileName: String, fallbackDurationMs: Long) {
        _state.value = _state.value.copy(
            activeDraftId = draftId,
            activeFileName = audioFileName,
            positionMs = positionMs,
            durationMs = fallbackDurationMs
        )
    }

    override fun stopIfDraft(draftId: String) {
        if (_state.value.activeDraftId == draftId) stop()
    }

    override fun pause() {
        _state.value = _state.value.copy(isPlaying = false)
    }

    override fun stop() {
        _state.value = PlaybackState(
            isLooping = _state.value.isLooping,
            playbackSpeed = _state.value.playbackSpeed,
            fxPreset = _state.value.fxPreset
        )
    }

    override fun clearError() {
        _state.value = _state.value.copy(errorMessage = null)
    }
}
