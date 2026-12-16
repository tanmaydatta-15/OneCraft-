package com.tanmaydatta.onecraft.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tanmaydatta.onecraft.data.local.DocumentRecordEntity
import com.tanmaydatta.onecraft.data.model.MediaTrack
import com.tanmaydatta.onecraft.diagnostics.StorageAnalyticsReport
import com.tanmaydatta.onecraft.diagnostics.StorageAnalyticsScanner
import com.tanmaydatta.onecraft.diagnostics.StorageItemCategory
import com.tanmaydatta.onecraft.diagnostics.StorageTopFileItem
import com.tanmaydatta.onecraft.nativecore.NativeStorageAnalyticsSlice
import com.tanmaydatta.onecraft.ui.theme.TabularMonoTextStyle
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val MediaChartBlue = Color(0xFF3B82F6)
private val DocsChartEmerald = Color(0xFF10B981)
private val TempChartAmber = Color(0xFFF59E0B)
private val AudioChartViolet = Color(0xFF8B5CF6)
private val ConvertedChartCyan = Color(0xFF06B6D4)
private val ArtChartRose = Color(0xFFEC4899)

private enum class TopItemsFilter(val label: String, val category: StorageItemCategory?) {
    ALL("All", null),
    MEDIA("Media", StorageItemCategory.DOWNLOADED_MEDIA),
    DOCS("Documents", StorageItemCategory.CACHED_DOCUMENTS),
    TEMP("Temp & Cache", StorageItemCategory.TEMPORARY_FILES)
}

/**
 * Full-screen Storage Analytics Dashboard powered by Jetpack Compose Canvas charts
 * (interactive animated donut ring, horizontal allocation bar, StatFs device disk gauge,
 * and 6-column subcategory bar chart) backed by the Rust `onecraft-storage` aggregator.
 */
