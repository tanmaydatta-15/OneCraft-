/*
 * OneCraft — Unified Offline-First Media & Creative Suite
 * Copyright (C) 2025-2026 Tanmay Datta
 * GridCraft Spreadsheet & Data Grid supporting CSV / TSV / XLSX import,
 * full formula evaluation (=SUM, =AVERAGE/=AVG, =MIN, =MAX, =COUNT, =IF, arithmetic),
 * automatic numeric column detection, Bar / Line / Pie charts, and SAF CSV export.
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.tanmaydatta.onecraft.ui.studio

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.ShowChart
import androidx.compose.material.icons.rounded.SortByAlpha
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tanmaydatta.onecraft.docs.DocumentRepository
import com.tanmaydatta.onecraft.docs.OfficeDocumentEngine
import com.tanmaydatta.onecraft.ui.component.OneCraftSubScreenHeader
import com.tanmaydatta.onecraft.ui.theme.TabularMonoTextStyle
import com.tanmaydatta.onecraft.ui.theme.glassBorderColor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import java.util.zip.ZipInputStream

enum class GridChartType(val label: String) {
    BAR("Bar"),
    LINE("Line"),
    PIE("Pie")
}

private val ChartPalette = listOf(
    Color(0xFF30D158),
    Color(0xFF0A84FF),
    Color(0xFFFF9F0A),
    Color(0xFFFF453A),
    Color(0xFFBF5AF2),
    Color(0xFF64D2FF),
    Color(0xFFFFD60A)
)

/**
 * Pure Kotlin spreadsheet formula evaluator & automatic numeric column detector
 * (unit-tested directly without Android framework dependencies).
 */
object GridCraftEngine {

    fun colLabel(index: Int): String {
        var c = index + 1
        val sb = StringBuilder()
        while (c > 0) {
            val rem = (c - 1) % 26
            sb.append(('A'.code + rem).toChar())
            c = (c - 1) / 26
        }
        return sb.reverse().toString()
    }

    fun colIndex(label: String): Int {
        var result = 0
        for (ch in label.uppercase(Locale.US)) {
            if (ch in 'A'..'Z') {
                result = result * 26 + (ch - 'A' + 1)
            }
        }
        return (result - 1).coerceAtLeast(0)
    }

    fun buildNumericMap(rows: List<List<String>>): Map<String, Double> {
        val map = linkedMapOf<String, Double>()
        rows.forEachIndexed { rIdx, row ->
            row.forEachIndexed { cIdx, raw ->
                val trimmed = raw.trim()
                if (!trimmed.startsWith("=")) {
                    trimmed.toDoubleOrNull()?.let { num ->
                        map["${colLabel(cIdx)}${rIdx + 1}"] = num
                    }
                }
            }
        }
        // Two passes resolve dependent formulas (e.g. =IF(B5>50,1,0) referencing =SUM(B2:B4))
        repeat(2) {
            rows.forEachIndexed { rIdx, row ->
                row.forEachIndexed { cIdx, raw ->
                    val trimmed = raw.trim()
                    if (trimmed.startsWith("=")) {
                        evaluateFormula(trimmed, map)?.let { v ->
                            map["${colLabel(cIdx)}${rIdx + 1}"] = v
                        }
                    }
                }
            }
        }
        return map
    }

