/*
 * OneCraft — 1:1 One Read PDF Viewer & Offline Editor (PdfCraft Studio)
 * Copyright (C) 2025-2026 Tanmay Datta
 * Features:
 * - #4A4A4A dark reader backdrop, floating "1 / N" dark translucent pill
 * - White top bar (<, PDF->W, T Search, Rotate 90°, Reading Settings, Share, ⋮ More)
 * - Reading Settings bottom sheet (Brightness slider + Auto 'A', Night mode, Page by page, Keep screen on)
 * - 5-icon bottom bar (Edit text, Add text, Add image, Annotate, Fill & Sign)
 * - Dashed bounding-box Edit text mode with real PDFBox/ML Kit text replacement + whiteout save
 * - Annotate sub-strip (<, Pen, Highlighter, Highlight box, Rect, Eraser, colors, 100%)
 * - Fill & Sign sub-strip (<, A+, Sign, Date, ✓, ✕, •, Stamp)
 * - Sub-mode top bar (✕, Undo ↶, Redo ↷, Coral Checkmark ✓ Save)
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.tanmaydatta.onecraft.ui.studio

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BorderColor
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CropSquare
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Highlight
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.RotateRight
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Title
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.FindReplace
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.ZoomOut
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import com.tanmaydatta.onecraft.nativecore.OneCraftCoreBridge
import kotlinx.coroutines.flow.distinctUntilChanged
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tanmaydatta.onecraft.docs.PdfAcroFormFieldUi
import com.tanmaydatta.onecraft.docs.PdfBookmarkEntry
import com.tanmaydatta.onecraft.docs.PdfDetailedReport
import com.tanmaydatta.onecraft.docs.PdfDigitalSignatureReport
import com.tanmaydatta.onecraft.docs.PdfDocumentInfo
import com.tanmaydatta.onecraft.docs.PdfInkStroke
import com.tanmaydatta.onecraft.docs.PdfOverlayItem
import com.tanmaydatta.onecraft.docs.PdfRedactionBox
import com.tanmaydatta.onecraft.docs.PdfSignatureEngine
import com.tanmaydatta.onecraft.docs.PdfSignatureInspectionResult
import com.tanmaydatta.onecraft.docs.PdfSignatureTrustStatus
import com.tanmaydatta.onecraft.docs.PdfTextBlockBox
import com.tanmaydatta.onecraft.docs.PdfTextEditReplacement
import com.tanmaydatta.onecraft.docs.PdfToolsEngine
import com.tanmaydatta.onecraft.docs.SavedSignatureRecord
import com.tanmaydatta.onecraft.docs.SavedSignatureStore
import com.tanmaydatta.onecraft.docs.StirlingPdfEngine
import com.tanmaydatta.onecraft.docs.StirlingPdfExtendedEngine
import com.tanmaydatta.onecraft.docs.StoredDigitalId
import com.tanmaydatta.onecraft.docs.TrustedCertEntry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.hypot

private val PdfInk = Color(0xFF111111)
private val PdfMuted = Color(0xFF7A8089)
private val PdfDivider = Color(0xFFECEEF2)
private val PdfCanvasBackdrop = Color(0xFF4A4A4A)

/**
 * Parses 1-based user page range strings such as "1, 3-5, 2" into sorted 0-based page indices.
 */
fun parsePageRange(input: String, totalPages: Int): List<Int> =
    com.tanmaydatta.onecraft.nativecore.OneCraftCoreBridge.parsePageRanges(input, totalPages)

private enum class PdfSubMode(val title: String) {
    VIEW(""),
    EDIT_TEXT("Edit text"),
    ADD_TEXT("Add text"),
    ADD_IMAGE("Add image"),
    ANNOTATE("Annotate"),
    FILL_SIGN("Fill & Sign"),
    REDACT("Redact PDF")
}

private sealed class PdfUndoOp {
    data class AddStroke(val stroke: PdfInkStroke) : PdfUndoOp()
    data class AddOverlay(val overlay: PdfOverlayItem) : PdfUndoOp()
    data class AddTextEdit(val edit: PdfTextEditReplacement) : PdfUndoOp()
    data class AddRedaction(val box: PdfRedactionBox) : PdfUndoOp()
}