@Composable
fun StorageAnalyticsScreen(
    tracks: List<MediaTrack>,
    activeDocuments: List<DocumentRecordEntity>,
    trashedDocuments: List<DocumentRecordEntity>,
    lyricsCacheBytes: Long,
    onClearTempFiles: () -> Unit,
    onClearArtworkCache: () -> Unit,
    onClearLyricsCache: () -> Unit,
    onEmptyDocumentTrash: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var scanNonce by remember { mutableIntStateOf(0) }
    var selectedSliceId by remember { mutableStateOf<String?>(null) }
    var itemFilter by remember { mutableStateOf(TopItemsFilter.ALL) }
    var cleanupBanner by remember { mutableStateOf<String?>(null) }

    val report = remember(
        context,
        tracks,
        activeDocuments,
        trashedDocuments,
        lyricsCacheBytes,
        scanNonce
    ) {
        StorageAnalyticsScanner.scan(
            context = context,
            tracks = tracks,
            activeDocuments = activeDocuments,
            trashedDocuments = trashedDocuments,
            lyricsCacheBytes = lyricsCacheBytes
        )
    }

    val scanTimeLabel = remember(report.scannedAtEpochMs) {
        SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date(report.scannedAtEpochMs))
    }

    var chartsRevealed by remember(scanNonce) { mutableStateOf(false) }
    LaunchedEffect(scanNonce) { chartsRevealed = true }
    val chartProgress by animateFloatAsState(
        targetValue = if (chartsRevealed) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessLow),
        label = "storage_charts_reveal"
    )

    val filteredTopItems = remember(report.topItems, itemFilter) {
        val cat = itemFilter.category
        if (cat == null) report.topItems else report.topItems.filter { it.category == cat }
    }

    val triggerCleanup: (String, () -> Unit) -> Unit = { label, action ->
        action()
        cleanupBanner = "$label cleared — updating charts"
        scope.launch {
            delay(320L)
            scanNonce++
            delay(2200L)
            cleanupBanner = null
        }
    }

    Surface(
        modifier = modifier
            .fillMaxSize()
            .testTag("storage_analytics_screen"),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            StorageAnalyticsTopBar(
                scanTimeLabel = scanTimeLabel,
                healthLabel = report.summary.healthLabel,
                onBack = onBack,
                onRefresh = { scanNonce++ }
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 760.dp)
                    .align(Alignment.CenterHorizontally),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (cleanupBanner != null) {
                    item(key = "cleanup_banner") {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = DocsChartEmerald.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, DocsChartEmerald.copy(alpha = 0.4f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = DocsChartEmerald,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = cleanupBanner ?: "",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                // 1. Hero Interactive Donut Ring Chart Card
                item(key = "donut_hero") {
                    StorageDonutChartCard(
                        report = report,
                        progress = chartProgress,
                        selectedSliceId = selectedSliceId,
                        onSelectSlice = { id ->
                            selectedSliceId = if (selectedSliceId == id) null else id
                        }
                    )
                }

                // 2. Stacked Allocation Bar & Device Disk Capacity Gauge
                item(key = "device_gauge") {
                    AllocationAndDiskGaugeCard(
                        report = report,
                        progress = chartProgress
                    )
                }

                // 3. 6-Column Subcategory Vertical Bar Chart
                item(key = "subcategory_bars") {
                    SubcategoryBarChartCard(
                        subBars = report.summary.subBars,
                        progress = chartProgress
                    )
                }

                // 4. Smart Cleanup Center
                item(key = "cleanup_center") {
                    SmartCleanupCard(
                        report = report,
                        onClearTemp = { triggerCleanup("Temporary & yt-dlp files", onClearTempFiles) },
                        onClearArtwork = { triggerCleanup("Artwork cache", onClearArtworkCache) },
                        onClearLyrics = { triggerCleanup("Lyrics cache", onClearLyricsCache) },
                        onEmptyTrash = { triggerCleanup("Document trash", onEmptyDocumentTrash) }
                    )
                }

                // 5. Largest Items Breakdown
                item(key = "largest_items_header") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Largest Items",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${filteredTopItems.size} items",
                                style = TabularMonoTextStyle.copy(fontSize = 12.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(TopItemsFilter.entries, key = { it.name }) { filter ->
                                FilterChip(
                                    selected = itemFilter == filter,
                                    onClick = { itemFilter = filter },
                                    label = { Text(filter.label) },
                                    modifier = Modifier.testTag("storage_filter_${filter.name.lowercase(Locale.US)}")
                                )
                            }
                        }
                    }
                }

                if (filteredTopItems.isEmpty()) {
                    item(key = "largest_items_empty") {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 26.dp, horizontal = 20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Storage,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                    modifier = Modifier.size(28.dp)
                                )
                                Text(
                                    text = "No files recorded in ${itemFilter.label}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Downloaded videos, cached PDFs, and temporary cache files appear here automatically.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                } else {
                    items(filteredTopItems, key = { it.id }) { item ->
                        LargestStorageItemRow(item = item)
                    }
                }

                item(key = "bottom_spacer") {
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }
}

@Composable
private fun StorageAnalyticsTopBar(
    scanTimeLabel: String,
    healthLabel: String,
    onBack: () -> Unit,
    onRefresh: () -> Unit
) {
    val healthColor = when {
        healthLabel.contains("Cleanup", ignoreCase = true) ||
            healthLabel.contains("Low", ignoreCase = true) -> TempChartAmber
        healthLabel.contains("Moderate", ignoreCase = true) -> MediaChartBlue
        else -> DocsChartEmerald
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = onBack,
            modifier = Modifier.testTag("storage_analytics_back_button")
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = "Back"
            )
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Storage Analytics",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "Live on-device scan • $scanTimeLabel",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Surface(
            shape = RoundedCornerShape(999.dp),
            color = healthColor.copy(alpha = 0.14f),
            border = BorderStroke(1.dp, healthColor.copy(alpha = 0.35f))
        ) {
            Text(
                text = healthLabel,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = healthColor,
                maxLines = 1
            )
        }

        Spacer(modifier = Modifier.width(4.dp))

        IconButton(
            onClick = onRefresh,
            modifier = Modifier.testTag("storage_analytics_refresh_button")
        ) {
            Icon(
                imageVector = Icons.Rounded.Refresh,
                contentDescription = "Refresh storage scan"
            )
        }
    }
}

