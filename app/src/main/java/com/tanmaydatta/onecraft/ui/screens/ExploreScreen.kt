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
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Compare
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.DeveloperBoard
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.DonutLarge
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MovieFilter
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Transform
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import com.tanmaydatta.onecraft.ui.components.OneCraftGlassIconPill
import com.tanmaydatta.onecraft.ui.components.formatBytes
import com.tanmaydatta.onecraft.ui.components.groupedCardShape
import com.tanmaydatta.onecraft.ui.glass.GlassFeel
import com.tanmaydatta.onecraft.ui.glass.LocalOneCraftHaptics
import com.tanmaydatta.onecraft.ui.glass.glassPressScale
import com.tanmaydatta.onecraft.ui.glass.oneCraftGlassSurface
import com.tanmaydatta.onecraft.ui.studio.CraftStudioTool
import com.tanmaydatta.onecraft.ui.theme.TabularMonoTextStyle
import com.tanmaydatta.onecraft.ui.theme.glassBorderColor
import com.tanmaydatta.onecraft.ui.theme.glassSurfaceColor

private data class ExploreGradientCardModel(
    val id: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val startColor: Color,
    val endColor: Color,
    val testTag: String
)

/**
 * OneCraft Explore & Craft Studio workbench combining all 8 ArtCraft creative & document suites
 * with fast Seal/yt-dlp URL downloading, Codec Radar, 10-Band EQ, and live transfer queues.
 */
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
                subtitle = "Video → Opus • FLAC • M4A • MP3",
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
                subtitle = "HW AV1 • HEVC • VP9 • Opus",
                icon = Icons.Rounded.DeveloperBoard,
                startColor = Color(0xFF06B6D4),
                endColor = Color(0xFF164E63),
                testTag = "explore_card_codecs"
            ),
            ExploreGradientCardModel(
                id = "eq",
                title = "10-Band EQ",
                subtitle = "Bass Boost • Virtualizer • Presets",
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
        contentPadding = PaddingValues(bottom = 164.dp)
    ) {
        // Clean BitChord-style Explore Header: bold left-aligned title + circular top-right glass action pills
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
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.weight(1f)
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

        // Quick Local Mixes Pills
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
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.HighQuality,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "$label ($count)",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
            }
        }

        // Media Discovery, URL Downloader & Diagnostics
        item(key = "explore_media_label", contentType = "section_header") {
            Text(
                text = "MEDIA DISCOVERY & DIAGNOSTICS",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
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
                            OneCraftGradientTile(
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
                        if (rowCards.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        // Active Downloads Queue
        if (downloads.isNotEmpty()) {
            item(key = "explore_dl_header", contentType = "section_header") {
                Text(
                    text = "DOWNLOAD QUEUE (${downloads.size})",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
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

        // Conversion History Section
        if (conversionJobs.isNotEmpty()) {
            item(key = "explore_conv_header", contentType = "section_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "CONVERSION HISTORY (${conversionJobs.size})",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    if (failedCount > 0) {
                        FilledTonalButton(
                            onClick = onRetryFailedConversions,
                            shape = CircleShape,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                            modifier = Modifier.height(32.dp)
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Retry ($failedCount)", style = MaterialTheme.typography.labelSmall)
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                    if (finishedCount > 0) {
                        OutlinedButton(
                            onClick = onClearFinishedConversions,
                            shape = CircleShape,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier.height(32.dp)
                        ) {
                            Icon(Icons.Rounded.DeleteSweep, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Clear", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }

            itemsIndexed(
                items = conversionJobs,
                key = { _, job -> "exp_conv_${job.id}" },
                contentType = { _, _ -> "conversion_row" }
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

/**
 * BitChord signature vibrant gradient card with tilted (-15°) corner icon artwork.
 */
@Composable
fun OneCraftGradientTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    startColor: Color,
    endColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(18.dp)
    val haptics = LocalOneCraftHaptics.current
    Box(
        modifier = modifier
            .height(98.dp)
            .glassPressScale(pressedScale = 0.95f, feelOnPress = null)
            .clip(shape)
            .background(
                Brush.linearGradient(colors = listOf(startColor, endColor))
            )
            .clickable {
                haptics.play(GlassFeel.Tap)
                onClick()
            }
    ) {
        // Tilted (-15°) corner artwork emblem matching BitChord Explore & Search cards
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = Color.White.copy(alpha = 0.22f),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .offset(x = 10.dp, y = 12.dp)
                .rotate(-15f)
                .size(58.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.92f),
                    modifier = Modifier.size(30.dp)
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                color = Color.White.copy(alpha = 0.88f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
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
    val shape = remember(index, total) { groupedCardShape(index, total) }
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = shape,
        color = MaterialTheme.colorScheme.glassSurfaceColor(0.78f),
        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.glassBorderColor())
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = when (task.status) {
                        JobStatus.COMPLETED -> Icons.Rounded.CheckCircle
                        JobStatus.FAILED -> Icons.Rounded.ErrorOutline
                        else -> Icons.Rounded.Download
                    },
                    contentDescription = null,
                    tint = when (task.status) {
                        JobStatus.COMPLETED -> Color(0xFF10B981)
                        JobStatus.FAILED -> MaterialTheme.colorScheme.error
                        else -> MaterialTheme.colorScheme.primary
                    },
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = task.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val statusDetail = when (task.status) {
                        JobStatus.COMPLETED -> "Completed"
                        JobStatus.FAILED -> task.errorMessage ?: "Failed"
                        JobStatus.RUNNING -> listOfNotNull(task.speedLabel, task.etaLabel).joinToString(" • ").ifBlank { "${(task.progress * 100).toInt()}%" }
                        JobStatus.QUEUED -> "Queued"
                    }
                    Text(
                        text = "${task.preset.label} • $statusDetail",
                        style = TabularMonoTextStyle,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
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
            if (task.status == JobStatus.RUNNING || task.status == JobStatus.QUEUED) {
                LinearProgressIndicator(
                    progress = { task.progress.coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(CircleShape)
                )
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
    val shape = remember(index, total) { groupedCardShape(index, total) }
    val icon = when (job.type) {
        ConversionType.PHOTO_COMPRESS -> Icons.Rounded.Image
        ConversionType.VIDEO_COMPRESS -> Icons.Rounded.Videocam
        ConversionType.AUDIO_EXTRACT -> Icons.Rounded.AudioFile
    }
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = shape,
        color = MaterialTheme.colorScheme.glassSurfaceColor(0.76f),
        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.glassBorderColor())
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.8f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = job.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = job.detailLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (job.status == JobStatus.COMPLETED && job.sizeAfterBytes > 0L) {
                    val savedText = if (job.sizeBeforeBytes > 0L) {
                        "${formatBytes(job.sizeBeforeBytes)} → ${formatBytes(job.sizeAfterBytes)}"
                    } else {
                        formatBytes(job.sizeAfterBytes)
                    }
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                    ) {
                        Text(
                            text = savedText,
                            style = TabularMonoTextStyle.copy(fontSize = 10.sp),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }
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
