package com.tanmaydatta.onecraft.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.Update
import androidx.compose.material.icons.rounded.WavingHand
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tanmaydatta.onecraft.BuildConfig
import com.tanmaydatta.onecraft.OneCraftApplication
import com.tanmaydatta.onecraft.R
import com.tanmaydatta.onecraft.data.Welcome
import com.tanmaydatta.onecraft.nativecore.OneCraftCoreBridge
import com.tanmaydatta.onecraft.ui.components.GlassBackButton
import com.tanmaydatta.onecraft.ui.components.TopEdgeFrost

private const val GITHUB_REPO_URL = "https://github.com/tanmaydatta-15/OneCraft-"
private const val DEV_INSTAGRAM_URL = "https://www.instagram.com/tanmay.sudo"

private val OPEN_SOURCE_LICENSES_TEXT = """
OneCraft is open-source software licensed under the GNU General Public License v3.0 (GPL-3.0).

Core UI & Audio Acknowledgements:
• OpenTune / NepTune (GPL-3.0) — Jetpack Compose Material 3 player architecture, floating glass dock, spring bottom sheets, cover-art color extraction & lyrics view design
• Outfit Font Family (SIL OFL 1.1) — Geometric sans-serif display & UI typography
• Jaudiotagger (LGPL-2.1) — Real ID3v2.3 & MP4 audio metadata and embedded artwork tagging
• AndroidX Media3 ExoPlayer & Transformer (Apache 2.0) — Audio/video playback, MediaSession & hardware-accelerated transcoding
• NextLib FFmpeg & FFmpegKit (GPL-3.0) — Extended codecs, audio processing & container muxing
• yt-dlp & NewPipeExtractor (Unlicense / GPL-3.0) — Local media extraction engine
• PDFBox-Android (Apache 2.0) & ML Kit OCR — Offline PDF Studio editing & text recognition
• 9-Crate Rust Core Workspace (crates/onecraft-*) — High-performance PDF, DSP, VCDIFF delta-patching & container engine via JNI
• OkHttp, Coil 3, Room, DataStore & kotlinx.serialization (Apache 2.0)
""".trimIndent()

