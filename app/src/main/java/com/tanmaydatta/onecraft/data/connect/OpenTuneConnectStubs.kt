package com.tanmaydatta.onecraft.data.connect

import androidx.compose.runtime.Immutable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

import com.tanmaydatta.onecraft.data.model.Song

@Immutable
data class RemoteTrack(
    val videoId: String = "",
    val title: String = "",
    val artist: String = "",
    val lengthMs: Long = 0L,
) {
    fun toSong(): Song = Song(videoId, title, artist, null)
}

@Immutable
data class WatchDevice(val id: String, val name: String)

@Immutable
data class DeviceState(
    val isPlaying: Boolean = false,
    val playing: Boolean = false,
    val meant: Boolean = false,
    val track: RemoteTrack? = null,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val autoplay: Boolean = true,
    val quality: String? = null,
)

@Immutable
data class Device(
    val id: String = "",
    val name: String = "",
    val state: DeviceState? = DeviceState(),
) {
    fun positionAt(@Suppress("UNUSED_PARAMETER") nowMs: Long): Long = state?.positionMs ?: 0L
}

object Connect {
    private val _watches = MutableStateFlow<List<WatchDevice>>(emptyList())
    val watches: StateFlow<List<WatchDevice>> = _watches.asStateFlow()

    private val _controlling = MutableStateFlow<Device?>(null)
    val controlling: StateFlow<Device?> = _controlling.asStateFlow()

    val view: StateFlow<Device?> = _controlling.asStateFlow()

    fun toggleAutoplay(): Boolean = false
    fun setAutoplay(@Suppress("UNUSED_PARAMETER") on: Boolean) = Unit
    fun togglePlayPause() = Unit
    fun skipNext() = Unit
    fun skipPrevious() = Unit
}

fun meant(@Suppress("UNUSED_PARAMETER") value: Any?): Boolean = false
