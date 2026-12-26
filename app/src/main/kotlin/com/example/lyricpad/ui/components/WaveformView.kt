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
    showRulerTicks: Boolean = false,
    markerFractions: List<Float> = emptyList(),
    trimRange: ClosedFloatingPointRange<Float>? = null,
    onTrimRangeChange: ((Float, Float) -> Unit)? = null
) {
    val bars = if (samples.isNotEmpty()) samples else List(40) { 16 }
    val haptic = LocalHapticFeedback.current
    val palette = LocalStudioPalette.current

    val interactionModifier = if (interactive) {
        Modifier
            .pointerInput(bars.size, trimRange) {
                detectTapGestures { offset ->
                    val w = size.width.toFloat()
                    if (w > 1f) {
                        val frac = (offset.x / w).coerceIn(0f, 1f)
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSeek(frac)
                    }
                }
            }
            .pointerInput(bars.size, trimRange, onTrimRangeChange) {
                var draggingHandle = 0 // 0 = scrub, 1 = start handle, 2 = end handle
                detectHorizontalDragGestures(
                    onDragStart = { startOffset ->
                        val w = size.width.toFloat().coerceAtLeast(1f)
                        val frac = (startOffset.x / w).coerceIn(0f, 1f)
                        draggingHandle = if (trimRange != null && onTrimRangeChange != null) {
                            val dStart = kotlin.math.abs(frac - trimRange.start)
                            val dEnd = kotlin.math.abs(frac - trimRange.endInclusive)
                            when {
                                dStart < 0.08f && dStart <= dEnd -> 1
                                dEnd < 0.08f -> 2
                                else -> 0
                            }
                        } else {
                            0
                        }
                    },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        val w = size.width.toFloat()
                        if (w <= 1f) return@detectHorizontalDragGestures
                        val frac = (change.position.x / w).coerceIn(0f, 1f)
                        when (draggingHandle) {
                            1 -> if (trimRange != null && onTrimRangeChange != null) {
                                val nextStart = frac.coerceIn(0f, (trimRange.endInclusive - 0.06f).coerceAtLeast(0f))
                                onTrimRangeChange(nextStart, trimRange.endInclusive)
                            }
                            2 -> if (trimRange != null && onTrimRangeChange != null) {
                                val nextEnd = frac.coerceIn((trimRange.start + 0.06f).coerceAtMost(1f), 1f)
                                onTrimRangeChange(trimRange.start, nextEnd)
                            }
                            else -> onSeek(frac)
                        }
                    }
                )
            }
    } else {
        Modifier
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(if (showRulerTicks) 62.dp else 34.dp)
            .then(interactionModifier)
    ) {
        val totalWidth = size.width
        val totalHeight = size.height
        if (totalWidth <= 4f || totalHeight <= 4f) return@Canvas

        val waveHeight = if (showRulerTicks) totalHeight - 14.dp.toPx() else totalHeight
        val count = bars.size.coerceAtLeast(1)
        val slotWidth = totalWidth / count
        val minBar = 1.5.dp.toPx()
        val maxBar = 4.dp.toPx().coerceAtLeast(minBar)
        val barWidth = (slotWidth * 0.54f).coerceIn(minBar, maxBar)
        val corner = CornerRadius(barWidth / 2f, barWidth / 2f)
        val clampedProgress = progress.coerceIn(0f, 1f)

        // Optional Trim Selection highlight box
        if (trimRange != null && !isRecording) {
            val sx = (totalWidth * trimRange.start.coerceIn(0f, 1f))
            val ex = (totalWidth * trimRange.endInclusive.coerceIn(0f, 1f))
            if (ex > sx) {
                drawRoundRect(
                    color = playedColor.copy(alpha = 0.09f),
                    topLeft = Offset(sx, 0f),
                    size = Size(ex - sx, waveHeight),
                    cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                )
            }
        }

        bars.forEachIndexed { index, amplitude ->
            val fraction = (index + 0.5f) / count.toFloat()
            val normalizedHeight = (amplitude.coerceIn(8, 100) / 100f)
            val barHeight = (waveHeight * 0.18f) + (waveHeight * 0.74f * normalizedHeight)
            val x = index * slotWidth + (slotWidth - barWidth) / 2f
            val y = (waveHeight - barHeight) / 2f

            val inTrim = trimRange == null || (fraction in trimRange)
            val color = when {
                isRecording -> if (index >= count - 5) recordingColor else playedColor.copy(alpha = 0.78f)
                !inTrim -> unplayedColor.copy(alpha = 0.35f)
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
            val tickTop = waveHeight + 4.dp.toPx()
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

            // Render user-pinned Waveform Markers along the ruler
            markerFractions.forEach { mf ->
                val mx = (totalWidth * mf.coerceIn(0f, 1f))
                drawCircle(
                    color = palette.highlightDot,
                    radius = 4.dp.toPx(),
                    center = Offset(mx, tickTop + 1.dp.toPx())
                )
            }
        }

        // Trim Handles
        if (trimRange != null && !isRecording) {
            val margin = 2.dp.toPx()
            val maxX = (totalWidth - margin).coerceAtLeast(margin)
            val startX = (totalWidth * trimRange.start).coerceIn(margin, maxX)
            val endX = (totalWidth * trimRange.endInclusive).coerceIn(margin, maxX)

            listOf(startX, endX).forEach { hx ->
                drawLine(
                    color = playedColor,
                    start = Offset(hx, 0f),
                    end = Offset(hx, waveHeight),
                    strokeWidth = 2.2.dp.toPx()
                )
                drawCircle(
                    color = playedColor,
                    radius = 5.dp.toPx(),
                    center = Offset(hx, waveHeight / 2f)
                )
                drawCircle(
                    color = palette.onAccentSolid,
                    radius = 2.dp.toPx(),
                    center = Offset(hx, waveHeight / 2f)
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
