package com.example.lyricpad.audio

import android.content.Context
import java.io.File
import java.util.UUID

class AudioFileStore(context: Context) {
    private val recordingsDir: File = File(context.filesDir, "recordings").apply {
        if (!exists()) mkdirs()
    }

    fun getAudioFile(fileName: String): File = File(recordingsDir, fileName)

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

    fun deleteAudioFile(fileName: String?) {
        if (fileName.isNullOrBlank()) return
        val file = File(recordingsDir, fileName)
        if (file.exists()) {
            file.delete()
        }
    }

    fun cleanupOrphanedFiles(referencedAudioFiles: Set<String>) {
        val files = recordingsDir.listFiles() ?: return
        for (file in files) {
            val isTemp = file.name.endsWith(".tmp")
            val isOrphanedAudio = file.name.endsWith(".m4a") && file.name !in referencedAudioFiles
            if (isTemp || isOrphanedAudio) {
                file.delete()
            }
        }
    }
}
