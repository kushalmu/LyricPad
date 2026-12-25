package com.example.lyricpad.data.local

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.example.lyricpad.data.model.SyncState
import java.util.UUID

class LyricPadDatabaseHelper(context: Context) :
    SQLiteOpenHelper(context, DATABASE_NAME, null, DATABASE_VERSION) {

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

        db.execSQL(
            """
            CREATE VIRTUAL TABLE $TABLE_DRAFTS_FTS USING fts4(
                content='$TABLE_DRAFTS',
                $COL_TITLE,
                $COL_LYRICS,
                tokenize=unicode61
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TRIGGER drafts_ai AFTER INSERT ON $TABLE_DRAFTS BEGIN
                INSERT INTO $TABLE_DRAFTS_FTS(docid, $COL_TITLE, $COL_LYRICS)
                VALUES (new.rowid, new.$COL_TITLE, new.$COL_LYRICS);
            END
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TRIGGER drafts_ad AFTER DELETE ON $TABLE_DRAFTS BEGIN
                INSERT INTO $TABLE_DRAFTS_FTS($TABLE_DRAFTS_FTS, docid, $COL_TITLE, $COL_LYRICS)
                VALUES ('delete', old.rowid, old.$COL_TITLE, old.$COL_LYRICS);
            END
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TRIGGER drafts_au AFTER UPDATE ON $TABLE_DRAFTS BEGIN
                INSERT INTO $TABLE_DRAFTS_FTS($TABLE_DRAFTS_FTS, docid, $COL_TITLE, $COL_LYRICS)
                VALUES ('delete', old.rowid, old.$COL_TITLE, old.$COL_LYRICS);
                INSERT INTO $TABLE_DRAFTS_FTS(docid, $COL_TITLE, $COL_LYRICS)
                VALUES (new.rowid, new.$COL_TITLE, new.$COL_LYRICS);
            END
            """.trimIndent()
        )

        seedStarterDrafts(db)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // Future schema migrations go here cleanly without dropping user drafts.
    }

    private fun seedStarterDrafts(db: SQLiteDatabase) {
        val now = System.currentTimeMillis()
        val starters = listOf(
            StarterSeed(
                title = "Rahein (राहें) · Demo Idea",
                lyrics = "Khamosh galiyon mein\nचाँदनी भी ठहर गई है आज\nHold the chorus on F#m — hum the bridge softly before the beat drops.",
                isPinned = true,
                offsetMs = 0L
            ),
            StarterSeed(
                title = "2AM Roofline",
                lyrics = "Streetlights hum in 4/4 time\nCoffee's cold, the hook feels right\nTap Record below while reading these lines to keep melody and words together.",
                isPinned = false,
                offsetMs = 3_600_000L
            )
        )

        starters.forEach { seed ->
            val values = ContentValues().apply {
                put(COL_ID, UUID.randomUUID().toString())
                put(COL_TITLE, seed.title)
                put(COL_LYRICS, seed.lyrics)
                putNull(COL_AUDIO_FILE_NAME)
                put(COL_AUDIO_DURATION_MS, 0L)
                put(COL_WAVEFORM, "")
                put(COL_IS_PINNED, if (seed.isPinned) 1 else 0)
                put(COL_CREATED_AT, now - seed.offsetMs)
                put(COL_UPDATED_AT, now - seed.offsetMs)
                put(COL_IS_DELETED, 0)
                put(COL_SYNC_STATE, SyncState.LOCAL_ONLY.name)
            }
            db.insert(TABLE_DRAFTS, null, values)
        }
    }

    private data class StarterSeed(
        val title: String,
        val lyrics: String,
        val isPinned: Boolean,
        val offsetMs: Long
    )

    companion object {
        const val DATABASE_NAME = "lyricpad.db"
        const val DATABASE_VERSION = 1

        const val TABLE_DRAFTS = "drafts"
        const val TABLE_DRAFTS_FTS = "drafts_fts"

        const val COL_ID = "id"
        const val COL_TITLE = "title"
        const val COL_LYRICS = "lyrics"
        const val COL_AUDIO_FILE_NAME = "audio_file_name"
        const val COL_AUDIO_DURATION_MS = "audio_duration_ms"
        const val COL_WAVEFORM = "waveform"
        const val COL_IS_PINNED = "is_pinned"
        const val COL_CREATED_AT = "created_at"
        const val COL_UPDATED_AT = "updated_at"
        const val COL_IS_DELETED = "is_deleted"
        const val COL_SYNC_STATE = "sync_state"
    }
}
