/*
 * OneCraft — Unified Offline-First Media & Document Suite
 * Copyright (C) 2025-2026 Tanmay Datta
 * WordCraft Rich WYSIWYG Document Writer (ONLYOFFICE / WPS style):
 * Title / H1-H3, Bold / Italic / Underline / Strikethrough, Text & Highlight Swatches,
 * Left / Center / Right / Justify Alignment, Bullets, Numbered & Interactive Checklists,
 * Live Editable Tables, Find & Replace, 5 Paper Themes, Mobile Reflow, and .docx / .pdf / .txt Export.
 * Zero raw Markdown syntax anywhere in editor or templates.
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.tanmaydatta.onecraft.ui.studio

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.CheckBoxOutlineBlank
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FindReplace
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tanmaydatta.onecraft.docs.DocTextAlign
import com.tanmaydatta.onecraft.docs.DocumentRepository
import com.tanmaydatta.onecraft.docs.OfficeDocumentEngine
import com.tanmaydatta.onecraft.docs.OfflineDocTemplate
import com.tanmaydatta.onecraft.docs.RichBlockType
import com.tanmaydatta.onecraft.docs.RichDocBlock
import com.tanmaydatta.onecraft.docs.RichDocDocument
import com.tanmaydatta.onecraft.docs.RichDocSpan
import com.tanmaydatta.onecraft.docs.RichSpanStyle
import com.tanmaydatta.onecraft.nativecore.OneCraftCoreBridge
import com.tanmaydatta.onecraft.ui.component.OneCraftSubScreenHeader
import com.tanmaydatta.onecraft.ui.theme.glassBorderColor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class WordPaperTheme(
    val label: String,
    val bgColor: Color,
    val inkColor: Color,
    val secondaryInkColor: Color
) {
    WHITE("White", Color(0xFFFFFFFF), Color(0xFF0F172A), Color(0xFF475569)),
    WARM_CREAM("Cream", Color(0xFFFFFBEB), Color(0xFF1F2937), Color(0xFF6B7280)),
    MINT("Mint", Color(0xFFECFDF5), Color(0xFF064E3B), Color(0xFF047857)),
    SEPIA("Sepia", Color(0xFFF6E7D1), Color(0xFF3E2723), Color(0xFF6D4C41)),
    NIGHT_BLACK("Night", Color(0xFF0B0E14), Color(0xFFF1F5F9), Color(0xFF94A3B8))
}

/**
 * Pure deterministic WYSIWYG document state operations — zero raw Markdown syntax.
 */
object WordCraftRichEditorHelper {

    fun defaultDocument(): RichDocDocument = RichDocDocument(
        title = "OneCraft Document",
        blocks = listOf(
            RichDocBlock(
                type = RichBlockType.TITLE,
                spans = listOf(RichDocSpan("OneCraft Rich Document", RichSpanStyle(bold = true)))
            ),
            RichDocBlock(
                type = RichBlockType.PARAGRAPH,
                spans = listOf(
                    RichDocSpan("Write structured documents, formatted reports, interactive checklists, and tables completely offline.")
                )
            ),
            RichDocBlock(
                type = RichBlockType.H2,
                spans = listOf(RichDocSpan("Key Capabilities", RichSpanStyle(bold = true, textColorHex = 0xFF2563EB)))
            ),
            RichDocBlock(
                type = RichBlockType.BULLET,
                spans = listOf(RichDocSpan("True WYSIWYG formatting for Bold, Italic, Underline, Colors, and Alignment"))
            ),
            RichDocBlock(
                type = RichBlockType.CHECKLIST,
                checked = false,
                spans = listOf(RichDocSpan("Export cleanly to .docx or visual A4 .pdf"))
            )
        )
    )

    fun updateBlockText(doc: RichDocDocument, blockId: String, newText: String): RichDocDocument {
        val updated = doc.blocks.map { block ->
            if (block.id != blockId) block
            else {
                val baseStyle = block.spans.firstOrNull()?.style ?: RichSpanStyle()
                block.copy(spans = listOf(RichDocSpan(newText, baseStyle)))
            }
        }
        return doc.copy(blocks = updated)
    }

    fun applyBlockType(doc: RichDocDocument, blockId: String, newType: RichBlockType): RichDocDocument {
        val updated = doc.blocks.map { block ->
            if (block.id != blockId) block
            else if (newType == RichBlockType.TABLE && block.type != RichBlockType.TABLE) {
                val firstText = block.plainText().ifBlank { "Item" }
                block.copy(
                    type = RichBlockType.TABLE,
                    tableRows = listOf(
                        listOf("Column 1", "Column 2"),
                        listOf(firstText, "Details")
                    )
                )
            } else if (block.type == RichBlockType.TABLE && newType != RichBlockType.TABLE) {
                block.copy(
                    type = newType,
                    spans = listOf(RichDocSpan(block.plainText())),
                    tableRows = emptyList()
                )
            } else {
                block.copy(type = newType)
            }
        }
        return doc.copy(blocks = updated)
    }

