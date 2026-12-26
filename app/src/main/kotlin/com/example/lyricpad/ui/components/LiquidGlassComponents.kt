package com.example.lyricpad.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.lyricpad.ui.theme.LocalReducedMotion
import com.example.lyricpad.ui.theme.LocalStudioPalette
import com.example.lyricpad.ui.theme.MonoMicroLabelStyle
import com.example.lyricpad.ui.theme.StudioMotion
import com.example.lyricpad.ui.theme.shimmerSweep
import com.example.lyricpad.ui.theme.staggeredEntrance
import com.example.lyricpad.ui.theme.tactilePress
import kotlinx.coroutines.delay

/**
 * Subtle hardware dot-matrix grid with top radial ambient refraction.
 */
@Composable
fun DotMatrixBackdrop(
    modifier: Modifier = Modifier
) {
    val palette = LocalStudioPalette.current
    Canvas(modifier = modifier.fillMaxSize()) {
        drawRect(color = palette.canvas)

        // Subtle refractive top-edge wash
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(
                    palette.specularTop.copy(alpha = if (palette.isDark) 0.08f else 0.36f),
                    Color.Transparent
                ),
                center = Offset(size.width * 0.5f, 0f),
                radius = size.width * 0.95f
            )
        )

        val spacingPx = 18.dp.toPx()
        val dotRadius = 0.85.dp.toPx()
        val dotColor = palette.dotMatrix
        var y = spacingPx * 0.5f
        while (y < size.height) {
            var x = spacingPx * 0.5f
            while (x < size.width) {
                drawCircle(
                    color = dotColor,
                    radius = dotRadius,
                    center = Offset(x, y)
                )
                x += spacingPx
            }
            y += spacingPx
        }
    }
}

/**
 * Apple Liquid Glass translucent surface with 1px vertical specular top-edge border catch.
 */
@Composable
fun LiquidGlassSurface(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = LocalStudioPalette.current.cardCornerDp,
    elevated: Boolean = false,
    activeHighlight: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val palette = LocalStudioPalette.current
    val shape = RoundedCornerShape(cornerRadius)

    val fillTarget = when {
        activeHighlight -> palette.accentSolid
        elevated -> palette.glassElevated
        else -> palette.glassSurface
    }
    val fillColor by animateColorAsState(
        targetValue = fillTarget,
        animationSpec = tween(StudioMotion.FAST_MS, easing = StudioMotion.DecelerateCurve),
        label = "glassFill"
    )
    val topSpecColor by animateColorAsState(
        targetValue = if (activeHighlight) palette.specularTop.copy(alpha = 0.45f) else palette.specularTop,
        animationSpec = tween(StudioMotion.FAST_MS),
        label = "glassSpecTop"
    )
    val botSpecColor by animateColorAsState(
        targetValue = if (activeHighlight) Color.Transparent else palette.specularBottom,
        animationSpec = tween(StudioMotion.FAST_MS),
        label = "glassSpecBot"
    )

    val interactiveModifier = if (onClick != null) {
        modifier.tactilePress(onClick = onClick)
    } else {
        modifier
    }

    Box(
        modifier = interactiveModifier
            .clip(shape)
            .background(fillColor)
            .border(
                border = BorderStroke(
                    width = palette.borderWidthDp,
                    brush = Brush.verticalGradient(
                        colors = listOf(topSpecColor, botSpecColor)
                    )
                ),
                shape = shape
            )
            .drawBehind {
                // Inner 1px specular sheen along top edge for glass depth
                if (!activeHighlight) {
                    drawLine(
                        color = topSpecColor.copy(alpha = if (palette.isDark) 0.25f else 0.7f),
                        start = Offset(cornerRadius.toPx() * 0.45f, 1f),
                        end = Offset(size.width - cornerRadius.toPx() * 0.45f, 1f),
                        strokeWidth = 1f
                    )
                }
            },
        content = content
    )
}

/**
 * 60fps GPU-translated sliding Liquid Glass pill tab selector.
 */