@Composable
fun AboutScreen(
    onOpenAutoUpdate: () -> Unit = {},
    onOpenWhatsNew: () -> Unit = {},
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var showLicensesDialog by remember { mutableStateOf(false) }
    var showRustDialog by remember { mutableStateOf(false) }
    var showCrashLogDialog by remember { mutableStateOf(false) }
    var crashLogText by remember { mutableStateOf<String?>(null) }

    val versionBadge = remember { "v${BuildConfig.VERSION_NAME}" }
    val nativeLoaded = remember { OneCraftCoreBridge.isNativeLoaded }
    val rustModules = remember { OneCraftCoreBridge.coreModules() }
    val cs = MaterialTheme.colorScheme

    val openUrl: (String) -> Unit = { url ->
        runCatching {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            )
        }
    }

    val shareDiagnostics: () -> Unit = {
        val log = OneCraftApplication.readLastCrashLog(context)?.takeIf { it.isNotBlank() }
            ?: "OneCraft v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})\nRust core JNI: ${if (nativeLoaded) "ACTIVE" else "FALLBACK"}\nNo crash log recorded in filesDir/last_crash.txt."
        runCatching {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, "OneCraft ${BuildConfig.VERSION_NAME} diagnostics")
                putExtra(Intent.EXTRA_TEXT, log)
            }
            context.startActivity(Intent.createChooser(intent, "Export diagnostics"))
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(cs.background)
            .testTag("about_screen")
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item(key = "header") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(top = 4.dp, bottom = 4.dp)
                ) {
                    GlassBackButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("about_back_btn")
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "About",
                        style = MaterialTheme.typography.displaySmall,
                        fontWeight = FontWeight.Bold,
                        color = cs.onBackground,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                }
            }

            // Developer hero card with overlapping circular avatar
            item(key = "developer_card") {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 44.dp),
                        shape = RoundedCornerShape(26.dp),
                        color = cs.surfaceContainerLow,
                        border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.45f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 58.dp, bottom = 22.dp, start = 20.dp, end = 20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "DEVELOPER",
                                style = MaterialTheme.typography.labelMedium,
                                letterSpacing = 1.6.sp,
                                color = cs.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Tanmay Datta",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = cs.onSurface
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Surface(
                                onClick = { openUrl(GITHUB_REPO_URL) },
                                shape = CircleShape,
                                color = cs.primaryContainer,
                                modifier = Modifier.testTag("about_github_badge")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Code,
                                        contentDescription = null,
                                        tint = cs.onPrimaryContainer,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "tanmaydatta-15",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = cs.onPrimaryContainer
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(14.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.ic_onecraft_logo),
                                    contentDescription = "OneCraft Logo",
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                )
                                Text(
                                    text = "OneCraft $versionBadge · 100% offline-first",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = cs.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            }
                            Spacer(modifier = Modifier.height(14.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AboutCircleButton(
                                    contentDescription = "Instagram",
                                    onClick = { openUrl(DEV_INSTAGRAM_URL) }
                                ) {
                                    InstagramGlyph(
                                        tint = cs.onSurface,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                AboutCircleButton(
                                    contentDescription = "What's new",
                                    onClick = onOpenWhatsNew
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.History,
                                        contentDescription = null,
                                        tint = cs.onSurface,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                AboutCircleButton(
                                    contentDescription = "Check for updates",
                                    onClick = onOpenAutoUpdate
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Update,
                                        contentDescription = null,
                                        tint = cs.onSurface,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }

                    Image(
                        painter = painterResource(id = R.drawable.dev_tanmay_avatar),
                        contentDescription = "Tanmay Datta",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(92.dp)
                            .align(Alignment.TopCenter)
                            .clip(CircleShape)
                            .border(4.dp, cs.background, CircleShape)
                    )
                }
            }

            // Project group card
            item(key = "project_label") {
                Text(
                    text = "PROJECT",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = cs.onSurfaceVariant,
                    modifier = Modifier.padding(start = 12.dp, top = 4.dp)
                )
            }
            item(key = "project_card") {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    color = cs.surfaceContainerLow,
                    border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.4f))
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        AboutGroupRow(
                            icon = Icons.Rounded.Code,
                            title = "Source code",
                            subtitle = "github.com/tanmaydatta-15/OneCraft- · GPL v3",
                            onClick = { openUrl(GITHUB_REPO_URL) },
                            testTag = "about_source_code_row"
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(start = 60.dp, end = 20.dp),
                            color = cs.outlineVariant.copy(alpha = 0.35f)
                        )
                        AboutGroupRow(
                            icon = Icons.Rounded.StarOutline,
                            title = "Star on GitHub",
                            subtitle = "Support OneCraft development",
                            onClick = { openUrl(GITHUB_REPO_URL) },
                            testTag = "about_star_github_row"
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(start = 60.dp, end = 20.dp),
                            color = cs.outlineVariant.copy(alpha = 0.35f)
                        )
                        AboutGroupRow(
                            icon = Icons.Rounded.Description,
                            title = "Open source licences",
                            subtitle = "OpenTune/NepTune (GPL-3.0), Rust core & libraries",
                            onClick = { showLicensesDialog = true },
                            testTag = "about_licenses_row"
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(start = 60.dp, end = 20.dp),
                            color = cs.outlineVariant.copy(alpha = 0.35f)
                        )
                        AboutGroupRow(
                            icon = Icons.Rounded.Memory,
                            title = "Rust core status",
                            subtitle = if (nativeLoaded) "JNI native engine active (${rustModules.size} crates)" else "Pure-Kotlin fallback active",
                            trailingBadge = if (nativeLoaded) "JNI" else "FALLBACK",
                            onClick = { showRustDialog = true },
                            testTag = "about_rust_core_row"
                        )
                    }
                }
            }

            // Help & Diagnostics group card
            item(key = "help_label") {
                Text(
                    text = "HELP & DIAGNOSTICS",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = cs.onSurfaceVariant,
                    modifier = Modifier.padding(start = 12.dp, top = 4.dp)
                )
            }
            item(key = "help_card") {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    color = cs.surfaceContainerLow,
                    border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.4f))
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        AboutGroupRow(
                            icon = Icons.Rounded.Update,
                            title = "Updates",
                            subtitle = "Check GitHub releases & fast delta patches",
                            onClick = onOpenAutoUpdate,
                            testTag = "about_updates_row"
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(start = 60.dp, end = 20.dp),
                            color = cs.outlineVariant.copy(alpha = 0.35f)
                        )
                        AboutGroupRow(
                            icon = Icons.Rounded.WavingHand,
                            title = "Show the welcome again",
                            subtitle = "Choose your look and start fresh, as on first launch",
                            onClick = { Welcome.showAgain() },
                            testTag = "about_welcome_again_row"
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(start = 60.dp, end = 20.dp),
                            color = cs.outlineVariant.copy(alpha = 0.35f)
                        )
                        AboutGroupRow(
                            icon = Icons.Rounded.BugReport,
                            title = "Export diagnostics",
                            subtitle = "Share last_crash.txt and runtime info",
                            onClick = shareDiagnostics,
                            testTag = "about_export_diagnostics_row"
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(start = 60.dp, end = 20.dp),
                            color = cs.outlineVariant.copy(alpha = 0.35f)
                        )
                        AboutGroupRow(
                            icon = Icons.Rounded.History,
                            title = "View last crash log",
                            subtitle = "Inspect filesDir/last_crash.txt inside the app",
                            onClick = {
                                crashLogText = OneCraftApplication.readLastCrashLog(context)
                                showCrashLogDialog = true
                            },
                            testTag = "about_crash_log_row"
                        )
                    }
                }
            }

            item(key = "footer") {
                Text(
                    text = "OneCraft $versionBadge · Zero accounts · Zero telemetry · GNU GPL v3",
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                )
            }
        }

        TopEdgeFrost(modifier = Modifier.align(Alignment.TopCenter))
    }

    if (showLicensesDialog) {
        AlertDialog(
            onDismissRequest = { showLicensesDialog = false },
            containerColor = cs.surfaceContainerHigh,
            tonalElevation = 0.dp,
            title = {
                Text(
                    text = "Open source licences",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = cs.onSurface
                )
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(320.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    Text(
                        text = OPEN_SOURCE_LICENSES_TEXT,
                        style = MaterialTheme.typography.bodyMedium,
                        color = cs.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showLicensesDialog = false }) {
                    Text("Close")
                }
            }
        )
    }

    if (showRustDialog) {
        AlertDialog(
            onDismissRequest = { showRustDialog = false },
            containerColor = cs.surfaceContainerHigh,
            tonalElevation = 0.dp,
            title = {
                Text(
                    text = "Rust core status",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = cs.onSurface
                )
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "${OneCraftCoreBridge.coreVersion()} · ${if (nativeLoaded) "JNI Active" else "Pure-Kotlin Fallback"}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = cs.primary
                    )
                    rustModules.forEach { mod ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = mod.name,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium,
                                    color = cs.onSurface
                                )
                                Text(
                                    text = mod.path,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = cs.onSurfaceVariant
                                )
                            }
                            Text(
                                text = mod.runtime,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = cs.primary
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showRustDialog = false }) {
                    Text("Close")
                }
            }
        )
    }

    if (showCrashLogDialog) {
        AlertDialog(
            onDismissRequest = { showCrashLogDialog = false },
            containerColor = cs.surfaceContainerHigh,
            tonalElevation = 0.dp,
            title = {
                Text(
                    text = "Last crash log",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = cs.onSurface
                )
            },
            text = {
                val content = crashLogText
                if (content.isNullOrBlank()) {
                    Text(
                        text = "No crash logs recorded yet in filesDir/last_crash.txt.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = cs.onSurfaceVariant
                    )
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(280.dp)
                            .verticalScroll(rememberScrollState())
                    ) {
                        Text(
                            text = content,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp
                            ),
                            color = cs.onSurfaceVariant
                        )
                    }
                }
            },
            dismissButton = {
                if (!crashLogText.isNullOrBlank()) {
                    TextButton(
                        onClick = {
                            OneCraftApplication.clearLastCrashLog(context)
                            crashLogText = null
                        }
                    ) {
                        Text("Clear")
                    }
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (!crashLogText.isNullOrBlank()) {
                        TextButton(onClick = { clipboard.setText(AnnotatedString(crashLogText.orEmpty())) }) {
                            Text("Copy")
                        }
                    }
                    TextButton(onClick = { showCrashLogDialog = false }) {
                        Text("Close")
                    }
                }
            }
        )
    }
}

