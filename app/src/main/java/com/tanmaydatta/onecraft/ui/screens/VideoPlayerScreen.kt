package com.tanmaydatta.onecraft.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.media.AudioManager
import android.provider.Settings
import android.view.LayoutInflater
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.ClosedCaption
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.ClosedCaption
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.VideoSize
import androidx.media3.common.text.CueGroup
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.tanmaydatta.onecraft.R
import com.tanmaydatta.onecraft.data.model.MediaTrack
import android.content.Intent
import android.net.Uri
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import coil.compose.SubcomposeAsyncImage
import com.tanmaydatta.onecraft.data.local.SmartMetadataCacheEntity
import com.tanmaydatta.onecraft.metadata.LyricsUiState
import com.tanmaydatta.onecraft.metadata.SmartTitleCleaner
import com.tanmaydatta.onecraft.playback.PlaybackUiState
import com.tanmaydatta.onecraft.ui.components.SmartSourceAvatar
import com.tanmaydatta.onecraft.ui.components.YouTubeStyleVideoCard
import com.tanmaydatta.onecraft.ui.components.cleanArtistLabel
import com.tanmaydatta.onecraft.ui.components.formatDuration
import com.tanmaydatta.onecraft.ui.components.rememberSizedImageRequest
import com.tanmaydatta.onecraft.ui.components.rememberVideoFrameImageRequest
import java.io.File
import java.util.Locale
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

@androidx.annotation.OptIn(UnstableApi::class)
enum class VideoAspectRatioMode(
    val label: String,
    val resizeMode: Int
) {
    FIT("Fit", AspectRatioFrameLayout.RESIZE_MODE_FIT),
    FILL("Fill", AspectRatioFrameLayout.RESIZE_MODE_FILL),
    ZOOM("Zoom", AspectRatioFrameLayout.RESIZE_MODE_ZOOM);

    fun next(): VideoAspectRatioMode = when (this) {
        FIT -> FILL
        FILL -> ZOOM
        ZOOM -> FIT
    }
}

