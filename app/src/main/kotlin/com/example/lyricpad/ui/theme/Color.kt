package com.example.lyricpad.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

enum class AppThemeStyle(
    val title: String,
    val subtitle: String,
    val isDark: Boolean
) {
    NOTHING_DOT("Nothing × Glass", "Obsidian, specular glass & signal red", true),
    SWISS_STUDIO("Swiss Glass", "Alabaster, frosted glass & signal red", false),
    IPHONE_GLASS("Apple Liquid", "Translucent slate & crisp azure", false),
    AIRBNB_WARM("Paper & Coral", "Warm stone glass & rausch", false),
    CRED_NOIR("CRED Brutal", "Carbon glass & champagne", true),
    PINTEREST_GALLERY("Gallery Editorial", "Warm ivory glass & crimson", false)
}

data class StudioPalette(
    val style: AppThemeStyle,
    val isDark: Boolean,
    val canvas: Color,
    val card: Color,
    val softSurface: Color,
    val warmSand: Color,
    val border: Color,
    val accentSolid: Color,
    val onAccentSolid: Color,
    val inkPrimary: Color,
    val inkSecondary: Color,
    val inkTertiary: Color,
    val highlightDot: Color,
    val recColor: Color,
    val successColor: Color,
    val cardCornerDp: Dp,
    val borderWidthDp: Dp,
    // Apple Liquid Glass × Nothing OS semantic surface tokens
    val glassSurface: Color = card.copy(alpha = 0.80f),
    val glassElevated: Color = softSurface.copy(alpha = 0.88f),
    val specularTop: Color = Color.White.copy(alpha = if (isDark) 0.16f else 0.72f),
    val specularBottom: Color = Color.White.copy(alpha = if (isDark) 0.03f else 0.18f),
    val hairline: Color = border.copy(alpha = 0.75f),
    val dotMatrix: Color = inkTertiary.copy(alpha = if (isDark) 0.14f else 0.12f),
    val signalAccent: Color = recColor
)

