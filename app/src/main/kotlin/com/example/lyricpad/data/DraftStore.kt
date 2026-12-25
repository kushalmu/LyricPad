package com.example.lyricpad.data

import com.example.lyricpad.data.model.Draft

interface DraftStore {
    fun getAllActiveDrafts(): List<Draft>
    fun searchActiveDrafts(query: String): List<Draft>
    fun getDraftById(id: String): Draft?
    fun upsertDraft(draft: Draft)
    fun deleteDraftPermanently(id: String)
    fun getAllReferencedAudioFiles(): Set<String>
}
