package com.example.lyricpad

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

@Serializable
data object DraftsListRoute : NavKey

@Serializable
data class EditorRoute(val draftId: String) : NavKey