@androidx.annotation.OptIn(UnstableApi::class)
@Composable
fun VideoPlayerScreen(
    playbackState: PlaybackUiState,
    player: Player?,
    allVideos: List<MediaTrack>,
    isFullScreen: Boolean,
    isInPipMode: Boolean,
    lyricsState: LyricsUiState = LyricsUiState(),
    onBack: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onPause: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrevious: () -> Unit,
    onSetSpeed: (Float) -> Unit,
    onSetRepeatMode: (Int) -> Unit,
    onToggleLike: (MediaTrack) -> Unit,
    onAddToPlaylist: (MediaTrack) -> Unit,
    onSelectVideo: (MediaTrack) -> Unit,
    onToggleFullScreen: () -> Unit,
    onEnterPipMode: () -> Unit,
    onDownloadTrack: (MediaTrack) -> Unit = {},
    onShareTrack: (MediaTrack) -> Unit = {},
    onAudioMode: (MediaTrack) -> Unit = {},
    onDeleteTrack: (MediaTrack) -> Unit = {},
    smartMetadataMap: Map<String, SmartMetadataCacheEntity> = emptyMap(),
    hiddenWikiTrackIds: Set<String> = emptySet(),
    onHideWikipediaCard: (MediaTrack) -> Unit = {},
    onUnhideWikipediaCard: (MediaTrack) -> Unit = {},
    onRequestResolveMetadata: (MediaTrack) -> Unit = {},
    onRefreshMetadataMatch: (MediaTrack, String) -> Unit = { _, _ -> },
    onFetchEmbedPoster: (MediaTrack) -> Unit = {}
) {
    val track = playbackState.currentTrack ?: return
    val currentSmartMetadata = smartMetadataMap[track.id]
    LaunchedEffect(track.id) {
        if (currentSmartMetadata == null || currentSmartMetadata.extract.isBlank()) {
            onRequestResolveMetadata(track)
        }
    }
    val context = LocalContext.current
    val view = LocalView.current
    val density = LocalDensity.current
    val configuration = LocalConfiguration.current

    var controlsVisible by rememberSaveable { mutableStateOf(true) }
    var aspectRatioMode by rememberSaveable { mutableStateOf(VideoAspectRatioMode.FIT) }
    var selectedQualityPreset by rememberSaveable { mutableStateOf(VideoQualityPreset.AUTO) }
    var autoplayEnabled by rememberSaveable { mutableStateOf(true) }
    var ambientModeEnabled by rememberSaveable { mutableStateOf(true) }
    var stableVolumeEnabled by rememberSaveable { mutableStateOf(false) }
    var isScreenLocked by rememberSaveable { mutableStateOf(false) }
    var showUnlockPrompt by remember { mutableStateOf(false) }
    var unlockPromptTick by remember { mutableIntStateOf(0) }
    var showCaptionsOverlay by rememberSaveable { mutableStateOf(true) }

    var settingsPage by remember { mutableStateOf<VideoSettingsSheetPage?>(null) }
    var showMoreVideos by remember { mutableStateOf(false) }
    var showDescriptionSheet by remember { mutableStateOf(false) }
    var activeSleepTimer by rememberSaveable { mutableStateOf(VideoSleepTimerOption.OFF) }
    var sleepRemainingSec by remember { mutableIntStateOf(0) }

    var isScrubbing by remember { mutableStateOf(false) }
    var interactionTick by remember { mutableIntStateOf(0) }
    var statusHudLabel by remember { mutableStateOf<String?>(null) }
    var forcePortrait by remember { mutableStateOf(false) }
    var playerViewRef by remember { mutableStateOf<PlayerView?>(null) }

    // Live ExoPlayer subtitle cues
    var liveCueText by remember { mutableStateOf("") }

    // Double-tap seek gesture HUD state
    var doubleTapSide by remember { mutableStateOf<DoubleTapSeekSide?>(null) }
    var doubleTapSeconds by remember { mutableIntStateOf(0) }
    var doubleTapTick by remember { mutableIntStateOf(0) }

    // Long-press 2x speed boost state
    var isSpeedBoostActive by remember { mutableStateOf(false) }
    var preBoostSpeed by remember { mutableFloatStateOf(1.0f) }

    // Vertical swipe brightness & volume HUD state
    var activeGestureHudType by remember { mutableStateOf<GestureAdjustType?>(null) }
    var activeGestureHudFraction by remember { mutableFloatStateOf(0.5f) }
    var gestureHudDismissTick by remember { mutableIntStateOf(0) }

    // Live ExoPlayer track & quality state
    var playerTracksVersion by remember { mutableIntStateOf(0) }
    var videoHeightPx by remember { mutableIntStateOf(0) }
    var bufferedPositionMs by remember { mutableLongStateOf(0L) }

    val latestPositionMs by rememberUpdatedState(playbackState.positionMs)
    val latestDurationMs by rememberUpdatedState(playbackState.durationMs)
    val latestSpeed by rememberUpdatedState(playbackState.playbackSpeed)
    val latestTrack by rememberUpdatedState(track)
    val latestAllVideos by rememberUpdatedState(allVideos)
    val latestAutoplay by rememberUpdatedState(autoplayEnabled)
    val latestSleepTimer by rememberUpdatedState(activeSleepTimer)
    val loopVideo = playbackState.repeatMode == Player.REPEAT_MODE_ONE

    val chapters = remember(track.id, playbackState.durationMs, track.durationMs) {
        buildChaptersForVideo(playbackState.durationMs.takeIf { it > 0L } ?: track.durationMs)
    }
    val activeChapter = remember(chapters, playbackState.positionMs) {
        chapters.lastOrNull { playbackState.positionMs >= it.startMs } ?: chapters.first()
    }
    val otherVideos = remember(allVideos, track.id) {
        allVideos.filter { it.id != track.id }
    }
    val nextSuggestedVideo = remember(allVideos, track.id) {
        if (allVideos.size <= 1) null
        else {
            val idx = allVideos.indexOfFirst { it.id == track.id }
            if (idx >= 0) allVideos[(idx + 1) % allVideos.size] else allVideos.firstOrNull { it.id != track.id }
        }
    }

    val syncedLines = lyricsState.activeResult?.lines.orEmpty()
    val fallbackSyncedLine = remember(syncedLines, playbackState.positionMs) {
        if (syncedLines.isEmpty()) ""
        else syncedLines.lastOrNull { it.timeMs <= playbackState.positionMs }?.text.orEmpty()
    }
    val activeSubtitleText = remember(showCaptionsOverlay, liveCueText, fallbackSyncedLine) {
        if (!showCaptionsOverlay) ""
        else liveCueText.ifBlank { fallbackSyncedLine }
    }

    // Observe ExoPlayer tracks, cues, video dimensions, and end-of-video
    DisposableEffect(player) {
        if (player == null) return@DisposableEffect onDispose {}
        videoHeightPx = player.videoSize.height
        bufferedPositionMs = player.bufferedPosition.coerceAtLeast(0L)
        playerTracksVersion++

        val listener = object : Player.Listener {
            override fun onTracksChanged(tracks: Tracks) {
                playerTracksVersion++
            }

            override fun onVideoSizeChanged(videoSize: VideoSize) {
                videoHeightPx = videoSize.height
            }

            override fun onCues(cueGroup: CueGroup) {
                liveCueText = cueGroup.cues
                    .mapNotNull { it.text?.toString()?.trim() }
                    .filter { it.isNotBlank() }
                    .joinToString("\n")
            }

            override fun onPlaybackStateChanged(state: Int) {
                bufferedPositionMs = player.bufferedPosition.coerceAtLeast(0L)
                if (state == Player.STATE_ENDED) {
                    if (latestSleepTimer == VideoSleepTimerOption.END_OF_VIDEO) {
                        activeSleepTimer = VideoSleepTimerOption.OFF
                        onPause()
                        statusHudLabel = "Sleep timer paused video"
                    } else if (player.repeatMode != Player.REPEAT_MODE_ONE && latestAutoplay) {
                        val videos = latestAllVideos
                        val idx = videos.indexOfFirst { it.id == latestTrack.id }
                        if (videos.size > 1) {
                            val nextVideo = if (idx >= 0) videos[(idx + 1) % videos.size] else videos.first()
                            if (nextVideo.id != latestTrack.id) {
                                onSelectVideo(nextVideo)
                            }
                        }
                    }
                }
            }
        }
        player.addListener(listener)
        onDispose { player.removeListener(listener) }
    }

    LaunchedEffect(player, playbackState.positionMs) {
        if (player != null) {
            bufferedPositionMs = player.bufferedPosition.coerceAtLeast(playbackState.positionMs)
        }
    }

    LaunchedEffect(activeSleepTimer) {
        val mins = activeSleepTimer.minutes
        if (mins != null && mins > 0) {
            sleepRemainingSec = mins * 60
            while (sleepRemainingSec > 0) {
                delay(1_000L)
                sleepRemainingSec--
            }
            if (activeSleepTimer.minutes == mins) {
                onPause()
                activeSleepTimer = VideoSleepTimerOption.OFF
                statusHudLabel = "Sleep timer paused video"
            }
        } else {
            sleepRemainingSec = 0
        }
    }

    LaunchedEffect(player, stableVolumeEnabled) {
        if (player != null) {
            player.volume = if (stableVolumeEnabled) 0.92f else 1.0f
        }
    }

    DisposableEffect(view, playbackState.isPlaying) {
        view.keepScreenOn = playbackState.isPlaying
        onDispose { view.keepScreenOn = false }
    }

    DisposableEffect(view, context) {
        val activity = context.findVideoHostActivity()
        val window = activity?.window
        val controller = if (window != null && !view.isInEditMode) {
            WindowCompat.getInsetsController(window, view)
        } else null
        val prevLightStatus = controller?.isAppearanceLightStatusBars ?: false
        val prevLightNav = controller?.isAppearanceLightNavigationBars ?: false
        val prevBrightness = window?.attributes?.screenBrightness ?: -1f
        controller?.isAppearanceLightStatusBars = false
        controller?.isAppearanceLightNavigationBars = false

        onDispose {
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            window?.let { win ->
                win.attributes = win.attributes.apply { screenBrightness = prevBrightness }
            }
            controller?.show(WindowInsetsCompat.Type.systemBars())
            controller?.isAppearanceLightStatusBars = prevLightStatus
            controller?.isAppearanceLightNavigationBars = prevLightNav
            view.post {
                view.requestLayout()
                ViewCompat.requestApplyInsets(view)
            }
        }
    }

    DisposableEffect(isFullScreen, forcePortrait, isInPipMode, view, context) {
        val activity = context.findVideoHostActivity()
        val window = activity?.window
        val controller = if (window != null && !view.isInEditMode) {
            WindowCompat.getInsetsController(window, view)
        } else null

        if (isFullScreen && !isInPipMode) {
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            controller?.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller?.hide(WindowInsetsCompat.Type.systemBars())
        } else if (forcePortrait && !isInPipMode) {
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_USER_PORTRAIT
            controller?.show(WindowInsetsCompat.Type.systemBars())
        } else {
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            controller?.show(WindowInsetsCompat.Type.systemBars())
        }
        view.post {
            view.requestLayout()
            ViewCompat.requestApplyInsets(view)
        }

        onDispose {}
    }

    BackHandler {
        when {
            settingsPage != null -> settingsPage = null
            showDescriptionSheet -> showDescriptionSheet = false
            showMoreVideos -> showMoreVideos = false
            isScreenLocked -> {
                showUnlockPrompt = true
                unlockPromptTick++
            }
            isFullScreen -> {
                forcePortrait = true
                onToggleFullScreen()
            }
            else -> onBack()
        }
    }

    LaunchedEffect(
        controlsVisible,
        playbackState.isPlaying,
        isScrubbing,
        settingsPage,
        showMoreVideos,
        interactionTick
    ) {
        if (controlsVisible && playbackState.isPlaying && !isScrubbing && settingsPage == null && !showMoreVideos) {
            delay(3_500L)
            controlsVisible = false
        }
    }

    LaunchedEffect(doubleTapTick) {
        if (doubleTapTick > 0) {
            delay(850L)
            doubleTapSide = null
            doubleTapSeconds = 0
        }
    }

    LaunchedEffect(gestureHudDismissTick) {
        if (gestureHudDismissTick > 0) {
            delay(750L)
            activeGestureHudType = null
        }
    }

    LaunchedEffect(unlockPromptTick, isScreenLocked) {
        if (isScreenLocked && showUnlockPrompt) {
            delay(2_800L)
            showUnlockPrompt = false
        }
    }

    LaunchedEffect(statusHudLabel) {
        if (statusHudLabel != null) {
            delay(1_400L)
            statusHudLabel = null
        }
    }

    val captionOptions = remember(player, playerTracksVersion) {
        extractPlayerTrackOptions(player, C.TRACK_TYPE_TEXT)
    }
    val audioOptions = remember(player, playerTracksVersion) {
        extractPlayerTrackOptions(player, C.TRACK_TYPE_AUDIO)
    }
    val activeCaption = captionOptions.firstOrNull { it.isSelected }
    val captionsLabel = activeCaption?.label ?: if (showCaptionsOverlay && syncedLines.isNotEmpty()) "Synced" else "Off"
    val audioTrackLabel = audioOptions.firstOrNull { it.isSelected }?.label ?: "Original"
    val qualityLabel = remember(videoHeightPx) {
        if (videoHeightPx > 0) "${videoHeightPx}p" else "Auto"
    }
    val codecBitrateLabel = remember(track) {
        track.formatBadges.firstOrNull()
            ?: track.mimeType.substringAfterLast('/').uppercase().ifBlank { "H.264" }
    }
    val sleepTimerLabel = when {
        activeSleepTimer == VideoSleepTimerOption.OFF -> "Off"
        activeSleepTimer == VideoSleepTimerOption.END_OF_VIDEO -> "End of video"
        sleepRemainingSec > 0 -> {
            val m = sleepRemainingSec / 60
            val s = sleepRemainingSec % 60
            String.format(Locale.US, "%d:%02d", m, s)
        }
        else -> activeSleepTimer.label
    }

    val edgeGuardPx = with(density) { 48.dp.toPx() }
    val audioManager = remember(context) {
        context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(YouTubeOledBg)
            .testTag("video_player_screen")
    ) {
        val viewportWidth = maxWidth
        val viewportHeight = maxHeight
        val isLandscapeViewport = viewportWidth > viewportHeight
        val isEffectivelyFullScreen = isFullScreen || isLandscapeViewport || isInPipMode

        LaunchedEffect(isLandscapeViewport, isFullScreen, controlsVisible, isInPipMode) {
            val activity = context.findVideoHostActivity()
            val window = activity?.window
            val controller = if (window != null && !view.isInEditMode) {
                WindowCompat.getInsetsController(window, view)
            } else null
            if (!isInPipMode && (isFullScreen || isLandscapeViewport)) {
                controller?.systemBarsBehavior =
                    WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                controller?.hide(WindowInsetsCompat.Type.systemBars())
            } else if (!isInPipMode) {
                controller?.show(WindowInsetsCompat.Type.systemBars())
            }
        }

        LaunchedEffect(configuration.orientation, viewportWidth, viewportHeight) {
            playerViewRef?.post {
                playerViewRef?.requestLayout()
                playerViewRef?.invalidate()
            }
        }

        // Reusable Video Viewport Composable (16:9 edge-to-edge in Portrait, fillMaxSize in Fullscreen/PiP)
        val videoSurfaceBlock: @Composable (Modifier) -> Unit = { surfaceModifier ->
            Box(
                modifier = surfaceModifier
                    .background(Color.Black)
            ) {
                if (ambientModeEnabled && isEffectivelyFullScreen && !isInPipMode) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(
                                        Color(0xFF282828).copy(alpha = 0.32f),
                                        Color.Black
                                    )
                                )
                            )
                    )
                }

                AndroidView(
                    factory = { ctx ->
                        (LayoutInflater.from(ctx).inflate(R.layout.view_video_player, null, false) as PlayerView).apply {
                            useController = false
                            setShutterBackgroundColor(android.graphics.Color.TRANSPARENT)
                            resizeMode = aspectRatioMode.resizeMode
                            this.player = player
                            playerViewRef = this
                        }
                    },
                    update = { playerView ->
                        playerViewRef = playerView
                        if (playerView.player !== player) {
                            playerView.player = player
                        }
                        if (playerView.resizeMode != aspectRatioMode.resizeMode) {
                            playerView.resizeMode = aspectRatioMode.resizeMode
                        }
                    },
                    onRelease = { playerView ->
                        if (playerViewRef === playerView) {
                            playerViewRef = null
                        }
                        playerView.player = null
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("video_player_surface")
                )

                if (!isInPipMode) {
                    // Unified Gesture Surface: Tap, Double-Tap 10s Seek, Long-Press 2x Speed, Brightness/Volume swipe
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(isScreenLocked, settingsPage, showMoreVideos) {
                                if (settingsPage != null || showMoreVideos) return@pointerInput
                                detectTapGestures(
                                    onTap = {
                                        if (isScreenLocked) {
                                            showUnlockPrompt = !showUnlockPrompt
                                            if (showUnlockPrompt) unlockPromptTick++
                                        } else {
                                            controlsVisible = !controlsVisible
                                            if (controlsVisible) interactionTick++
                                        }
                                    },
                                    onDoubleTap = { offset ->
                                        if (isScreenLocked) {
                                            showUnlockPrompt = true
                                            unlockPromptTick++
                                            return@detectTapGestures
                                        }
                                        val widthF = size.width.toFloat().coerceAtLeast(1f)
                                        when {
                                            offset.x < widthF * 0.35f -> {
                                                val newPos = (latestPositionMs - 10_000L).coerceAtLeast(0L)
                                                onSeekTo(newPos)
                                                doubleTapSeconds = if (doubleTapSide == DoubleTapSeekSide.LEFT) {
                                                    doubleTapSeconds + 10
                                                } else 10
                                                doubleTapSide = DoubleTapSeekSide.LEFT
                                                doubleTapTick++
                                            }
                                            offset.x > widthF * 0.65f -> {
                                                val maxPos = latestDurationMs.coerceAtLeast(latestPositionMs)
                                                val newPos = (latestPositionMs + 10_000L).coerceAtMost(maxPos)
                                                onSeekTo(newPos)
                                                doubleTapSeconds = if (doubleTapSide == DoubleTapSeekSide.RIGHT) {
                                                    doubleTapSeconds + 10
                                                } else 10
                                                doubleTapSide = DoubleTapSeekSide.RIGHT
                                                doubleTapTick++
                                            }
                                            else -> {
                                                onTogglePlayPause()
                                                controlsVisible = true
                                                interactionTick++
                                            }
                                        }
                                    },
                                    onLongPress = {
                                        if (!isScreenLocked && !isSpeedBoostActive) {
                                            preBoostSpeed = latestSpeed
                                            isSpeedBoostActive = true
                                            onSetSpeed(2.0f)
                                        }
                                    },
                                    onPress = {
                                        try {
                                            tryAwaitRelease()
                                        } finally {
                                            if (isSpeedBoostActive) {
                                                isSpeedBoostActive = false
                                                onSetSpeed(preBoostSpeed)
                                            }
                                        }
                                    }
                                )
                            }
                            .pointerInput(isScreenLocked, settingsPage, showMoreVideos, audioManager, edgeGuardPx, isEffectivelyFullScreen) {
                                if (!isEffectivelyFullScreen || isScreenLocked || settingsPage != null || showMoreVideos) return@pointerInput
                                var dragType: GestureAdjustType? = null
                                var dragFraction = 0.5f

                                detectVerticalDragGestures(
                                    onDragStart = { startOffset ->
                                        if (startOffset.y < edgeGuardPx || startOffset.y > size.height - edgeGuardPx) {
                                            dragType = null
                                            return@detectVerticalDragGestures
                                        }
                                        if (startOffset.x < size.width / 2f) {
                                            dragType = GestureAdjustType.BRIGHTNESS
                                            val winBrightness = context.findVideoHostActivity()?.window?.attributes?.screenBrightness ?: -1f
                                            dragFraction = if (winBrightness in 0f..1f) winBrightness else runCatching {
                                                Settings.System.getInt(
                                                    context.contentResolver,
                                                    Settings.System.SCREEN_BRIGHTNESS,
                                                    128
                                                ) / 255f
                                            }.getOrDefault(0.5f).coerceIn(0.05f, 1.0f)
                                        } else {
                                            dragType = GestureAdjustType.VOLUME
                                            val maxVol = audioManager?.getStreamMaxVolume(AudioManager.STREAM_MUSIC)?.coerceAtLeast(1) ?: 15
                                            val curVol = audioManager?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: 7
                                            dragFraction = (curVol.toFloat() / maxVol.toFloat()).coerceIn(0f, 1f)
                                        }
                                        activeGestureHudType = dragType
                                        activeGestureHudFraction = dragFraction
                                    },
                                    onVerticalDrag = { _, dragAmount ->
                                        val currentType = dragType ?: return@detectVerticalDragGestures
                                        val sweepPx = (size.height * 0.62f).coerceAtLeast(180f)
                                        dragFraction = (dragFraction - dragAmount / sweepPx).coerceIn(0f, 1f)
                                        activeGestureHudType = currentType
                                        activeGestureHudFraction = dragFraction
                                        when (currentType) {
                                            GestureAdjustType.BRIGHTNESS -> {
                                                context.findVideoHostActivity()?.window?.let { win ->
                                                    win.attributes = win.attributes.apply {
                                                        screenBrightness = dragFraction.coerceIn(0.01f, 1.0f)
                                                    }
                                                }
                                            }
                                            GestureAdjustType.VOLUME -> {
                                                audioManager?.let { am ->
                                                    val maxVol = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
                                                    val targetStep = (dragFraction * maxVol).roundToInt().coerceIn(0, maxVol)
                                                    am.setStreamVolume(AudioManager.STREAM_MUSIC, targetStep, 0)
                                                }
                                            }
                                        }
                                    },
                                    onDragEnd = {
                                        if (dragType != null) {
                                            dragType = null
                                            gestureHudDismissTick++
                                        }
                                    },
                                    onDragCancel = {
                                        if (dragType != null) {
                                            dragType = null
                                            gestureHudDismissTick++
                                        }
                                    }
                                )
                            }
                            .testTag("video_player_gesture_layer")
                    )

                    // Bottom-Center Live Subtitle / Caption Overlay
                    if (activeSubtitleText.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = Color.Black.copy(alpha = 0.78f),
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(
                                    start = 16.dp,
                                    end = 16.dp,
                                    bottom = if (controlsVisible) 58.dp else 14.dp
                                )
                                .testTag("video_live_caption_overlay")
                        ) {
                            Text(
                                text = activeSubtitleText,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontSize = if (isEffectivelyFullScreen) 15.sp else 12.sp
                                ),
                                fontWeight = FontWeight.Medium,
                                color = Color.White,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    VideoDoubleTapSeekOverlay(
                        side = doubleTapSide,
                        accumulatedSeconds = doubleTapSeconds
                    )

                    VideoGestureAdjustHud(
                        type = activeGestureHudType,
                        levelFraction = activeGestureHudFraction
                    )

                    // Long-press 2x Speed Pill
                    AnimatedVisibility(
                        visible = isSpeedBoostActive,
                        enter = fadeIn(tween(120)),
                        exit = fadeOut(tween(160)),
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 12.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = Color.Black.copy(alpha = 0.78f),
                            modifier = Modifier.testTag("video_speed_boost_hud")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text("2x", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = Color.White)
                                Icon(Icons.Rounded.FastForward, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                            }
                        }
                    }

                    // Transient Status HUD Pill
                    AnimatedVisibility(
                        visible = statusHudLabel != null && !isSpeedBoostActive,
                        enter = fadeIn(tween(140)),
                        exit = fadeOut(tween(220)),
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 48.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = Color.Black.copy(alpha = 0.80f)
                        ) {
                            Text(
                                text = statusHudLabel.orEmpty(),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                            )
                        }
                    }

                    // Screen Locked Pill Overlay
                    if (isScreenLocked) {
                        ScreenLockedOverlay(
                            showUnlockPrompt = showUnlockPrompt,
                            onUnlock = {
                                isScreenLocked = false
                                showUnlockPrompt = false
                                controlsVisible = true
                                interactionTick++
                            },
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 18.dp)
                        )
                    }

                    // Main YouTube HUD Overlay Controls
                    AnimatedVisibility(
                        visible = controlsVisible && !isScreenLocked && !showMoreVideos && settingsPage == null,
                        enter = fadeIn(tween(160)),
                        exit = fadeOut(tween(200)),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        val innerPadding = if (isEffectivelyFullScreen) {
                            Modifier
                                .fillMaxSize()
                                .safeDrawingPadding()
                                .padding(horizontal = 20.dp, vertical = 8.dp)
                        } else {
                            Modifier
                                .fillMaxSize()
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                        }

                        val centerPlaySize = if (isEffectivelyFullScreen) 62.dp else 54.dp
                        val centerPlayIcon = if (isEffectivelyFullScreen) 36.dp else 32.dp
                        val centerSkipSize = if (isEffectivelyFullScreen) 48.dp else 42.dp
                        val centerSkipIcon = if (isEffectivelyFullScreen) 26.dp else 22.dp
                        val centerGap = if (isEffectivelyFullScreen) 38.dp else 26.dp

                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        0.0f to Color.Black.copy(alpha = 0.72f),
                                        0.28f to Color.Black.copy(alpha = 0.14f),
                                        0.72f to Color.Black.copy(alpha = 0.16f),
                                        1.0f to Color.Black.copy(alpha = 0.84f)
                                    )
                                )
                                .testTag("video_player_controls_overlay")
                        ) {
                            Box(modifier = innerPadding) {
                                // TOP BAR: Minimize down-chevron, Title/Subtitle (in fullscreen), Autoplay switch, CC badge, PiP, Settings gear
                                Row(
                                    modifier = Modifier
                                        .align(Alignment.TopCenter)
                                        .fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    IconButton(
                                        onClick = {
                                            if (isFullScreen) {
                                                forcePortrait = true
                                                onToggleFullScreen()
                                            } else {
                                                onBack()
                                            }
                                        },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("video_player_back_btn")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.KeyboardArrowDown,
                                            contentDescription = "Minimize player",
                                            tint = Color.White,
                                            modifier = Modifier.size(28.dp)
                                        )
                                    }

                                    if (isEffectivelyFullScreen) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = track.title,
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = Color.White,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.testTag("video_player_title")
                                            )
                                            Text(
                                                text = "${cleanArtistLabel(track)} • $qualityLabel • $codecBitrateLabel",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color.White.copy(alpha = 0.74f),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    } else {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }

                                    VideoTopAutoplayToggle(
                                        checked = autoplayEnabled,
                                        onCheckedChange = { enabled ->
                                            autoplayEnabled = enabled
                                            interactionTick++
                                            statusHudLabel = if (enabled) "Autoplay is on" else "Autoplay is off"
                                        }
                                    )

                                    IconButton(
                                        onClick = {
                                            interactionTick++
                                            showCaptionsOverlay = !showCaptionsOverlay
                                            if (!showCaptionsOverlay) {
                                                applyCaptionSelection(player, null)
                                            } else if (captionOptions.isNotEmpty() && activeCaption == null) {
                                                applyCaptionSelection(player, captionOptions.first())
                                            }
                                            playerTracksVersion++
                                            statusHudLabel = if (showCaptionsOverlay) "Captions on" else "Captions off"
                                        },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("video_player_cc_btn")
                                    ) {
                                        Icon(
                                            imageVector = if (showCaptionsOverlay) Icons.Rounded.ClosedCaption else Icons.Outlined.ClosedCaption,
                                            contentDescription = "Captions",
                                            tint = if (showCaptionsOverlay) Color.White else Color.White.copy(alpha = 0.65f),
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }

                                    IconButton(
                                        onClick = {
                                            interactionTick++
                                            onEnterPipMode()
                                        },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("video_player_pip_btn")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.PictureInPictureAlt,
                                            contentDescription = stringResource(R.string.action_pip),
                                            tint = Color.White,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }

                                    IconButton(
                                        onClick = {
                                            interactionTick++
                                            settingsPage = VideoSettingsSheetPage.MAIN
                                        },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("video_player_settings_btn")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Settings,
                                            contentDescription = "Video settings",
                                            tint = Color.White,
                                            modifier = Modifier.size(21.dp)
                                        )
                                    }
                                }

                                // CENTER TRANSPORT: Translucent Dark Circles Prev / Play-Pause / Next
                                Row(
                                    modifier = Modifier.align(Alignment.Center),
                                    horizontalArrangement = Arrangement.spacedBy(centerGap),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    val canSkipPrev = playbackState.queue.size > 1 || playbackState.positionMs > 3_000L
                                    IconButton(
                                        onClick = {
                                            interactionTick++
                                            onSkipPrevious()
                                        },
                                        modifier = Modifier
                                            .size(centerSkipSize)
                                            .clip(CircleShape)
                                            .background(Color.Black.copy(alpha = 0.44f))
                                            .testTag("video_player_prev_btn")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.SkipPrevious,
                                            contentDescription = "Previous video",
                                            tint = Color.White.copy(alpha = if (canSkipPrev) 1f else 0.45f),
                                            modifier = Modifier.size(centerSkipIcon)
                                        )
                                    }

                                    Box(
                                        modifier = Modifier
                                            .size(centerPlaySize)
                                            .clip(CircleShape)
                                            .background(Color.Black.copy(alpha = 0.50f))
                                            .clickable {
                                                interactionTick++
                                                onTogglePlayPause()
                                            }
                                            .testTag("video_player_play_pause_btn"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (playbackState.isBuffering && !playbackState.isPlaying) {
                                            CircularProgressIndicator(
                                                color = Color.White,
                                                strokeWidth = 3.dp,
                                                modifier = Modifier.size(26.dp)
                                            )
                                        } else {
                                            Icon(
                                                imageVector = if (playbackState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                                contentDescription = stringResource(R.string.action_play_pause),
                                                tint = Color.White,
                                                modifier = Modifier.size(centerPlayIcon)
                                            )
                                        }
                                    }

                                    val canSkipNext = playbackState.queue.size > 1 || nextSuggestedVideo != null
                                    IconButton(
                                        onClick = {
                                            interactionTick++
                                            if (playbackState.queue.size > 1) {
                                                onSkipNext()
                                            } else if (nextSuggestedVideo != null) {
                                                onSelectVideo(nextSuggestedVideo)
                                            }
                                        },
                                        modifier = Modifier
                                            .size(centerSkipSize)
                                            .clip(CircleShape)
                                            .background(Color.Black.copy(alpha = 0.44f))
                                            .testTag("video_player_next_btn")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.SkipNext,
                                            contentDescription = "Next video",
                                            tint = Color.White.copy(alpha = if (canSkipNext) 1f else 0.45f),
                                            modifier = Modifier.size(centerSkipIcon)
                                        )
                                    }
                                }

                                // BOTTOM BAR: Time + Active Chapter pill (`Chapter >`) + Fullscreen toggle + Segmented Chapter Scrubber
                                Column(
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "${formatDuration(playbackState.positionMs)} / ${formatDuration(playbackState.durationMs.takeIf { it > 0L } ?: track.durationMs)}",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color.White
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Row(
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(Color.White.copy(alpha = 0.14f))
                                                .clickable {
                                                    interactionTick++
                                                    showDescriptionSheet = true
                                                }
                                                .padding(horizontal = 8.dp, vertical = 3.dp)
                                                .testTag("video_active_chapter_pill"),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = activeChapter.title,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Medium,
                                                color = Color.White,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                                contentDescription = "Open chapters",
                                                tint = Color.White,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                        Spacer(modifier = Modifier.weight(1f))
                                        if (isEffectivelyFullScreen && otherVideos.isNotEmpty()) {
                                            Surface(
                                                shape = CircleShape,
                                                color = YouTubeOverlayPillBg,
                                                modifier = Modifier
                                                    .padding(end = 4.dp)
                                                    .clip(CircleShape)
                                                    .clickable {
                                                        interactionTick++
                                                        showMoreVideos = true
                                                    }
                                                    .testTag("video_player_more_videos_pill")
                                            ) {
                                                Text(
                                                    text = "More videos",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = Color.White,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                                )
                                            }
                                        }
                                        IconButton(
                                            onClick = {
                                                interactionTick++
                                                forcePortrait = isFullScreen
                                                onToggleFullScreen()
                                            },
                                            modifier = Modifier
                                                .size(40.dp)
                                                .testTag("video_player_fullscreen_btn")
                                        ) {
                                            Icon(
                                                imageVector = if (isEffectivelyFullScreen) Icons.Rounded.FullscreenExit else Icons.Rounded.Fullscreen,
                                                contentDescription = if (isEffectivelyFullScreen) "Exit fullscreen" else "Enter fullscreen",
                                                tint = Color.White,
                                                modifier = Modifier.size(24.dp)
                                            )
                                        }
                                    }

                                    YouTubeSeekBar(
                                        positionMs = playbackState.positionMs,
                                        durationMs = playbackState.durationMs.takeIf { it > 0L } ?: track.durationMs,
                                        bufferedMs = bufferedPositionMs,
                                        chapters = chapters,
                                        onScrubbingChange = { scrubbing ->
                                            isScrubbing = scrubbing
                                            if (!scrubbing) interactionTick++
                                        },
                                        onSeekTo = { target ->
                                            onSeekTo(target)
                                            interactionTick++
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (isEffectivelyFullScreen) {
            // Fullscreen Landscape / PiP View
            videoSurfaceBlock(Modifier.fillMaxSize())
        } else {
            // Portrait YouTube Watch Screen (Dark OLED #0F0F0F)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(YouTubeOledBg)
                    .statusBarsPadding()
            ) {
                // Edge-to-edge 16:9 Media3 Player pinned at top
                videoSurfaceBlock(
                    Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                )

                // Scrollable Metadata, Action Pills, Description/Chapters Card & Up Next Videos
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .navigationBarsPadding(),
                    contentPadding = PaddingValues(bottom = 32.dp)
                ) {
                    // 2-Line Bold Video Title + Single-line Metadata + Channel Row with Subscribe/Bell Pill
                    item(key = "watch_meta") {
                        var isSubscribed by remember(track.artist) { mutableStateOf(false) }
                        var isDisliked by remember(track.id) { mutableStateOf(false) }
                        val handleText = remember(track.artist) {
                            "@" + cleanArtistLabel(track).replace(Regex("[^A-Za-z0-9]"), "").ifBlank { "OneCraft" }
                        }
                        val watchDate = remember(track.dateAdded) {
                            if (track.dateAdded > 0L) {
                                java.text.SimpleDateFormat("d MMM yyyy", Locale.getDefault())
                                    .format(java.util.Date(track.dateAdded))
                            } else "Offline"
                        }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = track.title,
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontSize = 18.sp,
                                    lineHeight = 23.sp
                                ),
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFF1F1F1),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .clickable { showDescriptionSheet = true }
                                    .testTag("video_player_title")
                            )

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { showDescriptionSheet = true }
                                    .testTag("video_player_more_meta_row"),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "$handleText • ${if (track.playCount > 0) "${track.playCount} views" else qualityLabel} • $watchDate ",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFFAAAAAA),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                Text(
                                    text = "...more",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFF1F1F1)
                                )
                            }

                            Spacer(modifier = Modifier.height(2.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                SmartSourceAvatar(
                                    track = track,
                                    smartMetadata = null, // Lock real channel avatar from Wikipedia overwrites
                                    size = 36.dp,
                                    darkSurface = true
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = cleanArtistLabel(track),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color(0xFFF1F1F1),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "$qualityLabel • $codecBitrateLabel",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFFAAAAAA),
                                        maxLines = 1
                                    )
                                }
                                Surface(
                                    onClick = {
                                        isSubscribed = !isSubscribed
                                        statusHudLabel = if (isSubscribed) "Followed ${cleanArtistLabel(track)} locally" else "Unfollowed"
                                    },
                                    shape = CircleShape,
                                    color = if (isSubscribed) Color(0xFF272727) else Color(0xFFF1F1F1),
                                    modifier = Modifier
                                        .height(34.dp)
                                        .testTag("video_channel_subscribe_pill")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Text(
                                            text = if (isSubscribed) "Subscribed" else "Subscribe",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isSubscribed) Color.White else Color.Black
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Horizontal Action Pills (Like | Dislike, Download, Audio Mode, Share, ✦ Summarise / Chapters, •••)
                    item(key = "watch_actions") {
                        var disliked by remember(track.id) { mutableStateOf(false) }
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            item("act_like_dislike") {
                                Surface(
                                    shape = CircleShape,
                                    color = Color(0xFF272727),
                                    modifier = Modifier.height(36.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Row(
                                            modifier = Modifier
                                                .clickable {
                                                    disliked = false
                                                    onToggleLike(track)
                                                }
                                                .padding(horizontal = 12.dp, vertical = 8.dp)
                                                .testTag("video_action_like"),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (track.isLiked) Icons.Rounded.ThumbUp else Icons.Outlined.ThumbUp,
                                                contentDescription = "Like",
                                                tint = if (track.isLiked) Color(0xFF3EA6FF) else Color.White,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Text(
                                                text = if (track.isLiked) "Liked" else "Like",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = Color.White
                                            )
                                        }
                                        Box(
                                            modifier = Modifier
                                                .width(1.dp)
                                                .height(18.dp)
                                                .background(Color.White.copy(alpha = 0.18f))
                                        )
                                        Box(
                                            modifier = Modifier
                                                .clickable {
                                                    disliked = !disliked
                                                    if (disliked && track.isLiked) onToggleLike(track)
                                                }
                                                .padding(horizontal = 11.dp, vertical = 8.dp)
                                                .testTag("video_action_dislike"),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = if (disliked) "👎" else "Dislike",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (disliked) Color(0xFFFF6B6B) else Color(0xFFCCCCCC)
                                            )
                                        }
                                    }
                                }
                            }
                            item("act_download") {
                                YouTubeActionPill(
                                    icon = Icons.Rounded.Download,
                                    label = "Download",
                                    onClick = { onDownloadTrack(track) },
                                    testTag = "video_action_download"
                                )
                            }
                            item("act_audio_mode") {
                                YouTubeActionPill(
                                    icon = Icons.Rounded.Headphones,
                                    label = "Audio Mode",
                                    onClick = { onAudioMode(track) },
                                    testTag = "video_action_audio_mode"
                                )
                            }
                            item("act_share") {
                                YouTubeActionPill(
                                    icon = Icons.Rounded.Share,
                                    label = "Share",
                                    onClick = { onShareTrack(track) },
                                    testTag = "video_action_share"
                                )
                            }
                            item("act_summarise") {
                                Surface(
                                    onClick = { showDescriptionSheet = true },
                                    shape = CircleShape,
                                    color = Color(0xFF272727),
                                    modifier = Modifier
                                        .height(36.dp)
                                        .testTag("video_action_summarise")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Text(
                                            text = "✦ Summarise / Chapters",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color(0xFF8AB4F8)
                                        )
                                    }
                                }
                            }
                            item("act_save") {
                                YouTubeActionPill(
                                    icon = Icons.Rounded.BookmarkBorder,
                                    label = "Save",
                                    onClick = { onAddToPlaylist(track) },
                                    testTag = "video_action_save"
                                )
                            }
                            item("act_more") {
                                YouTubeActionPill(
                                    icon = if (loopVideo) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                                    label = if (loopVideo) "Looping" else "•••",
                                    highlighted = loopVideo,
                                    onClick = { settingsPage = VideoSettingsSheetPage.MAIN },
                                    testTag = "video_action_loop"
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                    }

                    // Dark #1E1E1E (14.dp radius) Notes & Comments Preview Card with swipeable dots
                    item(key = "watch_notes_comments_preview") {
                        var previewPage by remember(track.id) { mutableStateOf(0) }
                        val previewPages = remember(activeChapter, chapters.size, qualityLabel, codecBitrateLabel, track.comment) {
                            listOf(
                                "Chapters (${chapters.size})" to "${activeChapter.title} (${formatDuration(activeChapter.startMs)}) • Tap to jump or summarise offline",
                                "Notes & Comments" to (track.comment.ifBlank { "Offline local playback • $qualityLabel $codecBitrateLabel • Tap to open transcript & summary." })
                            )
                        }
                        Surface(
                            onClick = { showDescriptionSheet = true },
                            shape = RoundedCornerShape(14.dp),
                            color = Color(0xFF1E1E1E),
                            border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.08f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                                .testTag("video_description_preview_card")
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = previewPages[previewPage].first,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFFF1F1F1),
                                        modifier = Modifier.weight(1f)
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                        previewPages.indices.forEach { dotIdx ->
                                            Box(
                                                modifier = Modifier
                                                    .size(if (dotIdx == previewPage) 7.dp else 5.dp)
                                                    .clip(CircleShape)
                                                    .background(
                                                        if (dotIdx == previewPage) Color.White
                                                        else Color.White.copy(alpha = 0.35f)
                                                    )
                                                    .clickable { previewPage = dotIdx }
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = previewPages[previewPage].second,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFFCCCCCC),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                    }

                    // Collapsible Wikipedia & Info Card with "Hide Info Card"
                    item(key = "watch_wikipedia_info") {
                        VideoWikipediaKnowledgeCard(
                            track = track,
                            metadata = currentSmartMetadata,
                            isHidden = track.id in hiddenWikiTrackIds,
                            onHideCard = {
                                onHideWikipediaCard(track)
                                statusHudLabel = "Wikipedia info hidden"
                            },
                            onUnhideCard = { onUnhideWikipediaCard(track) },
                            onReadFullArticle = { pageUrl ->
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(pageUrl)))
                                }
                            },
                            onRefreshMatch = { customQuery ->
                                onRefreshMetadataMatch(track, customQuery)
                                statusHudLabel = "Refreshing Wikipedia info..."
                            }
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                    }

                    // Up Next Videos Shelf (High contrast #F1F1F1 / #AAAAAA on #0F0F0F)
                    if (otherVideos.isNotEmpty()) {
                        item(key = "watch_up_next_header") {
                            Text(
                                text = "Up Next",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFF1F1F1),
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                            )
                        }
                        items(otherVideos, key = { "watch_next_${it.id}" }) { nextVideo ->
                            YouTubeStyleVideoCard(
                                track = nextVideo,
                                isActive = false,
                                onPlay = { onSelectVideo(nextVideo) },
                                onExtractAudio = { onAudioMode(nextVideo) },
                                onShare = { onShareTrack(nextVideo) },
                                onDelete = { onDeleteTrack(nextVideo) },
                                smartMetadata = smartMetadataMap[nextVideo.id],
                                onFetchEmbedPoster = { onFetchEmbedPoster(nextVideo) },
                                darkSurface = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }
        }

        // Expandable Dark Bottom Sheet (#181818): Stat Cards, Description, Offline Summary, Chapters & Transcript
        if (showDescriptionSheet) {
            VideoDescriptionChaptersSheet(
                track = track,
                resolutionLabel = qualityLabel,
                codecBitrateLabel = codecBitrateLabel,
                durationMs = playbackState.durationMs.takeIf { it > 0L } ?: track.durationMs,
                positionMs = playbackState.positionMs,
                chapters = chapters,
                transcriptLines = syncedLines,
                onSeekTo = { targetMs ->
                    onSeekTo(targetMs)
                    statusHudLabel = "Jumped to ${formatDuration(targetMs)}"
                },
                onOpenUrl = { url ->
                    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
                },
                onDismiss = { showDescriptionSheet = false }
            )
        }

        // Centered Floating Settings & Quality Card (#212121, 20.dp radius)
        VideoSettingsModalSheet(
            page = settingsPage,
            qualityLabel = qualityLabel,
            selectedQualityPreset = selectedQualityPreset,
            aspectRatioMode = aspectRatioMode,
            playbackSpeed = playbackState.playbackSpeed,
            captionsLabel = captionsLabel,
            captionOptions = captionOptions,
            audioTrackLabel = audioTrackLabel,
            audioOptions = audioOptions,
            loopVideo = loopVideo,
            ambientMode = ambientModeEnabled,
            stableVolume = stableVolumeEnabled,
            sleepTimerLabel = sleepTimerLabel,
            activeSleepTimer = activeSleepTimer,
            onNavigate = { nextPage -> settingsPage = nextPage },
            onSelectQualityPreset = { preset ->
                selectedQualityPreset = preset
                applyQualityPreset(player, preset)
                playerTracksVersion++
                statusHudLabel = "Quality: ${preset.label}"
            },
            onSelectAspectRatio = { mode ->
                aspectRatioMode = mode
                statusHudLabel = mode.label
            },
            onSelectSpeed = { speed ->
                onSetSpeed(speed)
                statusHudLabel = "Speed ${formatYouTubeSpeed(speed)}"
            },
            onSelectCaption = { opt ->
                showCaptionsOverlay = opt != null
                applyCaptionSelection(player, opt)
                playerTracksVersion++
                statusHudLabel = if (opt == null) "Captions off" else "Captions: ${opt.label}"
            },
            onSelectAudioTrack = { opt ->
                applyAudioTrackSelection(player, opt)
                playerTracksVersion++
                statusHudLabel = "Audio: ${opt.label}"
            },
            onLockScreen = {
                isScreenLocked = true
                controlsVisible = false
                showUnlockPrompt = true
                unlockPromptTick++
            },
            onToggleLoopVideo = { enabled ->
                onSetRepeatMode(if (enabled) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF)
                statusHudLabel = if (enabled) "Loop video on" else "Loop video off"
            },
            onToggleAmbientMode = { enabled ->
                ambientModeEnabled = enabled
                statusHudLabel = if (enabled) "Ambient mode on" else "Ambient mode off"
            },
            onToggleStableVolume = { enabled ->
                stableVolumeEnabled = enabled
                statusHudLabel = if (enabled) "Stable volume on" else "Stable volume off"
            },
            onSelectSleepTimer = { option ->
                activeSleepTimer = option
                statusHudLabel = if (option == VideoSleepTimerOption.OFF) "Sleep timer off" else "Sleep timer: ${option.label}"
            },
            onDismiss = {
                settingsPage = null
                interactionTick++
            }
        )

        MoreVideosOverlay(
            visible = showMoreVideos,
            videos = otherVideos,
            currentTrackId = track.id,
            onSelectVideo = { selected ->
                onSelectVideo(selected)
                controlsVisible = true
                interactionTick++
            },
            onDismiss = {
                showMoreVideos = false
                interactionTick++
            }
        )
    }
}

