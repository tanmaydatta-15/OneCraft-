/*
 * OneCraft — Unified Offline-First Media & Creative Suite
 * Copyright (C) 2025-2026 Tanmay Datta
 * OpenTune-themed Offline Docs Hub (Home, Recent, Settings, Stirling PDF Tools).
 * 100% offline/local-first — zero ads, zero VIP badges, zero sign-in prompts.
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.tanmaydatta.onecraft.ui.screens

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.BorderColor
import androidx.compose.material.icons.rounded.CallSplit
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.Compare
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.FindInPage
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.FormatListNumbered
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.InsertDriveFile
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Merge
import androidx.compose.material.icons.rounded.MergeType
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PostAdd
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.ScreenLockPortrait
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Slideshow
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.TextSnippet
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.tanmaydatta.onecraft.data.local.DocsLanguagePref
import com.tanmaydatta.onecraft.data.local.DocumentRecordEntity
import com.tanmaydatta.onecraft.data.local.OneCraftSettings
import com.tanmaydatta.onecraft.data.local.ScanCropModePref
import com.tanmaydatta.onecraft.data.local.ThemeModePref
import com.tanmaydatta.onecraft.docs.DocCategory
import com.tanmaydatta.onecraft.docs.DocumentRepository
import com.tanmaydatta.onecraft.docs.OfflineDocTemplate
import com.tanmaydatta.onecraft.docs.OfflineTemplatesCatalog
import com.tanmaydatta.onecraft.docs.OfficeDocumentEngine
import com.tanmaydatta.onecraft.docs.PdfToolsEngine
import com.tanmaydatta.onecraft.docs.PptThemePreset
import com.tanmaydatta.onecraft.docs.RichBlockType
import com.tanmaydatta.onecraft.docs.RichDocBlock
import com.tanmaydatta.onecraft.docs.RichDocDocument
import com.tanmaydatta.onecraft.docs.RichDocSpan
import com.tanmaydatta.onecraft.ui.component.OneCraftGlassIconPill
import com.tanmaydatta.onecraft.ui.component.OneCraftSegmentedPill
import com.tanmaydatta.onecraft.ui.component.OneCraftSwitch
import com.tanmaydatta.onecraft.ui.component.OpenTuneModalSheet
import com.tanmaydatta.onecraft.ui.component.OpenTuneSearchBar
import com.tanmaydatta.onecraft.ui.studio.CraftStudioTool
import com.tanmaydatta.onecraft.ui.studio.OneCraftStorageExporter
import com.tanmaydatta.onecraft.ui.studio.PdfStudioInitialAction
import com.tanmaydatta.onecraft.ui.theme.glassBorderColor
import com.tanmaydatta.onecraft.ui.theme.oneCraftDividerColor
import com.tanmaydatta.onecraft.ui.theme.oneCraftGlassSurface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

private enum class DocsSubTab(val label: String) {
    HOME("Home"),
    RECENT("Recent"),
    SETTINGS("Settings")
}

private data class DocsCategoryTile(
    val category: DocCategory,
    val title: String,
    val subtitle: String,
    val iconTint: Color,
    val badgeLabel: String? = null,
    val icon: ImageVector
)

private data class DocsToolGridItem(
    val id: String,
    val label: String,
    val icon: ImageVector,
    val tint: Color,
    val badgeCount: Int = 0,
    val onClick: () -> Unit
)

private enum class PdfPickIntent(val title: String, val filterCategory: DocCategory) {
    EDIT_TEXT("Choose PDF to Edit Text", DocCategory.PDF),
    ANNOTATE("Choose PDF to Annotate", DocCategory.PDF),
    ADD_TEXT("Choose PDF to Add Text", DocCategory.PDF),
    FILL_SIGN("Choose PDF to Fill & Sign", DocCategory.PDF),
    MERGE_PDF("Choose Base PDF to Merge", DocCategory.PDF),
    SPLIT_PDF("Choose PDF to Split", DocCategory.PDF),
    MANAGE_PAGES("Choose PDF to Manage Pages", DocCategory.PDF),
    COMPRESS_PDF("Choose PDF to Compress", DocCategory.PDF),
    PDF_TO_WORD("Choose PDF to Convert to Word", DocCategory.PDF),
    PDF_TO_IMAGE("Choose PDF to Export Images", DocCategory.PDF),
    WORD_TO_PDF("Choose Word Document", DocCategory.WORD),
    PPT_TO_PDF("Choose PowerPoint Deck", DocCategory.PPT),
    REDACT_PDF("Choose PDF to Redact", DocCategory.PDF),
    SANITIZE_PDF("Choose PDF to Sanitize", DocCategory.PDF),
    BATES_STAMP("Choose PDF for Bates Stamp", DocCategory.PDF),
    ODD_EVEN_MERGE("Choose Odd-Pages PDF", DocCategory.PDF),
    CROP_SCALE("Choose PDF to Crop & Scale", DocCategory.PDF),
    UNLOCK_PDF("Choose Password-Protected PDF", DocCategory.PDF),
    SEARCHABLE_OCR("Choose Scanned PDF for OCR Layer", DocCategory.PDF)
}

@Composable
fun DocsScreen(
    activeDocuments: List<DocumentRecordEntity>,
    trashedDocuments: List<DocumentRecordEntity>,
    notePageCount: Int,
    settings: OneCraftSettings,
    onRefreshScan: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenTool: (CraftStudioTool, Uri?, PdfStudioInitialAction) -> Unit,
    onOpenTemplate: (OfflineDocTemplate) -> Unit,
    onOpenFileBrowser: (DocCategory, String?) -> Unit,
    onOpenDocumentRecord: (DocumentRecordEntity) -> Unit,
    onOpenDocumentWithAction: (DocumentRecordEntity, PdfStudioInitialAction) -> Unit,
    onToggleFavorite: (DocumentRecordEntity) -> Unit,
    onRenameDocument: (DocumentRecordEntity, String) -> Unit,
    onShareDocument: (DocumentRecordEntity) -> Unit,
    onMoveToTrash: (List<String>) -> Unit,
    onDocumentSaved: (Uri, String) -> Unit,
    onSetKeepScreenOn: (Boolean) -> Unit,
    onSetThemeMode: (ThemeModePref) -> Unit,
    onSetScanCropMode: (ScanCropModePref) -> Unit,
    onSetDocsLanguage: (DocsLanguagePref) -> Unit,
    onDismissDefaultReaderBanner: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current
    val cs = MaterialTheme.colorScheme

    var hasAllFilesAccess by remember { mutableStateOf(DocumentRepository.hasAllFilesAccess()) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val nowGranted = DocumentRepository.hasAllFilesAccess()
                if (nowGranted != hasAllFilesAccess) {
                    hasAllFilesAccess = nowGranted
                    if (nowGranted) onRefreshScan()
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    var activeSubTab by remember { mutableStateOf(DocsSubTab.HOME) }
    var showSearchBar by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var showDefaultReaderSheet by remember { mutableStateOf(false) }
    var showCreatePdfDialog by remember { mutableStateOf(false) }
    var pendingPickIntent by remember { mutableStateOf<PdfPickIntent?>(null) }
    var busyMessage by remember { mutableStateOf<String?>(null) }

    var actionDoc by remember { mutableStateOf<DocumentRecordEntity?>(null) }
    var renameTargetDoc by remember { mutableStateOf<DocumentRecordEntity?>(null) }
    var infoTargetDoc by remember { mutableStateOf<DocumentRecordEntity?>(null) }

    var showScanCropDialog by remember { mutableStateOf(false) }
    var showThemeDialog by remember { mutableStateOf(false) }
    var showLanguageDialog by remember { mutableStateOf(false) }
    var showFaqDialog by remember { mutableStateOf(false) }

    val dedupedDocs = remember(activeDocuments) {
        DocumentRepository.deduplicateDocuments(activeDocuments)
    }
    val dedupedTrashed = remember(trashedDocuments) {
        DocumentRepository.deduplicateDocuments(trashedDocuments)
    }
    val recentDocs = remember(dedupedDocs, searchQuery) {
        val q = searchQuery.trim().lowercase(Locale.US)
        dedupedDocs
            .sortedByDescending { maxOf(it.lastOpenedAtMs, it.modifiedAtMs) }
            .filter {
                q.isEmpty() ||
                    it.displayName.lowercase(Locale.US).contains(q) ||
                    it.parentFolder.lowercase(Locale.US).contains(q)
            }
    }

    val freeStorageLabel = remember { computeFreeStorageLabel() }

    val imagesToPdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(20)
    ) { uris ->
        if (uris.isEmpty()) return@rememberLauncherForActivityResult
        scope.launch {
            busyMessage = "Creating PDF from ${uris.size} image(s)…"
            val outName = "Images_${System.currentTimeMillis() % 10000}.pdf"
            PdfToolsEngine.imagesToPdf(context, uris, outName, idCardTwoUp = false)
                .onSuccess { pdfUri ->
                    onDocumentSaved(pdfUri, outName)
                    Toast.makeText(context, "Created $outName", Toast.LENGTH_SHORT).show()
                    onOpenTool(CraftStudioTool.PDF_CRAFT, pdfUri, PdfStudioInitialAction.NONE)
                }
                .onFailure {
                    Toast.makeText(context, "Images to PDF failed: ${it.message}", Toast.LENGTH_SHORT).show()
                }
            busyMessage = null
        }
    }

    val pickExternalFileForIntentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        val intentMode = pendingPickIntent ?: return@rememberLauncherForActivityResult
        pendingPickIntent = null
        if (uri == null) return@rememberLauncherForActivityResult
        runCatching {
            context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val name = uri.lastPathSegment?.substringAfterLast('/') ?: "Document"
        onDocumentSaved(uri, name)
        scope.launch {
            handlePickedUriForIntent(
                context = context,
                intentMode = intentMode,
                uri = uri,
                displayName = name,
                onOpenTool = onOpenTool,
                onDocumentSaved = onDocumentSaved,
                onBusy = { busyMessage = it }
            )
        }
    }

    val categoryTiles = remember(dedupedDocs, freeStorageLabel, cs.primary, cs.secondary, cs.tertiary) {
        listOf(
            DocsCategoryTile(
                category = DocCategory.ALL,
                title = "All",
                subtitle = "${dedupedDocs.size}",
                iconTint = cs.primary,
                icon = Icons.Rounded.InsertDriveFile
            ),
            DocsCategoryTile(
                category = DocCategory.PDF,
                title = "PDF",
                subtitle = "${dedupedDocs.count { it.category == DocCategory.PDF.key }}",
                iconTint = Color(0xFFE53935),
                badgeLabel = "PDF",
                icon = Icons.Rounded.PictureAsPdf
            ),
            DocsCategoryTile(
                category = DocCategory.WORD,
                title = "Word",
                subtitle = "${dedupedDocs.count { it.category == DocCategory.WORD.key }}",
                iconTint = Color(0xFF1A73E8),
                badgeLabel = "W",
                icon = Icons.Rounded.Description
            ),
            DocsCategoryTile(
                category = DocCategory.EXCEL,
                title = "Excel",
                subtitle = "${dedupedDocs.count { it.category == DocCategory.EXCEL.key }}",
                iconTint = Color(0xFF188038),
                badgeLabel = "X",
                icon = Icons.Rounded.GridOn
            ),
            DocsCategoryTile(
                category = DocCategory.PPT,
                title = "PPT",
                subtitle = "${dedupedDocs.count { it.category == DocCategory.PPT.key }}",
                iconTint = Color(0xFFE65100),
                badgeLabel = "P",
                icon = Icons.Rounded.Slideshow
            ),
            DocsCategoryTile(
                category = DocCategory.TXT,
                title = "TXT",
                subtitle = "${dedupedDocs.count { it.category == DocCategory.TXT.key }}",
                iconTint = cs.secondary,
                badgeLabel = "T",
                icon = Icons.Rounded.TextSnippet
            ),
            DocsCategoryTile(
                category = DocCategory.DIRECTORIES,
                title = "Directories",
                subtitle = freeStorageLabel,
                iconTint = cs.tertiary,
                icon = Icons.Rounded.Folder
            ),
            DocsCategoryTile(
                category = DocCategory.FAVORITES,
                title = "Favorites",
                subtitle = "${dedupedDocs.count { it.isFavorite }}",
                iconTint = Color(0xFFD97706),
                icon = Icons.Rounded.Star
            )
        )
    }

    val createConvertItems = remember(cs.primary) {
        listOf(
            DocsToolGridItem("image_to_pdf", "Image to PDF", Icons.Rounded.AddPhotoAlternate, Color(0xFFE53935)) {
                imagesToPdfLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            },
            DocsToolGridItem("scan_to_pdf", "Scan to PDF", Icons.Rounded.DocumentScanner, Color(0xFF1A73E8)) {
                onOpenTool(CraftStudioTool.SCAN_CRAFT, null, PdfStudioInitialAction.NONE)
            },
            DocsToolGridItem("create_pdf", "Create PDF", Icons.Rounded.PostAdd, cs.primary) {
                showCreatePdfDialog = true
            },
            DocsToolGridItem("pdf_to_word", "PDF to Word", Icons.Rounded.Description, Color(0xFF1A73E8)) {
                pendingPickIntent = PdfPickIntent.PDF_TO_WORD
            },
            DocsToolGridItem("word_to_pdf", "Word to PDF", Icons.Rounded.PictureAsPdf, Color(0xFF2563EB)) {
                pendingPickIntent = PdfPickIntent.WORD_TO_PDF
            },
            DocsToolGridItem("pdf_to_image", "PDF to Image", Icons.Rounded.Collections, Color(0xFFE65100)) {
                pendingPickIntent = PdfPickIntent.PDF_TO_IMAGE
            },
            DocsToolGridItem("ppt_to_pdf", "PPT to PDF", Icons.Rounded.Slideshow, Color(0xFFEA580C)) {
                pendingPickIntent = PdfPickIntent.PPT_TO_PDF
            },
            DocsToolGridItem("new_note", "New Note", Icons.Rounded.EditNote, Color(0xFF7C3AED)) {
                onOpenTool(CraftStudioTool.NOTE_CRAFT, null, PdfStudioInitialAction.NONE)
            }
        )
    }

    val editManageItems = remember(dedupedTrashed.size, cs.primary) {
        listOf(
            DocsToolGridItem("edit_text", "Edit text", Icons.Rounded.BorderColor, Color(0xFF1A73E8)) {
                pendingPickIntent = PdfPickIntent.EDIT_TEXT
            },
            DocsToolGridItem("annotate", "Annotate", Icons.Rounded.Draw, cs.primary) {
                pendingPickIntent = PdfPickIntent.ANNOTATE
            },
            DocsToolGridItem("add_text", "Add text", Icons.Rounded.TextFields, Color(0xFF64748B)) {
                pendingPickIntent = PdfPickIntent.ADD_TEXT
            },
            DocsToolGridItem("fill_sign", "Fill & Sign", Icons.Rounded.EditNote, Color(0xFF7C3AED)) {
                pendingPickIntent = PdfPickIntent.FILL_SIGN
            },
            DocsToolGridItem("merge_pdf", "Merge PDF", Icons.Rounded.Merge, Color(0xFFE65100)) {
                pendingPickIntent = PdfPickIntent.MERGE_PDF
            },
            DocsToolGridItem("split_pdf", "Split PDF", Icons.Rounded.CallSplit, Color(0xFF2563EB)) {
                pendingPickIntent = PdfPickIntent.SPLIT_PDF
            },
            DocsToolGridItem("manage_pages", "Manage pages", Icons.Rounded.GridView, Color(0xFF188038)) {
                pendingPickIntent = PdfPickIntent.MANAGE_PAGES
            },
            DocsToolGridItem("compress_pdf", "Compress PDF", Icons.Rounded.Compress, Color(0xFF0F766E)) {
                pendingPickIntent = PdfPickIntent.COMPRESS_PDF
            },
            DocsToolGridItem(
                id = "recycle_bin",
                label = "Recycle bin",
                icon = Icons.Rounded.DeleteOutline,
                tint = Color(0xFF64748B),
                badgeCount = dedupedTrashed.size
            ) {
                onOpenFileBrowser(DocCategory.RECYCLE_BIN, null)
            },
            DocsToolGridItem("word_writer", "Word Writer", Icons.Rounded.Description, Color(0xFF1A73E8)) {
                onOpenTool(CraftStudioTool.WORD_CRAFT, null, PdfStudioInitialAction.NONE)
            },
            DocsToolGridItem("excel_sheet", "Excel Sheet", Icons.Rounded.GridOn, Color(0xFF188038)) {
                onOpenTool(CraftStudioTool.GRID_CRAFT, null, PdfStudioInitialAction.NONE)
            },
            DocsToolGridItem("ppt_slides", "PPT Slides", Icons.Rounded.Slideshow, Color(0xFFE65100)) {
                onOpenTool(CraftStudioTool.DECK_CRAFT, null, PdfStudioInitialAction.NONE)
            }
        )
    }

    val stirlingPdfItems = remember(cs.primary) {
        listOf(
            DocsToolGridItem("stirling_redact", "Redact PDF", Icons.Rounded.Block, Color(0xFFE11D48)) {
                pendingPickIntent = PdfPickIntent.REDACT_PDF
            },
            DocsToolGridItem("stirling_sanitize", "Sanitize", Icons.Rounded.Shield, Color(0xFF16A34A)) {
                pendingPickIntent = PdfPickIntent.SANITIZE_PDF
            },
            DocsToolGridItem("stirling_bates", "Bates Stamp", Icons.Rounded.FormatListNumbered, Color(0xFF7C3AED)) {
                pendingPickIntent = PdfPickIntent.BATES_STAMP
            },
            DocsToolGridItem("stirling_odd_even", "Odd-Even", Icons.Rounded.MergeType, Color(0xFF4F46E5)) {
                pendingPickIntent = PdfPickIntent.ODD_EVEN_MERGE
            },
            DocsToolGridItem("stirling_crop_scale", "Crop & Scale", Icons.Rounded.Crop, Color(0xFF0284C7)) {
                pendingPickIntent = PdfPickIntent.CROP_SCALE
            },
            DocsToolGridItem("stirling_unlock", "Unlock PDF", Icons.Rounded.LockOpen, Color(0xFF2563EB)) {
                pendingPickIntent = PdfPickIntent.UNLOCK_PDF
            },
            DocsToolGridItem("stirling_ocr_pdf", "OCR PDF", Icons.Rounded.DocumentScanner, Color(0xFFEA580C)) {
                pendingPickIntent = PdfPickIntent.SEARCHABLE_OCR
            },
            DocsToolGridItem("stirling_compare", "Compare PDF", Icons.Rounded.Compare, cs.primary) {
                onOpenTool(CraftStudioTool.PDF_CRAFT, null, PdfStudioInitialAction.COMPARE_PDF)
            }
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(cs.background)
            .statusBarsPadding()
            .testTag("docs_hub_screen")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 18.dp, end = 12.dp, top = 12.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = buildAnnotatedString {
                            withStyle(
                                SpanStyle(
                                    color = cs.onBackground,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 24.sp
                                )
                            ) { append("One") }
                            withStyle(
                                SpanStyle(
                                    color = cs.primary,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 24.sp
                                )
                            ) { append("Craft Docs") }
                        }
                    )
                    Text(
                        text = "${dedupedDocs.size} indexed files • Offline Stirling Engine",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OneCraftGlassIconPill(
                        icon = Icons.Rounded.Refresh,
                        contentDescription = "Rescan local documents",
                        onClick = onRefreshScan,
                        modifier = Modifier.testTag("docs_rescan_btn")
                    )
                    OneCraftGlassIconPill(
                        icon = Icons.AutoMirrored.Rounded.FormatListBulleted,
                        contentDescription = "All files list",
                        onClick = { onOpenFileBrowser(DocCategory.ALL, null) },
                        modifier = Modifier.testTag("docs_all_files_list_btn")
                    )
                    OneCraftGlassIconPill(
                        icon = if (showSearchBar) Icons.Rounded.Close else Icons.Rounded.Search,
                        contentDescription = "Search documents",
                        onClick = {
                            showSearchBar = !showSearchBar
                            if (!showSearchBar) searchQuery = ""
                        },
                        modifier = Modifier.testTag("docs_search_toggle_btn")
                    )
                }
            }

            // Expandable OpenTune Search Input
            AnimatedVisibility(visible = showSearchBar) {
                OpenTuneSearchBar(
                    query = searchQuery,
                    onQueryChange = { searchQuery = it },
                    placeholder = "Search PDFs, Word, Excel, PPT, folders…",
                    modifier = Modifier
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                        .testTag("docs_search_input")
                )
            }

            // OpenTune Segmented Pill Switcher: Home | Recent | Settings
            OneCraftSegmentedPill(
                options = DocsSubTab.entries,
                selectedOption = activeSubTab,
                onSelect = { activeSubTab = it },
                labelOf = { it.label },
                testTagPrefix = "docs_subtab",
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            )

            when (activeSubTab) {
                DocsSubTab.HOME -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 168.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        if (searchQuery.isNotBlank()) {
                            item(key = "search_results_header") {
                                Text(
                                    text = "Matching files (${recentDocs.size})",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = cs.onBackground
                                )
                            }
                            if (recentDocs.isEmpty()) {
                                item(key = "search_results_empty") {
                                    Text(
                                        text = "No documents match \"$searchQuery\".",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = cs.onSurfaceVariant,
                                        modifier = Modifier.padding(vertical = 8.dp)
                                    )
                                }
                            } else {
                                items(recentDocs.take(15), key = { "sr_${it.uriString}" }) { doc ->
                                    OneReadDocumentRow(
                                        doc = doc,
                                        selectionMode = false,
                                        isSelected = false,
                                        onClick = { onOpenDocumentRecord(doc) },
                                        onToggleFavorite = { onToggleFavorite(doc) },
                                        onMoreClick = { actionDoc = doc }
                                    )
                                    HorizontalDivider(color = cs.oneCraftDividerColor())
                                }
                            }
                        }

                        if (!hasAllFilesAccess && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                            item(key = "all_files_access_banner") {
                                Surface(
                                    shape = RoundedCornerShape(22.dp),
                                    color = cs.primaryContainer,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("docs_all_files_access_banner")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.FolderOpen,
                                            contentDescription = null,
                                            tint = cs.onPrimaryContainer,
                                            modifier = Modifier.size(24.dp)
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Grant All Files Access",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = cs.onPrimaryContainer
                                            )
                                            Text(
                                                text = "Allow OneCraft to index PDFs & Office files in Downloads and Documents offline.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = cs.onPrimaryContainer.copy(alpha = 0.85f)
                                            )
                                        }
                                        Button(
                                            onClick = { openAllFilesAccessSettings(context) },
                                            shape = CircleShape,
                                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                            modifier = Modifier.testTag("docs_grant_all_files_btn")
                                        ) {
                                            Text("Grant", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }

                        if (!settings.defaultReaderDismissed) {
                            item(key = "default_reader_banner") {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .oneCraftGlassSurface(shape = RoundedCornerShape(22.dp), elevated = false)
                                        .testTag("docs_default_reader_banner")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.MenuBook,
                                            contentDescription = null,
                                            tint = cs.primary,
                                            modifier = Modifier.size(22.dp)
                                        )
                                        Text(
                                            text = "Set as default reader for instant offline opening.",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = cs.onSurface,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Surface(
                                            shape = CircleShape,
                                            color = cs.primary,
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .clip(CircleShape)
                                                .clickable { showDefaultReaderSheet = true }
                                                .testTag("docs_default_reader_set_btn")
                                        ) {
                                            Text(
                                                text = "Set",
                                                color = cs.onPrimary,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                                            )
                                        }
                                        IconButton(
                                            onClick = onDismissDefaultReaderBanner,
                                            modifier = Modifier.testTag("docs_default_reader_dismiss_btn")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Close,
                                                contentDescription = "Dismiss default reader prompt",
                                                tint = cs.onSurfaceVariant,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // NoteCraft Quick Workspace Card
                        item(key = "notecraft_hub_card") {
                            Surface(
                                shape = RoundedCornerShape(22.dp),
                                color = cs.secondaryContainer.copy(alpha = 0.65f),
                                border = BorderStroke(0.6.dp, cs.glassBorderColor()),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(22.dp))
                                    .clickable { onOpenTool(CraftStudioTool.NOTE_CRAFT, null, PdfStudioInitialAction.NONE) }
                                    .testTag("docs_notecraft_card")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(42.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFF7C3AED).copy(alpha = 0.16f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.EditNote,
                                            contentDescription = "NoteCraft",
                                            tint = Color(0xFF7C3AED),
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "NoteCraft Workspace",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = cs.onSecondaryContainer
                                        )
                                        Text(
                                            text = "$notePageCount offline page(s) • Ink, Math Solver & Sticky Notes",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = cs.onSecondaryContainer.copy(alpha = 0.82f)
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.Rounded.ChevronRight,
                                        contentDescription = null,
                                        tint = cs.onSecondaryContainer
                                    )
                                }
                            }
                        }

                        // Quick Templates Pill Strip (uses onOpenTemplate so zero callbacks go unused)
                        item(key = "templates_quick_strip") {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = cs.surfaceContainerLow,
                                border = BorderStroke(0.6.dp, cs.glassBorderColor()),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "Quick Blank:",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = cs.onSurfaceVariant
                                    )
                                    OfflineTemplatesCatalog.allTemplates.take(3).forEach { tpl ->
                                        Surface(
                                            shape = CircleShape,
                                            color = cs.primaryContainer.copy(alpha = 0.55f),
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .clip(CircleShape)
                                                .clickable { onOpenTemplate(tpl) }
                                        ) {
                                            Text(
                                                text = tpl.title.substringBefore(" "),
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = cs.onPrimaryContainer,
                                                maxLines = 1,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // All Files Section (2-column adaptive OpenTune category tiles)
                        item(key = "all_files_section") {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "All Files",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = cs.onBackground
                                    )
                                    Text(
                                        text = "See all",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = cs.primary,
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .clip(CircleShape)
                                            .clickable { onOpenFileBrowser(DocCategory.ALL, null) }
                                            .padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                                categoryTiles.chunked(2).forEach { pair ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        pair.forEach { tile ->
                                            DocsCategoryCard(
                                                tile = tile,
                                                modifier = Modifier.weight(1f),
                                                onClick = { onOpenFileBrowser(tile.category, null) }
                                            )
                                        }
                                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                                    }
                                }
                            }
                        }

                        item(key = "create_convert_section") {
                            DocsToolGridSection(
                                title = "Create & Convert",
                                items = createConvertItems
                            )
                        }

                        item(key = "edit_manage_section") {
                            DocsToolGridSection(
                                title = "Edit & Manage",
                                items = editManageItems
                            )
                        }

                        item(key = "stirling_pdf_section") {
                            DocsToolGridSection(
                                title = "Stirling PDF Tools",
                                items = stirlingPdfItems
                            )
                        }
                    }
                }

                DocsSubTab.RECENT -> {
                    if (recentDocs.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoStories,
                                    contentDescription = null,
                                    tint = cs.onSurfaceVariant,
                                    modifier = Modifier.size(46.dp)
                                )
                                Text(
                                    text = "No recent files yet",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = cs.onBackground
                                )
                                Text(
                                    text = "Open or create a PDF, Word, Excel, or PowerPoint file and it will appear here for instant offline access.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = cs.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(bottom = 168.dp)
                        ) {
                            items(recentDocs, key = { "recent_${it.uriString}" }) { doc ->
                                OneReadDocumentRow(
                                    doc = doc,
                                    selectionMode = false,
                                    isSelected = false,
                                    onClick = { onOpenDocumentRecord(doc) },
                                    onToggleFavorite = { onToggleFavorite(doc) },
                                    onMoreClick = { actionDoc = doc }
                                )
                                HorizontalDivider(color = cs.oneCraftDividerColor())
                            }
                        }
                    }
                }

                DocsSubTab.SETTINGS -> {
                    DocsSettingsSubPage(
                        settings = settings,
                        notePageCount = notePageCount,
                        onOpenFileManager = { onOpenFileBrowser(DocCategory.ALL, null) },
                        onToggleKeepScreenOn = onSetKeepScreenOn,
                        onOpenScanCrop = { showScanCropDialog = true },
                        onOpenDefaultReader = { showDefaultReaderSheet = true },
                        onShareApp = {
                            runCatching {
                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, "OneCraft — Offline Document & Media Suite")
                                    putExtra(
                                        Intent.EXTRA_TEXT,
                                        "Check out OneCraft (GPL-3.0) — 100% offline PDF editor, ML Kit OCR scanner, Office suite & media player: https://github.com/tanmaydatta-15/OneCraft-"
                                    )
                                }
                                context.startActivity(Intent.createChooser(intent, "Share OneCraft"))
                            }
                        },
                        onOpenThemePicker = { showThemeDialog = true },
                        onOpenLanguagePicker = { showLanguageDialog = true },
                        onOpenFaq = { showFaqDialog = true },
                        onOpenFullSettings = onOpenSettings
                    )
                }
            }
        }

        if (busyMessage != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.45f)),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = cs.surfaceContainerHigh,
                    shadowElevation = 6.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            color = cs.primary,
                            strokeWidth = 2.5.dp
                        )
                        Text(
                            text = busyMessage.orEmpty(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = cs.onSurface,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }
    }

    if (showDefaultReaderSheet) {
        DocsDefaultReaderSheet(
            onDismiss = { showDefaultReaderSheet = false },
            onConfigureMime = { mime, label ->
                openSystemDefaultAppsForType(context, mime, label)
            }
        )
    }

    pendingPickIntent?.let { intentMode ->
        val candidates = remember(dedupedDocs, intentMode) {
            dedupedDocs.filter { it.category == intentMode.filterCategory.key }
        }
        DocsChooseDocumentSheet(
            title = intentMode.title,
            candidates = candidates,
            onDismiss = { pendingPickIntent = null },
            onBrowseDevice = {
                val mimes = when (intentMode.filterCategory) {
                    DocCategory.PDF -> arrayOf("application/pdf")
                    DocCategory.WORD -> arrayOf(
                        "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                        "application/msword",
                        "text/plain"
                    )
                    DocCategory.PPT -> arrayOf(
                        "application/vnd.openxmlformats-officedocument.presentationml.presentation",
                        "application/vnd.ms-powerpoint"
                    )
                    else -> arrayOf("*/*")
                }
                pickExternalFileForIntentLauncher.launch(mimes)
            },
            onSelectDocument = { doc ->
                val activeIntent = intentMode
                pendingPickIntent = null
                when (activeIntent) {
                    PdfPickIntent.EDIT_TEXT -> onOpenDocumentWithAction(doc, PdfStudioInitialAction.EDIT_TEXT)
                    PdfPickIntent.ANNOTATE -> onOpenDocumentWithAction(doc, PdfStudioInitialAction.ANNOTATE)
                    PdfPickIntent.ADD_TEXT -> onOpenDocumentWithAction(doc, PdfStudioInitialAction.ADD_TEXT)
                    PdfPickIntent.FILL_SIGN -> onOpenDocumentWithAction(doc, PdfStudioInitialAction.FILL_SIGN)
                    PdfPickIntent.MERGE_PDF -> onOpenDocumentWithAction(doc, PdfStudioInitialAction.MERGE_PDF)
                    PdfPickIntent.SPLIT_PDF -> onOpenDocumentWithAction(doc, PdfStudioInitialAction.SPLIT_PDF)
                    PdfPickIntent.MANAGE_PAGES -> onOpenDocumentWithAction(doc, PdfStudioInitialAction.MANAGE_PAGES)
                    PdfPickIntent.REDACT_PDF -> onOpenDocumentWithAction(doc, PdfStudioInitialAction.REDACT_PDF)
                    PdfPickIntent.SANITIZE_PDF -> onOpenDocumentWithAction(doc, PdfStudioInitialAction.SANITIZE_PDF)
                    PdfPickIntent.BATES_STAMP -> onOpenDocumentWithAction(doc, PdfStudioInitialAction.BATES_STAMP)
                    PdfPickIntent.ODD_EVEN_MERGE -> onOpenDocumentWithAction(doc, PdfStudioInitialAction.ODD_EVEN_MERGE)
                    PdfPickIntent.CROP_SCALE -> onOpenDocumentWithAction(doc, PdfStudioInitialAction.CROP_SCALE)
                    PdfPickIntent.UNLOCK_PDF -> onOpenDocumentWithAction(doc, PdfStudioInitialAction.UNLOCK_PDF)
                    PdfPickIntent.SEARCHABLE_OCR -> onOpenDocumentWithAction(doc, PdfStudioInitialAction.SEARCHABLE_OCR)
                    else -> {
                        scope.launch {
                            handlePickedUriForIntent(
                                context = context,
                                intentMode = activeIntent,
                                uri = Uri.parse(doc.uriString),
                                displayName = doc.displayName,
                                onOpenTool = onOpenTool,
                                onDocumentSaved = onDocumentSaved,
                                onBusy = { busyMessage = it }
                            )
                        }
                    }
                }
            }
        )
    }

    if (showCreatePdfDialog) {
        var titleDraft by remember { mutableStateOf("Untitled Document") }
        var bodyDraft by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreatePdfDialog = false },
            containerColor = cs.surfaceContainerHigh,
            title = { Text("Create New PDF", fontWeight = FontWeight.Bold, color = cs.onSurface) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = titleDraft,
                        onValueChange = { titleDraft = it },
                        label = { Text("Title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = bodyDraft,
                        onValueChange = { bodyDraft = it },
                        label = { Text("Initial text (optional)") },
                        minLines = 3,
                        maxLines = 6,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val title = titleDraft.trim().ifBlank { "Document" }
                        val body = bodyDraft.trim()
                        showCreatePdfDialog = false
                        scope.launch {
                            busyMessage = "Creating PDF…"
                            val outName = "${title.replace(Regex("[^A-Za-z0-9._-]"), "_")}_${System.currentTimeMillis() % 10000}.pdf"
                            val rich = RichDocDocument(
                                title = title,
                                blocks = buildList {
                                    add(RichDocBlock(type = RichBlockType.H1, spans = listOf(RichDocSpan(title))))
                                    if (body.isNotEmpty()) {
                                        body.lines().forEach { line ->
                                            add(RichDocBlock(type = RichBlockType.PARAGRAPH, spans = listOf(RichDocSpan(line))))
                                        }
                                    } else {
                                        add(RichDocBlock(type = RichBlockType.PARAGRAPH, spans = listOf(RichDocSpan(""))))
                                    }
                                }
                            )
                            val result = withContext(Dispatchers.IO) {
                                runCatching {
                                    val bytes = OfficeDocumentEngine.renderRichDocToPdfBytes(rich)
                                    OneCraftStorageExporter.saveBytesToDocuments(
                                        context = context,
                                        displayName = outName,
                                        mimeType = "application/pdf",
                                        bytes = bytes
                                    ).getOrThrow()
                                }
                            }
                            busyMessage = null
                            result.onSuccess { pdfUri ->
                                onDocumentSaved(pdfUri, outName)
                                onOpenTool(CraftStudioTool.PDF_CRAFT, pdfUri, PdfStudioInitialAction.NONE)
                            }.onFailure {
                                Toast.makeText(context, "Could not create PDF: ${it.message}", Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                ) {
                    Text("Create")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreatePdfDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    actionDoc?.let { doc ->
        OneReadFileActionSheet(
            doc = doc,
            onDismiss = { actionDoc = null },
            onToggleFavorite = { onToggleFavorite(doc) },
            onPrint = {
                actionDoc = null
                printDocumentViaSystem(context, doc, scope)
            },
            onRename = {
                actionDoc = null
                renameTargetDoc = doc
            },
            onManage = {
                actionDoc = null
                onOpenDocumentWithAction(doc, PdfStudioInitialAction.MANAGE_PAGES)
            },
            onShare = {
                actionDoc = null
                onShareDocument(doc)
            },
            onPdfToImage = {
                actionDoc = null
                scope.launch {
                    busyMessage = "Exporting page images…"
                    PdfToolsEngine.exportPdfAsImages(
                        context = context,
                        uri = Uri.parse(doc.uriString),
                        baseName = doc.displayName.substringBeforeLast('.'),
                        longImage = false
                    ).onSuccess { uris ->
                        Toast.makeText(context, "Exported ${uris.size} image(s) to Pictures/OneCraft", Toast.LENGTH_SHORT).show()
                    }.onFailure { err ->
                        Toast.makeText(context, "Export failed: ${err.message}", Toast.LENGTH_SHORT).show()
                    }
                    busyMessage = null
                }
            },
            onCompressPdf = {
                actionDoc = null
                scope.launch {
                    busyMessage = "Compressing PDF…"
                    val base = doc.displayName.substringBeforeLast('.').replace(Regex("[^A-Za-z0-9._-]"), "_")
                    val outName = "${base}_Compressed_${System.currentTimeMillis() % 10000}.pdf"
                    PdfToolsEngine.reducePdfSize(context, Uri.parse(doc.uriString), outName)
                        .onSuccess { outUri ->
                            onDocumentSaved(outUri, outName)
                            Toast.makeText(context, "Saved $outName", Toast.LENGTH_SHORT).show()
                        }
                        .onFailure { err ->
                            Toast.makeText(context, "Compress failed: ${err.message}", Toast.LENGTH_SHORT).show()
                        }
                    busyMessage = null
                }
            },
            onMergePdf = {
                actionDoc = null
                onOpenDocumentWithAction(doc, PdfStudioInitialAction.MERGE_PDF)
            },
            onSplitPdf = {
                actionDoc = null
                onOpenDocumentWithAction(doc, PdfStudioInitialAction.SPLIT_PDF)
            },
            onAddToHomeScreen = {
                actionDoc = null
                pinDocumentShortcutToHome(context, doc)
            },
            onInfo = {
                actionDoc = null
                infoTargetDoc = doc
            },
            onDelete = {
                actionDoc = null
                onMoveToTrash(listOf(doc.uriString))
            },
            onRestore = { actionDoc = null },
            onDeleteForever = { actionDoc = null }
        )
    }

    renameTargetDoc?.let { doc ->
        OneReadRenameDialog(
            doc = doc,
            onDismiss = { renameTargetDoc = null },
            onConfirmRename = { newName ->
                onRenameDocument(doc, newName)
                renameTargetDoc = null
            }
        )
    }

    infoTargetDoc?.let { doc ->
        OneReadFileInfoDialog(
            doc = doc,
            onDismiss = { infoTargetDoc = null }
        )
    }

    if (showScanCropDialog) {
        DocsOptionDialog(
            title = "Scan crop settings",
            options = ScanCropModePref.entries.map { it to it.label },
            selected = settings.scanCropMode,
            onSelect = { onSetScanCropMode(it); showScanCropDialog = false },
            onDismiss = { showScanCropDialog = false }
        )
    }

    if (showThemeDialog) {
        DocsOptionDialog(
            title = "App theme",
            options = ThemeModePref.entries.map { it to it.label },
            selected = settings.themeMode,
            onSelect = { onSetThemeMode(it); showThemeDialog = false },
            onDismiss = { showThemeDialog = false }
        )
    }

    if (showLanguageDialog) {
        DocsOptionDialog(
            title = "Language Options",
            options = DocsLanguagePref.entries.map { it to it.label },
            selected = settings.docsLanguage,
            onSelect = { onSetDocsLanguage(it); showLanguageDialog = false },
            onDismiss = { showLanguageDialog = false }
        )
    }

    if (showFaqDialog) {
        AlertDialog(
            onDismissRequest = { showFaqDialog = false },
            containerColor = cs.surfaceContainerHigh,
            title = { Text("Offline Reader & Editor FAQ", fontWeight = FontWeight.Bold, color = cs.onSurface) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "• 100% Offline: All PDF viewing, bounding-box text editing, annotation, OCR, and Office conversions run locally on your device.",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurface
                    )
                    Text(
                        "• Edit Text: Open any PDF and tap 'Edit text' on the bottom bar. Dashed boxes highlight editable text blocks; tap any box to replace text.",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurface
                    )
                    Text(
                        "• Set Default Reader: Tap 'Set' on the Default reader prompt or under Settings -> Default reader to open PDF/Office links directly in OneCraft.",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurface
                    )
                }
            },
            confirmButton = {
                Button(onClick = { showFaqDialog = false }) {
                    Text("Got it")
                }
            }
        )
    }
}

@Composable
private fun DocsCategoryCard(
    tile: DocsCategoryTile,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = cs.surfaceContainerLow,
        border = BorderStroke(0.6.dp, cs.glassBorderColor()),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
            .testTag("docs_tile_${tile.category.key.lowercase()}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(11.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(tile.iconTint.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                if (tile.badgeLabel != null) {
                    Text(
                        text = tile.badgeLabel,
                        color = tile.iconTint,
                        fontSize = if (tile.badgeLabel.length > 1) 10.sp else 14.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                } else {
                    Icon(
                        imageVector = tile.icon,
                        contentDescription = tile.title,
                        tint = tile.iconTint,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = tile.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = cs.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = tile.subtitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = cs.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun DocsToolGridSection(
    title: String,
    items: List<DocsToolGridItem>
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = cs.surfaceContainerLow,
        border = BorderStroke(0.6.dp, cs.glassBorderColor()),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = cs.onSurface
            )
            items.chunked(4).forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    rowItems.forEach { item ->
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable(onClick = item.onClick)
                                .padding(vertical = 4.dp)
                                .testTag("docs_tool_${item.id}"),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(contentAlignment = Alignment.TopEnd) {
                                Box(
                                    modifier = Modifier
                                        .size(54.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(cs.surfaceContainerHigh),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = item.icon,
                                        contentDescription = item.label,
                                        tint = item.tint,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                                if (item.badgeCount > 0) {
                                    Box(
                                        modifier = Modifier
                                            .padding(4.dp)
                                            .clip(CircleShape)
                                            .background(cs.primary)
                                            .padding(horizontal = 5.dp, vertical = 1.dp)
                                    ) {
                                        Text(
                                            text = "${item.badgeCount}",
                                            color = cs.onPrimary,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                            Text(
                                text = item.label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Medium,
                                color = cs.onSurface,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    repeat(4 - rowItems.size) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun DocsSettingsSubPage(
    settings: OneCraftSettings,
    notePageCount: Int,
    onOpenFileManager: () -> Unit,
    onToggleKeepScreenOn: (Boolean) -> Unit,
    onOpenScanCrop: () -> Unit,
    onOpenDefaultReader: () -> Unit,
    onShareApp: () -> Unit,
    onOpenThemePicker: () -> Unit,
    onOpenLanguagePicker: () -> Unit,
    onOpenFaq: () -> Unit,
    onOpenFullSettings: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(cs.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 168.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item(key = "sec_general") {
            DocsSettingsSectionTitle("General")
        }
        item(key = "row_file_manager") {
            DocsSettingsRow(
                icon = Icons.Rounded.FolderOpen,
                title = "File Manager",
                subtitle = "Browse all local documents ($notePageCount notes saved)",
                onClick = onOpenFileManager
            )
        }
        item(key = "row_keep_screen") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onToggleKeepScreenOn(!settings.keepScreenOn) }
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Icon(Icons.Rounded.ScreenLockPortrait, contentDescription = null, tint = cs.primary, modifier = Modifier.size(22.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Keep screen on", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium, color = cs.onSurface)
                    Text("Prevent sleep while reading documents", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                }
                OneCraftSwitch(
                    checked = settings.keepScreenOn,
                    onCheckedChange = onToggleKeepScreenOn
                )
            }
        }
        item(key = "row_scan_crop") {
            DocsSettingsRow(
                icon = Icons.Rounded.Crop,
                title = "Scan crop settings",
                subtitle = settings.scanCropMode.label,
                onClick = onOpenScanCrop
            )
        }
        item(key = "row_default_reader") {
            DocsSettingsRow(
                icon = Icons.AutoMirrored.Rounded.MenuBook,
                title = "Default reader",
                subtitle = "PDF, Word, Excel, PPT, TXT",
                onClick = onOpenDefaultReader
            )
        }
        item(key = "row_share_app") {
            DocsSettingsRow(
                icon = Icons.Rounded.Share,
                title = "Share App",
                subtitle = "Share OneCraft offline reader",
                onClick = onShareApp
            )
        }

        item(key = "sec_display") {
            HorizontalDivider(color = cs.oneCraftDividerColor(), modifier = Modifier.padding(vertical = 4.dp))
            DocsSettingsSectionTitle("Display")
        }
        item(key = "row_theme") {
            DocsSettingsRow(
                icon = Icons.Rounded.DarkMode,
                title = "App theme",
                subtitle = settings.themeMode.label,
                onClick = onOpenThemePicker
            )
        }
        item(key = "row_language") {
            DocsSettingsRow(
                icon = Icons.Rounded.Language,
                title = "Language Options",
                subtitle = settings.docsLanguage.label,
                onClick = onOpenLanguagePicker
            )
        }

        item(key = "sec_help") {
            HorizontalDivider(color = cs.oneCraftDividerColor(), modifier = Modifier.padding(vertical = 4.dp))
            DocsSettingsSectionTitle("Help")
        }
        item(key = "row_faq") {
            DocsSettingsRow(
                icon = Icons.AutoMirrored.Rounded.HelpOutline,
                title = "FAQ",
                subtitle = "Offline PDF editing, OCR & file defaults",
                onClick = onOpenFaq
            )
        }
        item(key = "row_full_settings") {
            DocsSettingsRow(
                icon = Icons.Rounded.Settings,
                title = "Full OneCraft Settings",
                subtitle = "OpenTune Theme, Player layouts, Equalizer & yt-dlp",
                onClick = onOpenFullSettings
            )
        }
    }
}

@Composable
private fun DocsSettingsSectionTitle(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = 6.dp, bottom = 2.dp, start = 4.dp)
    )
}

@Composable
private fun DocsSettingsRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Icon(icon, contentDescription = null, tint = cs.primary, modifier = Modifier.size(22.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium, color = cs.onSurface)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = cs.onSurfaceVariant, modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun DocsDefaultReaderSheet(
    onDismiss: () -> Unit,
    onConfigureMime: (mime: String, label: String) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val formats = listOf(
        Triple(DocCategory.PDF.key, "PDF", "application/pdf"),
        Triple(DocCategory.WORD.key, "Word", "application/vnd.openxmlformats-officedocument.wordprocessingml.document"),
        Triple(DocCategory.EXCEL.key, "Excel", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"),
        Triple(DocCategory.PPT.key, "PPT", "application/vnd.openxmlformats-officedocument.presentationml.presentation"),
        Triple(DocCategory.TXT.key, "TXT", "text/plain")
    )
    OpenTuneModalSheet(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Default reader", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = cs.onSurface)
            Text(
                "Choose a document type below to set OneCraft as your default offline reader in Android Settings.",
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurfaceVariant
            )
            HorizontalDivider(color = cs.oneCraftDividerColor())
            formats.forEach { (catKey, label, mime) ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OneReadDocTypeBadge(category = catKey, ext = label.lowercase(Locale.US), size = 36.dp)
                    Spacer(Modifier.width(12.dp))
                    Text(label, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold, color = cs.onSurface, modifier = Modifier.weight(1f))
                    Surface(
                        shape = CircleShape,
                        color = cs.primary,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .clickable { onConfigureMime(mime, label) }
                    ) {
                        Text(
                            text = "Set",
                            color = cs.onPrimary,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DocsChooseDocumentSheet(
    title: String,
    candidates: List<DocumentRecordEntity>,
    onDismiss: () -> Unit,
    onBrowseDevice: () -> Unit,
    onSelectDocument: (DocumentRecordEntity) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    OpenTuneModalSheet(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = cs.onSurface, modifier = Modifier.weight(1f))
                TextButton(onClick = onBrowseDevice) {
                    Icon(Icons.Rounded.FindInPage, contentDescription = null, tint = cs.primary, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Browse Device", color = cs.primary, fontWeight = FontWeight.Bold)
                }
            }
            HorizontalDivider(color = cs.oneCraftDividerColor())
            if (candidates.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("No indexed files of this type yet.", style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant)
                    Button(onClick = onBrowseDevice, shape = CircleShape) {
                        Text("Pick File from Storage")
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.height((candidates.size.coerceAtMost(6) * 74).dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    items(candidates, key = { "pick_${it.uriString}" }) { doc ->
                        OneReadDocumentRow(
                            doc = doc,
                            selectionMode = false,
                            isSelected = false,
                            onClick = { onSelectDocument(doc) },
                            onToggleFavorite = {},
                            onMoreClick = { onSelectDocument(doc) }
                        )
                        HorizontalDivider(color = cs.oneCraftDividerColor())
                    }
                }
            }
        }
    }
}

@Composable
private fun <T> DocsOptionDialog(
    title: String,
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = cs.surfaceContainerHigh,
        title = { Text(title, fontWeight = FontWeight.Bold, color = cs.onSurface) },
        text = {
            Column {
                options.forEach { (value, label) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSelect(value) }
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = value == selected,
                            onClick = { onSelect(value) }
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(label, style = MaterialTheme.typography.bodyMedium, color = cs.onSurface)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close", fontWeight = FontWeight.Bold) }
        }
    )
}

private suspend fun handlePickedUriForIntent(
    context: android.content.Context,
    intentMode: PdfPickIntent,
    uri: Uri,
    displayName: String,
    onOpenTool: (CraftStudioTool, Uri?, PdfStudioInitialAction) -> Unit,
    onDocumentSaved: (Uri, String) -> Unit,
    onBusy: (String?) -> Unit
) {
    when (intentMode) {
        PdfPickIntent.EDIT_TEXT -> onOpenTool(CraftStudioTool.PDF_CRAFT, uri, PdfStudioInitialAction.EDIT_TEXT)
        PdfPickIntent.ANNOTATE -> onOpenTool(CraftStudioTool.PDF_CRAFT, uri, PdfStudioInitialAction.ANNOTATE)
        PdfPickIntent.ADD_TEXT -> onOpenTool(CraftStudioTool.PDF_CRAFT, uri, PdfStudioInitialAction.ADD_TEXT)
        PdfPickIntent.FILL_SIGN -> onOpenTool(CraftStudioTool.PDF_CRAFT, uri, PdfStudioInitialAction.FILL_SIGN)
        PdfPickIntent.MERGE_PDF -> onOpenTool(CraftStudioTool.PDF_CRAFT, uri, PdfStudioInitialAction.MERGE_PDF)
        PdfPickIntent.SPLIT_PDF -> onOpenTool(CraftStudioTool.PDF_CRAFT, uri, PdfStudioInitialAction.SPLIT_PDF)
        PdfPickIntent.MANAGE_PAGES -> onOpenTool(CraftStudioTool.PDF_CRAFT, uri, PdfStudioInitialAction.MANAGE_PAGES)
        PdfPickIntent.REDACT_PDF -> onOpenTool(CraftStudioTool.PDF_CRAFT, uri, PdfStudioInitialAction.REDACT_PDF)
        PdfPickIntent.SANITIZE_PDF -> onOpenTool(CraftStudioTool.PDF_CRAFT, uri, PdfStudioInitialAction.SANITIZE_PDF)
        PdfPickIntent.BATES_STAMP -> onOpenTool(CraftStudioTool.PDF_CRAFT, uri, PdfStudioInitialAction.BATES_STAMP)
        PdfPickIntent.ODD_EVEN_MERGE -> onOpenTool(CraftStudioTool.PDF_CRAFT, uri, PdfStudioInitialAction.ODD_EVEN_MERGE)
        PdfPickIntent.CROP_SCALE -> onOpenTool(CraftStudioTool.PDF_CRAFT, uri, PdfStudioInitialAction.CROP_SCALE)
        PdfPickIntent.UNLOCK_PDF -> onOpenTool(CraftStudioTool.PDF_CRAFT, uri, PdfStudioInitialAction.UNLOCK_PDF)
        PdfPickIntent.SEARCHABLE_OCR -> onOpenTool(CraftStudioTool.PDF_CRAFT, uri, PdfStudioInitialAction.SEARCHABLE_OCR)
        PdfPickIntent.COMPRESS_PDF -> {
            onBusy("Compressing PDF…")
            val base = displayName.substringBeforeLast('.').replace(Regex("[^A-Za-z0-9._-]"), "_")
            val outName = "${base}_Compressed_${System.currentTimeMillis() % 10000}.pdf"
            PdfToolsEngine.reducePdfSize(context, uri, outName)
                .onSuccess { outUri ->
                    onDocumentSaved(outUri, outName)
                    Toast.makeText(context, "Saved $outName", Toast.LENGTH_SHORT).show()
                    onOpenTool(CraftStudioTool.PDF_CRAFT, outUri, PdfStudioInitialAction.NONE)
                }
                .onFailure { err ->
                    Toast.makeText(context, "Compression failed: ${err.message}", Toast.LENGTH_SHORT).show()
                }
            onBusy(null)
        }
        PdfPickIntent.PDF_TO_WORD -> {
            onBusy("Converting PDF to Word…")
            val base = displayName.substringBeforeLast('.')
            PdfToolsEngine.convertPdfToOffice(context, uri, base, "docx")
                .onSuccess { outUri ->
                    val name = "$base.docx"
                    onDocumentSaved(outUri, name)
                    Toast.makeText(context, "Saved $name", Toast.LENGTH_SHORT).show()
                    onOpenTool(CraftStudioTool.WORD_CRAFT, outUri, PdfStudioInitialAction.NONE)
                }
                .onFailure { err ->
                    Toast.makeText(context, "Conversion failed: ${err.message}", Toast.LENGTH_SHORT).show()
                }
            onBusy(null)
        }
        PdfPickIntent.PDF_TO_IMAGE -> {
            onBusy("Exporting PDF pages as images…")
            PdfToolsEngine.exportPdfAsImages(context, uri, displayName.substringBeforeLast('.'), false)
                .onSuccess { outUris ->
                    Toast.makeText(context, "Saved ${outUris.size} page image(s) to Pictures/OneCraft", Toast.LENGTH_SHORT).show()
                }
                .onFailure { err ->
                    Toast.makeText(context, "Export failed: ${err.message}", Toast.LENGTH_SHORT).show()
                }
            onBusy(null)
        }
        PdfPickIntent.WORD_TO_PDF -> {
            onBusy("Converting Word to PDF…")
            val base = displayName.substringBeforeLast('.').replace(Regex("[^A-Za-z0-9._-]"), "_").ifBlank { "WordDoc" }
            val outName = "${base}_${System.currentTimeMillis() % 10000}.pdf"
            val res = withContext(Dispatchers.IO) {
                runCatching {
                    val rich = OfficeDocumentEngine.readRichDocument(context, uri, displayName).getOrThrow()
                    val pdfBytes = OfficeDocumentEngine.renderRichDocToPdfBytes(rich)
                    OneCraftStorageExporter.saveBytesToDocuments(context, outName, "application/pdf", pdfBytes).getOrThrow()
                }
            }
            onBusy(null)
            res.onSuccess { pdfUri ->
                onDocumentSaved(pdfUri, outName)
                Toast.makeText(context, "Converted to $outName", Toast.LENGTH_SHORT).show()
                onOpenTool(CraftStudioTool.PDF_CRAFT, pdfUri, PdfStudioInitialAction.NONE)
            }.onFailure { err ->
                Toast.makeText(context, "Word to PDF failed: ${err.message}", Toast.LENGTH_SHORT).show()
            }
        }
        PdfPickIntent.PPT_TO_PDF -> {
            onBusy("Converting PPT to PDF…")
            val base = displayName.substringBeforeLast('.').replace(Regex("[^A-Za-z0-9._-]"), "_").ifBlank { "Slides" }
            val outName = "${base}_${System.currentTimeMillis() % 10000}.pdf"
            val res = withContext(Dispatchers.IO) {
                runCatching {
                    val raw = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                        ?: error("Cannot read presentation")
                    val slides = OfficeDocumentEngine.readPptxBytes(raw)
                    val pdfBytes = OfficeDocumentEngine.renderSlidesToPdfBytes(slides, PptThemePreset.IVORY)
                    OneCraftStorageExporter.saveBytesToDocuments(context, outName, "application/pdf", pdfBytes).getOrThrow()
                }
            }
            onBusy(null)
            res.onSuccess { pdfUri ->
                onDocumentSaved(pdfUri, outName)
                Toast.makeText(context, "Converted to $outName", Toast.LENGTH_SHORT).show()
                onOpenTool(CraftStudioTool.PDF_CRAFT, pdfUri, PdfStudioInitialAction.NONE)
            }.onFailure { err ->
                Toast.makeText(context, "PPT to PDF failed: ${err.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }
}

private fun computeFreeStorageLabel(): String {
    return runCatching {
        val stat = StatFs(Environment.getDataDirectory().path)
        val freeBytes = stat.availableBytes
        val gb = freeBytes / (1024.0 * 1024.0 * 1024.0)
        if (gb >= 1.0) String.format(Locale.US, "%.1f GB free", gb)
        else "${(freeBytes / (1024L * 1024L)).coerceAtLeast(1)} MB free"
    }.getOrDefault("Local storage")
}

private fun openSystemDefaultAppsForType(context: android.content.Context, mime: String, label: String) {
    runCatching {
        val intent = Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        Toast.makeText(context, "Select Opening links / Default apps to assign $label", Toast.LENGTH_LONG).show()
    }.onFailure {
        runCatching {
            val viewIntent = Intent(Intent.ACTION_VIEW).apply {
                type = mime
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(Intent.createChooser(viewIntent, "Choose default $label reader"))
        }.onFailure {
            Toast.makeText(context, "Open Android Settings -> Apps -> Default apps", Toast.LENGTH_SHORT).show()
        }
    }
}

private fun openAllFilesAccessSettings(context: android.content.Context) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return
    runCatching {
        val intent = Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION).apply {
            data = Uri.parse("package:${context.packageName}")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }.onFailure {
        runCatching {
            val fallback = Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(fallback)
        }.onFailure {
            Toast.makeText(context, "Enable All Files Access in Android Settings -> Apps -> OneCraft", Toast.LENGTH_LONG).show()
        }
    }
}
