package com.example.lyricpad.data.model

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

enum class DraftFilter {
    ALL,
    WITH_AUDIO,
    PINNED
}

enum class SyncState {
    LOCAL_ONLY,
    DIRTY,
    SYNCED
}

data class Draft(
    val id: String = UUID.randomUUID().toString(),
    val title: String = "",
    val lyrics: String = "",
    val audioFileName: String? = null,
    val audioDurationMs: Long = 0L,
    val waveformSamples: List<Int> = emptyList(),
    val isPinned: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = createdAt,
    val isDeleted: Boolean = false,
    val syncState: SyncState = SyncState.LOCAL_ONLY
) {
    val hasAudio: Boolean
        get() = !audioFileName.isNullOrBlank()

    fun isMeaningfullyEmpty(): Boolean =
        title.isBlank() && lyrics.isBlank() && !hasAudio

    fun displayTitle(locale: Locale = Locale.getDefault()): String {
        val trimmedTitle = title.trim()
        if (trimmedTitle.isNotEmpty()) return trimmedTitle

        val firstLine = firstLyricLine()
        if (firstLine.isNotEmpty()) {
            return if (firstLine.length <= 36) firstLine
            else firstLine.take(35).trimEnd() + "…"
        }

        val formatter = SimpleDateFormat("d MMM · h:mm a", locale)
        return formatter.format(Date(createdAt))
    }

    fun firstLyricLine(): String =
        lyrics
            .lineSequence()
            .map { it.trim() }
            .firstOrNull { it.isNotEmpty() }
            .orEmpty()

    fun lyricPreview(): String {
        val nonEmptyLines = lyrics
            .lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toList()
        if (nonEmptyLines.isEmpty()) return ""
        return if (title.isBlank() && nonEmptyLines.size > 1) {
            nonEmptyLines.drop(1).take(2).joinToString("\n")
        } else {
            nonEmptyLines.take(2).joinToString("\n")
        }
    }
}

fun formatDurationMs(durationMs: Long): String {
    val totalSeconds = (durationMs.coerceAtLeast(0L) / 1000L)
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    return String.format(Locale.US, "%d:%02d", minutes, seconds)
}

fun formatClockDurationMs(durationMs: Long): String {
    val totalSeconds = (durationMs.coerceAtLeast(0L) / 1000L)
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    return String.format(Locale.US, "%02d:%02d", minutes, seconds)
}

fun encodeWaveform(samples: List<Int>): String =
    samples.joinToString(",") { it.coerceIn(0, 100).toString() }

fun decodeWaveform(raw: String?): List<Int> {
    if (raw.isNullOrBlank()) return emptyList()
    return raw.split(",")
        .mapNotNull { it.trim().toIntOrNull()?.coerceIn(0, 100) }
}