    fun evaluateFormula(raw: String, cellMap: Map<String, Double>): Double? {
        val trimmed = raw.trim()
        if (!trimmed.startsWith("=")) return trimmed.toDoubleOrNull()
        val expr = trimmed.removePrefix("=").trim()
        if (expr.isBlank()) return null

        val upper = expr.uppercase(Locale.US)
        val fnMatch = Regex("""^([A-Z]+)\((.*)\)$""").matchEntire(upper)
        if (fnMatch != null) {
            val fnName = fnMatch.groupValues[1]
            val inner = fnMatch.groupValues[2].trim()
            return when (fnName) {
                "SUM" -> resolveNumericArgs(inner, cellMap).sum()
                "AVERAGE", "AVG" -> {
                    val vals = resolveNumericArgs(inner, cellMap)
                    if (vals.isEmpty()) 0.0 else vals.average()
                }
                "MIN" -> resolveNumericArgs(inner, cellMap).minOrNull() ?: 0.0
                "MAX" -> resolveNumericArgs(inner, cellMap).maxOrNull() ?: 0.0
                "COUNT" -> resolveNumericArgs(inner, cellMap).size.toDouble()
                "IF" -> evaluateIf(inner, cellMap)
                else -> evaluateArithmetic(upper, cellMap)
            }
        }
        return evaluateArithmetic(upper, cellMap)
    }

    /**
     * Automatically scans evaluated cell values across all columns (skipping the header row)
     * and returns every column index containing at least one valid numeric value.
     */
    fun detectNumericColumns(rows: List<List<String>>, numericMap: Map<String, Double>): List<Int> {
        if (rows.isEmpty()) return emptyList()
        val maxCols = rows.maxOfOrNull { it.size } ?: 0
        val startRow = if (rows.size > 1) 1 else 0
        val numericCols = mutableListOf<Int>()
        for (c in 0 until maxCols) {
            var count = 0
            for (r in startRow until rows.size) {
                val raw = rows[r].getOrNull(c)?.trim().orEmpty()
                val key = "${colLabel(c)}${r + 1}"
                val value = numericMap[key] ?: raw.toDoubleOrNull()
                if (value != null) count++
            }
            if (count > 0) numericCols += c
        }
        return numericCols
    }

    fun formatValue(raw: String, numericMap: Map<String, Double>): String {
        val trimmed = raw.trim()
        if (!trimmed.startsWith("=")) return raw
        val evaluated = evaluateFormula(trimmed, numericMap)
        return if (evaluated != null) {
            if (evaluated == evaluated.toLong().toDouble()) evaluated.toLong().toString()
            else String.format(Locale.US, "%.2f", evaluated)
        } else {
            "#ERR"
        }
    }

    private fun resolveNumericArgs(argsRaw: String, cellMap: Map<String, Double>): List<Double> {
        val out = mutableListOf<Double>()
        argsRaw.split(',').forEach { part ->
            val token = part.trim()
            if (token.contains(':')) {
                val bounds = token.split(':')
                if (bounds.size == 2) {
                    out += expandRange(bounds[0].trim(), bounds[1].trim(), cellMap)
                }
            } else {
                evaluateArithmetic(token, cellMap)?.let { out += it }
            }
        }
        return out
    }

    private fun expandRange(startRef: String, endRef: String, cellMap: Map<String, Double>): List<Double> {
        val refRegex = Regex("""^([A-Z]+)(\d+)$""")
        val m1 = refRegex.matchEntire(startRef) ?: return emptyList()
        val m2 = refRegex.matchEntire(endRef) ?: return emptyList()
        val c1 = colIndex(m1.groupValues[1])
        val r1 = m1.groupValues[2].toIntOrNull() ?: return emptyList()
        val c2 = colIndex(m2.groupValues[1])
        val r2 = m2.groupValues[2].toIntOrNull() ?: return emptyList()
        val out = mutableListOf<Double>()
        for (r in minOf(r1, r2)..maxOf(r1, r2)) {
            for (c in minOf(c1, c2)..maxOf(c1, c2)) {
                cellMap["${colLabel(c)}$r"]?.let { out += it }
            }
        }
        return out
    }

