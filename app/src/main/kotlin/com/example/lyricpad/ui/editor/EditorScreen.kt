package com.example.lyricpad.ui.editor

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.RadioButtonChecked
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.lyricpad.audio.AudioFileStore
import com.example.lyricpad.audio.PlaybackState
import com.example.lyricpad.audio.RecordingState
import com.example.lyricpad.data.model.Draft
import com.example.lyricpad.data.model.formatClockDurationMs
import com.example.lyricpad.ui.components.WaveformScrubber
import com.example.lyricpad.ui.theme.AmberDot
import com.example.lyricpad.ui.theme.BlushTile
import com.example.lyricpad.ui.theme.CardWhite
import com.example.lyricpad.ui.theme.DangerRed
import com.example.lyricpad.ui.theme.HairlineBorder
import com.example.lyricpad.ui.theme.InkPrimary
import com.example.lyricpad.ui.theme.InkSecondary
import com.example.lyricpad.ui.theme.InkTertiary
import com.example.lyricpad.ui.theme.LyricEditorTextStyle
import com.example.lyricpad.ui.theme.LyricPadTheme
import com.example.lyricpad.ui.theme.LyricTitleTextStyle
import com.example.lyricpad.ui.theme.Obsidian
import com.example.lyricpad.ui.theme.PaperCanvas
import com.example.lyricpad.ui.theme.PeriwinkleTile
import com.example.lyricpad.ui.theme.RecordingCoral
import com.example.lyricpad.ui.theme.SageTile
import com.example.lyricpad.ui.theme.TabularTimerTextStyle
import com.example.lyricpad.ui.theme.WarmSand
import com.example.lyricpad.util.DraftSharer
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun EditorScreen(
    viewModel: EditorViewModel,
    audioFileStore: AudioFileStore,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val snackbarHostState = remember { SnackbarHostState() }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.onRecordButtonClick()
        }
    }

    val handleRecordTap = {
        val hasPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED

        if (hasPermission || uiState.recordingState.isRecording) {
            viewModel.onRecordButtonClick()
        } else {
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

    EditorContent(
        uiState = uiState,
        snackbarHostState = snackbarHostState,
        onBackClick = { viewModel.onNavigateBack(onNavigateBack) },
        onTitleChange = viewModel::onTitleChange,
        onLyricsChange = viewModel::onLyricsChange,
        onTogglePin = viewModel::onTogglePin,
        onShareClick = {
            val shareDraft = uiState.draft.copy(
                title = uiState.title,
                lyrics = uiState.lyrics
            )
            DraftSharer.shareDraft(context, shareDraft, audioFileStore)
        },
        onRequestDeleteDraft = viewModel::onRequestDeleteDraft,
        onRecordTap = handleRecordTap,
        onPlayPauseTap = viewModel::onPlayPauseClick,
        onSeekToFraction = viewModel::onSeekToFraction,
        onToggleLoop = viewModel::onToggleLoop,
        onRequestDeleteAudio = viewModel::onRequestDeleteAudio,
        onDismissReplaceAudio = viewModel::dismissReplaceAudioDialog,
        onConfirmReplaceAudio = viewModel::confirmReplaceAudio,
        onDismissDeleteAudio = viewModel::dismissDeleteAudioDialog,
        onConfirmDeleteAudio = viewModel::confirmDeleteAudio,
        onDismissDeleteDraft = viewModel::dismissDeleteDraftDialog,
        onConfirmDeleteDraft = { viewModel.confirmDeleteDraft(onNavigateBack) },
        modifier = modifier
    )
}

@Composable
internal fun EditorContent(
    uiState: EditorUiState,
    snackbarHostState: SnackbarHostState,
    onBackClick: () -> Unit,
    onTitleChange: (String) -> Unit,
    onLyricsChange: (String) -> Unit,
    onTogglePin: () -> Unit,
    onShareClick: () -> Unit,
    onRequestDeleteDraft: () -> Unit,
    onRecordTap: () -> Unit,
    onPlayPauseTap: () -> Unit,
    onSeekToFraction: (Float) -> Unit,
    onToggleLoop: () -> Unit,
    onRequestDeleteAudio: () -> Unit,
    onDismissReplaceAudio: () -> Unit,
    onConfirmReplaceAudio: () -> Unit,
    onDismissDeleteAudio: () -> Unit,
    onConfirmDeleteAudio: () -> Unit,
    onDismissDeleteDraft: () -> Unit,
    onConfirmDeleteDraft: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isRecordingThisDraft =
        uiState.recordingState.isRecording && uiState.recordingState.draftId == uiState.draft.id
    val isActivePlaybackForThisDraft =
        uiState.playbackState.activeDraftId == uiState.draft.id
    val isPlayingThisDraft = isActivePlaybackForThisDraft && uiState.playbackState.isPlaying

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = PaperCanvas,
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
                onBackClick = onBackClick,
                onTogglePin = onTogglePin,
                onShareClick = onShareClick,
                onDeleteClick = onRequestDeleteDraft
            )

            // Distraction-free lyric writing surface
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 22.dp, vertical = 10.dp)
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    if (uiState.title.isEmpty()) {
                        Text(
                            text = "Untitled song idea...",
                            style = LyricTitleTextStyle,
                            color = InkTertiary
                        )
                    }
                    BasicTextField(
                        value = uiState.title,
                        onValueChange = onTitleChange,
                        textStyle = LyricTitleTextStyle.copy(color = InkPrimary),
                        cursorBrush = SolidColor(Obsidian),
                        singleLine = false,
                        maxLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = HairlineBorder.copy(alpha = 0.7f), thickness = 1.dp)
                Spacer(modifier = Modifier.height(14.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 260.dp)
                ) {
                    if (uiState.lyrics.isEmpty()) {
                        Text(
                            text = "Jot down your verse, hook, chords, or mixed Hindi / Urdu / English lines...",
                            style = LyricEditorTextStyle,
                            color = InkTertiary
                        )
                    }
                    BasicTextField(
                        value = uiState.lyrics,
                        onValueChange = onLyricsChange,
                        textStyle = LyricEditorTextStyle.copy(color = InkPrimary),
                        cursorBrush = SolidColor(Obsidian),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 260.dp)
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))
            }

            // Docked audio bar stays pinned above the soft keyboard
            DockedAudioBar(
                draft = uiState.draft,
                isRecording = isRecordingThisDraft,
                recordingState = uiState.recordingState,
                isPlaying = isPlayingThisDraft,
                playbackState = uiState.playbackState,
                isActivePlayback = isActivePlaybackForThisDraft,
                onRecordTap = onRecordTap,
                onPlayPauseTap = onPlayPauseTap,
                onSeekToFraction = onSeekToFraction,
                onToggleLoop = onToggleLoop,
                onDeleteAudioTap = onRequestDeleteAudio
            )
        }
    }

    if (uiState.showReplaceAudioDialog) {
        AlertDialog(
            onDismissRequest = onDismissReplaceAudio,
            containerColor = CardWhite,
            title = {
                Text(
                    text = "Replace existing melody?",
                    style = MaterialTheme.typography.titleMedium,
                    color = InkPrimary
                )
            },
            text = {
                Text(
                    text = "Recording a new clip will replace the current voice memo attached to this draft.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = InkSecondary
                )
            },
            confirmButton = {
                TextButton(onClick = onConfirmReplaceAudio) {
                    Text("Record New", color = RecordingCoral, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissReplaceAudio) {
                    Text("Keep Existing", color = InkPrimary)
                }
            }
        )
    }

    if (uiState.showDeleteAudioDialog) {
        AlertDialog(
            onDismissRequest = onDismissDeleteAudio,
            containerColor = CardWhite,
            title = {
                Text(
                    text = "Remove voice memo?",
                    style = MaterialTheme.typography.titleMedium,
                    color = InkPrimary
                )
            },
            text = {
                Text(
                    text = "Your written lyrics will stay untouched, and only the audio recording will be deleted.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = InkSecondary
                )
            },
            confirmButton = {
                TextButton(onClick = onConfirmDeleteAudio) {
                    Text("Remove Audio", color = DangerRed, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissDeleteAudio) {
                    Text("Cancel", color = InkPrimary)
                }
            }
        )
    }

    if (uiState.showDeleteDraftDialog) {
        AlertDialog(
            onDismissRequest = onDismissDeleteDraft,
            containerColor = CardWhite,
            title = {
                Text(
                    text = "Delete this draft?",
                    style = MaterialTheme.typography.titleMedium,
                    color = InkPrimary
                )
            },
            text = {
                Text(
                    text = "This permanently deletes both the lyrics and any attached melody clip.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = InkSecondary
                )
            },
            confirmButton = {
                TextButton(onClick = onConfirmDeleteDraft) {
                    Text("Delete", color = DangerRed, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissDeleteDraft) {
                    Text("Cancel", color = InkPrimary)
                }
            }
        )
    }
}

@Composable
private fun EditorTopBar(
    draft: Draft,
    saveStatus: SaveStatus,
    onBackClick: () -> Unit,
    onTogglePin: () -> Unit,
    onShareClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val dateLabel = remember(draft.updatedAt) {
        SimpleDateFormat("d MMM · h:mm a", Locale.getDefault()).format(Date(draft.updatedAt))
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        CircleActionButton(
            icon = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
            contentDescription = "Back to drafts",
            onClick = onBackClick,
            size = 42.dp
        )

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 8.dp)
        ) {
            Text(
                text = dateLabel,
                style = MaterialTheme.typography.labelMedium,
                color = InkSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (saveStatus != SaveStatus.IDLE) {
                Spacer(modifier = Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(
                                if (saveStatus == SaveStatus.SAVING) AmberDot else Color(0xFF4F9A75)
                            )
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = if (saveStatus == SaveStatus.SAVING) "Saving..." else "Saved offline",
                        style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.sp),
                        color = InkTertiary
                    )
                }
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CircleActionButton(
                icon = Icons.Rounded.PushPin,
                contentDescription = if (draft.isPinned) "Unpin draft" else "Pin draft",
                onClick = onTogglePin,
                isActive = draft.isPinned,
                size = 40.dp
            )
            CircleActionButton(
                icon = Icons.Rounded.Share,
                contentDescription = "Share draft",
                onClick = onShareClick,
                size = 40.dp
            )
            CircleActionButton(
                icon = Icons.Rounded.DeleteOutline,
                contentDescription = "Delete draft",
                onClick = onDeleteClick,
                size = 40.dp
            )
        }
    }
}

