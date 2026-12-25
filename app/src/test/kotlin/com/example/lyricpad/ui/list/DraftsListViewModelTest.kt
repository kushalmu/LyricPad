package com.example.lyricpad.ui.list

import com.example.lyricpad.data.DraftRepository
import com.example.lyricpad.data.InMemoryDraftStore
import com.example.lyricpad.data.model.Draft
import com.example.lyricpad.data.model.DraftFilter
import com.example.lyricpad.ui.editor.FakePlayerController
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DraftsListViewModelTest {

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
    fun searchAndDelete_updatesListAndStopsPlayback() = runTest(testDispatcher) {
        val store = InMemoryDraftStore().apply {
            upsertDraft(
                Draft(
                    id = "1",
                    title = "Verse One",
                    lyrics = "Moonlight on the floor",
                    audioFileName = "v1.m4a",
                    audioDurationMs = 10_000L
                )
            )
            upsertDraft(
                Draft(
                    id = "2",
                    title = "Chorus Idea",
                    lyrics = "Dancing in the rain"
                )
            )
        }
        val repo = DraftRepository(store = store, ioDispatcher = testDispatcher)
        val player = FakePlayerController()
        val vm = DraftsListViewModel(repo, player)

        val collectJob = launch { vm.uiState.collect() }
        advanceUntilIdle()

        assertEquals(2, vm.uiState.value.totalCount)
        assertEquals(1, vm.uiState.value.withAudioCount)

        vm.onSearchQueryChange("Moonlight")
        advanceUntilIdle()
        assertEquals(listOf("1"), vm.uiState.value.drafts.map { it.id })

        vm.onSearchQueryChange("")
        vm.onFilterChange(DraftFilter.WITH_AUDIO)
        advanceUntilIdle()
        assertEquals(listOf("1"), vm.uiState.value.drafts.map { it.id })

        val target = vm.uiState.value.drafts.first()
        vm.onTogglePlayPreview(target)
        advanceUntilIdle()
        assertEquals("1", vm.uiState.value.playbackState.activeDraftId)

        vm.onDeleteDraft(target)
        advanceUntilIdle()
        assertEquals(1, vm.uiState.value.totalCount)
        assertFalse(vm.uiState.value.playbackState.isPlaying)

        collectJob.cancel()
    }
}
