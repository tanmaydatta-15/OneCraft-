package com.tanmaydatta.onecraft.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.MovieFilter
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RotateRight
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.StopCircle
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tanmaydatta.onecraft.diagnostics.DeviceCapabilityInspector
import com.tanmaydatta.onecraft.converter.VideoCodecOption
import com.tanmaydatta.onecraft.converter.VideoCompressionPreset
import com.tanmaydatta.onecraft.converter.VideoFileMetrics
import com.tanmaydatta.onecraft.data.local.VideoCodecPreference
import com.tanmaydatta.onecraft.data.model.ConversionJobUi
import com.tanmaydatta.onecraft.data.model.ConversionType
import com.tanmaydatta.onecraft.data.model.JobStatus
import com.tanmaydatta.onecraft.data.model.MediaTrack
import com.tanmaydatta.onecraft.data.model.MediaType
import com.tanmaydatta.onecraft.data.model.VideoContainerOption
import com.tanmaydatta.onecraft.nativecore.NativeVideoConvertRequest
import com.tanmaydatta.onecraft.nativecore.OneCraftCoreBridge
import com.tanmaydatta.onecraft.ui.component.formatBytes
import com.tanmaydatta.onecraft.ui.theme.TabularMonoTextStyle
import java.util.Locale
import kotlin.math.roundToLong

private data class QuickConvertPreset(
    val id: String,
    val label: String,
    val subtitle: String,
    val container: VideoContainerOption,
    val codec: VideoCodecOption,
    val resolution: VideoCompressionPreset,
    val bitrateMbps: Float,
    val fps: Int,
    val remuxOnly: Boolean
)

/**
 * Full-screen offline Video Converter powered by the Rust `onecraft-media` converter engine,
 * Android Media3 Transformer hardware fast-path, and bundled FFmpeg.
 */