@Composable
private fun StorageDonutChartCard(
    report: StorageAnalyticsReport,
    progress: Float,
    selectedSliceId: String?,
    onSelectSlice: (String) -> Unit
) {
    val slices = report.summary.slices
    val selectedSlice = slices.firstOrNull { it.id == selectedSliceId }
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("storage_donut_chart_card"),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "OneCraft Footprint",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Tap a category below to focus its slice",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (report.summary.reclaimableBytes > 0L) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = TempChartAmber.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = "${report.summary.formattedReclaimable} reclaimable",
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = TempChartAmber
                        )
                    }
                }
            }

            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val isWide = maxWidth >= 520.dp
                if (isWide) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(20.dp)
                    ) {
                        DonutRingCanvas(
                            slices = slices,
                            totalFormatted = report.summary.formattedTotal,
                            totalBytes = report.summary.totalAppBytes,
                            selectedSlice = selectedSlice,
                            progress = progress,
                            trackColor = trackColor,
                            modifier = Modifier.size(196.dp)
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            slices.forEach { slice ->
                                DonutLegendRow(
                                    slice = slice,
                                    color = sliceColorForId(slice.id),
                                    isSelected = slice.id == selectedSliceId,
                                    onClick = { onSelectSlice(slice.id) }
                                )
                            }
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        DonutRingCanvas(
                            slices = slices,
                            totalFormatted = report.summary.formattedTotal,
                            totalBytes = report.summary.totalAppBytes,
                            selectedSlice = selectedSlice,
                            progress = progress,
                            trackColor = trackColor,
                            modifier = Modifier.size(196.dp)
                        )
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            slices.forEach { slice ->
                                DonutLegendRow(
                                    slice = slice,
                                    color = sliceColorForId(slice.id),
                                    isSelected = slice.id == selectedSliceId,
                                    onClick = { onSelectSlice(slice.id) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DonutRingCanvas(
    slices: List<NativeStorageAnalyticsSlice>,
    totalFormatted: String,
    totalBytes: Long,
    selectedSlice: NativeStorageAnalyticsSlice?,
    progress: Float,
    trackColor: Color,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val baseStroke = 24.dp.toPx()
            val selectedStroke = 30.dp.toPx()
            val inset = selectedStroke / 2f + 4.dp.toPx()
            val arcSize = Size(
                width = (size.width - inset * 2f).coerceAtLeast(1f),
                height = (size.height - inset * 2f).coerceAtLeast(1f)
            )
            val topLeft = Offset(inset, inset)

            // Background neutral track
            drawArc(
                color = trackColor,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = baseStroke, cap = StrokeCap.Butt)
            )

            val nonEmpty = slices.filter { it.bytes > 0L }
            if (totalBytes > 0L && nonEmpty.isNotEmpty()) {
                val gapDegrees = if (nonEmpty.size > 1) 4f else 0f
                var startAngle = -90f
                nonEmpty.forEach { slice ->
                    val rawSweep = (slice.bytes.toFloat() / totalBytes.toFloat()) * 360f
                    val sweep = (rawSweep - gapDegrees).coerceAtLeast(2f) * progress
                    val isSelected = selectedSlice?.id == slice.id
                    val alpha = if (selectedSlice == null || isSelected) 1f else 0.32f
                    drawArc(
                        color = sliceColorForId(slice.id).copy(alpha = alpha),
                        startAngle = startAngle,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(
                            width = if (isSelected) selectedStroke else baseStroke,
                            cap = StrokeCap.Butt
                        )
                    )
                    startAngle += rawSweep
                }
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 24.dp)
        ) {
            Text(
                text = selectedSlice?.label ?: "Total Tracked",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = selectedSlice?.formattedSize ?: totalFormatted,
                style = TabularMonoTextStyle.copy(
                    fontSize = 21.sp,
                    fontWeight = FontWeight.ExtraBold
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
            Text(
                text = if (selectedSlice != null) {
                    String.format(Locale.US, "%.1f%% • %d items", selectedSlice.percent, selectedSlice.fileCount)
                } else if (totalBytes == 0L) {
                    "Clean slate"
                } else {
                    "${slices.sumOf { it.fileCount }} items"
                },
                style = MaterialTheme.typography.labelSmall,
                color = selectedSlice?.let { sliceColorForId(it.id) }
                    ?: MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun DonutLegendRow(
    slice: NativeStorageAnalyticsSlice,
    color: Color,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag("storage_slice_${slice.id}"),
        shape = RoundedCornerShape(14.dp),
        color = if (isSelected) color.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(
            width = if (isSelected) 1.5.dp else 1.dp,
            color = if (isSelected) color.copy(alpha = 0.65f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(color)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = slice.label,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${slice.fileCount} files" + if (slice.reclaimable) " • Cleanable" else "",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = slice.formattedSize,
                    style = TabularMonoTextStyle.copy(fontSize = 13.sp, fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = String.format(Locale.US, "%.1f%%", slice.percent),
                    style = TabularMonoTextStyle.copy(fontSize = 11.sp),
                    color = color
                )
            }
        }
    }
}

@Composable
private fun AllocationAndDiskGaugeCard(
    report: StorageAnalyticsReport,
    progress: Float
) {
    val summary = report.summary
    val usedDeviceBytes = (report.deviceTotalBytes - report.deviceAvailableBytes).coerceAtLeast(0L)
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("storage_disk_gauge_card"),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Allocation & Device Capacity",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            // Stacked horizontal allocation bar
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "App Storage Split",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = summary.formattedTotal,
                        style = TabularMonoTextStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    )
                }

                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(14.dp)
                        .clip(RoundedCornerShape(999.dp))
                ) {
                    drawRoundRect(
                        color = trackColor,
                        cornerRadius = CornerRadius(size.height / 2f, size.height / 2f)
                    )
                    if (summary.totalAppBytes > 0L) {
                        var cursorX = 0f
                        val totalWidth = size.width * progress
                        summary.slices.filter { it.bytes > 0L }.forEach { slice ->
                            val segWidth = (slice.bytes.toFloat() / summary.totalAppBytes.toFloat()) * totalWidth
                            if (segWidth > 0.5f) {
                                drawRect(
                                    color = sliceColorForId(slice.id),
                                    topLeft = Offset(cursorX, 0f),
                                    size = Size(segWidth, size.height)
                                )
                                cursorX += segWidth
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))

            // Device Disk Capacity (StatFs)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Device Internal Storage",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = String.format(Locale.US, "%.1f%% used", summary.deviceUsedPercent),
                        style = TabularMonoTextStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
                        color = if (summary.deviceUsedPercent >= 88f) TempChartAmber else MaterialTheme.colorScheme.primary
                    )
                }

                val usedFraction = (summary.deviceUsedPercent / 100f).coerceIn(0f, 1f) * progress
                val gaugeColor = if (summary.deviceUsedPercent >= 88f) TempChartAmber else MaterialTheme.colorScheme.primary

                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(RoundedCornerShape(999.dp))
                ) {
                    drawRoundRect(
                        color = trackColor,
                        cornerRadius = CornerRadius(size.height / 2f, size.height / 2f)
                    )
                    drawRoundRect(
                        color = gaugeColor,
                        size = Size(size.width * usedFraction, size.height),
                        cornerRadius = CornerRadius(size.height / 2f, size.height / 2f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${StorageAnalyticsScanner.formatBytes(usedDeviceBytes)} used",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${StorageAnalyticsScanner.formatBytes(report.deviceAvailableBytes)} free of ${StorageAnalyticsScanner.formatBytes(report.deviceTotalBytes)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun SubcategoryBarChartCard(
    subBars: List<NativeStorageAnalyticsSlice>,
    progress: Float
) {
    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.65f)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("storage_bar_chart_card"),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column {
                Text(
                    text = "Category Breakdown",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Relative size across media, documents, and caches",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Size value pills above bars
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                subBars.forEach { bar ->
                    Text(
                        text = bar.formattedSize,
                        modifier = Modifier.weight(1f),
                        style = TabularMonoTextStyle.copy(fontSize = 10.sp, fontWeight = FontWeight.SemiBold),
                        color = if (bar.bytes > 0L) subBarColorForId(bar.id) else MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Pure Compose Canvas animated vertical bar chart
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(152.dp)
            ) {
                if (subBars.isEmpty()) return@Canvas
                // Subtle horizontal reference gridlines (0%, 50%, 100%)
                listOf(0f, 0.5f, 1f).forEach { fraction ->
                    val y = size.height * (1f - fraction)
                    drawLine(
                        color = gridColor,
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 1.dp.toPx()
                    )
                }

                val count = subBars.size
                val slotWidth = size.width / count.toFloat()
                val barWidth = (slotWidth * 0.56f).coerceAtMost(38.dp.toPx())
                val corner = CornerRadius(8.dp.toPx(), 8.dp.toPx())

                subBars.forEachIndexed { idx, bar ->
                    val left = idx * slotWidth + (slotWidth - barWidth) / 2f
                    // Subtle full-height background rail
                    drawRoundRect(
                        color = trackColor,
                        topLeft = Offset(left, 0f),
                        size = Size(barWidth, size.height),
                        cornerRadius = corner
                    )

                    val normalized = (bar.percent / 100f).coerceIn(0f, 1f)
                    val animatedHeight = if (bar.bytes > 0L) {
                        (size.height * normalized * progress).coerceAtLeast(6.dp.toPx() * progress)
                    } else {
                        0f
                    }

                    if (animatedHeight > 0.5f) {
                        drawRoundRect(
                            color = subBarColorForId(bar.id),
                            topLeft = Offset(left, size.height - animatedHeight),
                            size = Size(barWidth, animatedHeight),
                            cornerRadius = corner
                        )
                    }
                }
            }

            // Column labels below chart
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                subBars.forEach { bar ->
                    Text(
                        text = bar.label,
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun SmartCleanupCard(
    report: StorageAnalyticsReport,
    onClearTemp: () -> Unit,
    onClearArtwork: () -> Unit,
    onClearLyrics: () -> Unit,
    onEmptyTrash: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("storage_cleanup_card"),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Smart Cleanup Center",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Safely clear temporary caches without touching media",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            CleanupActionRow(
                icon = Icons.Rounded.CleaningServices,
                tint = TempChartAmber,
                title = "Temporary & yt-dlp Cache",
                subtitle = "${StorageAnalyticsScanner.formatBytes(report.tempFilesBytes)} • ${report.tempFilesCount} temp files",
                actionLabel = "Clean",
                enabled = report.tempFilesBytes > 0L || report.tempFilesCount > 0,
                testTag = "storage_clean_temp_button",
                onClick = onClearTemp
            )

            CleanupActionRow(
                icon = Icons.Rounded.Image,
                tint = ArtChartRose,
                title = "Artwork & Cover Cache",
                subtitle = "${StorageAnalyticsScanner.formatBytes(report.artworkCacheBytes)} • Re-fetches automatically",
                actionLabel = "Clear",
                enabled = report.artworkCacheBytes > 0L,
                testTag = "storage_clean_artwork_button",
                onClick = onClearArtwork
            )

            CleanupActionRow(
                icon = Icons.Rounded.Lyrics,
                tint = AudioChartViolet,
                title = "Synced Lyrics Cache",
                subtitle = "${StorageAnalyticsScanner.formatBytes(report.lyricsCacheBytes)} • Cached offline LRC files",
                actionLabel = "Clear",
                enabled = report.lyricsCacheBytes > 0L,
                testTag = "storage_clean_lyrics_button",
                onClick = onClearLyrics
            )

            AnimatedVisibility(visible = report.trashedDocumentsCount > 0) {
                CleanupActionRow(
                    icon = Icons.Rounded.DeleteOutline,
                    tint = DocsChartEmerald,
                    title = "Document Trash Bin",
                    subtitle = "${StorageAnalyticsScanner.formatBytes(report.trashedDocumentsBytes)} • ${report.trashedDocumentsCount} trashed docs",
                    actionLabel = "Empty",
                    enabled = report.trashedDocumentsCount > 0,
                    testTag = "storage_empty_trash_button",
                    onClick = onEmptyTrash
                )
            }
        }
    }
}

@Composable
private fun CleanupActionRow(
    icon: ImageVector,
    tint: Color,
    title: String,
    subtitle: String,
    actionLabel: String,
    enabled: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(tint.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Surface(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .clickable(enabled = enabled, onClick = onClick)
                    .testTag(testTag),
                shape = RoundedCornerShape(999.dp),
                color = if (enabled) tint.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceContainerHighest
            ) {
                Text(
                    text = if (enabled) actionLabel else "Clean",
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (enabled) tint else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                )
            }
        }
    }
}

@Composable
private fun LargestStorageItemRow(item: StorageTopFileItem) {
    val color = when (item.category) {
        StorageItemCategory.DOWNLOADED_MEDIA -> MediaChartBlue
        StorageItemCategory.CACHED_DOCUMENTS -> DocsChartEmerald
        StorageItemCategory.TEMPORARY_FILES -> TempChartAmber
    }
    val icon = when (item.category) {
        StorageItemCategory.DOWNLOADED_MEDIA -> Icons.Rounded.VideoLibrary
        StorageItemCategory.CACHED_DOCUMENTS -> Icons.Rounded.Description
        StorageItemCategory.TEMPORARY_FILES -> Icons.Rounded.FolderZip
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(color.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = item.category.label,
                    tint = color,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = item.subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = item.formattedSize,
                style = TabularMonoTextStyle.copy(fontSize = 13.sp, fontWeight = FontWeight.Bold),
                color = color
            )
        }
    }
}

private fun sliceColorForId(id: String): Color = when (id) {
    "downloaded_media" -> MediaChartBlue
    "cached_documents" -> DocsChartEmerald
    "temporary_files" -> TempChartAmber
    else -> MediaChartBlue
}

private fun subBarColorForId(id: String): Color = when (id) {
    "dl_video" -> MediaChartBlue
    "dl_audio" -> AudioChartViolet
    "exported" -> ConvertedChartCyan
    "docs" -> DocsChartEmerald
    "artwork" -> ArtChartRose
    "temp" -> TempChartAmber
    else -> MediaChartBlue
}
