package com.example.lyricpad.ui.theme

import android.provider.Settings
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext

val LocalStudioPalette = staticCompositionLocalOf { paletteForTheme(AppThemeStyle.NOTHING_DOT) }

@Composable
fun LyricNoterTheme(
    themeStyle: AppThemeStyle = AppThemeStyle.NOTHING_DOT,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val reducedMotion = remember(context) {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) == 0f
        }.getOrDefault(false)
    }

    val target = paletteForTheme(themeStyle)
    val animDuration = if (reducedMotion) 0 else StudioMotion.LAYOUT_MS
    val animSpec = tween<androidx.compose.ui.graphics.Color>(durationMillis = animDuration, easing = StudioMotion.DecelerateCurve)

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
    val glassSurface by animateColorAsState(target.glassSurface, animSpec, label = "tGlass")
    val glassElevated by animateColorAsState(target.glassElevated, animSpec, label = "tGlassEl")
    val specularTop by animateColorAsState(target.specularTop, animSpec, label = "tSpecTop")
    val specularBottom by animateColorAsState(target.specularBottom, animSpec, label = "tSpecBot")
    val hairline by animateColorAsState(target.hairline, animSpec, label = "tHairline")
    val dotMatrix by animateColorAsState(target.dotMatrix, animSpec, label = "tDotMatrix")
    val signalAccent by animateColorAsState(target.signalAccent, animSpec, label = "tSignal")
    val cornerDp by animateDpAsState(target.cardCornerDp, tween(animDuration), label = "tCorner")
    val borderDp by animateDpAsState(target.borderWidthDp, tween(animDuration), label = "tBorderW")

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
        borderWidthDp = borderDp,
        glassSurface = glassSurface,
        glassElevated = glassElevated,
        specularTop = specularTop,
        specularBottom = specularBottom,
        hairline = hairline,
        dotMatrix = dotMatrix,
        signalAccent = signalAccent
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

    CompositionLocalProvider(
        LocalStudioPalette provides animatedPalette,
        LocalReducedMotion provides reducedMotion
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}
