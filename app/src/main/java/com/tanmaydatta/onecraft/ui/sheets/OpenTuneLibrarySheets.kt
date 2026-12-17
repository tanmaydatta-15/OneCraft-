/*
 * OneCraft — OpenTune Playlist, Song Info & Poster Lookup Sheets
 * Copyright (C) 2025-2026 Tanmay Datta
 * Refactored to OpenTune spring ModalBottomSheet & ui.component utilities.
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.tanmaydatta.onecraft.ui.sheets

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.ImageSearch
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.compose.SubcomposeAsyncImage
import com.tanmaydatta.onecraft.R
import com.tanmaydatta.onecraft.data.local.SmartMetadataCacheEntity
import com.tanmaydatta.onecraft.data.model.MediaTrack
import com.tanmaydatta.onecraft.data.model.MediaType
import com.tanmaydatta.onecraft.data.model.PlaylistUi
import com.tanmaydatta.onecraft.metadata.AudioMetadataEngine
import com.tanmaydatta.onecraft.metadata.SmartTitleCleaner
import com.tanmaydatta.onecraft.metadata.SongDetailedMetadata
import com.tanmaydatta.onecraft.ui.component.OpenTuneModalSheet
import com.tanmaydatta.onecraft.ui.component.TrackArtwork
import com.tanmaydatta.onecraft.ui.component.formatBytes
import com.tanmaydatta.onecraft.ui.component.formatDuration
import com.tanmaydatta.onecraft.ui.component.rememberSizedImageRequest
import com.tanmaydatta.onecraft.ui.component.safeDrawableResId
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.launch

private enum class PlaylistMediaFilter(val label: String) {
    ALL("All"),
    AUDIO("Audio"),
    VIDEO("Videos")
}

@Composable
fun CreatePlaylistDialog(
    onDismiss: () -> Unit,
    onCreate: (String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Playlist") },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Playlist name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Button(
                onClick = { onCreate(name.ifBlank { "My Playlist" }) },
                shape = CircleShape
            ) {
                Text("Create")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun AddToPlaylistDialog(
    track: MediaTrack,
    playlists: List<PlaylistUi>,
    onDismiss: () -> Unit,
    onSelectPlaylist: (Long) -> Unit,
    onCreateNewPlaylist: (String) -> Unit
) {
    var newName by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add \"${track.title}\"") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                playlists.forEach { playlist ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectPlaylist(playlist.id) }
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.PlaylistAdd, contentDescription = null)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(playlist.name, style = MaterialTheme.typography.titleSmall)
                        }
                    }
                }
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    label = { Text("Or create new playlist") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            if (newName.isNotBlank()) {
                Button(onClick = { onCreateNewPlaylist(newName) }) {
                    Text("Create & Add")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@Composable
fun PlaylistEditorSheet(
    editingPlaylist: PlaylistUi?,
    allTracks: List<MediaTrack>,
    onSave: (playlistId: Long?, name: String, orderedTrackIds: List<String>) -> Unit,
    onDelete: ((PlaylistUi) -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    var playlistName by remember(editingPlaylist?.id) {
        mutableStateOf(editingPlaylist?.name.orEmpty())
    }
    var searchQuery by remember { mutableStateOf("") }
    var mediaFilter by remember { mutableStateOf(PlaylistMediaFilter.ALL) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val selectedTrackIds = remember(editingPlaylist?.id) {
        mutableStateListOf<String>().apply {
            editingPlaylist?.tracks?.forEach { add(it.id) }
        }
    }

    val trackById = remember(allTracks) { allTracks.associateBy { it.id } }
    val selectedTracks = selectedTrackIds.mapNotNull { trackById[it] }

    val filteredLibraryTracks = remember(allTracks, searchQuery, mediaFilter) {
        val q = searchQuery.trim().lowercase()
        allTracks.filter { track ->
            val typeMatch = when (mediaFilter) {
                PlaylistMediaFilter.ALL -> true
                PlaylistMediaFilter.AUDIO -> track.mediaType == MediaType.AUDIO
                PlaylistMediaFilter.VIDEO -> track.mediaType == MediaType.VIDEO
            }
            val queryMatch = q.isEmpty() ||
                track.title.lowercase().contains(q) ||
                track.artist.lowercase().contains(q) ||
                track.album.lowercase().contains(q)
            typeMatch && queryMatch
        }
    }

    OpenTuneModalSheet(
        onDismiss = onDismiss,
        modifier = Modifier.testTag("playlist_editor_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (editingPlaylist == null) "Create Playlist" else "Edit Playlist",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = cs.onSurface
                    )
                    Text(
                        text = "Mix audio tracks & videos • Saved to local library",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant
                    )
                }
                if (editingPlaylist != null && onDelete != null) {
                    IconButton(
                        onClick = { showDeleteConfirm = true },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("playlist_editor_delete_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Delete playlist",
                            tint = cs.error
                        )
                    }
                }
            }

            OutlinedTextField(
                value = playlistName,
                onValueChange = { playlistName = it },
                label = { Text("Playlist name") },
                placeholder = { Text("e.g., Night Drive, Music Videos, Focus Mix") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("playlist_editor_name_input")
            )

            if (selectedTracks.isNotEmpty()) {
                val audioCount = selectedTracks.count { it.mediaType == MediaType.AUDIO }
                val videoCount = selectedTracks.count { it.mediaType == MediaType.VIDEO }
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = cs.surfaceContainerLow,
                    border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = "SELECTED ORDER (${selectedTracks.size} • $audioCount audio, $videoCount video)",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = cs.primary,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
                        )
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 156.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            itemsIndexed(selectedTracks, key = { _, item -> "sel_${item.id}" }) { index, track ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(cs.surfaceContainerHigh.copy(alpha = 0.65f))
                                        .padding(start = 10.dp, end = 2.dp, top = 2.dp, bottom = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = if (track.mediaType == MediaType.VIDEO) Icons.Rounded.Videocam else Icons.Rounded.MusicNote,
                                        contentDescription = null,
                                        tint = cs.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "${index + 1}. ${track.title}",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(
                                        onClick = {
                                            if (index > 0) {
                                                val moved = selectedTrackIds.removeAt(index)
                                                selectedTrackIds.add(index - 1, moved)
                                            }
                                        },
                                        enabled = index > 0,
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move up", modifier = Modifier.size(17.dp))
                                    }
                                    IconButton(
                                        onClick = {
                                            if (index < selectedTrackIds.lastIndex) {
                                                val moved = selectedTrackIds.removeAt(index)
                                                selectedTrackIds.add(index + 1, moved)
                                            }
                                        },
                                        enabled = index < selectedTrackIds.lastIndex,
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move down", modifier = Modifier.size(17.dp))
                                    }
                                    IconButton(
                                        onClick = { selectedTrackIds.remove(track.id) },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(Icons.Rounded.Close, contentDescription = "Remove from playlist", modifier = Modifier.size(17.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PlaylistMediaFilter.entries.forEach { filter ->
                    FilterChip(
                        selected = mediaFilter == filter,
                        onClick = { mediaFilter = filter },
                        label = { Text(filter.label) },
                        shape = CircleShape,
                        modifier = Modifier.testTag("playlist_filter_${filter.name.lowercase()}")
                    )
                }
            }

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Filter audio tracks & videos...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = if (searchQuery.isNotEmpty()) {
                    {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear filter")
                        }
                    }
                } else null,
                singleLine = true,
                shape = CircleShape,
                modifier = Modifier.fillMaxWidth()
            )

            if (filteredLibraryTracks.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = cs.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (allTracks.isEmpty()) {
                            "No local audio or video files in Library yet. You can still save an empty playlist and add items later."
                        } else {
                            "No matching tracks or videos."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 120.dp, max = 260.dp),
                    contentPadding = PaddingValues(vertical = 2.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    itemsIndexed(filteredLibraryTracks, key = { _, item -> "lib_${item.id}" }) { _, track ->
                        val isSelected = track.id in selectedTrackIds
                        val toggleSelection = {
                            if (isSelected) selectedTrackIds.remove(track.id)
                            else selectedTrackIds.add(track.id)
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) {
                                cs.primaryContainer.copy(alpha = 0.35f)
                            } else {
                                cs.surfaceContainerLow
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { toggleSelection() }
                                .testTag("playlist_pick_${track.id}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val fallbackArt = safeDrawableResId(track.artworkResId)
                                    ?: if (track.mediaType == MediaType.VIDEO) R.drawable.bg_cover_horizon
                                    else R.drawable.bg_cover_midnight
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(cs.surfaceContainerHigh),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (!track.artworkUriString.isNullOrBlank()) {
                                        val req = rememberSizedImageRequest(track.artworkUriString, 40.dp)
                                        AsyncImage(
                                            model = req,
                                            contentDescription = track.title,
                                            contentScale = ContentScale.Crop,
                                            error = painterResource(id = fallbackArt),
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else {
                                        Image(
                                            painter = painterResource(id = fallbackArt),
                                            contentDescription = track.title,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = track.title,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${if (track.mediaType == MediaType.VIDEO) "Video" else "Audio"} • ${track.artist}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = cs.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Checkbox(checked = isSelected, onCheckedChange = { toggleSelection() })
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.4f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    shape = CircleShape,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Text("Cancel")
                }
                Button(
                    onClick = {
                        val finalName = playlistName.trim().ifBlank { "My Playlist" }
                        onSave(editingPlaylist?.id, finalName, selectedTrackIds.toList())
                    },
                    enabled = playlistName.isNotBlank() || editingPlaylist != null,
                    shape = CircleShape,
                    modifier = Modifier
                        .weight(1.4f)
                        .height(48.dp)
                        .testTag("playlist_editor_save_btn")
                ) {
                    Text(
                        text = if (editingPlaylist == null) "Create (${selectedTrackIds.size})" else "Save Changes",
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }

    if (showDeleteConfirm && editingPlaylist != null && onDelete != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete \"${editingPlaylist.name}\"?") },
            text = { Text("This removes the playlist from your library database. Your local audio and video files will not be deleted.") },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDelete(editingPlaylist)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = cs.error,
                        contentColor = cs.onError
                    )
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
fun SongInfoBottomSheet(
    track: MediaTrack,
    onEditTags: (SongDetailedMetadata?) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    var details by remember(track.id, track.dateModified) { mutableStateOf<SongDetailedMetadata?>(null) }
    var isLoading by remember(track.id, track.dateModified) { mutableStateOf(true) }

    LaunchedEffect(track.id, track.dateModified) {
        isLoading = true
        details = AudioMetadataEngine.inspectTrack(context, track)
        isLoading = false
    }

    OpenTuneModalSheet(
        onDismiss = onDismiss,
        modifier = Modifier.testTag("song_info_bottom_sheet")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TrackArtwork(
                    track = track,
                    sizeDp = 64.dp,
                    cornerRadius = 14.dp
                )
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Song info",
                        style = MaterialTheme.typography.labelMedium,
                        color = cs.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = details?.fileName ?: track.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        color = cs.onSurface
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Folder,
                            contentDescription = null,
                            tint = cs.onSurfaceVariant,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = details?.storageLocation ?: track.folderPath.ifBlank { "Internal Storage" },
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            HorizontalDivider(
                modifier = Modifier.padding(vertical = 12.dp),
                color = cs.outlineVariant.copy(alpha = 0.5f)
            )

            if (isLoading && details == null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(strokeWidth = 2.5.dp)
                }
            } else {
                val info = details
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    SongInfoSectionCard(icon = Icons.Rounded.Tag, title = "Metadata tags") {
                        val t = info?.tags
                        InfoSpecRow("Title", t?.title.orEmpty().ifBlank { track.title })
                        InfoSpecRow("Album", t?.album.orEmpty().ifBlank { track.album })
                        InfoSpecRow("Artist", t?.artist.orEmpty().ifBlank { track.artist })
                        InfoSpecRow("Album-Artist", t?.albumArtist.orEmpty().ifBlank { "—" })
                        InfoSpecRow("Composer", t?.composer.orEmpty().ifBlank { "—" })
                        InfoSpecRow("Genre", t?.genre.orEmpty().ifBlank { "—" })
                        InfoSpecRow("Lyricist", t?.lyricist.orEmpty().ifBlank { "—" })
                        InfoSpecRow("Track number", t?.trackNumber.orEmpty().ifBlank { "—" })
                        InfoSpecRow("Disc number", t?.discNumber.orEmpty().ifBlank { "—" })
                        InfoSpecRow("Year", t?.year.orEmpty().ifBlank { "—" })
                        InfoSpecRow("Comment", t?.comment.orEmpty().ifBlank { "—" })
                    }

                    SongInfoSectionCard(icon = Icons.Rounded.GraphicEq, title = "Technical audio specs") {
                        InfoSpecRow("Duration", formatDuration(info?.durationMs ?: track.durationMs))
                        InfoSpecRow("Bitrate", info?.bitrateKbps?.let { "$it kbps" } ?: "—")
                        InfoSpecRow("Sample rate", info?.sampleRateHz?.let { "$it Hz" } ?: "—")
                        InfoSpecRow("Bits per sample", info?.bitsPerSample?.let { "$it-bit" } ?: "—")
                        InfoSpecRow("Format", info?.formatLabel.orEmpty().ifBlank { "—" })
                        InfoSpecRow("Encoding", info?.encodingLabel.orEmpty().ifBlank { "—" })
                        InfoSpecRow("Channels", info?.channelsLabel.orEmpty().ifBlank { "Stereo" })
                        InfoSpecRow("Size", formatBytes(info?.sizeBytes ?: track.sizeBytes))
                    }

                    SongInfoSectionCard(icon = Icons.Rounded.History, title = "Playback history") {
                        InfoSpecRow("Date added to library", formatTimestamp(info?.dateAddedMs ?: track.dateAdded))
                        InfoSpecRow("Date modified", formatTimestamp(info?.dateModifiedMs ?: track.dateModified))
                        InfoSpecRow(
                            "Date last played",
                            if ((info?.dateLastPlayedMs ?: track.lastPlayedAt) > 0L) {
                                formatTimestamp(info?.dateLastPlayedMs ?: track.lastPlayedAt)
                            } else "Never played"
                        )
                        InfoSpecRow("Played count", "${info?.playCount ?: track.playCount} plays")
                    }

                    Spacer(modifier = Modifier.height(4.dp))
                }
            }

            HorizontalDivider(
                modifier = Modifier.padding(top = 10.dp),
                color = cs.outlineVariant.copy(alpha = 0.5f)
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = { onEditTags(details) },
                    shape = CircleShape,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("song_info_edit_tags_btn")
                ) {
                    Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("EDIT TAGS", fontWeight = FontWeight.SemiBold)
                }
                Button(
                    onClick = onDismiss,
                    shape = CircleShape,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("song_info_done_btn")
                ) {
                    Text("DONE", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun SongInfoSectionCard(
    icon: ImageVector,
    title: String,
    content: @Composable () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = cs.surfaceContainer,
        border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(icon, contentDescription = null, tint = cs.primary, modifier = Modifier.size(18.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = cs.onSurface
                )
            }
            content()
        }
    }
}

@Composable
private fun InfoSpecRow(label: String, value: String) {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = cs.onSurfaceVariant,
            modifier = Modifier.weight(0.42f)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium,
            color = cs.onSurface,
            modifier = Modifier.weight(0.58f)
        )
    }
}

private fun formatTimestamp(ms: Long): String {
    if (ms <= 0L) return "—"
    return runCatching {
        SimpleDateFormat("MMM d, yyyy • h:mm a", Locale.getDefault()).format(Date(ms))
    }.getOrDefault("—")
}

@Composable
fun FetchEmbedPosterDialog(
    track: MediaTrack,
    existingMetadata: SmartMetadataCacheEntity?,
    onSearchWikipedia: suspend (String) -> SmartMetadataCacheEntity?,
    onApplyAndEmbed: (MediaTrack, SmartMetadataCacheEntity) -> Unit,
    onDismiss: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val cs = MaterialTheme.colorScheme
    var query by remember(track.id) {
        mutableStateOf(
            existingMetadata?.matchedTitle?.takeIf { it.isNotBlank() && existingMetadata.source != "YOUTUBE" }
                ?: SmartTitleCleaner.clean(track.title, track.artist)
        )
    }
    var previewResult by remember(track.id) { mutableStateOf(existingMetadata) }
    var isSearching by remember(track.id) { mutableStateOf(false) }
    var errorMessage by remember(track.id) { mutableStateOf<String?>(null) }

    fun runLookup(targetQuery: String) {
        val trimmed = targetQuery.trim()
        if (trimmed.length < 2) {
            errorMessage = "Enter at least 2 characters to search Wikipedia."
            return
        }
        scope.launch {
            isSearching = true
            errorMessage = null
            val res = runCatching { onSearchWikipedia(trimmed) }.getOrNull()
            isSearching = false
            if (res != null) {
                previewResult = res
            } else {
                errorMessage = "No Wikipedia match found for \"$trimmed\". Try a shorter movie/show title."
            }
        }
    }

    LaunchedEffect(track.id) {
        if (previewResult == null || previewResult?.extract.isNullOrBlank()) {
            if (query.trim().length >= 2) {
                runLookup(query)
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("fetch_embed_poster_dialog"),
        icon = {
            Icon(imageVector = Icons.Rounded.ImageSearch, contentDescription = null, tint = cs.primary)
        },
        title = {
            Text(text = "Fetch & Embed Poster", fontWeight = FontWeight.Bold)
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Search Wikipedia/Wikimedia to fetch a poster & summary for \"${track.title}\". Applying updates the local cache and embeds cover art for MP4/MKV files.",
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )

                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text("Title or Franchise") },
                    placeholder = { Text("e.g. Avengers: Endgame, Doraemon") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { runLookup(query) }),
                    trailingIcon = {
                        IconButton(
                            onClick = { runLookup(query) },
                            enabled = !isSearching,
                            modifier = Modifier.testTag("poster_dialog_search_btn")
                        ) {
                            Icon(Icons.Rounded.Search, contentDescription = "Search Wikipedia")
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("poster_dialog_query_input")
                )

                if (isSearching) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Searching Wikipedia...",
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant
                        )
                    }
                }

                errorMessage?.let { err ->
                    Text(text = err, style = MaterialTheme.typography.bodySmall, color = cs.error)
                }

                previewResult?.let { match ->
                    val posterModel: Any? = remember(match) {
                        match.localPosterPath?.takeIf { it.isNotBlank() }?.let { File(it) }?.takeIf { it.exists() }
                            ?: match.originalImageUrl?.takeIf { it.isNotBlank() }
                            ?: match.posterUrl?.takeIf { it.isNotBlank() }
                    }
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = cs.surfaceContainerHigh,
                        border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.25f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(width = 74.dp, height = 104.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(cs.surfaceContainerHighest),
                                contentAlignment = Alignment.Center
                            ) {
                                if (posterModel != null) {
                                    val req = rememberSizedImageRequest(data = posterModel, targetSizeDp = 104.dp)
                                    SubcomposeAsyncImage(
                                        model = req,
                                        contentDescription = match.matchedTitle,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.Public,
                                        contentDescription = null,
                                        tint = cs.onSurfaceVariant
                                    )
                                }
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = match.matchedTitle,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = cs.onSurface,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (match.description.isNotBlank()) {
                                    Surface(shape = CircleShape, color = cs.primaryContainer) {
                                        Text(
                                            text = match.description,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = cs.onPrimaryContainer,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                if (match.extract.isNotBlank()) {
                                    Text(
                                        text = match.extract,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = cs.onSurfaceVariant,
                                        maxLines = 4,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val chosen = previewResult ?: return@Button
                    onApplyAndEmbed(track, chosen)
                    onDismiss()
                },
                enabled = previewResult != null && !isSearching,
                modifier = Modifier.testTag("poster_dialog_apply_btn")
            ) {
                Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Apply & Embed")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
