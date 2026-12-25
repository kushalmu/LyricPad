package com.example.lyricpad.data

import com.example.lyricpad.audio.AudioFileStore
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
                    DraftFilter.WITH_AUDIO -> base.filter { it.hasAudio }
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
        lyrics: String
    ): Draft = withContext(ioDispatcher) {
        val now = clock()
        val updated = draft.copy(
            title = title,
            lyrics = lyrics,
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

    suspend fun attachAudio(
        draft: Draft,
        audioFileName: String,
        durationMs: Long,
        waveformSamples: List<Int>
    ): Draft = withContext(ioDispatcher) {
        val previousAudio = draft.audioFileName
        val now = clock()
        val updated = draft.copy(
            audioFileName = audioFileName,
            audioDurationMs = durationMs.coerceAtLeast(0L),
            waveformSamples = waveformSamples,
            updatedAt = now,
            syncState = SyncState.DIRTY
        )
        store.upsertDraft(updated)
        if (!previousAudio.isNullOrBlank() && previousAudio != audioFileName) {
            audioFileStore?.deleteAudioFile(previousAudio)
        }
        notifyChanged()
        updated
    }

    suspend fun clearAudio(draft: Draft): Draft = withContext(ioDispatcher) {
        val previousAudio = draft.audioFileName
        val now = clock()
        val updated = draft.copy(
            audioFileName = null,
            audioDurationMs = 0L,
            waveformSamples = emptyList(),
            updatedAt = now,
            syncState = SyncState.DIRTY
        )
        if (updated.isMeaningfullyEmpty()) {
            store.deleteDraftPermanently(updated.id)
        } else {
            store.upsertDraft(updated)
        }
        audioFileStore?.deleteAudioFile(previousAudio)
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
        audioFileStore?.deleteAudioFile(existing?.audioFileName)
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

    private fun notifyChanged() {
        changeVersion.value += 1L
    }
}
