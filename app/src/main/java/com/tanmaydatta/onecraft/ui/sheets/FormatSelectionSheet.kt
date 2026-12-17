/*
 * OneCraft — Unified Offline Creative, Document & Media Suite
 * Copyright (C) 2025-2026 Tanmay Datta
 * Seal-style Granular Format Selection Sheet (PDF pages 1, 2, 4) with Subtitle picker,
 * Clip Video ranges, Suggested Best Merge, 2-column Audio/Video grids, HD thumbnail saver,
 * Spotify 30s inline preview, and Instagram multi-item Carousel Grid.
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.tanmaydatta.onecraft.ui.sheets

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import coil.compose.AsyncImage
import com.tanmaydatta.onecraft.data.model.DownloadFormatPreset
import com.tanmaydatta.onecraft.downloader.InspectedMediaFormats
import com.tanmaydatta.onecraft.downloader.InstagramCarouselEntry
import com.tanmaydatta.onecraft.downloader.SpotifyResolvedTrack
import com.tanmaydatta.onecraft.downloader.StreamFormatOption
import com.tanmaydatta.onecraft.downloader.UniversalLinkResolvers
import com.tanmaydatta.onecraft.ui.component.formatBytes
import com.tanmaydatta.onecraft.ui.component.formatDuration
import com.tanmaydatta.onecraft.ui.theme.TabularMonoTextStyle
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FormatSelectionSheet(
    rawUrl: String,
    onStartCustomDownload: (
        targetUrls: List<String>,
        customTitle: String?,
        preset: DownloadFormatPreset,
        customCommandFlags: String?
    ) -> Unit,
    onShowMessage: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var isLoading by remember(rawUrl) { mutableStateOf(true) }
    var errorMessage by remember(rawUrl) { mutableStateOf<String?>(null) }
    var inspected by remember(rawUrl) { mutableStateOf<InspectedMediaFormats?>(null) }
    var spotifyInfo by remember(rawUrl) { mutableStateOf<SpotifyResolvedTrack?>(null) }
    var igCarousel by remember(rawUrl) { mutableStateOf<List<InstagramCarouselEntry>>(emptyList()) }
    var selectedIgIds by remember(rawUrl) { mutableStateOf<Set<String>>(emptySet()) }

    var customTitle by remember(rawUrl) { mutableStateOf("") }
    var showRenameDialog by remember { mutableStateOf(false) }

    var selectedVideoId by remember(rawUrl) { mutableStateOf<String?>(null) }
    var selectedAudioIds by remember(rawUrl) { mutableStateOf<List<String>>(emptyList()) }
    var useSuggestedMerge by remember(rawUrl) { mutableStateOf(true) }

    var showSubtitleDialog by remember { mutableStateOf(false) }
    var selectedSubLangs by remember(rawUrl) { mutableStateOf<Set<String>>(emptySet()) }
    var embedSubtitles by remember(rawUrl) { mutableStateOf(true) }

    var clipEnabled by remember(rawUrl) { mutableStateOf(false) }
    var clipStartText by remember(rawUrl) { mutableStateOf("00:00:00") }
    var clipEndText by remember(rawUrl) { mutableStateOf("00:00:30") }

    var retryCounter by remember(rawUrl) { mutableStateOf(0) }
    var isPreviewPlaying by remember { mutableStateOf(false) }
    val previewPlayer = remember(context) { ExoPlayer.Builder(context).build() }
    DisposableEffect(previewPlayer) {
        onDispose { runCatching { previewPlayer.release() } }
    }

    LaunchedEffect(rawUrl, retryCounter) {
        isLoading = true
        errorMessage = null
        val trimmed = rawUrl.trim()
        when {
            UniversalLinkResolvers.isSpotifyUrl(trimmed) -> {
                val sp = UniversalLinkResolvers.resolveSpotifyPublic(trimmed).getOrNull()
                spotifyInfo = sp
                if (sp != null) {
                    customTitle = "${sp.title} - ${sp.artist}".trim(' ', '-')
                    UniversalLinkResolvers.inspectFormats(context, sp.searchFallbackUrl)
                        .onSuccess { fmt ->
                            inspected = fmt
                            selectedAudioIds = listOfNotNull(fmt.suggestedAudioId)
                            useSuggestedMerge = false
                        }
                        .onFailure { err -> errorMessage = err.message }
                } else {
                    errorMessage = "Could not resolve public Spotify metadata."
                }
            }
            UniversalLinkResolvers.isInstagramUrl(trimmed) -> {
                UniversalLinkResolvers.inspectInstagramCarousel(context, trimmed)
                    .onSuccess { items ->
                        igCarousel = items
                        selectedIgIds = items.map { it.id }.toSet()
                        if (items.size == 1) {
                            UniversalLinkResolvers.inspectFormats(context, trimmed).onSuccess { fmt ->
                                inspected = fmt
                                customTitle = fmt.title
                                selectedVideoId = fmt.suggestedVideoId
                                selectedAudioIds = listOfNotNull(fmt.suggestedAudioId)
                            }
                        } else if (items.isNotEmpty()) {
                            customTitle = items.first().title
                        }
                    }
                    .onFailure { err -> errorMessage = err.message }
            }
            else -> {
                UniversalLinkResolvers.inspectFormats(context, trimmed)
                    .onSuccess { fmt ->
                        inspected = fmt
                        customTitle = fmt.title
                        selectedVideoId = fmt.suggestedVideoId
                        selectedAudioIds = listOfNotNull(fmt.suggestedAudioId)
                        if (fmt.durationSec > 0L) {
                            clipEndText = formatHms(fmt.durationSec)
                        }
                    }
                    .onFailure { err ->
                        errorMessage = err.message ?: "Failed to inspect formats"
                    }
            }
        }
        isLoading = false
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp)
                .padding(bottom = 24.dp)
                .testTag("seal_format_selection_sheet"),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close format selection")
                }
                Text(
                    text = "Format selection",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = {
                        val fmt = inspected
                        if (igCarousel.size > 1) {
                            val chosen = igCarousel.filter { it.id in selectedIgIds }.map { it.url }
                            if (chosen.isEmpty()) {
                                onShowMessage("Select at least one carousel item")
                                return@Button
                            }
                            onStartCustomDownload(
                                chosen,
                                customTitle.takeIf { it.isNotBlank() },
                                DownloadFormatPreset.VIDEO_MP4_HIGH,
                                null
                            )
                            onDismiss()
                            return@Button
                        }

                        val targetUrl = fmt?.sourceUrl ?: spotifyInfo?.searchFallbackUrl ?: rawUrl.trim()
                        val audioOnly = selectedVideoId == null && selectedAudioIds.isNotEmpty() && !useSuggestedMerge
                        val firstAudioOpt = fmt?.audioFormats?.firstOrNull { it.formatId in selectedAudioIds }
                        val flags = buildString {
                            if (useSuggestedMerge && fmt?.suggestedVideoId != null && fmt.suggestedAudioId != null) {
                                append("-f ${fmt.suggestedVideoId}+${fmt.suggestedAudioId} ")
                                append("--merge-output-format mp4 ")
                            } else if (selectedVideoId != null && selectedAudioIds.isNotEmpty()) {
                                append("-f $selectedVideoId+${selectedAudioIds.joinToString("+")} ")
                                if (selectedAudioIds.size > 1) append("--audio-multistreams ")
                                append("--merge-output-format mp4 ")
                            } else if (selectedVideoId != null) {
                                append("-f $selectedVideoId ")
                                append("--merge-output-format mp4 ")
                            } else if (selectedAudioIds.isNotEmpty()) {
                                append("-f ${selectedAudioIds.joinToString("+")} ")
                                val targetAudioExt = if (firstAudioOpt?.ext == "m4a" || firstAudioOpt?.codecLabel == "AAC") "m4a" else "opus"
                                append("--extract-audio --audio-format $targetAudioExt ")
                            }
                            append("--embed-thumbnail --convert-thumbnails jpg --embed-metadata ")
                            append("--parse-metadata \"channel:%(meta_artist)s\" ")
                            if (selectedSubLangs.isNotEmpty()) {
                                append("--write-subs --sub-langs ${selectedSubLangs.joinToString(",")} ")
                                if (embedSubtitles) append("--embed-subs ")
                            }
                            if (clipEnabled && clipStartText.isNotBlank() && clipEndText.isNotBlank()) {
                                append("--download-sections \"*${clipStartText.trim()}-${clipEndText.trim()}\" ")
                            }
                        }.trim().takeIf { it.isNotBlank() }

                        onStartCustomDownload(
                            listOf(targetUrl),
                            customTitle.takeIf { it.isNotBlank() },
                            if (audioOnly) DownloadFormatPreset.AUDIO_OPUS_HIGH else DownloadFormatPreset.VIDEO_MP4_HIGH,
                            flags
                        )
                        onDismiss()
                    },
                    enabled = !isLoading && (inspected != null || igCarousel.isNotEmpty()),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier.testTag("format_sheet_download_btn")
                ) {
                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Download", fontWeight = FontWeight.Bold)
                }
            }

            if (isLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator()
                        Text(
                            text = "Inspecting available streams via yt-dlp...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else if (errorMessage != null && inspected == null && igCarousel.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Could not inspect streams",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = errorMessage!!,
                            style = MaterialTheme.typography.bodySmall
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { retryCounter++ },
                                shape = CircleShape,
                                modifier = Modifier.testTag("format_sheet_retry_btn")
                            ) {
                                Text("Retry Inspection")
                            }
                            OutlinedButton(
                                onClick = {
                                    onStartCustomDownload(
                                        listOf(rawUrl.trim()),
                                        customTitle.takeIf { it.isNotBlank() },
                                        DownloadFormatPreset.VIDEO_MP4_HIGH,
                                        null
                                    )
                                    onDismiss()
                                },
                                shape = CircleShape,
                                modifier = Modifier.testTag("format_sheet_direct_download_btn")
                            ) {
                                Text("Direct Download")
                            }
                        }
                    }
                }
            } else {
                spotifyInfo?.let { sp ->
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = Color(0xFF1DB954).copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, Color(0xFF1DB954).copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            sp.artworkUrl?.let { art ->
                                AsyncImage(
                                    model = art,
                                    contentDescription = "Spotify artwork",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(56.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = sp.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${sp.artist} • Account-free Spotify Resolve",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (!sp.previewAudioUrl.isNullOrBlank()) {
                                IconButton(
                                    onClick = {
                                        if (isPreviewPlaying) {
                                            previewPlayer.pause()
                                            isPreviewPlaying = false
                                        } else {
                                            previewPlayer.setMediaItem(MediaItem.fromUri(sp.previewAudioUrl))
                                            previewPlayer.prepare()
                                            previewPlayer.play()
                                            isPreviewPlaying = true
                                        }
                                    }
                                ) {
                                    Icon(
                                        imageVector = if (isPreviewPlaying) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                        contentDescription = "Play 30 second preview",
                                        tint = Color(0xFF1DB954)
                                    )
                                }
                            }
                            sp.artworkUrl?.let { art ->
                                IconButton(
                                    onClick = {
                                        scope.launch {
                                            UniversalLinkResolvers.saveThumbnailToPictures(
                                                context = context,
                                                imageUrl = art,
                                                title = sp.title,
                                                cropSquare = true
                                            ).onSuccess(onShowMessage).onFailure {
                                                onShowMessage("Cover save failed: ${it.message}")
                                            }
                                        }
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Image,
                                        contentDescription = "Save 1:1 HD cover art"
                                    )
                                }
                            }
                        }
                    }
                }

                if (igCarousel.size > 1) {
                    Text(
                        text = "INSTAGRAM CAROUSEL (${selectedIgIds.size}/${igCarousel.size} selected)",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        igCarousel.chunked(2).forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                pair.forEach { entry ->
                                    val checked = entry.id in selectedIgIds
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = if (checked) {
                                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                                        } else {
                                            MaterialTheme.colorScheme.surfaceContainerHigh
                                        },
                                        border = BorderStroke(
                                            1.dp,
                                            if (checked) MaterialTheme.colorScheme.primary else Color.Transparent
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(16.dp))
                                            .clickable {
                                                selectedIgIds = if (checked) selectedIgIds - entry.id else selectedIgIds + entry.id
                                            }
                                    ) {
                                        Column(modifier = Modifier.padding(10.dp)) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(92.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(Color.Black.copy(alpha = 0.25f))
                                            ) {
                                                entry.thumbnailUrl?.let { thumb ->
                                                    AsyncImage(
                                                        model = thumb,
                                                        contentDescription = entry.title,
                                                        contentScale = ContentScale.Crop,
                                                        modifier = Modifier.matchParentSize()
                                                    )
                                                }
                                                if (checked) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.CheckCircle,
                                                        contentDescription = "Selected",
                                                        tint = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier
                                                            .align(Alignment.TopEnd)
                                                            .padding(6.dp)
                                                            .size(20.dp)
                                                    )
                                                }
                                            }
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Text(
                                                text = "#${entry.index} • ${if (entry.isVideo) "Video" else "Photo"}",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                }
                                if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }

                inspected?.let { fmt ->
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(width = 104.dp, height = 64.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color.Black.copy(alpha = 0.3f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    fmt.thumbnailUrl?.let { thumb ->
                                        AsyncImage(
                                            model = thumb,
                                            contentDescription = "Media thumbnail",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.matchParentSize()
                                        )
                                    }
                                    if (fmt.durationSec > 0L) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = Color.Black.copy(alpha = 0.72f),
                                            modifier = Modifier
                                                .align(Alignment.BottomEnd)
                                                .padding(4.dp)
                                        ) {
                                            Text(
                                                text = formatDuration(fmt.durationSec * 1000L),
                                                style = TabularMonoTextStyle.copy(fontSize = 10.sp),
                                                color = Color.White,
                                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                            )
                                        }
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = customTitle.ifBlank { fmt.title },
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = fmt.uploader,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { showRenameDialog = true },
                                    shape = CircleShape,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Rename")
                                }
                                if (!fmt.thumbnailUrl.isNullOrBlank()) {
                                    OutlinedButton(
                                        onClick = {
                                            scope.launch {
                                                UniversalLinkResolvers.saveThumbnailToPictures(
                                                    context = context,
                                                    imageUrl = fmt.thumbnailUrl,
                                                    title = customTitle.ifBlank { fmt.title },
                                                    cropSquare = false
                                                ).onSuccess(onShowMessage).onFailure {
                                                    onShowMessage("Thumbnail save failed: ${it.message}")
                                                }
                                            }
                                        },
                                        shape = CircleShape,
                                        modifier = Modifier.weight(1.2f)
                                    ) {
                                        Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Save HD Thumb")
                                    }
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { showSubtitleDialog = true },
                            enabled = fmt.subtitleLanguages.isNotEmpty(),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Subtitles, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (selectedSubLangs.isEmpty()) {
                                    "Subtitles (${fmt.subtitleLanguages.size})"
                                } else {
                                    "Subs: ${selectedSubLangs.joinToString(",")}"
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        OutlinedButton(
                            onClick = { clipEnabled = !clipEnabled },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.ContentCut, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (clipEnabled) "Clip: ON" else "Clip video")
                        }
                    }

                    AnimatedVisibility(visible = clipEnabled) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedTextField(
                                    value = clipStartText,
                                    onValueChange = { clipStartText = it },
                                    label = { Text("Start (HH:MM:SS)") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = clipEndText,
                                    onValueChange = { clipEndText = it },
                                    label = { Text("End (HH:MM:SS)") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    Text(
                        text = "Suggested",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (useSuggestedMerge) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                        border = BorderStroke(
                            1.2.dp,
                            if (useSuggestedMerge) MaterialTheme.colorScheme.primary else Color.Transparent
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable {
                                useSuggestedMerge = true
                                selectedVideoId = fmt.suggestedVideoId
                                selectedAudioIds = listOfNotNull(fmt.suggestedAudioId)
                            }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Best Quality Merge",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = fmt.suggestedSummary,
                                    style = TabularMonoTextStyle.copy(fontSize = 11.sp),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (useSuggestedMerge) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "Selected",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }

                    if (fmt.audioFormats.isNotEmpty()) {
                        val effectiveAudioIds = if (useSuggestedMerge) {
                            listOfNotNull(fmt.suggestedAudioId)
                        } else {
                            selectedAudioIds
                        }
                        Text(
                            text = "Audio (${effectiveAudioIds.size} selected — tap multiple for dual-audio merge)",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FormatGridTwoColumn(
                            options = fmt.audioFormats,
                            isSelected = { it.formatId in effectiveAudioIds },
                            onToggle = { opt ->
                                useSuggestedMerge = false
                                selectedAudioIds = if (opt.formatId in selectedAudioIds) {
                                    selectedAudioIds - opt.formatId
                                } else {
                                    (selectedAudioIds + opt.formatId).takeLast(2)
                                }
                            }
                        )
                    }

                    if (fmt.videoOnlyFormats.isNotEmpty()) {
                        val effectiveVideoId = if (useSuggestedMerge) fmt.suggestedVideoId else selectedVideoId
                        Text(
                            text = "Video (no audio)",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FormatGridTwoColumn(
                            options = fmt.videoOnlyFormats,
                            isSelected = { effectiveVideoId == it.formatId },
                            onToggle = { opt ->
                                useSuggestedMerge = false
                                selectedVideoId = if (selectedVideoId == opt.formatId) null else opt.formatId
                            }
                        )
                    }

                    if (fmt.combinedFormats.isNotEmpty()) {
                        Text(
                            text = "Video + Audio (Single Stream)",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FormatGridTwoColumn(
                            options = fmt.combinedFormats,
                            isSelected = { !useSuggestedMerge && selectedVideoId == it.formatId && selectedAudioIds.isEmpty() },
                            onToggle = { opt ->
                                useSuggestedMerge = false
                                selectedVideoId = opt.formatId
                                selectedAudioIds = emptyList()
                            }
                        )
                    }
                }
            }
        }
    }

    if (showRenameDialog) {
        var draft by remember(customTitle) { mutableStateOf(customTitle) }
        AlertDialog(
            onDismissRequest = { showRenameDialog = false },
            title = { Text("Rename download", fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    label = { Text("Output title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        customTitle = draft.trim()
                        showRenameDialog = false
                    },
                    shape = CircleShape
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showRenameDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showSubtitleDialog && inspected != null) {
        var subQuery by remember { mutableStateOf("") }
        val entries = remember(inspected, subQuery) {
            inspected!!.subtitleLanguages.entries.filter { (code, name) ->
                subQuery.isBlank() ||
                    code.contains(subQuery, ignoreCase = true) ||
                    name.contains(subQuery, ignoreCase = true)
            }
        }
        AlertDialog(
            onDismissRequest = { showSubtitleDialog = false },
            title = { Text("Subtitle languages", fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = subQuery,
                        onValueChange = { subQuery = it },
                        placeholder = { Text("Search language (e.g. en, ja, hi)") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Embed subtitles into container", style = MaterialTheme.typography.bodySmall)
                        Switch(checked = embedSubtitles, onCheckedChange = { embedSubtitles = it })
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 260.dp)
                            .verticalScroll(rememberScrollState())
                    ) {
                        entries.forEach { (code, name) ->
                            val checked = code in selectedSubLangs
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        selectedSubLangs = if (checked) selectedSubLangs - code else selectedSubLangs + code
                                    }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = checked,
                                    onCheckedChange = {
                                        selectedSubLangs = if (checked) selectedSubLangs - code else selectedSubLangs + code
                                    }
                                )
                                Text(
                                    text = "$name ($code)",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = { showSubtitleDialog = false }, shape = CircleShape) {
                    Text("Done")
                }
            }
        )
    }
}

@Composable
private fun FormatGridTwoColumn(
    options: List<StreamFormatOption>,
    isSelected: (StreamFormatOption) -> Boolean,
    onToggle: (StreamFormatOption) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        options.chunked(2).forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                pair.forEach { opt ->
                    val selected = isSelected(opt)
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (selected) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                        border = BorderStroke(
                            1.dp,
                            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onToggle(opt) }
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = if (opt.isAudioOnly) Icons.Rounded.AudioFile else Icons.Rounded.Videocam,
                                    contentDescription = null,
                                    tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = opt.resolutionLabel,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = "${opt.ext.uppercase()} • ${opt.codecLabel}${opt.language?.let { " • $it" } ?: ""}",
                                style = TabularMonoTextStyle.copy(fontSize = 10.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = buildString {
                                    append("#${opt.formatId}")
                                    if (opt.fileSizeBytes > 0L) append(" • ${formatBytes(opt.fileSizeBytes)}")
                                },
                                style = TabularMonoTextStyle.copy(fontSize = 10.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
            }
        }
    }
}

private fun formatHms(totalSeconds: Long): String {
    val s = totalSeconds.coerceAtLeast(0L)
    val h = s / 3600L
    val m = (s % 3600L) / 60L
    val sec = s % 60L
    return "%02d:%02d:%02d".format(h, m, sec)
}
