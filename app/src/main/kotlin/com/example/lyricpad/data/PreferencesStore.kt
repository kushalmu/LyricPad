package com.example.lyricpad.data

import android.content.Context
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class EditorFontChoice(val label: String, val fontFamily: FontFamily) {
    SANS("Swiss Sans", FontFamily.SansSerif),
    MONO("Studio Mono", FontFamily.Monospace),
    SERIF("Editorial Serif", FontFamily.Serif),
    SCRIPT("Poetic Cursive", FontFamily.Cursive)
}

enum class LineSpacingChoice(val label: String, val multiplier: Float) {
    COMPACT("Tight", 1.45f),
    NORMAL("Balanced", 1.65f),
    AIRY("Airy", 1.9f)
}

enum class LyricAlignChoice(val label: String, val textAlign: TextAlign) {
    START("Left", TextAlign.Start),
    CENTER("Center", TextAlign.Center)
}

data class AppPreferences(
    val fontChoice: EditorFontChoice = EditorFontChoice.SANS,
    val fontSizeSp: Int = 18,
    val lineSpacing: LineSpacingChoice = LineSpacingChoice.NORMAL,
    val textAlign: LyricAlignChoice = LyricAlignChoice.START,
    val soundEffectsEnabled: Boolean = true,
    val hasCompletedOnboarding: Boolean = false
) {
    val lineHeightSp: TextUnit
        get() = (fontSizeSp * lineSpacing.multiplier).sp
}

class PreferencesStore(context: Context) {
    private val prefs = context.getSharedPreferences("lyricsnoter_prefs", Context.MODE_PRIVATE)

    private val _state = MutableStateFlow(readPrefs())
    val state: StateFlow<AppPreferences> = _state.asStateFlow()

    fun setFontChoice(choice: EditorFontChoice) {
        prefs.edit().putString(KEY_FONT, choice.name).apply()
        _state.value = _state.value.copy(fontChoice = choice)
    }

    fun setFontSizeSp(size: Int) {
        val clamped = size.coerceIn(14, 26)
        prefs.edit().putInt(KEY_FONT_SIZE, clamped).apply()
        _state.value = _state.value.copy(fontSizeSp = clamped)
    }

    fun setLineSpacing(choice: LineSpacingChoice) {
        prefs.edit().putString(KEY_LINE_SPACING, choice.name).apply()
        _state.value = _state.value.copy(lineSpacing = choice)
    }

    fun setTextAlign(choice: LyricAlignChoice) {
        prefs.edit().putString(KEY_ALIGN, choice.name).apply()
        _state.value = _state.value.copy(textAlign = choice)
    }

    fun toggleSoundEffects() {
        val next = !_state.value.soundEffectsEnabled
        prefs.edit().putBoolean(KEY_SOUND_FX, next).apply()
        _state.value = _state.value.copy(soundEffectsEnabled = next)
    }

    fun markOnboardingComplete() {
        prefs.edit().putBoolean(KEY_ONBOARDING_DONE, true).apply()
        _state.value = _state.value.copy(hasCompletedOnboarding = true)
    }

    private fun readPrefs(): AppPreferences {
        val font = runCatching {
            EditorFontChoice.valueOf(prefs.getString(KEY_FONT, EditorFontChoice.SANS.name)!!)
        }.getOrDefault(EditorFontChoice.SANS)
        val spacing = runCatching {
            LineSpacingChoice.valueOf(prefs.getString(KEY_LINE_SPACING, LineSpacingChoice.NORMAL.name)!!)
        }.getOrDefault(LineSpacingChoice.NORMAL)
        val align = runCatching {
            LyricAlignChoice.valueOf(prefs.getString(KEY_ALIGN, LyricAlignChoice.START.name)!!)
        }.getOrDefault(LyricAlignChoice.START)

        return AppPreferences(
            fontChoice = font,
            fontSizeSp = prefs.getInt(KEY_FONT_SIZE, 18).coerceIn(14, 26),
            lineSpacing = spacing,
            textAlign = align,
            soundEffectsEnabled = prefs.getBoolean(KEY_SOUND_FX, true),
            hasCompletedOnboarding = prefs.getBoolean(KEY_ONBOARDING_DONE, false)
        )
    }

    companion object {
        private const val KEY_FONT = "editor_font"
        private const val KEY_FONT_SIZE = "editor_font_size"
        private const val KEY_LINE_SPACING = "editor_line_spacing"
        private const val KEY_ALIGN = "editor_align"
        private const val KEY_SOUND_FX = "sound_fx_enabled"
        private const val KEY_ONBOARDING_DONE = "onboarding_done_v3"
    }
}
