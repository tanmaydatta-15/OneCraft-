/*
 * OneCraft — OpenTune Now Playing Screen, Queue & Control Sheets
 * Copyright (C) 2025-2026 Tanmay Datta
 * Ported from OpenTune (justshivv/Opentune, GPL-3.0).
 * Combines 7 switchable PlayerLayouts, EchoAmbientBackdrop, WavyPlayerSlider,
 * OpenTuneWavyPlayPauseButton, 3-page HorizontalPager (Player / Lyrics / Queue),
 * Sleep Timer, Lyrics Sync Offset, Speed/Pitch Transform, and Frosted Overflow Menu.
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.tanmaydatta.onecraft.ui.player

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.media.AudioManager
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.CheckBoxOutlineBlank
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SpeakerGroup
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Transform
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VolumeDown
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.view.WindowCompat
import coil.compose.AsyncImage
import com.tanmaydatta.onecraft.R
import com.tanmaydatta.onecraft.data.local.PlayerLayoutPref
import com.tanmaydatta.onecraft.data.model.MediaTrack
import com.tanmaydatta.onecraft.metadata.LyricsProvider
import com.tanmaydatta.onecraft.metadata.LyricsUiState
import com.tanmaydatta.onecraft.playback.PlaybackUiState
import com.tanmaydatta.onecraft.ui.component.OneCraftSwitch
import com.tanmaydatta.onecraft.ui.component.OneCraftThickSlider
import com.tanmaydatta.onecraft.ui.component.OpenTuneModalSheet
import com.tanmaydatta.onecraft.ui.component.TrackArtwork
import com.tanmaydatta.onecraft.ui.component.cleanArtistLabel
import com.tanmaydatta.onecraft.ui.component.formatBytes
import com.tanmaydatta.onecraft.ui.component.formatDuration
import com.tanmaydatta.onecraft.ui.component.formatTrackQualityBadge
import com.tanmaydatta.onecraft.ui.component.rememberSizedImageRequest
import com.tanmaydatta.onecraft.ui.component.safeDrawableResId
import com.tanmaydatta.onecraft.ui.theme.ArtworkPaletteColors
import com.tanmaydatta.onecraft.ui.theme.GlassFeel
import com.tanmaydatta.onecraft.ui.theme.LocalDisableBlendEffects
import com.tanmaydatta.onecraft.ui.theme.LocalOneCraftHaptics
import com.tanmaydatta.onecraft.ui.theme.LocalReduceDynamicBlur
import com.tanmaydatta.onecraft.ui.theme.TabularMonoTextStyle
import com.tanmaydatta.onecraft.ui.theme.isLightScheme
import com.tanmaydatta.onecraft.ui.theme.rememberArtworkPalette
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun OpenTuneNowPlayingPlayer(
    playbackState: PlaybackUiState,
    lyricsState: LyricsUiState,
    playerLayout: PlayerLayoutPref = PlayerLayoutPref.ARTWORK,
    isFullBleedMode: Boolean = false,
    playerBlurBackground: Boolean = true,
    showQualityBadge: Boolean = true,
    showSongDnaBadge: Boolean = true,
    wordByWordLyrics: Boolean = true,
    blurUnfocusedLyrics: Boolean = true,
    showTotalDuration: Boolean = false,
    autoPlaySimilar: Boolean = true,
    sleepTimerRemainingMs: Long = 0L,
    sleepTimerEndOfTrack: Boolean = false,
    onCollapse: () -> Unit,
    onSelectPlayerLayout: (PlayerLayoutPref) -> Unit = {},
    onOpenVideoTheater: () -> Unit = {},
    onToggleFullBleed: () -> Unit = {},
    onTogglePlayPause: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrevious: () -> Unit,
    onToggleLike: (MediaTrack) -> Unit,
    onDownloadTrack: (MediaTrack) -> Unit,
    onSetSpeed: (Float) -> Unit,
    onSetPitch: (Float) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onConvertOrExtract: (MediaTrack) -> Unit,
    onAddToPlaylist: (MediaTrack) -> Unit,
    onSelectQueueTrack: (MediaTrack) -> Unit,
    onMoveQueueItem: (Int, Int) -> Unit,
    onRemoveQueueItems: (Set<Int>) -> Unit = {},
    onClearQueue: () -> Unit = {},
    onToggleAutoPlaySimilar: (Boolean) -> Unit = {},
    onSetSleepTimerMinutes: (Int) -> Unit = {},
    onSetSleepTimerEndOfTrack: () -> Unit = {},
    onCancelSleepTimer: () -> Unit = {},
    onBuildDiagnosticLog: () -> String = { "" },
    onLoadLyrics: (MediaTrack) -> Unit,
    onSelectLyricsProvider: (LyricsProvider, MediaTrack) -> Unit,
    onSearchLyricsManually: (MediaTrack, String, String, LyricsProvider) -> Unit,
    onAdjustLyricsOffset: (Long) -> Unit,
    onResetLyricsOffset: () -> Unit,
    onOpenEqualizer: () -> Unit = {},
    onOpenSongInfo: (MediaTrack) -> Unit = {},
    onOpenSettings: () -> Unit = {}
) {
    val track = playbackState.currentTrack ?: return
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val view = LocalView.current
    val haptics = LocalOneCraftHaptics.current

    val pagerState = rememberPagerState(initialPage = 0, pageCount = { 3 })
    var showOverflowMenu by remember { mutableStateOf(false) }
    var showTransformSheet by remember { mutableStateOf(false) }
    var showSleepTimerSheet by remember { mutableStateOf(false) }
    var showLyricsOffsetSheet by remember { mutableStateOf(false) }
    var showLayoutPicker by remember { mutableStateOf(false) }

    val audioManager = remember(context) {
        context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    }
    val maxVol = remember(audioManager) {
        runCatching { audioManager?.getStreamMaxVolume(AudioManager.STREAM_MUSIC) }
            .getOrNull()?.coerceAtLeast(1) ?: 15
    }
    var volumeFraction by remember {
        val current = runCatching { audioManager?.getStreamVolume(AudioManager.STREAM_MUSIC) }
            .getOrNull() ?: (maxVol / 2)
        mutableFloatStateOf((current.toFloat() / maxVol.toFloat()).coerceIn(0f, 1f))
    }

    val palette = rememberArtworkPalette(
        artworkUri = track.artworkUriString,
        artworkResId = track.artworkResId
    )

    LaunchedEffect(track.id) {
        onLoadLyrics(track)
    }

    BackHandler {
        if (pagerState.currentPage != 0) {
            scope.launch { pagerState.animateScrollToPage(0) }
        } else {
            onCollapse()
        }
    }

    DisposableEffect(view) {
        val window = view.context.findActivity()?.window
        val controller = runCatching {
            window?.let { WindowCompat.getInsetsController(it, view) }
        }.getOrNull()
        val prevLight = runCatching { controller?.isAppearanceLightStatusBars }.getOrNull()
        runCatching { controller?.isAppearanceLightStatusBars = false }
        onDispose {
            if (prevLight != null) {
                runCatching { controller?.isAppearanceLightStatusBars = prevLight }
            }
        }
    }

    val reduceDynamicBlur = LocalReduceDynamicBlur.current
    val disableBlendEffects = LocalDisableBlendEffects.current
    val canApplyBackdropBlur = playerBlurBackground && !reduceDynamicBlur && !disableBlendEffects && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0A0A0D))
            .testTag("now_playing_screen")
    ) {
        // Blurred artwork layer behind EchoMotion
        if (playerBlurBackground && !reduceDynamicBlur && !disableBlendEffects) {
            val fallbackRes = safeDrawableResId(track.artworkResId) ?: R.drawable.bg_cover_midnight
            val blurModifier = if (canApplyBackdropBlur) {
                Modifier
                    .fillMaxSize()
                    .blur(26.dp)
                    .graphicsLayer { alpha = 0.36f }
            } else {
                Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = 0.18f }
            }
            if (!track.artworkUriString.isNullOrBlank()) {
                AsyncImage(
                    model = rememberSizedImageRequest(track.artworkUriString, targetSizeDp = 160.dp),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    error = painterResource(id = fallbackRes),
                    modifier = blurModifier
                )
            } else {
                Image(
                    painter = painterResource(id = fallbackRes),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = blurModifier
                )
            }
        }

        // OpenTune EchoAmbientBackdrop drift orbs
        EchoAmbientBackdrop(
            vibrant = palette.vibrant,
            dominant = palette.dominant,
            deepBackdrop = Color(0xFF0A0A0E),
            isPlaying = playbackState.isPlaying,
            modifier = Modifier.graphicsLayer { alpha = 0.72f }
        )

        // Full-bleed edge-to-edge cover wash when enabled on Artwork layout
        if (isFullBleedMode && pagerState.currentPage == 0 && playerLayout == PlayerLayoutPref.ARTWORK) {
            val fallbackRes = safeDrawableResId(track.artworkResId) ?: R.drawable.bg_cover_midnight
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.55f)
                    .align(Alignment.TopCenter)
                    .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                    .drawWithContent {
                        drawContent()
                        drawRect(
                            brush = Brush.verticalGradient(
                                0.0f to Color.Black,
                                0.68f to Color.Black,
                                0.88f to Color.Black.copy(alpha = 0.38f),
                                1.0f to Color.Transparent
                            ),
                            blendMode = BlendMode.DstIn
                        )
                    }
            ) {
                if (!track.artworkUriString.isNullOrBlank()) {
                    AsyncImage(
                        model = rememberSizedImageRequest(track.artworkUriString, targetSizeDp = 360.dp),
                        contentDescription = track.title,
                        contentScale = ContentScale.Crop,
                        error = painterResource(id = fallbackRes),
                        placeholder = painterResource(id = fallbackRes),
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Image(
                        painter = painterResource(id = fallbackRes),
                        contentDescription = track.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // Top bar: drag pill to collapse + layout switcher pill + Song DNA badge
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.14f),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .clickable {
                            haptics.play(GlassFeel.Tick)
                            showLayoutPicker = true
                        }
                        .testTag("now_playing_layout_btn")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DashboardCustomize,
                            contentDescription = "Switch player layout",
                            tint = Color.White,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = playerLayout.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            maxLines = 1
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .clickable(onClick = onCollapse)
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                        .testTag("now_playing_collapse_btn"),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .width(38.dp)
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.42f))
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.14f),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .clickable {
                            haptics.play(GlassFeel.Tick)
                            onOpenEqualizer()
                        }
                        .testTag("now_playing_eq_btn")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.GraphicEq,
                            contentDescription = "Equalizer & DSP",
                            tint = palette.vibrant,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "DSP",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }

            // Compact header on Lyrics & Queue pages
            AnimatedContent(
                targetState = pagerState.currentPage != 0,
                label = "np_compact_header"
            ) { showCompactHeader ->
                if (showCompactHeader) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TrackArtwork(
                            track = track,
                            shape = RoundedCornerShape(10.dp),
                            sizeDp = 44.dp,
                            modifier = Modifier
                                .size(44.dp)
                                .clickable { scope.launch { pagerState.animateScrollToPage(0) } }
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { scope.launch { pagerState.animateScrollToPage(0) } }
                        ) {
                            Text(
                                text = track.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = cleanArtistLabel(track),
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.72f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        CircularTranslucentAction(
                            icon = if (track.isLiked) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                            contentDescription = stringResource(R.string.action_like),
                            iconTint = if (track.isLiked) Color(0xFF30D158) else Color.White,
                            onClick = {
                                haptics.play(GlassFeel.Tap)
                                onToggleLike(track)
                            },
                            modifier = Modifier.testTag("now_playing_like_btn")
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        CircularTranslucentAction(
                            icon = Icons.Rounded.MoreHoriz,
                            contentDescription = "More options",
                            iconTint = Color.White,
                            onClick = {
                                haptics.play(GlassFeel.Tick)
                                showOverflowMenu = true
                            },
                            modifier = Modifier.testTag("now_playing_more_btn")
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.height(2.dp))
                }
            }

            // Inline 2-line synced lyric snippet for Page 0
            val inlineLyricLines = remember(lyricsState.activeResult, playbackState.positionMs, lyricsState.syncOffsetMs) {
                val res = lyricsState.activeResult
                when {
                    res != null && res.isSynced && res.lines.isNotEmpty() -> {
                        val eff = (playbackState.positionMs + lyricsState.syncOffsetMs).coerceAtLeast(0L)
                        var idx = 0
                        for (i in res.lines.indices) {
                            if (res.lines[i].timeMs <= eff) idx = i else break
                        }
                        listOfNotNull(
                            res.lines.getOrNull(idx)?.text?.takeIf { it.isNotBlank() },
                            res.lines.getOrNull(idx + 1)?.text?.takeIf { it.isNotBlank() }
                        )
                    }
                    res != null && res.plainText.isNotBlank() -> {
                        res.plainText.lineSequence().map { it.trim() }.filter { it.isNotBlank() }.take(2).toList()
                    }
                    else -> emptyList()
                }
            }

            // Main HorizontalPager: 0 = Stage, 1 = OpenTuneLyricsView, 2 = Queue
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) { page ->
                when (page) {
                    0 -> OpenTuneStagePage(
                        track = track,
                        playerLayout = playerLayout,
                        isPlaying = playbackState.isPlaying,
                        isFullBleedMode = isFullBleedMode,
                        showQualityBadge = showQualityBadge,
                        palette = palette,
                        inlineLyricLines = inlineLyricLines,
                        isLoadingLyrics = lyricsState.isLoading,
                        onOpenVideoTheater = onOpenVideoTheater,
                        onOpenLyrics = {
                            haptics.play(GlassFeel.Tick)
                            scope.launch { pagerState.animateScrollToPage(1) }
                        },
                        onShowOverflowMenu = {
                            haptics.play(GlassFeel.Tick)
                            showOverflowMenu = true
                        },
                        onToggleLike = {
                            haptics.play(GlassFeel.Tap)
                            onToggleLike(track)
                        },
                        onOpenSongInfo = { onOpenSongInfo(track) }
                    )

                    1 -> OpenTuneLyricsView(
                        track = track,
                        lyricsState = lyricsState,
                        positionMs = playbackState.positionMs,
                        blurUnfocusedLyrics = blurUnfocusedLyrics,
                        wordByWordLyrics = wordByWordLyrics,
                        accentColor = palette.vibrant,
                        deepColor = palette.deepBackdrop,
                        onSeekTo = onSeekTo,
                        onSelectProvider = onSelectLyricsProvider,
                        onSearchManually = onSearchLyricsManually,
                        onAdjustOffset = onAdjustLyricsOffset,
                        onResetOffset = onResetLyricsOffset
                    )

                    else -> OpenTuneQueuePage(
                        playbackState = playbackState,
                        accentColor = palette.vibrant,
                        autoPlaySimilar = autoPlaySimilar,
                        onToggleAutoPlaySimilar = onToggleAutoPlaySimilar,
                        onSelectQueueTrack = onSelectQueueTrack,
                        onMoveQueueItem = onMoveQueueItem,
                        onRemoveQueueItems = onRemoveQueueItems,
                        onClearQueue = onClearQueue
                    )
                }
            }

            // Bottom Dock: WavyPlayerSlider + Morphing Play/Pause Transport + Volume + Output/Lyrics/Queue
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .padding(top = 4.dp, bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val safeDuration = playbackState.durationMs.takeIf { it > 0L } ?: track.durationMs
                WavyPlayerSlider(
                    positionMs = playbackState.positionMs,
                    durationMs = safeDuration,
                    isPlaying = playbackState.isPlaying,
                    onSeekTo = { target ->
                        haptics.play(GlassFeel.Tick)
                        onSeekTo(target)
                    },
                    activeColor = palette.vibrant,
                    inactiveColor = Color.White.copy(alpha = 0.24f),
                    modifier = Modifier.testTag("now_playing_progress_slider")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = formatDuration(playbackState.positionMs),
                        style = TabularMonoTextStyle.copy(fontSize = 11.sp),
                        color = Color.White.copy(alpha = 0.68f)
                    )
                    val remaining = (safeDuration - playbackState.positionMs).coerceAtLeast(0L)
                    Text(
                        text = if (showTotalDuration) formatDuration(safeDuration) else "-${formatDuration(remaining)}",
                        style = TabularMonoTextStyle.copy(fontSize = 11.sp),
                        color = Color.White.copy(alpha = 0.68f)
                    )
                }

                // Transport Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OpenTuneShuffleButton(
                        enabled = playbackState.shuffleEnabled,
                        onClick = onToggleShuffle,
                        activeColor = palette.vibrant,
                        inactiveColor = Color.White.copy(alpha = 0.48f),
                        modifier = Modifier.testTag("now_playing_shuffle_btn")
                    )

                    OpenTuneTransportSkipButton(
                        isNext = false,
                        onClick = onSkipPrevious,
                        tint = Color.White,
                        modifier = Modifier.testTag("now_playing_prev_btn")
                    )

                    OpenTuneWavyPlayPauseButton(
                        isPlaying = playbackState.isPlaying,
                        onClick = onTogglePlayPause,
                        containerColor = palette.vibrant,
                        contentColor = palette.onAccent,
                        sizeDp = 68.dp,
                        iconSizeDp = 34.dp,
                        testTag = "now_playing_play_pause_btn"
                    )

                    OpenTuneTransportSkipButton(
                        isNext = true,
                        onClick = onSkipNext,
                        tint = Color.White,
                        modifier = Modifier.testTag("now_playing_next_btn")
                    )

                    OpenTuneRepeatButton(
                        repeatMode = playbackState.repeatMode,
                        onClick = onCycleRepeat,
                        activeColor = palette.vibrant,
                        inactiveColor = Color.White.copy(alpha = 0.48f),
                        modifier = Modifier.testTag("now_playing_repeat_btn")
                    )
                }

                // Real AudioManager Volume Slider
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.VolumeDown,
                        contentDescription = "Volume down",
                        tint = Color.White.copy(alpha = 0.65f),
                        modifier = Modifier.size(18.dp)
                    )
                    WhiteSlimVolumeTrack(
                        fraction = volumeFraction,
                        onFractionChange = { next ->
                            volumeFraction = next.coerceIn(0f, 1f)
                            val targetStep = (volumeFraction * maxVol).roundToInt().coerceIn(0, maxVol)
                            runCatching {
                                audioManager?.setStreamVolume(AudioManager.STREAM_MUSIC, targetStep, 0)
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(24.dp)
                            .testTag("now_playing_volume_slider")
                    )
                    Icon(
                        imageVector = Icons.Rounded.VolumeUp,
                        contentDescription = "Volume up",
                        tint = Color.White.copy(alpha = 0.65f),
                        modifier = Modifier.size(18.dp)
                    )
                }

                // Bottom Action Row: Lyrics | Output | Queue
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val lyricsActive = pagerState.currentPage == 1
                    Surface(
                        shape = CircleShape,
                        color = if (lyricsActive) Color.White else Color.Transparent,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable {
                                haptics.play(GlassFeel.Tick)
                                scope.launch { pagerState.animateScrollToPage(if (lyricsActive) 0 else 1) }
                            }
                            .testTag("np_pill_lyrics")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Lyrics,
                                contentDescription = "Lyrics",
                                tint = if (lyricsActive) Color.Black else Color.White.copy(alpha = 0.80f),
                                modifier = Modifier.size(21.dp)
                            )
                        }
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                haptics.play(GlassFeel.Tick)
                                val launched = launchSystemMediaOutputSwitcher(context)
                                if (!launched) showTransformSheet = true
                            }
                            .padding(horizontal = 14.dp, vertical = 6.dp)
                            .testTag("np_pill_output_switcher")
                    ) {
                        Icon(
                            imageVector = if (showSongDnaBadge) Icons.Rounded.SpeakerGroup else Icons.Rounded.Tune,
                            contentDescription = "Switch audio output device",
                            tint = Color.White.copy(alpha = 0.85f),
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "This phone",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = Color.White.copy(alpha = 0.68f)
                        )
                    }

                    val queueActive = pagerState.currentPage == 2
                    Surface(
                        shape = CircleShape,
                        color = if (queueActive) Color.White else Color.Transparent,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable {
                                haptics.play(GlassFeel.Tick)
                                scope.launch { pagerState.animateScrollToPage(if (queueActive) 0 else 2) }
                            }
                            .testTag("np_pill_queue")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
                                contentDescription = "Queue",
                                tint = if (queueActive) Color.Black else Color.White.copy(alpha = 0.80f),
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    if (showLayoutPicker) {
        PlayerLayoutPickerSheet(
            currentLayout = playerLayout,
            onSelectLayout = onSelectPlayerLayout,
            onDismiss = { showLayoutPicker = false }
        )
    }

    if (showOverflowMenu) {
        NowPlayingOverflowSheet(
            track = track,
            isFullBleedMode = isFullBleedMode,
            sleepTimerRemainingMs = sleepTimerRemainingMs,
            sleepTimerEndOfTrack = sleepTimerEndOfTrack,
            lyricsSyncOffsetMs = lyricsState.syncOffsetMs,
            onDismiss = { showOverflowMenu = false },
            onToggleLike = { onToggleLike(track) },
            onOpenSleepTimer = { showSleepTimerSheet = true },
            onOpenLyricsOffset = { showLyricsOffsetSheet = true },
            onOpenLayoutPicker = { showLayoutPicker = true },
            onCopyLog = {
                val logText = onBuildDiagnosticLog()
                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                clipboard?.setPrimaryClip(ClipData.newPlainText("OneCraft Diagnostic Log", logText))
                Toast.makeText(context, "Diagnostic log copied to clipboard", Toast.LENGTH_SHORT).show()
            },
            onAddToPlaylist = { onAddToPlaylist(track) },
            onOpenSongInfo = { onOpenSongInfo(track) },
            onOpenEqualizer = onOpenEqualizer,
            onOpenTransform = { showTransformSheet = true },
            onConvertOrExtract = { onConvertOrExtract(track) },
            onDownloadTrack = { onDownloadTrack(track) },
            onToggleFullBleed = onToggleFullBleed,
            onOpenSettings = onOpenSettings
        )
    }

    if (showSleepTimerSheet) {
        SleepTimerBottomSheet(
            remainingMs = sleepTimerRemainingMs,
            endOfTrack = sleepTimerEndOfTrack,
            onSelectMinutes = onSetSleepTimerMinutes,
            onSelectEndOfTrack = onSetSleepTimerEndOfTrack,
            onCancelTimer = onCancelSleepTimer,
            onDismiss = { showSleepTimerSheet = false }
        )
    }

    if (showLyricsOffsetSheet) {
        LyricsOffsetBottomSheet(
            syncOffsetMs = lyricsState.syncOffsetMs,
            onAdjustOffset = onAdjustLyricsOffset,
            onResetOffset = onResetLyricsOffset,
            onDismiss = { showLyricsOffsetSheet = false }
        )
    }

    if (showTransformSheet) {
        AudioTransformAndInfoSheet(
            track = track,
            playbackSpeed = playbackState.playbackSpeed,
            playbackPitch = playbackState.playbackPitch,
            onSetSpeed = onSetSpeed,
            onSetPitch = onSetPitch,
            onOpenEqualizer = onOpenEqualizer,
            onOpenFullSongInfo = { onOpenSongInfo(track) },
            onConvertAudio = { onConvertOrExtract(track) },
            onDismiss = { showTransformSheet = false }
        )
    }
}

@Composable
private fun OpenTuneStagePage(
    track: MediaTrack,
    playerLayout: PlayerLayoutPref,
    isPlaying: Boolean,
    isFullBleedMode: Boolean,
    showQualityBadge: Boolean,
    palette: ArtworkPaletteColors,
    inlineLyricLines: List<String>,
    isLoadingLyrics: Boolean,
    onOpenVideoTheater: () -> Unit,
    onOpenLyrics: () -> Unit,
    onShowOverflowMenu: () -> Unit,
    onToggleLike: () -> Unit,
    onOpenSongInfo: () -> Unit
) {
    val showBackdropCover = isFullBleedMode && playerLayout == PlayerLayoutPref.ARTWORK
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = if (showBackdropCover) Arrangement.Bottom else Arrangement.SpaceEvenly
    ) {
        if (showBackdropCover) {
            Spacer(modifier = Modifier.weight(1f))
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false),
                contentAlignment = Alignment.Center
            ) {
                PlayerArtworkStage(
                    track = track,
                    layout = playerLayout,
                    isPlaying = isPlaying,
                    isFullBleedMode = isFullBleedMode,
                    palette = palette,
                    onOpenVideoTheater = onOpenVideoTheater
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp, bottom = 4.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (showQualityBadge) {
                Text(
                    text = formatTrackQualityBadge(track),
                    style = TabularMonoTextStyle.copy(fontSize = 11.sp),
                    fontWeight = FontWeight.Medium,
                    color = Color.White.copy(alpha = 0.68f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(onClick = onOpenSongInfo)
                        .testTag("now_playing_spec_line")
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track.title,
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontSize = 22.sp,
                            letterSpacing = (-0.4).sp
                        ),
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = cleanArtistLabel(track),
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White.copy(alpha = 0.72f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                CircularTranslucentAction(
                    icon = if (track.isLiked) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                    contentDescription = stringResource(R.string.action_like),
                    iconTint = if (track.isLiked) Color(0xFF30D158) else Color.White,
                    onClick = onToggleLike,
                    modifier = Modifier.testTag("now_playing_like_btn")
                )
                Spacer(modifier = Modifier.width(8.dp))
                CircularTranslucentAction(
                    icon = Icons.Rounded.MoreHoriz,
                    contentDescription = "More options",
                    iconTint = Color.White,
                    onClick = onShowOverflowMenu,
                    modifier = Modifier.testTag("now_playing_more_btn")
                )
            }

            if (inlineLyricLines.isNotEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(onClick = onOpenLyrics)
                        .padding(vertical = 4.dp)
                        .testTag("now_playing_inline_lyrics_card"),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = inlineLyricLines.first(),
                        style = MaterialTheme.typography.titleSmall.copy(fontSize = 15.sp),
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    inlineLyricLines.getOrNull(1)?.let { nextLine ->
                        Text(
                            text = nextLine,
                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
                            color = Color.White.copy(alpha = 0.56f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            } else {
                Surface(
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.12f),
                    border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.16f)),
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(onClick = onOpenLyrics)
                        .testTag("now_playing_inline_lyrics_card")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MusicNote,
                            contentDescription = null,
                            tint = palette.vibrant,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = if (isLoadingLyrics) "Lining up the lyrics" else "Lyrics",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White.copy(alpha = 0.90f),
                            maxLines = 1
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = "Expand lyrics",
                            tint = Color.White.copy(alpha = 0.65f),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun OpenTuneQueuePage(
    playbackState: PlaybackUiState,
    accentColor: Color,
    autoPlaySimilar: Boolean = true,
    onToggleAutoPlaySimilar: (Boolean) -> Unit = {},
    onSelectQueueTrack: (MediaTrack) -> Unit,
    onMoveQueueItem: (Int, Int) -> Unit,
    onRemoveQueueItems: (Set<Int>) -> Unit = {},
    onClearQueue: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val queue = playbackState.queue
    var selectionMode by remember { mutableStateOf(false) }
    var selectedIndices by remember(queue.size) { mutableStateOf(setOf<Int>()) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 18.dp)
            .testTag("now_playing_queue_page")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Playing Queue",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Text(
                    text = "${queue.size} tracks",
                    style = TabularMonoTextStyle.copy(fontSize = 11.sp),
                    color = Color.White.copy(alpha = 0.64f)
                )
            }
            if (queue.size > 1) {
                Surface(
                    shape = CircleShape,
                    color = if (selectionMode) Color.White else Color.White.copy(alpha = 0.14f),
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable {
                            selectionMode = !selectionMode
                            if (!selectionMode) selectedIndices = emptySet()
                        }
                        .testTag("queue_select_btn")
                ) {
                    Text(
                        text = if (selectionMode) "Done" else "Select",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (selectionMode) Color.Black else Color.White,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.14f),
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable {
                            selectionMode = false
                            selectedIndices = emptySet()
                            onClearQueue()
                        }
                        .testTag("queue_clear_btn")
                ) {
                    Text(
                        text = "Clear",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }

        if (selectionMode && selectedIndices.isNotEmpty()) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color(0xFFFF453A).copy(alpha = 0.22f),
                border = BorderStroke(1.dp, Color(0xFFFF453A).copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable {
                        onRemoveQueueItems(selectedIndices)
                        selectedIndices = emptySet()
                        selectionMode = false
                    }
                    .testTag("queue_remove_selected_btn")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Remove ${selectedIndices.size} selected",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            itemsIndexed(items = queue, key = { idx, item -> "q_${idx}_${item.id}" }) { idx, item ->
                val isCurrent = idx == playbackState.currentIndex || item.id == playbackState.currentTrack?.id
                val isSelected = idx in selectedIndices
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = when {
                        isSelected -> accentColor.copy(alpha = 0.28f)
                        isCurrent -> Color.White.copy(alpha = 0.20f)
                        else -> Color.White.copy(alpha = 0.08f)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable {
                            if (selectionMode) {
                                selectedIndices = if (isSelected) selectedIndices - idx else selectedIndices + idx
                            } else {
                                onSelectQueueTrack(item)
                            }
                        }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (selectionMode) {
                            Icon(
                                imageVector = if (isSelected) Icons.Rounded.CheckBox else Icons.Rounded.CheckBoxOutlineBlank,
                                contentDescription = if (isSelected) "Selected" else "Not selected",
                                tint = if (isSelected) accentColor else Color.White.copy(alpha = 0.65f),
                                modifier = Modifier.padding(end = 8.dp).size(22.dp)
                            )
                        }
                        Box(contentAlignment = Alignment.Center) {
                            TrackArtwork(
                                track = item,
                                shape = RoundedCornerShape(10.dp),
                                sizeDp = 44.dp,
                                modifier = Modifier.size(44.dp)
                            )
                            if (isCurrent) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color.Black.copy(alpha = 0.45f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.GraphicEq, contentDescription = "Playing", tint = Color.White, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isCurrent) Color.White else Color.White.copy(alpha = 0.90f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${cleanArtistLabel(item)} • ${formatDuration(item.durationMs)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.65f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (!selectionMode) {
                            IconButton(
                                onClick = { onMoveQueueItem(idx, idx - 1) },
                                enabled = idx > 0,
                                modifier = Modifier.alpha(if (idx > 0) 1f else 0.25f)
                            ) {
                                Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move up", tint = Color.White, modifier = Modifier.size(18.dp))
                            }
                            IconButton(
                                onClick = { onMoveQueueItem(idx, idx + 1) },
                                enabled = idx < queue.lastIndex,
                                modifier = Modifier.alpha(if (idx < queue.lastIndex) 1f else 0.25f)
                            ) {
                                Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move down", tint = Color.White, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }

            item(key = "queue_autoplay_footer") {
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color.White.copy(alpha = 0.10f),
                    border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.14f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("AutoPlay", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = Color.White)
                            Text("Similar local music will keep playing", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.66f))
                        }
                        OneCraftSwitch(
                            checked = autoPlaySimilar,
                            onCheckedChange = onToggleAutoPlaySimilar,
                            modifier = Modifier.testTag("queue_autoplay_switch")
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CircularTranslucentAction(
    icon: ImageVector,
    contentDescription: String,
    iconTint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = CircleShape,
        color = Color.White.copy(alpha = 0.16f),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(48.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = iconTint,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun WhiteSlimVolumeTrack(
    fraction: Float,
    onFractionChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val clamped = fraction.coerceIn(0f, 1f)
    Box(
        modifier = modifier
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val next = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                    onFractionChange(next)
                }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    val next = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                    onFractionChange(next)
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(5.dp)
        ) {
            val radius = size.height / 2f
            drawRoundRect(color = Color.White.copy(alpha = 0.24f), cornerRadius = CornerRadius(radius, radius))
            val fillWidth = (size.width * clamped).coerceAtLeast(size.height)
            drawRoundRect(
                color = Color.White,
                topLeft = Offset.Zero,
                size = Size(fillWidth.coerceAtMost(size.width), size.height),
                cornerRadius = CornerRadius(radius, radius)
            )
        }
    }
}

@Composable
private fun NowPlayingOverflowSheet(
    track: MediaTrack,
    isFullBleedMode: Boolean,
    sleepTimerRemainingMs: Long,
    sleepTimerEndOfTrack: Boolean,
    lyricsSyncOffsetMs: Long,
    onDismiss: () -> Unit,
    onToggleLike: () -> Unit,
    onOpenSleepTimer: () -> Unit,
    onOpenLyricsOffset: () -> Unit,
    onOpenLayoutPicker: () -> Unit,
    onCopyLog: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onOpenSongInfo: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onOpenTransform: () -> Unit,
    onConvertOrExtract: () -> Unit,
    onDownloadTrack: () -> Unit,
    onToggleFullBleed: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val isLight = MaterialTheme.colorScheme.isLightScheme()
    val glassText = if (isLight) Color(0xFF0E0E10) else Color(0xFFF5F5F7)
    val glassDivider = glassText.copy(alpha = if (isLight) 0.10f else 0.12f)
    val haptics = LocalOneCraftHaptics.current

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = if (isLight) 0.28f else 0.56f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
                .padding(horizontal = 24.dp, vertical = 56.dp),
            contentAlignment = Alignment.CenterEnd
        ) {
            Box(
                modifier = Modifier
                    .widthIn(min = 250.dp, max = 300.dp)
                    .shadow(24.dp, RoundedCornerShape(24.dp))
                    .clip(RoundedCornerShape(24.dp))
                    .background(
                        color = if (isLight) Color(0xFFF8F8FA).copy(alpha = 0.96f) else Color(0xFF161619).copy(alpha = 0.96f),
                        shape = RoundedCornerShape(24.dp)
                    )
                    .border(
                        width = 0.8.dp,
                        color = if (isLight) Color.Black.copy(alpha = 0.10f) else Color.White.copy(alpha = 0.18f),
                        shape = RoundedCornerShape(24.dp)
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
                    .testTag("now_playing_frosted_menu")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                haptics.play(GlassFeel.Tap)
                                onToggleLike()
                                onDismiss()
                            }
                            .padding(vertical = 16.dp)
                            .testTag("overflow_sheet_like_pill"),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = if (track.isLiked) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                            contentDescription = null,
                            tint = if (track.isLiked) Color(0xFF30D158) else glassText,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = if (track.isLiked) "Liked" else "Like",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = glassText
                        )
                    }

                    HorizontalDivider(thickness = 0.5.dp, color = glassDivider)

                    val sleepBadge = when {
                        sleepTimerEndOfTrack -> "End"
                        sleepTimerRemainingMs > 0L -> formatDuration(sleepTimerRemainingMs)
                        else -> null
                    }
                    val offsetBadge = if (lyricsSyncOffsetMs != 0L) {
                        String.format(Locale.US, "%+.1fs", lyricsSyncOffsetMs / 1000f)
                    } else null

                    OverflowGlassRow(Icons.Rounded.DashboardCustomize, "Player Layout (7 Styles)", glassText, glassDivider, onClick = { onDismiss(); onOpenLayoutPicker() })
                    OverflowGlassRow(Icons.Rounded.Tune, "Speed & Pitch", glassText, glassDivider, onClick = { onDismiss(); onOpenTransform() })
                    OverflowGlassRow(Icons.Rounded.GraphicEq, "15-Band EQ, AutoEq & Remix", glassText, glassDivider, onClick = { onDismiss(); onOpenEqualizer() })
                    OverflowGlassRow(Icons.Rounded.Transform, "Convert / Extract Audio", glassText, glassDivider, onClick = { onDismiss(); onConvertOrExtract() })
                    OverflowGlassRow(Icons.Rounded.Info, "Song Info & Edit Tags", glassText, glassDivider, onClick = { onDismiss(); onOpenSongInfo() })
                    OverflowGlassRow(Icons.Rounded.Bedtime, "Sleep timer", glassText, glassDivider, trailingBadge = sleepBadge, onClick = { onDismiss(); onOpenSleepTimer() }, testTag = "overflow_sleep_timer")
                    OverflowGlassRow(Icons.Rounded.Timer, "Lyrics offset", glassText, glassDivider, trailingBadge = offsetBadge, onClick = { onDismiss(); onOpenLyricsOffset() }, testTag = "overflow_lyrics_offset")
                    OverflowGlassRow(Icons.Rounded.ContentCopy, "Copy log", glassText, glassDivider, onClick = { onDismiss(); onCopyLog() }, testTag = "overflow_copy_log")
                    OverflowGlassRow(Icons.AutoMirrored.Rounded.PlaylistAdd, "Add to playlist", glassText, glassDivider, onClick = { onDismiss(); onAddToPlaylist() })
                    OverflowGlassRow(Icons.Rounded.Download, "Download / Save Copy", glassText, glassDivider, onClick = { onDismiss(); onDownloadTrack() })
                    OverflowGlassRow(Icons.Rounded.Fullscreen, if (isFullBleedMode) "Standard cover art" else "Full-screen cover art", glassText, glassDivider, onClick = { onDismiss(); onToggleFullBleed() })
                    OverflowGlassRow(Icons.Rounded.Settings, "Settings", glassText, glassDivider, showDivider = false, onClick = { onDismiss(); onOpenSettings() })
                }
            }
        }
    }
}

@Composable
private fun OverflowGlassRow(
    icon: ImageVector,
    label: String,
    textColor: Color,
    dividerColor: Color,
    trailingBadge: String? = null,
    showDivider: Boolean = true,
    onClick: () -> Unit,
    testTag: String? = null
) {
    val haptics = LocalOneCraftHaptics.current
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
                .clickable {
                    haptics.play(GlassFeel.Tick)
                    onClick()
                }
                .padding(horizontal = 18.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = textColor, modifier = Modifier.size(19.dp))
            Spacer(modifier = Modifier.width(13.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 15.sp),
                fontWeight = FontWeight.Medium,
                color = textColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (!trailingBadge.isNullOrBlank()) {
                Surface(shape = CircleShape, color = Color(0xFF30D158).copy(alpha = 0.18f)) {
                    Text(
                        text = trailingBadge,
                        style = TabularMonoTextStyle.copy(fontSize = 10.sp),
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF30D158),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }
        }
        if (showDivider) {
            HorizontalDivider(thickness = 0.5.dp, color = dividerColor, modifier = Modifier.padding(horizontal = 16.dp))
        }
    }
}

@Composable
private fun AudioTransformAndInfoSheet(
    track: MediaTrack,
    playbackSpeed: Float,
    playbackPitch: Float,
    onSetSpeed: (Float) -> Unit,
    onSetPitch: (Float) -> Unit,
    onOpenEqualizer: () -> Unit,
    onOpenFullSongInfo: () -> Unit,
    onConvertAudio: () -> Unit,
    onDismiss: () -> Unit
) {
    OpenTuneModalSheet(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(22.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Audio & Output",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { onSetSpeed(1.0f); onSetPitch(1.0f) }) {
                    Icon(Icons.Rounded.RestartAlt, contentDescription = "Reset speed and pitch")
                }
            }

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(track.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(formatTrackQualityBadge(track), style = TabularMonoTextStyle, fontWeight = FontWeight.Bold)
                        Text(
                            text = buildString {
                                append(formatDuration(track.durationMs))
                                if (track.sizeBytes > 0L) append(" • ").append(formatBytes(track.sizeBytes))
                            },
                            style = TabularMonoTextStyle,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Speed, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Playback Speed", style = MaterialTheme.typography.labelLarge)
                    }
                    Text(String.format(Locale.US, "%.2fx", playbackSpeed), style = TabularMonoTextStyle, fontWeight = FontWeight.Bold)
                }
                OneCraftThickSlider(
                    value = playbackSpeed,
                    onValueChange = { onSetSpeed((it * 20f).toInt() / 20f) },
                    valueRange = 0.5f..2.0f
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.GraphicEq, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Pitch Shift", style = MaterialTheme.typography.labelLarge)
                    }
                    Text(String.format(Locale.US, "%.2fx", playbackPitch), style = TabularMonoTextStyle, fontWeight = FontWeight.Bold)
                }
                OneCraftThickSlider(
                    value = playbackPitch,
                    onValueChange = { onSetPitch((it * 20f).toInt() / 20f) },
                    valueRange = 0.5f..1.5f
                )
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalButton(onClick = { onDismiss(); onOpenEqualizer() }, shape = CircleShape, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Rounded.GraphicEq, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(modifier = Modifier.width(5.dp))
                    Text("EQ", maxLines = 1)
                }
                FilledTonalButton(onClick = { onDismiss(); onConvertAudio() }, shape = CircleShape, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Rounded.AudioFile, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(modifier = Modifier.width(5.dp))
                    Text("Convert", maxLines = 1)
                }
                OutlinedButton(onClick = { onDismiss(); onOpenFullSongInfo() }, shape = CircleShape, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Rounded.Info, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(modifier = Modifier.width(5.dp))
                    Text("Tags", maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun SleepTimerBottomSheet(
    remainingMs: Long,
    endOfTrack: Boolean,
    onSelectMinutes: (Int) -> Unit,
    onSelectEndOfTrack: () -> Unit,
    onCancelTimer: () -> Unit,
    onDismiss: () -> Unit
) {
    var customMinutes by remember { mutableStateOf("") }
    OpenTuneModalSheet(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Bedtime, contentDescription = null, modifier = Modifier.size(22.dp))
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Sleep Timer", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    val statusText = when {
                        endOfTrack -> "Active: Pause at end of current track"
                        remainingMs > 0L -> "Active: ${formatDuration(remainingMs)} remaining"
                        else -> "Pause playback automatically"
                    }
                    Text(statusText, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(15, 30, 45, 60).forEach { mins ->
                    FilledTonalButton(
                        onClick = { onSelectMinutes(mins); onDismiss() },
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                        modifier = Modifier.weight(1f).testTag("sleep_timer_${mins}m")
                    ) {
                        Text("${mins}m", fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = customMinutes,
                    onValueChange = { next -> customMinutes = next.filter { it.isDigit() }.take(3) },
                    label = { Text("Custom minutes") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = {
                        val mins = customMinutes.toIntOrNull()
                        if (mins != null && mins > 0) {
                            onSelectMinutes(mins)
                            onDismiss()
                        }
                    },
                    enabled = (customMinutes.toIntOrNull() ?: 0) > 0,
                    shape = CircleShape
                ) {
                    Text("Set")
                }
            }

            OutlinedButton(
                onClick = { onSelectEndOfTrack(); onDismiss() },
                shape = CircleShape,
                modifier = Modifier.fillMaxWidth().testTag("sleep_timer_end_of_track")
            ) {
                Text("End of current track", fontWeight = FontWeight.SemiBold)
            }

            if (remainingMs > 0L || endOfTrack) {
                OutlinedButton(
                    onClick = { onCancelTimer(); onDismiss() },
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth().testTag("sleep_timer_cancel")
                ) {
                    Text("Cancel active timer", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun LyricsOffsetBottomSheet(
    syncOffsetMs: Long,
    onAdjustOffset: (Long) -> Unit,
    onResetOffset: () -> Unit,
    onDismiss: () -> Unit
) {
    val haptics = LocalOneCraftHaptics.current
    OpenTuneModalSheet(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("Lyrics Sync Offset", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(
                text = String.format(Locale.US, "%+.1f s", syncOffsetMs / 1000f),
                style = TabularMonoTextStyle.copy(fontSize = 30.sp),
                fontWeight = FontWeight.Bold
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                FilledTonalButton(
                    onClick = { haptics.play(GlassFeel.Tick); onAdjustOffset(-100L) },
                    shape = CircleShape,
                    modifier = Modifier.weight(1f).testTag("lyrics_sheet_offset_minus")
                ) {
                    Text("-0.1s", fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = { haptics.play(GlassFeel.Tap); onResetOffset() },
                    shape = CircleShape,
                    modifier = Modifier.weight(1f).testTag("lyrics_sheet_offset_reset")
                ) {
                    Text("Reset", fontWeight = FontWeight.SemiBold)
                }
                FilledTonalButton(
                    onClick = { haptics.play(GlassFeel.Tick); onAdjustOffset(100L) },
                    shape = CircleShape,
                    modifier = Modifier.weight(1f).testTag("lyrics_sheet_offset_plus")
                ) {
                    Text("+0.1s", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

private fun launchSystemMediaOutputSwitcher(context: Context): Boolean {
    val systemUiIntent = Intent("com.android.systemui.action.LAUNCH_MEDIA_OUTPUT_DIALOG").apply {
        setPackage("com.android.systemui")
        putExtra("package_name", context.packageName)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    val launchedDialog = runCatching {
        context.sendBroadcast(systemUiIntent)
        true
    }.getOrDefault(false)

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        val startedActivity = runCatching {
            val activityIntent = Intent("com.android.settings.panel.action.MEDIA_OUTPUT").apply {
                putExtra("com.android.settings.panel.extra.PACKAGE_NAME", context.packageName)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (activityIntent.resolveActivity(context.packageManager) != null) {
                context.startActivity(activityIntent)
                true
            } else {
                false
            }
        }.getOrDefault(false)
        if (startedActivity) return true
    }

    if (!launchedDialog) {
        return runCatching {
            context.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) })
            true
        }.getOrDefault(false)
    }
    return true
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
