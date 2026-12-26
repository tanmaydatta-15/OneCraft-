/*
 * OneCraft — Minimal Frosted PDF-Only Hub
 * Copyright (C) 2025-2026 Tanmay Datta
 * Clean monochrome/tonal glass PDF workspace: top-right Import/Scan (+),
 * 2 hero cards (Scan to PDF, Open / Merge PDF), pill filters (All · Recent · Favorites · Folders),
 * strictly .pdf document rows, and frosted PDF Tools modal sheet exposing all PdfCraft/Stirling tools.
 */
package com.tanmaydatta.onecraft.ui.pdf

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.text.format.Formatter
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CallSplit
import androidx.compose.material.icons.rounded.Compare
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.DriveFileRenameOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.FormatListNumbered
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.MergeType
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.TextSnippet
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tanmaydatta.onecraft.data.local.DocumentRecordEntity
import com.tanmaydatta.onecraft.docs.DocCategory
import com.tanmaydatta.onecraft.ui.studio.CraftStudioTool
import com.tanmaydatta.onecraft.ui.studio.PdfStudioInitialAction
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class PdfHubFilter(val label: String) {
    ALL("All"),
    RECENT("Recent"),
    FAVORITES("Favorites"),
    FOLDERS("Folders"),
}

private data class PdfToolItem(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val action: PdfStudioInitialAction,
)

