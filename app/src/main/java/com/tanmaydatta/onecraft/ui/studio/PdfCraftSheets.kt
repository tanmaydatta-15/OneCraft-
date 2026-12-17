/*
 * OneCraft — PdfCraft Companion Sheets, Overlays & Dialogs (1:1 One Read Style)
 * Copyright (C) 2025-2026 Tanmay Datta
 * Implements 6 paper presets, One Read Reading Settings sheet (Brightness + Auto 'A',
 * Night mode, Page by page, Keep screen on), 4-tab PDF Toolbox sheet, overflow actions,
 * 2-column Manage Pages organizer, Finger Signature Pad, Stamps, and Symbols.
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.tanmaydatta.onecraft.ui.studio

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BorderColor
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.FormatListNumbered
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Highlight
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Merge
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.RotateRight
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.ScreenLockPortrait
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Slideshow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.ViewCarousel
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.ChromeReaderMode
import androidx.compose.material.icons.rounded.Compare
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.MergeType
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.TextSnippet
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tanmaydatta.onecraft.docs.PdfDigitalSignatureReport
import com.tanmaydatta.onecraft.docs.PdfDocumentInfo
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val SheetInk = Color(0xFF111111)
private val SheetMuted = Color(0xFF7A8089)
private val SheetDivider = Color(0xFFECEEF2)

enum class PdfPaperPreset(val label: String, val bgColor: Color, val isDarkPaper: Boolean) {
    WHITE("White", Color(0xFF4A4A4A), false),
    CREAM("Cream", Color(0xFFFFF8E1), false),
    MINT("Mint", Color(0xFFE8F5E9), false),
    SEPIA("Sepia", Color(0xFFF3E5AB), false),
    SLATE("Slate", Color(0xFF1E293B), true),
    NIGHT("Night", Color(0xFF0A0E17), true)
}

enum class PdfActiveTool(val label: String) {
    NONE("Read"),
    EDIT_TEXT("Edit text"),
    PEN("Pen"),
    HIGHLIGHTER("Highlighter"),
    ERASER("Eraser"),
    TEXT_BOX("Add text"),
    STICKY_NOTE("Sticky Note"),
    WHITEOUT("Whiteout"),
    HIGHLIGHT_AREA("Highlight Area"),
    SHAPE_RECT("Rectangle"),
    IMAGE("Add image"),
    REDACT("Redact")
}

enum class PdfToolboxTab(val label: String) {
    TOOLS("Tools"),
    COMMENTS("Comments"),
    FILL_SIGN("Fill & Sign"),
    VIEW("View")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PdfReadingSettingsSheet(
    brightnessLevel: Float,
    autoBrightness: Boolean,
    nightMode: Boolean,
    eInkMode: Boolean = false,
    twoPageSpread: Boolean = false,
    pageByPage: Boolean,
    keepScreenOn: Boolean,
    paperPreset: PdfPaperPreset,
    reflowMode: Boolean,
    isSpeaking: Boolean,
    pageCount: Int,
    onDismiss: () -> Unit,
    onBrightnessChange: (Float) -> Unit,
    onToggleAutoBrightness: () -> Unit,
    onToggleNightMode: (Boolean) -> Unit,
    onToggleEInkMode: (Boolean) -> Unit = {},
    onToggleTwoPageSpread: (Boolean) -> Unit = {},
    onTogglePageByPage: (Boolean) -> Unit,
    onToggleKeepScreenOn: (Boolean) -> Unit,
    onSelectPaperPreset: (PdfPaperPreset) -> Unit,
    onToggleReflow: () -> Unit,
    onToggleReadAloud: () -> Unit,
    onOpenManagePages: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp)
                .navigationBarsPadding()
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Reading settings",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = SheetInk
            )

            // Brightness Slider + Auto 'A' toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(Icons.Rounded.WbSunny, contentDescription = "Brightness", tint = SheetInk, modifier = Modifier.size(20.dp))
                Slider(
                    value = brightnessLevel,
                    onValueChange = onBrightnessChange,
                    valueRange = 0.1f..1.0f,
                    colors = SliderDefaults.colors(
                        thumbColor = MaterialTheme.colorScheme.primary,
                        activeTrackColor = MaterialTheme.colorScheme.primary,
                        inactiveTrackColor = SheetDivider
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("pdf_brightness_slider")
                )
                Surface(
                    shape = CircleShape,
                    color = if (autoBrightness) MaterialTheme.colorScheme.primary else Color.White,
                    border = BorderStroke(1.5.dp, if (autoBrightness) MaterialTheme.colorScheme.primary else SheetMuted),
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onToggleAutoBrightness)
                        .testTag("pdf_auto_brightness_btn")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "A",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (autoBrightness) MaterialTheme.colorScheme.onPrimary else SheetInk
                        )
                    }
                }
            }

            HorizontalDivider(color = SheetDivider)

            // Night mode
            ReadingSettingSwitchRow(
                icon = Icons.Rounded.DarkMode,
                title = "Night mode",
                subtitle = "Invert pages for comfortable night reading",
                checked = nightMode,
                onCheckedChange = onToggleNightMode,
                tag = "pdf_night_mode_switch"
            )

            // E-Ink high-contrast monochrome mode
            ReadingSettingSwitchRow(
                icon = Icons.Rounded.Contrast,
                title = "E-Ink high-contrast mode",
                subtitle = "Crisp monochrome paper contrast for eye comfort",
                checked = eInkMode,
                onCheckedChange = onToggleEInkMode,
                tag = "pdf_eink_mode_switch"
            )

            // Two-Page Spread mode
            ReadingSettingSwitchRow(
                icon = Icons.Rounded.ChromeReaderMode,
                title = "Two-page spread",
                subtitle = "View facing pages side-by-side in book layout",
                checked = twoPageSpread,
                onCheckedChange = onToggleTwoPageSpread,
                tag = "pdf_two_page_spread_switch"
            )

            // Page by page
            ReadingSettingSwitchRow(
                icon = Icons.Rounded.ViewCarousel,
                title = "Page by page",
                subtitle = if (pageByPage) "Single page swipe/button mode" else "Continuous vertical scroll",
                checked = pageByPage,
                onCheckedChange = onTogglePageByPage,
                tag = "pdf_page_by_page_switch"
            )

            // Keep screen on
            ReadingSettingSwitchRow(
                icon = Icons.Rounded.ScreenLockPortrait,
                title = "Keep screen on",
                subtitle = "Prevent screen sleep while reading this PDF",
                checked = keepScreenOn,
                onCheckedChange = onToggleKeepScreenOn,
                tag = "pdf_keep_screen_on_switch"
            )

            HorizontalDivider(color = SheetDivider)

            Text("Background tint", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = SheetMuted)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(PdfPaperPreset.entries) { preset ->
                    FilterChip(
                        selected = paperPreset == preset,
                        onClick = { onSelectPaperPreset(preset) },
                        leadingIcon = {
                            Box(
                                modifier = Modifier
                                    .size(14.dp)
                                    .clip(CircleShape)
                                    .background(preset.bgColor)
                                    .border(1.dp, SheetMuted, CircleShape)
                            )
                        },
                        label = { Text(preset.label, color = SheetInk) }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { onDismiss(); onToggleReflow() },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.MenuBook, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(4.dp))
                    Text(if (reflowMode) "PDF View" else "Reflow", color = SheetInk, maxLines = 1)
                }
                OutlinedButton(
                    onClick = { onDismiss(); onToggleReadAloud() },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        if (isSpeaking) Icons.Rounded.Stop else Icons.Rounded.RecordVoiceOver,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(if (isSpeaking) "Stop TTS" else "Read Aloud", color = SheetInk, maxLines = 1)
                }
            }
            OutlinedButton(
                onClick = { onDismiss(); onOpenManagePages() },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.GridView, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(6.dp))
                Text("Manage Pages ($pageCount)", color = SheetInk)
            }
        }
    }
}

@Composable
private fun ReadingSettingSwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    tag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(icon, contentDescription = null, tint = SheetInk, modifier = Modifier.size(20.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontSize = 15.sp, fontWeight = FontWeight.Medium, color = SheetInk)
            Text(subtitle, fontSize = 12.sp, color = SheetMuted)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                checkedTrackColor = MaterialTheme.colorScheme.primary
            ),
            modifier = Modifier.testTag(tag)
        )
    }
}

private enum class PdfOverflowTab(val label: String) {
    ANNOTATE_SIGN("Annotate"),
    ORGANIZE_EDIT("Organize"),
    CONVERT_OCR("Convert"),
    SECURITY_INFO("Security")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PdfMoreOverflowSheet(
    docInfo: PdfDocumentInfo?,
    onDismiss: () -> Unit,
    onSaveAs: () -> Unit,
    onFind: () -> Unit,
    onShare: () -> Unit,
    onPrint: () -> Unit,
    onManagePages: () -> Unit,
    onMergePdf: () -> Unit,
    onRunOcr: () -> Unit,
    onExportLongImage: () -> Unit,
    onExportPageImages: () -> Unit,
    onConvertToWord: () -> Unit,
    onConvertToPpt: () -> Unit,
    onConvertToExcel: () -> Unit,
    onExtractImages: () -> Unit,
    onWatermark: () -> Unit,
    onTogglePageNumbers: () -> Unit,
    onEncrypt: () -> Unit,
    onReduceSize: () -> Unit,
    onShowDocInfo: () -> Unit,
    onOpenWithOtherApp: () -> Unit,
    onOpenStirlingToolkit: () -> Unit = {},
    onRedactPdf: () -> Unit = {},
    onSanitizePdf: () -> Unit = {},
    onBatesStamp: () -> Unit = {},
    onQrStamp: () -> Unit = {},
    onCropScale: () -> Unit = {},
    onOddEvenMerge: () -> Unit = {},
    onUnlockPdf: () -> Unit = {},
    onSearchableOcrPdf: () -> Unit = {},
    onExtractText: () -> Unit = {},
    onComparePdfs: () -> Unit = {},
    onEditTextMode: () -> Unit = {},
    onAnnotateMode: () -> Unit = {},
    onAcroFormFields: () -> Unit = {},
    onSavedSignatures: () -> Unit = {},
    onDigitalIdSign: () -> Unit = {}
) {
    var selectedTab by remember { mutableStateOf(PdfOverflowTab.ANNOTATE_SIGN) }
    val colorScheme = MaterialTheme.colorScheme

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(bottom = 18.dp)
                .testTag("pdf_4tab_tool_sheet")
        ) {
            Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 4.dp)) {
                Text(
                    text = docInfo?.title ?: "PdfCraft Tools",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${docInfo?.pageCount ?: 0} pages • ${(docInfo?.fileSizeBytes ?: 0L) / 1024} KB • Offline",
                    fontSize = 12.sp,
                    color = colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.height(8.dp))

            PrimaryTabRow(
                selectedTabIndex = selectedTab.ordinal,
                containerColor = colorScheme.surfaceContainerLow
            ) {
                PdfOverflowTab.entries.forEach { tab ->
                    Tab(
                        selected = selectedTab == tab,
                        onClick = { selectedTab = tab },
                        modifier = Modifier.testTag("pdf_tool_tab_${tab.name.lowercase()}"),
                        text = {
                            Text(
                                text = tab.label,
                                maxLines = 1,
                                fontSize = 12.sp,
                                fontWeight = if (selectedTab == tab) FontWeight.Bold else FontWeight.Medium,
                                color = if (selectedTab == tab) colorScheme.primary else colorScheme.onSurfaceVariant
                            )
                        }
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                when (selectedTab) {
                    PdfOverflowTab.ANNOTATE_SIGN -> {
                        PdfSheetActionRow("Edit Text Boxes", Icons.Rounded.BorderColor) { onDismiss(); onEditTextMode() }
                        PdfSheetActionRow("Annotate & Highlight", Icons.Rounded.Draw) { onDismiss(); onAnnotateMode() }
                        PdfSheetActionRow("Fill Interactive Form (AcroForm)", Icons.Rounded.EditNote) { onDismiss(); onAcroFormFields() }
                        PdfSheetActionRow("Reusable Signatures", Icons.Rounded.Verified) { onDismiss(); onSavedSignatures() }
                        PdfSheetActionRow("Sign / Verify Digital ID (.p12 / .pfx)", Icons.Rounded.VerifiedUser) { onDismiss(); onDigitalIdSign() }
                        PdfSheetActionRow("Offline QR Code Stamp", Icons.Rounded.QrCode2) { onDismiss(); onQrStamp() }
                        PdfSheetActionRow("Save Edited Copy", Icons.Rounded.SaveAlt) { onDismiss(); onSaveAs() }
                    }

                    PdfOverflowTab.ORGANIZE_EDIT -> {
                        PdfSheetActionRow("Manage Pages, Split & Reorder", Icons.Rounded.GridView) { onDismiss(); onManagePages() }
                        PdfSheetActionRow("Merge with Another PDF", Icons.Rounded.Merge) { onDismiss(); onMergePdf() }
                        PdfSheetActionRow("Odd-Even Duplex Merge", Icons.Rounded.MergeType) { onDismiss(); onOddEvenMerge() }
                        PdfSheetActionRow("Crop & Scale Pages (A4 / Letter)", Icons.Rounded.Crop) { onDismiss(); onCropScale() }
                        PdfSheetActionRow("Bates Numbering & Watermark", Icons.Rounded.FormatListNumbered) { onDismiss(); onBatesStamp() }
                        PdfSheetActionRow("Quick Watermark", Icons.Rounded.WaterDrop) { onDismiss(); onWatermark() }
                        PdfSheetActionRow("Toggle Page Numbers on Save", Icons.Rounded.FormatListNumbered) { onDismiss(); onTogglePageNumbers() }
                    }

                    PdfOverflowTab.CONVERT_OCR -> {
                        PdfSheetActionRow("Offline OCR (Latin & Devanagari)", Icons.Rounded.AutoAwesome) { onDismiss(); onRunOcr() }
                        PdfSheetActionRow("Make Searchable OCR PDF", Icons.Rounded.DocumentScanner) { onDismiss(); onSearchableOcrPdf() }
                        PdfSheetActionRow("Convert PDF to Word (.docx)", Icons.Rounded.Description) { onDismiss(); onConvertToWord() }
                        PdfSheetActionRow("Convert PDF to PPT (.pptx)", Icons.Rounded.Slideshow) { onDismiss(); onConvertToPpt() }
                        PdfSheetActionRow("Convert PDF to Excel (.xlsx)", Icons.Rounded.GridOn) { onDismiss(); onConvertToExcel() }
                        PdfSheetActionRow("Extract Text to .txt", Icons.Rounded.TextSnippet) { onDismiss(); onExtractText() }
                        PdfSheetActionRow("Export as Long Image", Icons.Rounded.Image) { onDismiss(); onExportLongImage() }
                        PdfSheetActionRow("Export Page Images", Icons.Rounded.ContentCopy) { onDismiss(); onExportPageImages() }
                        PdfSheetActionRow("Extract Embedded Images", Icons.Rounded.Image) { onDismiss(); onExtractImages() }
                        PdfSheetActionRow("Compare Two PDFs (Visual + Text)", Icons.Rounded.Compare) { onDismiss(); onComparePdfs() }
                    }

                    PdfOverflowTab.SECURITY_INFO -> {
                        PdfSheetActionRow("Redact & Flatten PDF", Icons.Rounded.Block) { onDismiss(); onRedactPdf() }
                        PdfSheetActionRow("Sanitize PDF (Strip Metadata / JS)", Icons.Rounded.Shield) { onDismiss(); onSanitizePdf() }
                        PdfSheetActionRow("Encrypt with Password (AES-128)", Icons.Rounded.Lock) { onDismiss(); onEncrypt() }
                        PdfSheetActionRow("Unlock Password PDF", Icons.Rounded.LockOpen) { onDismiss(); onUnlockPdf() }
                        PdfSheetActionRow("Compress / Reduce File Size", Icons.Rounded.Compress) { onDismiss(); onReduceSize() }
                        PdfSheetActionRow("Stirling PDF Full Offline Toolkit", Icons.Rounded.AutoFixHigh) { onDismiss(); onOpenStirlingToolkit() }
                        HorizontalDivider(color = colorScheme.outlineVariant, modifier = Modifier.padding(vertical = 4.dp))
                        PdfSheetActionRow("Find in PDF", Icons.Rounded.Search) { onDismiss(); onFind() }
                        PdfSheetActionRow("Document Properties & Info", Icons.Rounded.Info) { onDismiss(); onShowDocInfo() }
                        PdfSheetActionRow("Share PDF", Icons.Rounded.Share) { onDismiss(); onShare() }
                        PdfSheetActionRow("Print Document", Icons.Rounded.Print) { onDismiss(); onPrint() }
                        PdfSheetActionRow("Open With Other App", Icons.Rounded.OpenInNew) { onDismiss(); onOpenWithOtherApp() }
                    }
                }
            }
        }
    }
}

@Composable
private fun PdfSheetActionRow(label: String, icon: ImageVector, onClick: () -> Unit) {
    val colorScheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp), tint = colorScheme.primary)
        Text(
            text = label,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            color = colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PdfToolboxBottomSheet(
    initialTab: PdfToolboxTab,
    activeTool: PdfActiveTool,
    paperPreset: PdfPaperPreset,
    nightMode: Boolean,
    continuousScroll: Boolean,
    currentPage: Int,
    pageCount: Int,
    isSpeaking: Boolean,
    onDismiss: () -> Unit,
    onSelectTool: (PdfActiveTool) -> Unit,
    onSelectPaper: (PdfPaperPreset) -> Unit,
    onToggleNightMode: (Boolean) -> Unit,
    onToggleContinuous: (Boolean) -> Unit,
    onJumpToPage: (Int) -> Unit,
    onToggleReadAloud: () -> Unit,
    onOpenManagePages: () -> Unit,
    onOpenSignaturePad: () -> Unit,
    onOpenStampPicker: () -> Unit,
    onOpenSymbolPicker: () -> Unit,
    onOpenMergePdf: () -> Unit,
    onRunOcr: () -> Unit,
    onConvertToWord: () -> Unit,
    onConvertToPpt: () -> Unit,
    onConvertToExcel: () -> Unit,
    onAddWatermark: () -> Unit,
    onAddPageNumbers: () -> Unit,
    onEncryptPdf: () -> Unit
) {
    var selectedTab by remember(initialTab) { mutableStateOf(initialTab) }
    val tabs = PdfToolboxTab.entries

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = Color.White) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(bottom = 16.dp)
        ) {
            PrimaryTabRow(selectedTabIndex = selectedTab.ordinal, containerColor = Color.White) {
                tabs.forEach { tab ->
                    Tab(
                        selected = selectedTab == tab,
                        onClick = { selectedTab = tab },
                        text = { Text(tab.label, maxLines = 1, color = if (selectedTab == tab) MaterialTheme.colorScheme.primary else SheetMuted) }
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (selectedTab) {
                    PdfToolboxTab.TOOLS -> {
                        Text("Document Conversion & OCR", fontWeight = FontWeight.Bold, color = SheetInk)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ToolboxTile("Offline OCR", Icons.Rounded.AutoAwesome, Modifier.weight(1f)) { onDismiss(); onRunOcr() }
                            ToolboxTile("PDF to Word", Icons.Rounded.Description, Modifier.weight(1f)) { onDismiss(); onConvertToWord() }
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ToolboxTile("PDF to PPT", Icons.Rounded.Slideshow, Modifier.weight(1f)) { onDismiss(); onConvertToPpt() }
                            ToolboxTile("PDF to Excel", Icons.Rounded.GridOn, Modifier.weight(1f)) { onDismiss(); onConvertToExcel() }
                        }
                        Text("Pages & Security", fontWeight = FontWeight.Bold, color = SheetInk)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ToolboxTile("Manage Pages", Icons.Rounded.GridOn, Modifier.weight(1f)) { onDismiss(); onOpenManagePages() }
                            ToolboxTile("Merge PDFs", Icons.Rounded.Merge, Modifier.weight(1f)) { onDismiss(); onOpenMergePdf() }
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ToolboxTile("Watermark", Icons.Rounded.WaterDrop, Modifier.weight(1f)) { onDismiss(); onAddWatermark() }
                            ToolboxTile("Page Numbers", Icons.Rounded.FormatListNumbered, Modifier.weight(1f)) { onDismiss(); onAddPageNumbers() }
                            ToolboxTile("Encrypt PDF", Icons.Rounded.Lock, Modifier.weight(1f)) { onDismiss(); onEncryptPdf() }
                        }
                    }

                    PdfToolboxTab.COMMENTS -> {
                        Text("Annotate & Markup", fontWeight = FontWeight.Bold, color = SheetInk)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ToolboxTile("Pen", Icons.Rounded.Draw, Modifier.weight(1f), active = activeTool == PdfActiveTool.PEN) {
                                onSelectTool(PdfActiveTool.PEN); onDismiss()
                            }
                            ToolboxTile("Highlighter", Icons.Rounded.Highlight, Modifier.weight(1f), active = activeTool == PdfActiveTool.HIGHLIGHTER) {
                                onSelectTool(PdfActiveTool.HIGHLIGHTER); onDismiss()
                            }
                            ToolboxTile("Eraser", Icons.Rounded.DeleteOutline, Modifier.weight(1f), active = activeTool == PdfActiveTool.ERASER) {
                                onSelectTool(PdfActiveTool.ERASER); onDismiss()
                            }
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ToolboxTile("Sticky Note", Icons.Rounded.EditNote, Modifier.weight(1f), active = activeTool == PdfActiveTool.STICKY_NOTE) {
                                onSelectTool(PdfActiveTool.STICKY_NOTE); onDismiss()
                            }
                            ToolboxTile("Highlight Box", Icons.Rounded.Highlight, Modifier.weight(1f), active = activeTool == PdfActiveTool.HIGHLIGHT_AREA) {
                                onSelectTool(PdfActiveTool.HIGHLIGHT_AREA); onDismiss()
                            }
                            ToolboxTile("Rectangle", Icons.Rounded.BorderColor, Modifier.weight(1f), active = activeTool == PdfActiveTool.SHAPE_RECT) {
                                onSelectTool(PdfActiveTool.SHAPE_RECT); onDismiss()
                            }
                        }
                    }

                    PdfToolboxTab.FILL_SIGN -> {
                        Text("Fill & Sign Forms", fontWeight = FontWeight.Bold, color = SheetInk)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ToolboxTile("Signature Pad", Icons.Rounded.Draw, Modifier.weight(1f)) { onDismiss(); onOpenSignaturePad() }
                            ToolboxTile("Add Text", Icons.Rounded.TextFields, Modifier.weight(1f), active = activeTool == PdfActiveTool.TEXT_BOX) {
                                onSelectTool(PdfActiveTool.TEXT_BOX); onDismiss()
                            }
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ToolboxTile("Stamps", Icons.Rounded.Verified, Modifier.weight(1f)) { onDismiss(); onOpenStampPicker() }
                            ToolboxTile("Symbols & Date", Icons.Rounded.CheckCircle, Modifier.weight(1f)) { onDismiss(); onOpenSymbolPicker() }
                            ToolboxTile("Whiteout", Icons.Rounded.DeleteOutline, Modifier.weight(1f), active = activeTool == PdfActiveTool.WHITEOUT) {
                                onSelectTool(PdfActiveTool.WHITEOUT); onDismiss()
                            }
                        }
                    }

                    PdfToolboxTab.VIEW -> {
                        Text("Paper Theme", fontWeight = FontWeight.Bold, color = SheetInk)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(PdfPaperPreset.entries) { preset ->
                                FilterChip(
                                    selected = paperPreset == preset,
                                    onClick = { onSelectPaper(preset) },
                                    leadingIcon = {
                                        Box(
                                            modifier = Modifier
                                                .size(14.dp)
                                                .clip(CircleShape)
                                                .background(preset.bgColor)
                                                .border(1.dp, SheetMuted, CircleShape)
                                        )
                                    },
                                    label = { Text(preset.label) }
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Night Invert Mode", color = SheetInk)
                            Switch(checked = nightMode, onCheckedChange = onToggleNightMode)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Continuous Vertical Scroll", color = SheetInk)
                            Switch(checked = continuousScroll, onCheckedChange = onToggleContinuous)
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Read Aloud (Offline TTS)", color = SheetInk)
                            Button(
                                onClick = { onToggleReadAloud(); onDismiss() },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                )
                            ) {
                                Icon(if (isSpeaking) Icons.Rounded.Stop else Icons.Rounded.RecordVoiceOver, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text(if (isSpeaking) "Stop" else "Read Page")
                            }
                        }

                        if (pageCount > 1) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Jump to Page (${currentPage + 1}/$pageCount)", color = SheetInk)
                                Row {
                                    IconButton(enabled = currentPage > 0, onClick = { onJumpToPage(currentPage - 1) }) {
                                        Icon(Icons.Rounded.ChevronLeft, contentDescription = "Previous page")
                                    }
                                    IconButton(enabled = currentPage < pageCount - 1, onClick = { onJumpToPage(currentPage + 1) }) {
                                        Icon(Icons.Rounded.ChevronRight, contentDescription = "Next page")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ToolboxTile(
    label: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    active: Boolean = false,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (active) Color(0xFFFDEEEE) else Color(0xFFF5F6F9),
        border = if (active) BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary) else null,
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable { onClick() }
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(22.dp), tint = MaterialTheme.colorScheme.primary)
            Text(label, fontSize = 11.sp, color = SheetInk, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
fun PdfManagePagesOverlay(
    pageOrder: List<Int>,
    pageRotations: Map<Int, Int>,
    thumbnails: Map<Int, Bitmap>,
    onClose: () -> Unit,
    onMovePage: (Int, Int) -> Unit,
    onRotateSelected: (Set<Int>) -> Unit,
    onDeleteSelected: (Set<Int>) -> Unit,
    onExtractSelected: (List<Int>) -> Unit,
    onAddBlankPage: () -> Unit,
    onAddRuledPage: () -> Unit,
    onMergeAnotherPdf: () -> Unit,
    onSaveOrganizedPdf: () -> Unit,
    onDuplicateSelected: (Set<Int>) -> Unit = {},
    onOddEvenMerge: () -> Unit = {},
    onCropScale: () -> Unit = {}
) {
    var selectedPositions by remember { mutableStateOf(setOf<Int>()) }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("pdf_manage_pages_overlay"),
        containerColor = Color.White,
        topBar = {
            Column(modifier = Modifier.fillMaxWidth().background(Color.White)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onClose) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close Manage Pages", tint = SheetInk)
                    }
                    Text(
                        "Manage Pages (${pageOrder.size})",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = SheetInk,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = onSaveOrganizedPdf,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    ) {
                        Text("Save", fontWeight = FontWeight.Bold)
                    }
                }
                LazyRow(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    item {
                        FilterChip(
                            selected = selectedPositions.isNotEmpty() && selectedPositions == pageOrder.indices.filter { it % 2 == 0 }.toSet(),
                            onClick = { selectedPositions = pageOrder.indices.filter { it % 2 == 0 }.toSet() },
                            label = { Text("Select Odd", fontSize = 11.sp) }
                        )
                    }
                    item {
                        FilterChip(
                            selected = selectedPositions.isNotEmpty() && selectedPositions == pageOrder.indices.filter { it % 2 == 1 }.toSet(),
                            onClick = { selectedPositions = pageOrder.indices.filter { it % 2 == 1 }.toSet() },
                            label = { Text("Select Even", fontSize = 11.sp) }
                        )
                    }
                    if (selectedPositions.isNotEmpty()) {
                        item {
                            FilterChip(
                                selected = false,
                                onClick = { selectedPositions = emptySet() },
                                label = { Text("Clear (${selectedPositions.size})", fontSize = 11.sp) }
                            )
                        }
                    }
                }
            }
        },
        bottomBar = {
            Surface(color = Color.White, tonalElevation = 6.dp) {
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (selectedPositions.size == 1) {
                        val pos = selectedPositions.first()
                        item {
                            OutlinedButton(
                                enabled = pos > 0,
                                onClick = {
                                    onMovePage(pos, pos - 1)
                                    selectedPositions = setOf(pos - 1)
                                }
                            ) { Text("Move Left") }
                        }
                        item {
                            OutlinedButton(
                                enabled = pos < pageOrder.lastIndex,
                                onClick = {
                                    onMovePage(pos, pos + 1)
                                    selectedPositions = setOf(pos + 1)
                                }
                            ) { Text("Move Right") }
                        }
                    }
                    if (selectedPositions.isNotEmpty()) {
                        item {
                            OutlinedButton(onClick = {
                                val origSet = selectedPositions.mapNotNull { pageOrder.getOrNull(it) }.toSet()
                                onRotateSelected(origSet)
                            }) {
                                Icon(Icons.Rounded.RotateRight, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Rotate")
                            }
                        }
                        item {
                            OutlinedButton(onClick = {
                                onDuplicateSelected(selectedPositions)
                                selectedPositions = emptySet()
                            }) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Duplicate")
                            }
                        }
                        item {
                            OutlinedButton(onClick = {
                                val origList = selectedPositions.sorted().mapNotNull { pageOrder.getOrNull(it) }
                                onExtractSelected(origList)
                            }) { Text("Extract / Split") }
                        }
                        item {
                            OutlinedButton(
                                enabled = pageOrder.size - selectedPositions.size >= 1,
                                onClick = {
                                    onDeleteSelected(selectedPositions)
                                    selectedPositions = emptySet()
                                }
                            ) { Text("Delete") }
                        }
                    }
                    item {
                        OutlinedButton(onClick = onOddEvenMerge) { Text("Odd-Even Merge") }
                    }
                    item {
                        OutlinedButton(onClick = onCropScale) { Text("Crop & Scale") }
                    }
                    item {
                        OutlinedButton(onClick = onAddBlankPage) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Blank Page")
                        }
                    }
                    item {
                        OutlinedButton(onClick = onAddRuledPage) { Text("+ Ruled Page") }
                    }
                    item {
                        OutlinedButton(onClick = onMergeAnotherPdf) { Text("Merge PDF") }
                    }
                }
            }
        }
    ) { innerPadding ->
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFFF5F6F9))
                .padding(innerPadding),
            contentPadding = PaddingValues(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            itemsIndexed(pageOrder) { pos, origIdx ->
                val isSelected = pos in selectedPositions
                val rot = pageRotations[origIdx] ?: 0
                val bmp = thumbnails[origIdx]
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White,
                    border = BorderStroke(
                        width = if (isSelected) 2.dp else 0.75.dp,
                        color = if (isSelected) MaterialTheme.colorScheme.primary else SheetDivider
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            selectedPositions = if (isSelected) selectedPositions - pos else selectedPositions + pos
                        }
                ) {
                    Column(
                        modifier = Modifier.padding(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(0.75f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color.White),
                            contentAlignment = Alignment.Center
                        ) {
                            if (bmp != null) {
                                Image(
                                    bitmap = bmp.asImageBitmap(),
                                    contentDescription = "Page ${pos + 1}",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .graphicsLayer { rotationZ = rot.toFloat() }
                                )
                            } else {
                                Text("Page ${origIdx + 1}", color = Color.DarkGray)
                            }
                        }
                        Text(
                            "Page ${pos + 1}" + if (rot != 0) " (${rot}°)" else "",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = SheetInk
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun PdfSignaturePadDialog(
    onDismiss: () -> Unit,
    onConfirmSignature: (List<List<Pair<Float, Float>>>) -> Unit,
    onSaveReusable: ((name: String, strokes: List<List<Pair<Float, Float>>>) -> Unit)? = null
) {
    val strokes = remember { mutableStateListOf<List<Pair<Float, Float>>>() }
    var currentStroke by remember { mutableStateOf<List<Pair<Float, Float>>>(emptyList()) }
    var saveForReuse by remember { mutableStateOf(true) }
    var signatureName by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        title = { Text("Draw Signature", fontWeight = FontWeight.Bold, color = SheetInk) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Sign inside the box below:", fontSize = 12.sp, color = SheetMuted)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.White)
                        .border(1.dp, SheetDivider, RoundedCornerShape(12.dp))
                        .pointerInput(Unit) {
                            detectDragGestures(
                                onDragStart = { offset ->
                                    val nx = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                    val ny = (offset.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                                    currentStroke = listOf(nx to ny)
                                },
                                onDrag = { change, _ ->
                                    val nx = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                    val ny = (change.position.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                                    currentStroke = currentStroke + (nx to ny)
                                },
                                onDragEnd = {
                                    if (currentStroke.size >= 2) strokes.add(currentStroke)
                                    currentStroke = emptyList()
                                }
                            )
                        }
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        (strokes + listOf(currentStroke)).forEach { pts ->
                            if (pts.size >= 2) {
                                val p = Path().apply {
                                    moveTo(pts.first().first * size.width, pts.first().second * size.height)
                                    pts.drop(1).forEach { (x, y) -> lineTo(x * size.width, y * size.height) }
                                }
                                drawPath(p, Color(0xFF0F172A), style = Stroke(5f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                            }
                        }
                    }
                }
                if (onSaveReusable != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { saveForReuse = !saveForReuse },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(checked = saveForReuse, onCheckedChange = { saveForReuse = it })
                        Text("Save offline for 1-tap reuse", fontSize = 12.sp, color = SheetInk)
                    }
                    if (saveForReuse) {
                        OutlinedTextField(
                            value = signatureName,
                            onValueChange = { signatureName = it.take(28) },
                            label = { Text("Signature label (optional)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
                TextButton(onClick = { strokes.clear(); currentStroke = emptyList() }) {
                    Text("Clear Signature", color = MaterialTheme.colorScheme.primary)
                }
            }
        },
        confirmButton = {
            Button(
                enabled = strokes.isNotEmpty(),
                onClick = {
                    val result = strokes.toList()
                    if (saveForReuse) onSaveReusable?.invoke(signatureName, result)
                    onConfirmSignature(result)
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) { Text("Sign") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = SheetMuted) }
        }
    )
}

@Composable
fun PdfStampPickerDialog(
    onDismiss: () -> Unit,
    onSelectStamp: (String, Color) -> Unit
) {
    val stamps = listOf(
        "APPROVED" to Color(0xFF16A34A),
        "COMPLETED" to Color(0xFF2563EB),
        "DRAFT" to Color(0xFFD97706),
        "FINAL" to Color(0xFF7C3AED),
        "NOT APPROVED" to Color(0xFFDC2626),
        "VOID" to Color(0xFF64748B),
        "CONFIDENTIAL" to Color(0xFFB91C1C),
        "VERIFIED ✓" to Color(0xFF059669)
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        title = { Text("Insert Stamp", fontWeight = FontWeight.Bold, color = SheetInk) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                stamps.chunked(2).forEach { row ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        row.forEach { (label, color) ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = color.copy(alpha = 0.12f),
                                border = BorderStroke(1.2.dp, color),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { onSelectStamp(label, color) }
                            ) {
                                Text(
                                    label,
                                    color = color,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp)
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("Close", color = SheetMuted) } }
    )
}

@Composable
fun PdfSymbolPickerDialog(
    onDismiss: () -> Unit,
    onSelectSymbol: (String) -> Unit
) {
    val today = remember { SimpleDateFormat("dd MMM yyyy", Locale.US).format(Date()) }
    val symbols = listOf(
        "Date: $today",
        "✓",
        "✕",
        "•",
        "☐",
        "—"
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        title = { Text("Insert Symbol / Date", fontWeight = FontWeight.Bold, color = SheetInk) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                symbols.forEach { sym ->
                    OutlinedButton(
                        onClick = { onSelectSymbol(sym) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(sym, fontWeight = FontWeight.SemiBold, color = SheetInk)
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("Close", color = SheetMuted) } }
    )
}

@Composable
fun PdfDigitalIdSignDialog(
    lastReport: PdfDigitalSignatureReport?,
    onDismiss: () -> Unit,
    onRunCertificateAction: (certUri: Uri, password: String, applyStampToPdf: Boolean) -> Unit
) {
    var selectedCertUri by remember { mutableStateOf<Uri?>(null) }
    var certPassword by remember { mutableStateOf("") }
    val certPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) selectedCertUri = uri
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text("Digital ID (.p12 / .pfx)", fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Verify a local X.509 PKCS#12 certificate or stamp a digital signature block onto this PDF 100% offline.",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedButton(
                    onClick = { certPicker.launch(arrayOf("application/x-pkcs12", "application/octet-stream", "*/*")) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pdf_pick_p12_cert_btn")
                ) {
                    Icon(Icons.Rounded.Key, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = selectedCertUri?.lastPathSegment?.substringAfterLast('/') ?: "Select .p12 or .pfx Certificate",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                OutlinedTextField(
                    value = certPassword,
                    onValueChange = { certPassword = it },
                    label = { Text("Certificate passphrase") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pdf_p12_password_input")
                )
                if (lastReport != null) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = if (lastReport.isCurrentlyValid) "Certificate Verified ✓" else "Certificate Expired / Not Yet Valid",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = if (lastReport.isCurrentlyValid) Color(0xFF15803D) else MaterialTheme.colorScheme.error
                            )
                            Text("Subject: ${lastReport.subjectName}", fontSize = 11.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Text("Issuer: ${lastReport.issuerName}", fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("Valid: ${lastReport.validFrom} → ${lastReport.validUntil}", fontSize = 11.sp)
                            Text("SHA-256: ${lastReport.sha256Fingerprint.take(35)}…", fontSize = 10.sp)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    enabled = selectedCertUri != null,
                    onClick = {
                        selectedCertUri?.let { onRunCertificateAction(it, certPassword, false) }
                    },
                    modifier = Modifier.testTag("pdf_p12_verify_only_btn")
                ) { Text("Verify") }
                Button(
                    enabled = selectedCertUri != null,
                    onClick = {
                        selectedCertUri?.let { onRunCertificateAction(it, certPassword, true) }
                    },
                    modifier = Modifier.testTag("pdf_p12_sign_stamp_btn")
                ) { Text("Sign PDF") }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}
