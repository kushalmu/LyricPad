package com.example.lyricpad.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import com.example.lyricpad.ui.theme.LocalStudioPalette

/**
 * Minimal geometric emblem for LyricNoter:
 * three harmonic lyric/wave pillars paired with an active studio note-dot column.
 * Coordinates map to the same 42x38 normalized emblem inside the app launcher icon.
 */
@Composable
fun LyricNoterMark(
    modifier: Modifier = Modifier,
    inkColor: Color = LocalStudioPalette.current.inkPrimary,
    dotColor: Color = LocalStudioPalette.current.highlightDot,
    revealProgress: Float = 1f
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val unitX = w / 42f
        val unitY = h / 38f
        val barWidth = 6f * unitX
        val radius = CornerRadius(barWidth / 2f, barWidth / 2f)

        fun drawBar(colX: Float, top: Float, bottom: Float, delayOffset: Float) {
            val factor = ((revealProgress * 1.45f) - delayOffset).coerceIn(0.18f, 1f)
            val fullHeight = (bottom - top) * unitY
            val currentHeight = fullHeight * factor
            val yTop = (bottom * unitY) - currentHeight
            drawRoundRect(
                color = inkColor,
                topLeft = Offset(colX * unitX, yTop),
                size = Size(barWidth, currentHeight),
                cornerRadius = radius
            )
        }

        // Pillar 1 (tall spine): x=0..6, y=0..38
        drawBar(colX = 0f, top = 0f, bottom = 38f, delayOffset = 0.00f)
        // Pillar 2 (grounded): x=12..18, y=8..38
        drawBar(colX = 12f, top = 8f, bottom = 38f, delayOffset = 0.08f)
        // Pillar 3 (floating wave): x=24..30, y=3..33
        drawBar(colX = 24f, top = 3f, bottom = 33f, delayOffset = 0.16f)
        // Pillar 4 stem: x=36..42, y=14..32
        drawBar(colX = 36f, top = 14f, bottom = 32f, delayOffset = 0.24f)

        // Studio note-dot above Pillar 4: center (39, 4.2), radius 4.1
        val dotScale = ((revealProgress - 0.15f) / 0.85f).coerceIn(0f, 1f)
        if (dotScale > 0.02f) {
            drawCircle(
                color = dotColor,
                radius = 4.1f * unitX * dotScale,
                center = Offset(39f * unitX, 4.2f * unitY)
            )
        }
    }
}
