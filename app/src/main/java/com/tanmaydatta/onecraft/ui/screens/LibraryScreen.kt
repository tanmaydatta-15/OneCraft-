/*
 * OneCraft — Unified Offline-First Media & Creative Suite
 * Copyright (C) 2025-2026 Tanmay Datta
 * OpenTune Library Hub + Consolidated Artists Grid/List Browser.
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.tanmaydatta.onecraft.ui.screens

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Cast
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Outbox
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.ViewList
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.tanmaydatta.onecraft.R
import com.tanmaydatta.onecraft.data.local.SmartMetadataCacheEntity
import com.tanmaydatta.onecraft.data.model.LibraryQuickCategory
import com.tanmaydatta.onecraft.data.model.LibrarySortOption
import com.tanmaydatta.onecraft.data.model.MediaSource
import com.tanmaydatta.onecraft.data.model.MediaTrack
import com.tanmaydatta.onecraft.data.model.MediaType
import com.tanmaydatta.onecraft.data.model.PlaylistUi
import com.tanmaydatta.onecraft.data.repository.ArtistArtworkManager
import com.tanmaydatta.onecraft.ui.component.BoxyMusicSquareCard
import com.tanmaydatta.onecraft.ui.component.OneCraftBackButton
import com.tanmaydatta.onecraft.ui.component.OneCraftBrandBadge
import com.tanmaydatta.onecraft.ui.component.OneCraftBrandEmblem
import com.tanmaydatta.onecraft.ui.component.TrackArtwork
import com.tanmaydatta.onecraft.ui.component.YouTubeStyleVideoCard
import com.tanmaydatta.onecraft.ui.component.cleanArtistLabel
import com.tanmaydatta.onecraft.ui.component.groupedTrackItems
import com.tanmaydatta.onecraft.ui.component.rememberSizedImageRequest
import com.tanmaydatta.onecraft.ui.component.safeDrawableResId
import com.tanmaydatta.onecraft.ui.theme.glassBorderColor
import com.tanmaydatta.onecraft.ui.theme.glassSurfaceColor
import com.tanmaydatta.onecraft.ui.theme.isLightScheme
import com.tanmaydatta.onecraft.ui.theme.oneCraftBackPillColor
import com.tanmaydatta.onecraft.ui.theme.oneCraftDividerColor
import kotlinx.coroutines.launch
import java.io.File
import kotlin.math.roundToInt

private val libraryFilterChips = listOf(
    "Playlists",
    "Videos",
    "All",
    "Songs",
    "Albums",
    "FLAC / Lossless",
    "MP3 / M4A",
    "Artists"
)

@Immutable
data class ArtistGroupItem(
    val name: String,
    val tracks: List<MediaTrack>,
    val cachedPhotoPath: String?,
    val fallbackTrackArtUri: String?
)

@Composable
fun LibraryScreen(
    tracks: List<MediaTrack>,
    playlists: List<PlaylistUi>,
    artistArtworks: Map<String, String> = emptyMap(),
    currentTrackId: String?,
    selectedChip: String,
    sortOption: LibrarySortOption,
    sortAscending: Boolean,
    selectedQuickCategory: LibraryQuickCategory?,
    selectedPlaylistId: Long?,
    onSelectChip: (String) -> Unit,
    onCycleSortOption: () -> Unit,
    onToggleSortDirection: () -> Unit,
    onOpenQuickCategory: (LibraryQuickCategory?) -> Unit,
    onOpenPlaylist: (Long?) -> Unit,
    onCreatePlaylistClick: () -> Unit,
    onEditPlaylist: (PlaylistUi) -> Unit = {},
    onDeletePlaylist: (PlaylistUi) -> Unit = {},
    onRemoveTrackFromPlaylist: (Long, MediaTrack) -> Unit = { _, _ -> },
    onRescanMedia: () -> Unit,
    onOpenFolders: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    onLogoClick: () -> Unit = {},
    onPlayTrack: (MediaTrack, List<MediaTrack>) -> Unit,
    onPlayNext: (MediaTrack) -> Unit,
    onAddToPlaylist: (MediaTrack) -> Unit,
    onToggleLike: (MediaTrack) -> Unit,
    onConvertOrExtract: (MediaTrack) -> Unit,
    onShareTrack: (MediaTrack) -> Unit = {},
    onDeleteTrack: (MediaTrack) -> Unit = {},
    onShowSongInfo: (MediaTrack) -> Unit = {},
    onChangeArtistImage: (String, Uri) -> Unit = { _, _ -> },
    onRequestPrefetchArtists: (List<String>) -> Unit = {},
    onOpenHistory: () -> Unit = {},
    onOpenDownloads: () -> Unit = {},
    onOpenCodecDiagnostics: () -> Unit = {},
    isIncognito: Boolean = false,
    onToggleIncognito: () -> Unit = {},
    smartMetadataMap: Map<String, SmartMetadataCacheEntity> = emptyMap(),
    onFetchEmbedPoster: (MediaTrack) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var selectedArtistName by rememberSaveable { mutableStateOf<String?>(null) }

    val artistDetailImagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        val artist = selectedArtistName
        if (uri != null && !artist.isNullOrBlank()) {
            onChangeArtistImage(artist, uri)
        }
    }

    if (selectedArtistName != null) {
        val artistName = selectedArtistName!!
        BackHandler { selectedArtistName = null }
        val artistTracks = remember(tracks, artistName, sortOption, sortAscending) {
            sortTracks(
                tracks.filter {
                    it.artist.trim().ifBlank { "Unknown Artist" } == artistName ||
                        cleanArtistLabel(it) == artistName
                },
                sortOption,
                sortAscending
            )
        }
        LibraryDetailList(
            title = artistName,
            tracks = artistTracks,
            currentTrackId = currentTrackId,
            onBack = { selectedArtistName = null },
            onPlayTrack = onPlayTrack,
            onPlayNext = onPlayNext,
            onAddToPlaylist = onAddToPlaylist,
            onToggleLike = onToggleLike,
            onConvertOrExtract = onConvertOrExtract,
            onShowSongInfo = onShowSongInfo,
            trailingHeaderAction = {
                IconButton(
                    onClick = {
                        artistDetailImagePicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    modifier = Modifier.testTag("artist_detail_change_image_btn")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Image,
                        contentDescription = "Change artist image",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            },
            modifier = modifier
        )
        return
    }

    if (selectedQuickCategory != null) {
        BackHandler { onOpenQuickCategory(null) }
        val categoryTracks = remember(tracks, selectedQuickCategory, sortOption, sortAscending) {
            val filtered = when (selectedQuickCategory) {
                LibraryQuickCategory.LIKED -> tracks.filter { it.isLiked }
                LibraryQuickCategory.DOWNLOADED -> tracks.filter { it.source == MediaSource.DOWNLOADED }
                LibraryQuickCategory.EXPORTED -> tracks.filter { it.source == MediaSource.EXPORTED }
                LibraryQuickCategory.CACHED -> tracks.filter { it.source == MediaSource.CACHED }
                LibraryQuickCategory.TOP_50 -> tracks.sortedByDescending { it.playCount }.take(50)
                LibraryQuickCategory.BOTTOM_50 -> tracks.sortedBy { it.playCount }.take(50)
                LibraryQuickCategory.LOCAL -> tracks.filter { it.source == MediaSource.LOCAL }
            }
            sortTracks(filtered, sortOption, sortAscending)
        }

        LibraryDetailList(
            title = selectedQuickCategory.title,
            tracks = categoryTracks,
            currentTrackId = currentTrackId,
            onBack = { onOpenQuickCategory(null) },
            onPlayTrack = onPlayTrack,
            onPlayNext = onPlayNext,
            onAddToPlaylist = onAddToPlaylist,
            onToggleLike = onToggleLike,
            onConvertOrExtract = onConvertOrExtract,
            onShowSongInfo = onShowSongInfo,
            modifier = modifier
        )
        return
    }

    if (selectedPlaylistId != null) {
        val playlist = playlists.find { it.id == selectedPlaylistId }
        if (playlist != null) {
            var confirmDelete by rememberSaveable(playlist.id) { mutableStateOf(false) }
            BackHandler { onOpenPlaylist(null) }
            LibraryDetailList(
                title = playlist.name,
                tracks = playlist.tracks,
                currentTrackId = currentTrackId,
                onBack = { onOpenPlaylist(null) },
                onPlayTrack = onPlayTrack,
                onPlayNext = onPlayNext,
                onAddToPlaylist = onAddToPlaylist,
                onToggleLike = onToggleLike,
                onConvertOrExtract = onConvertOrExtract,
                onShowSongInfo = onShowSongInfo,
                onRemoveTrack = { track -> onRemoveTrackFromPlaylist(playlist.id, track) },
                emptyActionLabel = "Add Audio or Videos",
                onEmptyAction = { onEditPlaylist(playlist) },
                trailingHeaderAction = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (playlist.tracks.isNotEmpty()) {
                            IconButton(
                                onClick = { onPlayTrack(playlist.tracks.first(), playlist.tracks) },
                                modifier = Modifier.testTag("playlist_detail_play_all_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = "Play playlist",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        IconButton(
                            onClick = { onEditPlaylist(playlist) },
                            modifier = Modifier.testTag("playlist_detail_edit_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = "Edit playlist",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(
                            onClick = { confirmDelete = true },
                            modifier = Modifier.testTag("playlist_detail_delete_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Delete playlist",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                },
                modifier = modifier
            )
            if (confirmDelete) {
                AlertDialog(
                    onDismissRequest = { confirmDelete = false },
                    title = { Text("Delete \"${playlist.name}\"?") },
                    text = { Text("This deletes the custom playlist from Room storage while keeping your media files intact.") },
                    confirmButton = {
                        Button(
                            onClick = {
                                confirmDelete = false
                                onDeletePlaylist(playlist)
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.error,
                                contentColor = MaterialTheme.colorScheme.onError
                            )
                        ) {
                            Text("Delete")
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { confirmDelete = false }) {
                            Text("Cancel")
                        }
                    }
                )
            }
            return
        }
    }

    val sortedTracks = remember(tracks, sortOption, sortAscending) {
        sortTracks(tracks, sortOption, sortAscending)
    }

    val quickCounts = remember(tracks) {
        var liked = 0
        var downloaded = 0
        var exported = 0
        var local = 0
        for (t in tracks) {
            if (t.isLiked) liked++
            when (t.source) {
                MediaSource.DOWNLOADED -> downloaded++
                MediaSource.EXPORTED -> exported++
                MediaSource.LOCAL -> local++
                else -> Unit
            }
        }
        intArrayOf(liked, downloaded, exported, local)
    }

    val losslessTracks = remember(sortedTracks) {
        sortedTracks.filter { t ->
            val u = t.uriString.lowercase()
            val m = t.mimeType.lowercase()
            u.endsWith(".flac") || u.endsWith(".wav") || u.endsWith(".alac") ||
                m.contains("flac") || m.contains("wav") || m.contains("lossless")
        }
    }
    val mp3M4aTracks = remember(sortedTracks) {
        sortedTracks.filter { t ->
            val u = t.uriString.lowercase()
            val m = t.mimeType.lowercase()
            u.endsWith(".mp3") || u.endsWith(".m4a") || u.endsWith(".aac") || u.endsWith(".opus") ||
                m.contains("mpeg") || m.contains("mp4a") || m.contains("aac") || m.contains("opus")
        }
    }
    val videoTracks = remember(sortedTracks) {
        sortedTracks.filter { it.mediaType == MediaType.VIDEO }
    }
    val audioTracks = remember(sortedTracks) {
        sortedTracks.filter { it.mediaType == MediaType.AUDIO }
    }
    val playlistRows = remember(playlists) { playlists.chunked(2) }
    val albums = remember(audioTracks) {
        audioTracks.groupBy {
            it.album.takeIf { a -> a.isNotBlank() && !a.equals("<unknown>", true) } ?: "OneCraft"
        }.entries.toList()
    }
    val albumRows = remember(albums) { albums.chunked(2) }

    val libraryChipsRow: @Composable () -> Unit = {
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(libraryFilterChips, key = { it }) { chip ->
                val selected = selectedChip == chip
                FilterChip(
                    selected = selected,
                    onClick = { onSelectChip(chip) },
                    label = {
                        Text(
                            text = chip,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        )
                    },
                    shape = CircleShape,
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = MaterialTheme.colorScheme.glassSurfaceColor(0.75f),
                        labelColor = MaterialTheme.colorScheme.onSurface,
                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = selected,
                        borderColor = MaterialTheme.colorScheme.glassBorderColor(),
                        selectedBorderColor = Color.Transparent
                    ),
                    modifier = Modifier.testTag("library_chip_${chip.lowercase().replace(" ", "_")}")
                )
            }
        }
    }

    if (selectedChip == "Artists") {
        Box(
            modifier = modifier
                .fillMaxSize()
                .statusBarsPadding()
                .testTag("library_screen")
        ) {
            ArtistsTabSection(
                tracks = tracks,
                artistArtworks = artistArtworks,
                onSelectArtist = { name, _ -> selectedArtistName = name },
                onChangeArtistImage = onChangeArtistImage,
                onRequestPrefetchArtists = onRequestPrefetchArtists,
                chipsSlot = libraryChipsRow,
                modifier = Modifier.fillMaxSize()
            )
        }
        return
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .testTag("library_screen")
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 164.dp)
        ) {
            item(key = "library_header", contentType = "header") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 18.dp, end = 16.dp, top = 10.dp, bottom = 6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.oneCraftBackPillColor()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(
                                    onClick = onOpenFolders,
                                    modifier = Modifier.testTag("library_folders_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Folder,
                                        contentDescription = "Browse folders",
                                        tint = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .width(0.5.dp)
                                        .height(18.dp)
                                        .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f))
                                )
                                IconButton(
                                    onClick = onOpenSettings,
                                    modifier = Modifier.testTag("library_settings_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Settings,
                                        contentDescription = stringResource(R.string.action_settings),
                                        tint = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        OneCraftBrandEmblem(
                            size = 54.dp,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(CircleShape)
                                .clickable(onClick = onLogoClick)
                                .testTag("library_brand_emblem_btn")
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "OneCraft Workspace",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${tracks.size} local items • 100% Offline Vault",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item("hub_incognito") {
                            FilterChip(
                                selected = isIncognito,
                                onClick = onToggleIncognito,
                                label = { Text(if (isIncognito) "Incognito On" else "Incognito Mode") },
                                shape = CircleShape,
                                modifier = Modifier.testTag("library_incognito_pill")
                            )
                        }
                        item("hub_codec_radar") {
                            FilterChip(
                                selected = false,
                                onClick = onOpenCodecDiagnostics,
                                label = { Text("Codec Radar") },
                                shape = CircleShape,
                                modifier = Modifier.testTag("library_codec_radar_pill")
                            )
                        }
                        item("hub_scan_media") {
                            FilterChip(
                                selected = false,
                                onClick = onRescanMedia,
                                label = { Text("Scan Media") },
                                shape = CircleShape,
                                modifier = Modifier.testTag("library_scan_media_pill")
                            )
                        }
                    }

                    val recentHistory = remember(tracks) {
                        tracks
                            .filter { it.lastPlayedAt > 0L || it.playCount > 0 }
                            .sortedByDescending { it.lastPlayedAt }
                            .ifEmpty { tracks.sortedByDescending { it.dateAdded } }
                            .take(8)
                    }
                    if (recentHistory.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(onClick = onOpenHistory)
                                .padding(vertical = 4.dp)
                                .testTag("library_history_header"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "History",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "View all",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = "Open full history",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            contentPadding = PaddingValues(vertical = 6.dp)
                        ) {
                            items(recentHistory, key = { "lib_hist_${it.id}" }) { item ->
                                Column(
                                    modifier = Modifier
                                        .width(136.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { onPlayTrack(item, recentHistory) }
                                ) {
                                    TrackArtwork(
                                        track = item,
                                        cornerRadius = 10.dp,
                                        showVideoBadge = false,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .aspectRatio(16f / 9f)
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = cleanArtistLabel(item),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    val videoCount = remember(tracks) { tracks.count { it.mediaType == MediaType.VIDEO } }
                    val audioCount = remember(tracks) { tracks.count { it.mediaType == MediaType.AUDIO } }
                    val downloadedCount = remember(tracks) { tracks.count { it.source == MediaSource.DOWNLOADED || it.source == MediaSource.EXPORTED } }
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .clickable { onSelectChip("Videos") }
                                    .padding(horizontal = 14.dp, vertical = 12.dp)
                                    .testTag("library_row_your_videos"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Text("Your videos", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                                Text("$videoCount", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .clickable(onClick = onOpenDownloads)
                                    .padding(horizontal = 14.dp, vertical = 12.dp)
                                    .testTag("library_row_downloads"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(Icons.Rounded.Download, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Text("Downloads", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                                Text("$downloadedCount", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .clickable { onSelectChip("Songs") }
                                    .padding(horizontal = 14.dp, vertical = 12.dp)
                                    .testTag("library_row_offline_audio"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(Icons.Rounded.LibraryMusic, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Text("Offline Audio", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                                Text("$audioCount", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.library_title),
                        style = MaterialTheme.typography.displaySmall.copy(
                            fontSize = 24.sp,
                            lineHeight = 30.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-0.8).sp
                        ),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
            }

            if (selectedChip == "Playlists") {
                item(key = "library_chevron_rows", contentType = "chevron_rows") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 4.dp)
                    ) {
                        LibraryChevronRow(
                            icon = Icons.Rounded.Folder,
                            title = "Local Music",
                            count = quickCounts[3],
                            onClick = { onOpenQuickCategory(LibraryQuickCategory.LOCAL) },
                            testTag = "quick_card_local"
                        )
                        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.oneCraftDividerColor())
                        LibraryChevronRow(
                            icon = Icons.Rounded.Download,
                            title = "yt-dlp Downloads",
                            count = quickCounts[1],
                            onClick = { onOpenQuickCategory(LibraryQuickCategory.DOWNLOADED) },
                            testTag = "quick_card_downloaded"
                        )
                        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.oneCraftDividerColor())
                        LibraryChevronRow(
                            icon = Icons.Rounded.Outbox,
                            title = "FFmpeg Converted",
                            count = quickCounts[2],
                            onClick = { onOpenQuickCategory(LibraryQuickCategory.EXPORTED) },
                            testTag = "quick_card_exported"
                        )
                        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.oneCraftDividerColor())
                        LibraryChevronRow(
                            icon = Icons.Rounded.Favorite,
                            title = "Liked Favorites",
                            count = quickCounts[0],
                            onClick = { onOpenQuickCategory(LibraryQuickCategory.LIKED) },
                            testTag = "quick_card_liked"
                        )
                    }
                }
            }

            item(key = "library_chips", contentType = "chips") {
                Spacer(modifier = Modifier.height(6.dp))
                libraryChipsRow()
            }

            if (selectedChip != "Playlists") {
                item(key = "library_sort", contentType = "sort_bar") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.glassBorderColor()),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(CircleShape)
                                .clickable(onClick = onCycleSortOption)
                                .testTag("library_sort_pill")
                        ) {
                            Text(
                                text = sortOption.label,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        IconButton(
                            onClick = onToggleSortDirection,
                            modifier = Modifier.testTag("library_sort_dir_btn")
                        ) {
                            Icon(
                                imageVector = if (sortAscending) Icons.Rounded.ArrowUpward else Icons.Rounded.ArrowDownward,
                                contentDescription = "Sort direction",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.weight(1f))
                        Text(
                            text = "${tracks.size} items",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            when (selectedChip) {
                "Playlists" -> {
                    item(key = "playlists_header", contentType = "section_header") {
                        Text(
                            text = stringResource(R.string.playlists_section),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.padding(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 10.dp)
                        )
                    }

                    item(key = "playlists_featured_pair", contentType = "playlist_grid_row") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            ActionPlaylistSquareCard(
                                title = "New Playlist",
                                subtitle = "Saved locally in Room",
                                onClick = onCreatePlaylistClick,
                                testTag = "quick_card_playlists",
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = "New Playlist",
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(34.dp)
                                )
                            }
                            ActionPlaylistSquareCard(
                                title = "My Top 50",
                                subtitle = "Most replayed tracks",
                                onClick = { onOpenQuickCategory(LibraryQuickCategory.TOP_50) },
                                testTag = "quick_card_top50",
                                modifier = Modifier.weight(1f)
                            ) {
                                OneCraftBrandEmblem(
                                    size = 36.dp,
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    if (playlists.isNotEmpty()) {
                        itemsIndexed(
                            items = playlistRows,
                            key = { rowIdx, row -> "pl_row_${rowIdx}_${row.first().id}" },
                            contentType = { _, _ -> "playlist_grid_row" }
                        ) { rowIndex, rowItems ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(
                                        start = 16.dp,
                                        end = 16.dp,
                                        bottom = if (rowIndex < playlistRows.lastIndex) 14.dp else 0.dp
                                    ),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                rowItems.forEach { playlist ->
                                    PlaylistSquareCard(
                                        playlist = playlist,
                                        onClick = { onOpenPlaylist(playlist.id) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                if (rowItems.size == 1) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }

                "Videos" -> {
                    if (videoTracks.isEmpty()) {
                        item(key = "videos_empty", contentType = "empty_notice") {
                            EmptyLibraryNotice(
                                message = "No local or downloaded videos found yet. Download a video or tap Scan MediaStore.",
                                onAction = onRescanMedia
                            )
                        }
                    } else {
                        items(
                            items = videoTracks,
                            key = { "lib_yt_video_${it.id}" },
                            contentType = { "yt_video_card" }
                        ) { video ->
                            YouTubeStyleVideoCard(
                                video = video,
                                isCurrent = video.id == currentTrackId,
                                smartMetadata = smartMetadataMap[video.id],
                                onClick = { onPlayTrack(video, videoTracks) },
                                onConvertOrExtract = { onConvertOrExtract(video) },
                                onShare = { onShareTrack(video) },
                                onDelete = { onDeleteTrack(video) },
                                onFetchEmbedPoster = { onFetchEmbedPoster(video) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 8.dp)
                            )
                        }
                    }
                }

                "All" -> {
                    if (sortedTracks.isEmpty()) {
                        item(key = "all_empty", contentType = "empty_notice") {
                            EmptyLibraryNotice(
                                message = "No media discovered yet. Tap Scan MediaStore or download from URL.",
                                onAction = onRescanMedia
                            )
                        }
                    } else {
                        if (videoTracks.isNotEmpty()) {
                            item(key = "all_videos_header", contentType = "section_header") {
                                Text(
                                    text = "Videos (${videoTracks.size})",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp)
                                )
                            }
                            items(
                                items = videoTracks,
                                key = { "lib_all_video_${it.id}" },
                                contentType = { "yt_video_card" }
                            ) { video ->
                                YouTubeStyleVideoCard(
                                    video = video,
                                    isCurrent = video.id == currentTrackId,
                                    smartMetadata = smartMetadataMap[video.id],
                                    onClick = { onPlayTrack(video, videoTracks) },
                                    onConvertOrExtract = { onConvertOrExtract(video) },
                                    onShare = { onShareTrack(video) },
                                    onDelete = { onDeleteTrack(video) },
                                    onFetchEmbedPoster = { onFetchEmbedPoster(video) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 8.dp)
                                )
                            }
                        }
                        if (audioTracks.isNotEmpty()) {
                            item(key = "all_music_header", contentType = "section_header") {
                                Text(
                                    text = "Music (${audioTracks.size})",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                                )
                            }
                            val musicRows = audioTracks.chunked(2)
                            itemsIndexed(
                                items = musicRows,
                                key = { idx, row -> "lib_all_music_row_${idx}_${row.first().id}" },
                                contentType = { _, _ -> "music_grid_row" }
                            ) { _, pair ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    pair.forEach { track ->
                                        BoxyMusicSquareCard(
                                            track = track,
                                            isCurrent = track.id == currentTrackId,
                                            onClick = { onPlayTrack(track, audioTracks) },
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

                "Songs" -> {
                    if (audioTracks.isEmpty()) {
                        item(key = "songs_empty", contentType = "empty_notice") {
                            EmptyLibraryNotice(
                                message = "No audio tracks discovered yet. Tap Scan MediaStore or download from URL.",
                                onAction = onRescanMedia
                            )
                        }
                    } else {
                        val songRows = audioTracks.chunked(2)
                        itemsIndexed(
                            items = songRows,
                            key = { idx, row -> "lib_song_row_${idx}_${row.first().id}" },
                            contentType = { _, _ -> "music_grid_row" }
                        ) { _, pair ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                pair.forEach { track ->
                                    BoxyMusicSquareCard(
                                        track = track,
                                        isCurrent = track.id == currentTrackId,
                                        onClick = { onPlayTrack(track, audioTracks) },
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

                "FLAC / Lossless" -> {
                    if (losslessTracks.isEmpty()) {
                        item(key = "lossless_empty", contentType = "empty_notice") {
                            EmptyLibraryNotice(
                                message = "No FLAC or WAV lossless tracks yet. Convert audio to FLAC in Craft.",
                                actionLabel = "Scan Media",
                                onAction = onRescanMedia
                            )
                        }
                    } else {
                        groupedTrackItems(
                            tracks = losslessTracks,
                            queueContext = losslessTracks,
                            currentTrackId = currentTrackId,
                            keyPrefix = "lib_lossless",
                            onPlayTrack = onPlayTrack,
                            onPlayNext = onPlayNext,
                            onAddToPlaylist = onAddToPlaylist,
                            onToggleLike = onToggleLike,
                            onConvertOrExtract = onConvertOrExtract,
                            onShowSongInfo = onShowSongInfo
                        )
                    }
                }

                "MP3 / M4A" -> {
                    if (mp3M4aTracks.isEmpty()) {
                        item(key = "mp3_empty", contentType = "empty_notice") {
                            EmptyLibraryNotice(
                                message = "No MP3, M4A, AAC, or Opus tracks found yet.",
                                actionLabel = "Scan Media",
                                onAction = onRescanMedia
                            )
                        }
                    } else {
                        groupedTrackItems(
                            tracks = mp3M4aTracks,
                            queueContext = mp3M4aTracks,
                            currentTrackId = currentTrackId,
                            keyPrefix = "lib_mp3",
                            onPlayTrack = onPlayTrack,
                            onPlayNext = onPlayNext,
                            onAddToPlaylist = onAddToPlaylist,
                            onToggleLike = onToggleLike,
                            onConvertOrExtract = onConvertOrExtract,
                            onShowSongInfo = onShowSongInfo
                        )
                    }
                }

                "Albums" -> {
                    if (albumRows.isEmpty()) {
                        item(key = "albums_empty", contentType = "empty_notice") {
                            EmptyLibraryNotice(
                                message = "No albums found yet. Scan device media or download tracks.",
                                onAction = onRescanMedia
                            )
                        }
                    } else {
                        itemsIndexed(
                            items = albumRows,
                            key = { idx, row -> "album_row_${idx}_${row.first().key}" },
                            contentType = { _, _ -> "album_grid_row" }
                        ) { _, pair ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                pair.forEach { (albumName, albumTracks) ->
                                    val rep = albumTracks.first()
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(16.dp))
                                            .clickable { onPlayTrack(rep, albumTracks) }
                                            .testTag("album_square_${albumName.lowercase().replace(" ", "_")}")
                                    ) {
                                        TrackArtwork(
                                            track = rep,
                                            cornerRadius = 16.dp,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .aspectRatio(1f)
                                        )
                                        Spacer(modifier = Modifier.height(7.dp))
                                        Text(
                                            text = albumName,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onBackground,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${cleanArtistLabel(rep)} • ${albumTracks.size} tracks",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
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
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ArtistsTabSection(
    tracks: List<MediaTrack>,
    artistArtworks: Map<String, String>,
    onSelectArtist: (String, List<MediaTrack>) -> Unit,
    onChangeArtistImage: (artistName: String, imageUri: Uri) -> Unit,
    onRequestPrefetchArtists: (List<String>) -> Unit,
    chipsSlot: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var query by remember { mutableStateOf("") }
    var sortAscending by remember { mutableStateOf(true) }
    var isGridMode by remember { mutableStateOf(true) }
    var pendingImageArtist by remember { mutableStateOf<String?>(null) }

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        val artist = pendingImageArtist
        pendingImageArtist = null
        if (uri != null && !artist.isNullOrBlank()) {
            onChangeArtistImage(artist, uri)
        }
    }

    val allArtists = remember(tracks, artistArtworks, sortAscending, query) {
        val grouped = tracks.groupBy { it.artist.trim().ifBlank { "Unknown Artist" } }
        val items = grouped.map { (name, list) ->
            val key = ArtistArtworkManager.normalizeArtistKey(name)
            val cached = artistArtworks[key]?.takeIf { File(it).exists() }
            val fallbackUri = list.firstNotNullOfOrNull { t ->
                t.artworkUriString?.takeIf { it.isNotBlank() }
            }
            ArtistGroupItem(
                name = name,
                tracks = list,
                cachedPhotoPath = cached,
                fallbackTrackArtUri = fallbackUri
            )
        }
        val filtered = if (query.isBlank()) {
            items
        } else {
            val q = query.trim().lowercase()
            items.filter { it.name.lowercase().contains(q) }
        }
        if (sortAscending) filtered.sortedBy { it.name.lowercase() }
        else filtered.sortedByDescending { it.name.lowercase() }
    }

    LaunchedEffect(allArtists.map { it.name }) {
        if (allArtists.isNotEmpty()) {
            onRequestPrefetchArtists(allArtists.map { it.name })
        }
    }

    val gridState = rememberLazyGridState()
    val listState = rememberLazyListState()
    var isFastScrolling by remember { mutableStateOf(false) }
    var fastScrollFraction by remember { mutableFloatStateOf(0f) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("artists_tab_content")
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp)
                .height(52.dp)
                .testTag("artists_search_pill")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = "Search artists",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 10.dp)
                )

                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (query.isEmpty()) {
                        Text(
                            text = "Search your music",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    BasicTextField(
                        value = query,
                        onValueChange = { query = it },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(
                            color = MaterialTheme.colorScheme.onSurface
                        ),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("artists_search_input")
                    )
                }

                if (query.isNotEmpty()) {
                    IconButton(onClick = { query = "" }) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Clear search",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    IconButton(
                        onClick = {
                            runCatching {
                                context.startActivity(
                                    Intent(Settings.ACTION_CAST_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                )
                            }
                        },
                        modifier = Modifier.testTag("artists_cast_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Cast,
                            contentDescription = "Cast media",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        chipsSlot?.invoke()

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            FilterChip(
                selected = true,
                onClick = { sortAscending = !sortAscending },
                label = {
                    Text(
                        text = if (sortAscending) "NAME ↑" else "NAME ↓",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = if (sortAscending) Icons.Rounded.ArrowUpward else Icons.Rounded.ArrowDownward,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                },
                shape = CircleShape,
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    selectedLabelColor = MaterialTheme.colorScheme.onSurface
                ),
                modifier = Modifier.testTag("artists_sort_chip")
            )

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "${allArtists.size} artists",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(end = 4.dp)
                )
                IconButton(
                    onClick = { isGridMode = !isGridMode },
                    modifier = Modifier.testTag("artists_layout_toggle_btn")
                ) {
                    Icon(
                        imageVector = if (isGridMode) Icons.Rounded.ViewList else Icons.Rounded.GridView,
                        contentDescription = if (isGridMode) "Switch to list view" else "Switch to grid view",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        if (allArtists.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (query.isBlank()) "No artists in your library yet." else "No artists matching \"$query\"",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                val trackHeightPx = with(LocalDensity.current) { maxHeight.toPx().coerceAtLeast(1f) }
                val thumbHeightDp = 44.dp
                val thumbHeightPx = with(LocalDensity.current) { thumbHeightDp.toPx() }

                val currentScrollFraction = if (isFastScrolling) {
                    fastScrollFraction
                } else {
                    val total = allArtists.size.coerceAtLeast(1)
                    val firstVis = if (isGridMode) gridState.firstVisibleItemIndex else listState.firstVisibleItemIndex
                    (firstVis.toFloat() / (total - 1).coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
                }

                if (isGridMode) {
                    LazyVerticalGrid(
                        state = gridState,
                        columns = GridCells.Fixed(2),
                        contentPadding = PaddingValues(start = 16.dp, end = 28.dp, top = 8.dp, bottom = 120.dp),
                        horizontalArrangement = Arrangement.spacedBy(18.dp),
                        verticalArrangement = Arrangement.spacedBy(20.dp),
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("artists_grid")
                    ) {
                        items(allArtists, key = { it.name }) { item ->
                            ArtistGridCard(
                                item = item,
                                onClick = { onSelectArtist(item.name, item.tracks) },
                                onChangeImage = {
                                    pendingImageArtist = item.name
                                    imagePickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                }
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        state = listState,
                        contentPadding = PaddingValues(start = 16.dp, end = 28.dp, top = 6.dp, bottom = 120.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("artists_list")
                    ) {
                        items(allArtists, key = { it.name }) { item ->
                            ArtistListRow(
                                item = item,
                                onClick = { onSelectArtist(item.name, item.tracks) },
                                onChangeImage = {
                                    pendingImageArtist = item.name
                                    imagePickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                }
                            )
                        }
                    }
                }

                if (allArtists.size >= 4) {
                    val usableHeight = (trackHeightPx - thumbHeightPx - 120f).coerceAtLeast(1f)
                    val thumbOffsetY = (currentScrollFraction * usableHeight).roundToInt()
                    val activeIndex = ((allArtists.lastIndex) * currentScrollFraction).roundToInt()
                        .coerceIn(0, allArtists.lastIndex)
                    val activeLetter = allArtists[activeIndex].name.firstOrNull()?.uppercaseChar()?.toString() ?: "#"

                    if (isFastScrolling) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            shadowElevation = 6.dp,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .offset { IntOffset(-132, (thumbOffsetY - 8).coerceAtLeast(0)) }
                                .size(54.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = activeLetter,
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .fillMaxHeight()
                            .width(26.dp)
                            .pointerInput(allArtists.size, isGridMode) {
                                detectVerticalDragGestures(
                                    onDragStart = { offset ->
                                        isFastScrolling = true
                                        val frac = (offset.y / usableHeight).coerceIn(0f, 1f)
                                        fastScrollFraction = frac
                                        val targetIdx = (frac * allArtists.lastIndex).roundToInt()
                                            .coerceIn(0, allArtists.lastIndex)
                                        scope.launch {
                                            if (isGridMode) gridState.scrollToItem(targetIdx)
                                            else listState.scrollToItem(targetIdx)
                                        }
                                    },
                                    onDragEnd = { isFastScrolling = false },
                                    onDragCancel = { isFastScrolling = false },
                                    onVerticalDrag = { change, _ ->
                                        change.consume()
                                        val frac = (change.position.y / usableHeight).coerceIn(0f, 1f)
                                        fastScrollFraction = frac
                                        val targetIdx = (frac * allArtists.lastIndex).roundToInt()
                                            .coerceIn(0, allArtists.lastIndex)
                                        scope.launch {
                                            if (isGridMode) gridState.scrollToItem(targetIdx)
                                            else listState.scrollToItem(targetIdx)
                                        }
                                    }
                                )
                            }
                            .testTag("artists_fast_scroll_track")
                    ) {
                        Surface(
                            shape = RoundedCornerShape(topStart = 12.dp, bottomStart = 12.dp),
                            color = if (isFastScrolling) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .offset { IntOffset(0, thumbOffsetY) }
                                .width(if (isFastScrolling) 10.dp else 6.dp)
                                .height(thumbHeightDp)
                        ) {}
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ArtistGridCard(
    item: ArtistGroupItem,
    onClick: () -> Unit,
    onChangeImage: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = onClick,
                onLongClick = { menuExpanded = true }
            ),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(0.9f)
                .aspectRatio(1f),
            contentAlignment = Alignment.Center
        ) {
            ArtistCircularAvatar(
                cachedPhotoPath = item.cachedPhotoPath,
                fallbackTrackArtUri = item.fallbackTrackArtUri,
                artistName = item.name,
                modifier = Modifier.fillMaxSize()
            )

            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(2.dp)
            ) {
                IconButton(onClick = { menuExpanded = true }) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.9f),
                        modifier = Modifier.size(32.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.MoreVert,
                                contentDescription = "Artist options for ${item.name}",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("Change artist image") },
                        leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
                        onClick = {
                            menuExpanded = false
                            onChangeImage()
                        }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = item.name,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
        Text(
            text = "${item.tracks.size} ${if (item.tracks.size == 1) "track" else "tracks"}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun ArtistListRow(
    item: ArtistGroupItem,
    onClick: () -> Unit,
    onChangeImage: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ArtistCircularAvatar(
                cachedPhotoPath = item.cachedPhotoPath,
                fallbackTrackArtUri = item.fallbackTrackArtUri,
                artistName = item.name,
                modifier = Modifier.size(54.dp)
            )
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${item.tracks.size} ${if (item.tracks.size == 1) "track" else "tracks"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Box {
                IconButton(onClick = { menuExpanded = true }) {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = "Artist options"
                    )
                }
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("Change artist image") },
                        leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
                        onClick = {
                            menuExpanded = false
                            onChangeImage()
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun ArtistCircularAvatar(
    cachedPhotoPath: String?,
    fallbackTrackArtUri: String?,
    artistName: String,
    modifier: Modifier = Modifier
) {
    val model: Any? = remember(cachedPhotoPath, fallbackTrackArtUri) {
        when {
            !cachedPhotoPath.isNullOrBlank() && File(cachedPhotoPath).exists() -> File(cachedPhotoPath)
            !fallbackTrackArtUri.isNullOrBlank() -> Uri.parse(fallbackTrackArtUri)
            else -> null
        }
    }

    var failedToLoad by remember(model) { mutableStateOf(false) }

    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceContainerHighest),
        contentAlignment = Alignment.Center
    ) {
        if (model != null && !failedToLoad) {
            val req = rememberSizedImageRequest(model, 140.dp)
            AsyncImage(
                model = req,
                contentDescription = artistName,
                contentScale = ContentScale.Crop,
                onError = { failedToLoad = true },
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Icon(
                imageVector = Icons.Rounded.Person,
                contentDescription = artistName,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                modifier = Modifier.fillMaxSize(0.46f)
            )
        }
    }
}

@Composable
private fun LibraryChevronRow(
    icon: ImageVector,
    title: String,
    count: Int,
    onClick: () -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick)
            .padding(vertical = 15.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.width(16.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (count > 0) {
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(end = 6.dp)
            )
        }
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun ActionPlaylistSquareCard(
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
    centerContent: @Composable () -> Unit
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = if (MaterialTheme.colorScheme.isLightScheme()) {
                MaterialTheme.colorScheme.surfaceContainerHigh
            } else {
                MaterialTheme.colorScheme.surfaceContainerLow
            },
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                centerContent()
            }
        }
        Spacer(modifier = Modifier.height(7.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun PlaylistSquareCard(
    playlist: PlaylistUi,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("playlist_card_${playlist.id}")
    ) {
        val safeCoverRes = safeDrawableResId(playlist.coverResId) ?: R.drawable.bg_cover_aurora
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(id = safeCoverRes),
                contentDescription = playlist.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = playlist.name,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        val videoCount = playlist.tracks.count { it.mediaType == MediaType.VIDEO }
        val audioCount = playlist.tracks.size - videoCount
        val countLabel = when {
            videoCount > 0 && audioCount > 0 -> "$audioCount audio • $videoCount video"
            videoCount > 0 -> "$videoCount ${if (videoCount == 1) "video" else "videos"}"
            else -> "$audioCount ${if (audioCount == 1) "track" else "tracks"}"
        }
        Text(
            text = countLabel,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
    }
}

@Composable
private fun LibraryDetailList(
    title: String,
    tracks: List<MediaTrack>,
    currentTrackId: String?,
    onBack: () -> Unit,
    onPlayTrack: (MediaTrack, List<MediaTrack>) -> Unit,
    onPlayNext: (MediaTrack) -> Unit,
    onAddToPlaylist: (MediaTrack) -> Unit,
    onToggleLike: (MediaTrack) -> Unit,
    onConvertOrExtract: (MediaTrack) -> Unit,
    onShowSongInfo: (MediaTrack) -> Unit = {},
    onRemoveTrack: ((MediaTrack) -> Unit)? = null,
    emptyActionLabel: String = "Scan MediaStore",
    onEmptyAction: (() -> Unit)? = null,
    trailingHeaderAction: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(bottom = 164.dp)
    ) {
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 12.dp, top = 10.dp, bottom = 10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OneCraftBackButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("library_detail_back_btn")
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    trailingHeaderAction?.invoke()
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontSize = 30.sp,
                        lineHeight = 36.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.7).sp
                    ),
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (tracks.isEmpty()) {
            item(key = "detail_empty", contentType = "empty_notice") {
                EmptyLibraryNotice(
                    message = "No tracks or videos in $title yet.",
                    actionLabel = emptyActionLabel,
                    onAction = onEmptyAction
                )
            }
        } else {
            groupedTrackItems(
                tracks = tracks,
                queueContext = tracks,
                currentTrackId = currentTrackId,
                keyPrefix = "detail_$title",
                onPlayTrack = onPlayTrack,
                onPlayNext = onPlayNext,
                onAddToPlaylist = onAddToPlaylist,
                onToggleLike = onToggleLike,
                onConvertOrExtract = onConvertOrExtract,
                onShowSongInfo = onShowSongInfo,
                onRemoveTrack = onRemoveTrack
            )
        }
    }
}

@Composable
private fun EmptyLibraryNotice(
    message: String,
    actionLabel: String = "Scan MediaStore",
    onAction: (() -> Unit)?
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 20.dp),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.glassSurfaceColor(0.76f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.glassBorderColor())
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Rounded.LibraryMusic,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(36.dp)
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (onAction != null) {
                Spacer(modifier = Modifier.height(12.dp))
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .clickable(onClick = onAction)
                ) {
                    Text(
                        text = actionLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }
            }
        }
    }
}

private fun sortTracks(
    tracks: List<MediaTrack>,
    option: LibrarySortOption,
    ascending: Boolean
): List<MediaTrack> {
    val sorted = when (option) {
        LibrarySortOption.DATE_ADDED -> tracks.sortedByDescending { it.id }
        LibrarySortOption.TITLE -> tracks.sortedBy { it.title.lowercase() }
        LibrarySortOption.PLAY_COUNT -> tracks.sortedByDescending { it.playCount }
    }
    return if (ascending) sorted.reversed() else sorted
}