@Composable
fun VideoConverterScreen(
    localVideos: List<MediaTrack>,
    conversionJobs: List<ConversionJobUi>,
    preselectedUri: Uri?,
    preselectedTitle: String?,
    inspectedMetrics: VideoFileMetrics?,
    defaultPreset: VideoCompressionPreset,
    defaultCodec: VideoCodecOption,
    defaultContainer: VideoContainerOption,
    defaultBitrateMbps: Float,
    defaultStripAudio: Boolean,
    defaultSkipSmall: Boolean,
    onInspectVideo: (Uri) -> Unit,
    onStartConvert: (
        Uri,
        VideoCompressionPreset,
        VideoCodecOption,
        VideoContainerOption,
        Float,
        Boolean,
        Boolean,
        Boolean,
        Int,
        Int,
        Long,
        Long
    ) -> Unit,
    onCancelJob: (String) -> Unit,
    onOpenAudioExtractor: (Uri?, String?) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    var selectedUri by remember(preselectedUri) { mutableStateOf(preselectedUri) }
    var selectedTitle by remember(preselectedTitle) { mutableStateOf(preselectedTitle) }
    var resolutionPreset by remember(defaultPreset) { mutableStateOf(defaultPreset) }
    var codecOption by remember(defaultCodec) { mutableStateOf(defaultCodec) }
    var container by remember(defaultContainer) { mutableStateOf(defaultContainer) }
    var bitrateMbps by remember(defaultBitrateMbps) { mutableFloatStateOf(defaultBitrateMbps.coerceIn(0.6f, 16f)) }
    var targetFps by remember { mutableIntStateOf(0) } // 0 = Original
    var rotationDeg by remember { mutableIntStateOf(0) } // 0 / 90 / 180 / 270
    var stripAudio by remember(defaultStripAudio) { mutableStateOf(defaultStripAudio) }
    var remuxOnly by remember { mutableStateOf(false) }
    var skipSmall by remember(defaultSkipSmall) { mutableStateOf(defaultSkipSmall) }
    var trimFraction by remember(selectedUri) { mutableStateOf(0f..1f) }

    val videoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { picked ->
        if (picked != null) {
            selectedUri = picked
            selectedTitle = null
            trimFraction = 0f..1f
            onInspectVideo(picked)
        }
    }

    LaunchedEffect(selectedUri) {
        selectedUri?.let(onInspectVideo)
    }

    val quickPresets = remember {
        listOf(
            QuickConvertPreset(
                id = "whatsapp",
                label = "Share Compact",
                subtitle = "MP4 • H.264 • 480p • 1.2M",
                container = VideoContainerOption.MP4,
                codec = VideoCodecOption.H264,
                resolution = VideoCompressionPreset.COMPACT_480P,
                bitrateMbps = 1.2f,
                fps = 30,
                remuxOnly = false
            ),
            QuickConvertPreset(
                id = "balanced_hevc",
                label = "Balanced HEVC",
                subtitle = "MP4 • HEVC • 720p • 2.5M",
                container = VideoContainerOption.MP4,
                codec = VideoCodecOption.HEVC,
                resolution = VideoCompressionPreset.BALANCED_720P,
                bitrateMbps = 2.5f,
                fps = 0,
                remuxOnly = false
            ),
            QuickConvertPreset(
                id = "hd_1080",
                label = "Full HD 1080p",
                subtitle = "MP4 • H.264 • 1080p • 5.5M",
                container = VideoContainerOption.MP4,
                codec = VideoCodecOption.H264,
                resolution = VideoCompressionPreset.HIGH_1080P,
                bitrateMbps = 5.5f,
                fps = 0,
                remuxOnly = false
            ),
            QuickConvertPreset(
                id = "webm_vp9",
                label = "WebM VP9",
                subtitle = "WebM • VP9 • 720p • 2.2M",
                container = VideoContainerOption.WEBM,
                codec = VideoCodecOption.VP9,
                resolution = VideoCompressionPreset.BALANCED_720P,
                bitrateMbps = 2.2f,
                fps = 30,
                remuxOnly = false
            ),
            QuickConvertPreset(
                id = "mkv_remux",
                label = "Lossless Remux",
                subtitle = "MKV • Stream Copy • Instant",
                container = VideoContainerOption.MKV,
                codec = VideoCodecOption.AUTO,
                resolution = VideoCompressionPreset.HIGH_1080P,
                bitrateMbps = 6.0f,
                fps = 0,
                remuxOnly = true
            )
        )
    }

    val sourceDurationMs = inspectedMetrics?.durationMs ?: 0L
    val trimStartMs = if (sourceDurationMs > 0L && trimFraction.start > 0.005f) {
        (sourceDurationMs * trimFraction.start).roundToLong()
    } else {
        0L
    }
    val trimEndMs = if (sourceDurationMs > 0L && trimFraction.endInclusive < 0.995f) {
        (sourceDurationMs * trimFraction.endInclusive).roundToLong().coerceAtLeast(trimStartMs + 500L)
    } else {
        0L
    }

    val context = LocalContext.current
    val resolvedAutoCodec = remember(context) {
        when (DeviceCapabilityInspector.recommendedAutoVideoCodec(context)) {
            VideoCodecPreference.AV1 -> VideoCodecOption.AV1
            VideoCodecPreference.HEVC -> VideoCodecOption.HEVC
            VideoCodecPreference.VP9 -> VideoCodecOption.VP9
            else -> VideoCodecOption.H264
        }
    }
    val effectiveCodec = if (codecOption == VideoCodecOption.AUTO) resolvedAutoCodec else codecOption
    val rustCodecKey = when (effectiveCodec) {
        VideoCodecOption.AV1 -> "av1"
        VideoCodecOption.HEVC -> "hevc"
        VideoCodecOption.VP9 -> "vp9"
        VideoCodecOption.H264,
        VideoCodecOption.AUTO -> "h264"
    }

    val liveEstimate = remember(
        inspectedMetrics,
        selectedTitle,
        resolutionPreset,
        rustCodecKey,
        container,
        bitrateMbps,
        targetFps,
        rotationDeg,
        trimStartMs,
        trimEndMs,
        stripAudio,
        remuxOnly
    ) {
        OneCraftCoreBridge.estimateVideoConversion(
            NativeVideoConvertRequest(
                sourceName = inspectedMetrics?.displayName ?: selectedTitle ?: "video.mp4",
                sourceWidth = inspectedMetrics?.width ?: 1920,
                sourceHeight = inspectedMetrics?.height ?: 1080,
                sourceDurationMs = sourceDurationMs.takeIf { it > 0L } ?: 60_000L,
                sourceSizeBytes = inspectedMetrics?.sizeBytes ?: 0L,
                targetHeight = resolutionPreset.heightPx,
                targetCodec = rustCodecKey,
                targetContainer = container.ext,
                bitrateMbps = bitrateMbps,
                targetFps = targetFps,
                rotationDeg = rotationDeg,
                trimStartMs = trimStartMs,
                trimEndMs = trimEndMs,
                stripAudio = stripAudio,
                remuxOnly = remuxOnly
            )
        )
    }

    val videoJobs = remember(conversionJobs) {
        conversionJobs.filter { it.type == ConversionType.VIDEO_COMPRESS }
    }
    val deviceVideos = remember(localVideos) {
        localVideos.filter { it.mediaType == MediaType.VIDEO }.take(12)
    }

    Surface(
        modifier = modifier
            .fillMaxSize()
            .testTag("video_converter_screen"),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("video_converter_back_btn")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back"
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Video Converter",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Rust planner • Media3 HW & FFmpeg offline",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                OutlinedButton(
                    onClick = { onOpenAudioExtractor(selectedUri, inspectedMetrics?.displayName ?: selectedTitle) },
                    shape = CircleShape,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("video_converter_to_audio_btn")
                ) {
                    Icon(Icons.Rounded.AudioFile, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("To Audio", style = MaterialTheme.typography.labelMedium)
                }
            }

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Source Video Picker Card
                item(key = "source_card") {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(
                                            Brush.linearGradient(
                                                listOf(Color(0xFF0EA5E9), Color(0xFF2563EB))
                                            )
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.MovieFilter,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(26.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = inspectedMetrics?.displayName
                                            ?: selectedTitle
                                            ?: "Choose a video to convert",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val sub = if (selectedUri != null && inspectedMetrics != null) {
                                        val res = if (inspectedMetrics.width > 0 && inspectedMetrics.height > 0) {
                                            "${inspectedMetrics.width}×${inspectedMetrics.height}"
                                        } else {
                                            "Auto"
                                        }
                                        val dur = formatMsShort(inspectedMetrics.durationMs)
                                        val sz = if (inspectedMetrics.sizeBytes > 0L) formatBytes(inspectedMetrics.sizeBytes) else "Unknown size"
                                        "$res • $dur • $sz"
                                    } else {
                                        "MP4, MKV, WebM • H.264, HEVC, AV1, VP9"
                                    }
                                    Text(
                                        text = sub,
                                        style = TabularMonoTextStyle.copy(fontSize = 12.sp),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Button(
                                    onClick = {
                                        videoPicker.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                                        )
                                    },
                                    shape = CircleShape,
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                    modifier = Modifier.testTag("video_converter_pick_btn")
                                ) {
                                    Icon(Icons.Rounded.VideoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(if (selectedUri == null) "Pick" else "Change")
                                }
                            }

                            if (deviceVideos.isNotEmpty()) {
                                Text(
                                    text = "QUICK PICK FROM DEVICE",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(deviceVideos, key = { it.id }) { track ->
                                        val isCurrent = selectedUri?.toString() == track.uriString
                                        FilterChip(
                                            selected = isCurrent,
                                            onClick = {
                                                val parsed = Uri.parse(track.uriString)
                                                selectedUri = parsed
                                                selectedTitle = track.title
                                                trimFraction = 0f..1f
                                                onInspectVideo(parsed)
                                            },
                                            label = {
                                                Text(
                                                    text = track.title,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.width(120.dp)
                                                )
                                            },
                                            leadingIcon = {
                                                Icon(Icons.Rounded.Videocam, contentDescription = null, modifier = Modifier.size(16.dp))
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Live Rust Conversion Estimate Card
                item(key = "rust_estimate_card") {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Bolt,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = if (liveEstimate.useHardwareMedia3) "Hardware Media3 Fast Path" else "Bundled FFmpeg Engine",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primary
                                ) {
                                    val badge = if (remuxOnly) {
                                        "LOSSLESS"
                                    } else if (liveEstimate.savingsPercent > 0) {
                                        "-${liveEstimate.savingsPercent}%"
                                    } else {
                                        liveEstimate.normalizedCodec.uppercase()
                                    }
                                    Text(
                                        text = badge,
                                        style = TabularMonoTextStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                EstimateMetricColumn(
                                    label = "Output",
                                    value = "${liveEstimate.targetWidth}×${liveEstimate.targetHeight}"
                                )
                                EstimateMetricColumn(
                                    label = "Format",
                                    value = "${liveEstimate.normalizedContainer.uppercase()} • ${liveEstimate.normalizedCodec.uppercase()}"
                                )
                                EstimateMetricColumn(
                                    label = "Est. Size",
                                    value = if (liveEstimate.estimatedBytes > 0L) formatBytes(liveEstimate.estimatedBytes) else "Auto"
                                )
                                EstimateMetricColumn(
                                    label = "Duration",
                                    value = formatMsShort(liveEstimate.effectiveDurationMs)
                                )
                            }

                            liveEstimate.warnings.forEach { warn ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.WarningAmber,
                                        contentDescription = null,
                                        tint = Color(0xFFF59E0B),
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = warn,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                // One-Tap Presets
                item(key = "presets_row") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "QUICK PRESETS",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(quickPresets, key = { it.id }) { p ->
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                                    modifier = Modifier
                                        .clickable {
                                            container = p.container
                                            codecOption = p.codec
                                            resolutionPreset = p.resolution
                                            bitrateMbps = p.bitrateMbps
                                            targetFps = p.fps
                                            remuxOnly = p.remuxOnly
                                        }
                                        .testTag("video_preset_${p.id}")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = p.label,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = p.subtitle,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Format, Codec & Resolution Controls
                item(key = "format_controls") {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            // Container Format
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "Container Format",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    VideoContainerOption.entries.forEach { option ->
                                        FilterChip(
                                            selected = container == option,
                                            onClick = {
                                                container = option
                                                if (option == VideoContainerOption.WEBM &&
                                                    codecOption != VideoCodecOption.VP9 &&
                                                    codecOption != VideoCodecOption.AV1
                                                ) {
                                                    codecOption = VideoCodecOption.VP9
                                                }
                                            },
                                            label = { Text(option.ext.uppercase()) },
                                            modifier = Modifier.testTag("video_container_${option.ext}")
                                        )
                                    }
                                }
                            }

                            // Lossless Remux Toggle
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Lossless Remux (Stream Copy)",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "Change container instantly without re-encoding",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = remuxOnly,
                                    onCheckedChange = { remuxOnly = it },
                                    modifier = Modifier.testTag("video_remux_switch")
                                )
                            }

                            if (!remuxOnly) {
                                // Video Codec
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = "Video Codec",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        items(VideoCodecOption.entries) { option ->
                                            FilterChip(
                                                selected = codecOption == option,
                                                onClick = { codecOption = option },
                                                label = { Text(option.shortBadge) },
                                                modifier = Modifier.testTag("video_codec_${option.name.lowercase()}")
                                            )
                                        }
                                    }
                                }

                                // Resolution
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = "Target Resolution",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        VideoCompressionPreset.entries.forEach { preset ->
                                            FilterChip(
                                                selected = resolutionPreset == preset,
                                                onClick = {
                                                    resolutionPreset = preset
                                                    bitrateMbps = (preset.bitrateBps / 1_000_000f).coerceIn(0.6f, 16f)
                                                },
                                                label = { Text("${preset.heightPx}p") },
                                                modifier = Modifier.testTag("video_res_${preset.heightPx}p")
                                            )
                                        }
                                    }
                                }

                                // Bitrate Slider
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(Icons.Rounded.HighQuality, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Text("Target Bitrate", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        }
                                        Text(
                                            text = String.format(Locale.US, "%.1f Mbps", bitrateMbps),
                                            style = TabularMonoTextStyle.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    Slider(
                                        value = bitrateMbps,
                                        onValueChange = { bitrateMbps = (it * 10f).roundToLong() / 10f },
                                        valueRange = 0.6f..14.0f,
                                        modifier = Modifier.testTag("video_bitrate_slider")
                                    )
                                }

                                // Frame Rate & Rotation
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Icon(Icons.Rounded.Speed, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Text("Frame Rate", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            listOf(0 to "Orig", 24 to "24", 30 to "30", 60 to "60").forEach { (fps, label) ->
                                                FilterChip(
                                                    selected = targetFps == fps,
                                                    onClick = { targetFps = fps },
                                                    label = { Text(label, style = MaterialTheme.typography.labelSmall) }
                                                )
                                            }
                                        }
                                    }
                                }

                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Icon(Icons.Rounded.RotateRight, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Text("Rotation", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        listOf(0, 90, 180, 270).forEach { deg ->
                                            FilterChip(
                                                selected = rotationDeg == deg,
                                                onClick = { rotationDeg = deg },
                                                label = { Text(if (deg == 0) "0°" else "${deg}°") }
                                            )
                                        }
                                    }
                                }
                            }

                            // Trim Range Slider (when duration is known)
                            if (sourceDurationMs > 2_000L) {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Icon(Icons.Rounded.ContentCut, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Text("Trim Clip", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        }
                                        val endDisplay = if (trimEndMs > 0L) trimEndMs else sourceDurationMs
                                        Text(
                                            text = "${formatMsShort(trimStartMs)} – ${formatMsShort(endDisplay)}",
                                            style = TabularMonoTextStyle.copy(fontSize = 12.sp),
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    RangeSlider(
                                        value = trimFraction,
                                        onValueChange = { range ->
                                            val minSpan = 0.02f
                                            if (range.endInclusive - range.start >= minSpan) {
                                                trimFraction = range
                                            }
                                        },
                                        valueRange = 0f..1f
                                    )
                                }
                            }

                            // Audio Mute & Skip Small Toggles
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Rounded.VolumeOff, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Text("Mute / Strip Audio Track", style = MaterialTheme.typography.bodyMedium)
                                }
                                Switch(checked = stripAudio, onCheckedChange = { stripAudio = it })
                            }

                            if (!remuxOnly) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Text("Skip if savings < 10%", style = MaterialTheme.typography.bodyMedium)
                                    }
                                    Switch(checked = skipSmall, onCheckedChange = { skipSmall = it })
                                }
                            }
                        }
                    }
                }

                // Active & Recent Video Conversion Queue
                if (videoJobs.isNotEmpty()) {
                    item(key = "jobs_header") {
                        Text(
                            text = "CONVERSION QUEUE (${videoJobs.size})",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    items(videoJobs, key = { it.id }) { job ->
                        VideoConversionJobCard(
                            job = job,
                            onCancel = { onCancelJob(job.id) }
                        )
                    }
                }

                item(key = "bottom_spacer") {
                    Spacer(modifier = Modifier.height(12.dp))
                }
            }

            // Bottom Primary Convert CTA
            Surface(
                tonalElevation = 4.dp,
                shadowElevation = 8.dp,
                color = MaterialTheme.colorScheme.surface
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Button(
                        onClick = {
                            val targetUri = selectedUri ?: return@Button
                            onStartConvert(
                                targetUri,
                                resolutionPreset,
                                codecOption,
                                container,
                                bitrateMbps,
                                skipSmall,
                                stripAudio,
                                remuxOnly,
                                targetFps,
                                rotationDeg,
                                trimStartMs,
                                trimEndMs
                            )
                        },
                        enabled = selectedUri != null,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("video_converter_start_btn")
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        val actionLabel = if (selectedUri == null) {
                            "Pick a Video First"
                        } else if (remuxOnly) {
                            "Remux to ${liveEstimate.normalizedContainer.uppercase()}"
                        } else {
                            "Convert to ${liveEstimate.targetHeight}p ${liveEstimate.normalizedCodec.uppercase()} (${liveEstimate.normalizedContainer.uppercase()})"
                        }
                        Text(
                            text = actionLabel,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EstimateMetricColumn(
    label: String,
    value: String
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = TabularMonoTextStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun VideoConversionJobCard(
    job: ConversionJobUi,
    onCancel: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = when (job.status) {
                        JobStatus.COMPLETED -> Icons.Rounded.CheckCircle
                        JobStatus.FAILED -> Icons.Rounded.ErrorOutline
                        else -> Icons.Rounded.MovieFilter
                    },
                    contentDescription = null,
                    tint = when (job.status) {
                        JobStatus.COMPLETED -> Color(0xFF10B981)
                        JobStatus.FAILED -> MaterialTheme.colorScheme.error
                        else -> MaterialTheme.colorScheme.primary
                    },
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = job.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (job.status == JobStatus.FAILED && !job.errorMessage.isNullOrBlank()) {
                            job.errorMessage
                        } else {
                            job.detailLabel
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (job.status == JobStatus.FAILED) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (job.status == JobStatus.RUNNING || job.status == JobStatus.QUEUED) {
                    IconButton(
                        onClick = onCancel,
                        modifier = Modifier.testTag("video_job_cancel_${job.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.StopCircle,
                            contentDescription = "Cancel conversion",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                } else if (job.status == JobStatus.COMPLETED && job.sizeAfterBytes > 0L) {
                    val delta = if (job.sizeBeforeBytes > 0L) {
                        "${formatBytes(job.sizeBeforeBytes)} → ${formatBytes(job.sizeAfterBytes)}"
                    } else {
                        formatBytes(job.sizeAfterBytes)
                    }
                    Surface(
                        shape = CircleShape,
                        color = Color(0xFF10B981).copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = delta,
                            style = TabularMonoTextStyle.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                            color = Color(0xFF10B981),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
            if (job.status == JobStatus.RUNNING || job.status == JobStatus.QUEUED) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LinearProgressIndicator(
                        progress = { job.progress.coerceIn(0f, 1f) },
                        modifier = Modifier
                            .weight(1f)
                            .height(6.dp)
                            .clip(CircleShape)
                    )
                    Text(
                        text = "${(job.progress * 100f).toInt()}%",
                        style = TabularMonoTextStyle.copy(fontSize = 11.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

private fun formatMsShort(ms: Long): String {
    if (ms <= 0L) return "0:00"
    val totalSec = ms / 1000L
    val hours = totalSec / 3600L
    val mins = (totalSec % 3600L) / 60L
    val secs = totalSec % 60L
    return if (hours > 0L) {
        String.format(Locale.US, "%d:%02d:%02d", hours, mins, secs)
    } else {
        String.format(Locale.US, "%d:%02d", mins, secs)
    }
}