@Composable
fun GlassTabMorphBar(
    labels: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalStudioPalette.current
    val reducedMotion = LocalReducedMotion.current
    val density = LocalDensity.current

    LiquidGlassSurface(
        cornerRadius = 20.dp,
        elevated = true,
        modifier = modifier
            .fillMaxWidth()
            .height(40.dp)
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(3.dp)
        ) {
            val count = labels.size.coerceAtLeast(1)
            val segWidthDp = maxWidth / count
            val segWidthPx = with(density) { segWidthDp.toPx() }

            val targetX = segWidthPx * selectedIndex
            val animatedX by animateFloatAsState(
                targetValue = targetX,
                animationSpec = if (reducedMotion) {
                    tween(0)
                } else {
                    StudioMotion.MorphSpring
                },
                label = "glassTabMorphX"
            )

            Box(
                modifier = Modifier
                    .graphicsLayer { translationX = animatedX }
                    .width(segWidthDp)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(17.dp))
                    .background(palette.accentSolid)
                    .border(
                        0.75.dp,
                        palette.specularTop.copy(alpha = 0.35f),
                        RoundedCornerShape(17.dp)
                    )
            )

            Row(modifier = Modifier.fillMaxSize()) {
                labels.forEachIndexed { index, label ->
                    val selected = index == selectedIndex
                    val textColor by animateColorAsState(
                        targetValue = if (selected) palette.onAccentSolid else palette.inkSecondary,
                        animationSpec = tween(StudioMotion.MICRO_MS),
                        label = "tabInk$index"
                    )
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) { onSelect(index) }
                    ) {
                        Text(
                            text = label.uppercase(),
                            style = MonoMicroLabelStyle.copy(
                                fontSize = 11.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                letterSpacing = 0.9.sp
                            ),
                            color = textColor
                        )
                    }
                }
            }
        }
    }
}

/**
 * Hardware status LED with optional GPU pulse ring.
 */
@Composable
fun HardwareStatusLed(
    color: Color,
    isPulsing: Boolean,
    modifier: Modifier = Modifier,
    sizeDp: Dp = 7.dp
) {
    val reducedMotion = LocalReducedMotion.current
    val activePulse = isPulsing && !reducedMotion
    val infinite = rememberInfiniteTransition(label = "ledPulse")
    val ringScale by infinite.animateFloat(
        initialValue = 1f,
        targetValue = 2.0f,
        animationSpec = infiniteRepeatable(tween(900, easing = FastOutSlowInEasing), RepeatMode.Restart),
        label = "ledRingS"
    )
    val ringAlpha by infinite.animateFloat(
        initialValue = 0.55f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(tween(900, easing = FastOutSlowInEasing), RepeatMode.Restart),
        label = "ledRingA"
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.size(sizeDp * 2.2f)
    ) {
        if (activePulse) {
            Box(
                modifier = Modifier
                    .size(sizeDp)
                    .graphicsLayer {
                        scaleX = ringScale
                        scaleY = ringScale
                        alpha = ringAlpha
                    }
                    .clip(CircleShape)
                    .background(color)
            )
        }
        Box(
            modifier = Modifier
                .size(sizeDp)
                .clip(CircleShape)
                .background(color)
        )
    }
}

/**
 * Hardware-inspired tactile switch using GPU translationX for its thumb.
 */
@Composable
fun HardwareToggleSwitch(
    checked: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalStudioPalette.current
    val reducedMotion = LocalReducedMotion.current
    val density = LocalDensity.current

    val trackColor by animateColorAsState(
        targetValue = if (checked) palette.signalAccent.copy(alpha = 0.22f) else palette.softSurface,
        animationSpec = tween(StudioMotion.MICRO_MS),
        label = "hwSwitchTrack"
    )
    val borderColor by animateColorAsState(
        targetValue = if (checked) palette.signalAccent else palette.border,
        animationSpec = tween(StudioMotion.MICRO_MS),
        label = "hwSwitchBorder"
    )
    val thumbColor by animateColorAsState(
        targetValue = if (checked) palette.signalAccent else palette.inkSecondary,
        animationSpec = tween(StudioMotion.MICRO_MS),
        label = "hwSwitchThumb"
    )
    val travelPx = with(density) { 18.dp.toPx() }
    val thumbX by animateFloatAsState(
        targetValue = if (checked) travelPx else 0f,
        animationSpec = if (reducedMotion) tween(0) else StudioMotion.MorphSpring,
        label = "hwSwitchX"
    )

    Box(
        modifier = modifier
            .width(44.dp)
            .height(26.dp)
            .clip(RoundedCornerShape(13.dp))
            .background(trackColor)
            .border(1.dp, borderColor, RoundedCornerShape(13.dp))
            .tactilePress(scaleDown = 0.94f, onClick = onToggle)
            .padding(3.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .graphicsLayer { translationX = thumbX }
                .size(18.dp)
                .clip(CircleShape)
                .background(thumbColor)
        )
    }
}