@Composable
private fun YouTubeActionPill(
    icon: ImageVector,
    label: String,
    highlighted: Boolean = false,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (highlighted) Color.White else Color(0xFF272727),
        modifier = Modifier
            .height(36.dp)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (highlighted) Color.Black else Color.White,
                modifier = Modifier.size(17.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = if (highlighted) Color.Black else Color.White,
                maxLines = 1
            )
        }
    }
}

private fun applyQualityPreset(player: Player?, preset: VideoQualityPreset) {
    if (player == null) return
    val builder = player.trackSelectionParameters.buildUpon()
    if (preset == VideoQualityPreset.AUTO) {
        builder.clearVideoSizeConstraints()
            .setMaxVideoFrameRate(Int.MAX_VALUE)
    } else {
        builder.setMaxVideoSize(preset.maxWidth, preset.maxHeight)
            .setMaxVideoFrameRate(preset.maxFrameRate)
    }
    player.trackSelectionParameters = builder.build()
}

private fun extractPlayerTrackOptions(player: Player?, trackType: Int): List<VideoTrackOption> {
    if (player == null) return emptyList()
    val groups = player.currentTracks.groups
    val results = mutableListOf<VideoTrackOption>()
    groups.forEachIndexed { groupIdx, group ->
        if (group.type == trackType) {
            for (trackIdx in 0 until group.length) {
                if (!group.isTrackSupported(trackIdx)) continue
                val format = group.getTrackFormat(trackIdx)
                val langDisplay = format.language?.takeIf { it.isNotBlank() && it != C.LANGUAGE_UNDETERMINED }?.let { code ->
                    Locale.forLanguageTag(code).getDisplayLanguage(Locale.getDefault())
                        .replaceFirstChar { it.uppercase() }
                }
                val baseLabel = format.label?.takeIf { it.isNotBlank() }
                    ?: langDisplay
                    ?: if (trackType == C.TRACK_TYPE_TEXT) "Subtitle ${results.size + 1}" else "Track ${results.size + 1}"
                val channelHint = if (trackType == C.TRACK_TYPE_AUDIO && format.channelCount > 2) {
                    " (${format.channelCount}ch)"
                } else ""
                results += VideoTrackOption(
                    id = "${groupIdx}_$trackIdx",
                    label = "$baseLabel$channelHint",
                    groupIndex = groupIdx,
                    trackIndex = trackIdx,
                    isSelected = group.isTrackSelected(trackIdx)
                )
            }
        }
    }
    return results
}

