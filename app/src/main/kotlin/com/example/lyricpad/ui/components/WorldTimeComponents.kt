package com.example.lyricpad.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.lyricpad.data.model.Draft
import com.example.lyricpad.ui.theme.LocalReducedMotion
import com.example.lyricpad.ui.theme.LocalStudioPalette
import com.example.lyricpad.ui.theme.MonoMicroLabelStyle
import com.example.lyricpad.ui.theme.StudioMotion
import com.example.lyricpad.ui.theme.tactilePress
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

fun Modifier.bounceClick(
    enabled: Boolean = true,
    scaleDown: Float = 0.96f,
    onClick: () -> Unit
): Modifier = tactilePress(enabled = enabled, scaleDown = scaleDown, onClick = onClick)

@Composable
fun MicroToastPill(
    message: String?,
    modifier: Modifier = Modifier
) {
    AnimatedToastPill(message = message, modifier = modifier)
}

@Composable
fun CelebrationRipple(
    triggerKey: Int,
    modifier: Modifier = Modifier
) {
    if (triggerKey <= 0 || LocalReducedMotion.current) return
    val palette = LocalStudioPalette.current
    val progress = remember(triggerKey) { Animatable(0f) }
    LaunchedEffect(triggerKey) {
        progress.snapTo(0f)
        progress.animateTo(1f, animationSpec = tween(520, easing = StudioMotion.DecelerateCurve))
    }

    if (progress.value < 0.99f) {
        val p = progress.value
        val alpha = (1f - p).coerceIn(0f, 1f)
        Canvas(modifier = modifier.size(116.dp)) {
            val center = Offset(size.width / 2f, size.height / 2f)
            drawCircle(
                color = palette.signalAccent.copy(alpha = alpha * 0.85f),
                radius = 22.dp.toPx() + (34.dp.toPx() * p),
                center = center,
                style = Stroke(width = 1.6.dp.toPx())
            )
            val particleCount = 8
            for (i in 0 until particleCount) {
                val angle = (2.0 * PI * i) / particleCount
                val dist = 24.dp.toPx() + (30.dp.toPx() * p)
                val px = center.x + (cos(angle) * dist).toFloat()
                val py = center.y + (sin(angle) * dist).toFloat()
                drawCircle(
                    color = (if (i % 2 == 0) palette.signalAccent else palette.inkPrimary).copy(alpha = alpha),
                    radius = (3.dp.toPx() * (1f - p * 0.6f)).coerceAtLeast(1f),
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
    if (!isActive || LocalReducedMotion.current) return
    val infinite = rememberInfiniteTransition(label = "aura")
    val rotation by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(8000, easing = LinearEasing)),
        label = "auraRot"
    )
    val pulse by infinite.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(tween(1200, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "auraPulse"
    )

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = pulse
                scaleY = pulse
                rotationZ = rotation
            }
            .border(1.dp, color.copy(alpha = 0.42f), CircleShape)
    )
}

@Composable
fun OverlappingSquircleStack(
    drafts: List<Draft>,
    onDraftClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalStudioPalette.current
    val items = drafts.take(4)
    if (items.isEmpty()) return

    Box(modifier = modifier.height(36.dp)) {
        items.forEachIndexed { index, draft ->
            val bg = if (draft.hasAudio) palette.glassElevated else palette.glassSurface
            val initials = draft.displayTitle()
                .trim()
                .take(2)
                .uppercase(Locale.getDefault())
                .ifBlank { "♪" }

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .offset(x = (index * 23).dp)
                    .zIndex((items.size - index).toFloat())
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(bg)
                    .border(1.dp, palette.specularTop, RoundedCornerShape(10.dp))
                    .tactilePress(scaleDown = 0.92f) { onDraftClick(draft.id) }
            ) {
                Text(
                    text = initials,
                    style = MonoMicroLabelStyle.copy(
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = palette.inkPrimary
                )
                if (draft.hasAudio) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(3.dp)
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(palette.signalAccent)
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
    GlassTabMorphBar(
        labels = listOf(leftLabel, rightLabel),
        selectedIndex = if (isRightSelected) 1 else 0,
        onSelect = { onSelect(it == 1) },
        modifier = modifier.width(156.dp)
    )
}

data class DockDestination(
    val icon: ImageVector,
    val contentDescription: String
)

/**
 * Apple Liquid Glass translucent pill dock housing crisp Nothing-style circular triggers.
 */
@Composable
fun FloatingThreeCircleDock(
    destinations: List<DockDestination>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalStudioPalette.current
    val reducedMotion = LocalReducedMotion.current

    LiquidGlassSurface(
        cornerRadius = 30.dp,
        elevated = true,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            destinations.forEachIndexed { index, dest ->
                val selected = index == selectedIndex
                val bgColor by animateColorAsState(
                    targetValue = if (selected) palette.accentSolid else Color.Transparent,
                    animationSpec = tween(StudioMotion.MICRO_MS, easing = StudioMotion.DecelerateCurve),
                    label = "dockBg$index"
                )
                val iconColor by animateColorAsState(
                    targetValue = if (selected) palette.onAccentSolid else palette.inkSecondary,
                    animationSpec = tween(StudioMotion.MICRO_MS),
                    label = "dockTint$index"
                )
                val scale by animateFloatAsState(
                    targetValue = if (selected && !reducedMotion) 1.04f else 1f,
                    animationSpec = StudioMotion.MorphSpring,
                    label = "dockScale$index"
                )

                Surface(
                    shape = CircleShape,
                    color = bgColor,
                    border = if (selected) BorderStroke(0.75.dp, palette.specularTop.copy(alpha = 0.4f)) else null,
                    modifier = Modifier
                        .size(44.dp)
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                        }
                        .tactilePress(scaleDown = 0.90f) { onSelect(index) }
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                        AnimatedContent(
                            targetState = dest.icon,
                            transitionSpec = {
                                (scaleIn(spring(stiffness = 480f)) + fadeIn(tween(120)))
                                    .togetherWith(fadeOut(tween(100)))
                            },
                            label = "dockIcon$index"
                        ) { icon ->
                            Icon(
                                imageVector = icon,
                                contentDescription = dest.contentDescription,
                                tint = iconColor,
                                modifier = Modifier.size(20.dp)
                            )
                        }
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
                fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                fontSize = 15.sp,
                fontFeatureSettings = "tnum"
            ),
            color = palette.inkTertiary.copy(alpha = 0.45f)
        )
        AnimatedContent(
            targetState = sec,
            transitionSpec = {
                (slideInVertically(tween(StudioMotion.FAST_MS, easing = StudioMotion.DecelerateCurve)) { it / 2 } + fadeIn(tween(140)))
                    .togetherWith(
                        slideOutVertically(tween(StudioMotion.FAST_MS, easing = StudioMotion.DecelerateCurve)) { -it / 2 } + fadeOut(tween(140))
                    )
            },
            label = "rollingSec"
        ) { value ->
            Text(
                text = String.format(Locale.US, "%02d", value),
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFeatureSettings = "tnum"
                ),
                color = if (isLive) palette.signalAccent else palette.inkPrimary
            )
        }
        Text(
            text = String.format(Locale.US, "%02d", next),
            style = MaterialTheme.typography.titleMedium.copy(
                fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                fontSize = 15.sp,
                fontFeatureSettings = "tnum"
            ),
            color = palette.inkTertiary.copy(alpha = 0.35f)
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
    val reducedMotion = LocalReducedMotion.current
    if (reducedMotion) {
        Text(text = "$number$suffix", style = style, color = color)
        return
    }
    AnimatedContent(
        targetState = number,
        transitionSpec = {
            (slideInVertically(tween(StudioMotion.FAST_MS, easing = StudioMotion.DecelerateCurve)) { -it / 2 } + fadeIn(tween(140)))
                .togetherWith(slideOutVertically(tween(StudioMotion.FAST_MS)) { it / 2 } + fadeOut(tween(120)))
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

/**
 * 60fps GPU-scaled equalizer bars using scaleY + bottom TransformOrigin (zero layout height passes).
 */
@Composable
fun AnimatedEqualizerBars(
    isActive: Boolean,
    color: Color,
    modifier: Modifier = Modifier
) {
    val reducedMotion = LocalReducedMotion.current
    val infinite = rememberInfiniteTransition(label = "eq")
    val bar1 by infinite.animateFloat(
        initialValue = 0.30f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(400), RepeatMode.Reverse),
        label = "eq1"
    )
    val bar2 by infinite.animateFloat(
        initialValue = 0.90f,
        targetValue = 0.25f,
        animationSpec = infiniteRepeatable(tween(320), RepeatMode.Reverse),
        label = "eq2"
    )
    val bar3 by infinite.animateFloat(
        initialValue = 0.40f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(tween(470), RepeatMode.Reverse),
        label = "eq3"
    )

    Row(
        modifier = modifier.height(16.dp),
        horizontalArrangement = Arrangement.spacedBy(2.5.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        listOf(bar1, bar2, bar3).forEachIndexed { idx, level ->
            val scale = when {
                !isActive -> 0.32f
                reducedMotion -> if (idx == 1) 0.85f else 0.55f
                else -> level
            }
            Box(
                modifier = Modifier
                    .width(2.5.dp)
                    .height(16.dp)
                    .graphicsLayer {
                        scaleY = scale
                        transformOrigin = TransformOrigin(0.5f, 1f)
                    }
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
    HardwareStatusLed(
        color = if (isRecording) palette.signalAccent else palette.inkPrimary,
        isPulsing = isRecording,
        modifier = modifier,
        sizeDp = 9.dp
    )
}
