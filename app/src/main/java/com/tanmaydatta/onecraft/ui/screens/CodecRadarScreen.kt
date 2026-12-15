package com.tanmaydatta.onecraft.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Audiotrack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeveloperBoard
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.HdrOn
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.ScreenshotMonitor
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tanmaydatta.onecraft.diagnostics.CodecCapability
import com.tanmaydatta.onecraft.diagnostics.CodecSupportLevel
import com.tanmaydatta.onecraft.diagnostics.DeviceCapabilityInspector
import com.tanmaydatta.onecraft.diagnostics.DeviceDiagnosticsReport
import com.tanmaydatta.onecraft.diagnostics.FiletypeCapability
import com.tanmaydatta.onecraft.diagnostics.RawMediaCodecInfoEntry
import com.tanmaydatta.onecraft.nativecore.NativeCodecRadarAxis
import com.tanmaydatta.onecraft.ui.theme.TabularMonoTextStyle
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

private enum class RadarViewMode(val label: String) {
    OVERVIEW("Overview"),
    DECODERS("MediaCodecInfo"),
    RESOLUTIONS("Resolutions"),
    CONTAINERS("Containers")
}

private val RadarCyan = Color(0xFF06B6D4)
private val RadarEmerald = Color(0xFF10B981)
private val RadarAmber = Color(0xFFF59E0B)
private val RadarViolet = Color(0xFF8B5CF6)
private val RadarSlate = Color(0xFF64748B)

