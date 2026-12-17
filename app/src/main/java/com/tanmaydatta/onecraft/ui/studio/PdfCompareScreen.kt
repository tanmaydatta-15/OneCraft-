/*
 * OneCraft — Offline Visual & Text PDF Compare Screen (Stirling PDF Mode)
 * Copyright (C) 2025-2026 Tanmay Datta
 * Compares two local PDFs page-by-page with Side-by-Side visual view, Coral-Red Pixel
 * Difference Heatmap (% changed), and LCS Line Text Diff (green additions / red deletions).
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.tanmaydatta.onecraft.ui.studio

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Compare
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tanmaydatta.onecraft.docs.DiffLineKind
import com.tanmaydatta.onecraft.docs.PdfPageComparisonResult
import com.tanmaydatta.onecraft.docs.StirlingPdfEngine
import java.util.Locale

private enum class CompareViewMode(val label: String) {
    SIDE_BY_SIDE("Side-by-Side"),
    VISUAL_DIFF("Visual Heatmap"),
    TEXT_DIFF("Text Diff")
}

@Composable
fun PdfCompareScreen(
    initialUriA: Uri?,
    initialNameA: String?,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    var uriA by remember(initialUriA) { mutableStateOf(initialUriA) }
    var nameA by remember(initialNameA) { mutableStateOf(initialNameA ?: "PDF A (Original)") }
    var uriB by remember { mutableStateOf<Uri?>(null) }
    var nameB by remember { mutableStateOf("Pick PDF B (Revised)") }

    var viewMode by remember { mutableStateOf(CompareViewMode.SIDE_BY_SIDE) }
    var pageIndex by remember { mutableIntStateOf(0) }
    var loading by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var result by remember { mutableStateOf<PdfPageComparisonResult?>(null) }

    val pickerA = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            uriA = uri
            nameA = uri.lastPathSegment?.substringAfterLast('/') ?: "PDF_A.pdf"
            pageIndex = 0
        }
    }
    val pickerB = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            uriB = uri
            nameB = uri.lastPathSegment?.substringAfterLast('/') ?: "PDF_B.pdf"
            pageIndex = 0
        }
    }

    LaunchedEffect(uriA, uriB, pageIndex) {
        val a = uriA
        val b = uriB
        if (a == null || b == null) {
            result = null
            errorMsg = null
            return@LaunchedEffect
        }
        loading = true
        errorMsg = null
        val prev = result
        StirlingPdfEngine.comparePdfPages(context, a, b, pageIndex)
            .onSuccess { res ->
                result = res
                prev?.bitmapA?.let { if (!it.isRecycled) it.recycle() }
                prev?.bitmapB?.let { if (!it.isRecycled) it.recycle() }
                prev?.visualDiffBitmap?.let { if (!it.isRecycled) it.recycle() }
            }
            .onFailure { err ->
                errorMsg = err.message ?: "Comparison failed"
            }
        loading = false
    }

    val totalPages = maxOf(result?.pageCountA ?: 1, result?.pageCountB ?: 1).coerceAtLeast(1)

    Scaffold(
        containerColor = Color(0xFFF7F8FA),
        topBar = {
            Surface(color = Color.White, shadowElevation = 2.dp) {
                Column(modifier = Modifier.fillMaxWidth().statusBarsPadding()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = onBack, modifier = Modifier.testTag("pdf_compare_back")) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = Color(0xFF111827))
                        }
                        Icon(Icons.Rounded.Compare, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Column(Modifier.weight(1f)) {
                            Text("Compare Two PDFs", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = Color(0xFF111827))
                            Text("Offline visual & LCS text diff", fontSize = 11.sp, color = Color(0xFF6B7280))
                        }
                        if (uriA != null && uriB != null) {
                            IconButton(
                                onClick = {
                                    val tmpU = uriA; val tmpN = nameA
                                    uriA = uriB; nameA = nameB
                                    uriB = tmpU; nameB = tmpN
                                },
                                modifier = Modifier.testTag("pdf_compare_swap")
                            ) {
                                Icon(Icons.Rounded.SwapHoriz, contentDescription = "Swap PDFs", tint = Color(0xFF111827))
                            }
                        }
                    }

                    // Dual PDF Picker Strip
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { pickerA.launch(arrayOf("application/pdf")) },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f).testTag("pdf_compare_pick_a")
                        ) {
                            Text("A: $nameA", maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 12.sp)
                        }
                        OutlinedButton(
                            onClick = { pickerB.launch(arrayOf("application/pdf")) },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f).testTag("pdf_compare_pick_b")
                        ) {
                            Text("B: $nameB", maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 12.sp)
                        }
                    }

                    // View Mode Tabs
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CompareViewMode.entries.forEach { mode ->
                            FilterChip(
                                selected = viewMode == mode,
                                onClick = { viewMode = mode },
                                label = { Text(mode.label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                modifier = Modifier.testTag("pdf_compare_mode_${mode.name.lowercase()}")
                            )
                        }
                    }
                    HorizontalDivider(color = Color(0xFFE5E7EB))
                }
            }
        },
        bottomBar = {
            if (result != null) {
                Surface(color = Color.White, shadowElevation = 6.dp) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val r = result!!
                        Column {
                            Text(
                                String.format(Locale.US, "Visual Diff: %.2f%%", r.pixelDiffPercent),
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = if (r.pixelDiffPercent > 0.5f) Color(0xFFE53935) else Color(0xFF16A34A)
                            )
                            Text(
                                "+${r.addedCount} added  •  -${r.removedCount} removed",
                                fontSize = 11.sp,
                                color = Color(0xFF6B7280)
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            IconButton(
                                onClick = { if (pageIndex > 0) pageIndex-- },
                                enabled = pageIndex > 0
                            ) {
                                Icon(Icons.Rounded.ChevronLeft, contentDescription = "Previous page")
                            }
                            Text(
                                "${pageIndex + 1} / $totalPages",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = Color(0xFF111827)
                            )
                            IconButton(
                                onClick = { if (pageIndex + 1 < totalPages) pageIndex++ },
                                enabled = pageIndex + 1 < totalPages
                            ) {
                                Icon(Icons.Rounded.ChevronRight, contentDescription = "Next page")
                            }
                        }
                    }
                }
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            when {
                uriA == null || uriB == null -> {
                    Column(
                        modifier = Modifier.align(Alignment.Center).padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Rounded.Description, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(56.dp))
                        Text("Select Two Local PDFs to Compare", fontWeight = FontWeight.Bold, fontSize = 17.sp, color = Color(0xFF111827))
                        Text(
                            "Inspect page-by-page differences visually with a coral-red pixel heatmap or line-by-line text additions & deletions.",
                            fontSize = 13.sp,
                            color = Color(0xFF6B7280)
                        )
                        Button(
                            onClick = {
                                if (uriA == null) pickerA.launch(arrayOf("application/pdf"))
                                else pickerB.launch(arrayOf("application/pdf"))
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier.testTag("pdf_compare_primary_pick")
                        ) {
                            Text(if (uriA == null) "Pick PDF A" else "Pick PDF B")
                        }
                    }
                }
                loading -> {
                    Column(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                        Text("Comparing Page ${pageIndex + 1} offline…", fontSize = 13.sp, color = Color(0xFF4B5563))
                    }
                }
                errorMsg != null -> {
                    Text(
                        errorMsg!!,
                        color = Color(0xFFDC2626),
                        modifier = Modifier.align(Alignment.Center).padding(24.dp)
                    )
                }
                result != null -> {
                    val res = result!!
                    when (viewMode) {
                        CompareViewMode.SIDE_BY_SIDE -> {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(rememberScrollState())
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                ComparePageCard(
                                    label = "PDF A • Pg ${pageIndex + 1}/${res.pageCountA}",
                                    bitmap = res.bitmapA,
                                    modifier = Modifier.weight(1f)
                                )
                                ComparePageCard(
                                    label = "PDF B • Pg ${pageIndex + 1}/${res.pageCountB}",
                                    bitmap = res.bitmapB,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        CompareViewMode.VISUAL_DIFF -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(rememberScrollState())
                                    .padding(14.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = Color(0xFFFFF1EE),
                                    border = BorderStroke(1.dp, Color(0xFFF25C3B).copy(alpha = 0.3f))
                                ) {
                                    Text(
                                        text = String.format(
                                            Locale.US,
                                            "Highlighted coral pixels changed: %.2f%% (Unchanged areas dimmed)",
                                            res.pixelDiffPercent
                                        ),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color(0xFFB91C1C),
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                    )
                                }
                                ComparePageCard(
                                    label = "Visual Diff Heatmap • Page ${pageIndex + 1}",
                                    bitmap = res.visualDiffBitmap,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                        CompareViewMode.TEXT_DIFF -> {
                            if (res.textDiffLines.isEmpty()) {
                                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    Text(
                                        "No selectable text layer on Page ${pageIndex + 1}. Use Visual Heatmap or run Searchable OCR PDF first.",
                                        fontSize = 13.sp,
                                        color = Color(0xFF6B7280),
                                        modifier = Modifier.padding(24.dp)
                                    )
                                }
                            } else {
                                LazyColumn(
                                    modifier = Modifier.fillMaxSize().padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    items(res.textDiffLines) { line ->
                                        val (bg, fg, prefix) = when (line.kind) {
                                            DiffLineKind.ADDED -> Triple(Color(0xFFDCFCE7), Color(0xFF166534), "+ ")
                                            DiffLineKind.REMOVED -> Triple(Color(0xFFFEE2E2), Color(0xFF991B1B), "- ")
                                            DiffLineKind.UNCHANGED -> Triple(Color.White, Color(0xFF374151), "  ")
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = bg,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                text = prefix + line.text,
                                                fontFamily = FontFamily.Monospace,
                                                fontSize = 12.sp,
                                                color = fg,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                            )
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
}

@Composable
private fun ComparePageCard(
    label: String,
    bitmap: android.graphics.Bitmap?,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color.White,
        border = BorderStroke(1.dp, Color(0xFFE5E7EB)),
        modifier = modifier
    ) {
        Column(Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(label, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF4B5563), maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (bitmap != null && !bitmap.isRecycled) {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = label,
                    contentScale = ContentScale.FillWidth,
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                        .background(Color(0xFFF3F4F6)),
                    contentAlignment = Alignment.Center
                ) {
                    Text("No page at this index", fontSize = 12.sp, color = Color(0xFF9CA3AF))
                }
            }
        }
    }
}