private val pdfHubTools = listOf(
    PdfToolItem("Verify Signature", "Check e-Aadhaar / Gov / PKCS#7 trust", Icons.Rounded.Shield, PdfStudioInitialAction.VERIFY_SIGNATURE),
    PdfToolItem("Sign Document", "Incremental Digital ID / .p12 signing", Icons.Rounded.Draw, PdfStudioInitialAction.FILL_SIGN),
    PdfToolItem("Trust Store", "Import CCA / NIC / e-Mudhra / UIDAI CA", Icons.Rounded.Shield, PdfStudioInitialAction.TRUST_STORE),
    PdfToolItem("Edit text", "Edit existing PDF text", Icons.Rounded.Edit, PdfStudioInitialAction.EDIT_TEXT),
    PdfToolItem("Annotate", "Highlight, draw & mark up", Icons.Rounded.Draw, PdfStudioInitialAction.ANNOTATE),
    PdfToolItem("Add text", "Place new text blocks", Icons.Rounded.TextFields, PdfStudioInitialAction.ADD_TEXT),
    PdfToolItem("OCR", "Searchable text recognition", Icons.Rounded.TextSnippet, PdfStudioInitialAction.SEARCHABLE_OCR),
    PdfToolItem("Merge PDF", "Combine multiple PDFs", Icons.Rounded.MergeType, PdfStudioInitialAction.MERGE_PDF),
    PdfToolItem("Split PDF", "Ranges, parts, chapters, grid, max KB", Icons.Rounded.CallSplit, PdfStudioInitialAction.SPLIT_PDF),
    PdfToolItem("Manage pages", "Reorder, rotate & delete", Icons.Rounded.GridView, PdfStudioInitialAction.MANAGE_PAGES),
    PdfToolItem("Rotate / Auto", "Rotate pages or detect orientation", Icons.Rounded.Refresh, PdfStudioInitialAction.ROTATE_PAGES),
    PdfToolItem("Page Numbers", "Custom {n}/{total} footer/header", Icons.Rounded.FormatListNumbered, PdfStudioInitialAction.PAGE_NUMBERS),
    PdfToolItem("Remove Blank", "Auto-detect & drop empty white pages", Icons.Rounded.DeleteOutline, PdfStudioInitialAction.REMOVE_BLANK_PAGES),
    PdfToolItem("Crop & Scale", "Trim margins & resize", Icons.Rounded.Crop, PdfStudioInitialAction.CROP_SCALE),
    PdfToolItem("Odd-Even", "Interleave double-sided scans", Icons.Rounded.FormatListNumbered, PdfStudioInitialAction.ODD_EVEN_MERGE),
    PdfToolItem("Watermark", "Text/image tiled opacity watermark", Icons.Rounded.Description, PdfStudioInitialAction.WATERMARK),
    PdfToolItem("Flatten PDF", "Flatten forms or full rasterize", Icons.Rounded.AutoFixHigh, PdfStudioInitialAction.FLATTEN_PDF),
    PdfToolItem("Extract Images", "Save embedded images to gallery", Icons.Rounded.FolderOpen, PdfStudioInitialAction.EXTRACT_IMAGES),
    PdfToolItem("Remove Images", "Strip embedded images cleanly", Icons.Rounded.DeleteOutline, PdfStudioInitialAction.REMOVE_IMAGES),
    PdfToolItem("PDF Info & Meta", "Inspect fonts/perms & edit metadata", Icons.Rounded.Description, PdfStudioInitialAction.METADATA_EDITOR),
    PdfToolItem("Bookmarks / TOC", "Edit PDF outline / chapters", Icons.Rounded.FormatListNumbered, PdfStudioInitialAction.BOOKMARKS_EDITOR),
    PdfToolItem("Compress", "Reduce PDF file size (4 levels)", Icons.Rounded.Compress, PdfStudioInitialAction.COMPRESS_PDF),
    PdfToolItem("Decompress", "Strip stream compression filters", Icons.Rounded.Compress, PdfStudioInitialAction.DECOMPRESS_PDF),
    PdfToolItem("Export Format", "DOCX, RTF, HTML, MD, TXT, XLSX, PPTX", Icons.Rounded.TextSnippet, PdfStudioInitialAction.EXPORT_OFFICE),
    PdfToolItem("Compare", "Visual side-by-side diff", Icons.Rounded.Compare, PdfStudioInitialAction.COMPARE_PDF),
    PdfToolItem("Redact", "Permanently hide sensitive text", Icons.Rounded.Block, PdfStudioInitialAction.REDACT_PDF),
    PdfToolItem("Sanitize", "Strip hidden metadata & scripts", Icons.Rounded.Shield, PdfStudioInitialAction.SANITIZE_PDF),
    PdfToolItem("Bates Stamp", "Sequential legal numbering", Icons.Rounded.Description, PdfStudioInitialAction.BATES_STAMP),
    PdfToolItem("Protect PDF", "AES-256 password & permissions", Icons.Rounded.Shield, PdfStudioInitialAction.PROTECT_PDF),
    PdfToolItem("Unlock PDF", "Remove PDF password lock", Icons.Rounded.LockOpen, PdfStudioInitialAction.UNLOCK_PDF),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PdfHubScreen(
    activeDocuments: List<DocumentRecordEntity>,
    trashedDocuments: List<DocumentRecordEntity>,
    contentPadding: PaddingValues,
    onRefreshScan: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenPdfStudio: (Uri?, PdfStudioInitialAction) -> Unit,
    onOpenScanCraft: () -> Unit,
    onOpenDocumentRecord: (DocumentRecordEntity) -> Unit,
    onOpenDocumentWithAction: (DocumentRecordEntity, PdfStudioInitialAction) -> Unit,
    onOpenRecycleBin: () -> Unit,
    onOpenFolder: (String) -> Unit,
    onToggleFavorite: (DocumentRecordEntity) -> Unit,
    onRenameDocument: (DocumentRecordEntity, String) -> Unit,
    onShareDocument: (DocumentRecordEntity) -> Unit,
    onMoveToTrash: (List<DocumentRecordEntity>) -> Unit,
    onAddSafFolder: (Uri) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    PdfCraftTheme {
    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    var selectedFilter by remember { mutableStateOf(PdfHubFilter.ALL) }
    var searchQuery by remember { mutableStateOf("") }
    var showSearch by remember { mutableStateOf(false) }
    var showToolsSheet by remember { mutableStateOf(false) }
    var showImportMenu by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<DocumentRecordEntity?>(null) }
    var renameText by remember { mutableStateOf("") }
    var hasAllFilesAccess by remember {
        mutableStateOf(com.tanmaydatta.onecraft.docs.DocumentRepository.hasAllFilesAccess())
    }

    val openPdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onOpenPdfStudio(uri, PdfStudioInitialAction.NONE)
        }
    }

    val pickFolderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            onAddSafFolder(uri)
        }
    }

    val allFilesSettingsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        hasAllFilesAccess = com.tanmaydatta.onecraft.docs.DocumentRepository.hasAllFilesAccess()
        onRefreshScan()
    }

    val legacyStorageLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        onRefreshScan()
    }

    val requestStorageAccess: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val appIntent = Intent(
                Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                Uri.parse("package:${context.packageName}")
            )
            runCatching {
                allFilesSettingsLauncher.launch(appIntent)
            }.onFailure {
                runCatching {
                    allFilesSettingsLauncher.launch(Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION))
                }
            }
        } else {
            runCatching { legacyStorageLauncher.launch(Manifest.permission.READ_EXTERNAL_STORAGE) }
        }
        Unit
    }

    val pdfOnly = remember(activeDocuments) {
        activeDocuments.filter {
            it.category.equals(DocCategory.PDF.key, ignoreCase = true) ||
                it.extension.equals("pdf", ignoreCase = true) ||
                it.displayName.endsWith(".pdf", ignoreCase = true)
        }
    }
    val trashedPdfCount = remember(trashedDocuments) {
        trashedDocuments.count {
            it.category.equals(DocCategory.PDF.key, ignoreCase = true) ||
                it.extension.equals("pdf", ignoreCase = true) ||
                it.displayName.endsWith(".pdf", ignoreCase = true)
        }
    }

    val filteredDocs = remember(pdfOnly, selectedFilter, searchQuery) {
        val base = when (selectedFilter) {
            PdfHubFilter.ALL -> pdfOnly.sortedByDescending { it.modifiedAtMs }
            PdfHubFilter.RECENT -> pdfOnly.sortedByDescending { maxOf(it.lastOpenedAtMs, it.modifiedAtMs) }
            PdfHubFilter.FAVORITES -> pdfOnly.filter { it.isFavorite }.sortedByDescending { it.modifiedAtMs }
            PdfHubFilter.FOLDERS -> pdfOnly
        }
        val q = searchQuery.trim().lowercase(Locale.US)
        if (q.isEmpty()) base else base.filter {
            it.displayName.lowercase(Locale.US).contains(q) || it.parentFolder.lowercase(Locale.US).contains(q)
        }
    }

    val folderGroups = remember(filteredDocs) {
        filteredDocs.groupBy { it.parentFolder.ifBlank { "Downloads" } }
            .entries
            .sortedByDescending { it.value.size }
    }

    val dateFormatter = remember { SimpleDateFormat("dd MMM yyyy", Locale.getDefault()) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("pdf_hub_screen"),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 8.dp,
            bottom = contentPadding.calculateBottomPadding() + 16.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Frosted Header
        item(key = "header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(top = 6.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "PDF",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = cs.onBackground,
                    )
                    Text(
                        text = if (pdfOnly.isEmpty()) "Offline PDF studio" else "${pdfOnly.size} PDF files on device",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant,
                    )
                }
                IconButton(
                    onClick = { showSearch = !showSearch },
                    modifier = Modifier.testTag("pdf_hub_search_btn"),
                ) {
                    Icon(Icons.Rounded.Search, contentDescription = "Search PDFs", tint = cs.onSurface)
                }
                IconButton(
                    onClick = onRefreshScan,
                    modifier = Modifier.testTag("pdf_hub_refresh_btn"),
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Rescan PDFs", tint = cs.onSurface)
                }
                Box {
                    Surface(
                        onClick = { showImportMenu = true },
                        shape = CircleShape,
                        color = cs.surfaceContainerHigh.copy(alpha = 0.9f),
                        border = BorderStroke(0.75.dp, cs.outlineVariant.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("pdf_hub_import_btn"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Add, contentDescription = "Import or scan PDF", tint = cs.onSurface)
                        }
                    }
                    DropdownMenu(
                        expanded = showImportMenu,
                        onDismissRequest = { showImportMenu = false },
                    ) {
                        DropdownMenuItem(
                            text = { Text("Import PDF from device") },
                            leadingIcon = { Icon(Icons.Rounded.PictureAsPdf, null) },
                            onClick = {
                                showImportMenu = false
                                runCatching { openPdfLauncher.launch(arrayOf("application/pdf")) }
                            },
                        )
                        DropdownMenuItem(
                            text = { Text("Pick Folder") },
                            leadingIcon = { Icon(Icons.Rounded.CreateNewFolder, null) },
                            onClick = {
                                showImportMenu = false
                                runCatching { pickFolderLauncher.launch(null) }
                            },
                        )
                        if (!hasAllFilesAccess) {
                            DropdownMenuItem(
                                text = { Text("Grant Storage Access") },
                                leadingIcon = { Icon(Icons.Rounded.FolderOpen, null) },
                                onClick = {
                                    showImportMenu = false
                                    requestStorageAccess()
                                },
                            )
                        }
                        DropdownMenuItem(
                            text = { Text("Scan document to PDF") },
                            leadingIcon = { Icon(Icons.Rounded.DocumentScanner, null) },
                            onClick = {
                                showImportMenu = false
                                onOpenScanCraft()
                            },
                        )
                        DropdownMenuItem(
                            text = { Text("All PDF Tools") },
                            leadingIcon = { Icon(Icons.Rounded.Tune, null) },
                            onClick = {
                                showImportMenu = false
                                showToolsSheet = true
                            },
                        )
                        DropdownMenuItem(
                            text = { Text("Settings") },
                            leadingIcon = { Icon(Icons.Rounded.Tune, null) },
                            onClick = {
                                showImportMenu = false
                                onOpenSettings()
                            },
                        )
                    }
                }
            }
        }

        if (showSearch) {
            item(key = "search_bar") {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Filter PDF files…") },
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pdf_hub_search_input"),
                )
            }
        }

        // 2 Hero Cards: Scan to PDF & Open / Merge PDF
        item(key = "hero_cards") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(
                    onClick = onOpenScanCraft,
                    shape = RoundedCornerShape(22.dp),
                    color = cs.surfaceContainerHigh.copy(alpha = 0.88f),
                    border = BorderStroke(0.75.dp, cs.outlineVariant.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("pdf_hero_scan"),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(cs.primary.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Rounded.DocumentScanner, null, tint = cs.primary, modifier = Modifier.size(22.dp))
                        }
                        Text(
                            text = "Scan to PDF",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = cs.onSurface,
                        )
                        Text(
                            text = "Camera OCR & crop",
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant,
                        )
                    }
                }
                Surface(
                    onClick = { showToolsSheet = true },
                    shape = RoundedCornerShape(22.dp),
                    color = cs.surfaceContainerHigh.copy(alpha = 0.88f),
                    border = BorderStroke(0.75.dp, cs.outlineVariant.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("pdf_hero_tools"),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(cs.onSurface.copy(alpha = 0.1f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Rounded.MergeType, null, tint = cs.onSurface, modifier = Modifier.size(22.dp))
                        }
                        Text(
                            text = "Open / Merge PDF",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = cs.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "${pdfHubTools.size} offline tools",
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        // Pill Filters
        item(key = "filters") {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                items(PdfHubFilter.entries, key = { it.name }) { filter ->
                    val selected = filter == selectedFilter
                    Surface(
                        onClick = { selectedFilter = filter },
                        shape = CircleShape,
                        color = if (selected) cs.onSurface else cs.surfaceContainerHigh.copy(alpha = 0.72f),
                        border = BorderStroke(0.75.dp, if (selected) cs.onSurface else cs.outlineVariant.copy(alpha = 0.4f)),
                        modifier = Modifier
                            .height(40.dp)
                            .testTag("pdf_filter_${filter.name.lowercase()}"),
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 16.dp),
                        ) {
                            Text(
                                text = filter.label,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Medium,
                                color = if (selected) cs.surface else cs.onSurface,
                            )
                        }
                    }
                }
            }
        }

        // List / Folders Content
        if (filteredDocs.isEmpty()) {
            item(key = "empty") {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = cs.surfaceContainerLow.copy(alpha = 0.8f),
                    border = BorderStroke(0.75.dp, cs.outlineVariant.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            Icons.Rounded.PictureAsPdf,
                            contentDescription = null,
                            tint = cs.onSurfaceVariant,
                            modifier = Modifier.size(36.dp),
                        )
                        Text(
                            text = if (selectedFilter == PdfHubFilter.FAVORITES) "No favorite PDFs yet" else "No PDFs found",
                            style = MaterialTheme.typography.titleMedium,
                            color = cs.onSurface,
                        )
                        Text(
                            text = "Tap + to import a PDF, pick a folder, or scan a paper document.",
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant,
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (!hasAllFilesAccess) {
                                Button(
                                    onClick = requestStorageAccess,
                                    shape = CircleShape,
                                    modifier = Modifier.testTag("pdf_grant_storage_btn"),
                                ) {
                                    Icon(Icons.Rounded.FolderOpen, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Grant Storage Access")
                                }
                            }
                            FilledTonalButton(
                                onClick = { runCatching { pickFolderLauncher.launch(null) } },
                                shape = CircleShape,
                                modifier = Modifier.testTag("pdf_pick_folder_btn"),
                            ) {
                                Icon(Icons.Rounded.CreateNewFolder, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Pick Folder")
                            }
                        }
                    }
                }
            }
        } else if (selectedFilter == PdfHubFilter.FOLDERS) {
            items(folderGroups, key = { "folder:${it.key}" }) { (folder, docs) ->
                Surface(
                    onClick = { onOpenFolder(folder) },
                    shape = RoundedCornerShape(18.dp),
                    color = cs.surfaceContainerLow.copy(alpha = 0.85f),
                    border = BorderStroke(0.75.dp, cs.outlineVariant.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(cs.onSurface.copy(alpha = 0.08f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Rounded.Folder, null, tint = cs.onSurface)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = folder,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = cs.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${docs.size} PDF${if (docs.size == 1) "" else "s"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        } else {
            items(filteredDocs.size, key = { idx -> "${filteredDocs[idx].uriString}#$idx" }) { idx ->
                val doc = filteredDocs[idx]
                PdfRowCard(
                    doc = doc,
                    sizeLabel = Formatter.formatShortFileSize(context, doc.sizeBytes.coerceAtLeast(0L)),
                    dateLabel = dateFormatter.format(Date(doc.modifiedAtMs)),
                    onClick = { onOpenDocumentRecord(doc) },
                    onOpenWithAction = { action -> onOpenDocumentWithAction(doc, action) },
                    onToggleFavorite = { onToggleFavorite(doc) },
                    onRename = {
                        renameTarget = doc
                        renameText = doc.displayName
                    },
                    onShare = { onShareDocument(doc) },
                    onTrash = { onMoveToTrash(listOf(doc)) },
                )
            }
        }
    }

    if (showToolsSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showToolsSheet = false },
            sheetState = sheetState,
            containerColor = cs.surfaceContainerHigh.copy(alpha = 0.96f),
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "PDF Tools",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = cs.onSurface,
                        )
                        Text(
                            text = "100% offline PdfCraft & Stirling PDF toolbox",
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant,
                        )
                    }
                    TextButton(
                        onClick = {
                            showToolsSheet = false
                            onOpenRecycleBin()
                        },
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Bin ($trashedPdfCount)")
                    }
                }
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.height(420.dp),
                ) {
                    items(pdfHubTools, key = { it.action.name }) { tool ->
                        Surface(
                            onClick = {
                                showToolsSheet = false
                                onOpenPdfStudio(null, tool.action)
                            },
                            shape = RoundedCornerShape(16.dp),
                            color = cs.surfaceContainerLow.copy(alpha = 0.9f),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(cs.onSurface.copy(alpha = 0.08f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(tool.icon, null, tint = cs.onSurface, modifier = Modifier.size(20.dp))
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = tool.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = cs.onSurface,
                                    )
                                    Text(
                                        text = tool.subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = cs.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    renameTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            title = { Text("Rename PDF") },
            text = {
                OutlinedTextField(
                    value = renameText,
                    onValueChange = { renameText = it },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val cleaned = renameText.trim()
                        if (cleaned.isNotBlank()) onRenameDocument(target, cleaned)
                        renameTarget = null
                    },
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { renameTarget = null }) { Text("Cancel") }
            },
        )
    }
    }
}