    private fun evaluateIf(inner: String, cellMap: Map<String, Double>): Double? {
        val parts = inner.split(',').map { it.trim() }
        if (parts.size < 3) return null
        val cond = parts[0]
        val ops = listOf(">=", "<=", "!=", "=", ">", "<")
        val op = ops.firstOrNull { cond.contains(it) } ?: return null
        val leftStr = cond.substringBefore(op).trim()
        val rightStr = cond.substringAfter(op).trim()
        val left = evaluateArithmetic(leftStr, cellMap) ?: return null
        val right = evaluateArithmetic(rightStr, cellMap) ?: return null
        val passed = when (op) {
            ">=" -> left >= right
            "<=" -> left <= right
            "!=" -> left != right
            "=" -> left == right
            ">" -> left > right
            "<" -> left < right
            else -> false
        }
        return evaluateArithmetic(if (passed) parts[1] else parts[2], cellMap)
    }

    private fun evaluateArithmetic(exprRaw: String, cellMap: Map<String, Double>): Double? {
        val replaced = Regex("""[A-Z]+\d+""").replace(exprRaw.trim()) { match ->
            (cellMap[match.value] ?: 0.0).toString()
        }.replace(" ", "")
        if (replaced.isBlank()) return null
        return runCatching {
            val parser = object {
                var pos = 0

                fun parseExpr(): Double {
                    var v = parseTerm()
                    while (pos < replaced.length && (replaced[pos] == '+' || replaced[pos] == '-')) {
                        val op = replaced[pos++]
                        val rhs = parseTerm()
                        v = if (op == '+') v + rhs else v - rhs
                    }
                    return v
                }

                fun parseTerm(): Double {
                    var v = parseFactor()
                    while (pos < replaced.length && (replaced[pos] == '*' || replaced[pos] == '/')) {
                        val op = replaced[pos++]
                        val rhs = parseFactor()
                        v = if (op == '*') v * rhs else if (rhs != 0.0) v / rhs else 0.0
                    }
                    return v
                }

                fun parseFactor(): Double {
                    if (pos < replaced.length && replaced[pos] == '-') {
                        pos++
                        return -parseFactor()
                    }
                    if (pos < replaced.length && replaced[pos] == '+') {
                        pos++
                        return parseFactor()
                    }
                    if (pos < replaced.length && replaced[pos] == '(') {
                        pos++
                        val v = parseExpr()
                        if (pos < replaced.length && replaced[pos] == ')') pos++
                        return v
                    }
                    val start = pos
                    while (pos < replaced.length && (replaced[pos].isDigit() || replaced[pos] == '.')) {
                        pos++
                    }
                    return replaced.substring(start, pos).toDouble()
                }
            }
            val result = parser.parseExpr()
            if (parser.pos != replaced.length) null else result
        }.getOrNull()
    }
}

