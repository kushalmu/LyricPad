package com.example.lyricpad.ui.editor

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.lyricpad.audio.AudioEditorEngine
import com.example.lyricpad.audio.AudioFileStore
import com.example.lyricpad.audio.ChordProgression
import com.example.lyricpad.audio.ChordSynthEngine
import com.example.lyricpad.audio.MetronomeState
import com.example.lyricpad.audio.PlaybackState
import com.example.lyricpad.audio.RecordingState
import com.example.lyricpad.audio.SoundEffectsEngine
import com.example.lyricpad.audio.UiSound
import com.example.lyricpad.data.AppPreferences
import com.example.lyricpad.data.EditorFontChoice
import com.example.lyricpad.data.LineSpacingChoice
import com.example.lyricpad.data.LyricAlignChoice
import com.example.lyricpad.data.model.AudioFxPreset
import com.example.lyricpad.data.model.AudioMarker
import com.example.lyricpad.data.model.AudioTake
import com.example.lyricpad.data.model.Draft
import com.example.lyricpad.data.model.formatClockDurationMs
import com.example.lyricpad.ui.components.AnimatedEqualizerBars
import com.example.lyricpad.ui.components.BreathingStudioAura
import com.example.lyricpad.ui.components.CelebrationRipple
import com.example.lyricpad.ui.components.CopyMorphIconButton
import com.example.lyricpad.ui.components.DotMatrixBackdrop
import com.example.lyricpad.ui.components.GlassTabMorphBar
import com.example.lyricpad.ui.components.HardwareStatusLed
import com.example.lyricpad.ui.components.HardwareToggleSwitch
import com.example.lyricpad.ui.components.LiquidGlassSurface
import com.example.lyricpad.ui.components.MicroToastPill
import com.example.lyricpad.ui.components.PulseRecordOrb
import com.example.lyricpad.ui.components.RollingSecondsDrum
import com.example.lyricpad.ui.components.WaveformScrubber
import com.example.lyricpad.ui.components.bounceClick
import com.example.lyricpad.ui.theme.AppThemeStyle
import com.example.lyricpad.ui.theme.CompactTimerTextStyle
import com.example.lyricpad.ui.theme.LocalStudioPalette
import com.example.lyricpad.ui.theme.LyricNoterTheme
import com.example.lyricpad.ui.theme.LyricTitleTextStyle
import com.example.lyricpad.ui.theme.MonoDataTextStyle
import com.example.lyricpad.ui.theme.MonoMicroLabelStyle
import com.example.lyricpad.ui.theme.StudioMotion
import com.example.lyricpad.ui.theme.TabularTimerTextStyle
import com.example.lyricpad.ui.theme.shakeOnTrigger
import com.example.lyricpad.util.DraftSharer
import com.example.lyricpad.util.SyllableCounter
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun EditorScreen(
    viewModel: EditorViewModel,
    audioFileStore: AudioFileStore,
    soundEffects: SoundEffectsEngine,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val snackbarHostState = remember { SnackbarHostState() }
    var pendingNewTakeOnPermission by remember { mutableStateOf(false) }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.onRecordButtonClick(addAsNewTake = pendingNewTakeOnPermission)
        }
        pendingNewTakeOnPermission = false
    }

    val beatPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.onImportBackingTrack(uri)
        }
    }

    val handleRecordTap: (Boolean) -> Unit = { addAsNewTake ->
        val hasPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED

        if (hasPermission || uiState.recordingState.isRecording) {
            viewModel.onRecordButtonClick(addAsNewTake = addAsNewTake)
        } else {
            pendingNewTakeOnPermission = addAsNewTake
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    BackHandler {
        viewModel.onNavigateBack(onNavigateBack)
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                viewModel.onAppBackgrounded()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val errorMessage = uiState.recordingState.errorMessage ?: uiState.playbackState.errorMessage
    LaunchedEffect(errorMessage) {
        if (errorMessage != null) {
            snackbarHostState.showSnackbar(errorMessage)
            viewModel.clearAudioErrors()
        }
    }

    val currentSnapshotDraft = uiState.draft.copy(
        title = uiState.title,
        lyrics = uiState.lyrics,
        bpm = uiState.bpm,
        songKey = uiState.songKey,
        capo = uiState.capo,
        fxPreset = uiState.fxPreset,
        markers = uiState.markers,
        backingVolume = uiState.backingVolume
    )

    EditorContent(
        uiState = uiState,
        snackbarHostState = snackbarHostState,
        onBackClick = {
            soundEffects.play(UiSound.TAP)
            viewModel.onNavigateBack(onNavigateBack)
        },
        onTabChange = viewModel::onTabChange,
        onToggleToolsDrawer = viewModel::onToggleToolsDrawer,
        onTitleChange = viewModel::onTitleChange,
        onLyricsChange = { viewModel.onLyricsChange(it) },
        onUndo = viewModel::onUndo,
        onRedo = viewModel::onRedo,
        onInsertSectionTag = viewModel::onInsertSectionTag,
        onInsertChordTag = viewModel::onInsertChordTag,
        onAppendRhymeWord = viewModel::onAppendRhymeWord,
        onPlayChordPad = viewModel::onPlayChordPad,
        onPlayProgression = viewModel::onPlayProgression,
        onInsertProgression = viewModel::onInsertProgression,
        onToggleSyllables = viewModel::onToggleSyllables,
        onToggleRhymes = viewModel::onToggleRhymes,
        onToggleTeleprompter = viewModel::onToggleTeleprompter,
        onTogglePin = viewModel::onTogglePin,
        onSongKeyChange = viewModel::onSongKeyChange,
        onAdjustCapo = viewModel::onAdjustCapo,
        onThemeStyleChange = viewModel::onThemeStyleChange,
        onFontChoiceChange = viewModel::onFontChoiceChange,
        onFontSizeChange = viewModel::onFontSizeChange,
        onLineSpacingChange = viewModel::onLineSpacingChange,
        onTextAlignChange = viewModel::onTextAlignChange,
        onToggleSoundEffects = viewModel::onToggleSoundEffects,
        onCopyClipboard = {
            soundEffects.play(UiSound.SAVE_CHIME)
            DraftSharer.copyToClipboard(context, currentSnapshotDraft)
            viewModel.showToast("Lyrics copied ✓")
        },
        onShareAudioAndLyrics = {
            soundEffects.play(UiSound.POP)
            if (!DraftSharer.shareDraft(context, currentSnapshotDraft, audioFileStore)) {
                viewModel.showToast("No app available to share")
            }
        },
        onShareLyricsOnly = {
            soundEffects.play(UiSound.POP)
            if (!DraftSharer.shareLyricsOnly(context, currentSnapshotDraft)) {
                viewModel.showToast("No app available to share")
            }
        },
        onExportTxt = {
            soundEffects.play(UiSound.POP)
            if (!DraftSharer.exportTxtSheet(context, currentSnapshotDraft)) {
                viewModel.showToast("No app available for .txt export")
            }
        },
        onShareLyricCard = {
            soundEffects.play(UiSound.SAVE_CHIME)
            if (!DraftSharer.shareLyricCardPng(context, currentSnapshotDraft)) {
                viewModel.showToast("No app available to share image")
            }
        },
        onRequestDeleteDraft = viewModel::onRequestDeleteDraft,
        onRecordTap = handleRecordTap,
        onSelectTake = viewModel::onSelectTake,
        onPlayPauseTap = viewModel::onPlayPauseClick,
        onSeekToFraction = viewModel::onSeekToFraction,
        onToggleLoop = viewModel::onToggleLoop,
        onCycleSpeed = viewModel::onCycleSpeed,
        onToggleTrimMode = viewModel::onToggleTrimMode,
        onTrimRangeChange = viewModel::onTrimRangeChange,
        onPreviewTrim = viewModel::onPreviewTrimSelection,
        onApplyTrim = viewModel::onApplyTrimKeepSelection,
        onApplyCutMiddle = viewModel::onApplyCutMiddle,
        onSelectFxPreset = viewModel::onSelectFxPreset,
        onDropMarker = viewModel::onDropMarker,
        onJumpToMarker = viewModel::onJumpToMarker,
        onRemoveMarker = viewModel::onRemoveMarker,
        onPickBackingTrack = {
            soundEffects.play(UiSound.TAP)
            beatPickerLauncher.launch(arrayOf("audio/*"))
        },
        onToggleBackingTrack = viewModel::onToggleBackingTrack,
        onBackingVolumeChange = viewModel::onBackingVolumeChange,
        onToggleSyncBeatWithRecord = viewModel::onToggleSyncBeatWithRecord,
        onRemoveBackingTrack = viewModel::onRemoveBackingTrack,
        onAdjustBpm = viewModel::onAdjustBpm,
        onTapTempo = viewModel::onTapTempo,
        onToggleMetronome = viewModel::onToggleMetronome,
        onRequestDeleteAudio = viewModel::onRequestDeleteAudio,
        onDismissReplaceAudio = viewModel::dismissReplaceAudioDialog,
        onConfirmReplaceAudio = viewModel::confirmReplaceAudio,
        onConfirmAddNewTake = viewModel::confirmAddNewTake,
        onDismissDeleteAudio = viewModel::dismissDeleteAudioDialog,
        onConfirmDeleteAudio = viewModel::confirmDeleteAudio,
        onDismissDeleteDraft = viewModel::dismissDeleteDraftDialog,
        onConfirmDeleteDraft = { viewModel.confirmDeleteDraft(onNavigateBack) },
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun EditorContent(
    uiState: EditorUiState,
    snackbarHostState: SnackbarHostState,
    onBackClick: () -> Unit,
    onTabChange: (EditorTab) -> Unit,
    onToggleToolsDrawer: () -> Unit,
    onTitleChange: (String) -> Unit,
    onLyricsChange: (String) -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onInsertSectionTag: (String) -> Unit,
    onInsertChordTag: (String) -> Unit,
    onAppendRhymeWord: (String) -> Unit,
    onPlayChordPad: (String) -> Unit,
    onPlayProgression: (ChordProgression) -> Unit,
    onInsertProgression: (ChordProgression) -> Unit,
    onToggleSyllables: () -> Unit,
    onToggleRhymes: () -> Unit,
    onToggleTeleprompter: () -> Unit,
    onTogglePin: () -> Unit,
    onSongKeyChange: (String) -> Unit,
    onAdjustCapo: (Int) -> Unit,
    onThemeStyleChange: (AppThemeStyle) -> Unit,
    onFontChoiceChange: (EditorFontChoice) -> Unit,
    onFontSizeChange: (Int) -> Unit,
    onLineSpacingChange: (LineSpacingChoice) -> Unit,
    onTextAlignChange: (LyricAlignChoice) -> Unit,
    onToggleSoundEffects: () -> Unit,
    onCopyClipboard: () -> Unit,
    onShareAudioAndLyrics: () -> Unit,
    onShareLyricsOnly: () -> Unit,
    onExportTxt: () -> Unit,
    onShareLyricCard: () -> Unit,
    onRequestDeleteDraft: () -> Unit,
    onRecordTap: (Boolean) -> Unit,
    onSelectTake: (String) -> Unit,
    onPlayPauseTap: () -> Unit,
    onSeekToFraction: (Float) -> Unit,
    onToggleLoop: () -> Unit,
    onCycleSpeed: () -> Unit,
    onToggleTrimMode: () -> Unit,
    onTrimRangeChange: (Float, Float) -> Unit,
    onPreviewTrim: () -> Unit,
    onApplyTrim: () -> Unit,
    onApplyCutMiddle: () -> Unit,
    onSelectFxPreset: (AudioFxPreset) -> Unit,
    onDropMarker: (String) -> Unit,
    onJumpToMarker: (AudioMarker) -> Unit,
    onRemoveMarker: (String) -> Unit,
    onPickBackingTrack: () -> Unit,
    onToggleBackingTrack: () -> Unit,
    onBackingVolumeChange: (Float) -> Unit,
    onToggleSyncBeatWithRecord: () -> Unit,
    onRemoveBackingTrack: () -> Unit,
    onAdjustBpm: (Int) -> Unit,
    onTapTempo: () -> Unit,
    onToggleMetronome: () -> Unit,
    onRequestDeleteAudio: () -> Unit,
    onDismissReplaceAudio: () -> Unit,
    onConfirmReplaceAudio: () -> Unit,
    onConfirmAddNewTake: () -> Unit,
    onDismissDeleteAudio: () -> Unit,
    onConfirmDeleteAudio: () -> Unit,
    onDismissDeleteDraft: () -> Unit,
    onConfirmDeleteDraft: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalStudioPalette.current
    val isRecordingThisDraft =
        uiState.recordingState.isRecording && uiState.recordingState.draftId == uiState.draft.id
    val isActivePlaybackForThisDraft =
        uiState.playbackState.activeDraftId == uiState.draft.id
    val isPlayingThisDraft = isActivePlaybackForThisDraft && uiState.playbackState.isPlaying

    var showFontSheet by remember { mutableStateOf(false) }
    var showShareSheet by remember { mutableStateOf(false) }

    Box(modifier = modifier.fillMaxSize()) {
        DotMatrixBackdrop()

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = Color.Transparent,
            snackbarHost = { SnackbarHost(snackbarHostState) }
        ) { _ ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .imePadding()
            ) {
                EditorTopBar(
                    draft = uiState.draft,
                    saveStatus = uiState.saveStatus,
                    activeTab = uiState.activeTab,
                    onBackClick = onBackClick,
                    onTabChange = onTabChange,
                    onCopyLyrics = onCopyClipboard,
                    onOpenFonts = { showFontSheet = true },
                    onOpenShare = { showShareSheet = true },
                    onTogglePin = onTogglePin,
                    onDeleteClick = onRequestDeleteDraft
                )

                AnimatedContent(
                    targetState = uiState.activeTab,
                    transitionSpec = {
                        val forward = targetState.ordinal >= initialState.ordinal
                        (fadeIn(tween(StudioMotion.FAST_MS, easing = StudioMotion.DecelerateCurve)) +
                            slideInVertically(tween(StudioMotion.FAST_MS, easing = StudioMotion.DecelerateCurve)) {
                                if (forward) it / 24 else -it / 24
                            }).togetherWith(fadeOut(tween(StudioMotion.MICRO_MS)))
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    label = "editorTabSwitch"
                ) { tab ->
                    when (tab) {
                        EditorTab.WRITE -> {
                            WriteLyricsBody(
                                uiState = uiState,
                                isRecording = isRecordingThisDraft,
                                isPlaying = isPlayingThisDraft,
                                isActivePlayback = isActivePlaybackForThisDraft,
                                onToggleToolsDrawer = onToggleToolsDrawer,
                                onTitleChange = onTitleChange,
                                onLyricsChange = onLyricsChange,
                                onUndo = onUndo,
                                onRedo = onRedo,
                                onInsertSectionTag = onInsertSectionTag,
                                onInsertChordTag = onInsertChordTag,
                                onAppendRhymeWord = onAppendRhymeWord,
                                onToggleSyllables = onToggleSyllables,
                                onToggleRhymes = onToggleRhymes,
                                onSelectTake = onSelectTake,
                                onAddNewTakeTap = { onRecordTap(true) },
                                onRecordTap = { onRecordTap(false) },
                                onPlayPauseTap = onPlayPauseTap,
                                onToggleBeat = onToggleBackingTrack,
                                onSeekToFraction = onSeekToFraction,
                                onToggleLoop = onToggleLoop,
                                onCycleSpeed = onCycleSpeed,
                                onDeleteAudioTap = onRequestDeleteAudio
                            )
                        }

                        EditorTab.AUDIO -> {
                            AudioLabBody(
                                uiState = uiState,
                                isRecording = isRecordingThisDraft,
                                isPlaying = isPlayingThisDraft,
                                isActivePlayback = isActivePlaybackForThisDraft,
                                onRecordTap = { onRecordTap(false) },
                                onAddNewTakeTap = { onRecordTap(true) },
                                onSelectTake = onSelectTake,
                                onPlayPauseTap = onPlayPauseTap,
                                onSeekToFraction = onSeekToFraction,
                                onToggleLoop = onToggleLoop,
                                onCycleSpeed = onCycleSpeed,
                                onToggleTrimMode = onToggleTrimMode,
                                onTrimRangeChange = onTrimRangeChange,
                                onPreviewTrim = onPreviewTrim,
                                onApplyTrim = onApplyTrim,
                                onApplyCutMiddle = onApplyCutMiddle,
                                onSelectFxPreset = onSelectFxPreset,
                                onDropMarker = onDropMarker,
                                onJumpToMarker = onJumpToMarker,
                                onRemoveMarker = onRemoveMarker,
                                onPickBackingTrack = onPickBackingTrack,
                                onToggleBackingTrack = onToggleBackingTrack,
                                onBackingVolumeChange = onBackingVolumeChange,
                                onToggleSyncBeatWithRecord = onToggleSyncBeatWithRecord,
                                onRemoveBackingTrack = onRemoveBackingTrack,
                                onDeleteAudioTap = onRequestDeleteAudio
                            )
                        }

                        EditorTab.CRAFT -> {
                            SongcraftBody(
                                uiState = uiState,
                                isRecording = isRecordingThisDraft,
                                onSwitchToWrite = { onTabChange(EditorTab.WRITE) },
                                onRecordTap = { onRecordTap(false) },
                                onSongKeyChange = onSongKeyChange,
                                onAdjustCapo = onAdjustCapo,
                                onPlayChordPad = onPlayChordPad,
                                onPlayProgression = onPlayProgression,
                                onInsertProgression = onInsertProgression,
                                onAdjustBpm = onAdjustBpm,
                                onTapTempo = onTapTempo,
                                onToggleMetronome = onToggleMetronome,
                                onToggleTeleprompter = onToggleTeleprompter
                            )
                        }
                    }
                }
            }
        }

        MicroToastPill(
            message = uiState.toastMessage,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 60.dp)
        )
    }

    if (showFontSheet) {
        ModalBottomSheet(
            onDismissRequest = { showFontSheet = false },
            containerColor = palette.card
        ) {
            TypographyCustomizerSheet(
                preferences = uiState.preferences,
                onThemeStyleChange = onThemeStyleChange,
                onFontChoiceChange = onFontChoiceChange,
                onFontSizeChange = onFontSizeChange,
                onLineSpacingChange = onLineSpacingChange,
                onTextAlignChange = onTextAlignChange,
                onToggleSoundEffects = onToggleSoundEffects
            )
        }
    }

    if (showShareSheet) {
        ModalBottomSheet(
            onDismissRequest = { showShareSheet = false },
            containerColor = palette.card
        ) {
            ShareExportSheet(
                hasAudio = uiState.draft.hasAudio,
                onShareAudioAndLyrics = {
                    showShareSheet = false
                    onShareAudioAndLyrics()
                },
                onShareLyricCard = {
                    showShareSheet = false
                    onShareLyricCard()
                },
                onExportTxt = {
                    showShareSheet = false
                    onExportTxt()
                },
                onShareLyricsOnly = {
                    showShareSheet = false
                    onShareLyricsOnly()
                },
                onCopyClipboard = {
                    showShareSheet = false
                    onCopyClipboard()
                }
            )
        }
    }

    if (uiState.showReplaceAudioDialog) {
        AlertDialog(
            onDismissRequest = onDismissReplaceAudio,
            containerColor = palette.card,
            title = { Text("Record melody take", style = MaterialTheme.typography.titleMedium, color = palette.inkPrimary) },
            text = {
                Text(
                    text = "Save this as a new take (recommended) or replace the active take?",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.inkSecondary
                )
            },
            confirmButton = {
                TextButton(onClick = onConfirmAddNewTake) {
                    Text("Add Take", color = palette.inkPrimary, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = onDismissReplaceAudio) { Text("Cancel", color = palette.inkSecondary) }
                    TextButton(onClick = onConfirmReplaceAudio) {
                        Text("Replace", color = palette.recColor, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        )
    }

    if (uiState.showDeleteAudioDialog) {
        AlertDialog(
            onDismissRequest = onDismissDeleteAudio,
            containerColor = palette.card,
            title = { Text("Remove active audio take?", style = MaterialTheme.typography.titleMedium, color = palette.inkPrimary) },
            text = {
                Text(
                    text = "Your lyrics stay untouched. Only the active audio take will be deleted.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.inkSecondary
                )
            },
            confirmButton = {
                TextButton(onClick = onConfirmDeleteAudio) {
                    Text("Remove", color = palette.recColor, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissDeleteAudio) { Text("Cancel", color = palette.inkPrimary) }
            }
        )
    }

    if (uiState.showDeleteDraftDialog) {
        AlertDialog(
            onDismissRequest = onDismissDeleteDraft,
            containerColor = palette.card,
            title = { Text("Delete this draft?", style = MaterialTheme.typography.titleMedium, color = palette.inkPrimary) },
            text = {
                Text(
                    text = "This permanently deletes the lyrics, backing beat, and all attached audio takes.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.inkSecondary
                )
            },
            confirmButton = {
                TextButton(onClick = onConfirmDeleteDraft) {
                    Text("Delete", color = palette.recColor, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissDeleteDraft) { Text("Cancel", color = palette.inkPrimary) }
            }
        )
    }
}

@Composable
private fun EditorTopBar(
    draft: Draft,
    saveStatus: SaveStatus,
    activeTab: EditorTab,
    onBackClick: () -> Unit,
    onTabChange: (EditorTab) -> Unit,
    onCopyLyrics: () -> Unit,
    onOpenFonts: () -> Unit,
    onOpenShare: () -> Unit,
    onTogglePin: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val palette = LocalStudioPalette.current
    var menuExpanded by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LiquidGlassSurface(
                    cornerRadius = 19.dp,
                    elevated = true,
                    onClick = onBackClick,
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                            contentDescription = "Back",
                            tint = palette.inkPrimary,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }

                AnimatedVisibility(
                    visible = saveStatus != SaveStatus.IDLE,
                    enter = fadeIn(tween(StudioMotion.FAST_MS)) + slideInVertically(tween(StudioMotion.FAST_MS)) { -it / 2 },
                    exit = fadeOut(tween(StudioMotion.MICRO_MS))
                ) {
                    LiquidGlassSurface(cornerRadius = 14.dp) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            HardwareStatusLed(
                                color = if (saveStatus == SaveStatus.SAVING) palette.signalAccent else palette.successColor,
                                isPulsing = saveStatus == SaveStatus.SAVING,
                                sizeDp = 5.5.dp
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (saveStatus == SaveStatus.SAVING) "SAVING" else "SAVED",
                                style = MonoMicroLabelStyle,
                                color = palette.inkSecondary
                            )
                        }
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CopyMorphIconButton(onCopy = onCopyLyrics, sizeDp = 36.dp)

                LiquidGlassSurface(
                    cornerRadius = 18.dp,
                    onClick = onOpenFonts,
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                        Icon(
                            imageVector = Icons.Rounded.TextFields,
                            contentDescription = "Theme & Fonts",
                            tint = palette.inkPrimary,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }

                LiquidGlassSurface(
                    cornerRadius = 18.dp,
                    onClick = onOpenShare,
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = "Share & Export",
                            tint = palette.inkPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                Box {
                    LiquidGlassSurface(
                        cornerRadius = 18.dp,
                        onClick = { menuExpanded = true },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                            Icon(
                                imageVector = Icons.Rounded.MoreHoriz,
                                contentDescription = "More options",
                                tint = palette.inkPrimary,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false },
                        containerColor = palette.card
                    ) {
                        DropdownMenuItem(
                            text = { Text(if (draft.isPinned) "Unpin draft" else "Pin draft", color = palette.inkPrimary) },
                            leadingIcon = { Icon(Icons.Rounded.PushPin, contentDescription = null, tint = palette.inkPrimary) },
                            onClick = {
                                menuExpanded = false
                                onTogglePin()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Delete draft", color = palette.recColor) },
                            leadingIcon = { Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = palette.recColor) },
                            onClick = {
                                menuExpanded = false
                                onDeleteClick()
                            }
                        )
                    }
                }
            }
        }

        // 60fps GPU-translated Liquid Glass 3-tab selector
        GlassTabMorphBar(
            labels = EditorTab.entries.map { it.label },
            selectedIndex = activeTab.ordinal,
            onSelect = { index -> onTabChange(EditorTab.entries[index]) }
        )
    }
}

@Suppress("DEPRECATION")
@Composable
private fun WriteLyricsBody(
    uiState: EditorUiState,
    isRecording: Boolean,
    isPlaying: Boolean,
    isActivePlayback: Boolean,
    onToggleToolsDrawer: () -> Unit,
    onTitleChange: (String) -> Unit,
    onLyricsChange: (String) -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onInsertSectionTag: (String) -> Unit,
    onInsertChordTag: (String) -> Unit,
    onAppendRhymeWord: (String) -> Unit,
    onToggleSyllables: () -> Unit,
    onToggleRhymes: () -> Unit,
    onSelectTake: (String) -> Unit,
    onAddNewTakeTap: () -> Unit,
    onRecordTap: () -> Unit,
    onPlayPauseTap: () -> Unit,
    onToggleBeat: () -> Unit,
    onSeekToFraction: (Float) -> Unit,
    onToggleLoop: () -> Unit,
    onCycleSpeed: () -> Unit,
    onDeleteAudioTap: () -> Unit
) {
    val palette = LocalStudioPalette.current
    val prefs = uiState.preferences
    val dynamicLyricStyle = TextStyle(
        fontFamily = prefs.fontChoice.fontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = prefs.fontSizeSp.sp,
        lineHeight = prefs.lineHeightSp,
        textAlign = prefs.textAlign.textAlign,
        color = palette.inkPrimary,
        platformStyle = PlatformTextStyle(includeFontPadding = true),
        lineHeightStyle = LineHeightStyle(
            alignment = LineHeightStyle.Alignment.Center,
            trim = LineHeightStyle.Trim.None
        )
    )
    val dynamicTitleStyle = LyricTitleTextStyle.copy(
        fontFamily = prefs.fontChoice.fontFamily,
        textAlign = prefs.textAlign.textAlign
    )

    var titleFocused by remember { mutableStateOf(false) }
    val titleUnderlineColor by animateColorAsState(
        targetValue = if (titleFocused) palette.signalAccent else palette.hairline,
        animationSpec = tween(StudioMotion.FAST_MS),
        label = "titleUnderline"
    )

    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
        ) {
            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    if (uiState.title.isEmpty()) {
                        Text(
                            text = "Untitled song idea...",
                            style = dynamicTitleStyle,
                            color = palette.inkTertiary,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    BasicTextField(
                        value = uiState.title,
                        onValueChange = onTitleChange,
                        textStyle = dynamicTitleStyle.copy(color = palette.inkPrimary),
                        cursorBrush = SolidColor(palette.signalAccent),
                        singleLine = false,
                        maxLines = 2,
                        modifier = Modifier
                            .fillMaxWidth()
                            .onFocusChanged { titleFocused = it.isFocused }
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                LiquidGlassSurface(
                    cornerRadius = 14.dp,
                    activeHighlight = uiState.isToolsExpanded,
                    onClick = onToggleToolsDrawer
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = "Toggle writing tools",
                            tint = if (uiState.isToolsExpanded) palette.onAccentSolid else palette.inkSecondary,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "TOOLS",
                            style = MonoMicroLabelStyle,
                            color = if (uiState.isToolsExpanded) palette.onAccentSolid else palette.inkSecondary
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = uiState.isToolsExpanded,
                enter = expandVertically(spring(stiffness = Spring.StiffnessMedium)) + fadeIn(),
                exit = shrinkVertically(spring(stiffness = Spring.StiffnessMedium)) + fadeOut()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = palette.card,
                        border = BorderStroke(palette.borderWidthDp, palette.border),
                        modifier = Modifier
                            .size(28.dp)
                            .bounceClick(enabled = uiState.canUndo, onClick = onUndo)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Undo,
                                contentDescription = "Undo",
                                tint = if (uiState.canUndo) palette.inkPrimary else palette.inkTertiary,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = palette.card,
                        border = BorderStroke(palette.borderWidthDp, palette.border),
                        modifier = Modifier
                            .size(28.dp)
                            .bounceClick(enabled = uiState.canRedo, onClick = onRedo)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Redo,
                                contentDescription = "Redo",
                                tint = if (uiState.canRedo) palette.inkPrimary else palette.inkTertiary,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }

                    ToolToggleChip(label = "Rhymes", selected = uiState.showRhymes, onClick = onToggleRhymes)
                    ToolToggleChip(label = "Meter", selected = uiState.showSyllables, onClick = onToggleSyllables)

                    listOf("Verse", "Chorus", "Bridge", "Hook").forEach { tag ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = palette.card,
                            border = BorderStroke(palette.borderWidthDp, palette.border),
                            modifier = Modifier.bounceClick { onInsertSectionTag(tag) }
                        ) {
                            Text(
                                text = "+ $tag",
                                style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.sp),
                                color = palette.inkSecondary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }

                    listOf("Am", "F", "C", "G", "Dm", "Em").forEach { chord ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = palette.softSurface,
                            border = BorderStroke(palette.borderWidthDp, palette.border),
                            modifier = Modifier.bounceClick { onInsertChordTag(chord) }
                        ) {
                            Text(
                                text = chord,
                                style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.sp),
                                color = palette.inkPrimary,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = titleUnderlineColor, thickness = if (titleFocused) 1.5.dp else 0.85.dp)
            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 240.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 240.dp)
                ) {
                    if (uiState.lyrics.isEmpty()) {
                        Text(
                            text = "Write freely in English, Devanagari, or Romanized Hindi/Urdu...\n\nHum a melody anytime with the bar below.",
                            style = dynamicLyricStyle,
                            color = palette.inkTertiary,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    BasicTextField(
                        value = uiState.lyrics,
                        onValueChange = onLyricsChange,
                        textStyle = dynamicLyricStyle,
                        cursorBrush = SolidColor(palette.accentSolid),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 240.dp)
                    )
                }

                AnimatedVisibility(
                    visible = (uiState.showSyllables || uiState.showRhymes) && uiState.lyrics.isNotBlank()
                ) {
                    val lineHeightDp = (prefs.fontSizeSp * prefs.lineSpacing.multiplier).dp
                    val lines = uiState.lyrics.lines()
                    Column(
                        modifier = Modifier.padding(start = 8.dp),
                        horizontalAlignment = Alignment.End
                    ) {
                        lines.forEachIndexed { idx, line ->
                            val rhymeInfo = uiState.rhymeAnalysis.getOrNull(idx)
                            val syllables = if (uiState.showSyllables) SyllableCounter.countLine(line) else 0
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.height(lineHeightDp)
                            ) {
                                if (uiState.showRhymes && rhymeInfo?.groupLabel != null) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = if (rhymeInfo.groupIndex % 2 == 0) palette.accentSolid else palette.highlightDot
                                    ) {
                                        Text(
                                            text = rhymeInfo.groupLabel,
                                            style = CompactTimerTextStyle.copy(fontSize = 10.sp),
                                            color = if (rhymeInfo.groupIndex % 2 == 0) palette.onAccentSolid else palette.inkPrimary,
                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                        )
                                    }
                                }
                                if (uiState.showSyllables) {
                                    Text(
                                        text = if (syllables > 0) "$syllables" else "·",
                                        style = CompactTimerTextStyle.copy(fontSize = 11.sp),
                                        color = if (syllables > 0) palette.inkSecondary else palette.inkTertiary.copy(alpha = 0.4f)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }

        AnimatedVisibility(visible = uiState.showRhymes && uiState.rhymeSuggestions != null) {
            val suggestions = uiState.rhymeSuggestions
            if (suggestions != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${suggestions.first} →",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.inkSecondary
                    )
                    suggestions.second.forEach { word ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = palette.card,
                            border = BorderStroke(palette.borderWidthDp, palette.border),
                            modifier = Modifier.bounceClick { onAppendRhymeWord(word) }
                        ) {
                            Text(
                                text = word,
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.inkPrimary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }
        }

        MonochromeAudioDock(
            draft = uiState.draft,
            celebrationTick = uiState.celebrationTick,
            isRecording = isRecording,
            recordingState = uiState.recordingState,
            isPlaying = isPlaying,
            playbackState = uiState.playbackState,
            isActivePlayback = isActivePlayback,
            isBeatPlaying = uiState.backingTrackState.isPlaying,
            onSelectTake = onSelectTake,
            onAddNewTakeTap = onAddNewTakeTap,
            onRecordTap = onRecordTap,
            onPlayPauseTap = onPlayPauseTap,
            onToggleBeat = onToggleBeat,
            onSeekToFraction = onSeekToFraction,
            onToggleLoop = onToggleLoop,
            onCycleSpeed = onCycleSpeed,
            onDeleteAudioTap = onDeleteAudioTap
        )
    }
}

@Composable
private fun AudioLabBody(
    uiState: EditorUiState,
    isRecording: Boolean,
    isPlaying: Boolean,
    isActivePlayback: Boolean,
    onRecordTap: () -> Unit,
    onAddNewTakeTap: () -> Unit,
    onSelectTake: (String) -> Unit,
    onPlayPauseTap: () -> Unit,
    onSeekToFraction: (Float) -> Unit,
    onToggleLoop: () -> Unit,
    onCycleSpeed: () -> Unit,
    onToggleTrimMode: () -> Unit,
    onTrimRangeChange: (Float, Float) -> Unit,
    onPreviewTrim: () -> Unit,
    onApplyTrim: () -> Unit,
    onApplyCutMiddle: () -> Unit,
    onSelectFxPreset: (AudioFxPreset) -> Unit,
    onDropMarker: (String) -> Unit,
    onJumpToMarker: (AudioMarker) -> Unit,
    onRemoveMarker: (String) -> Unit,
    onPickBackingTrack: () -> Unit,
    onToggleBackingTrack: () -> Unit,
    onBackingVolumeChange: (Float) -> Unit,
    onToggleSyncBeatWithRecord: () -> Unit,
    onRemoveBackingTrack: () -> Unit,
    onDeleteAudioTap: () -> Unit
) {
    val palette = LocalStudioPalette.current
    val activeTake = uiState.draft.activeTake
    val displayMs = when {
        isRecording -> uiState.recordingState.elapsedMs
        isActivePlayback -> uiState.playbackState.positionMs
        else -> activeTake?.durationMs ?: 0L
    }
    val totalMs = activeTake?.durationMs?.coerceAtLeast(1L) ?: 1L
    val totalSeconds = (displayMs / 1000L).toInt()
    val minutes = totalSeconds / 60

    val markerFractions = remember(uiState.markers, totalMs) {
        uiState.markers.map { (it.positionMs.toFloat() / totalMs.toFloat()).coerceIn(0f, 1f) }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Spacer(modifier = Modifier.height(2.dp))

            // 1. Asymmetric Bento Hero Row (58% Timecode + Status / 42% Drum + Quick Pin Tags)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LiquidGlassSurface(
                    elevated = true,
                    modifier = Modifier.weight(1.38f)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                    ) {
                        BreathingStudioAura(
                            isActive = isRecording || isPlaying,
                            color = if (isRecording) palette.signalAccent else palette.accentSolid,
                            modifier = Modifier
                                .size(98.dp)
                                .align(Alignment.CenterEnd)
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                HardwareStatusLed(
                                    color = when {
                                        isRecording -> palette.signalAccent
                                        isPlaying -> palette.successColor
                                        else -> palette.inkSecondary
                                    },
                                    isPulsing = isRecording || isPlaying,
                                    sizeDp = 6.dp
                                )
                                Text(
                                    text = when {
                                        isRecording -> "LIVE REC"
                                        uiState.draft.effectiveTakes.isEmpty() -> "STANDBY"
                                        else -> "${uiState.draft.effectiveTakes.size} TAKES"
                                    },
                                    style = MonoMicroLabelStyle,
                                    color = if (isRecording) palette.signalAccent else palette.inkTertiary
                                )
                            }

                            Text(
                                text = String.format(Locale.US, "%02d:%02d", minutes, totalSeconds % 60),
                                style = MaterialTheme.typography.headlineLarge.copy(
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 42.sp,
                                    lineHeight = 46.sp,
                                    letterSpacing = (-1.5).sp,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = if (isRecording) palette.signalAccent else palette.inkPrimary
                            )

                            Text(
                                text = "FX · ${uiState.fxPreset.label.uppercase()}",
                                style = MonoMicroLabelStyle,
                                color = palette.inkSecondary
                            )
                        }
                    }
                }

                LiquidGlassSurface(
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        RollingSecondsDrum(totalSeconds = totalSeconds, isLive = isRecording || isPlaying)

                        if (uiState.draft.hasAudio || isRecording) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                listOf("Pin", "Hook", "Verse").forEach { tag ->
                                    LiquidGlassSurface(
                                        cornerRadius = 10.dp,
                                        onClick = { onDropMarker(tag) }
                                    ) {
                                        Text(
                                            text = tag,
                                            style = MonoMicroLabelStyle.copy(fontSize = 9.sp),
                                            color = palette.inkPrimary,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        } else {
                            Text(
                                text = "PIN MARKERS",
                                style = MonoMicroLabelStyle.copy(fontSize = 9.sp),
                                color = palette.inkTertiary
                            )
                        }
                    }
                }
            }

            // 2. Takes Selector Strip
            TakeSelectorRow(
                takes = uiState.draft.effectiveTakes,
                activeTakeId = activeTake?.id,
                isRecording = isRecording,
                onSelectTake = onSelectTake,
                onAddNewTakeTap = onAddNewTakeTap
            )

            // 3. Waveform Timeline + Preview Range & Non-Destructive Trim/Cut + Markers Card
            LiquidGlassSurface(
                elevated = true,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    WaveformScrubber(
                        samples = if (isRecording) uiState.recordingState.liveLevels else uiState.draft.effectiveWaveform,
                        progress = when {
                            isRecording -> 1f
                            isActivePlayback -> uiState.playbackState.progress
                            else -> 0f
                        },
                        isRecording = isRecording,
                        interactive = activeTake != null && !isRecording,
                        onSeek = onSeekToFraction,
                        showRulerTicks = true,
                        markerFractions = markerFractions,
                        trimRange = if (uiState.isTrimMode && activeTake != null) {
                            uiState.trimStartFraction..uiState.trimEndFraction
                        } else {
                            null
                        },
                        onTrimRangeChange = onTrimRangeChange
                    )

                    // Non-Destructive Trim / Cut Action Panel with Preview Range
                    AnimatedVisibility(visible = uiState.isTrimMode && activeTake != null && !isRecording) {
                        val (sMs, eMs) = AudioEditorEngine.computeTrimBounds(
                            totalMs,
                            uiState.trimStartFraction,
                            uiState.trimEndFraction
                        )
                        Column(
                            modifier = Modifier
                                .padding(top = 12.dp)
                                .shakeOnTrigger(uiState.trimErrorShakeTick)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "SLICE ${formatClockDurationMs(sMs)} – ${formatClockDurationMs(eMs)} · SAVES NEW TAKE",
                                    style = MonoMicroLabelStyle,
                                    color = palette.inkSecondary
                                )
                                if (uiState.isProcessingAudio) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(15.dp),
                                        strokeWidth = 2.dp,
                                        color = palette.signalAccent
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                LiquidGlassSurface(
                                    cornerRadius = 14.dp,
                                    onClick = { if (!uiState.isProcessingAudio) onPreviewTrim() },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(36.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxSize(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = palette.signalAccent, modifier = Modifier.size(15.dp))
                                        Spacer(modifier = Modifier.width(3.dp))
                                        Text("Preview", style = MaterialTheme.typography.labelMedium, color = palette.inkPrimary)
                                    }
                                }
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = palette.accentSolid,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(36.dp)
                                        .bounceClick(enabled = !uiState.isProcessingAudio, onClick = onApplyTrim)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Icon(Icons.Rounded.ContentCut, contentDescription = null, tint = palette.onAccentSolid, modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Keep Trim", style = MaterialTheme.typography.labelMedium, color = palette.onAccentSolid)
                                    }
                                }
                                LiquidGlassSurface(
                                    cornerRadius = 14.dp,
                                    onClick = { if (!uiState.isProcessingAudio) onApplyCutMiddle() },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(36.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                        Text("Cut Middle", style = MaterialTheme.typography.labelMedium, color = palette.signalAccent)
                                    }
                                }
                            }
                        }
                    }

                    // Pinned Waveform Markers
                    AnimatedVisibility(visible = uiState.markers.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 10.dp)
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            uiState.markers.forEach { marker ->
                                LiquidGlassSurface(
                                    cornerRadius = 12.dp,
                                    onClick = { onJumpToMarker(marker) }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        HardwareStatusLed(color = palette.signalAccent, isPulsing = false, sizeDp = 5.dp)
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text(
                                            text = marker.label,
                                            style = MonoMicroLabelStyle.copy(fontSize = 10.sp),
                                            color = palette.inkPrimary
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "Remove marker",
                                            tint = palette.inkTertiary,
                                            modifier = Modifier
                                                .size(13.dp)
                                                .clickable { onRemoveMarker(marker.id) }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    val takeIndex = uiState.draft.effectiveTakes.indexOfFirst { it.id == activeTake?.id }
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = palette.accentSolid,
                        border = BorderStroke(0.75.dp, palette.specularTop.copy(alpha = 0.3f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(
                                    text = when {
                                        isRecording -> "RECORDING LIVE"
                                        takeIndex >= 0 -> "TAKE ${takeIndex + 1} · ${uiState.playbackState.playbackSpeed}x · ${uiState.fxPreset.label.uppercase()}"
                                        else -> "NO TAKE SELECTED"
                                    },
                                    style = MonoMicroLabelStyle,
                                    color = palette.onAccentSolid.copy(alpha = 0.68f)
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = if (activeTake != null) "Tap Play or drag ruler" else "Tap Rec orb below",
                                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp),
                                    color = palette.onAccentSolid
                                )
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (activeTake != null && !isRecording) {
                                    Surface(
                                        shape = CircleShape,
                                        color = if (isPlaying) palette.signalAccent else palette.onAccentSolid.copy(alpha = 0.16f),
                                        modifier = Modifier
                                            .size(38.dp)
                                            .bounceClick(onClick = onPlayPauseTap)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                                contentDescription = if (isPlaying) "Pause" else "Play",
                                                tint = if (isPlaying) Color.White else palette.onAccentSolid,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = formatClockDurationMs(displayMs),
                                    style = TabularTimerTextStyle.copy(fontSize = 21.sp),
                                    color = palette.onAccentSolid
                                )
                            }
                        }
                    }

                    if (activeTake != null && !isRecording) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            SmallControlPill(
                                label = if (uiState.isTrimMode) "Done Trim" else "Trim / Cut",
                                selected = uiState.isTrimMode,
                                onClick = onToggleTrimMode,
                                modifier = Modifier.weight(1.1f)
                            )
                            SmallControlPill(
                                label = if (uiState.playbackState.isLooping) "Loop On" else "Loop",
                                selected = uiState.playbackState.isLooping,
                                onClick = onToggleLoop,
                                modifier = Modifier.weight(0.9f)
                            )
                            SmallControlPill(
                                label = "${uiState.playbackState.playbackSpeed}x",
                                selected = uiState.playbackState.playbackSpeed != 1.0f,
                                onClick = onCycleSpeed,
                                modifier = Modifier.weight(0.75f)
                            )
                            SmallControlPill(
                                label = "Delete",
                                selected = false,
                                isDestructive = true,
                                onClick = onDeleteAudioTap,
                                modifier = Modifier.weight(0.85f)
                            )
                        }
                    }
                }
            }

            // 4. Vocal FX Presets Bento Strip
            LiquidGlassSurface(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "VOCAL FX PRESETS",
                        style = MonoMicroLabelStyle,
                        color = palette.inkTertiary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AudioFxPreset.entries.forEach { preset ->
                            val selected = uiState.fxPreset == preset
                            LiquidGlassSurface(
                                cornerRadius = 14.dp,
                                activeHighlight = selected,
                                onClick = { onSelectFxPreset(preset) }
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = preset.label,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = if (selected) palette.onAccentSolid else palette.inkPrimary
                                    )
                                    Text(
                                        text = preset.tag,
                                        style = MonoMicroLabelStyle.copy(fontSize = 9.sp),
                                        color = if (selected) palette.onAccentSolid.copy(alpha = 0.72f) else palette.inkTertiary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 5. Background Beat / Instrumental Import & Mixer Card
            BackingTrackCard(
                draft = uiState.draft,
                backingVolume = uiState.backingVolume,
                isBeatPlaying = uiState.backingTrackState.isPlaying && uiState.backingTrackState.activeDraftId == uiState.draft.id,
                syncWithRecord = uiState.backingTrackState.syncWithRecord,
                onPickBackingTrack = onPickBackingTrack,
                onToggleBackingTrack = onToggleBackingTrack,
                onBackingVolumeChange = onBackingVolumeChange,
                onToggleSyncBeatWithRecord = onToggleSyncBeatWithRecord,
                onRemoveBackingTrack = onRemoveBackingTrack
            )
        }

        // Single centered floating Signal Red Record/Stop orb (top bar handles tab switching)
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 20.dp),
            contentAlignment = Alignment.Center
        ) {
            CelebrationRipple(triggerKey = uiState.celebrationTick)
            FloatingRecordOrb(isRecording = isRecording, onClick = onRecordTap)
        }
    }
}

@Composable
private fun FloatingRecordOrb(
    isRecording: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalStudioPalette.current
    LiquidGlassSurface(
        cornerRadius = 28.dp,
        elevated = true,
        onClick = onClick,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = palette.signalAccent,
                modifier = Modifier.size(28.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (isRecording) Icons.Rounded.Stop else Icons.Rounded.Mic,
                        contentDescription = if (isRecording) "Stop recording" else "Record",
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            Text(
                text = if (isRecording) "STOP REC" else "RECORD",
                style = MonoMicroLabelStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold),
                color = palette.inkPrimary
            )
        }
    }
}

@Composable
private fun BackingTrackCard(
    draft: Draft,
    backingVolume: Float,
    isBeatPlaying: Boolean,
    syncWithRecord: Boolean,
    onPickBackingTrack: () -> Unit,
    onToggleBackingTrack: () -> Unit,
    onBackingVolumeChange: (Float) -> Unit,
    onToggleSyncBeatWithRecord: () -> Unit,
    onRemoveBackingTrack: () -> Unit
) {
    val palette = LocalStudioPalette.current
    LiquidGlassSurface(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "BACKING BEAT / INSTRUMENTAL",
                        style = MonoMicroLabelStyle,
                        color = palette.inkTertiary
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = draft.backingDisplayName ?: "Import MP3, WAV, or M4A beat",
                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp),
                        color = palette.inkPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (!draft.hasBackingTrack) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = palette.accentSolid,
                        modifier = Modifier.bounceClick(onClick = onPickBackingTrack)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.LibraryMusic, contentDescription = null, tint = palette.onAccentSolid, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text("Import", style = MaterialTheme.typography.labelMedium, color = palette.onAccentSolid)
                        }
                    }
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        LiquidGlassSurface(
                            cornerRadius = 18.dp,
                            activeHighlight = isBeatPlaying,
                            onClick = onToggleBackingTrack,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                Icon(
                                    imageVector = if (isBeatPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = "Play beat",
                                    tint = if (isBeatPlaying) palette.onAccentSolid else palette.inkPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        LiquidGlassSurface(
                            cornerRadius = 18.dp,
                            onClick = onRemoveBackingTrack,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove beat", tint = palette.signalAccent, modifier = Modifier.size(17.dp))
                            }
                        }
                    }
                }
            }

            AnimatedVisibility(visible = draft.hasBackingTrack) {
                Column(modifier = Modifier.padding(top = 10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = "MIX VOL ${(backingVolume * 100).toInt()}%",
                                style = MonoMicroLabelStyle,
                                color = palette.inkPrimary
                            )
                            Text(
                                text = "Sync beat on Play & Rec",
                                style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.sp),
                                color = palette.inkSecondary
                            )
                        }
                        HardwareToggleSwitch(
                            checked = syncWithRecord,
                            onToggle = onToggleSyncBeatWithRecord
                        )
                    }

                    Slider(
                        value = backingVolume,
                        onValueChange = onBackingVolumeChange,
                        colors = SliderDefaults.colors(
                            thumbColor = palette.signalAccent,
                            activeTrackColor = palette.signalAccent,
                            inactiveTrackColor = palette.warmSand
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun SongcraftBody(
    uiState: EditorUiState,
    isRecording: Boolean,
    onSwitchToWrite: () -> Unit,
    onRecordTap: () -> Unit,
    onSongKeyChange: (String) -> Unit,
    onAdjustCapo: (Int) -> Unit,
    onPlayChordPad: (String) -> Unit,
    onPlayProgression: (ChordProgression) -> Unit,
    onInsertProgression: (ChordProgression) -> Unit,
    onAdjustBpm: (Int) -> Unit,
    onTapTempo: () -> Unit,
    onToggleMetronome: () -> Unit,
    onToggleTeleprompter: () -> Unit
) {
    val palette = LocalStudioPalette.current
    val teleprompterScroll = rememberScrollState()
    LaunchedEffect(uiState.isTeleprompterActive, uiState.bpm) {
        if (uiState.isTeleprompterActive) {
            while (true) {
                if (teleprompterScroll.value < teleprompterScroll.maxValue) {
                    teleprompterScroll.scrollTo(teleprompterScroll.value + 1)
                } else {
                    teleprompterScroll.scrollTo(0)
                }
                val stepDelay = (4200L / uiState.bpm.coerceIn(45, 200)).coerceIn(18L, 80L)
                delay(stepDelay)
            }
        }
    }

    val sections = remember(uiState.lyrics) { uiState.draft.copy(lyrics = uiState.lyrics).sectionHeaders() }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Spacer(modifier = Modifier.height(2.dp))

            // Asymmetric Bento Top Summary (62% Song Telemetry / 38% Capo & Key Stepper)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LiquidGlassSurface(
                    elevated = true,
                    onClick = onSwitchToWrite,
                    modifier = Modifier.weight(1.45f)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "SONG TELEMETRY",
                            style = MonoMicroLabelStyle,
                            color = palette.inkTertiary
                        )
                        Text(
                            text = uiState.title.ifBlank { uiState.draft.displayTitle() },
                            style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp, fontWeight = FontWeight.SemiBold),
                            color = palette.inkPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${uiState.draft.wordCount()}w · ~${uiState.draft.estimatedSingSeconds()}s sing",
                            style = MonoDataTextStyle.copy(fontSize = 12.sp),
                            color = palette.inkSecondary
                        )
                    }
                }

                LiquidGlassSurface(
                    onClick = {
                        val delta = if (uiState.capo >= 7) -uiState.capo else 1
                        onAdjustCapo(delta)
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "KEY · CAPO",
                            style = MonoMicroLabelStyle,
                            color = palette.inkTertiary
                        )
                        Text(
                            text = uiState.songKey,
                            style = TabularTimerTextStyle.copy(fontSize = 20.sp),
                            color = palette.signalAccent
                        )
                        Text(
                            text = if (uiState.capo == 0) "Open · Tap +Capo" else "Capo ${uiState.capo}",
                            style = MonoMicroLabelStyle.copy(fontSize = 10.sp),
                            color = palette.inkSecondary
                        )
                    }
                }
            }

            // Key Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                listOf("C", "Dm", "Em", "F", "G", "Am", "Bm", "F#m").forEach { k ->
                    val selected = uiState.songKey == k
                    LiquidGlassSurface(
                        cornerRadius = 14.dp,
                        activeHighlight = selected,
                        onClick = { onSongKeyChange(k) }
                    ) {
                        Text(
                            text = k,
                            style = MonoMicroLabelStyle.copy(fontSize = 11.sp),
                            color = if (selected) palette.onAccentSolid else palette.inkPrimary,
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)
                        )
                    }
                }
            }

            // Polyphonic Chord Synth Pad
            ChordSynthPadCard(
                songKey = uiState.songKey,
                activeChord = uiState.activePlayingChord,
                onPlayChord = onPlayChordPad,
                onPlayProgression = onPlayProgression,
                onInsertProgression = onInsertProgression
            )

            // Metronome
            MetronomeCard(
                bpm = uiState.bpm,
                metronomeState = uiState.metronomeState,
                onAdjustBpm = onAdjustBpm,
                onTapTempo = onTapTempo,
                onToggleMetronome = onToggleMetronome
            )

            // Structure Outline + Perform Teleprompter
            LiquidGlassSurface(
                activeHighlight = uiState.isTeleprompterActive,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "STRUCTURE & TELEPROMPTER",
                            style = MonoMicroLabelStyle,
                            color = if (uiState.isTeleprompterActive) palette.onAccentSolid.copy(alpha = 0.68f) else palette.inkTertiary
                        )
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (uiState.isTeleprompterActive) palette.signalAccent else palette.accentSolid,
                            modifier = Modifier.bounceClick(onClick = onToggleTeleprompter)
                        ) {
                            Text(
                                text = if (uiState.isTeleprompterActive) "Stop Scroll" else "Auto Scroll",
                                style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.sp),
                                color = if (uiState.isTeleprompterActive) Color.White else palette.onAccentSolid,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }

                    if (sections.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            sections.forEach { sec ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (uiState.isTeleprompterActive) palette.onAccentSolid.copy(alpha = 0.14f) else palette.softSurface,
                                    border = if (uiState.isTeleprompterActive) null else BorderStroke(palette.borderWidthDp, palette.border)
                                ) {
                                    Text(
                                        text = sec,
                                        style = MonoMicroLabelStyle,
                                        color = if (uiState.isTeleprompterActive) palette.onAccentSolid else palette.inkPrimary,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }

                    AnimatedVisibility(visible = uiState.lyrics.isNotBlank()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 10.dp)
                                .heightIn(max = 150.dp)
                                .verticalScroll(teleprompterScroll)
                        ) {
                            Text(
                                text = uiState.lyrics,
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontFamily = uiState.preferences.fontChoice.fontFamily,
                                    fontSize = 17.sp,
                                    lineHeight = 26.sp
                                ),
                                color = if (uiState.isTeleprompterActive) palette.onAccentSolid else palette.inkPrimary
                            )
                        }
                    }
                }
            }
        }

        // Single centered floating Record/Stop orb
        FloatingRecordOrb(
            isRecording = isRecording,
            onClick = onRecordTap,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 20.dp)
        )
    }
}

