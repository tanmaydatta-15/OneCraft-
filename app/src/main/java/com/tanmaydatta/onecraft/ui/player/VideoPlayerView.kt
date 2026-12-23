/*
 * OneCraft — Dark OLED YouTube-Style Video Theater (OpenTune Player Mode)
 * Copyright (C) 2025-2026 Tanmay Datta
 * Preserves pure #0F0F0F dark OLED theater, 16:9 Media3 PlayerView, double-tap 10s seek,
 * vertical brightness/volume gestures, long-press 2x boost, live CueGroup captions,
 * chapter segmented scrubber, channel avatar lock (never overwritten by Wikipedia),
 * collapsible Wikipedia card with "Hide Info Card", and high-contrast #F1F1F1 Up Next feed.
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.tanmaydatta.onecraft.ui.player

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.ActivityInfo
import android.media.AudioManager
import android.net.Uri
import android.provider.Settings
import android.view.LayoutInflater
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.VolumeDown
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.outlined.ClosedCaption
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.BrightnessHigh
import androidx.compose.material.icons.rounded.BrightnessLow
import androidx.compose.material.icons.rounded.BrightnessMedium
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ClosedCaption
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.SlowMotionVideo
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.geometry.Offset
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
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import coil.compose.SubcomposeAsyncImage
import com.tanmaydatta.onecraft.R
import com.tanmaydatta.onecraft.data.local.SmartMetadataCacheEntity
import com.tanmaydatta.onecraft.data.model.LyricLine
import com.tanmaydatta.onecraft.data.model.MediaTrack
import com.tanmaydatta.onecraft.metadata.LyricsUiState
import com.tanmaydatta.onecraft.metadata.SmartTitleCleaner
import com.tanmaydatta.onecraft.nativecore.OneCraftCoreBridge
import com.tanmaydatta.onecraft.playback.PlaybackUiState
import com.tanmaydatta.onecraft.ui.component.SmartSourceAvatar
import com.tanmaydatta.onecraft.ui.component.YouTubeStyleVideoCard
import com.tanmaydatta.onecraft.ui.component.cleanArtistLabel
import com.tanmaydatta.onecraft.ui.component.formatDuration
import com.tanmaydatta.onecraft.ui.component.rememberSizedImageRequest
import com.tanmaydatta.onecraft.ui.component.rememberVideoFrameImageRequest
import com.tanmaydatta.onecraft.ui.screens.VideoAspectRatioMode
import com.tanmaydatta.onecraft.ui.screens.VideoChapterItem
import com.tanmaydatta.onecraft.ui.screens.buildChaptersForVideo
import kotlinx.coroutines.delay
import java.io.File
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

private val YouTubeRed = Color(0xFFFF0033)
private val YouTubeOledBg = Color(0xFF0F0F0F)
private val YouTubeSheetBg = Color(0xFF212121)
private val YouTubeOverlayPillBg = Color(0x88000000)

private enum class VideoSettingsSheetPage {
    MAIN, QUALITY, MORE, SPEED, ASPECT_RATIO, CAPTIONS, AUDIO_TRACK, SLEEP_TIMER
}

private enum class VideoQualityPreset(
    val label: String,
    val maxWidth: Int,
    val maxHeight: Int,
    val maxFrameRate: Int
) {
    AUTO("Auto", Int.MAX_VALUE, Int.MAX_VALUE, Int.MAX_VALUE),
    Q_1440P60("1440p60", 2560, 1440, 60),
    Q_1080P60("1080p60", 1920, 1080, 60),
    Q_720P60("720p60", 1280, 720, 60),
    Q_480P("480p", 854, 480, 30),
    Q_360P("360p", 640, 360, 30)
}

private enum class DoubleTapSeekSide { LEFT, RIGHT }
private enum class GestureAdjustType { BRIGHTNESS, VOLUME }

private data class VideoTrackOption(
    val id: String,
    val label: String,
    val groupIndex: Int,
    val trackIndex: Int,
    val isSelected: Boolean
)

private enum class VideoSleepTimerOption(val label: String, val minutes: Int?) {
    OFF("Off", null),
    MIN_10("10 minutes", 10),
    MIN_15("15 minutes", 15),
    MIN_30("30 minutes", 30),
    MIN_45("45 minutes", 45),
    MIN_60("60 minutes", 60),
    END_OF_VIDEO("End of video", -1)
}

private val YOUTUBE_PLAYBACK_SPEEDS = listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 1.75f, 2.0f)

@androidx.annotation.OptIn(UnstableApi::class)
@Composable
fun OpenTuneVideoPlayerView(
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

    var liveCueText by remember { mutableStateOf("") }
    var doubleTapSide by remember { mutableStateOf<DoubleTapSeekSide?>(null) }
    var doubleTapSeconds by remember { mutableIntStateOf(0) }
    var doubleTapTick by remember { mutableIntStateOf(0) }
    var isSpeedBoostActive by remember { mutableStateOf(false) }
    var preBoostSpeed by remember { mutableFloatStateOf(1.0f) }
    var activeGestureHudType by remember { mutableStateOf<GestureAdjustType?>(null) }
    var activeGestureHudFraction by remember { mutableFloatStateOf(0.5f) }
    var gestureHudDismissTick by remember { mutableIntStateOf(0) }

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
    val otherVideos = remember(allVideos, track.id) { allVideos.filter { it.id != track.id } }
    val nextSuggestedVideo = remember(allVideos, track.id) {
        if (allVideos.size <= 1) null
        else {
            val idx = allVideos.indexOfFirst { it.id == track.id }
            if (idx >= 0) allVideos[(idx + 1) % allVideos.size] else allVideos.firstOrNull { it.id != track.id }
        }
    }

    val syncedLines = lyricsState.activeResult?.lines.orEmpty()
    val fallbackSyncedLine = remember(syncedLines, playbackState.positionMs) {
        if (syncedLines.isEmpty()) "" else syncedLines.lastOrNull { it.timeMs <= playbackState.positionMs }?.text.orEmpty()
    }
    val activeSubtitleText = remember(showCaptionsOverlay, liveCueText, fallbackSyncedLine) {
        if (!showCaptionsOverlay) "" else liveCueText.ifBlank { fallbackSyncedLine }
    }

    DisposableEffect(player) {
        if (player == null) return@DisposableEffect onDispose {}
        videoHeightPx = player.videoSize.height
        bufferedPositionMs = player.bufferedPosition.coerceAtLeast(0L)
        playerTracksVersion++

        val listener = object : Player.Listener {
            override fun onTracksChanged(tracks: Tracks) { playerTracksVersion++ }
            override fun onVideoSizeChanged(videoSize: VideoSize) { videoHeightPx = videoSize.height }
            override fun onCues(cueGroup: CueGroup) {
                liveCueText = cueGroup.cues.mapNotNull { it.text?.toString()?.trim() }.filter { it.isNotBlank() }.joinToString("\n")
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
                            if (nextVideo.id != latestTrack.id) onSelectVideo(nextVideo)
                        }
                    }
                }
            }
        }
        player.addListener(listener)
        onDispose { player.removeListener(listener) }
    }

    LaunchedEffect(player, playbackState.positionMs) {
        if (player != null) bufferedPositionMs = player.bufferedPosition.coerceAtLeast(playbackState.positionMs)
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
        if (player != null) player.volume = if (stableVolumeEnabled) 0.92f else 1.0f
    }

    DisposableEffect(view, playbackState.isPlaying) {
        view.keepScreenOn = playbackState.isPlaying
        onDispose { view.keepScreenOn = false }
    }

    DisposableEffect(view, context) {
        val activity = context.findVideoHostActivity()
        val window = activity?.window
        val controller = runCatching {
            if (window != null && !view.isInEditMode) WindowCompat.getInsetsController(window, view) else null
        }.getOrNull()
        val prevLightStatus = runCatching { controller?.isAppearanceLightStatusBars }.getOrNull() ?: false
        val prevLightNav = runCatching { controller?.isAppearanceLightNavigationBars }.getOrNull() ?: false
        val prevBrightness = runCatching { window?.attributes?.screenBrightness }.getOrNull() ?: -1f
        runCatching {
            controller?.isAppearanceLightStatusBars = false
            controller?.isAppearanceLightNavigationBars = false
        }

        onDispose {
            runCatching { activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED }
            runCatching {
                window?.let { win -> win.attributes = win.attributes.apply { screenBrightness = prevBrightness } }
            }
            runCatching {
                controller?.show(WindowInsetsCompat.Type.systemBars())
                controller?.isAppearanceLightStatusBars = prevLightStatus
                controller?.isAppearanceLightNavigationBars = prevLightNav
            }
            view.post { view.requestLayout(); ViewCompat.requestApplyInsets(view) }
        }
    }

    DisposableEffect(isFullScreen, forcePortrait, isInPipMode, view, context) {
        val activity = context.findVideoHostActivity()
        val window = activity?.window
        val controller = runCatching {
            if (window != null && !view.isInEditMode) WindowCompat.getInsetsController(window, view) else null
        }.getOrNull()

        if (isFullScreen && !isInPipMode) {
            runCatching { activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE }
            runCatching {
                controller?.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                controller?.hide(WindowInsetsCompat.Type.systemBars())
            }
        } else if (forcePortrait && !isInPipMode) {
            runCatching { activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_USER_PORTRAIT }
            runCatching { controller?.show(WindowInsetsCompat.Type.systemBars()) }
        } else {
            runCatching { activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED }
            runCatching { controller?.show(WindowInsetsCompat.Type.systemBars()) }
        }
        view.post { view.requestLayout(); ViewCompat.requestApplyInsets(view) }
        onDispose {}
    }

    BackHandler {
        when {
            settingsPage != null -> settingsPage = null
            showDescriptionSheet -> showDescriptionSheet = false
            showMoreVideos -> showMoreVideos = false
            isScreenLocked -> { showUnlockPrompt = true; unlockPromptTick++ }
            isFullScreen -> { forcePortrait = true; onToggleFullScreen() }
            else -> onBack()
        }
    }

    LaunchedEffect(controlsVisible, playbackState.isPlaying, isScrubbing, settingsPage, showMoreVideos, interactionTick) {
        if (controlsVisible && playbackState.isPlaying && !isScrubbing && settingsPage == null && !showMoreVideos) {
            delay(3_500L)
            controlsVisible = false
        }
    }

    LaunchedEffect(doubleTapTick) {
        if (doubleTapTick > 0) {
            delay(850L); doubleTapSide = null; doubleTapSeconds = 0
        }
    }
    LaunchedEffect(gestureHudDismissTick) {
        if (gestureHudDismissTick > 0) {
            delay(750L); activeGestureHudType = null
        }
    }
    LaunchedEffect(unlockPromptTick, isScreenLocked) {
        if (isScreenLocked && showUnlockPrompt) {
            delay(2_800L); showUnlockPrompt = false
        }
    }
    LaunchedEffect(statusHudLabel) {
        if (statusHudLabel != null) {
            delay(1_400L); statusHudLabel = null
        }
    }

    val captionOptions = remember(player, playerTracksVersion) { extractPlayerTrackOptions(player, C.TRACK_TYPE_TEXT) }
    val audioOptions = remember(player, playerTracksVersion) { extractPlayerTrackOptions(player, C.TRACK_TYPE_AUDIO) }
    val activeCaption = captionOptions.firstOrNull { it.isSelected }
    val captionsLabel = activeCaption?.label ?: if (showCaptionsOverlay && syncedLines.isNotEmpty()) "Synced" else "Off"
    val audioTrackLabel = audioOptions.firstOrNull { it.isSelected }?.label ?: "Original"
    val qualityLabel = remember(videoHeightPx) { if (videoHeightPx > 0) "${videoHeightPx}p" else "Auto" }
    val codecBitrateLabel = remember(track) {
        track.formatBadges.firstOrNull() ?: track.mimeType.substringAfterLast('/').uppercase().ifBlank { "H.264" }
    }
    val sleepTimerLabel = when {
        activeSleepTimer == VideoSleepTimerOption.OFF -> "Off"
        activeSleepTimer == VideoSleepTimerOption.END_OF_VIDEO -> "End of video"
        sleepRemainingSec > 0 -> String.format(Locale.US, "%d:%02d", sleepRemainingSec / 60, sleepRemainingSec % 60)
        else -> activeSleepTimer.label
    }

    val edgeGuardPx = with(density) { 48.dp.toPx() }
    val audioManager = remember(context) { context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager }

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
            val controller = runCatching {
                activity?.window?.let { if (!view.isInEditMode) WindowCompat.getInsetsController(it, view) else null }
            }.getOrNull()
            if (!isInPipMode && (isFullScreen || isLandscapeViewport)) {
                runCatching {
                    controller?.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                    controller?.hide(WindowInsetsCompat.Type.systemBars())
                }
            } else if (!isInPipMode) {
                runCatching { controller?.show(WindowInsetsCompat.Type.systemBars()) }
            }
        }

        LaunchedEffect(configuration.orientation, viewportWidth, viewportHeight) {
            playerViewRef?.post { playerViewRef?.requestLayout(); playerViewRef?.invalidate() }
        }

        val videoSurfaceBlock: @Composable (Modifier) -> Unit = { surfaceModifier ->
            Box(modifier = surfaceModifier.background(Color.Black)) {
                if (ambientModeEnabled && isEffectivelyFullScreen && !isInPipMode) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Brush.radialGradient(listOf(Color(0xFF282828).copy(alpha = 0.32f), Color.Black)))
                    )
                }

                AndroidView(
                    factory = { ctx ->
                        runCatching {
                            LayoutInflater.from(ctx).inflate(R.layout.view_video_player, null, false) as PlayerView
                        }.getOrElse { PlayerView(ctx) }.apply {
                            useController = false
                            setShutterBackgroundColor(android.graphics.Color.TRANSPARENT)
                            resizeMode = aspectRatioMode.resizeMode
                            this.player = player
                            playerViewRef = this
                        }
                    },
                    update = { playerView ->
                        playerViewRef = playerView
                        if (playerView.player !== player) playerView.player = player
                        if (playerView.resizeMode != aspectRatioMode.resizeMode) playerView.resizeMode = aspectRatioMode.resizeMode
                    },
                    onRelease = { playerView ->
                        if (playerViewRef === playerView) playerViewRef = null
                        playerView.player = null
                    },
                    modifier = Modifier.fillMaxSize().testTag("video_player_surface")
                )

                if (!isInPipMode) {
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
                                            showUnlockPrompt = true; unlockPromptTick++
                                            return@detectTapGestures
                                        }
                                        val widthF = size.width.toFloat().coerceAtLeast(1f)
                                        when {
                                            offset.x < widthF * 0.35f -> {
                                                onSeekTo((latestPositionMs - 10_000L).coerceAtLeast(0L))
                                                doubleTapSeconds = if (doubleTapSide == DoubleTapSeekSide.LEFT) doubleTapSeconds + 10 else 10
                                                doubleTapSide = DoubleTapSeekSide.LEFT
                                                doubleTapTick++
                                            }
                                            offset.x > widthF * 0.65f -> {
                                                val maxPos = latestDurationMs.coerceAtLeast(latestPositionMs)
                                                onSeekTo((latestPositionMs + 10_000L).coerceAtMost(maxPos))
                                                doubleTapSeconds = if (doubleTapSide == DoubleTapSeekSide.RIGHT) doubleTapSeconds + 10 else 10
                                                doubleTapSide = DoubleTapSeekSide.RIGHT
                                                doubleTapTick++
                                            }
                                            else -> {
                                                onTogglePlayPause(); controlsVisible = true; interactionTick++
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
                                            dragType = null; return@detectVerticalDragGestures
                                        }
                                        if (startOffset.x < size.width / 2f) {
                                            dragType = GestureAdjustType.BRIGHTNESS
                                            val winB = context.findVideoHostActivity()?.window?.attributes?.screenBrightness ?: -1f
                                            dragFraction = if (winB in 0f..1f) winB else runCatching {
                                                Settings.System.getInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS, 128) / 255f
                                            }.getOrDefault(0.5f).coerceIn(0.05f, 1.0f)
                                        } else {
                                            dragType = GestureAdjustType.VOLUME
                                            val maxVol = runCatching { audioManager?.getStreamMaxVolume(AudioManager.STREAM_MUSIC) }
                                                .getOrNull()?.coerceAtLeast(1) ?: 15
                                            val curVol = runCatching { audioManager?.getStreamVolume(AudioManager.STREAM_MUSIC) }
                                                .getOrNull() ?: 7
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
                                                runCatching {
                                                    context.findVideoHostActivity()?.window?.let { win ->
                                                        win.attributes = win.attributes.apply { screenBrightness = dragFraction.coerceIn(0.01f, 1.0f) }
                                                    }
                                                }
                                            }
                                            GestureAdjustType.VOLUME -> {
                                                audioManager?.let { am ->
                                                    runCatching {
                                                        val maxVol = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
                                                        am.setStreamVolume(AudioManager.STREAM_MUSIC, (dragFraction * maxVol).roundToInt().coerceIn(0, maxVol), 0)
                                                    }
                                                }
                                            }
                                        }
                                    },
                                    onDragEnd = { if (dragType != null) { dragType = null; gestureHudDismissTick++ } },
                                    onDragCancel = { if (dragType != null) { dragType = null; gestureHudDismissTick++ } }
                                )
                            }
                            .testTag("video_player_gesture_layer")
                    )

                    if (activeSubtitleText.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = Color.Black.copy(alpha = 0.78f),
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(start = 16.dp, end = 16.dp, bottom = if (controlsVisible) 58.dp else 14.dp)
                                .testTag("video_live_caption_overlay")
                        ) {
                            Text(
                                text = activeSubtitleText,
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = if (isEffectivelyFullScreen) 15.sp else 12.sp),
                                fontWeight = FontWeight.Medium,
                                color = Color.White,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    VideoDoubleTapSeekOverlay(side = doubleTapSide, accumulatedSeconds = doubleTapSeconds)
                    VideoGestureAdjustHud(type = activeGestureHudType, levelFraction = activeGestureHudFraction)

                    AnimatedVisibility(
                        visible = isSpeedBoostActive,
                        enter = fadeIn(tween(120)),
                        exit = fadeOut(tween(160)),
                        modifier = Modifier.align(Alignment.TopCenter).padding(top = 12.dp)
                    ) {
                        Surface(shape = CircleShape, color = Color.Black.copy(alpha = 0.78f), modifier = Modifier.testTag("video_speed_boost_hud")) {
                            Row(modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("2x", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = Color.White)
                                Icon(Icons.Rounded.FastForward, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = statusHudLabel != null && !isSpeedBoostActive,
                        enter = fadeIn(tween(140)),
                        exit = fadeOut(tween(220)),
                        modifier = Modifier.align(Alignment.TopCenter).padding(top = 48.dp)
                    ) {
                        Surface(shape = CircleShape, color = Color.Black.copy(alpha = 0.80f)) {
                            Text(
                                text = statusHudLabel.orEmpty(),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                            )
                        }
                    }

                    if (isScreenLocked) {
                        ScreenLockedOverlay(
                            showUnlockPrompt = showUnlockPrompt,
                            onUnlock = { isScreenLocked = false; showUnlockPrompt = false; controlsVisible = true; interactionTick++ },
                            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 18.dp)
                        )
                    }

                    AnimatedVisibility(
                        visible = controlsVisible && !isScreenLocked && !showMoreVideos && settingsPage == null,
                        enter = fadeIn(tween(160)),
                        exit = fadeOut(tween(200)),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        val innerPadding = if (isEffectivelyFullScreen) {
                            Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 20.dp, vertical = 8.dp)
                        } else {
                            Modifier.fillMaxSize().padding(horizontal = 8.dp, vertical = 6.dp)
                        }

                        val centerPlaySize = if (isEffectivelyFullScreen) 62.dp else 54.dp
                        val centerPlayIcon = if (isEffectivelyFullScreen) 36.dp else 32.dp
                        val centerSkipSize = if (isEffectivelyFullScreen) 48.dp else 48.dp
                        val centerSkipIcon = if (isEffectivelyFullScreen) 26.dp else 22.dp
                        val centerGap = if (isEffectivelyFullScreen) 38.dp else 24.dp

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
                                Row(
                                    modifier = Modifier.align(Alignment.TopCenter).fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    IconButton(
                                        onClick = {
                                            if (isFullScreen) { forcePortrait = true; onToggleFullScreen() } else onBack()
                                        },
                                        modifier = Modifier.minimumInteractiveComponentSize().testTag("video_player_back_btn")
                                    ) {
                                        Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Minimize player", tint = Color.White, modifier = Modifier.size(28.dp))
                                    }

                                    if (isEffectivelyFullScreen) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(track.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.testTag("video_player_title"))
                                            Text("${cleanArtistLabel(track)} • $qualityLabel • $codecBitrateLabel", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.74f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                    } else {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }

                                    VideoTopAutoplayToggle(
                                        checked = autoplayEnabled,
                                        onCheckedChange = { enabled ->
                                            autoplayEnabled = enabled; interactionTick++
                                            statusHudLabel = if (enabled) "Autoplay is on" else "Autoplay is off"
                                        }
                                    )

                                    IconButton(
                                        onClick = {
                                            interactionTick++
                                            showCaptionsOverlay = !showCaptionsOverlay
                                            if (!showCaptionsOverlay) applyCaptionSelection(player, null)
                                            else if (captionOptions.isNotEmpty() && activeCaption == null) applyCaptionSelection(player, captionOptions.first())
                                            playerTracksVersion++
                                            statusHudLabel = if (showCaptionsOverlay) "Captions on" else "Captions off"
                                        },
                                        modifier = Modifier.minimumInteractiveComponentSize().testTag("video_player_cc_btn")
                                    ) {
                                        Icon(
                                            imageVector = if (showCaptionsOverlay) Icons.Rounded.ClosedCaption else Icons.Outlined.ClosedCaption,
                                            contentDescription = "Captions",
                                            tint = if (showCaptionsOverlay) Color.White else Color.White.copy(alpha = 0.65f),
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }

                                    IconButton(
                                        onClick = { interactionTick++; onEnterPipMode() },
                                        modifier = Modifier.minimumInteractiveComponentSize().testTag("video_player_pip_btn")
                                    ) {
                                        Icon(Icons.Rounded.PictureInPictureAlt, contentDescription = stringResource(R.string.action_pip), tint = Color.White, modifier = Modifier.size(20.dp))
                                    }

                                    IconButton(
                                        onClick = { interactionTick++; settingsPage = VideoSettingsSheetPage.MAIN },
                                        modifier = Modifier.minimumInteractiveComponentSize().testTag("video_player_settings_btn")
                                    ) {
                                        Icon(Icons.Rounded.Settings, contentDescription = "Video settings", tint = Color.White, modifier = Modifier.size(21.dp))
                                    }
                                }

                                Row(
                                    modifier = Modifier.align(Alignment.Center),
                                    horizontalArrangement = Arrangement.spacedBy(centerGap),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    val canSkipPrev = playbackState.queue.size > 1 || playbackState.positionMs > 3_000L
                                    IconButton(
                                        onClick = { interactionTick++; onSkipPrevious() },
                                        modifier = Modifier.minimumInteractiveComponentSize().size(centerSkipSize).clip(CircleShape).background(Color.Black.copy(alpha = 0.44f)).testTag("video_player_prev_btn")
                                    ) {
                                        Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous video", tint = Color.White.copy(alpha = if (canSkipPrev) 1f else 0.45f), modifier = Modifier.size(centerSkipIcon))
                                    }

                                    Box(
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .size(centerPlaySize)
                                            .clip(CircleShape)
                                            .background(Color.Black.copy(alpha = 0.50f))
                                            .clickable { interactionTick++; onTogglePlayPause() }
                                            .testTag("video_player_play_pause_btn"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (playbackState.isBuffering && !playbackState.isPlaying) {
                                            CircularProgressIndicator(color = Color.White, strokeWidth = 3.dp, modifier = Modifier.size(26.dp))
                                        } else {
                                            Icon(if (playbackState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, contentDescription = stringResource(R.string.action_play_pause), tint = Color.White, modifier = Modifier.size(centerPlayIcon))
                                        }
                                    }

                                    val canSkipNext = playbackState.queue.size > 1 || nextSuggestedVideo != null
                                    IconButton(
                                        onClick = {
                                            interactionTick++
                                            if (playbackState.queue.size > 1) onSkipNext()
                                            else if (nextSuggestedVideo != null) onSelectVideo(nextSuggestedVideo)
                                        },
                                        modifier = Modifier.minimumInteractiveComponentSize().size(centerSkipSize).clip(CircleShape).background(Color.Black.copy(alpha = 0.44f)).testTag("video_player_next_btn")
                                    ) {
                                        Icon(Icons.Rounded.SkipNext, contentDescription = "Next video", tint = Color.White.copy(alpha = if (canSkipNext) 1f else 0.45f), modifier = Modifier.size(centerSkipIcon))
                                    }
                                }

                                Column(modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth()) {
                                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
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
                                                .clickable { interactionTick++; showDescriptionSheet = true }
                                                .padding(horizontal = 8.dp, vertical = 3.dp)
                                                .testTag("video_active_chapter_pill"),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(activeChapter.title, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Medium, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Open chapters", tint = Color.White, modifier = Modifier.size(14.dp))
                                        }
                                        Spacer(modifier = Modifier.weight(1f))
                                        if (isEffectivelyFullScreen && otherVideos.isNotEmpty()) {
                                            Surface(
                                                shape = CircleShape,
                                                color = YouTubeOverlayPillBg,
                                                modifier = Modifier
                                                    .padding(end = 4.dp)
                                                    .clip(CircleShape)
                                                    .clickable { interactionTick++; showMoreVideos = true }
                                                    .testTag("video_player_more_videos_pill")
                                            ) {
                                                Text("More videos", style = MaterialTheme.typography.labelSmall, color = Color.White, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
                                            }
                                        }
                                        IconButton(
                                            onClick = { interactionTick++; forcePortrait = isFullScreen; onToggleFullScreen() },
                                            modifier = Modifier.minimumInteractiveComponentSize().testTag("video_player_fullscreen_btn")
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
                                        onScrubbingChange = { scrubbing -> isScrubbing = scrubbing; if (!scrubbing) interactionTick++ },
                                        onSeekTo = { target -> onSeekTo(target); interactionTick++ }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (isEffectivelyFullScreen) {
            videoSurfaceBlock(Modifier.fillMaxSize())
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(YouTubeOledBg)
                    .statusBarsPadding()
            ) {
                videoSurfaceBlock(Modifier.fillMaxWidth().aspectRatio(16f / 9f))

                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth().navigationBarsPadding(),
                    contentPadding = PaddingValues(bottom = 32.dp)
                ) {
                    item(key = "watch_meta") {
                        var isSubscribed by remember(track.artist) { mutableStateOf(false) }
                        val handleText = remember(track.artist) {
                            "@" + cleanArtistLabel(track).replace(Regex("[^A-Za-z0-9]"), "").ifBlank { "OneCraft" }
                        }
                        val watchDate = remember(track.dateAdded) {
                            if (track.dateAdded > 0L) {
                                java.text.SimpleDateFormat("d MMM yyyy", Locale.getDefault()).format(java.util.Date(track.dateAdded))
                            } else "Offline"
                        }
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = track.title,
                                style = MaterialTheme.typography.titleLarge.copy(fontSize = 18.sp, lineHeight = 23.sp),
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFF1F1F1),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.clickable { showDescriptionSheet = true }.testTag("video_player_title")
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth().clickable { showDescriptionSheet = true }.testTag("video_player_more_meta_row"),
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
                                Text("...more", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = Color(0xFFF1F1F1))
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
                                    Text(cleanArtistLabel(track), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = Color(0xFFF1F1F1), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("$qualityLabel • $codecBitrateLabel", style = MaterialTheme.typography.labelSmall, color = Color(0xFFAAAAAA), maxLines = 1)
                                }
                                Surface(
                                    onClick = {
                                        isSubscribed = !isSubscribed
                                        statusHudLabel = if (isSubscribed) "Followed ${cleanArtistLabel(track)} locally" else "Unfollowed"
                                    },
                                    shape = CircleShape,
                                    color = if (isSubscribed) Color(0xFF272727) else Color(0xFFF1F1F1),
                                    modifier = Modifier.height(36.dp).testTag("video_channel_subscribe_pill")
                                ) {
                                    Box(modifier = Modifier.padding(horizontal = 14.dp), contentAlignment = Alignment.Center) {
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

                    item(key = "watch_actions") {
                        var disliked by remember(track.id) { mutableStateOf(false) }
                        LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            item("act_like_dislike") {
                                Surface(shape = CircleShape, color = Color(0xFF272727), modifier = Modifier.height(36.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Row(
                                            modifier = Modifier
                                                .clickable { disliked = false; onToggleLike(track) }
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
                                            Text(if (track.isLiked) "Liked" else "Like", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = Color.White)
                                        }
                                        Box(modifier = Modifier.width(1.dp).height(18.dp).background(Color.White.copy(alpha = 0.18f)))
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
                                            Text(if (disliked) "Disliked" else "Dislike", style = MaterialTheme.typography.labelSmall, color = if (disliked) Color(0xFFFF6B6B) else Color(0xFFCCCCCC))
                                        }
                                    }
                                }
                            }
                            item("act_download") {
                                YouTubeActionPill(Icons.Rounded.Download, "Download", onClick = { onDownloadTrack(track) }, testTag = "video_action_download")
                            }
                            item("act_audio_mode") {
                                YouTubeActionPill(Icons.Rounded.Headphones, "Audio Mode", onClick = { onAudioMode(track) }, testTag = "video_action_audio_mode")
                            }
                            item("act_share") {
                                YouTubeActionPill(Icons.Rounded.Share, "Share", onClick = { onShareTrack(track) }, testTag = "video_action_share")
                            }
                            item("act_summarise") {
                                Surface(
                                    onClick = { showDescriptionSheet = true },
                                    shape = CircleShape,
                                    color = Color(0xFF272727),
                                    modifier = Modifier.height(36.dp).testTag("video_action_summarise")
                                ) {
                                    Box(modifier = Modifier.padding(horizontal = 14.dp), contentAlignment = Alignment.Center) {
                                        Text("✦ Summarise / Chapters", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = Color(0xFF8AB4F8))
                                    }
                                }
                            }
                            item("act_save") {
                                YouTubeActionPill(Icons.Rounded.BookmarkBorder, "Save", onClick = { onAddToPlaylist(track) }, testTag = "video_action_save")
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

                    item(key = "watch_notes_comments_preview") {
                        var previewPage by remember(track.id) { mutableIntStateOf(0) }
                        val previewPages = remember(activeChapter, chapters.size, qualityLabel, codecBitrateLabel, track.comment) {
                            listOf(
                                "Chapters (${chapters.size})" to "${activeChapter.title} (${formatDuration(activeChapter.startMs)}) • Tap to jump or summarise offline",
                                "Notes & Comments" to track.comment.ifBlank { "Offline local playback • $qualityLabel $codecBitrateLabel • Tap to open transcript & summary." }
                            )
                        }
                        Surface(
                            onClick = { showDescriptionSheet = true },
                            shape = RoundedCornerShape(14.dp),
                            color = Color(0xFF1E1E1E),
                            border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.08f)),
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).testTag("video_description_preview_card")
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    Text(previewPages[previewPage].first, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = Color(0xFFF1F1F1), modifier = Modifier.weight(1f))
                                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                        previewPages.indices.forEach { dotIdx ->
                                            Box(
                                                modifier = Modifier
                                                    .size(if (dotIdx == previewPage) 7.dp else 5.dp)
                                                    .clip(CircleShape)
                                                    .background(if (dotIdx == previewPage) Color.White else Color.White.copy(alpha = 0.35f))
                                                    .clickable { previewPage = dotIdx }
                                            )
                                        }
                                    }
                                }
                                Text(previewPages[previewPage].second, style = MaterialTheme.typography.bodySmall, color = Color(0xFFCCCCCC), maxLines = 2, overflow = TextOverflow.Ellipsis)
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                    }

                    item(key = "watch_wikipedia_info") {
                        VideoWikipediaKnowledgeCard(
                            track = track,
                            metadata = currentSmartMetadata,
                            isHidden = track.id in hiddenWikiTrackIds,
                            onHideCard = { onHideWikipediaCard(track); statusHudLabel = "Wikipedia info hidden" },
                            onUnhideCard = { onUnhideWikipediaCard(track) },
                            onReadFullArticle = { pageUrl -> runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(pageUrl))) } },
                            onRefreshMatch = { customQuery -> onRefreshMetadataMatch(track, customQuery); statusHudLabel = "Refreshing Wikipedia info..." }
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                    }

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
                                video = nextVideo,
                                isCurrent = false,
                                smartMetadata = smartMetadataMap[nextVideo.id],
                                onClick = { onSelectVideo(nextVideo) },
                                onConvertOrExtract = { onAudioMode(nextVideo) },
                                onShare = { onShareTrack(nextVideo) },
                                onDelete = { onDeleteTrack(nextVideo) },
                                onFetchEmbedPoster = { onFetchEmbedPoster(nextVideo) },
                                darkSurface = true,
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }
        }

        if (showDescriptionSheet) {
            VideoDescriptionChaptersSheet(
                track = track,
                resolutionLabel = qualityLabel,
                codecBitrateLabel = codecBitrateLabel,
                durationMs = playbackState.durationMs.takeIf { it > 0L } ?: track.durationMs,
                positionMs = playbackState.positionMs,
                chapters = chapters,
                transcriptLines = syncedLines,
                onSeekTo = { targetMs -> onSeekTo(targetMs); statusHudLabel = "Jumped to ${formatDuration(targetMs)}" },
                onOpenUrl = { url -> runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) } },
                onDismiss = { showDescriptionSheet = false }
            )
        }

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
            onNavigate = { settingsPage = it },
            onSelectQualityPreset = { preset ->
                selectedQualityPreset = preset
                applyQualityPreset(player, preset)
                playerTracksVersion++
                statusHudLabel = "Quality: ${preset.label}"
            },
            onSelectAspectRatio = { mode -> aspectRatioMode = mode; statusHudLabel = mode.label },
            onSelectSpeed = { speed -> onSetSpeed(speed); statusHudLabel = "Speed ${formatYouTubeSpeed(speed)}" },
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
                isScreenLocked = true; controlsVisible = false; showUnlockPrompt = true; unlockPromptTick++
            },
            onToggleLoopVideo = { enabled ->
                onSetRepeatMode(if (enabled) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF)
                statusHudLabel = if (enabled) "Loop video on" else "Loop video off"
            },
            onToggleAmbientMode = { enabled -> ambientModeEnabled = enabled; statusHudLabel = if (enabled) "Ambient mode on" else "Ambient mode off" },
            onToggleStableVolume = { enabled -> stableVolumeEnabled = enabled; statusHudLabel = if (enabled) "Stable volume on" else "Stable volume off" },
            onSelectSleepTimer = { option ->
                activeSleepTimer = option
                statusHudLabel = if (option == VideoSleepTimerOption.OFF) "Sleep timer off" else "Sleep timer: ${option.label}"
            },
            onDismiss = { settingsPage = null; interactionTick++ }
        )

        MoreVideosOverlay(
            visible = showMoreVideos,
            videos = otherVideos,
            currentTrackId = track.id,
            onSelectVideo = { selected -> onSelectVideo(selected); controlsVisible = true; interactionTick++ },
            onDismiss = { showMoreVideos = false; interactionTick++ }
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
        modifier = Modifier.height(36.dp).testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(imageVector = icon, contentDescription = label, tint = if (highlighted) Color.Black else Color.White, modifier = Modifier.size(17.dp))
            Text(label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = if (highlighted) Color.Black else Color.White, maxLines = 1)
        }
    }
}

@Composable
private fun VideoTopAutoplayToggle(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val thumbOffset by animateDpAsState(targetValue = if (checked) 16.dp else 0.dp, animationSpec = tween(180), label = "autoplay_thumb")
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = { onCheckedChange(!checked) }
            )
            .testTag("video_player_autoplay_toggle"),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .width(38.dp)
                .height(22.dp)
                .clip(CircleShape)
                .background(if (checked) Color.White.copy(alpha = 0.42f) else Color.White.copy(alpha = 0.22f))
                .padding(2.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Box(
                modifier = Modifier
                    .offset(x = thumbOffset)
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(if (checked) Color.White else Color.White.copy(alpha = 0.72f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (checked) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                    contentDescription = if (checked) "Autoplay on" else "Autoplay off",
                    tint = Color.Black,
                    modifier = Modifier.size(12.dp)
                )
            }
        }
    }
}

@Composable
private fun VideoDoubleTapSeekOverlay(
    side: DoubleTapSeekSide?,
    accumulatedSeconds: Int,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "double_tap_pulse")
    val pulseAlpha by transition.animateFloat(
        initialValue = 0.55f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(animation = tween(360, easing = LinearEasing), repeatMode = RepeatMode.Reverse),
        label = "double_tap_alpha"
    )
    Box(modifier = modifier.fillMaxSize()) {
        AnimatedVisibility(
            visible = side == DoubleTapSeekSide.LEFT && accumulatedSeconds > 0,
            enter = fadeIn(tween(110)),
            exit = fadeOut(tween(240)),
            modifier = Modifier.align(Alignment.CenterStart).fillMaxWidth(0.45f).fillMaxHeight()
        ) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val r = size.maxDimension * 0.95f
                    if (r <= 0f) return@Canvas
                    drawCircle(
                        brush = Brush.radialGradient(listOf(Color.White.copy(alpha = 0.24f), Color.Transparent), center = Offset(0f, size.height / 2f), radius = r),
                        radius = r,
                        center = Offset(0f, size.height / 2f)
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(end = 16.dp).testTag("video_double_tap_left_hud")) {
                    Icon(Icons.Rounded.FastRewind, contentDescription = null, tint = Color.White.copy(alpha = pulseAlpha), modifier = Modifier.size(34.dp))
                    Text("$accumulatedSeconds seconds", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = Color.White)
                }
            }
        }
        AnimatedVisibility(
            visible = side == DoubleTapSeekSide.RIGHT && accumulatedSeconds > 0,
            enter = fadeIn(tween(110)),
            exit = fadeOut(tween(240)),
            modifier = Modifier.align(Alignment.CenterEnd).fillMaxWidth(0.45f).fillMaxHeight()
        ) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val r = size.maxDimension * 0.95f
                    if (r <= 0f) return@Canvas
                    drawCircle(
                        brush = Brush.radialGradient(listOf(Color.White.copy(alpha = 0.24f), Color.Transparent), center = Offset(size.width, size.height / 2f), radius = r),
                        radius = r,
                        center = Offset(size.width, size.height / 2f)
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(start = 16.dp).testTag("video_double_tap_right_hud")) {
                    Icon(Icons.Rounded.FastForward, contentDescription = null, tint = Color.White.copy(alpha = pulseAlpha), modifier = Modifier.size(34.dp))
                    Text("$accumulatedSeconds seconds", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = Color.White)
                }
            }
        }
    }
}

@Composable
private fun VideoGestureAdjustHud(
    type: GestureAdjustType?,
    levelFraction: Float,
    modifier: Modifier = Modifier
) {
    val clamped = levelFraction.coerceIn(0f, 1f)
    val percent = (clamped * 100f).roundToInt()
    Box(modifier = modifier.fillMaxSize()) {
        val alignment = when (type) {
            GestureAdjustType.BRIGHTNESS -> Alignment.CenterEnd
            GestureAdjustType.VOLUME -> Alignment.CenterStart
            null -> Alignment.Center
        }
        AnimatedVisibility(
            visible = type != null,
            enter = fadeIn(tween(100)),
            exit = fadeOut(tween(220)),
            modifier = Modifier.align(alignment).safeDrawingPadding().padding(horizontal = 24.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = Color.Black.copy(alpha = 0.72f),
                modifier = Modifier.border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(24.dp)).testTag("video_gesture_adjust_hud")
            ) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    val icon = when (type) {
                        GestureAdjustType.BRIGHTNESS -> when {
                            clamped < 0.33f -> Icons.Rounded.BrightnessLow
                            clamped < 0.70f -> Icons.Rounded.BrightnessMedium
                            else -> Icons.Rounded.BrightnessHigh
                        }
                        GestureAdjustType.VOLUME -> when {
                            percent == 0 -> Icons.AutoMirrored.Rounded.VolumeOff
                            clamped < 0.50f -> Icons.AutoMirrored.Rounded.VolumeDown
                            else -> Icons.AutoMirrored.Rounded.VolumeUp
                        }
                        null -> Icons.Rounded.BrightnessHigh
                    }
                    Icon(icon, contentDescription = type?.name, tint = Color.White, modifier = Modifier.size(20.dp))
                    Box(modifier = Modifier.width(5.dp).height(112.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.24f)), contentAlignment = Alignment.BottomCenter) {
                        Box(modifier = Modifier.fillMaxWidth().fillMaxHeight(clamped).clip(CircleShape).background(if (type == GestureAdjustType.BRIGHTNESS) Color.White else YouTubeRed))
                    }
                    Text("$percent%", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, color = Color.White)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun YouTubeSeekBar(
    positionMs: Long,
    durationMs: Long,
    bufferedMs: Long,
    chapters: List<VideoChapterItem>,
    onScrubbingChange: (Boolean) -> Unit,
    onSeekTo: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val safeDuration = durationMs.coerceAtLeast(1L)
    var isDragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(0f) }

    val fraction = if (isDragging) dragFraction else (positionMs.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f)
    val bufferedFraction = (bufferedMs.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f)
    val trackHeight by animateDpAsState(targetValue = if (isDragging) 6.dp else 3.5.dp, animationSpec = tween(140), label = "yt_track_h")
    val thumbSize by animateDpAsState(targetValue = if (isDragging) 18.dp else 13.dp, animationSpec = tween(140), label = "yt_thumb_sz")

    Slider(
        value = fraction,
        onValueChange = { value ->
            if (!isDragging) { isDragging = true; onScrubbingChange(true) }
            dragFraction = value
        },
        onValueChangeFinished = {
            isDragging = false; onScrubbingChange(false)
            onSeekTo((dragFraction * safeDuration).toLong())
        },
        thumb = {
            Box(modifier = Modifier.size(thumbSize).clip(CircleShape).background(YouTubeRed).border(1.5.dp, Color.White.copy(alpha = if (isDragging) 0.9f else 0f), CircleShape))
        },
        track = { sliderState ->
            val activeFraction = sliderState.value.coerceIn(0f, 1f)
            Box(modifier = Modifier.fillMaxWidth().height(trackHeight).clip(CircleShape).background(Color.White.copy(alpha = 0.28f))) {
                if (bufferedFraction > activeFraction) {
                    Box(modifier = Modifier.fillMaxWidth(bufferedFraction).fillMaxHeight().clip(CircleShape).background(Color.White.copy(alpha = 0.42f)))
                }
                Box(modifier = Modifier.fillMaxWidth(activeFraction).fillMaxHeight().clip(CircleShape).background(YouTubeRed))
                if (chapters.size > 1) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        chapters.drop(1).forEach { chapter ->
                            val x = (chapter.startMs.toFloat() / safeDuration.toFloat()).coerceIn(0.02f, 0.98f) * size.width
                            drawLine(Color.Black.copy(alpha = 0.85f), Offset(x, 0f), Offset(x, size.height), strokeWidth = 2.dp.toPx())
                        }
                    }
                }
            }
        },
        colors = SliderDefaults.colors(thumbColor = YouTubeRed, activeTrackColor = YouTubeRed, inactiveTrackColor = Color.White.copy(alpha = 0.28f)),
        modifier = modifier.fillMaxWidth().height(28.dp).testTag("video_player_seek_slider")
    )
}

@Composable
private fun ScreenLockedOverlay(
    showUnlockPrompt: Boolean,
    onUnlock: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(visible = showUnlockPrompt, enter = fadeIn(tween(150)), exit = fadeOut(tween(220)), modifier = modifier) {
        Surface(
            shape = CircleShape,
            color = Color.Black.copy(alpha = 0.82f),
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .border(1.dp, Color.White.copy(alpha = 0.22f), CircleShape)
                .clip(CircleShape)
                .clickable(onClick = onUnlock)
                .testTag("video_player_unlock_btn")
        ) {
            Row(modifier = Modifier.padding(horizontal = 20.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.LockOpen, contentDescription = "Unlock screen", tint = Color.White, modifier = Modifier.size(18.dp))
                Text("Unlock", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = Color.White)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun VideoDescriptionChaptersSheet(
    track: MediaTrack,
    resolutionLabel: String,
    codecBitrateLabel: String,
    durationMs: Long,
    positionMs: Long,
    chapters: List<VideoChapterItem>,
    transcriptLines: List<LyricLine>,
    onSeekTo: (Long) -> Unit,
    onOpenUrl: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false)
    var showTranscript by remember { mutableStateOf(false) }
    var showSummary by remember(track.id) { mutableStateOf(false) }

    val summarySourceText = remember(track, chapters, transcriptLines) {
        buildString {
            transcriptLines.forEach { appendLine(it.text) }
            if (track.comment.isNotBlank()) appendLine(track.comment)
            if (chapters.isNotEmpty()) {
                append("Video chapters cover: ")
                appendLine(chapters.joinToString(". ") { "${it.title} starting at ${formatDuration(it.startMs)}" })
            }
            appendLine("${track.title} by ${cleanArtistLabel(track)} in $resolutionLabel ($codecBitrateLabel), duration ${formatDuration(durationMs)}.")
        }
    }
    val offlineSummary = remember(summarySourceText, showSummary) {
        if (showSummary) OneCraftCoreBridge.summarizeTextOffline(summarySourceText, maxBullets = 3) else null
    }
    val channelHandle = remember(track.artist) {
        "@" + cleanArtistLabel(track).replace(Regex("[^A-Za-z0-9]"), "").ifBlank { "OneCraftCreator" }
    }
    val dateLabel = remember(track.dateAdded) {
        if (track.dateAdded > 0L) java.text.SimpleDateFormat("d MMM yyyy", Locale.getDefault()).format(java.util.Date(track.dateAdded)) else "Local Vault"
    }
    val extractedLinks = remember(track.comment) {
        Regex("https?://[^\\s]+|@[A-Za-z0-9_.-]+").findAll(track.comment).map { it.value }.distinct().take(4).toList()
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xFF181818),
        contentColor = Color.White,
        dragHandle = {
            Box(modifier = Modifier.padding(vertical = 10.dp).width(38.dp).height(4.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.28f)))
        }
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp).padding(bottom = 36.dp).testTag("video_description_sheet"),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Description", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.weight(1f))
                IconButton(onClick = onDismiss, modifier = Modifier.minimumInteractiveComponentSize().testTag("video_description_close_btn")) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close description", tint = Color.White)
                }
            }

            Text(track.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 3, overflow = TextOverflow.Ellipsis)

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(shape = RoundedCornerShape(14.dp), color = Color(0xFF242424), modifier = Modifier.weight(1f)) {
                    Column(modifier = Modifier.padding(vertical = 12.dp, horizontal = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(resolutionLabel, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 1)
                        Text(if (track.isLiked) "Liked • Quality" else "Quality", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.65f), maxLines = 1)
                    }
                }
                Surface(shape = RoundedCornerShape(14.dp), color = Color(0xFF242424), modifier = Modifier.weight(1f)) {
                    Column(modifier = Modifier.padding(vertical = 12.dp, horizontal = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(if (track.playCount > 0) "${track.playCount} views" else codecBitrateLabel, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 1)
                        Text("Views / Stream", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.65f), maxLines = 1)
                    }
                }
                Surface(shape = RoundedCornerShape(14.dp), color = Color(0xFF242424), modifier = Modifier.weight(1f)) {
                    Column(modifier = Modifier.padding(vertical = 12.dp, horizontal = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(formatDuration(durationMs), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 1)
                        Text(dateLabel, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.65f), maxLines = 1)
                    }
                }
            }

            Surface(shape = RoundedCornerShape(14.dp), color = Color(0xFF242424), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = track.comment.ifBlank { "${track.title}\nStored offline in ${track.folderPath.ifBlank { "OneCraft Library" }} • $codecBitrateLabel" },
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFE5E5E5)
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item("handle_pill") {
                            Surface(shape = CircleShape, color = Color(0xFF323232)) {
                                Text(channelHandle, style = MaterialTheme.typography.labelSmall, color = Color(0xFF3EA6FF), fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
                            }
                        }
                        items(extractedLinks.size, key = { idx -> "link:$idx:${extractedLinks[idx]}" }) { idx ->
                            val link = extractedLinks[idx]
                            Surface(shape = CircleShape, color = Color(0xFF323232), modifier = Modifier.clickable { if (link.startsWith("http")) onOpenUrl(link) }) {
                                Text(link.take(32), style = MaterialTheme.typography.labelSmall, color = Color(0xFF3EA6FF), modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
                            }
                        }
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color(0xFF242424),
                border = BorderStroke(0.5.dp, Color(0xFF3EA6FF).copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable { showSummary = !showSummary }.testTag("video_summarise_offline_btn"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("✦ Summarise the video", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = Color(0xFF8AB4F8), modifier = Modifier.weight(1f))
                        Text(if (showSummary) "Hide" else "Offline Rust", style = MaterialTheme.typography.labelSmall, color = Color(0xFFAAAAAA))
                    }
                    if (showSummary && offlineSummary != null) {
                        HorizontalDivider(color = Color.White.copy(alpha = 0.10f))
                        offlineSummary.bullets.forEach { bullet ->
                            Text("• $bullet", style = MaterialTheme.typography.bodySmall, color = Color(0xFFF1F1F1))
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Chapters", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = Color.White)
                chapters.forEach { chapter ->
                    val isCurrent = positionMs in chapter.startMs..chapter.endMs
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isCurrent) Color.White.copy(alpha = 0.12f) else Color.Transparent)
                            .clickable { onSeekTo(chapter.startMs) }
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                            .testTag("video_chapter_ts_${chapter.index}"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(formatDuration(chapter.startMs), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = Color(0xFF3EA6FF))
                        Text(chapter.title, style = MaterialTheme.typography.bodyMedium, fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Normal, color = Color.White, modifier = Modifier.weight(1f))
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color(0xFF242424),
                border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.10f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable { showTranscript = !showTranscript }.testTag("video_toggle_transcript_btn"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Rounded.Subtitles, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                        Text(if (showTranscript) "Hide transcript" else "Show transcript", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = Color.White, modifier = Modifier.weight(1f))
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = Color.White.copy(alpha = 0.7f))
                    }
                    if (showTranscript) {
                        Spacer(modifier = Modifier.height(10.dp))
                        HorizontalDivider(color = Color.White.copy(alpha = 0.10f))
                        Spacer(modifier = Modifier.height(10.dp))
                        if (transcriptLines.isEmpty()) {
                            Text("No synced transcript or lyrics loaded for this video yet.", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.65f))
                        } else {
                            val activeIdx = remember(transcriptLines, positionMs) {
                                transcriptLines.indexOfLast { it.timeMs <= positionMs }.coerceAtLeast(0)
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                transcriptLines.forEachIndexed { idx, line ->
                                    val isActive = idx == activeIdx
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (isActive) Color.White.copy(alpha = 0.14f) else Color.Transparent)
                                            .clickable { onSeekTo(line.timeMs) }
                                            .padding(horizontal = 8.dp, vertical = 6.dp),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Text(formatDuration(line.timeMs), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = Color(0xFF3EA6FF))
                                        Text(line.text, style = MaterialTheme.typography.bodySmall, fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal, color = if (isActive) Color.White else Color.White.copy(alpha = 0.76f))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VideoSettingsModalSheet(
    page: VideoSettingsSheetPage?,
    qualityLabel: String,
    selectedQualityPreset: VideoQualityPreset,
    aspectRatioMode: VideoAspectRatioMode,
    playbackSpeed: Float,
    captionsLabel: String,
    captionOptions: List<VideoTrackOption>,
    audioTrackLabel: String,
    audioOptions: List<VideoTrackOption>,
    loopVideo: Boolean,
    ambientMode: Boolean,
    stableVolume: Boolean,
    sleepTimerLabel: String,
    activeSleepTimer: VideoSleepTimerOption,
    onNavigate: (VideoSettingsSheetPage) -> Unit,
    onSelectQualityPreset: (VideoQualityPreset) -> Unit,
    onSelectAspectRatio: (VideoAspectRatioMode) -> Unit,
    onSelectSpeed: (Float) -> Unit,
    onSelectCaption: (VideoTrackOption?) -> Unit,
    onSelectAudioTrack: (VideoTrackOption) -> Unit,
    onLockScreen: () -> Unit,
    onToggleLoopVideo: (Boolean) -> Unit,
    onToggleAmbientMode: (Boolean) -> Unit,
    onToggleStableVolume: (Boolean) -> Unit,
    onSelectSleepTimer: (VideoSleepTimerOption) -> Unit,
    onDismiss: () -> Unit
) {
    AnimatedVisibility(visible = page != null, enter = fadeIn(tween(160)), exit = fadeOut(tween(160)), modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.56f))
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onDismiss)
                .safeDrawingPadding()
                .padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = YouTubeSheetBg,
                tonalElevation = 8.dp,
                shadowElevation = 16.dp,
                modifier = Modifier
                    .widthIn(min = 280.dp, max = 380.dp)
                    .fillMaxWidth(0.92f)
                    .heightIn(max = 390.dp)
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = {})
                    .testTag("video_settings_sheet")
            ) {
                Column(modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(vertical = 10.dp)) {
                    Box(modifier = Modifier.align(Alignment.CenterHorizontally).width(36.dp).height(4.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.30f)))
                    Spacer(modifier = Modifier.height(8.dp))

                    when (page) {
                        VideoSettingsSheetPage.MAIN -> {
                            VSettingsNavRow(Icons.Rounded.HighQuality, "Quality", if (selectedQualityPreset == VideoQualityPreset.AUTO) "Auto ($qualityLabel)" else selectedQualityPreset.label, "video_setting_quality") { onNavigate(VideoSettingsSheetPage.QUALITY) }
                            VSettingsNavRow(Icons.Rounded.SlowMotionVideo, "Playback speed", formatYouTubeSpeed(playbackSpeed), "video_setting_speed") { onNavigate(VideoSettingsSheetPage.SPEED) }
                            VSettingsNavRow(Icons.Rounded.ClosedCaption, "Captions", captionsLabel, "video_setting_captions") { onNavigate(VideoSettingsSheetPage.CAPTIONS) }
                            VSettingsNavRow(Icons.Rounded.RecordVoiceOver, "Audio track", audioTrackLabel, "video_setting_audio_track") { onNavigate(VideoSettingsSheetPage.AUDIO_TRACK) }
                            VSettingsActionRow(Icons.Rounded.Lock, "Lock screen", "video_setting_lock_screen") { onDismiss(); onLockScreen() }
                            VSettingsNavRow(Icons.Rounded.AspectRatio, "Aspect ratio", aspectRatioMode.label, "video_setting_aspect") { onNavigate(VideoSettingsSheetPage.ASPECT_RATIO) }
                            VSettingsNavRow(Icons.Rounded.Settings, "More", "", "video_setting_more") { onNavigate(VideoSettingsSheetPage.MORE) }
                        }
                        VideoSettingsSheetPage.QUALITY -> {
                            VSettingsSubHeader("Video quality ($qualityLabel)") { onNavigate(VideoSettingsSheetPage.MAIN) }
                            VideoQualityPreset.entries.forEach { preset ->
                                VSettingsCheckRow(if (preset == VideoQualityPreset.AUTO) "Auto ($qualityLabel)" else preset.label, selectedQualityPreset == preset) { onSelectQualityPreset(preset); onDismiss() }
                            }
                        }
                        VideoSettingsSheetPage.MORE -> {
                            VSettingsSubHeader("Additional settings") { onNavigate(VideoSettingsSheetPage.MAIN) }
                            VSettingsToggleRow(Icons.Rounded.RepeatOne, "Loop video", loopVideo, "video_setting_loop_toggle", onToggleLoopVideo)
                            VSettingsToggleRow(Icons.Rounded.Tv, "Ambient mode", ambientMode, "video_setting_ambient_toggle", onToggleAmbientMode)
                            VSettingsToggleRow(Icons.Rounded.GraphicEq, "Stable volume", stableVolume, "video_setting_stable_volume_toggle", onToggleStableVolume)
                            VSettingsNavRow(Icons.Rounded.Bedtime, "Sleep timer", sleepTimerLabel, "video_setting_sleep_timer") { onNavigate(VideoSettingsSheetPage.SLEEP_TIMER) }
                        }
                        VideoSettingsSheetPage.SPEED -> {
                            VSettingsSubHeader("Playback speed") { onNavigate(VideoSettingsSheetPage.MAIN) }
                            YOUTUBE_PLAYBACK_SPEEDS.forEach { speed ->
                                VSettingsCheckRow(if (abs(speed - 1.0f) < 0.01f) "Normal (1x)" else formatYouTubeSpeed(speed), abs(playbackSpeed - speed) < 0.01f) { onSelectSpeed(speed); onDismiss() }
                            }
                        }
                        VideoSettingsSheetPage.ASPECT_RATIO -> {
                            VSettingsSubHeader("Aspect ratio") { onNavigate(VideoSettingsSheetPage.MAIN) }
                            VideoAspectRatioMode.entries.forEach { mode ->
                                val lbl = when (mode) {
                                    VideoAspectRatioMode.FIT -> "Fit to screen"
                                    VideoAspectRatioMode.FILL -> "Stretch to fill"
                                    VideoAspectRatioMode.ZOOM -> "Zoom to fill"
                                }
                                VSettingsCheckRow(lbl, aspectRatioMode == mode) { onSelectAspectRatio(mode); onDismiss() }
                            }
                        }
                        VideoSettingsSheetPage.CAPTIONS -> {
                            VSettingsSubHeader("Captions") { onNavigate(VideoSettingsSheetPage.MAIN) }
                            VSettingsCheckRow("Off", captionOptions.none { it.isSelected }) { onSelectCaption(null); onDismiss() }
                            captionOptions.forEach { opt -> VSettingsCheckRow(opt.label, opt.isSelected) { onSelectCaption(opt); onDismiss() } }
                        }
                        VideoSettingsSheetPage.AUDIO_TRACK -> {
                            VSettingsSubHeader("Audio track") { onNavigate(VideoSettingsSheetPage.MAIN) }
                            if (audioOptions.isEmpty()) {
                                Text("Default audio track", style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.75f), modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp))
                            } else {
                                audioOptions.forEach { opt -> VSettingsCheckRow(opt.label, opt.isSelected) { onSelectAudioTrack(opt); onDismiss() } }
                            }
                        }
                        VideoSettingsSheetPage.SLEEP_TIMER -> {
                            VSettingsSubHeader("Sleep timer") { onNavigate(VideoSettingsSheetPage.MORE) }
                            VideoSleepTimerOption.entries.forEach { opt -> VSettingsCheckRow(opt.label, activeSleepTimer == opt) { onSelectSleepTimer(opt); onDismiss() } }
                        }
                        null -> Unit
                    }
                }
            }
        }
    }
}

@Composable
private fun VSettingsSubHeader(title: String, onBack: () -> Unit) {
    Row(modifier = Modifier.fillMaxWidth().clickable(onClick = onBack).padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = Color.White, modifier = Modifier.size(20.dp))
        Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
    HorizontalDivider(color = Color.White.copy(alpha = 0.10f), modifier = Modifier.padding(bottom = 4.dp))
}

@Composable
private fun VSettingsNavRow(icon: ImageVector, title: String, trailingValue: String, testTag: String, onClick: () -> Unit) {
    Row(modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 18.dp, vertical = 12.dp).testTag(testTag), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
        Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, color = Color.White, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (trailingValue.isNotBlank()) Text(trailingValue, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.65f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = Color.White.copy(alpha = 0.65f), modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun VSettingsActionRow(icon: ImageVector, title: String, testTag: String, onClick: () -> Unit) {
    Row(modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 18.dp, vertical = 12.dp).testTag(testTag), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
        Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, color = Color.White, modifier = Modifier.weight(1f))
    }
}

@Composable
private fun VSettingsToggleRow(icon: ImageVector, title: String, checked: Boolean, testTag: String, onCheckedChange: (Boolean) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth().clickable { onCheckedChange(!checked) }.padding(horizontal = 18.dp, vertical = 8.dp).testTag(testTag), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
        Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, color = Color.White, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedThumbColor = Color(0xFF1F1F1F), checkedTrackColor = Color.White, uncheckedThumbColor = Color(0xFFB5B5B5), uncheckedTrackColor = Color.White.copy(alpha = 0.16f), uncheckedBorderColor = Color.White.copy(alpha = 0.35f))
        )
    }
}

@Composable
private fun VSettingsCheckRow(label: String, selected: Boolean, onClick: () -> Unit) {
    Row(modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 18.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        Box(modifier = Modifier.size(20.dp), contentAlignment = Alignment.Center) {
            if (selected) Icon(Icons.Rounded.Check, contentDescription = "Selected", tint = Color.White, modifier = Modifier.size(18.dp))
        }
        Text(label, style = MaterialTheme.typography.bodyMedium, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal, color = if (selected) Color.White else Color.White.copy(alpha = 0.84f), maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun MoreVideosOverlay(
    visible: Boolean,
    videos: List<MediaTrack>,
    currentTrackId: String,
    onSelectVideo: (MediaTrack) -> Unit,
    onDismiss: () -> Unit
) {
    AnimatedVisibility(visible = visible, enter = slideInVertically { it / 2 } + fadeIn(tween(180)), exit = slideOutVertically { it / 2 } + fadeOut(tween(160)), modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.86f))
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onDismiss)
                .testTag("video_more_videos_overlay")
        ) {
            Column(
                modifier = Modifier.fillMaxSize().safeDrawingPadding().padding(vertical = 12.dp).clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = {}),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("More videos", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = Color.White)
                    IconButton(onClick = onDismiss, modifier = Modifier.minimumInteractiveComponentSize().testTag("video_more_videos_close_btn")) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close more videos", tint = Color.White)
                    }
                }
                val otherVideos = remember(videos, currentTrackId) { videos.filter { it.id != currentTrackId } }
                if (otherVideos.isEmpty()) {
                    Box(modifier = Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                        Text("No other videos in your library yet", style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.7f))
                    }
                } else {
                    LazyRow(contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().weight(1f)) {
                        items(otherVideos, key = { it.id }) { item ->
                            Column(modifier = Modifier.width(236.dp).clip(RoundedCornerShape(12.dp)).clickable { onSelectVideo(item); onDismiss() }.testTag("more_video_card_${item.id}")) {
                                Box(modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f).clip(RoundedCornerShape(12.dp)).background(Color(0xFF1A1A1A))) {
                                    val thumbModel = item.artworkUriString?.takeIf { it.isNotBlank() } ?: item.uriString
                                    AsyncImage(
                                        model = rememberVideoFrameImageRequest(thumbModel, targetWidthDp = 240.dp, targetHeightDp = 135.dp),
                                        contentDescription = item.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    if (item.durationMs > 0L) {
                                        Surface(shape = RoundedCornerShape(6.dp), color = Color.Black.copy(alpha = 0.80f), modifier = Modifier.align(Alignment.BottomEnd).padding(6.dp)) {
                                            Text(formatDuration(item.durationMs), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, color = Color.White, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(item.title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = Color(0xFFF1F1F1), maxLines = 2, overflow = TextOverflow.Ellipsis)
                                Text(cleanArtistLabel(item), style = MaterialTheme.typography.labelSmall, color = Color(0xFFAAAAAA), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        }
    }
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
            modifier = Modifier.padding(horizontal = 16.dp).testTag("video_wikipedia_restore_pill")
        ) {
            Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Rounded.Public, contentDescription = null, tint = Color(0xFF3EA6FF), modifier = Modifier.size(14.dp))
                Text("Show Wikipedia & Info Card", style = MaterialTheme.typography.labelSmall, color = Color(0xFFCCCCCC), fontWeight = FontWeight.Medium)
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
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).testTag("video_wikipedia_info_card")
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Public, contentDescription = null, tint = Color(0xFF3EA6FF), modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("About • Wikipedia & Info", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.weight(1f))
                Surface(onClick = onHideCard, shape = CircleShape, color = Color(0xFF272727), modifier = Modifier.testTag("video_wiki_hide_card_btn")) {
                    Text("Hide Info Card", style = MaterialTheme.typography.labelSmall, color = Color(0xFFAAAAAA), fontWeight = FontWeight.Medium, modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp))
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(if (expanded) "Show less" else "More", style = MaterialTheme.typography.labelSmall, color = Color(0xFF3EA6FF), fontWeight = FontWeight.SemiBold)
            }

            if (metadata != null && (metadata.extract.isNotBlank() || metadata.matchedTitle.isNotBlank())) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
                    if (posterModel != null) {
                        Box(modifier = Modifier.size(width = 60.dp, height = 84.dp).clip(RoundedCornerShape(10.dp)).background(Color(0xFF272727))) {
                            SubcomposeAsyncImage(model = rememberSizedImageRequest(posterModel, targetSizeDp = 96.dp), contentDescription = metadata.matchedTitle, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                        }
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(metadata.matchedTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        if (metadata.description.isNotBlank()) Text(metadata.description, style = MaterialTheme.typography.labelSmall, color = Color(0xFF3EA6FF), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (metadata.extract.isNotBlank()) Text(metadata.extract, style = MaterialTheme.typography.bodySmall, color = Color(0xFFCCCCCC), maxLines = if (expanded) 12 else 3, overflow = TextOverflow.Ellipsis)
                    }
                }
            } else {
                Text("Tap \"Refresh / Change Match\" to look up Wikipedia synopsis & poster for \"${SmartTitleCleaner.clean(track.title, track.artist)}\".", style = MaterialTheme.typography.bodySmall, color = Color(0xFFAAAAAA))
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                metadata?.pageUrl?.takeIf { it.isNotBlank() }?.let { url ->
                    Surface(onClick = { onReadFullArticle(url) }, shape = CircleShape, color = Color(0xFF272727), modifier = Modifier.testTag("video_wiki_read_article_btn")) {
                        Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            Icon(Icons.Rounded.OpenInNew, contentDescription = null, tint = Color(0xFF3EA6FF), modifier = Modifier.size(14.dp))
                            Text("Read full article", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, color = Color.White)
                        }
                    }
                }
                Surface(onClick = { showChangeMatchDialog = true }, shape = CircleShape, color = Color(0xFF272727), modifier = Modifier.testTag("video_wiki_change_match_btn")) {
                    Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                        Text("Refresh / Change Match", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, color = Color.White)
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
                    Text("Enter an exact title to re-fetch poster and summary.", style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(value = customQuery, onValueChange = { customQuery = it }, singleLine = true, label = { Text("Search query") }, modifier = Modifier.fillMaxWidth().testTag("video_wiki_match_input"))
                }
            },
            confirmButton = {
                TextButton(onClick = { val trimmed = customQuery.trim(); if (trimmed.length >= 2) { onRefreshMatch(trimmed); showChangeMatchDialog = false } }) {
                    Text("Fetch & Save", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showChangeMatchDialog = false }) { Text("Cancel") }
            }
        )
    }
}

private fun formatYouTubeSpeed(speed: Float): String = when {
    abs(speed - 1.0f) < 0.01f -> "Normal"
    speed % 1f == 0f -> "${speed.toInt()}x"
    else -> "${speed}x"
}

private fun applyQualityPreset(player: Player?, preset: VideoQualityPreset) {
    if (player == null) return
    val builder = player.trackSelectionParameters.buildUpon()
    if (preset == VideoQualityPreset.AUTO) builder.clearVideoSizeConstraints().setMaxVideoFrameRate(Int.MAX_VALUE)
    else builder.setMaxVideoSize(preset.maxWidth, preset.maxHeight).setMaxVideoFrameRate(preset.maxFrameRate)
    player.trackSelectionParameters = builder.build()
}

private fun extractPlayerTrackOptions(player: Player?, trackType: Int): List<VideoTrackOption> {
    if (player == null) return emptyList()
    val results = mutableListOf<VideoTrackOption>()
    player.currentTracks.groups.forEachIndexed { groupIdx, group ->
        if (group.type == trackType) {
            for (trackIdx in 0 until group.length) {
                if (!group.isTrackSupported(trackIdx)) continue
                val format = group.getTrackFormat(trackIdx)
                val langDisplay = format.language?.takeIf { it.isNotBlank() && it != C.LANGUAGE_UNDETERMINED }?.let { code ->
                    Locale.forLanguageTag(code).getDisplayLanguage(Locale.getDefault()).replaceFirstChar { it.uppercase() }
                }
                val baseLabel = format.label?.takeIf { it.isNotBlank() } ?: langDisplay
                    ?: if (trackType == C.TRACK_TYPE_TEXT) "Subtitle ${results.size + 1}" else "Track ${results.size + 1}"
                val channelHint = if (trackType == C.TRACK_TYPE_AUDIO && format.channelCount > 2) " (${format.channelCount}ch)" else ""
                results += VideoTrackOption("${groupIdx}_$trackIdx", "$baseLabel$channelHint", groupIdx, trackIdx, group.isTrackSelected(trackIdx))
            }
        }
    }
    return results
}

private fun applyCaptionSelection(player: Player?, option: VideoTrackOption?) {
    if (player == null) return
    val builder = player.trackSelectionParameters.buildUpon()
    if (option == null) builder.clearOverridesOfType(C.TRACK_TYPE_TEXT).setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
    else {
        val group = player.currentTracks.groups.getOrNull(option.groupIndex) ?: return
        builder.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false).setOverrideForType(TrackSelectionOverride(group.mediaTrackGroup, option.trackIndex))
    }
    player.trackSelectionParameters = builder.build()
}

private fun applyAudioTrackSelection(player: Player?, option: VideoTrackOption) {
    if (player == null) return
    val group = player.currentTracks.groups.getOrNull(option.groupIndex) ?: return
    player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
        .setTrackTypeDisabled(C.TRACK_TYPE_AUDIO, false)
        .setOverrideForType(TrackSelectionOverride(group.mediaTrackGroup, option.trackIndex))
        .build()
}

private tailrec fun Context.findVideoHostActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findVideoHostActivity()
    else -> null
}