fun paletteForTheme(style: AppThemeStyle): StudioPalette = when (style) {
    AppThemeStyle.NOTHING_DOT -> StudioPalette(
        style = style,
        isDark = true,
        canvas = Color(0xFF09090B),
        card = Color(0xFF141418),
        softSurface = Color(0xFF1C1C22),
        warmSand = Color(0xFF25252D),
        border = Color(0xFF2D2D36),
        accentSolid = Color(0xFFF5F5F7),
        onAccentSolid = Color(0xFF09090B),
        inkPrimary = Color(0xFFF5F5F7),
        inkSecondary = Color(0xFF9A9AA3),
        inkTertiary = Color(0xFF63636D),
        highlightDot = Color(0xFFFF2430),
        recColor = Color(0xFFFF2430),
        successColor = Color(0xFF34D399),
        cardCornerDp = 22.dp,
        borderWidthDp = 0.85.dp,
        glassSurface = Color(0xCC151519),
        glassElevated = Color(0xE01E1E24),
        specularTop = Color(0x2EFFFFFF),
        specularBottom = Color(0x08FFFFFF),
        hairline = Color(0xFF27272F),
        dotMatrix = Color(0x24FFFFFF),
        signalAccent = Color(0xFFFF2430)
    )

    AppThemeStyle.SWISS_STUDIO -> StudioPalette(
        style = style,
        isDark = false,
        canvas = Color(0xFFF2F2F0),
        card = Color(0xFFFFFFFF),
        softSurface = Color(0xFFF7F7F5),
        warmSand = Color(0xFFE7E7E2),
        border = Color(0xFFD9D9D4),
        accentSolid = Color(0xFF0D0D0F),
        onAccentSolid = Color(0xFFFFFFFF),
        inkPrimary = Color(0xFF0E0E10),
        inkSecondary = Color(0xFF686864),
        inkTertiary = Color(0xFF9A9A94),
        highlightDot = Color(0xFFE5242F),
        recColor = Color(0xFFE5242F),
        successColor = Color(0xFF1A965E),
        cardCornerDp = 20.dp,
        borderWidthDp = 0.85.dp,
        glassSurface = Color(0xCCFFFFFF),
        glassElevated = Color(0xE8F9F9F7),
        specularTop = Color(0xD8FFFFFF),
        specularBottom = Color(0x45DCDCD6),
        hairline = Color(0xFFDCDCD6),
        dotMatrix = Color(0x1E101012),
        signalAccent = Color(0xFFE5242F)
    )

    AppThemeStyle.IPHONE_GLASS -> StudioPalette(
        style = style,
        isDark = false,
        canvas = Color(0xFFEEEEF3),
        card = Color(0xFFFFFFFF),
        softSurface = Color(0xFFF8F8FB),
        warmSand = Color(0xFFE2E2E8),
        border = Color(0xFFD4D4DC),
        accentSolid = Color(0xFF007AFF),
        onAccentSolid = Color(0xFFFFFFFF),
        inkPrimary = Color(0xFF161618),
        inkSecondary = Color(0xFF626268),
        inkTertiary = Color(0xFF8E8E95),
        highlightDot = Color(0xFFFF3B30),
        recColor = Color(0xFFFF3B30),
        successColor = Color(0xFF34C759),
        cardCornerDp = 24.dp,
        borderWidthDp = 0.8.dp,
        glassSurface = Color(0xC9FFFFFF),
        glassElevated = Color(0xE6FFFFFF),
        specularTop = Color(0xE6FFFFFF),
        specularBottom = Color(0x50D2D2DA),
        hairline = Color(0xFFD4D4DC),
        dotMatrix = Color(0x1A161618),
        signalAccent = Color(0xFFFF3B30)
    )

    AppThemeStyle.AIRBNB_WARM -> StudioPalette(
        style = style,
        isDark = false,
        canvas = Color(0xFFF8F5F1),
        card = Color(0xFFFFFFFF),
        softSurface = Color(0xFFF6F1EC),
        warmSand = Color(0xFFEBE4DC),
        border = Color(0xFFE2DAD2),
        accentSolid = Color(0xFF191817),
        onAccentSolid = Color(0xFFFFFFFF),
        inkPrimary = Color(0xFF191817),
        inkSecondary = Color(0xFF6F6B66),
        inkTertiary = Color(0xFFA09A93),
        highlightDot = Color(0xFFFF385C),
        recColor = Color(0xFFFF385C),
        successColor = Color(0xFF008A05),
        cardCornerDp = 24.dp,
        borderWidthDp = 0.9.dp,
        glassSurface = Color(0xCCFFFFFF),
        glassElevated = Color(0xE8FBF8F5),
        specularTop = Color(0xDDFFFFFF),
        specularBottom = Color(0x40DED6CE),
        hairline = Color(0xFFE2DAD2),
        dotMatrix = Color(0x18191817),
        signalAccent = Color(0xFFFF385C)
    )

    AppThemeStyle.CRED_NOIR -> StudioPalette(
        style = style,
        isDark = true,
        canvas = Color(0xFF09090D),
        card = Color(0xFF13131A),
        softSurface = Color(0xFF1B1B24),
        warmSand = Color(0xFF242430),
        border = Color(0xFF313140),
        accentSolid = Color(0xFFE2B96F),
        onAccentSolid = Color(0xFF0A0A0E),
        inkPrimary = Color(0xFFF4F1EA),
        inkSecondary = Color(0xFFA3A0AE),
        inkTertiary = Color(0xFF6B6878),
        highlightDot = Color(0xFFFF4D58),
        recColor = Color(0xFFFF4D58),
        successColor = Color(0xFF3CE5A7),
        cardCornerDp = 16.dp,
        borderWidthDp = 1.dp,
        glassSurface = Color(0xCC14141C),
        glassElevated = Color(0xE01D1D28),
        specularTop = Color(0x28F4F1EA),
        specularBottom = Color(0x0AFFFFFF),
        hairline = Color(0xFF2B2B39),
        dotMatrix = Color(0x20F4F1EA),
        signalAccent = Color(0xFFFF4D58)
    )

    AppThemeStyle.PINTEREST_GALLERY -> StudioPalette(
        style = style,
        isDark = false,
        canvas = Color(0xFFF7F3F0),
        card = Color(0xFFFFFFFF),
        softSurface = Color(0xFFF4ECE7),
        warmSand = Color(0xFFE9DFD9),
        border = Color(0xFFE0D5CE),
        accentSolid = Color(0xFF141313),
        onAccentSolid = Color(0xFFFFFFFF),
        inkPrimary = Color(0xFF141313),
        inkSecondary = Color(0xFF6B6460),
        inkTertiary = Color(0xFF9C938E),
        highlightDot = Color(0xFFE60023),
        recColor = Color(0xFFE60023),
        successColor = Color(0xFF1B8A5A),
        cardCornerDp = 24.dp,
        borderWidthDp = 0.85.dp,
        glassSurface = Color(0xCCFFFFFF),
        glassElevated = Color(0xE8FAF6F4),
        specularTop = Color(0xDDFFFFFF),
        specularBottom = Color(0x40DDD2CB),
        hairline = Color(0xFFE0D5CE),
        dotMatrix = Color(0x18141313),
        signalAccent = Color(0xFFE60023)
    )
}
