package com.example.lyricpad.data

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.lyricpad.audio.AudioFileStore
import com.example.lyricpad.data.model.AudioFxPreset
import com.example.lyricpad.data.model.Draft
import com.example.lyricpad.data.model.SyncState
import com.example.lyricpad.data.model.decodeMarkers
import com.example.lyricpad.data.model.decodeTakesJson
import com.example.lyricpad.data.model.encodeMarkers
import com.example.lyricpad.data.model.encodeTakesJson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

data class VaultStats(
    val draftCount: Int = 0,
    val takeCount: Int = 0,
    val totalAudioBytes: Long = 0L
)

data class VaultRestoreResult(
    val draftsImported: Int,
    val audioFilesRestored: Int
)

class CloudVaultManager(
    private val context: Context,
    private val draftStore: DraftStore,
    private val audioFileStore: AudioFileStore,
    private val preferencesStore: PreferencesStore
) {

    suspend fun getVaultStats(): VaultStats = withContext(Dispatchers.IO) {
        val drafts = draftStore.getAllActiveDrafts()
        var takes = 0
        var totalBytes = 0L
        val countedFiles = mutableSetOf<String>()
        drafts.forEach { draft ->
            draft.effectiveTakes.forEach { take ->
                takes++
                if (countedFiles.add(take.fileName)) {
                    val file = audioFileStore.getAudioFile(take.fileName)
                    if (file.exists()) totalBytes += file.length()
                }
            }
            val beat = draft.backingFileName
            if (!beat.isNullOrBlank() && countedFiles.add(beat)) {
                val beatFile = audioFileStore.getAudioFile(beat)
                if (beatFile.exists()) totalBytes += beatFile.length()
            }
        }
        VaultStats(draftCount = drafts.size, takeCount = takes, totalAudioBytes = totalBytes)
    }

    suspend fun exportVaultToUri(uri: Uri): Result<VaultStats> = withContext(Dispatchers.IO) {
        runCatching {
            val out = context.contentResolver.openOutputStream(uri)
                ?: error("Unable to open destination file")
            out.use { writeArchiveToStream(it) }
        }.onSuccess {
            preferencesStore.recordVaultBackupTime()
        }
    }

    suspend fun createShareableVaultIntent(): Result<Intent> = withContext(Dispatchers.IO) {
        runCatching {
            val exportsDir = File(context.filesDir, "exports").apply { if (!exists()) mkdirs() }
            val archiveFile = File(exportsDir, "LyricNoter_Vault_Backup.zip")
            FileOutputStream(archiveFile).use { writeArchiveToStream(it) }
            preferencesStore.recordVaultBackupTime()

            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                archiveFile
            )
            Intent(Intent.ACTION_SEND).apply {
                type = "application/zip"
                putExtra(Intent.EXTRA_SUBJECT, "LyricNoter Studio Vault Backup")
                putExtra(Intent.EXTRA_STREAM, uri)
                clipData = ClipData.newRawUri("LyricNoter Studio Vault Backup", uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }
    }

    suspend fun importVaultFromUri(uri: Uri): Result<VaultRestoreResult> = withContext(Dispatchers.IO) {
        runCatching {
            val input = context.contentResolver.openInputStream(uri)
                ?: error("Unable to open backup file")
            input.use { restoreArchiveFromStream(it) }
        }
    }

    internal fun writeArchiveToStream(outputStream: OutputStream): VaultStats {
        val drafts = draftStore.getAllActiveDrafts()
        var takeCount = 0
        var audioBytes = 0L
        val writtenAudio = mutableSetOf<String>()

        ZipOutputStream(BufferedOutputStream(outputStream)).use { zip ->
            val manifest = serializeDraftsCatalog(drafts)
            zip.putNextEntry(ZipEntry(ENTRY_CATALOG))
            zip.write(manifest.toByteArray(Charsets.UTF_8))
            zip.closeEntry()

            drafts.forEach { draft ->
                draft.effectiveTakes.forEach { take ->
                    takeCount++
                    if (writtenAudio.add(take.fileName)) {
                        val audioFile = audioFileStore.getAudioFile(take.fileName)
                        if (audioFile.exists()) {
                            audioBytes += audioFile.length()
                            zip.putNextEntry(ZipEntry("$ENTRY_AUDIO_DIR${take.fileName}"))
                            FileInputStream(audioFile).use { fis -> fis.copyTo(zip) }
                            zip.closeEntry()
                        }
                    }
                }
                val beat = draft.backingFileName
                if (!beat.isNullOrBlank() && writtenAudio.add(beat)) {
                    val beatFile = audioFileStore.getAudioFile(beat)
                    if (beatFile.exists()) {
                        audioBytes += beatFile.length()
                        zip.putNextEntry(ZipEntry("$ENTRY_AUDIO_DIR$beat"))
                        FileInputStream(beatFile).use { fis -> fis.copyTo(zip) }
                        zip.closeEntry()
                    }
                }
            }
        }
        return VaultStats(draftCount = drafts.size, takeCount = takeCount, totalAudioBytes = audioBytes)
    }

    internal fun restoreArchiveFromStream(inputStream: InputStream): VaultRestoreResult {
        var catalogRaw: String? = null
        var audioRestored = 0

        ZipInputStream(BufferedInputStream(inputStream)).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
                if (!entry.isDirectory) {
                    when {
                        entry.name == ENTRY_CATALOG || entry.name == LEGACY_ENTRY_CATALOG -> {
                            catalogRaw = zip.readBytes().toString(Charsets.UTF_8)
                        }
                        entry.name.startsWith(ENTRY_AUDIO_DIR) -> {
                            val fileName = entry.name.removePrefix(ENTRY_AUDIO_DIR).substringAfterLast('/')
                            if (fileName.isNotBlank()) {
                                val dest = if (fileName.startsWith("beat_")) {
                                    audioFileStore.getAudioFile(fileName).let {
                                        if (it.parentFile?.name == "backing") it
                                        else File(context.filesDir, "backing/$fileName")
                                    }
                                } else {
                                    audioFileStore.getRecordingDestination(fileName)
                                }
                                dest.parentFile?.mkdirs()
                                FileOutputStream(dest).use { fos -> zip.copyTo(fos) }
                                audioRestored++
                            }
                        }
                    }
                }
                zip.closeEntry()
                entry = zip.nextEntry
            }
        }

        val rawManifest = catalogRaw ?: error("Backup archive does not contain a LyricNoter catalog")
        val incomingDrafts = deserializeDraftsCatalog(rawManifest)
        var importedCount = 0
        incomingDrafts.forEach { incoming ->
            val existing = draftStore.getDraftById(incoming.id)
            if (existing == null || incoming.updatedAt > existing.updatedAt) {
                draftStore.upsertDraft(incoming.copy(syncState = SyncState.SYNCED))
                importedCount++
            }
        }

        return VaultRestoreResult(
            draftsImported = importedCount,
            audioFilesRestored = audioRestored
        )
    }

    companion object {
        private const val ENTRY_CATALOG = "lyricnoter_catalog.txt"
        private const val LEGACY_ENTRY_CATALOG = "lyricsnoter_catalog.txt"
        private const val ENTRY_AUDIO_DIR = "recordings/"
        private const val FIELD_SEP = "\u001F"
        private const val RECORD_SEP = "\u001E"

        fun serializeDraftsCatalog(drafts: List<Draft>): String =
            drafts.joinToString(RECORD_SEP) { d ->
                listOf(
                    d.id,
                    escapeField(d.title),
                    escapeField(d.lyrics),
                    d.activeTakeId.orEmpty(),
                    escapeField(encodeTakesJson(d.effectiveTakes)),
                    d.bpm.toString(),
                    d.songKey,
                    d.capo.toString(),
                    if (d.isPinned) "1" else "0",
                    d.createdAt.toString(),
                    d.updatedAt.toString(),
                    escapeField(d.backingFileName.orEmpty()),
                    escapeField(d.backingDisplayName.orEmpty()),
                    d.backingVolume.toString(),
                    escapeField(encodeMarkers(d.markers)),
                    d.fxPreset.name
                ).joinToString(FIELD_SEP)
            }

        fun deserializeDraftsCatalog(raw: String): List<Draft> {
            if (raw.isBlank()) return emptyList()
            return raw.split(RECORD_SEP)
                .filter { it.isNotBlank() }
                .mapNotNull { record ->
                    val cols = record.split(FIELD_SEP)
                    if (cols.size < 11) return@mapNotNull null
                    val id = cols[0].trim()
                    if (id.isEmpty()) return@mapNotNull null
                    val takes = decodeTakesJson(unescapeField(cols[4]))
                    val activeTakeId = cols[3].ifBlank { takes.lastOrNull()?.id }
                    val activeTake = takes.firstOrNull { it.id == activeTakeId } ?: takes.lastOrNull()
                    val backingFile = cols.getOrNull(11)?.let(::unescapeField)?.ifBlank { null }
                    val backingName = cols.getOrNull(12)?.let(::unescapeField)?.ifBlank { null }
                    val backingVol = cols.getOrNull(13)?.toFloatOrNull()?.coerceIn(0f, 1f) ?: 0.65f
                    val markers = cols.getOrNull(14)?.let { decodeMarkers(unescapeField(it)) }.orEmpty()
                    val fx = cols.getOrNull(15)?.let { name ->
                        runCatching { AudioFxPreset.valueOf(name) }.getOrDefault(AudioFxPreset.RAW)
                    } ?: AudioFxPreset.RAW
                    Draft(
                        id = id,
                        title = unescapeField(cols[1]),
                        lyrics = unescapeField(cols[2]),
                        audioFileName = activeTake?.fileName,
                        audioDurationMs = activeTake?.durationMs ?: 0L,
                        waveformSamples = activeTake?.waveformSamples.orEmpty(),
                        takes = takes,
                        activeTakeId = activeTake?.id,
                        backingFileName = backingFile,
                        backingDisplayName = backingName,
                        backingVolume = backingVol,
                        markers = markers,
                        fxPreset = fx,
                        bpm = cols[5].toIntOrNull()?.coerceIn(40, 240) ?: 96,
                        songKey = cols[6].ifBlank { "Am" },
                        capo = cols[7].toIntOrNull()?.coerceIn(0, 12) ?: 0,
                        isPinned = cols[8] == "1",
                        createdAt = cols[9].toLongOrNull() ?: System.currentTimeMillis(),
                        updatedAt = cols[10].toLongOrNull() ?: System.currentTimeMillis(),
                        syncState = SyncState.SYNCED
                    )
                }
        }

        private fun escapeField(value: String): String =
            value
                .replace("\\", "\\\\")
                .replace("\n", "\\n")
                .replace(FIELD_SEP, "\\u001F")
                .replace(RECORD_SEP, "\\u001E")

        private fun unescapeField(value: String): String {
            val out = StringBuilder(value.length)
            var i = 0
            while (i < value.length) {
                val c = value[i]
                if (c == '\\' && i + 1 < value.length) {
                    when (value[i + 1]) {
                        'n' -> {
                            out.append('\n')
                            i += 2
                        }
                        '\\' -> {
                            out.append('\\')
                            i += 2
                        }
                        else -> {
                            out.append(c)
                            i++
                        }
                    }
                } else {
                    out.append(c)
                    i++
                }
            }
            return out.toString()
        }
    }
}
