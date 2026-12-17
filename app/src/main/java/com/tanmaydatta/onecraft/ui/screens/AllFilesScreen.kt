/*
 * OneCraft — Offline All Files Browser (OpenTune M3 Adaptive Theme)
 * Copyright (C) 2025-2026 Tanmay Datta
 * Strictly deduplicated local file browser with OpenTune sort, star, and action sheet.
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.tanmaydatta.onecraft.ui.screens

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.AddToHomeScreen
import androidx.compose.material.icons.rounded.CallSplit
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DriveFileRenameOutline
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Merge
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RestoreFromTrash
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import com.tanmaydatta.onecraft.MainActivity
import com.tanmaydatta.onecraft.R
import com.tanmaydatta.onecraft.data.local.DocumentRecordEntity
import com.tanmaydatta.onecraft.docs.DocCategory
import com.tanmaydatta.onecraft.docs.DocumentRepository
import com.tanmaydatta.onecraft.docs.OfficeDocumentEngine
import com.tanmaydatta.onecraft.docs.PdfToolsEngine
import com.tanmaydatta.onecraft.ui.component.OpenTuneModalSheet
import com.tanmaydatta.onecraft.ui.component.OpenTuneSearchBar
import com.tanmaydatta.onecraft.ui.studio.OneCraftStorageExporter
import com.tanmaydatta.onecraft.ui.studio.PdfStudioInitialAction
import com.tanmaydatta.onecraft.ui.theme.glassBorderColor
import com.tanmaydatta.onecraft.ui.theme.oneCraftDividerColor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class FileBrowserSort(val label: String) {
    NAME("Name"),
    SIZE("File size"),
    MODIFIED("Last modified"),
    VIEWED("Last visited")
}

@Composable
fun AllFilesScreen(
    category: DocCategory,
    initialFolderFilter: String? = null,
    activeDocuments: List<DocumentRecordEntity>,
    trashedDocuments: List<DocumentRecordEntity>,
    onBack: () -> Unit,
    onRefreshScan: () -> Unit,
    onOpenDocument: (DocumentRecordEntity) -> Unit,
    onOpenDocumentWithAction: (DocumentRecordEntity, PdfStudioInitialAction) -> Unit = { doc, _ -> onOpenDocument(doc) },
    onToggleFavorite: (DocumentRecordEntity) -> Unit,
    onRenameDocument: (DocumentRecordEntity, String) -> Unit = { _, _ -> },
    onShareDocument: (DocumentRecordEntity) -> Unit = {},
    onDocumentSaved: (Uri, String) -> Unit = { _, _ -> },
    onMoveToTrash: (List<String>) -> Unit,
    onRestoreFromTrash: (List<String>) -> Unit,
    onDeletePermanently: (List<String>) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val cs = MaterialTheme.colorScheme

    BackHandler { onBack() }

    var activeCategory by remember(category) { mutableStateOf(category) }
    var activeFolder by remember(initialFolderFilter) { mutableStateOf(initialFolderFilter) }
    var showSearchBar by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var sortBy by remember { mutableStateOf(FileBrowserSort.MODIFIED) }
    var sortDescending by remember { mutableStateOf(true) }
    var showSortMenu by remember { mutableStateOf(false) }
    var selectionMode by remember { mutableStateOf(false) }
    val selectedUris = remember { mutableStateListOf<String>() }

    var actionSheetDoc by remember { mutableStateOf<DocumentRecordEntity?>(null) }
    var renameTargetDoc by remember { mutableStateOf<DocumentRecordEntity?>(null) }
    var infoTargetDoc by remember { mutableStateOf<DocumentRecordEntity?>(null) }

    val dedupedActive = remember(activeDocuments) { DocumentRepository.deduplicateDocuments(activeDocuments) }
    val dedupedTrashed = remember(trashedDocuments) { DocumentRepository.deduplicateDocuments(trashedDocuments) }

    val foldersSummary = remember(dedupedActive) {
        dedupedActive.groupBy { it.parentFolder }
            .map { (folder, docs) -> folder to docs.size }
            .sortedByDescending { it.second }
    }

    val displayedDocs = remember(
        dedupedActive,
        dedupedTrashed,
        activeCategory,
        activeFolder,
        searchQuery,
        sortBy,
        sortDescending
    ) {
        val base = when (activeCategory) {
            DocCategory.ALL -> dedupedActive
            DocCategory.FAVORITES -> dedupedActive.filter { it.isFavorite }
            DocCategory.RECYCLE_BIN -> dedupedTrashed
            DocCategory.DIRECTORIES -> if (activeFolder != null) {
                dedupedActive.filter { it.parentFolder == activeFolder }
            } else {
                dedupedActive
            }
            else -> dedupedActive.filter { it.category == activeCategory.key }
        }
        val q = searchQuery.trim().lowercase(Locale.US)
        val filtered = if (q.isEmpty()) base else base.filter {
            it.displayName.lowercase(Locale.US).contains(q) || it.parentFolder.lowercase(Locale.US).contains(q)
        }
        val comparator: Comparator<DocumentRecordEntity> = when (sortBy) {
            FileBrowserSort.NAME -> compareBy { it.displayName.lowercase(Locale.US) }
            FileBrowserSort.SIZE -> compareBy { it.sizeBytes }
            FileBrowserSort.MODIFIED -> compareBy { it.modifiedAtMs }
            FileBrowserSort.VIEWED -> compareBy { maxOf(it.lastOpenedAtMs, it.modifiedAtMs) }
        }
        if (sortDescending) filtered.sortedWith(comparator.reversed()) else filtered.sortedWith(comparator)
    }

    val headerTitle = activeFolder ?: when (activeCategory) {
        DocCategory.ALL -> "All files"
        DocCategory.RECYCLE_BIN -> "Recycle bin"
        else -> activeCategory.label
    }

    Surface(
        color = cs.background,
        modifier = Modifier
            .fillMaxSize()
            .testTag("all_files_screen")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = {
                        when {
                            selectionMode -> {
                                selectionMode = false
                                selectedUris.clear()
                            }
                            activeFolder != null -> activeFolder = null
                            else -> onBack()
                        }
                    },
                    modifier = Modifier.testTag("all_files_back_btn")
                ) {
                    Icon(
                        imageVector = if (selectionMode) Icons.Rounded.Close else Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = cs.onBackground
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (selectionMode) "${selectedUris.size} selected" else headerTitle,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = cs.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!selectionMode) {
                        Text(
                            text = "${displayedDocs.size} file${if (displayedDocs.size == 1) "" else "s"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant
                        )
                    }
                }
                IconButton(onClick = { showSearchBar = !showSearchBar }) {
                    Icon(Icons.Rounded.Search, contentDescription = "Search", tint = cs.onBackground)
                }
                IconButton(onClick = {
                    selectionMode = !selectionMode
                    if (!selectionMode) selectedUris.clear()
                }) {
                    Icon(
                        imageVector = Icons.Rounded.Checklist,
                        contentDescription = "Select multiple",
                        tint = if (selectionMode) cs.primary else cs.onBackground
                    )
                }
                Box {
                    IconButton(onClick = { showSortMenu = true }) {
                        Icon(Icons.AutoMirrored.Rounded.Sort, contentDescription = "Sort", tint = cs.onBackground)
                    }
                    DropdownMenu(
                        expanded = showSortMenu,
                        onDismissRequest = { showSortMenu = false },
                        containerColor = cs.surfaceContainerHigh
                    ) {
                        FileBrowserSort.entries.forEach { opt ->
                            val selected = sortBy == opt
                            DropdownMenuItem(
                                text = {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        RadioButton(
                                            selected = selected,
                                            onClick = null
                                        )
                                        Text(
                                            text = opt.label + if (selected) (if (sortDescending) " ↓" else " ↑") else "",
                                            color = cs.onSurface,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                                        )
                                    }
                                },
                                onClick = {
                                    if (sortBy == opt) {
                                        sortDescending = !sortDescending
                                    } else {
                                        sortBy = opt
                                        sortDescending = opt != FileBrowserSort.NAME
                                    }
                                    showSortMenu = false
                                }
                            )
                        }
                        HorizontalDivider(color = cs.oneCraftDividerColor())
                        DropdownMenuItem(
                            text = { Text("Refresh local scan", color = cs.onSurface) },
                            leadingIcon = { Icon(Icons.Rounded.Refresh, contentDescription = null, tint = cs.onSurface) },
                            onClick = {
                                showSortMenu = false
                                onRefreshScan()
                            }
                        )
                    }
                }
            }

            if (showSearchBar) {
                OpenTuneSearchBar(
                    query = searchQuery,
                    onQueryChange = { searchQuery = it },
                    placeholder = "Search filename or folder…",
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
                )
            }

            LazyRow(
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(DocCategory.entries) { cat ->
                    val selected = activeCategory == cat
                    FilterChip(
                        selected = selected,
                        onClick = {
                            activeCategory = cat
                            activeFolder = null
                            selectedUris.clear()
                            selectionMode = false
                        },
                        label = {
                            Text(
                                text = cat.label,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                            )
                        },
                        shape = CircleShape,
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = cs.surfaceContainerLow,
                            labelColor = cs.onSurface,
                            selectedContainerColor = cs.primary,
                            selectedLabelColor = cs.onPrimary
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = cs.glassBorderColor(),
                            selectedBorderColor = Color.Transparent
                        )
                    )
                }
            }

            HorizontalDivider(color = cs.oneCraftDividerColor(), thickness = 0.8.dp)

            if (activeCategory == DocCategory.DIRECTORIES && activeFolder == null) {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(foldersSummary, key = { it.first }) { (folderName, count) ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = cs.surfaceContainerLow,
                            border = BorderStroke(0.6.dp, cs.glassBorderColor()),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { activeFolder = folderName }
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(cs.primary.copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.Folder, contentDescription = null, tint = cs.primary)
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(folderName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = cs.onSurface)
                                    Text("$count document(s)", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(vertical = 6.dp)
                ) {
                    if (displayedDocs.isEmpty()) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(32.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (activeCategory == DocCategory.RECYCLE_BIN) {
                                        "Recycle bin is empty.\nDeleted files stay here for 30 days."
                                    } else {
                                        "No documents found in $headerTitle."
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = cs.onSurfaceVariant
                                )
                            }
                        }
                    } else {
                        items(displayedDocs, key = { it.uriString }) { doc ->
                            val isSelected = doc.uriString in selectedUris
                            OneReadDocumentRow(
                                doc = doc,
                                selectionMode = selectionMode,
                                isSelected = isSelected,
                                onClick = {
                                    if (selectionMode) {
                                        if (isSelected) selectedUris.remove(doc.uriString) else selectedUris.add(doc.uriString)
                                    } else if (activeCategory == DocCategory.RECYCLE_BIN) {
                                        actionSheetDoc = doc
                                    } else {
                                        onOpenDocument(doc)
                                    }
                                },
                                onToggleFavorite = { onToggleFavorite(doc) },
                                onMoreClick = { actionSheetDoc = doc }
                            )
                            HorizontalDivider(
                                color = cs.oneCraftDividerColor(),
                                modifier = Modifier.padding(start = 68.dp, end = 16.dp)
                            )
                        }
                    }
                }
            }

            if (selectionMode && selectedUris.isNotEmpty()) {
                Surface(color = cs.surfaceContainerHigh, shadowElevation = 8.dp) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (activeCategory == DocCategory.RECYCLE_BIN) {
                            Button(
                                onClick = {
                                    onRestoreFromTrash(selectedUris.toList())
                                    selectedUris.clear()
                                    selectionMode = false
                                },
                                shape = CircleShape,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.RestoreFromTrash, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Restore (${selectedUris.size})")
                            }
                            Button(
                                onClick = {
                                    onDeletePermanently(selectedUris.toList())
                                    selectedUris.clear()
                                    selectionMode = false
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = cs.error, contentColor = cs.onError),
                                shape = CircleShape,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Delete Forever")
                            }
                        } else {
                            OutlinedButton(
                                onClick = {
                                    onMoveToTrash(selectedUris.toList())
                                    selectedUris.clear()
                                    selectionMode = false
                                },
                                shape = CircleShape,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp), tint = cs.error)
                                Spacer(Modifier.width(6.dp))
                                Text("Delete ${selectedUris.size} file(s)", color = cs.error)
                            }
                        }
                    }
                }
            }
        }
    }

    actionSheetDoc?.let { doc ->
        val liveDoc = (dedupedActive + dedupedTrashed).firstOrNull { it.uriString == doc.uriString } ?: doc
        OneReadFileActionSheet(
            doc = liveDoc,
            onDismiss = { actionSheetDoc = null },
            onToggleFavorite = { onToggleFavorite(liveDoc) },
            onPrint = {
                actionSheetDoc = null
                printDocumentViaSystem(context, liveDoc, scope)
            },
            onRename = {
                actionSheetDoc = null
                renameTargetDoc = liveDoc
            },
            onManage = {
                actionSheetDoc = null
                if (liveDoc.category == DocCategory.PDF.key) {
                    onOpenDocumentWithAction(liveDoc, PdfStudioInitialAction.MANAGE_PAGES)
                } else {
                    onOpenDocument(liveDoc)
                }
            },
            onShare = {
                actionSheetDoc = null
                onShareDocument(liveDoc)
            },
            onPdfToImage = {
                actionSheetDoc = null
                scope.launch {
                    val base = liveDoc.displayName.substringBeforeLast('.')
                    PdfToolsEngine.exportPdfAsImages(context, Uri.parse(liveDoc.uriString), base, longImage = false)
                        .onSuccess { list -> Toast.makeText(context, "Exported ${list.size} image(s) to Pictures/OneCraft", Toast.LENGTH_SHORT).show() }
                        .onFailure { Toast.makeText(context, "Export failed: ${it.message}", Toast.LENGTH_SHORT).show() }
                }
            },
            onCompressPdf = {
                actionSheetDoc = null
                scope.launch {
                    val outName = "${liveDoc.displayName.substringBeforeLast('.')}_Compressed.pdf"
                    PdfToolsEngine.reducePdfSize(context, Uri.parse(liveDoc.uriString), outName)
                        .onSuccess { outUri ->
                            onDocumentSaved(outUri, outName)
                            Toast.makeText(context, "Saved $outName", Toast.LENGTH_SHORT).show()
                        }
                        .onFailure { Toast.makeText(context, "Compress failed: ${it.message}", Toast.LENGTH_SHORT).show() }
                }
            },
            onMergePdf = {
                actionSheetDoc = null
                onOpenDocumentWithAction(liveDoc, PdfStudioInitialAction.MERGE_PDF)
            },
            onSplitPdf = {
                actionSheetDoc = null
                onOpenDocumentWithAction(liveDoc, PdfStudioInitialAction.SPLIT_PDF)
            },
            onAddToHomeScreen = {
                actionSheetDoc = null
                pinDocumentShortcutToHome(context, liveDoc)
            },
            onInfo = {
                actionSheetDoc = null
                infoTargetDoc = liveDoc
            },
            onDelete = {
                actionSheetDoc = null
                onMoveToTrash(listOf(liveDoc.uriString))
            },
            onRestore = {
                actionSheetDoc = null
                onRestoreFromTrash(listOf(liveDoc.uriString))
            },
            onDeleteForever = {
                actionSheetDoc = null
                onDeletePermanently(listOf(liveDoc.uriString))
            }
        )
    }

    renameTargetDoc?.let { doc ->
        OneReadRenameDialog(
            doc = doc,
            onDismiss = { renameTargetDoc = null },
            onConfirmRename = { newName ->
                renameTargetDoc = null
                onRenameDocument(doc, newName)
            }
        )
    }

    infoTargetDoc?.let { doc ->
        OneReadFileInfoDialog(
            doc = doc,
            onDismiss = { infoTargetDoc = null }
        )
    }
}

@Composable
internal fun OneReadDocumentRow(
    doc: DocumentRecordEntity,
    selectionMode: Boolean = false,
    isSelected: Boolean = false,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onMoreClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val dateStr = remember(doc.modifiedAtMs) {
        SimpleDateFormat("MMM d, yyyy", Locale.US).format(Date(doc.modifiedAtMs))
    }
    val sizeStr = remember(doc.sizeBytes) { formatBytesReadable(doc.sizeBytes) }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick)
            .padding(start = 16.dp, end = 6.dp, top = 11.dp, bottom = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (selectionMode) {
            Icon(
                imageVector = if (isSelected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                contentDescription = "Select",
                tint = if (isSelected) cs.primary else cs.onSurfaceVariant,
                modifier = Modifier
                    .padding(end = 10.dp)
                    .size(22.dp)
            )
        }
        OneReadDocTypeBadge(category = doc.category, ext = doc.extension, size = 40.dp)
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = doc.displayName,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = cs.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = "$dateStr · $sizeStr · ${doc.parentFolder}",
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (!selectionMode) {
            IconButton(onClick = onToggleFavorite) {
                Icon(
                    imageVector = if (doc.isFavorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                    contentDescription = "Favorite",
                    tint = if (doc.isFavorite) Color(0xFFF59E0B) else cs.onSurfaceVariant,
                    modifier = Modifier.size(21.dp)
                )
            }
            IconButton(onClick = onMoreClick) {
                Icon(
                    imageVector = Icons.Rounded.MoreVert,
                    contentDescription = "File options",
                    tint = cs.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
internal fun OneReadDocTypeBadge(
    category: String,
    ext: String = "",
    size: Dp = 40.dp
) {
    val (bgColor, label) = when (category) {
        DocCategory.PDF.key -> Color(0xFFE53935) to "PDF"
        DocCategory.WORD.key -> Color(0xFF1E6EE8) to "W"
        DocCategory.EXCEL.key -> Color(0xFF188038) to "X"
        DocCategory.PPT.key -> Color(0xFFEA580C) to "P"
        else -> MaterialTheme.colorScheme.primary to ext.uppercase(Locale.US).ifBlank { "TXT" }.take(3)
    }
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(10.dp))
            .background(bgColor),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = Color.White,
            fontSize = if (label.length > 1) 11.sp else 18.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = (-0.3).sp
        )
    }
}

@Composable
internal fun OneReadFileActionSheet(
    doc: DocumentRecordEntity,
    onDismiss: () -> Unit,
    onToggleFavorite: () -> Unit,
    onPrint: () -> Unit,
    onRename: () -> Unit,
    onManage: () -> Unit,
    onShare: () -> Unit,
    onPdfToImage: () -> Unit,
    onCompressPdf: () -> Unit,
    onMergePdf: () -> Unit,
    onSplitPdf: () -> Unit,
    onAddToHomeScreen: () -> Unit,
    onInfo: () -> Unit,
    onDelete: () -> Unit,
    onRestore: () -> Unit,
    onDeleteForever: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val dateStr = remember(doc.modifiedAtMs) {
        SimpleDateFormat("MMM d, yyyy HH:mm", Locale.US).format(Date(doc.modifiedAtMs))
    }
    val sizeStr = remember(doc.sizeBytes) { formatBytesReadable(doc.sizeBytes) }

    OpenTuneModalSheet(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 18.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OneReadDocTypeBadge(category = doc.category, ext = doc.extension, size = 40.dp)
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = doc.displayName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = cs.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "$dateStr · $sizeStr",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant
                    )
                }
                IconButton(onClick = onToggleFavorite) {
                    Icon(
                        imageVector = if (doc.isFavorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                        contentDescription = "Favorite",
                        tint = if (doc.isFavorite) Color(0xFFF59E0B) else cs.onSurfaceVariant
                    )
                }
            }

            HorizontalDivider(color = cs.oneCraftDividerColor())
            Spacer(Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                DocActionSquareTile("Print", Icons.Rounded.Print, onPrint, Modifier.weight(1f))
                DocActionSquareTile("Rename", Icons.Rounded.DriveFileRenameOutline, onRename, Modifier.weight(1f))
                DocActionSquareTile("Manage", Icons.Rounded.GridView, onManage, Modifier.weight(1f))
                DocActionSquareTile("Share", Icons.Rounded.Share, onShare, Modifier.weight(1f))
            }

            Spacer(Modifier.height(14.dp))

            if (doc.category == DocCategory.PDF.key && !doc.isTrashed) {
                DocActionSheetRow("PDF to Image", Icons.Rounded.Image, onClick = onPdfToImage)
                DocActionSheetRow("Compress PDF", Icons.Rounded.Compress, onClick = onCompressPdf)
                DocActionSheetRow("Merge PDF", Icons.Rounded.Merge, onClick = onMergePdf)
                DocActionSheetRow("Split PDF", Icons.Rounded.CallSplit, onClick = onSplitPdf)
                HorizontalDivider(color = cs.oneCraftDividerColor(), modifier = Modifier.padding(vertical = 4.dp))
            }

            if (!doc.isTrashed) {
                DocActionSheetRow("Add to home screen", Icons.Rounded.AddToHomeScreen, onClick = onAddToHomeScreen)
            }
            DocActionSheetRow("Info", Icons.Rounded.Info, onClick = onInfo)

            if (doc.isTrashed) {
                DocActionSheetRow("Restore", Icons.Rounded.RestoreFromTrash, tint = Color(0xFF188038), onClick = onRestore)
                DocActionSheetRow("Delete Forever", Icons.Rounded.DeleteForever, tint = cs.error, onClick = onDeleteForever)
            } else {
                DocActionSheetRow("Delete", Icons.Rounded.DeleteOutline, tint = cs.error, onClick = onDelete)
            }
        }
    }
}

@Composable
private fun DocActionSquareTile(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = cs.surfaceContainerHigh,
        modifier = modifier
            .height(74.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(icon, contentDescription = label, tint = cs.onSurface, modifier = Modifier.size(22.dp))
            Spacer(Modifier.height(6.dp))
            Text(label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Medium, color = cs.onSurface, maxLines = 1)
        }
    }
}

@Composable
private fun DocActionSheetRow(
    label: String,
    icon: ImageVector,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(21.dp))
        Text(label, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium, color = tint)
    }
}

@Composable
internal fun OneReadRenameDialog(
    doc: DocumentRecordEntity,
    onDismiss: () -> Unit,
    onConfirmRename: (String) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    var nameDraft by remember(doc.uriString) {
        mutableStateOf(doc.displayName.substringBeforeLast('.').ifBlank { doc.displayName })
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = cs.surfaceContainerHigh,
        title = { Text("Rename file", fontWeight = FontWeight.Bold, color = cs.onSurface) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = nameDraft,
                    onValueChange = { nameDraft = it },
                    label = { Text("File name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (doc.extension.isNotBlank()) {
                    Text(
                        "Extension .${doc.extension.lowercase(Locale.US)} will be preserved automatically.",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = nameDraft.isNotBlank(),
                onClick = { onConfirmRename(nameDraft) }
            ) {
                Text("Rename")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
internal fun OneReadFileInfoDialog(
    doc: DocumentRecordEntity,
    onDismiss: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val fmt = remember { SimpleDateFormat("MMM d, yyyy · HH:mm", Locale.US) }
    val modifiedStr = remember(doc.modifiedAtMs) { fmt.format(Date(doc.modifiedAtMs)) }
    val viewedStr = remember(doc.lastOpenedAtMs) {
        if (doc.lastOpenedAtMs > 0L) fmt.format(Date(doc.lastOpenedAtMs)) else "Not opened yet"
    }
    val sizeStr = remember(doc.sizeBytes) { formatBytesReadable(doc.sizeBytes) }
    val displayPath = remember(doc.uriString, doc.parentFolder) {
        val uri = Uri.parse(doc.uriString)
        if (uri.scheme == "file" && !uri.path.isNullOrBlank()) uri.path!!
        else "${doc.parentFolder}/${doc.displayName}"
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = cs.surfaceContainerHigh,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OneReadDocTypeBadge(category = doc.category, ext = doc.extension, size = 34.dp)
                Text("File details", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = cs.onSurface)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                InfoFieldRow("Name", doc.displayName)
                InfoFieldRow("Size", "$sizeStr (${doc.sizeBytes} bytes)")
                InfoFieldRow("Path", displayPath)
                InfoFieldRow("Last modified", modifiedStr)
                InfoFieldRow("Last viewed", viewedStr)
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                shape = CircleShape,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("OK", fontWeight = FontWeight.Bold)
            }
        }
    )
}

@Composable
private fun InfoFieldRow(label: String, value: String) {
    val cs = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant, fontWeight = FontWeight.Medium)
        Text(value, style = MaterialTheme.typography.bodySmall, color = cs.onSurface, fontWeight = FontWeight.Medium)
    }
}

internal fun formatBytesReadable(bytes: Long): String {
    if (bytes <= 0L) return "0 KB"
    val kb = bytes / 1024.0
    if (kb < 1024.0) return "${kb.toInt().coerceAtLeast(1)} KB"
    val mb = kb / 1024.0
    if (mb < 1024.0) return String.format(Locale.US, "%.1f MB", mb)
    return String.format(Locale.US, "%.2f GB", mb / 1024.0)
}

internal fun printDocumentViaSystem(
    context: Context,
    doc: DocumentRecordEntity,
    scope: kotlinx.coroutines.CoroutineScope
) {
    val uri = Uri.parse(doc.uriString)
    if (doc.category == DocCategory.PDF.key) {
        PdfToolsEngine.printPdfUri(context, uri, doc.displayName)
        return
    }
    scope.launch(Dispatchers.IO) {
        runCatching {
            val pdfBytes = when (doc.category) {
                DocCategory.PPT.key -> {
                    val rawBytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                        ?: error("Cannot read presentation")
                    val slides = OfficeDocumentEngine.readPptxBytes(rawBytes)
                    OfficeDocumentEngine.renderSlidesToPdfBytes(slides, com.tanmaydatta.onecraft.docs.PptThemePreset.MIDNIGHT)
                }
                else -> {
                    val rich = OfficeDocumentEngine.readRichDocument(context, uri, doc.displayName).getOrThrow()
                    OfficeDocumentEngine.renderRichDocToPdfBytes(rich)
                }
            }
            val tmp = File(context.cacheDir, "print_${System.currentTimeMillis()}.pdf")
            tmp.writeBytes(pdfBytes)
            withContext(Dispatchers.Main) {
                PdfToolsEngine.printPdfUri(context, Uri.fromFile(tmp), doc.displayName)
            }
        }.onFailure { err ->
            withContext(Dispatchers.Main) {
                Toast.makeText(context, "Unable to print: ${err.message ?: "unsupported format"}", Toast.LENGTH_SHORT).show()
            }
        }
    }
}

internal fun pinDocumentShortcutToHome(context: Context, doc: DocumentRecordEntity) {
    runCatching {
        if (!ShortcutManagerCompat.isRequestPinShortcutSupported(context)) {
            Toast.makeText(context, "Home screen pinning is not supported by this launcher", Toast.LENGTH_SHORT).show()
            return
        }
        val intent = Intent(context, MainActivity::class.java).apply {
            action = Intent.ACTION_VIEW
            setDataAndType(Uri.parse(doc.uriString), doc.mimeType)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val shortcut = ShortcutInfoCompat.Builder(context, "doc_${doc.uriString.hashCode()}")
            .setShortLabel(doc.displayName.substringBeforeLast('.').take(18).ifBlank { doc.displayName })
            .setLongLabel(doc.displayName)
            .setIcon(IconCompat.createWithResource(context, R.mipmap.ic_launcher))
            .setIntent(intent)
            .build()
        val cbIntent = PendingIntent.getBroadcast(
            context,
            doc.uriString.hashCode(),
            Intent("com.tanmaydatta.onecraft.SHORTCUT_PINNED").setPackage(context.packageName),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        ShortcutManagerCompat.requestPinShortcut(context, shortcut, cbIntent.intentSender)
        Toast.makeText(context, "Shortcut requested for ${doc.displayName}", Toast.LENGTH_SHORT).show()
    }.onFailure {
        Toast.makeText(context, "Could not create home screen shortcut", Toast.LENGTH_SHORT).show()
    }
}
