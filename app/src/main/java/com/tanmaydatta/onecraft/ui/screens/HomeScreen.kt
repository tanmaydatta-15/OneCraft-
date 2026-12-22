/*
 * OneCraft — OpenTune Home Media Hub & Quick Picks
 * Copyright (C) 2025-2026 Tanmay Datta
 * Redesigned with OpenTune (justshivv/Opentune, GPL-3.0) Speed Dial grid,
 * Outfit typography, Liquid Glass pills, and adaptive Dark/Light/AMOLED surfaces.
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.tanmaydatta.onecraft.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyHorizontalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeveloperBoard
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SystemUpdateAlt
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import com.tanmaydatta.onecraft.R
import com.tanmaydatta.onecraft.data.local.SmartMetadataCacheEntity
import com.tanmaydatta.onecraft.data.model.MediaSource
import com.tanmaydatta.onecraft.data.model.MediaTrack
import com.tanmaydatta.onecraft.data.model.MediaType
import com.tanmaydatta.onecraft.ui.component.BoxyMusicSquareCard
import com.tanmaydatta.onecraft.ui.component.OneCraftBrandEmblem
import com.tanmaydatta.onecraft.ui.component.OneCraftGlassIconPill
import com.tanmaydatta.onecraft.ui.component.OpenTuneFilterChipRow
import com.tanmaydatta.onecraft.ui.component.SectionHeaderWithPlayAll
import com.tanmaydatta.onecraft.ui.component.TrackArtwork
import com.tanmaydatta.onecraft.ui.component.YouTubeStyleVideoCard
import com.tanmaydatta.onecraft.ui.component.cleanArtistLabel
import com.tanmaydatta.onecraft.ui.component.formatDuration
import com.tanmaydatta.onecraft.ui.component.rememberVideoFrameImageRequest
import com.tanmaydatta.onecraft.ui.theme.GlassFeel
import com.tanmaydatta.onecraft.ui.theme.LocalOneCraftHaptics
import com.tanmaydatta.onecraft.ui.theme.TabularMonoTextStyle
import com.tanmaydatta.onecraft.ui.theme.glassBorderColor
import com.tanmaydatta.onecraft.ui.theme.glassPressScale
import com.tanmaydatta.onecraft.ui.theme.oneCraftGlassSurface
import java.util.Calendar

private data class HomeMoodCardSpec(
    val id: String,
    val title: String,
    val subtitle: String,
    val startColor: Color,
    val endColor: Color,
    val accentStroke: Color
)

private val homeMoodCards = listOf(
    HomeMoodCardSpec(
        id = "energy",
        title = "Energy",
        subtitle = "High-voltage tracks to keep you moving.",
        startColor = Color(0xFF10B981),
        endColor = Color(0xFF065F46),
        accentStroke = Color(0xFFA7F3D0)
    ),
    HomeMoodCardSpec(
        id = "focus",
        title = "Focus",
        subtitle = "Crisp local audio for deep flow.",
        startColor = Color(0xFF4F46E5),
        endColor = Color(0xFF1E1B4B),
        accentStroke = Color(0xFFC7D2FE)
    ),
    HomeMoodCardSpec(
        id = "chill",
        title = "Late Night",
        subtitle = "Warm grooves from your personal vault.",
        startColor = Color(0xFF8B5CF6),
        endColor = Color(0xFF3B0764),
        accentStroke = Color(0xFFDDD6FE)
    )
)

@Composable
fun HomeScreen(
    tracks: List<MediaTrack>,
    currentTrackId: String?,
    activeDownloadsCount: Int = 0,
    hasAvailableUpdate: Boolean = false,
    onOpenDownloadsQueue: () -> Unit = {},
    onOpenAutoUpdate: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    onLogoClick: () -> Unit = {},
    onOpenDownloader: () -> Unit = {},
    onRescanMedia: () -> Unit = {},
    onOpenCodecDiagnostics: () -> Unit = {},
    onPlayTrack: (MediaTrack, List<MediaTrack>) -> Unit,
    onPlayNext: (MediaTrack) -> Unit,
    onAddToPlaylist: (MediaTrack) -> Unit,
    onToggleLike: (MediaTrack) -> Unit,
    onConvertOrExtract: (MediaTrack) -> Unit,
    onShareTrack: (MediaTrack) -> Unit = {},
    onDeleteTrack: (MediaTrack) -> Unit = {},
    onShowSongInfo: (MediaTrack) -> Unit = {},
    smartMetadataMap: Map<String, SmartMetadataCacheEntity> = emptyMap(),
    onFetchEmbedPoster: (MediaTrack) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val filterOptions = remember { listOf("All", "Videos", "Music", "Downloaded", "Shorts / Vertical", "4K / AV1") }
    var selectedFilter by remember { mutableStateOf("All") }

    val filteredTracks = remember(tracks, selectedFilter) {
        when (selectedFilter) {
            "Videos" -> tracks.filter { it.mediaType == MediaType.VIDEO }
            "Music" -> tracks.filter { it.mediaType == MediaType.AUDIO }
            "Downloaded" -> tracks.filter { it.source == MediaSource.DOWNLOADED || it.source == MediaSource.EXPORTED }
            "Shorts / Vertical" -> tracks.filter {
                it.mediaType == MediaType.VIDEO && (it.durationMs in 1L..95_000L || it.title.contains("short", true))
            }.ifEmpty { tracks.filter { it.mediaType == MediaType.VIDEO }.take(4) }
            "4K / AV1" -> tracks.filter {
                val hint = "${it.title} ${it.mimeType} ${it.formatBadges.joinToString(" ")}".lowercase()
                "4k" in hint || "2160" in hint || "av1" in hint || "hevc" in hint || "mkv" in hint
            }
            else -> tracks
        }
    }

    val audioTracks = remember(filteredTracks) {
        filteredTracks.filter { it.mediaType == MediaType.AUDIO }
    }
    val videoTracks = remember(filteredTracks) {
        filteredTracks.filter { it.mediaType == MediaType.VIDEO }
            .sortedByDescending { it.dateAdded }
    }
    val quickPicks = remember(filteredTracks) {
        filteredTracks.sortedWith(
            compareByDescending<MediaTrack> { it.isLiked }
                .thenByDescending { it.lastPlayedAt }
                .thenByDescending { it.playCount }
        ).take(12)
    }
    val verticalShorts = remember(videoTracks) {
        val shortClips = videoTracks.filter { it.durationMs in 1L..95_000L || it.title.contains("short", true) }
        (if (shortClips.isNotEmpty()) shortClips else videoTracks).take(6)
    }
    val recentlyAddedMusic = remember(audioTracks) {
        audioTracks.sortedByDescending { it.dateAdded }.take(12)
    }
    val downloadedAudio = remember(audioTracks) {
        audioTracks.filter { it.source == MediaSource.DOWNLOADED || it.source == MediaSource.EXPORTED }.take(12)
    }
    val localAudio = remember(audioTracks) {
        audioTracks.filter { it.source != MediaSource.DOWNLOADED && it.source != MediaSource.EXPORTED }.take(12)
    }

    if (tracks.isEmpty()) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .testTag("home_screen")
        ) {
            OpenTuneHomeHeader(
                activeDownloadsCount = activeDownloadsCount,
                hasAvailableUpdate = hasAvailableUpdate,
                onLogoClick = onLogoClick,
                onOpenDownloadsQueue = onOpenDownloadsQueue,
                onOpenAutoUpdate = onOpenAutoUpdate,
                onOpenSettings = onOpenSettings
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = if (currentTrackId != null) 160.dp else 104.dp),
                contentAlignment = Alignment.Center
            ) {
                EmptyHomeWorkspaceCard(
                    onOpenDownloader = onOpenDownloader,
                    onRescanMedia = onRescanMedia,
                    onOpenCodecDiagnostics = onOpenCodecDiagnostics
                )
            }
        }
    } else {
        LazyColumn(
            modifier = modifier
                .fillMaxSize()
                .testTag("home_screen"),
            contentPadding = PaddingValues(bottom = if (currentTrackId != null) 160.dp else 104.dp)
        ) {
            item(key = "home_header", contentType = "header") {
                OpenTuneHomeHeader(
                    activeDownloadsCount = activeDownloadsCount,
                    hasAvailableUpdate = hasAvailableUpdate,
                    onLogoClick = onLogoClick,
                    onOpenDownloadsQueue = onOpenDownloadsQueue,
                    onOpenAutoUpdate = onOpenAutoUpdate,
                    onOpenSettings = onOpenSettings
                )
            }

            item(key = "home_filter_chips", contentType = "filter_chips") {
                OpenTuneFilterChipRow(
                    items = filterOptions,
                    selectedItem = selectedFilter,
                    onSelect = { selectedFilter = it }
                )
                Spacer(modifier = Modifier.height(8.dp))
            }

            // OpenTune Speed Dial / Quick Picks 2-row horizontal grid
            if (quickPicks.isNotEmpty()) {
                item(key = "quick_picks_header") {
                    SectionHeaderWithPlayAll(
                        title = "Quick Picks",
                        subtitle = "${quickPicks.size} fast-launch tracks",
                        onPlayAll = { onPlayTrack(quickPicks.first(), quickPicks) }
                    )
                }
                item(key = "quick_picks_grid", contentType = "speed_dial") {
                    LazyHorizontalGrid(
                        rows = GridCells.Fixed(if (quickPicks.size >= 4) 2 else 1),
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(if (quickPicks.size >= 4) 156.dp else 74.dp)
                    ) {
                        items(quickPicks, key = { "qp_${it.id}" }) { track ->
                            SpeedDialTrackTile(
                                track = track,
                                isCurrent = track.id == currentTrackId,
                                onClick = { onPlayTrack(track, quickPicks) }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                }
            }

            // Moods & Curated Flow Cards
            if (selectedFilter == "All" || selectedFilter == "Music") {
                item(key = "home_moods_title") {
                    SectionHeaderWithPlayAll(
                        title = "Sound Moods",
                        subtitle = "Instant offline mixes"
                    )
                }
                item(key = "home_moods_row", contentType = "mood_cards") {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(homeMoodCards, key = { it.id }) { card ->
                            val targetPool = when (card.id) {
                                "energy" -> audioTracks.ifEmpty { tracks }
                                "focus" -> localAudio.ifEmpty { tracks }
                                else -> tracks.filter { it.isLiked }.ifEmpty { tracks.reversed() }
                            }
                            OpenTuneMoodCard(
                                spec = card,
                                trackCount = targetPool.size,
                                onClick = { targetPool.firstOrNull()?.let { onPlayTrack(it, targetPool) } }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                }
            }

            // YouTube-Style Video Feed
            if (videoTracks.isNotEmpty() && selectedFilter != "Music") {
                item(key = "home_videos_header") {
                    SectionHeaderWithPlayAll(
                        title = "Watch & Videos",
                        subtitle = "${videoTracks.size} offline videos",
                        onPlayAll = { onPlayTrack(videoTracks.first(), videoTracks) }
                    )
                }
                items(
                    items = videoTracks.take(6),
                    key = { "home_vid_${it.id}" },
                    contentType = { "video_card" }
                ) { video ->
                    YouTubeStyleVideoCard(
                        video = video,
                        isCurrent = video.id == currentTrackId,
                        smartMetadata = smartMetadataMap[video.id],
                        onClick = { onPlayTrack(video, videoTracks) },
                        onPlayNext = { onPlayNext(video) },
                        onAddToPlaylist = { onAddToPlaylist(video) },
                        onConvertOrExtract = { onConvertOrExtract(video) },
                        onShare = { onShareTrack(video) },
                        onDelete = { onDeleteTrack(video) },
                        onShowInfo = { onShowSongInfo(video) },
                        onFetchEmbedPoster = { onFetchEmbedPoster(video) },
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }
            }

            // Vertical Shorts Strip
            if (verticalShorts.isNotEmpty() && selectedFilter != "Music") {
                item(key = "home_shorts_header") {
                    Spacer(modifier = Modifier.height(6.dp))
                    SectionHeaderWithPlayAll(
                        title = "Quick Clips & Shorts",
                        subtitle = "Vertical & short-form captures"
                    )
                }
                item(key = "home_shorts_row") {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(verticalShorts, key = { "short_${it.id}" }) { clip ->
                            VerticalShortCard(
                                clip = clip,
                                onClick = { onPlayTrack(clip, verticalShorts) }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                }
            }

            // Recently Added Music Carousel
            if (recentlyAddedMusic.isNotEmpty() && selectedFilter != "Videos") {
                item(key = "home_recent_music_header") {
                    SectionHeaderWithPlayAll(
                        title = "Recently Added Audio",
                        subtitle = "${recentlyAddedMusic.size} tracks",
                        onPlayAll = { onPlayTrack(recentlyAddedMusic.first(), recentlyAddedMusic) }
                    )
                }
                item(key = "home_recent_music_row") {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(recentlyAddedMusic, key = { "rec_aud_${it.id}" }) { track ->
                            BoxyMusicSquareCard(
                                track = track,
                                isCurrent = track.id == currentTrackId,
                                onClick = { onPlayTrack(track, recentlyAddedMusic) }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                }
            }

            // Downloaded Captures Carousel
            if (downloadedAudio.isNotEmpty() && selectedFilter != "Videos") {
                item(key = "home_downloaded_audio_header") {
                    SectionHeaderWithPlayAll(
                        title = "Downloaded Library",
                        subtitle = "${downloadedAudio.size} offline captures",
                        onPlayAll = { onPlayTrack(downloadedAudio.first(), downloadedAudio) }
                    )
                }
                item(key = "home_downloaded_audio_row") {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(downloadedAudio, key = { "dl_aud_${it.id}" }) { track ->
                            BoxyMusicSquareCard(
                                track = track,
                                isCurrent = track.id == currentTrackId,
                                onClick = { onPlayTrack(track, downloadedAudio) }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                }
            }

            // Local Device Vault Carousel
            if (localAudio.isNotEmpty() && selectedFilter != "Videos" && selectedFilter != "Downloaded") {
                item(key = "home_local_audio_header") {
                    SectionHeaderWithPlayAll(
                        title = "Device Audio Vault",
                        subtitle = "${localAudio.size} lossless & local tracks",
                        onPlayAll = { onPlayTrack(localAudio.first(), localAudio) }
                    )
                }
                item(key = "home_local_audio_row") {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(localAudio, key = { "loc_aud_${it.id}" }) { track ->
                            BoxyMusicSquareCard(
                                track = track,
                                isCurrent = track.id == currentTrackId,
                                onClick = { onPlayTrack(track, localAudio) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OpenTuneHomeHeader(
    activeDownloadsCount: Int,
    hasAvailableUpdate: Boolean,
    onLogoClick: () -> Unit,
    onOpenDownloadsQueue: () -> Unit,
    onOpenAutoUpdate: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val greeting = remember {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        when {
            hour < 12 -> "Good morning"
            hour < 17 -> "Good afternoon"
            else -> "Good evening"
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 18.dp, end = 14.dp, top = 14.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(14.dp))
                .clickable(onClick = onLogoClick)
                .padding(vertical = 4.dp)
                .testTag("home_brand_header"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OneCraftBrandEmblem(size = 38.dp)
            Column {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = cs.onBackground
                )
                Text(
                    text = greeting,
                    style = MaterialTheme.typography.labelMedium,
                    color = cs.onSurfaceVariant
                )
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (hasAvailableUpdate) {
                OneCraftGlassIconPill(
                    icon = Icons.Rounded.SystemUpdateAlt,
                    contentDescription = "Update available",
                    onClick = onOpenAutoUpdate,
                    tint = cs.primary,
                    modifier = Modifier.testTag("home_update_btn")
                )
            }
            Box(contentAlignment = Alignment.TopEnd) {
                OneCraftGlassIconPill(
                    icon = Icons.Rounded.Download,
                    contentDescription = "Downloads Queue",
                    onClick = onOpenDownloadsQueue,
                    tint = if (activeDownloadsCount > 0) cs.primary else cs.onSurface,
                    modifier = Modifier.testTag("home_downloads_btn")
                )
                if (activeDownloadsCount > 0) {
                    Surface(
                        shape = CircleShape,
                        color = cs.primary,
                        modifier = Modifier.padding(top = 2.dp, end = 2.dp)
                    ) {
                        Text(
                            text = activeDownloadsCount.toString(),
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = cs.onPrimary,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                        )
                    }
                }
            }
            OneCraftGlassIconPill(
                icon = Icons.Rounded.Settings,
                contentDescription = stringResource(R.string.action_settings),
                onClick = onOpenSettings,
                modifier = Modifier.testTag("home_settings_btn")
            )
        }
    }
}

@Composable
private fun SpeedDialTrackTile(
    track: MediaTrack,
    isCurrent: Boolean,
    onClick: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val haptics = LocalOneCraftHaptics.current
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (isCurrent) cs.primaryContainer.copy(alpha = 0.65f) else cs.surfaceContainerLow,
        border = BorderStroke(
            width = if (isCurrent) 1.dp else 0.5.dp,
            color = if (isCurrent) cs.primary else cs.glassBorderColor()
        ),
        modifier = Modifier
            .width(236.dp)
            .height(70.dp)
            .glassPressScale(pressedScale = 0.96f, feelOnPress = null)
            .clip(RoundedCornerShape(16.dp))
            .clickable {
                haptics.play(GlassFeel.Tap)
                onClick()
            }
            .testTag("speed_dial_item_${track.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            TrackArtwork(
                track = track,
                modifier = Modifier.size(52.dp),
                shape = RoundedCornerShape(12.dp),
                sizeDp = 52.dp
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = track.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.SemiBold,
                    color = if (isCurrent) cs.primary else cs.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = cleanArtistLabel(track),
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.Rounded.PlayArrow,
                contentDescription = "Play",
                tint = if (isCurrent) cs.primary else cs.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun OpenTuneMoodCard(
    spec: HomeMoodCardSpec,
    trackCount: Int,
    onClick: () -> Unit
) {
    val haptics = LocalOneCraftHaptics.current
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = Color.Transparent,
        modifier = Modifier
            .width(214.dp)
            .height(126.dp)
            .glassPressScale(pressedScale = 0.96f, feelOnPress = null)
            .clip(RoundedCornerShape(22.dp))
            .clickable {
                haptics.play(GlassFeel.Tap)
                onClick()
            }
            .testTag("home_mood_${spec.id}")
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.linearGradient(listOf(spec.startColor, spec.endColor)))
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val path = Path().apply {
                    moveTo(w * 0.45f, h * 0.95f)
                    cubicTo(w * 0.65f, h * 0.55f, w * 0.78f, h * 0.85f, w * 1.05f, h * 0.25f)
                }
                drawPath(
                    path = path,
                    color = spec.accentStroke.copy(alpha = 0.28f),
                    style = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
                drawCircle(
                    color = spec.accentStroke.copy(alpha = 0.14f),
                    radius = h * 0.42f,
                    center = Offset(w * 0.92f, h * 0.18f)
                )
            }
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.20f)
                ) {
                    Text(
                        text = "$trackCount tracks",
                        style = TabularMonoTextStyle.copy(fontSize = 11.sp),
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = spec.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = spec.subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.85f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun VerticalShortCard(
    clip: MediaTrack,
    onClick: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = cs.surfaceContainerHigh,
        modifier = Modifier
            .width(126.dp)
            .aspectRatio(9f / 15f)
            .glassPressScale(pressedScale = 0.96f, feelOnPress = null)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            SubcomposeAsyncImage(
                model = rememberVideoFrameImageRequest(
                    data = clip.artworkUriString?.takeIf { it.isNotBlank() } ?: clip.uriString,
                    targetWidthDp = 140.dp,
                    targetHeightDp = 220.dp
                ),
                contentDescription = clip.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.78f))
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = clip.title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (clip.durationMs > 0L) {
                    Text(
                        text = formatDuration(clip.durationMs),
                        style = TabularMonoTextStyle.copy(fontSize = 11.sp),
                        color = Color.White.copy(alpha = 0.8f)
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyHomeWorkspaceCard(
    onOpenDownloader: () -> Unit,
    onRescanMedia: () -> Unit,
    onOpenCodecDiagnostics: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = Color.Transparent,
        modifier = Modifier
            .fillMaxWidth()
            .oneCraftGlassSurface(shape = RoundedCornerShape(28.dp), elevated = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OneCraftBrandEmblem(size = 64.dp)
            Text(
                text = "Your Offline Media & Studio Vault",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Text(
                text = "Scan local songs & videos on your device, or grab streams with NewPipe + yt-dlp in MP4, MKV, Opus, or FLAC.",
                style = MaterialTheme.typography.bodyMedium,
                color = cs.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(4.dp))
            Button(
                onClick = onRescanMedia,
                shape = CircleShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("empty_home_scan_btn")
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Scan Device Media")
            }
            FilledTonalButton(
                onClick = onOpenDownloader,
                shape = CircleShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("empty_home_download_btn")
            ) {
                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Download Audio / Video")
            }
            OutlinedButton(
                onClick = onOpenCodecDiagnostics,
                shape = CircleShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("empty_home_codecs_btn")
            ) {
                Icon(Icons.Rounded.DeveloperBoard, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Hardware Codec Radar")
            }
        }
    }
}