/**
 * Full-screen Hardware Codec Radar inspecting Android's live `MediaCodecList` & `MediaCodecInfo`
 * decoders/encoders, `Display.HdrCapabilities` + 10-bit HDR profiles, and maximum supported
 * resolutions/frame rates, backed by the Rust `onecraft-media` 6-axis radar scorer.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CodecRadarScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    var scanNonce by remember { mutableIntStateOf(0) }
    var copiedFeedback by remember { mutableStateOf(false) }
    var viewMode by remember { mutableStateOf(RadarViewMode.OVERVIEW) }
    var hardwareOnly by remember { mutableStateOf(false) }
    var decodersOnly by remember { mutableStateOf(true) }
    var hdrOnly by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }

    val report = remember(context, scanNonce) { DeviceCapabilityInspector.inspect(context) }
    val scanTimeLabel = remember(report.scannedAtEpochMs) {
        SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date(report.scannedAtEpochMs))
    }

    var radarRevealed by remember(scanNonce) { mutableStateOf(false) }
    LaunchedEffect(scanNonce) { radarRevealed = true }
    val radarProgress by animateFloatAsState(
        targetValue = if (radarRevealed) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessLow),
        label = "codec_radar_reveal"
    )

    val filteredCoreCodecs = remember(report.codecs, hardwareOnly, hdrOnly, searchQuery) {
        val q = searchQuery.trim().lowercase()
        report.codecs.filter { c ->
            val hwOk = !hardwareOnly || c.decodeSupport == CodecSupportLevel.HARDWARE || c.encodeSupport == CodecSupportLevel.HARDWARE
            val hdrOk = !hdrOnly || c.supports10Bit || c.hdrProfiles.isNotEmpty()
            val qOk = q.isEmpty() ||
                c.displayName.lowercase().contains(q) ||
                c.shortBadge.lowercase().contains(q) ||
                c.mimeType.lowercase().contains(q) ||
                (c.primaryDecoderName?.lowercase()?.contains(q) == true)
            hwOk && hdrOk && qOk
        }
    }

    val filteredRawCodecs = remember(report.rawMediaCodecs, hardwareOnly, decodersOnly, hdrOnly, searchQuery) {
        val q = searchQuery.trim().lowercase()
        report.rawMediaCodecs.filter { entry ->
            val hwOk = !hardwareOnly || entry.isHardwareAccelerated
            val decOk = !decodersOnly || !entry.isEncoder
            val hdrOk = !hdrOnly || entry.supports10Bit || entry.hdrProfiles.isNotEmpty()
            val qOk = q.isEmpty() ||
                entry.name.lowercase().contains(q) ||
                entry.canonicalName.lowercase().contains(q) ||
                entry.mimeType.lowercase().contains(q)
            hwOk && decOk && hdrOk && qOk
        }
    }

    Surface(
        modifier = modifier
            .fillMaxSize()
            .testTag("codec_radar_screen"),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("codec_radar_back_btn")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back"
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Hardware Codec Radar",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${report.deviceModel} • ${report.totalDiscoveredMediaCodecs} drivers • $scanTimeLabel",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = {
                        copiedFeedback = false
                        scanNonce++
                    },
                    modifier = Modifier.testTag("codec_radar_rescan_btn")
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Rescan MediaCodecList")
                }
                IconButton(
                    onClick = {
                        clipboardManager.setText(AnnotatedString(report.toClipboardSummary()))
                        copiedFeedback = true
                    },
                    modifier = Modifier.testTag("codec_radar_copy_btn")
                ) {
                    Icon(
                        imageVector = if (copiedFeedback) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                        contentDescription = "Copy diagnostics report",
                        tint = if (copiedFeedback) RadarEmerald else MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            // Mode Selector Chips
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(RadarViewMode.entries) { mode ->
                    FilterChip(
                        selected = viewMode == mode,
                        onClick = { viewMode = mode },
                        label = {
                            val countSuffix = when (mode) {
                                RadarViewMode.DECODERS -> " (${report.rawMediaCodecs.size})"
                                RadarViewMode.CONTAINERS -> " (${report.filetypeMatrix.size})"
                                else -> ""
                            }
                            Text("${mode.label}$countSuffix")
                        },
                        modifier = Modifier.testTag("codec_radar_tab_${mode.name.lowercase()}")
                    )
                }
            }

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .navigationBarsPadding(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                when (viewMode) {
                    RadarViewMode.OVERVIEW -> {
                        item(key = "radar_hero") {
                            RadarHeroCard(
                                report = report,
                                progress = radarProgress
                            )
                        }
                        item(key = "hdr_card") {
                            HdrCapabilitiesCard(report = report)
                        }
                        item(key = "resolution_ladder") {
                            MaxResolutionSummaryCard(report = report)
                        }
                        item(key = "core_codecs_header") {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "DEVICE DECODERS (${filteredCoreCodecs.size})",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    FilterChip(
                                        selected = hardwareOnly,
                                        onClick = { hardwareOnly = !hardwareOnly },
                                        label = { Text("HW Only", style = MaterialTheme.typography.labelSmall) },
                                        modifier = Modifier.testTag("codec_radar_hw_filter")
                                    )
                                    FilterChip(
                                        selected = hdrOnly,
                                        onClick = { hdrOnly = !hdrOnly },
                                        label = { Text("HDR / 10-bit", style = MaterialTheme.typography.labelSmall) },
                                        modifier = Modifier.testTag("codec_radar_hdr_filter")
                                    )
                                }
                            }
                        }
                        items(filteredCoreCodecs, key = { "core_${it.mimeType}" }) { codec ->
                            CoreCodecCapabilityCard(codec = codec)
                        }
                    }

                    RadarViewMode.DECODERS -> {
                        item(key = "raw_search_filters") {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = searchQuery,
                                    onValueChange = { searchQuery = it },
                                    singleLine = true,
                                    placeholder = { Text("Filter MediaCodecInfo (e.g. c2.qti, av01, hevc)") },
                                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                                    trailingIcon = {
                                        if (searchQuery.isNotEmpty()) {
                                            IconButton(onClick = { searchQuery = "" }) {
                                                Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                                            }
                                        }
                                    },
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("codec_radar_search_input")
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    FilterChip(
                                        selected = decodersOnly,
                                        onClick = { decodersOnly = !decodersOnly },
                                        label = { Text("Decoders Only") }
                                    )
                                    FilterChip(
                                        selected = hardwareOnly,
                                        onClick = { hardwareOnly = !hardwareOnly },
                                        label = { Text("Hardware") }
                                    )
                                    FilterChip(
                                        selected = hdrOnly,
                                        onClick = { hdrOnly = !hdrOnly },
                                        label = { Text("HDR / 10-bit") }
                                    )
                                }
                            }
                        }
                        if (filteredRawCodecs.isEmpty()) {
                            item(key = "raw_empty") {
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(24.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(Icons.Rounded.Memory, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text("No matching MediaCodecInfo drivers", style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            "Try disabling a filter or clearing the search box.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        } else {
                            items(
                                items = filteredRawCodecs,
                                key = { "${it.name}_${it.mimeType}_${it.isEncoder}" }
                            ) { entry ->
                                RawMediaCodecCard(entry = entry)
                            }
                        }
                    }

                    RadarViewMode.RESOLUTIONS -> {
                        item(key = "res_hdr_banner") {
                            HdrCapabilitiesCard(report = report)
                        }
                        item(key = "res_matrix") {
                            MaxResolutionSummaryCard(report = report)
                        }
                        items(report.videoCodecs, key = { "res_${it.mimeType}" }) { codec ->
                            ResolutionBreakdownCard(codec = codec)
                        }
                    }

                    RadarViewMode.CONTAINERS -> {
                        items(report.filetypeMatrix, key = { "ft_${it.extension}" }) { ft ->
                            FiletypeMatrixCard(ft = ft)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RadarHeroCard(
    report: DeviceDiagnosticsReport,
    progress: Float
) {
    val radar = report.radarSummary
    val maxVideoHeight = remember(report.videoCodecs) {
        report.videoCodecs.maxOfOrNull { it.maxHeight } ?: 0
    }
    val maxVideoFps = remember(report.videoCodecs) {
        report.videoCodecs.mapNotNull { it.maxFrameRate }.maxOrNull() ?: report.refreshRateHz
    }
    val peakResBadge = when {
        maxVideoHeight >= 4320 -> "8K"
        maxVideoHeight >= 2160 -> "4K"
        maxVideoHeight >= 1440 -> "1440p"
        maxVideoHeight >= 1080 -> "1080p"
        else -> "HD"
    }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = Color(0xFF0C1220),
        border = BorderStroke(1.dp, RadarCyan.copy(alpha = 0.35f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("codec_radar_hero_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.radialGradient(
                        colors = listOf(RadarCyan.copy(alpha = 0.14f), Color.Transparent)
                    )
                )
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeveloperBoard,
                            contentDescription = null,
                            tint = RadarCyan,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = radar.tier.uppercase(Locale.US),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = RadarCyan
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = radar.headline,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFCBD5E1)
                    )
                }
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = RadarCyan.copy(alpha = 0.18f),
                    border = BorderStroke(1.dp, RadarCyan.copy(alpha = 0.5f))
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "${radar.overallScore}",
                            style = TabularMonoTextStyle.copy(fontSize = 22.sp, fontWeight = FontWeight.ExtraBold),
                            color = Color.White
                        )
                        Text(
                            text = "/ 100",
                            style = TabularMonoTextStyle.copy(fontSize = 10.sp),
                            color = RadarCyan
                        )
                    }
                }
            }

            // Interactive 6-Axis Radar Canvas
            CodecRadarHexChart(
                axes = radar.axes,
                revealProgress = progress,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(216.dp)
            )

            // 6-Axis Score Readout Chips
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                RadarStatPill(
                    label = "HW Video",
                    value = "${report.hardwareVideoDecoderCount}/${report.videoCodecs.size}",
                    accent = RadarEmerald,
                    modifier = Modifier.weight(1f)
                )
                RadarStatPill(
                    label = "HDR Modes",
                    value = if (report.hdrDisplayProfile.isHdrCapable) "${report.hdrDisplayProfile.supportedStandards.size}" else "SDR",
                    accent = RadarAmber,
                    modifier = Modifier.weight(1f)
                )
                RadarStatPill(
                    label = "Peak Res",
                    value = peakResBadge,
                    accent = RadarCyan,
                    modifier = Modifier.weight(1f)
                )
                RadarStatPill(
                    label = "Max FPS",
                    value = "${maxVideoFps}Hz",
                    accent = RadarViolet,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun CodecRadarHexChart(
    axes: List<NativeCodecRadarAxis>,
    revealProgress: Float,
    modifier: Modifier = Modifier
) {
    if (axes.isEmpty()) return
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val count = axes.size
            val cx = size.width / 2f
            val cy = size.height / 2f
            val radius = min(size.width, size.height) * 0.36f
            val stepAngle = (2.0 * PI / count).toFloat()
            val startAngle = (-PI / 2.0).toFloat()

            // Concentric guide rings (25%, 50%, 75%, 100%)
            listOf(0.25f, 0.50f, 0.75f, 1.0f).forEach { ring ->
                val ringPath = Path()
                for (i in 0 until count) {
                    val angle = startAngle + i * stepAngle
                    val x = cx + cos(angle) * radius * ring
                    val y = cy + sin(angle) * radius * ring
                    if (i == 0) ringPath.moveTo(x, y) else ringPath.lineTo(x, y)
                }
                ringPath.close()
                drawPath(
                    path = ringPath,
                    color = Color.White.copy(alpha = if (ring == 1f) 0.22f else 0.11f),
                    style = Stroke(width = if (ring == 1f) 1.5f else 1f)
                )
            }

            // Spokes
            for (i in 0 until count) {
                val angle = startAngle + i * stepAngle
                drawLine(
                    color = Color.White.copy(alpha = 0.14f),
                    start = Offset(cx, cy),
                    end = Offset(cx + cos(angle) * radius, cy + sin(angle) * radius),
                    strokeWidth = 1f
                )
            }

            // Data Polygon
            val dataPath = Path()
            val vertices = mutableListOf<Offset>()
            for (i in 0 until count) {
                val frac = ((axes[i].score.coerceIn(0, 100) / 100f) * revealProgress).coerceIn(0.08f, 1f)
                val angle = startAngle + i * stepAngle
                val pt = Offset(cx + cos(angle) * radius * frac, cy + sin(angle) * radius * frac)
                vertices += pt
                if (i == 0) dataPath.moveTo(pt.x, pt.y) else dataPath.lineTo(pt.x, pt.y)
            }
            dataPath.close()

            drawPath(
                path = dataPath,
                brush = Brush.radialGradient(
                    colors = listOf(RadarCyan.copy(alpha = 0.42f), RadarEmerald.copy(alpha = 0.16f)),
                    center = Offset(cx, cy),
                    radius = radius
                )
            )
            drawPath(
                path = dataPath,
                color = RadarCyan,
                style = Stroke(width = 3f, cap = StrokeCap.Round)
            )

            // Glowing Vertex Nodes
            vertices.forEach { pt ->
                drawCircle(color = RadarCyan.copy(alpha = 0.35f), radius = 10f, center = pt)
                drawCircle(color = Color.White, radius = 4.5f, center = pt)
            }
        }

        // Axis Perimeter Labels (positioned cleanly around top, top-right, bottom-right, bottom, bottom-left, top-left)
        if (axes.size == 6) {
            RadarAxisBadge(axes[0], Modifier.align(Alignment.TopCenter))
            RadarAxisBadge(axes[1], Modifier.align(Alignment.TopEnd).padding(top = 34.dp, end = 4.dp))
            RadarAxisBadge(axes[2], Modifier.align(Alignment.BottomEnd).padding(bottom = 34.dp, end = 4.dp))
            RadarAxisBadge(axes[3], Modifier.align(Alignment.BottomCenter))
            RadarAxisBadge(axes[4], Modifier.align(Alignment.BottomStart).padding(bottom = 34.dp, start = 4.dp))
            RadarAxisBadge(axes[5], Modifier.align(Alignment.TopStart).padding(top = 34.dp, start = 4.dp))
        }
    }
}

@Composable
private fun RadarAxisBadge(axis: NativeCodecRadarAxis, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "${axis.label} ${axis.score}",
            style = TabularMonoTextStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold),
            color = Color.White
        )
        Text(
            text = axis.detail,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
            color = Color(0xFF94A3B8),
            maxLines = 1
        )
    }
}

@Composable
private fun RadarStatPill(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = Color.White.copy(alpha = 0.06f),
        border = BorderStroke(0.8.dp, accent.copy(alpha = 0.32f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = TabularMonoTextStyle.copy(fontSize = 13.sp, fontWeight = FontWeight.Bold),
                color = accent,
                maxLines = 1
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = Color(0xFFCBD5E1),
                maxLines = 1
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HdrCapabilitiesCard(report: DeviceDiagnosticsReport) {
    val hdr = report.hdrDisplayProfile
    val allStandards = listOf("Dolby Vision", "HDR10+", "HDR10", "HLG")
    val decoderHdrTags = remember(report.videoCodecs) {
        report.videoCodecs
            .filter { it.hdrProfiles.isNotEmpty() || it.supports10Bit }
            .map { "${it.shortBadge}: ${it.hdrProfiles.joinToString("/").ifBlank { "10-bit" }}" }
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("codec_radar_hdr_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(RadarAmber.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.HdrOn, contentDescription = null, tint = RadarAmber)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "HDR & Display Pipeline",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${report.displayResolution} • ${report.refreshRateHz} Hz • ${report.displayDensityDpi} dpi" +
                            if (hdr.isWideColorGamut) " • Wide Gamut" else "",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                allStandards.forEach { std ->
                    val supported = hdr.supportedStandards.any { it.equals(std, ignoreCase = true) }
                    Surface(
                        shape = CircleShape,
                        color = if (supported) RadarAmber.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(
                            1.dp,
                            if (supported) RadarAmber else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = if (supported) Icons.Rounded.CheckCircle else Icons.Rounded.Close,
                                contentDescription = null,
                                tint = if (supported) RadarAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = std,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (supported) FontWeight.Bold else FontWeight.Normal,
                                color = if (supported) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            if (hdr.maxLuminanceNits != null || hdr.minLuminanceNits != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    hdr.maxLuminanceNits?.let { maxLum ->
                        LuminanceCell("Peak Brightness", "${maxLum.roundToInt()} nits", Modifier.weight(1f))
                    }
                    hdr.maxAverageLuminanceNits?.let { avgLum ->
                        LuminanceCell("Max Avg", "${avgLum.roundToInt()} nits", Modifier.weight(1f))
                    }
                    hdr.minLuminanceNits?.let { minLum ->
                        LuminanceCell("Min Black", String.format(Locale.US, "%.2f nits", minLum), Modifier.weight(1f))
                    }
                }
            }

            if (decoderHdrTags.isNotEmpty()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                Text(
                    text = "10-BIT & HDR DECODER PROFILES",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    decoderHdrTags.forEach { tag ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = RadarViolet.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = tag,
                                style = TabularMonoTextStyle.copy(fontSize = 11.sp),
                                color = RadarViolet,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LuminanceCell(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainer
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = TabularMonoTextStyle.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onSurface)
        }
    }
}

@Composable
private fun MaxResolutionSummaryCard(report: DeviceDiagnosticsReport) {
    val flagshipVideo = remember(report.videoCodecs) {
        report.videoCodecs.filter { it.shortBadge in setOf("AV1", "HEVC", "VP9", "H.264", "DoVi") }
    }
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("codec_radar_resolution_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(RadarCyan.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.HighQuality, contentDescription = null, tint = RadarCyan)
                }
                Column {
                    Text(
                        text = "Maximum Supported Resolutions",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Live MediaCodecInfo.VideoCapabilities size & frame-rate matrix",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Matrix Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Codec", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1.3f))
                Text("1080p60", style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
                Text("4K 30", style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
                Text("4K 60", style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
                Text("8K", style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center, modifier = Modifier.weight(0.8f))
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

            flagshipVideo.forEach { codec ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1.3f)) {
                        Text(codec.shortBadge, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        Text(
                            text = if (codec.maxWidth > 0 && codec.maxHeight > 0) "${codec.maxWidth}×${codec.maxHeight}" else codec.decodeSupport.label,
                            style = TabularMonoTextStyle.copy(fontSize = 10.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    ResolutionCheckDot(codec.supports1080p60, Modifier.weight(1f))
                    ResolutionCheckDot(codec.supports4k30, Modifier.weight(1f))
                    ResolutionCheckDot(codec.supports4k60, Modifier.weight(1f))
                    ResolutionCheckDot(codec.supports8k, Modifier.weight(0.8f))
                }
            }
        }
    }
}

@Composable
private fun ResolutionCheckDot(supported: Boolean, modifier: Modifier = Modifier) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Icon(
            imageVector = if (supported) Icons.Rounded.CheckCircle else Icons.Rounded.Close,
            contentDescription = if (supported) "Supported" else "Not supported",
            tint = if (supported) RadarEmerald else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
            modifier = Modifier.size(18.dp)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CoreCodecCapabilityCard(codec: CodecCapability) {
    var expanded by remember { mutableStateOf(false) }
    val supportColor = when (codec.decodeSupport) {
        CodecSupportLevel.HARDWARE -> RadarEmerald
        CodecSupportLevel.SOFTWARE_ONLY -> RadarAmber
        CodecSupportLevel.UNAVAILABLE -> RadarSlate
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { expanded = !expanded }
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(supportColor.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (codec.isAudio) Icons.Rounded.Audiotrack else Icons.Rounded.Movie,
                        contentDescription = null,
                        tint = supportColor,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(codec.displayName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Surface(shape = CircleShape, color = supportColor.copy(alpha = 0.16f)) {
                            Text(
                                text = codec.decodeSupport.label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = supportColor,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text(
                        text = listOfNotNull(
                            codec.maxResolutionLabel,
                            codec.maxFrameRate?.let { "${it}fps" },
                            codec.bitrateRangeLabel
                        ).joinToString(" • ").ifBlank { codec.mimeType },
                        style = TabularMonoTextStyle.copy(fontSize = 11.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (expanded) "Collapse" else "Expand"
                )
            }

            if (codec.hdrProfiles.isNotEmpty()) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    codec.hdrProfiles.forEach { profile ->
                        Surface(shape = RoundedCornerShape(6.dp), color = RadarAmber.copy(alpha = 0.15f)) {
                            Text(
                                text = profile,
                                style = TabularMonoTextStyle.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                                color = RadarAmber,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(visible = expanded, enter = expandVertically(), exit = shrinkVertically()) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                    Text("MIME: ${codec.mimeType}", style = TabularMonoTextStyle.copy(fontSize = 11.sp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    codec.primaryDecoderName?.let {
                        Text("Primary Decoder: $it", style = TabularMonoTextStyle.copy(fontSize = 11.sp))
                    }
                    codec.primaryEncoderName?.let {
                        Text("Primary Encoder: $it (${codec.encodeSupport.label})", style = TabularMonoTextStyle.copy(fontSize = 11.sp))
                    }
                    codec.maxInstances?.let {
                        Text("Max Concurrent Instances: $it", style = TabularMonoTextStyle.copy(fontSize = 11.sp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    codec.media3ExtensionNote?.let {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = RadarCyan, modifier = Modifier.size(14.dp))
                            Text(it, style = MaterialTheme.typography.labelSmall, color = RadarCyan)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RawMediaCodecCard(entry: RawMediaCodecInfoEntry) {
    val badgeColor = if (entry.isHardwareAccelerated) RadarEmerald else RadarAmber
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = entry.name,
                    style = MaterialTheme.typography.titleSmall.copy(fontFamily = FontFamily.Monospace),
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Surface(shape = CircleShape, color = badgeColor.copy(alpha = 0.16f)) {
                    Text(
                        text = if (entry.isHardwareAccelerated) "HW" else "SW",
                        style = TabularMonoTextStyle.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                        color = badgeColor,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
                Surface(shape = CircleShape, color = MaterialTheme.colorScheme.secondaryContainer) {
                    Text(
                        text = if (entry.isEncoder) "ENC" else "DEC",
                        style = TabularMonoTextStyle.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
            }
            Text(
                text = listOfNotNull(
                    entry.mimeType,
                    entry.maxResolutionLabel,
                    entry.maxFrameRate?.let { "${it}fps" },
                    entry.bitrateRangeLabel,
                    entry.maxInstances?.let { "${it}× inst" }
                ).joinToString(" • "),
                style = TabularMonoTextStyle.copy(fontSize = 11.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (entry.hdrProfiles.isNotEmpty()) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    entry.hdrProfiles.forEach { tag ->
                        Surface(shape = RoundedCornerShape(6.dp), color = RadarAmber.copy(alpha = 0.16f)) {
                            Text(
                                text = tag,
                                style = TabularMonoTextStyle.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                                color = RadarAmber,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ResolutionBreakdownCard(codec: CodecCapability) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(codec.displayName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(
                    text = codec.maxResolutionLabel ?: codec.decodeSupport.label,
                    style = TabularMonoTextStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold),
                    color = RadarCyan
                )
            }
            Text(
                text = listOfNotNull(
                    codec.primaryDecoderName,
                    codec.maxFrameRate?.let { "Up to $it fps" },
                    codec.bitrateRangeLabel,
                    codec.maxInstances?.let { "$it concurrent" }
                ).joinToString(" • "),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun FiletypeMatrixCard(ft: FiletypeCapability) {
    val decColor = when (ft.decodeSupport) {
        CodecSupportLevel.HARDWARE -> RadarEmerald
        CodecSupportLevel.SOFTWARE_ONLY -> RadarAmber
        CodecSupportLevel.UNAVAILABLE -> RadarSlate
    }
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(shape = RoundedCornerShape(12.dp), color = decColor.copy(alpha = 0.16f)) {
                Text(
                    text = ft.extension,
                    style = TabularMonoTextStyle.copy(fontWeight = FontWeight.ExtraBold),
                    color = decColor,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(ft.containerName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(ft.engineNote, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
