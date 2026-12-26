package com.example.lyricpad.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.lyricpad.data.VaultStats
import com.example.lyricpad.ui.theme.AppThemeStyle
import com.example.lyricpad.ui.theme.LocalStudioPalette
import com.example.lyricpad.ui.theme.paletteForTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ThemeStudioSheet(
    currentTheme: AppThemeStyle,
    isMasonryLayout: Boolean,
    onSelectTheme: (AppThemeStyle) -> Unit,
    onToggleMasonry: () -> Unit
) {
    val palette = LocalStudioPalette.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = "Theme Studio",
                    style = MaterialTheme.typography.titleLarge,
                    color = palette.inkPrimary
                )
                Text(
                    text = "Switch full visual universes with smooth morphing",
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.inkSecondary
                )
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (isMasonryLayout) palette.accentSolid else palette.softSurface,
                border = if (isMasonryLayout) null else BorderStroke(1.dp, palette.border),
                modifier = Modifier.bounceClick(onClick = onToggleMasonry)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (isMasonryLayout) Icons.Rounded.GridView else Icons.Rounded.ViewAgenda,
                        contentDescription = null,
                        tint = if (isMasonryLayout) palette.onAccentSolid else palette.inkPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isMasonryLayout) "Pinboard" else "List",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isMasonryLayout) palette.onAccentSolid else palette.inkPrimary
                    )
                }
            }
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(320.dp)
        ) {
            items(AppThemeStyle.entries) { style ->
                val preview = paletteForTheme(style)
                val selected = style == currentTheme
                val borderColor by animateColorAsState(
                    targetValue = if (selected) palette.accentSolid else palette.border,
                    label = "themeSel$style"
                )

                Surface(
                    shape = RoundedCornerShape(preview.cardCornerDp),
                    color = preview.canvas,
                    border = BorderStroke(if (selected) 2.dp else 1.dp, borderColor),
                    modifier = Modifier
                        .fillMaxWidth()
                        .bounceClick { onSelectTheme(style) }
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        // Mini mock card preview
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = preview.card,
                            border = BorderStroke(0.8.dp, preview.border),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(preview.accentSolid)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Box(
                                        modifier = Modifier
                                            .size(width = 36.dp, height = 6.dp)
                                            .clip(RoundedCornerShape(3.dp))
                                            .background(preview.inkPrimary.copy(alpha = 0.75f))
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(preview.highlightDot)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = style.title,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = preview.inkPrimary,
                                    maxLines = 1
                                )
                                Text(
                                    text = style.subtitle,
                                    style = MaterialTheme.typography.labelMedium.copy(fontSize = 10.sp),
                                    color = preview.inkSecondary,
                                    maxLines = 1
                                )
                            }

                            if (selected) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clip(CircleShape)
                                        .background(preview.accentSolid)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = "Selected",
                                        tint = preview.onAccentSolid,
                                        modifier = Modifier.size(13.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
fun CloudVaultSheet(
    stats: VaultStats,
    lastBackupMs: Long,
    isBusy: Boolean,
    celebrationTick: Int,
    onExportToCloudStorage: () -> Unit,
    onShareVaultZip: () -> Unit,
    onRestoreFromVault: () -> Unit
) {
    val palette = LocalStudioPalette.current
    val sizeText = if (stats.totalAudioBytes < 1024L * 1024L) {
        "${(stats.totalAudioBytes / 1024L).coerceAtLeast(0L)} KB"
    } else {
        String.format(Locale.US, "%.1f MB", stats.totalAudioBytes / (1024.0 * 1024.0))
    }
    val backupLabel = if (lastBackupMs > 0L) {
        "Last backup: " + SimpleDateFormat("d MMM · h:mm a", Locale.getDefault()).format(Date(lastBackupMs))
    } else {
        "Not backed up yet · Zero server lock-in"
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = "Cloud Studio Vault",
                    style = MaterialTheme.typography.titleLarge,
                    color = palette.inkPrimary
                )
                Text(
                    text = backupLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.inkSecondary
                )
            }
            if (isBusy) {
                CircularProgressIndicator(
                    modifier = Modifier.size(22.dp),
                    strokeWidth = 2.dp,
                    color = palette.accentSolid
                )
            } else {
                CelebrationRipple(triggerKey = celebrationTick, modifier = Modifier.size(38.dp))
            }
        }

        // Storage Summary Card
        Surface(
            shape = RoundedCornerShape(palette.cardCornerDp),
            color = palette.softSurface,
            border = BorderStroke(palette.borderWidthDp, palette.border),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                VaultStatBlock("DRAFTS", "${stats.draftCount}")
                VaultStatBlock("AUDIO TAKES", "${stats.takeCount}")
                VaultStatBlock("FOOTPRINT", sizeText)
            }
        }

        VaultActionRow(
            icon = Icons.Rounded.CloudUpload,
            title = "Save Vault to Google Drive / Files",
            subtitle = "Packages all lyrics + .m4a takes into a .zip archive",
            isPrimary = true,
            enabled = !isBusy,
            onClick = onExportToCloudStorage
        )
        VaultActionRow(
            icon = Icons.Rounded.Share,
            title = "Send Vault Archive",
            subtitle = "Share complete catalog backup via any app",
            isPrimary = false,
            enabled = !isBusy,
            onClick = onShareVaultZip
        )
        VaultActionRow(
            icon = Icons.Rounded.CloudDownload,
            title = "Restore / Merge from Vault",
            subtitle = "Import .zip backup from Drive or Downloads safely",
            isPrimary = false,
            enabled = !isBusy,
            onClick = onRestoreFromVault
        )

        Spacer(modifier = Modifier.height(10.dp))
    }
}

@Composable
private fun VaultStatBlock(label: String, value: String) {
    val palette = LocalStudioPalette.current
    Column(horizontalAlignment = Alignment.Start) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(fontSize = 10.sp, letterSpacing = 0.8.sp),
            color = palette.inkTertiary
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
            color = palette.inkPrimary
        )
    }
}

@Composable
private fun VaultActionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    isPrimary: Boolean,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val palette = LocalStudioPalette.current
    Surface(
        shape = RoundedCornerShape(palette.cardCornerDp),
        color = if (isPrimary) palette.accentSolid else palette.card,
        border = if (isPrimary) null else BorderStroke(palette.borderWidthDp, palette.border),
        modifier = Modifier
            .fillMaxWidth()
            .bounceClick(enabled = enabled, onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (isPrimary) palette.onAccentSolid else palette.inkPrimary,
                modifier = Modifier.size(21.dp)
            )
            Spacer(modifier = Modifier.width(14.dp))
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp),
                    color = if (isPrimary) palette.onAccentSolid else palette.inkPrimary
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isPrimary) palette.onAccentSolid.copy(alpha = 0.72f) else palette.inkSecondary
                )
            }
        }
    }
}
