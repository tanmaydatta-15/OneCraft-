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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.Update
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.pm.PackageInfoCompat
import com.tanmaydatta.onecraft.R
import com.tanmaydatta.onecraft.nativecore.OneCraftCoreBridge

private const val DEV_INSTAGRAM_URL = "https://www.instagram.com/tanmay.sudo?dmpr=MXdncXZob2xja2k2dA=="
private const val GITHUB_REPO_URL = "https://github.com/tanmaydatta-15/OneCraft-"

private enum class AboutModalType(val title: String, val body: String) {
    CHANGELOG(
        title = "OneCraft v4.1.0 Changelog",
        body = "• Full 9-Crate Rust Core Workspace Architecture (crates/: onecraft-types, onecraft-pdf, onecraft-office, onecraft-notes, onecraft-media, onecraft-browser, onecraft-storage, onecraft-app-state, onecraft-core) with 47 JNI exports and Kotlin + Jetpack Compose UI shell\n" +
            "• Offline Video Converter Studio: Rust planner (`onecraft-media::converter`) + Media3 Transformer hardware fast-path & bundled FFmpeg (MP4, MKV, WebM • H.264, HEVC, AV1, VP9 • lossless remux, trim, FPS cap, rotation & live size savings estimate)\n" +
            "• Smooth Vertical-Scroll PdfCraft Studio: Continuous vertical scrolling by default with Rust sliding prefetch window (`onecraft-pdf`), right-edge progress thumb, jump-to-page, E-Ink mode, Two-Page Spread, offline PKCS12 signing, ML Kit OCR & Stirling PDF tools\n" +
            "• Full Offline Document Craft Hub (WordCraft DOCX, GridCraft XLSX/CSV, DeckCraft PPTX, ScanCraft, NoteCraft), Dark OLED Media Player, Chrome-style browser & yt-dlp / NewPipeExtractor Downloader\n" +
            "• 100% offline/local-first, zero accounts, zero telemetry, GPL-3.0 open-source"
    ),
    STACK(
        title = "OneCraft Rust Core + Kotlin UI Stack",
        body = "• 9-Crate Rust Workspace (crates/onecraft-* -> libonecraft_core.so) powering Video Converter planning, PDF parser/writer/vertical scroll/operations/security/diff/QR, WordCraft/GridCraft/DeckCraft XML & formulas, NoteCraft math/summarizer, Media container parsers/biquad DSP/6-script lyrics/codecs, Browser adblock/HLS sniffer/downloader, Storage vault/RFC 3284 VCDIFF patcher/App Lock & App State router\n" +
            "• Kotlin + Jetpack Compose Material 3 UI layer bridged via 47 JNI exports (OneCraftCoreBridge) with bit-identical pure-Kotlin fallback\n" +
            "• AndroidX Media3 ExoPlayer + Transformer + NextLib FFmpeg + MediaSessionService\n" +
            "• NewPipeExtractor + yt-dlp-android universal extractor + bundled FFmpeg\n" +
            "• PDFBox-Android + Bundled ML Kit Document Scanner & Offline OCR"
    ),
    DONATE(
        title = "Support OneCraft",
        body = "OneCraft is 100% ad-free, account-free, and built with passion by Tanmay Datta for offline media playback, downloading, and local creative editing."
    ),
    FEEDBACK(
        title = "Provide Feedback",
        body = "Have a bug report or feature idea? Reach out on GitHub (tanmaydatta-15/OneCraft-), Instagram (@tanmay.sudo), or inspect codecs under Settings > Diagnostics."
    ),
    RATE(
        title = "Rate OneCraft",
        body = "Enjoying OneCraft's unified player, downloader, and Craft Studio toolkit? Star the GitHub repository and share it with friends."
    ),
    LICENSES(
        title = "Open Source Licences & Acknowledgements",
        body = "OneCraft is licensed under the GNU General Public License v3.0 (GPL-3.0) and acknowledges these remarkable open-source projects:\n\n" +
            "• OpenTune (justshivv/Opentune, GPL-3.0) — Jetpack Compose Material 3 UI architecture, 7-layout Now Playing player, spring bottom sheets, cover-art color extraction & wavy MiniPlayer\n" +
            "• Outfit Font Family (Google Fonts / Rodrigo Fuenzalida, SIL OFL 1.1) — Geometric sans-serif display & UI typography\n" +
            "• ArtCraft (artcraft-dev, GPL-3.0) — Unified offline-first creative studio & office workbench inspiration\n" +
            "• Artefact (Chethan616/Artefact, GPL-3.0) — Liquid Glass surfaces, spring-physics studio dock & tactile motion architecture\n" +
            "• BitChord (kushagrasinghx/BitChord, GPL-3.0) — 13×9 Dynamic Tone Pad equalizer & lyrics inspiration (including upstream lyrics motion credit to binimum)\n" +
            "• Seal (JunkFood02/Seal, GPL-3.0) & YTDLnis (deniscerri/ytdlnis, GPL-3.0) — Granular format selector, yt-dlp updater dialog & download workflow inspiration\n" +
            "• OuterTune / Metrolist (GPL-3.0) — Audio queue management & multi-source lyrics concepts\n" +
            "• NextPlayer (anilbeesetti/nextplayer, GPL-3.0) & Media3 NextLib — Video player gesture controls & dav1d software decoding diagnostics\n" +
            "• TeamNewPipe / NewPipeExtractor (GPL-3.0) & youtubedl-android / yt-dlp (GPL-3.0 / Unlicense)\n" +
            "• FFmpegKit full-gpl (GPL-3.0: libsvtav1, libaom-av1, libdav1d, libopus, libmp3lame, libx264, libx265, Matroska)\n" +
            "• AndroidX Media3, Biometric, Room, DataStore, WorkManager, Jetpack Compose, OkHttp & Coil (Apache 2.0)"
    )
}

