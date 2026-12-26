package com.example.lyricpad.data.local

import android.content.ContentValues
import android.database.Cursor
import com.example.lyricpad.data.DraftStore
import com.example.lyricpad.data.local.LyricNoterDatabaseHelper.Companion.COL_ACTIVE_TAKE_ID
import com.example.lyricpad.data.local.LyricNoterDatabaseHelper.Companion.COL_AUDIO_DURATION_MS
import com.example.lyricpad.data.local.LyricNoterDatabaseHelper.Companion.COL_AUDIO_FILE_NAME
import com.example.lyricpad.data.local.LyricNoterDatabaseHelper.Companion.COL_BACKING_DISPLAY_NAME
import com.example.lyricpad.data.local.LyricNoterDatabaseHelper.Companion.COL_BACKING_FILE_NAME
import com.example.lyricpad.data.local.LyricNoterDatabaseHelper.Companion.COL_BACKING_VOLUME
import com.example.lyricpad.data.local.LyricNoterDatabaseHelper.Companion.COL_BPM
import com.example.lyricpad.data.local.LyricNoterDatabaseHelper.Companion.COL_CAPO
import com.example.lyricpad.data.local.LyricNoterDatabaseHelper.Companion.COL_CREATED_AT
import com.example.lyricpad.data.local.LyricNoterDatabaseHelper.Companion.COL_FX_PRESET
import com.example.lyricpad.data.local.LyricNoterDatabaseHelper.Companion.COL_ID
import com.example.lyricpad.data.local.LyricNoterDatabaseHelper.Companion.COL_IS_DELETED
import com.example.lyricpad.data.local.LyricNoterDatabaseHelper.Companion.COL_IS_PINNED
import com.example.lyricpad.data.local.LyricNoterDatabaseHelper.Companion.COL_LYRICS
import com.example.lyricpad.data.local.LyricNoterDatabaseHelper.Companion.COL_MARKERS_JSON
import com.example.lyricpad.data.local.LyricNoterDatabaseHelper.Companion.COL_SONG_KEY
import com.example.lyricpad.data.local.LyricNoterDatabaseHelper.Companion.COL_SYNC_STATE
import com.example.lyricpad.data.local.LyricNoterDatabaseHelper.Companion.COL_TAKES_JSON
import com.example.lyricpad.data.local.LyricNoterDatabaseHelper.Companion.COL_TITLE
import com.example.lyricpad.data.local.LyricNoterDatabaseHelper.Companion.COL_UPDATED_AT
import com.example.lyricpad.data.local.LyricNoterDatabaseHelper.Companion.COL_WAVEFORM
import com.example.lyricpad.data.local.LyricNoterDatabaseHelper.Companion.TABLE_DRAFTS
import com.example.lyricpad.data.model.AudioFxPreset
import com.example.lyricpad.data.model.Draft
import com.example.lyricpad.data.model.SyncState
import com.example.lyricpad.data.model.decodeMarkers
import com.example.lyricpad.data.model.decodeTakesJson
import com.example.lyricpad.data.model.decodeWaveform
import com.example.lyricpad.data.model.encodeMarkers
import com.example.lyricpad.data.model.encodeTakesJson
import com.example.lyricpad.data.model.encodeWaveform

