package com.example.lyricpad.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.lyricpad.audio.SoundEffectsEngine
import com.example.lyricpad.audio.UiSound
import com.example.lyricpad.ui.theme.AmberDot
import com.example.lyricpad.ui.theme.CardWhite
import com.example.lyricpad.ui.theme.HairlineBorder
import com.example.lyricpad.ui.theme.InkPrimary
import com.example.lyricpad.ui.theme.InkSecondary
import com.example.lyricpad.ui.theme.InkTertiary
import com.example.lyricpad.ui.theme.Obsidian
import com.example.lyricpad.ui.theme.PaperCanvas
import com.example.lyricpad.ui.theme.RecordingCoral
import com.example.lyricpad.ui.theme.SoftSurface
import kotlinx.coroutines.delay

@Composable
fun MinimalStartupSplash(
    soundEffects: SoundEffectsEngine,
    onFinished: () -> Unit
) {
    val ringScale = remember { Animatable(0.45f) }
    val logoAlpha = remember { Animatable(0f) }
    val barsProgress = remember { Animatable(0f) }
    val subtitleAlpha = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        soundEffects.play(UiSound.STARTUP)
        ringScale.animateTo(
            targetValue = 1f,
            animationSpec = spring(dampingRatio = 0.72f, stiffness = 260f)
        )
    }

    LaunchedEffect(Unit) {
        logoAlpha.animateTo(1f, tween(340, easing = FastOutSlowInEasing))
        barsProgress.animateTo(1f, tween(420, easing = FastOutSlowInEasing))
        subtitleAlpha.animateTo(1f, tween(260))
        delay(420L)
        onFinished()
    }

    val barHeights = listOf(14.dp, 26.dp, 36.dp, 22.dp, 30.dp, 16.dp)

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(PaperCanvas)
    ) {
        // Minimal concentric grey hairline rings
        Box(
            modifier = Modifier
                .size(210.dp)
                .scale(ringScale.value)
                .border(1.dp, HairlineBorder, CircleShape)
        )
        Box(
            modifier = Modifier
                .size(144.dp)
                .scale(ringScale.value * 0.96f)
                .border(1.dp, HairlineBorder.copy(alpha = 0.75f), CircleShape)
        )

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.alpha(logoAlpha.value)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.height(40.dp)
            ) {
                barHeights.forEachIndexed { idx, target ->
                    val factor = ((barsProgress.value * 1.4f) - idx * 0.08f).coerceIn(0.15f, 1f)
                    Box(
                        modifier = Modifier
                            .width(4.5.dp)
                            .height(target * factor)
                            .clip(RoundedCornerShape(3.dp))
                            .background(if (idx == 2) Obsidian else Color(0xFF424240))
                    )
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            Text(
                text = "LyricsNoter",
                style = MaterialTheme.typography.headlineLarge.copy(
                    fontSize = 30.sp,
                    letterSpacing = (-0.8).sp,
                    fontWeight = FontWeight.Medium
                ),
                color = InkPrimary
            )

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.alpha(subtitleAlpha.value)
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(AmberDot)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "WORDS & MELODIES",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontSize = 11.sp,
                        letterSpacing = 1.6.sp
                    ),
                    color = InkSecondary
                )
            }
        }
    }
}

