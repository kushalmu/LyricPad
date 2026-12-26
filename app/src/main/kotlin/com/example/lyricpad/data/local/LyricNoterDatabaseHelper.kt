package com.example.lyricpad.data.local

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.example.lyricpad.data.model.AudioFxPreset
import com.example.lyricpad.data.model.SyncState
import java.io.File

class LyricNoterDatabaseHelper(context: Context) :
    SQLiteOpenHelper(
        prepareMigratedContext(context),
        DATABASE_NAME,
        null,
        DATABASE_VERSION
    ) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE $TABLE_DRAFTS (
                $COL_ID TEXT PRIMARY KEY,
                $COL_TITLE TEXT NOT NULL DEFAULT '',
                $COL_LYRICS TEXT NOT NULL DEFAULT '',
                $COL_AUDIO_FILE_NAME TEXT,
                $COL_AUDIO_DURATION_MS INTEGER NOT NULL DEFAULT 0,
                $COL_WAVEFORM TEXT NOT NULL DEFAULT '',
                $COL_TAKES_JSON TEXT NOT NULL DEFAULT '',
                $COL_ACTIVE_TAKE_ID TEXT,
                $COL_BACKING_FILE_NAME TEXT,
                $COL_BACKING_DISPLAY_NAME TEXT,
                $COL_BACKING_VOLUME REAL NOT NULL DEFAULT 0.65,
                $COL_MARKERS_JSON TEXT NOT NULL DEFAULT '',
                $COL_FX_PRESET TEXT NOT NULL DEFAULT '${AudioFxPreset.RAW.name}',
                $COL_BPM INTEGER NOT NULL DEFAULT 96,
                $COL_SONG_KEY TEXT NOT NULL DEFAULT 'Am',
                $COL_CAPO INTEGER NOT NULL DEFAULT 0,
                $COL_IS_PINNED INTEGER NOT NULL DEFAULT 0,
                $COL_CREATED_AT INTEGER NOT NULL,
                $COL_UPDATED_AT INTEGER NOT NULL,
                $COL_IS_DELETED INTEGER NOT NULL DEFAULT 0,
                $COL_SYNC_STATE TEXT NOT NULL DEFAULT '${SyncState.LOCAL_ONLY.name}'
            )
            """.trimIndent()
        )

        db.execSQL(
            "CREATE INDEX idx_drafts_pinned_updated ON $TABLE_DRAFTS ($COL_IS_DELETED, $COL_IS_PINNED DESC, $COL_UPDATED_AT DESC)"
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) {
            runCatching { db.execSQL("DROP TRIGGER IF EXISTS drafts_ai") }
            runCatching { db.execSQL("DROP TRIGGER IF EXISTS drafts_ad") }
            runCatching { db.execSQL("DROP TRIGGER IF EXISTS drafts_au") }
            runCatching { db.execSQL("DROP TABLE IF EXISTS drafts_fts") }
            runCatching { db.execSQL("ALTER TABLE $TABLE_DRAFTS ADD COLUMN $COL_TAKES_JSON TEXT NOT NULL DEFAULT ''") }
            runCatching { db.execSQL("ALTER TABLE $TABLE_DRAFTS ADD COLUMN $COL_ACTIVE_TAKE_ID TEXT") }
            runCatching { db.execSQL("ALTER TABLE $TABLE_DRAFTS ADD COLUMN $COL_BPM INTEGER NOT NULL DEFAULT 96") }
        }
        if (oldVersion < 3) {
            runCatching { db.execSQL("ALTER TABLE $TABLE_DRAFTS ADD COLUMN $COL_SONG_KEY TEXT NOT NULL DEFAULT 'Am'") }
            runCatching { db.execSQL("ALTER TABLE $TABLE_DRAFTS ADD COLUMN $COL_CAPO INTEGER NOT NULL DEFAULT 0") }
            runCatching {
                db.delete(
                    TABLE_DRAFTS,
                    "$COL_TITLE IN (?, ?) AND $COL_AUDIO_FILE_NAME IS NULL",
                    arrayOf("Rahein (राहें) · Demo", "2AM Roofline")
                )
            }
        }
        if (oldVersion < 4) {
            runCatching { db.execSQL("ALTER TABLE $TABLE_DRAFTS ADD COLUMN $COL_BACKING_FILE_NAME TEXT") }
            runCatching { db.execSQL("ALTER TABLE $TABLE_DRAFTS ADD COLUMN $COL_BACKING_DISPLAY_NAME TEXT") }
            runCatching { db.execSQL("ALTER TABLE $TABLE_DRAFTS ADD COLUMN $COL_BACKING_VOLUME REAL NOT NULL DEFAULT 0.65") }
            runCatching { db.execSQL("ALTER TABLE $TABLE_DRAFTS ADD COLUMN $COL_MARKERS_JSON TEXT NOT NULL DEFAULT ''") }
            runCatching { db.execSQL("ALTER TABLE $TABLE_DRAFTS ADD COLUMN $COL_FX_PRESET TEXT NOT NULL DEFAULT '${AudioFxPreset.RAW.name}'") }
        }
    }

    companion object {
        const val DATABASE_NAME = "lyricnoter.db"
        private const val LEGACY_DATABASE_NAME = "lyricpad.db"
        const val DATABASE_VERSION = 4

        private fun prepareMigratedContext(context: Context): Context {
            val legacyDb = context.getDatabasePath(LEGACY_DATABASE_NAME)
            val currentDb = context.getDatabasePath(DATABASE_NAME)
            if (legacyDb.exists() && !currentDb.exists()) {
                currentDb.parentFile?.mkdirs()
                legacyDb.renameTo(currentDb)
                listOf("-wal", "-shm", "-journal").forEach { suffix ->
                    val legacySidecar = File(legacyDb.path + suffix)
                    if (legacySidecar.exists()) {
                        legacySidecar.renameTo(File(currentDb.path + suffix))
                    }
                }
            }
            return context
        }

        const val TABLE_DRAFTS = "drafts"

        const val COL_ID = "id"
        const val COL_TITLE = "title"
        const val COL_LYRICS = "lyrics"
        const val COL_AUDIO_FILE_NAME = "audio_file_name"
        const val COL_AUDIO_DURATION_MS = "audio_duration_ms"
        const val COL_WAVEFORM = "waveform"
        const val COL_TAKES_JSON = "takes_json"
        const val COL_ACTIVE_TAKE_ID = "active_take_id"
        const val COL_BACKING_FILE_NAME = "backing_file_name"
        const val COL_BACKING_DISPLAY_NAME = "backing_display_name"
        const val COL_BACKING_VOLUME = "backing_volume"
        const val COL_MARKERS_JSON = "markers_json"
        const val COL_FX_PRESET = "fx_preset"
        const val COL_BPM = "bpm"
        const val COL_SONG_KEY = "song_key"
        const val COL_CAPO = "capo"
        const val COL_IS_PINNED = "is_pinned"
        const val COL_CREATED_AT = "created_at"
        const val COL_UPDATED_AT = "updated_at"
        const val COL_IS_DELETED = "is_deleted"
        const val COL_SYNC_STATE = "sync_state"
    }
}
