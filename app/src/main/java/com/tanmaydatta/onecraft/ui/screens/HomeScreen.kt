/*
 * OneCraft — Unified Android Media Suite
 * Copyright (C) 2025-2026 Tanmay Datta
 * Home visual layout & Mood gradient cards inspired by BitChord (kushagrasinghx/BitChord, GPL-3.0).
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeveloperBoard
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SystemUpdateAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tanmaydatta.onecraft.R
import com.tanmaydatta.onecraft.data.local.SmartMetadataCacheEntity
import com.tanmaydatta.onecraft.data.model.MediaSource
import com.tanmaydatta.onecraft.data.model.MediaTrack
import com.tanmaydatta.onecraft.data.model.MediaType
import com.tanmaydatta.onecraft.ui.components.BoxyMusicSquareCard
import com.tanmaydatta.onecraft.ui.components.OneCraftBrandEmblem
import com.tanmaydatta.onecraft.ui.components.OneCraftGlassIconPill
import com.tanmaydatta.onecraft.ui.components.SectionHeaderWithPlayAll
import com.tanmaydatta.onecraft.ui.components.TrackArtwork
import com.tanmaydatta.onecraft.ui.components.YouTubeStyleVideoCard
import com.tanmaydatta.onecraft.ui.components.formatDuration
import com.tanmaydatta.onecraft.ui.theme.glassBorderColor
import com.tanmaydatta.onecraft.ui.theme.isLightScheme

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
        startColor = Color(0xFF1ED760),
        endColor = Color(0xFF159A43),
        accentStroke = Color(0xFFC6FF8E)
    ),
    HomeMoodCardSpec(
        id = "focus",
        title = "Focus",
        subtitle = "Crisp local audio for deep concentration.",
        startColor = Color(0xFF2563EB),
        endColor = Color(0xFF1D3B8B),
        accentStroke = Color(0xFF93C5FD)
    ),
    HomeMoodCardSpec(
        id = "chill",
        title = "Late Night",
        subtitle = "Warm grooves from your personal vault.",
        startColor = Color(0xFF7C3AED),
        endColor = Color(0xFF3B0764),
        accentStroke = Color(0xFFE9D5FF)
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
            "Shorts / Vertical" -> tracks.filter { it.mediaType == MediaType.VIDEO && (it.durationMs in 1L..95_000L || it.title.contains("short", true)) }
                .ifEmpty { tracks.filter { it.mediaType == MediaType.VIDEO }.take(4) }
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
    val verticalShorts = remember(videoTracks) {
        val shortClips = videoTracks.filter { it.durationMs in 1L..95_000L || it.title.contains("short", true) }
        (if (shortClips.isNotEmpty()) shortClips else videoTracks).take(4)
    }
    val recentlyAddedMusic = remember(audioTracks) {
        audioTracks.sortedByDescending { it.dateAdded }.take(12)
    }
    val topPicksMusic = remember(audioTracks) {
        audioTracks.sortedWith(
            compareByDescending<MediaTrack> { it.isLiked }
                .thenByDescending { it.playCount }
                .thenByDescending { it.lastPlayedAt }
        ).take(12)
    }
    val downloadedAudio = remember(audioTracks) {
        audioTracks.filter {
            it.source == MediaSource.DOWNLOADED || it.source == MediaSource.EXPORTED
        }.take(12)
    }
    val localAudio = remember(audioTracks) {
        audioTracks.filter {
            it.source != MediaSource.DOWNLOADED && it.source != MediaSource.EXPORTED
        }.take(12)
    }

    if (tracks.isEmpty()) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .testTag("home_screen")
        ) {
            OneCraftHomeHeader(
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
                    .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 148.dp),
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
            contentPadding = PaddingValues(bottom = 168.dp)
        ) {
            item(key = "home_header", contentType = "header") {
                OneCraftHomeHeader(
                    activeDownloadsCount = activeDownloadsCount,
                    hasAvailableUpdate = hasAvailableUpdate,
                    onLogoClick = onLogoClick,
                    onOpenDownloadsQueue = onOpenDownloadsQueue,
                    onOpenAutoUpdate = onOpenAutoUpdate,
                    onOpenSettings = onOpenSettings
                )
            }

            // YouTube-Style Media Filter Chips (All, Videos, Music, Downloaded, Shorts / Vertical, 4K / AV1)
            item(key = "home_filter_chips", contentType = "filter_chips") {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filterOptions, key = { "home_chip_$it" }) { chip ->
                        val selected = selectedFilter == chip
                        FilterChip(
                            selected = selected,
                            onClick = { selectedFilter = chip },
                            label = {
                                Text(
                                    text = chip,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                )
                            },
                            shape = RoundedCornerShape(10.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.onBackground,
                                selectedLabelColor = MaterialTheme.colorScheme.background
                            ),
                            modifier = Modifier.testTag("home_filter_chip_${chip.lowercase().replace(" ", "_")}")
                        )
                    }
                }
            }

            // Compact Single-Row Local Vault Quick-Actions
            item(key = "home_vault_actions", contentType = "vault_actions") {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item(key = "vault_download") {
                        HomeVaultQuickPill(
                            icon = Icons.Rounded.Download,
                            label = "Download",
                            onClick = onOpenDownloader,
                            testTag = "home_quick_download_btn"
                        )
                    }
                    item(key = "vault_scan") {
                        HomeVaultQuickPill(
                            icon = Icons.Rounded.Refresh,
                            label = "Scan Media",
                            onClick = onRescanMedia,
                            testTag = "home_quick_scan_btn"
                        )
                    }
                    item(key = "vault_codecs") {
                        HomeVaultQuickPill(
                            icon = Icons.Rounded.DeveloperBoard,
                            label = "Codec Radar",
                            onClick = onOpenCodecDiagnostics,
                            testTag = "home_quick_codecs_btn"
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
            }

            // 2-Column Vertical Clips / Shorts Shelf
            if (verticalShorts.isNotEmpty() && (selectedFilter == "All" || selectedFilter == "Shorts / Vertical" || selectedFilter == "Videos")) {
                item(key = "home_shorts_header", contentType = "section_header") {
                    SectionHeaderWithPlayAll(
                        title = "Vertical Clips & Shorts",
                        onPlayAll = {
                            verticalShorts.firstOrNull()?.let { onPlayTrack(it, verticalShorts) }
                        }
                    )
                }
                item(key = "home_shorts_grid", contentType = "shorts_grid") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        verticalShorts.chunked(2).forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                pair.forEach { clip ->
                                    Surface(
                                        onClick = { onPlayTrack(clip, verticalShorts) },
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        modifier = Modifier
                                            .weight(1f)
                                            .aspectRatio(9f / 14f)
                                            .testTag("home_short_card_${clip.id}")
                                    ) {
                                        Box(modifier = Modifier.fillMaxSize()) {
                                            TrackArtwork(
                                                track = clip,
                                                cornerRadius = 14.dp,
                                                decodeSizePx = 480,
                                                showVideoBadge = false,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .background(
                                                        Brush.verticalGradient(
                                                            0.55f to Color.Transparent,
                                                            1.0f to Color.Black.copy(alpha = 0.82f)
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
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color.White,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = formatDuration(clip.durationMs),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = Color.White.copy(alpha = 0.78f)
                                                )
                                            }
                                        }
                                    }
                                }
                                if (pair.size == 1) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(18.dp))
                }
            }

            // Boxy 1:1 Music Shelf — Recently Added
            if (recentlyAddedMusic.isNotEmpty()) {
                item(key = "recently_added_header", contentType = "section_header") {
                    SectionHeaderWithPlayAll(
                        title = "Recently Added Music",
                        onPlayAll = {
                            recentlyAddedMusic.firstOrNull()?.let { onPlayTrack(it, recentlyAddedMusic) }
                        }
                    )
                }
                item(key = "recently_added_carousel", contentType = "music_shelf") {
                    LazyRow(
                        modifier = Modifier.testTag("home_recently_added_carousel"),
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(
                            items = recentlyAddedMusic,
                            key = { "added_${it.id}" }
                        ) { track ->
                            BoxyMusicSquareCard(
                                track = track,
                                isActive = track.id == currentTrackId,
                                onClick = { onPlayTrack(track, recentlyAddedMusic) },
                                smartMetadata = smartMetadataMap[track.id],
                                modifier = Modifier.width(148.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(20.dp))
                }
            }

            // YouTube-Style 16:9 Widescreen Video Shelf (Downloaded, Exported & Local)
            if (videoTracks.isNotEmpty()) {
                item(key = "videos_header", contentType = "section_header") {
                    SectionHeaderWithPlayAll(
                        title = "Videos & Downloads",
                        onPlayAll = {
                            videoTracks.firstOrNull()?.let { onPlayTrack(it, videoTracks) }
                        }
                    )
                }
                items(
                    items = videoTracks.take(8),
                    key = { "home_yt_video_${it.id}" },
                    contentType = { "yt_video_card" }
                ) { video ->
                    YouTubeStyleVideoCard(
                        track = video,
                        isActive = video.id == currentTrackId,
                        onPlay = { onPlayTrack(video, videoTracks) },
                        onExtractAudio = { onConvertOrExtract(video) },
                        onShare = { onShareTrack(video) },
                        onDelete = { onDeleteTrack(video) },
                        smartMetadata = smartMetadataMap[video.id],
                        onFetchEmbedPoster = { onFetchEmbedPoster(video) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }
                item(key = "videos_spacer", contentType = "spacer") {
                    Spacer(modifier = Modifier.height(14.dp))
                }
            }

            // Boxy 1:1 Music Shelf — Top Picks From Your Library
            if (topPicksMusic.isNotEmpty()) {
                item(key = "top_picks_header", contentType = "section_header") {
                    SectionHeaderWithPlayAll(
                        title = "Top Picks From Your Library",
                        onPlayAll = {
                            topPicksMusic.firstOrNull()?.let { onPlayTrack(it, topPicksMusic) }
                        }
                    )
                }
                item(key = "top_picks_carousel", contentType = "music_shelf") {
                    LazyRow(
                        modifier = Modifier.testTag("home_top_picks_carousel"),
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(
                            items = topPicksMusic,
                            key = { "top_pick_${it.id}" }
                        ) { track ->
                            BoxyMusicSquareCard(
                                track = track,
                                isActive = track.id == currentTrackId,
                                onClick = { onPlayTrack(track, topPicksMusic) },
                                smartMetadata = smartMetadataMap[track.id],
                                modifier = Modifier.width(148.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(20.dp))
                }
            }

            // Mood for You Vibrant Gradient Hero Carousel
            if (audioTracks.isNotEmpty()) {
                item(key = "mood_header", contentType = "section_header") {
                    Text(
                        text = "Mood for You",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }
                item(key = "mood_carousel", contentType = "mood_carousel") {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(homeMoodCards, key = { it.id }) { mood ->
                            OneCraftMoodHeroCard(
                                spec = mood,
                                onClick = {
                                    val shuffled = when (mood.id) {
                                        "energy" -> audioTracks.sortedByDescending { it.playCount }.ifEmpty { audioTracks }
                                        "focus" -> audioTracks.sortedBy { it.durationMs }.ifEmpty { audioTracks }
                                        else -> audioTracks.reversed()
                                    }
                                    shuffled.firstOrNull()?.let { onPlayTrack(it, shuffled) }
                                }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(20.dp))
                }
            }

            // Downloaded & Converted Audio — Boxy 1:1 Shelf
            if (downloadedAudio.isNotEmpty()) {
                item(key = "header_downloads", contentType = "section_header") {
                    SectionHeaderWithPlayAll(
                        title = "Downloaded & Converted Audio",
                        onPlayAll = {
                            downloadedAudio.firstOrNull()?.let { onPlayTrack(it, downloadedAudio) }
                        }
                    )
                }
                item(key = "downloaded_audio_shelf", contentType = "music_shelf") {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(downloadedAudio, key = { "dl_audio_${it.id}" }) { track ->
                            BoxyMusicSquareCard(
                                track = track,
                                isActive = track.id == currentTrackId,
                                onClick = { onPlayTrack(track, downloadedAudio) },
                                modifier = Modifier.width(148.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(20.dp))
                }
            }

            // Local Device Audio — 2-Column Boxy 1:1 Grid
            if (localAudio.isNotEmpty()) {
                item(key = "header_device", contentType = "section_header") {
                    SectionHeaderWithPlayAll(
                        title = "Device Music",
                        onPlayAll = {
                            localAudio.firstOrNull()?.let { onPlayTrack(it, localAudio) }
                        }
                    )
                }
                val rows = localAudio.chunked(2)
                items(
                    items = rows,
                    key = { row -> "device_music_row_${row.first().id}" },
                    contentType = { "music_grid_row" }
                ) { pair ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        pair.forEach { track ->
                            BoxyMusicSquareCard(
                                track = track,
                                isActive = track.id == currentTrackId,
                                onClick = { onPlayTrack(track, localAudio) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (pair.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OneCraftHomeHeader(
    activeDownloadsCount: Int,
    hasAvailableUpdate: Boolean,
    onLogoClick: () -> Unit,
    onOpenDownloadsQueue: () -> Unit,
    onOpenAutoUpdate: () -> Unit,
    onOpenSettings: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 18.dp, end = 14.dp, top = 12.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(14.dp))
                .clickable(onClick = onLogoClick)
                .padding(end = 8.dp, top = 4.dp, bottom = 4.dp)
                .testTag("home_brand_header"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OneCraftBrandEmblem(
                size = 34.dp,
                modifier = Modifier.testTag("home_onecraft_logo")
            )
            Text(
                text = "OneCraft",
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.5).sp
                ),
                color = MaterialTheme.colorScheme.onBackground
            )
        }
        Spacer(modifier = Modifier.weight(1f))
        OneCraftGlassIconPill(
            icon = Icons.Rounded.Download,
            contentDescription = stringResource(R.string.action_downloads_queue),
            onClick = onOpenDownloadsQueue,
            badgeCount = activeDownloadsCount,
            modifier = Modifier.testTag("home_downloads_queue_btn")
        )
        OneCraftGlassIconPill(
            icon = Icons.Rounded.SystemUpdateAlt,
            contentDescription = stringResource(R.string.action_updates),
            onClick = onOpenAutoUpdate,
            showBadgeDot = hasAvailableUpdate,
            modifier = Modifier.testTag("home_updates_btn")
        )
        OneCraftGlassIconPill(
            icon = Icons.Rounded.Settings,
            contentDescription = stringResource(R.string.action_settings),
            onClick = onOpenSettings,
            modifier = Modifier.testTag("home_settings_btn")
        )
    }
}

@Composable
private fun OneCraftMoodHeroCard(
    spec: HomeMoodCardSpec,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = spec.startColor,
        modifier = Modifier
            .width(228.dp)
            .height(256.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("home_mood_${spec.id}")
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(spec.startColor, spec.endColor)
                    )
                )
                .padding(16.dp)
        ) {
            OneCraftBrandEmblem(
                size = 22.dp,
                tint = Color.White.copy(alpha = 0.92f),
                modifier = Modifier.align(Alignment.TopEnd)
            )

            Canvas(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(bottom = 26.dp)
                    .size(124.dp)
            ) {
                val w = size.width
                val h = size.height
                val stroke = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                when (spec.id) {
                    "energy" -> {
                        val bolt = Path().apply {
                            moveTo(w * 0.56f, h * 0.06f)
                            lineTo(w * 0.16f, h * 0.54f)
                            lineTo(w * 0.46f, h * 0.54f)
                            lineTo(w * 0.34f, h * 0.94f)
                            lineTo(w * 0.84f, h * 0.42f)
                            lineTo(w * 0.54f, h * 0.42f)
                            close()
                        }
                        drawPath(bolt, color = spec.accentStroke, style = stroke)
                    }
                    "focus" -> {
                        listOf(0.24f, 0.42f, 0.60f, 0.78f).forEachIndexed { i, radiusFrac ->
                            drawCircle(
                                color = spec.accentStroke.copy(alpha = 1f - i * 0.18f),
                                radius = (w * 0.48f) * radiusFrac,
                                center = Offset(w / 2f, h / 2f),
                                style = stroke
                            )
                        }
                    }
                    else -> {
                        for (i in 0..3) {
                            val y = h * (0.26f + i * 0.16f)
                            val wave = Path().apply {
                                moveTo(w * 0.12f, y)
                                quadraticTo(w * 0.35f, y - h * 0.10f, w * 0.52f, y)
                                quadraticTo(w * 0.72f, y + h * 0.10f, w * 0.88f, y)
                            }
                            drawPath(wave, color = spec.accentStroke, style = stroke)
                        }
                    }
                }
            }

            Column(
                modifier = Modifier.align(Alignment.BottomStart),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "Mood for You",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.85f)
                )
                Text(
                    text = spec.title,
                    style = MaterialTheme.typography.titleLarge.copy(fontSize = 21.sp),
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Text(
                    text = spec.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.88f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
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
    val isLight = MaterialTheme.colorScheme.isLightScheme()
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.glassBorderColor()),
        shadowElevation = if (isLight) 4.dp else 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                modifier = Modifier.size(72.dp),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh
            ) {
                Box(contentAlignment = Alignment.Center) {
                    OneCraftBrandEmblem(
                        size = 36.dp,
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
            Spacer(modifier = Modifier.height(20.dp))
            Text(
                text = "Your Vault, Zero Clutter",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Download audio & video locally via yt-dlp or scan your device library for instant playback.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(24.dp))

            Button(
                onClick = onOpenDownloader,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("home_empty_download_btn")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Download,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Download from URL",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FilledTonalButton(
                    onClick = onRescanMedia,
                    shape = CircleShape,
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = MaterialTheme.colorScheme.onSurface
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp)
                        .testTag("home_empty_scan_btn")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Scan Media",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }

                OutlinedButton(
                    onClick = onOpenCodecDiagnostics,
                    shape = CircleShape,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp)
                        .testTag("home_empty_codecs_btn")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeveloperBoard,
                        contentDescription = null,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Codecs",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeVaultQuickPill(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.glassBorderColor()),
        modifier = Modifier
            .height(36.dp)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
        }
    }
}
