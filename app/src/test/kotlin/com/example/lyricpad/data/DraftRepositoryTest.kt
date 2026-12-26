package com.example.lyricpad.data

import com.example.lyricpad.audio.AudioEditorEngine
import com.example.lyricpad.audio.ChordSynthEngine
import com.example.lyricpad.audio.MetronomeEngine
import com.example.lyricpad.data.model.AudioFxPreset
import com.example.lyricpad.data.model.AudioMarker
import com.example.lyricpad.data.model.AudioTake
import com.example.lyricpad.data.model.Draft
import com.example.lyricpad.data.model.DraftFilter
import com.example.lyricpad.data.model.decodeMarkers
import com.example.lyricpad.data.model.decodeTakesJson
import com.example.lyricpad.data.model.decodeWaveform
import com.example.lyricpad.data.model.encodeMarkers
import com.example.lyricpad.data.model.encodeTakesJson
import com.example.lyricpad.data.model.encodeWaveform
import com.example.lyricpad.data.model.formatClockDurationMs
import com.example.lyricpad.data.model.formatDurationMs
import com.example.lyricpad.ui.theme.AppThemeStyle
import com.example.lyricpad.ui.theme.paletteForTheme
import com.example.lyricpad.util.OfflineRhymeSuggester
import com.example.lyricpad.util.RhymeDetector
import com.example.lyricpad.util.SyllableCounter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

class DraftRepositoryTest {

    @Test
    fun displayTitle_fallsBackFromTitleToFirstLyricLineToDate() {
        val withTitle = Draft(title = "  Chorus Hook  ", lyrics = "First line")
        assertEquals("Chorus Hook", withTitle.displayTitle(Locale.US))

        val noTitleWithLyrics = Draft(title = "   ", lyrics = "\nचाँदनी रात में\nSecond line")
        assertEquals("चाँदनी रात में", noTitleWithLyrics.displayTitle(Locale.US))

        val blank = Draft(title = "", lyrics = "", createdAt = 1_700_000_000_000L)
        assertTrue(blank.displayTitle(Locale.US).isNotBlank())
    }

    @Test
    fun waveformAndTakesJson_roundTripCleanly() {
        val encoded = encodeWaveform(listOf(10, 55, 120, -4, 88))
        assertEquals("10,55,100,0,88", encoded)
        assertEquals(listOf(10, 55, 100, 0, 88), decodeWaveform(encoded))
        assertEquals("1:05", formatDurationMs(65_000L))
        assertEquals("01:05", formatClockDurationMs(65_000L))

        val draft = Draft(id = "d1", audioFileName = "t1.m4a", audioDurationMs = 9_000L)
        val rawTakes = encodeTakesJson(draft.effectiveTakes)
        assertTrue(rawTakes.isNotBlank())
        val decoded = decodeTakesJson(rawTakes)
        assertEquals(1, decoded.size)
        assertEquals("t1.m4a", decoded.first().fileName)
    }

    @Test
    fun multiTakeManagement_addsSelectsAndDeletesTakes() = runTest {
        val store = InMemoryDraftStore()
        var now = 1_000L
        val repo = DraftRepository(store = store, ioDispatcher = Dispatchers.Unconfined, clock = { ++now })

        val base = repo.saveTextDraft(Draft(id = "song-1"), "Track", "Line one")
        val withTake1 = repo.addAudioTake(base, "take1.m4a", 5_000L, listOf(20, 40))
        val withTake2 = repo.addAudioTake(withTake1, "take2.m4a", 8_000L, listOf(50, 70))

        assertEquals(2, withTake2.effectiveTakes.size)
        assertEquals("take2.m4a", withTake2.effectiveAudioFileName)

        val firstTakeId = withTake2.effectiveTakes.first().id
        val selectedFirst = repo.selectActiveTake(withTake2, firstTakeId)
        assertEquals("take1.m4a", selectedFirst.effectiveAudioFileName)

        val afterDelete = repo.deleteAudioTake(selectedFirst, firstTakeId)
        assertEquals(1, afterDelete.effectiveTakes.size)
        assertEquals("take2.m4a", afterDelete.effectiveAudioFileName)
    }

