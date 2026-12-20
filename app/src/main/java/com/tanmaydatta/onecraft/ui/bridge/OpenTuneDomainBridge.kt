/*
 * OneCraft — OpenTune Domain Bridge
 * Copyright (C) 2025-2026 Tanmay Datta
 * Adapted from OpenTune (justshivv/Opentune, GPL-3.0).
 */
package com.tanmaydatta.onecraft.ui.bridge

import androidx.compose.runtime.Immutable
import com.tanmaydatta.onecraft.data.model.MediaTrack
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

@Immutable
data class Song(
    val id: String,
    val title: String,
    val artist: String,
    val thumbnailUrl: String? = null,
    val duration: String? = null,
    val artistId: String? = null,
    val albumId: String? = null,
    val albumName: String? = null,
    val explicit: Boolean = false,
) {
    companion object {
        fun fromMediaTrack(track: MediaTrack): Song = Song(
            id = track.id,
            title = track.title,
            artist = track.artist,
            thumbnailUrl = track.artworkUriString,
            albumName = track.album,
        )
    }
}

enum class BrowseType {
    ARTIST,
    ALBUM,
    PLAYLIST,
    PODCAST,
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String, val cause: Throwable? = null) : UiState<Nothing>
}

object Tr {
    fun t(text: String): String = text
}

object Pills {
    private val _dismissed = MutableStateFlow<Set<String>>(emptySet())
    val dismissed: StateFlow<Set<String>> = _dismissed.asStateFlow()

    fun dismiss(id: String) {
        _dismissed.value = _dismissed.value + id
    }
}

object Tips {
    private val _seen = MutableStateFlow<Set<String>>(emptySet())
    val seen: StateFlow<Set<String>> = _seen.asStateFlow()

    fun hasSeen(key: String): Boolean = key in _seen.value
    fun markSeen(key: String) {
        _seen.value = _seen.value + key
    }
}

object DataPolicy {
    val reducedMotion: Boolean get() = AppSettings.ui.value.reduceAnimation
    val reducedBlur: Boolean get() = AppSettings.ui.value.reduceBlur
}

object UpdateCheck {
    private val _available = MutableStateFlow(false)
    val available: StateFlow<Boolean> = _available.asStateFlow()

    fun setAvailable(hasUpdate: Boolean) {
        _available.value = hasUpdate
    }
}
