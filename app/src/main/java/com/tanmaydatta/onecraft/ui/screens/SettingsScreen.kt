/*
 * OneCraft — Unified Android Media Suite
 * Copyright (C) 2025-2026 Tanmay Datta
 * Multi-page grouped Settings architecture adapted from BitChord (kushagrasinghx/BitChord, GPL-3.0).
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.tanmaydatta.onecraft.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Animation
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.BlurOff
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.BookmarkAdded
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.Cookie
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.DeveloperBoard
import androidx.compose.material.icons.rounded.DonutLarge
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.DriveFileRenameOutline
import androidx.compose.material.icons.rounded.Explicit
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.FilterAlt
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.HeadsetOff
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.LinearScale
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhotoSizeSelectLarge
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.PlayCircleOutline
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.ScreenLockPortrait
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.SystemUpdateAlt
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Update
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.VideoFile
import androidx.compose.material.icons.rounded.VideoSettings
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.VolumeDown
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.FolderOff
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tanmaydatta.onecraft.data.local.AudioFormatPref
import com.tanmaydatta.onecraft.data.local.AudioQualityPref
import com.tanmaydatta.onecraft.data.local.CacheLimitPref
import com.tanmaydatta.onecraft.data.local.ChartRegionPref
import com.tanmaydatta.onecraft.data.local.CrossfadePref
import com.tanmaydatta.onecraft.data.local.DownloadModePref
import com.tanmaydatta.onecraft.data.local.FilenameTemplatePref
import com.tanmaydatta.onecraft.data.local.LyricsPriorityPref
import com.tanmaydatta.onecraft.data.local.OneCraftSettings
import com.tanmaydatta.onecraft.data.local.PhotoPrefixPref
import com.tanmaydatta.onecraft.data.local.UserAgentPref
import com.tanmaydatta.onecraft.data.local.VideoCodecPreference
import com.tanmaydatta.onecraft.data.local.VideoContainerPref
import com.tanmaydatta.onecraft.data.local.VideoResolutionPref
import com.tanmaydatta.onecraft.data.model.DownloadFormatPreset
import com.tanmaydatta.onecraft.data.model.Mp3BitrateOption
import com.tanmaydatta.onecraft.converter.PhotoTargetFormat
import com.tanmaydatta.onecraft.converter.VideoCodecOption
import com.tanmaydatta.onecraft.converter.VideoCompressionPreset
import com.tanmaydatta.onecraft.data.model.VideoContainerOption
import com.tanmaydatta.onecraft.ui.OneCraftViewModel
import com.tanmaydatta.onecraft.ui.components.OneCraftSegmentedPill
import com.tanmaydatta.onecraft.ui.components.OneCraftSubScreenHeader
import com.tanmaydatta.onecraft.ui.components.OneCraftSwitch
import com.tanmaydatta.onecraft.ui.components.OneCraftThickSlider
import com.tanmaydatta.onecraft.ui.components.formatBytes
import com.tanmaydatta.onecraft.ui.theme.TabularMonoTextStyle
import kotlin.math.roundToInt

private enum class SettingsPickerKind {
    LYRICS_PRIORITY,
    AUDIO_QUALITY,
    DEFAULT_SPEED,
    CHART_REGION,
    CONCURRENT_DOWNLOADS,
    DOWNLOAD_USER_AGENT,
    DOWNLOAD_MODE,
    DOWNLOAD_PRESET,
    DOWNLOAD_VIDEO_CONTAINER,
    DOWNLOAD_VIDEO_CODEC,
    DOWNLOAD_VIDEO_RESOLUTION,
    DOWNLOAD_AUDIO_FORMAT,
    MP3_BITRATE,
    FILENAME_TEMPLATE,
    CONCURRENT_FRAGMENTS,
    RATE_LIMIT_KBPS,
    STUDIO_VIDEO_PRESET,
    STUDIO_VIDEO_CODEC,
    STUDIO_VIDEO_CONTAINER,
    STUDIO_VIDEO_BITRATE,
    STUDIO_PHOTO_FORMAT,
    STUDIO_PHOTO_QUALITY,
    STUDIO_PHOTO_SCALE,
    STUDIO_PHOTO_PREFIX,
    CACHE_LIMIT
}

private enum class SettingsSubPage(val title: String) {
    MAIN("Settings"),
    DOWNLOADS("Downloads"),
    PLAYBACK("Playback"),
    APPEARANCE("Appearance"),
    LIQUID_GLASS_MOTION("Liquid Glass & Motion"),
    PERFORMANCE("Performance"),
    STUDIO("Video & Photo Studio"),
    LOCAL_MUSIC("Local Music"),
    STORAGE("Storage"),
    PRIVACY("Privacy & Security"),
    BACKUP("Backup and Restore"),
    DIAGNOSTICS("Diagnostics & Updates")
}

private data class SettingsSearchEntry(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val targetPage: SettingsSubPage,
    val keywords: String
)

@Composable
fun SettingsScreen(
    settings: OneCraftSettings,
    trackCount: Int,
    playlistCount: Int,
    conversionCount: Int,
    viewModel: OneCraftViewModel,
    onBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val libraryFolders by viewModel.rawLibraryFolders.collectAsStateWithLifecycle()
    var activePage by rememberSaveable { mutableStateOf(SettingsSubPage.MAIN) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var showResetDialog by remember { mutableStateOf(false) }
    var showExcludedFoldersDialog by remember { mutableStateOf(false) }
    var showSetupPinDialog by remember { mutableStateOf(false) }
    var activePicker by remember { mutableStateOf<SettingsPickerKind?>(null) }

    LaunchedEffect(activePage) {
        if (activePage == SettingsSubPage.STORAGE) {
            viewModel.refreshCacheSizes()
        }
    }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            viewModel.exportBackupJsonToUri(uri)
        }
    }
    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importBackupJsonFromUri(uri)
        }
    }

    BackHandler {
        when (activePage) {
            SettingsSubPage.LIQUID_GLASS_MOTION -> activePage = SettingsSubPage.APPEARANCE
            SettingsSubPage.MAIN -> onBack()
            else -> activePage = SettingsSubPage.MAIN
        }
    }

    val searchIndex = remember {
        listOf(
            SettingsSearchEntry("Theme & AMOLED Dark", "System, Light, Dark, Pure Black AMOLED", Icons.Rounded.Palette, SettingsSubPage.APPEARANCE, "theme dark light amoled color appearance"),
            SettingsSearchEntry("Reduce animation", "Minimize UI transitions and motion", Icons.Rounded.Animation, SettingsSubPage.APPEARANCE, "animation motion reduce speed"),
            SettingsSearchEntry("Reduce dynamic blur", "Opaque surfaces & lower GPU overhead", Icons.Rounded.BlurOff, SettingsSubPage.APPEARANCE, "blur dynamic gpu render"),
            SettingsSearchEntry("Liquid Glass & Motion", "AMOLED Off, Frosted, Crystal, Clear & Spring physics", Icons.Rounded.WaterDrop, SettingsSubPage.LIQUID_GLASS_MOTION, "liquid glass blur translucent crystal frosted clear spring bouncy jelly calm haptics"),
            SettingsSearchEntry("Full-screen cover art", "Edge-to-edge album cover in Now Playing", Icons.Rounded.OpenInFull, SettingsSubPage.APPEARANCE, "cover art full screen bleed"),
            SettingsSearchEntry("Blur unfocused lyrics", "Softly blur inactive synced lyric lines", Icons.Rounded.Lyrics, SettingsSubPage.APPEARANCE, "lyrics blur word synced"),
            SettingsSearchEntry("Show total duration", "Show total length instead of remaining time", Icons.Rounded.Timer, SettingsSubPage.APPEARANCE, "duration remaining time"),
            SettingsSearchEntry("High performance mode", "Full animations, blur & higher refresh rate", Icons.Rounded.Speed, SettingsSubPage.PERFORMANCE, "performance fps refresh rate gpu"),
            SettingsSearchEntry("Output precision", "16-bit PCM or 32-bit float AudioTrack", Icons.Rounded.HighQuality, SettingsSubPage.PLAYBACK, "pcm float 32-bit 16-bit audio output"),
            SettingsSearchEntry("Loudness normalization", "Balance volume across tracks", Icons.Rounded.VolumeUp, SettingsSubPage.PLAYBACK, "loudness normalize volume gain"),
            SettingsSearchEntry("Crossfade", "Smooth overlap between tracks", Icons.Rounded.Tune, SettingsSubPage.PLAYBACK, "crossfade gapless transition"),
            SettingsSearchEntry("Skip silence", "Skip silent gaps automatically", Icons.Rounded.FastForward, SettingsSubPage.PLAYBACK, "skip silence exoplayer"),
            SettingsSearchEntry("Fade out before pausing", "Gentle ramp down when pausing", Icons.Rounded.VolumeDown, SettingsSubPage.PLAYBACK, "fade out pause"),
            SettingsSearchEntry("Equalizer", "Dynamic tone matrix, 7-band EQ & balance", Icons.Rounded.GraphicEq, SettingsSubPage.PLAYBACK, "equalizer eq bass surround tone"),
            SettingsSearchEntry("Download over Wi-Fi only", "Block metered cellular downloads", Icons.Rounded.Wifi, SettingsSubPage.DOWNLOADS, "wifi blocking cellular network download"),
            SettingsSearchEntry("Update yt-dlp & Pro Engine", "Stable / Nightly channel, auto-update, incognito & archive", Icons.Rounded.Download, SettingsSubPage.DOWNLOADS, "yt-dlp seal nightly stable format mp4 mkv mp3 flac opus cookies archive incognito"),
            SettingsSearchEntry("Video Compressor", "AV1, HEVC, resolution, bitrate & hardware encoder", Icons.Rounded.Videocam, SettingsSubPage.STUDIO, "video compress av1 hevc bitrate"),
            SettingsSearchEntry("Photo Studio", "AVIF, JXL, WebP, EXIF stripping & quality", Icons.Rounded.Image, SettingsSubPage.STUDIO, "photo image avif jxl webp exif"),
            SettingsSearchEntry("Filter non-music audio", "Hide short voice notes, scripts & <100 KB clips", Icons.Rounded.FilterAlt, SettingsSubPage.LOCAL_MUSIC, "local music filter voice recordings scan scripts js ts"),
            SettingsSearchEntry("Folder include / exclude filter", "Hide specific folders from your library", Icons.Rounded.FolderOff, SettingsSubPage.LOCAL_MUSIC, "folder exclude include filter hide path"),
            SettingsSearchEntry("App Lock (Biometric & PIN)", "Protect your offline library & studio with fingerprint or PIN", Icons.Rounded.Security, SettingsSubPage.PRIVACY, "privacy security app lock pin biometric fingerprint"),
            SettingsSearchEntry("Export & Import backup", "Save or restore settings & playlists as JSON", Icons.Rounded.Backup, SettingsSubPage.BACKUP, "backup restore export import json"),
            SettingsSearchEntry("Clear artwork cache", "Free cached album covers & artist portraits", Icons.Rounded.Image, SettingsSubPage.STORAGE, "clear artwork cache coil cover images"),
            SettingsSearchEntry("Clear lyrics cache", "Free cached synced & offline lyrics", Icons.Rounded.Lyrics, SettingsSubPage.STORAGE, "clear lyrics cache lrc genius lrclib"),
            SettingsSearchEntry("Clean yt-dlp & Studio temp files", "Remove temporary downloads, updates & shares", Icons.Rounded.CleaningServices, SettingsSubPage.STORAGE, "clean temp yt-dlp studio cache storage"),
            SettingsSearchEntry("Storage & Cache", "Cache limit, history & reset settings", Icons.Rounded.Storage, SettingsSubPage.STORAGE, "storage cache clear reset"),
            SettingsSearchEntry("Codec Diagnostics & Auto-Update", "Hardware codecs, GitHub updates & About", Icons.Rounded.DeveloperBoard, SettingsSubPage.DIAGNOSTICS, "codec diagnostics update github about licences"),
            SettingsSearchEntry("Browser Search Engine & Address Bar", "Google, DuckDuckGo, Bing, Brave • Top or Bottom Omnibox", Icons.Rounded.Public, SettingsSubPage.DOWNLOADS, "search engine google duckduckgo bing brave address bar top bottom browser tabs"),
            SettingsSearchEntry("Document & PDF Reader (E-Ink)", "E-Ink high-contrast mode, scan crop, keep screen on & default apps", Icons.Rounded.TextFields, SettingsSubPage.APPEARANCE, "pdf document reader e-ink eink high contrast default apps scan crop")
        )
    }

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .testTag("settings_screen"),
        color = MaterialTheme.colorScheme.background
    ) {
        AnimatedContent(
            targetState = activePage,
            label = "settings_subpage_nav",
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) { page ->
            when (page) {
                SettingsSubPage.MAIN -> {
                    val trimmed = searchQuery.trim()
                    val filteredResults = remember(trimmed) {
                        if (trimmed.isBlank()) emptyList()
                        else searchIndex.filter { entry ->
                            entry.title.contains(trimmed, ignoreCase = true) ||
                                entry.subtitle.contains(trimmed, ignoreCase = true) ||
                                entry.keywords.contains(trimmed, ignoreCase = true)
                        }
                    }

                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 96.dp)
                    ) {
                        item(key = "main_header") {
                            OneCraftSubScreenHeader(
                                title = "Settings",
                                onBack = onBack,
                                backTestTag = "settings_back_btn"
                            )
                        }

                        // Exact Page 3 Search Settings Rounded Bar
                        item(key = "main_search_bar") {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 4.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Search,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(19.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Box(
                                        modifier = Modifier.weight(1f),
                                        contentAlignment = Alignment.CenterStart
                                    ) {
                                        if (searchQuery.isEmpty()) {
                                            Text(
                                                text = "Search settings",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        BasicTextField(
                                            value = searchQuery,
                                            onValueChange = { searchQuery = it },
                                            singleLine = true,
                                            textStyle = MaterialTheme.typography.bodyMedium.copy(
                                                color = MaterialTheme.colorScheme.onSurface
                                            ),
                                            cursorBrush = SolidColor(MaterialTheme.colorScheme.onSurface),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("settings_search_input")
                                        )
                                    }
                                    if (searchQuery.isNotEmpty()) {
                                        IconButton(
                                            onClick = { searchQuery = "" },
                                            modifier = Modifier.size(24.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Close,
                                                contentDescription = "Clear search",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                        }

                        if (trimmed.isNotBlank()) {
                            item(key = "search_results_group") {
                                if (filteredResults.isEmpty()) {
                                    SettingsCaptionText("No settings match \"$trimmed\".")
                                } else {
                                    SettingsCardGroup {
                                        filteredResults.forEachIndexed { idx, entry ->
                                            SettingsClickRow(
                                                index = idx,
                                                total = filteredResults.size,
                                                icon = entry.icon,
                                                title = entry.title,
                                                subtitle = entry.subtitle,
                                                onClick = {
                                                    searchQuery = ""
                                                    activePage = entry.targetPage
                                                },
                                                testTag = "settings_search_result_$idx"
                                            )
                                        }
                                    }
                                }
                            }
                        } else {
                            // Chrome Material You Basics Card (Search engine, Address bar Top/Bottom, Default apps, E-Ink PDF)
                            item(key = "main_group_chrome_basics") {
                                var showSearchEngineDialog by remember { mutableStateOf(false) }
                                val ctx = androidx.compose.ui.platform.LocalContext.current
                                Text(
                                    text = "Basics • Browser & Reader",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)
                                )
                                SettingsCardGroup {
                                    SettingsClickRow(
                                        index = 0,
                                        total = 5,
                                        icon = Icons.Rounded.Public,
                                        title = "Search engine",
                                        subtitle = settings.browserSearchEngine,
                                        onClick = { showSearchEngineDialog = true },
                                        testTag = "settings_search_engine_row"
                                    )
                                    SettingsSwitchRow(
                                        index = 1,
                                        total = 5,
                                        icon = Icons.Rounded.Tune,
                                        title = "Bottom address bar",
                                        subtitle = if (settings.browserAddressBarBottom) "Omnibox docked at bottom" else "Omnibox at top (default)",
                                        checked = settings.browserAddressBarBottom,
                                        onCheckedChange = viewModel::setBrowserAddressBarBottom,
                                        testTag = "settings_address_bar_toggle"
                                    )
                                    SettingsSwitchRow(
                                        index = 2,
                                        total = 5,
                                        icon = Icons.Rounded.FileDownload,
                                        title = "Ask where to save files",
                                        subtitle = "Prompt folder before saving browser downloads",
                                        checked = settings.askWhereToSaveDownloads,
                                        onCheckedChange = viewModel::setAskWhereToSaveDownloads,
                                        testTag = "settings_ask_save_toggle"
                                    )
                                    SettingsSwitchRow(
                                        index = 3,
                                        total = 5,
                                        icon = Icons.Rounded.Contrast,
                                        title = "PDF E-Ink high-contrast mode",
                                        subtitle = "Crisp grayscale monochrome rendering for PDF Studio",
                                        checked = settings.pdfEInkMode,
                                        onCheckedChange = viewModel::setPdfEInkMode,
                                        testTag = "settings_pdf_eink_toggle"
                                    )
                                    SettingsClickRow(
                                        index = 4,
                                        total = 5,
                                        icon = Icons.Rounded.Verified,
                                        title = "Default apps (Browser, PDF, Office, Media)",
                                        subtitle = "Open Android Default Apps settings for OneCraft",
                                        onClick = {
                                            runCatching {
                                                val intent = android.content.Intent(android.provider.Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS)
                                                ctx.startActivity(intent)
                                            }.onFailure {
                                                viewModel.showStatus("Open Android Settings → Apps → Default apps → OneCraft")
                                            }
                                        },
                                        testTag = "settings_default_apps_row"
                                    )
                                }
                                if (showSearchEngineDialog) {
                                    AlertDialog(
                                        onDismissRequest = { showSearchEngineDialog = false },
                                        title = { Text("Browser Search Engine") },
                                        text = {
                                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                listOf("Google", "DuckDuckGo", "Bing", "Brave").forEach { engine ->
                                                    Row(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .clip(RoundedCornerShape(10.dp))
                                                            .clickable {
                                                                viewModel.setBrowserSearchEngine(engine)
                                                                showSearchEngineDialog = false
                                                            }
                                                            .padding(horizontal = 12.dp, vertical = 12.dp),
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Text(
                                                            text = engine,
                                                            fontWeight = if (settings.browserSearchEngine == engine) FontWeight.Bold else FontWeight.Normal,
                                                            color = if (settings.browserSearchEngine == engine) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                                            modifier = Modifier.weight(1f)
                                                        )
                                                        if (settings.browserSearchEngine == engine) {
                                                            Text("✓", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                                                        }
                                                    }
                                                }
                                            }
                                        },
                                        confirmButton = {
                                            TextButton(onClick = { showSearchEngineDialog = false }) { Text("Close") }
                                        }
                                    )
                                }
                            }

                            item(key = "main_spacer_0") { Spacer(modifier = Modifier.height(14.dp)) }

                            // Primary Grouped Categories Card
                            item(key = "main_group_core") {
                                Text(
                                    text = "Downloads, Playback & Appearance",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)
                                )
                                SettingsCardGroup {
                                    SettingsClickRow(
                                        index = 0,
                                        total = 4,
                                        icon = Icons.Rounded.Download,
                                        title = "Downloads",
                                        subtitle = "yt-dlp formats, Wi-Fi guard & metadata",
                                        onClick = { activePage = SettingsSubPage.DOWNLOADS },
                                        testTag = "settings_cat_seal"
                                    )
                                    SettingsClickRow(
                                        index = 1,
                                        total = 4,
                                        icon = Icons.Rounded.PlayCircleOutline,
                                        title = "Playback",
                                        subtitle = "Output precision, crossfade, equalizer & queue",
                                        onClick = { activePage = SettingsSubPage.PLAYBACK },
                                        testTag = "settings_cat_playback"
                                    )
                                    SettingsClickRow(
                                        index = 2,
                                        total = 4,
                                        icon = Icons.Rounded.Palette,
                                        title = "Appearance",
                                        subtitle = "${settings.themeMode.label} theme, blur, Liquid Glass & lyrics",
                                        onClick = { activePage = SettingsSubPage.APPEARANCE },
                                        testTag = "settings_cat_appearance"
                                    )
                                    SettingsClickRow(
                                        index = 3,
                                        total = 4,
                                        icon = Icons.Rounded.Speed,
                                        title = "Performance",
                                        subtitle = if (settings.highPerformanceMode) "High performance mode active" else "Balanced power & animations",
                                        onClick = { activePage = SettingsSubPage.PERFORMANCE },
                                        testTag = "settings_cat_performance"
                                    )
                                }
                            }

                            item(key = "main_spacer_1") { Spacer(modifier = Modifier.height(14.dp)) }

                            // Local Media, Studio & Storage Card
                            item(key = "main_group_media") {
                                SettingsCardGroup {
                                    SettingsClickRow(
                                        index = 0,
                                        total = 3,
                                        icon = Icons.Rounded.Videocam,
                                        title = "Video & Photo Studio",
                                        subtitle = "${settings.defaultVideoCodec.label} • ${settings.defaultPhotoFormat.label} defaults",
                                        onClick = { activePage = SettingsSubPage.STUDIO },
                                        testTag = "settings_cat_video"
                                    )
                                    SettingsClickRow(
                                        index = 1,
                                        total = 3,
                                        icon = Icons.Rounded.Folder,
                                        title = "Local Music",
                                        subtitle = "$trackCount tracks • MediaStore scan & filter",
                                        onClick = { activePage = SettingsSubPage.LOCAL_MUSIC },
                                        testTag = "settings_cat_local"
                                    )
                                    SettingsClickRow(
                                        index = 2,
                                        total = 3,
                                        icon = Icons.Rounded.Storage,
                                        title = "Storage",
                                        subtitle = "Cache ${settings.cacheLimit.label} • $conversionCount conversions",
                                        onClick = { activePage = SettingsSubPage.STORAGE },
                                        testTag = "settings_cat_storage"
                                    )
                                }
                            }

                            item(key = "main_spacer_2") { Spacer(modifier = Modifier.height(14.dp)) }

                            // Privacy, Backup, Diagnostics & Auto-Update Card
                            item(key = "main_group_system") {
                                SettingsCardGroup {
                                    SettingsClickRow(
                                        index = 0,
                                        total = 3,
                                        icon = Icons.Rounded.Security,
                                        title = "Privacy & Security",
                                        subtitle = if (settings.appLockEnabled) {
                                            "App Lock enabled (${if (settings.appLockUseBiometric) "Biometric + PIN" else "PIN"})"
                                        } else {
                                            "Biometric & PIN App Lock • 100% offline"
                                        },
                                        onClick = { activePage = SettingsSubPage.PRIVACY },
                                        testTag = "settings_cat_privacy"
                                    )
                                    SettingsClickRow(
                                        index = 1,
                                        total = 3,
                                        icon = Icons.Rounded.Backup,
                                        title = "Backup and Restore",
                                        subtitle = "$playlistCount playlists • Local JSON export & import",
                                        onClick = { activePage = SettingsSubPage.BACKUP },
                                        testTag = "settings_cat_backup"
                                    )
                                    SettingsClickRow(
                                        index = 2,
                                        total = 3,
                                        icon = Icons.Rounded.DeveloperBoard,
                                        title = "Diagnostics & Auto-Update",
                                        subtitle = "Hardware codecs, GitHub updates & licences",
                                        onClick = { activePage = SettingsSubPage.DIAGNOSTICS },
                                        testTag = "settings_cat_diagnostics"
                                    )
                                }
                            }

                            // Exact Page 3 Footer Attribution
                            item(key = "main_footer") {
                                Spacer(modifier = Modifier.height(26.dp))
                                Text(
                                    text = "OneCraft v${com.tanmaydatta.onecraft.BuildConfig.VERSION_NAME} • Tanmay Datta • Licences",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(CircleShape)
                                        .clickable { viewModel.openAbout(true) }
                                        .padding(vertical = 10.dp, horizontal = 16.dp)
                                        .testTag("settings_footer_about")
                                )
                            }
                        }
                    }
                }

                // PAGE 11: APPEARANCE
                SettingsSubPage.APPEARANCE -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 40.dp)
                    ) {
                        item {
                            OneCraftSubScreenHeader(
                                title = "Appearance",
                                onBack = { activePage = SettingsSubPage.MAIN },
                                backTestTag = "appearance_back_btn"
                            )
                        }
                        item { SettingsSectionHeader("Theme") }
                        item {
                            SettingsCardGroup {
                                ThemeModeCardRow(
                                    index = 0,
                                    total = 3,
                                    selectedMode = settings.themeMode,
                                    onSelectMode = viewModel::setThemeMode
                                )
                                SettingsSwitchRow(
                                    index = 1,
                                    total = 3,
                                    icon = Icons.Rounded.Contrast,
                                    title = "Pure Black AMOLED",
                                    subtitle = "True #000000 canvas in dark mode",
                                    checked = settings.pureBlackAmoled,
                                    onCheckedChange = viewModel::setPureBlackAmoled,
                                    testTag = "setting_amoled"
                                )
                                SettingsSwitchRow(
                                    index = 2,
                                    total = 3,
                                    icon = Icons.Rounded.Palette,
                                    title = "Dynamic Color",
                                    subtitle = "Tint subtle accents from system palette",
                                    checked = settings.dynamicColor,
                                    onCheckedChange = viewModel::setDynamicColor,
                                    testTag = "setting_dynamic_color"
                                )
                            }
                        }
                        item { SettingsSectionHeader("Visual Effects") }
                        item {
                            SettingsCardGroup {
                                SettingsSwitchRow(
                                    index = 0,
                                    total = 4,
                                    icon = Icons.Rounded.Animation,
                                    title = "Reduce animation",
                                    subtitle = "Minimize spring transitions and layout motion",
                                    checked = settings.reduceAnimation,
                                    onCheckedChange = viewModel::setReduceAnimation,
                                    testTag = "setting_reduce_animation"
                                )
                                SettingsSwitchRow(
                                    index = 1,
                                    total = 4,
                                    icon = Icons.Rounded.BlurOff,
                                    title = "Reduce dynamic blur",
                                    subtitle = "Use solid surfaces and skip RenderEffect blur",
                                    checked = settings.reduceDynamicBlur,
                                    onCheckedChange = viewModel::setReduceDynamicBlur,
                                    testTag = "setting_reduce_blur"
                                )
                                SettingsSwitchRow(
                                    index = 2,
                                    total = 4,
                                    icon = Icons.Rounded.BlurOn,
                                    title = "Disable blend effects",
                                    subtitle = "Use neutral dark backdrop in Now Playing",
                                    checked = settings.disableBlendEffects,
                                    onCheckedChange = viewModel::setDisableBlendEffects,
                                    testTag = "setting_disable_blend"
                                )
                                SettingsClickRow(
                                    index = 3,
                                    total = 4,
                                    icon = Icons.Rounded.WaterDrop,
                                    title = "Liquid Glass & Motion",
                                    subtitle = "${settings.glassMode.label} • ${settings.springMotion.label} spring",
                                    onClick = { activePage = SettingsSubPage.LIQUID_GLASS_MOTION },
                                    testTag = "setting_liquid_glass_motion"
                                )
                            }
                        }
                        item { SettingsSectionHeader("Player & Lyrics") }
                        item {
                            SettingsCardGroup {
                                SettingsSwitchRow(
                                    index = 0,
                                    total = 8,
                                    icon = Icons.Rounded.OpenInFull,
                                    title = "Full-screen cover art",
                                    subtitle = "Edge-to-edge album artwork in Now Playing",
                                    checked = settings.fullBleedPlayer,
                                    onCheckedChange = viewModel::setFullBleedPlayer,
                                    testTag = "setting_full_bleed"
                                )
                                SettingsSwitchRow(
                                    index = 1,
                                    total = 8,
                                    icon = Icons.Rounded.Timer,
                                    title = "Show total duration",
                                    subtitle = "Display total track length instead of remaining time",
                                    checked = settings.showTotalDuration,
                                    onCheckedChange = viewModel::setShowTotalDuration,
                                    testTag = "setting_show_total_duration"
                                )
                                SettingsSwitchRow(
                                    index = 2,
                                    total = 8,
                                    icon = Icons.Rounded.Lyrics,
                                    title = "Blur unfocused lyrics",
                                    subtitle = "Softly blur non-active lines in synced lyrics",
                                    checked = settings.blurUnfocusedLyrics,
                                    onCheckedChange = viewModel::setBlurUnfocusedLyrics,
                                    testTag = "setting_blur_lyrics"
                                )
                                SettingsSwitchRow(
                                    index = 3,
                                    total = 8,
                                    icon = Icons.Rounded.AutoAwesome,
                                    title = "Word-by-word lyrics",
                                    subtitle = "Highlight each word smoothly as the track plays",
                                    checked = settings.wordByWordLyrics,
                                    onCheckedChange = viewModel::setWordByWordLyrics,
                                    testTag = "setting_word_lyrics"
                                )
                                SettingsSwitchRow(
                                    index = 4,
                                    total = 8,
                                    icon = Icons.Rounded.LinearScale,
                                    title = "Mini-player progress bar",
                                    subtitle = "Show slim progress line at bottom of mini-player",
                                    checked = settings.showMiniProgressBar,
                                    onCheckedChange = viewModel::setShowMiniProgressBar,
                                    testTag = "setting_mini_progress"
                                )
                                SettingsSwitchRow(
                                    index = 5,
                                    total = 8,
                                    icon = Icons.Rounded.Verified,
                                    title = "Show format quality badge",
                                    subtitle = "Display FLAC / WAV / M4A quality indicator",
                                    checked = settings.showQualityBadge,
                                    onCheckedChange = viewModel::setShowQualityBadge,
                                    testTag = "setting_quality_badge"
                                )
                                SettingsSwitchRow(
                                    index = 6,
                                    total = 8,
                                    icon = Icons.Rounded.BlurOn,
                                    title = "Blurred artwork backdrop",
                                    subtitle = "Ambient cover blur behind Now Playing",
                                    checked = settings.playerBlurBackground,
                                    onCheckedChange = viewModel::setPlayerBlurBackground,
                                    testTag = "setting_player_blur"
                                )
                                SettingsClickRow(
                                    index = 7,
                                    total = 8,
                                    icon = Icons.Rounded.MusicNote,
                                    title = "Lyrics provider priority",
                                    subtitle = settings.lyricsPriority.label,
                                    onClick = { activePicker = SettingsPickerKind.LYRICS_PRIORITY },
                                    testTag = "setting_lyrics_priority"
                                )
                            }
                        }
                    }
                }

                SettingsSubPage.LIQUID_GLASS_MOTION -> {
                    LiquidGlassSettingsScreen(
                        settings = settings,
                        onSelectGlassMode = viewModel::setGlassMode,
                        onSelectSpringMotion = viewModel::setSpringMotion,
                        onToggleAdaptiveLuminance = viewModel::setAdaptiveGlassLuminance,
                        onToggleGlassHaptics = viewModel::setGlassHapticsEnabled,
                        onBack = { activePage = SettingsSubPage.APPEARANCE }
                    )
                }

                // PAGE 9: PERFORMANCE
                SettingsSubPage.PERFORMANCE -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 40.dp)
                    ) {
                        item {
                            OneCraftSubScreenHeader(
                                title = "Performance",
                                onBack = { activePage = SettingsSubPage.MAIN },
                                backTestTag = "performance_back_btn"
                            )
                        }
                        item { SettingsSectionHeader("Rendering") }
                        item {
                            SettingsCardGroup {
                                SettingsSwitchRow(
                                    index = 0,
                                    total = 2,
                                    icon = Icons.Rounded.Speed,
                                    title = "High performance mode",
                                    subtitle = "Uses full animations and blur, and requests a higher display refresh rate",
                                    checked = settings.highPerformanceMode,
                                    onCheckedChange = viewModel::setHighPerformanceMode,
                                    testTag = "setting_high_performance"
                                )
                                SettingsSwitchRow(
                                    index = 1,
                                    total = 2,
                                    icon = Icons.Rounded.Memory,
                                    title = "Hardware MediaCodec priority",
                                    subtitle = "Prefer hardware H.264 / HEVC / AV1 decoders and encoders",
                                    checked = settings.hardwareEncoderPriority,
                                    onCheckedChange = viewModel::setHardwareEncoderPriority,
                                    testTag = "setting_video_hw_encoder"
                                )
                            }
                        }
                        item {
                            SettingsCaptionText(
                                "Disabling High performance mode turns off real-time blur layers and lowers animation overhead to extend battery life."
                            )
                        }
                    }
                }

                // PAGES 16 & 19: PLAYBACK
                SettingsSubPage.PLAYBACK -> {
                    val crossfadeSteps = CrossfadePref.entries
                    val currentCrossfadeIdx = crossfadeSteps.indexOf(settings.crossfade).coerceAtLeast(0)
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 40.dp)
                    ) {
                        item {
                            OneCraftSubScreenHeader(
                                title = "Playback",
                                onBack = { activePage = SettingsSubPage.MAIN },
                                backTestTag = "playback_back_btn"
                            )
                        }
                        item { SettingsSectionHeader("Audio Output") }
                        item {
                            SettingsCardGroup {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 14.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Output precision",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "AudioTrack • 48.0 kHz",
                                            style = TabularMonoTextStyle.copy(fontSize = 11.sp),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(10.dp))
                                    OneCraftSegmentedPill(
                                        options = listOf("16-bit PCM", "32-bit float"),
                                        selectedIndex = if (settings.outputPrecision32Bit) 1 else 0,
                                        onSelect = { idx -> viewModel.setOutputPrecision32Bit(idx == 1) },
                                        testTagPrefix = "output_precision"
                                    )
                                }
                                SettingsRowDivider(insetStart = false)
                                SettingsSwitchRow(
                                    index = 0,
                                    total = 4,
                                    icon = Icons.Rounded.VolumeUp,
                                    title = "Loudness normalization",
                                    subtitle = "Keep perceived volume consistent across tracks",
                                    checked = settings.normalizeVolume,
                                    onCheckedChange = viewModel::setNormalizeVolume,
                                    testTag = "setting_normalize_volume"
                                )
                                // Crossfade Thick Pill Slider (Page 19)
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 13.dp)
                                        .testTag("setting_crossfade")
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Tune,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.size(21.dp)
                                        )
                                        Spacer(modifier = Modifier.width(15.dp))
                                        Text(
                                            text = "Crossfade",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            text = settings.crossfade.label,
                                            style = TabularMonoTextStyle.copy(fontSize = 13.sp),
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(10.dp))
                                    OneCraftThickSlider(
                                        value = currentCrossfadeIdx.toFloat(),
                                        onValueChange = { raw ->
                                            val snapped = raw.roundToInt().coerceIn(0, crossfadeSteps.lastIndex)
                                            viewModel.setCrossfade(crossfadeSteps[snapped])
                                        },
                                        valueRange = 0f..crossfadeSteps.lastIndex.toFloat(),
                                        modifier = Modifier.testTag("setting_crossfade_slider")
                                    )
                                }
                                SettingsRowDivider()
                                SettingsSwitchRow(
                                    index = 2,
                                    total = 4,
                                    icon = Icons.Rounded.FastForward,
                                    title = "Skip silence",
                                    subtitle = "Trim silent pauses inside Media3 ExoPlayer",
                                    checked = settings.skipSilence,
                                    onCheckedChange = viewModel::setSkipSilence,
                                    testTag = "setting_skip_silence"
                                )
                                SettingsSwitchRow(
                                    index = 3,
                                    total = 4,
                                    icon = Icons.Rounded.VolumeDown,
                                    title = "Fade out before pausing",
                                    subtitle = "Smooth volume ramp when pausing playback",
                                    checked = settings.fadeOutBeforePausing,
                                    onCheckedChange = viewModel::setFadeOutBeforePausing,
                                    testTag = "setting_fade_out_pause"
                                )
                            }
                        }
                        item { SettingsSectionHeader("Sound Shaping") }
                        item {
                            SettingsCardGroup {
                                SettingsClickRow(
                                    index = 0,
                                    total = 1,
                                    icon = Icons.Rounded.GraphicEq,
                                    title = "Equalizer",
                                    subtitle = if (settings.eqEnabled) {
                                        "On • ${settings.eqPreset.label} • Tone, bands and balance"
                                    } else {
                                        "Tone, bands and balance"
                                    },
                                    onClick = { viewModel.openEqualizer(true) },
                                    testTag = "setting_equalizer"
                                )
                            }
                        }
                        item { SettingsSectionHeader("Queue & Controls") }
                        item {
                            SettingsCardGroup {
                                SettingsClickRow(
                                    index = 0,
                                    total = 9,
                                    icon = Icons.Rounded.HighQuality,
                                    title = "Audio playback quality",
                                    subtitle = settings.audioQuality.label,
                                    onClick = { activePicker = SettingsPickerKind.AUDIO_QUALITY },
                                    testTag = "setting_audio_quality"
                                )
                                SettingsClickRow(
                                    index = 1,
                                    total = 9,
                                    icon = Icons.Rounded.Speed,
                                    title = "Default playback speed",
                                    subtitle = "${settings.defaultSpeed}x",
                                    onClick = { activePicker = SettingsPickerKind.DEFAULT_SPEED },
                                    testTag = "setting_playback_speed"
                                )
                                SettingsSwitchRow(
                                    index = 2,
                                    total = 9,
                                    icon = Icons.Rounded.GraphicEq,
                                    title = "Gapless continuous flow",
                                    subtitle = "Seamless transitions across queued tracks",
                                    checked = settings.gaplessFlow,
                                    onCheckedChange = viewModel::setGaplessFlow,
                                    testTag = "setting_gapless_flow"
                                )
                                SettingsSwitchRow(
                                    index = 3,
                                    total = 9,
                                    icon = Icons.Rounded.HeadsetOff,
                                    title = "Pause on headset disconnect",
                                    subtitle = "Stop immediately when headphones unplug",
                                    checked = settings.pauseOnHeadsetDisconnect,
                                    onCheckedChange = viewModel::setPauseOnHeadsetDisconnect,
                                    testTag = "setting_headset_pause"
                                )
                                SettingsSwitchRow(
                                    index = 4,
                                    total = 9,
                                    icon = Icons.Rounded.ScreenLockPortrait,
                                    title = "Keep screen on",
                                    subtitle = "Prevent sleep during active playback",
                                    checked = settings.keepScreenOn,
                                    onCheckedChange = viewModel::setKeepScreenOn,
                                    testTag = "setting_keep_screen_on"
                                )
                                SettingsSwitchRow(
                                    index = 5,
                                    total = 9,
                                    icon = Icons.Rounded.PictureInPictureAlt,
                                    title = "Auto Picture-in-Picture",
                                    subtitle = "Enter floating PiP when leaving video playback",
                                    checked = settings.autoPipForVideo,
                                    onCheckedChange = viewModel::setAutoPipForVideo,
                                    testTag = "setting_auto_pip"
                                )
                                SettingsSwitchRow(
                                    index = 6,
                                    total = 9,
                                    icon = Icons.Rounded.QueueMusic,
                                    title = "Persistent queue",
                                    subtitle = "Restore queue order between launches",
                                    checked = settings.persistentQueue,
                                    onCheckedChange = viewModel::setPersistentQueue,
                                    testTag = "setting_persistent_queue"
                                )
                                SettingsClickRow(
                                    index = 7,
                                    total = 9,
                                    icon = Icons.Rounded.Public,
                                    title = "Charts region",
                                    subtitle = settings.chartRegion.label,
                                    onClick = { activePicker = SettingsPickerKind.CHART_REGION },
                                    testTag = "setting_chart_region"
                                )
                                SettingsSwitchRow(
                                    index = 8,
                                    total = 9,
                                    icon = Icons.Rounded.Explicit,
                                    title = "Filter explicit tracks",
                                    subtitle = "Skip tracks tagged explicit in auto queues",
                                    checked = settings.excludeExplicit,
                                    onCheckedChange = viewModel::setExcludeExplicit,
                                    testTag = "setting_exclude_explicit"
                                )
                            }
                        }
                    }
                }

                // PAGE 21: DOWNLOADS (with BLOCKING badge)
                SettingsSubPage.DOWNLOADS -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 40.dp)
                    ) {
                        item {
                            OneCraftSubScreenHeader(
                                title = "Downloads",
                                onBack = { activePage = SettingsSubPage.MAIN },
                                backTestTag = "downloads_settings_back_btn"
                            )
                        }
                        item { SettingsSectionHeader("Network") }
                        item {
                            SettingsCardGroup {
                                SettingsBadgeSwitchRow(
                                    index = 0,
                                    total = 4,
                                    icon = Icons.Rounded.Wifi,
                                    title = "Download over Wi-Fi only",
                                    badgeText = "BLOCKING",
                                    subtitle = "Pause and prevent metered cellular downloads",
                                    checked = settings.wifiOnlyDownloads,
                                    onCheckedChange = viewModel::setWifiOnlyDownloads,
                                    testTag = "setting_wifi_only"
                                )
                                SettingsClickRow(
                                    index = 1,
                                    total = 4,
                                    icon = Icons.Rounded.Layers,
                                    title = "Concurrent downloads",
                                    subtitle = "${settings.concurrentDownloads} parallel jobs",
                                    onClick = { activePicker = SettingsPickerKind.CONCURRENT_DOWNLOADS },
                                    testTag = "setting_dl_concurrent"
                                )
                                SettingsSwitchRow(
                                    index = 2,
                                    total = 4,
                                    icon = Icons.Rounded.Cookie,
                                    title = "Use session cookies",
                                    subtitle = "Send cookies for private or member URLs",
                                    checked = settings.useCookiesAuth,
                                    onCheckedChange = viewModel::setUseCookiesAuth,
                                    testTag = "setting_dl_cookies"
                                )
                                SettingsClickRow(
                                    index = 3,
                                    total = 4,
                                    icon = Icons.Rounded.Public,
                                    title = "Network User-Agent",
                                    subtitle = settings.downloadUserAgent.label,
                                    onClick = { activePicker = SettingsPickerKind.DOWNLOAD_USER_AGENT },
                                    testTag = "setting_dl_ua"
                                )
                            }
                        }
                        item { SettingsSectionHeader("Formats & Quality") }
                        item {
                            SettingsCardGroup {
                                SettingsClickRow(
                                    index = 0,
                                    total = 7,
                                    icon = Icons.Rounded.Download,
                                    title = "Default download mode",
                                    subtitle = settings.downloadMode.label,
                                    onClick = { activePicker = SettingsPickerKind.DOWNLOAD_MODE },
                                    testTag = "setting_dl_mode"
                                )
                                SettingsClickRow(
                                    index = 1,
                                    total = 7,
                                    icon = Icons.Rounded.Tune,
                                    title = "Default format preset",
                                    subtitle = settings.defaultDownloadPreset.label,
                                    onClick = { activePicker = SettingsPickerKind.DOWNLOAD_PRESET },
                                    testTag = "setting_download_preset"
                                )
                                SettingsClickRow(
                                    index = 2,
                                    total = 7,
                                    icon = Icons.Rounded.VideoFile,
                                    title = "Preferred video container",
                                    subtitle = settings.downloadVideoContainer.label,
                                    onClick = { activePicker = SettingsPickerKind.DOWNLOAD_VIDEO_CONTAINER },
                                    testTag = "setting_dl_container"
                                )
                                SettingsClickRow(
                                    index = 3,
                                    total = 7,
                                    icon = Icons.Rounded.Memory,
                                    title = "Preferred video codec",
                                    subtitle = settings.preferredDownloadCodec.label,
                                    onClick = { activePicker = SettingsPickerKind.DOWNLOAD_VIDEO_CODEC },
                                    testTag = "setting_download_codec"
                                )
                                SettingsClickRow(
                                    index = 4,
                                    total = 7,
                                    icon = Icons.Rounded.VideoSettings,
                                    title = "Max video resolution",
                                    subtitle = settings.downloadVideoResolution.label,
                                    onClick = { activePicker = SettingsPickerKind.DOWNLOAD_VIDEO_RESOLUTION },
                                    testTag = "setting_dl_resolution"
                                )
                                SettingsClickRow(
                                    index = 5,
                                    total = 7,
                                    icon = Icons.Rounded.AudioFile,
                                    title = "Preferred audio format",
                                    subtitle = settings.downloadAudioFormat.label,
                                    onClick = { activePicker = SettingsPickerKind.DOWNLOAD_AUDIO_FORMAT },
                                    testTag = "setting_dl_audio_format"
                                )
                                SettingsClickRow(
                                    index = 6,
                                    total = 7,
                                    icon = Icons.Rounded.HighQuality,
                                    title = "MP3 encoding bitrate",
                                    subtitle = settings.mp3Bitrate.label,
                                    onClick = { activePicker = SettingsPickerKind.MP3_BITRATE },
                                    testTag = "setting_mp3_bitrate"
                                )
                            }
                        }
                        item { SettingsSectionHeader("Metadata & Engine") }
                        item {
                            SettingsCardGroup {
                                SettingsSwitchRow(
                                    index = 0,
                                    total = 7,
                                    icon = Icons.Rounded.AutoAwesome,
                                    title = "Embed metadata & cover art",
                                    subtitle = "Write tags and artwork into output files",
                                    checked = settings.embedDownloadMetadata,
                                    onCheckedChange = viewModel::setEmbedDownloadMetadata,
                                    testTag = "setting_embed_metadata"
                                )
                                SettingsSwitchRow(
                                    index = 1,
                                    total = 7,
                                    icon = Icons.Rounded.Subtitles,
                                    title = "Embed subtitles",
                                    subtitle = "Include SRT / VTT captions when available",
                                    checked = settings.embedSubtitles,
                                    onCheckedChange = viewModel::setEmbedSubtitles,
                                    testTag = "setting_dl_subtitles"
                                )
                                SettingsSwitchRow(
                                    index = 2,
                                    total = 7,
                                    icon = Icons.Rounded.CreateNewFolder,
                                    title = "Organize audio / video subfolders",
                                    subtitle = "Save into Movies/OneCraft or Music/OneCraft",
                                    checked = settings.splitSubfolders,
                                    onCheckedChange = viewModel::setSplitSubfolders,
                                    testTag = "setting_dl_subfolders"
                                )
                                SettingsSwitchRow(
                                    index = 3,
                                    total = 7,
                                    icon = Icons.Rounded.TextFields,
                                    title = "Restrict filenames (ASCII-safe)",
                                    subtitle = "Sanitize special characters cleanly",
                                    checked = settings.restrictFilenames,
                                    onCheckedChange = viewModel::setRestrictFilenames,
                                    testTag = "setting_dl_restrict_names"
                                )
                                SettingsClickRow(
                                    index = 4,
                                    total = 7,
                                    icon = Icons.Rounded.DriveFileRenameOutline,
                                    title = "Output filename template",
                                    subtitle = settings.filenameTemplate.label,
                                    onClick = { activePicker = SettingsPickerKind.FILENAME_TEMPLATE },
                                    testTag = "setting_dl_template"
                                )
                                SettingsSwitchRow(
                                    index = 5,
                                    total = 7,
                                    icon = Icons.Rounded.BookmarkAdded,
                                    title = "Auto-import downloads to Library",
                                    subtitle = "Register finished downloads automatically",
                                    checked = settings.autoImportDownloads,
                                    onCheckedChange = viewModel::setAutoImportDownloads,
                                    testTag = "setting_dl_auto_import"
                                )
                                SettingsClickRow(
                                    index = 6,
                                    total = 7,
                                    icon = Icons.Rounded.SystemUpdateAlt,
                                    title = "Update yt-dlp (${settings.ytDlpChannel.label})",
                                    subtitle = if (uiState.isUpdatingYtDlp) {
                                        "Updating yt-dlp extractor..."
                                    } else {
                                        "${uiState.ytDlpVersionLabel} • Auto: ${settings.ytDlpAutoUpdateInterval.label}"
                                    },
                                    onClick = { viewModel.openYtDlpUpdateDialog(true) },
                                    testTag = "setting_ytdlp_update"
                                )
                            }
                        }
                        item { SettingsSectionHeader("Seal Pro Download Engine") }
                        item {
                            SettingsCardGroup {
                                SettingsSwitchRow(
                                    index = 0,
                                    total = 5,
                                    icon = Icons.Rounded.Security,
                                    title = "Incognito download mode",
                                    subtitle = "Skip recording completed downloads in history",
                                    checked = settings.downloadIncognitoMode,
                                    onCheckedChange = viewModel::setDownloadIncognitoMode,
                                    testTag = "setting_dl_incognito"
                                )
                                SettingsSwitchRow(
                                    index = 1,
                                    total = 5,
                                    icon = Icons.Rounded.BookmarkAdded,
                                    title = "Download archive guard",
                                    subtitle = "Avoid re-downloading previously saved URLs",
                                    checked = settings.downloadArchiveEnabled,
                                    onCheckedChange = viewModel::setDownloadArchiveEnabled,
                                    testTag = "setting_dl_archive"
                                )
                                SettingsClickRow(
                                    index = 2,
                                    total = 5,
                                    icon = Icons.Rounded.Layers,
                                    title = "Concurrent fragments",
                                    subtitle = "${settings.downloadConcurrentFragments}x parallel DASH/HLS fragments",
                                    onClick = { activePicker = SettingsPickerKind.CONCURRENT_FRAGMENTS },
                                    testTag = "setting_dl_fragments"
                                )
                                SettingsClickRow(
                                    index = 3,
                                    total = 5,
                                    icon = Icons.Rounded.Speed,
                                    title = "Bandwidth rate limit",
                                    subtitle = if (settings.downloadRateLimitKbps <= 0) "Unlimited" else "${settings.downloadRateLimitKbps} KB/s",
                                    onClick = { activePicker = SettingsPickerKind.RATE_LIMIT_KBPS },
                                    testTag = "setting_dl_rate_limit"
                                )
                                SettingsSwitchRow(
                                    index = 4,
                                    total = 5,
                                    icon = Icons.Rounded.Public,
                                    title = "Force IPv4 connections",
                                    subtitle = "Bypass slow IPv6 CDN routes during extraction",
                                    checked = settings.downloadForceIpv4,
                                    onCheckedChange = viewModel::setDownloadForceIpv4,
                                    testTag = "setting_dl_force_ipv4"
                                )
                            }
                        }
                    }
                }

                // VIDEO & PHOTO STUDIO (Single clean Video Compressor + Photo Compressor)
                SettingsSubPage.STUDIO -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 40.dp)
                    ) {
                        item {
                            OneCraftSubScreenHeader(
                                title = "Video & Photo Studio",
                                onBack = { activePage = SettingsSubPage.MAIN },
                                backTestTag = "studio_settings_back_btn"
                            )
                        }
                        item { SettingsSectionHeader("Video Compressor") }
                        item {
                            SettingsCardGroup {
                                SettingsClickRow(
                                    index = 0,
                                    total = 6,
                                    icon = Icons.Rounded.VideoSettings,
                                    title = "Default video resolution",
                                    subtitle = settings.defaultVideoPreset.label,
                                    onClick = { activePicker = SettingsPickerKind.STUDIO_VIDEO_PRESET },
                                    testTag = "setting_video_preset"
                                )
                                SettingsClickRow(
                                    index = 1,
                                    total = 6,
                                    icon = Icons.Rounded.Videocam,
                                    title = "Default video codec",
                                    subtitle = settings.defaultVideoCodec.label,
                                    onClick = { activePicker = SettingsPickerKind.STUDIO_VIDEO_CODEC },
                                    testTag = "setting_video_codec"
                                )
                                SettingsClickRow(
                                    index = 2,
                                    total = 6,
                                    icon = Icons.Rounded.VideoFile,
                                    title = "Default output container",
                                    subtitle = settings.defaultVideoContainer.label,
                                    onClick = { activePicker = SettingsPickerKind.STUDIO_VIDEO_CONTAINER },
                                    testTag = "setting_video_container"
                                )
                                SettingsClickRow(
                                    index = 3,
                                    total = 6,
                                    icon = Icons.Rounded.Speed,
                                    title = "Default target bitrate",
                                    subtitle = "${settings.defaultVideoBitrateMbps} Mbps",
                                    onClick = { activePicker = SettingsPickerKind.STUDIO_VIDEO_BITRATE },
                                    testTag = "setting_video_bitrate"
                                )
                                SettingsSwitchRow(
                                    index = 4,
                                    total = 6,
                                    icon = Icons.Rounded.VolumeOff,
                                    title = "Strip audio track by default",
                                    subtitle = "Mute output via Media3 Transformer",
                                    checked = settings.stripVideoAudioByDefault,
                                    onCheckedChange = viewModel::setStripVideoAudioByDefault,
                                    testTag = "setting_video_strip_audio"
                                )
                                SettingsSwitchRow(
                                    index = 5,
                                    total = 6,
                                    icon = Icons.Rounded.Save,
                                    title = "Keep original video",
                                    subtitle = "Preserve source alongside Movies/OneCraft export",
                                    checked = settings.keepOriginalVideo,
                                    onCheckedChange = viewModel::setKeepOriginalVideo,
                                    testTag = "setting_video_keep_orig"
                                )
                            }
                        }
                        item { SettingsSectionHeader("Photo Studio") }
                        item {
                            SettingsCardGroup {
                                SettingsClickRow(
                                    index = 0,
                                    total = 6,
                                    icon = Icons.Rounded.Image,
                                    title = "Default photo output format",
                                    subtitle = settings.defaultPhotoFormat.label,
                                    onClick = { activePicker = SettingsPickerKind.STUDIO_PHOTO_FORMAT },
                                    testTag = "setting_photo_format"
                                )
                                SettingsClickRow(
                                    index = 1,
                                    total = 6,
                                    icon = Icons.Rounded.HighQuality,
                                    title = "Default compression quality",
                                    subtitle = "${settings.defaultPhotoQuality}%",
                                    onClick = { activePicker = SettingsPickerKind.STUDIO_PHOTO_QUALITY },
                                    testTag = "setting_photo_quality"
                                )
                                SettingsClickRow(
                                    index = 2,
                                    total = 6,
                                    icon = Icons.Rounded.PhotoSizeSelectLarge,
                                    title = "Default resolution scale",
                                    subtitle = "${settings.defaultPhotoScalePercent}%",
                                    onClick = { activePicker = SettingsPickerKind.STUDIO_PHOTO_SCALE },
                                    testTag = "setting_photo_scale"
                                )
                                SettingsSwitchRow(
                                    index = 3,
                                    total = 6,
                                    icon = Icons.Rounded.Security,
                                    title = "Strip GPS & camera EXIF",
                                    subtitle = "Remove location and device tags from exports",
                                    checked = settings.stripPhotoExif,
                                    onCheckedChange = viewModel::setStripPhotoExif,
                                    testTag = "setting_photo_strip_exif"
                                )
                                SettingsClickRow(
                                    index = 4,
                                    total = 6,
                                    icon = Icons.Rounded.DriveFileRenameOutline,
                                    title = "Batch filename prefix",
                                    subtitle = settings.photoOutputPrefix.label,
                                    onClick = { activePicker = SettingsPickerKind.STUDIO_PHOTO_PREFIX },
                                    testTag = "setting_photo_prefix"
                                )
                                SettingsSwitchRow(
                                    index = 5,
                                    total = 6,
                                    icon = Icons.Rounded.Save,
                                    title = "Keep original photos",
                                    subtitle = "Save compressed copies into Pictures/OneCraft",
                                    checked = settings.keepOriginalPhoto,
                                    onCheckedChange = viewModel::setKeepOriginalPhoto,
                                    testTag = "setting_photo_keep_orig"
                                )
                            }
                        }
                        item { SettingsSectionHeader("Quick-Action Studio Dock") }
                        item {
                            SettingsCardGroup {
                                SettingsClickRow(
                                    index = 0,
                                    total = 1,
                                    icon = Icons.Rounded.Tune,
                                    title = "Customize Studio Quick Dock",
                                    subtitle = "${settings.pinnedStudioTools.size} pinned tools on Home & Explore + button",
                                    onClick = { viewModel.openDockCustomizer(true) },
                                    testTag = "setting_customize_studio_dock"
                                )
                            }
                        }
                    }
                }

                // PAGE 8: LOCAL MUSIC
                SettingsSubPage.LOCAL_MUSIC -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 40.dp)
                    ) {
                        item {
                            OneCraftSubScreenHeader(
                                title = "Local Music",
                                onBack = { activePage = SettingsSubPage.MAIN },
                                backTestTag = "local_music_back_btn"
                            )
                        }
                        item { SettingsSectionHeader("Indexing & Filters") }
                        item {
                            SettingsCardGroup {
                                SettingsSwitchRow(
                                    index = 0,
                                    total = 5,
                                    icon = Icons.Rounded.FilterAlt,
                                    title = "Filter non-music audio",
                                    subtitle = "Exclude scripts (.js/.ts/.json), <100 KB clips & <2s sounds",
                                    checked = settings.filterNonMusicAudio,
                                    onCheckedChange = viewModel::setFilterNonMusicAudio,
                                    testTag = "setting_filter_non_music"
                                )
                                SettingsClickRow(
                                    index = 1,
                                    total = 5,
                                    icon = Icons.Rounded.FolderOff,
                                    title = "Folder whitelist / blacklist",
                                    subtitle = when {
                                        settings.excludedFolders.isEmpty() ->
                                            "All ${libraryFolders.size} discovered folders included"
                                        settings.folderWhitelistMode ->
                                            "Whitelist: only ${settings.excludedFolders.size} of ${libraryFolders.size} folders"
                                        else ->
                                            "Blacklist: ${settings.excludedFolders.size} excluded of ${libraryFolders.size} folders"
                                    },
                                    onClick = { showExcludedFoldersDialog = true },
                                    testTag = "setting_excluded_folders"
                                )
                                SettingsSwitchRow(
                                    index = 2,
                                    total = 5,
                                    icon = Icons.Rounded.Refresh,
                                    title = "Auto-scan MediaStore on launch",
                                    subtitle = "Discover local device audio and video automatically",
                                    checked = settings.autoScanOnLaunch,
                                    onCheckedChange = viewModel::setAutoScanOnLaunch,
                                    testTag = "setting_auto_scan"
                                )
                                SettingsSwitchRow(
                                    index = 3,
                                    total = 5,
                                    icon = Icons.Rounded.Image,
                                    title = "Auto-download artist images",
                                    subtitle = "Cache circular artist portraits offline",
                                    checked = settings.autoDownloadArtistImages,
                                    onCheckedChange = viewModel::setAutoDownloadArtistImages,
                                    testTag = "setting_auto_download_artist_images"
                                )
                                SettingsClickRow(
                                    index = 4,
                                    total = 5,
                                    icon = Icons.Rounded.Folder,
                                    title = "Rescan device MediaStore now",
                                    subtitle = "$trackCount indexed tracks & videos",
                                    onClick = viewModel::rescanMediaStore,
                                    testTag = "setting_rescan_media"
                                )
                            }
                        }
                    }
                }

                // STORAGE
                SettingsSubPage.STORAGE -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 40.dp)
                    ) {
                        item {
                            OneCraftSubScreenHeader(
                                title = "Storage",
                                onBack = { activePage = SettingsSubPage.MAIN },
                                backTestTag = "storage_settings_back_btn"
                            )
                        }
                        item { SettingsSectionHeader("Visual Storage Dashboard") }
                        item {
                            SettingsCardGroup {
                                SettingsClickRow(
                                    index = 0,
                                    total = 1,
                                    icon = Icons.Rounded.DonutLarge,
                                    title = "Open Storage Analytics Dashboard",
                                    subtitle = "Interactive charts for downloaded media, cached docs & temp files",
                                    onClick = { viewModel.openStorageAnalytics(true) },
                                    testTag = "setting_open_storage_analytics"
                                )
                            }
                        }
                        item { SettingsSectionHeader("Granular Cache Controls") }
                        item {
                            SettingsCardGroup {
                                SettingsClickRow(
                                    index = 0,
                                    total = 3,
                                    icon = Icons.Rounded.Image,
                                    title = "Clear artwork cache",
                                    subtitle = "${formatBytes(uiState.artworkCacheBytes)} • Covers & artist portraits",
                                    onClick = viewModel::clearArtworkCache,
                                    testTag = "setting_clear_artwork_cache"
                                )
                                SettingsClickRow(
                                    index = 1,
                                    total = 3,
                                    icon = Icons.Rounded.Lyrics,
                                    title = "Clear lyrics cache",
                                    subtitle = "${formatBytes(uiState.lyricsCacheBytes)} • Cached synced & plain lyrics",
                                    onClick = viewModel::clearLyricsCache,
                                    testTag = "setting_clear_lyrics_cache"
                                )
                                SettingsClickRow(
                                    index = 2,
                                    total = 3,
                                    icon = Icons.Rounded.CleaningServices,
                                    title = "Clean yt-dlp / Studio temp files",
                                    subtitle = "${formatBytes(uiState.tempFilesBytes)} • Downloads, OTA patches & shares",
                                    onClick = viewModel::clearTempStudioFiles,
                                    testTag = "setting_clear_temp_files"
                                )
                            }
                        }
                        item { SettingsSectionHeader("Cache & Maintenance") }
                        item {
                            SettingsCardGroup {
                                SettingsSwitchRow(
                                    index = 0,
                                    total = 4,
                                    icon = Icons.Rounded.Savings,
                                    title = "Smart storage guard (<10% skip)",
                                    subtitle = "Skip saving compressed outputs with minimal savings",
                                    checked = settings.skipSmallCompressionSavings,
                                    onCheckedChange = viewModel::setSkipSmallSavings,
                                    testTag = "setting_skip_small"
                                )
                                SettingsClickRow(
                                    index = 1,
                                    total = 4,
                                    icon = Icons.Rounded.Storage,
                                    title = "Max offline cache size",
                                    subtitle = settings.cacheLimit.label,
                                    onClick = { activePicker = SettingsPickerKind.CACHE_LIMIT },
                                    testTag = "setting_cache_limit"
                                )
                                SettingsClickRow(
                                    index = 2,
                                    total = 4,
                                    icon = Icons.Rounded.DeleteSweep,
                                    title = "Clear conversion history",
                                    subtitle = "$conversionCount completed job records",
                                    onClick = viewModel::clearConversionHistory,
                                    testTag = "setting_clear_history"
                                )
                                SettingsClickRow(
                                    index = 3,
                                    total = 4,
                                    icon = Icons.Rounded.RestartAlt,
                                    title = "Reset all settings",
                                    subtitle = "Restore player, downloader & converter defaults",
                                    onClick = { showResetDialog = true },
                                    isDestructive = true,
                                    testTag = "setting_reset_all"
                                )
                            }
                        }
                    }
                }

                // PRIVACY & SECURITY (Biometric + PIN App Lock)
                SettingsSubPage.PRIVACY -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 40.dp)
                    ) {
                        item {
                            OneCraftSubScreenHeader(
                                title = "Privacy & Security",
                                onBack = { activePage = SettingsSubPage.MAIN },
                                backTestTag = "privacy_back_btn"
                            )
                        }
                        item { SettingsSectionHeader("App Lock") }
                        item {
                            SettingsCardGroup {
                                SettingsSwitchRow(
                                    index = 0,
                                    total = 3,
                                    icon = Icons.Rounded.Security,
                                    title = "Enable App Lock",
                                    subtitle = if (settings.appLockPinHash.isBlank()) {
                                        "Set a 4-digit PIN to protect OneCraft on launch"
                                    } else {
                                        "Require unlock when opening OneCraft"
                                    },
                                    checked = settings.appLockEnabled,
                                    onCheckedChange = { enable ->
                                        if (enable && settings.appLockPinHash.isBlank()) {
                                            showSetupPinDialog = true
                                        } else {
                                            viewModel.setAppLockEnabled(enable)
                                        }
                                    },
                                    testTag = "setting_app_lock_toggle"
                                )
                                SettingsClickRow(
                                    index = 1,
                                    total = 3,
                                    icon = Icons.Rounded.ScreenLockPortrait,
                                    title = if (settings.appLockPinHash.isBlank()) "Set 4-digit PIN" else "Change or remove PIN",
                                    subtitle = if (settings.appLockPinHash.isBlank()) "No PIN configured" else "SHA-256 salted PIN active",
                                    onClick = { showSetupPinDialog = true },
                                    testTag = "setting_app_lock_pin"
                                )
                                SettingsSwitchRow(
                                    index = 2,
                                    total = 3,
                                    icon = Icons.Rounded.Verified,
                                    title = "Use fingerprint / biometrics",
                                    subtitle = "Allow Android BiometricPrompt alongside PIN fallback",
                                    checked = settings.appLockUseBiometric,
                                    onCheckedChange = viewModel::setAppLockUseBiometric,
                                    testTag = "setting_app_lock_biometric"
                                )
                            }
                        }
                        item {
                            SettingsCaptionText(
                                "OneCraft is 100% offline-first and account-free. Your PIN hash is stored strictly on-device in Preferences DataStore and never leaves your phone."
                            )
                        }
                    }
                }

                // BACKUP AND RESTORE
                SettingsSubPage.BACKUP -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 40.dp)
                    ) {
                        item {
                            OneCraftSubScreenHeader(
                                title = "Backup and Restore",
                                onBack = { activePage = SettingsSubPage.MAIN },
                                backTestTag = "backup_back_btn"
                            )
                        }
                        item { SettingsSectionHeader("Local JSON Backup") }
                        item {
                            SettingsCardGroup {
                                SettingsClickRow(
                                    index = 0,
                                    total = 2,
                                    icon = Icons.Rounded.FileUpload,
                                    title = "Export data",
                                    subtitle = "Save playlists, equalizer & preferences as JSON",
                                    onClick = {
                                        exportBackupLauncher.launch("onecraft-backup.json")
                                    },
                                    testTag = "setting_export_data"
                                )
                                SettingsClickRow(
                                    index = 1,
                                    total = 2,
                                    icon = Icons.Rounded.FileDownload,
                                    title = "Import data",
                                    subtitle = "Restore playlists & settings from a JSON backup",
                                    onClick = {
                                        importBackupLauncher.launch(arrayOf("application/json", "*/*"))
                                    },
                                    testTag = "setting_import_data"
                                )
                            }
                        }
                        item {
                            SettingsCaptionText(
                                "Backups are saved locally via Android Storage Access Framework — OneCraft never uploads your personal library or preferences to external servers."
                            )
                        }
                    }
                }

                // DIAGNOSTICS & AUTO-UPDATE
                SettingsSubPage.DIAGNOSTICS -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 40.dp)
                    ) {
                        item {
                            OneCraftSubScreenHeader(
                                title = "Diagnostics & Updates",
                                onBack = { activePage = SettingsSubPage.MAIN },
                                backTestTag = "diagnostics_back_btn"
                            )
                        }
                        item { SettingsSectionHeader("Device & Releases") }
                        item {
                            SettingsCardGroup {
                                SettingsClickRow(
                                    index = 0,
                                    total = 3,
                                    icon = Icons.Rounded.DeveloperBoard,
                                    title = "Hardware Codec Diagnostics",
                                    subtitle = "Inspect AV1, HEVC, VP9, Opus, IAMF & dav1d decoders",
                                    onClick = { viewModel.openDeviceInfo(true) },
                                    testTag = "setting_codec_diagnostics"
                                )
                                SettingsClickRow(
                                    index = 1,
                                    total = 3,
                                    icon = Icons.Rounded.Update,
                                    title = "Auto update",
                                    subtitle = "GitHub Releases • ${settings.updateChannel.label} channel",
                                    onClick = { viewModel.openAutoUpdate(true) },
                                    testTag = "setting_auto_update"
                                )
                                SettingsClickRow(
                                    index = 2,
                                    total = 3,
                                    icon = Icons.Rounded.Info,
                                    title = "About OneCraft & Licences",
                                    subtitle = "Version v${com.tanmaydatta.onecraft.BuildConfig.VERSION_NAME} • Tanmay Datta • GPL-3.0",
                                    onClick = { viewModel.openAbout(true) },
                                    testTag = "setting_about"
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showExcludedFoldersDialog) {
        val allKnownFolders = remember(libraryFolders, settings.excludedFolders) {
            (libraryFolders + settings.excludedFolders).distinct().sorted()
        }
        AlertDialog(
            onDismissRequest = { showExcludedFoldersDialog = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            title = { Text("Folder Filter", fontWeight = FontWeight.Bold) },
            text = {
                if (allKnownFolders.isEmpty()) {
                    Text(
                        text = "No folders discovered yet. Tap Rescan device MediaStore to index your library.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OneCraftSegmentedPill(
                            options = listOf("Exclude (Blacklist)", "Include Only (Whitelist)"),
                            selectedIndex = if (settings.folderWhitelistMode) 1 else 0,
                            onSelect = { idx -> viewModel.setFolderWhitelistMode(idx == 1) },
                            testTagPrefix = "folder_filter_mode"
                        )
                        Text(
                            text = if (settings.folderWhitelistMode) {
                                "Whitelist mode: toggle ON the folders you want OneCraft to scan."
                            } else {
                                "Blacklist mode: toggle folders ON to include them or OFF to hide them."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        allKnownFolders.forEach { folder ->
                            val isSelected = if (settings.folderWhitelistMode) {
                                folder in settings.excludedFolders
                            } else {
                                folder !in settings.excludedFolders
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { viewModel.toggleExcludedFolder(folder) }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = folder.substringAfterLast('/').ifBlank { folder },
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = folder,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                OneCraftSwitch(
                                    checked = isSelected,
                                    onCheckedChange = { viewModel.toggleExcludedFolder(folder) }
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showExcludedFoldersDialog = false
                        viewModel.rescanMediaStore()
                    }
                ) {
                    Text("Done & Rescan", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showExcludedFoldersDialog = false }) {
                    Text("Close")
                }
            }
        )
    }

    if (showSetupPinDialog) {
        SetupAppLockPinDialog(
            hasExistingPin = settings.appLockPinHash.isNotBlank(),
            onSavePin = { pin ->
                showSetupPinDialog = false
                viewModel.setAppLockPinHash(AppLockSecurity.hashPin(pin))
            },
            onClearPin = {
                showSetupPinDialog = false
                viewModel.setAppLockPinHash("")
            },
            onDismiss = { showSetupPinDialog = false }
        )
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            title = { Text("Reset all settings?", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "This restores appearance, playback, downloader, and converter preferences to defaults while keeping all your media files and playlists intact."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showResetDialog = false
                        viewModel.resetAllSettings()
                    }
                ) {
                    Text("Reset", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) {
                    Text("Cancel", color = MaterialTheme.colorScheme.onSurface)
                }
            }
        )
    }

    when (activePicker) {
        SettingsPickerKind.LYRICS_PRIORITY -> OneCraftSingleChoiceSheet(
            title = "Lyrics provider priority",
            subtitle = "Choose which local or online lyrics source is checked first",
            options = LyricsPriorityPref.entries.map { SingleChoiceOption(it, it.label) },
            selectedValue = settings.lyricsPriority,
            onSelect = viewModel::setLyricsPriority,
            onDismiss = { activePicker = null },
            testTagPrefix = "picker_lyrics_priority"
        )
        SettingsPickerKind.AUDIO_QUALITY -> OneCraftSingleChoiceSheet(
            title = "Audio playback quality",
            subtitle = "Select preferred streaming and decoding quality tier",
            options = AudioQualityPref.entries.map { SingleChoiceOption(it, it.label) },
            selectedValue = settings.audioQuality,
            onSelect = viewModel::setAudioQuality,
            onDismiss = { activePicker = null },
            testTagPrefix = "picker_audio_quality"
        )
        SettingsPickerKind.DEFAULT_SPEED -> OneCraftSingleChoiceSheet(
            title = "Default playback speed",
            subtitle = "Applied automatically when starting a track or video",
            options = listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 1.75f, 2.0f).map {
                SingleChoiceOption(it, "${it}x", if (it == 1.0f) "Normal speed" else null)
            },
            selectedValue = settings.defaultSpeed,
            onSelect = viewModel::setDefaultSpeed,
            onDismiss = { activePicker = null },
            testTagPrefix = "picker_default_speed"
        )
        SettingsPickerKind.CHART_REGION -> OneCraftSingleChoiceSheet(
            title = "Charts region",
            subtitle = "Customize trending discovery charts in Explore",
            options = ChartRegionPref.entries.map { SingleChoiceOption(it, it.label) },
            selectedValue = settings.chartRegion,
            onSelect = viewModel::setChartRegion,
            onDismiss = { activePicker = null },
            testTagPrefix = "picker_chart_region"
        )
        SettingsPickerKind.CONCURRENT_DOWNLOADS -> OneCraftSingleChoiceSheet(
            title = "Concurrent downloads",
            subtitle = "Maximum number of parallel download jobs running at once",
            options = listOf(1, 2, 3, 4).map {
                SingleChoiceOption(
                    value = it,
                    label = "$it parallel ${if (it == 1) "job" else "jobs"}",
                    description = when (it) {
                        1 -> "Lowest battery & bandwidth usage"
                        2 -> "Balanced for Wi-Fi and mobile data"
                        3 -> "Fast multi-item queue throughput"
                        else -> "Maximum parallelism for fast Wi-Fi"
                    }
                )
            },
            selectedValue = settings.concurrentDownloads,
            onSelect = viewModel::setConcurrentDownloads,
            onDismiss = { activePicker = null },
            testTagPrefix = "picker_concurrent_dl"
        )
        SettingsPickerKind.DOWNLOAD_USER_AGENT -> OneCraftSingleChoiceSheet(
            title = "Network User-Agent",
            subtitle = "HTTP client identity sent during stream resolution",
            options = UserAgentPref.entries.map { SingleChoiceOption(it, it.label) },
            selectedValue = settings.downloadUserAgent,
            onSelect = viewModel::setDownloadUserAgent,
            onDismiss = { activePicker = null },
            testTagPrefix = "picker_user_agent"
        )
        SettingsPickerKind.DOWNLOAD_MODE -> OneCraftSingleChoiceSheet(
            title = "Default download mode",
            subtitle = "Choose default media type when pasting links",
            options = DownloadModePref.entries.map { SingleChoiceOption(it, it.label) },
            selectedValue = settings.downloadMode,
            onSelect = viewModel::setDownloadMode,
            onDismiss = { activePicker = null },
            testTagPrefix = "picker_dl_mode"
        )
        SettingsPickerKind.DOWNLOAD_PRESET -> OneCraftSingleChoiceSheet(
            title = "Default format preset",
            subtitle = "One-tap preset selected in the download sheet",
            options = DownloadFormatPreset.entries.map { SingleChoiceOption(it, it.label) },
            selectedValue = settings.defaultDownloadPreset,
            onSelect = viewModel::setDefaultDownloadPreset,
            onDismiss = { activePicker = null },
            testTagPrefix = "picker_dl_preset"
        )
        SettingsPickerKind.DOWNLOAD_VIDEO_CONTAINER -> OneCraftSingleChoiceSheet(
            title = "Preferred video container",
            subtitle = "Select MP4 for universal compatibility or MKV for lossless HEVC + Opus",
            options = VideoContainerPref.entries.map { SingleChoiceOption(it, it.label) },
            selectedValue = settings.downloadVideoContainer,
            onSelect = viewModel::setDownloadVideoContainer,
            onDismiss = { activePicker = null },
            testTagPrefix = "picker_dl_container"
        )
        SettingsPickerKind.DOWNLOAD_VIDEO_CODEC -> OneCraftSingleChoiceSheet(
            title = "Preferred video codec",
            subtitle = "Auto picks the best hardware-accelerated codec on your device",
            options = VideoCodecPreference.entries.map { SingleChoiceOption(it, it.label) },
            selectedValue = settings.preferredDownloadCodec,
            onSelect = viewModel::setPreferredDownloadCodec,
            onDismiss = { activePicker = null },
            testTagPrefix = "picker_dl_codec"
        )
        SettingsPickerKind.DOWNLOAD_VIDEO_RESOLUTION -> OneCraftSingleChoiceSheet(
            title = "Max video resolution",
            subtitle = "Cap downloaded video height to save storage and bandwidth",
            options = VideoResolutionPref.entries.map { SingleChoiceOption(it, it.label) },
            selectedValue = settings.downloadVideoResolution,
            onSelect = viewModel::setDownloadVideoResolution,
            onDismiss = { activePicker = null },
            testTagPrefix = "picker_dl_resolution"
        )
        SettingsPickerKind.DOWNLOAD_AUDIO_FORMAT -> OneCraftSingleChoiceSheet(
            title = "Preferred audio format",
            subtitle = "Output container for audio-only downloads",
            options = AudioFormatPref.entries.map { SingleChoiceOption(it, it.label) },
            selectedValue = settings.downloadAudioFormat,
            onSelect = viewModel::setDownloadAudioFormat,
            onDismiss = { activePicker = null },
            testTagPrefix = "picker_dl_audio_format"
        )
        SettingsPickerKind.MP3_BITRATE -> OneCraftSingleChoiceSheet(
            title = "MP3 encoding bitrate",
            subtitle = "Used when converting downloads to MP3",
            options = Mp3BitrateOption.entries.map { SingleChoiceOption(it, it.label) },
            selectedValue = settings.mp3Bitrate,
            onSelect = viewModel::setMp3Bitrate,
            onDismiss = { activePicker = null },
            testTagPrefix = "picker_mp3_bitrate"
        )
        SettingsPickerKind.FILENAME_TEMPLATE -> OneCraftSingleChoiceSheet(
            title = "Output filename template",
            subtitle = "How saved media files are named in Movies/Music/OneCraft",
            options = FilenameTemplatePref.entries.map { SingleChoiceOption(it, it.label) },
            selectedValue = settings.filenameTemplate,
            onSelect = viewModel::setFilenameTemplate,
            onDismiss = { activePicker = null },
            testTagPrefix = "picker_filename_template"
        )
        SettingsPickerKind.CONCURRENT_FRAGMENTS -> OneCraftSingleChoiceSheet(
            title = "Concurrent fragments",
            subtitle = "Parallel HTTP segment threads per DASH/HLS stream",
            options = listOf(1, 2, 4, 8, 12, 16).map {
                SingleChoiceOption(it, "${it}x parallel fragments")
            },
            selectedValue = settings.downloadConcurrentFragments,
            onSelect = viewModel::setDownloadConcurrentFragments,
            onDismiss = { activePicker = null },
            testTagPrefix = "picker_dl_fragments"
        )
        SettingsPickerKind.RATE_LIMIT_KBPS -> OneCraftSingleChoiceSheet(
            title = "Bandwidth rate limit",
            subtitle = "Throttle download throughput per worker",
            options = listOf(0, 512, 1024, 2048, 5120, 10240).map {
                SingleChoiceOption(it, if (it == 0) "Unlimited" else "$it KB/s")
            },
            selectedValue = settings.downloadRateLimitKbps,
            onSelect = viewModel::setDownloadRateLimitKbps,
            onDismiss = { activePicker = null },
            testTagPrefix = "picker_dl_rate_limit"
        )
        SettingsPickerKind.STUDIO_VIDEO_PRESET -> OneCraftSingleChoiceSheet(
            title = "Default video resolution",
            subtitle = "Default resolution target for Video Compressor",
            options = VideoCompressionPreset.entries.map { SingleChoiceOption(it, it.label) },
            selectedValue = settings.defaultVideoPreset,
            onSelect = viewModel::setDefaultVideoPreset,
            onDismiss = { activePicker = null },
            testTagPrefix = "picker_studio_video_preset"
        )
        SettingsPickerKind.STUDIO_VIDEO_CODEC -> OneCraftSingleChoiceSheet(
            title = "Default video codec",
            subtitle = "Hardware MediaCodec encoder preference",
            options = VideoCodecOption.entries.map { SingleChoiceOption(it, it.label) },
            selectedValue = settings.defaultVideoCodec,
            onSelect = viewModel::setDefaultVideoCodec,
            onDismiss = { activePicker = null },
            testTagPrefix = "picker_studio_video_codec"
        )
        SettingsPickerKind.STUDIO_VIDEO_CONTAINER -> OneCraftSingleChoiceSheet(
            title = "Default output container",
            subtitle = "Default muxer container for video exports",
            options = VideoContainerOption.entries.map { SingleChoiceOption(it, it.label) },
            selectedValue = settings.defaultVideoContainer,
            onSelect = viewModel::setDefaultVideoContainer,
            onDismiss = { activePicker = null },
            testTagPrefix = "picker_studio_video_container"
        )
        SettingsPickerKind.STUDIO_VIDEO_BITRATE -> OneCraftSingleChoiceSheet(
            title = "Default target bitrate",
            subtitle = "Higher bitrates preserve sharper motion at larger file sizes",
            options = listOf(1.5f, 3.0f, 5.0f, 8.0f, 12.0f).map {
                SingleChoiceOption(it, "$it Mbps")
            },
            selectedValue = settings.defaultVideoBitrateMbps,
            onSelect = viewModel::setDefaultVideoBitrateMbps,
            onDismiss = { activePicker = null },
            testTagPrefix = "picker_studio_video_bitrate"
        )
        SettingsPickerKind.STUDIO_PHOTO_FORMAT -> OneCraftSingleChoiceSheet(
            title = "Default photo output format",
            subtitle = "Format used by Batch Photo Converter",
            options = PhotoTargetFormat.entries.map { SingleChoiceOption(it, it.label) },
            selectedValue = settings.defaultPhotoFormat,
            onSelect = viewModel::setDefaultPhotoFormat,
            onDismiss = { activePicker = null },
            testTagPrefix = "picker_studio_photo_format"
        )
        SettingsPickerKind.STUDIO_PHOTO_QUALITY -> OneCraftSingleChoiceSheet(
            title = "Default compression quality",
            subtitle = "JPEG/WebP visual quality percentage",
            options = listOf(60, 75, 80, 85, 90, 95, 100).map {
                SingleChoiceOption(it, "$it%")
            },
            selectedValue = settings.defaultPhotoQuality,
            onSelect = viewModel::setDefaultPhotoQuality,
            onDismiss = { activePicker = null },
            testTagPrefix = "picker_studio_photo_quality"
        )
        SettingsPickerKind.STUDIO_PHOTO_SCALE -> OneCraftSingleChoiceSheet(
            title = "Default resolution scale",
            subtitle = "Resize percentage applied during batch export",
            options = listOf(25, 50, 75, 100).map {
                SingleChoiceOption(it, "$it%", if (it == 100) "Original dimensions" else null)
            },
            selectedValue = settings.defaultPhotoScalePercent,
            onSelect = viewModel::setDefaultPhotoScalePercent,
            onDismiss = { activePicker = null },
            testTagPrefix = "picker_studio_photo_scale"
        )
        SettingsPickerKind.STUDIO_PHOTO_PREFIX -> OneCraftSingleChoiceSheet(
            title = "Batch filename prefix",
            subtitle = "Prefix prepended to exported photos",
            options = PhotoPrefixPref.entries.map { SingleChoiceOption(it, it.label) },
            selectedValue = settings.photoOutputPrefix,
            onSelect = viewModel::setPhotoOutputPrefix,
            onDismiss = { activePicker = null },
            testTagPrefix = "picker_studio_photo_prefix"
        )
        SettingsPickerKind.CACHE_LIMIT -> OneCraftSingleChoiceSheet(
            title = "Max offline cache size",
            subtitle = "Disk quota for cached artwork, lyrics, and stream buffers",
            options = CacheLimitPref.entries.map { SingleChoiceOption(it, it.label) },
            selectedValue = settings.cacheLimit,
            onSelect = viewModel::setCacheLimit,
            onDismiss = { activePicker = null },
            testTagPrefix = "picker_cache_limit"
        )
        null -> Unit
    }
}