    fun toggleStyleOnBlock(
        doc: RichDocDocument,
        blockId: String,
        transform: (RichSpanStyle) -> RichSpanStyle
    ): RichDocDocument {
        val updated = doc.blocks.map { block ->
            if (block.id != blockId) block
            else {
                val base = block.spans.ifEmpty { listOf(RichDocSpan("")) }
                val firstStyle = base.first().style
                val targetStyle = transform(firstStyle)
                block.copy(spans = base.map { it.copy(style = targetStyle) })
            }
        }
        return doc.copy(blocks = updated)
    }

    fun setAlignment(doc: RichDocDocument, blockId: String, alignment: DocTextAlign): RichDocDocument =
        doc.copy(blocks = doc.blocks.map { if (it.id == blockId) it.copy(alignment = alignment) else it })

    fun toggleChecklist(doc: RichDocDocument, blockId: String): RichDocDocument =
        doc.copy(
            blocks = doc.blocks.map {
                if (it.id == blockId && it.type == RichBlockType.CHECKLIST) {
                    it.copy(checked = !it.checked)
                } else it
            }
        )

    fun insertBlockAfter(
        doc: RichDocDocument,
        afterBlockId: String?,
        newBlock: RichDocBlock
    ): RichDocDocument {
        val list = doc.blocks.toMutableList()
        val idx = afterBlockId?.let { id -> list.indexOfFirst { it.id == id } } ?: -1
        if (idx >= 0) list.add(idx + 1, newBlock) else list.add(newBlock)
        return doc.copy(blocks = list)
    }

    fun removeBlock(doc: RichDocDocument, blockId: String): RichDocDocument {
        val remaining = doc.blocks.filterNot { it.id == blockId }
        return doc.copy(
            blocks = remaining.ifEmpty { listOf(RichDocBlock(type = RichBlockType.PARAGRAPH, spans = listOf(RichDocSpan("")))) }
        )
    }

    fun updateTableCell(
        doc: RichDocDocument,
        blockId: String,
        rowIndex: Int,
        colIndex: Int,
        value: String
    ): RichDocDocument = doc.copy(
        blocks = doc.blocks.map { block ->
            if (block.id != blockId || block.type != RichBlockType.TABLE) block
            else {
                val newRows = block.tableRows.mapIndexed { r, row ->
                    if (r != rowIndex) row
                    else row.mapIndexed { c, cell -> if (c == colIndex) value else cell }
                }
                block.copy(tableRows = newRows)
            }
        }
    )

    fun addTableRow(doc: RichDocDocument, blockId: String): RichDocDocument = doc.copy(
        blocks = doc.blocks.map { block ->
            if (block.id != blockId || block.type != RichBlockType.TABLE) block
            else {
                val cols = block.tableRows.firstOrNull()?.size ?: 2
                block.copy(tableRows = block.tableRows + listOf(List(cols) { "" }))
            }
        }
    )

    fun addTableColumn(doc: RichDocDocument, blockId: String): RichDocDocument = doc.copy(
        blocks = doc.blocks.map { block ->
            if (block.id != blockId || block.type != RichBlockType.TABLE) block
            else {
                val nextIdx = (block.tableRows.firstOrNull()?.size ?: 0) + 1
                block.copy(
                    tableRows = block.tableRows.mapIndexed { rIdx, row ->
                        row + if (rIdx == 0) "Col $nextIdx" else ""
                    }
                )
            }
        }
    )

    fun countMatches(doc: RichDocDocument, query: String): Int {
        if (query.isBlank()) return 0
        val regex = Regex(Regex.escape(query), RegexOption.IGNORE_CASE)
        return doc.blocks.sumOf { block ->
            if (block.type == RichBlockType.TABLE) {
                block.tableRows.sumOf { row -> row.sumOf { cell -> regex.findAll(cell).count() } }
            } else {
                regex.findAll(block.plainText()).count()
            }
        }
    }

    fun findAndReplaceAll(doc: RichDocDocument, query: String, replacement: String): Pair<RichDocDocument, Int> {
        if (query.isBlank()) return doc to 0
        val regex = Regex(Regex.escape(query), RegexOption.IGNORE_CASE)
        val escapedReplacement = Regex.escapeReplacement(replacement)
        var total = 0
        val updatedBlocks = doc.blocks.map { block ->
            if (block.type == RichBlockType.TABLE) {
                val newRows = block.tableRows.map { row ->
                    row.map { cell ->
                        val c = regex.findAll(cell).count()
                        total += c
                        if (c > 0) regex.replace(cell, escapedReplacement) else cell
                    }
                }
                block.copy(tableRows = newRows)
            } else {
                val newSpans = block.spans.map { sp ->
                    val c = regex.findAll(sp.text).count()
                    total += c
                    if (c > 0) sp.copy(text = regex.replace(sp.text, escapedReplacement)) else sp
                }
                block.copy(spans = newSpans)
            }
        }
        return doc.copy(blocks = updatedBlocks) to total
    }

    fun countWordsAndChars(doc: RichDocDocument): Pair<Int, Int> {
        val plain = doc.toPlainReadableText()
        val words = plain.trim().split(Regex("\\s+")).count { it.isNotBlank() }
        return words to plain.length
    }
}

