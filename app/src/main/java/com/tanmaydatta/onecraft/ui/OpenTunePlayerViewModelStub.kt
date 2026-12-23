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

    internal var onTogglePlayPause: (() -> Unit)? = null
    internal var onSkipNext: (() -> Unit)? = null
    internal var onSkipPrevious: (() -> Unit)? = null
    internal var onSeekTo: ((Long) -> Unit)? = null
    internal var onCycleShuffle: (() -> Unit)? = null
    internal var onCycleRepeatMode: (() -> Unit)? = null
    internal var onMoveQueueItem: ((Int, Int) -> Unit)? = null
    internal var onPlayQueueItem: ((Int) -> Unit)? = null
    internal var onRemoveQueueItem: ((Int) -> Unit)? = null
    internal var onClearUpNext: (() -> Unit)? = null
    internal var onEnqueue: ((Song) -> Unit)? = null
    internal var onDismiss: (() -> Unit)? = null
    internal var onUpdateSound: (((SoundSettings) -> SoundSettings) -> Unit)? = null
    internal var onLyricsOffset: ((String, Long) -> Unit)? = null
    internal var onLyricsSource: ((LyricsSource) -> Unit)? = null
    internal var onRetryLyrics: (() -> Unit)? = null

    internal fun pushPlayback(
        song: Song?,
        queue: List<Song>,
        currentIndex: Int,
        isPlaying: Boolean,
        isBuffering: Boolean,
        positionMs: Long,
        durationMs: Long,
        shuffleEnabled: Boolean,
        repeatMode: Int,
        audioFormat: AudioFormatInfo?,
        videoAvailable: Boolean,
        source: String?,
    ) {
        _currentSong.value = song
        _queue.value = queue
        _currentIndex.value = currentIndex
        _isPlaying.value = isPlaying
        _isSounding.value = isPlaying && !isBuffering
        _isBuffering.value = isBuffering
        _hasNext.value = queue.isNotEmpty() && currentIndex < queue.lastIndex
        _hasPrevious.value = queue.isNotEmpty() && currentIndex > 0
        _positionMs.value = positionMs
        _durationMs.value = durationMs
        _shuffleEnabled.value = shuffleEnabled
        _shuffleMode.value = if (shuffleEnabled) ShuffleMode.ON else ShuffleMode.OFF
        _repeatMode.value = repeatMode
        _audioFormat.value = audioFormat
        _videoAvailable.value = videoAvailable
        _source.value = source
        _upNext.value = if (currentIndex >= 0 && currentIndex < queue.lastIndex) {
            ((currentIndex + 1)..queue.lastIndex).toList()
        } else emptyList()
    }

    internal fun pushLyrics(state: LyricsState) {
        _lyrics.value = state
    }

    internal fun pushPlayerOpen(open: Boolean) {
        _playerOpen.value = open
    }

    fun positionMs(): Long = _positionMs.value
    fun bufferedPositionMs(): Long = _bufferedPositionMs.value
    fun soundingPosition(): Long = _positionMs.value

    fun togglePlayPause() { onTogglePlayPause?.invoke() }
    fun skipNext() { onSkipNext?.invoke() }
    fun skipPrevious() { onSkipPrevious?.invoke() }
    fun skipToChorus() = Unit
    fun seekTo(posMs: Long) {
        _positionMs.value = posMs
        onSeekTo?.invoke(posMs)
    }
    fun cycleShuffle() { onCycleShuffle?.invoke() }
    fun cycleRepeatMode() { onCycleRepeatMode?.invoke() }
    fun setVideoMode(video: Boolean) { _videoMode.value = video }
    fun setLyricsOffset(videoId: String, offsetMs: Long) { onLyricsOffset?.invoke(videoId, offsetMs) }
    fun setLyricsSource(source: LyricsSource) { onLyricsSource?.invoke(source) }
    fun retryLyrics() { onRetryLyrics?.invoke() }
    fun updateLyrics(lyrics: Lyrics?) {
        _lyrics.value = if (lyrics == null) LyricsState.NotFound else LyricsState.Found(lyrics)
    }
    fun updateSound(transform: (SoundSettings) -> SoundSettings) { onUpdateSound?.invoke(transform) }
    fun moveQueueItem(from: Int, to: Int) { onMoveQueueItem?.invoke(from, to) }
    fun playQueueItem(index: Int) { onPlayQueueItem?.invoke(index) }
    fun removeQueueItem(index: Int) { onRemoveQueueItem?.invoke(index) }
    fun clearUpNext() { onClearUpNext?.invoke() }
    fun enqueue(song: Song) { onEnqueue?.invoke(song) }
    fun dismiss() { onDismiss?.invoke() }
}
