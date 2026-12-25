package com.example.lyricpad.ui.list

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.lyricpad.data.model.Draft
import com.example.lyricpad.data.model.DraftFilter
import com.example.lyricpad.data.model.formatClockDurationMs
import com.example.lyricpad.ui.components.AnimatedEqualizerBars
import com.example.lyricpad.ui.components.DockDestination
import com.example.lyricpad.ui.components.FloatingThreeCircleDock
import com.example.lyricpad.ui.components.OverlappingSquircleStack
import com.example.lyricpad.ui.components.bounceClick
import com.example.lyricpad.ui.theme.AmberDot
import com.example.lyricpad.ui.theme.CardWhite
import com.example.lyricpad.ui.theme.HairlineBorder
import com.example.lyricpad.ui.theme.InkPrimary
import com.example.lyricpad.ui.theme.InkSecondary
import com.example.lyricpad.ui.theme.InkTertiary
import com.example.lyricpad.ui.theme.LyricPadTheme
import com.example.lyricpad.ui.theme.Obsidian
import com.example.lyricpad.ui.theme.PaperCanvas
import com.example.lyricpad.ui.theme.RecordingCoral
import com.example.lyricpad.ui.theme.SoftSurface
import com.example.lyricpad.ui.theme.TabularTimerTextStyle
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun DraftsListScreen(
    viewModel: DraftsListViewModel,
    onOpenDraft: (String) -> Unit,
    onCreateNewDraft: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    DraftsListContent(
        uiState = uiState,
        onSearchQueryChange = viewModel::onSearchQueryChange,
        onFilterChange = viewModel::onFilterChange,
        onOpenDraft = onOpenDraft,
        onCreateNewDraft = onCreateNewDraft,
        onTogglePlayPreview = viewModel::onTogglePlayPreview,
        onTogglePin = viewModel::onTogglePin,
        onDuplicateDraft = viewModel::onDuplicateDraft,
        onDeleteDraft = viewModel::onDeleteDraft,
        modifier = modifier
    )
}