@Composable
private fun PdfRowCard(
    doc: DocumentRecordEntity,
    sizeLabel: String,
    dateLabel: String,
    onClick: () -> Unit,
    onOpenWithAction: (PdfStudioInitialAction) -> Unit,
    onToggleFavorite: () -> Unit,
    onRename: () -> Unit,
    onShare: () -> Unit,
    onTrash: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    var menuOpen by remember { mutableStateOf(false) }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = cs.surfaceContainerLow.copy(alpha = 0.88f),
        border = BorderStroke(0.75.dp, cs.outlineVariant.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(cs.onSurface.copy(alpha = 0.08f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, tint = cs.onSurface, modifier = Modifier.size(22.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = doc.displayName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = cs.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "$sizeLabel · $dateLabel · ${doc.parentFolder.ifBlank { "Device" }}",
                    style = MaterialTheme.typography.bodySmall,
                    fontSize = 12.sp,
                    color = cs.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            IconButton(onClick = onToggleFavorite) {
                Icon(
                    imageVector = if (doc.isFavorite) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                    contentDescription = if (doc.isFavorite) "Remove favorite" else "Favorite",
                    tint = if (doc.isFavorite) cs.primary else cs.onSurfaceVariant,
                )
            }
            Box {
                IconButton(onClick = { menuOpen = true }) {
                    Icon(Icons.Rounded.MoreVert, contentDescription = "More options", tint = cs.onSurfaceVariant)
                }
                DropdownMenu(
                    expanded = menuOpen,
                    onDismissRequest = { menuOpen = false },
                ) {
                    DropdownMenuItem(
                        text = { Text("Annotate") },
                        leadingIcon = { Icon(Icons.Rounded.Draw, null) },
                        onClick = { menuOpen = false; onOpenWithAction(PdfStudioInitialAction.ANNOTATE) },
                    )
                    DropdownMenuItem(
                        text = { Text("Fill & Sign") },
                        leadingIcon = { Icon(Icons.Rounded.AutoFixHigh, null) },
                        onClick = { menuOpen = false; onOpenWithAction(PdfStudioInitialAction.FILL_SIGN) },
                    )
                    DropdownMenuItem(
                        text = { Text("Compress") },
                        leadingIcon = { Icon(Icons.Rounded.Compress, null) },
                        onClick = { menuOpen = false; onOpenWithAction(PdfStudioInitialAction.COMPRESS_PDF) },
                    )
                    DropdownMenuItem(
                        text = { Text("Rename") },
                        leadingIcon = { Icon(Icons.Rounded.DriveFileRenameOutline, null) },
                        onClick = { menuOpen = false; onRename() },
                    )
                    DropdownMenuItem(
                        text = { Text("Share") },
                        leadingIcon = { Icon(Icons.Rounded.Share, null) },
                        onClick = { menuOpen = false; onShare() },
                    )
                    DropdownMenuItem(
                        text = { Text("Move to Bin") },
                        leadingIcon = { Icon(Icons.Rounded.DeleteOutline, null) },
                        onClick = { menuOpen = false; onTrash() },
                    )
                }
            }
        }
    }
}
