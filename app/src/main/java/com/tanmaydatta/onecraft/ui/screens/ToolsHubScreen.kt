/*
 * OneCraft — Dedicated Offline Tools Hub Tab
 * Copyright (C) 2025-2026 Tanmay Datta
 * Frosted glass grid of 1-tap working tools: Video Converter, Audio Extractor/Converter,
 * Image Converter & Compressor, Downloads Manager, Scan to PDF, 15-Band Equalizer,
 * Codec Radar, and Storage Analytics.
 */
package com.tanmaydatta.onecraft.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.DeveloperBoard
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.MovieFilter
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

private data class ToolHubCard(
    val id: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val testTag: String,
    val onClick: () -> Unit,
)

@Composable
fun ToolsHubScreen(
    activeDownloadsCount: Int,
    contentPadding: PaddingValues,
    onOpenVideoConverter: () -> Unit,
    onOpenAudioExtractor: () -> Unit,
    onOpenPhotoConverter: () -> Unit,
    onOpenDownloadsManager: () -> Unit,
    onOpenScanToPdf: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onOpenCodecRadar: () -> Unit,
    onOpenStorageAnalytics: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val cards = remember(activeDownloadsCount) {
        listOf(
            ToolHubCard(
                id = "video_converter",
                title = "Video Converter",
                subtitle = "MP4, MKV, WebM · trim & FPS",
                icon = Icons.Rounded.MovieFilter,
                testTag = "tool_card_video_converter",
                onClick = onOpenVideoConverter,
            ),
            ToolHubCard(
                id = "audio_extractor",
                title = "Audio Extractor",
                subtitle = "Extract & convert MP3/M4A",
                icon = Icons.Rounded.AudioFile,
                testTag = "tool_card_audio_extractor",
                onClick = onOpenAudioExtractor,
            ),
            ToolHubCard(
                id = "image_converter",
                title = "Image Converter",
                subtitle = "Convert, resize & compress",
                icon = Icons.Rounded.Image,
                testTag = "tool_card_image_converter",
                onClick = onOpenPhotoConverter,
            ),
            ToolHubCard(
                id = "downloads",
                title = "Downloads",
                subtitle = if (activeDownloadsCount > 0) "$activeDownloadsCount active job${if (activeDownloadsCount == 1) "" else "s"}" else "Manage saved media",
                icon = Icons.Rounded.Download,
                testTag = "tool_card_downloads",
                onClick = onOpenDownloadsManager,
            ),
            ToolHubCard(
                id = "scan_pdf",
                title = "Scan to PDF",
                subtitle = "Auto-crop & offline OCR",
                icon = Icons.Rounded.DocumentScanner,
                testTag = "tool_card_scan_pdf",
                onClick = onOpenScanToPdf,
            ),
            ToolHubCard(
                id = "equalizer",
                title = "15-Band Equalizer",
                subtitle = "DSP, bass boost & presets",
                icon = Icons.Rounded.Equalizer,
                testTag = "tool_card_equalizer",
                onClick = onOpenEqualizer,
            ),
            ToolHubCard(
                id = "codec_radar",
                title = "Codec Radar",
                subtitle = "Hardware & AV1/HEVC probe",
                icon = Icons.Rounded.DeveloperBoard,
                testTag = "tool_card_codec_radar",
                onClick = onOpenCodecRadar,
            ),
            ToolHubCard(
                id = "storage_analytics",
                title = "Storage Analytics",
                subtitle = "Disk usage & cache cleaner",
                icon = Icons.Rounded.Storage,
                testTag = "tool_card_storage_analytics",
                onClick = onOpenStorageAnalytics,
            ),
        )
    }

    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        modifier = modifier
            .fillMaxSize()
            .testTag("tools_hub_screen"),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 8.dp,
            bottom = contentPadding.calculateBottomPadding() + 16.dp,
        ),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(span = { GridItemSpan(2) }, key = "header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Tools",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = cs.onBackground,
                    )
                    Text(
                        text = "100% offline media, PDF & audio utilities",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant,
                    )
                }
                Surface(
                    onClick = onOpenSettings,
                    shape = CircleShape,
                    color = cs.surfaceContainerHigh.copy(alpha = 0.9f),
                    border = BorderStroke(0.75.dp, cs.outlineVariant.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("tools_hub_settings_btn"),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Settings, contentDescription = "Settings", tint = cs.onSurface)
                    }
                }
            }
        }

        items(cards, key = { it.id }) { card ->
            Surface(
                onClick = card.onClick,
                shape = RoundedCornerShape(22.dp),
                color = cs.surfaceContainerHigh.copy(alpha = 0.88f),
                border = BorderStroke(0.75.dp, cs.outlineVariant.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag(card.testTag),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(cs.primary.copy(alpha = 0.13f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = card.icon,
                            contentDescription = null,
                            tint = cs.primary,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    Text(
                        text = card.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = cs.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = card.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