@Composable
internal fun DraftsListContent(
    uiState: DraftsListUiState,
    onSearchQueryChange: (String) -> Unit,
    onFilterChange: (DraftFilter) -> Unit,
    onOpenDraft: (String) -> Unit,
    onCreateNewDraft: () -> Unit,
    onTogglePlayPreview: (Draft) -> Unit,
    onTogglePin: (Draft) -> Unit,
    onDuplicateDraft: (Draft) -> Unit,
    onDeleteDraft: (Draft) -> Unit,
    modifier: Modifier = Modifier
) {
    var showSearchBar by rememberSaveable { mutableStateOf(false) }
    var pendingDeleteDraft by remember { mutableStateOf<Draft?>(null) }

    val selectedDockIndex = when {
        showSearchBar -> 0
        uiState.selectedFilter == DraftFilter.PINNED -> 2
        else -> 1
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(PaperCanvas)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 20.dp)
        ) {
            Spacer(modifier = Modifier.height(14.dp))

            // Top row: Overlapping squircle thumbnails + circular '+' button (World Time reference)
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
                        Text(
                            text = "OFFLINE STUDIO",
                            style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 1.2.sp),
                            color = InkTertiary
                        )
                    }
                }

                Surface(
                    shape = CircleShape,
                    color = CardWhite,
                    border = BorderStroke(1.dp, HairlineBorder),
                    shadowElevation = 2.dp,
                    modifier = Modifier
                        .size(42.dp)
                        .bounceClick { onCreateNewDraft() }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "New draft",
                            tint = InkPrimary,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Big clean geometric title + audio filter pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Lyric Pad",
                    style = MaterialTheme.typography.headlineLarge,
                    color = InkPrimary
                )

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (uiState.selectedFilter == DraftFilter.WITH_AUDIO) Obsidian else CardWhite,
                    border = if (uiState.selectedFilter == DraftFilter.WITH_AUDIO) null else BorderStroke(1.dp, HairlineBorder),
                    modifier = Modifier.bounceClick {
                        val next = if (uiState.selectedFilter == DraftFilter.WITH_AUDIO) {
                            DraftFilter.ALL
                        } else {
                            DraftFilter.WITH_AUDIO
                        }
                        onFilterChange(next)
                    }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(AmberDot)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (uiState.selectedFilter == DraftFilter.WITH_AUDIO) {
                                "Audio Only"
                            } else {
                                "${uiState.totalCount} · ${uiState.withAudioCount} audio"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = if (uiState.selectedFilter == DraftFilter.WITH_AUDIO) CardWhite else InkSecondary
                        )
                    }
                }
            }

            // Smooth expandable search pill triggered by the Search circle dock
            AnimatedVisibility(
                visible = showSearchBar || uiState.searchQuery.isNotEmpty(),
                enter = expandVertically(spring(stiffness = Spring.StiffnessMedium)) + fadeIn(),
                exit = shrinkVertically(spring(stiffness = Spring.StiffnessMedium)) + fadeOut()
            ) {
                Column {
                    Spacer(modifier = Modifier.height(14.dp))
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

            Spacer(modifier = Modifier.height(16.dp))

            if (!uiState.isLoading && uiState.drafts.isEmpty()) {
                EmptyDraftsState(
                    hasQuery = uiState.searchQuery.isNotBlank() || uiState.selectedFilter != DraftFilter.ALL,
                    onCreateNewDraft = onCreateNewDraft,
                    onResetFilters = {
                        onSearchQueryChange("")
                        onFilterChange(DraftFilter.ALL)
                        showSearchBar = false
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentPadding = PaddingValues(bottom = 112.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(
                        items = uiState.drafts,
                        key = { it.id }
                    ) { draft ->
                        val isPlayingThisDraft =
                            uiState.playbackState.activeDraftId == draft.id &&
                                uiState.playbackState.isPlaying

                        WorldTimeDraftRow(
                            draft = draft,
                            isPlaying = isPlayingThisDraft,
                            onClick = { onOpenDraft(draft.id) },
                            onTogglePlay = { onTogglePlayPreview(draft) },
                            onTogglePin = { onTogglePin(draft) },
                            onDuplicate = { onDuplicateDraft(draft) },
                            onDeleteClick = { pendingDeleteDraft = draft },
                            modifier = Modifier.animateItem(
                                fadeInSpec = tween(220),
                                placementSpec = spring(stiffness = Spring.StiffnessMediumLow)
                            )
                        )
                    }
                }
            }
        }

        // Exact 3-circle floating bottom dock from World Time reference
        FloatingThreeCircleDock(
            destinations = listOf(
                DockDestination(Icons.Rounded.Search, "Search drafts"),
                DockDestination(Icons.Rounded.GraphicEq, "All drafts"),
                DockDestination(Icons.Rounded.PushPin, "Pinned drafts")
            ),
            selectedIndex = selectedDockIndex,
            onSelect = { index ->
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
            containerColor = CardWhite,
            title = {
                Text(
                    text = "Delete draft?",
                    style = MaterialTheme.typography.titleMedium,
                    color = InkPrimary
                )
            },
            text = {
                Text(
                    text = "Permanently remove \"${target.displayTitle()}\" and all attached audio takes?",
                    style = MaterialTheme.typography.bodyMedium,
                    color = InkSecondary
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingDeleteDraft = null
                        onDeleteDraft(target)
                    }
                ) {
                    Text("Delete", color = RecordingCoral, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteDraft = null }) {
                    Text("Cancel", color = InkPrimary)
                }
            }
        )
    }
}

@Composable
private fun MonochromeSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    onClose: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = CardWhite,
        border = BorderStroke(1.dp, HairlineBorder),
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
                tint = InkTertiary,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart
            ) {
                if (query.isEmpty()) {
                    Text(
                        text = "Search song titles or lyric lines...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = InkTertiary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = InkPrimary),
                    cursorBrush = SolidColor(Obsidian),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            IconButton(
                onClick = onClose,
                modifier = Modifier.size(28.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Close search",
                    tint = InkSecondary,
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
    onDeleteClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var menuExpanded by remember { mutableStateOf(false) }

    val cardBg by animateColorAsState(
        targetValue = if (isPlaying) Obsidian else SoftSurface,
        animationSpec = tween(240),
        label = "rowBg"
    )
    val titleColor by animateColorAsState(
        targetValue = if (isPlaying) CardWhite else InkPrimary,
        animationSpec = tween(240),
        label = "rowTitle"
    )
    val subColor by animateColorAsState(
        targetValue = if (isPlaying) CardWhite.copy(alpha = 0.68f) else InkSecondary,
        animationSpec = tween(240),
        label = "rowSub"
    )

    val takesCount = draft.effectiveTakes.size
    val metaLabel = buildString {
        if (takesCount > 0) {
            append(if (takesCount == 1) "1 TAKE" else "$takesCount TAKES")
        } else {
            append("LYRICS")
        }
        append(" · ${draft.bpm} BPM")
        if (draft.isPinned) append(" · PIN")
    }

    val rightBigMetric = if (draft.hasAudio) {
        formatClockDurationMs(draft.effectiveAudioDurationMs)
    } else {
        "${draft.lineCount().coerceAtLeast(1)}L"
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = cardBg,
        border = if (isPlaying) null else BorderStroke(1.dp, HairlineBorder),
        modifier = modifier
            .fillMaxWidth()
            .bounceClick(scaleDown = 0.975f, onClick = onClick)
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
                // Left column: micro metadata + title + 1-line lyric snippet
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 12.dp)
                ) {
                    Text(
                        text = metaLabel,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = 11.sp,
                            letterSpacing = 0.4.sp
                        ),
                        color = subColor,
                        maxLines = 1
                    )
                    Spacer(modifier = Modifier.height(2.dp))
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

                // Right column: Big clean tabular numerals + tiny sun/moon status icon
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
                                        color = AmberDot,
                                        modifier = Modifier.padding(end = 8.dp)
                                    )
                                } else if (draft.hasAudio) {
                                    Icon(
                                        imageVector = Icons.Rounded.Mic,
                                        contentDescription = "Play audio preview",
                                        tint = InkSecondary,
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
                            containerColor = CardWhite
                        ) {
                            DropdownMenuItem(
                                text = { Text(if (draft.isPinned) "Unpin" else "Pin to top", color = InkPrimary) },
                                leadingIcon = {
                                    Icon(Icons.Rounded.PushPin, contentDescription = null, tint = InkPrimary)
                                },
                                onClick = {
                                    menuExpanded = false
                                    onTogglePin()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Duplicate lyrics", color = InkPrimary) },
                                leadingIcon = {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, tint = InkPrimary)
                                },
                                onClick = {
                                    menuExpanded = false
                                    onDuplicate()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Delete", color = RecordingCoral) },
                                leadingIcon = {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = RecordingCoral)
                                },
                                onClick = {
                                    menuExpanded = false
                                    onDeleteClick()
                                }
                            )
                        }
                    }
                }
            }

            // Tiny World-Time style corner sun (has audio) / crescent moon (text only)
            Icon(
                imageVector = if (draft.hasAudio) Icons.Rounded.WbSunny else Icons.Rounded.NightsStay,
                contentDescription = null,
                tint = AmberDot.copy(alpha = if (draft.hasAudio) 0.95f else 0.5f),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(12.dp)
            )
        }
    }
}

