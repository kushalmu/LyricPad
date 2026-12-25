package com.example.lyricpad.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.lyricpad.data.model.Draft
import com.example.lyricpad.ui.theme.AmberDot
import com.example.lyricpad.ui.theme.CardWhite
import com.example.lyricpad.ui.theme.HairlineBorder
import com.example.lyricpad.ui.theme.InkPrimary
import com.example.lyricpad.ui.theme.InkSecondary
import com.example.lyricpad.ui.theme.InkTertiary
import com.example.lyricpad.ui.theme.Obsidian
import com.example.lyricpad.ui.theme.PaperCanvas
import com.example.lyricpad.ui.theme.RecordingCoral
import java.util.Locale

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
    AnimatedVisibility(
        visible = !message.isNullOrBlank(),
        enter = slideInVertically(spring(dampingRatio = 0.7f, stiffness = 420f)) { -it } + fadeIn(),
        exit = slideOutVertically(tween(200)) { -it } + fadeOut(),
        modifier = modifier
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = Obsidian,
            shadowElevation = 6.dp
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(AmberDot)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = message.orEmpty(),
                    style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp),
                    color = CardWhite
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
    val progress = remember(triggerKey) { Animatable(0f) }
    LaunchedEffect(triggerKey) {
        progress.snapTo(0f)
        progress.animateTo(1f, animationSpec = tween(550, easing = FastOutSlowInEasing))
    }

    if (progress.value < 0.99f) {
        val scale = 0.8f + (progress.value * 1.6f)
        val alpha = (1f - progress.value).coerceIn(0f, 1f)
        Box(
            modifier = modifier
                .size(56.dp)
                .scale(scale)
                .alpha(alpha)
                .border(2.dp, Obsidian, CircleShape)
        )
    }
}

@Composable
fun OverlappingSquircleStack(
    drafts: List<Draft>,
    onDraftClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val items = drafts.take(5)
    if (items.isEmpty()) return

    val shades = listOf(
        Color(0xFF1A1A1A),
        Color(0xFF424240),
        Color(0xFF70706C),
        Color(0xFF9E9E98),
        Color(0xFFC8C8C2)
    )

    Box(modifier = modifier.height(38.dp)) {
        items.forEachIndexed { index, draft ->
            val bg = if (draft.hasAudio) shades[index % shades.size] else Color(0xFFE4E4E0)
            val textColor = if (draft.hasAudio) CardWhite else InkPrimary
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
                    .border(2.dp, PaperCanvas, RoundedCornerShape(11.dp))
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
                            .background(AmberDot)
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
    BoxWithConstraints(
        modifier = modifier
            .height(36.dp)
            .width(142.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(CardWhite)
            .border(1.dp, HairlineBorder, RoundedCornerShape(18.dp))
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
                .background(Obsidian)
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
                    color = if (!isRightSelected) CardWhite else InkSecondary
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
                    color = if (isRightSelected) CardWhite else InkSecondary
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
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        destinations.forEachIndexed { index, dest ->
            val selected = index == selectedIndex
            val bgColor by animateColorAsState(
                targetValue = if (selected) Obsidian else CardWhite,
                animationSpec = tween(220),
                label = "dockBg$index"
            )
            val iconColor by animateColorAsState(
                targetValue = if (selected) CardWhite else InkPrimary,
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
                border = if (selected) null else BorderStroke(1.dp, HairlineBorder),
                shadowElevation = if (selected) 7.dp else 2.dp,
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
            color = InkTertiary.copy(alpha = 0.45f)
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
                color = if (isLive) RecordingCoral else InkPrimary
            )
        }
        Text(
            text = String.format(Locale.US, "%02d", next),
            style = MaterialTheme.typography.titleMedium.copy(
                fontSize = 18.sp,
                fontFeatureSettings = "tnum"
            ),
            color = InkTertiary.copy(alpha = 0.3f)
        )
    }
}

@Composable
fun AnimatedNumberText(
    number: Int,
    suffix: String = "",
    style: androidx.compose.ui.text.TextStyle,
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
    val infinite = rememberInfiniteTransition(label = "recPulse")
    val ringScale by infinite.animateFloat(
        initialValue = 1f,
        targetValue = 1.55f,
        animationSpec = infiniteRepeatable(tween(820), RepeatMode.Restart),
        label = "ringScale"
    )
    val ringAlpha by infinite.animateFloat(
        initialValue = 0.5f,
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
                    .background(RecordingCoral.copy(alpha = ringAlpha))
            )
        }
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(if (isRecording) RecordingCoral else InkPrimary)
        )
    }
}
