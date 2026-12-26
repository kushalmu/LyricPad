package com.example.lyricpad.data

import com.example.lyricpad.audio.AudioFileStore
import com.example.lyricpad.data.model.AudioFxPreset
import com.example.lyricpad.data.model.AudioMarker
import com.example.lyricpad.data.model.AudioTake
import com.example.lyricpad.data.model.Draft
import com.example.lyricpad.data.model.DraftFilter
import com.example.lyricpad.data.model.SyncState
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import java.util.UUID

@OptIn(ExperimentalCoroutinesApi::class)
class DraftRepository(
    private val store: DraftStore,
    private val audioFileStore: AudioFileStore? = null,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val clock: () -> Long = System::currentTimeMillis
) {
    private val changeVersion = MutableStateFlow(0L)

    fun observeDrafts(query: String, filter: DraftFilter): Flow<List<Draft>> =
        changeVersion.flatMapLatest {
            flow {
                val base = if (query.isBlank()) {
                    store.getAllActiveDrafts()
                } else {
                    store.searchActiveDrafts(query)
                }
                val filtered = when (filter) {
                    DraftFilter.ALL -> base
                    DraftFilter.WITH_AUDIO -> base.filter { it.hasAudio || it.hasBackingTrack }
                    DraftFilter.PINNED -> base.filter { it.isPinned }
                }
                emit(filtered)
            }
        }.flowOn(ioDispatcher)

    suspend fun getDraft(id: String): Draft? = withContext(ioDispatcher) {
        store.getDraftById(id)
    }

    suspend fun createOrLoadDraft(id: String): Draft = withContext(ioDispatcher) {
        store.getDraftById(id) ?: Draft(
            id = id,
            createdAt = clock(),
            updatedAt = clock()
        )
    }

    suspend fun saveTextDraft(
        draft: Draft,
        title: String,
        lyrics: String,
        bpm: Int = draft.bpm,
        songKey: String = draft.songKey,
        capo: Int = draft.capo,
        fxPreset: AudioFxPreset = draft.fxPreset,
        markers: List<AudioMarker> = draft.markers,
        backingVolume: Float = draft.backingVolume
    ): Draft = withContext(ioDispatcher) {
        val now = clock()
        val updated = draft.copy(
            title = title,
            lyrics = lyrics,
            bpm = bpm.coerceIn(40, 240),
            songKey = songKey.ifBlank { "Am" },
            capo = capo.coerceIn(0, 12),
            fxPreset = fxPreset,
            markers = markers,
            backingVolume = backingVolume.coerceIn(0f, 1f),
            updatedAt = now,
            syncState = SyncState.DIRTY
        )
        if (updated.isMeaningfullyEmpty()) {
            store.deleteDraftPermanently(updated.id)
        } else {
            store.upsertDraft(updated)
        }
        notifyChanged()
        updated
    }

    suspend fun addAudioTake(
        draft: Draft,
        audioFileName: String,
        durationMs: Long,
        waveformSamples: List<Int>
    ): Draft = withContext(ioDispatcher) {
        val now = clock()
        val newTake = AudioTake(
            id = UUID.randomUUID().toString(),
            fileName = audioFileName,
            durationMs = durationMs.coerceAtLeast(0L),
            waveformSamples = waveformSamples,
            createdAt = now
        )
        val updatedTakes = (draft.effectiveTakes + newTake).takeLast(10)
        val removedTakes = (draft.effectiveTakes + newTake).dropLast(10)

        val updated = draft.copy(
            audioFileName = newTake.fileName,
            audioDurationMs = newTake.durationMs,
            waveformSamples = newTake.waveformSamples,
            takes = updatedTakes,
            activeTakeId = newTake.id,
            updatedAt = now,
            syncState = SyncState.DIRTY
        )
        store.upsertDraft(updated)
        removedTakes.forEach { old -> audioFileStore?.deleteAudioFile(old.fileName) }
        notifyChanged()
        updated
    }

    suspend fun replaceActiveTake(
        draft: Draft,
        audioFileName: String,
        durationMs: Long,
        waveformSamples: List<Int>
    ): Draft = withContext(ioDispatcher) {
        val now = clock()
        val currentActive = draft.activeTake
        val existingTakes = draft.effectiveTakes
        val replacement = AudioTake(
            id = currentActive?.id ?: UUID.randomUUID().toString(),
            fileName = audioFileName,
            durationMs = durationMs.coerceAtLeast(0L),
            waveformSamples = waveformSamples,
            createdAt = now
        )
        val updatedTakes = if (currentActive == null || existingTakes.isEmpty()) {
            listOf(replacement)
        } else {
            existingTakes.map { if (it.id == currentActive.id) replacement else it }
        }

        val updated = draft.copy(
            audioFileName = replacement.fileName,
            audioDurationMs = replacement.durationMs,
            waveformSamples = replacement.waveformSamples,
            takes = updatedTakes,
            activeTakeId = replacement.id,
            updatedAt = now,
            syncState = SyncState.DIRTY
        )
        store.upsertDraft(updated)
        if (currentActive != null && currentActive.fileName != audioFileName) {
            audioFileStore?.deleteAudioFile(currentActive.fileName)
        }
        notifyChanged()
        updated
    }

    suspend fun attachBackingTrack(
        draft: Draft,
        backingFileName: String,
        displayName: String
    ): Draft = withContext(ioDispatcher) {
        val prev = draft.backingFileName
        val updated = draft.copy(
            backingFileName = backingFileName,
            backingDisplayName = displayName,
            updatedAt = clock(),
            syncState = SyncState.DIRTY
        )
        store.upsertDraft(updated)
        if (!prev.isNullOrBlank() && prev != backingFileName) {
            audioFileStore?.deleteAudioFile(prev)
        }
        notifyChanged()
        updated
    }

    suspend fun removeBackingTrack(draft: Draft): Draft = withContext(ioDispatcher) {
        val prev = draft.backingFileName
        val updated = draft.copy(
            backingFileName = null,
            backingDisplayName = null,
            updatedAt = clock(),
            syncState = SyncState.DIRTY
        )
        if (updated.isMeaningfullyEmpty()) {
            store.deleteDraftPermanently(updated.id)
        } else {
            store.upsertDraft(updated)
        }
        audioFileStore?.deleteAudioFile(prev)
        notifyChanged()
        updated
    }

    suspend fun selectActiveTake(draft: Draft, takeId: String): Draft = withContext(ioDispatcher) {
        val selected = draft.effectiveTakes.firstOrNull { it.id == takeId } ?: return@withContext draft
        val updated = draft.copy(
            audioFileName = selected.fileName,
            audioDurationMs = selected.durationMs,
            waveformSamples = selected.waveformSamples,
            takes = draft.effectiveTakes,
            activeTakeId = selected.id,
            updatedAt = clock(),
            syncState = SyncState.DIRTY
        )
        store.upsertDraft(updated)
        notifyChanged()
        updated
    }

    suspend fun deleteAudioTake(draft: Draft, takeId: String): Draft = withContext(ioDispatcher) {
        val currentTakes = draft.effectiveTakes
        val target = currentTakes.firstOrNull { it.id == takeId } ?: return@withContext draft
        val remaining = currentTakes.filterNot { it.id == takeId }
        val nextActive = remaining.lastOrNull()

        val updated = draft.copy(
            audioFileName = nextActive?.fileName,
            audioDurationMs = nextActive?.durationMs ?: 0L,
            waveformSamples = nextActive?.waveformSamples.orEmpty(),
            takes = remaining,
            activeTakeId = nextActive?.id,
            updatedAt = clock(),
            syncState = SyncState.DIRTY
        )
        if (updated.isMeaningfullyEmpty()) {
            store.deleteDraftPermanently(updated.id)
        } else {
            store.upsertDraft(updated)
        }
        audioFileStore?.deleteAudioFile(target.fileName)
        notifyChanged()
        updated
    }

    suspend fun togglePin(id: String): Draft? = withContext(ioDispatcher) {
        val existing = store.getDraftById(id) ?: return@withContext null
        val updated = existing.copy(
            isPinned = !existing.isPinned,
            updatedAt = clock(),
            syncState = SyncState.DIRTY
        )
        store.upsertDraft(updated)
        notifyChanged()
        updated
    }

    suspend fun deleteDraft(id: String) = withContext(ioDispatcher) {
        val existing = store.getDraftById(id)
        store.deleteDraftPermanently(id)
        existing?.effectiveTakes?.forEach { take ->
            audioFileStore?.deleteAudioFile(take.fileName)
        }
        existing?.backingFileName?.let { audioFileStore?.deleteAudioFile(it) }
        notifyChanged()
    }

    suspend fun cleanupIfEmpty(id: String) = withContext(ioDispatcher) {
        val existing = store.getDraftById(id) ?: return@withContext
        if (existing.isMeaningfullyEmpty()) {
            store.deleteDraftPermanently(id)
            notifyChanged()
        }
    }

    suspend fun cleanupOrphanedAudioFiles() = withContext(ioDispatcher) {
        val referenced = store.getAllReferencedAudioFiles()
        audioFileStore?.cleanupOrphanedFiles(referenced)
    }

    fun notifyExternalChange() {
        notifyChanged()
    }

    private fun notifyChanged() {
        changeVersion.value += 1L
    }
}
