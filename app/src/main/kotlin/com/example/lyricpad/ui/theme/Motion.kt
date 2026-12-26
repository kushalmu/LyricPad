package com.example.lyricpad.ui.theme

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback

val LocalReducedMotion = staticCompositionLocalOf { false }

/**
 * Centralized GPU-first motion tokens aligned with Apple Liquid Glass × Nothing OS.
 */
object StudioMotion {
    const val MICRO_MS = 150
    const val FAST_MS = 180
    const val LAYOUT_MS = 280
    const val MODAL_MS = 340

    /** Smooth crisp deceleration matching cubic-bezier(0.22, 1, 0.36, 1). */
    val DecelerateCurve = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

    val SnappySpring = spring<Float>(
        dampingRatio = 0.78f,
        stiffness = Spring.StiffnessMedium
    )

    val MorphSpring = spring<Float>(
        dampingRatio = 0.82f,
        stiffness = 460f
    )
}

/**
 * Tactile press micro-interaction driven exclusively by GPU scale + alpha transforms.
 */
fun Modifier.tactilePress(
    enabled: Boolean = true,
    scaleDown: Float = 0.965f,
    onClick: () -> Unit
): Modifier = composed {
    val reducedMotion = LocalReducedMotion.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val haptic = LocalHapticFeedback.current

    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled && !reducedMotion) scaleDown else 1f,
        animationSpec = StudioMotion.SnappySpring,
        label = "tactileScale"
    )
    val pressAlpha by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.88f else 1f,
        animationSpec = tween(StudioMotion.MICRO_MS, easing = StudioMotion.DecelerateCurve),
        label = "tactileAlpha"
    )

    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
            alpha = pressAlpha
        }
        .clickable(
            interactionSource = interactionSource,
            indication = null,
            enabled = enabled
        ) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        }
}

/**
 * Staggered GPU entrance (translationY + alpha) for cards and list rows.
 */
fun Modifier.staggeredEntrance(
    index: Int,
    stepDelayMs: Int = 26
): Modifier = composed {
    val reducedMotion = LocalReducedMotion.current
    if (reducedMotion) return@composed this

    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        val delayMs = (index.coerceAtMost(8) * stepDelayMs).toLong()
        if (delayMs > 0L) kotlinx.coroutines.delay(delayMs)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(
                durationMillis = StudioMotion.LAYOUT_MS,
                easing = StudioMotion.DecelerateCurve
            )
        )
    }

    this.graphicsLayer {
        val p = progress.value
        alpha = p
        translationY = (1f - p) * 18f
    }
}

/**
 * Damped horizontal validation shake using GPU translationX.
 */
fun Modifier.shakeOnTrigger(triggerKey: Int): Modifier = composed {
    val reducedMotion = LocalReducedMotion.current
    val offsetX = remember { Animatable(0f) }
    LaunchedEffect(triggerKey) {
        if (triggerKey <= 0 || reducedMotion) return@LaunchedEffect
        val offsets = listOf(-10f, 9f, -6f, 4f, -2f, 0f)
        offsets.forEach { target ->
            offsetX.animateTo(target, tween(45, easing = FastOutSlowInEasing))
        }
    }
    this.graphicsLayer {
        translationX = offsetX.value
    }
}

/**
 * Lightweight shimmer sweep over skeleton placeholders without per-frame layout passes.
 */
fun Modifier.shimmerSweep(
    baseColor: Color,
    highlightColor: Color
): Modifier = composed {
    val reducedMotion = LocalReducedMotion.current
    if (reducedMotion) {
        return@composed this.drawWithContent {
            drawRect(color = baseColor)
        }
    }
    val infinite = rememberInfiniteTransition(label = "skeletonShimmer")
    val shift by infinite.animateFloat(
        initialValue = -0.4f,
        targetValue = 1.4f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1250, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmerShift"
    )

    this.drawWithContent {
        val w = size.width.coerceAtLeast(1f)
        val startX = w * shift
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(baseColor, highlightColor, baseColor),
                start = Offset(startX - w * 0.35f, 0f),
                end = Offset(startX + w * 0.35f, size.height)
            )
        )
    }
}