private val TEXT_COLOR_SWATCHES = listOf<Pair<String, Long?>>(
    "Default" to null,
    "Ink" to 0xFF0F172A,
    "Blue" to 0xFF2563EB,
    "Red" to 0xFFDC2626,
    "Green" to 0xFF059669,
    "Purple" to 0xFF7C3AED,
    "Slate" to 0xFF64748B
)

private val HIGHLIGHT_SWATCHES = listOf<Pair<String, Long?>>(
    "None" to null,
    "Yellow" to 0xFFFFF59D,
    "Mint" to 0xFFBBF7D0,
    "Sky" to 0xFFBAE6FD,
    "Rose" to 0xFFFECDD3
)

@Composable
fun WordCraftScreen(
    initialUri: Uri? = null,
    initialTemplate: OfflineDocTemplate? = null,
    onBack: () -> Unit,
    onShowMessage: (String) -> Unit,
    onDocumentSaved: (Uri, String) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var richDoc by remember(initialTemplate) {
        mutableStateOf(
            initialTemplate?.starterDocument ?: WordCraftRichEditorHelper.defaultDocument()
        )
    }
    var activeBlockId by remember(initialTemplate) {
        mutableStateOf(richDoc.blocks.firstOrNull()?.id)
    }

    val undoStack = remember { mutableStateListOf<RichDocDocument>() }
    val redoStack = remember { mutableStateListOf<RichDocDocument>() }

    var paperTheme by remember { mutableStateOf(WordPaperTheme.WHITE) }
    var reflowMode by remember { mutableStateOf(false) }
    var showFindReplace by remember { mutableStateOf(false) }
    var findQuery by remember { mutableStateOf("") }
    var replaceQuery by remember { mutableStateOf("") }
    var showColorBar by remember { mutableStateOf(false) }
    var showHighlightBar by remember { mutableStateOf(false) }
    var pendingTxtBytes by remember { mutableStateOf<ByteArray?>(null) }

    fun commitDoc(updated: RichDocDocument, pushUndo: Boolean = true) {
        if (pushUndo && updated != richDoc) {
            undoStack.add(richDoc)
            if (undoStack.size > 40) undoStack.removeAt(0)
            redoStack.clear()
        }
        richDoc = updated
        if (activeBlockId == null || updated.blocks.none { it.id == activeBlockId }) {
            activeBlockId = updated.blocks.firstOrNull()?.id
        }
    }

    LaunchedEffect(initialUri) {
        val u = initialUri ?: return@LaunchedEffect
        val displayName = u.lastPathSegment?.substringAfterLast('/') ?: "Document.docx"
        val loaded = withContext(Dispatchers.IO) {
            OfficeDocumentEngine.readRichDocument(context, u, displayName).getOrNull()
        }
        if (loaded != null) {
            richDoc = loaded
            activeBlockId = loaded.blocks.firstOrNull()?.id
            undoStack.clear()
            redoStack.clear()
        }
    }

    val openDocLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val displayName = uri.lastPathSegment?.substringAfterLast('/') ?: "Document.docx"
            val loaded = withContext(Dispatchers.IO) {
                OfficeDocumentEngine.readRichDocument(context, uri, displayName).getOrNull()
            }
            if (loaded != null) {
                commitDoc(loaded)
                activeBlockId = loaded.blocks.firstOrNull()?.id
                onShowMessage("Opened ${loaded.title}")
            } else {
                onShowMessage("Could not open selected document")
            }
        }
    }

    val saveTxtLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/plain")
    ) { uri ->
        val bytes = pendingTxtBytes
        pendingTxtBytes = null
        if (uri != null && bytes != null) {
            scope.launch {
                val res = withContext(Dispatchers.IO) {
                    runCatching { context.contentResolver.openOutputStream(uri)?.use { it.write(bytes) } }
                }
                onShowMessage(if (res.isSuccess) "Saved plain text document" else "Save failed")
            }
        }
    }

    val activeBlock = richDoc.blocks.firstOrNull { it.id == activeBlockId } ?: richDoc.blocks.firstOrNull()
    val activeStyle = activeBlock?.spans?.firstOrNull()?.style ?: RichSpanStyle()
    val (wordCount, charCount) = remember(richDoc) { WordCraftRichEditorHelper.countWordsAndChars(richDoc) }
    val matchCount = remember(richDoc, findQuery) { WordCraftRichEditorHelper.countMatches(richDoc, findQuery) }

    Surface(
        modifier = modifier
            .fillMaxSize()
            .testTag("word_craft_screen"),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            OneCraftSubScreenHeader(
                title = "WordCraft Writer",
                subtitle = "$wordCount words • $charCount chars • Offline WYSIWYG .docx / .pdf",
                onBack = onBack,
                backTestTag = "word_craft_back_btn"
            )

            // Document Title + Undo / Redo / Find / Open
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = richDoc.title,
                    onValueChange = { commitDoc(richDoc.copy(title = it), pushUndo = false) },
                    label = { Text("Document Title") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = {
                        if (undoStack.isNotEmpty()) {
                            redoStack.add(richDoc)
                            richDoc = undoStack.removeAt(undoStack.lastIndex)
                        }
                    },
                    enabled = undoStack.isNotEmpty(),
                    modifier = Modifier.testTag("wordcraft_undo_btn")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = "Undo")
                }
                IconButton(
                    onClick = {
                        if (redoStack.isNotEmpty()) {
                            undoStack.add(richDoc)
                            richDoc = redoStack.removeAt(redoStack.lastIndex)
                        }
                    },
                    enabled = redoStack.isNotEmpty(),
                    modifier = Modifier.testTag("wordcraft_redo_btn")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Redo, contentDescription = "Redo")
                }
                IconButton(
                    onClick = { showFindReplace = !showFindReplace },
                    modifier = Modifier.testTag("wordcraft_find_btn")
                ) {
                    Icon(Icons.Rounded.FindReplace, contentDescription = "Find and replace")
                }
                IconButton(
                    onClick = {
                        openDocLauncher.launch(
                            arrayOf(
                                "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                                "application/rtf",
                                "text/*",
                                "application/octet-stream"
                            )
                        )
                    },
                    modifier = Modifier.testTag("wordcraft_open_btn")
                ) {
                    Icon(Icons.Rounded.FolderOpen, contentDescription = "Open document")
                }
            }

            // Expandable Find & Replace Panel
            AnimatedVisibility(visible = showFindReplace) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 4.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedTextField(
                                value = findQuery,
                                onValueChange = { findQuery = it },
                                label = { Text("Find ($matchCount)") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = replaceQuery,
                                onValueChange = { replaceQuery = it },
                                label = { Text("Replace") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedButton(
                                onClick = {
                                    val firstMatchBlock = richDoc.blocks.firstOrNull { b ->
                                        b.plainText().contains(findQuery, ignoreCase = true)
                                    }
                                    if (firstMatchBlock != null) {
                                        activeBlockId = firstMatchBlock.id
                                        onShowMessage("Focused matching block")
                                    }
                                },
                                enabled = matchCount > 0,
                                shape = CircleShape
                            ) { Text("Jump Match") }
                            Button(
                                onClick = {
                                    val (updated, count) = WordCraftRichEditorHelper.findAndReplaceAll(richDoc, findQuery, replaceQuery)
                                    commitDoc(updated)
                                    onShowMessage("Replaced $count occurrence(s)")
                                },
                                enabled = matchCount > 0,
                                shape = CircleShape
                            ) { Text("Replace All") }
                            Spacer(Modifier.weight(1f))
                            IconButton(onClick = { showFindReplace = false }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Close Find")
                            }
                        }
                    }
                }
            }

            // Full-Label WYSIWYG Formatting Bar (generous padding, zero clipped labels)
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    WysiwygToolbarChip(
                        label = if (reflowMode) "Edit Canvas" else "Mobile Reflow",
                        selected = reflowMode,
                        testTag = "wordcraft_reflow_toggle",
                        onClick = { reflowMode = !reflowMode }
                    )
                }
                item {
                    WysiwygToolbarChip(
                        label = "Paper: ${paperTheme.label}",
                        selected = paperTheme != WordPaperTheme.WHITE,
                        testTag = "wordcraft_paper_chip",
                        onClick = {
                            val values = WordPaperTheme.entries
                            paperTheme = values[(paperTheme.ordinal + 1) % values.size]
                        }
                    )
                }
                // Inline styles
                item {
                    WysiwygToolbarChip(
                        label = "Bold",
                        selected = activeStyle.bold,
                        testTag = "wordcraft_fmt_bold",
                        onClick = {
                            activeBlock?.let { b ->
                                commitDoc(WordCraftRichEditorHelper.toggleStyleOnBlock(richDoc, b.id) { it.copy(bold = !it.bold) })
                            }
                        }
                    )
                }
                item {
                    WysiwygToolbarChip(
                        label = "Italic",
                        selected = activeStyle.italic,
                        testTag = "wordcraft_fmt_italic",
                        onClick = {
                            activeBlock?.let { b ->
                                commitDoc(WordCraftRichEditorHelper.toggleStyleOnBlock(richDoc, b.id) { it.copy(italic = !it.italic) })
                            }
                        }
                    )
                }
                item {
                    WysiwygToolbarChip(
                        label = "Underline",
                        selected = activeStyle.underline,
                        testTag = "wordcraft_fmt_underline",
                        onClick = {
                            activeBlock?.let { b ->
                                commitDoc(WordCraftRichEditorHelper.toggleStyleOnBlock(richDoc, b.id) { it.copy(underline = !it.underline) })
                            }
                        }
                    )
                }
                item {
                    WysiwygToolbarChip(
                        label = "Strikethrough",
                        selected = activeStyle.strikethrough,
                        testTag = "wordcraft_fmt_strike",
                        onClick = {
                            activeBlock?.let { b ->
                                commitDoc(WordCraftRichEditorHelper.toggleStyleOnBlock(richDoc, b.id) { it.copy(strikethrough = !it.strikethrough) })
                            }
                        }
                    )
                }
                // Colors
                item {
                    WysiwygToolbarChip(
                        label = "Text Color",
                        selected = showColorBar || activeStyle.textColorHex != null,
                        testTag = "wordcraft_fmt_color",
                        onClick = {
                            showColorBar = !showColorBar
                            if (showColorBar) showHighlightBar = false
                        }
                    )
                }
                item {
                    WysiwygToolbarChip(
                        label = "Highlight",
                        selected = showHighlightBar || activeStyle.highlightColorHex != null,
                        testTag = "wordcraft_fmt_highlight",
                        onClick = {
                            showHighlightBar = !showHighlightBar
                            if (showHighlightBar) showColorBar = false
                        }
                    )
                }
                // Heading & Paragraph styles
                listOf(
                    RichBlockType.TITLE,
                    RichBlockType.H1,
                    RichBlockType.H2,
                    RichBlockType.H3,
                    RichBlockType.PARAGRAPH,
                    RichBlockType.BULLET,
                    RichBlockType.NUMBERED,
                    RichBlockType.CHECKLIST
                ).forEach { blockType ->
                    item {
                        WysiwygToolbarChip(
                            label = blockType.label,
                            selected = activeBlock?.type == blockType,
                            testTag = "wordcraft_block_${blockType.name.lowercase()}",
                            onClick = {
                                activeBlock?.let { b ->
                                    commitDoc(WordCraftRichEditorHelper.applyBlockType(richDoc, b.id, blockType))
                                }
                            }
                        )
                    }
                }
                // Insert Table
                item {
                    WysiwygToolbarChip(
                        label = "Insert Table",
                        selected = activeBlock?.type == RichBlockType.TABLE,
                        testTag = "wordcraft_insert_table",
                        onClick = {
                            val newTable = RichDocBlock(
                                type = RichBlockType.TABLE,
                                tableRows = listOf(
                                    listOf("Column 1", "Column 2", "Column 3"),
                                    listOf("Item A", "Value", "Notes")
                                )
                            )
                            commitDoc(WordCraftRichEditorHelper.insertBlockAfter(richDoc, activeBlock?.id, newTable))
                            activeBlockId = newTable.id
                        }
                    )
                }
                // Alignments
                DocTextAlign.entries.forEach { align ->
                    item {
                        WysiwygToolbarChip(
                            label = align.label,
                            selected = activeBlock?.alignment == align,
                            testTag = "wordcraft_align_${align.name.lowercase()}",
                            onClick = {
                                activeBlock?.let { b ->
                                    commitDoc(WordCraftRichEditorHelper.setAlignment(richDoc, b.id, align))
                                }
                            }
                        )
                    }
                }
            }

            // Swatch Bars for Text Color & Highlight
            AnimatedVisibility(visible = showColorBar) {
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    itemsIndexed(TEXT_COLOR_SWATCHES) { _, (name, hex) ->
                        val isSelected = activeStyle.textColorHex == hex
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                activeBlock?.let { b ->
                                    commitDoc(WordCraftRichEditorHelper.toggleStyleOnBlock(richDoc, b.id) { it.copy(textColorHex = hex) })
                                }
                            },
                            leadingIcon = {
                                Box(
                                    modifier = Modifier
                                        .size(14.dp)
                                        .clip(CircleShape)
                                        .background(hex?.let { Color(it) } ?: paperTheme.inkColor)
                                        .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                                )
                            },
                            label = { Text(name, maxLines = 1, softWrap = false) }
                        )
                    }
                }
            }

            AnimatedVisibility(visible = showHighlightBar) {
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    itemsIndexed(HIGHLIGHT_SWATCHES) { _, (name, hex) ->
                        val isSelected = activeStyle.highlightColorHex == hex
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                activeBlock?.let { b ->
                                    commitDoc(WordCraftRichEditorHelper.toggleStyleOnBlock(richDoc, b.id) { it.copy(highlightColorHex = hex) })
                                }
                            },
                            leadingIcon = {
                                Box(
                                    modifier = Modifier
                                        .size(14.dp)
                                        .clip(CircleShape)
                                        .background(hex?.let { Color(it) } ?: Color.Transparent)
                                        .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                                )
                            },
                            label = { Text(name, maxLines = 1, softWrap = false) }
                        )
                    }
                }
            }

            // Document Canvas (Live Visual WYSIWYG vs Mobile Reflow Reader)
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = paperTheme.bgColor,
                border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.glassBorderColor()),
                shadowElevation = 2.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 14.dp, vertical = 6.dp)
            ) {
                if (reflowMode) {
                    WysiwygReflowReader(
                        doc = richDoc,
                        paperTheme = paperTheme,
                        onToggleChecklist = { blockId ->
                            commitDoc(WordCraftRichEditorHelper.toggleChecklist(richDoc, blockId))
                        }
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("wordcraft_wysiwyg_canvas"),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        var numberedSeq = 0
                        itemsIndexed(richDoc.blocks, key = { _, b -> b.id }) { _, block ->
                            val seqNumber = if (block.type == RichBlockType.NUMBERED) {
                                numberedSeq += 1
                                numberedSeq
                            } else {
                                numberedSeq = 0
                                0
                            }
                            val isActive = block.id == activeBlockId
                            WysiwygEditableBlockCard(
                                block = block,
                                seqNumber = seqNumber,
                                isActive = isActive,
                                paperTheme = paperTheme,
                                onFocus = { activeBlockId = block.id },
                                onTextChange = { newText ->
                                    commitDoc(WordCraftRichEditorHelper.updateBlockText(richDoc, block.id, newText))
                                },
                                onToggleCheck = {
                                    commitDoc(WordCraftRichEditorHelper.toggleChecklist(richDoc, block.id))
                                },
                                onAddBlockBelow = {
                                    val nextType = when (block.type) {
                                        RichBlockType.BULLET -> RichBlockType.BULLET
                                        RichBlockType.NUMBERED -> RichBlockType.NUMBERED
                                        RichBlockType.CHECKLIST -> RichBlockType.CHECKLIST
                                        else -> RichBlockType.PARAGRAPH
                                    }
                                    val newB = RichDocBlock(type = nextType, spans = listOf(RichDocSpan("")))
                                    commitDoc(WordCraftRichEditorHelper.insertBlockAfter(richDoc, block.id, newB))
                                    activeBlockId = newB.id
                                },
                                onDeleteBlock = {
                                    commitDoc(WordCraftRichEditorHelper.removeBlock(richDoc, block.id))
                                },
                                onUpdateCell = { r, c, v ->
                                    commitDoc(WordCraftRichEditorHelper.updateTableCell(richDoc, block.id, r, c, v))
                                },
                                onAddRow = {
                                    commitDoc(WordCraftRichEditorHelper.addTableRow(richDoc, block.id))
                                },
                                onAddCol = {
                                    commitDoc(WordCraftRichEditorHelper.addTableColumn(richDoc, block.id))
                                }
                            )
                        }

                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        val next = RichDocBlock(type = RichBlockType.PARAGRAPH, spans = listOf(RichDocSpan("")))
                                        commitDoc(WordCraftRichEditorHelper.insertBlockAfter(richDoc, richDoc.blocks.lastOrNull()?.id, next))
                                        activeBlockId = next.id
                                    },
                                    shape = CircleShape,
                                    modifier = Modifier.testTag("wordcraft_add_paragraph_btn")
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Add Paragraph", maxLines = 1)
                                }
                                OutlinedButton(
                                    onClick = {
                                        val next = RichDocBlock(type = RichBlockType.CHECKLIST, spans = listOf(RichDocSpan("")))
                                        commitDoc(WordCraftRichEditorHelper.insertBlockAfter(richDoc, richDoc.blocks.lastOrNull()?.id, next))
                                        activeBlockId = next.id
                                    },
                                    shape = CircleShape
                                ) {
                                    Icon(Icons.Rounded.CheckBoxOutlineBlank, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Add Task", maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }

            // Bottom Export Row (.docx, .pdf, .txt)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        scope.launch {
                            val safe = OneCraftCoreBridge.sanitizeFilename(richDoc.title).ifBlank { "OneCraft_Doc" }
                            val fileName = "$safe.docx"
                            val res = withContext(Dispatchers.IO) {
                                val bytes = OfficeDocumentEngine.writeRichDocxBytes(richDoc)
                                OneCraftStorageExporter.saveBytesToDocuments(
                                    context, fileName, DocumentRepository.mimeForExtension("docx"), bytes
                                )
                            }
                            res.onSuccess { uri ->
                                onDocumentSaved(uri, fileName)
                                onShowMessage("Saved $fileName to Documents/OneCraft")
                            }.onFailure {
                                onShowMessage("DOCX save failed: ${it.message}")
                            }
                        }
                    },
                    shape = CircleShape,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("wordcraft_export_docx_btn")
                ) {
                    Icon(Icons.Rounded.SaveAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Save .docx", maxLines = 1)
                }

                OutlinedButton(
                    onClick = {
                        scope.launch {
                            val safe = OneCraftCoreBridge.sanitizeFilename(richDoc.title).ifBlank { "OneCraft_Doc" }
                            val fileName = "$safe.pdf"
                            val res = withContext(Dispatchers.IO) {
                                val pdfBytes = OfficeDocumentEngine.renderRichDocToPdfBytes(richDoc)
                                OneCraftStorageExporter.saveBytesToDocuments(context, fileName, "application/pdf", pdfBytes)
                            }
                            res.onSuccess { uri ->
                                onDocumentSaved(uri, fileName)
                                onShowMessage("Saved $fileName to Documents/OneCraft")
                            }.onFailure {
                                onShowMessage("PDF export failed: ${it.message}")
                            }
                        }
                    },
                    shape = CircleShape,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("wordcraft_export_pdf_btn")
                ) {
                    Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Export .pdf", maxLines = 1)
                }

                OutlinedButton(
                    onClick = {
                        val safe = OneCraftCoreBridge.sanitizeFilename(richDoc.title).ifBlank { "OneCraft_Doc" }
                        pendingTxtBytes = richDoc.toPlainReadableText().toByteArray(Charsets.UTF_8)
                        saveTxtLauncher.launch("$safe.txt")
                    },
                    shape = CircleShape,
                    modifier = Modifier.testTag("wordcraft_export_txt_btn")
                ) {
                    Text(".txt", maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun WysiwygToolbarChip(
    label: String,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(
            width = if (selected) 1.2.dp else 0.5.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.glassBorderColor()
        ),
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .testTag(testTag)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            ),
            color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
        )
    }
}

