package com.tanmaydatta.onecraft.ui

import androidx.compose.runtime.Immutable
import com.tanmaydatta.onecraft.data.covers.AppleMotionArt
import com.tanmaydatta.onecraft.data.lyrics.Lyrics
import com.tanmaydatta.onecraft.data.model.Song
import com.tanmaydatta.onecraft.data.settings.LyricsSource
import com.tanmaydatta.onecraft.data.settings.SoundSettings
import com.tanmaydatta.onecraft.playback.AudioFormatInfo
import com.tanmaydatta.onecraft.playback.PlayerConnection
import com.tanmaydatta.onecraft.playback.ShuffleMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

const val LARGE_SCREEN_MIN_DP = 600

sealed interface LyricsState {
    data object Idle : LyricsState
    data object Loading : LyricsState
    data object NotFound : LyricsState

    @Immutable
    data class Found(val lyrics: Lyrics) : LyricsState
}

class PlayerViewModel {
    private val _currentSong = MutableStateFlow<Song?>(null)
    val currentSong: StateFlow<Song?> = _currentSong.asStateFlow()

    private val _queue = MutableStateFlow<List<Song>>(emptyList())
    val queue: StateFlow<List<Song>> = _queue.asStateFlow()

    private val _currentIndex = MutableStateFlow(-1)
    val currentIndex: StateFlow<Int> = _currentIndex.asStateFlow()

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _isSounding = MutableStateFlow(false)
    val isSounding: StateFlow<Boolean> = _isSounding.asStateFlow()

    private val _isBuffering = MutableStateFlow(false)
    val isBuffering: StateFlow<Boolean> = _isBuffering.asStateFlow()

    private val _hasNext = MutableStateFlow(false)
    val hasNext: StateFlow<Boolean> = _hasNext.asStateFlow()

    private val _hasPrevious = MutableStateFlow(false)
    val hasPrevious: StateFlow<Boolean> = _hasPrevious.asStateFlow()

    private val _positionMs = MutableStateFlow(0L)
    val positionMsFlow: StateFlow<Long> = _positionMs.asStateFlow()

    private val _bufferedPositionMs = MutableStateFlow(0L)
    private val _durationMs = MutableStateFlow(0L)
    val durationMs: StateFlow<Long> = _durationMs.asStateFlow()

    private val _shuffleEnabled = MutableStateFlow(false)
    val shuffleEnabled: StateFlow<Boolean> = _shuffleEnabled.asStateFlow()

    private val _shuffleMode = MutableStateFlow(ShuffleMode.OFF)
    val shuffleMode: StateFlow<ShuffleMode> = _shuffleMode.asStateFlow()

    private val _repeatMode = MutableStateFlow(0)
    val repeatMode: StateFlow<Int> = _repeatMode.asStateFlow()

    private val _audioFormat = MutableStateFlow<AudioFormatInfo?>(null)
    val audioFormat: StateFlow<AudioFormatInfo?> = _audioFormat.asStateFlow()

    private val _lyrics = MutableStateFlow<LyricsState>(LyricsState.Idle)
    val lyrics: StateFlow<LyricsState> = _lyrics.asStateFlow()

    private val _loadingMessage = MutableStateFlow<String?>(null)
    val loadingMessage: StateFlow<String?> = _loadingMessage.asStateFlow()

    private val _videoAvailable = MutableStateFlow(false)
    val videoAvailable: StateFlow<Boolean> = _videoAvailable.asStateFlow()

    private val _videoMode = MutableStateFlow(false)
    val videoMode: StateFlow<Boolean> = _videoMode.asStateFlow()

    private val _playerOpen = MutableStateFlow(false)
    val playerOpen: StateFlow<Boolean> = _playerOpen.asStateFlow()

    private val _smartShuffleAvailable = MutableStateFlow(false)
    val smartShuffleAvailable: StateFlow<Boolean> = _smartShuffleAvailable.asStateFlow()

    val player: PlayerConnection = PlayerConnection()

    private val _seeks = MutableStateFlow(0L)
    val seeks: StateFlow<Long> = _seeks.asStateFlow()

    private val _upNext = MutableStateFlow<List<Int>>(emptyList())
    val upNext: StateFlow<List<Int>> = _upNext.asStateFlow()

    private val _source = MutableStateFlow<String?>(null)
    val source: StateFlow<String?> = _source.asStateFlow()

    private val _coverVideo = MutableStateFlow<AppleMotionArt.Motion?>(null)
    val coverVideo: StateFlow<AppleMotionArt.Motion?> = _coverVideo.asStateFlow()

    private val _canvasVideo = MutableStateFlow<String?>(null)
    val canvasVideo: StateFlow<String?> = _canvasVideo.asStateFlow()

    fun positionMs(): Long = _positionMs.value
    fun bufferedPositionMs(): Long = _bufferedPositionMs.value
    fun soundingPosition(): Long = _positionMs.value

    fun togglePlayPause() = Unit
    fun skipNext() = Unit
    fun skipPrevious() = Unit
    fun skipToChorus() = Unit
    fun seekTo(@Suppress("UNUSED_PARAMETER") posMs: Long) = Unit
    fun cycleShuffle() = Unit
    fun cycleRepeatMode() = Unit
    fun setVideoMode(@Suppress("UNUSED_PARAMETER") video: Boolean) = Unit
    fun setLyricsOffset(@Suppress("UNUSED_PARAMETER") videoId: String, @Suppress("UNUSED_PARAMETER") offsetMs: Long) = Unit
    fun setLyricsSource(@Suppress("UNUSED_PARAMETER") source: LyricsSource) = Unit
    fun updateLyrics(@Suppress("UNUSED_PARAMETER") lyrics: Lyrics?) = Unit
    fun updateSound(@Suppress("UNUSED_PARAMETER") transform: (SoundSettings) -> SoundSettings) = Unit
    fun moveQueueItem(@Suppress("UNUSED_PARAMETER") from: Int, @Suppress("UNUSED_PARAMETER") to: Int) = Unit
    fun playQueueItem(@Suppress("UNUSED_PARAMETER") index: Int) = Unit
    fun removeQueueItem(@Suppress("UNUSED_PARAMETER") index: Int) = Unit
    fun clearUpNext() = Unit
    fun enqueue(@Suppress("UNUSED_PARAMETER") song: Song) = Unit
    fun dismiss() = Unit
}