    @Test
    fun searchAndFilters_matchBothTitlesAndMultilingualLyrics() = runTest {
        val store = InMemoryDraftStore()
        var now = 1_000L
        val repo = DraftRepository(store = store, ioDispatcher = Dispatchers.Unconfined, clock = { ++now })

        val d1 = Draft(id = "d1", title = "Acoustic Intro", lyrics = "Rain on the glass", updatedAt = 100L)
        val d2 = Draft(
            id = "d2",
            title = "Rahein",
            lyrics = "चाँदनी भी ठहर गई है आज\nKhamosh galiyon mein",
            audioFileName = "take_2.m4a",
            audioDurationMs = 18_000L,
            isPinned = true,
            updatedAt = 200L
        )
        store.upsertDraft(d1)
        store.upsertDraft(d2)

        assertEquals(listOf("d2", "d1"), repo.observeDrafts("", DraftFilter.ALL).first().map { it.id })
        assertEquals(listOf("d2"), repo.observeDrafts("चाँदनी", DraftFilter.ALL).first().map { it.id })
        assertEquals(listOf("d1"), repo.observeDrafts("Acoustic", DraftFilter.ALL).first().map { it.id })
        assertEquals(listOf("d2"), repo.observeDrafts("", DraftFilter.WITH_AUDIO).first().map { it.id })
        assertEquals(listOf("d2"), repo.observeDrafts("", DraftFilter.PINNED).first().map { it.id })
    }

    @Test
    fun saveTextDraft_deletesMeaningfullyEmptyDraft() = runTest {
        val store = InMemoryDraftStore()
        val repo = DraftRepository(store = store, ioDispatcher = Dispatchers.Unconfined)
        val draft = Draft(id = "empty-1", title = "Temp", lyrics = "Line")
        repo.saveTextDraft(draft, "Temp", "Line")
        assertFalse(repo.getDraft("empty-1") == null)

        repo.saveTextDraft(draft, "   ", "\n  ")
        assertNull(repo.getDraft("empty-1"))
    }

    @Test
    fun tapTempoSyllablesAndRhymeDetector_computeAccurateMetrics() {
        val bpm = MetronomeEngine.calculateBpmFromTaps(listOf(0L, 500L, 1000L, 1500L))
        assertEquals(120, bpm)

        assertEquals(0, SyllableCounter.countLine("[Chorus]"))
        assertTrue(SyllableCounter.countLine("Midnight highway") >= 4)
        assertTrue(SyllableCounter.countLine("चाँदनी रात") >= 3)

        val rhymes = RhymeDetector.analyzeLines(
            "[Verse]\nWalking in the rain\nCalling out your name\nDancing in the night\nEverything feels right"
        )
        assertNull(rhymes[0].groupLabel) // [Verse] ignored
        assertEquals(rhymes[3].groupLabel, rhymes[4].groupLabel) // night / right
        assertTrue(rhymes[3].groupLabel != null)
    }

    @Test
    fun cloudVaultCatalog_roundTripsMultilineLyricsAndTakes() {
        val original = listOf(
            Draft(
                id = "v4-1",
                title = "Rahein",
                lyrics = "[Chorus]\nचाँदनी रात में\nWalking in the rain",
                takes = listOf(
                    AudioTake(id = "t1", fileName = "t1.m4a", durationMs = 12_000L, waveformSamples = listOf(10, 50, 90))
                ),
                activeTakeId = "t1",
                bpm = 112,
                songKey = "F#m",
                capo = 2,
                isPinned = true
            )
        )
        val serialized = CloudVaultManager.serializeDraftsCatalog(original)
        val restored = CloudVaultManager.deserializeDraftsCatalog(serialized)
        assertEquals(1, restored.size)
        assertEquals("Rahein", restored.first().title)
        assertEquals("[Chorus]\nचाँदनी रात में\nWalking in the rain", restored.first().lyrics)
        assertEquals("F#m", restored.first().songKey)
        assertEquals(2, restored.first().capo)
        assertEquals(112, restored.first().bpm)
        assertEquals("t1.m4a", restored.first().effectiveAudioFileName)
    }

