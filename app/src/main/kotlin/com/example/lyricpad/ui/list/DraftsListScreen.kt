package com.example.lyricpad.ui.list

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudQueue
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.lyricpad.audio.SoundEffectsEngine
import com.example.lyricpad.audio.UiSound
import com.example.lyricpad.data.CloudVaultManager
import com.example.lyricpad.data.DraftRepository
import com.example.lyricpad.data.PreferencesStore
import com.example.lyricpad.data.VaultStats
import com.example.lyricpad.data.model.Draft
import com.example.lyricpad.data.model.DraftFilter
import com.example.lyricpad.data.model.formatClockDurationMs
import com.example.lyricpad.ui.components.AnimatedEqualizerBars
import com.example.lyricpad.ui.components.AnimatedNumberText
import com.example.lyricpad.ui.components.CloudVaultSheet
import com.example.lyricpad.ui.components.DockDestination
import com.example.lyricpad.ui.components.DotMatrixBackdrop
import com.example.lyricpad.ui.components.DraftSkeletonList
import com.example.lyricpad.ui.components.FloatingThreeCircleDock
import com.example.lyricpad.ui.components.HardwareStatusLed
import com.example.lyricpad.ui.components.LiquidGlassSurface
import com.example.lyricpad.ui.components.LyricNoterMark
import com.example.lyricpad.ui.components.MicroToastPill
import com.example.lyricpad.ui.components.OverlappingSquircleStack
import com.example.lyricpad.ui.components.ThemeStudioSheet
import com.example.lyricpad.ui.components.bounceClick
import com.example.lyricpad.ui.theme.AppThemeStyle
import com.example.lyricpad.ui.theme.LocalStudioPalette
import com.example.lyricpad.ui.theme.LyricNoterTheme
import com.example.lyricpad.ui.theme.MonoDataTextStyle
import com.example.lyricpad.ui.theme.MonoMicroLabelStyle
import com.example.lyricpad.ui.theme.StudioMotion
import com.example.lyricpad.ui.theme.TabularTimerTextStyle
import com.example.lyricpad.ui.theme.staggeredEntrance
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DraftsListScreen(
    viewModel: DraftsListViewModel,
    preferencesStore: PreferencesStore,
    cloudVaultManager: CloudVaultManager,
    draftRepository: DraftRepository,
    soundEffects: SoundEffectsEngine,
    onOpenDraft: (String) -> Unit,
    onCreateNewDraft: () -> Unit,
    onOpenTutorial: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val prefs by preferencesStore.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var showThemeSheet by remember { mutableStateOf(false) }
    var showVaultSheet by remember { mutableStateOf(false) }
    var vaultStats by remember { mutableStateOf(VaultStats()) }
    var vaultBusy by remember { mutableStateOf(false) }
    var vaultCelebration by remember { mutableIntStateOf(0) }
    var externalToast by remember { mutableStateOf<String?>(null) }

    val showGlobalToast: (String) -> Unit = { msg ->
        scope.launch {
            externalToast = msg
            delay(2000L)
            if (externalToast == msg) externalToast = null
        }
    }

    LaunchedEffect(showVaultSheet) {
        if (showVaultSheet) {
            vaultStats = cloudVaultManager.getVaultStats()
        }
    }

    val createBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                vaultBusy = true
                val res = cloudVaultManager.exportVaultToUri(uri)
                vaultBusy = false
                res.onSuccess { stats ->
                    vaultStats = stats
                    vaultCelebration++
                    soundEffects.play(UiSound.SAVE_CHIME)
                    showGlobalToast("Vault backed up (${stats.draftCount} drafts) ✓")
                }.onFailure {
                    showGlobalToast("Backup failed")
                }
            }
        }
    }

    val restoreBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                vaultBusy = true
                val res = cloudVaultManager.importVaultFromUri(uri)
                vaultBusy = false
                res.onSuccess { restored ->
                    draftRepository.notifyExternalChange()
                    vaultStats = cloudVaultManager.getVaultStats()
                    vaultCelebration++
                    soundEffects.play(UiSound.SAVE_CHIME)
                    showGlobalToast("Restored ${restored.draftsImported} drafts & ${restored.audioFilesRestored} takes ✓")
                }.onFailure {
                    showGlobalToast("Invalid backup archive")
                }
            }
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        DraftsListContent(
            uiState = uiState,
            isMasonryLayout = prefs.isMasonryLayout,
            soundEnabled = prefs.soundEffectsEnabled,
            externalToast = externalToast,
            onToggleSound = {
                preferencesStore.toggleSoundEffects()
                soundEffects.play(UiSound.POP)
            },
            onOpenThemes = {
                soundEffects.play(UiSound.POP)
                showThemeSheet = true
            },
            onOpenVault = {
                soundEffects.play(UiSound.POP)
                showVaultSheet = true
            },
            onOpenTutorial = {
                soundEffects.play(UiSound.TAP)
                onOpenTutorial()
            },
            onSearchQueryChange = viewModel::onSearchQueryChange,
            onFilterChange = {
                soundEffects.play(UiSound.TAP)
                viewModel.onFilterChange(it)
            },
            onOpenDraft = {
                soundEffects.play(UiSound.TAP)
                onOpenDraft(it)
            },
            onCreateNewDraft = {
                soundEffects.play(UiSound.POP)
                onCreateNewDraft()
            },
            onTogglePlayPreview = {
                soundEffects.play(UiSound.TAP)
                viewModel.onTogglePlayPreview(it)
            },
            onTogglePin = {
                soundEffects.play(UiSound.SWIPE_SNAP)
                viewModel.onTogglePin(it)
            },
            onDuplicateDraft = {
                soundEffects.play(UiSound.POP)
                viewModel.onDuplicateDraft(it)
            },
            onDeleteDraft = {
                soundEffects.play(UiSound.SWIPE_SNAP)
                viewModel.onDeleteDraft(it)
            },
            soundEffects = soundEffects
        )
    }

    if (showThemeSheet) {
        val palette = LocalStudioPalette.current
        ModalBottomSheet(
            onDismissRequest = { showThemeSheet = false },
            containerColor = palette.card
        ) {
            ThemeStudioSheet(
                currentTheme = prefs.themeStyle,
                isMasonryLayout = prefs.isMasonryLayout,
                onSelectTheme = { style ->
                    soundEffects.play(UiSound.POP)
                    preferencesStore.setThemeStyle(style)
                },
                onToggleMasonry = {
                    soundEffects.play(UiSound.TAP)
                    preferencesStore.toggleMasonryLayout()
                }
            )
        }
    }

    if (showVaultSheet) {
        val palette = LocalStudioPalette.current
        ModalBottomSheet(
            onDismissRequest = { showVaultSheet = false },
            containerColor = palette.card
        ) {
            CloudVaultSheet(
                stats = vaultStats,
                lastBackupMs = prefs.lastVaultBackupMs,
                isBusy = vaultBusy,
                celebrationTick = vaultCelebration,
                onExportToCloudStorage = {
                    soundEffects.play(UiSound.TAP)
                    createBackupLauncher.launch("LyricNoter_Vault_${System.currentTimeMillis() / 1000}.zip")
                },
                onShareVaultZip = {
                    scope.launch {
                        vaultBusy = true
                        val intentRes = cloudVaultManager.createShareableVaultIntent()
                        vaultBusy = false
                        intentRes.onSuccess { intent ->
                            soundEffects.play(UiSound.SAVE_CHIME)
                            context.startActivity(Intent.createChooser(intent, "Send Studio Vault"))
                        }.onFailure {
                            showGlobalToast("Unable to share archive")
                        }
                    }
                },
                onRestoreFromVault = {
                    soundEffects.play(UiSound.TAP)
                    restoreBackupLauncher.launch(arrayOf("application/zip", "application/octet-stream", "*/*"))
                }
            )
        }
    }
}

