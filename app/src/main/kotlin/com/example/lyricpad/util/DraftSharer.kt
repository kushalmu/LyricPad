package com.example.lyricpad.util

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import com.example.lyricpad.audio.AudioFileStore
import com.example.lyricpad.data.model.Draft
import com.example.lyricpad.data.model.formatClockDurationMs
import java.io.File
import java.io.FileOutputStream

object DraftSharer {

    fun copyToClipboard(context: Context, draft: Draft) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val text = formatPlainLyrics(draft)
        clipboard.setPrimaryClip(ClipData.newPlainText(draft.displayTitle(), text))
    }

    fun shareLyricsOnly(context: Context, draft: Draft) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, draft.displayTitle())
            putExtra(Intent.EXTRA_TEXT, formatPlainLyrics(draft))
        }
        context.startActivity(Intent.createChooser(intent, "Share lyrics"))
    }

    fun shareDraft(context: Context, draft: Draft, audioFileStore: AudioFileStore) {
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
                putExtra(Intent.EXTRA_SUBJECT, draft.displayTitle())
                putExtra(Intent.EXTRA_TEXT, formatPlainLyrics(draft))
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        } else {
            Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, draft.displayTitle())
                putExtra(Intent.EXTRA_TEXT, formatPlainLyrics(draft))
            }
        }

        context.startActivity(Intent.createChooser(intent, "Share song idea"))
    }

    fun exportTxtSheet(context: Context, draft: Draft) {
        val exportsDir = File(context.filesDir, "exports").apply { if (!exists()) mkdirs() }
        val safeName = draft.displayTitle()
            .replace(Regex("[^a-zA-Z0-9._-]"), "_")
            .take(36)
            .ifBlank { "LyricNoter_Draft" }
        val outFile = File(exportsDir, "$safeName.txt")

        val content = buildString {
            appendLine(draft.displayTitle())
            appendLine("Key: ${draft.songKey}  |  Capo: ${draft.capo}  |  Tempo: ${draft.bpm} BPM")
            if (draft.hasAudio) {
                appendLine("Audio Take Duration: ${formatClockDurationMs(draft.effectiveAudioDurationMs)}")
            }
            appendLine("—".repeat(32))
            appendLine()
            append(draft.lyrics.trim())
            appendLine()
            appendLine()
            append("Exported from LyricNoter")
        }
        outFile.writeText(content)

        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "${draft.displayTitle()}.txt")
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Export .txt sheet"))
    }

    fun shareLyricCardPng(context: Context, draft: Draft) {
        val exportsDir = File(context.filesDir, "exports").apply { if (!exists()) mkdirs() }
        val outFile = File(exportsDir, "lyric_card_${System.currentTimeMillis()}.png")

        val bitmap = renderMonochromeCardBitmap(draft)
        FileOutputStream(outFile).use { stream ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
        }
        bitmap.recycle()

        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share monochrome lyric card"))
    }

    private fun formatPlainLyrics(draft: Draft): String = buildString {
        append(draft.displayTitle())
        append("\n")
        append("${draft.songKey} · ${draft.bpm} BPM")
        if (draft.capo > 0) append(" · Capo ${draft.capo}")
        if (draft.lyrics.isNotBlank()) {
            append("\n\n")
            append(draft.lyrics.trim())
        }
    }

    private fun renderMonochromeCardBitmap(draft: Draft): Bitmap {
        val width = 1080
        val height = 1350
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // Alabaster canvas
        canvas.drawColor(Color.parseColor("#F2F2F0"))

        val cardRect = RectF(64f, 64f, width - 64f, height - 64f)
        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FFFFFF")
            style = Paint.Style.FILL
        }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#DCDCD8")
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        canvas.drawRoundRect(cardRect, 48f, 48f, cardPaint)
        canvas.drawRoundRect(cardRect, 48f, 48f, borderPaint)

        // Top jet-black pill badge
        val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#0A0A0A") }
        val pillRect = RectF(128f, 130f, 480f, 198f)
        canvas.drawRoundRect(pillRect, 34f, 34f, pillPaint)

        val pillTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 28f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        canvas.drawText("${draft.songKey} · ${draft.bpm} BPM", 162f, 174f, pillTextPaint)

        // Amber dot
        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#F2B705") }
        canvas.drawCircle(width - 150f, 164f, 12f, dotPaint)

        // Title
        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#101010")
            textSize = 60f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val titleLayout = StaticLayout.Builder
            .obtain(draft.displayTitle(), 0, draft.displayTitle().length, titlePaint, width - 256)
            .setMaxLines(2)
            .build()
        canvas.save()
        canvas.translate(128f, 250f)
        titleLayout.draw(canvas)
        canvas.restore()

        // Lyrics body
        val snippet = draft.lyrics.trim().ifBlank { "Captured in LyricNoter" }
        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#2B2B29")
            textSize = 40f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val bodyLayout = StaticLayout.Builder
            .obtain(snippet, 0, snippet.length, bodyPaint, width - 256)
            .setLineSpacing(18f, 1.15f)
            .setMaxLines(13)
            .build()
        canvas.save()
        canvas.translate(128f, 430f)
        bodyLayout.draw(canvas)
        canvas.restore()

        // Decorative capsule waveform at bottom
        val waveSamples = draft.effectiveWaveform.ifEmpty {
            listOf(18, 36, 62, 48, 84, 52, 30, 74, 90, 56, 38, 66, 44, 28, 60, 40)
        }
        val wavePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#0A0A0A") }
        val startX = 128f
        val baseY = height - 180f
        val slot = (width - 256f) / waveSamples.size
        waveSamples.forEachIndexed { idx, amp ->
            val h = 14f + (amp / 100f) * 58f
            val x = startX + idx * slot
            canvas.drawRoundRect(
                RectF(x, baseY - h / 2f, x + (slot * 0.55f).coerceAtLeast(6f), baseY + h / 2f),
                6f,
                6f,
                wavePaint
            )
        }

        // Minimal LyricNoter emblem next to wordmark
        val logoInk = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#101010") }
        val logoDot = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#F2B705") }
        val markY = height - 134f
        canvas.drawRoundRect(RectF(128f, markY, 134f, markY + 32f), 3f, 3f, logoInk)
        canvas.drawRoundRect(RectF(139f, markY + 7f, 145f, markY + 32f), 3f, 3f, logoInk)
        canvas.drawRoundRect(RectF(150f, markY + 3f, 156f, markY + 28f), 3f, 3f, logoInk)
        canvas.drawCircle(164f, markY + 4f, 3.5f, logoDot)
        canvas.drawRoundRect(RectF(161f, markY + 12f, 167f, markY + 27f), 3f, 3f, logoInk)

        val brandPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#70706B")
            textSize = 28f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        canvas.drawText("LYRICNOTER · OFFLINE STUDIO", 184f, height - 108f, brandPaint)

        return bitmap
    }
}
