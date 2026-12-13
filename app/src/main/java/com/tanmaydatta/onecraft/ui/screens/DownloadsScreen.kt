package com.tanmaydatta.onecraft.ui.screens

import android.content.Intent
import android.net.Uri
import android.os.Environment
import android.os.StatFs
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.InsertDriveFile
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.core.content.FileProvider
import com.tanmaydatta.onecraft.data.local.DocumentRecordEntity
import com.tanmaydatta.onecraft.data.model.DownloadTaskUi
import com.tanmaydatta.onecraft.data.model.JobStatus
import com.tanmaydatta.onecraft.data.model.MediaSource
import com.tanmaydatta.onecraft.data.model.MediaTrack
import com.tanmaydatta.onecraft.data.model.MediaType
import com.tanmaydatta.onecraft.ui.components.formatBytes
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class DownloadFileEntry(
    val id: String,
    val name: String,
    val category: String, // "Audio", "Video", "Documents", "Other"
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
    onShareTrack: (MediaTrack) -> Unit,
    onDeleteTrack: (MediaTrack) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current

    var showSearch by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("All") }
    var infoEntry by remember { mutableStateOf<DownloadFileEntry?>(null) }
    var renameEntry by remember { mutableStateOf<DownloadFileEntry?>(null) }
    var renameText by remember { mutableStateOf("") }
    var refreshKey by remember { mutableStateOf(0) }

    val storageStats = remember(refreshKey) {
        runCatching {
            val stat = StatFs(Environment.getExternalStorageDirectory().path)
            val totalGb = (stat.blockCountLong * stat.blockSizeLong) / (1024.0 * 1024.0 * 1024.0)
            val freeGb = (stat.availableBlocksLong * stat.blockSizeLong) / (1024.0 * 1024.0 * 1024.0)
            val usedGb = (totalGb - freeGb).coerceAtLeast(0.0)
            String.format(Locale.US, "Using %.1f GB of %.1f GB", usedGb, totalGb)
        }.getOrDefault("Offline local storage")
    }

    val activeDownloads = remember(downloads) {
        downloads.filter { it.status == JobStatus.RUNNING || it.status == JobStatus.QUEUED }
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
                    fmtStr.contains("Audio", true)
                val host = runCatching { Uri.parse(dl.url).host?.removePrefix("www.") }.getOrNull()
                    ?: "OneCraft"
                list += DownloadFileEntry(
                    id = "dl_${dl.id}",
                    name = dl.title,
                    category = if (isAudio) "Audio" else "Video",
                    sizeBytes = 0L,
                    sourceLabel = host,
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

        // Also inspect public Download/OneCraft folder for any other files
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
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // Chrome-Style Downloads Header: Downloads + ⚙ + 🔍 + ✕
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Downloads",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.testTag("downloads_settings_btn")
                ) {
                    Icon(Icons.Rounded.Settings, contentDescription = "Download settings")
                }
                IconButton(
                    onClick = { showSearch = !showSearch },
                    modifier = Modifier.testTag("downloads_search_btn")
                ) {
                    Icon(Icons.Rounded.Search, contentDescription = "Search downloads")
                }
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("downloads_close_btn")
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close downloads")
                }
            }

            if (showSearch) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search downloaded files") },
                    singleLine = true,
                    shape = CircleShape,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        focusedBorderColor = Color.Transparent,
                        unfocusedBorderColor = Color.Transparent
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                )
            }

            // Live StatFs Storage Readout
            Text(
                text = storageStats,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp)
            )

            // Chrome Material You Filter Chips: ✓ All, Audio, Video, Documents, Other
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(listOf("All", "Audio", "Video", "Documents", "Other"), key = { "dl_chip_$it" }) { chip ->
                    val selected = selectedCategory == chip
                    FilterChip(
                        selected = selected,
                        onClick = { selectedCategory = chip },
                        leadingIcon = if (selected) {
                            {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        } else null,
                        label = { Text(chip) },
                        shape = RoundedCornerShape(10.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                        ),
                        modifier = Modifier.testTag("downloads_filter_${chip.lowercase()}")
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(bottom = 112.dp)
            ) {
                // Active Downloads Section
                if (activeDownloads.isNotEmpty()) {
                    item(key = "dl_active_hdr") {
                        Text(
                            text = "Downloading (${activeDownloads.size})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                        )
                    }
                    items(activeDownloads, key = { "dl_active_${it.id}" }) { task ->
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 5.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = task.title,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    TextButton(onClick = { onCancelDownload(task.id) }) {
                                        Text("Cancel")
                                    }
                                }
                                LinearProgressIndicator(
                                    progress = { task.progress.coerceIn(0f, 1f) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(CircleShape)
                                )
                                Text(
                                    text = "${(task.progress * 100).toInt()}% • ${task.speedLabel?.takeIf { it.isNotBlank() } ?: task.status.name} • ${task.formatBadge ?: task.preset.label}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                if (filteredEntries.isEmpty() && activeDownloads.isEmpty()) {
                    item(key = "dl_empty") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(36.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Download,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(44.dp)
                            )
                            Text(
                                text = "No downloads in this category",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Media & documents downloaded in OneCraft appear here grouped by date.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    groupedByDate.forEach { (dateLabel, entries) ->
                        item(key = "dl_date_$dateLabel") {
                            Text(
                                text = dateLabel,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                            )
                        }
                        items(entries, key = { it.id }) { entry ->
                            var showMenu by remember { mutableStateOf(false) }
                            val icon = when (entry.category) {
                                "Video" -> Icons.Rounded.Movie
                                "Audio" -> Icons.Rounded.AudioFile
                                "Documents" -> Icons.Rounded.Description
                                else -> Icons.Rounded.InsertDriveFile
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        if (entry.linkedTrack != null) {
                                            onPlayTrack(entry.linkedTrack, tracks)
                                        } else if (entry.uriString.isNotBlank()) {
                                            onOpenDocumentUri(Uri.parse(entry.uriString), entry.name)
                                        }
                                    }
                                    .padding(horizontal = 16.dp, vertical = 10.dp)
                                    .testTag("download_row_${entry.id}"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(MaterialTheme.colorScheme.secondaryContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = entry.category,
                                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = entry.name,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${formatBytes(entry.sizeBytes)} • ${entry.sourceLabel}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Box {
                                    IconButton(onClick = { showMenu = true }) {
                                        Icon(Icons.Rounded.MoreVert, contentDescription = "File options")
                                    }
                                    DropdownMenu(
                                        expanded = showMenu,
                                        onDismissRequest = { showMenu = false }
                                    ) {
                                        DropdownMenuItem(
                                            text = { Text("Play / Open") },
                                            onClick = {
                                                showMenu = false
                                                if (entry.linkedTrack != null) {
                                                    onPlayTrack(entry.linkedTrack, tracks)
                                                } else if (entry.uriString.isNotBlank()) {
                                                    onOpenDocumentUri(Uri.parse(entry.uriString), entry.name)
                                                }
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text("Share") },
                                            onClick = {
                                                showMenu = false
                                                if (entry.linkedTrack != null) {
                                                    onShareTrack(entry.linkedTrack)
                                                } else if (entry.localPath != null) {
                                                    runCatching {
                                                        val f = File(entry.localPath)
                                                        val contentUri = FileProvider.getUriForFile(
                                                            context,
                                                            "${context.packageName}.fileprovider",
                                                            f
                                                        )
                                                        val intent = Intent(Intent.ACTION_SEND).apply {
                                                            type = "*/*"
                                                            putExtra(Intent.EXTRA_STREAM, contentUri)
                                                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                                        }
                                                        context.startActivity(Intent.createChooser(intent, "Share ${entry.name}"))
                                                    }
                                                }
                                            }
                                        )
                                        if (entry.localPath != null) {
                                            DropdownMenuItem(
                                                text = { Text("Rename") },
                                                onClick = {
                                                    showMenu = false
                                                    renameEntry = entry
                                                    renameText = entry.name
                                                }
                                            )
                                        }
                                        DropdownMenuItem(
                                            text = { Text("File Info") },
                                            onClick = {
                                                showMenu = false
                                                infoEntry = entry
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text("Delete") },
                                            onClick = {
                                                showMenu = false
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
            }
        }
    }

    infoEntry?.let { entry ->
        AlertDialog(
            onDismissRequest = { infoEntry = null },
            title = { Text("File Info") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Name: ${entry.name}", style = MaterialTheme.typography.bodySmall)
                    Text("Category: ${entry.category}", style = MaterialTheme.typography.bodySmall)
                    Text("Size: ${formatBytes(entry.sizeBytes)}", style = MaterialTheme.typography.bodySmall)
                    Text("Source: ${entry.sourceLabel}", style = MaterialTheme.typography.bodySmall)
                    Text("Location: ${entry.localPath ?: entry.uriString}", style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                TextButton(onClick = { infoEntry = null }) { Text("Done") }
            }
        )
    }

    renameEntry?.let { entry ->
        AlertDialog(
            onDismissRequest = { renameEntry = null },
            title = { Text("Rename File") },
            text = {
                OutlinedTextField(
                    value = renameText,
                    onValueChange = { renameText = it },
                    singleLine = true,
                    label = { Text("Filename") }
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val path = entry.localPath
                        if (path != null && renameText.isNotBlank()) {
                            runCatching {
                                val src = File(path)
                                val dst = File(src.parentFile, renameText.trim())
                                if (src.exists()) src.renameTo(dst)
                            }
                            refreshKey++
                        }
                        renameEntry = null
                    }
                ) { Text("Rename") }
            },
            dismissButton = {
                TextButton(onClick = { renameEntry = null }) { Text("Cancel") }
            }
        )
    }
}
