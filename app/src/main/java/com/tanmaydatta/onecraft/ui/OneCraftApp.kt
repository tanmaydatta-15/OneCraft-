/*
 * OneCraft — Unified Android Media Suite
 * Copyright (C) 2025-2026 Tanmay Datta
 * Floating pill navigation & glass layout inspired by BitChord (kushagrasinghx/BitChord, GPL-3.0).
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.tanmaydatta.onecraft.ui

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.view.HapticFeedbackConstants
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SystemUpdateAlt
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tanmaydatta.onecraft.R
import com.tanmaydatta.onecraft.data.local.OneCraftSettings
import com.tanmaydatta.onecraft.data.model.JobStatus
import com.tanmaydatta.onecraft.data.model.MediaTrack
import com.tanmaydatta.onecraft.data.model.MediaType
import com.tanmaydatta.onecraft.ui.bridge.AppSettings
import com.tanmaydatta.onecraft.ui.bridge.Downloads
import com.tanmaydatta.onecraft.ui.components.ExpandableStudioQuickDock
import com.tanmaydatta.onecraft.ui.components.StudioToolId
import com.tanmaydatta.onecraft.ui.player.FloatingVideoMiniplayer
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import com.tanmaydatta.onecraft.ui.player.OpenTuneEqualizerScreen
import com.tanmaydatta.onecraft.ui.player.OpenTuneMiniPlayer
import com.tanmaydatta.onecraft.ui.player.OpenTuneNowPlayingPlayer
import com.tanmaydatta.onecraft.ui.player.OpenTuneVideoPlayerView
import com.tanmaydatta.onecraft.ui.screens.AboutScreen
import com.tanmaydatta.onecraft.ui.screens.AllFilesScreen
import com.tanmaydatta.onecraft.ui.screens.AppLockGateScreen
import com.tanmaydatta.onecraft.ui.screens.CodecRadarScreen
import com.tanmaydatta.onecraft.ui.screens.StorageAnalyticsScreen
import com.tanmaydatta.onecraft.ui.screens.VideoConverterScreen
import com.tanmaydatta.onecraft.ui.screens.AutoUpdateScreen
import com.tanmaydatta.onecraft.ui.screens.BrowserDownloaderScreen
import com.tanmaydatta.onecraft.ui.screens.DocsScreen
import com.tanmaydatta.onecraft.ui.screens.DownloadsScreen
import com.tanmaydatta.onecraft.ui.screens.ExploreScreen
import com.tanmaydatta.onecraft.ui.screens.FoldersScreen
import com.tanmaydatta.onecraft.ui.screens.HistoryScreen
import com.tanmaydatta.onecraft.ui.screens.HomeScreen
import com.tanmaydatta.onecraft.ui.screens.LibraryScreen
import com.tanmaydatta.onecraft.ui.screens.SearchScreen
import com.tanmaydatta.onecraft.ui.screens.SettingsScreen
import com.tanmaydatta.onecraft.ui.screens.TagEditorScreen
import com.tanmaydatta.onecraft.ui.sheets.AddToPlaylistDialog
import com.tanmaydatta.onecraft.ui.sheets.AudioExtractorSheet
import com.tanmaydatta.onecraft.ui.sheets.BrowserDownloadWalkthroughDialog
import com.tanmaydatta.onecraft.ui.sheets.CodecDiagnosticSheet
import com.tanmaydatta.onecraft.ui.sheets.InlineBrowserDownloadSheet
import com.tanmaydatta.onecraft.ui.sheets.CreatePlaylistDialog
import com.tanmaydatta.onecraft.ui.sheets.DockCustomizerSheet
import com.tanmaydatta.onecraft.ui.sheets.FetchEmbedPosterDialog
import com.tanmaydatta.onecraft.ui.sheets.FormatSelectionSheet
import com.tanmaydatta.onecraft.ui.sheets.MediaDownloaderSheet
import com.tanmaydatta.onecraft.ui.sheets.OneCraftTopActionSheet
import com.tanmaydatta.onecraft.ui.sheets.PhotoConverterSheet
import com.tanmaydatta.onecraft.ui.sheets.PlaylistEditorSheet
import com.tanmaydatta.onecraft.ui.sheets.QuickPreviewSheet
import com.tanmaydatta.onecraft.ui.sheets.SongInfoBottomSheet
import com.tanmaydatta.onecraft.ui.sheets.WhatsNewSheet
import com.tanmaydatta.onecraft.ui.sheets.YtDlpUpdateDialog
import com.tanmaydatta.onecraft.ui.studio.CraftStudioTool
import com.tanmaydatta.onecraft.ui.studio.DeckCraftScreen
import com.tanmaydatta.onecraft.ui.studio.GridCraftScreen
import com.tanmaydatta.onecraft.ui.studio.NoteCraftScreen
import com.tanmaydatta.onecraft.ui.studio.PdfCraftScreen
import com.tanmaydatta.onecraft.ui.studio.ScanCraftScreen
import com.tanmaydatta.onecraft.ui.studio.WordCraftScreen
import com.tanmaydatta.onecraft.ui.theme.rememberArtworkPalette

enum class OneCraftTab(
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    HOME(R.string.nav_home, Icons.Rounded.Home, Icons.Outlined.Home, "nav_tab_home"),
    DOCS(R.string.nav_docs, Icons.Rounded.Description, Icons.Outlined.Description, "nav_tab_docs"),
    EXPLORE(R.string.nav_explore, Icons.Rounded.Explore, Icons.Outlined.Explore, "nav_tab_explore"),
    LIBRARY(R.string.nav_library, Icons.Rounded.LibraryMusic, Icons.Outlined.LibraryMusic, "nav_tab_library"),
    SEARCH(R.string.nav_search, Icons.Rounded.Search, Icons.Outlined.Search, "nav_tab_search")
}

@Composable
fun OneCraftApp(
    viewModel: OneCraftViewModel,
    onEnterPipMode: () -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val tracks by viewModel.allTracks.collectAsStateWithLifecycle()
    val artistArtworks by viewModel.artistArtworks.collectAsStateWithLifecycle()
    val chartTracks by viewModel.filteredCharts.collectAsStateWithLifecycle()
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    val conversionJobs by viewModel.conversionJobs.collectAsStateWithLifecycle()
    val downloads by viewModel.downloads.collectAsStateWithLifecycle()
    val currentTrackId by viewModel.currentTrackId.collectAsStateWithLifecycle()
    val hasActiveTrack by viewModel.hasActiveTrack.collectAsStateWithLifecycle()
    val isPlaying by viewModel.isPlaying.collectAsStateWithLifecycle()
    val isCurrentTrackVideo by viewModel.isCurrentTrackVideo.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val smartMetadataMap by viewModel.smartMetadataMap.collectAsStateWithLifecycle()
    val searchWikipediaResult by viewModel.searchWikipediaResult.collectAsStateWithLifecycle()
    val isSearchingWikipedia by viewModel.isSearchingWikipedia.collectAsStateWithLifecycle()
    val activeDocuments by viewModel.activeDocuments.collectAsStateWithLifecycle()
    val trashedDocuments by viewModel.trashedDocuments.collectAsStateWithLifecycle()
    val noteNotebooks by viewModel.noteNotebooks.collectAsStateWithLifecycle()
    val noteSections by viewModel.noteSections.collectAsStateWithLifecycle()
    val notePages by viewModel.notePages.collectAsStateWithLifecycle()
    val noteStickies by viewModel.noteStickies.collectAsStateWithLifecycle()

    val activeDownloadsCount = remember(downloads) {
        downloads.count { it.status == JobStatus.RUNNING || it.status == JobStatus.QUEUED }
    }

    var currentTab by rememberSaveable { mutableStateOf(OneCraftTab.HOME) }
    val snackbarHostState = remember { SnackbarHostState() }

    val shouldKeepScreenOn = settings.keepScreenOn && isPlaying
    DisposableEffect(view, shouldKeepScreenOn) {
        view.keepScreenOn = shouldKeepScreenOn
        onDispose { view.keepScreenOn = false }
    }

    val mediaPermissions = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            arrayOf(
                Manifest.permission.READ_MEDIA_AUDIO,
                Manifest.permission.READ_MEDIA_VIDEO,
                Manifest.permission.READ_MEDIA_IMAGES
            )
        } else {
            arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        if (results.values.any { it }) {
            viewModel.rescanMediaStore()
        }
    }

    LaunchedEffect(Unit) {
        val allGranted = mediaPermissions.all { perm ->
            ContextCompat.checkSelfPermission(context, perm) == PackageManager.PERMISSION_GRANTED
        }
        if (!allGranted) {
            permissionLauncher.launch(mediaPermissions)
        }
    }

    LaunchedEffect(uiState.statusBannerMessage) {
        val msg = uiState.statusBannerMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatus()
        }
    }

    LaunchedEffect(settings.reduceDynamicBlur, settings.reduceAnimation, settings.liquidGlass) {
        AppSettings.applyReduceBlur(settings.reduceDynamicBlur)
        AppSettings.applyReduceAnimation(settings.reduceAnimation)
        AppSettings.applyLiquidGlass(settings.liquidGlass)
    }

    LaunchedEffect(activeDownloadsCount) {
        Downloads.setActiveCount(activeDownloadsCount)
    }

    val dockTabs = listOf(
        ChromeTab(
            label = stringResource(OneCraftTab.HOME.labelRes),
            icon = OneCraftTab.HOME.unselectedIcon,
            selectedIcon = OneCraftTab.HOME.selectedIcon,
            testTag = OneCraftTab.HOME.testTag,
        ),
        ChromeTab(
            label = stringResource(OneCraftTab.DOCS.labelRes),
            icon = OneCraftTab.DOCS.unselectedIcon,
            selectedIcon = OneCraftTab.DOCS.selectedIcon,
            testTag = OneCraftTab.DOCS.testTag,
        ),
        ChromeTab(
            label = stringResource(OneCraftTab.EXPLORE.labelRes),
            icon = OneCraftTab.EXPLORE.unselectedIcon,
            selectedIcon = OneCraftTab.EXPLORE.selectedIcon,
            testTag = OneCraftTab.EXPLORE.testTag,
        ),
        ChromeTab(
            label = stringResource(OneCraftTab.LIBRARY.labelRes),
            icon = OneCraftTab.LIBRARY.unselectedIcon,
            selectedIcon = OneCraftTab.LIBRARY.selectedIcon,
            testTag = OneCraftTab.LIBRARY.testTag,
        ),
    )
    val selectedDockIndex = when (currentTab) {
        OneCraftTab.HOME -> 0
        OneCraftTab.DOCS -> 1
        OneCraftTab.EXPLORE -> 2
        OneCraftTab.LIBRARY -> 3
        OneCraftTab.SEARCH -> -1
    }
    val onSelectDockIndex: (Int) -> Unit = { idx ->
        currentTab = when (idx) {
            0 -> OneCraftTab.HOME
            1 -> OneCraftTab.DOCS
            2 -> OneCraftTab.EXPLORE
            3 -> OneCraftTab.LIBRARY
            else -> OneCraftTab.HOME
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val layout = appLayout(
                    widthDp = maxWidth.value.toInt(),
                    heightDp = maxHeight.value.toInt(),
                    hasSong = hasActiveTrack,
                )
                val useNavigationRail = layout.nav == NavChrome.RAIL
                val density = LocalDensity.current
                val layoutDirection = LocalLayoutDirection.current
                val startGutterPx = with(density) { if (useNavigationRail) RAIL_GUTTER.roundToPx() else 0 }
                val maxContentPx = with(density) { layout.contentMaxWidthDp?.dp?.roundToPx() }
                val pageBleed = remember(constraints.maxWidth, startGutterPx, maxContentPx, layoutDirection) {
                    if (!useNavigationRail) null else {
                        val (s, e) = PageBleed.around(
                            windowWidthPx = constraints.maxWidth,
                            startGutterPx = startGutterPx,
                            endGutterPx = 0,
                            maxContentWidthPx = maxContentPx,
                            direction = layoutDirection,
                        )
                        PageBleed({ s }, { e })
                    }
                }

                CompositionLocalProvider(
                    LocalAppLayout provides layout,
                    LocalPageBleed provides pageBleed,
                ) {
                Row(modifier = Modifier.fillMaxSize()) {
                    if (useNavigationRail) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .padding(top = 12.dp, bottom = 12.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            NavRail(
                                tabs = dockTabs,
                                selected = selectedDockIndex,
                                onSelect = onSelectDockIndex,
                                searchSelected = currentTab == OneCraftTab.SEARCH,
                                onSearch = { currentTab = OneCraftTab.SEARCH },
                            )
                        }
                    }

                    Scaffold(
                        containerColor = MaterialTheme.colorScheme.background,
                        contentWindowInsets = WindowInsets.statusBars,
                        snackbarHost = {
                            SnackbarHost(
                                hostState = snackbarHostState,
                                modifier = Modifier
                                    .navigationBarsPadding()
                                    .padding(bottom = if (hasActiveTrack) 144.dp else 86.dp)
                            )
                        }
                    ) { innerPadding ->
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding)
                        ) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            val pendingRelease = uiState.availableRelease
                            AnimatedVisibility(
                                visible = pendingRelease != null && !uiState.dismissedOtaBanner
                            ) {
                                pendingRelease?.let { rel ->
                                    Surface(
                                        shape = RoundedCornerShape(18.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .widthIn(max = 760.dp)
                                            .padding(horizontal = 14.dp, vertical = 6.dp)
                                            .clickable { viewModel.openAutoUpdate(true) }
                                            .testTag("ota_update_banner")
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.SystemUpdateAlt,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                                modifier = Modifier.size(20.dp)
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "Update ${rel.resolvedVersionLabel} available",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                                )
                                                Text(
                                                    text = "Tap to download & install from GitHub",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                                )
                                            }
                                            FilledTonalButton(
                                                onClick = { viewModel.openAutoUpdate(true) },
                                                shape = CircleShape,
                                                modifier = Modifier.testTag("ota_banner_update_btn")
                                            ) {
                                                Text("Update", style = MaterialTheme.typography.labelMedium)
                                            }
                                            IconButton(
                                                onClick = viewModel::dismissOtaBanner
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Close,
                                                    contentDescription = "Dismiss update banner",
                                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                                contentAlignment = Alignment.TopCenter
                            ) {
                                val contentModifier = Modifier
                                    .fillMaxSize()
                                    .widthIn(max = 760.dp)

                                OpenTuneAnimatedPageHost(
                                    targetState = currentTab,
                                    orderOf = { it.ordinal },
                                    modifier = Modifier.fillMaxSize()
                                ) { tab ->
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.TopCenter
                                ) {
                                when (tab) {
                                    OneCraftTab.HOME -> HomeScreen(
                                        tracks = tracks,
                                        currentTrackId = currentTrackId,
                                        activeDownloadsCount = activeDownloadsCount,
                                        hasAvailableUpdate = uiState.availableRelease != null,
                                        onOpenDownloadsQueue = { viewModel.openTopSheet(OneCraftTopSheetType.DOWNLOADS_QUEUE) },
                                        onOpenAutoUpdate = { viewModel.openAutoUpdate(true) },
                                        onOpenSettings = { viewModel.openSettings(true) },
                                        onLogoClick = { viewModel.openAbout(true) },
                                        onOpenDownloader = { viewModel.openDownloadSheet() },
                                        onRescanMedia = viewModel::rescanMediaStore,
                                        onOpenCodecDiagnostics = { viewModel.openDeviceInfo(true) },
                                        onPlayTrack = viewModel::playTrack,
                                        onPlayNext = viewModel::playNextInQueue,
                                        onAddToPlaylist = viewModel::openPlaylistPickerForTrack,
                                        onToggleLike = viewModel::toggleLike,
                                        onConvertOrExtract = { track ->
                                            if (track.mediaType == MediaType.VIDEO) {
                                                viewModel.openVideoConverter(Uri.parse(track.uriString), track.title)
                                            } else {
                                                viewModel.openAudioExtractor(Uri.parse(track.uriString), track.title)
                                            }
                                        },
                                        onShareTrack = viewModel::shareTrack,
                                        onDeleteTrack = viewModel::deleteTrack,
                                        onShowSongInfo = viewModel::openSongInfo,
                                        smartMetadataMap = smartMetadataMap,
                                        onFetchEmbedPoster = viewModel::openPosterDialog,
                                        modifier = contentModifier
                                    )

                                    OneCraftTab.DOCS -> DocsScreen(
                                        activeDocuments = activeDocuments,
                                        trashedDocuments = trashedDocuments,
                                        notePageCount = notePages.size,
                                        settings = settings,
                                        onRefreshScan = { viewModel.scanLocalDocuments(showFeedback = true) },
                                        onOpenSettings = { viewModel.openSettings(true) },
                                        onOpenTool = { tool, uri, action -> viewModel.openCraftStudio(tool, uri, action) },
                                        onOpenTemplate = viewModel::openWordTemplate,
                                        onOpenFileBrowser = { cat, folder -> viewModel.openFileBrowser(cat, folder) },
                                        onOpenDocumentRecord = viewModel::openDocumentRecord,
                                        onOpenDocumentWithAction = viewModel::openDocumentWithAction,
                                        onToggleFavorite = viewModel::toggleDocumentFavorite,
                                        onRenameDocument = viewModel::renameDocument,
                                        onShareDocument = viewModel::shareDocument,
                                        onMoveToTrash = viewModel::moveDocumentsToTrash,
                                        onDocumentSaved = viewModel::registerSavedDocument,
                                        onSetKeepScreenOn = viewModel::setKeepScreenOn,
                                        onSetThemeMode = viewModel::setThemeMode,
                                        onSetScanCropMode = viewModel::setScanCropMode,
                                        onSetDocsLanguage = viewModel::setDocsLanguage,
                                        onDismissDefaultReaderBanner = viewModel::dismissDefaultReaderBanner,
                                        modifier = contentModifier
                                    )

                                    OneCraftTab.EXPLORE -> ExploreScreen(
                                        tracks = tracks,
                                        conversionJobs = conversionJobs,
                                        downloads = downloads,
                                        onOpenCraftStudio = { tool -> viewModel.openCraftStudio(tool) },
                                        onOpenPhotoConverter = viewModel::openPhotoConverter,
                                        onOpenVideoCompressor = { viewModel.openVideoConverter() },
                                        onOpenAudioExtractor = { viewModel.openAudioExtractor() },
                                        onOpenDownloader = { viewModel.openDownloadSheet() },
                                        onOpenBrowserDownloader = { viewModel.openBrowserDownloader() },
                                        onOpenCodecDiagnostics = { viewModel.openDeviceInfo(true) },
                                        onOpenStorageAnalytics = { viewModel.openStorageAnalytics(true) },
                                        onOpenEqualizer = { viewModel.openEqualizer(true) },
                                        onOpenSettings = { viewModel.openSettings(true) },
                                        onOpenCustomizeDock = { viewModel.openDockCustomizer(true) },
                                        onPlayTrack = viewModel::playTrack,
                                        onRetryDownload = viewModel::retryDownload,
                                        onDismissDownload = viewModel::dismissDownload,
                                        onRetryFailedConversions = viewModel::retryFailedConversions,
                                        onClearFinishedConversions = viewModel::clearFinishedConversions,
                                        onLogoClick = { viewModel.openAbout(true) },
                                        modifier = contentModifier
                                    )

                                    OneCraftTab.LIBRARY -> LibraryScreen(
                                        tracks = tracks,
                                        playlists = playlists,
                                        artistArtworks = artistArtworks,
                                        currentTrackId = currentTrackId,
                                        selectedChip = uiState.selectedLibraryChip,
                                        sortOption = uiState.librarySortOption,
                                        sortAscending = uiState.librarySortAscending,
                                        selectedQuickCategory = uiState.selectedQuickCategory,
                                        selectedPlaylistId = uiState.selectedPlaylistId,
                                        onSelectChip = viewModel::selectLibraryChip,
                                        onCycleSortOption = viewModel::cycleSortOption,
                                        onToggleSortDirection = viewModel::toggleSortDirection,
                                        onOpenQuickCategory = viewModel::openQuickCategory,
                                        onOpenPlaylist = viewModel::openPlaylist,
                                        onCreatePlaylistClick = viewModel::openCreatePlaylistEditor,
                                        onEditPlaylist = viewModel::openEditPlaylistEditor,
                                        onDeletePlaylist = viewModel::deletePlaylist,
                                        onRemoveTrackFromPlaylist = viewModel::removeTrackFromPlaylist,
                                        onRescanMedia = viewModel::rescanMediaStore,
                                        onOpenFolders = { viewModel.openFolders(true) },
                                        onOpenSettings = { viewModel.openSettings(true) },
                                        onLogoClick = { viewModel.openAbout(true) },
                                        onPlayTrack = viewModel::playTrack,
                                        onPlayNext = viewModel::playNextInQueue,
                                        onAddToPlaylist = viewModel::openPlaylistPickerForTrack,
                                        onToggleLike = viewModel::toggleLike,
                                        onConvertOrExtract = { track ->
                                            if (track.mediaType == MediaType.VIDEO) {
                                                viewModel.openVideoConverter(Uri.parse(track.uriString), track.title)
                                            } else {
                                                viewModel.openAudioExtractor(Uri.parse(track.uriString), track.title)
                                            }
                                        },
                                        onShareTrack = viewModel::shareTrack,
                                        onDeleteTrack = viewModel::deleteTrack,
                                        onShowSongInfo = viewModel::openSongInfo,
                                        onChangeArtistImage = viewModel::saveManualArtistImage,
                                        onRequestPrefetchArtists = viewModel::prefetchArtistImages,
                                        onOpenHistory = { viewModel.openHistory(true) },
                                        onOpenDownloads = { viewModel.openDownloadsManager(true) },
                                        onOpenCodecDiagnostics = { viewModel.openDeviceInfo(true) },
                                        isIncognito = settings.downloadIncognitoMode,
                                        onToggleIncognito = { viewModel.setDownloadIncognitoMode(!settings.downloadIncognitoMode) },
                                        smartMetadataMap = smartMetadataMap,
                                        onFetchEmbedPoster = viewModel::openPosterDialog,
                                        modifier = contentModifier
                                    )

                                    OneCraftTab.SEARCH -> SearchScreen(
                                        searchQuery = uiState.searchQuery,
                                        matchingTracks = chartTracks,
                                        currentTrackId = currentTrackId,
                                        onSearchQueryChange = viewModel::updateSearchQuery,
                                        onOpenDownloaderSheet = viewModel::openDownloadSheet,
                                        onOpenBrowserDownloader = viewModel::openBrowserDownloader,
                                        onOpenCodecDiagnostics = { viewModel.openDeviceInfo(true) },
                                        onLogoClick = { viewModel.openAbout(true) },
                                        onPlayTrack = viewModel::playTrack,
                                        onPlayNext = viewModel::playNextInQueue,
                                        onAddToPlaylist = viewModel::openPlaylistPickerForTrack,
                                        onToggleLike = viewModel::toggleLike,
                                        onConvertOrExtract = { track ->
                                            if (track.mediaType == MediaType.VIDEO) {
                                                viewModel.openVideoConverter(Uri.parse(track.uriString), track.title)
                                            } else {
                                                viewModel.openAudioExtractor(Uri.parse(track.uriString), track.title)
                                            }
                                        },
                                        onShowSongInfo = viewModel::openSongInfo,
                                        wikipediaResult = searchWikipediaResult,
                                        isSearchingWikipedia = isSearchingWikipedia,
                                        modifier = contentModifier
                                    )
                                }
                                }
                                }
                            }
                        }

                        // Expandable + Quick-Action Studio Dock on Home (hidden while MiniPlayer is visible), Docs & Explore
                        val showStudioQuickDock = (currentTab == OneCraftTab.DOCS || currentTab == OneCraftTab.EXPLORE) ||
                            (currentTab == OneCraftTab.HOME && !hasActiveTrack)
                        if (showStudioQuickDock) {
                            val bottomClearance = when {
                                !useNavigationRail && hasActiveTrack -> 166.dp
                                !useNavigationRail -> 92.dp
                                hasActiveTrack -> 96.dp
                                else -> 24.dp
                            }
                            ExpandableStudioQuickDock(
                                pinnedToolIds = settings.pinnedStudioTools,
                                onTriggerTool = { tool ->
                                    when (tool) {
                                        StudioToolId.DOWNLOAD_URL -> viewModel.openDownloadSheet()
                                        StudioToolId.QUICK_SCAN -> viewModel.openCraftStudio(CraftStudioTool.SCAN_CRAFT)
                                        StudioToolId.NEW_DOCUMENT_PDF -> viewModel.openCraftStudio(CraftStudioTool.PDF_CRAFT)
                                        StudioToolId.WORDCRAFT_DOCS -> viewModel.openCraftStudio(CraftStudioTool.WORD_CRAFT)
                                        StudioToolId.NOTECRAFT_NOTES -> viewModel.openCraftStudio(CraftStudioTool.NOTE_CRAFT)
                                        StudioToolId.GRIDCRAFT_SHEET -> viewModel.openCraftStudio(CraftStudioTool.GRID_CRAFT)
                                        StudioToolId.DECKCRAFT_SLIDES -> viewModel.openCraftStudio(CraftStudioTool.DECK_CRAFT)
                                        StudioToolId.VIDEO_CONVERTER -> viewModel.openVideoConverter()
                                        StudioToolId.EXTRACT_AUDIO -> viewModel.openAudioExtractor()
                                        StudioToolId.EQUALIZER -> viewModel.openEqualizer(true)
                                        StudioToolId.CODEC_RADAR -> viewModel.openDeviceInfo(true)
                                        StudioToolId.SCAN_MEDIA -> viewModel.rescanMediaStore()
                                    }
                                },
                                onOpenCustomizeDock = { viewModel.openDockCustomizer(true) },
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .navigationBarsPadding()
                                    .padding(end = 18.dp, bottom = bottomClearance)
                            )
                        }

                        // Persistent Floating Corner Video Miniplayer (bottom-right above nav bar when minimized)
                        androidx.compose.animation.AnimatedVisibility(
                            visible = hasActiveTrack && isCurrentTrackVideo && !uiState.isPlayerExpanded && !uiState.isInPipMode,
                            enter = slideInVertically(initialOffsetY = { it / 2 }) + fadeIn(),
                            exit = slideOutVertically(targetOffsetY = { it / 2 }) + fadeOut(),
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .navigationBarsPadding()
                                .padding(end = 16.dp, bottom = if (!useNavigationRail) 94.dp else 20.dp)
                        ) {
                            val miniPlaybackState by viewModel.playbackState.collectAsStateWithLifecycle()
                            FloatingVideoMiniplayer(
                                playbackState = miniPlaybackState,
                                onExpand = { viewModel.setPlayerExpanded(true) },
                                onTogglePlayPause = { viewModel.playbackController.togglePlayPause() },
                                onDismiss = viewModel::dismissPlayback
                            )
                        }

                        // True BitChord Floating Stacked Mini-Player & Navigation Capsule Overlay (Pages 1, 3, 12, 26)
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .navigationBarsPadding(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            AnimatedVisibility(
                                visible = hasActiveTrack && !isCurrentTrackVideo,
                                enter = slideInVertically(initialOffsetY = { it / 2 }) + fadeIn(),
                                exit = slideOutVertically(targetOffsetY = { it / 2 }) + fadeOut()
                            ) {
                                OneCraftMiniPlayerBarHost(
                                    viewModel = viewModel,
                                    showProgressBar = settings.showMiniProgressBar
                                )
                            }
                            if (!useNavigationRail) {
                                BottomChrome(
                                    inline = false,
                                    tabs = dockTabs,
                                    selected = selectedDockIndex,
                                    onSelect = onSelectDockIndex,
                                    onExpand = {},
                                    searchSelected = currentTab == OneCraftTab.SEARCH,
                                    onSearch = { currentTab = OneCraftTab.SEARCH },
                                    mini = null,
                                    applyNavBarPadding = false,
                                )
                            }
                        }
                        }
                    }
                }
                }
            }

            // Full-Screen Dedicated Video Player or Music Now Playing Overlay
            AnimatedVisibility(
                visible = (uiState.isPlayerExpanded || uiState.isInPipMode) && hasActiveTrack,
                enter = PageMotion.sheetEnter(settings.reduceAnimation),
                exit = PageMotion.sheetExit(settings.reduceAnimation),
                modifier = Modifier.fillMaxSize()
            ) {
                ExpandedPlayerOverlayHost(
                    viewModel = viewModel,
                    tracks = tracks,
                    isVideo = isCurrentTrackVideo,
                    isFullScreenVideo = uiState.isFullScreenVideo,
                    isInPipMode = uiState.isInPipMode,
                    settings = settings,
                    onSwitchToExploreTab = { currentTab = OneCraftTab.EXPLORE },
                    onEnterPipMode = onEnterPipMode
                )
            }

            // Full-Screen Folders Overlay
            AnimatedVisibility(
                visible = uiState.showFoldersScreen && !uiState.isInPipMode,
                enter = slideInVertically(initialOffsetY = { it }),
                exit = slideOutVertically(targetOffsetY = { it })
            ) {
                FoldersScreen(
                    tracks = tracks,
                    currentTrackId = currentTrackId,
                    onPlayTrack = viewModel::playTrack,
                    onPlayNext = viewModel::playNextInQueue,
                    onToggleLike = viewModel::toggleLike,
                    onAddToPlaylist = viewModel::openPlaylistPickerForTrack,
                    onShowSongInfo = viewModel::openSongInfo,
                    onBack = { viewModel.openFolders(false) }
                )
            }

            // Full-Screen Local Document Browser (All Files / Directories / Favorites / Recycle Bin)
            AnimatedVisibility(
                visible = uiState.fileBrowserCategory != null && !uiState.isInPipMode,
                enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { it }) + fadeOut()
            ) {
                uiState.fileBrowserCategory?.let { cat ->
                    AllFilesScreen(
                        category = cat,
                        initialFolderFilter = uiState.fileBrowserFolder,
                        activeDocuments = activeDocuments,
                        trashedDocuments = trashedDocuments,
                        onBack = { viewModel.openFileBrowser(null) },
                        onRefreshScan = { viewModel.scanLocalDocuments(showFeedback = true) },
                        onOpenDocument = viewModel::openDocumentRecord,
                        onOpenDocumentWithAction = viewModel::openDocumentWithAction,
                        onToggleFavorite = viewModel::toggleDocumentFavorite,
                        onRenameDocument = viewModel::renameDocument,
                        onShareDocument = viewModel::shareDocument,
                        onDocumentSaved = viewModel::registerSavedDocument,
                        onMoveToTrash = viewModel::moveDocumentsToTrash,
                        onRestoreFromTrash = viewModel::restoreDocumentsFromTrash,
                        onDeletePermanently = viewModel::deleteDocumentsPermanently
                    )
                }
            }

            // Full-Screen Document, Office, Scanner & NoteCraft Studio Workbench Overlay
            AnimatedVisibility(
                visible = uiState.activeStudioTool != null && !uiState.isInPipMode,
                enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { it }) + fadeOut()
            ) {
                when (uiState.activeStudioTool) {
                    CraftStudioTool.PDF_CRAFT -> PdfCraftScreen(
                        initialUri = uiState.studioInitialUri,
                        initialPdfAction = uiState.initialPdfAction,
                        defaultEInkMode = settings.pdfEInkMode,
                        onBack = viewModel::closeCraftStudio,
                        onDocumentSaved = viewModel::registerSavedDocument,
                        onOpenConvertedTool = { tool, uri -> viewModel.openCraftStudio(tool, uri) }
                    )
                    CraftStudioTool.WORD_CRAFT -> WordCraftScreen(
                        initialUri = uiState.studioInitialUri,
                        initialTemplate = uiState.activeWordTemplate,
                        onBack = viewModel::closeCraftStudio,
                        onShowMessage = viewModel::showStatus,
                        onDocumentSaved = viewModel::registerSavedDocument
                    )
                    CraftStudioTool.GRID_CRAFT -> GridCraftScreen(
                        initialUri = uiState.studioInitialUri,
                        onBack = viewModel::closeCraftStudio,
                        onShowMessage = viewModel::showStatus,
                        onDocumentSaved = viewModel::registerSavedDocument
                    )
                    CraftStudioTool.DECK_CRAFT -> DeckCraftScreen(
                        initialUri = uiState.studioInitialUri,
                        onBack = viewModel::closeCraftStudio,
                        onDocumentSaved = viewModel::registerSavedDocument
                    )
                    CraftStudioTool.SCAN_CRAFT -> ScanCraftScreen(
                        onBack = viewModel::closeCraftStudio,
                        onDocumentSaved = viewModel::registerSavedDocument,
                        onOpenToolWithUri = { tool, uri -> viewModel.openCraftStudio(tool, uri) }
                    )
                    CraftStudioTool.NOTE_CRAFT -> NoteCraftScreen(
                        notebooks = noteNotebooks,
                        sections = noteSections,
                        pages = notePages,
                        stickies = noteStickies,
                        onEnsureDefaults = viewModel::ensureDefaultNoteWorkspace,
                        onCreateNotebook = viewModel::createNoteNotebook,
                        onCreateSection = viewModel::createNoteSection,
                        onSetSectionLock = viewModel::setNoteSectionLock,
                        onSavePage = viewModel::saveNotePage,
                        onDeletePage = viewModel::deleteNotePage,
                        onSaveSticky = viewModel::saveStickyNote,
                        onDeleteSticky = viewModel::deleteStickyNote,
                        onDocumentSaved = viewModel::registerSavedDocument,
                        onBack = viewModel::closeCraftStudio
                    )
                    null -> Unit
                }
            }

            // Full-Screen Settings Overlay
            AnimatedVisibility(
                visible = uiState.showSettingsScreen && !uiState.isInPipMode,
                enter = slideInVertically(initialOffsetY = { it }),
                exit = slideOutVertically(targetOffsetY = { it })
            ) {
                SettingsScreen(
                    settings = settings,
                    trackCount = tracks.size,
                    playlistCount = playlists.size,
                    conversionCount = conversionJobs.size,
                    viewModel = viewModel,
                    onBack = { viewModel.openSettings(false) }
                )
            }

            // Full-Screen 10-Band Equalizer & Audio Effects Overlay
            AnimatedVisibility(
                visible = uiState.showEqualizerScreen && !uiState.isInPipMode,
                enter = slideInVertically(initialOffsetY = { it }),
                exit = slideOutVertically(targetOffsetY = { it })
            ) {
                OpenTuneEqualizerScreen(
                    state = settings.toEqualizerState(),
                    balance = settings.eqBalance,
                    crossfade = settings.crossfade,
                    gaplessFlow = settings.gaplessFlow,
                    bitPerfectUsbDac = settings.bitPerfectUsbDac,
                    isUsbDacConnected = viewModel.isUsbDacConnected(),
                    onToggleMaster = viewModel::setEqEnabled,
                    onSelectPreset = viewModel::selectEqPreset,
                    onSelectAutoEqProfile = viewModel::applyAutoEqProfile,
                    onClearAutoEqProfile = viewModel::clearAutoEqProfile,
                    onApplyAudioRemixPreset = viewModel::applyAudioRemixPreset,
                    onSetReverbWetPercent = viewModel::setEqReverbWetPercent,
                    onChangeBandDb = viewModel::setEqBandDb,
                    onApplyTonePadBands = viewModel::setEqAllBands,
                    onChangeBalance = viewModel::setEqBalance,
                    onSetCrossfade = viewModel::setCrossfade,
                    onSetGaplessFlow = viewModel::setGaplessFlow,
                    onToggleBitPerfectUsbDac = viewModel::setBitPerfectUsbDac,
                    onToggleBassBoost = viewModel::setEqBassBoostEnabled,
                    onChangeBassBoostStrength = viewModel::setEqBassBoostStrength,
                    onToggleVirtualizer = viewModel::setEqVirtualizerEnabled,
                    onChangeVirtualizerStrength = viewModel::setEqVirtualizerStrength,
                    onResetFlat = viewModel::resetEqualizerFlat,
                    onBack = { viewModel.openEqualizer(false) }
                )
            }

            // Full-Screen About OneCraft Overlay
            AnimatedVisibility(
                visible = uiState.showAboutScreen && !uiState.isInPipMode,
                enter = slideInVertically(initialOffsetY = { it }),
                exit = slideOutVertically(targetOffsetY = { it })
            ) {
                AboutScreen(
                    onOpenAutoUpdate = { viewModel.openAutoUpdate(true) },
                    onOpenWhatsNew = { viewModel.openWhatsNew(true) },
                    onBack = { viewModel.openAbout(false) }
                )
            }

            // Full-Screen Auto Update Overlay
            AnimatedVisibility(
                visible = uiState.showAutoUpdateScreen && !uiState.isInPipMode,
                enter = slideInVertically(initialOffsetY = { it }),
                exit = slideOutVertically(targetOffsetY = { it })
            ) {
                AutoUpdateScreen(
                    installedVersionLabel = viewModel.getInstalledVersionLabel(),
                    autoUpdateEnabled = settings.autoUpdateEnabled,
                    selectedChannel = settings.updateChannel,
                    updateRepoSlug = settings.updateRepoSlug,
                    directUpdateFeedUrl = settings.directUpdateFeedUrl,
                    isCheckingUpdates = uiState.isCheckingUpdates,
                    updateCheckResultMessage = uiState.updateCheckResultMessage,
                    availableRelease = uiState.availableRelease,
                    latestGitHubRelease = uiState.latestGitHubRelease,
                    isDownloadingUpdate = uiState.isDownloadingUpdate,
                    updateDownloadProgress = uiState.updateDownloadProgress,
                    updateDownloadStage = uiState.updateDownloadStage,
                    downloadedApkPath = uiState.downloadedApkPath,
                    needsInstallPermission = uiState.needsInstallPermission,
                    onToggleAutoUpdate = viewModel::setAutoUpdateEnabled,
                    onSelectChannel = viewModel::setUpdateChannel,
                    onCheckForUpdates = viewModel::checkForUpdates,
                    onDownloadAndInstall = { viewModel.downloadAndInstallUpdate() },
                    onForceDownloadRelease = { rel -> viewModel.downloadAndInstallUpdate(rel) },
                    onRetryInstallApk = viewModel::retryInstallDownloadedApk,
                    onOpenUnknownSourcesSettings = viewModel::openUnknownSourcesSettings,
                    onBack = { viewModel.openAutoUpdate(false) }
                )
            }

            // Full-Screen Audio Tag Editor Overlay
            AnimatedVisibility(
                visible = uiState.tagEditorTrack != null && !uiState.isInPipMode,
                enter = slideInVertically(initialOffsetY = { it }),
                exit = slideOutVertically(targetOffsetY = { it })
            ) {
                uiState.tagEditorTrack?.let { editTrack ->
                    TagEditorScreen(
                        track = editTrack,
                        initialMetadata = uiState.tagEditorInitialMetadata,
                        onSaveCompleted = { tags, artUri, writtenToFile ->
                            viewModel.onTagEditorSaved(editTrack, tags, artUri, writtenToFile)
                        },
                        onShowMessage = viewModel::showStatus,
                        onBack = viewModel::dismissTagEditor
                    )
                }
            }

            // Full-Screen YouTube-Style Watch History Overlay
            AnimatedVisibility(
                visible = uiState.showHistoryScreen && !uiState.isInPipMode,
                enter = slideInVertically(initialOffsetY = { it }),
                exit = slideOutVertically(targetOffsetY = { it })
            ) {
                HistoryScreen(
                    tracks = tracks,
                    watchHistoryPaused = settings.watchHistoryPaused,
                    onTogglePauseHistory = viewModel::setWatchHistoryPaused,
                    onClearHistory = viewModel::clearWatchHistory,
                    onPlayTrack = viewModel::playTrack,
                    onShareTrack = viewModel::shareTrack,
                    onDeleteTrack = viewModel::deleteTrack,
                    onBack = { viewModel.openHistory(false) }
                )
            }

            // Full-Screen Chrome-Style Downloads Manager Overlay
            AnimatedVisibility(
                visible = uiState.showDownloadsScreen && !uiState.isInPipMode,
                enter = slideInVertically(initialOffsetY = { it }),
                exit = slideOutVertically(targetOffsetY = { it })
            ) {
                DownloadsScreen(
                    downloads = downloads,
                    tracks = tracks,
                    documents = activeDocuments,
                    onOpenSettings = {
                        viewModel.openDownloadsManager(false)
                        viewModel.openSettings(true)
                    },
                    onPlayTrack = viewModel::playTrack,
                    onOpenDocumentUri = { uri: Uri, name: String ->
                        val ext = name.substringAfterLast('.', "").lowercase()
                        val tool = when (ext) {
                            "pdf" -> CraftStudioTool.PDF_CRAFT
                            "xls", "xlsx", "csv" -> CraftStudioTool.GRID_CRAFT
                            "ppt", "pptx" -> CraftStudioTool.DECK_CRAFT
                            else -> CraftStudioTool.WORD_CRAFT
                        }
                        viewModel.openDownloadsManager(false)
                        viewModel.openCraftStudio(tool, uri)
                    },
                    onCancelDownload = viewModel::dismissDownload,
                    onPauseDownload = viewModel::pauseDownload,
                    onResumeDownload = viewModel::resumeDownload,
                    onPauseAll = viewModel::pauseAllDownloads,
                    onResumeAll = viewModel::resumeAllDownloads,
                    onRetryDownload = viewModel::retryDownload,
                    onOpenNewDownload = { viewModel.openDownloadSheet() },
                    onShareTrack = viewModel::shareTrack,
                    onDeleteTrack = viewModel::deleteTrack,
                    onBack = { viewModel.openDownloadsManager(false) }
                )
            }

            // Full-Screen Chrome-Style In-App Browser & Video Downloader Overlay
            AnimatedVisibility(
                visible = uiState.showBrowserDownloaderScreen && !uiState.isInPipMode,
                enter = slideInVertically(initialOffsetY = { it }),
                exit = slideOutVertically(targetOffsetY = { it })
            ) {
                BrowserDownloaderScreen(
                    initialUrl = uiState.browserDownloaderInitialUrl,
                    showGuideOnFirstOpen = !settings.browserDownloadGuideSeen,
                    addressBarAtBottom = settings.browserAddressBarBottom,
                    searchEngineName = settings.browserSearchEngine,
                    onGuideDismissed = viewModel::markBrowserGuideSeen,
                    onOpenDownloads = {
                        viewModel.closeBrowserDownloader()
                        viewModel.openDownloadsManager(true)
                    },
                    onOpenSettings = {
                        viewModel.closeBrowserDownloader()
                        viewModel.openSettings(true)
                    },
                    onOpenHistory = {
                        viewModel.closeBrowserDownloader()
                        viewModel.openHistory(true)
                    },
                    onStartDownload = { url, customTitle, preset, flags ->
                        viewModel.startDownload(
                            url = url,
                            customTitle = customTitle,
                            preset = preset,
                            customCommandFlags = flags
                        )
                    },
                    onOpenAdvancedFormats = { url ->
                        viewModel.closeBrowserDownloader()
                        viewModel.openFormatSelection(url)
                    },
                    onBack = viewModel::closeBrowserDownloader
                )
            }

            // Bottom Sheets & Dialogs
            uiState.downloadSheetUrl?.let { initialUrl ->
                MediaDownloaderSheet(
                    initialUrl = initialUrl,
                    defaultMode = settings.downloadMode,
                    defaultPreset = settings.defaultDownloadPreset,
                    defaultPreferredVideoFormat = settings.preferredVideoFormat,
                    defaultPreferredCodec = settings.preferredDownloadCodec,
                    defaultVideoContainer = settings.downloadVideoContainer,
                    defaultVideoQualityLimit = settings.videoQualityLimit,
                    defaultAudioFormat = settings.downloadAudioFormat,
                    defaultAudioQuality = settings.downloadAudioQuality,
                    defaultMp3Bitrate = settings.mp3Bitrate,
                    defaultConvertAudio = settings.convertDownloadedAudio,
                    defaultEmbedSubtitles = settings.embedSubtitles,
                    defaultSaveThumbnail = settings.saveDownloadThumbnail,
                    onSaveConfigurePrefs = viewModel::saveDownloadConfigurePrefs,
                    onDismiss = viewModel::dismissDownloadSheet,
                    onInspectFormats = viewModel::openFormatSelection,
                    onOpenBrowserDownloader = { url -> viewModel.openBrowserDownloader(url) },
                    onOpenHowToGuide = { viewModel.openDownloadWalkthrough(true) },
                    onOpenInlineFormatSheet = { url -> viewModel.openInlineDownloadSheet(url) },
                    onStartDownload = viewModel::startDownload
                )
            }

            uiState.inlineDownloadSheetUrl?.let { quickUrl ->
                InlineBrowserDownloadSheet(
                    detectedUrl = quickUrl,
                    initialTitle = quickUrl.substringAfterLast('/').substringBefore('?').ifBlank { "Video Download" },
                    sourceBadge = "Direct Link",
                    onStartDownload = { url, customTitle, preset, flags ->
                        viewModel.openInlineDownloadSheet(null)
                        viewModel.startDownload(
                            url = url,
                            customTitle = customTitle,
                            preset = preset,
                            customCommandFlags = flags
                        )
                    },
                    onOpenAdvancedFormats = { url ->
                        viewModel.openInlineDownloadSheet(null)
                        viewModel.openFormatSelection(url)
                    },
                    onDismiss = { viewModel.openInlineDownloadSheet(null) }
                )
            }

            if (uiState.showDownloadWalkthroughDialog) {
                BrowserDownloadWalkthroughDialog(
                    onDismiss = {
                        viewModel.markBrowserGuideSeen()
                        viewModel.openDownloadWalkthrough(false)
                    }
                )
            }

            uiState.formatSelectionUrl?.let { inspectUrl ->
                FormatSelectionSheet(
                    rawUrl = inspectUrl,
                    onStartCustomDownload = viewModel::startCustomFormatDownload,
                    onShowMessage = viewModel::showStatus,
                    onDismiss = viewModel::dismissFormatSelection
                )
            }

            if (uiState.showYtDlpUpdateDialog) {
                YtDlpUpdateDialog(
                    currentVersionLabel = uiState.ytDlpVersionLabel,
                    selectedChannel = settings.ytDlpChannel,
                    selectedInterval = settings.ytDlpAutoUpdateInterval,
                    isUpdating = uiState.isUpdatingYtDlp,
                    onSaveAndUpdateNow = { channel, interval ->
                        viewModel.saveAndApplyYtDlpUpdateConfig(channel, interval, updateNow = true)
                    },
                    onSaveOnly = { channel, interval ->
                        viewModel.saveAndApplyYtDlpUpdateConfig(channel, interval, updateNow = false)
                    },
                    onDismiss = { viewModel.openYtDlpUpdateDialog(false) }
                )
            }

            if (uiState.showPhotoConverterSheet) {
                PhotoConverterSheet(
                    defaultFormat = settings.defaultPhotoFormat,
                    defaultQuality = settings.defaultPhotoQuality,
                    defaultScalePercent = settings.defaultPhotoScalePercent,
                    defaultSkipSmall = settings.skipSmallCompressionSavings,
                    onDismiss = viewModel::dismissConverterSheets,
                    onStartConvert = viewModel::startPhotoBatchConvert
                )
            }

            AnimatedVisibility(
                visible = uiState.showVideoConverterSheet && !uiState.isInPipMode,
                enter = slideInVertically(initialOffsetY = { it / 6 }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { it / 6 }) + fadeOut(),
                modifier = Modifier.fillMaxSize()
            ) {
                VideoConverterScreen(
                    localVideos = tracks,
                    conversionJobs = conversionJobs,
                    preselectedUri = uiState.preselectedConverterUri,
                    preselectedTitle = uiState.preselectedConverterTitle,
                    inspectedMetrics = uiState.inspectedVideoMetrics,
                    defaultPreset = settings.defaultVideoPreset,
                    defaultCodec = settings.defaultVideoCodec,
                    defaultContainer = settings.defaultVideoContainer,
                    defaultBitrateMbps = settings.defaultVideoBitrateMbps,
                    defaultStripAudio = settings.stripVideoAudioByDefault,
                    defaultSkipSmall = settings.skipSmallCompressionSavings,
                    onInspectVideo = viewModel::inspectVideoForSheet,
                    onStartConvert = { uri, preset, codec, container, bitrate, skipSmall, stripAudio, remuxOnly, fps, rotationDeg, trimStart, trimEnd ->
                        viewModel.startVideoCompress(
                            uri = uri,
                            preset = preset,
                            codec = codec,
                            container = container,
                            bitrateMbps = bitrate,
                            skipIfNotSmaller = skipSmall,
                            removeAudio = stripAudio,
                            remuxOnly = remuxOnly,
                            targetFps = fps,
                            rotationDeg = rotationDeg,
                            trimStartMs = trimStart,
                            trimEndMs = trimEnd,
                            dismissOnStart = false
                        )
                    },
                    onCancelJob = viewModel::cancelConversionJob,
                    onOpenAudioExtractor = { uri, title ->
                        viewModel.dismissConverterSheets()
                        viewModel.openAudioExtractor(uri, title)
                    },
                    onBack = viewModel::dismissConverterSheets
                )
            }

            if (uiState.showAudioExtractorSheet) {
                AudioExtractorSheet(
                    preselectedUri = uiState.preselectedConverterUri,
                    preselectedTitle = uiState.preselectedConverterTitle,
                    defaultMp3Bitrate = settings.mp3Bitrate,
                    onDismiss = viewModel::dismissConverterSheets,
                    onStartExtract = viewModel::startAudioExtract
                )
            }

            AnimatedVisibility(
                visible = uiState.showDeviceInfoDialog && !uiState.isInPipMode,
                enter = slideInVertically(initialOffsetY = { it / 6 }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { it / 6 }) + fadeOut(),
                modifier = Modifier.fillMaxSize()
            ) {
                CodecRadarScreen(
                    onBack = { viewModel.openDeviceInfo(false) }
                )
            }

            AnimatedVisibility(
                visible = uiState.showStorageAnalytics && !uiState.isInPipMode,
                enter = slideInVertically(initialOffsetY = { it / 6 }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { it / 6 }) + fadeOut(),
                modifier = Modifier.fillMaxSize()
            ) {
                StorageAnalyticsScreen(
                    tracks = tracks,
                    activeDocuments = activeDocuments,
                    trashedDocuments = trashedDocuments,
                    lyricsCacheBytes = uiState.lyricsCacheBytes,
                    onClearTempFiles = viewModel::clearTempStudioFiles,
                    onClearArtworkCache = viewModel::clearArtworkCache,
                    onClearLyricsCache = viewModel::clearLyricsCache,
                    onEmptyDocumentTrash = viewModel::emptyDocumentTrash,
                    onBack = { viewModel.openStorageAnalytics(false) }
                )
            }

            if (uiState.showCreatePlaylistDialog) {
                CreatePlaylistDialog(
                    onDismiss = viewModel::dismissCreatePlaylistDialog,
                    onCreate = { name -> viewModel.createPlaylist(name) }
                )
            }

            if (uiState.showPlaylistEditorSheet) {
                val liveEditingPlaylist = uiState.editingPlaylist?.let { edit ->
                    playlists.find { it.id == edit.id } ?: edit
                }
                PlaylistEditorSheet(
                    editingPlaylist = liveEditingPlaylist,
                    allTracks = tracks,
                    onSave = viewModel::savePlaylistEditor,
                    onDelete = viewModel::deletePlaylist,
                    onDismiss = viewModel::dismissPlaylistEditor
                )
            }

            if (uiState.showDockCustomizerSheet) {
                DockCustomizerSheet(
                    currentPinnedIds = settings.pinnedStudioTools,
                    onSavePinnedIds = viewModel::setPinnedStudioTools,
                    onDismiss = { viewModel.openDockCustomizer(false) }
                )
            }

            uiState.trackForPlaylistDialog?.let { track ->
                AddToPlaylistDialog(
                    track = track,
                    playlists = playlists,
                    onDismiss = viewModel::dismissPlaylistPicker,
                    onSelectPlaylist = { playlistId -> viewModel.addTrackToPlaylist(playlistId, track) },
                    onCreateNewPlaylist = { name -> viewModel.createPlaylist(name, track.id) }
                )
            }

            uiState.songInfoTrack?.let { infoTrack ->
                val liveTrack = tracks.find { it.id == infoTrack.id } ?: infoTrack
                SongInfoBottomSheet(
                    track = liveTrack,
                    onEditTags = { details -> viewModel.openTagEditor(liveTrack, details) },
                    onDismiss = viewModel::dismissSongInfo
                )
            }

            uiState.posterDialogTrack?.let { posterTrack ->
                val liveTrack = tracks.find { it.id == posterTrack.id } ?: posterTrack
                FetchEmbedPosterDialog(
                    track = liveTrack,
                    existingMetadata = smartMetadataMap[liveTrack.id],
                    onSearchWikipedia = viewModel::searchWikipediaPreview,
                    onApplyAndEmbed = viewModel::applyAndEmbedPosterForTrack,
                    onDismiss = { viewModel.openPosterDialog(null) }
                )
            }

            uiState.activeTopSheet?.let { sheetType ->
                OneCraftTopActionSheet(
                    sheetType = sheetType,
                    tracks = tracks,
                    downloads = downloads,
                    onOpenNewDownload = { viewModel.openDownloadSheet() },
                    onRetryDownload = { taskId ->
                        downloads.find { it.id == taskId }?.let { viewModel.retryDownload(it) }
                    },
                    onDismissDownload = viewModel::dismissDownload,
                    onPlayTrack = { track -> viewModel.playTrack(track, tracks) },
                    onDismiss = { viewModel.openTopSheet(null) }
                )
            }

            uiState.quickPreviewUri?.let { previewUri ->
                QuickPreviewSheet(
                    uri = previewUri,
                    mimeType = uiState.quickPreviewMime,
                    onOpenInCraftStudio = { tool, uri ->
                        viewModel.openCraftStudio(tool, uri)
                    },
                    onPlayExternalMedia = { uri, title, isVideo ->
                        viewModel.playExternalUri(uri, title, isVideo)
                    },
                    onDismiss = viewModel::dismissQuickPreview
                )
            }

            if (uiState.showWhatsNewSheet) {
                WhatsNewSheet(
                    onDismiss = viewModel::dismissWhatsNewAndRemember
                )
            }

            if (settings.appLockEnabled && !uiState.isAppLockUnlocked) {
                AppLockGateScreen(
                    storedPinHash = settings.appLockPinHash,
                    useBiometric = settings.appLockUseBiometric,
                    onUnlocked = viewModel::unlockAppLock
                )
            }
        }
}

@Composable
private fun OneCraftMiniPlayerBarHost(
    viewModel: OneCraftViewModel,
    showProgressBar: Boolean
) {
    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()
    val track = playbackState.currentTrack
    val palette = rememberArtworkPalette(
        artworkUri = track?.artworkUriString,
        artworkResId = track?.artworkResId,
        fallbackAccent = MaterialTheme.colorScheme.primary
    )
    OpenTuneMiniPlayer(
        playbackState = playbackState,
        showProgressBar = showProgressBar,
        accentColor = palette.vibrant,
        onExpand = { viewModel.setPlayerExpanded(true) },
        onTogglePlayPause = { viewModel.playbackController.togglePlayPause() },
        onSkipNext = { viewModel.playbackController.skipNext() },
        onSkipPrevious = { viewModel.playbackController.skipPrevious() },
        onDismiss = viewModel::dismissPlayback
    )
}

@Composable
private fun ExpandedPlayerOverlayHost(
    viewModel: OneCraftViewModel,
    tracks: List<MediaTrack>,
    isVideo: Boolean,
    isFullScreenVideo: Boolean,
    isInPipMode: Boolean,
    settings: OneCraftSettings,
    onSwitchToExploreTab: () -> Unit,
    onEnterPipMode: () -> Unit
) {
    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()
    val lyricsState by viewModel.lyricsState.collectAsStateWithLifecycle()
    val smartMetadataMap by viewModel.smartMetadataMap.collectAsStateWithLifecycle()
    val appUiState by viewModel.uiState.collectAsStateWithLifecycle()

    if (isVideo) {
        val videoLibrary = remember(tracks) {
            tracks.filter { it.mediaType == MediaType.VIDEO }
        }
        OpenTuneVideoPlayerView(
            playbackState = playbackState,
            player = viewModel.playbackController.playerOrNull,
            allVideos = videoLibrary,
            isFullScreen = isFullScreenVideo,
            isInPipMode = isInPipMode,
            lyricsState = lyricsState,
            onBack = { viewModel.setPlayerExpanded(false) },
            onTogglePlayPause = { viewModel.playbackController.togglePlayPause() },
            onPause = { viewModel.playbackController.pause() },
            onSeekTo = { viewModel.playbackController.seekTo(it) },
            onSkipNext = { viewModel.playbackController.skipNext() },
            onSkipPrevious = { viewModel.playbackController.skipPrevious() },
            onSetSpeed = { viewModel.playbackController.setPlaybackSpeed(it) },
            onSetRepeatMode = { viewModel.playbackController.setRepeatMode(it) },
            onToggleLike = viewModel::toggleLike,
            onAddToPlaylist = viewModel::openPlaylistPickerForTrack,
            onSelectVideo = { selectedVideo ->
                viewModel.playTrack(selectedVideo, videoLibrary.ifEmpty { listOf(selectedVideo) })
            },
            onToggleFullScreen = { viewModel.setFullScreenVideo(!isFullScreenVideo) },
            onEnterPipMode = onEnterPipMode,
            onDownloadTrack = { video ->
                viewModel.setPlayerExpanded(false)
                viewModel.openDownloadSheet(if (video.uriString.startsWith("http")) video.uriString else "")
            },
            onShareTrack = viewModel::shareTrack,
            onAudioMode = { video ->
                viewModel.setPlayerExpanded(false)
                viewModel.openAudioExtractor(Uri.parse(video.uriString), video.title)
            },
            onDeleteTrack = viewModel::deleteTrack,
            smartMetadataMap = smartMetadataMap,
            hiddenWikiTrackIds = appUiState.hiddenWikiTrackIds,
            onHideWikipediaCard = { video -> viewModel.hideWikipediaInfoForTrack(video.id) },
            onUnhideWikipediaCard = { video -> viewModel.unhideWikipediaInfoForTrack(video.id) },
            onRequestResolveMetadata = { video ->
                viewModel.resolveSmartMetadataForTrack(video)
            },
            onRefreshMetadataMatch = { video, customQuery ->
                viewModel.resolveSmartMetadataForTrack(video, forceRefresh = true, customQuery = customQuery)
            },
            onFetchEmbedPoster = { video ->
                viewModel.setPlayerExpanded(false)
                viewModel.openPosterDialog(video)
            }
        )
    } else {
        OpenTuneNowPlayingPlayer(
            playbackState = playbackState,
            lyricsState = lyricsState,
            playerLayout = settings.playerLayout,
            isFullBleedMode = settings.fullBleedPlayer,
            playerBlurBackground = settings.playerBlurBackground,
            blurUnfocusedLyrics = settings.blurUnfocusedLyrics,
            showTotalDuration = settings.showTotalDuration,
            showQualityBadge = settings.showQualityBadge,
            showSongDnaBadge = settings.showSongDnaBadge,
            wordByWordLyrics = settings.wordByWordLyrics,
            autoPlaySimilar = settings.autoPlaySimilar,
            sleepTimerRemainingMs = appUiState.sleepTimerRemainingMs,
            sleepTimerEndOfTrack = appUiState.sleepTimerEndOfTrack,
            onCollapse = { viewModel.setPlayerExpanded(false) },
            onSelectPlayerLayout = viewModel::setPlayerLayout,
            onToggleFullBleed = viewModel::toggleFullBleedPlayer,
            onTogglePlayPause = { viewModel.playbackController.togglePlayPause() },
            onSeekTo = { viewModel.playbackController.seekTo(it) },
            onSkipNext = { viewModel.playbackController.skipNext() },
            onSkipPrevious = { viewModel.playbackController.skipPrevious() },
            onToggleLike = viewModel::toggleLike,
            onDownloadTrack = { track ->
                viewModel.openDownloadSheet(
                    if (track.uriString.startsWith("http")) track.uriString else ""
                )
            },
            onSetSpeed = { viewModel.playbackController.setPlaybackSpeed(it) },
            onSetPitch = viewModel::setPlaybackPitch,
            onToggleShuffle = { viewModel.playbackController.toggleShuffle() },
            onCycleRepeat = { viewModel.playbackController.cycleRepeatMode() },
            onConvertOrExtract = { track ->
                viewModel.setPlayerExpanded(false)
                if (track.mediaType == MediaType.VIDEO) {
                    viewModel.openVideoConverter(Uri.parse(track.uriString), track.title)
                } else {
                    onSwitchToExploreTab()
                    viewModel.openAudioExtractor(Uri.parse(track.uriString), track.title)
                }
            },
            onAddToPlaylist = viewModel::openPlaylistPickerForTrack,
            onSelectQueueTrack = { track ->
                viewModel.playTrack(track, playbackState.queue)
            },
            onMoveQueueItem = viewModel::moveQueueItem,
            onRemoveQueueItems = viewModel::removeQueueItems,
            onClearQueue = viewModel::clearQueue,
            onToggleAutoPlaySimilar = viewModel::setAutoPlaySimilar,
            onSetSleepTimerMinutes = viewModel::setSleepTimerMinutes,
            onSetSleepTimerEndOfTrack = viewModel::setSleepTimerEndOfTrack,
            onCancelSleepTimer = viewModel::cancelSleepTimer,
            onBuildDiagnosticLog = viewModel::buildPlaybackDiagnosticLog,
            onLoadLyrics = viewModel::loadLyricsForTrack,
            onSelectLyricsProvider = viewModel::selectLyricsProvider,
            onSearchLyricsManually = viewModel::searchLyricsManually,
            onAdjustLyricsOffset = viewModel::adjustLyricsOffset,
            onResetLyricsOffset = viewModel::resetLyricsOffset,
            onOpenEqualizer = {
                viewModel.openEqualizer(true)
            },
            onOpenSongInfo = viewModel::openSongInfo,
            onOpenSettings = {
                viewModel.setPlayerExpanded(false)
                viewModel.openSettings(true)
            }
        )
    }
}
