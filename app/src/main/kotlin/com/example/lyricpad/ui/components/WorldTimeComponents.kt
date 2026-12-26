package com.example.lyricpad.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.lyricpad.data.model.Draft
import com.example.lyricpad.ui.theme.LocalStudioPalette
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

fun Modifier.bounceClick(
    enabled: Boolean = true,
    scaleDown: Float = 0.93f,
    onClick: () -> Unit
): Modifier = composed {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val haptic = LocalHapticFeedback.current
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) scaleDown else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "bounceScale"
    )

    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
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

@Composable
fun MicroToastPill(
    message: String?,
    modifier: Modifier = Modifier
) {
    val palette = LocalStudioPalette.current
    AnimatedVisibility(
        visible = !message.isNullOrBlank(),
        enter = slideInVertically(spring(dampingRatio = 0.68f, stiffness = 420f)) { -it } + fadeIn(),
        exit = slideOutVertically(tween(200)) { -it } + fadeOut(),
        modifier = modifier
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = palette.accentSolid,
            shadowElevation = 8.dp
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(palette.highlightDot)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = message.orEmpty(),
                    style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp),
                    color = palette.onAccentSolid
                )
            }
        }
    }
}

@Composable
fun CelebrationRipple(
    triggerKey: Int,
    modifier: Modifier = Modifier
) {
    if (triggerKey <= 0) return
    val palette = LocalStudioPalette.current
    val progress = remember(triggerKey) { Animatable(0f) }
    LaunchedEffect(triggerKey) {
        progress.snapTo(0f)
        progress.animateTo(1f, animationSpec = tween(680, easing = FastOutSlowInEasing))
    }

    if (progress.value < 0.99f) {
        val p = progress.value
        val alpha = (1f - p).coerceIn(0f, 1f)
        Canvas(modifier = modifier.size(120.dp)) {
            val center = Offset(size.width / 2f, size.height / 2f)
            drawCircle(
                color = palette.accentSolid.copy(alpha = alpha * 0.8f),
                radius = 22.dp.toPx() + (38.dp.toPx() * p),
                center = center,
                style = Stroke(width = 2.dp.toPx())
            )
            // 10 radiating geometric particles
            val particleCount = 10
            for (i in 0 until particleCount) {
                val angle = (2.0 * PI * i) / particleCount
                val dist = 24.dp.toPx() + (34.dp.toPx() * p)
                val px = center.x + (cos(angle) * dist).toFloat()
                val py = center.y + (sin(angle) * dist).toFloat()
                drawCircle(
                    color = (if (i % 2 == 0) palette.highlightDot else palette.accentSolid).copy(alpha = alpha),
                    radius = (3.5.dp.toPx() * (1f - p * 0.6f)).coerceAtLeast(1f),
                    center = Offset(px, py)
                )
            }
        }
    }
}

@Composable
fun BreathingStudioAura(
    isActive: Boolean,
    color: Color,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "aura")
    val rotation by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(9000, easing = LinearEasing)),
        label = "auraRot"
    )
    val pulse by infinite.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(tween(1400, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "auraPulse"
    )

    if (isActive) {
        Box(
            modifier = modifier
                .scale(pulse)
                .graphicsLayer { rotationZ = rotation }
                .border(1.2.dp, color.copy(alpha = 0.35f), CircleShape)
        )
    }
}

