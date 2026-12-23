package com.tanmaydatta.onecraft.playback

import android.content.ComponentName
import android.content.ContentUris
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.util.Size
import androidx.compose.runtime.Immutable
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionToken
import com.tanmaydatta.onecraft.R
import com.tanmaydatta.onecraft.data.model.MediaTrack
import com.tanmaydatta.onecraft.data.model.MediaType
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.max

@Immutable
data class PlaybackUiState(
    val currentTrack: MediaTrack? = null,
    val queue: List<MediaTrack> = emptyList(),
    val currentIndex: Int = -1,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val playbackSpeed: Float = 1.0f,
    val playbackPitch: Float = 1.0f,
    val shuffleEnabled: Boolean = false,
    val repeatMode: Int = Player.REPEAT_MODE_OFF,
    val isVideoContent: Boolean = false
)

class PlaybackController(
    private val context: Context,
    private val onTrackStarted: (String) -> Unit,
    private val onQueueEnded: () -> Unit = {}
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var mediaController: MediaController? = null
    private var progressJob: Job? = null
    private var artworkWarmupJob: Job? = null
    private var volumeRampJob: Job? = null
    private var pendingQueue: Pair<List<MediaTrack>, Int>? = null
    private var pendingTrackId: String? = null
    private var pauseAfterCurrentTrack: Boolean = false
    private var crossfadeSeconds: Int = 0
    private var fadeOutBeforePausing: Boolean = true
    private var crossfadeTriggeredForItem: String? = null
    private val artworkByteCache = ConcurrentHashMap<String, ByteArray>()

    private val _uiState = MutableStateFlow(PlaybackUiState())
    val uiState: StateFlow<PlaybackUiState> = _uiState.asStateFlow()

    val playerOrNull: Player?
        get() = mediaController

    fun connect() {
        if (controllerFuture != null) return
        val sessionToken = SessionToken(context, ComponentName(context, OneCraftMediaSessionService::class.java))
        val future = MediaController.Builder(context, sessionToken).buildAsync()
        controllerFuture = future
        future.addListener({
            runCatching { future.get() }.onSuccess { controller ->
                mediaController = controller
                attachListener(controller)
                pendingQueue?.let { (tracks, startIndex) ->
                    pendingQueue = null
                    playQueueInternal(controller, tracks, startIndex)
                }
            }
        }, ContextCompat.getMainExecutor(context))
    }

    private fun attachListener(controller: MediaController) {
        controller.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                val activeMediaId = controller.currentMediaItem?.mediaId
                val expectedId = pendingTrackId
                if (expectedId != null && activeMediaId != null && activeMediaId != expectedId) {
                    // Ignore stale pause/stop events from the previous track while switching
                    return
                }
                if (activeMediaId == expectedId && isPlaying) {
                    pendingTrackId = null
                }
                _uiState.update { state ->
                    if (state.currentTrack == null) state
                    else state.copy(
                        isPlaying = isPlaying,
                        isBuffering = if (isPlaying) false else state.isBuffering
                    )
                }
                if (isPlaying) startProgressPolling() else stopProgressPolling()
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                val activeMediaId = controller.currentMediaItem?.mediaId
                val expectedId = pendingTrackId
                if (expectedId != null && activeMediaId != null && activeMediaId != expectedId) {
                    return
                }
                if (playbackState == Player.STATE_READY) {
                    pendingTrackId = null
                }
                if (playbackState == Player.STATE_ENDED) {
                    if (pauseAfterCurrentTrack) {
                        pauseAfterCurrentTrack = false
                        controller.pause()
                    } else {
                        onQueueEnded()
                    }
                }
                val dur = controller.duration.takeIf { it > 0L } ?: 0L
                _uiState.update { state ->
                    if (state.currentTrack == null) state
                    else state.copy(
                        isBuffering = playbackState == Player.STATE_BUFFERING,
                        durationMs = if (dur > 0L) dur else state.currentTrack.durationMs
                    )
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                pendingTrackId = null
                stopProgressPolling()
                _uiState.update { state ->
                    state.copy(isPlaying = false, isBuffering = false)
                }
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                val transitionedId = mediaItem?.mediaId
                val expectedId = pendingTrackId
                if (expectedId != null && transitionedId != null && transitionedId != expectedId) {
                    // Ignore intermediate transition emitted from the outgoing track
                    return
                }
                if (transitionedId != null && transitionedId == expectedId) {
                    pendingTrackId = null
                }

                val queue = _uiState.value.queue
                if (queue.isEmpty() && mediaItem == null) return

                val idx = controller.currentMediaItemIndex
                val track = transitionedId?.let { id -> queue.firstOrNull { it.id == id } }
                    ?: queue.getOrNull(idx)
                    ?: return
                val resolvedIdx = queue.indexOfFirst { it.id == track.id }.let { if (it >= 0) it else idx }
                val dur = controller.duration.takeIf { it > 0L } ?: 0L

                val previousTrackId = _uiState.value.currentTrack?.id
                _uiState.update {
                    it.copy(
                        currentIndex = resolvedIdx,
                        currentTrack = track,
                        durationMs = if (dur > 0L) dur else track.durationMs,
                        positionMs = 0L,
                        isVideoContent = track.mediaType == MediaType.VIDEO
                    )
                }
                if (pauseAfterCurrentTrack && reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO) {
                    pauseAfterCurrentTrack = false
                    controller.pause()
                }
                if (track.id != previousTrackId) {
                    onTrackStarted(track.id)
                    crossfadeTriggeredForItem = null
                    if (crossfadeSeconds > 0 && reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO) {
                        rampVolume(from = 0.15f, to = 1.0f, durationMs = (crossfadeSeconds * 350L).coerceIn(300L, 2400L))
                    } else {
                        controller.volume = 1.0f
                    }
                }
                // Warm artwork cache in background ONLY for next session/neighbors without calling replaceMediaItem on active playback
                prewarmNeighborArtwork(queue, resolvedIdx)
            }

            override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
                _uiState.update { it.copy(shuffleEnabled = shuffleModeEnabled) }
            }

            override fun onRepeatModeChanged(repeatMode: Int) {
                _uiState.update { it.copy(repeatMode = repeatMode) }
            }
        })
    }

    fun playTrack(track: MediaTrack, queue: List<MediaTrack> = listOf(track)) {
        val index = queue.indexOfFirst { it.id == track.id }.let { if (it >= 0) it else 0 }
        val finalQueue = if (queue.any { it.id == track.id }) queue else listOf(track) + queue
        val controller = mediaController
        if (controller == null) {
            pendingQueue = finalQueue to index
            pendingTrackId = track.id
            _uiState.update {
                it.copy(
                    currentTrack = track,
                    queue = finalQueue,
                    currentIndex = index,
                    durationMs = track.durationMs,
                    positionMs = 0L,
                    isBuffering = true,
                    isVideoContent = track.mediaType == MediaType.VIDEO
                )
            }
            connect()
        } else {
            playQueueInternal(controller, finalQueue, index)
        }
    }

    private fun playQueueInternal(controller: MediaController, tracks: List<MediaTrack>, startIndex: Int) {
        if (tracks.isEmpty()) return
        val safeIdx = startIndex.coerceIn(0, tracks.lastIndex)
        val selected = tracks[safeIdx]

        // Immediately stop stale progress polling so the outgoing track's position never overwrites the new track
        stopProgressPolling()
        artworkWarmupJob?.cancel()
        pendingTrackId = selected.id

        val currentState = _uiState.value
        val sameQueue = currentState.queue.size == tracks.size &&
            controller.mediaItemCount == tracks.size &&
            currentState.queue.indices.all { currentState.queue[it].id == tracks[it].id }

        _uiState.update {
            it.copy(
                currentTrack = selected,
                queue = tracks,
                currentIndex = safeIdx,
                durationMs = selected.durationMs,
                positionMs = 0L,
                isBuffering = true,
                isVideoContent = selected.mediaType == MediaType.VIDEO
            )
        }

        if (sameQueue && safeIdx in 0 until controller.mediaItemCount) {
            // Instant zero-rebuild seek within the already loaded queue
            controller.seekToDefaultPosition(safeIdx)
            if (controller.playbackState == Player.STATE_IDLE || controller.playbackState == Player.STATE_ENDED) {
                controller.prepare()
            }
            controller.play()
        } else {
            // Build and start playback immediately (0ms delay) without blocking on bitmap decoding
            val mediaItems = tracks.map { track ->
                buildMediaItem(track, artworkByteCache[track.id])
            }
            controller.setMediaItems(mediaItems, safeIdx, 0L)
            controller.prepare()
            controller.play()
        }

        onTrackStarted(selected.id)
        prewarmNeighborArtwork(tracks, safeIdx)
    }

    private fun prewarmNeighborArtwork(tracks: List<MediaTrack>, currentIdx: Int) {
        artworkWarmupJob?.cancel()
        artworkWarmupJob = scope.launch(Dispatchers.IO) {
            val indices = listOf(currentIdx, currentIdx + 1, currentIdx - 1, currentIdx + 2)
                .filter { it in tracks.indices && !artworkByteCache.containsKey(tracks[it].id) }
            for (idx in indices) {
                if (!isActive) break
                loadArtworkBytes(tracks[idx])
            }
        }
    }

    fun dismissPlayback() {
        pendingQueue = null
        pendingTrackId = null
        artworkWarmupJob?.cancel()
        artworkWarmupJob = null
        stopProgressPolling()
        mediaController?.let { controller ->
            runCatching {
                controller.pause()
                controller.stop()
                controller.clearMediaItems()
            }
        }
        _uiState.value = PlaybackUiState()
    }

    fun playNextInQueue(track: MediaTrack) {
        val controller = mediaController ?: return
        val currentQueue = _uiState.value.queue.toMutableList()
        if (currentQueue.isEmpty()) {
            playTrack(track)
            return
        }
        val insertIndex = (_uiState.value.currentIndex + 1).coerceAtMost(currentQueue.size)
        currentQueue.add(insertIndex, track)
        val mediaItem = buildMediaItem(track, artworkByteCache[track.id])
        controller.addMediaItem(insertIndex, mediaItem)
        _uiState.update { it.copy(queue = currentQueue) }
        if (!artworkByteCache.containsKey(track.id)) {
            scope.launch(Dispatchers.IO) {
                loadArtworkBytes(track)
            }
        }
    }

    fun moveQueueItem(fromIndex: Int, toIndex: Int) {
        val currentQueue = _uiState.value.queue.toMutableList()
        if (fromIndex !in currentQueue.indices || toIndex !in currentQueue.indices || fromIndex == toIndex) return
        val item = currentQueue.removeAt(fromIndex)
        currentQueue.add(toIndex, item)

        val currentTrackId = _uiState.value.currentTrack?.id
        val newCurrentIndex = currentTrackId?.let { id ->
            currentQueue.indexOfFirst { it.id == id }
        }?.takeIf { it >= 0 } ?: _uiState.value.currentIndex

        mediaController?.let { controller ->
            if (fromIndex in 0 until controller.mediaItemCount && toIndex in 0 until controller.mediaItemCount) {
                runCatching { controller.moveMediaItem(fromIndex, toIndex) }
            }
        }
        _uiState.update { state ->
            state.copy(
                queue = currentQueue,
                currentIndex = newCurrentIndex
            )
        }
    }

    fun setPauseAtEndOfTrack(enabled: Boolean) {
        pauseAfterCurrentTrack = enabled
    }

    fun removeQueueItems(indices: Set<Int>) {
        if (indices.isEmpty()) return
        val currentQueue = _uiState.value.queue.toMutableList()
        val sortedDesc = indices.filter { it in currentQueue.indices }.sortedDescending()
        if (sortedDesc.isEmpty()) return

        val controller = mediaController
        val currentIdx = _uiState.value.currentIndex
        for (idx in sortedDesc) {
            currentQueue.removeAt(idx)
            if (controller != null && idx in 0 until controller.mediaItemCount) {
                runCatching { controller.removeMediaItem(idx) }
            }
        }
        if (currentQueue.isEmpty()) {
            dismissPlayback()
            return
        }
        val activeId = _uiState.value.currentTrack?.id
        val newIndex = activeId?.let { id -> currentQueue.indexOfFirst { it.id == id } }
            ?.takeIf { it >= 0 }
            ?: currentIdx.coerceIn(0, currentQueue.lastIndex)
        _uiState.update { state ->
            state.copy(
                queue = currentQueue,
                currentIndex = newIndex,
                currentTrack = currentQueue.getOrNull(newIndex)
            )
        }
    }

    fun clearQueue(keepCurrent: Boolean = true) {
        val state = _uiState.value
        val current = state.currentTrack
        if (!keepCurrent || current == null) {
            dismissPlayback()
            return
        }
        val currentIdx = state.currentIndex.coerceIn(0, (state.queue.size - 1).coerceAtLeast(0))
        val controller = mediaController
        if (controller != null && controller.mediaItemCount > 1) {
            for (i in (controller.mediaItemCount - 1) downTo 0) {
                if (i != currentIdx) {
                    runCatching { controller.removeMediaItem(i) }
                }
            }
        }
        _uiState.update {
            it.copy(
                queue = listOf(current),
                currentIndex = 0
            )
        }
    }

    fun appendTracksToQueue(tracks: List<MediaTrack>, autoStartIfEnded: Boolean = false) {
        if (tracks.isEmpty()) return
        val controller = mediaController ?: return
        val existingIds = _uiState.value.queue.map { it.id }.toSet()
        val additions = tracks.filter { it.id !in existingIds }
        if (additions.isEmpty()) return

        val currentQueue = _uiState.value.queue.toMutableList()
        val startAddIdx = currentQueue.size
        currentQueue.addAll(additions)
        val items = additions.map { buildMediaItem(it, artworkByteCache[it.id]) }
        controller.addMediaItems(items)
        _uiState.update { it.copy(queue = currentQueue) }
        if (autoStartIfEnded && controller.playbackState == Player.STATE_ENDED && startAddIdx < controller.mediaItemCount) {
            controller.seekTo(startAddIdx, 0L)
            controller.prepare()
            controller.play()
        }
    }

    private fun buildMediaItem(track: MediaTrack, artworkBytes: ByteArray?): MediaItem {
        val cleanArtist = sanitizeArtist(track.artist, track.title, track.uriString, track.mediaType)
        val metaBuilder = MediaMetadata.Builder()
            .setTitle(track.title)
            .setArtist(cleanArtist)
            .setAlbumTitle(track.album.takeIf { it.isNotBlank() && !it.equals("<unknown>", true) } ?: "OneCraft")
        if (artworkBytes != null && artworkBytes.isNotEmpty()) {
            metaBuilder.setArtworkData(artworkBytes, MediaMetadata.PICTURE_TYPE_FRONT_COVER)
        } else if (!track.artworkUriString.isNullOrBlank()) {
            runCatching { Uri.parse(track.artworkUriString) }.getOrNull()?.let { artUri ->
                metaBuilder.setArtworkUri(artUri)
            }
        }
        return MediaItem.Builder()
            .setMediaId(track.id)
            .setUri(Uri.parse(track.uriString))
            .setMediaMetadata(metaBuilder.build())
            .build()
    }

    private fun sanitizeArtist(artist: String?, title: String?, uriString: String?, mediaType: MediaType): String {
        val trimmed = artist?.trim().orEmpty()
        val isMissing = trimmed.isEmpty() ||
            trimmed.equals("<unknown>", ignoreCase = true) ||
            trimmed.equals("unknown", ignoreCase = true) ||
            trimmed.equals("unknown artist", ignoreCase = true) ||
            trimmed.equals("onecraft artist", ignoreCase = true)
        if (!isMissing) return trimmed

        // Try parsing "Artist - Title" from track title or filename
        val candidates = listOfNotNull(
            title?.trim()?.takeIf { it.isNotEmpty() },
            uriString?.substringAfterLast('/')?.substringBeforeLast('.')?.let {
                runCatching { Uri.decode(it) }.getOrDefault(it)
            }?.trim()?.takeIf { it.isNotEmpty() }
        )
        for (candidate in candidates) {
            val sep = listOf(" - ", " – ", " — ").firstOrNull { candidate.contains(it) }
            if (sep != null) {
                val parsed = candidate.substringBefore(sep).trim()
                if (parsed.length in 2..60 && !parsed.equals("track", ignoreCase = true)) {
                    return parsed
                }
            }
        }
        return if (mediaType == MediaType.VIDEO) "OneCraft Video" else "OneCraft"
    }

    private fun loadArtworkBytes(track: MediaTrack): ByteArray? {
        artworkByteCache[track.id]?.let { return it }
        var bitmap: Bitmap? = null

        // 1. Try explicit artwork URI (MediaStore album art or content URI)
        if (!track.artworkUriString.isNullOrBlank()) {
            val artUri = runCatching { Uri.parse(track.artworkUriString) }.getOrNull()
            if (artUri != null) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && artUri.scheme == "content") {
                    bitmap = runCatching {
                        context.contentResolver.loadThumbnail(artUri, Size(320, 320), null)
                    }.getOrNull()
                }
                if (bitmap == null) {
                    bitmap = runCatching {
                        context.contentResolver.openInputStream(artUri)?.use { input ->
                            BitmapFactory.decodeStream(input)
                        }
                    }.getOrNull()
                }
            }
        }

        // 2. Try MediaStore / MediaMetadataRetriever for local video frame or audio cover
        if (bitmap == null) {
            val mediaUri = runCatching { Uri.parse(track.uriString) }.getOrNull()
            if (mediaUri != null && (mediaUri.scheme == "content" || mediaUri.scheme == "file")) {
                if (track.mediaType == MediaType.VIDEO && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && mediaUri.scheme == "content") {
                    bitmap = runCatching {
                        context.contentResolver.loadThumbnail(mediaUri, Size(360, 360), null)
                    }.getOrNull()
                }
                if (bitmap == null) {
                    val retriever = MediaMetadataRetriever()
                    try {
                        retriever.setDataSource(context, mediaUri)
                        if (track.mediaType == MediaType.VIDEO) {
                            bitmap = retriever.getFrameAtTime(1_000_000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                                ?: retriever.getFrameAtTime(-1L)
                        } else {
                            retriever.embeddedPicture?.let { picBytes ->
                                bitmap = BitmapFactory.decodeByteArray(picBytes, 0, picBytes.size)
                            }
                        }
                    } catch (_: Throwable) {
                    } finally {
                        runCatching { retriever.release() }
                    }
                }
                if (bitmap == null && track.mediaType == MediaType.VIDEO && mediaUri.scheme == "content") {
                    runCatching { ContentUris.parseId(mediaUri) }.getOrNull()?.let { id ->
                        @Suppress("DEPRECATION")
                        bitmap = runCatching {
                            MediaStore.Video.Thumbnails.getThumbnail(
                                context.contentResolver,
                                id,
                                MediaStore.Video.Thumbnails.MINI_KIND,
                                null
                            )
                        }.getOrNull()
                    }
                }
            }
        }

        // 3. Fallback to bundled cover drawable or OneCraft vector brand logo
        if (bitmap == null && track.artworkResId != null) {
            bitmap = decodeDrawableToBitmap(track.artworkResId, 320)
        }
        if (bitmap == null) {
            bitmap = decodeDrawableToBitmap(R.drawable.ic_onecraft_logo, 320)
        }

        val raw = bitmap ?: return null
        return try {
            val maxDim = max(raw.width, raw.height).coerceAtLeast(1)
            val scaled = if (maxDim > 320) {
                val ratio = 320f / maxDim.toFloat()
                Bitmap.createScaledBitmap(
                    raw,
                    (raw.width * ratio).toInt().coerceAtLeast(1),
                    (raw.height * ratio).toInt().coerceAtLeast(1),
                    true
                )
            } else {
                raw
            }
            val bytes = ByteArrayOutputStream().use { out ->
                scaled.compress(Bitmap.CompressFormat.JPEG, 85, out)
                out.toByteArray()
            }
            if (bytes.isNotEmpty()) {
                artworkByteCache[track.id] = bytes
            }
            if (scaled !== raw && !scaled.isRecycled) {
                scaled.recycle()
            }
            bytes
        } catch (_: Throwable) {
            null
        }
    }

    private fun decodeDrawableToBitmap(resId: Int, targetSizePx: Int): Bitmap? = try {
        BitmapFactory.decodeResource(context.resources, resId) ?: run {
            val drawable = androidx.core.content.ContextCompat.getDrawable(context, resId)
                ?: return null
            val bmp = Bitmap.createBitmap(targetSizePx, targetSizePx, Bitmap.Config.ARGB_8888)
            val canvas = android.graphics.Canvas(bmp)
            if (resId == R.drawable.ic_onecraft_logo) {
                canvas.drawColor(0xFF1A73E8.toInt())
                val pad = (targetSizePx * 0.08f).toInt()
                drawable.setBounds(pad, pad, targetSizePx - pad, targetSizePx - pad)
            } else {
                canvas.drawColor(android.graphics.Color.BLACK)
                val pad = (targetSizePx * 0.14f).toInt()
                drawable.setBounds(pad, pad, targetSizePx - pad, targetSizePx - pad)
            }
            drawable.draw(canvas)
            bmp
        }
    } catch (_: Throwable) {
        null
    }

    fun togglePlayPause() {
        val controller = mediaController ?: return
        if (controller.isPlaying) {
            if (fadeOutBeforePausing) {
                rampVolumeThen(from = controller.volume.coerceIn(0.1f, 1f), to = 0f, durationMs = 260L) {
                    controller.pause()
                    controller.volume = 1f
                }
            } else {
                controller.pause()
            }
        } else {
            volumeRampJob?.cancel()
            val current = _uiState.value.currentTrack
            if (controller.playbackState == Player.STATE_IDLE && current != null) {
                playTrack(current, _uiState.value.queue)
            } else {
                if (fadeOutBeforePausing) {
                    rampVolume(from = 0.08f, to = 1f, durationMs = 240L)
                } else {
                    controller.volume = 1f
                }
                controller.play()
            }
        }
    }

    private fun rampVolume(from: Float, to: Float, durationMs: Long) {
        val controller = mediaController ?: return
        volumeRampJob?.cancel()
        volumeRampJob = scope.launch {
            val steps = 10
            val stepMs = (durationMs / steps).coerceAtLeast(16L)
            for (i in 0..steps) {
                val frac = i.toFloat() / steps.toFloat()
                controller.volume = (from + (to - from) * frac).coerceIn(0f, 1f)
                delay(stepMs)
            }
        }
    }

    private fun rampVolumeThen(from: Float, to: Float, durationMs: Long, onDone: () -> Unit) {
        val controller = mediaController ?: return
        volumeRampJob?.cancel()
        volumeRampJob = scope.launch {
            val steps = 8
            val stepMs = (durationMs / steps).coerceAtLeast(16L)
            for (i in 0..steps) {
                val frac = i.toFloat() / steps.toFloat()
                controller.volume = (from + (to - from) * frac).coerceIn(0f, 1f)
                delay(stepMs)
            }
            onDone()
        }
    }

    fun seekTo(positionMs: Long) {
        mediaController?.seekTo(positionMs.coerceAtLeast(0L))
        _uiState.update { it.copy(positionMs = positionMs.coerceAtLeast(0L)) }
    }

    fun skipNext() {
        val controller = mediaController ?: return
        val queue = _uiState.value.queue
        if (controller.hasNextMediaItem()) {
            val nextIdx = controller.nextMediaItemIndex
            queue.getOrNull(nextIdx)?.let { nextTrack ->
                stopProgressPolling()
                pendingTrackId = nextTrack.id
                _uiState.update {
                    it.copy(
                        currentTrack = nextTrack,
                        currentIndex = nextIdx,
                        durationMs = nextTrack.durationMs,
                        positionMs = 0L,
                        isBuffering = true,
                        isVideoContent = nextTrack.mediaType == MediaType.VIDEO
                    )
                }
            }
            controller.seekToNextMediaItem()
            if (!controller.playWhenReady) controller.play()
        } else if (controller.mediaItemCount > 0) {
            queue.firstOrNull()?.let { firstTrack ->
                stopProgressPolling()
                pendingTrackId = firstTrack.id
                _uiState.update {
                    it.copy(
                        currentTrack = firstTrack,
                        currentIndex = 0,
                        durationMs = firstTrack.durationMs,
                        positionMs = 0L,
                        isBuffering = true,
                        isVideoContent = firstTrack.mediaType == MediaType.VIDEO
                    )
                }
            }
            controller.seekTo(0, 0L)
            if (!controller.playWhenReady) controller.play()
        }
    }

    fun skipPrevious() {
        val controller = mediaController ?: return
        val queue = _uiState.value.queue
        if (controller.currentPosition > 3000L) {
            controller.seekTo(0L)
            _uiState.update { it.copy(positionMs = 0L) }
        } else if (controller.hasPreviousMediaItem()) {
            val prevIdx = controller.previousMediaItemIndex
            queue.getOrNull(prevIdx)?.let { prevTrack ->
                stopProgressPolling()
                pendingTrackId = prevTrack.id
                _uiState.update {
                    it.copy(
                        currentTrack = prevTrack,
                        currentIndex = prevIdx,
                        durationMs = prevTrack.durationMs,
                        positionMs = 0L,
                        isBuffering = true,
                        isVideoContent = prevTrack.mediaType == MediaType.VIDEO
                    )
                }
            }
            controller.seekToPreviousMediaItem()
            if (!controller.playWhenReady) controller.play()
        } else {
            controller.seekTo(0L)
            _uiState.update { it.copy(positionMs = 0L) }
        }
    }

    fun setPlaybackSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.5f, 2.5f)
        val pitch = _uiState.value.playbackPitch
        mediaController?.setPlaybackParameters(
            androidx.media3.common.PlaybackParameters(clamped, pitch)
        )
        _uiState.update { it.copy(playbackSpeed = clamped) }
    }

    fun setPlaybackPitch(pitch: Float) {
        val clamped = pitch.coerceIn(0.5f, 2.0f)
        val speed = _uiState.value.playbackSpeed
        mediaController?.setPlaybackParameters(
            androidx.media3.common.PlaybackParameters(speed, clamped)
        )
        _uiState.update { it.copy(playbackPitch = clamped) }
    }

    fun toggleShuffle() {
        val controller = mediaController ?: return
        controller.shuffleModeEnabled = !controller.shuffleModeEnabled
    }

    fun cycleRepeatMode() {
        val controller = mediaController ?: return
        controller.repeatMode = when (controller.repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
    }

    fun setRepeatMode(repeatMode: Int) {
        val controller = mediaController ?: return
        controller.repeatMode = repeatMode
        _uiState.update { it.copy(repeatMode = repeatMode) }
    }

    fun pause() {
        mediaController?.pause()
    }

    fun updateCurrentTrackMetadata(updated: MediaTrack) {
        artworkByteCache.remove(updated.id)
        _uiState.update { state ->
            val updatedQueue = state.queue.map { if (it.id == updated.id) updated else it }
            state.copy(
                currentTrack = if (state.currentTrack?.id == updated.id) updated else state.currentTrack,
                queue = updatedQueue
            )
        }
        val controller = mediaController ?: return
        val idx = _uiState.value.queue.indexOfFirst { it.id == updated.id }
        if (idx in 0 until controller.mediaItemCount) {
            scope.launch {
                val bytes = withContext(Dispatchers.IO) { loadArtworkBytes(updated) }
                if (_uiState.value.queue.getOrNull(idx)?.id != updated.id) return@launch
                val newItem = buildMediaItem(updated, bytes)
                if (idx == controller.currentMediaItemIndex) {
                    val savedPos = controller.currentPosition
                    val wasPlaying = controller.isPlaying
                    runCatching {
                        controller.replaceMediaItem(idx, newItem)
                        if (savedPos > 0L) controller.seekTo(savedPos)
                        if (wasPlaying && !controller.isPlaying) controller.play()
                    }
                } else {
                    runCatching { controller.replaceMediaItem(idx, newItem) }
                }
            }
        }
    }

    fun applyEqualizerState(state: EqualizerState) {
        val controller = mediaController ?: return
        controller.sendCustomCommand(
            SessionCommand(OneCraftMediaSessionService.CMD_APPLY_AUDIO_EFFECTS, Bundle.EMPTY),
            state.toBundle()
        )
    }

    fun applyAudioEngineSettings(
        skipSilence: Boolean,
        pauseOnHeadsetDisconnect: Boolean,
        crossfadeSec: Int = crossfadeSeconds,
        fadeOnPause: Boolean = fadeOutBeforePausing,
        bitPerfectUsbDac: Boolean = false
    ) {
        crossfadeSeconds = crossfadeSec.coerceIn(0, 12)
        fadeOutBeforePausing = fadeOnPause
        val controller = mediaController ?: return
        controller.sendCustomCommand(
            SessionCommand(OneCraftMediaSessionService.CMD_SET_SKIP_SILENCE, Bundle.EMPTY),
            Bundle().apply { putBoolean(OneCraftMediaSessionService.EXTRA_ENABLED, skipSilence) }
        )
        controller.sendCustomCommand(
            SessionCommand(OneCraftMediaSessionService.CMD_SET_NOISY_PAUSE, Bundle.EMPTY),
            Bundle().apply { putBoolean(OneCraftMediaSessionService.EXTRA_ENABLED, pauseOnHeadsetDisconnect) }
        )
        controller.sendCustomCommand(
            SessionCommand(OneCraftMediaSessionService.CMD_SET_BIT_PERFECT_USB, Bundle.EMPTY),
            Bundle().apply { putBoolean(OneCraftMediaSessionService.EXTRA_ENABLED, bitPerfectUsbDac) }
        )
    }

    private fun startProgressPolling() {
        progressJob?.cancel()
        progressJob = scope.launch {
            while (isActive) {
                val controller = mediaController
                if (controller != null && _uiState.value.currentTrack != null && pendingTrackId == null) {
                    val pos = controller.currentPosition.coerceAtLeast(0L)
                    val dur = controller.duration.takeIf { it > 0L } ?: 0L
                    val cfMs = crossfadeSeconds * 1000L
                    val activeId = controller.currentMediaItem?.mediaId
                    if (cfMs > 0L && dur > cfMs + 2000L && controller.hasNextMediaItem() &&
                        dur - pos <= cfMs && crossfadeTriggeredForItem != activeId
                    ) {
                        crossfadeTriggeredForItem = activeId
                        val fadeOutDur = (dur - pos).coerceIn(500L, 3500L)
                        rampVolume(from = controller.volume.coerceIn(0.2f, 1f), to = 0.15f, durationMs = fadeOutDur)
                    }
                    _uiState.update { state ->
                        if (state.currentTrack == null) state
                        else state.copy(
                            positionMs = pos,
                            durationMs = if (dur > 0L) dur else state.durationMs,
                            isPlaying = controller.isPlaying
                        )
                    }
                }
                delay(250L)
            }
        }
    }

    private fun stopProgressPolling() {
        progressJob?.cancel()
        progressJob = null
    }

    fun release() {
        stopProgressPolling()
        controllerFuture?.let { MediaController.releaseFuture(it) }
        controllerFuture = null
        mediaController = null
    }
}
