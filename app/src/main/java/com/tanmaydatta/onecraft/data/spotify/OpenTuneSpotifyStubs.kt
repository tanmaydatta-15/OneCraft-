package com.tanmaydatta.onecraft.data.spotify

import androidx.compose.runtime.Immutable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object SpotifyLibrary {
    const val LIKED_ID = "spotify:liked"
}

object SpotifyPlaylistWrites {
    @Immutable
    data class SaveKey(val id: String = "", val target: String = "")

    @Immutable
    data class SaveProgress(
        val done: Int = 0,
        val total: Int = 0,
        val running: Boolean = false,
        val busy: Boolean = running,
        val message: String? = null,
        val failed: Boolean = false,
    )

    private val _progress = MutableStateFlow<Map<SaveKey, SaveProgress>>(emptyMap())
    val progress: StateFlow<Map<SaveKey, SaveProgress>> = _progress.asStateFlow()
}

object SpotifySync {
    @Immutable
    data class Status(
        val running: Boolean = false,
        val line: String? = null,
        val error: String? = null,
        val current: String? = null,
        val index: Int = 0,
        val count: Int = 0,
    )

    @Immutable
    data class Mix(
        val id: String = "",
        val title: String = "",
        val name: String = title,
        val readableDescription: String = "",
        val thumbnailUrl: String? = null,
        val songs: List<com.tanmaydatta.onecraft.data.model.Song> = emptyList(),
    )

    private val _status = MutableStateFlow(Status())
    val status: StateFlow<Status> = _status.asStateFlow()

    private val _mixes = MutableStateFlow<List<Mix>>(emptyList())
    val mixes: StateFlow<List<Mix>> = _mixes.asStateFlow()
}