@Composable
fun OverlappingSquircleStack(
    drafts: List<Draft>,
    onDraftClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalStudioPalette.current
    val items = drafts.take(5)
    if (items.isEmpty()) return

    val shades = listOf(
        palette.accentSolid,
        palette.inkPrimary.copy(alpha = 0.8f),
        palette.inkSecondary,
        palette.inkTertiary,
        palette.warmSand
    )

    Box(modifier = modifier.height(38.dp)) {
        items.forEachIndexed { index, draft ->
            val bg = if (draft.hasAudio) shades[index % shades.size] else palette.softSurface
            val textColor = if (draft.hasAudio) palette.onAccentSolid else palette.inkPrimary
            val initials = draft.displayTitle()
                .trim()
                .take(2)
                .uppercase(Locale.getDefault())
                .ifBlank { "♪" }

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .offset(x = (index * 24).dp)
                    .zIndex((items.size - index).toFloat())
                    .size(36.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(bg)
                    .border(2.dp, palette.canvas, RoundedCornerShape(11.dp))
                    .bounceClick(scaleDown = 0.88f) { onDraftClick(draft.id) }
            ) {
                Text(
                    text = initials,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = textColor
                )
                if (draft.hasAudio) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(4.dp)
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(palette.highlightDot)
                    )
                }
            }
        }
    }
}

@Composable
fun SlidingPillToggle(
    leftLabel: String,
    rightLabel: String,
    isRightSelected: Boolean,
    onSelect: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalStudioPalette.current
    BoxWithConstraints(
        modifier = modifier
            .height(36.dp)
            .width(142.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(palette.card)
            .border(palette.borderWidthDp, palette.border, RoundedCornerShape(18.dp))
            .padding(3.dp)
    ) {
        val halfWidth = maxWidth / 2
        val thumbOffset by animateDpAsState(
            targetValue = if (isRightSelected) halfWidth else 0.dp,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioLowBouncy,
                stiffness = Spring.StiffnessMedium
            ),
            label = "pillOffset"
        )

        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .width(halfWidth)
                .fillMaxHeight()
                .clip(RoundedCornerShape(15.dp))
                .background(palette.accentSolid)
        )

        Row(modifier = Modifier.fillMaxSize()) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { onSelect(false) }
            ) {
                Text(
                    text = leftLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (!isRightSelected) palette.onAccentSolid else palette.inkSecondary
                )
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { onSelect(true) }
            ) {
                Text(
                    text = rightLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isRightSelected) palette.onAccentSolid else palette.inkSecondary
                )
            }
        }
    }
}

data class DockDestination(
    val icon: ImageVector,
    val contentDescription: String
)

