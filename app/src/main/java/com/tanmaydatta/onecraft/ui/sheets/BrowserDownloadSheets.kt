/*
 * OneCraft — In-App Browser 4-Step Walkthrough & Inline Format/Rename/Download Sheet
 * Copyright (C) 2025-2026 Tanmay Datta
 * Implements the 4-step dark-backdrop onboarding guide and crisp bottom format/rename/download
 * sheet with thumbnail preview, selectable blue-bordered quality cards, and yt-dlp/FFmpeg dispatch.
 * 100% offline-first, zero ads, zero sign-in prompts.
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.tanmaydatta.onecraft.ui.sheets

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Hd
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.VideoFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.tanmaydatta.onecraft.data.model.DownloadFormatPreset
import com.tanmaydatta.onecraft.downloader.InspectedMediaFormats
import com.tanmaydatta.onecraft.downloader.UniversalLinkResolvers
import com.tanmaydatta.onecraft.ui.component.formatBytes
import com.tanmaydatta.onecraft.ui.component.formatDuration
import com.tanmaydatta.onecraft.ui.theme.TabularMonoTextStyle

private val BrowserCoralRed = Color(0xFFF24E42)
private val SelectionBlue = Color(0xFF1A73E8)
private val SelectionBlueBg = Color(0xFFEAF2FE)
private val GuideDarkBackdrop = Color(0xD90B0E14)
private val GuideCardBg = Color(0xFF171C26)

data class InlineQualityOption(
    val id: String,
    val badgeLabel: String,
    val detailLabel: String,
    val isAudioOnly: Boolean,
    val preset: DownloadFormatPreset,
    val ytDlpFlags: String,
    val sizeEstimateLabel: String? = null
)

/**
 * Pure builder for yt-dlp command flags used by the inline bottom format/rename/download sheet.
 * Always embeds thumbnails (as JPG), metadata, and preserves real channel name as artist.
 */
object BrowserDownloadFlagBuilder {
    fun buildQualityOptions(inspected: InspectedMediaFormats?): List<InlineQualityOption> {
        val videoByHeight = inspected?.videoOnlyFormats
            ?.groupBy { opt ->
                val h = Regex("(\\d{3,4})p", RegexOption.IGNORE_CASE)
                    .find(opt.resolutionLabel)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 0
                h
            }
            .orEmpty()
        val bestAudioId = inspected?.suggestedAudioId ?: inspected?.audioFormats?.firstOrNull()?.formatId

        fun estimateForHeight(h: Int): String? {
            val v = videoByHeight[h]?.firstOrNull()
            val a = inspected?.audioFormats?.firstOrNull { it.formatId == bestAudioId }
            val total = (v?.fileSizeBytes ?: 0L) + (a?.fileSizeBytes ?: 0L)
            return if (total > 0L) formatBytes(total) else null
        }

        val audioSize = inspected?.audioFormats?.firstOrNull { it.formatId == bestAudioId }?.fileSizeBytes
            ?.takeIf { it > 0L }?.let { formatBytes(it) }

        val commonMetaFlags =
            "--embed-thumbnail --convert-thumbnails jpg --embed-metadata --parse-metadata \"channel:%(meta_artist)s\""

        return listOf(
            InlineQualityOption(
                id = "1080p",
                badgeLabel = "1080P",
                detailLabel = "Full HD • MP4",
                isAudioOnly = false,
                preset = DownloadFormatPreset.VIDEO_MP4_HIGH,
                ytDlpFlags = "-f \"bv*[height<=1080]+ba/b[height<=1080]/best\" --merge-output-format mp4 $commonMetaFlags",
                sizeEstimateLabel = estimateForHeight(1080)
            ),
            InlineQualityOption(
                id = "720p",
                badgeLabel = "720P",
                detailLabel = "HD • MP4",
                isAudioOnly = false,
                preset = DownloadFormatPreset.VIDEO_MP4_STANDARD,
                ytDlpFlags = "-f \"bv*[height<=720]+ba/b[height<=720]/best\" --merge-output-format mp4 $commonMetaFlags",
                sizeEstimateLabel = estimateForHeight(720)
            ),
            InlineQualityOption(
                id = "480p",
                badgeLabel = "480P",
                detailLabel = "Data Saver • MP4",
                isAudioOnly = false,
                preset = DownloadFormatPreset.VIDEO_MP4_COMPACT,
                ytDlpFlags = "-f \"bv*[height<=480]+ba/b[height<=480]/best\" --merge-output-format mp4 $commonMetaFlags",
                sizeEstimateLabel = estimateForHeight(480)
            ),
            InlineQualityOption(
                id = "m4a_audio",
                badgeLabel = "M4A Audio",
                detailLabel = "High Quality • AAC",
                isAudioOnly = true,
                preset = DownloadFormatPreset.AUDIO_M4A_HIGH,
                ytDlpFlags = "-f \"ba/best\" --extract-audio --audio-format m4a $commonMetaFlags",
                sizeEstimateLabel = audioSize
            )
        )
    }
}

