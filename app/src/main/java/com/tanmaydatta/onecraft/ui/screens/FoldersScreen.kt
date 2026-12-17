/*
 * OneCraft — Unified Offline-First Media & Creative Suite
 * Copyright (C) 2025-2026 Tanmay Datta
 * OpenTune-themed local media folder browser screen.
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.tanmaydatta.onecraft.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.tanmaydatta.onecraft.data.model.MediaTrack
import com.tanmaydatta.onecraft.ui.component.GroupedTrackRow
import com.tanmaydatta.onecraft.ui.component.OneCraftSubScreenHeader
import com.tanmaydatta.onecraft.ui.component.formatBytes
import com.tanmaydatta.onecraft.ui.component.groupedCardShape
import com.tanmaydatta.onecraft.ui.theme.TabularMonoTextStyle
import com.tanmaydatta.onecraft.ui.theme.glassBorderColor
import com.tanmaydatta.onecraft.ui.theme.oneCraftDividerColor

@Composable
fun FoldersScreen(
    tracks: List<MediaTrack>,
    currentTrackId: String?,
    onPlayTrack: (MediaTrack, List<MediaTrack>) -> Unit,
    onPlayNext: (MediaTrack) -> Unit,
    onToggleLike: (MediaTrack) -> Unit,
    onAddToPlaylist: (MediaTrack) -> Unit,
    onShowSongInfo: (MediaTrack) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedFolder by rememberSaveable { mutableStateOf<String?>(null) }

    BackHandler {
        if (selectedFolder != null) {
            selectedFolder = null
        } else {
            onBack()
        }
    }

    val groupedFolders = remember(tracks) {
        tracks
            .groupBy { it.folderPath.trimEnd('/').ifBlank { "Internal Storage" } }
            .entries
            .sortedBy { it.key.lowercase() }
    }

    Surface(
        modifier = modifier
            .fillMaxSize()
            .testTag("folders_screen"),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            OneCraftSubScreenHeader(
                title = selectedFolder?.substringAfterLast('/')?.ifBlank { selectedFolder } ?: "Folders",
                subtitle = if (selectedFolder != null) selectedFolder else "${groupedFolders.size} media folders",
                onBack = { if (selectedFolder != null) selectedFolder = null else onBack() },
                backTestTag = "folders_back_btn"
            )

            if (selectedFolder == null) {
                if (groupedFolders.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            text = "No folders found yet. Tap Scan Local Media from Library or the + dock.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.glassBorderColor()),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    groupedFolders.forEachIndexed { idx, (folder, folderTracks) ->
                                        val totalBytes = folderTracks.sumOf { it.sizeBytes }
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .minimumInteractiveComponentSize()
                                                .clickable { selectedFolder = folder }
                                                .padding(horizontal = 16.dp, vertical = 14.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Folder,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(22.dp)
                                            )
                                            Spacer(modifier = Modifier.width(14.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = folder.substringAfterLast('/').ifBlank { folder },
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = "${folderTracks.size} items • ${formatBytes(totalBytes)}",
                                                    style = TabularMonoTextStyle,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Icon(
                                                imageVector = Icons.Rounded.ChevronRight,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        if (idx < groupedFolders.lastIndex) {
                                            HorizontalDivider(
                                                thickness = 0.5.dp,
                                                color = MaterialTheme.colorScheme.oneCraftDividerColor(),
                                                modifier = Modifier.padding(start = 52.dp, end = 16.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                val folderTracks = remember(tracks, selectedFolder) {
                    tracks.filter {
                        it.folderPath.trimEnd('/').ifBlank { "Internal Storage" } == selectedFolder
                    }
                }
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (folderTracks.isNotEmpty()) {
                        item {
                            FilledTonalButton(
                                onClick = { onPlayTrack(folderTracks.first(), folderTracks) },
                                shape = CircleShape,
                                modifier = Modifier.padding(bottom = 10.dp)
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Play folder (${folderTracks.size})")
                            }
                        }
                    }
                    itemsIndexed(folderTracks, key = { _, it -> it.id }) { index, track ->
                        GroupedTrackRow(
                            track = track,
                            isCurrent = track.id == currentTrackId,
                            shape = groupedCardShape(index, folderTracks.size),
                            showDivider = index < folderTracks.lastIndex,
                            onClick = { onPlayTrack(track, folderTracks) },
                            onPlayNext = { onPlayNext(track) },
                            onAddToPlaylist = { onAddToPlaylist(track) },
                            onToggleLike = { onToggleLike(track) },
                            onShowInfo = { onShowSongInfo(track) }
                        )
                    }
                }
            }
        }
    }
}
