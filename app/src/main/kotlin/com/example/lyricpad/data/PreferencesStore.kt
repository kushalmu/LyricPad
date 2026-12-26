package com.example.lyricpad.data

import android.content.Context
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import com.example.lyricpad.ui.theme.AppThemeStyle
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
    val themeStyle: AppThemeStyle = AppThemeStyle.SWISS_STUDIO,
    val isMasonryLayout: Boolean = false,
    val fontChoice: EditorFontChoice = EditorFontChoice.SANS,
    val fontSizeSp: Int = 18,
    val lineSpacing: LineSpacingChoice = LineSpacingChoice.NORMAL,
    val textAlign: LyricAlignChoice = LyricAlignChoice.START,
    val soundEffectsEnabled: Boolean = true,
    val hasCompletedOnboarding: Boolean = false,
    val lastVaultBackupMs: Long = 0L
) {
    val lineHeightSp: TextUnit
        get() = (fontSizeSp * lineSpacing.multiplier).sp
}

class PreferencesStore(context: Context) {
    private val prefs = context.getSharedPreferences("lyricnoter_prefs", Context.MODE_PRIVATE).also { current ->
        if (current.all.isEmpty()) {
            val legacy = context.getSharedPreferences("lyricsnoter_prefs", Context.MODE_PRIVATE)
            if (legacy.all.isNotEmpty()) {
                current.edit().apply {
                    legacy.all.forEach { (k, v) ->
                        when (v) {
                            is String -> putString(k, v)
                            is Boolean -> putBoolean(k, v)
                            is Int -> putInt(k, v)
                            is Long -> putLong(k, v)
                            is Float -> putFloat(k, v)
                        }
                    }
                }.apply()
            }
        }
    }

    private val _state = MutableStateFlow(readPrefs())
    val state: StateFlow<AppPreferences> = _state.asStateFlow()

    fun setThemeStyle(style: AppThemeStyle) {
        prefs.edit().putString(KEY_THEME_STYLE, style.name).apply()
        val autoMasonry = if (style == AppThemeStyle.PINTEREST_GALLERY) true else _state.value.isMasonryLayout
        prefs.edit().putBoolean(KEY_MASONRY, autoMasonry).apply()
        _state.value = _state.value.copy(themeStyle = style, isMasonryLayout = autoMasonry)
    }

    fun toggleMasonryLayout() {
        val next = !_state.value.isMasonryLayout
        prefs.edit().putBoolean(KEY_MASONRY, next).apply()
        _state.value = _state.value.copy(isMasonryLayout = next)
    }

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

    fun recordVaultBackupTime(timestampMs: Long = System.currentTimeMillis()) {
        prefs.edit().putLong(KEY_LAST_BACKUP, timestampMs).apply()
        _state.value = _state.value.copy(lastVaultBackupMs = timestampMs)
    }

    private fun readPrefs(): AppPreferences {
        val theme = runCatching {
            AppThemeStyle.valueOf(prefs.getString(KEY_THEME_STYLE, AppThemeStyle.SWISS_STUDIO.name)!!)
        }.getOrDefault(AppThemeStyle.SWISS_STUDIO)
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
            themeStyle = theme,
            isMasonryLayout = prefs.getBoolean(KEY_MASONRY, false),
            fontChoice = font,
            fontSizeSp = prefs.getInt(KEY_FONT_SIZE, 18).coerceIn(14, 26),
            lineSpacing = spacing,
            textAlign = align,
            soundEffectsEnabled = prefs.getBoolean(KEY_SOUND_FX, true),
            hasCompletedOnboarding = prefs.getBoolean(KEY_ONBOARDING_DONE, false),
            lastVaultBackupMs = prefs.getLong(KEY_LAST_BACKUP, 0L)
        )
    }

    companion object {
        private const val KEY_THEME_STYLE = "theme_style_v4"
        private const val KEY_MASONRY = "masonry_layout_v4"
        private const val KEY_FONT = "editor_font"
        private const val KEY_FONT_SIZE = "editor_font_size"
        private const val KEY_LINE_SPACING = "editor_line_spacing"
        private const val KEY_ALIGN = "editor_align"
        private const val KEY_SOUND_FX = "sound_fx_enabled"
        private const val KEY_ONBOARDING_DONE = "onboarding_done_v3"
        private const val KEY_LAST_BACKUP = "last_vault_backup_ms"
    }
}