@Composable
private fun CircleActionButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    isActive: Boolean = false,
    size: androidx.compose.ui.unit.Dp = 40.dp
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (isActive) Obsidian else CardWhite,
        border = if (isActive) null else BorderStroke(1.dp, HairlineBorder),
        modifier = Modifier.size(size)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (isActive) CardWhite else InkPrimary,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun DockedAudioBar(
    draft: Draft,
    isRecording: Boolean,
    recordingState: RecordingState,
    isPlaying: Boolean,
    playbackState: PlaybackState,
    isActivePlayback: Boolean,
    onRecordTap: () -> Unit,
    onPlayPauseTap: () -> Unit,
    onSeekToFraction: (Float) -> Unit,
    onToggleLoop: () -> Unit,
    onDeleteAudioTap: () -> Unit
) {
    val hasClip = draft.hasAudio
    val totalMs = when {
        isRecording -> recordingState.elapsedMs
        isActivePlayback && playbackState.durationMs > 0L -> playbackState.durationMs
        else -> draft.audioDurationMs
    }
    val currentMs = when {
        isRecording -> recordingState.elapsedMs
        isActivePlayback -> playbackState.positionMs
        else -> 0L
    }
    val progress = when {
        isRecording -> 1f
        isActivePlayback -> playbackState.progress
        else -> 0f
    }

    Surface(
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        color = CardWhite,
        border = BorderStroke(1.dp, HairlineBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            // Strip 1: Waveform / status + tabular timer
            if (isRecording || hasClip) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isRecording) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(RecordingCoral)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                    Text(
                        text = formatClockDurationMs(currentMs),
                        style = TabularTimerTextStyle,
                        color = if (isRecording) RecordingCoral else InkPrimary
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    WaveformScrubber(
                        samples = if (isRecording) recordingState.liveLevels else draft.waveformSamples,
                        progress = progress,
                        isRecording = isRecording,
                        interactive = hasClip && !isRecording,
                        onSeek = onSeekToFraction,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = if (isRecording) "REC" else formatClockDurationMs(totalMs),
                        style = TabularTimerTextStyle,
                        color = if (isRecording) RecordingCoral else InkTertiary
                    )
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Tap Record to hum a melody while typing",
                        style = MaterialTheme.typography.labelMedium,
                        color = InkTertiary
                    )
                    Text(
                        text = "00:00",
                        style = TabularTimerTextStyle,
                        color = InkTertiary
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Strip 2: Tactile pastel action tiles inspired by Speak Sync
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val recordTileColor by animateColorAsState(
                    targetValue = if (isRecording) RecordingCoral else BlushTile,
                    label = "recordTileBg"
                )
                val recordContentColor = if (isRecording) CardWhite else InkPrimary

                Surface(
                    onClick = onRecordTap,
                    shape = RoundedCornerShape(16.dp),
                    color = recordTileColor,
                    modifier = Modifier
                        .weight(1.25f)
                        .height(48.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(horizontal = 10.dp)
                    ) {
                        Icon(
                            imageVector = if (isRecording) Icons.Rounded.Stop else Icons.Rounded.RadioButtonChecked,
                            contentDescription = if (isRecording) "Stop recording" else "Start recording",
                            tint = recordContentColor,
                            modifier = Modifier.size(19.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = when {
                                isRecording -> "Stop"
                                hasClip -> "Re-take"
                                else -> "Record"
                            },
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = recordContentColor,
                            maxLines = 1
                        )
                    }
                }

                val playTileColor by animateColorAsState(
                    targetValue = when {
                        !hasClip || isRecording -> WarmSand
                        isPlaying -> Obsidian
                        else -> SageTile
                    },
                    label = "playTileBg"
                )
                val playContentColor = when {
                    !hasClip || isRecording -> InkTertiary
                    isPlaying -> CardWhite
                    else -> InkPrimary
                }

                Surface(
                    onClick = onPlayPauseTap,
                    enabled = hasClip && !isRecording,
                    shape = RoundedCornerShape(16.dp),
                    color = playTileColor,
                    modifier = Modifier
                        .weight(1.15f)
                        .height(48.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(horizontal = 10.dp)
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (isPlaying) "Pause" else "Play",
                            tint = playContentColor,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (isPlaying) "Pause" else "Play",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = playContentColor,
                            maxLines = 1
                        )
                    }
                }

                val loopTileColor by animateColorAsState(
                    targetValue = if (playbackState.isLooping) PeriwinkleTile else WarmSand,
                    label = "loopTileBg"
                )

                Surface(
                    onClick = onToggleLoop,
                    enabled = hasClip && !isRecording,
                    shape = RoundedCornerShape(16.dp),
                    color = loopTileColor,
                    modifier = Modifier
                        .weight(0.95f)
                        .height(48.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(horizontal = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Repeat,
                            contentDescription = "Toggle loop",
                            tint = if (hasClip && !isRecording) InkPrimary else InkTertiary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Loop",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = if (hasClip && !isRecording) InkPrimary else InkTertiary,
                            maxLines = 1
                        )
                    }
                }

                if (hasClip && !isRecording) {
                    Surface(
                        onClick = onDeleteAudioTap,
                        shape = RoundedCornerShape(16.dp),
                        color = WarmSand,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Remove audio clip",
                                tint = InkSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun EditorScreenPreview() {
    LyricPadTheme {
        EditorContent(
            uiState = EditorUiState(
                draft = Draft(
                    id = "preview",
                    title = "Rahein (राहें)",
                    lyrics = "Khamosh galiyon mein\nचाँदनी भी ठहर गई है आज\nHold the chorus on F#m — hum softly.",
                    audioFileName = "demo.m4a",
                    audioDurationMs = 24_000L,
                    waveformSamples = listOf(
                        18, 32, 54, 41, 22, 68, 84, 72, 46, 30, 58, 90,
                        74, 45, 29, 60, 78, 52, 34, 24, 48, 66, 40, 26
                    ),
                    isPinned = true
                ),
                title = "Rahein (राहें)",
                lyrics = "Khamosh galiyon mein\nचाँदनी भी ठहर गई है आज\nHold the chorus on F#m — hum softly.",
                isLoaded = true,
                saveStatus = SaveStatus.SAVED,
                playbackState = PlaybackState(
                    activeDraftId = "preview",
                    isPlaying = false,
                    positionMs = 9_000L,
                    durationMs = 24_000L,
                    isLooping = true
                )
            ),
            snackbarHostState = remember { SnackbarHostState() },
            onBackClick = {},
            onTitleChange = {},
            onLyricsChange = {},
            onTogglePin = {},
            onShareClick = {},
            onRequestDeleteDraft = {},
            onRecordTap = {},
            onPlayPauseTap = {},
            onSeekToFraction = {},
            onToggleLoop = {},
            onRequestDeleteAudio = {},
            onDismissReplaceAudio = {},
            onConfirmReplaceAudio = {},
            onDismissDeleteAudio = {},
            onConfirmDeleteAudio = {},
            onDismissDeleteDraft = {},
            onConfirmDeleteDraft = {}
        )
    }
}
