package com.example.lyricpad.util

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.example.lyricpad.audio.AudioFileStore
import com.example.lyricpad.data.model.Draft

object DraftSharer {
    fun shareDraft(context: Context, draft: Draft, audioFileStore: AudioFileStore) {
        val title = draft.displayTitle()
        val body = buildString {
            append(title)
            if (draft.lyrics.isNotBlank()) {
                append("\n\n")
                append(draft.lyrics.trim())
            }
        }

        val audioFile = draft.effectiveAudioFileName
            ?.let { audioFileStore.getAudioFile(it) }
            ?.takeIf { it.exists() }

        val intent = if (audioFile != null) {
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                audioFile
            )
            Intent(Intent.ACTION_SEND).apply {
                type = "audio/mp4"
                putExtra(Intent.EXTRA_SUBJECT, title)
                putExtra(Intent.EXTRA_TEXT, body)
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        } else {
            Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, title)
                putExtra(Intent.EXTRA_TEXT, body)
            }
        }

        context.startActivity(Intent.createChooser(intent, "Share song idea"))
    }
}
