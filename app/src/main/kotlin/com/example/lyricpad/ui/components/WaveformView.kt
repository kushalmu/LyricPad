package com.example.lyricpad.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import com.example.lyricpad.ui.theme.LocalStudioPalette

@Composable
fun WaveformScrubber(
    samples: List<Int>,
    progress: Float,
    isRecording: Boolean,
    interactive: Boolean,
    onSeek: (Float) -> Unit,
    modifier: Modifier = Modifier,
    playedColor: Color = LocalStudioPalette.current.accentSolid,
    unplayedColor: Color = LocalStudioPalette.current.border,
    recordingColor: Color = LocalStudioPalette.current.recColor,
    showRulerTicks: Boolean = false
) {
    val bars = if (samples.isNotEmpty()) samples else List(40) { 16 }
    val haptic = LocalHapticFeedback.current
    val palette = LocalStudioPalette.current

    val interactionModifier = if (interactive) {
        Modifier
            .pointerInput(bars.size) {
                detectTapGestures { offset ->
                    val w = size.width.toFloat()
                    if (w > 1f) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSeek((offset.x / w).coerceIn(0f, 1f))
                    }
                }
            }
            .pointerInput(bars.size) {
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    val w = size.width.toFloat()
                    if (w > 1f) {
                        onSeek((change.position.x / w).coerceIn(0f, 1f))
                    }
                }
            }
    } else {
        Modifier
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(if (showRulerTicks) 54.dp else 34.dp)
            .then(interactionModifier)
    ) {
        val totalWidth = size.width
        val totalHeight = size.height
        if (totalWidth <= 4f || totalHeight <= 4f) return@Canvas

        val waveHeight = if (showRulerTicks) totalHeight - 12.dp.toPx() else totalHeight
        val count = bars.size.coerceAtLeast(1)
        val slotWidth = totalWidth / count
        val minBar = 1.5.dp.toPx()
        val maxBar = 4.dp.toPx().coerceAtLeast(minBar)
        val barWidth = (slotWidth * 0.54f).coerceIn(minBar, maxBar)
        val corner = CornerRadius(barWidth / 2f, barWidth / 2f)
        val clampedProgress = progress.coerceIn(0f, 1f)

        bars.forEachIndexed { index, amplitude ->
            val fraction = (index + 0.5f) / count.toFloat()
            val normalizedHeight = (amplitude.coerceIn(8, 100) / 100f)
            val barHeight = (waveHeight * 0.18f) + (waveHeight * 0.74f * normalizedHeight)
            val x = index * slotWidth + (slotWidth - barWidth) / 2f
            val y = (waveHeight - barHeight) / 2f

            val color = when {
                isRecording -> if (index >= count - 5) recordingColor else playedColor.copy(alpha = 0.78f)
                fraction <= clampedProgress -> playedColor
                else -> unplayedColor
            }

            drawRoundRect(
                color = color,
                topLeft = Offset(x, y),
                size = Size(barWidth, barHeight),
                cornerRadius = corner
            )
        }

        if (showRulerTicks) {
            val tickTop = waveHeight + 3.dp.toPx()
            drawLine(
                color = palette.border,
                start = Offset(0f, tickTop),
                end = Offset(totalWidth, tickTop),
                strokeWidth = 0.8.dp.toPx()
            )
            val tickCount = 24
            for (i in 0..tickCount) {
                val tx = (totalWidth * i) / tickCount
                val isMajor = i % 4 == 0
                val tickLen = if (isMajor) 7.dp.toPx() else 3.5.dp.toPx()
                drawLine(
                    color = if (isMajor) playedColor.copy(alpha = 0.55f) else palette.border,
                    start = Offset(tx, tickTop),
                    end = Offset(tx, tickTop + tickLen),
                    strokeWidth = if (isMajor) 1.2.dp.toPx() else 0.8.dp.toPx()
                )
            }
        }

        if (!isRecording && interactive) {
            val margin = 1.dp.toPx()
            val maxX = (totalWidth - margin).coerceAtLeast(margin)
            val playheadX = (totalWidth * clampedProgress).coerceIn(margin, maxX)
            drawLine(
                color = recordingColor,
                start = Offset(playheadX, 0f),
                end = Offset(playheadX, waveHeight),
                strokeWidth = 1.6.dp.toPx()
            )
            drawCircle(
                color = recordingColor,
                radius = 3.dp.toPx(),
                center = Offset(playheadX, 3.dp.toPx())
            )
        } else if (isRecording) {
            drawLine(
                color = palette.border,
                start = Offset(0f, waveHeight),
                end = Offset(totalWidth, waveHeight),
                strokeWidth = 0.6.dp.toPx()
            )
        }
    }
}
