/*
 * OneCraft — 1:1 One Read Visual Clone (Docs Tab: Home, Recent, Settings)
 * Copyright (C) 2025-2026 Tanmay Datta
 * Pure #FFFFFF canvas, One Read coral-orange accents (#F25C3B / #F24E42),
 * Default Reader banner & bottom sheet, 2-col All Files pastel grid,
 * 4-col Create & Convert and Edit & Manage icon grids, Recent & Settings tabs.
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.material.icons.rounded.BorderColor
import androidx.compose.material.icons.rounded.CallSplit
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Collections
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
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.InsertDriveFile
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Merge
import androidx.compose.material.icons.rounded.NoteAdd
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PostAdd
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.ScreenLockPortrait
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Compare
import androidx.compose.material.icons.rounded.FormatListNumbered
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.MergeType
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Slideshow
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.TextSnippet
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tanmaydatta.onecraft.data.local.DocsLanguagePref
import com.tanmaydatta.onecraft.data.local.DocumentRecordEntity
import com.tanmaydatta.onecraft.data.local.OneCraftSettings
import com.tanmaydatta.onecraft.data.local.ScanCropModePref
import com.tanmaydatta.onecraft.data.local.ThemeModePref
import com.tanmaydatta.onecraft.docs.DocCategory
import com.tanmaydatta.onecraft.docs.DocumentRepository
import com.tanmaydatta.onecraft.docs.OfflineDocTemplate
import com.tanmaydatta.onecraft.docs.OfficeDocumentEngine
import com.tanmaydatta.onecraft.docs.PdfToolsEngine
import com.tanmaydatta.onecraft.docs.PptThemePreset
import com.tanmaydatta.onecraft.docs.RichBlockType
import com.tanmaydatta.onecraft.docs.RichDocBlock
import com.tanmaydatta.onecraft.docs.RichDocDocument
import com.tanmaydatta.onecraft.docs.RichDocSpan
import com.tanmaydatta.onecraft.ui.studio.CraftStudioTool
import com.tanmaydatta.onecraft.ui.studio.OneCraftStorageExporter
import com.tanmaydatta.onecraft.ui.studio.PdfStudioInitialAction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

private val OneReadBannerBg = Color(0xFFF4F5F7)

private enum class OneReadSubTab(val label: String) {
    HOME("Home"),
    RECENT("Recent"),
    SETTINGS("Settings")
}

private data class OneReadAllFilesTile(
    val category: DocCategory,
    val title: String,
    val subtitle: String,
    val cardBg: Color,
    val badgeBg: Color,
    val iconTint: Color,
    val badgeLabel: String? = null,
    val icon: ImageVector
)

private data class OneReadToolGridItem(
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
fun DocsHubScreen(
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
    val colorScheme = MaterialTheme.colorScheme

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

    var activeSubTab by remember { mutableStateOf(OneReadSubTab.HOME) }
    var showSearchBar by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var showDefaultReaderSheet by remember { mutableStateOf(false) }
    var showCreatePdfDialog by remember { mutableStateOf(false) }
    var pendingPickIntent by remember { mutableStateOf<PdfPickIntent?>(null) }
    var busyMessage by remember { mutableStateOf<String?>(null) }

    // Recent / search action sheet & dialogs
    var actionDoc by remember { mutableStateOf<DocumentRecordEntity?>(null) }
    var renameTargetDoc by remember { mutableStateOf<DocumentRecordEntity?>(null) }
    var infoTargetDoc by remember { mutableStateOf<DocumentRecordEntity?>(null) }

    // Settings dialogs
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

    // Launchers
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

    // Pastels matching One Read exactly
    val allFilesTiles = remember(dedupedDocs, freeStorageLabel) {
        listOf(
            OneReadAllFilesTile(
                category = DocCategory.ALL,
                title = "All",
                subtitle = "${dedupedDocs.size}",
                cardBg = Color(0xFFEDF5FE),
                badgeBg = Color(0xFFD6E7FC),
                iconTint = Color(0xFF2B6CB0),
                icon = Icons.Rounded.InsertDriveFile
            ),
            OneReadAllFilesTile(
                category = DocCategory.PDF,
                title = "PDF",
                subtitle = "${dedupedDocs.count { it.category == DocCategory.PDF.key }}",
                cardBg = Color(0xFFFDEEEE),
                badgeBg = Color(0xFFFAD7D7),
                iconTint = Color(0xFFE53935),
                badgeLabel = "PDF",
                icon = Icons.Rounded.PictureAsPdf
            ),
            OneReadAllFilesTile(
                category = DocCategory.WORD,
                title = "Word",
                subtitle = "${dedupedDocs.count { it.category == DocCategory.WORD.key }}",
                cardBg = Color(0xFFEEF4FE),
                badgeBg = Color(0xFFD7E6FD),
                iconTint = Color(0xFF1A73E8),
                badgeLabel = "W",
                icon = Icons.Rounded.Description
            ),
            OneReadAllFilesTile(
                category = DocCategory.EXCEL,
                title = "Excel",
                subtitle = "${dedupedDocs.count { it.category == DocCategory.EXCEL.key }}",
                cardBg = Color(0xFFECF8F2),
                badgeBg = Color(0xFFD0EFE0),
                iconTint = Color(0xFF188038),
                badgeLabel = "X",
                icon = Icons.Rounded.GridOn
            ),
            OneReadAllFilesTile(
                category = DocCategory.PPT,
                title = "PPT",
                subtitle = "${dedupedDocs.count { it.category == DocCategory.PPT.key }}",
                cardBg = Color(0xFFFEF2EC),
                badgeBg = Color(0xFFFCE0D2),
                iconTint = Color(0xFFE65100),
                badgeLabel = "P",
                icon = Icons.Rounded.Slideshow
            ),
            OneReadAllFilesTile(
                category = DocCategory.TXT,
                title = "TXT",
                subtitle = "${dedupedDocs.count { it.category == DocCategory.TXT.key }}",
                cardBg = Color(0xFFF1F3F8),
                badgeBg = Color(0xFFDCE1EE),
                iconTint = Color(0xFF475569),
                badgeLabel = "T",
                icon = Icons.Rounded.TextSnippet
            ),
            OneReadAllFilesTile(
                category = DocCategory.DIRECTORIES,
                title = "Directories",
                subtitle = freeStorageLabel,
                cardBg = Color(0xFFEFF1FA),
                badgeBg = Color(0xFFD9DDF3),
                iconTint = Color(0xFF4338CA),
                icon = Icons.Rounded.Folder
            ),
            OneReadAllFilesTile(
                category = DocCategory.FAVORITES,
                title = "Favorites",
                subtitle = "${dedupedDocs.count { it.isFavorite }}",
                cardBg = Color(0xFFFEF8EB),
                badgeBg = Color(0xFFFBEAC7),
                iconTint = Color(0xFFD97706),
                icon = Icons.Rounded.Star
            )
        )
    }

    val createConvertItems = remember {
        listOf(
            OneReadToolGridItem("image_to_pdf", "Image to PDF", Icons.Rounded.AddPhotoAlternate, Color(0xFFE53935)) {
                imagesToPdfLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            },
            OneReadToolGridItem("scan_to_pdf", "Scan to PDF", Icons.Rounded.DocumentScanner, Color(0xFF1A73E8)) {
                onOpenTool(CraftStudioTool.SCAN_CRAFT, null, PdfStudioInitialAction.NONE)
            },
            OneReadToolGridItem("create_pdf", "Create PDF", Icons.Rounded.PostAdd, Color(0xFFE53935)) {
                showCreatePdfDialog = true
            },
            OneReadToolGridItem("pdf_to_word", "PDF to Word", Icons.Rounded.Description, Color(0xFF1A73E8)) {
                pendingPickIntent = PdfPickIntent.PDF_TO_WORD
            },
            OneReadToolGridItem("word_to_pdf", "Word to PDF", Icons.Rounded.PictureAsPdf, Color(0xFF2563EB)) {
                pendingPickIntent = PdfPickIntent.WORD_TO_PDF
            },
            OneReadToolGridItem("pdf_to_image", "PDF to Image", Icons.Rounded.Collections, Color(0xFFE65100)) {
                pendingPickIntent = PdfPickIntent.PDF_TO_IMAGE
            },
            OneReadToolGridItem("ppt_to_pdf", "PPT to PDF", Icons.Rounded.Slideshow, Color(0xFFEA580C)) {
                pendingPickIntent = PdfPickIntent.PPT_TO_PDF
            },
            OneReadToolGridItem("new_note", "New Note", Icons.Rounded.EditNote, Color(0xFF7C3AED)) {
                onOpenTool(CraftStudioTool.NOTE_CRAFT, null, PdfStudioInitialAction.NONE)
            }
        )
    }

    val editManageItems = remember(dedupedTrashed.size) {
        listOf(
            OneReadToolGridItem("edit_text", "Edit text", Icons.Rounded.BorderColor, Color(0xFF1A73E8)) {
                pendingPickIntent = PdfPickIntent.EDIT_TEXT
            },
            OneReadToolGridItem("annotate", "Annotate", Icons.Rounded.Draw, Color(0xFFE53935)) {
                pendingPickIntent = PdfPickIntent.ANNOTATE
            },
            OneReadToolGridItem("add_text", "Add text", Icons.Rounded.TextFields, Color(0xFF475569)) {
                pendingPickIntent = PdfPickIntent.ADD_TEXT
            },
            OneReadToolGridItem("fill_sign", "Fill & Sign", Icons.Rounded.EditNote, Color(0xFF7C3AED)) {
                pendingPickIntent = PdfPickIntent.FILL_SIGN
            },
            OneReadToolGridItem("merge_pdf", "Merge PDF", Icons.Rounded.Merge, Color(0xFFE65100)) {
                pendingPickIntent = PdfPickIntent.MERGE_PDF
            },
            OneReadToolGridItem("split_pdf", "Split PDF", Icons.Rounded.CallSplit, Color(0xFF2563EB)) {
                pendingPickIntent = PdfPickIntent.SPLIT_PDF
            },
            OneReadToolGridItem("manage_pages", "Manage pages", Icons.Rounded.GridView, Color(0xFF188038)) {
                pendingPickIntent = PdfPickIntent.MANAGE_PAGES
            },
            OneReadToolGridItem("compress_pdf", "Compress PDF", Icons.Rounded.Compress, Color(0xFF0F766E)) {
                pendingPickIntent = PdfPickIntent.COMPRESS_PDF
            },
            OneReadToolGridItem(
                id = "recycle_bin",
                label = "Recycle bin",
                icon = Icons.Rounded.DeleteOutline,
                tint = Color(0xFF64748B),
                badgeCount = dedupedTrashed.size
            ) {
                onOpenFileBrowser(DocCategory.RECYCLE_BIN, null)
            },
            OneReadToolGridItem("word_writer", "Word Writer", Icons.Rounded.Description, Color(0xFF1A73E8)) {
                onOpenTool(CraftStudioTool.WORD_CRAFT, null, PdfStudioInitialAction.NONE)
            },
            OneReadToolGridItem("excel_sheet", "Excel Sheet", Icons.Rounded.GridOn, Color(0xFF188038)) {
                onOpenTool(CraftStudioTool.GRID_CRAFT, null, PdfStudioInitialAction.NONE)
            },
            OneReadToolGridItem("ppt_slides", "PPT Slides", Icons.Rounded.Slideshow, Color(0xFFE65100)) {
                onOpenTool(CraftStudioTool.DECK_CRAFT, null, PdfStudioInitialAction.NONE)
            }
        )
    }

    val stirlingPdfItems = remember {
        listOf(
            OneReadToolGridItem("stirling_redact", "Redact PDF", Icons.Rounded.Block, Color(0xFF111827)) {
                pendingPickIntent = PdfPickIntent.REDACT_PDF
            },
            OneReadToolGridItem("stirling_sanitize", "Sanitize", Icons.Rounded.Shield, Color(0xFF16A34A)) {
                pendingPickIntent = PdfPickIntent.SANITIZE_PDF
            },
            OneReadToolGridItem("stirling_bates", "Bates Stamp", Icons.Rounded.FormatListNumbered, Color(0xFF7C3AED)) {
                pendingPickIntent = PdfPickIntent.BATES_STAMP
            },
            OneReadToolGridItem("stirling_odd_even", "Odd-Even", Icons.Rounded.MergeType, Color(0xFF4F46E5)) {
                pendingPickIntent = PdfPickIntent.ODD_EVEN_MERGE
            },
            OneReadToolGridItem("stirling_crop_scale", "Crop & Scale", Icons.Rounded.Crop, Color(0xFF0284C7)) {
                pendingPickIntent = PdfPickIntent.CROP_SCALE
            },
            OneReadToolGridItem("stirling_unlock", "Unlock PDF", Icons.Rounded.LockOpen, Color(0xFF2563EB)) {
                pendingPickIntent = PdfPickIntent.UNLOCK_PDF
            },
            OneReadToolGridItem("stirling_ocr_pdf", "OCR PDF", Icons.Rounded.DocumentScanner, Color(0xFFEA580C)) {
                pendingPickIntent = PdfPickIntent.SEARCHABLE_OCR
            },
            OneReadToolGridItem("stirling_compare", "Compare PDF", Icons.Rounded.Compare, Color(0xFF9333EA)) {
                onOpenTool(CraftStudioTool.PDF_CRAFT, null, PdfStudioInitialAction.COMPARE_PDF)
            }
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colorScheme.background)
            .testTag("docs_hub_screen")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // 1. Material 3 Unified Docs Top App Bar ("One Craft" + Refresh + List + Search)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 18.dp, end = 8.dp, top = 12.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = buildAnnotatedString {
                        withStyle(
                            SpanStyle(
                                color = colorScheme.onSurface,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 23.sp
                            )
                        ) { append("One") }
                        withStyle(
                            SpanStyle(
                                color = colorScheme.primary,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 23.sp
                            )
                        ) { append("Craft Docs") }
                    },
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = onRefreshScan,
                    modifier = Modifier.testTag("docs_rescan_btn")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Rescan local documents",
                        tint = OneReadInk
                    )
                }
                IconButton(
                    onClick = { onOpenFileBrowser(DocCategory.ALL, null) },
                    modifier = Modifier.testTag("docs_all_files_list_btn")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.FormatListBulleted,
                        contentDescription = "All files list",
                        tint = OneReadInk
                    )
                }
                IconButton(
                    onClick = {
                        showSearchBar = !showSearchBar
                        if (!showSearchBar) searchQuery = ""
                    },
                    modifier = Modifier.testTag("docs_search_toggle_btn")
                ) {
                    Icon(
                        imageVector = if (showSearchBar) Icons.Rounded.Close else Icons.Rounded.Search,
                        contentDescription = "Search documents",
                        tint = OneReadInk
                    )
                }
            }

            // Expandable Search Input
            AnimatedVisibility(visible = showSearchBar) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search PDFs, Word, Excel, PPT, folders…", color = OneReadMuted, fontSize = 14.sp) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = OneReadMuted) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Clear search", tint = OneReadMuted)
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = OneReadTileBg,
                        unfocusedContainerColor = OneReadTileBg,
                        focusedBorderColor = OneReadCoral,
                        unfocusedBorderColor = Color.Transparent,
                        focusedTextColor = OneReadInk,
                        unfocusedTextColor = OneReadInk
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                        .testTag("docs_search_input")
                )
            }

            // 2. Material 3 3-Tab Sub-Navigation Strip: Home | Recent | Settings
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(28.dp)
            ) {
                OneReadSubTab.entries.forEach { tab ->
                    val selected = activeSubTab == tab
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable { activeSubTab = tab }
                            .padding(vertical = 8.dp)
                            .testTag("docs_subtab_${tab.name.lowercase()}")
                    ) {
                        Text(
                            text = tab.label,
                            fontSize = 15.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) colorScheme.primary else colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(6.dp))
                        Box(
                            modifier = Modifier
                                .width(28.dp)
                                .height(3.dp)
                                .clip(CircleShape)
                                .background(if (selected) colorScheme.primary else Color.Transparent)
                        )
                    }
                }
            }
            HorizontalDivider(color = colorScheme.outlineVariant)

            // 3. Sub-Tab Content
            when (activeSubTab) {
                OneReadSubTab.HOME -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 168.dp),
                        verticalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                        // Inline filtered search results if user is typing on Home
                        if (searchQuery.isNotBlank()) {
                            item(key = "search_results_header") {
                                Text(
                                    text = "Matching files (${recentDocs.size})",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = OneReadInk
                                )
                            }
                            if (recentDocs.isEmpty()) {
                                item(key = "search_results_empty") {
                                    Text(
                                        text = "No documents match \"$searchQuery\".",
                                        fontSize = 13.sp,
                                        color = OneReadMuted,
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
                                    HorizontalDivider(color = OneReadDivider)
                                }
                            }
                        }

                        // Android 11+ All Files Access Permission Banner (fixes 0 file counts in Downloads/Documents)
                        if (!hasAllFilesAccess && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                            item(key = "all_files_access_banner") {
                                Surface(
                                    shape = RoundedCornerShape(24.dp),
                                    color = colorScheme.primaryContainer,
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
                                            tint = colorScheme.onPrimaryContainer,
                                            modifier = Modifier.size(24.dp)
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Grant All Files Access",
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = colorScheme.onPrimaryContainer
                                            )
                                            Text(
                                                text = "Allow OneCraft to index PDFs & Office files in Downloads and Documents offline.",
                                                fontSize = 12.sp,
                                                color = colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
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

                        // Default Reader Banner (Material 3 24dp tonal card)
                        if (!settings.defaultReaderDismissed) {
                            item(key = "default_reader_banner") {
                                Surface(
                                    shape = RoundedCornerShape(24.dp),
                                    color = colorScheme.surfaceContainerLow,
                                    border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.5f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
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
                                            tint = colorScheme.primary,
                                            modifier = Modifier.size(22.dp)
                                        )
                                        Text(
                                            text = "Set as default reader for instant offline opening.",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = colorScheme.onSurface,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Surface(
                                            shape = CircleShape,
                                            color = colorScheme.primary,
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .clickable { showDefaultReaderSheet = true }
                                                .testTag("docs_default_reader_set_btn")
                                        ) {
                                            Text(
                                                text = "Set",
                                                color = colorScheme.onPrimary,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                            )
                                        }
                                        IconButton(
                                            onClick = onDismissDefaultReaderBanner,
                                            modifier = Modifier
                                                .size(28.dp)
                                                .testTag("docs_default_reader_dismiss_btn")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Close,
                                                contentDescription = "Dismiss default reader prompt",
                                                tint = colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // NoteCraft Quick Workspace Card (Material 3 24dp tonal card)
                        item(key = "notecraft_hub_card") {
                            Surface(
                                shape = RoundedCornerShape(24.dp),
                                color = colorScheme.secondaryContainer.copy(alpha = 0.65f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(24.dp))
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
                                            .size(40.dp)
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
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = colorScheme.onSecondaryContainer
                                        )
                                        Text(
                                            text = "$notePageCount offline page(s) • Ink, Math Solver & Sticky Notes",
                                            fontSize = 12.sp,
                                            color = colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.Rounded.ChevronRight,
                                        contentDescription = null,
                                        tint = colorScheme.onSecondaryContainer
                                    )
                                }
                            }
                        }

                        // All Files Section (2-column pastel cards)
                        item(key = "all_files_section") {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "All Files",
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = OneReadInk
                                    )
                                    Text(
                                        text = "See all",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = OneReadCoral,
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .clickable { onOpenFileBrowser(DocCategory.ALL, null) }
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                                allFilesTiles.chunked(2).forEach { pair ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        pair.forEach { tile ->
                                            OneReadPastelCategoryCard(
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

                        // Create & Convert Section (4-column grid)
                        item(key = "create_convert_section") {
                            OneReadToolGridSection(
                                title = "Create & Convert",
                                items = createConvertItems
                            )
                        }

                        // Edit & Manage Section (4-column grid, 3 rows)
                        item(key = "edit_manage_section") {
                            OneReadToolGridSection(
                                title = "Edit & Manage",
                                items = editManageItems
                            )
                        }

                        // Stirling PDF Offline Tools Section (4-column grid, 2 rows)
                        item(key = "stirling_pdf_section") {
                            OneReadToolGridSection(
                                title = "Stirling PDF Tools",
                                items = stirlingPdfItems
                            )
                        }
                    }
                }

                OneReadSubTab.RECENT -> {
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
                                    tint = OneReadMuted,
                                    modifier = Modifier.size(46.dp)
                                )
                                Text(
                                    text = "No recent files yet",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = OneReadInk
                                )
                                Text(
                                    text = "Open or create a PDF, Word, Excel, or PowerPoint file and it will appear here for instant offline access.",
                                    fontSize = 13.sp,
                                    color = OneReadMuted,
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
                                HorizontalDivider(color = OneReadDivider)
                            }
                        }
                    }
                }

                OneReadSubTab.SETTINGS -> {
                    OneReadSettingsSubPage(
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

        // Busy indicator overlay
        if (busyMessage != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.4f)),
                contentAlignment = Alignment.Center
            ) {
                Surface(shape = RoundedCornerShape(16.dp), color = Color.White, shadowElevation = 6.dp) {
                    Row(
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(22.dp), color = OneReadCoral, strokeWidth = 2.5.dp)
                        Text(busyMessage.orEmpty(), fontSize = 14.sp, color = OneReadInk, fontWeight = FontWeight.Medium)
                    }
                }
            }
        }
    }

    // Default Reader ModalBottomSheet
    if (showDefaultReaderSheet) {
        OneReadDefaultReaderSheet(
            onDismiss = { showDefaultReaderSheet = false },
            onConfigureMime = { mime, label ->
                openSystemDefaultAppsForType(context, mime, label)
            }
        )
    }

    // Choose PDF / Word / PPT Sheet for Quick Tools
    pendingPickIntent?.let { intentMode ->
        val candidates = remember(dedupedDocs, intentMode) {
            dedupedDocs.filter { it.category == intentMode.filterCategory.key }
        }
        OneReadChooseDocumentSheet(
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

    // Create PDF Dialog
    if (showCreatePdfDialog) {
        var titleDraft by remember { mutableStateOf("Untitled Document") }
        var bodyDraft by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreatePdfDialog = false },
            containerColor = Color.White,
            title = { Text("Create New PDF", fontWeight = FontWeight.Bold, color = OneReadInk) },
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
                    colors = ButtonDefaults.buttonColors(containerColor = OneReadCoral),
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
                    Text("Create", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreatePdfDialog = false }) {
                    Text("Cancel", color = OneReadMuted)
                }
            }
        )
    }

    // Recent / Search ⋮ File Action Sheet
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

    // Settings Dialogs
    if (showScanCropDialog) {
        OneReadOptionDialog(
            title = "Scan crop settings",
            options = ScanCropModePref.entries.map { it to it.label },
            selected = settings.scanCropMode,
            onSelect = { onSetScanCropMode(it); showScanCropDialog = false },
            onDismiss = { showScanCropDialog = false }
        )
    }

    if (showThemeDialog) {
        OneReadOptionDialog(
            title = "App theme",
            options = ThemeModePref.entries.map { it to it.label },
            selected = settings.themeMode,
            onSelect = { onSetThemeMode(it); showThemeDialog = false },
            onDismiss = { showThemeDialog = false }
        )
    }

    if (showLanguageDialog) {
        OneReadOptionDialog(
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
            containerColor = Color.White,
            title = { Text("Offline Reader & Editor FAQ", fontWeight = FontWeight.Bold, color = OneReadInk) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "• 100% Offline: All PDF viewing, bounding-box text editing, annotation, OCR, and Office conversions run locally on your device.",
                        fontSize = 13.sp,
                        color = OneReadInk
                    )
                    Text(
                        "• Edit Text: Open any PDF and tap 'Edit text' on the bottom bar. Dashed boxes highlight editable text blocks; tap any box to replace text.",
                        fontSize = 13.sp,
                        color = OneReadInk
                    )
                    Text(
                        "• Set Default Reader: Tap 'Set' on the Default reader prompt or under Settings -> Default reader to open PDF/Office links directly in OneCraft.",
                        fontSize = 13.sp,
                        color = OneReadInk
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { showFaqDialog = false },
                    colors = ButtonDefaults.buttonColors(containerColor = OneReadCoral)
                ) {
                    Text("Got it", color = Color.White)
                }
            }
        )
    }
}

@Composable
private fun OneReadPastelCategoryCard(
    tile: OneReadAllFilesTile,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.45f)),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(24.dp))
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
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = tile.subtitle,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun OneReadToolGridSection(
    title: String,
    items: List<OneReadToolGridItem>
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = title,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = colorScheme.onSurface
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
                                        .background(colorScheme.surfaceContainerHigh),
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
                                            .background(colorScheme.primary)
                                            .padding(horizontal = 5.dp, vertical = 1.dp)
                                    ) {
                                        Text(
                                            text = "${item.badgeCount}",
                                            color = colorScheme.onPrimary,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                            Text(
                                text = item.label,
                                fontSize = 11.sp,
                                lineHeight = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = colorScheme.onSurface,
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
private fun OneReadSettingsSubPage(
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
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 168.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item(key = "sec_general") {
            OneReadSettingsSectionTitle("General")
        }
        item(key = "row_file_manager") {
            OneReadSettingsRow(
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
                    .clickable { onToggleKeepScreenOn(!settings.keepScreenOn) }
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Icon(Icons.Rounded.ScreenLockPortrait, contentDescription = null, tint = OneReadInk, modifier = Modifier.size(22.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Keep screen on", fontSize = 15.sp, fontWeight = FontWeight.Medium, color = OneReadInk)
                    Text("Prevent sleep while reading documents", fontSize = 12.sp, color = OneReadMuted)
                }
                Switch(
                    checked = settings.keepScreenOn,
                    onCheckedChange = onToggleKeepScreenOn,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = OneReadCoral
                    )
                )
            }
        }
        item(key = "row_scan_crop") {
            OneReadSettingsRow(
                icon = Icons.Rounded.Crop,
                title = "Scan crop settings",
                subtitle = settings.scanCropMode.label,
                onClick = onOpenScanCrop
            )
        }
        item(key = "row_default_reader") {
            OneReadSettingsRow(
                icon = Icons.AutoMirrored.Rounded.MenuBook,
                title = "Default reader",
                subtitle = "PDF, Word, Excel, PPT, TXT",
                onClick = onOpenDefaultReader
            )
        }
        item(key = "row_share_app") {
            OneReadSettingsRow(
                icon = Icons.Rounded.Share,
                title = "Share App",
                subtitle = "Share OneCraft offline reader",
                onClick = onShareApp
            )
        }

        item(key = "sec_display") {
            HorizontalDivider(color = OneReadDivider, modifier = Modifier.padding(vertical = 4.dp))
            OneReadSettingsSectionTitle("Display")
        }
        item(key = "row_theme") {
            OneReadSettingsRow(
                icon = Icons.Rounded.DarkMode,
                title = "App theme",
                subtitle = settings.themeMode.label,
                onClick = onOpenThemePicker
            )
        }
        item(key = "row_language") {
            OneReadSettingsRow(
                icon = Icons.Rounded.Language,
                title = "Language Options",
                subtitle = settings.docsLanguage.label,
                onClick = onOpenLanguagePicker
            )
        }

        item(key = "sec_help") {
            HorizontalDivider(color = OneReadDivider, modifier = Modifier.padding(vertical = 4.dp))
            OneReadSettingsSectionTitle("Help")
        }
        item(key = "row_faq") {
            OneReadSettingsRow(
                icon = Icons.AutoMirrored.Rounded.HelpOutline,
                title = "FAQ",
                subtitle = "Offline PDF editing, OCR & file defaults",
                onClick = onOpenFaq
            )
        }
        item(key = "row_full_settings") {
            OneReadSettingsRow(
                icon = Icons.Rounded.Settings,
                title = "Full OneCraft Settings",
                subtitle = "Media player, yt-dlp downloader, theme & cache",
                onClick = onOpenFullSettings
            )
        }
    }
}

@Composable
private fun OneReadSettingsSectionTitle(title: String) {
    Text(
        text = title,
        fontSize = 13.sp,
        fontWeight = FontWeight.Bold,
        color = OneReadCoralDark,
        modifier = Modifier.padding(top = 6.dp, bottom = 2.dp)
    )
}

@Composable
private fun OneReadSettingsRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Icon(icon, contentDescription = null, tint = OneReadInk, modifier = Modifier.size(22.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontSize = 15.sp, fontWeight = FontWeight.Medium, color = OneReadInk)
            Text(subtitle, fontSize = 12.sp, color = OneReadMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = OneReadMuted, modifier = Modifier.size(18.dp))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OneReadDefaultReaderSheet(
    onDismiss: () -> Unit,
    onConfigureMime: (mime: String, label: String) -> Unit
) {
    val formats = listOf(
        Triple(DocCategory.PDF.key, "PDF", "application/pdf"),
        Triple(DocCategory.WORD.key, "Word", "application/vnd.openxmlformats-officedocument.wordprocessingml.document"),
        Triple(DocCategory.EXCEL.key, "Excel", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"),
        Triple(DocCategory.PPT.key, "PPT", "application/vnd.openxmlformats-officedocument.presentationml.presentation"),
        Triple(DocCategory.TXT.key, "TXT", "text/plain")
    )
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .navigationBarsPadding()
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Default reader", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = OneReadInk)
            Text(
                "Choose a document type below to set OneCraft as your default offline reader in Android Settings.",
                fontSize = 13.sp,
                color = OneReadMuted
            )
            HorizontalDivider(color = OneReadDivider)
            formats.forEach { (catKey, label, mime) ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OneReadDocTypeBadge(category = catKey, ext = label.lowercase(Locale.US), size = 36.dp)
                    Spacer(Modifier.width(12.dp))
                    Text(label, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = OneReadInk, modifier = Modifier.weight(1f))
                    Surface(
                        shape = CircleShape,
                        color = OneReadCoral,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable { onConfigureMime(mime, label) }
                    ) {
                        Text(
                            text = "Set",
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 7.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OneReadChooseDocumentSheet(
    title: String,
    candidates: List<DocumentRecordEntity>,
    onDismiss: () -> Unit,
    onBrowseDevice: () -> Unit,
    onSelectDocument: (DocumentRecordEntity) -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .navigationBarsPadding()
                .padding(bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(title, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = OneReadInk, modifier = Modifier.weight(1f))
                TextButton(onClick = onBrowseDevice) {
                    Icon(Icons.Rounded.FindInPage, contentDescription = null, tint = OneReadCoral, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Browse Device", color = OneReadCoral, fontWeight = FontWeight.Bold)
                }
            }
            HorizontalDivider(color = OneReadDivider)
            if (candidates.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("No indexed files of this type yet.", fontSize = 14.sp, color = OneReadMuted)
                    Button(
                        onClick = onBrowseDevice,
                        colors = ButtonDefaults.buttonColors(containerColor = OneReadCoral)
                    ) {
                        Text("Pick File from Storage", color = Color.White)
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
                        HorizontalDivider(color = OneReadDivider)
                    }
                }
            }
        }
    }
}

@Composable
private fun <T> OneReadOptionDialog(
    title: String,
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        title = { Text(title, fontWeight = FontWeight.Bold, color = OneReadInk) },
        text = {
            Column {
                options.forEach { (value, label) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onSelect(value) }
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = value == selected,
                            onClick = { onSelect(value) },
                            colors = RadioButtonDefaults.colors(selectedColor = OneReadCoral)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(label, fontSize = 14.sp, color = OneReadInk)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close", color = OneReadCoral, fontWeight = FontWeight.Bold) }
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
