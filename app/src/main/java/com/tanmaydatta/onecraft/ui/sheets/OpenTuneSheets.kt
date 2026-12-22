/*
 * OneCraft — OpenTune General Modal Sheets & Dialogs
 * Copyright (C) 2025-2026 Tanmay Datta
 * Refactored to OpenTune spring ModalBottomSheet system & glass surfaces.
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.tanmaydatta.onecraft.ui.sheets

import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.provider.OpenableColumns
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RemoveCircleOutline
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Slideshow
import androidx.compose.material.icons.rounded.SystemUpdateAlt
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.tanmaydatta.onecraft.BuildConfig
import com.tanmaydatta.onecraft.R
import com.tanmaydatta.onecraft.data.local.DEFAULT_PINNED_STUDIO_TOOLS
import com.tanmaydatta.onecraft.data.local.YtDlpAutoUpdatePref
import com.tanmaydatta.onecraft.data.local.YtDlpChannelPref
import com.tanmaydatta.onecraft.data.model.DownloadTaskUi
import com.tanmaydatta.onecraft.data.model.JobStatus
import com.tanmaydatta.onecraft.data.model.MediaTrack
import com.tanmaydatta.onecraft.ui.OneCraftTopSheetType
import com.tanmaydatta.onecraft.ui.component.OpenTuneModalSheet
import com.tanmaydatta.onecraft.ui.component.formatBytes
import com.tanmaydatta.onecraft.ui.component.groupedCardShape
import com.tanmaydatta.onecraft.ui.components.StudioToolId
import com.tanmaydatta.onecraft.ui.studio.CraftStudioTool
import com.tanmaydatta.onecraft.ui.theme.GlassFeel
import com.tanmaydatta.onecraft.ui.theme.LocalOneCraftHaptics
import com.tanmaydatta.onecraft.ui.theme.glassPressScale
import com.tanmaydatta.onecraft.ui.theme.oneCraftGlassSurface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun OneCraftTopActionSheet(
    sheetType: OneCraftTopSheetType,
    tracks: List<MediaTrack>,
    downloads: List<DownloadTaskUi> = emptyList(),
    onOpenNewDownload: () -> Unit = {},
    onRetryDownload: (String) -> Unit = {},
    onDismissDownload: (String) -> Unit = {},
    onPlayTrack: (MediaTrack) -> Unit,
    onDismiss: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    OpenTuneModalSheet(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
        ) {
            when (sheetType) {
                OneCraftTopSheetType.HISTORY -> {
                    Text(
                        text = "Recently Played",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    val recent = tracks.filter { it.playCount > 0 }.sortedByDescending { it.playCount }.take(8)
                    if (recent.isEmpty()) {
                        Text(
                            text = "No playback history yet. Play a local or downloaded track to see it here.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = cs.onSurfaceVariant
                        )
                    } else {
                        recent.forEachIndexed { idx, track ->
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 2.dp)
                                    .clickable {
                                        onPlayTrack(track)
                                        onDismiss()
                                    },
                                shape = groupedCardShape(idx, recent.size),
                                color = cs.surfaceContainerLow
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = track.title,
                                        modifier = Modifier.weight(1f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${track.playCount} plays",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = cs.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                OneCraftTopSheetType.DOWNLOADS_QUEUE -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Downloads Queue",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                onDismiss()
                                onOpenNewDownload()
                            },
                            shape = CircleShape,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("New URL", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    if (downloads.isEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = cs.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "No active yt-dlp downloads",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "Paste any YouTube, SoundCloud, Instagram, or direct media URL to download or extract audio.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = cs.onSurfaceVariant
                                )
                            }
                        }
                    } else {
                        val previewTasks = downloads.take(6)
                        previewTasks.forEachIndexed { idx, task ->
                            Surface(
                                shape = groupedCardShape(idx, previewTasks.size),
                                color = cs.surfaceContainerLow,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 2.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = task.title,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            val statusDetail = when (task.status) {
                                                JobStatus.COMPLETED -> "Completed"
                                                JobStatus.FAILED -> task.errorMessage ?: "Failed"
                                                JobStatus.PAUSED -> "Paused • ${(task.progress * 100).toInt()}%"
                                                JobStatus.RUNNING -> listOfNotNull(task.speedLabel, task.etaLabel)
                                                    .joinToString(" • ")
                                                    .ifBlank { "${(task.progress * 100).toInt()}%" }
                                                JobStatus.QUEUED -> "Queued"
                                            }
                                            Text(
                                                text = "${task.preset.label} • $statusDetail",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = cs.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        if (task.status == JobStatus.FAILED) {
                                            IconButton(
                                                onClick = { onRetryDownload(task.id) },
                                                modifier = Modifier.minimumInteractiveComponentSize()
                                            ) {
                                                Icon(Icons.Rounded.Refresh, contentDescription = "Retry")
                                            }
                                        }
                                        IconButton(
                                            onClick = { onDismissDownload(task.id) },
                                            modifier = Modifier.minimumInteractiveComponentSize()
                                        ) {
                                            Icon(Icons.Rounded.Close, contentDescription = "Dismiss")
                                        }
                                    }
                                    if (task.status == JobStatus.RUNNING ||
                                        task.status == JobStatus.QUEUED ||
                                        task.status == JobStatus.PAUSED
                                    ) {
                                        LinearProgressIndicator(
                                            progress = { task.progress.coerceIn(0f, 1f) },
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
                }

                OneCraftTopSheetType.CODECS,
                OneCraftTopSheetType.DOWNLOAD -> {
                    onDismiss()
                }
            }
        }
    }
}

@Composable
fun DockCustomizerSheet(
    currentPinnedIds: List<String>,
    onSavePinnedIds: (List<String>) -> Unit,
    onDismiss: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val haptics = LocalOneCraftHaptics.current
    var pinnedTools by remember(currentPinnedIds) {
        mutableStateOf(StudioToolId.resolvePinned(currentPinnedIds))
    }
    val availableTools = remember(pinnedTools) {
        StudioToolId.entries.filterNot { it in pinnedTools }
    }

    OpenTuneModalSheet(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 20.dp)
                .verticalScroll(rememberScrollState())
                .testTag("dock_customizer_sheet"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Customize Studio Dock",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Choose 1–6 tools and drag or reorder your floating + toolbar",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = {
                        haptics.play(GlassFeel.Tick)
                        pinnedTools = StudioToolId.resolvePinned(DEFAULT_PINNED_STUDIO_TOOLS)
                    },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("dock_customizer_reset_btn")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.RestartAlt,
                        contentDescription = "Reset default tools"
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "TOOLBAR (${pinnedTools.size}/6)",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = cs.primary
                )
                Text(
                    text = "Drag handle or tap arrows",
                    style = MaterialTheme.typography.labelSmall,
                    color = cs.onSurfaceVariant
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                pinnedTools.forEachIndexed { index, tool ->
                    var accumulatedDrag by remember(tool.id, index) { mutableFloatStateOf(0f) }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .oneCraftGlassSurface(
                                shape = RoundedCornerShape(18.dp),
                                elevated = true
                            )
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                            .testTag("dock_pinned_row_${tool.id}")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DragHandle,
                                contentDescription = "Drag to reorder ${tool.label}",
                                tint = cs.onSurfaceVariant,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(22.dp)
                                    .pointerInput(tool.id, pinnedTools) {
                                        detectVerticalDragGestures(
                                            onDragEnd = { accumulatedDrag = 0f },
                                            onDragCancel = { accumulatedDrag = 0f }
                                        ) { change, dragAmount ->
                                            change.consume()
                                            accumulatedDrag += dragAmount
                                            val threshold = 48f
                                            if (accumulatedDrag > threshold && index < pinnedTools.lastIndex) {
                                                accumulatedDrag = 0f
                                                haptics.play(GlassFeel.Tick)
                                                val updated = pinnedTools.toMutableList()
                                                val moved = updated.removeAt(index)
                                                updated.add(index + 1, moved)
                                                pinnedTools = updated
                                            } else if (accumulatedDrag < -threshold && index > 0) {
                                                accumulatedDrag = 0f
                                                haptics.play(GlassFeel.Tick)
                                                val updated = pinnedTools.toMutableList()
                                                val moved = updated.removeAt(index)
                                                updated.add(index - 1, moved)
                                                pinnedTools = updated
                                            }
                                        }
                                    }
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(tool.accentColor),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = tool.icon,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = tool.label,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = tool.shortDescription,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = cs.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (index > 0) {
                                IconButton(
                                    onClick = {
                                        haptics.play(GlassFeel.Tick)
                                        val updated = pinnedTools.toMutableList()
                                        val moved = updated.removeAt(index)
                                        updated.add(index - 1, moved)
                                        pinnedTools = updated
                                    },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ArrowUpward,
                                        contentDescription = "Move up",
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            if (index < pinnedTools.lastIndex) {
                                IconButton(
                                    onClick = {
                                        haptics.play(GlassFeel.Tick)
                                        val updated = pinnedTools.toMutableList()
                                        val moved = updated.removeAt(index)
                                        updated.add(index + 1, moved)
                                        pinnedTools = updated
                                    },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ArrowDownward,
                                        contentDescription = "Move down",
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            if (pinnedTools.size > 1) {
                                IconButton(
                                    onClick = {
                                        haptics.play(GlassFeel.Fall)
                                        pinnedTools = pinnedTools.filterNot { it == tool }
                                    },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.RemoveCircleOutline,
                                        contentDescription = "Unpin ${tool.label}",
                                        tint = cs.error,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (availableTools.isNotEmpty()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "OFF THE DOCK",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = cs.onSurfaceVariant
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    availableTools.forEach { tool ->
                        val canPin = pinnedTools.size < 6
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(
                                    if (canPin) Modifier.glassPressScale(pressedScale = 0.98f, feelOnPress = null)
                                    else Modifier
                                )
                                .oneCraftGlassSurface(
                                    shape = RoundedCornerShape(18.dp),
                                    elevated = false
                                )
                                .clickable(enabled = canPin) {
                                    haptics.play(GlassFeel.Confirm)
                                    pinnedTools = pinnedTools + tool
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                                .testTag("dock_available_row_${tool.id}")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(tool.accentColor.copy(alpha = if (canPin) 0.9f else 0.4f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = tool.icon,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = tool.label,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Medium,
                                        color = cs.onSurface.copy(alpha = if (canPin) 1f else 0.5f)
                                    )
                                    Text(
                                        text = tool.shortDescription,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = cs.onSurfaceVariant
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Rounded.AddCircleOutline,
                                    contentDescription = "Pin ${tool.label}",
                                    tint = if (canPin) cs.primary else cs.onSurfaceVariant.copy(alpha = 0.4f),
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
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
                        haptics.play(GlassFeel.Confirm)
                        onSavePinnedIds(pinnedTools.map { it.id })
                        onDismiss()
                    },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = cs.primary,
                        contentColor = cs.onPrimary
                    ),
                    modifier = Modifier
                        .weight(1.3f)
                        .height(48.dp)
                        .testTag("dock_customizer_save_btn")
                ) {
                    Text("Save Dock", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

private data class WhatsNewHighlight(
    val icon: ImageVector,
    val accent: Color,
    val title: String,
    val detail: String
)

@Composable
fun WhatsNewSheet(
    onDismiss: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val highlights = listOf(
        WhatsNewHighlight(
            icon = Icons.Rounded.AutoAwesome,
            accent = cs.primary,
            title = "OpenTune UI Overhaul in OneCraft v${BuildConfig.VERSION_NAME}",
            detail = "Complete Jetpack Compose UI replacement featuring OpenTune spring sheets, Outfit typography, 7 player layouts, and synced karaoke lyrics."
        ),
        WhatsNewHighlight(
            icon = Icons.Rounded.PictureAsPdf,
            accent = Color(0xFFEC4899),
            title = "Unified Craft Studio & Offline PDF Tools",
            detail = "PdfCraft editor with ML Kit OCR, Stirling PDF toolkit, WordCraft (.docx), GridCraft (.xlsx), DeckCraft (.pptx), ScanCraft, and NoteCraft."
        ),
        WhatsNewHighlight(
            icon = Icons.Rounded.Download,
            accent = Color(0xFFF59E0B),
            title = "Pause/Resume Downloader & Best Quality Merge",
            detail = "HTTP Range & yt-dlp --continue resume support, embedded video cover art, real channel preservation, and MediaStore exports."
        ),
        WhatsNewHighlight(
            icon = Icons.Rounded.Memory,
            accent = Color(0xFF10B981),
            title = "15-Band AutoEq DSP, Codec Radar & App Lock",
            detail = "AutoEq headphone profiles, Echo/Reverb/8D presets, bit-perfect USB DAC bypass, Storage Analytics, and Biometric/PIN App Lock."
        )
    )

    OpenTuneModalSheet(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .testTag("whats_new_sheet"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = cs.onBackground,
                    modifier = Modifier.size(54.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_onecraft_logo),
                            contentDescription = "OneCraft crest",
                            tint = cs.background,
                            modifier = Modifier.size(42.dp)
                        )
                    }
                }
                Column {
                    Text(
                        text = "What's New in OneCraft",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Version ${BuildConfig.VERSION_NAME} • By Tanmay Datta",
                        style = MaterialTheme.typography.labelMedium,
                        color = cs.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            highlights.forEach { item ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .oneCraftGlassSurface(shape = RoundedCornerShape(18.dp), elevated = true)
                        .padding(14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(item.accent.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = item.icon,
                                contentDescription = null,
                                tint = item.accent,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = item.detail,
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Button(
                onClick = onDismiss,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = cs.primary,
                    contentColor = cs.onPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("whats_new_continue_btn")
            ) {
                Text("Start Crafting", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun YtDlpUpdateDialog(
    currentVersionLabel: String,
    selectedChannel: YtDlpChannelPref,
    selectedInterval: YtDlpAutoUpdatePref,
    isUpdating: Boolean,
    onSaveAndUpdateNow: (YtDlpChannelPref, YtDlpAutoUpdatePref) -> Unit,
    onSaveOnly: (YtDlpChannelPref, YtDlpAutoUpdatePref) -> Unit,
    onDismiss: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    var channel by remember(selectedChannel) { mutableStateOf(selectedChannel) }
    var interval by remember(selectedInterval) { mutableStateOf(selectedInterval) }

    AlertDialog(
        onDismissRequest = { if (!isUpdating) onDismiss() },
        icon = {
            Icon(
                imageVector = Icons.Rounded.SystemUpdateAlt,
                contentDescription = null,
                tint = cs.primary
            )
        },
        title = {
            Text(
                text = "Update yt-dlp",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ytdlp_update_dialog"),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = currentVersionLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = cs.onSurfaceVariant
                )

                Text(
                    text = "Update channel",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    YtDlpChannelPref.entries.forEach { option ->
                        val isSelected = channel == option
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (isSelected) {
                                cs.primaryContainer.copy(alpha = 0.45f)
                            } else {
                                cs.surfaceContainerHigh
                            },
                            border = BorderStroke(
                                1.dp,
                                if (isSelected) cs.primary else cs.outlineVariant.copy(alpha = 0.4f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { channel = option }
                                .testTag("ytdlp_channel_${option.name.lowercase()}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = isSelected,
                                    onClick = { channel = option }
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Column {
                                    Text(
                                        text = option.label,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = if (option == YtDlpChannelPref.STABLE) {
                                            "Recommended stable extractor releases"
                                        } else {
                                            "Bleeding-edge nightly fixes for site changes"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = cs.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Auto update",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    YtDlpAutoUpdatePref.entries.forEach { pref ->
                        FilterChip(
                            selected = interval == pref,
                            onClick = { interval = pref },
                            label = { Text(pref.label) },
                            modifier = Modifier.testTag("ytdlp_auto_${pref.name.lowercase()}")
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSaveAndUpdateNow(channel, interval) },
                enabled = !isUpdating,
                shape = CircleShape,
                modifier = Modifier.testTag("ytdlp_update_now_btn")
            ) {
                if (isUpdating) {
                    CircularProgressIndicator(
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text(if (isUpdating) "Updating..." else "Update")
            }
        },
        dismissButton = {
            TextButton(
                onClick = {
                    onSaveOnly(channel, interval)
                    onDismiss()
                },
                enabled = !isUpdating
            ) {
                Text("Save & Close")
            }
        }
    )
}

enum class QuickPreviewKind(val label: String) {
    AUDIO("Audio"),
    VIDEO("Video"),
    IMAGE("Image"),
    PDF("PDF Document"),
    TEXT_MARKDOWN("Word / Markdown / Text"),
    SPREADSHEET("Spreadsheet / CSV"),
    PRESENTATION("Presentation / PPTX")
}

@Composable
fun QuickPreviewSheet(
    uri: Uri,
    mimeType: String?,
    onOpenInCraftStudio: (CraftStudioTool, Uri) -> Unit,
    onPlayExternalMedia: (Uri, String, Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme

    var displayName by remember(uri) { mutableStateOf(uri.lastPathSegment ?: "External File") }
    var fileSizeBytes by remember(uri) { mutableStateOf(0L) }
    var textSnippet by remember(uri) { mutableStateOf<String?>(null) }
    var pdfPreviewBitmap by remember(uri) { mutableStateOf<Bitmap?>(null) }

    val resolvedMime = remember(uri, mimeType) {
        mimeType?.lowercase()
            ?: context.contentResolver.getType(uri)?.lowercase()
            ?: ""
    }

    val previewKind = remember(uri, displayName, resolvedMime) {
        val name = displayName.lowercase()
        when {
            resolvedMime.startsWith("audio/") || name.endsWith(".mp3") || name.endsWith(".flac") ||
                name.endsWith(".opus") || name.endsWith(".m4a") || name.endsWith(".wav") -> QuickPreviewKind.AUDIO
            resolvedMime.startsWith("video/") || name.endsWith(".mp4") || name.endsWith(".mkv") ||
                name.endsWith(".webm") || name.endsWith(".mov") -> QuickPreviewKind.VIDEO
            resolvedMime.startsWith("image/") || name.endsWith(".jpg") || name.endsWith(".jpeg") ||
                name.endsWith(".png") || name.endsWith(".webp") -> QuickPreviewKind.IMAGE
            resolvedMime == "application/pdf" || name.endsWith(".pdf") -> QuickPreviewKind.PDF
            name.endsWith(".pptx") || name.endsWith(".ppt") ||
                resolvedMime.contains("presentation") || resolvedMime.contains("powerpoint") -> QuickPreviewKind.PRESENTATION
            name.endsWith(".csv") || name.endsWith(".tsv") || name.endsWith(".xlsx") || name.endsWith(".xls") ||
                resolvedMime.contains("csv") || resolvedMime.contains("spreadsheet") || resolvedMime.contains("excel") -> QuickPreviewKind.SPREADSHEET
            else -> QuickPreviewKind.TEXT_MARKDOWN
        }
    }

    LaunchedEffect(uri, previewKind) {
        withContext(Dispatchers.IO) {
            runCatching {
                context.contentResolver.query(
                    uri,
                    arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
                    null,
                    null,
                    null
                )?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                        if (nameIdx >= 0) cursor.getString(nameIdx)?.let { displayName = it }
                        if (sizeIdx >= 0) fileSizeBytes = cursor.getLong(sizeIdx)
                    }
                }
            }
            when (previewKind) {
                QuickPreviewKind.TEXT_MARKDOWN, QuickPreviewKind.SPREADSHEET -> {
                    textSnippet = runCatching {
                        context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { reader ->
                            reader.readText().take(2400)
                        }
                    }.getOrNull()
                }
                QuickPreviewKind.PDF -> {
                    pdfPreviewBitmap = runCatching {
                        context.contentResolver.openFileDescriptor(uri, "r")?.use { pfd ->
                            PdfRenderer(pfd).use { renderer ->
                                if (renderer.pageCount > 0) {
                                    renderer.openPage(0).use { page ->
                                        val bmp = Bitmap.createBitmap(
                                            (page.width * 1.5f).toInt().coerceIn(320, 1200),
                                            (page.height * 1.5f).toInt().coerceIn(400, 1600),
                                            Bitmap.Config.ARGB_8888
                                        )
                                        bmp.eraseColor(android.graphics.Color.WHITE)
                                        page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                                        bmp
                                    }
                                } else null
                            }
                        }
                    }.getOrNull()
                }
                else -> Unit
            }
        }
    }

    OpenTuneModalSheet(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 22.dp)
                .testTag("quick_preview_sheet"),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(cs.primary.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = when (previewKind) {
                            QuickPreviewKind.AUDIO -> Icons.Rounded.AudioFile
                            QuickPreviewKind.VIDEO -> Icons.Rounded.Videocam
                            QuickPreviewKind.IMAGE -> Icons.Rounded.Image
                            QuickPreviewKind.PDF -> Icons.Rounded.PictureAsPdf
                            QuickPreviewKind.TEXT_MARKDOWN -> Icons.Rounded.Description
                            QuickPreviewKind.SPREADSHEET -> Icons.Rounded.GridOn
                            QuickPreviewKind.PRESENTATION -> Icons.Rounded.Slideshow
                        },
                        contentDescription = null,
                        tint = cs.primary,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = displayName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = buildString {
                            append("Quick Preview • ${previewKind.label}")
                            if (fileSizeBytes > 0L) append(" • ${formatBytes(fileSizeBytes)}")
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close quick preview")
                }
            }

            Surface(
                shape = RoundedCornerShape(20.dp),
                color = cs.surfaceContainerHigh,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 120.dp, max = 320.dp)
            ) {
                when (previewKind) {
                    QuickPreviewKind.IMAGE -> {
                        AsyncImage(
                            model = uri,
                            contentDescription = displayName,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(260.dp)
                                .padding(8.dp)
                                .clip(RoundedCornerShape(14.dp))
                        )
                    }
                    QuickPreviewKind.PDF -> {
                        val bmp = pdfPreviewBitmap
                        if (bmp != null) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = "PDF first page preview",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(280.dp)
                                    .padding(8.dp)
                                    .clip(RoundedCornerShape(12.dp))
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(140.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("Ready to inspect & sign in PdfCraft", color = cs.onSurfaceVariant)
                            }
                        }
                    }
                    QuickPreviewKind.TEXT_MARKDOWN, QuickPreviewKind.SPREADSHEET -> {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState())
                                .padding(14.dp)
                        ) {
                            Text(
                                text = textSnippet ?: "Opening document...",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = if (previewKind == QuickPreviewKind.SPREADSHEET) FontFamily.Monospace else FontFamily.Default
                                ),
                                color = cs.onSurface
                            )
                        }
                    }
                    QuickPreviewKind.PRESENTATION -> {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Slideshow,
                                contentDescription = null,
                                tint = cs.primary,
                                modifier = Modifier.size(42.dp)
                            )
                            Text(
                                text = "Ready to view, present, or export to PDF in DeckCraft",
                                style = MaterialTheme.typography.bodyMedium,
                                color = cs.onSurfaceVariant
                            )
                        }
                    }
                    QuickPreviewKind.AUDIO, QuickPreviewKind.VIDEO -> {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = if (previewKind == QuickPreviewKind.VIDEO) Icons.Rounded.Videocam else Icons.Rounded.AudioFile,
                                contentDescription = null,
                                tint = cs.primary,
                                modifier = Modifier.size(42.dp)
                            )
                            Text(
                                text = if (previewKind == QuickPreviewKind.VIDEO) {
                                    "Ready for Media3 ExoPlayer video playback"
                                } else {
                                    "Ready for instant Media3 ExoPlayer audio playback"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = cs.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    shape = CircleShape,
                    modifier = Modifier
                        .weight(0.8f)
                        .height(48.dp)
                ) {
                    Text("Close")
                }
                Button(
                    onClick = {
                        when (previewKind) {
                            QuickPreviewKind.AUDIO -> onPlayExternalMedia(uri, displayName, false)
                            QuickPreviewKind.VIDEO -> onPlayExternalMedia(uri, displayName, true)
                            QuickPreviewKind.IMAGE -> onOpenInCraftStudio(CraftStudioTool.SCAN_CRAFT, uri)
                            QuickPreviewKind.PDF -> onOpenInCraftStudio(CraftStudioTool.PDF_CRAFT, uri)
                            QuickPreviewKind.TEXT_MARKDOWN -> onOpenInCraftStudio(CraftStudioTool.WORD_CRAFT, uri)
                            QuickPreviewKind.SPREADSHEET -> onOpenInCraftStudio(CraftStudioTool.GRID_CRAFT, uri)
                            QuickPreviewKind.PRESENTATION -> onOpenInCraftStudio(CraftStudioTool.DECK_CRAFT, uri)
                        }
                        onDismiss()
                    },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = cs.primary,
                        contentColor = cs.onPrimary
                    ),
                    modifier = Modifier
                        .weight(1.4f)
                        .height(48.dp)
                        .testTag("quick_preview_primary_action")
                ) {
                    Icon(
                        imageVector = if (previewKind == QuickPreviewKind.AUDIO || previewKind == QuickPreviewKind.VIDEO) {
                            Icons.Rounded.PlayArrow
                        } else {
                            Icons.Rounded.OpenInNew
                        },
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = when (previewKind) {
                            QuickPreviewKind.AUDIO -> "Play Now"
                            QuickPreviewKind.VIDEO -> "Watch Video"
                            QuickPreviewKind.IMAGE -> "Scan / Image to PDF"
                            QuickPreviewKind.PDF -> "Open in PdfCraft"
                            QuickPreviewKind.TEXT_MARKDOWN -> "Edit in WordCraft"
                            QuickPreviewKind.SPREADSHEET -> "Open in GridCraft"
                            QuickPreviewKind.PRESENTATION -> "Open in DeckCraft"
                        },
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