@Composable
fun FloatingThreeCircleDock(
    destinations: List<DockDestination>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalStudioPalette.current
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        destinations.forEachIndexed { index, dest ->
            val selected = index == selectedIndex
            val bgColor by animateColorAsState(
                targetValue = if (selected) palette.accentSolid else palette.card,
                animationSpec = tween(220),
                label = "dockBg$index"
            )
            val iconColor by animateColorAsState(
                targetValue = if (selected) palette.onAccentSolid else palette.inkPrimary,
                animationSpec = tween(220),
                label = "dockTint$index"
            )
            val scale by animateFloatAsState(
                targetValue = if (selected) 1.07f else 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium
                ),
                label = "dockScale$index"
            )

            Surface(
                shape = CircleShape,
                color = bgColor,
                border = if (selected) null else BorderStroke(palette.borderWidthDp, palette.border),
                shadowElevation = if (selected) 8.dp else 2.dp,
                modifier = Modifier
                    .size(50.dp)
                    .scale(scale)
                    .bounceClick(scaleDown = 0.87f) { onSelect(index) }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    AnimatedContent(
                        targetState = dest.icon,
                        transitionSpec = {
                            (scaleIn(spring(stiffness = 500f)) + fadeIn())
                                .togetherWith(fadeOut(tween(120)))
                        },
                        label = "dockIcon$index"
                    ) { icon ->
                        Icon(
                            imageVector = icon,
                            contentDescription = dest.contentDescription,
                            tint = iconColor,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun RollingSecondsDrum(
    totalSeconds: Int,
    isLive: Boolean,
    modifier: Modifier = Modifier
) {
    val palette = LocalStudioPalette.current
    val sec = (totalSeconds.coerceAtLeast(0)) % 60
    val prev = if (sec == 0) 59 else sec - 1
    val next = (sec + 1) % 60

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = String.format(Locale.US, "%02d", prev),
            style = MaterialTheme.typography.titleMedium.copy(
                fontSize = 18.sp,
                fontFeatureSettings = "tnum"
            ),
            color = palette.inkTertiary.copy(alpha = 0.45f)
        )
        AnimatedContent(
            targetState = sec,
            transitionSpec = {
                (slideInVertically(tween(180, easing = FastOutSlowInEasing)) { it / 2 } + fadeIn(tween(150)))
                    .togetherWith(
                        slideOutVertically(tween(180, easing = FastOutSlowInEasing)) { -it / 2 } + fadeOut(tween(150))
                    )
            },
            label = "rollingSec"
        ) { value ->
            Text(
                text = String.format(Locale.US, "%02d", value),
                style = MaterialTheme.typography.titleLarge.copy(
                    fontSize = 26.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFeatureSettings = "tnum"
                ),
                color = if (isLive) palette.recColor else palette.inkPrimary
            )
        }
        Text(
            text = String.format(Locale.US, "%02d", next),
            style = MaterialTheme.typography.titleMedium.copy(
                fontSize = 18.sp,
                fontFeatureSettings = "tnum"
            ),
            color = palette.inkTertiary.copy(alpha = 0.3f)
        )
    }
}

@Composable
fun AnimatedNumberText(
    number: Int,
    suffix: String = "",
    style: TextStyle,
    color: Color
) {
    AnimatedContent(
        targetState = number,
        transitionSpec = {
            (slideInVertically(tween(180)) { -it / 2 } + fadeIn())
                .togetherWith(slideOutVertically(tween(180)) { it / 2 } + fadeOut())
        },
        label = "animNum"
    ) { value ->
        Text(
            text = "$value$suffix",
            style = style,
            color = color
        )
    }
}

@Composable
fun AnimatedEqualizerBars(
    isActive: Boolean,
    color: Color,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "eq")
    val bar1 by infinite.animateFloat(
        initialValue = 0.3f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(420), RepeatMode.Reverse),
        label = "eq1"
    )
    val bar2 by infinite.animateFloat(
        initialValue = 0.9f,
        targetValue = 0.25f,
        animationSpec = infiniteRepeatable(tween(340), RepeatMode.Reverse),
        label = "eq2"
    )
    val bar3 by infinite.animateFloat(
        initialValue = 0.4f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(tween(500), RepeatMode.Reverse),
        label = "eq3"
    )

    Row(
        modifier = modifier.height(16.dp),
        horizontalArrangement = Arrangement.spacedBy(2.5.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        listOf(bar1, bar2, bar3).forEach { level ->
            val h: Dp = if (isActive) (4.dp + (12.dp * level)) else 5.dp
            Box(
                modifier = Modifier
                    .width(2.5.dp)
                    .height(h)
                    .clip(RoundedCornerShape(2.dp))
                    .background(color)
            )
        }
    }
}

@Composable
fun PulseRecordOrb(
    isRecording: Boolean,
    modifier: Modifier = Modifier
) {
    val palette = LocalStudioPalette.current
    val infinite = rememberInfiniteTransition(label = "recPulse")
    val ringScale by infinite.animateFloat(
        initialValue = 1f,
        targetValue = 1.6f,
        animationSpec = infiniteRepeatable(tween(820), RepeatMode.Restart),
        label = "ringScale"
    )
    val ringAlpha by infinite.animateFloat(
        initialValue = 0.55f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(tween(820), RepeatMode.Restart),
        label = "ringAlpha"
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.size(18.dp)
    ) {
        if (isRecording) {
            Box(
                modifier = Modifier
                    .size(14.dp)
                    .scale(ringScale)
                    .clip(CircleShape)
                    .background(palette.recColor.copy(alpha = ringAlpha))
            )
        }
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(if (isRecording) palette.recColor else palette.inkPrimary)
        )
    }
}