/**
 * 4-Step dark-backdrop onboarding walkthrough modal matching screenshots 51127–51129.
 */
@Composable
fun BrowserDownloadWalkthroughDialog(
    onDismiss: () -> Unit
) {
    var stepIndex by remember { mutableIntStateOf(0) }
    val totalSteps = 4

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(GuideDarkBackdrop)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 22.dp, vertical = 20.dp)
                .testTag("browser_walkthrough_overlay")
        ) {
            // Top-right close '✕' button
            Surface(
                shape = CircleShape,
                color = Color.White.copy(alpha = 0.14f),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .minimumInteractiveComponentSize()
                    .size(40.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onDismiss)
                    .testTag("walkthrough_close_btn")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close download guide",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // Center interactive card
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = GuideCardBg,
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val safeStep = stepIndex.coerceIn(0, totalSteps - 1)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // Step counter pill ("1/4" .. "4/4")
                        Surface(
                            shape = CircleShape,
                            color = BrowserCoralRed.copy(alpha = 0.18f),
                            border = BorderStroke(1.dp, BrowserCoralRed.copy(alpha = 0.45f))
                        ) {
                            Text(
                                text = "${safeStep + 1} / $totalSteps",
                                style = TabularMonoTextStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold),
                                color = Color(0xFFFF8A80),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                            )
                        }

                        // Step artwork illustration
                        AnimatedContent(
                            targetState = safeStep,
                            transitionSpec = { fadeIn() togetherWith fadeOut() },
                            label = "walkthrough_step_illustration"
                        ) { idx ->
                            WalkthroughStepIllustration(step = idx.coerceIn(0, totalSteps - 1))
                        }

                        val (heading, description) = when (safeStep) {
                            0 -> "1 Go to website" to "Enter any video website address or search query in the top browser bar."
                            1 -> "2 Play the video" to "Tap play on the embedded video so OneCraft automatically detects the media stream."
                            2 -> "3 Click the download button" to "Tap the inline video download icon or the coral-red button in the bottom-right corner."
                            else -> "4 Choose format & save" to "Pick 1080P, 720P, 480P, or M4A Audio, rename if you like, and save directly to local storage."
                        }

                        Text(
                            text = heading,
                            fontSize = 21.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = description,
                            fontSize = 14.sp,
                            lineHeight = 20.sp,
                            color = Color(0xFFB8C0CC),
                            textAlign = TextAlign.Center
                        )

                        // Step dots
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            repeat(totalSteps) { dotIdx ->
                                val active = dotIdx == safeStep
                                Box(
                                    modifier = Modifier
                                        .height(8.dp)
                                        .width(if (active) 24.dp else 8.dp)
                                        .clip(CircleShape)
                                        .background(if (active) BrowserCoralRed else Color.White.copy(alpha = 0.28f))
                                )
                            }
                        }

                        // Navigation Row: Back (<) + NEXT / GOT IT
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            if (safeStep > 0) {
                                Surface(
                                    shape = CircleShape,
                                    color = Color.White.copy(alpha = 0.12f),
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .clickable { stepIndex = (safeStep - 1).coerceIn(0, totalSteps - 1) }
                                        .testTag("walkthrough_back_btn")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                            contentDescription = "Previous step",
                                            tint = Color.White,
                                            modifier = Modifier.size(26.dp)
                                        )
                                    }
                                }
                            }
                            Button(
                                onClick = {
                                    if (safeStep < totalSteps - 1) {
                                        stepIndex = (safeStep + 1).coerceIn(0, totalSteps - 1)
                                    } else {
                                        onDismiss()
                                    }
                                },
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = BrowserCoralRed,
                                    contentColor = Color.White
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("walkthrough_next_btn")
                            ) {
                                Text(
                                    text = if (stepIndex < totalSteps - 1) "NEXT" else "START BROWSING",
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 0.8.sp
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
private fun WalkthroughStepIllustration(step: Int) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(172.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(
                Brush.linearGradient(
                    listOf(Color(0xFF202736), Color(0xFF131822))
                )
            )
            .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(18.dp))
            .padding(14.dp)
    ) {
        when (step) {
            0 -> {
                // Step 1: Address bar mockup with glowing search/URL bar
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = Color.White,
                        border = BorderStroke(2.dp, BrowserCoralRed),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.Public, contentDescription = null, tint = SelectionBlue, modifier = Modifier.size(18.dp))
                            Text(
                                text = "https://youtube.com/watch?v=...",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFF111111),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(Icons.Rounded.Search, contentDescription = null, tint = BrowserCoralRed, modifier = Modifier.size(18.dp))
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("YouTube", "Vimeo", "Commons").forEach { site ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color.White.copy(alpha = 0.09f),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = site,
                                    fontSize = 11.sp,
                                    color = Color(0xFFD6DCE6),
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(vertical = 10.dp)
                                )
                            }
                        }
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.White.copy(alpha = 0.05f))
                    )
                }
            }

            1 -> {
                // Step 2: Embedded video player with play button highlight
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            Brush.linearGradient(listOf(Color(0xFF1E293B), Color(0xFF0F172A)))
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .background(SelectionBlue.copy(alpha = 0.22f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = SelectionBlue,
                            modifier = Modifier.size(50.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(30.dp))
                            }
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = Color(0xFF10B981).copy(alpha = 0.22f),
                        border = BorderStroke(1.dp, Color(0xFF10B981)),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 10.dp)
                    ) {
                        Text(
                            text = "Detecting video & audio streams…",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF6EE7B7),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            2 -> {
                // Step 3: Inline video download badge + coral-red floating bottom-right FAB
                Box(modifier = Modifier.fillMaxSize()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(104.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFF0F172A))
                            .padding(10.dp)
                    ) {
                        Text(
                            text = "Playing Video Stream",
                            fontSize = 12.sp,
                            color = Color(0xFFCBD5E1),
                            modifier = Modifier.align(Alignment.TopStart)
                        )
                        // Inline download icon badge
                        Surface(
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.16f),
                            border = BorderStroke(1.5.dp, BrowserCoralRed),
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .size(34.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.Download, contentDescription = null, tint = BrowserCoralRed, modifier = Modifier.size(18.dp))
                            }
                        }
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.2f))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.45f)
                                    .height(4.dp)
                                    .background(BrowserCoralRed)
                            )
                        }
                    }

                    // Bottom-right floating coral-red FAB with halo
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(BrowserCoralRed.copy(alpha = 0.25f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = BrowserCoralRed,
                            shadowElevation = 6.dp,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.Download, contentDescription = null, tint = Color.White, modifier = Modifier.size(24.dp))
                            }
                        }
                    }
                }
            }

            else -> {
                // Step 4: Blue-selected format card preview
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = SelectionBlueBg,
                            border = BorderStroke(2.dp, SelectionBlue),
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text("1080P", fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, color = Color(0xFF111111))
                                    Text("MP4 • HD", fontSize = 10.sp, color = Color(0xFF475569))
                                }
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = SelectionBlue, modifier = Modifier.size(18.dp))
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color.White.copy(alpha = 0.08f),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)) {
                                Text("M4A Audio", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color.White)
                                Text("AAC • Offline", fontSize = 10.sp, color = Color(0xFF94A3B8))
                            }
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = BrowserCoralRed,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 10.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Download to Device", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                    }
                }
            }
        }
    }
}

