/*
 * OneCraft — Stirling PDF Offline Toolkit Sheets & Dialogs
 * Copyright (C) 2025-2026 Tanmay Datta
 * Offline UI sheets for Stirling-PDF operations (Redact, Sanitize, Bates Numbering,
 * QR Code Stamp, Crop & Scale, Odd-Even Merge, Multi-Level Compression, Unlock PDF,
 * AcroForm Filling, and Reusable Saved Signatures).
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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Compare
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.FindReplace
import androidx.compose.material.icons.rounded.FormatListNumbered
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.MergeType
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.TextSnippet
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
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tanmaydatta.onecraft.docs.BatesCorner
import com.tanmaydatta.onecraft.docs.BatesStampConfig
import com.tanmaydatta.onecraft.docs.OfflineQrMatrixEncoder
import com.tanmaydatta.onecraft.docs.PdfAcroFormFieldUi
import com.tanmaydatta.onecraft.docs.PdfCompressionLevel
import com.tanmaydatta.onecraft.docs.PdfStandardPageSize
import com.tanmaydatta.onecraft.docs.SavedSignatureRecord

private val StirlingInk = Color(0xFF14161A)
private val StirlingMuted = Color(0xFF6B7280)
private val StirlingCardBg = Color(0xFFF5F6F8)

enum class StirlingToolOption(
    val title: String,
    val subtitle: String,
    val category: String,
    val icon: ImageVector,
    val tint: Color
) {
    DRAW_REDACT("Draw Redact Boxes", "Black-out & permanently flatten areas", "Privacy & Security", Icons.Rounded.Block, Color(0xFF111827)),
    PATTERN_REDACT("Auto-Redact Pattern", "Find & redact words, emails, phones, regex", "Privacy & Security", Icons.Rounded.FindReplace, Color(0xFFE53935)),
    SANITIZE("Sanitize PDF", "Strip metadata, XMP, JavaScript & links", "Privacy & Security", Icons.Rounded.Shield, Color(0xFF16A34A)),
    PROTECT("Protect PDF (AES-256)", "Add password & print/copy/edit permissions", "Privacy & Security", Icons.Rounded.LockOpen, Color(0xFF1473E6)),
    UNLOCK("Unlock Password PDF", "Remove password & save unlocked copy", "Privacy & Security", Icons.Rounded.LockOpen, Color(0xFF2563EB)),
    DIGITAL_SIGN("Sign Document (Digital ID)", "Real incremental PKCS#7 / .p12 signature", "Signatures & Trust", Icons.Rounded.Draw, Color(0xFF1473E6)),
    VERIFY_SIGNATURE("Verify Signatures", "Inspect /ByteRange, cert chain & status", "Signatures & Trust", Icons.Rounded.Shield, Color(0xFF137333)),
    TRUST_STORE("Manage Trust Store", "Import India CCA / NIC / e-Mudhra / UIDAI CA", "Signatures & Trust", Icons.Rounded.Shield, Color(0xFFB06000)),
    BATES_WATERMARK("Bates Stamp & Watermark", "Sequential discovery IDs + diagonal mark", "Stamps & Forms", Icons.Rounded.FormatListNumbered, Color(0xFF7C3AED)),
    WATERMARK_PRO("Watermark (Text / Image)", "Tiled, rotated, custom opacity watermark", "Stamps & Forms", Icons.Rounded.FormatListNumbered, Color(0xFF6D28D9)),
    PAGE_NUMBERS("Add Page Numbers", "Custom format {n}/{total} & corner position", "Stamps & Forms", Icons.Rounded.FormatListNumbered, Color(0xFF2563EB)),
    QR_STAMP("Offline QR Code Stamp", "Generate & embed scannable QR code", "Stamps & Forms", Icons.Rounded.QrCode2, Color(0xFF0F766E)),
    ACROFORM("Fill Form Fields", "Edit interactive PDF text & checkboxes", "Stamps & Forms", Icons.Rounded.EditNote, Color(0xFFD97706)),
    FLATTEN("Flatten PDF", "Flatten AcroForm fields or full rasterize", "Stamps & Forms", Icons.Rounded.AutoFixHigh, Color(0xFF0369A1)),
    SAVED_SIGNATURES("Reusable Signatures", "1-tap place saved offline signatures", "Stamps & Forms", Icons.Rounded.Draw, Color(0xFFF25C3B)),
    SPLIT_ADVANCED("Split PDF (5 Modes)", "Ranges, equal parts, chapters, grid, max KB", "Organize & Edit", Icons.Rounded.Crop, Color(0xFF1473E6)),
    ROTATE_PAGES("Rotate / Auto-Rotate", "Rotate pages or detect text orientation", "Organize & Edit", Icons.Rounded.Crop, Color(0xFF0284C7)),
    REMOVE_BLANK("Remove Blank Pages", "Auto-detect & drop empty white pages", "Organize & Edit", Icons.Rounded.DeleteOutline, Color(0xFFDC2626)),
    REVERSE_PAGES("Reverse Page Order", "Flip entire PDF from last page to first", "Organize & Edit", Icons.Rounded.MergeType, Color(0xFF7C3AED)),
    CROP_SCALE("Crop & Scale Pages", "Trim margins & resize to A4 / Letter / A5", "Organize & Edit", Icons.Rounded.Crop, Color(0xFF0284C7)),
    ODD_EVEN_MERGE("Odd-Even Page Merge", "Interleave front & back duplex PDFs", "Organize & Edit", Icons.Rounded.MergeType, Color(0xFF4F46E5)),
    EXTRACT_IMAGES("Extract Images", "Export embedded raster images to gallery", "Organize & Edit", Icons.Rounded.DocumentScanner, Color(0xFF0D9488)),
    REMOVE_IMAGES("Remove All Images", "Strip embedded images to shrink text PDFs", "Organize & Edit", Icons.Rounded.DeleteOutline, Color(0xFFB91C1C)),
    METADATA_INFO("Metadata & PDF Info", "Inspect fonts/perms/stats & edit metadata", "Organize & Edit", Icons.Rounded.TextSnippet, Color(0xFF334155)),
    BOOKMARKS_TOC("Bookmark / TOC Editor", "Add, jump to & save PDF outline entries", "Organize & Edit", Icons.Rounded.FormatListNumbered, Color(0xFF1D4ED8)),
    COMPRESS_LEVEL("Compress (4 Levels)", "Shrink file size with exact before/after MB", "Optimize & Convert", Icons.Rounded.Compress, Color(0xFF059669)),
    DECOMPRESS("Decompress PDF Streams", "Strip stream compression filters to raw", "Optimize & Convert", Icons.Rounded.Compress, Color(0xFF475569)),
    EXPORT_FORMAT("Export to DOCX/RTF/HTML/…", "DOCX, RTF, HTML, MD, TXT, XLSX, PPTX", "Optimize & Convert", Icons.Rounded.TextSnippet, Color(0xFF1473E6)),
    SEARCHABLE_OCR("Searchable OCR PDF", "Add invisible offline ML Kit text layer", "OCR & Compare", Icons.Rounded.DocumentScanner, Color(0xFFEA580C)),
    EXTRACT_TEXT("Extract Text (.txt)", "Export full selectable or OCR text file", "OCR & Compare", Icons.Rounded.TextSnippet, Color(0xFF475569)),
    COMPARE_PDF("Compare Two PDFs", "Visual pixel diff heatmap & text diff", "OCR & Compare", Icons.Rounded.Compare, Color(0xFF9333EA))
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StirlingPdfToolkitSheet(
    onDismiss: () -> Unit,
    onSelectTool: (StirlingToolOption) -> Unit
) {
    val grouped = remember { StirlingToolOption.entries.groupBy { it.category } }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Color.White,
        shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 620.dp)
                .padding(horizontal = 18.dp)
                .padding(bottom = 24.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.AutoFixHigh, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
                    Column {
                        Text("Stirling PDF Offline Toolkit", fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, color = StirlingInk)
                        Text("100% on-device • Zero cloud uploads", fontSize = 12.sp, color = StirlingMuted)
                    }
                }
                TextButton(onClick = onDismiss, modifier = Modifier.testTag("stirling_toolkit_close")) {
                    Text("Close", color = StirlingMuted)
                }
            }
            Spacer(Modifier.height(10.dp))
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                grouped.forEach { (category, options) ->
                    item(key = "cat_$category") {
                        Text(
                            text = category,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = StirlingMuted,
                            modifier = Modifier.padding(top = 6.dp, bottom = 2.dp)
                        )
                    }
                    items(options, key = { it.name }) { opt ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = StirlingCardBg,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("stirling_tool_${opt.name.lowercase()}")
                                .clickable {
                                    onDismiss()
                                    onSelectTool(opt)
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(opt.tint.copy(alpha = 0.12f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(opt.icon, contentDescription = opt.title, tint = opt.tint, modifier = Modifier.size(22.dp))
                                }
                                Column(Modifier.weight(1f)) {
                                    Text(opt.title, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = StirlingInk)
                                    Text(opt.subtitle, fontSize = 12.sp, color = StirlingMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StirlingPatternRedactDialog(
    onDismiss: () -> Unit,
    onRunPatternRedact: (query: String, useRegex: Boolean) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var useRegex by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        title = { Text("Auto-Redact Text / Regex", fontWeight = FontWeight.Bold, color = StirlingInk) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Matches are blacked out and permanently flattened into opaque pixels so underlying text cannot be copied.",
                    fontSize = 12.sp,
                    color = StirlingMuted
                )
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text(if (useRegex) "Regex pattern" else "Word or phrase to redact") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("stirling_pattern_redact_input")
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Use Regular Expression", fontSize = 13.sp, color = StirlingInk)
                    Switch(checked = useRegex, onCheckedChange = { useRegex = it })
                }
                Text("Quick Presets", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = StirlingMuted)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        "Emails" to "[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}",
                        "Phone #" to "\\+?\\d[\\d\\s\\-()]{7,}\\d",
                        "SSN / ID" to "\\b\\d{3}-\\d{2}-\\d{4}\\b",
                        "Card #" to "\\b(?:\\d[ -]*?){13,16}\\b"
                    ).forEach { (label, pattern) ->
                        FilterChip(
                            selected = query == pattern && useRegex,
                            onClick = {
                                query = pattern
                                useRegex = true
                            },
                            label = { Text(label, fontSize = 11.sp) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { if (query.isNotBlank()) onRunPatternRedact(query.trim(), useRegex) },
                enabled = query.isNotBlank(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier.testTag("stirling_pattern_redact_confirm")
            ) { Text("Find & Burn") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun StirlingSanitizeDialog(
    onDismiss: () -> Unit,
    onSanitize: (metadata: Boolean, js: Boolean, annotations: Boolean, links: Boolean) -> Unit
) {
    var stripMetadata by remember { mutableStateOf(true) }
    var stripJs by remember { mutableStateOf(true) }
    var stripAnnots by remember { mutableStateOf(true) }
    var stripLinks by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        title = { Text("Sanitize PDF", fontWeight = FontWeight.Bold, color = StirlingInk) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    "Remove hidden privacy metadata and active elements offline into a clean copy.",
                    fontSize = 12.sp,
                    color = StirlingMuted
                )
                SanitizeCheckRow("Metadata & XMP streams (Author, Creator)", stripMetadata) { stripMetadata = it }
                SanitizeCheckRow("JavaScript, OpenAction & Embedded Files", stripJs) { stripJs = it }
                SanitizeCheckRow("Comments & Page Annotations", stripAnnots) { stripAnnots = it }
                SanitizeCheckRow("External Hyperlinks", stripLinks) { stripLinks = it }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSanitize(stripMetadata, stripJs, stripAnnots, stripLinks) },
                enabled = stripMetadata || stripJs || stripAnnots || stripLinks,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier.testTag("stirling_sanitize_confirm")
            ) { Text("Sanitize Copy") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun SanitizeCheckRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(checked = checked, onCheckedChange = onCheckedChange)
        Spacer(Modifier.width(6.dp))
        Text(label, fontSize = 13.sp, color = StirlingInk)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StirlingBatesWatermarkDialog(
    onDismiss: () -> Unit,
    onApply: (BatesStampConfig?, String?) -> Unit
) {
    var enableBates by remember { mutableStateOf(true) }
    var prefix by remember { mutableStateOf("DOC-") }
    var suffix by remember { mutableStateOf("") }
    var startNumText by remember { mutableStateOf("1") }
    var zeroPad by remember { mutableIntStateOf(6) }
    var corner by remember { mutableStateOf(BatesCorner.BOTTOM_RIGHT) }
    var watermarkText by remember { mutableStateOf("") }

    val startNum = startNumText.toIntOrNull()?.coerceAtLeast(0) ?: 1
    val previewConfig = BatesStampConfig(
        prefix = prefix,
        suffix = suffix,
        startNumber = startNum,
        zeroPadDigits = zeroPad,
        corner = corner
    )
    val previewText = com.tanmaydatta.onecraft.docs.StirlingPdfEngine.formatBatesNumber(previewConfig, 0)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        title = { Text("Bates Numbering & Watermark", fontWeight = FontWeight.Bold, color = StirlingInk) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Enable Bates Stamping", fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = StirlingInk)
                    Switch(checked = enableBates, onCheckedChange = { enableBates = it })
                }
                if (enableBates) {
                    Surface(shape = RoundedCornerShape(10.dp), color = StirlingCardBg, modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Page 1 Preview", fontSize = 11.sp, color = StirlingMuted)
                            Text(previewText, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, color = StirlingInk)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = prefix,
                            onValueChange = { prefix = it },
                            label = { Text("Prefix") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = suffix,
                            onValueChange = { suffix = it },
                            label = { Text("Suffix") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = startNumText,
                            onValueChange = { startNumText = it.filter(Char::isDigit).take(6) },
                            label = { Text("Start #") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Column(Modifier.weight(1.2f)) {
                            Text("Zero-pad: $zeroPad digits", fontSize = 11.sp, color = StirlingMuted)
                            Slider(
                                value = zeroPad.toFloat(),
                                onValueChange = { zeroPad = it.toInt().coerceIn(3, 8) },
                                valueRange = 3f..8f,
                                steps = 4
                            )
                        }
                    }
                    Text("Corner Position", fontSize = 12.sp, color = StirlingMuted)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        BatesCorner.entries.forEach { c ->
                            FilterChip(
                                selected = corner == c,
                                onClick = { corner = c },
                                label = { Text(c.label, fontSize = 11.sp) }
                            )
                        }
                    }
                }
                HorizontalDivider(color = Color(0xFFE5E7EB))
                OutlinedTextField(
                    value = watermarkText,
                    onValueChange = { watermarkText = it },
                    label = { Text("Optional Diagonal Watermark (e.g. CONFIDENTIAL)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cfg = if (enableBates) previewConfig else null
                    val wm = watermarkText.trim().takeIf { it.isNotEmpty() }
                    if (cfg != null || wm != null) onApply(cfg, wm)
                },
                enabled = enableBates || watermarkText.isNotBlank(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier.testTag("stirling_bates_apply")
            ) { Text("Apply & Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StirlingCropScaleDialog(
    onDismiss: () -> Unit,
    onApply: (PdfStandardPageSize, Float, Float, Float) -> Unit
) {
    var selectedSize by remember { mutableStateOf(PdfStandardPageSize.A4) }
    var customW by remember { mutableStateOf("595") }
    var customH by remember { mutableStateOf("842") }
    var cropPercent by remember { mutableFloatStateOf(0f) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        title = { Text("Crop & Scale Pages", fontWeight = FontWeight.Bold, color = StirlingInk) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Standard Target Page Size", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = StirlingMuted)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    PdfStandardPageSize.entries.forEach { sz ->
                        FilterChip(
                            selected = selectedSize == sz,
                            onClick = { selectedSize = sz },
                            label = { Text(sz.label, fontSize = 11.sp) }
                        )
                    }
                }
                if (selectedSize == PdfStandardPageSize.CUSTOM) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = customW,
                            onValueChange = { customW = it.filter(Char::isDigit).take(4) },
                            label = { Text("Width (pt)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = customH,
                            onValueChange = { customH = it.filter(Char::isDigit).take(4) },
                            label = { Text("Height (pt)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Column {
                    Text(
                        "Margin Trim Crop: ${(cropPercent * 100).toInt()}% per side",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = StirlingInk
                    )
                    Slider(
                        value = cropPercent,
                        onValueChange = { cropPercent = it },
                        valueRange = 0f..0.25f
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onApply(
                        selectedSize,
                        customW.toFloatOrNull() ?: 595f,
                        customH.toFloatOrNull() ?: 842f,
                        cropPercent
                    )
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier.testTag("stirling_crop_scale_apply")
            ) { Text("Save Scaled PDF") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun StirlingQrStampDialog(
    currentPageNumber: Int,
    onDismiss: () -> Unit,
    onStampQr: (content: String, caption: String?, stampAllPages: Boolean) -> Unit
) {
    var qrText by remember { mutableStateOf("https://onecraft.local/doc") }
    var caption by remember { mutableStateOf("Verified Offline") }
    var allPages by remember { mutableStateOf(false) }

    val previewBitmap: Bitmap = remember(qrText) {
        OfflineQrMatrixEncoder.renderQrBitmap(qrText.ifBlank { "OneCraft" }, pixelSize = 220)
    }
    DisposableEffect(previewBitmap) {
        onDispose { if (!previewBitmap.isRecycled) previewBitmap.recycle() }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        title = { Text("Offline QR Code Stamp", fontWeight = FontWeight.Bold, color = StirlingInk) },
        text = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, Color(0xFFE5E7EB)),
                    color = Color.White
                ) {
                    Image(
                        bitmap = previewBitmap.asImageBitmap(),
                        contentDescription = "QR stamp preview",
                        modifier = Modifier
                            .padding(10.dp)
                            .size(136.dp)
                    )
                }
                OutlinedTextField(
                    value = qrText,
                    onValueChange = { qrText = it.take(72) },
                    label = { Text("QR URL, Reference ID, or Text") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("stirling_qr_input")
                )
                OutlinedTextField(
                    value = caption,
                    onValueChange = { caption = it.take(26) },
                    label = { Text("Optional Caption Under QR") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        if (allPages) "Stamp on all pages" else "Stamp on Page $currentPageNumber only",
                        fontSize = 13.sp,
                        color = StirlingInk
                    )
                    Switch(checked = allPages, onCheckedChange = { allPages = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onStampQr(qrText.trim(), caption.trim().ifBlank { null }, allPages) },
                enabled = qrText.isNotBlank(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier.testTag("stirling_qr_stamp_confirm")
            ) { Text("Stamp QR") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun StirlingCompressLevelDialog(
    onDismiss: () -> Unit,
    onCompress: (PdfCompressionLevel) -> Unit
) {
    var selected by remember { mutableStateOf(PdfCompressionLevel.MEDIUM) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        title = { Text("Compress PDF Quality", fontWeight = FontWeight.Bold, color = StirlingInk) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PdfCompressionLevel.entries.forEach { lvl ->
                    val isSel = selected == lvl
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSel) MaterialTheme.colorScheme.primary.copy(alpha = 0.08f) else StirlingCardBg,
                        border = BorderStroke(1.5.dp, if (isSel) MaterialTheme.colorScheme.primary else Color.Transparent),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selected = lvl }
                    ) {
                        Column(Modifier.padding(12.dp)) {
                            Text(lvl.label, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = StirlingInk)
                            Text(lvl.description, fontSize = 12.sp, color = StirlingMuted)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onCompress(selected) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier.testTag("stirling_compress_confirm")
            ) { Text("Compress Now") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun StirlingUnlockPdfDialog(
    onDismiss: () -> Unit,
    onUnlock: (password: String) -> Unit
) {
    var password by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        title = { Text("Unlock Password PDF", fontWeight = FontWeight.Bold, color = StirlingInk) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Enter the document password to decrypt and save an unlocked copy offline.", fontSize = 12.sp, color = StirlingMuted)
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("Current PDF Password") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("stirling_unlock_password_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onUnlock(password) },
                enabled = password.isNotEmpty(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier.testTag("stirling_unlock_confirm")
            ) { Text("Unlock & Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun StirlingAcroFormDialog(
    fields: List<PdfAcroFormFieldUi>,
    onDismiss: () -> Unit,
    onSaveForm: (values: Map<String, String>, checkboxes: Map<String, Boolean>, flatten: Boolean) -> Unit
) {
    val textValues = remember(fields) {
        mutableStateMapOf<String, String>().apply {
            fields.filterNot { it.isCheckbox }.forEach { put(it.fullyQualifiedName, it.value) }
        }
    }
    val checkValues = remember(fields) {
        mutableStateMapOf<String, Boolean>().apply {
            fields.filter { it.isCheckbox }.forEach { put(it.fullyQualifiedName, it.isChecked) }
        }
    }
    var flatten by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        title = { Text("Fill PDF Form Fields", fontWeight = FontWeight.Bold, color = StirlingInk) },
        text = {
            if (fields.isEmpty()) {
                Text(
                    "This PDF has no interactive AcroForm fields. Use Fill & Sign text, checkmark, or date stamps directly on the page instead.",
                    fontSize = 13.sp,
                    color = StirlingMuted
                )
            } else {
                Column(
                    modifier = Modifier
                        .heightIn(max = 360.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    fields.forEach { f ->
                        if (f.isCheckbox) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = checkValues[f.fullyQualifiedName] == true,
                                    onCheckedChange = { checkValues[f.fullyQualifiedName] = it }
                                )
                                Text(f.label, fontSize = 13.sp, color = StirlingInk)
                            }
                        } else {
                            OutlinedTextField(
                                value = textValues[f.fullyQualifiedName].orEmpty(),
                                onValueChange = { textValues[f.fullyQualifiedName] = it },
                                label = { Text(f.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Flatten form fields on save", fontSize = 12.sp, color = StirlingMuted)
                        Switch(checked = flatten, onCheckedChange = { flatten = it })
                    }
                }
            }
        },
        confirmButton = {
            if (fields.isNotEmpty()) {
                Button(
                    onClick = { onSaveForm(textValues.toMap(), checkValues.toMap(), flatten) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier.testTag("stirling_acroform_save")
                ) { Text("Save Form") }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StirlingSavedSignaturesSheet(
    signatures: List<SavedSignatureRecord>,
    onDismiss: () -> Unit,
    onPlaceSignature: (SavedSignatureRecord) -> Unit,
    onDeleteSignature: (String) -> Unit,
    onDrawNewSignature: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .padding(bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Saved Reusable Signatures", fontWeight = FontWeight.Bold, fontSize = 17.sp, color = StirlingInk)
                    Text("Stored privately on this device", fontSize = 12.sp, color = StirlingMuted)
                }
                Button(
                    onClick = {
                        onDismiss()
                        onDrawNewSignature()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier.testTag("stirling_draw_new_sig_btn")
                ) { Text("+ Draw New", fontSize = 12.sp) }
            }
            if (signatures.isEmpty()) {
                Surface(shape = RoundedCornerShape(14.dp), color = StirlingCardBg, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        "No saved signatures yet. Tap '+ Draw New' and keep 'Save for reuse' checked.",
                        fontSize = 13.sp,
                        color = StirlingMuted,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.heightIn(max = 320.dp)
                ) {
                    items(signatures, key = { it.id }) { sig ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = StirlingCardBg,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onPlaceSignature(sig)
                                    onDismiss()
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = Color.White,
                                    border = BorderStroke(1.dp, Color(0xFFE5E7EB))
                                ) {
                                    Canvas(modifier = Modifier.size(width = 110.dp, height = 46.dp).padding(6.dp)) {
                                        sig.strokes.forEach { stroke ->
                                            for (i in 0 until stroke.lastIndex) {
                                                drawLine(
                                                    color = Color(0xFF0F172A),
                                                    start = Offset(stroke[i].first * size.width, stroke[i].second * size.height),
                                                    end = Offset(stroke[i + 1].first * size.width, stroke[i + 1].second * size.height),
                                                    strokeWidth = 3f,
                                                    cap = StrokeCap.Round
                                                )
                                            }
                                        }
                                    }
                                }
                                Column(Modifier.weight(1f)) {
                                    Text(sig.name, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = StirlingInk)
                                    Text("Tap to place on page", fontSize = 11.sp, color = StirlingMuted)
                                }
                                IconButton(onClick = { onDeleteSignature(sig.id) }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete signature", tint = Color(0xFFEF4444))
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
fun StirlingOddEvenMergeDialog(
    currentPdfUri: Uri?,
    currentPdfName: String?,
    onDismiss: () -> Unit,
    onMerge: (oddUri: Uri, evenUri: Uri, reverseEven: Boolean) -> Unit
) {
    var oddUri by remember(currentPdfUri) { mutableStateOf(currentPdfUri) }
    var oddLabel by remember(currentPdfName) { mutableStateOf(currentPdfName ?: "Not selected") }
    var evenUri by remember { mutableStateOf<Uri?>(null) }
    var evenLabel by remember { mutableStateOf("Pick Even Pages PDF") }
    var reverseEven by remember { mutableStateOf(true) }

    val oddPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            oddUri = uri
            oddLabel = uri.lastPathSegment?.substringAfterLast('/') ?: "Odd_Pages.pdf"
        }
    }
    val evenPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            evenUri = uri
            evenLabel = uri.lastPathSegment?.substringAfterLast('/') ?: "Even_Pages.pdf"
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        title = { Text("Odd-Even Duplex Merge", fontWeight = FontWeight.Bold, color = StirlingInk) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Interleaves front-side (1, 3, 5…) and back-side (2, 4, 6…) scanned PDFs into proper page order.",
                    fontSize = 12.sp,
                    color = StirlingMuted
                )
                OutlinedButton(
                    onClick = { oddPicker.launch(arrayOf("application/pdf")) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Odd PDF: $oddLabel", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                    onClick = { evenPicker.launch(arrayOf("application/pdf")) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Even PDF: $evenLabel", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Reverse Even Pages", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = StirlingInk)
                        Text("Turn on if back pages were scanned in reverse stack order", fontSize = 11.sp, color = StirlingMuted)
                    }
                    Switch(checked = reverseEven, onCheckedChange = { reverseEven = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val o = oddUri
                    val e = evenUri
                    if (o != null && e != null) onMerge(o, e, reverseEven)
                },
                enabled = oddUri != null && evenUri != null,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier.testTag("stirling_odd_even_confirm")
            ) { Text("Interleave & Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
