package com.example.lyricpad.data.local

import android.content.ContentValues
import android.database.Cursor
import com.example.lyricpad.data.DraftStore
import com.example.lyricpad.data.local.LyricPadDatabaseHelper.Companion.COL_AUDIO_DURATION_MS
import com.example.lyricpad.data.local.LyricPadDatabaseHelper.Companion.COL_AUDIO_FILE_NAME
import com.example.lyricpad.data.local.LyricPadDatabaseHelper.Companion.COL_CREATED_AT
import com.example.lyricpad.data.local.LyricPadDatabaseHelper.Companion.COL_ID
import com.example.lyricpad.data.local.LyricPadDatabaseHelper.Companion.COL_IS_DELETED
import com.example.lyricpad.data.local.LyricPadDatabaseHelper.Companion.COL_IS_PINNED
import com.example.lyricpad.data.local.LyricPadDatabaseHelper.Companion.COL_LYRICS
import com.example.lyricpad.data.local.LyricPadDatabaseHelper.Companion.COL_SYNC_STATE
import com.example.lyricpad.data.local.LyricPadDatabaseHelper.Companion.COL_TITLE
import com.example.lyricpad.data.local.LyricPadDatabaseHelper.Companion.COL_UPDATED_AT
import com.example.lyricpad.data.local.LyricPadDatabaseHelper.Companion.COL_WAVEFORM
import com.example.lyricpad.data.local.LyricPadDatabaseHelper.Companion.TABLE_DRAFTS
import com.example.lyricpad.data.local.LyricPadDatabaseHelper.Companion.TABLE_DRAFTS_FTS
import com.example.lyricpad.data.model.Draft
import com.example.lyricpad.data.model.SyncState
import com.example.lyricpad.data.model.decodeWaveform
import com.example.lyricpad.data.model.encodeWaveform

