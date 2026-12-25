package com.example.lyricpad.ui.list

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import com.example.lyricpad.data.model.formatDurationMs
import com.example.lyricpad.ui.theme.AmberDot
import com.example.lyricpad.ui.theme.CardWhite
import com.example.lyricpad.ui.theme.DangerRed
import com.example.lyricpad.ui.theme.HairlineBorder
import com.example.lyricpad.ui.theme.InkPrimary
import com.example.lyricpad.ui.theme.InkSecondary
import com.example.lyricpad.ui.theme.InkTertiary
import com.example.lyricpad.ui.theme.LyricEditorTextStyle
import com.example.lyricpad.ui.theme.LyricPadTheme
import com.example.lyricpad.ui.theme.Obsidian
import com.example.lyricpad.ui.theme.PaperCanvas
import com.example.lyricpad.ui.theme.SageTile
import com.example.lyricpad.ui.theme.TabularTimerTextStyle
import com.example.lyricpad.ui.theme.WarmSand
import java.text.SimpleDateFormat
import java.util.Calendar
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
    onDeleteDraft: (Draft) -> Unit,
    modifier: Modifier = Modifier
) {
    var pendingDeleteDraft by remember { mutableStateOf<Draft?>(null) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = PaperCanvas,
        floatingActionButton = {
            FloatingActionButton(
                onClick = onCreateNewDraft,
                modifier = Modifier
                    .navigationBarsPadding()
                    .size(58.dp),
                shape = CircleShape,
                containerColor = Obsidian,
                contentColor = CardWhite,
                elevation = FloatingActionButtonDefaults.elevation(
                    defaultElevation = 4.dp,
                    pressedElevation = 6.dp
                )
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "New draft",
                    modifier = Modifier.size(28.dp)
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 20.dp)
        ) {
            Spacer(modifier = Modifier.height(14.dp))

            // Editorial top header inspired by reference screens
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Scratchpad",
                        style = MaterialTheme.typography.headlineLarge,
                        color = InkPrimary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(AmberDot)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "${uiState.totalCount} drafts · ${uiState.withAudioCount} melodies",
                            style = MaterialTheme.typography.labelMedium,
                            color = InkSecondary
                        )
                    }
                }

                Surface(
                    onClick = onCreateNewDraft,
                    shape = CircleShape,
                    color = CardWhite,
                    border = BorderStroke(1.dp, HairlineBorder),
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "Quick new idea",
                            tint = InkPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            SearchPill(
                query = uiState.searchQuery,
                onQueryChange = onSearchQueryChange
            )

            Spacer(modifier = Modifier.height(12.dp))

            FilterPillRow(
                selectedFilter = uiState.selectedFilter,
                onFilterChange = onFilterChange
            )

            Spacer(modifier = Modifier.height(14.dp))

            if (!uiState.isLoading && uiState.drafts.isEmpty()) {
                EmptyDraftsState(
                    hasQuery = uiState.searchQuery.isNotBlank() || uiState.selectedFilter != DraftFilter.ALL,
                    onCreateNewDraft = onCreateNewDraft,
                    onResetFilters = {
                        onSearchQueryChange("")
                        onFilterChange(DraftFilter.ALL)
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
                    contentPadding = PaddingValues(
                        bottom = innerPadding.calculateBottomPadding() + 96.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(
                        items = uiState.drafts,
                        key = { it.id }
                    ) { draft ->
                        val isPlayingThisDraft =
                            uiState.playbackState.activeDraftId == draft.id &&
                                uiState.playbackState.isPlaying

                        DraftCard(
                            draft = draft,
                            isPlaying = isPlayingThisDraft,
                            onClick = { onOpenDraft(draft.id) },
                            onTogglePlay = { onTogglePlayPreview(draft) },
                            onTogglePin = { onTogglePin(draft) },
                            onDeleteClick = { pendingDeleteDraft = draft }
                        )
                    }
                }
            }
        }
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
                    text = "This will permanently remove \"${target.displayTitle()}\" and any attached voice memo.",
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
                    Text("Delete", color = DangerRed, fontWeight = FontWeight.SemiBold)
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
private fun SearchPill(
    query: String,
    onQueryChange: (String) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = CardWhite,
        border = BorderStroke(1.dp, HairlineBorder),
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = null,
                tint = InkTertiary,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart
            ) {
                if (query.isEmpty()) {
                    Text(
                        text = "Search titles or lyric lines...",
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
            if (query.isNotEmpty()) {
                IconButton(
                    onClick = { onQueryChange("") },
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Clear search",
                        tint = InkSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun FilterPillRow(
    selectedFilter: DraftFilter,
    onFilterChange: (DraftFilter) -> Unit
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        FilterChipPill(
            label = "All",
            selected = selectedFilter == DraftFilter.ALL,
            showDot = false,
            onClick = { onFilterChange(DraftFilter.ALL) }
        )
        FilterChipPill(
            label = "With Audio",
            selected = selectedFilter == DraftFilter.WITH_AUDIO,
            showDot = true,
            onClick = { onFilterChange(DraftFilter.WITH_AUDIO) }
        )
        FilterChipPill(
            label = "Pinned",
            selected = selectedFilter == DraftFilter.PINNED,
            showDot = false,
            onClick = { onFilterChange(DraftFilter.PINNED) }
        )
    }
}

@Composable
private fun FilterChipPill(
    label: String,
    selected: Boolean,
    showDot: Boolean,
    onClick: () -> Unit
) {
    val bgColor by animateColorAsState(
        targetValue = if (selected) Obsidian else CardWhite,
        label = "chipBg"
    )
    val textColor by animateColorAsState(
        targetValue = if (selected) CardWhite else InkPrimary,
        label = "chipText"
    )

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = bgColor,
        border = if (selected) null else BorderStroke(1.dp, HairlineBorder)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (showDot) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(AmberDot)
                )
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontSize = 13.sp),
                color = textColor
            )
        }
    }
}

@Composable
private fun DraftCard(
    draft: Draft,
    isPlaying: Boolean,
    onClick: () -> Unit,
    onTogglePlay: () -> Unit,
    onTogglePin: () -> Unit,
    onDeleteClick: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }

    val cardBg by animateColorAsState(
        targetValue = if (isPlaying) Obsidian else CardWhite,
        label = "cardBg"
    )
    val titleColor = if (isPlaying) CardWhite else InkPrimary
    val bodyColor = if (isPlaying) CardWhite.copy(alpha = 0.78f) else InkSecondary
    val metaColor = if (isPlaying) CardWhite.copy(alpha = 0.6f) else InkTertiary

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(22.dp),
        color = cardBg,
        border = if (isPlaying) null else BorderStroke(1.dp, HairlineBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (draft.isPinned) {
                        Icon(
                            imageVector = Icons.Rounded.PushPin,
                            contentDescription = "Pinned",
                            tint = if (isPlaying) AmberDot else InkPrimary,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                    Text(
                        text = draft.displayTitle(),
                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 17.sp),
                        color = titleColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Box {
                    IconButton(
                        onClick = { menuExpanded = true },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MoreHoriz,
                            contentDescription = "Draft options",
                            tint = metaColor,
                            modifier = Modifier.size(18.dp)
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
                            text = { Text("Delete", color = DangerRed) },
                            leadingIcon = {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = DangerRed)
                            },
                            onClick = {
                                menuExpanded = false
                                onDeleteClick()
                            }
                        )
                    }
                }
            }

            val preview = draft.lyricPreview()
            if (preview.isNotEmpty()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = preview,
                    style = LyricEditorTextStyle.copy(
                        fontSize = 15.sp,
                        lineHeight = 23.sp
                    ),
                    color = bodyColor,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = formatDraftDate(draft.updatedAt),
                    style = MaterialTheme.typography.labelMedium,
                    color = metaColor
                )

                if (draft.hasAudio) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (isPlaying) CardWhite.copy(alpha = 0.16f) else SageTile,
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(onClick = onTogglePlay)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (isPlaying) "Pause preview" else "Play preview",
                                tint = if (isPlaying) CardWhite else InkPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Icon(
                                imageVector = if (isPlaying) Icons.Rounded.GraphicEq else Icons.Rounded.Mic,
                                contentDescription = null,
                                tint = if (isPlaying) AmberDot else InkPrimary,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = formatDurationMs(draft.audioDurationMs),
                                style = TabularTimerTextStyle.copy(fontSize = 12.sp),
                                color = if (isPlaying) CardWhite else InkPrimary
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
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(horizontal = 24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            shape = CircleShape,
            color = WarmSand,
            modifier = Modifier.size(64.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.MusicNote,
                    contentDescription = null,
                    tint = InkPrimary,
                    modifier = Modifier.size(28.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = if (hasQuery) "No matching ideas" else "Your lyric pad is clear",
            style = MaterialTheme.typography.titleMedium,
            color = InkPrimary
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = if (hasQuery) {
                "Try another word or clear the active filter."
            } else {
                "Tap + to jot down a verse and pin a hummed melody right next to it."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = InkSecondary
        )
        Spacer(modifier = Modifier.height(16.dp))
        Surface(
            onClick = if (hasQuery) onResetFilters else onCreateNewDraft,
            shape = RoundedCornerShape(20.dp),
            color = Obsidian
        ) {
            Text(
                text = if (hasQuery) "Show all drafts" else "Start a new idea",
                style = MaterialTheme.typography.labelMedium.copy(fontSize = 13.sp),
                color = CardWhite,
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
            )
        }
    }
}

private fun formatDraftDate(timestampMs: Long): String {
    val nowCal = Calendar.getInstance()
    val targetCal = Calendar.getInstance().apply { timeInMillis = timestampMs }
    val sameDay = nowCal.get(Calendar.YEAR) == targetCal.get(Calendar.YEAR) &&
        nowCal.get(Calendar.DAY_OF_YEAR) == targetCal.get(Calendar.DAY_OF_YEAR)
    val pattern = if (sameDay) "'Today' · h:mm a" else "d MMM · h:mm a"
    return SimpleDateFormat(pattern, Locale.getDefault()).format(Date(timestampMs))
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun DraftsListPreview() {
    LyricPadTheme {
        DraftsListContent(
            uiState = DraftsListUiState(
                totalCount = 3,
                withAudioCount = 2,
                isLoading = false,
                drafts = listOf(
                    Draft(
                        id = "1",
                        title = "Rahein (राहें)",
                        lyrics = "Khamosh galiyon mein\nचाँदनी भी ठहर गई है आज",
                        audioFileName = "demo.m4a",
                        audioDurationMs = 18_000L,
                        isPinned = true
                    ),
                    Draft(
                        id = "2",
                        title = "2AM Roofline",
                        lyrics = "Streetlights hum in 4/4 time\nCoffee's cold, the hook feels right",
                        audioFileName = "demo2.m4a",
                        audioDurationMs = 34_000L
                    ),
                    Draft(
                        id = "3",
                        title = "",
                        lyrics = "Chords: Am - F - C - G\nNeed a slower bridge before the drop"
                    )
                )
            ),
            onSearchQueryChange = {},
            onFilterChange = {},
            onOpenDraft = {},
            onCreateNewDraft = {},
            onTogglePlayPreview = {},
            onTogglePin = {},
            onDeleteDraft = {}
        )
    }
}
