package com.example.lyricpad.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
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
import androidx.compose.material.icons.rounded.Mic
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.lyricpad.audio.SoundEffectsEngine
import com.example.lyricpad.audio.UiSound
import com.example.lyricpad.ui.theme.LocalStudioPalette
import kotlinx.coroutines.delay

@Composable
fun MinimalStartupSplash(
    soundEffects: SoundEffectsEngine,
    onFinished: () -> Unit
) {
    val palette = LocalStudioPalette.current
    val ringScale = remember { Animatable(0.42f) }
    val logoAlpha = remember { Animatable(0f) }
    val barsProgress = remember { Animatable(0f) }
    val subtitleAlpha = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        soundEffects.play(UiSound.STARTUP)
        ringScale.animateTo(
            targetValue = 1f,
            animationSpec = spring(dampingRatio = 0.7f, stiffness = 260f)
        )
    }

    LaunchedEffect(Unit) {
        logoAlpha.animateTo(1f, tween(320, easing = FastOutSlowInEasing))
        barsProgress.animateTo(1f, tween(400, easing = FastOutSlowInEasing))
        subtitleAlpha.animateTo(1f, tween(240))
        delay(380L)
        onFinished()
    }

    val barHeights = listOf(14.dp, 26.dp, 38.dp, 22.dp, 32.dp, 16.dp)

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(palette.canvas)
    ) {
        Box(
            modifier = Modifier
                .size(216.dp)
                .scale(ringScale.value)
                .border(1.dp, palette.border, CircleShape)
        )
        Box(
            modifier = Modifier
                .size(146.dp)
                .scale(ringScale.value * 0.96f)
                .border(1.dp, palette.border.copy(alpha = 0.75f), CircleShape)
        )

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.alpha(logoAlpha.value)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.height(42.dp)
            ) {
                barHeights.forEachIndexed { idx, target ->
                    val factor = ((barsProgress.value * 1.4f) - idx * 0.08f).coerceIn(0.15f, 1f)
                    Box(
                        modifier = Modifier
                            .width(4.5.dp)
                            .height(target * factor)
                            .clip(RoundedCornerShape(3.dp))
                            .background(if (idx == 2) palette.accentSolid else palette.inkPrimary)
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
                color = palette.inkPrimary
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
                        .background(palette.highlightDot)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "STUDIO · v4",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontSize = 11.sp,
                        letterSpacing = 1.6.sp
                    ),
                    color = palette.inkSecondary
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
    val palette = LocalStudioPalette.current
    var page by remember { mutableIntStateOf(0) }
    val totalPages = 4

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.canvas)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 22.dp, vertical = 18.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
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
                            targetValue = if (active) palette.accentSolid else palette.border,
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
                    color = palette.card,
                    border = BorderStroke(palette.borderWidthDp, palette.border),
                    modifier = Modifier.bounceClick {
                        soundEffects.play(UiSound.TAP)
                        onComplete()
                    }
                ) {
                    Text(
                        text = "Skip",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.inkSecondary,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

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

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (page > 0) {
                    Surface(
                        shape = CircleShape,
                        color = palette.card,
                        border = BorderStroke(palette.borderWidthDp, palette.border),
                        modifier = Modifier
                            .size(52.dp)
                            .bounceClick {
                                soundEffects.play(UiSound.TAP)
                                page--
                            }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text("←", style = MaterialTheme.typography.titleMedium, color = palette.inkPrimary)
                        }
                    }
                } else {
                    Spacer(modifier = Modifier.width(52.dp))
                }

                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = palette.accentSolid,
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
                            text = if (page < totalPages - 1) "Continue" else "Open Studio",
                            style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp),
                            color = palette.onAccentSolid
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            imageVector = if (page < totalPages - 1) {
                                Icons.AutoMirrored.Rounded.ArrowForward
                            } else {
                                Icons.Rounded.Check
                            },
                            contentDescription = null,
                            tint = palette.onAccentSolid,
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
    val palette = LocalStudioPalette.current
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
            "01 · CLOUD VAULT & ZERO CLUTTER",
            "Words, melodies & Cloud Vault",
            "Every draft pins its own voice takes, BPM & key. Back up your entire catalog + .m4a audio straight to Google Drive or Files anytime."
        )
        1 -> Triple(
            "02 · RECORD WHILE TYPING",
            "Hum lines without losing flow",
            "Tap the mic dock above your keyboard. Swipe cards right to Pin or left to Delete with tactile sound & spring physics."
        )
        2 -> Triple(
            "03 · CHORD SYNTH & RHYME BANK",
            "Play chords & match rhymes offline",
            "Hear real synthesized chord pads (Am, F, C, G), browse key progressions, detect end-rhymes (A/B), and hum to a click metronome."
        )
        else -> Triple(
            "04 · 6 ICONIC THEMES & FONTS",
            "Swiss, iPhone, Nothing, Airbnb, CRED, Pinterest",
            "Switch full UI universes instantly, customize typography, and share monochrome PNG lyric cards or .txt song sheets."
        )
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = palette.card,
            border = BorderStroke(palette.borderWidthDp, palette.border),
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
                                color = palette.accentSolid,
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
                                            text = "CLOUD VAULT · .ZIP",
                                            style = MaterialTheme.typography.labelMedium.copy(fontSize = 10.sp),
                                            color = palette.onAccentSolid.copy(alpha = 0.65f)
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = "All Drafts + Audio Takes",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = palette.onAccentSolid
                                        )
                                    }
                                    AnimatedEqualizerBars(isActive = true, color = palette.highlightDot)
                                }
                            }
                            Text(
                                text = "Swipe cards right to Pin · Swipe left to Delete",
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.inkTertiary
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
                                    color = palette.recColor
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Rounded.Mic, contentDescription = null, tint = palette.onAccentSolid, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("LIVE REC", style = MaterialTheme.typography.labelMedium, color = palette.onAccentSolid)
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
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("Take 1", "Take 2", "Am Chord").forEachIndexed { idx, label ->
                                    val selected = idx == activeTakeIndex
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (selected) palette.accentSolid else palette.softSurface,
                                        border = if (selected) null else BorderStroke(1.dp, palette.border),
                                        modifier = Modifier.bounceClick {
                                            soundEffects.play(UiSound.POP)
                                            activeTakeIndex = idx
                                        }
                                    ) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (selected) palette.onAccentSolid else palette.inkPrimary,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                        )
                                    }
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = palette.softSurface,
                                border = BorderStroke(1.dp, palette.border),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("Streetlights hum in the rain", style = MaterialTheme.typography.bodyMedium, color = palette.inkPrimary)
                                        Text("A · 7", style = MaterialTheme.typography.labelMedium, color = palette.highlightDot)
                                    }
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("Calling out your name again", style = MaterialTheme.typography.bodyMedium, color = palette.inkPrimary)
                                        Text("A · 7", style = MaterialTheme.typography.labelMedium, color = palette.highlightDot)
                                    }
                                }
                            }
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
                                        style = MaterialTheme.typography.titleLarge.copy(fontFamily = fam, fontSize = 24.sp),
                                        color = palette.inkPrimary,
                                        textAlign = TextAlign.Center
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "$label · 6 Themes · PNG Card",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = palette.inkSecondary
                                    )
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = palette.accentSolid,
                                modifier = Modifier.bounceClick {
                                    soundEffects.play(UiSound.POP)
                                    fontPreviewIdx++
                                }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Rounded.Share, contentDescription = null, tint = palette.onAccentSolid, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Tap to preview font", style = MaterialTheme.typography.labelMedium, color = palette.onAccentSolid)
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(22.dp))

        Column(modifier = Modifier.padding(horizontal = 4.dp)) {
            Text(
                text = eyebrow,
                style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 1.1.sp),
                color = palette.inkTertiary
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.headlineLarge.copy(fontSize = 26.sp, lineHeight = 32.sp),
                color = palette.inkPrimary
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp, lineHeight = 22.sp),
                color = palette.inkSecondary
            )
        }
    }
}
