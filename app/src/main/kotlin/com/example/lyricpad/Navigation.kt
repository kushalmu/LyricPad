package com.example.lyricpad

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import com.example.lyricpad.ui.components.InteractiveTutorialOverlay
import com.example.lyricpad.ui.components.MinimalStartupSplash
import com.example.lyricpad.ui.editor.EditorScreen
import com.example.lyricpad.ui.editor.EditorViewModel
import com.example.lyricpad.ui.list.DraftsListScreen
import com.example.lyricpad.ui.list.DraftsListViewModel

@Composable
fun MainNavigation(appContainer: AppContainer) {
    val backStack = rememberNavBackStack(DraftsListRoute)
    val prefs by appContainer.preferencesStore.state.collectAsStateWithLifecycle()
    var splashFinished by rememberSaveable { mutableStateOf(false) }
    var forceTutorial by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize()) {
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
                        preferencesStore = appContainer.preferencesStore,
                        cloudVaultManager = appContainer.cloudVaultManager,
                        draftRepository = appContainer.draftRepository,
                        soundEffects = appContainer.soundEffects,
                        onOpenDraft = { draftId ->
                            backStack.add(EditorRoute(draftId))
                        },
                        onCreateNewDraft = {
                            val newId = listViewModel.newDraftId()
                            backStack.add(EditorRoute(newId))
                        },
                        onOpenTutorial = { forceTutorial = true }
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
                            backingPlayer = appContainer.backingTrackPlayer,
                            audioEditor = appContainer.audioEditorEngine,
                            audioFileStore = appContainer.audioFileStore,
                            metronome = appContainer.metronomeEngine,
                            chordSynth = appContainer.chordSynthEngine,
                            preferencesStore = appContainer.preferencesStore,
                            soundEffects = appContainer.soundEffects
                        )
                    }
                    EditorScreen(
                        viewModel = editorViewModel,
                        audioFileStore = appContainer.audioFileStore,
                        soundEffects = appContainer.soundEffects,
                        onNavigateBack = {
                            backStack.removeLastOrNull()
                        }
                    )
                }
            }
        )

        val showTutorial = splashFinished && (!prefs.hasCompletedOnboarding || forceTutorial)
        AnimatedVisibility(
            visible = showTutorial,
            enter = fadeIn(tween(260)) + scaleIn(initialScale = 0.96f),
            exit = fadeOut(tween(240))
        ) {
            InteractiveTutorialOverlay(
                soundEffects = appContainer.soundEffects,
                onComplete = {
                    appContainer.preferencesStore.markOnboardingComplete()
                    forceTutorial = false
                }
            )
        }

        AnimatedVisibility(
            visible = !splashFinished,
            enter = fadeIn(),
            exit = fadeOut(tween(340))
        ) {
            MinimalStartupSplash(
                soundEffects = appContainer.soundEffects,
                onFinished = { splashFinished = true }
            )
        }
    }
}