@Composable
internal fun DraftsListContent(
    uiState: DraftsListUiState,
    isMasonryLayout: Boolean,
    soundEnabled: Boolean,
    externalToast: String? = null,
    onToggleSound: () -> Unit,
    onOpenThemes: () -> Unit,
    onOpenVault: () -> Unit,
    onOpenTutorial: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onFilterChange: (DraftFilter) -> Unit,
    onOpenDraft: (String) -> Unit,
    onCreateNewDraft: () -> Unit,
    onTogglePlayPreview: (Draft) -> Unit,
    onTogglePin: (Draft) -> Unit,
    onDuplicateDraft: (Draft) -> Unit,
    onDeleteDraft: (Draft) -> Unit,
    soundEffects: SoundEffectsEngine? = null,
    modifier: Modifier = Modifier
) {
    val palette = LocalStudioPalette.current
    var showSearchBar by rememberSaveable { mutableStateOf(false) }
    var pendingDeleteDraft by remember { mutableStateOf<Draft?>(null) }
    var toastText by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    val showToast: (String) -> Unit = { msg ->
        scope.launch {
            toastText = msg
            delay(1700L)
            if (toastText == msg) toastText = null
        }
    }

    val selectedDockIndex = when {
        showSearchBar -> 0
        uiState.selectedFilter == DraftFilter.PINNED -> 2
        else -> 1
    }

    BackHandler(enabled = showSearchBar || uiState.searchQuery.isNotEmpty()) {
        onSearchQueryChange("")
        showSearchBar = false
    }

    Box(modifier = modifier.fillMaxSize()) {
        DotMatrixBackdrop()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 20.dp)
        ) {
            Spacer(modifier = Modifier.height(14.dp))

            // Top action strip: overlapping quick-pins or hardware status + Glass actions + Signal Red '+'
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    if (uiState.quickPinDrafts.isNotEmpty()) {
                        OverlappingSquircleStack(
                            drafts = uiState.quickPinDrafts,
                            onDraftClick = onOpenDraft
                        )
                    } else {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            HardwareStatusLed(
                                color = palette.signalAccent,
                                isPulsing = false,
                                sizeDp = 6.dp
                            )
                            Text(
                                text = palette.style.title.uppercase(),
                                style = MonoMicroLabelStyle,
                                color = palette.inkTertiary
                            )
                        }
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TopMiniCircle(
                        icon = Icons.Rounded.Palette,
                        description = "Themes",
                        onClick = onOpenThemes
                    )
                    TopMiniCircle(
                        icon = Icons.Rounded.CloudQueue,
                        description = "Cloud Vault",
                        onClick = onOpenVault
                    )
                    TopMiniCircle(
                        icon = if (soundEnabled) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                        description = "Sound toggle",
                        tint = if (soundEnabled) palette.inkPrimary else palette.inkTertiary,
                        onClick = onToggleSound
                    )
                    TopMiniCircle(
                        icon = Icons.AutoMirrored.Rounded.HelpOutline,
                        description = "Tutorial",
                        onClick = onOpenTutorial
                    )

                    Surface(
                        shape = CircleShape,
                        color = palette.signalAccent,
                        shadowElevation = 4.dp,
                        border = BorderStroke(0.75.dp, palette.specularTop.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .size(40.dp)
                            .bounceClick(scaleDown = 0.92f) { onCreateNewDraft() }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = "New draft",
                                tint = Color.White,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Brand Title
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    LyricNoterMark(
                        dotColor = palette.signalAccent,
                        modifier = Modifier.size(width = 24.dp, height = 22.dp)
                    )
                    Text(
                        text = "LyricNoter",
                        style = MaterialTheme.typography.headlineLarge,
                        color = palette.inkPrimary
                    )
                }

                Text(
                    text = "OFFLINE · STUDIO",
                    style = MonoMicroLabelStyle,
                    color = palette.inkTertiary
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Asymmetric Bento Telemetry Strip (60% Library Status / 40% Filter & View Mode)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val audioFilterActive = uiState.selectedFilter == DraftFilter.WITH_AUDIO
                LiquidGlassSurface(
                    elevated = true,
                    activeHighlight = audioFilterActive,
                    onClick = {
                        val next = if (audioFilterActive) DraftFilter.ALL else DraftFilter.WITH_AUDIO
                        onFilterChange(next)
                    },
                    modifier = Modifier.weight(1.45f)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 11.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (audioFilterActive) "AUDIO FILTER ON" else "CATALOG",
                                style = MonoMicroLabelStyle,
                                color = if (audioFilterActive) palette.onAccentSolid.copy(alpha = 0.72f) else palette.inkTertiary
                            )
                            HardwareStatusLed(
                                color = if (audioFilterActive) palette.signalAccent else palette.inkSecondary,
                                isPulsing = audioFilterActive,
                                sizeDp = 5.5.dp
                            )
                        }
                        if (audioFilterActive) {
                            Text(
                                text = "${uiState.withAudioCount} With Audio",
                                style = MonoDataTextStyle.copy(fontSize = 15.sp),
                                color = palette.onAccentSolid
                            )
                        } else {
                            AnimatedNumberText(
                                number = uiState.totalCount,
                                suffix = " drafts · ${uiState.withAudioCount} audio",
                                style = MonoDataTextStyle.copy(fontSize = 13.sp),
                                color = palette.inkPrimary
                            )
                        }
                    }
                }

                LiquidGlassSurface(
                    onClick = onOpenVault,
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 11.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = if (isMasonryLayout) "PINBOARD" else "LIST VIEW",
                            style = MonoMicroLabelStyle,
                            color = palette.inkTertiary
                        )
                        Text(
                            text = "Vault Sync ↗",
                            style = MonoDataTextStyle.copy(fontSize = 13.sp),
                            color = palette.inkPrimary
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = showSearchBar || uiState.searchQuery.isNotEmpty(),
                enter = expandVertically(tween(StudioMotion.FAST_MS, easing = StudioMotion.DecelerateCurve)) + fadeIn(tween(StudioMotion.FAST_MS)),
                exit = shrinkVertically(tween(StudioMotion.MICRO_MS)) + fadeOut(tween(StudioMotion.MICRO_MS))
            ) {
                Column {
                    Spacer(modifier = Modifier.height(12.dp))
                    MonochromeSearchBar(
                        query = uiState.searchQuery,
                        onQueryChange = onSearchQueryChange,
                        onClose = {
                            onSearchQueryChange("")
                            showSearchBar = false
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (uiState.isLoading) {
                DraftSkeletonList(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                )
            } else if (uiState.drafts.isEmpty()) {
                EmptyDraftsState(
                    hasQuery = uiState.searchQuery.isNotBlank() || uiState.selectedFilter != DraftFilter.ALL,
                    onCreateNewDraft = onCreateNewDraft,
                    onResetFilters = {
                        onSearchQueryChange("")
                        onFilterChange(DraftFilter.ALL)
                        showSearchBar = false
                    },
                    onOpenTutorial = onOpenTutorial,
                    onOpenVault = onOpenVault,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                )
            } else {
                AnimatedContent(
                    targetState = isMasonryLayout,
                    transitionSpec = { fadeIn(tween(240)) togetherWith fadeOut(tween(180)) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    label = "layoutSwitch"
                ) { masonry ->
                    if (masonry) {
                        LazyVerticalStaggeredGrid(
                            columns = StaggeredGridCells.Fixed(2),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalItemSpacing = 10.dp,
                            contentPadding = PaddingValues(bottom = 112.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            itemsIndexed(items = uiState.drafts, key = { _, d -> d.id }) { idx, draft ->
                                val isPlayingThisDraft =
                                    uiState.playbackState.activeDraftId == draft.id &&
                                        uiState.playbackState.isPlaying
                                PinterestDraftCard(
                                    draft = draft,
                                    isPlaying = isPlayingThisDraft,
                                    onClick = { onOpenDraft(draft.id) },
                                    onTogglePlay = { onTogglePlayPreview(draft) },
                                    modifier = Modifier.staggeredEntrance(idx)
                                )
                            }
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(bottom = 112.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            itemsIndexed(
                                items = uiState.drafts,
                                key = { _, d -> d.id }
                            ) { idx, draft ->
                                val isPlayingThisDraft =
                                    uiState.playbackState.activeDraftId == draft.id &&
                                        uiState.playbackState.isPlaying

                                SwipeableWorldTimeDraftRow(
                                    draft = draft,
                                    isPlaying = isPlayingThisDraft,
                                    onClick = { onOpenDraft(draft.id) },
                                    onTogglePlay = { onTogglePlayPreview(draft) },
                                    onTogglePin = {
                                        onTogglePin(draft)
                                        showToast(if (draft.isPinned) "Unpinned" else "Pinned to top")
                                    },
                                    onDuplicate = {
                                        onDuplicateDraft(draft)
                                        showToast("Draft duplicated")
                                    },
                                    onDeleteClick = {
                                        soundEffects?.play(UiSound.TAP)
                                        pendingDeleteDraft = draft
                                    },
                                    modifier = Modifier
                                        .staggeredEntrance(idx)
                                        .animateItem(
                                            fadeInSpec = tween(StudioMotion.FAST_MS),
                                            placementSpec = spring(
                                                dampingRatio = 0.8f,
                                                stiffness = Spring.StiffnessMediumLow
                                            )
                                        )
                                )
                            }
                        }
                    }
                }
            }
        }

        MicroToastPill(
            message = externalToast ?: toastText,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 64.dp)
        )

        FloatingThreeCircleDock(
            destinations = listOf(
                DockDestination(Icons.Rounded.Search, "Search drafts"),
                DockDestination(Icons.Rounded.GraphicEq, "All drafts"),
                DockDestination(Icons.Rounded.PushPin, "Pinned drafts")
            ),
            selectedIndex = selectedDockIndex,
            onSelect = { index ->
                soundEffects?.play(UiSound.POP)
                when (index) {
                    0 -> showSearchBar = !showSearchBar
                    1 -> {
                        showSearchBar = false
                        onFilterChange(DraftFilter.ALL)
                    }
                    2 -> {
                        showSearchBar = false
                        val next = if (uiState.selectedFilter == DraftFilter.PINNED) {
                            DraftFilter.ALL
                        } else {
                            DraftFilter.PINNED
                        }
                        onFilterChange(next)
                    }
                }
            },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 20.dp)
        )
    }

    pendingDeleteDraft?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDeleteDraft = null },
            containerColor = palette.card,
            title = {
                Text(
                    text = "Delete draft?",
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.inkPrimary
                )
            },
            text = {
                Text(
                    text = "Permanently remove \"${target.displayTitle()}\" and all attached audio takes?",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.inkSecondary
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingDeleteDraft = null
                        onDeleteDraft(target)
                        showToast("Draft deleted")
                    }
                ) {
                    Text("Delete", color = palette.recColor, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteDraft = null }) {
                    Text("Cancel", color = palette.inkPrimary)
                }
            }
        )
    }
}