@Composable
private fun AboutCircleButton(
    contentDescription: String,
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = Color.Transparent,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
        modifier = Modifier.size(48.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            content()
        }
    }
}

@Composable
private fun AboutGroupRow(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    trailingBadge: String? = null,
    onClick: () -> Unit,
    testTag: String? = null
) {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = cs.onSurfaceVariant,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.width(18.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = cs.onSurface
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant
                )
            }
        }
        if (trailingBadge != null) {
            Surface(
                shape = CircleShape,
                color = cs.primaryContainer,
                modifier = Modifier.padding(end = 8.dp)
            ) {
                Text(
                    text = trailingBadge,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = cs.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = cs.onSurfaceVariant,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun InstagramGlyph(
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val strokeWidth = size.minDimension * 0.11f
        val inset = strokeWidth / 2f
        val rectSize = Size(size.width - strokeWidth, size.height - strokeWidth)
        val corner = size.minDimension * 0.28f
        drawRoundRect(
            color = tint,
            topLeft = Offset(inset, inset),
            size = rectSize,
            cornerRadius = CornerRadius(corner, corner),
            style = Stroke(width = strokeWidth)
        )
        drawCircle(
            color = tint,
            radius = size.minDimension * 0.22f,
            center = Offset(size.width / 2f, size.height / 2f),
            style = Stroke(width = strokeWidth)
        )
        drawCircle(
            color = tint,
            radius = size.minDimension * 0.065f,
            center = Offset(size.width * 0.74f, size.height * 0.26f)
        )
    }
}