class SqliteDraftStore(
    private val dbHelper: LyricPadDatabaseHelper
) : DraftStore {

    override fun getAllActiveDrafts(): List<Draft> {
        val db = dbHelper.readableDatabase
        val cursor = db.query(
            TABLE_DRAFTS,
            ALL_COLUMNS,
            "$COL_IS_DELETED = 0",
            null,
            null,
            null,
            "$COL_IS_PINNED DESC, $COL_UPDATED_AT DESC"
        )
        return cursor.use(::readAllDrafts)
    }

    override fun searchActiveDrafts(query: String): List<Draft> {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return getAllActiveDrafts()

        val db = dbHelper.readableDatabase
        val likePattern = "%${escapeLike(trimmed)}%"
        val ftsQuery = buildFtsPrefixQuery(trimmed)

        val sql = if (ftsQuery != null) {
            """
            SELECT DISTINCT d.*
            FROM $TABLE_DRAFTS d
            LEFT JOIN $TABLE_DRAFTS_FTS fts ON d.rowid = fts.docid
            WHERE d.$COL_IS_DELETED = 0
              AND (
                  fts.$TABLE_DRAFTS_FTS MATCH ?
                  OR d.$COL_TITLE LIKE ? ESCAPE '\'
                  OR d.$COL_LYRICS LIKE ? ESCAPE '\'
              )
            ORDER BY d.$COL_IS_PINNED DESC, d.$COL_UPDATED_AT DESC
            """.trimIndent()
        } else {
            """
            SELECT *
            FROM $TABLE_DRAFTS
            WHERE $COL_IS_DELETED = 0
              AND ($COL_TITLE LIKE ? ESCAPE '\' OR $COL_LYRICS LIKE ? ESCAPE '\')
            ORDER BY $COL_IS_PINNED DESC, $COL_UPDATED_AT DESC
            """.trimIndent()
        }

        val args = if (ftsQuery != null) {
            arrayOf(ftsQuery, likePattern, likePattern)
        } else {
            arrayOf(likePattern, likePattern)
        }

        return db.rawQuery(sql, args).use(::readAllDrafts)
    }

    override fun getDraftById(id: String): Draft? {
        val db = dbHelper.readableDatabase
        val cursor = db.query(
            TABLE_DRAFTS,
            ALL_COLUMNS,
            "$COL_ID = ? AND $COL_IS_DELETED = 0",
            arrayOf(id),
            null,
            null,
            null
        )
        return cursor.use {
            if (it.moveToFirst()) readDraft(it) else null
        }
    }

    override fun upsertDraft(draft: Draft) {
        val db = dbHelper.writableDatabase
        val values = ContentValues().apply {
            put(COL_ID, draft.id)
            put(COL_TITLE, draft.title)
            put(COL_LYRICS, draft.lyrics)
            if (draft.audioFileName != null) {
                put(COL_AUDIO_FILE_NAME, draft.audioFileName)
            } else {
                putNull(COL_AUDIO_FILE_NAME)
            }
            put(COL_AUDIO_DURATION_MS, draft.audioDurationMs)
            put(COL_WAVEFORM, encodeWaveform(draft.waveformSamples))
            put(COL_IS_PINNED, if (draft.isPinned) 1 else 0)
            put(COL_CREATED_AT, draft.createdAt)
            put(COL_UPDATED_AT, draft.updatedAt)
            put(COL_IS_DELETED, if (draft.isDeleted) 1 else 0)
            put(COL_SYNC_STATE, draft.syncState.name)
        }

        val updatedRows = db.update(
            TABLE_DRAFTS,
            values,
            "$COL_ID = ?",
            arrayOf(draft.id)
        )
        if (updatedRows == 0) {
            db.insertOrThrow(TABLE_DRAFTS, null, values)
        }
    }

    override fun deleteDraftPermanently(id: String) {
        val db = dbHelper.writableDatabase
        db.delete(TABLE_DRAFTS, "$COL_ID = ?", arrayOf(id))
    }

    override fun getAllReferencedAudioFiles(): Set<String> {
        val db = dbHelper.readableDatabase
        val cursor = db.query(
            TABLE_DRAFTS,
            arrayOf(COL_AUDIO_FILE_NAME),
            "$COL_AUDIO_FILE_NAME IS NOT NULL AND $COL_AUDIO_FILE_NAME != ''",
            null,
            null,
            null,
            null
        )
        return cursor.use {
            val result = mutableSetOf<String>()
            while (it.moveToNext()) {
                it.getString(0)?.takeIf { name -> name.isNotBlank() }?.let(result::add)
            }
            result
        }
    }

    private fun readAllDrafts(cursor: Cursor): List<Draft> {
        val items = ArrayList<Draft>(cursor.count)
        while (cursor.moveToNext()) {
            items.add(readDraft(cursor))
        }
        return items
    }

    private fun readDraft(cursor: Cursor): Draft {
        val syncRaw = cursor.getString(cursor.getColumnIndexOrThrow(COL_SYNC_STATE))
        val syncState = runCatching { SyncState.valueOf(syncRaw) }.getOrDefault(SyncState.LOCAL_ONLY)
        return Draft(
            id = cursor.getString(cursor.getColumnIndexOrThrow(COL_ID)),
            title = cursor.getString(cursor.getColumnIndexOrThrow(COL_TITLE)).orEmpty(),
            lyrics = cursor.getString(cursor.getColumnIndexOrThrow(COL_LYRICS)).orEmpty(),
            audioFileName = cursor.getString(cursor.getColumnIndexOrThrow(COL_AUDIO_FILE_NAME)),
            audioDurationMs = cursor.getLong(cursor.getColumnIndexOrThrow(COL_AUDIO_DURATION_MS)),
            waveformSamples = decodeWaveform(cursor.getString(cursor.getColumnIndexOrThrow(COL_WAVEFORM))),
            isPinned = cursor.getInt(cursor.getColumnIndexOrThrow(COL_IS_PINNED)) == 1,
            createdAt = cursor.getLong(cursor.getColumnIndexOrThrow(COL_CREATED_AT)),
            updatedAt = cursor.getLong(cursor.getColumnIndexOrThrow(COL_UPDATED_AT)),
            isDeleted = cursor.getInt(cursor.getColumnIndexOrThrow(COL_IS_DELETED)) == 1,
            syncState = syncState
        )
    }

    private fun escapeLike(input: String): String =
        input
            .replace("\\", "\\\\")
            .replace("%", "\\%")
            .replace("_", "\\_")

    private fun buildFtsPrefixQuery(rawQuery: String): String? {
        val tokens = rawQuery
            .split(Regex("\\s+"))
            .map { token -> token.filter { it.isLetterOrDigit() } }
            .filter { it.isNotEmpty() }
        if (tokens.isEmpty()) return null
        return tokens.joinToString(" ") { "$it*" }
    }

    companion object {
        private val ALL_COLUMNS = arrayOf(
            COL_ID,
            COL_TITLE,
            COL_LYRICS,
            COL_AUDIO_FILE_NAME,
            COL_AUDIO_DURATION_MS,
            COL_WAVEFORM,
            COL_IS_PINNED,
            COL_CREATED_AT,
            COL_UPDATED_AT,
            COL_IS_DELETED,
            COL_SYNC_STATE
        )
    }
}