@Composable
private fun ChordSynthPadCard(
    songKey: String,
    activeChord: String?,
    onPlayChord: (String) -> Unit,
    onPlayProgression: (ChordProgression) -> Unit,
    onInsertProgression: (ChordProgression) -> Unit
) {
    val palette = LocalStudioPalette.current
    val progressions = remember(songKey) { ChordSynthEngine.progressionsForKey(songKey) }
    val chords = listOf("Am", "F", "C", "G", "Dm", "Em", "D", "E")

    LiquidGlassSurface(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = "CHORD SYNTH PAD · TAP TO HEAR",
                style = MonoMicroLabelStyle,
                color = palette.inkTertiary
            )
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                chords.forEach { chord ->
                    val playing = activeChord == chord
                    val bg by animateColorAsState(
                        targetValue = if (playing) palette.accentSolid else palette.softSurface,
                        label = "chordBg$chord"
                    )
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = bg,
                        border = if (playing) null else BorderStroke(palette.borderWidthDp, palette.border),
                        modifier = Modifier.bounceClick(scaleDown = 0.88f) { onPlayChord(chord) }
                    ) {
                        Text(
                            text = chord,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = if (playing) palette.onAccentSolid else palette.inkPrimary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            progressions.forEach { prog ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(prog.name, style = MaterialTheme.typography.labelMedium, color = palette.inkPrimary)
                        Text(prog.chords.joinToString(" · "), style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.sp), color = palette.inkSecondary)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = palette.softSurface,
                            border = BorderStroke(palette.borderWidthDp, palette.border),
                            modifier = Modifier.bounceClick { onPlayProgression(prog) }
                        ) {
                            Text("Preview", style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.sp), color = palette.inkPrimary, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = palette.accentSolid,
                            modifier = Modifier.bounceClick { onInsertProgression(prog) }
                        ) {
                            Text("+ Insert", style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.sp), color = palette.onAccentSolid, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TypographyCustomizerSheet(
    preferences: AppPreferences,
    onThemeStyleChange: (AppThemeStyle) -> Unit,
    onFontChoiceChange: (EditorFontChoice) -> Unit,
    onFontSizeChange: (Int) -> Unit,
    onLineSpacingChange: (LineSpacingChoice) -> Unit,
    onTextAlignChange: (LyricAlignChoice) -> Unit,
    onToggleSoundEffects: () -> Unit
) {
    val palette = LocalStudioPalette.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 22.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("Theme & Typography", style = MaterialTheme.typography.titleLarge, color = palette.inkPrimary)

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("THEME", style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.sp), color = palette.inkTertiary)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AppThemeStyle.entries.forEach { style ->
                    val selected = preferences.themeStyle == style
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) palette.accentSolid else palette.softSurface,
                        border = if (selected) null else BorderStroke(palette.borderWidthDp, palette.border),
                        modifier = Modifier.bounceClick { onThemeStyleChange(style) }
                    ) {
                        Text(
                            text = style.title,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) palette.onAccentSolid else palette.inkPrimary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("FONT FAMILY", style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.sp), color = palette.inkTertiary)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                EditorFontChoice.entries.forEach { choice ->
                    val selected = preferences.fontChoice == choice
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (selected) palette.accentSolid else palette.softSurface,
                        border = if (selected) null else BorderStroke(palette.borderWidthDp, palette.border),
                        modifier = Modifier.bounceClick { onFontChoiceChange(choice) }
                    ) {
                        Text(
                            text = choice.label,
                            style = MaterialTheme.typography.bodyMedium.copy(fontFamily = choice.fontFamily, fontWeight = FontWeight.Medium),
                            color = if (selected) palette.onAccentSolid else palette.inkPrimary,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("TEXT SIZE", style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.sp), color = palette.inkTertiary)
                Text("${preferences.fontSizeSp} sp", style = MaterialTheme.typography.titleMedium, color = palette.inkPrimary)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    shape = CircleShape,
                    color = palette.softSurface,
                    border = BorderStroke(palette.borderWidthDp, palette.border),
                    modifier = Modifier
                        .size(38.dp)
                        .bounceClick { onFontSizeChange(preferences.fontSizeSp - 1) }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Remove, contentDescription = "Smaller font", tint = palette.inkPrimary, modifier = Modifier.size(18.dp))
                    }
                }
                Surface(
                    shape = CircleShape,
                    color = palette.softSurface,
                    border = BorderStroke(palette.borderWidthDp, palette.border),
                    modifier = Modifier
                        .size(38.dp)
                        .bounceClick { onFontSizeChange(preferences.fontSizeSp + 1) }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Add, contentDescription = "Larger font", tint = palette.inkPrimary, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            LineSpacingChoice.entries.forEach { spacing ->
                SmallControlPill(
                    label = spacing.label,
                    selected = preferences.lineSpacing == spacing,
                    onClick = { onLineSpacingChange(spacing) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            LyricAlignChoice.entries.forEach { align ->
                SmallControlPill(
                    label = "Align ${align.label}",
                    selected = preferences.textAlign == align,
                    onClick = { onTextAlignChange(align) },
                    modifier = Modifier.weight(1f)
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(start = 4.dp)
            ) {
                Text("SFX", style = MonoMicroLabelStyle, color = palette.inkSecondary)
                HardwareToggleSwitch(
                    checked = preferences.soundEffectsEnabled,
                    onToggle = onToggleSoundEffects
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
    }
}

@Composable
private fun ShareExportSheet(
    hasAudio: Boolean,
    onShareAudioAndLyrics: () -> Unit,
    onShareLyricCard: () -> Unit,
    onExportTxt: () -> Unit,
    onShareLyricsOnly: () -> Unit,
    onCopyClipboard: () -> Unit
) {
    val palette = LocalStudioPalette.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 22.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("Share & Export", style = MaterialTheme.typography.titleLarge, color = palette.inkPrimary)

        if (hasAudio) {
            ShareOptionRow(
                icon = Icons.Rounded.MusicNote,
                title = "Share Audio Take + Lyrics",
                subtitle = "Send your .m4a recording alongside the words",
                isPrimary = true,
                onClick = onShareAudioAndLyrics
            )
        }

        ShareOptionRow(
            icon = Icons.Rounded.Image,
            title = "Share Lyric Card (PNG)",
            subtitle = "Generate a crisp monochrome poster card",
            isPrimary = !hasAudio,
            onClick = onShareLyricCard
        )
        ShareOptionRow(
            icon = Icons.Rounded.Description,
            title = "Export .txt Song Sheet",
            subtitle = "Includes title, key, capo, BPM, and full lyrics",
            onClick = onExportTxt
        )
        ShareOptionRow(
            icon = Icons.Rounded.Share,
            title = "Share Lyrics Text",
            subtitle = "Quick plain-text share to any app",
            onClick = onShareLyricsOnly
        )
        ShareOptionRow(
            icon = Icons.Rounded.ContentCopy,
            title = "Copy Lyrics to Clipboard",
            subtitle = "Instant copy with key & tempo header",
            onClick = onCopyClipboard
        )

        Spacer(modifier = Modifier.height(10.dp))
    }
}

@Composable
private fun ShareOptionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    isPrimary: Boolean = false
) {
    val palette = LocalStudioPalette.current
    Surface(
        shape = RoundedCornerShape(palette.cardCornerDp),
        color = if (isPrimary) palette.accentSolid else palette.softSurface,
        border = if (isPrimary) null else BorderStroke(palette.borderWidthDp, palette.border),
        modifier = Modifier
            .fillMaxWidth()
            .bounceClick(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (isPrimary) palette.onAccentSolid else palette.inkPrimary,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(14.dp))
            Column {
                Text(title, style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp), color = if (isPrimary) palette.onAccentSolid else palette.inkPrimary)
                Text(subtitle, style = MaterialTheme.typography.labelMedium, color = if (isPrimary) palette.onAccentSolid.copy(alpha = 0.72f) else palette.inkSecondary)
            }
        }
    }
}

@Composable
private fun ToolToggleChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val palette = LocalStudioPalette.current
    LiquidGlassSurface(
        cornerRadius = 14.dp,
        activeHighlight = selected,
        onClick = onClick
    ) {
        Text(
            text = label,
            style = MonoMicroLabelStyle,
            color = if (selected) palette.onAccentSolid else palette.inkSecondary,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        )
    }
}