/**
 * Crisp inline bottom format, rename & download sheet (matching screenshot 51130.jpg).
 * Displays thumbnail preview, editable title, source/status badge, blue-bordered quality cards
 * (1080P, 720P, 480P, M4A Audio) with checkmark badge, and Close / Rename / Download action bar.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InlineBrowserDownloadSheet(
    detectedUrl: String,
    initialTitle: String,
    initialThumbnailUrl: String? = null,
    sourceBadge: String = "Stream Detected",
    onStartDownload: (
        url: String,
        customTitle: String?,
        preset: DownloadFormatPreset,
        ytDlpFlags: String
    ) -> Unit,
    onOpenAdvancedFormats: ((String) -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var inspected by remember(detectedUrl) { mutableStateOf<InspectedMediaFormats?>(null) }
    var isInspecting by remember(detectedUrl) { mutableStateOf(true) }
    var editableTitle by remember(detectedUrl, initialTitle) {
        mutableStateOf(initialTitle.ifBlank { "Detected Video" })
    }
    var showRenameDialog by remember { mutableStateOf(false) }

    val qualityOptions = remember(inspected) {
        BrowserDownloadFlagBuilder.buildQualityOptions(inspected)
    }
    var selectedOptionId by remember(detectedUrl) { mutableStateOf("1080p") }

    LaunchedEffect(detectedUrl) {
        isInspecting = true
        UniversalLinkResolvers.inspectFormats(context, detectedUrl)
            .onSuccess { fmt ->
                inspected = fmt
                if (fmt.title.isNotBlank() && (editableTitle == "Detected Video" || editableTitle == initialTitle)) {
                    editableTitle = fmt.title
                }
            }
        isInspecting = false
    }

    val chosenOption = qualityOptions.firstOrNull { it.id == selectedOptionId } ?: qualityOptions.first()
    val effectiveThumb = inspected?.thumbnailUrl ?: initialThumbnailUrl
    val effectiveUploader = inspected?.uploader?.takeIf { it.isNotBlank() }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color.White,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp)
                .padding(bottom = 20.dp)
                .testTag("inline_browser_download_sheet"),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header: Thumbnail + Title + Channel + Source Status Badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 104.dp, height = 66.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF1E293B)),
                    contentAlignment = Alignment.Center
                ) {
                    if (!effectiveThumb.isNullOrBlank()) {
                        AsyncImage(
                            model = effectiveThumb,
                            contentDescription = "Detected video thumbnail",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.VideoFile,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.7f),
                            modifier = Modifier.size(30.dp)
                        )
                    }
                    val dur = inspected?.durationSec ?: 0L
                    if (dur > 0L) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = Color.Black.copy(alpha = 0.72f),
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(4.dp)
                        ) {
                            Text(
                                text = formatDuration(dur * 1000L),
                                style = TabularMonoTextStyle.copy(fontSize = 10.sp),
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = if (isInspecting) Color(0xFFFFF7ED) else Color(0xFFECFDF5)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                if (isInspecting) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(10.dp),
                                        strokeWidth = 1.6.dp,
                                        color = Color(0xFFEA580C)
                                    )
                                }
                                Text(
                                    text = if (isInspecting) "Inspecting…" else sourceBadge,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isInspecting) Color(0xFFEA580C) else Color(0xFF047857)
                                )
                            }
                        }
                    }
                    Text(
                        text = editableTitle,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF111111),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("inline_dl_title_text")
                    )
                    Text(
                        text = effectiveUploader ?: detectedUrl.removePrefix("https://").removePrefix("http://").take(42),
                        fontSize = 12.sp,
                        color = Color(0xFF64748B),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            HorizontalDivider(color = Color(0xFFECEEF2))

            // Quality / Format Selection Grid (2x2 cards with blue border + ✓ badge)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Select quality & format",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF475569)
                )
                if (onOpenAdvancedFormats != null) {
                    Text(
                        text = "All streams",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = SelectionBlue,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable {
                                onDismiss()
                                onOpenAdvancedFormats(detectedUrl)
                            }
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                qualityOptions.chunked(2).forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowItems.forEach { opt ->
                            val selected = opt.id == selectedOptionId
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) SelectionBlueBg else Color(0xFFF6F7FA),
                                border = BorderStroke(
                                    width = if (selected) 2.dp else 1.dp,
                                    color = if (selected) SelectionBlue else Color(0xFFE2E8F0)
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { selectedOptionId = opt.id }
                                    .testTag("inline_format_card_${opt.id}")
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 12.dp)
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (opt.isAudioOnly) Icons.Rounded.AudioFile else Icons.Rounded.Hd,
                                                contentDescription = null,
                                                tint = if (selected) SelectionBlue else Color(0xFF475569),
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Text(
                                                text = opt.badgeLabel,
                                                fontSize = 15.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = if (selected) SelectionBlue else Color(0xFF111111)
                                            )
                                        }
                                        Text(
                                            text = listOfNotNull(opt.detailLabel, opt.sizeEstimateLabel).joinToString(" • "),
                                            fontSize = 11.sp,
                                            color = Color(0xFF64748B),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if (selected) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .size(20.dp)
                                                .clip(CircleShape)
                                                .background(SelectionBlue),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = "Selected format",
                                                tint = Color.White,
                                                modifier = Modifier.size(13.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = Color(0xFFECEEF2))

            // Bottom Action Bar: Close (✕) | Rename | Download
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color(0xFFF1F5F9),
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onDismiss)
                        .testTag("inline_dl_close_btn")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close download sheet",
                            tint = Color(0xFF111111),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                OutlinedButton(
                    onClick = { showRenameDialog = true },
                    shape = CircleShape,
                    border = BorderStroke(1.dp, Color(0xFFCBD5E1)),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("inline_dl_rename_btn")
                ) {
                    Icon(Icons.Rounded.Edit, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Rename", color = Color(0xFF111111), fontWeight = FontWeight.SemiBold)
                }

                Button(
                    onClick = {
                        onStartDownload(
                            inspected?.sourceUrl ?: detectedUrl,
                            editableTitle.trim().takeIf { it.isNotBlank() },
                            chosenOption.preset,
                            chosenOption.ytDlpFlags
                        )
                        onDismiss()
                    },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BrowserCoralRed,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("inline_dl_confirm_btn")
                ) {
                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Download", fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    if (showRenameDialog) {
        var draft by remember(editableTitle) { mutableStateOf(editableTitle) }
        AlertDialog(
            onDismissRequest = { showRenameDialog = false },
            containerColor = Color.White,
            title = { Text("Rename file", fontWeight = FontWeight.Bold, color = Color(0xFF111111)) },
            text = {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    label = { Text("Video / audio filename") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (draft.isNotBlank()) editableTitle = draft.trim()
                        showRenameDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SelectionBlue)
                ) { Text("Save", color = Color.White) }
            },
            dismissButton = {
                TextButton(onClick = { showRenameDialog = false }) {
                    Text("Cancel", color = Color(0xFF64748B))
                }
            }
        )
    }
}
