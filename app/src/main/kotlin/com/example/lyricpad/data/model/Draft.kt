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

enum class AudioFxPreset(val label: String, val tag: String) {
    RAW("Raw", "Clean"),
    WARM("Warm", "Analog"),
    CRISP("Crisp", "Vocal"),
    LOFI("Lo-Fi", "Tape"),
    HALL("Hall", "Space")
}

data class AudioMarker(
    val id: String = UUID.randomUUID().toString(),
    val positionMs: Long,
    val label: String
)

data class AudioTake(
    val id: String = UUID.randomUUID().toString(),
    val fileName: String,
    val durationMs: Long,
    val waveformSamples: List<Int> = emptyList(),
    val createdAt: Long = System.currentTimeMillis()
)

data class Draft(
    val id: String = UUID.randomUUID().toString(),
    val title: String = "",
    val lyrics: String = "",
    val audioFileName: String? = null,
    val audioDurationMs: Long = 0L,
    val waveformSamples: List<Int> = emptyList(),
    val takes: List<AudioTake> = emptyList(),
    val activeTakeId: String? = null,
    val backingFileName: String? = null,
    val backingDisplayName: String? = null,
    val backingVolume: Float = 0.65f,
    val markers: List<AudioMarker> = emptyList(),
    val fxPreset: AudioFxPreset = AudioFxPreset.RAW,
    val bpm: Int = 96,
    val songKey: String = "Am",
    val capo: Int = 0,
    val isPinned: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = createdAt,
    val isDeleted: Boolean = false,
    val syncState: SyncState = SyncState.LOCAL_ONLY
) {
    val effectiveTakes: List<AudioTake>
        get() = when {
            takes.isNotEmpty() -> takes
            !audioFileName.isNullOrBlank() -> listOf(
                AudioTake(
                    id = activeTakeId ?: "legacy_$id",
                    fileName = audioFileName,
                    durationMs = audioDurationMs,
                    waveformSamples = waveformSamples,
                    createdAt = updatedAt
                )
            )
            else -> emptyList()
        }

    val activeTake: AudioTake?
        get() {
            val all = effectiveTakes
            if (all.isEmpty()) return null
            return all.firstOrNull { it.id == activeTakeId } ?: all.last()
        }

    val hasAudio: Boolean
        get() = activeTake != null

    val hasBackingTrack: Boolean
        get() = !backingFileName.isNullOrBlank()

    val effectiveAudioFileName: String?
        get() = activeTake?.fileName

    val effectiveAudioDurationMs: Long
        get() = activeTake?.durationMs ?: 0L

    val effectiveWaveform: List<Int>
        get() = activeTake?.waveformSamples.orEmpty()

    fun isMeaningfullyEmpty(): Boolean =
        title.isBlank() && lyrics.isBlank() && !hasAudio && !hasBackingTrack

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

    fun wordCount(): Int =
        lyrics.trim().split(Regex("\\s+")).count { it.isNotBlank() }

    fun lineCount(): Int =
        lyrics.lineSequence().count { it.isNotBlank() }

    fun estimatedSingSeconds(): Int =
        ((wordCount() / 2.2f).toInt()).coerceAtLeast(if (wordCount() > 0) 5 else 0)

    fun sectionHeaders(): List<String> =
        lyrics.lineSequence()
            .map { it.trim() }
            .filter { it.startsWith("[") && it.endsWith("]") && it.length > 2 }
            .map { it.removeSurrounding("[", "]") }
            .distinct()
            .toList()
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

fun encodeTakesJson(takes: List<AudioTake>): String {
    if (takes.isEmpty()) return ""
    return takes.joinToString("\n") { take ->
        val safeId = take.id.replace("|", "_").replace("\n", "")
        val safeFile = take.fileName.replace("|", "_").replace("\n", "")
        val wave = encodeWaveform(take.waveformSamples)
        "$safeId|$safeFile|${take.durationMs}|$wave|${take.createdAt}"
    }
}

fun decodeTakesJson(raw: String?): List<AudioTake> {
    if (raw.isNullOrBlank()) return emptyList()
    return raw.lineSequence()
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .mapNotNull { line ->
            val parts = line.split("|")
            if (parts.size < 3) return@mapNotNull null
            val fileName = parts[1]
            if (fileName.isBlank()) return@mapNotNull null
            AudioTake(
                id = parts[0].ifBlank { UUID.randomUUID().toString() },
                fileName = fileName,
                durationMs = parts[2].toLongOrNull()?.coerceAtLeast(0L) ?: 0L,
                waveformSamples = decodeWaveform(parts.getOrNull(3)),
                createdAt = parts.getOrNull(4)?.toLongOrNull() ?: System.currentTimeMillis()
            )
        }
        .toList()
}

fun encodeMarkers(markers: List<AudioMarker>): String {
    if (markers.isEmpty()) return ""
    return markers.joinToString("\n") { m ->
        val safeId = m.id.replace("|", "_").replace("\n", "")
        val safeLabel = m.label.replace("|", " ").replace("\n", " ")
        "$safeId|${m.positionMs}|$safeLabel"
    }
}

fun decodeMarkers(raw: String?): List<AudioMarker> {
    if (raw.isNullOrBlank()) return emptyList()
    return raw.lineSequence()
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .mapNotNull { line ->
            val parts = line.split("|")
            if (parts.size < 3) return@mapNotNull null
            AudioMarker(
                id = parts[0].ifBlank { UUID.randomUUID().toString() },
                positionMs = parts[1].toLongOrNull()?.coerceAtLeast(0L) ?: 0L,
                label = parts[2].ifBlank { "Mark" }
            )
        }
        .sortedBy { it.positionMs }
        .toList()
}