/**
 * Slim 1-row Liquid Glass quick audio dock above the keyboard in the Write tab.
 */
@Composable
private fun MonochromeAudioDock(
    draft: Draft,
    celebrationTick: Int,
    isRecording: Boolean,
    recordingState: RecordingState,
    isPlaying: Boolean,
    playbackState: PlaybackState,
    isActivePlayback: Boolean,
    isBeatPlaying: Boolean,
    onSelectTake: (String) -> Unit,
    onAddNewTakeTap: () -> Unit,
    onRecordTap: () -> Unit,
    onPlayPauseTap: () -> Unit,
    onToggleBeat: () -> Unit,
    onSeekToFraction: (Float) -> Unit,
    onToggleLoop: () -> Unit,
    onCycleSpeed: () -> Unit,
    onDeleteAudioTap: () -> Unit
) {
    val palette = LocalStudioPalette.current
    val activeTake = draft.activeTake
    val hasClip = activeTake != null
    val displayMs = when {
        isRecording -> recordingState.elapsedMs
        isActivePlayback && playbackState.isPlaying -> playbackState.positionMs
        isActivePlayback && playbackState.positionMs > 0L -> playbackState.positionMs
        else -> activeTake?.durationMs ?: 0L
    }

    LiquidGlassSurface(
        cornerRadius = 26.dp,
        elevated = true,
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(contentAlignment = Alignment.Center) {
                CelebrationRipple(triggerKey = celebrationTick)
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = palette.signalAccent,
                    modifier = Modifier
                        .height(40.dp)
                        .bounceClick(scaleDown = 0.94f, onClick = onRecordTap)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(horizontal = 14.dp)
                    ) {
                        Icon(
                            imageVector = if (isRecording) Icons.Rounded.Stop else Icons.Rounded.Mic,
                            contentDescription = if (isRecording) "Stop recording" else "Record",
                            tint = Color.White,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = when {
                                isRecording -> "STOP"
                                hasClip -> "TAKE +"
                                else -> "REC"
                            },
                            style = MonoMicroLabelStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                    }
                }
            }

            LiquidGlassSurface(
                cornerRadius = 20.dp,
                activeHighlight = isPlaying,
                onClick = { if (hasClip && !isRecording) onPlayPauseTap() },
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (isPlaying) "Pause" else "Play",
                        tint = when {
                            !hasClip || isRecording -> palette.inkTertiary
                            isPlaying -> palette.onAccentSolid
                            else -> palette.inkPrimary
                        },
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                if (isRecording) {
                    PulseRecordOrb(isRecording = true)
                    Spacer(modifier = Modifier.width(6.dp))
                } else if (isPlaying) {
                    AnimatedEqualizerBars(isActive = true, color = palette.signalAccent)
                    Spacer(modifier = Modifier.width(6.dp))
                }
                Text(
                    text = formatClockDurationMs(displayMs),
                    style = MonoDataTextStyle.copy(fontSize = 14.sp),
                    color = if (isRecording) palette.signalAccent else palette.inkPrimary
                )
            }

            if (draft.hasBackingTrack) {
                LiquidGlassSurface(
                    cornerRadius = 20.dp,
                    activeHighlight = isBeatPlaying,
                    onClick = onToggleBeat,
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                        Icon(
                            imageVector = Icons.Rounded.LibraryMusic,
                            contentDescription = "Toggle backing beat",
                            tint = if (isBeatPlaying) palette.onAccentSolid else palette.inkPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TakeSelectorRow(
    takes: List<AudioTake>,
    activeTakeId: String?,
    isRecording: Boolean,
    onSelectTake: (String) -> Unit,
    onAddNewTakeTap: () -> Unit
) {
    val palette = LocalStudioPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        takes.forEachIndexed { index, take ->
            val selected = take.id == activeTakeId
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (selected) palette.accentSolid else palette.card,
                border = if (selected) null else BorderStroke(palette.borderWidthDp, palette.border),
                modifier = Modifier.bounceClick(enabled = !isRecording) { onSelectTake(take.id) }
            ) {
                Row(modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "Take ${index + 1}",
                        style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.sp),
                        color = if (selected) palette.onAccentSolid else palette.inkPrimary
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = formatClockDurationMs(take.durationMs),
                        style = CompactTimerTextStyle.copy(fontSize = 11.sp),
                        color = if (selected) palette.onAccentSolid.copy(alpha = 0.72f) else palette.inkTertiary
                    )
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(14.dp),
            color = palette.card,
            border = BorderStroke(palette.borderWidthDp, palette.border),
            modifier = Modifier.bounceClick(enabled = !isRecording, onClick = onAddNewTakeTap)
        ) {
            Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Add, contentDescription = "New take", tint = palette.inkPrimary, modifier = Modifier.size(13.dp))
                Spacer(modifier = Modifier.width(3.dp))
                Text("New Take", style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.sp), color = palette.inkPrimary)
            }
        }
    }
}