@Composable
fun AboutScreen(
    onOpenAutoUpdate: () -> Unit = {},
    onOpenWhatsNew: () -> Unit = {},
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    var activeModal by remember { mutableStateOf<AboutModalType?>(null) }
    var showCrashLogDialog by remember { mutableStateOf(false) }
    var crashLogText by remember { mutableStateOf<String?>(null) }
    val versionBadgeText = remember {
        "v${com.tanmaydatta.onecraft.BuildConfig.VERSION_NAME} (${com.tanmaydatta.onecraft.BuildConfig.VERSION_CODE})"
    }

    val openInstagram: () -> Unit = {
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(DEV_INSTAGRAM_URL)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    val openGitHubRepo: () -> Unit = {
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(GITHUB_REPO_URL)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    Surface(
        modifier = modifier
            .fillMaxSize()
            .testTag("about_screen"),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // Unified BitChord Sub-Screen Header (38dp `<` button + 32sp ExtraBold title)
            com.tanmaydatta.onecraft.ui.component.OneCraftSubScreenHeader(
                title = "About",
                onBack = onBack,
                backTestTag = "about_back_btn"
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                // Card 1: OneCraft Logo, Name, Version Pill & Action Buttons
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(
                            1.dp,
                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.size(88.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        painter = painterResource(id = R.drawable.ic_onecraft_logo),
                                        contentDescription = "OneCraft Logo",
                                        tint = MaterialTheme.colorScheme.background,
                                        modifier = Modifier.size(72.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            Text(
                                text = "OneCraft",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )

                            Spacer(modifier = Modifier.height(10.dp))

                            Surface(
                                shape = CircleShape,
                                color = Color.Transparent,
                                border = BorderStroke(
                                    1.dp,
                                    MaterialTheme.colorScheme.outlineVariant
                                )
                            ) {
                                Text(
                                    text = versionBadgeText,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 5.dp)
                                )
                            }

                            Spacer(modifier = Modifier.height(22.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                OutlinedButton(
                                    onClick = onOpenWhatsNew,
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(
                                        1.dp,
                                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
                                    ),
                                    contentPadding = PaddingValues(vertical = 12.dp, horizontal = 12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.MusicNote,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Release Notes",
                                        color = MaterialTheme.colorScheme.onSurface,
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }

                                OutlinedButton(
                                    onClick = openInstagram,
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(
                                        1.dp,
                                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
                                    ),
                                    contentPadding = PaddingValues(vertical = 12.dp, horizontal = 12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("about_instagram_btn")
                                ) {
                                    InstagramGlyph(
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Instagram",
                                        color = MaterialTheme.colorScheme.onSurface,
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                            }
                        }
                    }
                }

                // Card 1B: Rust Native Core + Kotlin Compose UI Runtime Telemetry
                item(key = "about_rust_core_card") {
                    val nativeLoaded = OneCraftCoreBridge.isNativeLoaded
                    val modules = remember { OneCraftCoreBridge.coreModules() }
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("about_rust_core_card"),
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(
                            1.dp,
                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Memory,
                                        contentDescription = "Rust Native Core",
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier
                                            .padding(8.dp)
                                            .size(20.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Rust Core + Kotlin UI",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = OneCraftCoreBridge.coreVersion(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Surface(
                                    shape = CircleShape,
                                    color = if (nativeLoaded) {
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                                    } else {
                                        MaterialTheme.colorScheme.secondaryContainer
                                    }
                                ) {
                                    Text(
                                        text = if (nativeLoaded) "JNI ACTIVE" else "FALLBACK",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (nativeLoaded) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSecondaryContainer
                                        },
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            modules.forEach { mod ->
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
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = mod.path,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        text = mod.runtime,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }

                // Card 2: Developed and designed by Tanmay Datta with Overlapping Circular Portrait
                item {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 42.dp),
                            shape = RoundedCornerShape(24.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(
                                1.dp,
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                            )
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 56.dp, bottom = 24.dp, start = 20.dp, end = 20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "DEVELOPED AND DESIGNED BY",
                                    style = MaterialTheme.typography.labelMedium,
                                    letterSpacing = 1.4.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Tanmay Datta",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(18.dp))

                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = Color.Transparent,
                                        border = BorderStroke(
                                            1.dp,
                                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
                                        ),
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(CircleShape)
                                            .clickable(onClick = openInstagram)
                                            .testTag("about_dev_instagram_icon")
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            InstagramGlyph(
                                                tint = MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                    AboutCircularActionButton(
                                        icon = Icons.Rounded.Language,
                                        contentDescription = "Core Stack",
                                        onClick = { activeModal = AboutModalType.STACK }
                                    )
                                    AboutCircularActionButton(
                                        icon = Icons.Rounded.Code,
                                        contentDescription = "Open Source Licenses",
                                        onClick = { activeModal = AboutModalType.LICENSES }
                                    )
                                    AboutCircularActionButton(
                                        icon = Icons.Rounded.Email,
                                        contentDescription = "Provide Feedback",
                                        onClick = { activeModal = AboutModalType.FEEDBACK }
                                    )
                                }
                            }
                        }

                        // Overlapping Circular Developer Portrait
                        Box(
                            modifier = Modifier
                                .size(86.dp)
                                .align(Alignment.TopCenter)
                                .clip(CircleShape)
                                .border(4.dp, MaterialTheme.colorScheme.background, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_dev_tanmay_datta),
                                contentDescription = "Tanmay Datta",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape)
                            )
                        }
                    }
                }

                // Card 3: SUPPORT Card
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(
                            1.dp,
                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 16.dp)
                        ) {
                            Text(
                                text = "SUPPORT",
                                style = MaterialTheme.typography.labelMedium,
                                letterSpacing = 1.4.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                            )

                            AboutSupportRow(
                                icon = Icons.Rounded.Update,
                                title = "Auto update",
                                onClick = onOpenAutoUpdate,
                                testTag = "about_auto_update_row"
                            )
                            AboutSupportRow(
                                icon = Icons.Rounded.Code,
                                title = "GitHub repository",
                                onClick = openGitHubRepo,
                                testTag = "about_github_repo_row"
                            )
                            AboutSupportRow(
                                icon = Icons.Rounded.History,
                                title = "What's New / Changelog",
                                onClick = onOpenWhatsNew,
                                testTag = "about_whats_new_row"
                            )
                            AboutSupportRow(
                                icon = Icons.Rounded.FavoriteBorder,
                                title = "Donate",
                                onClick = { activeModal = AboutModalType.DONATE }
                            )
                            AboutSupportRow(
                                icon = Icons.Rounded.Info,
                                title = "Provide feedback",
                                onClick = { activeModal = AboutModalType.FEEDBACK }
                            )
                            AboutSupportRow(
                                icon = Icons.Rounded.StarOutline,
                                title = "Rate OneCraft",
                                onClick = { activeModal = AboutModalType.RATE }
                            )
                            AboutSupportRow(
                                icon = Icons.Rounded.Description,
                                title = "Open source licences",
                                onClick = { activeModal = AboutModalType.LICENSES }
                            )
                            AboutSupportRow(
                                icon = Icons.Rounded.Memory,
                                title = "Last Crash Log",
                                onClick = {
                                    crashLogText = com.tanmaydatta.onecraft.OneCraftApplication.readLastCrashLog(context)
                                    showCrashLogDialog = true
                                },
                                testTag = "about_crash_log_row"
                            )
                        }
                    }
                }

                item {
                    Text(
                        text = "Unified",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp, bottom = 28.dp)
                    )
                }
            }
        }
    }

    activeModal?.let { modal ->
        AlertDialog(
            onDismissRequest = { activeModal = null },
            title = {
                Text(
                    text = modal.title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = modal.body,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                TextButton(onClick = { activeModal = null }) {
                    Text("Close")
                }
            }
        )
    }

    if (showCrashLogDialog) {
        val clipboardManager = androidx.compose.ui.platform.LocalClipboardManager.current
        AlertDialog(
            onDismissRequest = { showCrashLogDialog = false },
            title = {
                Text(
                    text = "Last Crash Log",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                val logContent = crashLogText
                if (logContent.isNullOrBlank()) {
                    Text(
                        text = "No crash logs recorded yet. Any unexpected app crash will be captured here for diagnostics.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(280.dp)
                            .verticalScroll(rememberScrollState())
                    ) {
                        Text(
                            text = logContent,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                                fontSize = 11.sp
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            },
            dismissButton = {
                if (!crashLogText.isNullOrBlank()) {
                    TextButton(
                        onClick = {
                            com.tanmaydatta.onecraft.OneCraftApplication.clearLastCrashLog(context)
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
                        TextButton(
                            onClick = {
                                clipboardManager.setText(androidx.compose.ui.text.AnnotatedString(crashLogText.orEmpty()))
                            }
                        ) {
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

@Composable
private fun AboutCircularActionButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit
) {
    Surface(
        shape = CircleShape,
        color = Color.Transparent,
        border = BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
        ),
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun AboutSupportRow(
    icon: ImageVector,
    title: String,
    onClick: () -> Unit,
    testTag: String? = null
) {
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
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.width(18.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp)
        )
    }
}
