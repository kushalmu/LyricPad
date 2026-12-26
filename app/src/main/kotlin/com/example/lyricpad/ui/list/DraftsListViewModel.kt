package com.example.lyricpad.ui.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.lyricpad.audio.AudioPlayerController
import com.example.lyricpad.audio.PlaybackState
import com.example.lyricpad.data.DraftRepository
import com.example.lyricpad.data.model.Draft
import com.example.lyricpad.data.model.DraftFilter
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

data class DraftsListUiState(
    val drafts: List<Draft> = emptyList(),
    val quickPinDrafts: List<Draft> = emptyList(),
    val totalCount: Int = 0,
    val withAudioCount: Int = 0,
    val searchQuery: String = "",
    val selectedFilter: DraftFilter = DraftFilter.ALL,
    val playbackState: PlaybackState = PlaybackState(),
    val isLoading: Boolean = true
)

@OptIn(ExperimentalCoroutinesApi::class)
class DraftsListViewModel(
    private val repository: DraftRepository,
    private val player: AudioPlayerController
) : ViewModel() {

    private val searchQuery = MutableStateFlow("")
    private val selectedFilter = MutableStateFlow(DraftFilter.ALL)

    private val allDraftsFlow = repository.observeDrafts(query = "", filter = DraftFilter.ALL)

    private val filteredDraftsFlow = combine(searchQuery, selectedFilter) { query, filter ->
        query to filter
    }.flatMapLatest { (query, filter) ->
        repository.observeDrafts(query, filter)
    }

    val uiState: StateFlow<DraftsListUiState> = combine(
        filteredDraftsFlow,
        allDraftsFlow,
        searchQuery,
        selectedFilter,
        player.state
    ) { filtered, all, query, filter, playback ->
        DraftsListUiState(
            drafts = filtered,
            quickPinDrafts = all.filter { it.isPinned || it.hasAudio }.take(5),
            totalCount = all.size,
            withAudioCount = all.count { it.hasAudio || it.hasBackingTrack },
            searchQuery = query,
            selectedFilter = filter,
            playbackState = playback,
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = DraftsListUiState()
    )

    fun onSearchQueryChange(query: String) {
        searchQuery.value = query
    }

    fun onFilterChange(filter: DraftFilter) {
        selectedFilter.value = filter
    }

    fun onTogglePlayPreview(draft: Draft) {
        val fileName = draft.effectiveAudioFileName ?: return
        player.togglePlayPause(draft.id, fileName, draft.effectiveAudioDurationMs)
    }

    fun onTogglePin(draft: Draft) {
        viewModelScope.launch {
            repository.togglePin(draft.id)
        }
    }

    fun onDuplicateDraft(draft: Draft) {
        viewModelScope.launch {
            val copyDraft = Draft(
                id = UUID.randomUUID().toString(),
                title = "${draft.displayTitle()} (Copy)",
                lyrics = draft.lyrics,
                bpm = draft.bpm,
                songKey = draft.songKey,
                capo = draft.capo,
                fxPreset = draft.fxPreset,
                markers = draft.markers,
                backingVolume = draft.backingVolume,
                isPinned = false
            )
            repository.saveTextDraft(
                draft = copyDraft,
                title = copyDraft.title,
                lyrics = copyDraft.lyrics,
                bpm = copyDraft.bpm,
                songKey = copyDraft.songKey,
                capo = copyDraft.capo,
                fxPreset = copyDraft.fxPreset,
                markers = copyDraft.markers,
                backingVolume = copyDraft.backingVolume
            )
        }
    }

    fun onDeleteDraft(draft: Draft) {
        player.stopIfDraft(draft.id)
        viewModelScope.launch {
            repository.deleteDraft(draft.id)
        }
    }

    fun newDraftId(): String = UUID.randomUUID().toString()
}