@Composable
private fun MetronomeCard(
    bpm: Int,
    metronomeState: MetronomeState,
    onAdjustBpm: (Int) -> Unit,
    onTapTempo: () -> Unit,
    onToggleMetronome: () -> Unit
) {
    val palette = LocalStudioPalette.current
    LiquidGlassSurface(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "METRONOME & TEMPO",
                        style = MonoMicroLabelStyle,
                        color = palette.inkTertiary
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = "$bpm",
                            style = TabularTimerTextStyle.copy(fontSize = 26.sp),
                            color = palette.inkPrimary
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("BPM", style = MonoMicroLabelStyle, color = palette.inkSecondary, modifier = Modifier.padding(bottom = 4.dp))
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    for (beat in 1..4) {
                        val isActiveBeat = metronomeState.isRunning && metronomeState.currentBeat == beat
                        val dotScale by animateFloatAsState(
                            targetValue = if (isActiveBeat) 1.35f else 1f,
                            animationSpec = StudioMotion.MorphSpring,
                            label = "beat$beat"
                        )
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .graphicsLayer {
                                    scaleX = dotScale
                                    scaleY = dotScale
                                }
                                .clip(CircleShape)
                                .background(
                                    when {
                                        isActiveBeat && beat == 1 -> palette.signalAccent
                                        isActiveBeat -> palette.accentSolid
                                        else -> palette.warmSand
                                    }
                                )
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = palette.softSurface,
                    border = BorderStroke(palette.borderWidthDp, palette.border),
                    modifier = Modifier
                        .size(40.dp)
                        .bounceClick { onAdjustBpm(-2) }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Remove, contentDescription = "Decrease BPM", tint = palette.inkPrimary, modifier = Modifier.size(18.dp))
                    }
                }
                Surface(
                    shape = CircleShape,
                    color = palette.softSurface,
                    border = BorderStroke(palette.borderWidthDp, palette.border),
                    modifier = Modifier
                        .size(40.dp)
                        .bounceClick { onAdjustBpm(+2) }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Add, contentDescription = "Increase BPM", tint = palette.inkPrimary, modifier = Modifier.size(18.dp))
                    }
                }

                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = palette.softSurface,
                    border = BorderStroke(palette.borderWidthDp, palette.border),
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp)
                        .bounceClick(onClick = onTapTempo)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                        Icon(Icons.Rounded.TouchApp, contentDescription = null, tint = palette.inkPrimary, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Tap Tempo", style = MaterialTheme.typography.labelMedium, color = palette.inkPrimary)
                    }
                }

                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = if (metronomeState.isRunning) palette.accentSolid else palette.softSurface,
                    border = if (metronomeState.isRunning) null else BorderStroke(palette.borderWidthDp, palette.border),
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp)
                        .bounceClick(onClick = onToggleMetronome)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                        Icon(
                            imageVector = if (metronomeState.isRunning) Icons.Rounded.Stop else Icons.Rounded.Check,
                            contentDescription = null,
                            tint = if (metronomeState.isRunning) palette.onAccentSolid else palette.inkPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = if (metronomeState.isRunning) "Click On" else "Click Off",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (metronomeState.isRunning) palette.onAccentSolid else palette.inkPrimary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SmallControlPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isDestructive: Boolean = false
) {
    val palette = LocalStudioPalette.current
    LiquidGlassSurface(
        cornerRadius = 14.dp,
        activeHighlight = selected && !isDestructive,
        onClick = onClick,
        modifier = modifier.height(34.dp)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
            Text(
                text = label,
                style = MonoMicroLabelStyle.copy(fontSize = 10.sp),
                color = when {
                    isDestructive -> palette.signalAccent
                    selected -> palette.onAccentSolid
                    else -> palette.inkPrimary
                },
                maxLines = 1
            )
        }
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun EditorAudioLabPreview() {
    LyricNoterTheme(themeStyle = AppThemeStyle.NOTHING_DOT) {
        val take1 = AudioTake(
            id = "t1",
            fileName = "t1.m4a",
            durationMs = 24_000L,
            waveformSamples = listOf(18, 35, 62, 48, 22, 74, 88, 64, 42, 28, 55, 80, 52, 34, 24, 60)
        )
        EditorContent(
            uiState = EditorUiState(
                draft = Draft(
                    id = "p1",
                    title = "Midnight Sketch",
                    lyrics = "[Verse]\nKhamosh galiyon mein",
                    takes = listOf(take1),
                    activeTakeId = "t1",
                    backingFileName = "beat.mp3",
                    backingDisplayName = "lofi_92bpm.mp3",
                    bpm = 92,
                    songKey = "Am"
                ),
                title = "Midnight Sketch",
                lyrics = "[Verse]\nKhamosh galiyon mein",
                fxPreset = AudioFxPreset.WARM,
                markers = listOf(AudioMarker(positionMs = 8_000L, label = "Pin 1 · 0:08")),
                isLoaded = true,
                saveStatus = SaveStatus.SAVED,
                activeTab = EditorTab.AUDIO,
                isTrimMode = true
            ),
            snackbarHostState = remember { SnackbarHostState() },
            onBackClick = {},
            onTabChange = {},
            onToggleToolsDrawer = {},
            onTitleChange = {},
            onLyricsChange = {},
            onUndo = {},
            onRedo = {},
            onInsertSectionTag = {},
            onInsertChordTag = {},
            onAppendRhymeWord = {},
            onPlayChordPad = {},
            onPlayProgression = {},
            onInsertProgression = {},
            onToggleSyllables = {},
            onToggleRhymes = {},
            onToggleTeleprompter = {},
            onTogglePin = {},
            onSongKeyChange = {},
            onAdjustCapo = {},
            onThemeStyleChange = {},
            onFontChoiceChange = {},
            onFontSizeChange = {},
            onLineSpacingChange = {},
            onTextAlignChange = {},
            onToggleSoundEffects = {},
            onCopyClipboard = {},
            onShareAudioAndLyrics = {},
            onShareLyricsOnly = {},
            onExportTxt = {},
            onShareLyricCard = {},
            onRequestDeleteDraft = {},
            onRecordTap = {},
            onSelectTake = {},
            onPlayPauseTap = {},
            onSeekToFraction = {},
            onToggleLoop = {},
            onCycleSpeed = {},
            onToggleTrimMode = {},
            onTrimRangeChange = { _, _ -> },
            onPreviewTrim = {},
            onApplyTrim = {},
            onApplyCutMiddle = {},
            onSelectFxPreset = {},
            onDropMarker = {},
            onJumpToMarker = {},
            onRemoveMarker = {},
            onPickBackingTrack = {},
            onToggleBackingTrack = {},
            onBackingVolumeChange = {},
            onToggleSyncBeatWithRecord = {},
            onRemoveBackingTrack = {},
            onAdjustBpm = {},
            onTapTempo = {},
            onToggleMetronome = {},
            onRequestDeleteAudio = {},
            onDismissReplaceAudio = {},
            onConfirmReplaceAudio = {},
            onConfirmAddNewTake = {},
            onDismissDeleteAudio = {},
            onConfirmDeleteAudio = {},
            onDismissDeleteDraft = {},
            onConfirmDeleteDraft = {}
        )
    }
}
