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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.example.lyricpad.ui.theme.HairlineBorder
import com.example.lyricpad.ui.theme.Obsidian
import com.example.lyricpad.ui.theme.RecordingCoral

@Composable
fun WaveformScrubber(
    samples: List<Int>,
    progress: Float,
    isRecording: Boolean,
    interactive: Boolean,
    onSeek: (Float) -> Unit,
    modifier: Modifier = Modifier,
    playedColor: Color = Obsidian,
    unplayedColor: Color = Color(0xFFD0CEC6),
    recordingColor: Color = RecordingCoral
) {
    val bars = if (samples.isNotEmpty()) samples else List(40) { 16 }

    val interactionModifier = if (interactive) {
        Modifier
            .pointerInput(bars.size) {
                detectTapGestures { offset ->
                    val fraction = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                    onSeek(fraction)
                }
            }
            .pointerInput(bars.size) {
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    val fraction = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                    onSeek(fraction)
                }
            }
    } else {
        Modifier
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(32.dp)
            .then(interactionModifier)
    ) {
        val count = bars.size.coerceAtLeast(1)
        val totalWidth = size.width
        val height = size.height
        val slotWidth = totalWidth / count
        val barWidth = (slotWidth * 0.56f).coerceIn(2.dp.toPx(), 5.dp.toPx())
        val corner = CornerRadius(barWidth / 2f, barWidth / 2f)
        val clampedProgress = progress.coerceIn(0f, 1f)

        bars.forEachIndexed { index, amplitude ->
            val fraction = (index + 0.5f) / count.toFloat()
            val normalizedHeight = (amplitude.coerceIn(8, 100) / 100f)
            val barHeight = (height * 0.22f) + (height * 0.72f * normalizedHeight)
            val x = index * slotWidth + (slotWidth - barWidth) / 2f
            val y = (height - barHeight) / 2f

            val color = when {
                isRecording -> if (index >= count - 6) recordingColor else playedColor.copy(alpha = 0.75f)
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

        if (!isRecording && interactive) {
            val playheadX = (totalWidth * clampedProgress).coerceIn(1.dp.toPx(), totalWidth - 1.dp.toPx())
            drawLine(
                color = playedColor,
                start = Offset(playheadX, 0f),
                end = Offset(playheadX, height),
                strokeWidth = 1.5.dp.toPx()
            )
        } else if (isRecording) {
            drawLine(
                color = HairlineBorder,
                start = Offset(0f, height),
                end = Offset(totalWidth, height),
                strokeWidth = 0.5.dp.toPx()
            )
        }
    }
}
