package com.example.lyricpad.ui.editor

import com.example.lyricpad.audio.AudioPlayerController
import com.example.lyricpad.audio.AudioRecorderController
import com.example.lyricpad.audio.PlaybackState
import com.example.lyricpad.audio.RecordedTake
import com.example.lyricpad.audio.RecordingState
import com.example.lyricpad.data.DraftRepository
import com.example.lyricpad.data.InMemoryDraftStore
import com.example.lyricpad.data.model.AudioFxPreset
import com.example.lyricpad.data.model.Draft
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
class EditorViewModelTest {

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
    fun typing_autosavesAfter500msDebounce() = runTest(testDispatcher) {
        val store = InMemoryDraftStore()
        val repo = DraftRepository(store = store, ioDispatcher = testDispatcher)
        val vm = EditorViewModel(
            draftId = "draft-1",
            repository = repo,
            recorder = FakeRecorderController(),
            player = FakePlayerController(),
            autosaveDebounceMs = 500L
        )
        val collectJob = launch { vm.uiState.collect() }
        advanceUntilIdle()

        vm.onTitleChange("Late Night")
        vm.onLyricsChange("Humming in the rain")
        advanceTimeBy(300L)
        assertNull(store.getDraftById("draft-1"))

        advanceTimeBy(250L)
        advanceUntilIdle()

        val saved = store.getDraftById("draft-1")
        assertEquals("Late Night", saved?.title)
        assertEquals("Humming in the rain", saved?.lyrics)
        assertEquals(SaveStatus.SAVED, vm.uiState.value.saveStatus)
        collectJob.cancel()
    }

    @Test
    fun recordingOverExistingAudio_supportsAddTakeAndReplace() = runTest(testDispatcher) {
        val store = InMemoryDraftStore()
        store.upsertDraft(
            Draft(
                id = "draft-2",
                title = "Hook",
                lyrics = "Stay right here",
                audioFileName = "old.m4a",
                audioDurationMs = 12_000L
            )
        )
        val repo = DraftRepository(store = store, ioDispatcher = testDispatcher)
        val recorder = FakeRecorderController()
        val vm = EditorViewModel(
            draftId = "draft-2",
            repository = repo,
            recorder = recorder,
            player = FakePlayerController()
        )
        val collectJob = launch { vm.uiState.collect() }
        advanceUntilIdle()

        vm.onRecordButtonClick()
        advanceUntilIdle()
        assertTrue(vm.uiState.value.showReplaceAudioDialog)
        assertFalse(recorder.state.value.isRecording)

        vm.confirmAddNewTake()
        advanceUntilIdle()
        assertFalse(vm.uiState.value.showReplaceAudioDialog)
        assertTrue(recorder.state.value.isRecording)

        vm.onRecordButtonClick() // Stop recording
        advanceUntilIdle()

        val updated = store.getDraftById("draft-2")
        assertEquals(2, updated?.effectiveTakes?.size)
        assertEquals("new_take.m4a", updated?.effectiveAudioFileName)
        assertEquals(15_000L, updated?.effectiveAudioDurationMs)
        collectJob.cancel()
    }

    @Test
    fun deleteAudio_keepsLyricsIntact() = runTest(testDispatcher) {
        val store = InMemoryDraftStore()
        store.upsertDraft(
            Draft(
                id = "draft-3",
                title = "Bridge",
                lyrics = "Keep these words",
                audioFileName = "clip.m4a",
                audioDurationMs = 8_000L
            )
        )
        val repo = DraftRepository(store = store, ioDispatcher = testDispatcher)
        val vm = EditorViewModel(
            draftId = "draft-3",
            repository = repo,
            recorder = FakeRecorderController(),
            player = FakePlayerController()
        )
        val collectJob = launch { vm.uiState.collect() }
        advanceUntilIdle()

        vm.onRequestDeleteAudio()
        advanceUntilIdle()
        assertTrue(vm.uiState.value.showDeleteAudioDialog)

        vm.confirmDeleteAudio()
        advanceUntilIdle()

        val updated = store.getDraftById("draft-3")
        assertEquals("Keep these words", updated?.lyrics)
        assertNull(updated?.effectiveAudioFileName)
        collectJob.cancel()
    }

