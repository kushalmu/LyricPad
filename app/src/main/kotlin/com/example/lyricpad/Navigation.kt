package com.example.lyricpad

import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import com.example.lyricpad.ui.editor.EditorScreen
import com.example.lyricpad.ui.editor.EditorViewModel
import com.example.lyricpad.ui.list.DraftsListScreen
import com.example.lyricpad.ui.list.DraftsListViewModel

@Composable
fun MainNavigation(appContainer: AppContainer) {
    val backStack = rememberNavBackStack(DraftsListRoute)

    NavDisplay(
        backStack = backStack,
        onBack = { backStack.removeLastOrNull() },
        entryProvider = entryProvider {
            entry<DraftsListRoute> {
                val listViewModel: DraftsListViewModel = viewModel(
                    key = "drafts_list"
                ) {
                    DraftsListViewModel(
                        repository = appContainer.draftRepository,
                        player = appContainer.voiceMemoPlayer
                    )
                }
                DraftsListScreen(
                    viewModel = listViewModel,
                    onOpenDraft = { draftId ->
                        backStack.add(EditorRoute(draftId))
                    },
                    onCreateNewDraft = {
                        val newId = listViewModel.newDraftId()
                        backStack.add(EditorRoute(newId))
                    }
                )
            }

            entry<EditorRoute> { route ->
                val editorViewModel: EditorViewModel = viewModel(
                    key = "editor_${route.draftId}"
                ) {
                    EditorViewModel(
                        draftId = route.draftId,
                        repository = appContainer.draftRepository,
                        recorder = appContainer.voiceMemoRecorder,
                        player = appContainer.voiceMemoPlayer,
                        metronome = appContainer.metronomeEngine
                    )
                }
                EditorScreen(
                    viewModel = editorViewModel,
                    audioFileStore = appContainer.audioFileStore,
                    onNavigateBack = {
                        backStack.removeLastOrNull()
                    }
                )
            }
        }
    )
}
