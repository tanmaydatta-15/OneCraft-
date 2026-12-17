/*
 * OneCraft — OpenTune Codec & Filetype Radar Sheet
 * Copyright (C) 2025-2026 Tanmay Datta
 * Refactored to OpenTune spring ModalBottomSheet & M3 styling.
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.tanmaydatta.onecraft.ui.sheets

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Audiotrack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeveloperBoard
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.ScreenshotMonitor
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.tanmaydatta.onecraft.diagnostics.CodecCapability
import com.tanmaydatta.onecraft.diagnostics.CodecSupportLevel
import com.tanmaydatta.onecraft.diagnostics.DeviceCapabilityInspector
import com.tanmaydatta.onecraft.diagnostics.FiletypeCapability
import com.tanmaydatta.onecraft.diagnostics.FiletypeCategory
import com.tanmaydatta.onecraft.ui.component.OpenTuneModalSheet
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class DiagnosticTab(val label: String) {
    ALL("All"),
    VIDEO("Video"),
    AUDIO("Audio"),
    FILETYPES("Filetypes")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CodecDiagnosticSheet(
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val cs = MaterialTheme.colorScheme
    var scanNonce by remember { mutableIntStateOf(0) }
    var copiedFeedback by remember { mutableStateOf(false) }
    var selectedTab by remember { mutableStateOf(DiagnosticTab.ALL) }
    var hardwareOnly by remember { mutableStateOf(false) }
    var filterQuery by remember { mutableStateOf("") }

    val report = remember(context, scanNonce) { DeviceCapabilityInspector.inspect(context) }
    val scanTimeLabel = remember(report.scannedAtEpochMs) {
        SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date(report.scannedAtEpochMs))
    }

    val normalizedQuery = filterQuery.trim().lowercase()
    val filteredVideo = remember(report.videoCodecs, hardwareOnly, normalizedQuery) {
        report.videoCodecs.filter { codec ->
            val hwPass = !hardwareOnly || codec.decodeSupport == CodecSupportLevel.HARDWARE || codec.encodeSupport == CodecSupportLevel.HARDWARE
            val qPass = normalizedQuery.isBlank() ||
                codec.displayName.lowercase().contains(normalizedQuery) ||
                codec.shortBadge.lowercase().contains(normalizedQuery) ||
                codec.mimeType.lowercase().contains(normalizedQuery) ||
                codec.fileExtensions.any { it.lowercase().contains(normalizedQuery) } ||
                codec.hardwareDecoders.any { it.lowercase().contains(normalizedQuery) } ||
                codec.hardwareEncoders.any { it.lowercase().contains(normalizedQuery) }
            hwPass && qPass
        }
    }
    val filteredAudio = remember(report.audioCodecs, hardwareOnly, normalizedQuery) {
        report.audioCodecs.filter { codec ->
            val hwPass = !hardwareOnly || codec.decodeSupport == CodecSupportLevel.HARDWARE || codec.encodeSupport == CodecSupportLevel.HARDWARE
            val qPass = normalizedQuery.isBlank() ||
                codec.displayName.lowercase().contains(normalizedQuery) ||
                codec.shortBadge.lowercase().contains(normalizedQuery) ||
                codec.mimeType.lowercase().contains(normalizedQuery) ||
                codec.fileExtensions.any { it.lowercase().contains(normalizedQuery) }
            hwPass && qPass
        }
    }
    val filteredFiletypes = remember(report.filetypeMatrix, hardwareOnly, normalizedQuery) {
        report.filetypeMatrix.filter { ft ->
            val hwPass = !hardwareOnly || ft.decodeSupport == CodecSupportLevel.HARDWARE || ft.encodeSupport == CodecSupportLevel.HARDWARE
            val qPass = normalizedQuery.isBlank() ||
                ft.extension.lowercase().contains(normalizedQuery) ||
                ft.containerName.lowercase().contains(normalizedQuery) ||
                ft.mimeType.lowercase().contains(normalizedQuery) ||
                ft.relatedCodecs.any { it.lowercase().contains(normalizedQuery) }
            hwPass && qPass
        }
    }

    OpenTuneModalSheet(
        onDismiss = onDismiss,
        modifier = Modifier.testTag("codec_diagnostic_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            Brush.linearGradient(colors = listOf(cs.primary, cs.tertiary))
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeveloperBoard,
                        contentDescription = "Hardware Codec Diagnostics",
                        tint = cs.onPrimary,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Codec & Filetype Radar",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = cs.onSurface
                    )
                    Text(
                        text = "Live MediaCodecList • ${report.totalDiscoveredMediaCodecs} drivers • $scanTimeLabel",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = { scanNonce++ },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("codec_diag_rescan_btn")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Re-scan MediaCodecList",
                        tint = cs.primary
                    )
                }
            }

            val recommended = report.recommendedAutoVideoCodec()
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = cs.surfaceContainerHigh,
                border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TelemetryMetricTile(
                            title = "HW Video Decode",
                            value = "${report.hardwareVideoDecoderCount}/${report.videoCodecs.size}",
                            accent = Color(0xFF4CAF50),
                            modifier = Modifier.weight(1f)
                        )
                        TelemetryMetricTile(
                            title = "HW Video Encode",
                            value = "${report.hardwareVideoEncoderCount}/${report.videoCodecs.size}",
                            accent = cs.primary,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TelemetryMetricTile(
                            title = "Audio Codecs",
                            value = "${report.audioCodecs.count { it.decodeSupport != CodecSupportLevel.UNAVAILABLE }}/${report.audioCodecs.size}",
                            accent = cs.tertiary,
                            modifier = Modifier.weight(1f)
                        )
                        TelemetryMetricTile(
                            title = "Filetypes Ready",
                            value = "${report.playableFiletypeCount}/${report.filetypeMatrix.size}",
                            accent = Color(0xFF26A69A),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        SummaryStatChip("Auto Pick: ${recommended.shortBadge}", cs.primaryContainer, cs.onPrimaryContainer)
                        SummaryStatChip(
                            if (report.media3Av1ExtensionAvailable) "NextLib dav1d: Active" else "dav1d: Inactive",
                            cs.secondaryContainer,
                            cs.onSecondaryContainer
                        )
                        SummaryStatChip("${report.refreshRateHz} Hz • ${report.displayDensityDpi} dpi", cs.surfaceContainerLow, cs.onSurfaceVariant)
                    }

                    Text(
                        text = if (report.isAv1SoftwareOnly) {
                            "AV1 runs via software decoder on this SoC. Media3 NextLib/dav1d ensures smooth AV1 playback while Auto prefers ${recommended.label} for lowest battery use."
                        } else {
                            "Native hardware AV1 decoding detected — 4K AV1 + Opus MKV/MP4 playback runs with full hardware acceleration."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant
                    )
                }
            }

            OutlinedTextField(
                value = filterQuery,
                onValueChange = { filterQuery = it },
                placeholder = { Text("Filter codec, extension (.mkv, .avif), or driver...") },
                singleLine = true,
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                trailingIcon = {
                    if (filterQuery.isNotEmpty()) {
                        IconButton(onClick = { filterQuery = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear filter", modifier = Modifier.size(18.dp))
                        }
                    }
                },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("codec_diag_search_input")
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                DiagnosticTab.entries.forEach { tab ->
                    FilterChip(
                        selected = selectedTab == tab,
                        onClick = { selectedTab = tab },
                        label = { Text(tab.label, fontWeight = FontWeight.SemiBold) },
                        modifier = Modifier.testTag("codec_diag_tab_${tab.name.lowercase()}")
                    )
                }
                FilterChip(
                    selected = hardwareOnly,
                    onClick = { hardwareOnly = !hardwareOnly },
                    leadingIcon = { Icon(Icons.Rounded.Memory, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text("HW Only", fontWeight = FontWeight.SemiBold) },
                    modifier = Modifier.testTag("codec_diag_hw_only_chip")
                )
            }

            if (selectedTab == DiagnosticTab.ALL || selectedTab == DiagnosticTab.VIDEO) {
                SectionHeaderWithCount(title = "VIDEO CODECS — DECODE & ENCODE", count = filteredVideo.size)
                if (filteredVideo.isEmpty()) {
                    EmptyFilterPlaceholder("No video codecs match your filter.")
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        filteredVideo.forEach { codec -> CodecDiagnosticCard(codec = codec) }
                    }
                }
            }

            if (selectedTab == DiagnosticTab.ALL || selectedTab == DiagnosticTab.AUDIO) {
                SectionHeaderWithCount(title = "AUDIO CODECS — DECODE & ENCODE", count = filteredAudio.size)
                if (filteredAudio.isEmpty()) {
                    EmptyFilterPlaceholder("No audio codecs match your filter.")
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        filteredAudio.forEach { codec -> CodecDiagnosticCard(codec = codec) }
                    }
                }
            }

            if (selectedTab == DiagnosticTab.ALL || selectedTab == DiagnosticTab.FILETYPES) {
                SectionHeaderWithCount(title = "FILETYPES & CONTAINER MATRIX", count = filteredFiletypes.size)
                if (filteredFiletypes.isEmpty()) {
                    EmptyFilterPlaceholder("No filetypes match your filter.")
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        filteredFiletypes.forEach { filetype -> FiletypeDiagnosticCard(filetype = filetype) }
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(20.dp),
                color = cs.surfaceContainerLow,
                border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SectionLabelRow(Icons.Rounded.PhoneAndroid, "DEVICE & BUILD")
                    KeyValueDiagnosticRow("Model", report.deviceModel)
                    KeyValueDiagnosticRow("Android", report.androidVersion)
                    KeyValueDiagnosticRow("Build", report.buildNumber)
                    KeyValueDiagnosticRow("CPU ABIs", report.supportedAbis)
                    KeyValueDiagnosticRow("Kernel", report.kernelVersion)

                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 6.dp),
                        color = cs.outlineVariant.copy(alpha = 0.4f)
                    )

                    SectionLabelRow(Icons.Rounded.ScreenshotMonitor, "DISPLAY & HDR")
                    KeyValueDiagnosticRow("Resolution", report.displayResolution)
                    KeyValueDiagnosticRow("Density", "${report.displayDensityDpi} dpi")
                    KeyValueDiagnosticRow("Refresh rate", "${report.refreshRateHz} Hz")
                    KeyValueDiagnosticRow("HDR", report.hdrCapabilities)

                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 6.dp),
                        color = cs.outlineVariant.copy(alpha = 0.4f)
                    )

                    SectionLabelRow(Icons.Rounded.Apps, "APP")
                    KeyValueDiagnosticRow("Version", report.appVersionLabel)
                    KeyValueDiagnosticRow("Build type", report.appBuildType)
                    KeyValueDiagnosticRow("Installed from", report.installedFrom)
                    KeyValueDiagnosticRow("Package", report.packageName)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        clipboardManager.setText(AnnotatedString(report.toClipboardSummary()))
                        copiedFeedback = true
                    },
                    shape = CircleShape,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("codec_diag_copy_btn")
                ) {
                    Icon(
                        imageVector = if (copiedFeedback) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (copiedFeedback) "Copied" else "Copy Report",
                        fontWeight = FontWeight.Bold
                    )
                }

                Button(
                    onClick = onDismiss,
                    shape = CircleShape,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("codec_diag_done_btn")
                ) {
                    Text("Close", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun TelemetryMetricTile(
    title: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = cs.surfaceContainerLow,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.25f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = accent
            )
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = cs.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SectionHeaderWithCount(title: String, count: Int) {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = cs.primary
        )
        Text(
            text = "$count items",
            style = MaterialTheme.typography.labelSmall,
            color = cs.onSurfaceVariant
        )
    }
}

@Composable
private fun EmptyFilterPlaceholder(message: String) {
    val cs = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = cs.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(Icons.Rounded.FilterList, contentDescription = null, tint = cs.onSurfaceVariant, modifier = Modifier.size(18.dp))
            Text(text = message, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CodecDiagnosticCard(codec: CodecCapability) {
    val cs = MaterialTheme.colorScheme
    var expanded by remember(codec.mimeType) { mutableStateOf(false) }
    val hasAnyHw = codec.decodeSupport == CodecSupportLevel.HARDWARE || codec.encodeSupport == CodecSupportLevel.HARDWARE

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = cs.surfaceContainerLow,
        border = BorderStroke(
            width = 1.dp,
            color = if (hasAnyHw) Color(0xFF4CAF50).copy(alpha = 0.32f) else cs.outlineVariant.copy(alpha = 0.45f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable { expanded = !expanded }
            .testTag("codec_card_${codec.shortBadge.lowercase().replace(".", "").replace("-", "")}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = cs.surfaceContainerHighest,
                    modifier = Modifier.size(width = 58.dp, height = 42.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = codec.shortBadge,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = cs.primary
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = codec.displayName,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = cs.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (codec.supports10Bit) {
                            Surface(shape = RoundedCornerShape(6.dp), color = cs.tertiaryContainer) {
                                Text(
                                    text = "10-bit",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = cs.onTertiaryContainer,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = codec.mimeType,
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                        color = cs.onSurfaceVariant
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (expanded) "Hide codec drivers" else "Inspect codec drivers",
                    tint = cs.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SupportDirectionPill("Decode", codec.decodeSupport, Modifier.weight(1f))
                SupportDirectionPill("Encode", codec.encodeSupport, Modifier.weight(1f))
            }

            val specLine = buildList {
                codec.maxResolutionLabel?.let { add("Max $it") }
                codec.maxFrameRate?.let { add("${it}fps") }
                codec.bitrateRangeLabel?.let { add(it) }
            }.joinToString(" • ")

            if (specLine.isNotBlank()) {
                Text(
                    text = specLine,
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (codec.fileExtensions.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    codec.fileExtensions.forEach { ext ->
                        Surface(shape = RoundedCornerShape(6.dp), color = cs.surfaceContainerHighest) {
                            Text(
                                text = ext,
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = FontFamily.Monospace,
                                color = cs.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }

            codec.media3ExtensionNote?.let { note ->
                Text(
                    text = note,
                    style = MaterialTheme.typography.labelSmall,
                    color = cs.primary,
                    fontWeight = FontWeight.Medium
                )
            }

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(),
                exit = shrinkVertically()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.35f))
                    DecoderDriverList("Hardware decoders (${codec.hardwareDecoders.size})", codec.hardwareDecoders, Color(0xFF4CAF50))
                    DecoderDriverList("Software decoders (${codec.softwareDecoders.size})", codec.softwareDecoders, Color(0xFFFF9800))
                    DecoderDriverList("Hardware encoders (${codec.hardwareEncoders.size})", codec.hardwareEncoders, cs.primary)
                    DecoderDriverList("Software encoders (${codec.softwareEncoders.size})", codec.softwareEncoders, cs.tertiary)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FiletypeDiagnosticCard(filetype: FiletypeCapability) {
    val cs = MaterialTheme.colorScheme
    val icon = when (filetype.category) {
        FiletypeCategory.VIDEO -> Icons.Rounded.Movie
        FiletypeCategory.AUDIO -> Icons.Rounded.Audiotrack
        FiletypeCategory.IMAGE -> Icons.Rounded.Image
    }
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = cs.surfaceContainerLow,
        border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("filetype_card_${filetype.extension.lowercase().replace(".", "")}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = cs.secondaryContainer,
                    modifier = Modifier.size(width = 62.dp, height = 40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = filetype.extension,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = cs.onSecondaryContainer
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = filetype.containerName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = cs.onSurface
                    )
                    Text(
                        text = "${filetype.category.label} • ${filetype.mimeType}",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                        color = cs.onSurfaceVariant
                    )
                }
                Icon(imageVector = icon, contentDescription = filetype.category.label, tint = cs.primary, modifier = Modifier.size(20.dp))
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SupportDirectionPill("Play", filetype.decodeSupport, Modifier.weight(1f))
                SupportDirectionPill("Export", filetype.encodeSupport, Modifier.weight(1f))
            }

            Text(text = filetype.engineNote, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)

            if (filetype.relatedCodecs.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    filetype.relatedCodecs.forEach { tag ->
                        Surface(shape = RoundedCornerShape(6.dp), color = cs.surfaceContainerHighest) {
                            Text(
                                text = tag,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = cs.primary,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SupportDirectionPill(
    direction: String,
    level: CodecSupportLevel,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val (bg, fg, icon) = when (level) {
        CodecSupportLevel.HARDWARE -> Triple(Color(0xFF1B5E20).copy(alpha = 0.20f), Color(0xFF4CAF50), Icons.Rounded.CheckCircle)
        CodecSupportLevel.SOFTWARE_ONLY -> Triple(Color(0xFFE65100).copy(alpha = 0.18f), Color(0xFFFF9800), Icons.Rounded.AutoAwesome)
        CodecSupportLevel.UNAVAILABLE -> Triple(cs.errorContainer.copy(alpha = 0.7f), cs.onErrorContainer, Icons.Rounded.WarningAmber)
    }

    Surface(shape = RoundedCornerShape(10.dp), color = bg, modifier = modifier) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = fg, modifier = Modifier.size(14.dp))
            Text(
                text = "$direction: ${level.label}",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun DecoderDriverList(label: String, items: List<String>, accent: Color) {
    val cs = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(text = label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = accent)
        if (items.isEmpty()) {
            Text(text = "None reported by MediaCodecList", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
        } else {
            items.forEach { name ->
                Text(
                    text = "• $name",
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = FontFamily.Monospace,
                    color = cs.onSurface
                )
            }
        }
    }
}

@Composable
private fun SummaryStatChip(text: String, bg: Color, fg: Color) {
    Surface(shape = CircleShape, color = bg) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = fg,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun SectionLabelRow(icon: ImageVector, title: String) {
    val cs = MaterialTheme.colorScheme
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(imageVector = icon, contentDescription = null, tint = cs.primary, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(text = title, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = cs.primary)
    }
}

@Composable
private fun KeyValueDiagnosticRow(label: String, value: String) {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = cs.onSurfaceVariant,
            modifier = Modifier.width(88.dp)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            color = cs.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
    }
}