@Composable
fun InteractiveTutorialOverlay(
    soundEffects: SoundEffectsEngine,
    onComplete: () -> Unit
) {
    var page by remember { mutableIntStateOf(0) }
    val totalPages = 4

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(PaperCanvas)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 22.dp, vertical = 18.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top bar: Step pill indicators + Skip button
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    repeat(totalPages) { index ->
                        val active = index == page
                        val width by animateDpAsState(
                            targetValue = if (active) 26.dp else 8.dp,
                            animationSpec = spring(dampingRatio = 0.7f, stiffness = 400f),
                            label = "dotW$index"
                        )
                        val color by animateColorAsState(
                            targetValue = if (active) Obsidian else HairlineBorder,
                            label = "dotC$index"
                        )
                        Box(
                            modifier = Modifier
                                .height(8.dp)
                                .width(width)
                                .clip(CircleShape)
                                .background(color)
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = CardWhite,
                    border = BorderStroke(1.dp, HairlineBorder),
                    modifier = Modifier.bounceClick {
                        soundEffects.play(UiSound.TAP)
                        onComplete()
                    }
                ) {
                    Text(
                        text = "Skip",
                        style = MaterialTheme.typography.labelMedium,
                        color = InkSecondary,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            // Animated Tutorial Card Stage
            AnimatedContent(
                targetState = page,
                transitionSpec = {
                    val forward = targetState >= initialState
                    (slideInHorizontally(spring(stiffness = 340f)) { if (forward) it / 3 else -it / 3 } + fadeIn())
                        .togetherWith(
                            slideOutHorizontally(tween(200)) { if (forward) -it / 3 else it / 3 } + fadeOut()
                        )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                label = "tutorialStage"
            ) { step ->
                TutorialStepCard(step = step, soundEffects = soundEffects)
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Bottom Navigation Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (page > 0) {
                    Surface(
                        shape = CircleShape,
                        color = CardWhite,
                        border = BorderStroke(1.dp, HairlineBorder),
                        modifier = Modifier
                            .size(52.dp)
                            .bounceClick {
                                soundEffects.play(UiSound.TAP)
                                page--
                            }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "←",
                                style = MaterialTheme.typography.titleMedium,
                                color = InkPrimary
                            )
                        }
                    }
                } else {
                    Spacer(modifier = Modifier.width(52.dp))
                }

                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = Obsidian,
                    shadowElevation = 4.dp,
                    modifier = Modifier
                        .height(52.dp)
                        .bounceClick {
                            if (page < totalPages - 1) {
                                soundEffects.play(UiSound.POP)
                                page++
                            } else {
                                soundEffects.play(UiSound.SAVE_CHIME)
                                onComplete()
                            }
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 24.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (page < totalPages - 1) "Continue" else "Open LyricsNoter",
                            style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp),
                            color = CardWhite
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            imageVector = if (page < totalPages - 1) {
                                Icons.AutoMirrored.Rounded.ArrowForward
                            } else {
                                Icons.Rounded.Check
                            },
                            contentDescription = null,
                            tint = CardWhite,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TutorialStepCard(
    step: Int,
    soundEffects: SoundEffectsEngine
) {
    val infinite = rememberInfiniteTransition(label = "tutAnim")
    val floatY by infinite.animateFloat(
        initialValue = -4f,
        targetValue = 4f,
        animationSpec = infiniteRepeatable(tween(1500, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "floatY"
    )

    var simulatedSec by remember(step) { mutableIntStateOf(14) }
    var activeTakeIndex by remember(step) { mutableIntStateOf(0) }
    var fontPreviewIdx by remember(step) { mutableIntStateOf(0) }

    LaunchedEffect(step) {
        if (step == 1) {
            while (true) {
                delay(1000L)
                simulatedSec = (simulatedSec + 1) % 60
            }
        }
    }

    val (eyebrow, title, subtitle) = when (step) {
        0 -> Triple(
            "01 · ZERO CLUTTER",
            "Words & melodies pinned together",
            "No more hunting for Recording_042.m4a. Every lyric draft keeps its own voice takes, BPM, and song key offline."
        )
        1 -> Triple(
            "02 · RECORD WHILE TYPING",
            "Hum lines without losing flow",
            "Tap the mic dock pinned above your keyboard. Swipe drafts right to pin or left to archive with tactile sound & motion."
        )
        2 -> Triple(
            "03 · SONGWRITER STUDIO",
            "Multi-takes, rhymes & tempo",
            "Save up to 10 melody takes per song, detect matching end-rhymes (A/B), count syllables, and hum to an offline metronome."
        )
        else -> Triple(
            "04 · CUSTOM TYPE & SHARE",
            "Make every page yours",
            "Switch fonts (Swiss Sans, Mono, Serif, Cursive), adjust line spacing for Hindi/Urdu/English, and export PNG lyric cards or .txt sheets."
        )
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Animated interactive showcase card
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = CardWhite,
            border = BorderStroke(1.dp, HairlineBorder),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp)
            ) {
                when (step) {
                    0 -> {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = Obsidian,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(18.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column {
                                        Text(
                                            text = "2 TAKES · Am · 96 BPM",
                                            style = MaterialTheme.typography.labelMedium.copy(fontSize = 10.sp),
                                            color = CardWhite.copy(alpha = 0.6f)
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = "Midnight Verse",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = CardWhite
                                        )
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        AnimatedEqualizerBars(isActive = true, color = AmberDot)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "00:18",
                                            style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
                                            color = CardWhite
                                        )
                                    }
                                }
                            }

                            Text(
                                text = "Swipe right to Pin · Swipe left to Delete",
                                style = MaterialTheme.typography.labelMedium,
                                color = InkTertiary
                            )
                        }
                    }

                    1 -> {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(18.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(20.dp)
                            ) {
                                PulseRecordOrb(isRecording = true)
                                RollingSecondsDrum(totalSeconds = simulatedSec, isLive = true)
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = RecordingCoral
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Rounded.Mic, contentDescription = null, tint = CardWhite, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("LIVE REC", style = MaterialTheme.typography.labelMedium, color = CardWhite)
                                    }
                                }
                            }

                            WaveformScrubber(
                                samples = listOf(18, 42, 68, 54, 86, 44, 28, 72, 92, 60, 34, 78, 50, 30),
                                progress = 0.6f,
                                isRecording = true,
                                interactive = false,
                                onSeek = {}
                            )
                        }
                    }

                    2 -> {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("Take 1 · 0:12", "Take 2 · 0:18", "Take 3 · 0:09").forEachIndexed { idx, label ->
                                    val selected = idx == activeTakeIndex
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (selected) Obsidian else SoftSurface,
                                        border = if (selected) null else BorderStroke(1.dp, HairlineBorder),
                                        modifier = Modifier.bounceClick {
                                            soundEffects.play(UiSound.POP)
                                            activeTakeIndex = idx
                                        }
                                    ) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (selected) CardWhite else InkPrimary,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                        )
                                    }
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = SoftSurface,
                                border = BorderStroke(1.dp, HairlineBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("Streetlights hum in the rain", style = MaterialTheme.typography.bodyMedium, color = InkPrimary)
                                        Text("A · 7", style = MaterialTheme.typography.labelMedium, color = AmberDot)
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("Calling out your name again", style = MaterialTheme.typography.bodyMedium, color = InkPrimary)
                                        Text("A · 7", style = MaterialTheme.typography.labelMedium, color = AmberDot)
                                    }
                                }
                            }
                            Text("Tap a take pill above to preview micro-interaction", style = MaterialTheme.typography.labelMedium, color = InkTertiary)
                        }
                    }

                    else -> {
                        val fonts = listOf(
                            "Swiss Sans" to FontFamily.SansSerif,
                            "Studio Mono" to FontFamily.Monospace,
                            "Editorial Serif" to FontFamily.Serif,
                            "Poetic Cursive" to FontFamily.Cursive
                        )
                        val (name, family) = fonts[fontPreviewIdx % fonts.size]
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            AnimatedContent(
                                targetState = name to family,
                                transitionSpec = {
                                    (scaleIn(spring(stiffness = 380f)) + fadeIn())
                                        .togetherWith(fadeOut(tween(150)))
                                },
                                label = "tutFont"
                            ) { (label, fam) ->
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = "चाँदनी भी ठहर गई",
                                        style = MaterialTheme.typography.titleLarge.copy(
                                            fontFamily = fam,
                                            fontSize = 24.sp
                                        ),
                                        color = InkPrimary,
                                        textAlign = TextAlign.Center
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "$label · PNG Card & .txt Export",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = InkSecondary
                                    )
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = Obsidian,
                                modifier = Modifier.bounceClick {
                                    soundEffects.play(UiSound.POP)
                                    fontPreviewIdx++
                                }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Rounded.Share, contentDescription = null, tint = CardWhite, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Tap to switch font preview", style = MaterialTheme.typography.labelMedium, color = CardWhite)
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(22.dp))

        // Editorial Copy
        Column(modifier = Modifier.padding(horizontal = 4.dp)) {
            Text(
                text = eyebrow,
                style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 1.1.sp),
                color = InkTertiary
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.headlineLarge.copy(fontSize = 28.sp, lineHeight = 34.sp),
                color = InkPrimary
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp, lineHeight = 22.sp),
                color = InkSecondary
            )
        }
    }
}