/**
 * Liquid Glass toast notification with GPU slide-in and countdown progress bar.
 */
@Composable
fun AnimatedToastPill(
    message: String?,
    modifier: Modifier = Modifier
) {
    val palette = LocalStudioPalette.current
    val reducedMotion = LocalReducedMotion.current
    val progress = remember(message) { Animatable(1f) }

    LaunchedEffect(message) {
        if (!message.isNullOrBlank() && !reducedMotion) {
            progress.snapTo(1f)
            progress.animateTo(0f, tween(durationMillis = 1650, easing = LinearEasing))
        }
    }

    AnimatedVisibility(
        visible = !message.isNullOrBlank(),
        enter = slideInVertically(tween(StudioMotion.FAST_MS, easing = StudioMotion.DecelerateCurve)) { -it } + fadeIn(tween(StudioMotion.FAST_MS)),
        exit = slideOutVertically(tween(StudioMotion.MICRO_MS)) { -it } + fadeOut(tween(StudioMotion.MICRO_MS)),
        modifier = modifier
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = palette.accentSolid,
            shadowElevation = 10.dp,
            border = BorderStroke(0.75.dp, palette.specularTop.copy(alpha = 0.35f))
        ) {
            Column {
                Row(
                    modifier = Modifier.padding(horizontal = 15.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    HardwareStatusLed(
                        color = palette.signalAccent,
                        isPulsing = true,
                        sizeDp = 6.dp
                    )
                    Spacer(modifier = Modifier.width(7.dp))
                    Text(
                        text = message.orEmpty(),
                        style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp, fontWeight = FontWeight.Medium),
                        color = palette.onAccentSolid
                    )
                }
                if (!reducedMotion) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.dp)
                            .graphicsLayer {
                                scaleX = progress.value
                                transformOrigin = TransformOrigin(0f, 0.5f)
                            }
                            .background(palette.signalAccent)
                    )
                }
            }
        }
    }
}

/**
 * Animated copy-to-checkmark icon morph button.
 */
@Composable
fun CopyMorphIconButton(
    onCopy: () -> Unit,
    modifier: Modifier = Modifier,
    sizeDp: Dp = 36.dp
) {
    val palette = LocalStudioPalette.current
    var copied by remember { mutableStateOf(false) }

    LaunchedEffect(copied) {
        if (copied) {
            delay(1300L)
            copied = false
        }
    }

    LiquidGlassSurface(
        cornerRadius = sizeDp / 2,
        onClick = {
            copied = true
            onCopy()
        },
        modifier = modifier.size(sizeDp)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
            AnimatedContent(
                targetState = copied,
                transitionSpec = {
                    (scaleIn(spring(stiffness = 480f)) + fadeIn(tween(120)))
                        .togetherWith(scaleOut(tween(100)) + fadeOut(tween(100)))
                },
                label = "copyMorph"
            ) { isDone ->
                Icon(
                    imageVector = if (isDone) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                    contentDescription = if (isDone) "Copied" else "Copy lyrics",
                    tint = if (isDone) palette.successColor else palette.inkPrimary,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

/**
 * Bento shimmer skeleton placeholders shown while drafts load.
 */
@Composable
fun DraftSkeletonList(modifier: Modifier = Modifier) {
    val palette = LocalStudioPalette.current
    val base = palette.softSurface
    val shine = palette.warmSand

    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        repeat(4) { index ->
            LiquidGlassSurface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (index == 0) 98.dp else 82.dp)
                    .staggeredEntrance(index)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .shimmerSweep(baseColor = base, highlightColor = shine)
                )
            }
        }
    }
}
