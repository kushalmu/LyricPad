package com.example.lyricpad.util

import android.content.ActivityNotFoundException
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

    fun shareLyricsOnly(context: Context, draft: Draft): Boolean {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, draft.displayTitle())
            putExtra(Intent.EXTRA_TEXT, formatPlainLyrics(draft))
        }
        return launchChooserSafely(context, intent, "Share lyrics")
    }

    fun shareDraft(context: Context, draft: Draft, audioFileStore: AudioFileStore): Boolean {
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
                clipData = ClipData.newRawUri(draft.displayTitle(), uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        } else {
            Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, draft.displayTitle())
                putExtra(Intent.EXTRA_TEXT, formatPlainLyrics(draft))
            }
        }

        return launchChooserSafely(context, intent, "Share song idea")
    }

    fun exportTxtSheet(context: Context, draft: Draft): Boolean {
        val exportsDir = prepareExportsDir(context)
        val safeName = sanitizeExportFileName(draft.displayTitle())
        val outFile = File(exportsDir, "$safeName.txt")
        outFile.writeText(buildTxtSheetContent(draft))

        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "$safeName.txt")
            putExtra(Intent.EXTRA_STREAM, uri)
            clipData = ClipData.newRawUri("$safeName.txt", uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return launchChooserSafely(context, intent, "Export .txt sheet")
    }

    fun shareLyricCardPng(context: Context, draft: Draft): Boolean {
        val exportsDir = prepareExportsDir(context)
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
            clipData = ClipData.newRawUri("Lyric Card", uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return launchChooserSafely(context, intent, "Share monochrome lyric card")
    }

    internal fun sanitizeExportFileName(rawTitle: String): String =
        rawTitle
            .trim()
            .replace(Regex("[\\\\/:*?\"<>|\\s]+"), "_")
            .trim('_')
            .take(40)
            .ifBlank { "LyricNoter_Draft" }

    internal fun buildTxtSheetContent(draft: Draft): String = buildString {
        appendLine(draft.displayTitle())
        appendLine("Key: ${draft.songKey}  |  Capo: ${draft.capo}  |  Tempo: ${draft.bpm} BPM")
        if (draft.hasAudio) {
            appendLine("Audio Take Duration: ${formatClockDurationMs(draft.effectiveAudioDurationMs)}")
        }
        if (draft.hasBackingTrack && !draft.backingDisplayName.isNullOrBlank()) {
            appendLine("Backing Beat: ${draft.backingDisplayName}")
        }
        appendLine("—".repeat(32))
        appendLine()
        append(draft.lyrics.trim())
        appendLine()
        appendLine()
        append("Exported from LyricNoter")
    }

    internal fun formatPlainLyrics(draft: Draft): String = buildString {
        append(draft.displayTitle())
        append("\n")
        append("${draft.songKey} · ${draft.bpm} BPM")
        if (draft.capo > 0) append(" · Capo ${draft.capo}")
        if (draft.lyrics.isNotBlank()) {
            append("\n\n")
            append(draft.lyrics.trim())
        }
    }

    private fun prepareExportsDir(context: Context): File {
        val exportsDir = File(context.filesDir, "exports").apply { if (!exists()) mkdirs() }
        val cutoffMs = System.currentTimeMillis() - 24L * 60L * 60L * 1000L
        exportsDir.listFiles()?.forEach { file ->
            if (file.lastModified() < cutoffMs) {
                file.delete()
            }
        }
        return exportsDir
    }

    private fun launchChooserSafely(context: Context, intent: Intent, title: String): Boolean {
        return try {
            val chooser = Intent.createChooser(intent, title).apply {
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(chooser)
            true
        } catch (_: ActivityNotFoundException) {
            false
        } catch (_: SecurityException) {
            false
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

        // Top jet-black pill badge measured dynamically to fit long key/BPM text
        val badgeText = "${draft.songKey} · ${draft.bpm} BPM"
        val pillTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 28f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#0A0A0A") }
        val pillRight = (128f + pillTextPaint.measureText(badgeText) + 68f).coerceAtMost(width - 200f)
        val pillRect = RectF(128f, 130f, pillRight, 198f)
        canvas.drawRoundRect(pillRect, 34f, 34f, pillPaint)
        canvas.drawText(badgeText, 162f, 174f, pillTextPaint)

        // Signal dot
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

        // Lyrics body dynamically placed below multi-line titles
        val bodyStartY = maxOf(430f, 250f + titleLayout.height + 36f)
        val snippet = draft.lyrics.trim().ifBlank { "Captured in LyricNoter" }
        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#2B2B29")
            textSize = 40f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val bodyLayout = StaticLayout.Builder
            .obtain(snippet, 0, snippet.length, bodyPaint, width - 256)
            .setLineSpacing(18f, 1.15f)
            .setMaxLines(12)
            .build()
        canvas.save()
        canvas.translate(128f, bodyStartY)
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
