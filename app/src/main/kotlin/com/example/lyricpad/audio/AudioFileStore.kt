package com.example.lyricpad.audio

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

class AudioFileStore(private val context: Context) {
    private val recordingsDir: File = File(context.filesDir, "recordings").apply {
        if (!exists()) mkdirs()
    }

    private val backingDir: File = File(context.filesDir, "backing").apply {
        if (!exists()) mkdirs()
    }

    fun getAudioFile(fileName: String): File {
        val inBacking = File(backingDir, fileName)
        if (inBacking.exists()) return inBacking
        return File(recordingsDir, fileName)
    }

    fun getRecordingDestination(fileName: String): File {
        if (!recordingsDir.exists()) recordingsDir.mkdirs()
        return File(recordingsDir, fileName)
    }

    fun createPendingTempFile(): File {
        if (!recordingsDir.exists()) recordingsDir.mkdirs()
        return File(recordingsDir, "pending_${UUID.randomUUID()}.m4a.tmp")
    }

    fun commitTempRecording(tempFile: File, draftId: String): String? {
        if (!tempFile.exists() || tempFile.length() == 0L) {
            tempFile.delete()
            return null
        }
        val finalName = "draft_${draftId}_${System.currentTimeMillis()}.m4a"
        val destFile = File(recordingsDir, finalName)
        val moved = tempFile.renameTo(destFile)
        if (moved) return finalName

        return try {
            tempFile.copyTo(destFile, overwrite = true)
            tempFile.delete()
            finalName
        } catch (_: Exception) {
            null
        }
    }

    fun importBackingTrackFromUri(draftId: String, uri: Uri): Pair<String, String>? {
        if (!backingDir.exists()) backingDir.mkdirs()
        val displayName = resolveDisplayName(uri) ?: "Backing Beat"
        val ext = displayName.substringAfterLast('.', "mp3").lowercase().take(5).ifBlank { "mp3" }
        val fileName = "beat_${draftId}_${System.currentTimeMillis()}.$ext"
        val dest = File(backingDir, fileName)

        return runCatching {
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(dest).use { output ->
                    input.copyTo(output)
                }
            } ?: run {
                dest.delete()
                return null
            }
            if (dest.length() == 0L) {
                dest.delete()
                return null
            }
            fileName to displayName
        }.onFailure {
            dest.delete()
        }.getOrNull()
    }

    fun deleteAudioFile(fileName: String?) {
        if (fileName.isNullOrBlank()) return
        val recFile = File(recordingsDir, fileName)
        if (recFile.exists()) recFile.delete()
        val beatFile = File(backingDir, fileName)
        if (beatFile.exists()) beatFile.delete()
    }

    fun cleanupOrphanedFiles(referencedAudioFiles: Set<String>) {
        recordingsDir.listFiles()?.forEach { file ->
            val isTemp = file.name.endsWith(".tmp")
            val isOrphanedAudio = file.name.endsWith(".m4a") && file.name !in referencedAudioFiles
            if (isTemp || isOrphanedAudio) {
                file.delete()
            }
        }
        backingDir.listFiles()?.forEach { file ->
            if (file.name !in referencedAudioFiles) {
                file.delete()
            }
        }
    }

    private fun resolveDisplayName(uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            }
        }.getOrNull()
    }
}