@Composable
private fun EmptyDraftsState(
    hasQuery: Boolean,
    onCreateNewDraft: () -> Unit,
    onResetFilters: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(horizontal = 24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = if (hasQuery) "No matching drafts" else "Quiet studio",
            style = MaterialTheme.typography.titleLarge,
            color = InkPrimary
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = if (hasQuery) {
                "Try another lyric phrase or reset your filter."
            } else {
                "Tap + at the top right to start writing and hum a melody."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = InkSecondary
        )
        Spacer(modifier = Modifier.height(16.dp))
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = Obsidian,
            modifier = Modifier.bounceClick {
                if (hasQuery) onResetFilters() else onCreateNewDraft()
            }
        ) {
            Text(
                text = if (hasQuery) "Reset filters" else "Create draft",
                style = MaterialTheme.typography.labelMedium.copy(fontSize = 13.sp),
                color = CardWhite,
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
            )
        }
    }
}

@Suppress("unused")
private fun formatShortDate(timestampMs: Long): String =
    SimpleDateFormat("d MMM", Locale.getDefault()).format(Date(timestampMs))

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun DraftsListPreview() {
    LyricPadTheme {
        val sample1 = Draft(
            id = "1",
            title = "Rahein (राहें)",
            lyrics = "Khamosh galiyon mein\nचाँदनी भी ठहर गई है आज",
            audioFileName = "a.m4a",
            audioDurationMs = 100_000L,
            bpm = 92,
            isPinned = true
        )
        val sample2 = Draft(
            id = "2",
            title = "Los Angeles Hook",
            lyrics = "Midnight highway lights under golden skies",
            audioFileName = "b.m4a",
            audioDurationMs = 520_000L,
            bpm = 110
        )
        val sample3 = Draft(
            id = "3",
            title = "2AM Roofline",
            lyrics = "Streetlights hum in 4/4 time",
            bpm = 96
        )
        DraftsListContent(
            uiState = DraftsListUiState(
                drafts = listOf(sample1, sample2, sample3),
                quickPinDrafts = listOf(sample1, sample2, sample3),
                totalCount = 3,
                withAudioCount = 2,
                isLoading = false
            ),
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
