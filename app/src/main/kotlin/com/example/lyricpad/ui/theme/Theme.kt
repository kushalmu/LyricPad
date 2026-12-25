package com.example.lyricpad.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val LyricPadColorScheme = lightColorScheme(
    primary = Obsidian,
    onPrimary = CardWhite,
    primaryContainer = WarmSand,
    onPrimaryContainer = InkPrimary,
    secondary = InkSecondary,
    onSecondary = CardWhite,
    secondaryContainer = SoftSurface,
    onSecondaryContainer = InkPrimary,
    tertiary = InkPrimary,
    onTertiary = CardWhite,
    background = PaperCanvas,
    onBackground = InkPrimary,
    surface = CardWhite,
    onSurface = InkPrimary,
    surfaceVariant = WarmSand,
    onSurfaceVariant = InkSecondary,
    outline = HairlineBorder,
    error = RecordingCoral,
    onError = CardWhite
)

@Composable
fun LyricPadTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = LyricPadColorScheme,
        typography = Typography,
        content = content
    )
}