@Composable
private fun TopMiniCircle(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    onClick: () -> Unit,
    tint: androidx.compose.ui.graphics.Color = LocalStudioPalette.current.inkPrimary
) {
    LiquidGlassSurface(
        cornerRadius = 18.dp,
        onClick = onClick,
        modifier = Modifier.size(36.dp)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
            Icon(
                imageVector = icon,
                contentDescription = description,
                tint = tint,
                modifier = Modifier.size(17.dp)
            )
        }
    }
}

@Composable
private fun PinterestDraftCard(
    draft: Draft,
    isPlaying: Boolean,
    onClick: () -> Unit,
    onTogglePlay: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalStudioPalette.current
    val titleColor = if (isPlaying) palette.onAccentSolid else palette.inkPrimary
    val subColor = if (isPlaying) palette.onAccentSolid.copy(alpha = 0.72f) else palette.inkSecondary

    LiquidGlassSurface(
        activeHighlight = isPlaying,
        onClick = onClick,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${draft.songKey} · ${draft.bpm} BPM",
                    style = MonoMicroLabelStyle,
                    color = subColor
                )
                HardwareStatusLed(
                    color = if (draft.hasAudio) palette.signalAccent else palette.inkTertiary.copy(alpha = 0.45f),
                    isPulsing = isPlaying,
                    sizeDp = 5.5.dp
                )
            }
            Spacer(modifier = Modifier.height(7.dp))
            Text(
                text = draft.displayTitle(),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = titleColor,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            val preview = draft.lyrics.trim()
            if (preview.isNotEmpty()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = preview,
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp, lineHeight = 19.sp),
                    color = subColor,
                    maxLines = 5,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (draft.hasAudio) {
                Spacer(modifier = Modifier.height(10.dp))
                LiquidGlassSurface(
                    cornerRadius = 12.dp,
                    elevated = true,
                    onClick = onTogglePlay
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (isPlaying) {
                            AnimatedEqualizerBars(isActive = true, color = palette.signalAccent)
                            Spacer(modifier = Modifier.width(6.dp))
                        } else {
                            Icon(Icons.Rounded.Mic, contentDescription = null, tint = palette.inkPrimary, modifier = Modifier.size(13.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                        }
                        Text(
                            text = formatClockDurationMs(draft.effectiveAudioDurationMs),
                            style = MonoMicroLabelStyle,
                            color = palette.inkPrimary
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwipeableWorldTimeDraftRow(
    draft: Draft,
    isPlaying: Boolean,
    onClick: () -> Unit,
    onTogglePlay: () -> Unit,
    onTogglePin: () -> Unit,
    onDuplicate: () -> Unit,
    onDeleteClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalStudioPalette.current
    val haptic = LocalHapticFeedback.current
    val latestOnTogglePin by rememberUpdatedState(onTogglePin)
    val latestOnDeleteClick by rememberUpdatedState(onDeleteClick)
    val dismissState = rememberSwipeToDismissBoxState()

    LaunchedEffect(dismissState.currentValue) {
        when (dismissState.currentValue) {
            SwipeToDismissBoxValue.StartToEnd -> {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                dismissState.snapTo(SwipeToDismissBoxValue.Settled)
                latestOnTogglePin()
            }
            SwipeToDismissBoxValue.EndToStart -> {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                dismissState.snapTo(SwipeToDismissBoxValue.Settled)
                latestOnDeleteClick()
            }
            SwipeToDismissBoxValue.Settled -> Unit
        }
    }

    SwipeToDismissBox(
        state = dismissState,
        modifier = modifier,
        backgroundContent = {
            val isPinSwipe = dismissState.targetValue == SwipeToDismissBoxValue.StartToEnd
            val isDeleteSwipe = dismissState.targetValue == SwipeToDismissBoxValue.EndToStart
            val bg by animateColorAsState(
                targetValue = when {
                    isPinSwipe -> palette.accentSolid
                    isDeleteSwipe -> palette.recColor
                    else -> palette.canvas
                },
                label = "swipeBg"
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(palette.cardCornerDp))
                    .background(bg)
                    .padding(horizontal = 20.dp)
            ) {
                if (isPinSwipe) {
                    Row(
                        modifier = Modifier.align(Alignment.CenterStart),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.PushPin, contentDescription = null, tint = palette.onAccentSolid, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (draft.isPinned) "Unpin" else "Pin",
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.onAccentSolid
                        )
                    }
                }
                if (isDeleteSwipe) {
                    Row(
                        modifier = Modifier.align(Alignment.CenterEnd),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Delete", style = MaterialTheme.typography.labelMedium, color = palette.onAccentSolid)
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = palette.onAccentSolid, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    ) {
        WorldTimeDraftRow(
            draft = draft,
            isPlaying = isPlaying,
            onClick = onClick,
            onTogglePlay = onTogglePlay,
            onTogglePin = onTogglePin,
            onDuplicate = onDuplicate,
            onDeleteClick = onDeleteClick
        )
    }
}

@Composable
private fun MonochromeSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    onClose: () -> Unit
) {
    val palette = LocalStudioPalette.current
    var focused by remember { mutableStateOf(false) }
    val borderColor by animateColorAsState(
        targetValue = if (focused || query.isNotEmpty()) palette.signalAccent else palette.border,
        animationSpec = tween(StudioMotion.FAST_MS),
        label = "searchFocusBorder"
    )
    Surface(
        shape = RoundedCornerShape(palette.cardCornerDp),
        color = palette.glassElevated,
        border = BorderStroke(if (focused) 1.2.dp else palette.borderWidthDp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .height(46.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = null,
                tint = if (focused) palette.signalAccent else palette.inkTertiary,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart
            ) {
                if (query.isEmpty()) {
                    Text(
                        text = "Search titles, lyrics, or key...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.inkTertiary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = palette.inkPrimary),
                    cursorBrush = SolidColor(palette.signalAccent),
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { focused = it.isFocused }
                )
            }
            IconButton(
                onClick = onClose,
                modifier = Modifier.size(28.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Close search",
                    tint = palette.inkSecondary,
                    modifier = Modifier.size(17.dp)
                )
            }
        }
    }
}

@Composable
private fun WorldTimeDraftRow(
    draft: Draft,
    isPlaying: Boolean,
    onClick: () -> Unit,
    onTogglePlay: () -> Unit,
    onTogglePin: () -> Unit,
    onDuplicate: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val palette = LocalStudioPalette.current
    var menuExpanded by remember { mutableStateOf(false) }

    val titleColor by animateColorAsState(
        targetValue = if (isPlaying) palette.onAccentSolid else palette.inkPrimary,
        animationSpec = tween(StudioMotion.FAST_MS),
        label = "rowTitle"
    )
    val subColor by animateColorAsState(
        targetValue = if (isPlaying) palette.onAccentSolid.copy(alpha = 0.72f) else palette.inkSecondary,
        animationSpec = tween(StudioMotion.FAST_MS),
        label = "rowSub"
    )

    val takesCount = draft.effectiveTakes.size
    val metaLabel = buildString {
        if (takesCount > 0) {
            append(if (takesCount == 1) "1 TAKE" else "$takesCount TAKES")
        } else {
            append("LYRICS")
        }
        append(" · ${draft.songKey} · ${draft.bpm} BPM")
        if (draft.isPinned) append(" · PIN")
    }

    val rightBigMetric = if (draft.hasAudio) {
        formatClockDurationMs(draft.effectiveAudioDurationMs)
    } else {
        "${draft.lineCount().coerceAtLeast(1)}L"
    }

    LiquidGlassSurface(
        elevated = true,
        activeHighlight = isPlaying,
        onClick = onClick,
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        HardwareStatusLed(
                            color = if (draft.hasAudio) palette.signalAccent else palette.inkTertiary.copy(alpha = 0.4f),
                            isPulsing = isPlaying,
                            sizeDp = 5.dp
                        )
                        Text(
                            text = metaLabel,
                            style = MonoMicroLabelStyle,
                            color = subColor,
                            maxLines = 1
                        )
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = draft.displayTitle(),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        color = titleColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val preview = draft.lyricPreview()
                    if (preview.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = preview.replace("\n", " · "),
                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
                            color = subColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .then(
                                if (draft.hasAudio) {
                                    Modifier.bounceClick(scaleDown = 0.9f, onClick = onTogglePlay)
                                } else {
                                    Modifier
                                }
                            )
                            .padding(horizontal = 4.dp, vertical = 2.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            AnimatedContent(
                                targetState = isPlaying,
                                transitionSpec = { fadeIn() togetherWith fadeOut() },
                                label = "eqOrMic"
                            ) { active ->
                                if (active) {
                                    AnimatedEqualizerBars(
                                        isActive = true,
                                        color = palette.signalAccent,
                                        modifier = Modifier.padding(end = 8.dp)
                                    )
                                } else if (draft.hasAudio) {
                                    Icon(
                                        imageVector = Icons.Rounded.Mic,
                                        contentDescription = "Play audio preview",
                                        tint = palette.inkSecondary,
                                        modifier = Modifier
                                            .padding(end = 4.dp)
                                            .size(16.dp)
                                    )
                                }
                            }
                            Text(
                                text = rightBigMetric,
                                style = TabularTimerTextStyle,
                                color = titleColor
                            )
                        }
                    }

                    Box {
                        IconButton(
                            onClick = { menuExpanded = true },
                            modifier = Modifier.size(26.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MoreHoriz,
                                contentDescription = "More actions",
                                tint = subColor,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false },
                            containerColor = palette.card
                        ) {
                            DropdownMenuItem(
                                text = { Text(if (draft.isPinned) "Unpin" else "Pin to top", color = palette.inkPrimary) },
                                leadingIcon = { Icon(Icons.Rounded.PushPin, contentDescription = null, tint = palette.inkPrimary) },
                                onClick = {
                                    menuExpanded = false
                                    onTogglePin()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Duplicate lyrics", color = palette.inkPrimary) },
                                leadingIcon = { Icon(Icons.Rounded.ContentCopy, contentDescription = null, tint = palette.inkPrimary) },
                                onClick = {
                                    menuExpanded = false
                                    onDuplicate()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Delete", color = palette.recColor) },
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
        }
    }
}

@Composable
private fun EmptyDraftsState(
    hasQuery: Boolean,
    onCreateNewDraft: () -> Unit,
    onResetFilters: () -> Unit,
    onOpenTutorial: () -> Unit,
    onOpenVault: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalStudioPalette.current
    val infinite = rememberInfiniteTransition(label = "emptyWave")
    val pulse by infinite.animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1100), RepeatMode.Reverse),
        label = "emptyPulse"
    )

    Column(
        modifier = modifier.padding(horizontal = 24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            shape = CircleShape,
            color = palette.card,
            border = BorderStroke(palette.borderWidthDp, palette.border),
            modifier = Modifier.size(64.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                AnimatedEqualizerBars(
                    isActive = !hasQuery,
                    color = palette.accentSolid.copy(alpha = pulse)
                )
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = if (hasQuery) "No matching ideas" else "Blank page ready",
            style = MaterialTheme.typography.titleLarge,
            color = palette.inkPrimary
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = if (hasQuery) {
                "Try another lyric word or clear the active filter."
            } else {
                "Tap + to write, or restore a Cloud Vault backup from Google Drive."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = palette.inkSecondary
        )
        Spacer(modifier = Modifier.height(18.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = palette.accentSolid,
                modifier = Modifier.bounceClick {
                    if (hasQuery) onResetFilters() else onCreateNewDraft()
                }
            ) {
                Text(
                    text = if (hasQuery) "Reset filters" else "New idea",
                    style = MaterialTheme.typography.labelMedium.copy(fontSize = 13.sp),
                    color = palette.onAccentSolid,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                )
            }

            if (!hasQuery) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = palette.card,
                    border = BorderStroke(palette.borderWidthDp, palette.border),
                    modifier = Modifier.bounceClick(onClick = onOpenVault)
                ) {
                    Text(
                        text = "Restore",
                        style = MaterialTheme.typography.labelMedium.copy(fontSize = 13.sp),
                        color = palette.inkPrimary,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                }
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = palette.card,
                    border = BorderStroke(palette.borderWidthDp, palette.border),
                    modifier = Modifier.bounceClick(onClick = onOpenTutorial)
                ) {
                    Text(
                        text = "Guide",
                        style = MaterialTheme.typography.labelMedium.copy(fontSize = 13.sp),
                        color = palette.inkPrimary,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun DraftsListPreview() {
    LyricNoterTheme(themeStyle = AppThemeStyle.SWISS_STUDIO) {
        DraftsListContent(
            uiState = DraftsListUiState(isLoading = false),
            isMasonryLayout = false,
            soundEnabled = true,
            onToggleSound = {},
            onOpenThemes = {},
            onOpenVault = {},
            onOpenTutorial = {},
            onSearchQueryChange = {},
            onFilterChange = {},
            onOpenDraft = {},
            onCreateNewDraft = {},
            onTogglePlayPreview = {},
            onTogglePin = {},
            onDuplicateDraft = {},
            onDeleteDraft = {}
        )
    }
}