    @Test
    fun rhymeSuggesterChordProgressionsAndThemes_workAcrossAllModes() {
        val enRhymes = OfflineRhymeSuggester.suggestForLastLine("Walking in the rain")
        assertEquals("rain", enRhymes?.first)
        assertTrue(enRhymes?.second?.contains("pain") == true)

        val hiRhymes = OfflineRhymeSuggester.suggestForLastLine("Tanha si raat")
        assertEquals("raat", hiRhymes?.first)
        assertTrue(hiRhymes?.second?.contains("baat") == true)

        assertTrue(ChordSynthEngine.progressionsForKey("Am").isNotEmpty())
        assertEquals(6, AppThemeStyle.entries.size)
        AppThemeStyle.entries.forEach { style ->
            val p = paletteForTheme(style)
            assertEquals(style, p.style)
        }
    }

    @Test
    fun audioTrimMathMarkersAndBackingTrack_workCleanly() = runTest {
        val (sMs, eMs) = AudioEditorEngine.computeTrimBounds(20_000L, 0.25f, 0.75f)
        assertEquals(5_000L, sMs)
        assertEquals(15_000L, eMs)

        val trimmedWave = AudioEditorEngine.sliceWaveformForTrim(listOf(10, 20, 80, 90, 30, 40), 0.25f, 0.75f, targetBars = 10)
        assertEquals(10, trimmedWave.size)
        val cutWave = AudioEditorEngine.sliceWaveformForCut(listOf(10, 20, 80, 90, 30, 40), 0.3f, 0.7f, targetBars = 10)
        assertEquals(10, cutWave.size)

        val markers = listOf(
            AudioMarker(id = "m1", positionMs = 4_000L, label = "Hook"),
            AudioMarker(id = "m2", positionMs = 12_000L, label = "Bridge")
        )
        val decodedMarkers = decodeMarkers(encodeMarkers(markers))
        assertEquals(2, decodedMarkers.size)
        assertEquals("Hook", decodedMarkers.first().label)

        val store = InMemoryDraftStore()
        val repo = DraftRepository(store = store, ioDispatcher = Dispatchers.Unconfined)
        val base = repo.saveTextDraft(Draft(id = "beat-1"), "Track", "Lines", fxPreset = AudioFxPreset.WARM)
        val withBeat = repo.attachBackingTrack(base, "beat_1.mp3", "trap_96.mp3")
        assertTrue(withBeat.hasBackingTrack)
        assertEquals("trap_96.mp3", withBeat.backingDisplayName)
        assertEquals(AudioFxPreset.WARM, withBeat.fxPreset)
    }
}

class InMemoryDraftStore : DraftStore {
    private val map = linkedMapOf<String, Draft>()

    override fun getAllActiveDrafts(): List<Draft> =
        map.values
            .filter { !it.isDeleted }
            .sortedWith(compareByDescending<Draft> { it.isPinned }.thenByDescending { it.updatedAt })

    override fun searchActiveDrafts(query: String): List<Draft> {
        val q = query.trim().lowercase()
        return getAllActiveDrafts().filter {
            it.title.lowercase().contains(q) || it.lyrics.lowercase().contains(q)
        }
    }

    override fun getDraftById(id: String): Draft? = map[id]?.takeIf { !it.isDeleted }

    override fun upsertDraft(draft: Draft) {
        map[draft.id] = draft
    }

    override fun deleteDraftPermanently(id: String) {
        map.remove(id)
    }

    override fun getAllReferencedAudioFiles(): Set<String> =
        map.values.flatMap { it.effectiveTakes.map { t -> t.fileName } }.toSet()
}
