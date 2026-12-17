/*
 * OneCraft — OpenTune Concurrent Downloads Manager (Pause / Resume / Multi-Format)
 * Copyright (C) 2025-2026 Tanmay Datta
 * Supports real concurrent HTTP Range / yt-dlp --continue Pause & Resume,
 * Pause All / Resume All controls, live speed/ETA/MB telemetry, and categorized local vault.
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.tanmaydatta.onecraft.ui.screens

import android.content.Intent
import android.net.Uri
import android.os.Environment
import android.os.StatFs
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.InsertDriveFile
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.tanmaydatta.onecraft.data.local.DocumentRecordEntity
import com.tanmaydatta.onecraft.data.model.DownloadTaskUi
import com.tanmaydatta.onecraft.data.model.JobStatus
import com.tanmaydatta.onecraft.data.model.MediaSource
import com.tanmaydatta.onecraft.data.model.MediaTrack
import com.tanmaydatta.onecraft.data.model.MediaType
import com.tanmaydatta.onecraft.ui.component.OneCraftSubScreenHeader
import com.tanmaydatta.onecraft.ui.component.OpenTuneFilterChipRow
import com.tanmaydatta.onecraft.ui.component.formatBytes
import com.tanmaydatta.onecraft.ui.theme.TabularMonoTextStyle
import com.tanmaydatta.onecraft.ui.theme.glassBorderColor
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class DownloadFileEntry(
    val id: String,
    val name: String,
    val category: String,
    val sizeBytes: Long,
    val sourceLabel: String,
    val timestampMs: Long,
    val uriString: String,
    val localPath: String? = null,
    val linkedTrack: MediaTrack? = null
)

@Composable
fun DownloadsScreen(
    downloads: List<DownloadTaskUi>,
    tracks: List<MediaTrack>,
    documents: List<DocumentRecordEntity>,
    onOpenSettings: () -> Unit,
    onPlayTrack: (MediaTrack, List<MediaTrack>) -> Unit,
    onOpenDocumentUri: (Uri, String) -> Unit,
    onCancelDownload: (String) -> Unit,
    onPauseDownload: (String) -> Unit = {},
    onResumeDownload: (String) -> Unit = {},
    onPauseAll: () -> Unit = {},
    onResumeAll: () -> Unit = {},
    onRetryDownload: (DownloadTaskUi) -> Unit = {},
    onOpenNewDownload: () -> Unit = {},
    onShareTrack: (MediaTrack) -> Unit,
    onDeleteTrack: (MediaTrack) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme

    var showSearch by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("All") }
    var infoEntry by remember { mutableStateOf<DownloadFileEntry?>(null) }
    var renameEntry by remember { mutableStateOf<DownloadFileEntry?>(null) }
    var renameText by remember { mutableStateOf("") }
    var refreshKey by remember { mutableIntStateOf(0) }

    val storageStats = remember(refreshKey) {
        runCatching {
            val stat = StatFs(Environment.getExternalStorageDirectory().path)
            val totalGb = (stat.blockCountLong * stat.blockSizeLong) / (1024.0 * 1024.0 * 1024.0)
            val freeGb = (stat.availableBlocksLong * stat.blockSizeLong) / (1024.0 * 1024.0 * 1024.0)
            val usedGb = (totalGb - freeGb).coerceAtLeast(0.0)
            String.format(Locale.US, "Using %.1f GB of %.1f GB • %.1f GB free", usedGb, totalGb, freeGb)
        }.getOrDefault("Offline local storage")
    }

    val queueTasks = remember(downloads) {
        downloads.filter {
            it.status == JobStatus.RUNNING ||
                it.status == JobStatus.QUEUED ||
                it.status == JobStatus.PAUSED ||
                it.status == JobStatus.FAILED
        }
    }
    val runningCount = remember(queueTasks) {
        queueTasks.count { it.status == JobStatus.RUNNING || it.status == JobStatus.QUEUED }
    }
    val pausedCount = remember(queueTasks) {
        queueTasks.count { it.status == JobStatus.PAUSED }
    }

    val allDownloadedEntries = remember(downloads, tracks, documents, refreshKey) {
        val list = mutableListOf<DownloadFileEntry>()
        val seenNames = mutableSetOf<String>()

        tracks.filter { it.source == MediaSource.DOWNLOADED || it.source == MediaSource.EXPORTED }
            .forEach { t ->
                seenNames += t.title.lowercase()
                list += DownloadFileEntry(
                    id = "trk_${t.id}",
                    name = t.title,
                    category = if (t.mediaType == MediaType.VIDEO) "Video" else "Audio",
                    sizeBytes = t.sizeBytes,
                    sourceLabel = t.artist.ifBlank { "OneCraft Download" },
                    timestampMs = t.dateAdded,
                    uriString = t.uriString,
                    linkedTrack = t
                )
            }

        downloads.filter { it.status == JobStatus.COMPLETED }.forEach { dl ->
            val key = dl.title.lowercase()
            if (key !in seenNames) {
                seenNames += key
                val fmtStr = dl.formatBadge ?: dl.preset.label
                val isAudio = fmtStr.contains("MP3", true) ||
                    fmtStr.contains("OPUS", true) ||
                    fmtStr.contains("M4A", true) ||
                    fmtStr.contains("FLAC", true) ||
                    fmtStr.contains("Audio", true)
                val host = runCatching { Uri.parse(dl.url).host?.removePrefix("www.") }.getOrNull() ?: "OneCraft"
                list += DownloadFileEntry(
                    id = "dl_${dl.id}",
                    name = dl.title,
                    category = if (isAudio) "Audio" else "Video",
                    sizeBytes = dl.totalBytes.coerceAtLeast(dl.downloadedBytes),
                    sourceLabel = "$host • ${dl.formatBadge ?: dl.preset.extension.uppercase()}",
                    timestampMs = dl.createdAt,
                    uriString = dl.localUriString.orEmpty()
                )
            }
        }

        documents.filter {
            it.parentFolder.contains("Download", true) || it.parentFolder.contains("OneCraft", true)
        }.forEach { doc ->
            list += DownloadFileEntry(
                id = "doc_${doc.uriString.hashCode()}",
                name = doc.displayName,
                category = "Documents",
                sizeBytes = doc.sizeBytes,
                sourceLabel = doc.parentFolder.ifBlank { "Downloads" },
                timestampMs = doc.modifiedAtMs,
                uriString = doc.uriString
            )
        }

        runCatching {
            val dlDir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "OneCraft")
            if (dlDir.exists() && dlDir.isDirectory) {
                dlDir.listFiles()?.filter { it.isFile && !it.name.startsWith(".") }?.forEach { file ->
                    val baseName = file.nameWithoutExtension.lowercase()
                    if (baseName !in seenNames) {
                        seenNames += baseName
                        val ext = file.extension.lowercase()
                        val cat = when (ext) {
                            "mp4", "mkv", "webm", "mov" -> "Video"
                            "mp3", "m4a", "opus", "flac", "wav", "ogg" -> "Audio"
                            "pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx", "txt", "md" -> "Documents"
                            else -> "Other"
                        }
                        list += DownloadFileEntry(
                            id = "file_${file.absolutePath.hashCode()}",
                            name = file.name,
                            category = cat,
                            sizeBytes = file.length(),
                            sourceLabel = "Download/OneCraft",
                            timestampMs = file.lastModified(),
                            uriString = Uri.fromFile(file).toString(),
                            localPath = file.absolutePath
                        )
                    }
                }
            }
        }
        list.sortedByDescending { it.timestampMs }
    }

    val filteredEntries = remember(allDownloadedEntries, selectedCategory, searchQuery) {
        val q = searchQuery.trim().lowercase()
        allDownloadedEntries.filter { entry ->
            val catOk = selectedCategory == "All" || entry.category == selectedCategory
            val qOk = q.isEmpty() || entry.name.lowercase().contains(q) || entry.sourceLabel.lowercase().contains(q)
            catOk && qOk
        }
    }

    val groupedByDate = remember(filteredEntries) {
        val fmt = SimpleDateFormat("d MMM yyyy", Locale.getDefault())
        filteredEntries.groupBy { entry ->
            if (entry.timestampMs > 0L) fmt.format(Date(entry.timestampMs)) else "Recent"
        }
    }

    Surface(
        modifier = modifier
            .fillMaxSize()
            .testTag("downloads_manager_screen"),
        color = cs.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            OneCraftSubScreenHeader(
                title = "Downloads",
                subtitle = storageStats,
                onBack = onBack,
                backTestTag = "downloads_close_btn",
                trailingTopContent = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onOpenNewDownload,
                            modifier = Modifier.testTag("downloads_add_btn")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "New download")
                        }
                        IconButton(
                            onClick = { showSearch = !showSearch },
                            modifier = Modifier.testTag("downloads_search_btn")
                        ) {
                            Icon(Icons.Rounded.Search, contentDescription = "Search downloads")
                        }
                        IconButton(
                            onClick = onOpenSettings,
                            modifier = Modifier.testTag("downloads_settings_btn")
                        ) {
                            Icon(Icons.Rounded.Settings, contentDescription = "Download settings")
                        }
                    }
                }
            )

            if (showSearch) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search downloaded files") },
                    singleLine = true,
                    shape = CircleShape,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = cs.surfaceContainerHigh,
                        unfocusedContainerColor = cs.surfaceContainerHigh,
                        focusedBorderColor = Color.Transparent,
                        unfocusedBorderColor = Color.Transparent
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                )
            }

            OpenTuneFilterChipRow(
                items = listOf("All", "Audio", "Video", "Documents", "Other"),
                selectedItem = selectedCategory,
                onSelect = { selectedCategory = it }
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (queueTasks.isNotEmpty()) {
                    item(key = "dl_active_header") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "TRANSFERS (${queueTasks.size})",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = cs.primary,
                                modifier = Modifier.weight(1f)
                            )
                            if (runningCount > 0) {
                                OutlinedButton(
                                    onClick = onPauseAll,
                                    shape = CircleShape,
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("downloads_pause_all_btn")
                                ) {
                                    Icon(Icons.Rounded.Pause, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Pause All", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                            if (pausedCount > 0) {
                                Spacer(modifier = Modifier.width(6.dp))
                                FilledTonalButton(
                                    onClick = onResumeAll,
                                    shape = CircleShape,
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("downloads_resume_all_btn")
                                ) {
                                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Resume All", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }

                    items(queueTasks, key = { "active_dl_${it.id}" }) { task ->
                        ConcurrentDownloadTaskCard(
                            task = task,
                            onPause = { onPauseDownload(task.id) },
                            onResume = { onResumeDownload(task.id) },
                            onRetry = { onRetryDownload(task) },
                            onCancel = { onCancelDownload(task.id) }
                        )
                    }
                }

                if (filteredEntries.isEmpty() && queueTasks.isEmpty()) {
                    item(key = "dl_empty") {
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = cs.surfaceContainerLow,
                            border = BorderStroke(0.5.dp, cs.glassBorderColor()),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 24.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(28.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.Download,
                                    contentDescription = null,
                                    tint = cs.primary,
                                    modifier = Modifier.size(40.dp)
                                )
                                Text(
                                    text = "No downloads yet",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Download MP4, MKV, Opus, MP3, FLAC, or documents with HTTP Range pause & resume.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = cs.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                FilledTonalButton(onClick = onOpenNewDownload, shape = CircleShape) {
                                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Download URL")
                                }
                            }
                        }
                    }
                } else {
                    groupedByDate.forEach { (dateLabel, dayEntries) ->
                        item(key = "dl_day_$dateLabel") {
                            Text(
                                text = dateLabel,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = cs.onSurfaceVariant,
                                modifier = Modifier.padding(top = 10.dp, bottom = 2.dp)
                            )
                        }
                        items(dayEntries, key = { it.id }) { entry ->
                            DownloadCompletedEntryCard(
                                entry = entry,
                                onOpen = {
                                    when {
                                        entry.linkedTrack != null -> onPlayTrack(entry.linkedTrack, tracks)
                                        entry.category == "Documents" && entry.uriString.isNotBlank() ->
                                            onOpenDocumentUri(Uri.parse(entry.uriString), entry.name)
                                        entry.uriString.isNotBlank() -> {
                                            runCatching {
                                                val targetUri = if (entry.localPath != null) {
                                                    FileProvider.getUriForFile(
                                                        context,
                                                        "${context.packageName}.fileprovider",
                                                        File(entry.localPath)
                                                    )
                                                } else {
                                                    Uri.parse(entry.uriString)
                                                }
                                                context.startActivity(
                                                    Intent(Intent.ACTION_VIEW)
                                                        .setData(targetUri)
                                                        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                                )
                                            }
                                        }
                                    }
                                },
                                onShare = {
                                    if (entry.linkedTrack != null) {
                                        onShareTrack(entry.linkedTrack)
                                    } else if (entry.localPath != null) {
                                        runCatching {
                                            val uri = FileProvider.getUriForFile(
                                                context,
                                                "${context.packageName}.fileprovider",
                                                File(entry.localPath)
                                            )
                                            val intent = Intent(Intent.ACTION_SEND).apply {
                                                type = "*/*"
                                                putExtra(Intent.EXTRA_STREAM, uri)
                                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                            }
                                            context.startActivity(Intent.createChooser(intent, "Share ${entry.name}"))
                                        }
                                    }
                                },
                                onRename = {
                                    renameEntry = entry
                                    renameText = entry.name
                                },
                                onInfo = { infoEntry = entry },
                                onDelete = {
                                    if (entry.linkedTrack != null) {
                                        onDeleteTrack(entry.linkedTrack)
                                    } else if (entry.localPath != null) {
                                        runCatching { File(entry.localPath).delete() }
                                        refreshKey++
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    infoEntry?.let { entry ->
        AlertDialog(
            onDismissRequest = { infoEntry = null },
            title = { Text(entry.name, maxLines = 2, overflow = TextOverflow.Ellipsis) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Category: ${entry.category}")
                    Text("Source: ${entry.sourceLabel}")
                    Text("Size: ${if (entry.sizeBytes > 0L) formatBytes(entry.sizeBytes) else "Unknown"}")
                    if (!entry.localPath.isNullOrBlank()) {
                        Text("Path: ${entry.localPath}", style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { infoEntry = null }) { Text("Close") }
            }
        )
    }

    renameEntry?.let { entry ->
        AlertDialog(
            onDismissRequest = { renameEntry = null },
            title = { Text("Rename file") },
            text = {
                OutlinedTextField(
                    value = renameText,
                    onValueChange = { renameText = it },
                    singleLine = true,
                    label = { Text("File name") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val path = entry.localPath
                        val clean = renameText.trim()
                        if (!path.isNullOrBlank() && clean.isNotBlank()) {
                            runCatching {
                                val src = File(path)
                                val dest = File(src.parentFile, clean)
                                if (src.exists()) src.renameTo(dest)
                            }
                            refreshKey++
                        }
                        renameEntry = null
                    }
                ) {
                    Text("Rename")
                }
            },
            dismissButton = {
                TextButton(onClick = { renameEntry = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun ConcurrentDownloadTaskCard(
    task: DownloadTaskUi,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onRetry: () -> Unit,
    onCancel: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val pct = (task.progress.coerceIn(0f, 1f) * 100f).toInt()
    val transferredText = remember(task.downloadedBytes, task.totalBytes) {
        when {
            task.totalBytes > 0L -> "${formatBytes(task.downloadedBytes)} / ${formatBytes(task.totalBytes)}"
            task.downloadedBytes > 0L -> "${formatBytes(task.downloadedBytes)} downloaded"
            else -> task.preset.label
        }
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = cs.surfaceContainerLow,
        border = BorderStroke(
            width = 1.dp,
            color = when (task.status) {
                JobStatus.FAILED -> cs.error.copy(alpha = 0.55f)
                JobStatus.PAUSED -> cs.outlineVariant
                else -> cs.primary.copy(alpha = 0.45f)
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("download_task_${task.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = when (task.status) {
                        JobStatus.FAILED -> cs.errorContainer
                        JobStatus.PAUSED -> cs.surfaceContainerHighest
                        else -> cs.primaryContainer
                    },
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = when (task.status) {
                                JobStatus.FAILED -> Icons.Rounded.ErrorOutline
                                JobStatus.PAUSED -> Icons.Rounded.Pause
                                else -> Icons.Rounded.Download
                            },
                            contentDescription = null,
                            tint = when (task.status) {
                                JobStatus.FAILED -> cs.onErrorContainer
                                JobStatus.PAUSED -> cs.onSurfaceVariant
                                else -> cs.onPrimaryContainer
                            },
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = task.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = buildString {
                            append(task.formatBadge ?: task.preset.extension.uppercase())
                            task.engineLabel?.let { append(" • $it") }
                            append(" • $transferredText")
                        },
                        style = TabularMonoTextStyle.copy(fontSize = 11.sp),
                        color = cs.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Text(
                    text = "$pct%",
                    style = TabularMonoTextStyle,
                    fontWeight = FontWeight.Bold,
                    color = if (task.status == JobStatus.FAILED) cs.error else cs.primary
                )
            }

            if (task.status == JobStatus.RUNNING || task.status == JobStatus.PAUSED || task.status == JobStatus.QUEUED) {
                LinearProgressIndicator(
                    progress = { task.progress.coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(CircleShape)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                val telemetry = when (task.status) {
                    JobStatus.QUEUED -> "Queued..."
                    JobStatus.PAUSED -> "Paused • Tap Resume to continue"
                    JobStatus.FAILED -> task.errorMessage ?: "Transfer interrupted"
                    JobStatus.RUNNING -> buildString {
                        append(task.speedLabel ?: "Downloading...")
                        task.etaLabel?.let { append(" • ETA $it") }
                    }
                    JobStatus.COMPLETED -> "Completed"
                }
                Text(
                    text = telemetry,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (task.status == JobStatus.FAILED) cs.error else cs.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    when (task.status) {
                        JobStatus.RUNNING, JobStatus.QUEUED -> {
                            IconButton(
                                onClick = onPause,
                                modifier = Modifier.testTag("download_pause_${task.id}")
                            ) {
                                Icon(Icons.Rounded.Pause, contentDescription = "Pause download", tint = cs.primary)
                            }
                        }
                        JobStatus.PAUSED -> {
                            IconButton(
                                onClick = onResume,
                                modifier = Modifier.testTag("download_resume_${task.id}")
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = "Resume download", tint = cs.primary)
                            }
                        }
                        JobStatus.FAILED -> {
                            IconButton(
                                onClick = onRetry,
                                modifier = Modifier.testTag("download_retry_${task.id}")
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = "Retry download", tint = cs.primary)
                            }
                        }
                        JobStatus.COMPLETED -> Unit
                    }
                    IconButton(
                        onClick = onCancel,
                        modifier = Modifier.testTag("download_cancel_${task.id}")
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Cancel download", tint = cs.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
private fun DownloadCompletedEntryCard(
    entry: DownloadFileEntry,
    onOpen: () -> Unit,
    onShare: () -> Unit,
    onRename: () -> Unit,
    onInfo: () -> Unit,
    onDelete: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    var menuExpanded by remember { mutableStateOf(false) }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = cs.surfaceContainerLow,
        border = BorderStroke(0.5.dp, cs.glassBorderColor()),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onOpen)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = cs.primaryContainer.copy(alpha = 0.72f),
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = when (entry.category) {
                            "Audio" -> Icons.Rounded.AudioFile
                            "Video" -> Icons.Rounded.Movie
                            "Documents" -> Icons.Rounded.Description
                            else -> Icons.Rounded.InsertDriveFile
                        },
                        contentDescription = null,
                        tint = cs.onPrimaryContainer,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = entry.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val sizeStr = if (entry.sizeBytes > 0L) formatBytes(entry.sizeBytes) else entry.category
                Text(
                    text = "${entry.sourceLabel} • $sizeStr",
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Box {
                IconButton(onClick = { menuExpanded = true }) {
                    Icon(Icons.Rounded.MoreVert, contentDescription = "More options")
                }
                DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                    DropdownMenuItem(
                        text = { Text("Open") },
                        onClick = { menuExpanded = false; onOpen() }
                    )
                    DropdownMenuItem(
                        text = { Text("Share") },
                        onClick = { menuExpanded = false; onShare() }
                    )
                    if (!entry.localPath.isNullOrBlank()) {
                        DropdownMenuItem(
                            text = { Text("Rename") },
                            onClick = { menuExpanded = false; onRename() }
                        )
                    }
                    DropdownMenuItem(
                        text = { Text("Info") },
                        onClick = { menuExpanded = false; onInfo() }
                    )
                    DropdownMenuItem(
                        text = { Text("Delete", color = cs.error) },
                        onClick = { menuExpanded = false; onDelete() }
                    )
                }
            }
        }
    }
}
