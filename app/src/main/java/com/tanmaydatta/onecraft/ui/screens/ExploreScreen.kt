/*
 * OneCraft — OpenTune Explore Workbench & Craft Studio Launcher
 * Copyright (C) 2025-2026 Tanmay Datta
 * Adapted with OpenTune (justshivv/Opentune, GPL-3.0) cards, Outfit typography,
 * Liquid Glass pills, and grouped transfer queues.
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.tanmaydatta.onecraft.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.DeveloperBoard
import androidx.compose.material.icons.rounded.DonutLarge
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.MovieFilter
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Scanner
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Slideshow
import androidx.compose.material.icons.rounded.Transform
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tanmaydatta.onecraft.R
import com.tanmaydatta.onecraft.data.model.ConversionJobUi
import com.tanmaydatta.onecraft.data.model.ConversionType
import com.tanmaydatta.onecraft.data.model.DownloadTaskUi
import com.tanmaydatta.onecraft.data.model.JobStatus
import com.tanmaydatta.onecraft.data.model.MediaSource
import com.tanmaydatta.onecraft.data.model.MediaTrack
import com.tanmaydatta.onecraft.ui.component.OneCraftGlassIconPill
import com.tanmaydatta.onecraft.ui.component.formatBytes
import com.tanmaydatta.onecraft.ui.component.groupedCardShape
import com.tanmaydatta.onecraft.ui.studio.CraftStudioTool
import com.tanmaydatta.onecraft.ui.theme.GlassFeel
import com.tanmaydatta.onecraft.ui.theme.LocalOneCraftHaptics
import com.tanmaydatta.onecraft.ui.theme.TabularMonoTextStyle
import com.tanmaydatta.onecraft.ui.theme.glassBorderColor
import com.tanmaydatta.onecraft.ui.theme.glassPressScale
import com.tanmaydatta.onecraft.ui.theme.oneCraftGlassSurface

private data class ExploreGradientCardModel(
    val id: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val startColor: Color,
    val endColor: Color,
    val testTag: String
)

@Composable
fun ExploreScreen(
    tracks: List<MediaTrack>,
    conversionJobs: List<ConversionJobUi>,
    downloads: List<DownloadTaskUi>,
    onOpenCraftStudio: (CraftStudioTool) -> Unit,
    onOpenPhotoConverter: () -> Unit,
    onOpenVideoCompressor: () -> Unit,
    onOpenAudioExtractor: () -> Unit,
    onOpenDownloader: () -> Unit,
    onOpenBrowserDownloader: () -> Unit = {},
    onOpenCodecDiagnostics: () -> Unit,
    onOpenStorageAnalytics: () -> Unit = {},
    onOpenEqualizer: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenCustomizeDock: () -> Unit = {},
    onPlayTrack: (MediaTrack, List<MediaTrack>) -> Unit,
    onRetryDownload: (DownloadTaskUi) -> Unit,
    onDismissDownload: (String) -> Unit,
    onRetryFailedConversions: () -> Unit,
    onClearFinishedConversions: () -> Unit,
    onLogoClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val failedCount = remember(conversionJobs) {
        conversionJobs.count { it.status == JobStatus.FAILED }
    }
    val finishedCount = remember(conversionJobs) {
        conversionJobs.count { it.status == JobStatus.COMPLETED || it.status == JobStatus.FAILED }
    }
    val losslessTracks = remember(tracks) {
        tracks.filter { t ->
            val u = t.uriString.lowercase()
            val m = t.mimeType.lowercase()
            u.endsWith(".flac") || u.endsWith(".wav") || u.endsWith(".opus") || m.contains("flac") || m.contains("wav")
        }
    }
    val likedTracks = remember(tracks) { tracks.filter { it.isLiked } }
    val downloadedTracks = remember(tracks) { tracks.filter { it.source == MediaSource.DOWNLOADED } }

    val mediaEngineCards = remember {
        listOf(
            ExploreGradientCardModel(
                id = "video_converter",
                title = "Video Converter",
                subtitle = "MP4 • MKV • WebM • HEVC • AV1 • Trim",
                icon = Icons.Rounded.MovieFilter,
                startColor = Color(0xFF0EA5E9),
                endColor = Color(0xFF1D4ED8),
                testTag = "explore_card_video_converter"
            ),
            ExploreGradientCardModel(
                id = "audio_extractor",
                title = "Audio Extractor",
                subtitle = "Video -> Opus • FLAC • M4A • MP3",
                icon = Icons.Rounded.AudioFile,
                startColor = Color(0xFF10B981),
                endColor = Color(0xFF065F46),
                testTag = "explore_card_audio_extractor"
            ),
            ExploreGradientCardModel(
                id = "photo_converter",
                title = "Photo Converter",
                subtitle = "Batch WebP • JPEG • PNG compress",
                icon = Icons.Rounded.Image,
                startColor = Color(0xFFEC4899),
                endColor = Color(0xFF9D174D),
                testTag = "explore_card_photo_converter"
            ),
            ExploreGradientCardModel(
                id = "browser",
                title = "Web Browser",
                subtitle = "Play & sniff video • Rename & save",
                icon = Icons.Rounded.Public,
                startColor = Color(0xFFF24E42),
                endColor = Color(0xFF991B1B),
                testTag = "explore_card_browser"
            ),
            ExploreGradientCardModel(
                id = "download",
                title = "URL Fast Fetch",
                subtitle = "NewPipe + yt-dlp • MP4 / MKV / Audio",
                icon = Icons.Rounded.Download,
                startColor = Color(0xFFF59E0B),
                endColor = Color(0xFFB45309),
                testTag = "convert_card_download"
            ),
            ExploreGradientCardModel(
                id = "codecs",
                title = "Codec Radar",
                subtitle = "HW AV1 • HEVC • VP9 • HDR",
                icon = Icons.Rounded.DeveloperBoard,
                startColor = Color(0xFF06B6D4),
                endColor = Color(0xFF164E63),
                testTag = "explore_card_codecs"
            ),
            ExploreGradientCardModel(
                id = "eq",
                title = "15-Band EQ & AutoEq",
                subtitle = "Tone Matrix • Remix • Reverb • DAC",
                icon = Icons.Rounded.GraphicEq,
                startColor = Color(0xFF8B5CF6),
                endColor = Color(0xFF4C1D95),
                testTag = "explore_card_eq"
            ),
            ExploreGradientCardModel(
                id = "storage_analytics",
                title = "Storage Analytics",
                subtitle = "Charts • Media, Docs & Temp Cache",
                icon = Icons.Rounded.DonutLarge,
                startColor = Color(0xFF14B8A6),
                endColor = Color(0xFF0F766E),
                testTag = "explore_card_storage_analytics"
            )
        )
    }

    val craftStudioCards = remember {
        listOf(
            Triple("PdfCraft Studio", Icons.Rounded.PictureAsPdf, CraftStudioTool.PDF_CRAFT),
            Triple("WordCraft Docs", Icons.Rounded.Description, CraftStudioTool.WORD_CRAFT),
            Triple("GridCraft Sheet", Icons.Rounded.GridOn, CraftStudioTool.GRID_CRAFT),
            Triple("DeckCraft Slides", Icons.Rounded.Slideshow, CraftStudioTool.DECK_CRAFT),
            Triple("ScanCraft OCR", Icons.Rounded.Scanner, CraftStudioTool.SCAN_CRAFT),
            Triple("NoteCraft Ink", Icons.Rounded.EditNote, CraftStudioTool.NOTE_CRAFT)
        )
    }

    val moods = remember(tracks, losslessTracks, likedTracks, downloadedTracks) {
        listOf(
            Triple("Lossless Vault", losslessTracks.size, losslessTracks.ifEmpty { tracks }),
            Triple("Liked Mix", likedTracks.size, likedTracks.ifEmpty { tracks }),
            Triple("yt-dlp Captures", downloadedTracks.size, downloadedTracks.ifEmpty { tracks }),
            Triple("All Shuffle", tracks.size, tracks.shuffled())
        )
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("explore_screen"),
        contentPadding = PaddingValues(bottom = 172.dp)
    ) {
        item(key = "explore_header", contentType = "header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 18.dp, end = 14.dp, top = 14.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.explore_title),
                    style = MaterialTheme.typography.displaySmall,
                    fontWeight = FontWeight.Bold,
                    color = cs.onBackground,
                    modifier = Modifier
                        .weight(1f)
                        .clickable(onClick = onLogoClick)
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OneCraftGlassIconPill(
                        icon = Icons.Rounded.Tune,
                        contentDescription = "Customize Studio Dock",
                        onClick = onOpenCustomizeDock,
                        modifier = Modifier.testTag("explore_customize_dock_btn")
                    )
                    OneCraftGlassIconPill(
                        icon = Icons.Rounded.Download,
                        contentDescription = stringResource(R.string.action_download),
                        onClick = onOpenDownloader,
                        modifier = Modifier.testTag("explore_quick_dl_btn")
                    )
                    OneCraftGlassIconPill(
                        icon = Icons.Rounded.Settings,
                        contentDescription = stringResource(R.string.action_settings),
                        onClick = onOpenSettings,
                        modifier = Modifier.testTag("explore_settings_btn")
                    )
                }
            }
        }

        if (tracks.isNotEmpty()) {
            item(key = "explore_mixes", contentType = "mix_chips") {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(moods, key = { it.first }) { (label, count, list) ->
                        val haptics = LocalOneCraftHaptics.current
                        Box(
                            modifier = Modifier
                                .glassPressScale(pressedScale = 0.94f, feelOnPress = null)
                                .oneCraftGlassSurface(shape = CircleShape, elevated = true)
                                .clickable {
                                    haptics.play(GlassFeel.Tap)
                                    list.firstOrNull()?.let { onPlayTrack(it, list) }
                                }
                                .testTag("explore_mood_${label.lowercase().replace(" ", "_")}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.HighQuality,
                                    contentDescription = null,
                                    tint = cs.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "$label ($count)",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = cs.onSurface
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
            }
        }

        item(key = "explore_media_label", contentType = "section_header") {
            Text(
                text = "MEDIA ENGINES & DIAGNOSTICS",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = cs.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )
        }

        item(key = "explore_media_grid", contentType = "gradient_grid") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                mediaEngineCards.chunked(2).forEach { rowCards ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowCards.forEach { card ->
                            OpenTuneGradientTile(
                                title = card.title,
                                subtitle = card.subtitle,
                                icon = card.icon,
                                startColor = card.startColor,
                                endColor = card.endColor,
                                onClick = {
                                    when (card.id) {
                                        "video_converter" -> onOpenVideoCompressor()
                                        "audio_extractor" -> onOpenAudioExtractor()
                                        "photo_converter" -> onOpenPhotoConverter()
                                        "browser" -> onOpenBrowserDownloader()
                                        "download" -> onOpenDownloader()
                                        "codecs" -> onOpenCodecDiagnostics()
                                        "eq" -> onOpenEqualizer()
                                        "storage_analytics" -> onOpenStorageAnalytics()
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag(card.testTag)
                            )
                        }
                        if (rowCards.size == 1) Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }

        item(key = "explore_studio_label", contentType = "section_header") {
            Text(
                text = "CRAFT STUDIO WORKBENCH",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = cs.onSurfaceVariant,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 18.dp, bottom = 8.dp)
            )
        }

        item(key = "explore_studio_row") {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(craftStudioCards, key = { it.third.name }) { (title, icon, tool) ->
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = cs.surfaceContainerLow,
                        border = BorderStroke(0.5.dp, cs.glassBorderColor()),
                        modifier = Modifier
                            .glassPressScale(pressedScale = 0.95f, feelOnPress = null)
                            .clip(RoundedCornerShape(18.dp))
                            .clickable { onOpenCraftStudio(tool) }
                            .testTag("explore_studio_${tool.name.lowercase()}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(icon, contentDescription = null, tint = cs.primary, modifier = Modifier.size(20.dp))
                            Text(
                                text = title,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = cs.onSurface
                            )
                        }
                    }
                }
            }
        }

        if (downloads.isNotEmpty()) {
            item(key = "explore_dl_header", contentType = "section_header") {
                Text(
                    text = "DOWNLOAD QUEUE (${downloads.size})",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = cs.onSurfaceVariant,
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 8.dp)
                )
            }
            itemsIndexed(
                items = downloads,
                key = { _, task -> "exp_dl_${task.id}" },
                contentType = { _, _ -> "download_row" }
            ) { index, task ->
                ExploreDownloadRow(
                    task = task,
                    index = index,
                    total = downloads.size,
                    onRetry = { onRetryDownload(task) },
                    onDismiss = { onDismissDownload(task.id) },
                    modifier = Modifier.padding(
                        start = 16.dp,
                        end = 16.dp,
                        bottom = if (index < downloads.lastIndex) 2.dp else 0.dp
                    )
                )
            }
        }

        if (conversionJobs.isNotEmpty()) {
            item(key = "explore_conv_header", contentType = "section_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "CONVERSIONS (${conversionJobs.size})",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = cs.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    if (failedCount > 0) {
                        OutlinedButton(
                            onClick = onRetryFailedConversions,
                            shape = CircleShape,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Retry Failed", style = MaterialTheme.typography.labelMedium)
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                    if (finishedCount > 0) {
                        FilledTonalButton(
                            onClick = onClearFinishedConversions,
                            shape = CircleShape,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                        ) {
                            Icon(Icons.Rounded.DeleteSweep, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Clear", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
            itemsIndexed(
                items = conversionJobs,
                key = { _, job -> "exp_job_${job.id}" }
            ) { index, job ->
                ExploreConversionRow(
                    job = job,
                    index = index,
                    total = conversionJobs.size,
                    modifier = Modifier.padding(
                        start = 16.dp,
                        end = 16.dp,
                        bottom = if (index < conversionJobs.lastIndex) 2.dp else 0.dp
                    )
                )
            }
        }
    }
}

@Composable
private fun OpenTuneGradientTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    startColor: Color,
    endColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalOneCraftHaptics.current
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = Color.Transparent,
        modifier = modifier
            .height(106.dp)
            .glassPressScale(pressedScale = 0.96f, feelOnPress = null)
            .clip(RoundedCornerShape(22.dp))
            .clickable {
                haptics.play(GlassFeel.Tap)
                onClick()
            }
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.linearGradient(listOf(startColor, endColor)))
                .padding(14.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.22f),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(56.dp)
                    .offset(x = 8.dp, y = 8.dp)
                    .rotate(-12f)
            )
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(22.dp)
                )
                Column {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.85f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun ExploreDownloadRow(
    task: DownloadTaskUi,
    index: Int,
    total: Int,
    onRetry: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        shape = groupedCardShape(index, total),
        color = cs.surfaceContainerLow,
        border = BorderStroke(0.5.dp, cs.glassBorderColor()),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = when (task.status) {
                    JobStatus.COMPLETED -> Icons.Rounded.CheckCircle
                    JobStatus.FAILED -> Icons.Rounded.ErrorOutline
                    else -> Icons.Rounded.Download
                },
                contentDescription = null,
                tint = when (task.status) {
                    JobStatus.COMPLETED -> Color(0xFF10B981)
                    JobStatus.FAILED -> cs.error
                    else -> cs.primary
                },
                modifier = Modifier.size(22.dp)
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val statusLabel = when (task.status) {
                    JobStatus.QUEUED -> "Queued • ${task.preset.label}"
                    JobStatus.RUNNING -> buildString {
                        append("${(task.progress * 100).toInt()}%")
                        task.speedLabel?.let { append(" • $it") }
                        task.etaLabel?.let { append(" • ETA $it") }
                    }
                    JobStatus.PAUSED -> "Paused • ${(task.progress * 100).toInt()}%"
                    JobStatus.COMPLETED -> "Completed • ${task.formatBadge ?: task.preset.extension.uppercase()}"
                    JobStatus.FAILED -> task.errorMessage ?: "Download failed"
                }
                Text(
                    text = statusLabel,
                    style = TabularMonoTextStyle.copy(fontSize = 11.sp),
                    color = if (task.status == JobStatus.FAILED) cs.error else cs.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (task.status == JobStatus.RUNNING || task.status == JobStatus.PAUSED) {
                    LinearProgressIndicator(
                        progress = { task.progress.coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(CircleShape)
                    )
                }
            }
            if (task.status == JobStatus.FAILED) {
                IconButton(onClick = onRetry) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Retry download")
                }
            }
            IconButton(onClick = onDismiss) {
                Icon(Icons.Rounded.Close, contentDescription = "Dismiss download")
            }
        }
    }
}

@Composable
private fun ExploreConversionRow(
    job: ConversionJobUi,
    index: Int,
    total: Int,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        shape = groupedCardShape(index, total),
        color = cs.surfaceContainerLow,
        border = BorderStroke(0.5.dp, cs.glassBorderColor()),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = when (job.type) {
                    ConversionType.PHOTO_COMPRESS -> Icons.Rounded.Image
                    ConversionType.VIDEO_COMPRESS -> Icons.Rounded.MovieFilter
                    ConversionType.AUDIO_EXTRACT -> Icons.Rounded.Transform
                },
                contentDescription = null,
                tint = cs.primary,
                modifier = Modifier.size(22.dp)
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = job.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val sizeLabel = if (job.status == JobStatus.COMPLETED && job.sizeAfterBytes > 0L) {
                    "${formatBytes(job.sizeBeforeBytes)} -> ${formatBytes(job.sizeAfterBytes)}"
                } else {
                    job.detailLabel
                }
                Text(
                    text = "${job.status.name} • $sizeLabel",
                    style = TabularMonoTextStyle.copy(fontSize = 11.sp),
                    color = if (job.status == JobStatus.FAILED) cs.error else cs.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (job.status == JobStatus.RUNNING) {
                    LinearProgressIndicator(
                        progress = { job.progress.coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(CircleShape)
                    )
                }
            }
        }
    }
}