@Composable
fun PdfCraftScreen(
    initialUri: Uri? = null,
    initialPdfAction: PdfStudioInitialAction = PdfStudioInitialAction.NONE,
    defaultEInkMode: Boolean = false,
    onBack: () -> Unit,
    onDocumentSaved: (Uri, String) -> Unit = { _, _ -> },
    onOpenConvertedTool: (CraftStudioTool, Uri) -> Unit = { _, _ -> }
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val readingPosPrefs = remember(context) {
        context.getSharedPreferences("onecraft_pdf_reading_pos", Context.MODE_PRIVATE)
    }

    var currentUri by remember(initialUri) { mutableStateOf(initialUri) }
    var docInfo by remember { mutableStateOf<PdfDocumentInfo?>(null) }
    var pageOrder by remember { mutableStateOf<List<Int>>(emptyList()) }
    val pageRotations = remember { mutableStateMapOf<Int, Int>() }
    val renderedPages = remember { mutableStateMapOf<Int, Bitmap>() }
    val overlayImageBitmaps = remember { mutableStateMapOf<String, Bitmap>() }
    var currentPagePos by remember { mutableIntStateOf(0) }
    val pdfVerticalListState = rememberLazyListState()
    var showJumpToPageDialog by remember { mutableStateOf(false) }
    var jumpToPageDraft by remember { mutableStateOf("") }

    // Reading settings state (Reading Settings sheet) — vertical scrolling is always default
    var continuousScroll by remember { mutableStateOf(true) }
    var reflowMode by remember { mutableStateOf(false) }
    var reflowText by remember { mutableStateOf("") }
    var zoomScale by remember { mutableFloatStateOf(1f) }
    var paperPreset by remember { mutableStateOf(PdfPaperPreset.WHITE) }
    var nightMode by remember { mutableStateOf(false) }
    var eInkMode by remember(defaultEInkMode) { mutableStateOf(defaultEInkMode) }
    var twoPageSpread by remember { mutableStateOf(false) }
    var brightnessLevel by remember { mutableFloatStateOf(0.7f) }
    var autoBrightness by remember { mutableStateOf(true) }
    var pdfKeepScreenOn by remember { mutableStateOf(false) }
    var showReadingSettingsSheet by remember { mutableStateOf(false) }
    var showDigitalIdDialog by remember { mutableStateOf(false) }
    var lastDigitalIdReport by remember { mutableStateOf<PdfDigitalSignatureReport?>(null) }

    // Real cryptographic PDF signature inspection, Trust Store & Digital IDs
    var sigInspection by remember { mutableStateOf<PdfSignatureInspectionResult?>(null) }
    var showSigPropertiesDialog by remember { mutableStateOf(false) }
    var showTrustStoreDialog by remember { mutableStateOf(false) }
    var showSignDocumentDialog by remember { mutableStateOf(false) }
    var trustedEntries by remember { mutableStateOf<List<TrustedCertEntry>>(emptyList()) }
    var storedDigitalIds by remember { mutableStateOf<List<StoredDigitalId>>(emptyList()) }

    // Extended Stirling-PDF dialogs
    var showAdvancedSplitDialog by remember { mutableStateOf(false) }
    var showRotateDialog by remember { mutableStateOf(false) }
    var showPageNumbersDialog by remember { mutableStateOf(false) }
    var showRemoveBlankDialog by remember { mutableStateOf(false) }
    var showWatermarkProDialog by remember { mutableStateOf(false) }
    var showFlattenDialog by remember { mutableStateOf(false) }
    var metadataReport by remember { mutableStateOf<PdfDetailedReport?>(null) }
    var showBookmarksDialog by remember { mutableStateOf(false) }
    var loadedBookmarks by remember { mutableStateOf<List<PdfBookmarkEntry>>(emptyList()) }
    var showProtectPdfDialog by remember { mutableStateOf(false) }
    var showExportFormatDialog by remember { mutableStateOf(false) }

    // Window Brightness & Keep Screen On management
    val activityWindow = remember(context) { context.findActivity()?.window }
    DisposableEffect(activityWindow, brightnessLevel, autoBrightness, pdfKeepScreenOn) {
        val win = activityWindow
        val prevBrightness = win?.attributes?.screenBrightness ?: WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
        if (win != null) {
            val attrs = win.attributes
            attrs.screenBrightness = if (autoBrightness) {
                WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
            } else {
                brightnessLevel.coerceIn(0.1f, 1.0f)
            }
            win.attributes = attrs
            if (pdfKeepScreenOn) win.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            else win.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            if (win != null) {
                val attrs = win.attributes
                attrs.screenBrightness = prevBrightness
                win.attributes = attrs
                win.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            }
        }
    }

    // OCR scanned banner
    var showScannedOcrBanner by remember { mutableStateOf(false) }
    var ocrCompletedText by remember { mutableStateOf<String?>(null) }

    // Find bar
    var showFindBar by remember { mutableStateOf(false) }
    var findQuery by remember { mutableStateOf("") }
    var findMatches by remember { mutableStateOf<List<Int>>(emptyList()) }
    var findCursor by remember { mutableIntStateOf(0) }

    // Editor sub-mode, tools, strokes, overlays, bounding-box text edits + Undo/Redo
    var subMode by remember { mutableStateOf(PdfSubMode.VIEW) }
    var activeTool by remember { mutableStateOf(PdfActiveTool.NONE) }
    var inkColor by remember { mutableStateOf(Color(0xFFE53935)) }
    val strokes = remember { mutableStateListOf<PdfInkStroke>() }
    val overlays = remember { mutableStateListOf<PdfOverlayItem>() }
    val textBoxesByPage = remember { mutableStateMapOf<Int, List<PdfTextBlockBox>>() }
    val textEdits = remember { mutableStateListOf<PdfTextEditReplacement>() }
    val undoStack = remember { mutableStateListOf<PdfUndoOp>() }
    val redoStack = remember { mutableStateListOf<PdfUndoOp>() }
    var activeDragPoints by remember { mutableStateOf<List<Pair<Float, Float>>>(emptyList()) }
    var editingBoxTarget by remember { mutableStateOf<Pair<Int, PdfTextBlockBox>?>(null) }
    var editingBoxDraft by remember { mutableStateOf("") }

    // Document extras
    var watermarkText by remember { mutableStateOf<String?>(null) }
    var addPageNumbers by remember { mutableStateOf(false) }

    // Sheets & dialogs
    var showMoreSheet by remember { mutableStateOf(false) }
    var showManagePages by remember { mutableStateOf(false) }
    var showSignatureDialog by remember { mutableStateOf(false) }
    var showStampDialog by remember { mutableStateOf(false) }
    var pendingTextTapNorm by remember { mutableStateOf<Pair<Float, Float>?>(null) }
    var textDialogInput by remember { mutableStateOf("") }
    var showWatermarkDialog by remember { mutableStateOf(false) }
    var watermarkDraft by remember { mutableStateOf("CONFIDENTIAL") }
    var showEncryptDialog by remember { mutableStateOf(false) }
    var passwordDraft by remember { mutableStateOf("") }
    var showInfoDialog by remember { mutableStateOf(false) }
    var busyMessage by remember { mutableStateOf<String?>(null) }
    var consumedInitialAction by remember(initialUri, initialPdfAction) { mutableStateOf(false) }

    // Stirling PDF Offline Suite State
    val redactionBoxes = remember { mutableStateListOf<PdfRedactionBox>() }
    var activeRedactDrag by remember { mutableStateOf<Pair<Pair<Float, Float>, Pair<Float, Float>>?>(null) }
    var showStirlingToolkitSheet by remember { mutableStateOf(false) }
    var showPatternRedactDialog by remember { mutableStateOf(false) }
    var showSanitizeDialog by remember { mutableStateOf(false) }
    var showBatesWatermarkDialog by remember { mutableStateOf(false) }
    var showCropScaleDialog by remember { mutableStateOf(false) }
    var showQrStampDialog by remember { mutableStateOf(false) }
    var showCompressLevelDialog by remember { mutableStateOf(false) }
    var showUnlockPdfDialog by remember { mutableStateOf(false) }
    var showOddEvenMergeDialog by remember { mutableStateOf(false) }
    var showSavedSignaturesSheet by remember { mutableStateOf(false) }
    var savedSignatures by remember { mutableStateOf(SavedSignatureStore.loadAll(context)) }
    var acroFormFields by remember { mutableStateOf<List<PdfAcroFormFieldUi>?>(null) }
    var showCompareScreen by remember(initialPdfAction) {
        mutableStateOf(initialPdfAction == PdfStudioInitialAction.COMPARE_PDF)
    }

    // Offline TTS Read Aloud
    var ttsReady by remember { mutableStateOf(false) }
    var isSpeaking by remember { mutableStateOf(false) }
    var ttsRate by remember { mutableFloatStateOf(1.0f) }
    var ttsEngine by remember { mutableStateOf<TextToSpeech?>(null) }

    DisposableEffect(context) {
        val engine = runCatching {
            TextToSpeech(context) { status ->
                ttsReady = status == TextToSpeech.SUCCESS
            }
        }.getOrNull()
        ttsEngine = engine
        onDispose {
            runCatching {
                engine?.stop()
                engine?.shutdown()
            }
        }
    }

    fun stopTts() {
        runCatching { ttsEngine?.stop() }
        isSpeaking = false
    }

    fun speakCurrentPage() {
        val uri = currentUri ?: return
        val engine = ttsEngine ?: run {
            Toast.makeText(context, "Offline TTS unavailable on this device", Toast.LENGTH_SHORT).show()
            return
        }
        if (!ttsReady) {
            Toast.makeText(context, "Offline TTS initializing…", Toast.LENGTH_SHORT).show()
            return
        }
        val origIdx = pageOrder.getOrNull(currentPagePos) ?: 0
        scope.launch {
            val txt = runCatching {
                PdfToolsEngine.extractPageText(context, uri, origIdx).ifBlank {
                    ocrCompletedText.orEmpty()
                }
            }.getOrDefault(ocrCompletedText.orEmpty())
            if (txt.isBlank()) {
                Toast.makeText(context, "No text on this page — run OCR first", Toast.LENGTH_SHORT).show()
                return@launch
            }
            val started = runCatching {
                engine.language = Locale.getDefault()
                engine.setSpeechRate(ttsRate)
                engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) { isSpeaking = true }
                    override fun onDone(utteranceId: String?) {
                        isSpeaking = false
                        if (currentPagePos + 1 < pageOrder.size) {
                            currentPagePos += 1
                        }
                    }
                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) { isSpeaking = false }
                })
                isSpeaking = true
                engine.speak(txt.take(3500), TextToSpeech.QUEUE_FLUSH, null, "pdf_page_$origIdx")
            }.isSuccess
            if (!started) {
                isSpeaking = false
                Toast.makeText(context, "Unable to start offline TTS", Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun exitEditingMode() {
        subMode = PdfSubMode.VIEW
        activeTool = PdfActiveTool.NONE
        activeDragPoints = emptyList()
        activeRedactDrag = null
    }

    BackHandler {
        when {
            showCompareScreen -> {
                showCompareScreen = false
                if (currentUri == null && initialPdfAction == PdfStudioInitialAction.COMPARE_PDF) {
                    stopTts()
                    onBack()
                }
            }
            showManagePages -> showManagePages = false
            subMode != PdfSubMode.VIEW || activeTool != PdfActiveTool.NONE -> exitEditingMode()
            else -> {
                stopTts()
                onBack()
            }
        }
    }

    val openPdfLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            currentUri = uri
        }
    }

    val mergePdfLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { secondUri ->
        val firstUri = currentUri ?: return@rememberLauncherForActivityResult
        if (secondUri != null) {
            scope.launch {
                busyMessage = "Merging PDFs…"
                val name = "Merged_${System.currentTimeMillis() % 100000}.pdf"
                PdfToolsEngine.mergePdfs(context, listOf(firstUri, secondUri), name)
                    .onSuccess { mergedUri ->
                        onDocumentSaved(mergedUri, name)
                        currentUri = mergedUri
                        Toast.makeText(context, "Merged into $name", Toast.LENGTH_SHORT).show()
                    }
                    .onFailure {
                        Toast.makeText(context, "Merge failed: ${it.message}", Toast.LENGTH_SHORT).show()
                    }
                busyMessage = null
            }
        }
    }

    // Zero-permission Photo Picker for "Add image"
    val addImageLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { imgUri ->
        if (imgUri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val bmp = withContext(Dispatchers.IO) { decodeSampledOverlayBitmap(context, imgUri, 640) }
            if (bmp != null) {
                overlayImageBitmaps[imgUri.toString()] = bmp
                val item = PdfOverlayItem(
                    pageIndex = currentPagePos,
                    kind = "IMAGE",
                    text = imgUri.toString(),
                    normX = 0.5f,
                    normY = 0.5f,
                    normW = 0.36f,
                    normH = 0.28f,
                    colorArgb = Color.Black.toArgb()
                )
                overlays.add(item)
                undoStack.add(PdfUndoOp.AddOverlay(item))
                redoStack.clear()
                subMode = PdfSubMode.ADD_IMAGE
                activeTool = PdfActiveTool.IMAGE
                Toast.makeText(context, "Image placed on Page ${currentPagePos + 1} — tap ✓ to save", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(context, "Could not load selected image", Toast.LENGTH_SHORT).show()
            }
        }
    }

    // Load PDF metadata & reset edits whenever currentUri changes
    LaunchedEffect(currentUri) {
        val uri = currentUri ?: return@LaunchedEffect
        stopTts()
        renderedPages.clear()
        pageRotations.clear()
        strokes.clear()
        overlays.clear()
        textBoxesByPage.clear()
        textEdits.clear()
        redactionBoxes.clear()
        activeRedactDrag = null
        undoStack.clear()
        redoStack.clear()
        ocrCompletedText = null
        currentPagePos = 0

        busyMessage = "Loading PDF…"
        PdfToolsEngine.inspectPdf(context, uri)
            .onSuccess { info ->
                docInfo = info
                pageOrder = (0 until info.pageCount).toList()
                showScannedOcrBanner = info.isLikelyScanned
                val restoredPos = readingPosPrefs.getInt(uri.toString(), 0)
                    .coerceIn(0, (info.pageCount - 1).coerceAtLeast(0))
                currentPagePos = restoredPos
                if (restoredPos > 0) {
                    runCatching { pdfVerticalListState.scrollToItem(restoredPos) }
                    Toast.makeText(context, "Resumed at page ${restoredPos + 1} of ${info.pageCount}", Toast.LENGTH_SHORT).show()
                }
            }
            .onFailure {
                Toast.makeText(context, "Could not inspect PDF: ${it.message}", Toast.LENGTH_SHORT).show()
            }
        // Automatically inspect real cryptographic /ByteRange + CMS signatures on every PDF load
        sigInspection = PdfSignatureEngine.inspectPdfSignatures(context, uri).getOrNull()
        trustedEntries = PdfSignatureEngine.listTrustedEntries(context)
        storedDigitalIds = PdfSignatureEngine.listDigitalIds(context)
        busyMessage = null
    }

    fun refreshSignatureInspection() {
        val uri = currentUri ?: return
        scope.launch {
            sigInspection = PdfSignatureEngine.inspectPdfSignatures(context, uri).getOrNull()
            trustedEntries = PdfSignatureEngine.listTrustedEntries(context)
            storedDigitalIds = PdfSignatureEngine.listDigitalIds(context)
        }
    }

    // Track visible page smoothly while vertically scrolling the PDF
    LaunchedEffect(pdfVerticalListState, pageOrder.size, twoPageSpread) {
        if (pageOrder.isEmpty()) return@LaunchedEffect
        snapshotFlow {
            val info = pdfVerticalListState.layoutInfo
            val visible = info.visibleItemsInfo
            if (visible.isEmpty()) {
                pdfVerticalListState.firstVisibleItemIndex
            } else {
                val viewportCenter = (info.viewportStartOffset + info.viewportEndOffset) / 2
                val centered = visible.minByOrNull { item ->
                    kotlin.math.abs((item.offset + item.size / 2) - viewportCenter)
                } ?: visible.first()
                centered.index
            }
        }
            .distinctUntilChanged()
            .collect { rowIdx ->
                val mappedPage = if (twoPageSpread) {
                    (rowIdx * 2).coerceIn(0, pageOrder.lastIndex)
                } else {
                    rowIdx.coerceIn(0, pageOrder.lastIndex)
                }
                currentPagePos = mappedPage
            }
    }

    // Persist reading position per document URI automatically
    LaunchedEffect(currentUri, currentPagePos, pageOrder.size) {
        val uri = currentUri ?: return@LaunchedEffect
        if (pageOrder.isNotEmpty()) {
            readingPosPrefs.edit().putInt(uri.toString(), currentPagePos.coerceIn(0, pageOrder.lastIndex)).apply()
        }
    }

    fun runSearchableOcrPdf() {
        val uri = currentUri ?: return
        scope.launch {
            busyMessage = "Building searchable OCR PDF…"
            val base = (docInfo?.title ?: "Document").substringBeforeLast('.').replace(Regex("[^A-Za-z0-9._-]"), "_")
            val name = "${base}_SearchableOCR_${System.currentTimeMillis() % 10000}.pdf"
            StirlingPdfEngine.createSearchableOcrPdf(context, uri, name)
                .onSuccess { outUri ->
                    onDocumentSaved(outUri, name)
                    currentUri = outUri
                    showScannedOcrBanner = false
                    Toast.makeText(context, "Created searchable OCR PDF: $name", Toast.LENGTH_LONG).show()
                }
                .onFailure { err ->
                    Toast.makeText(context, "OCR PDF failed: ${err.message}", Toast.LENGTH_SHORT).show()
                }
            busyMessage = null
        }
    }

    fun runExtractTextFile() {
        val uri = currentUri ?: return
        scope.launch {
            busyMessage = "Extracting text to .txt…"
            val base = (docInfo?.title ?: "Document").substringBeforeLast('.')
            StirlingPdfEngine.extractAllTextToFile(context, uri, base)
                .onSuccess { outUri ->
                    val name = "${base.replace(Regex("[^A-Za-z0-9._-]"), "_")}_Text.txt"
                    onDocumentSaved(outUri, name)
                    Toast.makeText(context, "Exported $name to Documents/OneCraft", Toast.LENGTH_LONG).show()
                }
                .onFailure { err ->
                    Toast.makeText(context, "Text export failed: ${err.message}", Toast.LENGTH_SHORT).show()
                }
            busyMessage = null
        }
    }

    fun openAcroFormInspector() {
        val uri = currentUri ?: return
        scope.launch {
            busyMessage = "Scanning interactive PDF form fields…"
            StirlingPdfEngine.listAcroFormFields(context, uri)
                .onSuccess { fields -> acroFormFields = fields }
                .onFailure { err ->
                    Toast.makeText(context, "Could not inspect form: ${err.message}", Toast.LENGTH_SHORT).show()
                }
            busyMessage = null
        }
    }

    fun performBurnRedactions() {
        val uri = currentUri ?: return
        if (redactionBoxes.isEmpty()) {
            Toast.makeText(context, "Draw a redaction box or use Auto-Redact first", Toast.LENGTH_SHORT).show()
            return
        }
        scope.launch {
            busyMessage = "Burning & flattening ${redactionBoxes.size} redaction(s)…"
            val base = (docInfo?.title ?: "Document").substringBeforeLast('.').replace(Regex("[^A-Za-z0-9._-]"), "_")
            val name = "${base}_Redacted_${System.currentTimeMillis() % 10000}.pdf"
            val mappedBoxes = redactionBoxes.map { b ->
                val origIdx = pageOrder.getOrNull(b.pageIndex) ?: b.pageIndex
                b.copy(pageIndex = origIdx)
            }
            StirlingPdfEngine.burnRedactionsToPdf(context, uri, mappedBoxes, name)
                .onSuccess { outUri ->
                    onDocumentSaved(outUri, name)
                    redactionBoxes.clear()
                    exitEditingMode()
                    currentUri = outUri
                    Toast.makeText(context, "Permanently redacted & saved $name", Toast.LENGTH_LONG).show()
                }
                .onFailure { err ->
                    Toast.makeText(context, "Redaction failed: ${err.message}", Toast.LENGTH_SHORT).show()
                }
            busyMessage = null
        }
    }

    // Trigger initialPdfAction once the PDF is loaded
    LaunchedEffect(currentUri, docInfo, initialPdfAction) {
        if (consumedInitialAction) return@LaunchedEffect
        if (initialPdfAction == PdfStudioInitialAction.COMPARE_PDF) {
            consumedInitialAction = true
            showCompareScreen = true
            return@LaunchedEffect
        }
        if (currentUri == null || docInfo == null || pageOrder.isEmpty()) return@LaunchedEffect
        if (initialPdfAction != PdfStudioInitialAction.NONE) {
            consumedInitialAction = true
            when (initialPdfAction) {
                PdfStudioInitialAction.EDIT_TEXT -> {
                    subMode = PdfSubMode.EDIT_TEXT
                    activeTool = PdfActiveTool.EDIT_TEXT
                }
                PdfStudioInitialAction.ANNOTATE -> {
                    subMode = PdfSubMode.ANNOTATE
                    activeTool = PdfActiveTool.PEN
                }
                PdfStudioInitialAction.ADD_TEXT -> {
                    subMode = PdfSubMode.ADD_TEXT
                    activeTool = PdfActiveTool.TEXT_BOX
                }
                PdfStudioInitialAction.ADD_IMAGE -> {
                    addImageLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                }
                PdfStudioInitialAction.FILL_SIGN -> {
                    subMode = PdfSubMode.FILL_SIGN
                    activeTool = PdfActiveTool.NONE
                }
                PdfStudioInitialAction.MANAGE_PAGES -> showManagePages = true
                PdfStudioInitialAction.SPLIT_PDF -> showAdvancedSplitDialog = true
                PdfStudioInitialAction.MERGE_PDF -> {
                    mergePdfLauncher.launch(arrayOf("application/pdf"))
                }
                PdfStudioInitialAction.REDACT_PDF -> {
                    subMode = PdfSubMode.REDACT
                    activeTool = PdfActiveTool.REDACT
                }
                PdfStudioInitialAction.SANITIZE_PDF -> showSanitizeDialog = true
                PdfStudioInitialAction.BATES_STAMP -> showBatesWatermarkDialog = true
                PdfStudioInitialAction.WATERMARK -> showWatermarkProDialog = true
                PdfStudioInitialAction.PAGE_NUMBERS -> showPageNumbersDialog = true
                PdfStudioInitialAction.ROTATE_PAGES, PdfStudioInitialAction.AUTO_ROTATE -> showRotateDialog = true
                PdfStudioInitialAction.REMOVE_BLANK_PAGES -> showRemoveBlankDialog = true
                PdfStudioInitialAction.FLATTEN_PDF -> showFlattenDialog = true
                PdfStudioInitialAction.METADATA_EDITOR -> {
                    scope.launch {
                        busyMessage = "Inspecting PDF metadata…"
                        StirlingPdfExtendedEngine.inspectDetailedInfo(context, currentUri!!)
                            .onSuccess { metadataReport = it }
                            .onFailure { Toast.makeText(context, "Info failed: ${it.message}", Toast.LENGTH_SHORT).show() }
                        busyMessage = null
                    }
                }
                PdfStudioInitialAction.BOOKMARKS_EDITOR -> {
                    scope.launch {
                        loadedBookmarks = StirlingPdfExtendedEngine.readBookmarks(context, currentUri!!).getOrDefault(emptyList())
                        showBookmarksDialog = true
                    }
                }
                PdfStudioInitialAction.PROTECT_PDF -> showProtectPdfDialog = true
                PdfStudioInitialAction.EXPORT_OFFICE -> showExportFormatDialog = true
                PdfStudioInitialAction.VERIFY_SIGNATURE -> showSigPropertiesDialog = true
                PdfStudioInitialAction.TRUST_STORE -> {
                    trustedEntries = PdfSignatureEngine.listTrustedEntries(context)
                    showTrustStoreDialog = true
                }
                PdfStudioInitialAction.COMPRESS_PDF -> showCompressLevelDialog = true
                PdfStudioInitialAction.DECOMPRESS_PDF -> {
                    scope.launch {
                        busyMessage = "Decompressing PDF streams…"
                        val stem = (docInfo?.title ?: "Document").substringBeforeLast('.').replace(Regex("[^A-Za-z0-9._-]"), "_")
                        val outName = "${stem}_Decompressed.pdf"
                        StirlingPdfExtendedEngine.decompressPdf(context, currentUri!!, outName)
                            .onSuccess { (u, sizes) ->
                                onDocumentSaved(u, outName)
                                currentUri = u
                                Toast.makeText(context, "Decompressed: ${sizes.first / 1024}KB → ${sizes.second / 1024}KB", Toast.LENGTH_LONG).show()
                            }
                            .onFailure { Toast.makeText(context, "Decompress failed: ${it.message}", Toast.LENGTH_SHORT).show() }
                        busyMessage = null
                    }
                }
                PdfStudioInitialAction.EXTRACT_IMAGES -> {
                    scope.launch {
                        busyMessage = "Extracting embedded images…"
                        val stem = (docInfo?.title ?: "Document").substringBeforeLast('.')
                        PdfToolsEngine.extractEmbeddedImages(context, currentUri!!, stem)
                            .onSuccess { list -> Toast.makeText(context, "Extracted ${list.size} image(s) to Pictures/OneCraft", Toast.LENGTH_LONG).show() }
                            .onFailure { Toast.makeText(context, "Extract failed: ${it.message}", Toast.LENGTH_SHORT).show() }
                        busyMessage = null
                    }
                }
                PdfStudioInitialAction.REMOVE_IMAGES -> {
                    scope.launch {
                        busyMessage = "Removing embedded images…"
                        val stem = (docInfo?.title ?: "Document").substringBeforeLast('.').replace(Regex("[^A-Za-z0-9._-]"), "_")
                        val outName = "${stem}_NoImages.pdf"
                        StirlingPdfExtendedEngine.removeAllImages(context, currentUri!!, outName)
                            .onSuccess { (u, cnt) ->
                                onDocumentSaved(u, outName)
                                currentUri = u
                                Toast.makeText(context, "Removed $cnt image(s)", Toast.LENGTH_LONG).show()
                            }
                            .onFailure { Toast.makeText(context, "Remove images failed: ${it.message}", Toast.LENGTH_SHORT).show() }
                        busyMessage = null
                    }
                }
                PdfStudioInitialAction.ODD_EVEN_MERGE -> showOddEvenMergeDialog = true
                PdfStudioInitialAction.CROP_SCALE -> showCropScaleDialog = true
                PdfStudioInitialAction.UNLOCK_PDF -> showUnlockPdfDialog = true
                PdfStudioInitialAction.SEARCHABLE_OCR -> runSearchableOcrPdf()
                PdfStudioInitialAction.STIRLING_TOOLS -> showStirlingToolkitSheet = true
                else -> Unit
            }
        }
    }

    // Render prioritized sliding vertical-scroll window via Rust planner + evict distant bitmaps
    LaunchedEffect(currentUri, currentPagePos, pageOrder, twoPageSpread) {
        val uri = currentUri ?: return@LaunchedEffect
        if (pageOrder.isEmpty()) return@LaunchedEffect
        val prefetchPositions = OneCraftCoreBridge.planPdfVerticalWindow(
            currentPage = currentPagePos,
            totalPages = pageOrder.size,
            radius = if (twoPageSpread) 6 else 4
        )
        val keepOrigIndices = OneCraftCoreBridge.planPdfVerticalWindow(
            currentPage = currentPagePos,
            totalPages = pageOrder.size,
            radius = 10
        ).mapNotNull { pageOrder.getOrNull(it) }.toSet()

        if (!showManagePages && renderedPages.size > 22) {
            val toEvict = renderedPages.keys.filter { it !in keepOrigIndices }
            toEvict.forEach { renderedPages.remove(it) }
        }

        prefetchPositions.mapNotNull { pageOrder.getOrNull(it) }.forEach { origIdx ->
            if (!renderedPages.containsKey(origIdx)) {
                val bmp = PdfToolsEngine.renderPdfPageBitmap(context, uri, origIdx, maxWidthPx = 1150)
                if (bmp != null) renderedPages[origIdx] = bmp
            }
        }
    }

    // Extract dashed bounding boxes lazily for the active vertical viewport when Edit text mode is active
    LaunchedEffect(subMode, currentUri, currentPagePos, pageOrder) {
        val uri = currentUri ?: return@LaunchedEffect
        if (subMode != PdfSubMode.EDIT_TEXT || pageOrder.isEmpty()) return@LaunchedEffect
        val targetOrigs = OneCraftCoreBridge.planPdfVerticalWindow(
            currentPage = currentPagePos,
            totalPages = pageOrder.size,
            radius = 2
        ).mapNotNull { pageOrder.getOrNull(it) }
        targetOrigs.forEach { origIdx ->
            if (!textBoxesByPage.containsKey(origIdx)) {
                val boxes = PdfToolsEngine.extractTextBoundingBoxes(context, uri, origIdx)
                textBoxesByPage[origIdx] = boxes
            }
        }
    }

    // Load thumbnails when Manage Pages opens
    LaunchedEffect(showManagePages, currentUri, pageOrder) {
        val uri = currentUri ?: return@LaunchedEffect
        if (!showManagePages) return@LaunchedEffect
        pageOrder.take(30).forEach { origIdx ->
            if (!renderedPages.containsKey(origIdx)) {
                val bmp = PdfToolsEngine.renderPdfPageBitmap(context, uri, origIdx, maxWidthPx = 420)
                if (bmp != null) renderedPages[origIdx] = bmp
            }
        }
    }

    // Extract text for Reflow view
    LaunchedEffect(reflowMode, currentUri, currentPagePos, ocrCompletedText) {
        if (!reflowMode) return@LaunchedEffect
        val uri = currentUri ?: return@LaunchedEffect
        val origIdx = pageOrder.getOrNull(currentPagePos) ?: 0
        val pageTxt = PdfToolsEngine.extractPageText(context, uri, origIdx)
        reflowText = when {
            pageTxt.isNotBlank() -> pageTxt
            !ocrCompletedText.isNullOrBlank() -> ocrCompletedText!!
            else -> "No embedded text found on Page ${currentPagePos + 1}. Tap 'Perform OCR' to extract text offline."
        }
    }

    fun performSaveEdited(
        password: String? = null,
        insertBlank: Boolean = false,
        insertRuled: Boolean = false,
        customOrder: List<Int>? = null,
        suffix: String = "Edited"
    ) {
        val uri = currentUri ?: return
        scope.launch {
            busyMessage = "Saving PDF…"
            val base = (docInfo?.title ?: "Document").substringBeforeLast('.').replace(Regex("[^A-Za-z0-9._-]"), "_")
            val name = "${base}_${suffix}_${System.currentTimeMillis() % 10000}.pdf"
            PdfToolsEngine.saveEditedPdf(
                context = context,
                sourceUri = uri,
                outputName = name,
                strokes = strokes.toList(),
                overlays = overlays.toList(),
                watermarkText = watermarkText,
                addPageNumbers = addPageNumbers,
                password = password,
                pageOrder = customOrder ?: pageOrder,
                pageRotations = pageRotations.toMap(),
                insertBlankAtEnd = insertBlank,
                insertRuledAtEnd = insertRuled,
                textEdits = textEdits.toList()
            ).onSuccess { savedUri ->
                onDocumentSaved(savedUri, name)
                Toast.makeText(context, "Saved $name", Toast.LENGTH_SHORT).show()
                exitEditingMode()
                if (insertBlank || insertRuled) {
                    currentUri = savedUri
                }
            }.onFailure {
                Toast.makeText(context, "Save failed: ${it.message}", Toast.LENGTH_SHORT).show()
            }
            busyMessage = null
        }
    }

    fun runOcrAction() {
        val uri = currentUri ?: return
        scope.launch {
            busyMessage = "Running on-device ML Kit OCR…"
            PdfToolsEngine.runOcrOnPdfPages(context, uri)
                .onSuccess { extracted ->
                    ocrCompletedText = extracted
                    showScannedOcrBanner = false
                    reflowText = extracted
                    reflowMode = true
                    Toast.makeText(context, "OCR complete — document text extracted", Toast.LENGTH_SHORT).show()
                }
                .onFailure {
                    Toast.makeText(context, "OCR failed: ${it.message}", Toast.LENGTH_SHORT).show()
                }
            busyMessage = null
        }
    }

    fun convertCurrentPdf(targetExt: String, targetTool: CraftStudioTool) {
        val uri = currentUri ?: return
        scope.launch {
            busyMessage = "Converting PDF to .${targetExt}…"
            val base = (docInfo?.title ?: "PDF").substringBeforeLast('.')
            PdfToolsEngine.convertPdfToOffice(context, uri, base, targetExt)
                .onSuccess { outUri ->
                    val name = "$base.$targetExt"
                    onDocumentSaved(outUri, name)
                    Toast.makeText(context, "Saved $name", Toast.LENGTH_SHORT).show()
                    onOpenConvertedTool(targetTool, outUri)
                }
                .onFailure {
                    Toast.makeText(context, "Convert failed: ${it.message}", Toast.LENGTH_SHORT).show()
                }
            busyMessage = null
        }
    }

    fun shareCurrentPdf() {
        val uri = currentUri ?: return
        runCatching {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "Share PDF"))
        }.onFailure {
            Toast.makeText(context, "Unable to share PDF", Toast.LENGTH_SHORT).show()
        }
    }

    // Full-screen Visual & Text PDF Compare overlay
    if (showCompareScreen) {
        PdfCompareScreen(
            initialUriA = currentUri,
            initialNameA = docInfo?.title,
            onBack = {
                showCompareScreen = false
                if (currentUri == null && initialPdfAction == PdfStudioInitialAction.COMPARE_PDF) {
                    stopTts()
                    onBack()
                }
            }
        )
        return
    }

    // Manage Pages full-screen overlay
    if (showManagePages && currentUri != null) {
        PdfManagePagesOverlay(
            pageOrder = pageOrder,
            pageRotations = pageRotations,
            thumbnails = renderedPages,
            onClose = { showManagePages = false },
            onMovePage = { from, to ->
                if (from in pageOrder.indices && to in pageOrder.indices) {
                    val mutable = pageOrder.toMutableList()
                    val item = mutable.removeAt(from)
                    mutable.add(to, item)
                    pageOrder = mutable
                }
            },
            onRotateSelected = { origSet ->
                origSet.forEach { orig ->
                    pageRotations[orig] = ((pageRotations[orig] ?: 0) + 90) % 360
                }
            },
            onDeleteSelected = { positions ->
                pageOrder = pageOrder.filterIndexed { idx, _ -> idx !in positions }
                currentPagePos = currentPagePos.coerceIn(0, (pageOrder.size - 1).coerceAtLeast(0))
            },
            onExtractSelected = { origList ->
                performSaveEdited(customOrder = origList, suffix = "Extracted")
            },
            onAddBlankPage = {
                showManagePages = false
                performSaveEdited(insertBlank = true, suffix = "PlusBlank")
            },
            onAddRuledPage = {
                showManagePages = false
                performSaveEdited(insertRuled = true, suffix = "PlusRuled")
            },
            onMergeAnotherPdf = {
                showManagePages = false
                mergePdfLauncher.launch(arrayOf("application/pdf"))
            },
            onSaveOrganizedPdf = {
                showManagePages = false
                performSaveEdited(suffix = "Organized")
            },
            onDuplicateSelected = { positions ->
                val updated = mutableListOf<Int>()
                pageOrder.forEachIndexed { idx, orig ->
                    updated.add(orig)
                    if (idx in positions) updated.add(orig)
                }
                pageOrder = updated
                Toast.makeText(context, "Duplicated ${positions.size} page(s)", Toast.LENGTH_SHORT).show()
            },
            onOddEvenMerge = {
                showManagePages = false
                showOddEvenMergeDialog = true
            },
            onCropScale = {
                showManagePages = false
                showCropScaleDialog = true
            }
        )
        return
    }

    val invertMatrix = remember {
        ColorFilter.colorMatrix(
            ColorMatrix(
                floatArrayOf(
                    -1f, 0f, 0f, 0f, 255f,
                    0f, -1f, 0f, 0f, 255f,
                    0f, 0f, -1f, 0f, 255f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
        )
    }

    val eInkMatrix = remember {
        // High-contrast crisp grayscale matrix for E-Ink / daylight eye comfort
        val c = 1.55f
        val t = (-0.5f * c + 0.5f) * 255f
        val r = 0.299f * c
        val g = 0.587f * c
        val b = 0.114f * c
        ColorFilter.colorMatrix(
            ColorMatrix(
                floatArrayOf(
                    r, g, b, 0f, t,
                    r, g, b, 0f, t,
                    r, g, b, 0f, t,
                    0f, 0f, 0f, 1f, 0f
                )
            )
        )
    }

    val activePageColorFilter = when {
        nightMode -> invertMatrix
        eInkMode -> eInkMatrix
        else -> null
    }

    val isEditingSubMode = subMode != PdfSubMode.VIEW && currentUri != null
    val viewerBackdrop = when {
        nightMode -> Color(0xFF101218)
        eInkMode -> Color(0xFFEBEAE6)
        paperPreset != PdfPaperPreset.WHITE -> paperPreset.bgColor
        else -> PdfCanvasBackdrop
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
            .statusBarsPadding()
            .navigationBarsPadding(),
        containerColor = viewerBackdrop,
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.White)
            ) {
                if (isEditingSubMode) {
                    // One Read Editing Sub-Mode Top Bar: ✕ | Mode label | Undo ↶ | Redo ↷ | Coral ✓
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { exitEditingMode() },
                            modifier = Modifier.testTag("pdf_edit_close_btn")
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close edit mode", tint = PdfInk)
                        }
                        Text(
                            text = subMode.title,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = PdfInk,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            enabled = undoStack.isNotEmpty(),
                            onClick = {
                                val op = undoStack.removeAt(undoStack.lastIndex)
                                redoStack.add(op)
                                when (op) {
                                    is PdfUndoOp.AddStroke -> strokes.remove(op.stroke)
                                    is PdfUndoOp.AddOverlay -> overlays.remove(op.overlay)
                                    is PdfUndoOp.AddTextEdit -> textEdits.remove(op.edit)
                                    is PdfUndoOp.AddRedaction -> redactionBoxes.remove(op.box)
                                }
                            },
                            modifier = Modifier.testTag("pdf_undo_btn")
                        ) {
                            Icon(
                                Icons.AutoMirrored.Rounded.Undo,
                                contentDescription = "Undo",
                                tint = if (undoStack.isNotEmpty()) PdfInk else PdfMuted.copy(alpha = 0.4f)
                            )
                        }
                        IconButton(
                            enabled = redoStack.isNotEmpty(),
                            onClick = {
                                val op = redoStack.removeAt(redoStack.lastIndex)
                                undoStack.add(op)
                                when (op) {
                                    is PdfUndoOp.AddStroke -> strokes.add(op.stroke)
                                    is PdfUndoOp.AddOverlay -> overlays.add(op.overlay)
                                    is PdfUndoOp.AddTextEdit -> textEdits.add(op.edit)
                                    is PdfUndoOp.AddRedaction -> redactionBoxes.add(op.box)
                                }
                            },
                            modifier = Modifier.testTag("pdf_redo_btn")
                        ) {
                            Icon(
                                Icons.AutoMirrored.Rounded.Redo,
                                contentDescription = "Redo",
                                tint = if (redoStack.isNotEmpty()) PdfInk else PdfMuted.copy(alpha = 0.4f)
                            )
                        }
                        Spacer(Modifier.width(4.dp))
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .padding(end = 6.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    if (subMode == PdfSubMode.REDACT) performBurnRedactions()
                                    else performSaveEdited()
                                }
                                .testTag("pdf_commit_save_btn")
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Check, contentDescription = "Save edits", tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                } else {
                    // 1:1 One Read Top Bar: < | PDF->W | T (Find) | Rotate 90° | Reading Settings (Sun) | Share | ⋮
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { stopTts(); onBack() },
                            modifier = Modifier.testTag("pdf_back_button")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = PdfInk)
                        }
                        Text(
                            text = docInfo?.title ?: "PdfCraft",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = PdfInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (currentUri != null) {
                            IconButton(
                                onClick = { showFindBar = !showFindBar },
                                modifier = Modifier.size(38.dp).testTag("pdf_find_btn")
                            ) {
                                Icon(Icons.Rounded.Title, contentDescription = "Search text in PDF", tint = PdfInk, modifier = Modifier.size(20.dp))
                            }
                            IconButton(
                                onClick = {
                                    val origIdx = pageOrder.getOrNull(currentPagePos) ?: 0
                                    pageRotations[origIdx] = ((pageRotations[origIdx] ?: 0) + 90) % 360
                                },
                                modifier = Modifier.size(38.dp).testTag("pdf_rotate_btn")
                            ) {
                                Icon(Icons.Rounded.RotateRight, contentDescription = "Rotate page 90°", tint = PdfInk, modifier = Modifier.size(20.dp))
                            }
                            IconButton(
                                onClick = { showReadingSettingsSheet = true },
                                modifier = Modifier.size(38.dp).testTag("pdf_reading_settings_btn")
                            ) {
                                Icon(Icons.Rounded.WbSunny, contentDescription = "Reading settings", tint = PdfInk, modifier = Modifier.size(20.dp))
                            }
                            IconButton(
                                onClick = { shareCurrentPdf() },
                                modifier = Modifier.size(38.dp).testTag("pdf_share_btn")
                            ) {
                                Icon(Icons.Rounded.Share, contentDescription = "Share PDF", tint = PdfInk, modifier = Modifier.size(20.dp))
                            }
                            IconButton(
                                onClick = { showStirlingToolkitSheet = true },
                                modifier = Modifier.size(38.dp).testTag("pdf_stirling_toolkit_btn")
                            ) {
                                Icon(Icons.Rounded.AutoFixHigh, contentDescription = "Stirling PDF Tools", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                            }
                            IconButton(
                                onClick = { showMoreSheet = true },
                                modifier = Modifier.size(38.dp).testTag("pdf_more_button")
                            ) {
                                Icon(Icons.Rounded.MoreVert, contentDescription = "More PDF options", tint = PdfInk, modifier = Modifier.size(20.dp))
                            }
                        } else {
                            IconButton(onClick = { openPdfLauncher.launch(arrayOf("application/pdf")) }) {
                                Icon(Icons.Rounded.FolderOpen, contentDescription = "Open PDF", tint = PdfInk)
                            }
                        }
                    }
                }

                HorizontalDivider(color = PdfDivider)

                // Scanned PDF OCR Detection Banner
                if (showScannedOcrBanner && currentUri != null) {
                    Surface(
                        color = Color(0xFF1E293B),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("pdf_scanned_ocr_banner")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = Color(0xFF60A5FA), modifier = Modifier.size(18.dp))
                            Text(
                                text = "Scanned PDF detected. Run offline OCR to make text searchable.",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                modifier = Modifier.weight(1f)
                            )
                            Button(
                                onClick = { runOcrAction() },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                modifier = Modifier.testTag("pdf_perform_ocr_button")
                            ) {
                                Text("Perform OCR", style = MaterialTheme.typography.labelSmall)
                            }
                            IconButton(
                                onClick = { showScannedOcrBanner = false },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "Dismiss", tint = Color.White, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }

                // Find in PDF Bar
                if (showFindBar && currentUri != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color.White)
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OutlinedTextField(
                            value = findQuery,
                            onValueChange = { q ->
                                findQuery = q
                                scope.launch {
                                    findMatches = PdfToolsEngine.searchTextPages(context, currentUri!!, q)
                                    findCursor = 0
                                    findMatches.firstOrNull()?.let { matchedOrig ->
                                        val pos = pageOrder.indexOf(matchedOrig)
                                        if (pos >= 0) {
                                            currentPagePos = pos
                                            pdfVerticalListState.animateScrollToItem(if (twoPageSpread) pos / 2 else pos)
                                        }
                                    }
                                }
                            },
                            placeholder = { Text("Find text in PDF…") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            if (findMatches.isEmpty()) "0" else "${findCursor + 1}/${findMatches.size}",
                            fontSize = 12.sp,
                            color = PdfInk
                        )
                        IconButton(
                            enabled = findMatches.isNotEmpty(),
                            onClick = {
                                findCursor = (findCursor + 1) % findMatches.size
                                val pos = pageOrder.indexOf(findMatches[findCursor])
                                if (pos >= 0) {
                                    currentPagePos = pos
                                    scope.launch {
                                        pdfVerticalListState.animateScrollToItem(if (twoPageSpread) pos / 2 else pos)
                                    }
                                }
                            }
                        ) {
                            Icon(Icons.Rounded.ChevronRight, contentDescription = "Next match", tint = PdfInk)
                        }
                        IconButton(onClick = { showFindBar = false; findQuery = ""; findMatches = emptyList() }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close find", tint = PdfInk)
                        }
                    }
                    HorizontalDivider(color = PdfDivider)
                }

                // Helper banner when Edit text or Add text is active
                if (subMode == PdfSubMode.EDIT_TEXT && currentUri != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFFFDEEEE))
                            .padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Tap any dashed box on the page to edit its text, then tap ✓ to save.",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Medium
                        )
                    }
                } else if (subMode == PdfSubMode.ADD_TEXT && currentUri != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFFEEF4FE))
                            .padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Tap anywhere on the page to insert text, then tap ✓ to save.",
                            fontSize = 12.sp,
                            color = Color(0xFF1A73E8),
                            fontWeight = FontWeight.Medium
                        )
                    }
                } else if (subMode == PdfSubMode.REDACT && currentUri != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF111827))
                            .padding(horizontal = 14.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.Block, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                        Text(
                            text = "Drag to draw black redaction boxes (${redactionBoxes.size} marked). Burn flattens permanently.",
                            fontSize = 11.sp,
                            color = Color.White,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        },
        bottomBar = {
            if (currentUri != null) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.White)
                ) {
                    // Read Aloud Mini-Player Bar
                    if (isSpeaking) {
                        Surface(color = Color(0xFFFDEEEE)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    "Reading Page ${currentPagePos + 1} (${ttsRate}x)",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = PdfInk,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(onClick = {
                                    ttsRate = when (ttsRate) {
                                        0.75f -> 1.0f
                                        1.0f -> 1.25f
                                        1.25f -> 1.5f
                                        1.5f -> 2.0f
                                        else -> 0.75f
                                    }
                                    speakCurrentPage()
                                }) { Text("${ttsRate}x", color = MaterialTheme.colorScheme.primary) }
                                IconButton(onClick = { stopTts() }) {
                                    Icon(Icons.Rounded.Stop, contentDescription = "Stop reading", tint = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = PdfDivider)

                    when (subMode) {
                        PdfSubMode.ANNOTATE -> {
                            // One Read Annotate Sub-Strip: < | Pen | Highlighter | Highlight Box | Rect | Eraser | Colors | 100%
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .padding(horizontal = 8.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                IconButton(onClick = { exitEditingMode() }, modifier = Modifier.size(34.dp)) {
                                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Back", tint = PdfInk)
                                }
                                SubStripToolPill("Pen", Icons.Rounded.Draw, activeTool == PdfActiveTool.PEN) {
                                    activeTool = PdfActiveTool.PEN
                                }
                                SubStripToolPill("Highlight", Icons.Rounded.Highlight, activeTool == PdfActiveTool.HIGHLIGHTER) {
                                    activeTool = PdfActiveTool.HIGHLIGHTER
                                }
                                SubStripToolPill("Box", Icons.Rounded.CropSquare, activeTool == PdfActiveTool.HIGHLIGHT_AREA) {
                                    activeTool = PdfActiveTool.HIGHLIGHT_AREA
                                }
                                SubStripToolPill("Rect", Icons.Rounded.BorderColor, activeTool == PdfActiveTool.SHAPE_RECT) {
                                    activeTool = PdfActiveTool.SHAPE_RECT
                                }
                                SubStripToolPill("Eraser", Icons.Rounded.DeleteOutline, activeTool == PdfActiveTool.ERASER) {
                                    activeTool = PdfActiveTool.ERASER
                                }
                                Box(
                                    modifier = Modifier
                                        .width(1.dp)
                                        .height(22.dp)
                                        .background(PdfDivider)
                                )
                                listOf(
                                    Color(0xFFE53935),
                                    Color(0xFF1A73E8),
                                    Color(0xFF188038),
                                    Color(0xFFF59E0B),
                                    Color(0xFF111111)
                                ).forEach { swatch ->
                                    Box(
                                        modifier = Modifier
                                            .size(22.dp)
                                            .clip(CircleShape)
                                            .background(swatch)
                                            .border(
                                                width = if (inkColor == swatch) 2.5.dp else 1.dp,
                                                color = if (inkColor == swatch) MaterialTheme.colorScheme.primary else PdfDivider,
                                                shape = CircleShape
                                            )
                                            .clickable { inkColor = swatch }
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = Color(0xFFF5F6F9)
                                ) {
                                    Text(
                                        text = "100%",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = PdfInk,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }

                        PdfSubMode.FILL_SIGN -> {
                            // One Read Fill & Sign Sub-Strip: < | A+ | Sign | Date | ✓ | ✕ | • | Stamp
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .padding(horizontal = 8.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                IconButton(onClick = { exitEditingMode() }, modifier = Modifier.size(34.dp)) {
                                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Back", tint = PdfInk)
                                }
                                SubStripTextPill("A+", activeTool == PdfActiveTool.TEXT_BOX) {
                                    activeTool = PdfActiveTool.TEXT_BOX
                                    Toast.makeText(context, "Tap on page to place text", Toast.LENGTH_SHORT).show()
                                }
                                SubStripToolPill("Sign", Icons.Rounded.Draw, false) {
                                    showSignatureDialog = true
                                }
                                SubStripToolPill("Saved Sigs", Icons.Rounded.EditNote, false) {
                                    savedSignatures = SavedSignatureStore.loadAll(context)
                                    showSavedSignaturesSheet = true
                                }
                                SubStripToolPill("Form Fields", Icons.Rounded.BorderColor, false) {
                                    openAcroFormInspector()
                                }
                                SubStripToolPill("QR Stamp", Icons.Rounded.QrCode2, false) {
                                    showQrStampDialog = true
                                }
                                SubStripTextPill("Date", false) {
                                    val today = SimpleDateFormat("dd MMM yyyy", Locale.US).format(Date())
                                    val item = PdfOverlayItem(currentPagePos, "SYMBOL", today, 0.35f, 0.65f, 0.28f, 0.06f, PdfInk.toArgb())
                                    overlays.add(item); undoStack.add(PdfUndoOp.AddOverlay(item)); redoStack.clear()
                                }
                                listOf("✓", "✕", "•").forEach { sym ->
                                    SubStripTextPill(sym, false) {
                                        val item = PdfOverlayItem(currentPagePos, "SYMBOL", sym, 0.45f, 0.55f, 0.12f, 0.06f, PdfInk.toArgb())
                                        overlays.add(item); undoStack.add(PdfUndoOp.AddOverlay(item)); redoStack.clear()
                                    }
                                }
                                SubStripToolPill("Stamp", Icons.Rounded.Verified, false) {
                                    showStampDialog = true
                                }
                            }
                        }

                        PdfSubMode.REDACT -> {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .padding(horizontal = 8.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                IconButton(onClick = { exitEditingMode() }, modifier = Modifier.size(34.dp)) {
                                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Back", tint = PdfInk)
                                }
                                SubStripToolPill("Draw Box", Icons.Rounded.Block, activeTool == PdfActiveTool.REDACT) {
                                    activeTool = PdfActiveTool.REDACT
                                }
                                SubStripToolPill("Auto-Redact Pattern", Icons.Rounded.FindReplace, false) {
                                    showPatternRedactDialog = true
                                }
                                Button(
                                    onClick = { performBurnRedactions() },
                                    enabled = redactionBoxes.isNotEmpty(),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary
                                    ),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    modifier = Modifier.testTag("pdf_burn_redactions_btn")
                                ) {
                                    Text("Burn (${redactionBoxes.size})", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        else -> {
                            // 1:1 One Read Bottom 5-Icon Bar: Edit text | Add text | Add image | Annotate | Fill & Sign
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 6.dp, vertical = 7.dp),
                                horizontalArrangement = Arrangement.SpaceAround,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OneReadPdfBottomBarBtn(
                                    label = "Edit text",
                                    icon = Icons.Rounded.BorderColor,
                                    selected = subMode == PdfSubMode.EDIT_TEXT,
                                    tag = "pdf_bar_edit_text"
                                ) {
                                    subMode = PdfSubMode.EDIT_TEXT
                                    activeTool = PdfActiveTool.EDIT_TEXT
                                }
                                OneReadPdfBottomBarBtn(
                                    label = "Add text",
                                    icon = Icons.Rounded.TextFields,
                                    selected = subMode == PdfSubMode.ADD_TEXT,
                                    tag = "pdf_bar_add_text"
                                ) {
                                    subMode = PdfSubMode.ADD_TEXT
                                    activeTool = PdfActiveTool.TEXT_BOX
                                }
                                OneReadPdfBottomBarBtn(
                                    label = "Add image",
                                    icon = Icons.Rounded.AddPhotoAlternate,
                                    selected = subMode == PdfSubMode.ADD_IMAGE,
                                    tag = "pdf_bar_add_image"
                                ) {
                                    addImageLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                }
                                OneReadPdfBottomBarBtn(
                                    label = "Annotate",
                                    icon = Icons.Rounded.Draw,
                                    selected = subMode == PdfSubMode.ANNOTATE,
                                    tag = "pdf_bar_annotate"
                                ) {
                                    subMode = PdfSubMode.ANNOTATE
                                    activeTool = PdfActiveTool.PEN
                                }
                                OneReadPdfBottomBarBtn(
                                    label = "Fill & Sign",
                                    icon = Icons.Rounded.EditNote,
                                    selected = subMode == PdfSubMode.FILL_SIGN,
                                    tag = "pdf_bar_fill_sign"
                                ) {
                                    subMode = PdfSubMode.FILL_SIGN
                                    activeTool = PdfActiveTool.NONE
                                }
                            }
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(viewerBackdrop)
        ) {
            sigInspection?.let { insp ->
                if (currentUri != null && insp.overallStatus != PdfSignatureTrustStatus.UNSIGNED) {
                    PdfSignatureStatusBanner(
                        inspection = insp,
                        onOpenProperties = { showSigPropertiesDialog = true }
                    )
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
            if (currentUri == null) {
                // Empty landing state to pick any local PDF
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.White)
                        .padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(RoundedCornerShape(22.dp))
                            .background(Color(0xFFFDEEEE)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Rounded.PictureAsPdf,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(38.dp)
                        )
                    }
                    Spacer(Modifier.height(16.dp))
                    Text(
                        "OneCraft PDF Studio",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = PdfInk
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Open any local PDF to read, edit bounding-box text, insert images, annotate, sign, OCR, convert, or manage pages offline.",
                        fontSize = 13.sp,
                        color = PdfMuted
                    )
                    Spacer(Modifier.height(20.dp))
                    Button(
                        onClick = { openPdfLauncher.launch(arrayOf("application/pdf")) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier.testTag("pdf_open_document_button")
                    ) {
                        Icon(Icons.Rounded.FolderOpen, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Open Local PDF")
                    }
                }
            } else if (reflowMode) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(if (nightMode || paperPreset.isDarkPaper) Color(0xFF101218) else Color.White)
                        .verticalScroll(rememberScrollState())
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        "Reading Reflow — Page ${currentPagePos + 1}",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = if (nightMode || paperPreset.isDarkPaper) Color.White else PdfInk
                    )
                    Text(
                        text = reflowText,
                        style = MaterialTheme.typography.bodyLarge,
                        color = if (nightMode || paperPreset.isDarkPaper) Color(0xFFE2E8F0) else Color(0xFF1E293B)
                    )
                }
            } else {
                // Continuous vertical-scrolling PDF viewport (single-page stream or vertically scrollable two-page spreads — no prev/next buttons)
                val scrollSpacing = if (continuousScroll) 12.dp else 24.dp
                Box(modifier = Modifier.fillMaxSize()) {
                    if (twoPageSpread) {
                        val spreadRows = remember(pageOrder) { pageOrder.chunked(2) }
                        LazyColumn(
                            state = pdfVerticalListState,
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("pdf_vertical_scroll_list"),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(scrollSpacing)
                        ) {
                            itemsIndexed(spreadRows, key = { rowIdx, pair -> "spread_${rowIdx}_${pair.first()}" }) { rowIdx, pair ->
                                val leftPos = rowIdx * 2
                                val leftOrig = pair[0]
                                val rightPos = if (pair.size > 1) leftPos + 1 else null
                                val rightOrig = pair.getOrNull(1)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("pdf_two_page_spread_row"),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Box(modifier = Modifier.weight(1f)) {
                                        PdfInteractivePageView(
                                            pagePos = leftPos,
                                            bitmap = renderedPages[leftOrig],
                                            rotationDeg = pageRotations[leftOrig] ?: 0,
                                            zoomScale = zoomScale,
                                            pageColorFilter = activePageColorFilter,
                                            activeTool = activeTool,
                                            editTextMode = subMode == PdfSubMode.EDIT_TEXT,
                                            textBoxes = textBoxesByPage[leftOrig].orEmpty(),
                                            pageTextEdits = textEdits.filter { it.pageIndex == leftPos },
                                            inkColor = inkColor,
                                            pageStrokes = strokes.filter { it.pageIndex == leftPos },
                                            pageOverlays = overlays.filter { it.pageIndex == leftPos },
                                            pageRedactions = redactionBoxes.filter { it.pageIndex == leftPos },
                                            activeRedactDrag = if (leftPos == currentPagePos) activeRedactDrag else null,
                                            overlayBitmaps = overlayImageBitmaps,
                                            activeDragPoints = if (leftPos == currentPagePos) activeDragPoints else emptyList(),
                                            onPageActive = { currentPagePos = leftPos },
                                            onDragPointsChange = { activeDragPoints = it },
                                            onRedactDragChange = { activeRedactDrag = it },
                                            onCommitRedaction = { box ->
                                                redactionBoxes.add(box); undoStack.add(PdfUndoOp.AddRedaction(box)); redoStack.clear()
                                            },
                                            onCommitStroke = { st ->
                                                strokes.add(st); undoStack.add(PdfUndoOp.AddStroke(st)); redoStack.clear()
                                            },
                                            onEraseNear = { nx, ny ->
                                                strokes.removeAll { s ->
                                                    s.pageIndex == leftPos && s.pointsNorm.any { hypot(it.first - nx, it.second - ny) < 0.05f }
                                                }
                                            },
                                            onTapTextBlock = { box ->
                                                currentPagePos = leftPos
                                                val existing = textEdits.lastOrNull { it.pageIndex == leftPos && it.box.id == box.id }
                                                editingBoxTarget = leftPos to box
                                                editingBoxDraft = existing?.newText ?: box.text
                                            },
                                            onTapOverlay = { nx, ny ->
                                                currentPagePos = leftPos
                                                if (activeTool == PdfActiveTool.TEXT_BOX || activeTool == PdfActiveTool.STICKY_NOTE) {
                                                    pendingTextTapNorm = nx to ny; textDialogInput = ""
                                                }
                                            }
                                        )
                                    }
                                    Box(modifier = Modifier.weight(1f)) {
                                        if (rightPos != null && rightOrig != null) {
                                            PdfInteractivePageView(
                                                pagePos = rightPos,
                                                bitmap = renderedPages[rightOrig],
                                                rotationDeg = pageRotations[rightOrig] ?: 0,
                                                zoomScale = zoomScale,
                                                pageColorFilter = activePageColorFilter,
                                                activeTool = activeTool,
                                                editTextMode = subMode == PdfSubMode.EDIT_TEXT,
                                                textBoxes = textBoxesByPage[rightOrig].orEmpty(),
                                                pageTextEdits = textEdits.filter { it.pageIndex == rightPos },
                                                inkColor = inkColor,
                                                pageStrokes = strokes.filter { it.pageIndex == rightPos },
                                                pageOverlays = overlays.filter { it.pageIndex == rightPos },
                                                pageRedactions = redactionBoxes.filter { it.pageIndex == rightPos },
                                                overlayBitmaps = overlayImageBitmaps,
                                                activeDragPoints = if (rightPos == currentPagePos) activeDragPoints else emptyList(),
                                                onPageActive = { currentPagePos = rightPos },
                                                onDragPointsChange = { activeDragPoints = it },
                                                onCommitStroke = { st ->
                                                    strokes.add(st); undoStack.add(PdfUndoOp.AddStroke(st)); redoStack.clear()
                                                },
                                                onEraseNear = { nx, ny ->
                                                    strokes.removeAll { s ->
                                                        s.pageIndex == rightPos && s.pointsNorm.any { hypot(it.first - nx, it.second - ny) < 0.05f }
                                                    }
                                                },
                                                onTapTextBlock = { box ->
                                                    currentPagePos = rightPos
                                                    val existing = textEdits.lastOrNull { it.pageIndex == rightPos && it.box.id == box.id }
                                                    editingBoxTarget = rightPos to box
                                                    editingBoxDraft = existing?.newText ?: box.text
                                                },
                                                onTapOverlay = { nx, ny ->
                                                    currentPagePos = rightPos
                                                    if (activeTool == PdfActiveTool.TEXT_BOX || activeTool == PdfActiveTool.STICKY_NOTE) {
                                                        pendingTextTapNorm = nx to ny; textDialogInput = ""
                                                    }
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        LazyColumn(
                            state = pdfVerticalListState,
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("pdf_vertical_scroll_list"),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(scrollSpacing)
                        ) {
                            itemsIndexed(pageOrder, key = { pos, origIdx -> "page_${pos}_$origIdx" }) { pos, origIdx ->
                                PdfInteractivePageView(
                                    pagePos = pos,
                                    bitmap = renderedPages[origIdx],
                                    rotationDeg = pageRotations[origIdx] ?: 0,
                                    zoomScale = zoomScale,
                                    pageColorFilter = activePageColorFilter,
                                    activeTool = activeTool,
                                    editTextMode = subMode == PdfSubMode.EDIT_TEXT,
                                    textBoxes = textBoxesByPage[origIdx].orEmpty(),
                                    pageTextEdits = textEdits.filter { it.pageIndex == pos },
                                    inkColor = inkColor,
                                    pageStrokes = strokes.filter { it.pageIndex == pos },
                                    pageOverlays = overlays.filter { it.pageIndex == pos },
                                    pageRedactions = redactionBoxes.filter { it.pageIndex == pos },
                                    activeRedactDrag = if (pos == currentPagePos) activeRedactDrag else null,
                                    overlayBitmaps = overlayImageBitmaps,
                                    activeDragPoints = if (pos == currentPagePos) activeDragPoints else emptyList(),
                                    onPageActive = { currentPagePos = pos },
                                    onDragPointsChange = { activeDragPoints = it },
                                    onRedactDragChange = { activeRedactDrag = it },
                                    onCommitRedaction = { box ->
                                        redactionBoxes.add(box)
                                        undoStack.add(PdfUndoOp.AddRedaction(box))
                                        redoStack.clear()
                                    },
                                    onCommitStroke = { st ->
                                        strokes.add(st)
                                        undoStack.add(PdfUndoOp.AddStroke(st))
                                        redoStack.clear()
                                    },
                                    onEraseNear = { nx, ny ->
                                        strokes.removeAll { s ->
                                            s.pageIndex == pos && s.pointsNorm.any { hypot(it.first - nx, it.second - ny) < 0.05f }
                                        }
                                    },
                                    onTapTextBlock = { box ->
                                        currentPagePos = pos
                                        val existing = textEdits.lastOrNull { it.pageIndex == pos && it.box.id == box.id }
                                        editingBoxTarget = pos to box
                                        editingBoxDraft = existing?.newText ?: box.text
                                    },
                                    onTapOverlay = { nx, ny ->
                                        currentPagePos = pos
                                        when (activeTool) {
                                            PdfActiveTool.TEXT_BOX, PdfActiveTool.STICKY_NOTE -> {
                                                pendingTextTapNorm = nx to ny
                                                textDialogInput = ""
                                            }
                                            PdfActiveTool.WHITEOUT -> {
                                                val item = PdfOverlayItem(pos, "WHITEOUT", "", nx, ny, 0.24f, 0.06f, Color.White.toArgb())
                                                overlays.add(item); undoStack.add(PdfUndoOp.AddOverlay(item)); redoStack.clear()
                                            }
                                            PdfActiveTool.HIGHLIGHT_AREA -> {
                                                val item = PdfOverlayItem(pos, "HIGHLIGHT_AREA", "", nx, ny, 0.30f, 0.05f, Color(0xFFFFF176).toArgb())
                                                overlays.add(item); undoStack.add(PdfUndoOp.AddOverlay(item)); redoStack.clear()
                                            }
                                            PdfActiveTool.SHAPE_RECT -> {
                                                val item = PdfOverlayItem(pos, "SHAPE", "", nx, ny, 0.26f, 0.12f, inkColor.toArgb())
                                                overlays.add(item); undoStack.add(PdfUndoOp.AddOverlay(item)); redoStack.clear()
                                            }
                                            else -> Unit
                                        }
                                    }
                                )
                            }
                        }
                    }

                    // Subtle right-edge vertical scroll progress thumb indicator
                    if (pageOrder.size > 1) {
                        val progressFrac = (currentPagePos.toFloat() / (pageOrder.size - 1).coerceAtLeast(1)).coerceIn(0f, 1f)
                        BoxWithConstraints(
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .padding(end = 4.dp, top = 28.dp, bottom = 64.dp)
                                .width(4.dp)
                                .fillMaxSize()
                        ) {
                            val trackH = maxHeight
                            val thumbH = 38.dp
                            val thumbOffset = (trackH - thumbH) * progressFrac
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.18f))
                            )
                            Box(
                                modifier = Modifier
                                    .offset(y = thumbOffset)
                                    .width(4.dp)
                                    .height(thumbH)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary)
                            )
                        }
                    }

                    // Floating scroll-tracked "1 / N" pill (tap page badge to jump; zoom +/-; no prev/next buttons)
                    OneReadPageCounterPill(
                        currentPagePos = currentPagePos,
                        totalPages = pageOrder.size,
                        onTapPageBadge = {
                            jumpToPageDraft = (currentPagePos + 1).toString()
                            showJumpToPageDialog = true
                        },
                        onZoomOut = { zoomScale = (zoomScale - 0.2f).coerceAtLeast(0.8f) },
                        onZoomIn = { zoomScale = (zoomScale + 0.2f).coerceAtMost(2.4f) },
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(start = 14.dp, bottom = 14.dp)
                    )
                }
            }

            if (busyMessage != null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.45f)),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(shape = RoundedCornerShape(16.dp), color = Color.White, shadowElevation = 8.dp) {
                        Row(
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(22.dp), color = MaterialTheme.colorScheme.primary, strokeWidth = 2.5.dp)
                            Text(busyMessage.orEmpty(), fontSize = 14.sp, color = PdfInk)
                        }
                    }
                }
            }
            }
        }
    }

    // Reading Settings Sheet (Brightness, Night, E-Ink, Two-Page Spread, Keep Screen On)
    if (showReadingSettingsSheet && currentUri != null) {
        PdfReadingSettingsSheet(
            brightnessLevel = brightnessLevel,
            autoBrightness = autoBrightness,
            nightMode = nightMode,
            eInkMode = eInkMode,
            twoPageSpread = twoPageSpread,
            pageByPage = !continuousScroll,
            keepScreenOn = pdfKeepScreenOn,
            paperPreset = paperPreset,
            reflowMode = reflowMode,
            isSpeaking = isSpeaking,
            pageCount = pageOrder.size,
            onDismiss = { showReadingSettingsSheet = false },
            onBrightnessChange = {
                autoBrightness = false
                brightnessLevel = it
            },
            onToggleAutoBrightness = {
                autoBrightness = !autoBrightness
            },
            onToggleNightMode = { nightMode = it },
            onToggleEInkMode = { eInkMode = it },
            onToggleTwoPageSpread = { spread ->
                twoPageSpread = spread
                if (spread) continuousScroll = false
            },
            onTogglePageByPage = { pageByPage -> continuousScroll = !pageByPage },
            onToggleKeepScreenOn = { pdfKeepScreenOn = it },
            onSelectPaperPreset = { preset ->
                paperPreset = preset
                nightMode = preset.isDarkPaper
            },
            onToggleReflow = { reflowMode = !reflowMode },
            onToggleReadAloud = {
                if (isSpeaking) stopTts() else speakCurrentPage()
            },
            onOpenManagePages = { showManagePages = true }
        )
    }

    // Overflow More Sheet
    if (showMoreSheet && currentUri != null) {
        PdfMoreOverflowSheet(
            docInfo = docInfo,
            onDismiss = { showMoreSheet = false },
            onSaveAs = { performSaveEdited() },
            onFind = { showFindBar = true },
            onShare = { shareCurrentPdf() },
            onPrint = {
                PdfToolsEngine.printPdfUri(context, currentUri!!, docInfo?.title ?: "OneCraft_Document")
            },
            onManagePages = { showManagePages = true },
            onMergePdf = { mergePdfLauncher.launch(arrayOf("application/pdf")) },
            onRunOcr = { runOcrAction() },
            onExportLongImage = {
                scope.launch {
                    busyMessage = "Exporting long image…"
                    PdfToolsEngine.exportPdfAsImages(context, currentUri!!, (docInfo?.title ?: "PDF").substringBeforeLast('.'), true)
                        .onSuccess { Toast.makeText(context, "Saved long image to Pictures/OneCraft", Toast.LENGTH_SHORT).show() }
                        .onFailure { Toast.makeText(context, "Export failed: ${it.message}", Toast.LENGTH_SHORT).show() }
                    busyMessage = null
                }
            },
            onExportPageImages = {
                scope.launch {
                    busyMessage = "Exporting page images…"
                    PdfToolsEngine.exportPdfAsImages(context, currentUri!!, (docInfo?.title ?: "PDF").substringBeforeLast('.'), false)
                        .onSuccess { Toast.makeText(context, "Exported ${it.size} page images", Toast.LENGTH_SHORT).show() }
                        .onFailure { Toast.makeText(context, "Export failed: ${it.message}", Toast.LENGTH_SHORT).show() }
                    busyMessage = null
                }
            },
            onConvertToWord = { convertCurrentPdf("docx", CraftStudioTool.WORD_CRAFT) },
            onConvertToPpt = { convertCurrentPdf("pptx", CraftStudioTool.DECK_CRAFT) },
            onConvertToExcel = { convertCurrentPdf("xlsx", CraftStudioTool.GRID_CRAFT) },
            onExtractImages = {
                scope.launch {
                    busyMessage = "Extracting embedded images…"
                    PdfToolsEngine.extractEmbeddedImages(context, currentUri!!, (docInfo?.title ?: "PDF").substringBeforeLast('.'))
                        .onSuccess { Toast.makeText(context, "Extracted ${it.size} image(s) to Pictures/OneCraft", Toast.LENGTH_SHORT).show() }
                        .onFailure { Toast.makeText(context, "Extraction failed: ${it.message}", Toast.LENGTH_SHORT).show() }
                    busyMessage = null
                }
            },
            onWatermark = { showWatermarkDialog = true },
            onTogglePageNumbers = {
                addPageNumbers = !addPageNumbers
                Toast.makeText(context, if (addPageNumbers) "Page numbers enabled on Save" else "Page numbers disabled", Toast.LENGTH_SHORT).show()
            },
            onEncrypt = { showEncryptDialog = true },
            onReduceSize = { showCompressLevelDialog = true },
            onShowDocInfo = { showInfoDialog = true },
            onOpenWithOtherApp = {
                runCatching {
                    val intent = Intent(Intent.ACTION_VIEW).apply {
                        setDataAndType(currentUri, "application/pdf")
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    context.startActivity(Intent.createChooser(intent, "Open PDF with"))
                }.onFailure { Toast.makeText(context, "No external PDF viewer available", Toast.LENGTH_SHORT).show() }
            },
            onOpenStirlingToolkit = { showStirlingToolkitSheet = true },
            onRedactPdf = {
                subMode = PdfSubMode.REDACT
                activeTool = PdfActiveTool.REDACT
            },
            onSanitizePdf = { showSanitizeDialog = true },
            onBatesStamp = { showBatesWatermarkDialog = true },
            onQrStamp = { showQrStampDialog = true },
            onCropScale = { showCropScaleDialog = true },
            onOddEvenMerge = { showOddEvenMergeDialog = true },
            onUnlockPdf = { showUnlockPdfDialog = true },
            onSearchableOcrPdf = { runSearchableOcrPdf() },
            onExtractText = { runExtractTextFile() },
            onComparePdfs = { showCompareScreen = true },
            onEditTextMode = {
                subMode = PdfSubMode.EDIT_TEXT
                activeTool = PdfActiveTool.EDIT_TEXT
            },
            onAnnotateMode = {
                subMode = PdfSubMode.ANNOTATE
                activeTool = PdfActiveTool.PEN
            },
            onAcroFormFields = { openAcroFormInspector() },
            onSavedSignatures = {
                savedSignatures = SavedSignatureStore.loadAll(context)
                showSavedSignaturesSheet = true
            },
            onDigitalIdSign = { showDigitalIdDialog = true }
        )
    }

    // In-place Bounding Box Edit Text Dialog
    editingBoxTarget?.let { (targetPagePos, box) ->
        AlertDialog(
            onDismissRequest = { editingBoxTarget = null },
            containerColor = Color.White,
            title = { Text("Edit text block", fontWeight = FontWeight.Bold, color = PdfInk) },
            text = {
                OutlinedTextField(
                    value = editingBoxDraft,
                    onValueChange = { editingBoxDraft = it },
                    label = { Text("Replacement text") },
                    minLines = 2,
                    maxLines = 6,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    onClick = {
                        val edit = PdfTextEditReplacement(
                            pageIndex = targetPagePos,
                            box = box,
                            newText = editingBoxDraft,
                            colorArgb = PdfInk.toArgb()
                        )
                        textEdits.removeAll { it.pageIndex == targetPagePos && it.box.id == box.id }
                        textEdits.add(edit)
                        undoStack.add(PdfUndoOp.AddTextEdit(edit))
                        redoStack.clear()
                        editingBoxTarget = null
                    }
                ) { Text("Apply") }
            },
            dismissButton = {
                TextButton(onClick = { editingBoxTarget = null }) { Text("Cancel", color = PdfMuted) }
            }
        )
    }

    // Signature Pad Dialog (with optional offline reusable save)
    if (showSignatureDialog) {
        PdfSignaturePadDialog(
            onDismiss = { showSignatureDialog = false },
            onSaveReusable = { sigName, sigStrokes ->
                savedSignatures = SavedSignatureStore.saveSignature(context, sigName, sigStrokes)
            },
            onConfirmSignature = { sigStrokes ->
                sigStrokes.forEach { pts ->
                    val mapped = pts.map { (x, y) -> (0.55f + x * 0.35f) to (0.76f + y * 0.14f) }
                    val st = PdfInkStroke(currentPagePos, mapped, Color(0xFF0F172A).toArgb(), 5f, false)
                    strokes.add(st)
                    undoStack.add(PdfUndoOp.AddStroke(st))
                }
                redoStack.clear()
                showSignatureDialog = false
                Toast.makeText(context, "Signature placed on Page ${currentPagePos + 1}", Toast.LENGTH_SHORT).show()
            }
        )
    }

    // Stamp Picker
    if (showStampDialog) {
        PdfStampPickerDialog(
            onDismiss = { showStampDialog = false },
            onSelectStamp = { label, color ->
                val item = PdfOverlayItem(currentPagePos, "STAMP", label, 0.5f, 0.35f, 0.32f, 0.08f, color.toArgb())
                overlays.add(item)
                undoStack.add(PdfUndoOp.AddOverlay(item))
                redoStack.clear()
                showStampDialog = false
            }
        )
    }

    // Tap-to-place Text / Sticky Note Dialog
    pendingTextTapNorm?.let { (nx, ny) ->
        AlertDialog(
            onDismissRequest = { pendingTextTapNorm = null },
            containerColor = Color.White,
            title = { Text(if (activeTool == PdfActiveTool.STICKY_NOTE) "Add Sticky Note" else "Add Text", color = PdfInk, fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = textDialogInput,
                    onValueChange = { textDialogInput = it },
                    placeholder = { Text("Enter text…") },
                    singleLine = false,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    onClick = {
                        val txt = textDialogInput.trim()
                        if (txt.isNotEmpty()) {
                            val kind = if (activeTool == PdfActiveTool.STICKY_NOTE) "STICKY" else "TEXT"
                            val item = PdfOverlayItem(currentPagePos, kind, txt, nx, ny, 0.32f, 0.06f, inkColor.toArgb())
                            overlays.add(item)
                            undoStack.add(PdfUndoOp.AddOverlay(item))
                            redoStack.clear()
                        }
                        pendingTextTapNorm = null
                    }
                ) { Text("Place") }
            },
            dismissButton = { TextButton(onClick = { pendingTextTapNorm = null }) { Text("Cancel", color = PdfMuted) } }
        )
    }

    // Watermark Dialog
    if (showWatermarkDialog) {
        AlertDialog(
            onDismissRequest = { showWatermarkDialog = false },
            containerColor = Color.White,
            title = { Text("PDF Watermark", fontWeight = FontWeight.Bold, color = PdfInk) },
            text = {
                OutlinedTextField(
                    value = watermarkDraft,
                    onValueChange = { watermarkDraft = it },
                    label = { Text("Watermark text") },
                    singleLine = true
                )
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    onClick = {
                        watermarkText = watermarkDraft.trim().ifBlank { null }
                        showWatermarkDialog = false
                        performSaveEdited(suffix = "Watermarked")
                    }
                ) { Text("Apply & Save") }
            },
            dismissButton = { TextButton(onClick = { showWatermarkDialog = false }) { Text("Cancel", color = PdfMuted) } }
        )
    }

    // AES Encrypt Dialog
    if (showEncryptDialog) {
        AlertDialog(
            onDismissRequest = { showEncryptDialog = false },
            containerColor = Color.White,
            title = { Text("Encrypt PDF (AES-128)", fontWeight = FontWeight.Bold, color = PdfInk) },
            text = {
                OutlinedTextField(
                    value = passwordDraft,
                    onValueChange = { passwordDraft = it },
                    label = { Text("Document password") },
                    singleLine = true
                )
            },
            confirmButton = {
                Button(
                    enabled = passwordDraft.length >= 3,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    onClick = {
                        val pwd = passwordDraft
                        passwordDraft = ""
                        showEncryptDialog = false
                        performSaveEdited(password = pwd, suffix = "Protected")
                    }
                ) { Text("Encrypt & Save") }
            },
            dismissButton = { TextButton(onClick = { showEncryptDialog = false }) { Text("Cancel", color = PdfMuted) } }
        )
    }

    // Document Info Dialog
    if (showInfoDialog) {
        val info = docInfo
        AlertDialog(
            onDismissRequest = { showInfoDialog = false },
            containerColor = Color.White,
            title = { Text("Document Information", fontWeight = FontWeight.Bold, color = PdfInk) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Title: ${info?.title ?: "Unknown"}", color = PdfInk)
                    Text("Author: ${info?.author ?: "Local"}", color = PdfInk)
                    Text("Pages: ${info?.pageCount ?: 0}", color = PdfInk)
                    Text("Size: ${(info?.fileSizeBytes ?: 0L) / 1024} KB", color = PdfInk)
                    Text("Encrypted: ${if (info?.isEncrypted == true) "Yes" else "No"}", color = PdfInk)
                    Text("Scanned PDF: ${if (info?.isLikelyScanned == true) "Likely (OCR recommended)" else "Searchable text"}", color = PdfInk)
                }
            },
            confirmButton = {
                Button(
                    onClick = { showInfoDialog = false },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) { Text("OK") }
            }
        )
    }

    // Stirling PDF Offline Toolkit Sheet
    if (showStirlingToolkitSheet && currentUri != null) {
        StirlingPdfToolkitSheet(
            onDismiss = { showStirlingToolkitSheet = false },
            onSelectTool = { tool ->
                when (tool) {
                    StirlingToolOption.DRAW_REDACT -> {
                        subMode = PdfSubMode.REDACT
                        activeTool = PdfActiveTool.REDACT
                    }
                    StirlingToolOption.PATTERN_REDACT -> showPatternRedactDialog = true
                    StirlingToolOption.SANITIZE -> showSanitizeDialog = true
                    StirlingToolOption.PROTECT -> showProtectPdfDialog = true
                    StirlingToolOption.UNLOCK -> showUnlockPdfDialog = true
                    StirlingToolOption.DIGITAL_SIGN -> {
                        storedDigitalIds = PdfSignatureEngine.listDigitalIds(context)
                        showSignDocumentDialog = true
                    }
                    StirlingToolOption.VERIFY_SIGNATURE -> {
                        refreshSignatureInspection()
                        showSigPropertiesDialog = true
                    }
                    StirlingToolOption.TRUST_STORE -> {
                        trustedEntries = PdfSignatureEngine.listTrustedEntries(context)
                        showTrustStoreDialog = true
                    }
                    StirlingToolOption.BATES_WATERMARK -> showBatesWatermarkDialog = true
                    StirlingToolOption.WATERMARK_PRO -> showWatermarkProDialog = true
                    StirlingToolOption.PAGE_NUMBERS -> showPageNumbersDialog = true
                    StirlingToolOption.QR_STAMP -> showQrStampDialog = true
                    StirlingToolOption.ACROFORM -> openAcroFormInspector()
                    StirlingToolOption.FLATTEN -> showFlattenDialog = true
                    StirlingToolOption.SAVED_SIGNATURES -> {
                        savedSignatures = SavedSignatureStore.loadAll(context)
                        showSavedSignaturesSheet = true
                    }
                    StirlingToolOption.SPLIT_ADVANCED -> showAdvancedSplitDialog = true
                    StirlingToolOption.ROTATE_PAGES -> showRotateDialog = true
                    StirlingToolOption.REMOVE_BLANK -> showRemoveBlankDialog = true
                    StirlingToolOption.REVERSE_PAGES -> {
                        scope.launch {
                            busyMessage = "Reversing page order…"
                            val stem = (docInfo?.title ?: "Document").substringBeforeLast('.').replace(Regex("[^A-Za-z0-9._-]"), "_")
                            val outName = "${stem}_Reversed.pdf"
                            StirlingPdfExtendedEngine.reversePdfPages(context, currentUri!!, outName)
                                .onSuccess { u ->
                                    onDocumentSaved(u, outName)
                                    currentUri = u
                                    Toast.makeText(context, "Saved $outName", Toast.LENGTH_LONG).show()
                                }
                                .onFailure { Toast.makeText(context, "Reverse failed: ${it.message}", Toast.LENGTH_SHORT).show() }
                            busyMessage = null
                        }
                    }
                    StirlingToolOption.CROP_SCALE -> showCropScaleDialog = true
                    StirlingToolOption.ODD_EVEN_MERGE -> showOddEvenMergeDialog = true
                    StirlingToolOption.EXTRACT_IMAGES -> {
                        scope.launch {
                            busyMessage = "Extracting embedded images…"
                            val stem = (docInfo?.title ?: "Document").substringBeforeLast('.')
                            PdfToolsEngine.extractEmbeddedImages(context, currentUri!!, stem)
                                .onSuccess { list -> Toast.makeText(context, "Extracted ${list.size} image(s) to Pictures/OneCraft", Toast.LENGTH_LONG).show() }
                                .onFailure { Toast.makeText(context, "Extract failed: ${it.message}", Toast.LENGTH_SHORT).show() }
                            busyMessage = null
                        }
                    }
                    StirlingToolOption.REMOVE_IMAGES -> {
                        scope.launch {
                            busyMessage = "Removing embedded images…"
                            val stem = (docInfo?.title ?: "Document").substringBeforeLast('.').replace(Regex("[^A-Za-z0-9._-]"), "_")
                            val outName = "${stem}_NoImages.pdf"
                            StirlingPdfExtendedEngine.removeAllImages(context, currentUri!!, outName)
                                .onSuccess { (u, cnt) ->
                                    onDocumentSaved(u, outName)
                                    currentUri = u
                                    Toast.makeText(context, "Removed $cnt image(s)", Toast.LENGTH_LONG).show()
                                }
                                .onFailure { Toast.makeText(context, "Remove images failed: ${it.message}", Toast.LENGTH_SHORT).show() }
                            busyMessage = null
                        }
                    }
                    StirlingToolOption.METADATA_INFO -> {
                        scope.launch {
                            busyMessage = "Inspecting PDF metadata…"
                            StirlingPdfExtendedEngine.inspectDetailedInfo(context, currentUri!!)
                                .onSuccess { metadataReport = it }
                                .onFailure { Toast.makeText(context, "Info failed: ${it.message}", Toast.LENGTH_SHORT).show() }
                            busyMessage = null
                        }
                    }
                    StirlingToolOption.BOOKMARKS_TOC -> {
                        scope.launch {
                            loadedBookmarks = StirlingPdfExtendedEngine.readBookmarks(context, currentUri!!).getOrDefault(emptyList())
                            showBookmarksDialog = true
                        }
                    }
                    StirlingToolOption.COMPRESS_LEVEL -> showCompressLevelDialog = true
                    StirlingToolOption.DECOMPRESS -> {
                        scope.launch {
                            busyMessage = "Decompressing PDF streams…"
                            val stem = (docInfo?.title ?: "Document").substringBeforeLast('.').replace(Regex("[^A-Za-z0-9._-]"), "_")
                            val outName = "${stem}_Decompressed.pdf"
                            StirlingPdfExtendedEngine.decompressPdf(context, currentUri!!, outName)
                                .onSuccess { (u, sizes) ->
                                    onDocumentSaved(u, outName)
                                    currentUri = u
                                    Toast.makeText(context, "Decompressed: ${sizes.first / 1024}KB → ${sizes.second / 1024}KB", Toast.LENGTH_LONG).show()
                                }
                                .onFailure { Toast.makeText(context, "Decompress failed: ${it.message}", Toast.LENGTH_SHORT).show() }
                            busyMessage = null
                        }
                    }
                    StirlingToolOption.EXPORT_FORMAT -> showExportFormatDialog = true
                    StirlingToolOption.SEARCHABLE_OCR -> runSearchableOcrPdf()
                    StirlingToolOption.EXTRACT_TEXT -> runExtractTextFile()
                    StirlingToolOption.COMPARE_PDF -> showCompareScreen = true
                }
            }
        )
    }

    // Stirling Auto-Redact Pattern / Regex Dialog
    if (showPatternRedactDialog && currentUri != null) {
        StirlingPatternRedactDialog(
            onDismiss = { showPatternRedactDialog = false },
            onRunPatternRedact = { query, useRegex ->
                showPatternRedactDialog = false
                scope.launch {
                    busyMessage = "Searching matches to redact…"
                    StirlingPdfEngine.findRedactionMatchesByPattern(context, currentUri!!, query, useRegex)
                        .onSuccess { found ->
                            if (found.isEmpty()) {
                                Toast.makeText(context, "No matching text found in PDF", Toast.LENGTH_SHORT).show()
                            } else {
                                busyMessage = "Flattening ${found.size} redaction match(es)…"
                                val base = (docInfo?.title ?: "Document").substringBeforeLast('.').replace(Regex("[^A-Za-z0-9._-]"), "_")
                                val name = "${base}_PatternRedacted_${System.currentTimeMillis() % 10000}.pdf"
                                StirlingPdfEngine.burnRedactionsToPdf(context, currentUri!!, found, name)
                                    .onSuccess { outUri ->
                                        onDocumentSaved(outUri, name)
                                        currentUri = outUri
                                        Toast.makeText(context, "Redacted ${found.size} match(es) into $name", Toast.LENGTH_LONG).show()
                                    }
                                    .onFailure { err ->
                                        Toast.makeText(context, "Burn failed: ${err.message}", Toast.LENGTH_SHORT).show()
                                    }
                            }
                        }
                        .onFailure { err ->
                            Toast.makeText(context, "Pattern scan failed: ${err.message}", Toast.LENGTH_SHORT).show()
                        }
                    busyMessage = null
                }
            }
        )
    }

    // Stirling Sanitize PDF Dialog
    if (showSanitizeDialog && currentUri != null) {
        StirlingSanitizeDialog(
            onDismiss = { showSanitizeDialog = false },
            onSanitize = { meta, js, annots, links ->
                showSanitizeDialog = false
                scope.launch {
                    busyMessage = "Sanitizing PDF offline…"
                    val base = (docInfo?.title ?: "Document").substringBeforeLast('.').replace(Regex("[^A-Za-z0-9._-]"), "_")
                    val name = "${base}_Sanitized_${System.currentTimeMillis() % 10000}.pdf"
                    StirlingPdfEngine.sanitizePdf(context, currentUri!!, name, meta, js, annots, links)
                        .onSuccess { rep ->
                            onDocumentSaved(rep.outputUri, rep.outputName)
                            currentUri = rep.outputUri
                            Toast.makeText(
                                context,
                                "Sanitized: stripped ${rep.removedAnnotationsCount} annot(s), ${rep.removedLinksCount} link(s)",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                        .onFailure { err ->
                            Toast.makeText(context, "Sanitize failed: ${err.message}", Toast.LENGTH_SHORT).show()
                        }
                    busyMessage = null
                }
            }
        )
    }

    // Stirling Bates Numbering & Watermark Dialog
    if (showBatesWatermarkDialog && currentUri != null) {
        StirlingBatesWatermarkDialog(
            onDismiss = { showBatesWatermarkDialog = false },
            onApply = { cfg, wm ->
                showBatesWatermarkDialog = false
                scope.launch {
                    busyMessage = "Applying Bates numbering & watermark…"
                    val base = (docInfo?.title ?: "Document").substringBeforeLast('.').replace(Regex("[^A-Za-z0-9._-]"), "_")
                    val name = "${base}_Bates_${System.currentTimeMillis() % 10000}.pdf"
                    StirlingPdfEngine.applyBatesAndWatermark(context, currentUri!!, cfg, wm, outputName = name)
                        .onSuccess { outUri ->
                            onDocumentSaved(outUri, name)
                            currentUri = outUri
                            Toast.makeText(context, "Saved $name", Toast.LENGTH_LONG).show()
                        }
                        .onFailure { err ->
                            Toast.makeText(context, "Bates stamp failed: ${err.message}", Toast.LENGTH_SHORT).show()
                        }
                    busyMessage = null
                }
            }
        )
    }

    // Stirling Crop & Scale Pages Dialog
    if (showCropScaleDialog && currentUri != null) {
        StirlingCropScaleDialog(
            onDismiss = { showCropScaleDialog = false },
            onApply = { sizePreset, cw, ch, cropFrac ->
                showCropScaleDialog = false
                scope.launch {
                    busyMessage = "Cropping & scaling pages…"
                    val base = (docInfo?.title ?: "Document").substringBeforeLast('.').replace(Regex("[^A-Za-z0-9._-]"), "_")
                    val name = "${base}_Scaled_${System.currentTimeMillis() % 10000}.pdf"
                    StirlingPdfEngine.cropAndScalePdf(context, currentUri!!, sizePreset, cw, ch, cropFrac, name)
                        .onSuccess { outUri ->
                            onDocumentSaved(outUri, name)
                            currentUri = outUri
                            Toast.makeText(context, "Saved $name", Toast.LENGTH_LONG).show()
                        }
                        .onFailure { err ->
                            Toast.makeText(context, "Crop & scale failed: ${err.message}", Toast.LENGTH_SHORT).show()
                        }
                    busyMessage = null
                }
            }
        )
    }

    // Stirling Offline QR Code Stamp Dialog
    if (showQrStampDialog && currentUri != null) {
        StirlingQrStampDialog(
            currentPageNumber = currentPagePos + 1,
            onDismiss = { showQrStampDialog = false },
            onStampQr = { qrContent, caption, allPages ->
                showQrStampDialog = false
                scope.launch {
                    busyMessage = "Embedding offline QR code stamp…"
                    val base = (docInfo?.title ?: "Document").substringBeforeLast('.').replace(Regex("[^A-Za-z0-9._-]"), "_")
                    val name = "${base}_QR_${System.currentTimeMillis() % 10000}.pdf"
                    val targetOrig = if (allPages) null else (pageOrder.getOrNull(currentPagePos) ?: 0)
                    StirlingPdfEngine.stampQrCode(context, currentUri!!, qrContent, targetOrig, caption, name)
                        .onSuccess { outUri ->
                            onDocumentSaved(outUri, name)
                            currentUri = outUri
                            Toast.makeText(context, "Stamped QR code into $name", Toast.LENGTH_LONG).show()
                        }
                        .onFailure { err ->
                            Toast.makeText(context, "QR stamp failed: ${err.message}", Toast.LENGTH_SHORT).show()
                        }
                    busyMessage = null
                }
            }
        )
    }

    // Stirling 4-Level Compress Dialog
    if (showCompressLevelDialog && currentUri != null) {
        StirlingCompressLevelDialog(
            onDismiss = { showCompressLevelDialog = false },
            onCompress = { level ->
                showCompressLevelDialog = false
                scope.launch {
                    busyMessage = "Compressing PDF (${level.label})…"
                    val base = (docInfo?.title ?: "Document").substringBeforeLast('.').replace(Regex("[^A-Za-z0-9._-]"), "_")
                    val name = "${base}_Compressed_${System.currentTimeMillis() % 10000}.pdf"
                    StirlingPdfEngine.compressPdfWithLevel(context, currentUri!!, level, name)
                        .onSuccess { res ->
                            onDocumentSaved(res.outputUri, res.outputName)
                            currentUri = res.outputUri
                            val beforeKb = (res.beforeBytes / 1024L).coerceAtLeast(1L)
                            val afterKb = (res.afterBytes / 1024L).coerceAtLeast(1L)
                            Toast.makeText(context, "Compressed: ${beforeKb}KB → ${afterKb}KB", Toast.LENGTH_LONG).show()
                        }
                        .onFailure { err ->
                            Toast.makeText(context, "Compression failed: ${err.message}", Toast.LENGTH_SHORT).show()
                        }
                    busyMessage = null
                }
            }
        )
    }

    // Stirling Unlock Password PDF Dialog
    if (showUnlockPdfDialog && currentUri != null) {
        StirlingUnlockPdfDialog(
            onDismiss = { showUnlockPdfDialog = false },
            onUnlock = { pwd ->
                showUnlockPdfDialog = false
                scope.launch {
                    busyMessage = "Unlocking PDF…"
                    val base = (docInfo?.title ?: "Document").substringBeforeLast('.').replace(Regex("[^A-Za-z0-9._-]"), "_")
                    val name = "${base}_Unlocked_${System.currentTimeMillis() % 10000}.pdf"
                    StirlingPdfEngine.unlockPasswordPdf(context, currentUri!!, pwd, name)
                        .onSuccess { outUri ->
                            onDocumentSaved(outUri, name)
                            currentUri = outUri
                            Toast.makeText(context, "Saved unlocked copy: $name", Toast.LENGTH_LONG).show()
                        }
                        .onFailure { err ->
                            Toast.makeText(context, "Unlock failed (check password): ${err.message}", Toast.LENGTH_LONG).show()
                        }
                    busyMessage = null
                }
            }
        )
    }

    // Stirling Odd-Even Duplex Merge Dialog
    if (showOddEvenMergeDialog) {
        StirlingOddEvenMergeDialog(
            currentPdfUri = currentUri,
            currentPdfName = docInfo?.title,
            onDismiss = { showOddEvenMergeDialog = false },
            onMerge = { oddUri, evenUri, reverseEven ->
                showOddEvenMergeDialog = false
                scope.launch {
                    busyMessage = "Interleaving Odd & Even PDFs…"
                    val name = "OddEven_Merged_${System.currentTimeMillis() % 10000}.pdf"
                    StirlingPdfEngine.mergeOddEvenPdfs(context, oddUri, evenUri, reverseEven, name)
                        .onSuccess { outUri ->
                            onDocumentSaved(outUri, name)
                            currentUri = outUri
                            Toast.makeText(context, "Interleaved into $name", Toast.LENGTH_LONG).show()
                        }
                        .onFailure { err ->
                            Toast.makeText(context, "Odd-Even merge failed: ${err.message}", Toast.LENGTH_SHORT).show()
                        }
                    busyMessage = null
                }
            }
        )
    }

    // Stirling AcroForm Editor Dialog
    acroFormFields?.let { fields ->
        StirlingAcroFormDialog(
            fields = fields,
            onDismiss = { acroFormFields = null },
            onSaveForm = { vals, checks, flatten ->
                acroFormFields = null
                val uri = currentUri ?: return@StirlingAcroFormDialog
                scope.launch {
                    busyMessage = "Saving PDF form fields…"
                    val base = (docInfo?.title ?: "Document").substringBeforeLast('.').replace(Regex("[^A-Za-z0-9._-]"), "_")
                    val name = "${base}_FilledForm_${System.currentTimeMillis() % 10000}.pdf"
                    StirlingPdfEngine.fillAcroFormFields(context, uri, vals, checks, flatten, name)
                        .onSuccess { outUri ->
                            onDocumentSaved(outUri, name)
                            currentUri = outUri
                            Toast.makeText(context, "Saved filled form: $name", Toast.LENGTH_LONG).show()
                        }
                        .onFailure { err ->
                            Toast.makeText(context, "Form save failed: ${err.message}", Toast.LENGTH_SHORT).show()
                        }
                    busyMessage = null
                }
            }
        )
    }

    // Stirling Saved Reusable Signatures Sheet
    if (showSavedSignaturesSheet) {
        StirlingSavedSignaturesSheet(
            signatures = savedSignatures,
            onDismiss = { showSavedSignaturesSheet = false },
            onPlaceSignature = { rec ->
                rec.strokes.forEach { pts ->
                    val mapped = pts.map { (x, y) -> (0.55f + x * 0.35f) to (0.76f + y * 0.14f) }
                    val st = PdfInkStroke(currentPagePos, mapped, Color(0xFF0F172A).toArgb(), 5f, false)
                    strokes.add(st)
                    undoStack.add(PdfUndoOp.AddStroke(st))
                }
                redoStack.clear()
                subMode = PdfSubMode.FILL_SIGN
                Toast.makeText(context, "Placed '${rec.name}' — tap ✓ to save", Toast.LENGTH_SHORT).show()
            },
            onDeleteSignature = { id ->
                savedSignatures = SavedSignatureStore.deleteSignature(context, id)
            },
            onDrawNewSignature = { showSignatureDialog = true }
        )
    }

    // Real Adobe Acrobat-style Signature Properties Dialog (Yellow ? -> Green ✓ without altering PDF!)
    if (showSigPropertiesDialog) {
        val insp = sigInspection ?: PdfSignatureInspectionResult(PdfSignatureTrustStatus.UNSIGNED, emptyList(), false)
        PdfSignaturePropertiesDialog(
            inspection = insp,
            onDismiss = { showSigPropertiesDialog = false },
            onTrustSigner = { detail ->
                val certBytes = detail.certDerBytes ?: return@PdfSignaturePropertiesDialog
                PdfSignatureEngine.trustCertificateBytes(context, certBytes, source = "USER_TRUSTED")
                    .onSuccess {
                        Toast.makeText(context, "Trusted ${detail.signerCn} locally", Toast.LENGTH_LONG).show()
                        refreshSignatureInspection()
                    }
                    .onFailure { Toast.makeText(context, "Trust error: ${it.message}", Toast.LENGTH_LONG).show() }
            },
            onImportCaCert = { uri ->
                PdfSignatureEngine.importCaCertificateUri(context, uri)
                    .onSuccess { list ->
                        Toast.makeText(context, "Imported ${list.size} CA cert(s) into Trust Store", Toast.LENGTH_LONG).show()
                        refreshSignatureInspection()
                    }
                    .onFailure { Toast.makeText(context, "CA import failed: ${it.message}", Toast.LENGTH_LONG).show() }
            },
            onOpenTrustStore = {
                showSigPropertiesDialog = false
                trustedEntries = PdfSignatureEngine.listTrustedEntries(context)
                showTrustStoreDialog = true
            }
        )
    }

    if (showTrustStoreDialog) {
        PdfTrustStoreDialog(
            entries = trustedEntries,
            onDismiss = { showTrustStoreDialog = false },
            onImportCaCert = { uri ->
                PdfSignatureEngine.importCaCertificateUri(context, uri)
                    .onSuccess { list ->
                        trustedEntries = PdfSignatureEngine.listTrustedEntries(context)
                        refreshSignatureInspection()
                        Toast.makeText(context, "Imported ${list.size} CA cert(s)", Toast.LENGTH_LONG).show()
                    }
                    .onFailure { Toast.makeText(context, "CA import failed: ${it.message}", Toast.LENGTH_LONG).show() }
            },
            onRemoveEntry = { id ->
                PdfSignatureEngine.removeTrustedEntry(context, id)
                trustedEntries = PdfSignatureEngine.listTrustedEntries(context)
                refreshSignatureInspection()
            }
        )
    }

    if (showSignDocumentDialog && currentUri != null) {
        PdfSignDocumentDialog(
            sourceUri = currentUri!!,
            suggestedBaseName = docInfo?.title ?: "Document",
            currentPageIndex = pageOrder.getOrNull(currentPagePos) ?: 0,
            pageCount = pageOrder.size.coerceAtLeast(1),
            digitalIds = storedDigitalIds,
            onDismiss = { showSignDocumentDialog = false },
            onCreateSelfSignedId = { name, org, email, pwd ->
                scope.launch {
                    busyMessage = "Generating 2048-bit Digital ID…"
                    PdfSignatureEngine.createSelfSignedDigitalId(context, name, org, email, pwd)
                        .onSuccess {
                            storedDigitalIds = PdfSignatureEngine.listDigitalIds(context)
                            trustedEntries = PdfSignatureEngine.listTrustedEntries(context)
                            Toast.makeText(context, "Created & trusted Digital ID for ${it.subjectCn}", Toast.LENGTH_LONG).show()
                        }
                        .onFailure { Toast.makeText(context, "ID creation failed: ${it.message}", Toast.LENGTH_LONG).show() }
                    busyMessage = null
                }
            },
            onImportDigitalId = { uri, pwd ->
                scope.launch {
                    busyMessage = "Importing .p12 / .pfx Digital ID…"
                    PdfSignatureEngine.importDigitalIdUri(context, uri, pwd)
                        .onSuccess {
                            storedDigitalIds = PdfSignatureEngine.listDigitalIds(context)
                            trustedEntries = PdfSignatureEngine.listTrustedEntries(context)
                            Toast.makeText(context, "Imported Digital ID for ${it.subjectCn}", Toast.LENGTH_LONG).show()
                        }
                        .onFailure { Toast.makeText(context, "Import failed: ${it.message}", Toast.LENGTH_LONG).show() }
                    busyMessage = null
                }
            },
            onExecuteSign = { request ->
                showSignDocumentDialog = false
                scope.launch {
                    busyMessage = "Signing PDF incrementally (CMS/PKCS#7)…"
                    PdfSignatureEngine.signPdfIncrementally(context, request)
                        .onSuccess { signedUri ->
                            onDocumentSaved(signedUri, request.outputName)
                            currentUri = signedUri
                            Toast.makeText(context, "Signed & saved ${request.outputName}", Toast.LENGTH_LONG).show()
                        }
                        .onFailure { Toast.makeText(context, "Sign failed: ${it.message}", Toast.LENGTH_LONG).show() }
                    busyMessage = null
                }
            }
        )
    }

    // Extended Stirling-PDF Dialogs
    if (showAdvancedSplitDialog && currentUri != null) {
        StirlingAdvancedSplitDialog(
            pageCount = pageOrder.size.coerceAtLeast(1),
            onDismiss = { showAdvancedSplitDialog = false },
            onRunSplit = { mode, spec, parts, grid, maxKb ->
                showAdvancedSplitDialog = false
                scope.launch {
                    busyMessage = "Splitting PDF…"
                    val base = docInfo?.title ?: "Document"
                    StirlingPdfExtendedEngine.splitPdf(context, currentUri!!, base, mode, spec, parts, grid, maxKb)
                        .onSuccess { list ->
                            list.forEach { (u, n) -> onDocumentSaved(u, n) }
                            Toast.makeText(context, "Created ${list.size} split PDF(s) in Downloads/OneCraft", Toast.LENGTH_LONG).show()
                        }
                        .onFailure { Toast.makeText(context, "Split failed: ${it.message}", Toast.LENGTH_LONG).show() }
                    busyMessage = null
                }
            }
        )
    }
    if (showRotateDialog && currentUri != null) {
        StirlingRotateDialog(
            onDismiss = { showRotateDialog = false },
            onRotate = { angle, spec ->
                showRotateDialog = false
                scope.launch {
                    busyMessage = "Rotating pages…"
                    val stem = (docInfo?.title ?: "Document").substringBeforeLast('.').replace(Regex("[^A-Za-z0-9._-]"), "_")
                    val outName = "${stem}_Rotated.pdf"
                    StirlingPdfExtendedEngine.rotatePdf(context, currentUri!!, angle, spec, outName)
                        .onSuccess { u -> onDocumentSaved(u, outName); currentUri = u; Toast.makeText(context, "Saved $outName", Toast.LENGTH_LONG).show() }
                        .onFailure { Toast.makeText(context, "Rotate failed: ${it.message}", Toast.LENGTH_SHORT).show() }
                    busyMessage = null
                }
            },
            onAutoRotate = {
                showRotateDialog = false
                scope.launch {
                    busyMessage = "Analyzing text direction…"
                    val stem = (docInfo?.title ?: "Document").substringBeforeLast('.').replace(Regex("[^A-Za-z0-9._-]"), "_")
                    val outName = "${stem}_AutoRotated.pdf"
                    StirlingPdfExtendedEngine.autoRotatePdfByTextDirection(context, currentUri!!, outName)
                        .onSuccess { (u, cnt) -> onDocumentSaved(u, outName); currentUri = u; Toast.makeText(context, "Auto-rotated $cnt page(s)", Toast.LENGTH_LONG).show() }
                        .onFailure { Toast.makeText(context, "Auto-rotate failed: ${it.message}", Toast.LENGTH_SHORT).show() }
                    busyMessage = null
                }
            }
        )
    }
    if (showPageNumbersDialog && currentUri != null) {
        StirlingPageNumbersDialog(
            onDismiss = { showPageNumbersDialog = false },
            onApply = { opts ->
                showPageNumbersDialog = false
                scope.launch {
                    busyMessage = "Adding page numbers…"
                    val stem = (docInfo?.title ?: "Document").substringBeforeLast('.').replace(Regex("[^A-Za-z0-9._-]"), "_")
                    val outName = "${stem}_Numbered.pdf"
                    StirlingPdfExtendedEngine.addPageNumbers(context, currentUri!!, opts, outName)
                        .onSuccess { u -> onDocumentSaved(u, outName); currentUri = u; Toast.makeText(context, "Saved $outName", Toast.LENGTH_LONG).show() }
                        .onFailure { Toast.makeText(context, "Failed: ${it.message}", Toast.LENGTH_SHORT).show() }
                    busyMessage = null
                }
            }
        )
    }
    if (showRemoveBlankDialog && currentUri != null) {
        StirlingRemoveBlankPagesDialog(
            onDismiss = { showRemoveBlankDialog = false },
            onRun = { thresh ->
                showRemoveBlankDialog = false
                scope.launch {
                    busyMessage = "Scanning for blank pages…"
                    val stem = (docInfo?.title ?: "Document").substringBeforeLast('.').replace(Regex("[^A-Za-z0-9._-]"), "_")
                    val outName = "${stem}_NoBlank.pdf"
                    StirlingPdfExtendedEngine.removeBlankPages(context, currentUri!!, thresh, outName)
                        .onSuccess { (u, cnt) -> onDocumentSaved(u, outName); currentUri = u; Toast.makeText(context, "Removed $cnt blank page(s)", Toast.LENGTH_LONG).show() }
                        .onFailure { Toast.makeText(context, "Failed: ${it.message}", Toast.LENGTH_SHORT).show() }
                    busyMessage = null
                }
            }
        )
    }
    if (showWatermarkProDialog && currentUri != null) {
        StirlingWatermarkDialog(
            onDismiss = { showWatermarkProDialog = false },
            onApply = { opts ->
                showWatermarkProDialog = false
                scope.launch {
                    busyMessage = "Applying watermark…"
                    val stem = (docInfo?.title ?: "Document").substringBeforeLast('.').replace(Regex("[^A-Za-z0-9._-]"), "_")
                    val outName = "${stem}_Watermarked.pdf"
                    StirlingPdfExtendedEngine.applyWatermark(context, currentUri!!, opts, outName)
                        .onSuccess { u -> onDocumentSaved(u, outName); currentUri = u; Toast.makeText(context, "Saved $outName", Toast.LENGTH_LONG).show() }
                        .onFailure { Toast.makeText(context, "Watermark failed: ${it.message}", Toast.LENGTH_SHORT).show() }
                    busyMessage = null
                }
            }
        )
    }
    if (showFlattenDialog && currentUri != null) {
        StirlingFlattenDialog(
            onDismiss = { showFlattenDialog = false },
            onFlatten = { rasterize ->
                showFlattenDialog = false
                scope.launch {
                    busyMessage = "Flattening PDF…"
                    val stem = (docInfo?.title ?: "Document").substringBeforeLast('.').replace(Regex("[^A-Za-z0-9._-]"), "_")
                    val outName = "${stem}_Flattened.pdf"
                    StirlingPdfExtendedEngine.flattenPdf(context, currentUri!!, rasterize, outName)
                        .onSuccess { u -> onDocumentSaved(u, outName); currentUri = u; Toast.makeText(context, "Saved $outName", Toast.LENGTH_LONG).show() }
                        .onFailure { Toast.makeText(context, "Flatten failed: ${it.message}", Toast.LENGTH_SHORT).show() }
                    busyMessage = null
                }
            }
        )
    }
    metadataReport?.let { rep ->
        if (currentUri != null) {
            StirlingMetadataDialog(
                report = rep,
                onDismiss = { metadataReport = null },
                onSaveMetadata = { updated ->
                    metadataReport = null
                    scope.launch {
                        busyMessage = "Saving metadata…"
                        val stem = (docInfo?.title ?: "Document").substringBeforeLast('.').replace(Regex("[^A-Za-z0-9._-]"), "_")
                        val outName = "${stem}_Meta.pdf"
                        StirlingPdfExtendedEngine.updateMetadata(context, currentUri!!, updated, outName)
                            .onSuccess { u -> onDocumentSaved(u, outName); currentUri = u; Toast.makeText(context, "Saved $outName", Toast.LENGTH_LONG).show() }
                            .onFailure { Toast.makeText(context, "Metadata save failed: ${it.message}", Toast.LENGTH_SHORT).show() }
                        busyMessage = null
                    }
                }
            )
        }
    }
    if (showBookmarksDialog && currentUri != null) {
        StirlingBookmarksEditorDialog(
            initialBookmarks = loadedBookmarks,
            pageCount = pageOrder.size.coerceAtLeast(1),
            currentPageIndex = pageOrder.getOrNull(currentPagePos) ?: 0,
            onDismiss = { showBookmarksDialog = false },
            onJumpToPage = { idx ->
                showBookmarksDialog = false
                currentPagePos = idx.coerceIn(0, (pageOrder.size - 1).coerceAtLeast(0))
                scope.launch { runCatching { pdfVerticalListState.scrollToItem(currentPagePos) } }
            },
            onSaveBookmarks = { list ->
                showBookmarksDialog = false
                scope.launch {
                    busyMessage = "Saving bookmarks…"
                    val stem = (docInfo?.title ?: "Document").substringBeforeLast('.').replace(Regex("[^A-Za-z0-9._-]"), "_")
                    val outName = "${stem}_Bookmarks.pdf"
                    StirlingPdfExtendedEngine.saveBookmarks(context, currentUri!!, list, outName)
                        .onSuccess { u -> onDocumentSaved(u, outName); currentUri = u; Toast.makeText(context, "Saved ${list.size} bookmark(s)", Toast.LENGTH_LONG).show() }
                        .onFailure { Toast.makeText(context, "Bookmarks save failed: ${it.message}", Toast.LENGTH_SHORT).show() }
                    busyMessage = null
                }
            }
        )
    }
    if (showProtectPdfDialog && currentUri != null) {
        StirlingProtectPdfDialog(
            onDismiss = { showProtectPdfDialog = false },
            onProtect = { opts ->
                showProtectPdfDialog = false
                scope.launch {
                    busyMessage = "Encrypting with AES-256…"
                    val stem = (docInfo?.title ?: "Document").substringBeforeLast('.').replace(Regex("[^A-Za-z0-9._-]"), "_")
                    val outName = "${stem}_Protected.pdf"
                    StirlingPdfExtendedEngine.protectPdfAes256(context, currentUri!!, opts, outName)
                        .onSuccess { u -> onDocumentSaved(u, outName); currentUri = u; Toast.makeText(context, "Protected & saved $outName", Toast.LENGTH_LONG).show() }
                        .onFailure { Toast.makeText(context, "Protect failed: ${it.message}", Toast.LENGTH_SHORT).show() }
                    busyMessage = null
                }
            }
        )
    }
    if (showExportFormatDialog && currentUri != null) {
        StirlingExportFormatDialog(
            onDismiss = { showExportFormatDialog = false },
            onExport = { fmt ->
                showExportFormatDialog = false
                scope.launch {
                    busyMessage = "Exporting to ${fmt.ext.uppercase()}…"
                    val stem = docInfo?.title ?: "Document"
                    StirlingPdfExtendedEngine.exportPdfToFormat(context, currentUri!!, stem, fmt)
                        .onSuccess { (u, n) -> onDocumentSaved(u, n); Toast.makeText(context, "Exported $n to Downloads/OneCraft", Toast.LENGTH_LONG).show() }
                        .onFailure { Toast.makeText(context, "Export failed: ${it.message}", Toast.LENGTH_SHORT).show() }
                    busyMessage = null
                }
            }
        )
    }

    // Redirect legacy Digital ID button directly to the new Acrobat-style Sign Document dialog
    if (showDigitalIdDialog) {
        LaunchedEffect(Unit) {
            showDigitalIdDialog = false
            if (currentUri != null) {
                storedDigitalIds = PdfSignatureEngine.listDigitalIds(context)
                showSignDocumentDialog = true
            } else {
                trustedEntries = PdfSignatureEngine.listTrustedEntries(context)
                showTrustStoreDialog = true
            }
        }
    }
    if (showJumpToPageDialog && pageOrder.isNotEmpty()) {
        AlertDialog(
            onDismissRequest = { showJumpToPageDialog = false },
            title = { Text("Jump to Page (1–${pageOrder.size})", fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = jumpToPageDraft,
                    onValueChange = { raw -> jumpToPageDraft = raw.filter { it.isDigit() }.take(4) },
                    singleLine = true,
                    label = { Text("Page number") }
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val target = (jumpToPageDraft.toIntOrNull() ?: 1).coerceIn(1, pageOrder.size) - 1
                        currentPagePos = target
                        showJumpToPageDialog = false
                        scope.launch {
                            pdfVerticalListState.animateScrollToItem(if (twoPageSpread) target / 2 else target)
                        }
                    }
                ) { Text("Scroll To", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showJumpToPageDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun OneReadPageCounterPill(
    currentPagePos: Int,
    totalPages: Int,
    onTapPageBadge: () -> Unit,
    onZoomOut: () -> Unit,
    onZoomIn: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = Color(0x991A1A1A),
        modifier = modifier.testTag("pdf_page_counter_pill")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        ) {
            Text(
                text = "${currentPagePos + 1} / ${totalPages.coerceAtLeast(1)}",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onTapPageBadge)
                    .padding(horizontal = 6.dp, vertical = 4.dp)
                    .testTag("pdf_page_badge_jump")
            )
            IconButton(
                onClick = onZoomOut,
                modifier = Modifier.size(28.dp)
            ) {
                Icon(Icons.Rounded.ZoomOut, contentDescription = "Zoom out", tint = Color.White.copy(alpha = 0.88f), modifier = Modifier.size(16.dp))
            }
            IconButton(
                onClick = onZoomIn,
                modifier = Modifier.size(28.dp)
            ) {
                Icon(Icons.Rounded.ZoomIn, contentDescription = "Zoom in", tint = Color.White.copy(alpha = 0.88f), modifier = Modifier.size(16.dp))
            }
        }
    }
}

@Composable
private fun OneReadPdfBottomBarBtn(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    tag: String,
    onClick: () -> Unit
) {
    val tint = if (selected) MaterialTheme.colorScheme.primary else PdfInk
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 4.dp)
            .testTag(tag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(21.dp))
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = tint,
            maxLines = 1
        )
    }
}

@Composable
private fun SubStripToolPill(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (selected) Color(0xFFFDEEEE) else Color(0xFFF5F6F9),
        border = if (selected) BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null,
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(icon, contentDescription = label, tint = if (selected) MaterialTheme.colorScheme.primary else PdfInk, modifier = Modifier.size(16.dp))
            Text(label, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = if (selected) MaterialTheme.colorScheme.primary else PdfInk)
        }
    }
}

@Composable
private fun SubStripTextPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (selected) Color(0xFFFDEEEE) else Color(0xFFF5F6F9),
        border = if (selected) BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null,
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = if (selected) MaterialTheme.colorScheme.primary else PdfInk,
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun PdfInteractivePageView(
    pagePos: Int,
    bitmap: Bitmap?,
    rotationDeg: Int,
    zoomScale: Float,
    pageColorFilter: ColorFilter?,
    activeTool: PdfActiveTool,
    editTextMode: Boolean,
    textBoxes: List<PdfTextBlockBox>,
    pageTextEdits: List<PdfTextEditReplacement>,
    inkColor: Color,
    pageStrokes: List<PdfInkStroke>,
    pageOverlays: List<PdfOverlayItem>,
    pageRedactions: List<PdfRedactionBox> = emptyList(),
    activeRedactDrag: Pair<Pair<Float, Float>, Pair<Float, Float>>? = null,
    overlayBitmaps: Map<String, Bitmap>,
    activeDragPoints: List<Pair<Float, Float>>,
    onPageActive: () -> Unit,
    onDragPointsChange: (List<Pair<Float, Float>>) -> Unit,
    onRedactDragChange: (Pair<Pair<Float, Float>, Pair<Float, Float>>?) -> Unit = {},
    onCommitRedaction: (PdfRedactionBox) -> Unit = {},
    onCommitStroke: (PdfInkStroke) -> Unit,
    onEraseNear: (Float, Float) -> Unit,
    onTapTextBlock: (PdfTextBlockBox) -> Unit,
    onTapOverlay: (Float, Float) -> Unit
) {
    val ratio = if (bitmap != null && bitmap.height > 0) {
        (bitmap.width.toFloat() / bitmap.height.toFloat()).coerceIn(0.55f, 1.6f)
    } else 0.707f

    val isDrawTool = activeTool == PdfActiveTool.PEN || activeTool == PdfActiveTool.HIGHLIGHTER || activeTool == PdfActiveTool.ERASER
    val isRedactTool = activeTool == PdfActiveTool.REDACT
    val isTapTool = activeTool == PdfActiveTool.TEXT_BOX || activeTool == PdfActiveTool.STICKY_NOTE ||
        activeTool == PdfActiveTool.WHITEOUT || activeTool == PdfActiveTool.HIGHLIGHT_AREA || activeTool == PdfActiveTool.SHAPE_RECT

    val dashEffect = remember { PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f) }
    val pdfPrimary = MaterialTheme.colorScheme.primary

    Surface(
        shape = RoundedCornerShape(4.dp),
        shadowElevation = 6.dp,
        color = Color.White,
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(ratio)
            .graphicsLayer {
                scaleX = zoomScale
                scaleY = zoomScale
                rotationZ = rotationDeg.toFloat()
            }
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    when {
                        editTextMode -> Modifier.pointerInput(pagePos, textBoxes) {
                            detectTapGestures { offset ->
                                val nx = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                val ny = (offset.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                                val hit = textBoxes.firstOrNull { box ->
                                    nx in (box.normLeft - 0.015f)..(box.normRight + 0.015f) &&
                                        ny in (box.normTop - 0.015f)..(box.normBottom + 0.015f)
                                }
                                if (hit != null) onTapTextBlock(hit)
                            }
                        }
                        isRedactTool -> Modifier.pointerInput(pagePos) {
                            var dragStart: Pair<Float, Float>? = null
                            var dragEnd: Pair<Float, Float>? = null
                            detectDragGestures(
                                onDragStart = { offset ->
                                    onPageActive()
                                    val p = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f) to
                                        (offset.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                                    dragStart = p
                                    dragEnd = p
                                    onRedactDragChange(p to p)
                                },
                                onDrag = { change, _ ->
                                    val s = dragStart ?: return@detectDragGestures
                                    val p = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f) to
                                        (change.position.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                                    dragEnd = p
                                    onRedactDragChange(s to p)
                                },
                                onDragEnd = {
                                    val s = dragStart
                                    val e = dragEnd
                                    if (s != null && e != null) {
                                        val l = minOf(s.first, e.first)
                                        val r = maxOf(s.first, e.first)
                                        val t = minOf(s.second, e.second)
                                        val b = maxOf(s.second, e.second)
                                        if ((r - l) > 0.02f && (b - t) > 0.012f) {
                                            onCommitRedaction(
                                                PdfRedactionBox(
                                                    id = "rd_${pagePos}_${System.currentTimeMillis()}",
                                                    pageIndex = pagePos,
                                                    normLeft = l,
                                                    normTop = t,
                                                    normRight = r,
                                                    normBottom = b
                                                )
                                            )
                                        }
                                    }
                                    dragStart = null
                                    dragEnd = null
                                    onRedactDragChange(null)
                                }
                            )
                        }
                        isDrawTool -> Modifier.pointerInput(activeTool, inkColor, pagePos) {
                            detectDragGestures(
                                onDragStart = { offset ->
                                    onPageActive()
                                    val nx = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                    val ny = (offset.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                                    if (activeTool == PdfActiveTool.ERASER) {
                                        onEraseNear(nx, ny)
                                    } else {
                                        onDragPointsChange(listOf(nx to ny))
                                    }
                                },
                                onDrag = { change, _ ->
                                    val nx = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                    val ny = (change.position.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                                    if (activeTool == PdfActiveTool.ERASER) {
                                        onEraseNear(nx, ny)
                                    } else {
                                        onDragPointsChange(activeDragPoints + (nx to ny))
                                    }
                                },
                                onDragEnd = {
                                    if (activeTool != PdfActiveTool.ERASER && activeDragPoints.size >= 2) {
                                        val isHl = activeTool == PdfActiveTool.HIGHLIGHTER
                                        val colorInt = if (isHl) Color(0x66FFEB3B).toArgb() else inkColor.toArgb()
                                        onCommitStroke(
                                            PdfInkStroke(
                                                pageIndex = pagePos,
                                                pointsNorm = activeDragPoints,
                                                colorArgb = colorInt,
                                                strokeWidthPx = if (isHl) 24f else 6f,
                                                isHighlighter = isHl
                                            )
                                        )
                                    }
                                    onDragPointsChange(emptyList())
                                }
                            )
                        }
                        isTapTool -> Modifier.pointerInput(activeTool, pagePos) {
                            detectTapGestures { offset ->
                                val nx = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0.05f, 0.95f)
                                val ny = (offset.y / size.height.coerceAtLeast(1)).coerceIn(0.05f, 0.95f)
                                onTapOverlay(nx, ny)
                            }
                        }
                        else -> Modifier
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            val pageW = maxWidth
            val pageH = maxHeight

            if (bitmap != null) {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = "PDF Page ${pagePos + 1}",
                    contentScale = ContentScale.FillBounds,
                    colorFilter = pageColorFilter,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                CircularProgressIndicator(modifier = Modifier.size(28.dp), color = MaterialTheme.colorScheme.primary)
            }

            // Live Ink, Shapes, Redactions & Dashed Bounding-Box Overlays
            Canvas(modifier = Modifier.fillMaxSize()) {
                // Applied whiteout for replaced text edits
                pageTextEdits.forEach { edit ->
                    val b = edit.box
                    drawRect(
                        color = Color.White,
                        topLeft = Offset(b.normLeft * size.width, b.normTop * size.height),
                        size = Size((b.normRight - b.normLeft) * size.width, (b.normBottom - b.normTop) * size.height)
                    )
                }

                // Ink strokes
                pageStrokes.forEach { st ->
                    if (st.pointsNorm.size >= 2) {
                        val path = Path().apply {
                            moveTo(st.pointsNorm.first().first * size.width, st.pointsNorm.first().second * size.height)
                            st.pointsNorm.drop(1).forEach { (x, y) -> lineTo(x * size.width, y * size.height) }
                        }
                        drawPath(
                            path = path,
                            color = Color(st.colorArgb),
                            style = Stroke(width = st.strokeWidthPx, cap = StrokeCap.Round, join = StrokeJoin.Round)
                        )
                    }
                }
                if (activeDragPoints.size >= 2) {
                    val path = Path().apply {
                        moveTo(activeDragPoints.first().first * size.width, activeDragPoints.first().second * size.height)
                        activeDragPoints.drop(1).forEach { (x, y) -> lineTo(x * size.width, y * size.height) }
                    }
                    val isHl = activeTool == PdfActiveTool.HIGHLIGHTER
                    drawPath(
                        path = path,
                        color = if (isHl) Color(0x66FFEB3B) else inkColor,
                        style = Stroke(width = if (isHl) 24f else 6f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                }

                // Rectangular overlays
                pageOverlays.forEach { item ->
                    val cx = item.normX * size.width
                    val cy = item.normY * size.height
                    val w = item.normW * size.width
                    val h = item.normH * size.height
                    when (item.kind) {
                        "WHITEOUT" -> drawRect(Color.White, Offset(cx - w / 2f, cy - h / 2f), Size(w, h))
                        "HIGHLIGHT_AREA" -> drawRect(Color(0x66FFF176), Offset(cx - w / 2f, cy - h / 2f), Size(w, h))
                        "SHAPE" -> drawRect(Color(item.colorArgb), Offset(cx - w / 2f, cy - h / 2f), Size(w, h), style = Stroke(4f))
                    }
                }

                // Pending Stirling Redaction Boxes (solid black with coral dashed preview outline)
                pageRedactions.forEach { rb ->
                    val tl = Offset(rb.normLeft * size.width, rb.normTop * size.height)
                    val sz = Size((rb.normRight - rb.normLeft) * size.width, (rb.normBottom - rb.normTop) * size.height)
                    drawRect(Color.Black, topLeft = tl, size = sz)
                    drawRect(pdfPrimary, topLeft = tl, size = sz, style = Stroke(width = 2.5f, pathEffect = dashEffect))
                }
                activeRedactDrag?.let { (s, e) ->
                    val l = minOf(s.first, e.first) * size.width
                    val t = minOf(s.second, e.second) * size.height
                    val w = (maxOf(s.first, e.first) - minOf(s.first, e.first)) * size.width
                    val h = (maxOf(s.second, e.second) - minOf(s.second, e.second)) * size.height
                    drawRect(Color.Black.copy(alpha = 0.78f), topLeft = Offset(l, t), size = Size(w, h))
                    drawRect(pdfPrimary, topLeft = Offset(l, t), size = Size(w, h), style = Stroke(width = 3f))
                }

                // Dashed gray bounding boxes in Edit Text mode
                if (editTextMode) {
                    textBoxes.forEach { b ->
                        val hasEdit = pageTextEdits.any { it.box.id == b.id }
                        drawRect(
                            color = if (hasEdit) pdfPrimary else Color(0xFF7A8089),
                            topLeft = Offset(b.normLeft * size.width, b.normTop * size.height),
                            size = Size(
                                (b.normRight - b.normLeft).coerceAtLeast(0.03f) * size.width,
                                (b.normBottom - b.normTop).coerceAtLeast(0.02f) * size.height
                            ),
                            style = Stroke(width = if (hasEdit) 3.5f else 2.2f, pathEffect = dashEffect)
                        )
                    }
                }
            }

            // Live Replacement Text Preview
            pageTextEdits.forEach { edit ->
                val b = edit.box
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .offset(x = pageW * b.normLeft, y = pageH * b.normTop)
                        .width((pageW * (b.normRight - b.normLeft)).coerceAtLeast(36.dp))
                        .height((pageH * (b.normBottom - b.normTop)).coerceAtLeast(18.dp))
                        .padding(horizontal = 2.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Text(
                        text = edit.newText,
                        color = Color(edit.colorArgb),
                        fontSize = 11.sp,
                        lineHeight = 13.sp,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Embedded Placed Image Overlays
            pageOverlays.filter { it.kind == "IMAGE" }.forEach { item ->
                val imgBmp = overlayBitmaps[item.text]
                if (imgBmp != null) {
                    val leftDp = (pageW * (item.normX - item.normW / 2f)).coerceAtLeast(4.dp)
                    val topDp = (pageH * (item.normY - item.normH / 2f)).coerceAtLeast(4.dp)
                    Image(
                        bitmap = imgBmp.asImageBitmap(),
                        contentDescription = "Placed PDF image",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .offset(x = leftDp, y = topDp)
                            .width(pageW * item.normW)
                            .height(pageH * item.normH)
                    )
                }
            }

            // Text, Stamp, Symbol, Sticky Note Overlays
            pageOverlays.filter { it.kind in setOf("TEXT", "STAMP", "SYMBOL", "STICKY") }.forEach { item ->
                val bg = when (item.kind) {
                    "STICKY" -> Color(0xFFFFF59D)
                    "STAMP" -> Color(item.colorArgb).copy(alpha = 0.14f)
                    else -> Color.Transparent
                }
                val border = if (item.kind == "STAMP") BorderStroke(1.5.dp, Color(item.colorArgb)) else null
                Surface(
                    color = bg,
                    border = border,
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .offset(
                            x = (pageW * item.normX).coerceIn(8.dp, (pageW - 60.dp).coerceAtLeast(8.dp)),
                            y = (pageH * item.normY).coerceIn(8.dp, (pageH - 32.dp).coerceAtLeast(8.dp))
                        )
                ) {
                    Text(
                        text = item.text,
                        color = if (item.kind == "STICKY") Color(0xFF1E293B) else Color(item.colorArgb),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                    )
                }
            }
        }
    }
}

private suspend fun decodeSampledOverlayBitmap(context: Context, uri: Uri, maxDim: Int): Bitmap? =
    withContext(Dispatchers.IO) {
        runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            var sample = 1
            while (bounds.outWidth / sample > maxDim || bounds.outHeight / sample > maxDim) sample *= 2
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
        }.getOrNull()
    }

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