class SqliteDraftStore(
    private val dbHelper: LyricNoterDatabaseHelper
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
        val sql = """
            SELECT *
            FROM $TABLE_DRAFTS
            WHERE $COL_IS_DELETED = 0
              AND (
                  $COL_TITLE LIKE ? ESCAPE '\'
                  OR $COL_LYRICS LIKE ? ESCAPE '\'
                  OR $COL_SONG_KEY LIKE ? ESCAPE '\'
              )
            ORDER BY $COL_IS_PINNED DESC, $COL_UPDATED_AT DESC
        """.trimIndent()

        return db.rawQuery(sql, arrayOf(likePattern, likePattern, likePattern)).use(::readAllDrafts)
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
        val activeTake = draft.activeTake
        val values = ContentValues().apply {
            put(COL_ID, draft.id)
            put(COL_TITLE, draft.title)
            put(COL_LYRICS, draft.lyrics)
            if (activeTake != null) {
                put(COL_AUDIO_FILE_NAME, activeTake.fileName)
                put(COL_AUDIO_DURATION_MS, activeTake.durationMs)
                put(COL_WAVEFORM, encodeWaveform(activeTake.waveformSamples))
            } else {
                putNull(COL_AUDIO_FILE_NAME)
                put(COL_AUDIO_DURATION_MS, 0L)
                put(COL_WAVEFORM, "")
            }
            put(COL_TAKES_JSON, encodeTakesJson(draft.effectiveTakes))
            if (draft.activeTakeId != null) {
                put(COL_ACTIVE_TAKE_ID, draft.activeTakeId)
            } else {
                putNull(COL_ACTIVE_TAKE_ID)
            }
            if (draft.backingFileName != null) {
                put(COL_BACKING_FILE_NAME, draft.backingFileName)
            } else {
                putNull(COL_BACKING_FILE_NAME)
            }
            if (draft.backingDisplayName != null) {
                put(COL_BACKING_DISPLAY_NAME, draft.backingDisplayName)
            } else {
                putNull(COL_BACKING_DISPLAY_NAME)
            }
            put(COL_BACKING_VOLUME, draft.backingVolume.coerceIn(0f, 1f))
            put(COL_MARKERS_JSON, encodeMarkers(draft.markers))
            put(COL_FX_PRESET, draft.fxPreset.name)
            put(COL_BPM, draft.bpm)
            put(COL_SONG_KEY, draft.songKey)
            put(COL_CAPO, draft.capo)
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
        val result = mutableSetOf<String>()
        getAllActiveDrafts().forEach { draft ->
            draft.effectiveTakes.forEach { take ->
                if (take.fileName.isNotBlank()) result.add(take.fileName)
            }
            draft.backingFileName?.takeIf { it.isNotBlank() }?.let(result::add)
        }
        return result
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
        val fxRaw = cursor.getString(cursor.getColumnIndexOrThrow(COL_FX_PRESET))
        val fxPreset = runCatching { AudioFxPreset.valueOf(fxRaw) }.getOrDefault(AudioFxPreset.RAW)
        val legacyFileName = cursor.getString(cursor.getColumnIndexOrThrow(COL_AUDIO_FILE_NAME))
        val legacyDuration = cursor.getLong(cursor.getColumnIndexOrThrow(COL_AUDIO_DURATION_MS))
        val legacyWaveform = decodeWaveform(cursor.getString(cursor.getColumnIndexOrThrow(COL_WAVEFORM)))
        val takes = decodeTakesJson(cursor.getString(cursor.getColumnIndexOrThrow(COL_TAKES_JSON)))
        val activeTakeId = cursor.getString(cursor.getColumnIndexOrThrow(COL_ACTIVE_TAKE_ID))
        val backingFileName = cursor.getString(cursor.getColumnIndexOrThrow(COL_BACKING_FILE_NAME))
        val backingDisplayName = cursor.getString(cursor.getColumnIndexOrThrow(COL_BACKING_DISPLAY_NAME))
        val backingVolume = cursor.getFloat(cursor.getColumnIndexOrThrow(COL_BACKING_VOLUME)).coerceIn(0f, 1f)
        val markers = decodeMarkers(cursor.getString(cursor.getColumnIndexOrThrow(COL_MARKERS_JSON)))
        val bpm = cursor.getInt(cursor.getColumnIndexOrThrow(COL_BPM)).coerceIn(40, 240)
        val songKey = cursor.getString(cursor.getColumnIndexOrThrow(COL_SONG_KEY)).orEmpty().ifBlank { "Am" }
        val capo = cursor.getInt(cursor.getColumnIndexOrThrow(COL_CAPO)).coerceIn(0, 12)

        return Draft(
            id = cursor.getString(cursor.getColumnIndexOrThrow(COL_ID)),
            title = cursor.getString(cursor.getColumnIndexOrThrow(COL_TITLE)).orEmpty(),
            lyrics = cursor.getString(cursor.getColumnIndexOrThrow(COL_LYRICS)).orEmpty(),
            audioFileName = legacyFileName,
            audioDurationMs = legacyDuration,
            waveformSamples = legacyWaveform,
            takes = takes,
            activeTakeId = activeTakeId,
            backingFileName = backingFileName,
            backingDisplayName = backingDisplayName,
            backingVolume = backingVolume,
            markers = markers,
            fxPreset = fxPreset,
            bpm = bpm,
            songKey = songKey,
            capo = capo,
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

    companion object {
        private val ALL_COLUMNS = arrayOf(
            COL_ID,
            COL_TITLE,
            COL_LYRICS,
            COL_AUDIO_FILE_NAME,
            COL_AUDIO_DURATION_MS,
            COL_WAVEFORM,
            COL_TAKES_JSON,
            COL_ACTIVE_TAKE_ID,
            COL_BACKING_FILE_NAME,
            COL_BACKING_DISPLAY_NAME,
            COL_BACKING_VOLUME,
            COL_MARKERS_JSON,
            COL_FX_PRESET,
            COL_BPM,
            COL_SONG_KEY,
            COL_CAPO,
            COL_IS_PINNED,
            COL_CREATED_AT,
            COL_UPDATED_AT,
            COL_IS_DELETED,
            COL_SYNC_STATE
        )
    }
}