    @Test
    fun undoRedoChordsKeyCapoAndRhymes_updateStateAndPersist() = runTest(testDispatcher) {
        val store = InMemoryDraftStore()
        store.upsertDraft(
            Draft(
                id = "draft-4",
                audioFileName = "vox.m4a",
                audioDurationMs = 12_000L
            )
        )
        val repo = DraftRepository(store = store, ioDispatcher = testDispatcher)
        val fakePlayer = FakePlayerController()
        val vm = EditorViewModel(
            draftId = "draft-4",
            repository = repo,
            recorder = FakeRecorderController(),
            player = fakePlayer,
            autosaveDebounceMs = 500L
        )
        val collectJob = launch { vm.uiState.collect() }
        advanceUntilIdle()

        vm.onLyricsChange("First line in the rain")
        vm.onInsertChordTag("Am")
        vm.onInsertSectionTag("Chorus")
        vm.onSongKeyChange("Em")
        vm.onAdjustCapo(2)
        vm.onToggleRhymes()
        vm.onToggleSyllables()
        vm.onSelectFxPreset(AudioFxPreset.CRISP)
        vm.onTabChange(EditorTab.AUDIO)
        vm.onPreviewTrimSelection()
        vm.onDropMarker("Hook")
        advanceUntilIdle()

        assertTrue(vm.uiState.value.canUndo)
        assertTrue(vm.uiState.value.lyrics.contains("[Chorus]"))
        assertTrue(vm.uiState.value.lyrics.contains("[Am]"))
        assertEquals("Em", vm.uiState.value.songKey)
        assertEquals(2, vm.uiState.value.capo)
        assertEquals(AudioFxPreset.CRISP, vm.uiState.value.fxPreset)
        assertEquals(EditorTab.AUDIO, vm.uiState.value.activeTab)
        assertTrue(fakePlayer.state.value.isPlaying)
        assertEquals(1, vm.uiState.value.markers.size)
        assertTrue(vm.uiState.value.markers.first().label.startsWith("Hook"))

        vm.onUndo()
        advanceUntilIdle()
        assertFalse(vm.uiState.value.lyrics.contains("[Chorus]"))
        assertTrue(vm.uiState.value.canRedo)

        vm.onRedo()
        advanceUntilIdle()
        assertTrue(vm.uiState.value.lyrics.contains("[Chorus]"))

        advanceTimeBy(600L)
        advanceUntilIdle()
        val persisted = store.getDraftById("draft-4")
        assertEquals("Em", persisted?.songKey)
        assertEquals(2, persisted?.capo)
        collectJob.cancel()
    }
}

private class FakeRecorderController : AudioRecorderController {
    private val _state = MutableStateFlow(RecordingState())
    override val state: StateFlow<RecordingState> = _state

    override fun startRecording(draftId: String): Boolean {
        _state.value = RecordingState(isRecording = true, draftId = draftId, elapsedMs = 5_000L)
        return true
    }

    override fun stopRecording(): RecordedTake? {
        if (!_state.value.isRecording) return null
        _state.value = RecordingState()
        return RecordedTake(
            fileName = "new_take.m4a",
            durationMs = 15_000L,
            waveformSamples = listOf(20, 50, 80, 40)
        )
    }

    override fun clearError() {
        _state.value = _state.value.copy(errorMessage = null)
    }
}

class FakePlayerController : AudioPlayerController {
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

    override fun playRange(
        draftId: String,
        audioFileName: String,
        startMs: Long,
        endMs: Long,
        fallbackDurationMs: Long
    ) {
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
        val next = when (_state.value.playbackSpeed) {
            0.75f -> 1.0f
            1.0f -> 1.25f
            else -> 0.75f
        }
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
            playbackSpeed = _state.value.playbackSpeed
        )
    }

    override fun clearError() {
        _state.value = _state.value.copy(errorMessage = null)
    }
}