@Composable
private fun WysiwygEditableBlockCard(
    block: RichDocBlock,
    seqNumber: Int,
    isActive: Boolean,
    paperTheme: WordPaperTheme,
    onFocus: () -> Unit,
    onTextChange: (String) -> Unit,
    onToggleCheck: () -> Unit,
    onAddBlockBelow: () -> Unit,
    onDeleteBlock: () -> Unit,
    onUpdateCell: (Int, Int, String) -> Unit,
    onAddRow: () -> Unit,
    onAddCol: () -> Unit
) {
    val activeBorder = if (isActive) {
        BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
    } else null

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = Color.Transparent,
        border = activeBorder,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onFocus() }
    ) {
        Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)) {
            if (block.type == RichBlockType.TABLE) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    block.tableRows.forEachIndexed { rIdx, row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            row.forEachIndexed { cIdx, cellValue ->
                                val isHeader = rIdx == 0
                                Box(
                                    modifier = Modifier
                                        .width(120.dp)
                                        .background(
                                            if (isHeader) MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                                            else Color.Transparent
                                        )
                                        .border(0.75.dp, paperTheme.secondaryInkColor.copy(alpha = 0.45f))
                                        .padding(horizontal = 8.dp, vertical = 6.dp)
                                ) {
                                    BasicTextField(
                                        value = cellValue,
                                        onValueChange = { onUpdateCell(rIdx, cIdx, it) },
                                        textStyle = TextStyle(
                                            color = paperTheme.inkColor,
                                            fontSize = 13.sp,
                                            fontWeight = if (isHeader) FontWeight.Bold else FontWeight.Normal
                                        ),
                                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .onFocusChanged { if (it.isFocused) onFocus() }
                                    )
                                }
                            }
                        }
                    }
                }
                if (isActive) {
                    Row(
                        modifier = Modifier.padding(top = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(onClick = onAddRow) { Text("+ Row") }
                        TextButton(onClick = onAddCol) { Text("+ Col") }
                        Spacer(Modifier.weight(1f))
                        IconButton(onClick = onDeleteBlock, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete Table", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            } else {
                val style = block.spans.firstOrNull()?.style ?: RichSpanStyle()
                val fontSize = when (block.type) {
                    RichBlockType.TITLE -> 23.sp
                    RichBlockType.H1 -> 20.sp
                    RichBlockType.H2 -> 17.sp
                    RichBlockType.H3 -> 15.sp
                    else -> 14.5.sp
                }
                val baseBold = block.type in setOf(RichBlockType.TITLE, RichBlockType.H1, RichBlockType.H2, RichBlockType.H3)
                val fontWeight = if (style.bold || baseBold) FontWeight.Bold else FontWeight.Normal
                val fontStyle = if (style.italic) FontStyle.Italic else FontStyle.Normal
                val textDecoration = when {
                    style.underline && style.strikethrough -> TextDecoration.combine(listOf(TextDecoration.Underline, TextDecoration.LineThrough))
                    style.underline -> TextDecoration.Underline
                    style.strikethrough || (block.type == RichBlockType.CHECKLIST && block.checked) -> TextDecoration.LineThrough
                    else -> TextDecoration.None
                }
                val textColor = style.textColorHex?.let { Color(it) } ?: paperTheme.inkColor
                val hlColor = style.highlightColorHex?.let { Color(it) } ?: Color.Transparent
                val textAlign = when (block.alignment) {
                    DocTextAlign.CENTER -> TextAlign.Center
                    DocTextAlign.RIGHT -> TextAlign.End
                    DocTextAlign.JUSTIFY -> TextAlign.Justify
                    DocTextAlign.LEFT -> TextAlign.Start
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    when (block.type) {
                        RichBlockType.BULLET -> {
                            Text(
                                "•",
                                fontSize = fontSize,
                                fontWeight = FontWeight.Bold,
                                color = paperTheme.inkColor,
                                modifier = Modifier.padding(top = 2.dp, start = 4.dp)
                            )
                        }
                        RichBlockType.NUMBERED -> {
                            Text(
                                "$seqNumber.",
                                fontSize = fontSize,
                                fontWeight = FontWeight.Bold,
                                color = paperTheme.inkColor,
                                modifier = Modifier.padding(top = 2.dp, start = 2.dp)
                            )
                        }
                        RichBlockType.CHECKLIST -> {
                            IconButton(
                                onClick = onToggleCheck,
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(
                                    imageVector = if (block.checked) Icons.Rounded.CheckBox else Icons.Rounded.CheckBoxOutlineBlank,
                                    contentDescription = if (block.checked) "Checked" else "Unchecked",
                                    tint = if (block.checked) MaterialTheme.colorScheme.primary else paperTheme.secondaryInkColor,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        else -> Unit
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .background(hlColor, RoundedCornerShape(4.dp))
                            .padding(vertical = 2.dp, horizontal = 2.dp)
                    ) {
                        val value = block.plainText()
                        if (value.isEmpty()) {
                            Text(
                                text = when (block.type) {
                                    RichBlockType.TITLE -> "Document Title"
                                    RichBlockType.H1, RichBlockType.H2, RichBlockType.H3 -> "${block.type.label} Heading"
                                    RichBlockType.CHECKLIST -> "Action item..."
                                    else -> "Write text here..."
                                },
                                color = paperTheme.secondaryInkColor.copy(alpha = 0.55f),
                                fontSize = fontSize,
                                fontWeight = fontWeight,
                                fontStyle = fontStyle
                            )
                        }
                        BasicTextField(
                            value = value,
                            onValueChange = onTextChange,
                            textStyle = TextStyle(
                                color = textColor,
                                fontSize = fontSize,
                                fontWeight = fontWeight,
                                fontStyle = fontStyle,
                                textDecoration = textDecoration,
                                textAlign = textAlign,
                                lineHeight = (fontSize.value * 1.38f).sp
                            ),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .onFocusChanged { if (it.isFocused) onFocus() }
                        )
                    }

                    if (isActive) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = onAddBlockBelow, modifier = Modifier.size(26.dp)) {
                                Icon(Icons.Rounded.Add, contentDescription = "Insert block below", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                            }
                            IconButton(onClick = onDeleteBlock, modifier = Modifier.size(26.dp)) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove block", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WysiwygReflowReader(
    doc: RichDocDocument,
    paperTheme: WordPaperTheme,
    onToggleChecklist: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = doc.title,
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
            color = paperTheme.inkColor
        )
        HorizontalDivider(color = paperTheme.secondaryInkColor.copy(alpha = 0.2f))

        var numSeq = 0
        doc.blocks.forEach { block ->
            if (block.type == RichBlockType.NUMBERED) numSeq += 1 else numSeq = 0
            if (block.type == RichBlockType.TABLE) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(0.75.dp, paperTheme.secondaryInkColor.copy(alpha = 0.4f), RoundedCornerShape(6.dp))
                ) {
                    block.tableRows.forEachIndexed { rIdx, row ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(if (rIdx == 0) MaterialTheme.colorScheme.primary.copy(alpha = 0.1f) else Color.Transparent)
                        ) {
                            row.forEach { cell ->
                                Text(
                                    text = cell,
                                    color = paperTheme.inkColor,
                                    fontWeight = if (rIdx == 0) FontWeight.Bold else FontWeight.Normal,
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(8.dp)
                                )
                            }
                        }
                        if (rIdx < block.tableRows.lastIndex) {
                            HorizontalDivider(color = paperTheme.secondaryInkColor.copy(alpha = 0.2f))
                        }
                    }
                }
            } else {
                val baseStyle = when (block.type) {
                    RichBlockType.TITLE -> MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold)
                    RichBlockType.H1 -> MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                    RichBlockType.H2 -> MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    RichBlockType.H3 -> MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                    else -> MaterialTheme.typography.bodyLarge
                }
                val align = when (block.alignment) {
                    DocTextAlign.CENTER -> TextAlign.Center
                    DocTextAlign.RIGHT -> TextAlign.End
                    DocTextAlign.JUSTIFY -> TextAlign.Justify
                    DocTextAlign.LEFT -> TextAlign.Start
                }
                val annotated = buildAnnotatedString {
                    when (block.type) {
                        RichBlockType.BULLET -> append("•  ")
                        RichBlockType.NUMBERED -> append("$numSeq.  ")
                        else -> Unit
                    }
                    block.spans.forEach { sp ->
                        val dec = when {
                            sp.style.underline && sp.style.strikethrough ->
                                TextDecoration.combine(listOf(TextDecoration.Underline, TextDecoration.LineThrough))
                            sp.style.underline -> TextDecoration.Underline
                            sp.style.strikethrough || (block.type == RichBlockType.CHECKLIST && block.checked) ->
                                TextDecoration.LineThrough
                            else -> TextDecoration.None
                        }
                        withStyle(
                            SpanStyle(
                                color = sp.style.textColorHex?.let { Color(it) } ?: paperTheme.inkColor,
                                background = sp.style.highlightColorHex?.let { Color(it) } ?: Color.Unspecified,
                                fontWeight = if (sp.style.bold) FontWeight.Bold else null,
                                fontStyle = if (sp.style.italic) FontStyle.Italic else null,
                                textDecoration = dec
                            )
                        ) {
                            append(sp.text)
                        }
                    }
                }
                if (block.type == RichBlockType.CHECKLIST) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onToggleChecklist(block.id) },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = if (block.checked) Icons.Rounded.CheckBox else Icons.Rounded.CheckBoxOutlineBlank,
                            contentDescription = null,
                            tint = if (block.checked) MaterialTheme.colorScheme.primary else paperTheme.secondaryInkColor
                        )
                        Text(text = annotated, style = baseStyle, textAlign = align)
                    }
                } else {
                    Text(
                        text = annotated,
                        style = baseStyle,
                        textAlign = align,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}
