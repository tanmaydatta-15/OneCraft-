/*
 * OneCraft — Extended Stirling-PDF Offline Utility Sheets & Dialogs
 * Copyright (C) 2025-2026 Tanmay Datta
 * Real UI wiring for every Stirling-PDF offline tool (no stubs, zero cloud, zero java.awt).
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.tanmaydatta.onecraft.ui.studio

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.RotateRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tanmaydatta.onecraft.docs.BatesCorner
import com.tanmaydatta.onecraft.docs.ExportDocFormat
import com.tanmaydatta.onecraft.docs.PdfBookmarkEntry
import com.tanmaydatta.onecraft.docs.PdfDetailedReport
import com.tanmaydatta.onecraft.docs.PdfMetadataSnapshot
import com.tanmaydatta.onecraft.docs.PdfPageNumberOptions
import com.tanmaydatta.onecraft.docs.PdfProtectOptions
import com.tanmaydatta.onecraft.docs.PdfWatermarkOptions
import com.tanmaydatta.onecraft.docs.SectionGrid
import com.tanmaydatta.onecraft.docs.SplitMode

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StirlingAdvancedSplitDialog(
    pageCount: Int,
    onDismiss: () -> Unit,
    onRunSplit: (mode: SplitMode, rangeSpec: String, equalParts: Int, grid: SectionGrid, maxSizeKb: Int) -> Unit
) {
    var mode by remember { mutableStateOf(SplitMode.RANGES) }
    var rangeSpec by remember { mutableStateOf("1-${minOf(pageCount, 2).coerceAtLeast(1)}") }
    var equalPartsText by remember { mutableStateOf("2") }
    var sectionGrid by remember { mutableStateOf(SectionGrid.VERTICAL_HALVES) }
    var maxSizeText by remember { mutableStateOf("500") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Split PDF ($pageCount pages)", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    SplitMode.entries.forEach { m ->
                        FilterChip(selected = mode == m, onClick = { mode = m }, label = { Text(m.label, fontSize = 11.5.sp) })
                    }
                }
                when (mode) {
                    SplitMode.RANGES -> {
                        OutlinedTextField(
                            value = rangeSpec,
                            onValueChange = { rangeSpec = it },
                            label = { Text("Ranges (use ; for separate PDFs)") },
                            supportingText = { Text("Example: 1-2; 3-5") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    SplitMode.EQUAL_PARTS -> {
                        OutlinedTextField(
                            value = equalPartsText,
                            onValueChange = { equalPartsText = it.filter(Char::isDigit) },
                            label = { Text("Number of equal parts") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    SplitMode.CHAPTERS -> {
                        Text(
                            "Splits automatically at top-level PDF bookmark / chapter destinations (or 1 page per file if no outline exists).",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    SplitMode.SECTIONS -> {
                        SectionGrid.entries.forEach { g ->
                            FilterChip(
                                selected = sectionGrid == g,
                                onClick = { sectionGrid = g },
                                label = { Text(g.label) }
                            )
                        }
                    }
                    SplitMode.MAX_SIZE -> {
                        OutlinedTextField(
                            value = maxSizeText,
                            onValueChange = { maxSizeText = it.filter(Char::isDigit) },
                            label = { Text("Target max size per chunk (KB)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                onRunSplit(
                    mode,
                    rangeSpec.trim(),
                    equalPartsText.toIntOrNull()?.coerceIn(2, pageCount.coerceAtLeast(2)) ?: 2,
                    sectionGrid,
                    maxSizeText.toIntOrNull()?.coerceIn(20, 100_000) ?: 500
                )
            }) { Text("Split") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun StirlingRotateDialog(
    onDismiss: () -> Unit,
    onRotate: (angleDeg: Int, pageSpec: String) -> Unit,
    onAutoRotate: () -> Unit
) {
    var angle by remember { mutableIntStateOf(90) }
    var pageSpec by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.RotateRight, null)
                Text("Rotate Pages", fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(90, 180, 270).forEach { deg ->
                        FilterChip(selected = angle == deg, onClick = { angle = deg }, label = { Text("${deg}°") })
                    }
                }
                OutlinedTextField(
                    value = pageSpec,
                    onValueChange = { pageSpec = it },
                    label = { Text("Pages (blank = all pages)") },
                    supportingText = { Text("Example: 1, 3-5") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedButton(onClick = onAutoRotate, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Rounded.AutoFixHigh, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Auto-Rotate by Text Direction")
                }
            }
        },
        confirmButton = { Button(onClick = { onRotate(angle, pageSpec.trim()) }) { Text("Apply Rotate") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StirlingPageNumbersDialog(
    onDismiss: () -> Unit,
    onApply: (PdfPageNumberOptions) -> Unit
) {
    var format by remember { mutableStateOf("Page {n} of {total}") }
    var startNum by remember { mutableStateOf("1") }
    var fontSize by remember { mutableFloatStateOf(10f) }
    var corner by remember { mutableStateOf(BatesCorner.BOTTOM_CENTER) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Page Numbers", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = format,
                    onValueChange = { format = it },
                    label = { Text("Format ({n}, {total})") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = startNum,
                    onValueChange = { startNum = it.filter(Char::isDigit) },
                    label = { Text("Start Number") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Font size: ${fontSize.toInt()} pt", fontSize = 12.sp)
                Slider(value = fontSize, onValueChange = { fontSize = it }, valueRange = 7f..20f)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    BatesCorner.entries.forEach { c ->
                        FilterChip(selected = corner == c, onClick = { corner = c }, label = { Text(c.label, fontSize = 11.sp) })
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                onApply(PdfPageNumberOptions(format, startNum.toIntOrNull() ?: 1, fontSize, corner))
            }) { Text("Apply") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun StirlingRemoveBlankPagesDialog(
    onDismiss: () -> Unit,
    onRun: (whiteThresholdPct: Float) -> Unit
) {
    var threshold by remember { mutableFloatStateOf(99.0f) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Remove Blank Pages", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Removes pages whose rendered pixels are at least ${"%.1f".format(threshold)}% white.", fontSize = 12.5.sp)
                Slider(value = threshold, onValueChange = { threshold = it }, valueRange = 94f..99.9f)
            }
        },
        confirmButton = { Button(onClick = { onRun(threshold) }) { Text("Scan & Remove") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun StirlingWatermarkDialog(
    onDismiss: () -> Unit,
    onApply: (PdfWatermarkOptions) -> Unit
) {
    var text by remember { mutableStateOf("CONFIDENTIAL") }
    var opacity by remember { mutableFloatStateOf(0.25f) }
    var angle by remember { mutableFloatStateOf(35f) }
    var fontSize by remember { mutableFloatStateOf(40f) }
    var tiled by remember { mutableStateOf(false) }
    var imageUri by remember { mutableStateOf<Uri?>(null) }

    val imgPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) imageUri = uri
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Watermark PDF", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = text, onValueChange = { text = it }, label = { Text("Watermark Text") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedButton(
                    onClick = { imgPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.Image, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (imageUri != null) "Image Watermark Attached ✓" else "Optional Image Watermark")
                }
                Text("Opacity: ${(opacity * 100).toInt()}%", fontSize = 12.sp)
                Slider(value = opacity, onValueChange = { opacity = it }, valueRange = 0.08f..0.9f)
                Text("Rotation: ${angle.toInt()}°", fontSize = 12.sp)
                Slider(value = angle, onValueChange = { angle = it }, valueRange = -60f..60f)
                Text("Font Size: ${fontSize.toInt()} pt", fontSize = 12.sp)
                Slider(value = fontSize, onValueChange = { fontSize = it }, valueRange = 14f..72f)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Tile across entire page", fontSize = 13.sp)
                    Switch(checked = tiled, onCheckedChange = { tiled = it })
                }
            }
        },
        confirmButton = {
            Button(
                enabled = text.isNotBlank() || imageUri != null,
                onClick = {
                    onApply(PdfWatermarkOptions(text = text, imageUri = imageUri, opacity = opacity, angleDeg = angle, fontSizePt = fontSize, tiled = tiled))
                }
            ) { Text("Apply Watermark") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun StirlingFlattenDialog(
    onDismiss: () -> Unit,
    onFlatten: (rasterizeAllPages: Boolean) -> Unit
) {
    var rasterize by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Flatten PDF", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    if (rasterize) {
                        "Renders every page into an immutable flat bitmap so no annotations, forms, or text layers remain editable."
                    } else {
                        "Merges interactive AcroForm fields directly into static page content while keeping selectable vector text."
                    },
                    fontSize = 12.5.sp
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Full rasterize (image flatten)", fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    Switch(checked = rasterize, onCheckedChange = { rasterize = it })
                }
            }
        },
        confirmButton = { Button(onClick = { onFlatten(rasterize) }) { Text("Flatten & Save") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun StirlingMetadataDialog(
    report: PdfDetailedReport,
    onDismiss: () -> Unit,
    onSaveMetadata: (PdfMetadataSnapshot) -> Unit
) {
    var title by remember(report) { mutableStateOf(report.metadata.title) }
    var author by remember(report) { mutableStateOf(report.metadata.author) }
    var subject by remember(report) { mutableStateOf(report.metadata.subject) }
    var keywords by remember(report) { mutableStateOf(report.metadata.keywords) }
    var creator by remember(report) { mutableStateOf(report.metadata.creator) }
    var producer by remember(report) { mutableStateOf(report.metadata.producer) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Info, null)
                Text("PDF Info & Metadata", fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text("${report.pdfVersion} · ${report.pageCount} pages · ${report.firstPageSizePt}", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        Text("Size: ${report.fileSizeBytes / 1024} KB · ~${report.totalWords} words", fontSize = 11.5.sp)
                        Text("Encrypted: ${if (report.isEncrypted) "Yes" else "No"} · Perms: ${report.permissionsSummary}", fontSize = 11.sp)
                        Text("Signatures: ${report.signatureCount} · Bookmarks: ${report.bookmarkCount} · Forms: ${report.formFieldCount} · Attachments: ${report.attachmentCount}", fontSize = 11.sp)
                        if (report.fonts.isNotEmpty()) {
                            Text("Fonts (${report.fonts.size}): ${report.fonts.take(6).joinToString(", ")}", fontSize = 10.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                HorizontalDivider()
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = author, onValueChange = { author = it }, label = { Text("Author") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = subject, onValueChange = { subject = it }, label = { Text("Subject") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = keywords, onValueChange = { keywords = it }, label = { Text("Keywords") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = creator, onValueChange = { creator = it }, label = { Text("Creator") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = producer, onValueChange = { producer = it }, label = { Text("Producer") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(onClick = {
                onSaveMetadata(
                    PdfMetadataSnapshot(
                        title = title,
                        author = author,
                        subject = subject,
                        keywords = keywords,
                        creator = creator,
                        producer = producer,
                        customEntries = report.metadata.customEntries
                    )
                )
            }) { Text("Save Metadata") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}

@Composable
fun StirlingBookmarksEditorDialog(
    initialBookmarks: List<PdfBookmarkEntry>,
    pageCount: Int,
    currentPageIndex: Int,
    onDismiss: () -> Unit,
    onJumpToPage: (Int) -> Unit,
    onSaveBookmarks: (List<PdfBookmarkEntry>) -> Unit
) {
    val entries = remember(initialBookmarks) { mutableStateListOf<PdfBookmarkEntry>().apply { addAll(initialBookmarks) } }
    var newTitle by remember { mutableStateOf("") }
    var newPageText by remember(currentPageIndex) { mutableStateOf((currentPageIndex + 1).toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Bookmark, null)
                Text("Bookmarks / TOC", fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = newTitle,
                        onValueChange = { newTitle = it },
                        label = { Text("Chapter Title") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = newPageText,
                        onValueChange = { newPageText = it.filter(Char::isDigit) },
                        label = { Text("Pg") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.width(68.dp)
                    )
                    IconButton(onClick = {
                        val p = ((newPageText.toIntOrNull() ?: 1) - 1).coerceIn(0, (pageCount - 1).coerceAtLeast(0))
                        entries += PdfBookmarkEntry("bm_${System.currentTimeMillis()}", newTitle.trim().ifBlank { "Page ${p + 1}" }, p)
                        newTitle = ""
                    }) {
                        Icon(Icons.Rounded.Add, contentDescription = "Add bookmark")
                    }
                }
                if (entries.isEmpty()) {
                    Text("No bookmarks yet. Add one above to build a table of contents.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    LazyColumn(modifier = Modifier.heightIn(max = 260.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        itemsIndexed(entries, key = { i, e -> "${e.id}_$i" }) { idx, bm ->
                            Surface(
                                onClick = { onJumpToPage(bm.pageIndex) },
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text(bm.title, fontWeight = FontWeight.SemiBold, fontSize = 12.5.sp)
                                        Text("Page ${bm.pageIndex + 1}", fontSize = 10.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    IconButton(onClick = { entries.removeAt(idx) }) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete bookmark", tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { Button(onClick = { onSaveBookmarks(entries.toList()) }) { Text("Save TOC") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}

@Composable
fun StirlingProtectPdfDialog(
    onDismiss: () -> Unit,
    onProtect: (PdfProtectOptions) -> Unit
) {
    var userPwd by remember { mutableStateOf("") }
    var ownerPwd by remember { mutableStateOf("") }
    var allowPrint by remember { mutableStateOf(true) }
    var allowCopy by remember { mutableStateOf(false) }
    var allowModify by remember { mutableStateOf(false) }
    var allowAnnotate by remember { mutableStateOf(true) }
    var allowFillForms by remember { mutableStateOf(true) }
    var allowAssemble by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Lock, null)
                Text("Protect PDF (AES-256)", fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(
                    value = userPwd,
                    onValueChange = { userPwd = it },
                    label = { Text("Open Password (required to view)") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = ownerPwd,
                    onValueChange = { ownerPwd = it },
                    label = { Text("Permissions / Owner Password (optional)") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Permissions", fontWeight = FontWeight.Bold, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp))
                PermCheckRow("Allow Printing", allowPrint) { allowPrint = it }
                PermCheckRow("Allow Copy Text / Images", allowCopy) { allowCopy = it }
                PermCheckRow("Allow Modify Content", allowModify) { allowModify = it }
                PermCheckRow("Allow Annotations / Comments", allowAnnotate) { allowAnnotate = it }
                PermCheckRow("Allow Form Filling", allowFillForms) { allowFillForms = it }
                PermCheckRow("Allow Assemble / Reorder Pages", allowAssemble) { allowAssemble = it }
            }
        },
        confirmButton = {
            Button(
                enabled = userPwd.isNotBlank() || ownerPwd.isNotBlank(),
                onClick = {
                    onProtect(
                        PdfProtectOptions(
                            userPassword = userPwd,
                            ownerPassword = ownerPwd,
                            allowPrint = allowPrint,
                            allowHighResPrint = allowPrint,
                            allowCopy = allowCopy,
                            allowModify = allowModify,
                            allowAnnotate = allowAnnotate,
                            allowFillForms = allowFillForms,
                            allowAssemble = allowAssemble
                        )
                    )
                }
            ) { Text("Encrypt & Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun PermCheckRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Checkbox(checked = checked, onCheckedChange = onChange)
        Text(label, fontSize = 12.5.sp)
    }
}

@Composable
fun StirlingExportFormatDialog(
    onDismiss: () -> Unit,
    onExport: (ExportDocFormat) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Export PDF To…", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("100% offline conversion (uses ML Kit OCR fallback for scanned PDFs).", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                ExportDocFormat.entries.forEach { fmt ->
                    OutlinedButton(onClick = { onExport(fmt) }, modifier = Modifier.fillMaxWidth()) {
                        Text(fmt.label)
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}
