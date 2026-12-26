package com.example.lyricpad.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf

val LocalStudioPalette = staticCompositionLocalOf { paletteForTheme(AppThemeStyle.SWISS_STUDIO) }

@Composable
fun LyricNoterTheme(
    themeStyle: AppThemeStyle = AppThemeStyle.SWISS_STUDIO,
    content: @Composable () -> Unit
) {
    val target = paletteForTheme(themeStyle)
    val animSpec = tween<androidx.compose.ui.graphics.Color>(durationMillis = 360)

    val canvas by animateColorAsState(target.canvas, animSpec, label = "tCanvas")
    val card by animateColorAsState(target.card, animSpec, label = "tCard")
    val softSurface by animateColorAsState(target.softSurface, animSpec, label = "tSoft")
    val warmSand by animateColorAsState(target.warmSand, animSpec, label = "tSand")
    val border by animateColorAsState(target.border, animSpec, label = "tBorder")
    val accentSolid by animateColorAsState(target.accentSolid, animSpec, label = "tAccent")
    val onAccentSolid by animateColorAsState(target.onAccentSolid, animSpec, label = "tOnAccent")
    val inkPrimary by animateColorAsState(target.inkPrimary, animSpec, label = "tInk1")
    val inkSecondary by animateColorAsState(target.inkSecondary, animSpec, label = "tInk2")
    val inkTertiary by animateColorAsState(target.inkTertiary, animSpec, label = "tInk3")
    val highlightDot by animateColorAsState(target.highlightDot, animSpec, label = "tDot")
    val recColor by animateColorAsState(target.recColor, animSpec, label = "tRec")
    val successColor by animateColorAsState(target.successColor, animSpec, label = "tSuccess")
    val cornerDp by animateDpAsState(target.cardCornerDp, tween(300), label = "tCorner")
    val borderDp by animateDpAsState(target.borderWidthDp, tween(300), label = "tBorderW")

    val animatedPalette = StudioPalette(
        style = target.style,
        isDark = target.isDark,
        canvas = canvas,
        card = card,
        softSurface = softSurface,
        warmSand = warmSand,
        border = border,
        accentSolid = accentSolid,
        onAccentSolid = onAccentSolid,
        inkPrimary = inkPrimary,
        inkSecondary = inkSecondary,
        inkTertiary = inkTertiary,
        highlightDot = highlightDot,
        recColor = recColor,
        successColor = successColor,
        cardCornerDp = cornerDp,
        borderWidthDp = borderDp
    )

    val colorScheme = if (target.isDark) {
        darkColorScheme(
            primary = accentSolid,
            onPrimary = onAccentSolid,
            primaryContainer = warmSand,
            onPrimaryContainer = inkPrimary,
            secondary = inkSecondary,
            onSecondary = onAccentSolid,
            background = canvas,
            onBackground = inkPrimary,
            surface = card,
            onSurface = inkPrimary,
            surfaceVariant = softSurface,
            onSurfaceVariant = inkSecondary,
            outline = border,
            error = recColor,
            onError = onAccentSolid
        )
    } else {
        lightColorScheme(
            primary = accentSolid,
            onPrimary = onAccentSolid,
            primaryContainer = warmSand,
            onPrimaryContainer = inkPrimary,
            secondary = inkSecondary,
            onSecondary = onAccentSolid,
            background = canvas,
            onBackground = inkPrimary,
            surface = card,
            onSurface = inkPrimary,
            surfaceVariant = softSurface,
            onSurfaceVariant = inkSecondary,
            outline = border,
            error = recColor,
            onError = onAccentSolid
        )
    }

    CompositionLocalProvider(LocalStudioPalette provides animatedPalette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}