private fun applyCaptionSelection(player: Player?, option: VideoTrackOption?) {
    if (player == null) return
    val builder = player.trackSelectionParameters.buildUpon()
    if (option == null) {
        builder.clearOverridesOfType(C.TRACK_TYPE_TEXT)
            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
    } else {
        val group = player.currentTracks.groups.getOrNull(option.groupIndex) ?: return
        builder.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
            .setOverrideForType(TrackSelectionOverride(group.mediaTrackGroup, option.trackIndex))
    }
    player.trackSelectionParameters = builder.build()
}

private fun applyAudioTrackSelection(player: Player?, option: VideoTrackOption) {
    if (player == null) return
    val group = player.currentTracks.groups.getOrNull(option.groupIndex) ?: return
    player.trackSelectionParameters = player.trackSelectionParameters
        .buildUpon()
        .setTrackTypeDisabled(C.TRACK_TYPE_AUDIO, false)
        .setOverrideForType(TrackSelectionOverride(group.mediaTrackGroup, option.trackIndex))
        .build()
}

private tailrec fun Context.findVideoHostActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findVideoHostActivity()
    else -> null
}

@Composable
private fun VideoWikipediaKnowledgeCard(
    track: MediaTrack,
    metadata: SmartMetadataCacheEntity?,
    isHidden: Boolean,
    onHideCard: () -> Unit,
    onUnhideCard: () -> Unit,
    onReadFullArticle: (String) -> Unit,
    onRefreshMatch: (String) -> Unit
) {
    if (isHidden) {
        Surface(
            onClick = onUnhideCard,
            shape = CircleShape,
            color = Color(0xFF161616),
            border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.08f)),
            modifier = Modifier
                .padding(horizontal = 16.dp)
                .testTag("video_wikipedia_restore_pill")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Public,
                    contentDescription = null,
                    tint = Color(0xFF3EA6FF),
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = "Show Wikipedia & Info Card",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFFCCCCCC),
                    fontWeight = FontWeight.Medium
                )
            }
        }
        return
    }

    var expanded by remember(track.id) { mutableStateOf(false) }
    var showChangeMatchDialog by remember(track.id) { mutableStateOf(false) }
    var customQuery by remember(track.id, metadata?.matchedTitle) {
        mutableStateOf(
            metadata?.matchedTitle?.takeIf { it.isNotBlank() && metadata.source != "YOUTUBE" }
                ?: SmartTitleCleaner.clean(track.title, track.artist)
        )
    }

    val posterModel: Any? = remember(metadata) {
        metadata?.localPosterPath?.takeIf { it.isNotBlank() }?.let { File(it) }?.takeIf { it.exists() }
            ?: metadata?.posterUrl?.takeIf { it.isNotBlank() }
            ?: metadata?.originalImageUrl?.takeIf { it.isNotBlank() }
    }

    Surface(
        onClick = { expanded = !expanded },
        shape = RoundedCornerShape(14.dp),
        color = Color(0xFF161616),
        border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.08f)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .testTag("video_wikipedia_info_card")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Public,
                    contentDescription = null,
                    tint = Color(0xFF3EA6FF),
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "About • Wikipedia & Info",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    onClick = onHideCard,
                    shape = CircleShape,
                    color = Color(0xFF272727),
                    modifier = Modifier.testTag("video_wiki_hide_card_btn")
                ) {
                    Text(
                        text = "Hide Info Card",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFAAAAAA),
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (expanded) "Show less" else "More",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFF3EA6FF),
                    fontWeight = FontWeight.SemiBold
                )
            }

            if (metadata != null && (metadata.extract.isNotBlank() || metadata.matchedTitle.isNotBlank())) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    if (posterModel != null) {
                        Box(
                            modifier = Modifier
                                .size(width = 60.dp, height = 84.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFF272727))
                        ) {
                            val req = rememberSizedImageRequest(data = posterModel, sizePx = 280)
                            SubcomposeAsyncImage(
                                model = req,
                                contentDescription = metadata.matchedTitle,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = metadata.matchedTitle,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (metadata.description.isNotBlank()) {
                            Text(
                                text = metadata.description,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF3EA6FF),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (metadata.extract.isNotBlank()) {
                            Text(
                                text = metadata.extract,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFCCCCCC),
                                maxLines = if (expanded) 12 else 3,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            } else {
                Text(
                    text = "Tap \"Refresh / Change Match\" to look up Wikipedia synopsis & poster for \"${SmartTitleCleaner.clean(track.title, track.artist)}\".",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFAAAAAA)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                metadata?.pageUrl?.takeIf { it.isNotBlank() }?.let { url ->
                    Surface(
                        onClick = { onReadFullArticle(url) },
                        shape = CircleShape,
                        color = Color(0xFF272727),
                        modifier = Modifier.testTag("video_wiki_read_article_btn")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.OpenInNew,
                                contentDescription = null,
                                tint = Color(0xFF3EA6FF),
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Read full article",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White
                            )
                        }
                    }
                }
                Surface(
                    onClick = { showChangeMatchDialog = true },
                    shape = CircleShape,
                    color = Color(0xFF272727),
                    modifier = Modifier.testTag("video_wiki_change_match_btn")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Refresh / Change Match",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White
                        )
                    }
                }
            }
        }
    }

    if (showChangeMatchDialog) {
        AlertDialog(
            onDismissRequest = { showChangeMatchDialog = false },
            title = { Text("Change Wikipedia Match", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Enter an exact title (e.g. Avengers: Endgame, Doraemon) to re-fetch poster and summary.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = customQuery,
                        onValueChange = { customQuery = it },
                        singleLine = true,
                        label = { Text("Search query") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("video_wiki_match_input")
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val trimmed = customQuery.trim()
                        if (trimmed.length >= 2) {
                            onRefreshMatch(trimmed)
                            showChangeMatchDialog = false
                        }
                    }
                ) {
                    Text("Fetch & Save", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showChangeMatchDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

