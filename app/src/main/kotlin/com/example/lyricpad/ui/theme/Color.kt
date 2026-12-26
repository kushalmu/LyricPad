package com.example.lyricpad.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

enum class AppThemeStyle(
    val title: String,
    val subtitle: String,
    val isDark: Boolean
) {
    SWISS_STUDIO("Swiss Studio", "Minimal grey & jet black", false),
    IPHONE_GLASS("iPhone Frosted", "Clean iOS squircles & blue", false),
    NOTHING_DOT("Nothing OS", "Matte obsidian & dot red", true),
    AIRBNB_WARM("Airbnb Belo", "Warm paper & rausch coral", false),
    CRED_NOIR("CRED Noir", "Brutalist slate & gold", true),
    PINTEREST_GALLERY("Pinterest Board", "Gallery ivory & crimson", false)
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
    val borderWidthDp: Dp
)

fun paletteForTheme(style: AppThemeStyle): StudioPalette = when (style) {
    AppThemeStyle.SWISS_STUDIO -> StudioPalette(
        style = style,
        isDark = false,
        canvas = Color(0xFFF2F2F0),
        card = Color(0xFFFFFFFF),
        softSurface = Color(0xFFF7F7F5),
        warmSand = Color(0xFFE8E8E4),
        border = Color(0xFFDCDCD8),
        accentSolid = Color(0xFF0A0A0A),
        onAccentSolid = Color(0xFFFFFFFF),
        inkPrimary = Color(0xFF101010),
        inkSecondary = Color(0xFF70706B),
        inkTertiary = Color(0xFFA0A09A),
        highlightDot = Color(0xFFF2B705),
        recColor = Color(0xFFE5484D),
        successColor = Color(0xFF1E9E63),
        cardCornerDp = 18.dp,
        borderWidthDp = 1.dp
    )

    AppThemeStyle.IPHONE_GLASS -> StudioPalette(
        style = style,
        isDark = false,
        canvas = Color(0xFFF2F2F7),
        card = Color(0xFFFFFFFF),
        softSurface = Color(0xFFFBFBFD),
        warmSand = Color(0xFFE5E5EA),
        border = Color(0xFFDADADE),
        accentSolid = Color(0xFF007AFF),
        onAccentSolid = Color(0xFFFFFFFF),
        inkPrimary = Color(0xFF1C1C1E),
        inkSecondary = Color(0xFF636366),
        inkTertiary = Color(0xFF8E8E93),
        highlightDot = Color(0xFFFF9F0A),
        recColor = Color(0xFFFF3B30),
        successColor = Color(0xFF34C759),
        cardCornerDp = 22.dp,
        borderWidthDp = 0.8.dp
    )

    AppThemeStyle.NOTHING_DOT -> StudioPalette(
        style = style,
        isDark = true,
        canvas = Color(0xFF0B0B0C),
        card = Color(0xFF161618),
        softSurface = Color(0xFF1E1E21),
        warmSand = Color(0xFF28282C),
        border = Color(0xFF303036),
        accentSolid = Color(0xFFD71921),
        onAccentSolid = Color(0xFFFFFFFF),
        inkPrimary = Color(0xFFF5F5F7),
        inkSecondary = Color(0xFFA0A0A8),
        inkTertiary = Color(0xFF686870),
        highlightDot = Color(0xFFD71921),
        recColor = Color(0xFFFF2A32),
        successColor = Color(0xFF4ADE80),
        cardCornerDp = 20.dp,
        borderWidthDp = 1.dp
    )

    AppThemeStyle.AIRBNB_WARM -> StudioPalette(
        style = style,
        isDark = false,
        canvas = Color(0xFFFDFBF9),
        card = Color(0xFFFFFFFF),
        softSurface = Color(0xFFF8F4F0),
        warmSand = Color(0xFFEEE8E2),
        border = Color(0xFFE6DFD7),
        accentSolid = Color(0xFFFF385C),
        onAccentSolid = Color(0xFFFFFFFF),
        inkPrimary = Color(0xFF222222),
        inkSecondary = Color(0xFF717171),
        inkTertiary = Color(0xFFA39E99),
        highlightDot = Color(0xFFFFB400),
        recColor = Color(0xFFE00B41),
        successColor = Color(0xFF008A05),
        cardCornerDp = 24.dp,
        borderWidthDp = 1.dp
    )

    AppThemeStyle.CRED_NOIR -> StudioPalette(
        style = style,
        isDark = true,
        canvas = Color(0xFF0A0A0E),
        card = Color(0xFF14141B),
        softSurface = Color(0xFF1C1C26),
        warmSand = Color(0xFF262633),
        border = Color(0xFF333345),
        accentSolid = Color(0xFFE2B96F),
        onAccentSolid = Color(0xFF0B0B0F),
        inkPrimary = Color(0xFFF4F1EA),
        inkSecondary = Color(0xFFA7A3B2),
        inkTertiary = Color(0xFF6E6B7B),
        highlightDot = Color(0xFFE2B96F),
        recColor = Color(0xFFFF5A5F),
        successColor = Color(0xFF3CE5A7),
        cardCornerDp = 12.dp,
        borderWidthDp = 1.4.dp
    )

    AppThemeStyle.PINTEREST_GALLERY -> StudioPalette(
        style = style,
        isDark = false,
        canvas = Color(0xFFFAF6F4),
        card = Color(0xFFFFFFFF),
        softSurface = Color(0xFFF5EFEA),
        warmSand = Color(0xFFEBE2DC),
        border = Color(0xFFE2D8D2),
        accentSolid = Color(0xFFE60023),
        onAccentSolid = Color(0xFFFFFFFF),
        inkPrimary = Color(0xFF111111),
        inkSecondary = Color(0xFF6A6462),
        inkTertiary = Color(0xFF9C9490),
        highlightDot = Color(0xFFE60023),
        recColor = Color(0xFFCC001F),
        successColor = Color(0xFF1B8A5A),
        cardCornerDp = 24.dp,
        borderWidthDp = 1.dp
    )
}

// Legacy top-level defaults retained for preview/convenience
val PaperCanvas = Color(0xFFF2F2F0)
val CardWhite = Color(0xFFFFFFFF)
val SoftSurface = Color(0xFFF7F7F5)
val WarmSand = Color(0xFFE8E8E4)
val HairlineBorder = Color(0xFFDCDCD8)
val Obsidian = Color(0xFF0A0A0A)
val InkPrimary = Color(0xFF101010)
val InkSecondary = Color(0xFF70706B)
val InkTertiary = Color(0xFFA0A09A)
val AmberDot = Color(0xFFF2B705)
val RecordingCoral = Color(0xFFE5484D)
val SuccessGreen = Color(0xFF1E9E63)