@Composable
fun GridCraftScreen(
    initialUri: Uri? = null,
    onBack: () -> Unit,
    onShowMessage: (String) -> Unit,
    onDocumentSaved: (Uri, String) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val rows = remember {
        mutableStateListOf(
            mutableListOf("Track / Asset", "Size MB", "Bitrate", "Status"),
            mutableListOf("Master Mix", "42.5", "1411", "FLAC"),
            mutableListOf("AV1 Clip", "18.2", "3200", "AV1"),
            mutableListOf("Photo Batch", "6.8", "85", "WebP"),
            mutableListOf("Total", "=SUM(B2:B4)", "=AVERAGE(C2:C4)", "=IF(B5>50,1,0)")
        )
    }

    var selectedRow by remember { mutableIntStateOf(4) }
    var selectedCol by remember { mutableIntStateOf(1) }
    var formulaText by remember { mutableStateOf(rows[4][1]) }
    var searchQuery by remember { mutableStateOf("") }
    var sortDescending by remember { mutableStateOf(false) }
    var showChart by remember { mutableStateOf(false) }
    var chartType by remember { mutableStateOf(GridChartType.BAR) }
    var chartColOverride by remember { mutableStateOf<Int?>(null) }
    var freezeHeaderRow by remember { mutableStateOf(true) }
    var cellAlignCenter by remember { mutableStateOf(false) }
    var pendingCsvBytes by remember { mutableStateOf<ByteArray?>(null) }

    fun loadUri(uri: Uri) {
        scope.launch {
            val parsed = withContext(Dispatchers.IO) {
                runCatching {
                    val mime = context.contentResolver.getType(uri).orEmpty()
                    val name = uri.lastPathSegment.orEmpty().lowercase(Locale.US)
                    val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                        ?: return@runCatching emptyList<MutableList<String>>()
                    val isXlsx = name.endsWith(".xlsx") || mime.contains("spreadsheetml")
                    OfficeDocumentEngine.readSpreadsheetBytes(bytes, isXlsx).map { it.toMutableList() }
                }.getOrDefault(emptyList())
            }
            if (parsed.isNotEmpty()) {
                val maxCols = parsed.maxOf { it.size }.coerceAtLeast(4)
                rows.clear()
                parsed.forEach { r ->
                    while (r.size < maxCols) r.add("")
                    rows.add(r)
                }
                selectedRow = 0
                selectedCol = 0
                chartColOverride = null
                formulaText = rows.firstOrNull()?.firstOrNull().orEmpty()
                onShowMessage("Loaded ${rows.size} rows into GridCraft")
            }
        }
    }

    LaunchedEffect(initialUri) {
        initialUri?.let { loadUri(it) }
    }

    val openCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let { loadUri(it) }
    }

    val saveCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        val bytes = pendingCsvBytes
        pendingCsvBytes = null
        if (uri != null && bytes != null) {
            scope.launch {
                val res = withContext(Dispatchers.IO) {
                    runCatching { context.contentResolver.openOutputStream(uri)?.use { it.write(bytes) } }
                }
                onShowMessage(if (res.isSuccess) "Exported CSV spreadsheet" else "CSV export failed")
            }
        }
    }

    val snapshotRows = rows.map { it.toList() }
    val numericMap = remember(snapshotRows) { GridCraftEngine.buildNumericMap(snapshotRows) }
    val numericCols = remember(snapshotRows, numericMap) {
        GridCraftEngine.detectNumericColumns(snapshotRows, numericMap)
    }

    // Auto-select a numeric column for chart rendering whenever Chart is opened
    val activeChartCol = remember(selectedCol, chartColOverride, numericCols) {
        when {
            chartColOverride != null && chartColOverride in numericCols -> chartColOverride!!
            selectedCol in numericCols -> selectedCol
            numericCols.isNotEmpty() -> numericCols.first()
            else -> selectedCol
        }
    }

    val colCount = rows.maxOfOrNull { it.size } ?: 4
    val hScroll = rememberScrollState()

    Surface(
        modifier = modifier
            .fillMaxSize()
            .testTag("grid_craft_screen"),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            OneCraftSubScreenHeader(
                title = "GridCraft Sheet",
                subtitle = "CSV / TSV / XLSX • Formulas (=SUM/AVG/IF) • Bar, Line & Pie Charts",
                onBack = onBack,
                backTestTag = "grid_craft_back_btn"
            )

            // Action Controls
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                item {
                    OutlinedButton(
                        onClick = {
                            openCsvLauncher.launch(
                                arrayOf(
                                    "text/csv",
                                    "text/tab-separated-values",
                                    "text/comma-separated-values",
                                    "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                                    "*/*"
                                )
                            )
                        },
                        shape = CircleShape,
                        modifier = Modifier.testTag("gridcraft_open_btn")
                    ) {
                        Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Open")
                    }
                }
                item {
                    FilterChip(
                        selected = showChart,
                        onClick = { showChart = !showChart },
                        label = { Text("Chart") },
                        leadingIcon = { Icon(Icons.Rounded.BarChart, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        modifier = Modifier.testTag("gridcraft_chart_toggle")
                    )
                }
                item {
                    OutlinedButton(
                        onClick = {
                            if (rows.size > 2) {
                                val header = rows.first()
                                val body = rows.drop(1)
                                val sortedBody = if (sortDescending) {
                                    body.sortedByDescending { it.getOrNull(selectedCol).orEmpty().lowercase(Locale.US) }
                                } else {
                                    body.sortedBy { it.getOrNull(selectedCol).orEmpty().lowercase(Locale.US) }
                                }
                                sortDescending = !sortDescending
                                rows.clear()
                                rows.add(header)
                                rows.addAll(sortedBody)
                                onShowMessage("Sorted col ${GridCraftEngine.colLabel(selectedCol)} ${if (sortDescending) "A→Z" else "Z→A"}")
                            }
                        },
                        shape = CircleShape
                    ) {
                        Icon(Icons.Rounded.SortByAlpha, contentDescription = null, modifier = Modifier.size(16.dp))
                    }
                }
                item {
                    OutlinedButton(
                        onClick = { rows.add(MutableList(colCount) { "" }) },
                        shape = CircleShape
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text("Row")
                    }
                }
                item {
                    OutlinedButton(
                        onClick = {
                            rows.indices.forEach { idx ->
                                val copy = rows[idx].toMutableList()
                                copy.add(if (idx == 0) "Col ${GridCraftEngine.colLabel(copy.size)}" else "")
                                rows[idx] = copy
                            }
                        },
                        shape = CircleShape
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text("Col")
                    }
                }
                item {
                    FilterChip(
                        selected = freezeHeaderRow,
                        onClick = { freezeHeaderRow = !freezeHeaderRow },
                        label = { Text(if (freezeHeaderRow) "Header Frozen" else "Freeze Header") },
                        modifier = Modifier.testTag("gridcraft_freeze_header_chip")
                    )
                }
                item {
                    FilterChip(
                        selected = cellAlignCenter,
                        onClick = { cellAlignCenter = !cellAlignCenter },
                        label = { Text(if (cellAlignCenter) "Align: Center" else "Align: Left") }
                    )
                }
            }

            // Formula Bar & Cell Search
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = formulaText,
                    onValueChange = { updated ->
                        formulaText = updated
                        if (selectedRow in rows.indices && selectedCol in rows[selectedRow].indices) {
                            val copy = rows[selectedRow].toMutableList()
                            copy[selectedCol] = updated
                            rows[selectedRow] = copy
                        }
                    },
                    label = { Text("Cell ${GridCraftEngine.colLabel(selectedCol)}${selectedRow + 1} (fx)") },
                    singleLine = true,
                    modifier = Modifier.weight(1.4f).testTag("gridcraft_formula_input")
                )
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    label = { Text("Find") },
                    singleLine = true,
                    modifier = Modifier.weight(0.8f)
                )
            }

            // Live Chart Panel (Bar, Line, Pie) with automatic numeric column detection
            if (showChart) {
                val chartEntries = remember(snapshotRows, numericMap, activeChartCol) {
                    snapshotRows.drop(1).mapIndexedNotNull { idx, r ->
                        val cellKey = "${GridCraftEngine.colLabel(activeChartCol)}${idx + 2}"
                        val raw = r.getOrNull(activeChartCol).orEmpty()
                        val v = numericMap[cellKey] ?: raw.trim().toDoubleOrNull()
                        val label = r.firstOrNull()?.ifBlank { "Row ${idx + 2}" } ?: "Row ${idx + 2}"
                        if (v != null && !label.equals("Total", ignoreCase = true)) label to v.toFloat() else null
                    }
                }
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.glassBorderColor()),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 4.dp)
                        .testTag("gridcraft_chart_card")
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            GridChartType.entries.forEach { ct ->
                                FilterChip(
                                    selected = chartType == ct,
                                    onClick = { chartType = ct },
                                    label = { Text(ct.label) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = when (ct) {
                                                GridChartType.BAR -> Icons.Rounded.BarChart
                                                GridChartType.LINE -> Icons.Rounded.ShowChart
                                                GridChartType.PIE -> Icons.Rounded.PieChart
                                            },
                                            contentDescription = null,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                )
                            }
                        }
                        if (numericCols.size > 1) {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                numericCols.forEach { colIdx ->
                                    val header = rows.firstOrNull()?.getOrNull(colIdx)?.ifBlank { GridCraftEngine.colLabel(colIdx) }
                                        ?: GridCraftEngine.colLabel(colIdx)
                                    item {
                                        FilterChip(
                                            selected = activeChartCol == colIdx,
                                            onClick = { chartColOverride = colIdx },
                                            label = { Text(header, fontSize = 11.sp) }
                                        )
                                    }
                                }
                            }
                        }
                        if (chartEntries.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(100.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("Add numeric data to any column to render chart", style = MaterialTheme.typography.bodySmall)
                            }
                        } else {
                            GridCraftChartCanvas(
                                entries = chartEntries,
                                chartType = chartType,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(145.dp)
                            )
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                itemsIndexed(chartEntries) { idx, (label, v) ->
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(8.dp)
                                                .background(ChartPalette[idx % ChartPalette.size], CircleShape)
                                        )
                                        Text(
                                            text = "$label: ${if (v == v.toInt().toFloat()) v.toInt() else String.format(Locale.US, "%.1f", v)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 2D Spreadsheet Grid with optional Frozen Header Row
            val cellBoxAlign = if (cellAlignCenter) Alignment.Center else Alignment.CenterStart
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 14.dp, vertical = 6.dp)
                    .horizontalScroll(hScroll)
            ) {
                // Column Letters Header Row
                Row {
                    Box(
                        modifier = Modifier
                            .width(42.dp)
                            .height(34.dp)
                            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                            .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
                        contentAlignment = Alignment.Center
                    ) { Text("#", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold) }
                    for (c in 0 until colCount) {
                        Box(
                            modifier = Modifier
                                .width(108.dp)
                                .height(34.dp)
                                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                                .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant)
                                .clickable {
                                    selectedCol = c
                                    if (c in numericCols) chartColOverride = c
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(GridCraftEngine.colLabel(c), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                // Pinned Row 0 when freezeHeaderRow is enabled
                if (freezeHeaderRow && rows.isNotEmpty()) {
                    val headerRow = rows.first()
                    Row {
                        Box(
                            modifier = Modifier
                                .width(42.dp)
                                .height(42.dp)
                                .background(MaterialTheme.colorScheme.secondaryContainer)
                                .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
                            contentAlignment = Alignment.Center
                        ) { Text("1", style = TabularMonoTextStyle, fontWeight = FontWeight.Bold) }
                        for (cIdx in 0 until colCount) {
                            val rawVal = headerRow.getOrElse(cIdx) { "" }
                            val shown = GridCraftEngine.formatValue(rawVal, numericMap)
                            val isSelected = selectedRow == 0 && cIdx == selectedCol
                            val isMatch = searchQuery.isNotBlank() && shown.contains(searchQuery, ignoreCase = true)
                            Box(
                                modifier = Modifier
                                    .width(108.dp)
                                    .height(42.dp)
                                    .background(
                                        when {
                                            isSelected -> MaterialTheme.colorScheme.primaryContainer
                                            isMatch -> Color(0x44F59E0B)
                                            else -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
                                        }
                                    )
                                    .border(
                                        width = if (isSelected) 1.5.dp else 0.75.dp,
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                    )
                                    .clickable {
                                        selectedRow = 0
                                        selectedCol = cIdx
                                        formulaText = rawVal
                                        if (cIdx in numericCols) chartColOverride = cIdx
                                    }
                                    .padding(horizontal = 8.dp),
                                contentAlignment = cellBoxAlign
                            ) {
                                Text(
                                    text = shown,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                val bodyStartIndex = if (freezeHeaderRow && rows.isNotEmpty()) 1 else 0
                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    itemsIndexed(rows.drop(bodyStartIndex)) { offsetIdx, row ->
                        val rIdx = offsetIdx + bodyStartIndex
                        Row {
                            Box(
                                modifier = Modifier
                                    .width(42.dp)
                                    .height(42.dp)
                                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                                    .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
                                contentAlignment = Alignment.Center
                            ) { Text("${rIdx + 1}", style = TabularMonoTextStyle) }

                            for (cIdx in 0 until colCount) {
                                val rawVal = row.getOrElse(cIdx) { "" }
                                val shown = GridCraftEngine.formatValue(rawVal, numericMap)
                                val isSelected = rIdx == selectedRow && cIdx == selectedCol
                                val isMatch = searchQuery.isNotBlank() && shown.contains(searchQuery, ignoreCase = true)
                                Box(
                                    modifier = Modifier
                                        .width(108.dp)
                                        .height(42.dp)
                                        .background(
                                            when {
                                                isSelected -> MaterialTheme.colorScheme.primaryContainer
                                                isMatch -> Color(0x44F59E0B)
                                                rIdx == 0 -> MaterialTheme.colorScheme.surfaceContainerLow
                                                else -> MaterialTheme.colorScheme.surface
                                            }
                                        )
                                        .border(
                                            width = if (isSelected) 1.5.dp else 0.5.dp,
                                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                        )
                                        .clickable {
                                            selectedRow = rIdx
                                            selectedCol = cIdx
                                            formulaText = rawVal
                                            if (cIdx in numericCols) chartColOverride = cIdx
                                        }
                                        .padding(horizontal = 8.dp),
                                    contentAlignment = cellBoxAlign
                                ) {
                                    Text(
                                        text = shown,
                                        style = if (rIdx == 0) MaterialTheme.typography.labelMedium else MaterialTheme.typography.bodySmall,
                                        fontWeight = if (rIdx == 0 || rawVal.startsWith("=")) FontWeight.Bold else FontWeight.Normal,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = {
                        scope.launch {
                            val fileName = "GridCraft_${System.currentTimeMillis() % 10000}.xlsx"
                            val res = withContext(Dispatchers.IO) {
                                val bytes = OfficeDocumentEngine.writeXlsxBytes(rows.map { it.toList() })
                                OneCraftStorageExporter.saveBytesToDocuments(
                                    context, fileName, DocumentRepository.mimeForExtension("xlsx"), bytes
                                )
                            }
                            res.onSuccess { uri ->
                                onDocumentSaved(uri, fileName)
                                onShowMessage("Saved $fileName to Documents/OneCraft")
                            }.onFailure {
                                onShowMessage("XLSX export failed: ${it.message}")
                            }
                        }
                    },
                    shape = CircleShape,
                    modifier = Modifier.weight(1f).testTag("gridcraft_export_xlsx_btn")
                ) {
                    Icon(Icons.Rounded.SaveAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Export .xlsx")
                }

                OutlinedButton(
                    onClick = {
                        val csv = rows.joinToString("\n") { r ->
                            r.joinToString(",") { cell ->
                                "\"${GridCraftEngine.formatValue(cell, numericMap).replace("\"", "\"\"")}\""
                            }
                        }
                        pendingCsvBytes = csv.toByteArray(Charsets.UTF_8)
                        saveCsvLauncher.launch("GridCraft_${System.currentTimeMillis() % 10000}.csv")
                    },
                    shape = CircleShape,
                    modifier = Modifier.weight(1f).testTag("gridcraft_export_csv_btn")
                ) {
                    Text("Export .csv")
                }
            }
        }
    }
}

@Composable
private fun GridCraftChartCanvas(
    entries: List<Pair<String, Float>>,
    chartType: GridChartType,
    modifier: Modifier = Modifier
) {
    val lineColor = MaterialTheme.colorScheme.primary
    Canvas(modifier = modifier.padding(10.dp)) {
        val maxV = (entries.maxOfOrNull { it.second } ?: 1f).coerceAtLeast(1f)
        when (chartType) {
            GridChartType.BAR -> {
                val barW = (size.width / (entries.size * 1.6f)).coerceIn(14f, 52f)
                val gap = (size.width - barW * entries.size) / (entries.size + 1)
                entries.forEachIndexed { idx, (_, v) ->
                    val bh = ((v / maxV).coerceIn(0.06f, 1f)) * size.height
                    val left = gap + idx * (barW + gap)
                    drawRect(
                        color = ChartPalette[idx % ChartPalette.size],
                        topLeft = Offset(left, size.height - bh),
                        size = Size(barW, bh)
                    )
                }
            }
            GridChartType.LINE -> {
                val stepX = if (entries.size > 1) size.width / (entries.size - 1) else size.width / 2f
                val path = Path()
                entries.forEachIndexed { idx, (_, v) ->
                    val x = idx * stepX
                    val y = size.height - ((v / maxV).coerceIn(0.05f, 0.95f) * size.height)
                    if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                drawPath(path, color = lineColor, style = Stroke(width = 6f, cap = StrokeCap.Round))
                entries.forEachIndexed { idx, (_, v) ->
                    val x = idx * stepX
                    val y = size.height - ((v / maxV).coerceIn(0.05f, 0.95f) * size.height)
                    drawCircle(color = ChartPalette[idx % ChartPalette.size], radius = 8f, center = Offset(x, y))
                }
            }
            GridChartType.PIE -> {
                val total = entries.sumOf { it.second.coerceAtLeast(0f).toDouble() }.toFloat().coerceAtLeast(1f)
                val diameter = minOf(size.width, size.height) * 0.92f
                val topLeft = Offset((size.width - diameter) / 2f, (size.height - diameter) / 2f)
                var startAngle = -90f
                entries.forEachIndexed { idx, (_, v) ->
                    val sweep = (v.coerceAtLeast(0f) / total) * 360f
                    drawArc(
                        color = ChartPalette[idx % ChartPalette.size],
                        startAngle = startAngle,
                        sweepAngle = sweep,
                        useCenter = true,
                        topLeft = topLeft,
                        size = Size(diameter, diameter)
                    )
                    startAngle += sweep
                }
            }
        }
    }
}

private fun parseSimpleXlsx(context: android.content.Context, uri: Uri): List<MutableList<String>> {
    val sharedStrings = mutableListOf<String>()
    var sheetXml = ""
    context.contentResolver.openInputStream(uri)?.use { stream ->
        ZipInputStream(stream).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                when (entry.name) {
                    "xl/sharedStrings.xml" -> {
                        val xml = zis.bufferedReader().readText()
                        Regex("<t[^>]*>(.*?)</t>").findAll(xml).forEach { m ->
                            sharedStrings.add(m.groupValues[1])
                        }
                    }
                    "xl/worksheets/sheet1.xml" -> {
                        sheetXml = zis.bufferedReader().readText()
                    }
                }
                entry = zis.nextEntry
            }
        }
    }
    if (sheetXml.isBlank()) return emptyList()
    val out = mutableListOf<MutableList<String>>()
    Regex("<row[^>]*>(.*?)</row>").findAll(sheetXml).forEach { rowMatch ->
        val rowCells = mutableListOf<String>()
        Regex("<c([^>]*)>(.*?)</c>").findAll(rowMatch.groupValues[1]).forEach { cellMatch ->
            val attrs = cellMatch.groupValues[1]
            val inner = cellMatch.groupValues[2]
            val v = Regex("<v>(.*?)</v>").find(inner)?.groupValues?.get(1).orEmpty()
            val text = if (attrs.contains("t=\"s\"")) {
                sharedStrings.getOrElse(v.toIntOrNull() ?: -1) { v }
            } else v
            rowCells.add(text)
        }
        if (rowCells.isNotEmpty()) out.add(rowCells)
    }
    return out
}
