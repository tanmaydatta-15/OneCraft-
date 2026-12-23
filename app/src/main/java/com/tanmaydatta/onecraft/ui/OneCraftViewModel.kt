package com.tanmaydatta.onecraft.ui

import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.compose.runtime.Immutable
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.tanmaydatta.onecraft.OneCraftApplication
import com.tanmaydatta.onecraft.converter.MediaConverterEngine
import com.tanmaydatta.onecraft.converter.PhotoTargetFormat
import com.tanmaydatta.onecraft.converter.VideoCodecOption
import com.tanmaydatta.onecraft.converter.VideoCompressionPreset
import com.tanmaydatta.onecraft.converter.VideoFileMetrics
import com.tanmaydatta.onecraft.data.local.AudioFormatPref
import com.tanmaydatta.onecraft.data.local.AudioQualityPref
import com.tanmaydatta.onecraft.data.local.CacheLimitPref
import com.tanmaydatta.onecraft.data.local.ChartRegionPref
import com.tanmaydatta.onecraft.data.local.CrossfadePref
import com.tanmaydatta.onecraft.data.local.DownloadAudioQualityPref
import com.tanmaydatta.onecraft.data.local.GlassModePref
import com.tanmaydatta.onecraft.data.local.OneCraftDatabase
import com.tanmaydatta.onecraft.data.local.OneCraftSettings
import com.tanmaydatta.onecraft.data.local.LyricsPriorityPref
import com.tanmaydatta.onecraft.data.local.PhotoPrefixPref
import com.tanmaydatta.onecraft.data.local.PreferencesManager
import com.tanmaydatta.onecraft.data.local.SpringMotionPref
import com.tanmaydatta.onecraft.data.local.DownloadModePref
import com.tanmaydatta.onecraft.data.local.FilenameTemplatePref
import com.tanmaydatta.onecraft.data.local.PreferredVideoFormatPref
import com.tanmaydatta.onecraft.data.local.UserAgentPref
import com.tanmaydatta.onecraft.data.local.VideoContainerPref
import com.tanmaydatta.onecraft.data.local.VideoQualityLimitPref
import com.tanmaydatta.onecraft.data.local.VideoResolutionPref
import com.tanmaydatta.onecraft.data.local.PlayerLayoutPref
import com.tanmaydatta.onecraft.data.local.ThemeModePref
import com.tanmaydatta.onecraft.data.local.UpdateChannelPref
import com.tanmaydatta.onecraft.data.local.VideoCodecPreference
import com.tanmaydatta.onecraft.data.model.ArtistChartItem
import com.tanmaydatta.onecraft.data.model.AudioTargetFormat
import com.tanmaydatta.onecraft.data.model.ConversionJobUi
import com.tanmaydatta.onecraft.data.model.ConversionType
import com.tanmaydatta.onecraft.data.model.DownloadFormatPreset
import com.tanmaydatta.onecraft.data.model.DownloadTaskUi
import com.tanmaydatta.onecraft.data.model.JobStatus
import com.tanmaydatta.onecraft.data.model.LibraryQuickCategory
import com.tanmaydatta.onecraft.data.model.LibrarySortOption
import com.tanmaydatta.onecraft.data.model.MediaTrack
import com.tanmaydatta.onecraft.data.model.MediaType
import com.tanmaydatta.onecraft.data.model.Mp3BitrateOption
import com.tanmaydatta.onecraft.data.model.PlaylistUi
import com.tanmaydatta.onecraft.data.model.VideoContainerOption
import com.tanmaydatta.onecraft.data.repository.ArtistArtworkManager
import com.tanmaydatta.onecraft.data.repository.OneCraftRepository
import com.tanmaydatta.onecraft.downloader.MediaDownloadManager
import com.tanmaydatta.onecraft.data.local.SmartMetadataCacheEntity
import com.tanmaydatta.onecraft.metadata.EditableAudioTags
import com.tanmaydatta.onecraft.metadata.LyricsProvider
import com.tanmaydatta.onecraft.metadata.LyricsRepository
import com.tanmaydatta.onecraft.metadata.LyricsUiState
import com.tanmaydatta.onecraft.metadata.SmartMetadataResolver
import com.tanmaydatta.onecraft.metadata.SongDetailedMetadata
import com.tanmaydatta.onecraft.playback.AudioRemixPreset
import com.tanmaydatta.onecraft.playback.AutoEqProfile
import com.tanmaydatta.onecraft.playback.EqualizerPreset
import com.tanmaydatta.onecraft.playback.EqualizerSpec
import com.tanmaydatta.onecraft.playback.EqualizerState
import com.tanmaydatta.onecraft.playback.OneCraftMediaSessionService
import com.tanmaydatta.onecraft.playback.PlaybackController
import com.tanmaydatta.onecraft.playback.PlaybackUiState
import com.tanmaydatta.onecraft.BuildConfig
import com.tanmaydatta.onecraft.data.local.DocumentRecordEntity
import com.tanmaydatta.onecraft.data.local.NoteNotebookEntity
import com.tanmaydatta.onecraft.data.local.NotePageEntity
import com.tanmaydatta.onecraft.data.local.NoteSectionEntity
import com.tanmaydatta.onecraft.data.local.NoteStickyEntity
import com.tanmaydatta.onecraft.data.local.YtDlpAutoUpdatePref
import com.tanmaydatta.onecraft.data.local.YtDlpChannelPref
import com.tanmaydatta.onecraft.data.model.MediaSource
import com.tanmaydatta.onecraft.data.local.DocsLanguagePref
import com.tanmaydatta.onecraft.data.local.ScanCropModePref
import com.tanmaydatta.onecraft.docs.DocCategory
import com.tanmaydatta.onecraft.docs.DocumentRepository
import com.tanmaydatta.onecraft.docs.OfflineDocTemplate
import com.tanmaydatta.onecraft.downloader.YtDlpAutoUpdateWorker
import com.tanmaydatta.onecraft.ui.studio.CraftStudioTool
import com.tanmaydatta.onecraft.ui.studio.PdfStudioInitialAction
import com.tanmaydatta.onecraft.updater.AppReleaseInfo
import com.tanmaydatta.onecraft.updater.AppUpdateManager
import com.tanmaydatta.onecraft.updater.UpdateCheckOutcome
import com.tanmaydatta.onecraft.widget.OneCraftNowPlayingWidgetProvider
import com.tanmaydatta.onecraft.widget.OneCraftWidgetActions
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class OneCraftTopSheetType {
    CODECS,
    DOWNLOAD,
    HISTORY,
    DOWNLOADS_QUEUE
}

@Immutable
data class OneCraftAppUiState(
    val selectedMood: String? = null,
    val searchQuery: String = "",
    val chartPage: Int = 0,
    val selectedLibraryChip: String = "Playlists",
    val librarySortOption: LibrarySortOption = LibrarySortOption.DATE_ADDED,
    val librarySortAscending: Boolean = false,
    val selectedQuickCategory: LibraryQuickCategory? = null,
    val selectedPlaylistId: Long? = null,
    val isPlayerExpanded: Boolean = false,
    val isFullScreenVideo: Boolean = false,
    val isInPipMode: Boolean = false,
    val showSettingsScreen: Boolean = false,
    val showAboutScreen: Boolean = false,
    val showAutoUpdateScreen: Boolean = false,
    val showEqualizerScreen: Boolean = false,
    val showFoldersScreen: Boolean = false,
    val songInfoTrack: MediaTrack? = null,
    val tagEditorTrack: MediaTrack? = null,
    val tagEditorInitialMetadata: SongDetailedMetadata? = null,
    val showDeviceInfoDialog: Boolean = false,
    val showStorageAnalytics: Boolean = false,
    val isCheckingUpdates: Boolean = false,
    val updateCheckResultMessage: String? = null,
    val availableRelease: AppReleaseInfo? = null,
    val latestGitHubRelease: AppReleaseInfo? = null,
    val dismissedOtaBanner: Boolean = false,
    val isDownloadingUpdate: Boolean = false,
    val updateDownloadProgress: Float = 0f,
    val updateDownloadStage: String? = null,
    val downloadedApkPath: String? = null,
    val needsInstallPermission: Boolean = false,
    val downloadSheetUrl: String? = null,
    val showPhotoConverterSheet: Boolean = false,
    val showVideoConverterSheet: Boolean = false,
    val showAudioExtractorSheet: Boolean = false,
    val preselectedConverterUri: Uri? = null,
    val preselectedConverterTitle: String? = null,
    val inspectedVideoMetrics: VideoFileMetrics? = null,
    val trackForPlaylistDialog: MediaTrack? = null,
    val showCreatePlaylistDialog: Boolean = false,
    val showPlaylistEditorSheet: Boolean = false,
    val showDockCustomizerSheet: Boolean = false,
    val editingPlaylist: PlaylistUi? = null,
    val activeTopSheet: OneCraftTopSheetType? = null,
    val statusBannerMessage: String? = null,
    val ytDlpVersionLabel: String = "NewPipe + yt-dlp • Media3 + FFmpeg",
    val isUpdatingYtDlp: Boolean = false,
    val sleepTimerRemainingMs: Long = 0L,
    val sleepTimerEndOfTrack: Boolean = false,
    val artworkCacheBytes: Long = 0L,
    val lyricsCacheBytes: Long = 0L,
    val tempFilesBytes: Long = 0L,
    val activeStudioTool: CraftStudioTool? = null,
    val studioInitialUri: Uri? = null,
    val initialPdfAction: PdfStudioInitialAction = PdfStudioInitialAction.NONE,
    val activeWordTemplate: OfflineDocTemplate? = null,
    val fileBrowserCategory: DocCategory? = null,
    val fileBrowserFolder: String? = null,
    val formatSelectionUrl: String? = null,
    val showYtDlpUpdateDialog: Boolean = false,
    val showWhatsNewSheet: Boolean = false,
    val quickPreviewUri: Uri? = null,
    val quickPreviewMime: String? = null,
    val isAppLockUnlocked: Boolean = false,
    val posterDialogTrack: MediaTrack? = null,
    val hiddenWikiTrackIds: Set<String> = emptySet(),
    val showBrowserDownloaderScreen: Boolean = false,
    val browserDownloaderInitialUrl: String = "https://m.youtube.com",
    val showDownloadWalkthroughDialog: Boolean = false,
    val inlineDownloadSheetUrl: String? = null,
    val showHistoryScreen: Boolean = false,
    val showDownloadsScreen: Boolean = false
)

class OneCraftViewModel(application: Application) : AndroidViewModel(application) {

    private val db = OneCraftDatabase.getInstance(application)
    private val repository = OneCraftRepository(application, db.oneCraftDao())
    private val artistArtworkManager = ArtistArtworkManager(application, db.oneCraftDao())
    private val preferences = PreferencesManager(application)
    private val downloadManager = MediaDownloadManager(application, repository)
    private val converterEngine = MediaConverterEngine(application, repository)
    private val updateManager = AppUpdateManager(application)
    private val lyricsRepository = LyricsRepository(application)
    private val smartMetadataResolver = SmartMetadataResolver(application, db.oneCraftDao())
    private val documentRepository = DocumentRepository(application, db.oneCraftDao())
    private val inFlightMetadataTrackIds = java.util.concurrent.ConcurrentHashMap.newKeySet<String>()
    private var lyricsJob: Job? = null
    private var sleepTimerJob: Job? = null
    private var wikiSearchJob: Job? = null

    val playbackController = PlaybackController(
        context = application,
        onTrackStarted = { trackId ->
            if (!settings.value.watchHistoryPaused && !settings.value.downloadIncognitoMode) {
                viewModelScope.launch { repository.recordPlay(trackId) }
            }
        },
        onQueueEnded = {
            handleQueueEndedAutoPlay()
        }
    )

    private val _uiState = MutableStateFlow(OneCraftAppUiState())
    val uiState: StateFlow<OneCraftAppUiState> = _uiState.asStateFlow()

    private val _lyricsState = MutableStateFlow(LyricsUiState())
    val lyricsState: StateFlow<LyricsUiState> = _lyricsState.asStateFlow()

    private val _searchWikipediaResult = MutableStateFlow<SmartMetadataCacheEntity?>(null)
    val searchWikipediaResult: StateFlow<SmartMetadataCacheEntity?> = _searchWikipediaResult.asStateFlow()

    private val _isSearchingWikipedia = MutableStateFlow(false)
    val isSearchingWikipedia: StateFlow<Boolean> = _isSearchingWikipedia.asStateFlow()

    val smartMetadataMap: StateFlow<Map<String, SmartMetadataCacheEntity>> = db.oneCraftDao()
        .observeAllSmartMetadata()
        .map { list -> list.associateBy { it.cacheKey } }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val allTracks: StateFlow<List<MediaTrack>> = combine(
        repository.allTracks,
        preferences.settings.map { it.excludedFolders to it.folderWhitelistMode }.distinctUntilChanged()
    ) { tracks, (selectedFolders, whitelistMode) ->
        if (selectedFolders.isEmpty()) tracks
        else tracks.filter { track ->
            val folder = extractTrackFolder(track)
            if (whitelistMode) folder in selectedFolders else folder !in selectedFolders
        }
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val rawLibraryFolders: StateFlow<List<String>> = repository.allTracks
        .map { tracks ->
            tracks.map { extractTrackFolder(it) }
                .filter { it.isNotBlank() }
                .distinct()
                .sorted()
        }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val artistArtworks: StateFlow<Map<String, String>> = artistArtworkManager.artistArtworks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val playlists: StateFlow<List<PlaylistUi>> = repository.playlists
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val conversionJobs: StateFlow<List<ConversionJobUi>> = repository.conversionJobs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val downloads: StateFlow<List<DownloadTaskUi>> = downloadManager.downloads
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeDocuments: StateFlow<List<DocumentRecordEntity>> = documentRepository.activeDocuments
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val trashedDocuments: StateFlow<List<DocumentRecordEntity>> = documentRepository.trashedDocuments
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val noteNotebooks: StateFlow<List<NoteNotebookEntity>> = documentRepository.notebooks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val noteSections: StateFlow<List<NoteSectionEntity>> = documentRepository.sections
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val notePages: StateFlow<List<NotePageEntity>> = documentRepository.notePages
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val noteStickies: StateFlow<List<NoteStickyEntity>> = documentRepository.stickyNotes
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val playbackState: StateFlow<PlaybackUiState> = playbackController.uiState

    val currentTrackId: StateFlow<String?> = playbackState
        .map { it.currentTrack?.id }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val hasActiveTrack: StateFlow<Boolean> = playbackState
        .map { it.currentTrack != null }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val isPlaying: StateFlow<Boolean> = playbackState
        .map { it.isPlaying }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val isCurrentTrackVideo: StateFlow<Boolean> = playbackState
        .map { it.currentTrack?.mediaType == MediaType.VIDEO }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    private val _settingsLoaded = MutableStateFlow(false)
    val settingsLoaded: StateFlow<Boolean> = _settingsLoaded.asStateFlow()

    val settings: StateFlow<OneCraftSettings> = preferences.settings
        .onEach { _settingsLoaded.value = true }
        .stateIn(viewModelScope, SharingStarted.Eagerly, OneCraftSettings())

    val isEngineReady: StateFlow<Boolean> = OneCraftApplication.isEngineReady

    val trendingArtists: List<ArtistChartItem> = emptyList()

    val filteredCharts: StateFlow<List<MediaTrack>> = combine(
        allTracks,
        _uiState.map { it.searchQuery }.distinctUntilChanged()
    ) { tracks, rawQuery ->
        val query = rawQuery.trim().lowercase()
        val base = tracks.sortedByDescending { it.playCount }
        if (query.isEmpty() || query.startsWith("http://") || query.startsWith("https://")) {
            base
        } else {
            base.filter {
                it.title.lowercase().contains(query) ||
                    it.artist.lowercase().contains(query) ||
                    it.album.lowercase().contains(query)
            }
        }
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        playbackController.connect()
        viewModelScope.launch {
            playbackState
                .map { it.currentTrack }
                .distinctUntilChangedBy { it?.id }
                .collect { track ->
                    if (track != null) {
                        loadLyricsForTrack(track)
                    }
                }
        }
        viewModelScope.launch {
            repository.initializeSeedData()
            val initialSettings = preferences.settings.first()
            if (initialSettings.autoScanOnLaunch) {
                repository.scanDeviceMediaStore(
                    excludedFolders = initialSettings.excludedFolders,
                    whitelistMode = initialSettings.folderWhitelistMode
                )
            }
            launch {
                runCatching { documentRepository.ensureDefaultNoteWorkspace() }
                runCatching { documentRepository.scanLocalDocuments() }
            }
            refreshCacheSizes()
            playbackController.applyAudioEngineSettings(
                skipSilence = initialSettings.skipSilence,
                pauseOnHeadsetDisconnect = initialSettings.pauseOnHeadsetDisconnect,
                crossfadeSec = initialSettings.crossfade.seconds,
                fadeOnPause = initialSettings.fadeOutBeforePausing,
                bitPerfectUsbDac = initialSettings.bitPerfectUsbDac
            )
            downloadManager.setMaxConcurrentDownloads(initialSettings.concurrentDownloads)
            playbackController.applyEqualizerState(initialSettings.toEqualizerState())
            if (initialSettings.autoUpdateEnabled &&
                (initialSettings.updateRepoSlug.isNotBlank() || initialSettings.directUpdateFeedUrl.isNotBlank())
            ) {
                val outcome = updateManager.checkForUpdate(
                    repoInput = initialSettings.updateRepoSlug,
                    directFeedUrl = initialSettings.directUpdateFeedUrl,
                    channel = initialSettings.updateChannel
                )
                if (outcome is UpdateCheckOutcome.UpdateAvailable) {
                    _uiState.update {
                        it.copy(
                            availableRelease = outcome.release,
                            latestGitHubRelease = outcome.release,
                            dismissedOtaBanner = false,
                            updateCheckResultMessage = "New update ${outcome.release.resolvedVersionLabel} available",
                            statusBannerMessage = "Update ${outcome.release.resolvedVersionLabel} ready — tap to install"
                        )
                    }
                } else if (outcome is UpdateCheckOutcome.UpToDate && outcome.latestRelease != null) {
                    _uiState.update { it.copy(latestGitHubRelease = outcome.latestRelease) }
                }
            }
            val ytLabel = runCatching { downloadManager.getYtDlpVersionLabel() }.getOrNull()
            if (!ytLabel.isNullOrBlank()) {
                _uiState.update { it.copy(ytDlpVersionLabel = ytLabel) }
            }
            runCatching {
                YtDlpAutoUpdateWorker.schedule(
                    context = getApplication(),
                    channel = initialSettings.ytDlpChannel,
                    interval = initialSettings.ytDlpAutoUpdateInterval
                )
            }
            if (initialSettings.lastSeenWhatsNewVersionCode in 1 until BuildConfig.VERSION_CODE) {
                _uiState.update { it.copy(showWhatsNewSheet = true) }
            }
        }
        viewModelScope.launch {
            playbackState
                .map { Triple(it.currentTrack?.title, it.currentTrack?.artist, it.isPlaying) }
                .distinctUntilChanged()
                .collect { (title, artist, playing) ->
                    OneCraftNowPlayingWidgetProvider.pushPlaybackState(
                        context = getApplication(),
                        title = title ?: "OneCraft",
                        subtitle = artist ?: "Tap to open offline audio & media",
                        isPlaying = playing
                    )
                }
        }
        viewModelScope.launch {
            preferences.settings
                .map { it.concurrentDownloads }
                .distinctUntilChanged()
                .collect { limit ->
                    downloadManager.setMaxConcurrentDownloads(limit)
                }
        }
        viewModelScope.launch {
            preferences.settings
                .map { s ->
                    listOf(
                        s.skipSilence,
                        s.pauseOnHeadsetDisconnect,
                        s.crossfade.seconds,
                        s.fadeOutBeforePausing,
                        s.bitPerfectUsbDac
                    )
                }
                .distinctUntilChanged()
                .collect { _ ->
                    val s = settings.value
                    playbackController.applyAudioEngineSettings(
                        skipSilence = s.skipSilence,
                        pauseOnHeadsetDisconnect = s.pauseOnHeadsetDisconnect,
                        crossfadeSec = s.crossfade.seconds,
                        fadeOnPause = s.fadeOutBeforePausing,
                        bitPerfectUsbDac = s.bitPerfectUsbDac
                    )
                }
        }
        viewModelScope.launch(Dispatchers.IO) {
            allTracks
                .map { list -> list.filter { it.mediaType == MediaType.VIDEO }.take(12) }
                .distinctUntilChangedBy { list -> list.map { it.id } }
                .collect { videos ->
                    val existingMap = smartMetadataMap.value
                    videos.forEach { video ->
                        val cached = existingMap[video.id]
                        if ((cached == null || cached.extract.isBlank()) && inFlightMetadataTrackIds.add(video.id)) {
                            try {
                                smartMetadataResolver.resolveForTrack(video)
                            } finally {
                                inFlightMetadataTrackIds.remove(video.id)
                            }
                        }
                    }
                }
        }
    }

    fun updateYtDlpEngine(channelOverride: YtDlpChannelPref? = null) {
        if (_uiState.value.isUpdatingYtDlp) return
        val channel = channelOverride ?: settings.value.ytDlpChannel
        viewModelScope.launch {
            _uiState.update { it.copy(isUpdatingYtDlp = true) }
            val result = downloadManager.updateYtDlp(channel)
            val newLabel = runCatching { downloadManager.getYtDlpVersionLabel() }.getOrNull()
            _uiState.update { state ->
                state.copy(
                    isUpdatingYtDlp = false,
                    ytDlpVersionLabel = newLabel ?: state.ytDlpVersionLabel
                )
            }
            showStatus(
                result.getOrElse { it.message ?: "Failed to update yt-dlp extractor" }
            )
        }
    }

    fun openYtDlpUpdateDialog(show: Boolean) {
        _uiState.update { it.copy(showYtDlpUpdateDialog = show) }
    }

    fun saveAndApplyYtDlpUpdateConfig(
        channel: YtDlpChannelPref,
        interval: YtDlpAutoUpdatePref,
        updateNow: Boolean
    ) {
        viewModelScope.launch {
            preferences.setYtDlpChannel(channel)
            preferences.setYtDlpAutoUpdateInterval(interval)
            runCatching {
                YtDlpAutoUpdateWorker.schedule(
                    context = getApplication(),
                    channel = channel,
                    interval = interval
                )
            }
            _uiState.update { it.copy(showYtDlpUpdateDialog = false) }
            if (updateNow) {
                updateYtDlpEngine(channel)
            } else {
                showStatus("yt-dlp channel (${channel.label}) & schedule (${interval.label}) saved")
            }
        }
    }

    fun openCraftStudio(
        tool: CraftStudioTool,
        initialUri: Uri? = null,
        initialPdfAction: PdfStudioInitialAction = PdfStudioInitialAction.NONE
    ) {
        _uiState.update {
            it.copy(
                activeStudioTool = tool,
                studioInitialUri = initialUri,
                initialPdfAction = if (tool == CraftStudioTool.PDF_CRAFT) initialPdfAction else PdfStudioInitialAction.NONE,
                activeWordTemplate = if (tool == CraftStudioTool.WORD_CRAFT) it.activeWordTemplate else null,
                quickPreviewUri = null,
                quickPreviewMime = null,
                activeTopSheet = null
            )
        }
    }

    fun openWordTemplate(template: OfflineDocTemplate) {
        _uiState.update {
            it.copy(
                activeStudioTool = CraftStudioTool.WORD_CRAFT,
                studioInitialUri = null,
                initialPdfAction = PdfStudioInitialAction.NONE,
                activeWordTemplate = template,
                quickPreviewUri = null,
                quickPreviewMime = null,
                activeTopSheet = null
            )
        }
    }

    fun closeCraftStudio() {
        _uiState.update {
            it.copy(
                activeStudioTool = null,
                studioInitialUri = null,
                initialPdfAction = PdfStudioInitialAction.NONE,
                activeWordTemplate = null
            )
        }
    }

    fun openFileBrowser(category: DocCategory?, folder: String? = null) {
        _uiState.update {
            it.copy(
                fileBrowserCategory = category,
                fileBrowserFolder = folder
            )
        }
    }

    fun scanLocalDocuments(showFeedback: Boolean = false) {
        viewModelScope.launch {
            val count = runCatching { documentRepository.scanLocalDocuments() }.getOrDefault(0)
            if (showFeedback) {
                showStatus("Indexed $count local document(s)")
            }
        }
    }

    fun addPdfSafFolder(treeUri: Uri) {
        viewModelScope.launch {
            runCatching { documentRepository.addSafTreeUri(treeUri) }
            val count = runCatching { documentRepository.scanLocalDocuments() }.getOrDefault(0)
            showStatus("Added folder · indexed $count document(s)")
        }
    }

    fun registerSavedDocument(uri: Uri, displayName: String) {
        viewModelScope.launch {
            runCatching { documentRepository.registerSavedDocument(uri, displayName) }
        }
    }

    fun toggleDocumentFavorite(doc: DocumentRecordEntity) {
        viewModelScope.launch {
            documentRepository.toggleFavorite(doc.uriString, doc.isFavorite)
        }
    }

    fun moveDocumentsToTrash(uriStrings: List<String>) {
        viewModelScope.launch {
            documentRepository.moveToRecycleBin(uriStrings)
            showStatus("Moved ${uriStrings.size} file(s) to Recycle Bin")
        }
    }

    fun restoreDocumentsFromTrash(uriStrings: List<String>) {
        viewModelScope.launch {
            documentRepository.restoreFromRecycleBin(uriStrings)
            showStatus("Restored ${uriStrings.size} file(s)")
        }
    }

    fun deleteDocumentsPermanently(uriStrings: List<String>) {
        viewModelScope.launch {
            documentRepository.deletePermanently(uriStrings)
            showStatus("Permanently deleted ${uriStrings.size} file(s)")
        }
    }

    fun emptyDocumentTrash() {
        val uris = trashedDocuments.value.map { it.uriString }
        if (uris.isEmpty()) return
        deleteDocumentsPermanently(uris)
    }

    fun renameDocument(doc: DocumentRecordEntity, newName: String) {
        viewModelScope.launch {
            documentRepository.renameDocument(doc, newName)
                .onSuccess { updated -> showStatus("Renamed to ${updated.displayName}") }
                .onFailure { err -> showStatus(err.message ?: "Unable to rename file") }
        }
    }

    fun shareDocument(doc: DocumentRecordEntity) {
        val app = getApplication<Application>()
        runCatching {
            val rawUri = Uri.parse(doc.uriString)
            val shareUri = if (rawUri.scheme == "file" && !rawUri.path.isNullOrBlank()) {
                androidx.core.content.FileProvider.getUriForFile(
                    app,
                    "${app.packageName}.fileprovider",
                    File(rawUri.path!!)
                )
            } else rawUri
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = doc.mimeType.ifBlank { "*/*" }
                putExtra(Intent.EXTRA_STREAM, shareUri)
                putExtra(Intent.EXTRA_SUBJECT, doc.displayName)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            app.startActivity(
                Intent.createChooser(intent, "Share ${doc.displayName}")
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }.onFailure { err ->
            showStatus("Unable to share file: ${err.message ?: "unsupported URI"}")
        }
    }

    fun setScanCropMode(mode: ScanCropModePref) {
        viewModelScope.launch { preferences.setScanCropMode(mode) }
    }

    fun setDocsLanguage(lang: DocsLanguagePref) {
        viewModelScope.launch { preferences.setDocsLanguage(lang) }
    }

    fun dismissDefaultReaderBanner() {
        viewModelScope.launch { preferences.setDefaultReaderDismissed(true) }
    }

    fun openDocumentRecord(doc: DocumentRecordEntity) {
        openDocumentWithAction(doc, PdfStudioInitialAction.NONE)
    }

    fun openDocumentWithAction(doc: DocumentRecordEntity, pdfAction: PdfStudioInitialAction) {
        viewModelScope.launch { documentRepository.markOpened(doc.uriString) }
        val uri = Uri.parse(doc.uriString)
        openFileBrowser(null)
        openCraftStudio(CraftStudioTool.PDF_CRAFT, uri, pdfAction)
    }

    fun ensureDefaultNoteWorkspace() {
        viewModelScope.launch { runCatching { documentRepository.ensureDefaultNoteWorkspace() } }
    }

    fun createNoteNotebook(title: String, colorHex: Long) {
        viewModelScope.launch { documentRepository.createNotebook(title, colorHex) }
    }

    fun createNoteSection(notebookId: Long, title: String, colorHex: Long) {
        viewModelScope.launch { documentRepository.createSection(notebookId, title, colorHex) }
    }

    fun setNoteSectionLock(sectionId: Long, locked: Boolean, pinHash: String) {
        viewModelScope.launch { documentRepository.setSectionLock(sectionId, locked, pinHash) }
    }

    fun saveNotePage(page: NotePageEntity) {
        viewModelScope.launch { documentRepository.saveNotePage(page) }
    }

    fun deleteNotePage(pageId: Long) {
        viewModelScope.launch { documentRepository.deleteNotePage(pageId) }
    }

    fun saveStickyNote(sticky: NoteStickyEntity) {
        viewModelScope.launch { documentRepository.saveStickyNote(sticky) }
    }

    fun deleteStickyNote(stickyId: Long) {
        viewModelScope.launch { documentRepository.deleteStickyNote(stickyId) }
    }

    fun registerStudioExport(
        title: String,
        artist: String,
        uri: Uri,
        isVideo: Boolean,
        mimeType: String,
        sizeBytes: Long
    ) {
        viewModelScope.launch {
            runCatching {
                repository.registerExportedMedia(
                    trackId = "studio_${if (isVideo) "vid" else "aud"}_${System.currentTimeMillis()}",
                    title = title,
                    artist = artist,
                    uriString = uri.toString(),
                    mediaType = if (isVideo) MediaType.VIDEO else MediaType.AUDIO,
                    mimeType = mimeType,
                    sizeBytes = sizeBytes
                )
            }
        }
    }

    fun openFormatSelection(rawUrl: String) {
        val cleaned = rawUrl.trim()
        if (cleaned.isBlank()) {
            showStatus("Enter a URL or media query first")
            return
        }
        _uiState.update {
            it.copy(
                downloadSheetUrl = null,
                formatSelectionUrl = cleaned
            )
        }
    }

    fun dismissFormatSelection() {
        _uiState.update { it.copy(formatSelectionUrl = null) }
    }

    fun startCustomFormatDownload(
        targetUrls: List<String>,
        customTitle: String?,
        preset: DownloadFormatPreset,
        customCommandFlags: String?
    ) {
        _uiState.update { it.copy(formatSelectionUrl = null) }
        val joined = targetUrls.filter { it.isNotBlank() }.joinToString("\n")
        if (joined.isBlank()) return
        startDownload(
            url = joined,
            customTitle = customTitle,
            preset = preset,
            customCommandFlags = customCommandFlags
        )
    }

    fun openBrowserDownloader(initialUrl: String = "https://m.youtube.com") {
        val cleaned = initialUrl.trim().ifBlank { "https://m.youtube.com" }
        _uiState.update {
            it.copy(
                downloadSheetUrl = null,
                showBrowserDownloaderScreen = true,
                browserDownloaderInitialUrl = cleaned
            )
        }
    }

    fun closeBrowserDownloader() {
        _uiState.update { it.copy(showBrowserDownloaderScreen = false) }
    }

    fun markBrowserGuideSeen() {
        viewModelScope.launch {
            preferences.setBrowserDownloadGuideSeen(true)
        }
    }

    fun openDownloadWalkthrough(show: Boolean) {
        _uiState.update { it.copy(showDownloadWalkthroughDialog = show) }
    }

    fun openInlineDownloadSheet(rawUrl: String?) {
        val cleaned = rawUrl?.trim().orEmpty()
        if (rawUrl != null && cleaned.isBlank()) {
            showStatus("Enter a video URL first")
            return
        }
        _uiState.update {
            it.copy(
                downloadSheetUrl = if (rawUrl != null) null else it.downloadSheetUrl,
                inlineDownloadSheetUrl = if (rawUrl != null) cleaned else null
            )
        }
    }

    fun openWhatsNew(show: Boolean) {
        _uiState.update { it.copy(showWhatsNewSheet = show) }
    }

    fun dismissWhatsNewAndRemember() {
        _uiState.update { it.copy(showWhatsNewSheet = false) }
        viewModelScope.launch {
            preferences.setLastSeenWhatsNewVersionCode(BuildConfig.VERSION_CODE)
        }
    }

    fun openQuickPreview(uri: Uri, mimeType: String?) {
        _uiState.update {
            it.copy(
                quickPreviewUri = uri,
                quickPreviewMime = mimeType
            )
        }
    }

    fun dismissQuickPreview() {
        _uiState.update { it.copy(quickPreviewUri = null, quickPreviewMime = null) }
    }

    fun playExternalUri(uri: Uri, title: String, isVideo: Boolean) {
        dismissQuickPreview()
        val externalTrack = MediaTrack(
            id = "ext_${uri.toString().hashCode()}",
            title = title.substringBeforeLast('.').ifBlank { "External Media" },
            artist = "External File",
            album = "Quick Preview",
            durationMs = 0L,
            uriString = uri.toString(),
            mediaType = if (isVideo) MediaType.VIDEO else MediaType.AUDIO,
            mimeType = if (isVideo) "video/*" else "audio/*",
            source = MediaSource.LOCAL,
            dateAdded = System.currentTimeMillis()
        )
        playTrack(externalTrack, listOf(externalTrack))
        setPlayerExpanded(true)
    }

    fun handleWidgetDeepLink(tool: String) {
        when (tool) {
            OneCraftWidgetActions.TOOL_NOW_PLAYING -> {
                if (hasActiveTrack.value) setPlayerExpanded(true)
            }
            OneCraftWidgetActions.TOOL_DOWNLOAD -> openDownloadSheet("")
            OneCraftWidgetActions.TOOL_SCAN -> openCraftStudio(CraftStudioTool.SCAN_CRAFT)
            OneCraftWidgetActions.TOOL_PDF -> openCraftStudio(CraftStudioTool.PDF_CRAFT)
            OneCraftWidgetActions.TOOL_NOTE -> openCraftStudio(CraftStudioTool.NOTE_CRAFT)
        }
    }

    fun unlockAppLock() {
        _uiState.update { it.copy(isAppLockUnlocked = true) }
    }

    fun setAppLockEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferences.setAppLockEnabled(enabled)
            if (enabled) {
                _uiState.update { it.copy(isAppLockUnlocked = true) }
            }
        }
    }

    fun setAppLockPinHash(pinHash: String) {
        viewModelScope.launch {
            preferences.setAppLockPinHash(pinHash)
            if (pinHash.isNotBlank()) {
                preferences.setAppLockEnabled(true)
                _uiState.update { it.copy(isAppLockUnlocked = true) }
                showStatus("App Lock PIN updated")
            } else {
                preferences.setAppLockEnabled(false)
                showStatus("App Lock PIN removed")
            }
        }
    }

    fun setAppLockUseBiometric(enabled: Boolean) {
        viewModelScope.launch { preferences.setAppLockUseBiometric(enabled) }
    }

    fun setDownloadIncognitoMode(enabled: Boolean) {
        viewModelScope.launch { preferences.setDownloadIncognitoMode(enabled) }
    }

    fun setDownloadArchiveEnabled(enabled: Boolean) {
        viewModelScope.launch { preferences.setDownloadArchiveEnabled(enabled) }
    }

    fun setDownloadConcurrentFragments(count: Int) {
        viewModelScope.launch { preferences.setDownloadConcurrentFragments(count.coerceIn(1, 16)) }
    }

    fun cycleDownloadConcurrentFragments() {
        val options = listOf(1, 4, 8, 16)
        val idx = options.indexOf(settings.value.downloadConcurrentFragments)
        val next = options[(if (idx >= 0) idx + 1 else 2) % options.size]
        viewModelScope.launch { preferences.setDownloadConcurrentFragments(next) }
    }

    fun setDownloadRateLimitKbps(kbps: Int) {
        viewModelScope.launch { preferences.setDownloadRateLimitKbps(kbps.coerceAtLeast(0)) }
    }

    fun cycleDownloadRateLimitKbps() {
        val options = listOf(0, 512, 1024, 2048, 5120)
        val idx = options.indexOf(settings.value.downloadRateLimitKbps)
        val next = options[(if (idx >= 0) idx + 1 else 0) % options.size]
        viewModelScope.launch { preferences.setDownloadRateLimitKbps(next) }
    }

    fun setDownloadForceIpv4(enabled: Boolean) {
        viewModelScope.launch { preferences.setDownloadForceIpv4(enabled) }
    }

    fun setDownloadCustomCliTemplate(template: String) {
        viewModelScope.launch { preferences.setDownloadCustomCliTemplate(template) }
    }

    fun rescanMediaStore() {
        viewModelScope.launch {
            val s = settings.value
            repository.scanDeviceMediaStore(
                excludedFolders = s.excludedFolders,
                whitelistMode = s.folderWhitelistMode
            )
            refreshCacheSizes()
            showStatus("Device media library refreshed")
        }
    }

    fun openDockCustomizer(show: Boolean) {
        _uiState.update { it.copy(showDockCustomizerSheet = show) }
    }

    fun selectMood(mood: String) {
        _uiState.update { state ->
            state.copy(selectedMood = if (state.selectedMood == mood) null else mood)
        }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query, chartPage = 0) }
        wikiSearchJob?.cancel()
        val trimmed = query.trim()
        val isUrl = trimmed.startsWith("http://", ignoreCase = true) || trimmed.startsWith("https://", ignoreCase = true)
        if (trimmed.length < 3 || isUrl) {
            _searchWikipediaResult.value = null
            _isSearchingWikipedia.value = false
            return
        }
        wikiSearchJob = viewModelScope.launch {
            _isSearchingWikipedia.value = true
            kotlinx.coroutines.delay(450L)
            val result = runCatching { smartMetadataResolver.searchWikipedia(trimmed) }.getOrNull()
            _searchWikipediaResult.value = result
            _isSearchingWikipedia.value = false
        }
    }

    fun openPosterDialog(track: MediaTrack?) {
        _uiState.update { it.copy(posterDialogTrack = track) }
    }

    suspend fun searchWikipediaPreview(query: String): SmartMetadataCacheEntity? {
        return smartMetadataResolver.searchWikipedia(query, forceRefresh = true)
    }

    fun applyAndEmbedPosterForTrack(track: MediaTrack, matched: SmartMetadataCacheEntity) {
        viewModelScope.launch {
            val res = smartMetadataResolver.applyAndEmbedPoster(track, matched)
            if (res.isSuccess) {
                _uiState.update { it.copy(statusBannerMessage = "Poster applied & cached for ${matched.matchedTitle}") }
            } else {
                _uiState.update { it.copy(statusBannerMessage = "Failed to embed poster: ${res.exceptionOrNull()?.message ?: "unknown error"}") }
            }
        }
    }

    fun hideWikipediaInfoForTrack(trackId: String) {
        _uiState.update { it.copy(hiddenWikiTrackIds = it.hiddenWikiTrackIds + trackId) }
    }

    fun unhideWikipediaInfoForTrack(trackId: String) {
        _uiState.update { it.copy(hiddenWikiTrackIds = it.hiddenWikiTrackIds - trackId) }
    }

    fun resolveSmartMetadataForTrack(
        track: MediaTrack,
        forceRefresh: Boolean = false,
        customQuery: String? = null
    ) {
        if (forceRefresh || !customQuery.isNullOrBlank()) {
            unhideWikipediaInfoForTrack(track.id)
        }
        if (!forceRefresh && customQuery.isNullOrBlank() && !inFlightMetadataTrackIds.add(track.id)) return
        viewModelScope.launch {
            try {
                val res = smartMetadataResolver.resolveForTrack(
                    track = track,
                    forceRefresh = forceRefresh,
                    customQuery = customQuery
                )
                if (!customQuery.isNullOrBlank()) {
                    _uiState.update {
                        it.copy(
                            statusBannerMessage = if (res != null) {
                                "Updated Wikipedia match: ${res.matchedTitle}"
                            } else {
                                "No Wikipedia match found for \"$customQuery\""
                            }
                        )
                    }
                }
            } finally {
                inFlightMetadataTrackIds.remove(track.id)
            }
        }
    }

    fun setChartPage(page: Int, maxPage: Int) {
        _uiState.update { it.copy(chartPage = page.coerceIn(0, maxPage.coerceAtLeast(0))) }
    }

    fun selectLibraryChip(chip: String) {
        _uiState.update {
            it.copy(
                selectedLibraryChip = chip,
                selectedQuickCategory = null,
                selectedPlaylistId = null
            )
        }
    }

    fun cycleSortOption() {
        _uiState.update { state ->
            val values = LibrarySortOption.entries
            val next = values[(values.indexOf(state.librarySortOption) + 1) % values.size]
            state.copy(librarySortOption = next)
        }
    }

    fun toggleSortDirection() {
        _uiState.update { it.copy(librarySortAscending = !it.librarySortAscending) }
    }

    fun openQuickCategory(category: LibraryQuickCategory?) {
        _uiState.update { it.copy(selectedQuickCategory = category, selectedPlaylistId = null) }
    }

    fun openPlaylist(playlistId: Long?) {
        _uiState.update { it.copy(selectedPlaylistId = playlistId, selectedQuickCategory = null) }
    }

    fun setPlayerExpanded(expanded: Boolean) {
        _uiState.update {
            it.copy(
                isPlayerExpanded = expanded,
                isFullScreenVideo = if (!expanded) false else it.isFullScreenVideo
            )
        }
    }

    fun setFullScreenVideo(fullscreen: Boolean) {
        _uiState.update { it.copy(isFullScreenVideo = fullscreen) }
    }

    fun setPipMode(inPip: Boolean) {
        _uiState.update { it.copy(isInPipMode = inPip) }
    }

    fun openSettings(show: Boolean) {
        _uiState.update { it.copy(showSettingsScreen = show, activeTopSheet = null) }
    }

    fun openAbout(show: Boolean) {
        _uiState.update { it.copy(showAboutScreen = show, activeTopSheet = null) }
    }

    fun openEqualizer(show: Boolean) {
        _uiState.update { it.copy(showEqualizerScreen = show, activeTopSheet = null) }
    }

    fun openFolders(show: Boolean) {
        _uiState.update { it.copy(showFoldersScreen = show, activeTopSheet = null) }
    }

    fun openSongInfo(track: MediaTrack) {
        _uiState.update { it.copy(songInfoTrack = track) }
    }

    fun dismissSongInfo() {
        _uiState.update { it.copy(songInfoTrack = null) }
    }

    fun openTagEditor(track: MediaTrack, initialMetadata: SongDetailedMetadata? = null) {
        _uiState.update {
            it.copy(
                songInfoTrack = null,
                tagEditorTrack = track,
                tagEditorInitialMetadata = initialMetadata
            )
        }
    }

    fun dismissTagEditor() {
        _uiState.update { it.copy(tagEditorTrack = null, tagEditorInitialMetadata = null) }
    }

    fun onTagEditorSaved(
        track: MediaTrack,
        tags: EditableAudioTags,
        updatedArtworkUri: String?,
        writtenToFile: Boolean,
        renamedFilePath: String? = null,
    ) {
        viewModelScope.launch {
            val updatedUriString = if (!renamedFilePath.isNullOrBlank() && Uri.parse(track.uriString).scheme == "file") {
                Uri.fromFile(File(renamedFilePath)).toString()
            } else null

            // Evict Coil memory and disk cache for old and new artwork so Player & lists refresh immediately
            runCatching {
                val loader = coil.Coil.imageLoader(getApplication())
                listOfNotNull(track.artworkUriString, updatedArtworkUri, track.uriString, updatedUriString)
                    .distinct()
                    .forEach { key ->
                        loader.memoryCache?.remove(coil.memory.MemoryCache.Key(key))
                        loader.diskCache?.remove(key)
                    }
            }

            val updated = repository.updateTrackMetadata(track.id, tags, updatedArtworkUri, updatedUriString)
            if (updated != null) {
                playbackController.updateCurrentTrackMetadata(updated)
                if (tags.embeddedLyrics.isNotBlank() || playbackState.value.currentTrack?.id == updated.id) {
                    loadLyricsForTrack(updated, forceRefresh = true)
                }
            }
            _uiState.update {
                it.copy(
                    tagEditorTrack = null,
                    tagEditorInitialMetadata = null
                )
            }
            showStatus(
                if (writtenToFile) "Tags & artwork saved to audio file"
                else "Tags saved to OneCraft library"
            )
        }
    }

    fun openDeviceInfo(show: Boolean) {
        _uiState.update { it.copy(showDeviceInfoDialog = show) }
    }

    fun openStorageAnalytics(show: Boolean) {
        if (show) refreshCacheSizes()
        _uiState.update { it.copy(showStorageAnalytics = show) }
    }

    fun openAutoUpdate(show: Boolean) {
        _uiState.update {
            it.copy(
                showAutoUpdateScreen = show,
                activeTopSheet = null,
                updateCheckResultMessage = if (show) it.updateCheckResultMessage else null
            )
        }
    }

    fun dismissOtaBanner() {
        _uiState.update { it.copy(dismissedOtaBanner = true) }
    }

    fun setAutoUpdateEnabled(v: Boolean) {
        viewModelScope.launch { preferences.setAutoUpdateEnabled(v) }
    }

    fun setUpdateChannel(channel: UpdateChannelPref) {
        viewModelScope.launch { preferences.setUpdateChannel(channel) }
    }

    fun setUpdateRepoSlug(slug: String) {
        viewModelScope.launch { preferences.setUpdateRepoSlug(slug) }
    }

    fun setDirectUpdateFeedUrl(url: String) {
        viewModelScope.launch { preferences.setDirectUpdateFeedUrl(url) }
    }

    fun getInstalledVersionLabel(): String = updateManager.getInstalledVersionLabel()

    fun checkForUpdates(
        repoOverride: String? = null,
        feedOverride: String? = null
    ) {
        if (_uiState.value.isCheckingUpdates) return
        val s = settings.value
        val repoToCheck = repoOverride ?: s.updateRepoSlug
        val feedToCheck = feedOverride ?: s.directUpdateFeedUrl
        viewModelScope.launch {
            if (repoOverride != null) preferences.setUpdateRepoSlug(repoOverride)
            if (feedOverride != null) preferences.setDirectUpdateFeedUrl(feedOverride)

            _uiState.update {
                it.copy(
                    isCheckingUpdates = true,
                    updateCheckResultMessage = null,
                    availableRelease = null,
                    latestGitHubRelease = null,
                    needsInstallPermission = false
                )
            }
            when (val outcome = updateManager.checkForUpdate(repoToCheck, feedToCheck, s.updateChannel)) {
                is UpdateCheckOutcome.NeedsConfiguration -> {
                    _uiState.update {
                        it.copy(
                            isCheckingUpdates = false,
                            updateCheckResultMessage = outcome.message
                        )
                    }
                }
                is UpdateCheckOutcome.UpToDate -> {
                    _uiState.update {
                        it.copy(
                            isCheckingUpdates = false,
                            latestGitHubRelease = outcome.latestRelease,
                            updateCheckResultMessage = outcome.message
                        )
                    }
                }
                is UpdateCheckOutcome.UpdateAvailable -> {
                    _uiState.update {
                        it.copy(
                            isCheckingUpdates = false,
                            availableRelease = outcome.release,
                            latestGitHubRelease = outcome.release,
                            dismissedOtaBanner = false,
                            updateCheckResultMessage = "Update ${outcome.release.resolvedVersionLabel} available (Installed: ${outcome.installedVersion})"
                        )
                    }
                }
                is UpdateCheckOutcome.Error -> {
                    _uiState.update {
                        it.copy(
                            isCheckingUpdates = false,
                            updateCheckResultMessage = outcome.message
                        )
                    }
                }
            }
        }
    }

    private var updateDownloadJob: Job? = null

    fun cancelUpdateDownload() {
        updateDownloadJob?.cancel()
        updateDownloadJob = null
        _uiState.update {
            it.copy(
                isDownloadingUpdate = false,
                updateDownloadProgress = 0f,
                updateDownloadStage = null,
                updateCheckResultMessage = "Download cancelled."
            )
        }
    }

    fun downloadAndInstallUpdate(overrideRelease: AppReleaseInfo? = null, forceFullApk: Boolean = false) {
        val release = overrideRelease ?: _uiState.value.availableRelease ?: _uiState.value.latestGitHubRelease ?: return
        if (release.apkDownloadUrl.isNullOrBlank() && release.patchDownloadUrl.isNullOrBlank()) {
            _uiState.update {
                it.copy(updateCheckResultMessage = "This release does not contain an .apk or .patch asset yet. Use Release button to open GitHub.")
            }
            return
        }
        if (_uiState.value.isDownloadingUpdate) return

        updateDownloadJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    availableRelease = release,
                    isDownloadingUpdate = true,
                    updateDownloadProgress = 0.02f,
                    updateDownloadStage = "Preparing update...",
                    downloadedApkPath = null,
                    needsInstallPermission = false
                )
            }
            val result = updateManager.downloadAndPrepareUpdate(
                release = release,
                forceFullApk = forceFullApk,
                onProgress = { p -> _uiState.update { it.copy(updateDownloadProgress = p) } },
                onStage = { stage -> _uiState.update { it.copy(updateDownloadStage = stage) } }
            )
            result.onSuccess { apkFile ->
                _uiState.update {
                    it.copy(
                        isDownloadingUpdate = false,
                        updateDownloadProgress = 1f,
                        updateDownloadStage = null,
                        downloadedApkPath = apkFile.absolutePath
                    )
                }
                triggerApkInstall(apkFile, release)
            }.onFailure { err ->
                if (err is kotlinx.coroutines.CancellationException) return@onFailure
                com.tanmaydatta.onecraft.OneCraftApplication.appendErrorLog(
                    getApplication(),
                    "Updater",
                    "Update download failed for ${release.tagName}: ${err.message}",
                    err
                )
                _uiState.update {
                    it.copy(
                        isDownloadingUpdate = false,
                        updateDownloadStage = null,
                        updateCheckResultMessage = "Update failed: ${err.message}"
                    )
                }
            }
        }
    }

    fun retryInstallDownloadedApk() {
        val path = _uiState.value.downloadedApkPath ?: return
        val file = File(path)
        if (file.exists()) {
            triggerApkInstall(file, _uiState.value.availableRelease)
        }
    }

    fun openUnknownSourcesSettings() {
        updateManager.openInstallPermissionSettings()
    }

    private fun triggerApkInstall(apkFile: File, release: AppReleaseInfo? = null) {
        if (!updateManager.canInstallPackages()) {
            _uiState.update {
                it.copy(
                    needsInstallPermission = true,
                    updateCheckResultMessage = "APK downloaded. Grant 'Install unknown apps' permission, then tap Install APK."
                )
            }
            updateManager.openInstallPermissionSettings()
            return
        }
        val installResult = updateManager.installApk(apkFile)
        installResult.onSuccess {
            release?.let { updateManager.markReleaseInstallLaunched(it) }
            _uiState.update {
                it.copy(
                    needsInstallPermission = false,
                    updateCheckResultMessage = "Installer launched for ${apkFile.name}"
                )
            }
        }.onFailure { err ->
            _uiState.update {
                it.copy(updateCheckResultMessage = "Could not open installer: ${err.message}")
            }
        }
    }

    // --- Appearance Settings ---
    fun setThemeMode(mode: ThemeModePref) {
        viewModelScope.launch { preferences.setThemeMode(mode) }
    }

    fun setPureBlackAmoled(v: Boolean) {
        viewModelScope.launch { preferences.setPureBlackAmoled(v) }
    }

    fun setDynamicColor(v: Boolean) {
        viewModelScope.launch { preferences.setDynamicColor(v) }
    }

    fun setUseCoverArtAccent(v: Boolean) {
        viewModelScope.launch { preferences.setUseCoverArtAccent(v) }
    }

    fun setCustomAccentColorArgb(argb: Long) {
        viewModelScope.launch { preferences.setCustomAccentColorArgb(argb) }
    }

    fun setPaletteStyleName(styleName: String) {
        viewModelScope.launch { preferences.setPaletteStyle(styleName) }
    }

    fun setMiniPlayerTint(v: Boolean) {
        viewModelScope.launch { preferences.setMiniPlayerTint(v) }
    }

    fun setMaterialLook(v: Boolean) {
        viewModelScope.launch { preferences.setMaterialLook(v) }
    }

    fun setPlayerLayout(layout: PlayerLayoutPref) {
        viewModelScope.launch { preferences.setPlayerLayout(layout) }
    }

    fun setShowMiniProgressBar(v: Boolean) {
        viewModelScope.launch { preferences.setShowMiniProgressBar(v) }
    }

    fun toggleFullBleedPlayer() {
        viewModelScope.launch { preferences.setFullBleedPlayer(!settings.value.fullBleedPlayer) }
    }

    fun setFullBleedPlayer(v: Boolean) {
        viewModelScope.launch { preferences.setFullBleedPlayer(v) }
    }

    fun setPlayerBlurBackground(v: Boolean) {
        viewModelScope.launch { preferences.setPlayerBlurBackground(v) }
    }

    fun setReduceDynamicBlur(v: Boolean) {
        viewModelScope.launch { preferences.setReduceDynamicBlur(v) }
    }

    fun setReduceAnimation(v: Boolean) {
        viewModelScope.launch { preferences.setReduceAnimation(v) }
    }

    fun setDisableBlendEffects(v: Boolean) {
        viewModelScope.launch { preferences.setDisableBlendEffects(v) }
    }

    fun setLiquidGlass(v: Boolean) {
        viewModelScope.launch { preferences.setLiquidGlass(v) }
    }

    fun setGlassMode(mode: GlassModePref) {
        viewModelScope.launch { preferences.setGlassMode(mode) }
    }

    fun setSpringMotion(preset: SpringMotionPref) {
        viewModelScope.launch { preferences.setSpringMotion(preset) }
    }

    fun setAdaptiveGlassLuminance(v: Boolean) {
        viewModelScope.launch { preferences.setAdaptiveGlassLuminance(v) }
    }

    fun setGlassHapticsEnabled(v: Boolean) {
        viewModelScope.launch { preferences.setGlassHapticsEnabled(v) }
    }

    fun setPinnedStudioTools(toolIds: List<String>) {
        viewModelScope.launch { preferences.setPinnedStudioTools(toolIds) }
    }

    fun setFolderWhitelistMode(enabled: Boolean) {
        viewModelScope.launch { preferences.setFolderWhitelistMode(enabled) }
    }

    fun setShowTotalDuration(v: Boolean) {
        viewModelScope.launch { preferences.setShowTotalDuration(v) }
    }

    fun setBlurUnfocusedLyrics(v: Boolean) {
        viewModelScope.launch { preferences.setBlurUnfocusedLyrics(v) }
    }

    fun setHighPerformanceMode(v: Boolean) {
        viewModelScope.launch {
            preferences.setHighPerformanceMode(v)
            if (v) {
                preferences.setReduceDynamicBlur(false)
                preferences.setReduceAnimation(false)
            }
        }
    }

    fun setShowQualityBadge(v: Boolean) {
        viewModelScope.launch { preferences.setShowQualityBadge(v) }
    }

    fun setShowSongDnaBadge(v: Boolean) {
        viewModelScope.launch { preferences.setShowSongDnaBadge(v) }
    }

    // --- Playback, Audio & Lyrics Settings ---
    fun setAudioQuality(q: AudioQualityPref) {
        viewModelScope.launch { preferences.setAudioQuality(q) }
    }

    fun cycleAudioQuality() {
        val next = nextEnum(settings.value.audioQuality, AudioQualityPref.entries)
        viewModelScope.launch { preferences.setAudioQuality(next) }
    }

    fun setOutputPrecision32Bit(v: Boolean) {
        viewModelScope.launch { preferences.setOutputPrecision32Bit(v) }
    }

    fun setBitPerfectUsbDac(enabled: Boolean) {
        viewModelScope.launch { preferences.setBitPerfectUsbDac(enabled) }
        val s = settings.value
        playbackController.applyAudioEngineSettings(
            skipSilence = s.skipSilence,
            pauseOnHeadsetDisconnect = s.pauseOnHeadsetDisconnect,
            crossfadeSec = s.crossfade.seconds,
            fadeOnPause = s.fadeOutBeforePausing,
            bitPerfectUsbDac = enabled
        )
    }

    fun isUsbDacConnected(): Boolean =
        OneCraftMediaSessionService.isUsbDacConnected(getApplication())

    fun setDefaultSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.5f, 2.0f)
        viewModelScope.launch { preferences.setDefaultSpeed(clamped) }
        playbackController.setPlaybackSpeed(clamped)
    }

    fun cycleDefaultSpeed() {
        val speeds = listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f)
        val idx = speeds.indexOf(settings.value.defaultSpeed)
        val next = speeds[(if (idx >= 0) idx + 1 else 2) % speeds.size]
        viewModelScope.launch { preferences.setDefaultSpeed(next) }
        playbackController.setPlaybackSpeed(next)
    }

    fun cycleCrossfade() {
        val next = nextEnum(settings.value.crossfade, CrossfadePref.entries)
        viewModelScope.launch { preferences.setCrossfade(next) }
    }

    fun setCrossfade(v: CrossfadePref) {
        viewModelScope.launch { preferences.setCrossfade(v) }
    }

    fun setFadeOutBeforePausing(v: Boolean) {
        viewModelScope.launch { preferences.setFadeOutBeforePausing(v) }
    }

    fun setFilterNonMusicAudio(v: Boolean) {
        viewModelScope.launch { preferences.setFilterNonMusicAudio(v) }
    }

    fun setEqBalance(balance: Float) {
        viewModelScope.launch { preferences.setEqBalance(balance.coerceIn(-1f, 1f)) }
    }

    fun setSkipSilence(v: Boolean) {
        viewModelScope.launch { preferences.setSkipSilence(v) }
        playbackController.applyAudioEngineSettings(v, settings.value.pauseOnHeadsetDisconnect)
    }

    fun setNormalizeVolume(v: Boolean) {
        viewModelScope.launch { preferences.setNormalizeVolume(v) }
    }

    fun setGaplessFlow(v: Boolean) {
        viewModelScope.launch { preferences.setGaplessFlow(v) }
    }

    fun setPauseOnHeadsetDisconnect(v: Boolean) {
        viewModelScope.launch { preferences.setPauseOnHeadsetDisconnect(v) }
        playbackController.applyAudioEngineSettings(settings.value.skipSilence, v)
    }

    fun setKeepScreenOn(v: Boolean) {
        viewModelScope.launch { preferences.setKeepScreenOn(v) }
    }

    fun setWordByWordLyrics(v: Boolean) {
        viewModelScope.launch { preferences.setWordByWordLyrics(v) }
    }

    fun setLyricsPriority(p: LyricsPriorityPref) {
        viewModelScope.launch { preferences.setLyricsPriority(p) }
    }

    fun cycleLyricsPriority() {
        val next = nextEnum(settings.value.lyricsPriority, LyricsPriorityPref.entries)
        viewModelScope.launch { preferences.setLyricsPriority(next) }
    }

    fun setChartRegion(r: ChartRegionPref) {
        viewModelScope.launch { preferences.setChartRegion(r) }
    }

    fun cycleChartRegion() {
        val next = nextEnum(settings.value.chartRegion, ChartRegionPref.entries)
        viewModelScope.launch { preferences.setChartRegion(next) }
    }

    fun setExcludeExplicit(v: Boolean) {
        viewModelScope.launch { preferences.setExcludeExplicit(v) }
    }

    fun setAutoPipForVideo(v: Boolean) {
        viewModelScope.launch { preferences.setAutoPipForVideo(v) }
    }

    fun setPersistentQueue(v: Boolean) {
        viewModelScope.launch { preferences.setPersistentQueue(v) }
    }

    // --- Seal Downloader Settings ---
    fun setDownloadMode(mode: DownloadModePref) {
        viewModelScope.launch { preferences.setDownloadMode(mode) }
    }

    fun cycleDownloadMode() {
        val next = nextEnum(settings.value.downloadMode, DownloadModePref.entries)
        viewModelScope.launch { preferences.setDownloadMode(next) }
    }

    fun setDefaultDownloadPreset(preset: DownloadFormatPreset) {
        viewModelScope.launch { preferences.setDefaultDownloadPreset(preset) }
    }

    fun cycleDefaultDownloadPreset() {
        val next = nextEnum(settings.value.defaultDownloadPreset, DownloadFormatPreset.entries)
        viewModelScope.launch { preferences.setDefaultDownloadPreset(next) }
    }

    fun setDownloadVideoContainer(container: VideoContainerPref) {
        viewModelScope.launch { preferences.setDownloadVideoContainer(container) }
    }

    fun cycleDownloadVideoContainer() {
        val next = nextEnum(settings.value.downloadVideoContainer, VideoContainerPref.entries)
        viewModelScope.launch { preferences.setDownloadVideoContainer(next) }
    }

    fun setPreferredDownloadCodec(codec: VideoCodecPreference) {
        viewModelScope.launch { preferences.setPreferredDownloadCodec(codec) }
    }

    fun cyclePreferredDownloadCodec() {
        val next = nextEnum(settings.value.preferredDownloadCodec, VideoCodecPreference.entries)
        viewModelScope.launch { preferences.setPreferredDownloadCodec(next) }
    }

    fun setDownloadVideoResolution(resolution: VideoResolutionPref) {
        viewModelScope.launch { preferences.setDownloadVideoResolution(resolution) }
    }

    fun cycleDownloadVideoResolution() {
        val next = nextEnum(settings.value.downloadVideoResolution, VideoResolutionPref.entries)
        viewModelScope.launch { preferences.setDownloadVideoResolution(next) }
    }

    fun setDownloadAudioFormat(format: AudioFormatPref) {
        viewModelScope.launch { preferences.setDownloadAudioFormat(format) }
    }

    fun cycleDownloadAudioFormat() {
        val next = nextEnum(settings.value.downloadAudioFormat, AudioFormatPref.entries)
        viewModelScope.launch { preferences.setDownloadAudioFormat(next) }
    }

    fun setMp3Bitrate(bitrate: Mp3BitrateOption) {
        viewModelScope.launch { preferences.setMp3Bitrate(bitrate) }
    }

    fun cycleMp3Bitrate() {
        val next = nextEnum(settings.value.mp3Bitrate, Mp3BitrateOption.entries)
        viewModelScope.launch { preferences.setMp3Bitrate(next) }
    }

    fun setWifiOnlyDownloads(v: Boolean) {
        viewModelScope.launch { preferences.setWifiOnlyDownloads(v) }
    }

    fun setConcurrentDownloads(count: Int) {
        viewModelScope.launch { preferences.setConcurrentDownloads(count.coerceIn(1, 4)) }
    }

    fun cycleConcurrentDownloads() {
        val next = (settings.value.concurrentDownloads % 4) + 1
        viewModelScope.launch { preferences.setConcurrentDownloads(next) }
    }

    fun setEmbedDownloadMetadata(v: Boolean) {
        viewModelScope.launch { preferences.setEmbedDownloadMetadata(v) }
    }

    fun setEmbedSubtitles(v: Boolean) {
        viewModelScope.launch { preferences.setEmbedSubtitles(v) }
    }

    fun setSplitSubfolders(v: Boolean) {
        viewModelScope.launch { preferences.setSplitSubfolders(v) }
    }

    fun setRestrictFilenames(v: Boolean) {
        viewModelScope.launch { preferences.setRestrictFilenames(v) }
    }

    fun setFilenameTemplate(template: FilenameTemplatePref) {
        viewModelScope.launch { preferences.setFilenameTemplate(template) }
    }

    fun cycleFilenameTemplate() {
        val next = nextEnum(settings.value.filenameTemplate, FilenameTemplatePref.entries)
        viewModelScope.launch { preferences.setFilenameTemplate(next) }
    }

    fun setUseCookiesAuth(v: Boolean) {
        viewModelScope.launch { preferences.setUseCookiesAuth(v) }
    }

    fun setDownloadUserAgent(ua: UserAgentPref) {
        viewModelScope.launch { preferences.setDownloadUserAgent(ua) }
    }

    fun cycleDownloadUserAgent() {
        val next = nextEnum(settings.value.downloadUserAgent, UserAgentPref.entries)
        viewModelScope.launch { preferences.setDownloadUserAgent(next) }
    }

    fun setAutoImportDownloads(v: Boolean) {
        viewModelScope.launch { preferences.setAutoImportDownloads(v) }
    }

    fun deleteTrack(track: MediaTrack) {
        viewModelScope.launch {
            repository.deleteTrack(track)
            if (playbackState.value.currentTrack?.id == track.id) {
                playbackController.pause()
                playbackController.clearQueue(keepCurrent = false)
            }
            showStatus("Removed \"${track.title}\" from library")
        }
    }

    fun shareTrack(track: MediaTrack) {
        val app = getApplication<Application>()
        runCatching {
            val uri = Uri.parse(track.uriString)
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = track.mimeType.ifBlank {
                    if (track.mediaType == MediaType.VIDEO) "video/*" else "audio/*"
                }
                if (uri.scheme == "content") {
                    putExtra(Intent.EXTRA_STREAM, uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                } else {
                    putExtra(Intent.EXTRA_TEXT, "${track.title} — ${track.artist}\n${track.uriString}")
                    type = "text/plain"
                }
                putExtra(Intent.EXTRA_SUBJECT, track.title)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            app.startActivity(
                Intent.createChooser(shareIntent, "Share ${track.title}")
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }.onFailure { err ->
            showStatus("Unable to share media: ${err.message ?: "unsupported URI"}")
        }
    }

    fun saveDownloadConfigurePrefs(
        downloadMode: DownloadModePref,
        preferredVideoFormat: PreferredVideoFormatPref,
        preferredCodec: VideoCodecPreference,
        videoContainer: VideoContainerPref,
        videoQualityLimit: VideoQualityLimitPref,
        audioFormat: AudioFormatPref,
        audioQuality: DownloadAudioQualityPref,
        mp3Bitrate: Mp3BitrateOption,
        convertAudio: Boolean,
        embedSubtitles: Boolean,
        saveThumbnail: Boolean
    ) {
        viewModelScope.launch {
            preferences.setDownloadMode(downloadMode)
            preferences.setDownloadPreferredVideoFormat(preferredVideoFormat)
            preferences.setPreferredDownloadCodec(preferredCodec)
            preferences.setDownloadVideoContainer(videoContainer)
            preferences.setDownloadVideoQualityLimit(videoQualityLimit)
            preferences.setDownloadAudioFormat(audioFormat)
            preferences.setDownloadAudioQuality(audioQuality)
            preferences.setMp3Bitrate(mp3Bitrate)
            preferences.setConvertDownloadedAudio(convertAudio)
            preferences.setEmbedSubtitles(embedSubtitles)
            preferences.setSaveDownloadThumbnail(saveThumbnail)
        }
    }

    // --- Video Converter Settings ---
    fun setDefaultVideoPreset(preset: VideoCompressionPreset) {
        viewModelScope.launch { preferences.setDefaultVideoPreset(preset) }
    }

    fun cycleDefaultVideoPreset() {
        val next = nextEnum(settings.value.defaultVideoPreset, VideoCompressionPreset.entries)
        viewModelScope.launch { preferences.setDefaultVideoPreset(next) }
    }

    fun setDefaultVideoCodec(codec: VideoCodecOption) {
        viewModelScope.launch { preferences.setDefaultVideoCodec(codec) }
    }

    fun cycleDefaultVideoCodec() {
        val next = nextEnum(settings.value.defaultVideoCodec, VideoCodecOption.entries)
        viewModelScope.launch { preferences.setDefaultVideoCodec(next) }
    }

    fun setDefaultVideoContainer(container: VideoContainerOption) {
        viewModelScope.launch { preferences.setDefaultVideoContainer(container) }
    }

    fun cycleDefaultVideoContainer() {
        val next = nextEnum(settings.value.defaultVideoContainer, VideoContainerOption.entries)
        viewModelScope.launch { preferences.setDefaultVideoContainer(next) }
    }

    fun setDefaultVideoBitrateMbps(mbps: Float) {
        viewModelScope.launch { preferences.setDefaultVideoBitrateMbps(mbps) }
    }

    fun cycleDefaultVideoBitrate() {
        val rates = listOf(1.5f, 3.0f, 5.0f, 8.0f)
        val idx = rates.indexOf(settings.value.defaultVideoBitrateMbps)
        val next = rates[(if (idx >= 0) idx + 1 else 1) % rates.size]
        viewModelScope.launch { preferences.setDefaultVideoBitrateMbps(next) }
    }

    fun setStripVideoAudioByDefault(v: Boolean) {
        viewModelScope.launch { preferences.setStripVideoAudioByDefault(v) }
    }

    fun setHardwareEncoderPriority(v: Boolean) {
        viewModelScope.launch { preferences.setHardwareEncoderPriority(v) }
    }

    fun setKeepOriginalVideo(v: Boolean) {
        viewModelScope.launch { preferences.setKeepOriginalVideo(v) }
    }

    // --- Minimo Photo Settings ---
    fun setDefaultPhotoFormat(format: PhotoTargetFormat) {
        viewModelScope.launch { preferences.setDefaultPhotoFormat(format) }
    }

    fun cycleDefaultPhotoFormat() {
        val next = nextEnum(settings.value.defaultPhotoFormat, PhotoTargetFormat.entries)
        viewModelScope.launch { preferences.setDefaultPhotoFormat(next) }
    }

    fun setDefaultPhotoQuality(quality: Int) {
        viewModelScope.launch { preferences.setDefaultPhotoQuality(quality.coerceIn(40, 100)) }
    }

    fun cycleDefaultPhotoQuality() {
        val qualities = listOf(60, 75, 80, 90, 95)
        val idx = qualities.indexOf(settings.value.defaultPhotoQuality)
        val next = qualities[(if (idx >= 0) idx + 1 else 2) % qualities.size]
        viewModelScope.launch { preferences.setDefaultPhotoQuality(next) }
    }

    fun setDefaultPhotoScalePercent(scale: Int) {
        viewModelScope.launch { preferences.setDefaultPhotoScalePercent(scale.coerceIn(25, 100)) }
    }

    fun cycleDefaultPhotoScale() {
        val scales = listOf(50, 75, 100)
        val idx = scales.indexOf(settings.value.defaultPhotoScalePercent)
        val next = scales[(if (idx >= 0) idx + 1 else 2) % scales.size]
        viewModelScope.launch { preferences.setDefaultPhotoScalePercent(next) }
    }

    fun setStripPhotoExif(v: Boolean) {
        viewModelScope.launch { preferences.setStripPhotoExif(v) }
    }

    fun setPhotoOutputPrefix(prefix: PhotoPrefixPref) {
        viewModelScope.launch { preferences.setPhotoOutputPrefix(prefix) }
    }

    fun cyclePhotoOutputPrefix() {
        val next = nextEnum(settings.value.photoOutputPrefix, PhotoPrefixPref.entries)
        viewModelScope.launch { preferences.setPhotoOutputPrefix(next) }
    }

    fun setKeepOriginalPhoto(v: Boolean) {
        viewModelScope.launch { preferences.setKeepOriginalPhoto(v) }
    }

    // --- Storage, Artist Artworks & Equalizer ---
    fun setSkipSmallSavings(v: Boolean) {
        viewModelScope.launch { preferences.setSkipSmallSavings(v) }
    }

    fun setAutoScanOnLaunch(v: Boolean) {
        viewModelScope.launch { preferences.setAutoScanOnLaunch(v) }
    }

    fun setAutoDownloadArtistImages(v: Boolean) {
        viewModelScope.launch {
            preferences.setAutoDownloadArtistImages(v)
            if (v) {
                val names = allTracks.value.map { it.artist }.distinct()
                artistArtworkManager.prefetchMissingArtistImages(names, autoDownloadEnabled = true)
            }
        }
    }

    fun prefetchArtistImages(artistNames: List<String>) {
        viewModelScope.launch {
            artistArtworkManager.prefetchMissingArtistImages(
                artistNames = artistNames,
                autoDownloadEnabled = settings.value.autoDownloadArtistImages
            )
        }
    }

    fun saveManualArtistImage(artistName: String, imageUri: Uri) {
        viewModelScope.launch {
            val result = artistArtworkManager.saveManualArtistImage(artistName, imageUri)
            result.onSuccess {
                showStatus("Updated portrait for $artistName")
            }.onFailure { err ->
                showStatus("Could not save artist image: ${err.message}")
            }
        }
    }

    private fun updateEqualizerState(transform: (EqualizerState) -> EqualizerState) {
        val next = transform(settings.value.toEqualizerState())
        playbackController.applyEqualizerState(next)
        viewModelScope.launch { preferences.saveEqualizerState(next) }
    }

    fun setEqEnabled(enabled: Boolean) {
        updateEqualizerState { it.copy(enabled = enabled) }
    }

    fun selectEqPreset(preset: EqualizerPreset) {
        updateEqualizerState { current ->
            if (preset == EqualizerPreset.CUSTOM) {
                current.copy(preset = EqualizerPreset.CUSTOM)
            } else {
                current.copy(
                    preset = preset,
                    bandLevelsDb = preset.bandLevelsDb,
                    autoEqProfileName = ""
                )
            }
        }
    }

    fun applyAutoEqProfile(profile: AutoEqProfile) {
        val label = "${profile.brand} ${profile.model}".trim()
        updateEqualizerState { current ->
            current.copy(
                enabled = true,
                preset = EqualizerPreset.CUSTOM,
                bandLevelsDb = EqualizerSpec.normalizeBands(profile.bandLevelsDb),
                autoEqProfileName = label
            )
        }
        showStatus("Applied AutoEq curve: $label")
    }

    fun clearAutoEqProfile() {
        updateEqualizerState { current ->
            current.copy(autoEqProfileName = "")
        }
    }

    fun setEqReverbWetPercent(wetPercent: Int) {
        updateEqualizerState { current ->
            current.copy(reverbWetPercent = wetPercent.coerceIn(0, 100))
        }
    }

    fun applyAudioRemixPreset(preset: AudioRemixPreset) {
        viewModelScope.launch { preferences.setAudioRemixPreset(preset) }
        playbackController.setPlaybackSpeed(preset.speed)
        playbackController.setPlaybackPitch(preset.pitch)
        updateEqualizerState { current ->
            current.copy(
                enabled = if (preset == AudioRemixPreset.NONE) current.enabled else true,
                preset = preset.eqPreset,
                bandLevelsDb = preset.eqPreset.bandLevelsDb,
                bassBoostEnabled = if (preset == AudioRemixPreset.BASS_BOOST) true else current.bassBoostEnabled,
                bassBoostStrength = if (preset == AudioRemixPreset.BASS_BOOST) 650 else current.bassBoostStrength,
                reverbWetPercent = preset.defaultReverbWetPercent,
                autoEqProfileName = if (preset == AudioRemixPreset.NONE) current.autoEqProfileName else ""
            )
        }
        showStatus("Remix mode: ${preset.label}")
    }

    fun setEqBandDb(bandIndex: Int, db: Float) {
        if (bandIndex !in 0 until EqualizerSpec.BAND_COUNT) return
        updateEqualizerState { current ->
            val updated = current.bandLevelsDb.toMutableList()
            while (updated.size < EqualizerSpec.BAND_COUNT) updated.add(0f)
            updated[bandIndex] = db.coerceIn(EqualizerSpec.MIN_DB, EqualizerSpec.MAX_DB)
            current.copy(
                preset = EqualizerPreset.CUSTOM,
                bandLevelsDb = updated,
                autoEqProfileName = ""
            )
        }
    }

    fun setEqAllBands(bands: List<Float>) {
        val normalized = EqualizerSpec.normalizeBands(bands)
        updateEqualizerState { current ->
            current.copy(
                enabled = true,
                preset = EqualizerPreset.CUSTOM,
                bandLevelsDb = normalized,
                autoEqProfileName = ""
            )
        }
    }

    fun setEqBassBoostEnabled(enabled: Boolean) {
        updateEqualizerState { it.copy(bassBoostEnabled = enabled) }
    }

    fun setEqBassBoostStrength(strength: Int) {
        updateEqualizerState { it.copy(bassBoostStrength = strength.coerceIn(0, 1000)) }
    }

    fun setEqVirtualizerEnabled(enabled: Boolean) {
        updateEqualizerState { it.copy(virtualizerEnabled = enabled) }
    }

    fun setEqVirtualizerStrength(strength: Int) {
        updateEqualizerState { it.copy(virtualizerStrength = strength.coerceIn(0, 1000)) }
    }

    fun resetEqualizerFlat() {
        viewModelScope.launch { preferences.setAudioRemixPreset(AudioRemixPreset.NONE) }
        playbackController.setPlaybackSpeed(1.0f)
        playbackController.setPlaybackPitch(1.0f)
        updateEqualizerState { current ->
            current.copy(
                preset = EqualizerPreset.FLAT,
                bandLevelsDb = EqualizerPreset.FLAT.bandLevelsDb,
                bassBoostEnabled = false,
                bassBoostStrength = 0,
                virtualizerEnabled = false,
                virtualizerStrength = 0,
                reverbWetPercent = 0,
                autoEqProfileName = ""
            )
        }
    }

    fun setCacheLimit(limit: CacheLimitPref) {
        viewModelScope.launch { preferences.setCacheLimit(limit) }
    }

    fun cycleCacheLimit() {
        val next = nextEnum(settings.value.cacheLimit, CacheLimitPref.entries)
        viewModelScope.launch { preferences.setCacheLimit(next) }
    }

    fun clearConversionHistory() {
        viewModelScope.launch {
            repository.clearConversionHistory()
            showStatus("Conversion history cleared")
        }
    }

    fun resetAllSettings() {
        viewModelScope.launch {
            preferences.resetAllSettings()
            playbackController.setPlaybackSpeed(1.0f)
            playbackController.applyAudioEngineSettings(skipSilence = false, pauseOnHeadsetDisconnect = true)
            playbackController.applyEqualizerState(EqualizerState())
            showStatus("All settings restored to defaults")
        }
    }

    fun exportBackupJsonToUri(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val s = settings.value
                val historyTracks = allTracks.value.filter { it.playCount > 0 || it.isLiked }
                val root = org.json.JSONObject().apply {
                    put("app", "OneCraft")
                    put("schemaVersion", 1)
                    put("exportedAtMs", System.currentTimeMillis())
                    put("settings", org.json.JSONObject().apply {
                        put("themeMode", s.themeMode.name)
                        put("pureBlackAmoled", s.pureBlackAmoled)
                        put("paletteStyle", s.paletteStyle)
                        put("miniPlayerTint", s.miniPlayerTint)
                        put("materialLook", s.materialLook)
                        put("reduceDynamicBlur", s.reduceDynamicBlur)
                        put("reduceAnimation", s.reduceAnimation)
                        put("disableBlendEffects", s.disableBlendEffects)
                        put("liquidGlass", s.liquidGlass)
                        put("glassMode", s.glassMode.name)
                        put("springMotion", s.springMotion.name)
                        put("adaptiveGlassLuminance", s.adaptiveGlassLuminance)
                        put("glassHapticsEnabled", s.glassHapticsEnabled)
                        put("fullBleedPlayer", s.fullBleedPlayer)
                        put("showTotalDuration", s.showTotalDuration)
                        put("blurUnfocusedLyrics", s.blurUnfocusedLyrics)
                        put("highPerformanceMode", s.highPerformanceMode)
                        put("outputPrecision32Bit", s.outputPrecision32Bit)
                        put("crossfade", s.crossfade.name)
                        put("skipSilence", s.skipSilence)
                        put("fadeOutBeforePausing", s.fadeOutBeforePausing)
                        put("normalizeVolume", s.normalizeVolume)
                        put("wifiOnlyDownloads", s.wifiOnlyDownloads)
                        put("filterNonMusicAudio", s.filterNonMusicAudio)
                        put("eqEnabled", s.eqEnabled)
                        put("eqBalance", s.eqBalance.toDouble())
                    })
                    val historyArr = org.json.JSONArray()
                    historyTracks.forEach { t ->
                        historyArr.put(org.json.JSONObject().apply {
                            put("id", t.id)
                            put("title", t.title)
                            put("artist", t.artist)
                            put("playCount", t.playCount)
                            put("isLiked", t.isLiked)
                            put("lastPlayedAt", t.lastPlayedAt)
                        })
                    }
                    put("listeningHistory", historyArr)
                }
                getApplication<Application>().contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(root.toString(2).toByteArray(Charsets.UTF_8))
                } ?: error("Unable to open destination file")
            }.onSuccess {
                showStatus("Backup exported as JSON")
            }.onFailure { err ->
                showStatus("Export failed: ${err.message ?: "unknown error"}")
            }
        }
    }

    fun importBackupJsonFromUri(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val raw = getApplication<Application>().contentResolver.openInputStream(uri)?.use {
                    it.bufferedReader(Charsets.UTF_8).readText()
                } ?: error("Unable to read backup file")
                val root = org.json.JSONObject(raw)
                val sObj = root.optJSONObject("settings")
                if (sObj != null) {
                    sObj.optString("themeMode").takeIf { it.isNotBlank() }?.let { rawMode ->
                        runCatching { ThemeModePref.valueOf(rawMode) }.getOrNull()?.let {
                            preferences.setThemeMode(it)
                        }
                    }
                    if (sObj.has("pureBlackAmoled")) preferences.setPureBlackAmoled(sObj.optBoolean("pureBlackAmoled", true))
                    sObj.optString("paletteStyle").takeIf { it.isNotBlank() }?.let { preferences.setPaletteStyle(it) }
                    if (sObj.has("miniPlayerTint")) preferences.setMiniPlayerTint(sObj.optBoolean("miniPlayerTint", true))
                    if (sObj.has("materialLook")) preferences.setMaterialLook(sObj.optBoolean("materialLook", false))
                    if (sObj.has("reduceDynamicBlur")) preferences.setReduceDynamicBlur(sObj.optBoolean("reduceDynamicBlur", false))
                    if (sObj.has("reduceAnimation")) preferences.setReduceAnimation(sObj.optBoolean("reduceAnimation", false))
                    if (sObj.has("disableBlendEffects")) preferences.setDisableBlendEffects(sObj.optBoolean("disableBlendEffects", false))
                    if (sObj.has("liquidGlass")) preferences.setLiquidGlass(sObj.optBoolean("liquidGlass", true))
                    sObj.optString("glassMode").takeIf { it.isNotBlank() }?.let { rawGlass ->
                        runCatching { GlassModePref.valueOf(rawGlass) }.getOrNull()?.let {
                            preferences.setGlassMode(it)
                        }
                    }
                    sObj.optString("springMotion").takeIf { it.isNotBlank() }?.let { rawSpring ->
                        runCatching { SpringMotionPref.valueOf(rawSpring) }.getOrNull()?.let {
                            preferences.setSpringMotion(it)
                        }
                    }
                    if (sObj.has("adaptiveGlassLuminance")) preferences.setAdaptiveGlassLuminance(sObj.optBoolean("adaptiveGlassLuminance", true))
                    if (sObj.has("glassHapticsEnabled")) preferences.setGlassHapticsEnabled(sObj.optBoolean("glassHapticsEnabled", true))
                    if (sObj.has("fullBleedPlayer")) preferences.setFullBleedPlayer(sObj.optBoolean("fullBleedPlayer", true))
                    if (sObj.has("showTotalDuration")) preferences.setShowTotalDuration(sObj.optBoolean("showTotalDuration", false))
                    if (sObj.has("blurUnfocusedLyrics")) preferences.setBlurUnfocusedLyrics(sObj.optBoolean("blurUnfocusedLyrics", true))
                    if (sObj.has("highPerformanceMode")) preferences.setHighPerformanceMode(sObj.optBoolean("highPerformanceMode", false))
                    if (sObj.has("outputPrecision32Bit")) preferences.setOutputPrecision32Bit(sObj.optBoolean("outputPrecision32Bit", false))
                    sObj.optString("crossfade").takeIf { it.isNotBlank() }?.let { rawCf ->
                        runCatching { CrossfadePref.valueOf(rawCf) }.getOrNull()?.let {
                            preferences.setCrossfade(it)
                        }
                    }
                    if (sObj.has("skipSilence")) preferences.setSkipSilence(sObj.optBoolean("skipSilence", false))
                    if (sObj.has("fadeOutBeforePausing")) preferences.setFadeOutBeforePausing(sObj.optBoolean("fadeOutBeforePausing", true))
                    if (sObj.has("normalizeVolume")) preferences.setNormalizeVolume(sObj.optBoolean("normalizeVolume", true))
                    if (sObj.has("wifiOnlyDownloads")) preferences.setWifiOnlyDownloads(sObj.optBoolean("wifiOnlyDownloads", false))
                    if (sObj.has("filterNonMusicAudio")) preferences.setFilterNonMusicAudio(sObj.optBoolean("filterNonMusicAudio", true))
                    if (sObj.has("eqBalance")) preferences.setEqBalance(sObj.optDouble("eqBalance", 0.0).toFloat())
                }
            }.onSuccess {
                showStatus("Settings & backup restored")
            }.onFailure { err ->
                showStatus("Import failed: ${err.message ?: "invalid JSON"}")
            }
        }
    }

    private fun <T> nextEnum(current: T, entries: List<T>): T =
        entries[(entries.indexOf(current) + 1) % entries.size]

    // --- Playback & Media Actions ---
    fun playTrack(track: MediaTrack, queue: List<MediaTrack> = allTracks.value) {
        val s = settings.value
        val activeQueue = if (s.excludeExplicit) queue.filterNot { it.title.contains("explicit", ignoreCase = true) }.ifEmpty { queue } else queue
        playbackController.playTrack(track, activeQueue)
        if (kotlin.math.abs(playbackState.value.playbackSpeed - s.defaultSpeed) > 0.01f) {
            playbackController.setPlaybackSpeed(s.defaultSpeed)
        }
        if (track.mediaType == MediaType.VIDEO) {
            _uiState.update { it.copy(isPlayerExpanded = true) }
        } else {
            _uiState.update { it.copy(isFullScreenVideo = false) }
        }
    }

    fun dismissPlayback() {
        _uiState.update {
            it.copy(
                isPlayerExpanded = false,
                isFullScreenVideo = false
            )
        }
        playbackController.dismissPlayback()
    }

    fun playNextInQueue(track: MediaTrack) {
        playbackController.playNextInQueue(track)
        showStatus("Queued \"${track.title}\" next")
    }

    fun toggleLike(track: MediaTrack) {
        viewModelScope.launch {
            repository.toggleLike(track.id)
            playbackController.updateCurrentTrackMetadata(track.copy(isLiked = !track.isLiked))
        }
    }

    fun openDownloadSheet(initialUrl: String = "") {
        _uiState.update { it.copy(downloadSheetUrl = initialUrl) }
    }

    fun dismissDownloadSheet() {
        _uiState.update { it.copy(downloadSheetUrl = null) }
    }

    fun startDownload(
        url: String,
        customTitle: String?,
        preset: DownloadFormatPreset,
        customCommandFlags: String? = null,
        preferredCodecOverride: VideoCodecPreference? = null,
        videoContainerOverride: VideoContainerOption? = null,
        mp3BitrateOverride: Mp3BitrateOption? = null
    ) {
        val urlRegex = Regex("""https?://[^\s<>"']+""")
        val urls = url.lines()
            .mapNotNull { line -> urlRegex.find(line.trim())?.value ?: line.trim().takeIf { it.isNotBlank() } }
            .filter { it.isNotBlank() }
        if (urls.isEmpty()) {
            showStatus("Enter a valid http:// or https:// media URL")
            return
        }
        val s = settings.value
        val activeCodec = preferredCodecOverride ?: s.preferredDownloadCodec
        val activeContainer = videoContainerOverride ?: when (s.downloadVideoContainer) {
            VideoContainerPref.MKV -> VideoContainerOption.MKV
            VideoContainerPref.WEBM -> VideoContainerOption.WEBM
            VideoContainerPref.MP4 -> VideoContainerOption.MP4
        }
        val activeMp3Bitrate = mp3BitrateOverride ?: s.mp3Bitrate

        var startedCount = 0
        var lastError: String? = null
        urls.forEachIndexed { idx, singleUrl ->
            val titleForItem = if (urls.size == 1) customTitle else customTitle?.let { "${it}_${idx + 1}" }
            val maxHeight = if (preset.isVideo) {
                MediaDownloadManager.defaultHeightForPreset(preset)
            } else {
                s.downloadVideoResolution.heightPx
            }
            val result = downloadManager.enqueueDownload(
                rawUrl = singleUrl,
                customTitle = titleForItem,
                preset = preset,
                maxVideoHeightPx = maxHeight,
                wifiOnly = s.wifiOnlyDownloads,
                restrictFilenames = s.restrictFilenames,
                splitSubfolders = s.splitSubfolders,
                filenameTemplate = s.filenameTemplate,
                preferredVideoFormat = s.preferredVideoFormat,
                preferredCodec = activeCodec,
                videoContainer = activeContainer,
                audioFormat = s.downloadAudioFormat,
                mp3Bitrate = activeMp3Bitrate,
                embedMetadata = s.embedDownloadMetadata,
                embedSubtitles = s.embedSubtitles,
                saveThumbnail = s.saveDownloadThumbnail,
                customCommandFlags = customCommandFlags,
                autoImportToLibrary = s.autoImportDownloads,
                onCompleted = { title ->
                    viewModelScope.launch { showStatus("Downloaded: $title") }
                },
                onError = { msg ->
                    com.tanmaydatta.onecraft.OneCraftApplication.appendErrorLog(
                        getApplication(),
                        "MediaDownload",
                        "Download error for $singleUrl: $msg"
                    )
                    viewModelScope.launch { showStatus(msg) }
                }
            )
            result.onSuccess { startedCount++ }.onFailure { lastError = it.message }
        }
        if (startedCount > 0) {
            _uiState.update { it.copy(downloadSheetUrl = null) }
            showStatus(
                if (startedCount == 1) "Started background download (NewPipe • yt-dlp • Media3)"
                else "Queued $startedCount background downloads"
            )
        } else {
            showStatus(lastError ?: "Failed to start download")
        }
    }

    fun retryDownload(task: com.tanmaydatta.onecraft.data.model.DownloadTaskUi) {
        if (task.status == JobStatus.PAUSED) {
            downloadManager.resumeTask(task.id)
        } else {
            downloadManager.dismissTask(task.id)
            startDownload(task.url, null, task.preset)
        }
    }

    fun pauseDownload(taskId: String) {
        downloadManager.pauseTask(taskId)
    }

    fun resumeDownload(taskId: String) {
        downloadManager.resumeTask(taskId)
    }

    fun pauseAllDownloads() {
        downloadManager.pauseAll()
        showStatus("Paused active downloads")
    }

    fun resumeAllDownloads() {
        downloadManager.resumeAll()
        showStatus("Resumed paused downloads")
    }

    fun dismissDownload(taskId: String) {
        downloadManager.dismissTask(taskId)
    }

    fun openPhotoConverter() {
        _uiState.update { it.copy(showPhotoConverterSheet = true) }
    }

    fun openVideoConverter(uri: Uri? = null, title: String? = null) {
        _uiState.update {
            it.copy(
                showVideoConverterSheet = true,
                preselectedConverterUri = uri,
                preselectedConverterTitle = title,
                inspectedVideoMetrics = null
            )
        }
        if (uri != null) inspectVideoForSheet(uri)
    }

    fun inspectVideoForSheet(uri: Uri) {
        viewModelScope.launch {
            val metrics = converterEngine.inspectVideoMetrics(uri)
            _uiState.update { it.copy(inspectedVideoMetrics = metrics) }
        }
    }

    fun openAudioExtractor(uri: Uri? = null, title: String? = null) {
        _uiState.update {
            it.copy(
                showAudioExtractorSheet = true,
                preselectedConverterUri = uri,
                preselectedConverterTitle = title
            )
        }
    }

    fun dismissConverterSheets() {
        _uiState.update {
            it.copy(
                showPhotoConverterSheet = false,
                showVideoConverterSheet = false,
                showAudioExtractorSheet = false,
                preselectedConverterUri = null,
                preselectedConverterTitle = null,
                inspectedVideoMetrics = null
            )
        }
    }

    fun startPhotoBatchConvert(
        uris: List<Uri>,
        format: PhotoTargetFormat,
        quality: Int,
        scalePercent: Int,
        skipIfNotSmaller: Boolean
    ) {
        if (uris.isEmpty()) return
        dismissConverterSheets()
        showStatus("Converting ${uris.size} photo(s) to ${format.label}...")
        val prefix = settings.value.photoOutputPrefix.prefix
        viewModelScope.launch {
            converterEngine.batchCompressPhotos(uris, format, quality, scalePercent, skipIfNotSmaller, prefix)
            showStatus("Saved converted photo(s) to Pictures/OneCraft")
        }
    }

    fun startVideoCompress(
        uri: Uri,
        preset: VideoCompressionPreset,
        codec: VideoCodecOption,
        container: VideoContainerOption = settings.value.defaultVideoContainer,
        bitrateMbps: Float,
        skipIfNotSmaller: Boolean,
        removeAudio: Boolean = settings.value.stripVideoAudioByDefault,
        remuxOnly: Boolean = false,
        targetFps: Int = 0,
        rotationDeg: Int = 0,
        trimStartMs: Long = 0L,
        trimEndMs: Long = 0L,
        dismissOnStart: Boolean = true
    ) {
        if (dismissOnStart) dismissConverterSheets()
        val label = if (remuxOnly) {
            "Remuxing container to ${container.ext.uppercase()}..."
        } else {
            "Converting video (${preset.heightPx}p ${codec.shortBadge} -> ${container.ext.uppercase()})..."
        }
        showStatus(label)
        viewModelScope.launch {
            converterEngine.compressVideo(
                uri = uri,
                preset = preset,
                codec = codec,
                container = container,
                bitrateMbps = bitrateMbps,
                skipIfNotSmaller = skipIfNotSmaller,
                removeAudio = removeAudio,
                remuxOnly = remuxOnly,
                targetFps = targetFps,
                rotationDeg = rotationDeg,
                trimStartMs = trimStartMs,
                trimEndMs = trimEndMs
            )
            showStatus("Video export finished — see Library > Exported")
        }
    }

    fun cancelConversionJob(jobId: String) {
        converterEngine.cancelActiveJob(jobId)
        showStatus("Conversion cancelled")
    }

    fun startAudioExtract(
        uri: Uri,
        customTitle: String? = null,
        targetFormat: AudioTargetFormat = AudioTargetFormat.OPUS,
        mp3Bitrate: Mp3BitrateOption = settings.value.mp3Bitrate
    ) {
        dismissConverterSheets()
        showStatus("Converting / extracting ${targetFormat.label} audio...")
        viewModelScope.launch {
            converterEngine.extractAudioFromVideo(
                uri = uri,
                customTitle = customTitle,
                targetFormat = targetFormat,
                mp3Bitrate = mp3Bitrate
            )
            showStatus("${targetFormat.ext.uppercase()} audio exported to Library > Exported")
        }
    }

    fun retryFailedConversions() {
        val failed = conversionJobs.value.filter { it.status == JobStatus.FAILED }
        if (failed.isEmpty()) {
            showStatus("No failed conversion jobs to retry")
            return
        }
        val s = settings.value
        showStatus("Retrying ${failed.size} failed conversion job(s)...")
        viewModelScope.launch {
            failed.forEach { job ->
                val uriStr = job.inputUriString ?: return@forEach
                val uri = Uri.parse(uriStr)
                repository.deleteConversionJob(job.id)
                when (job.type) {
                    ConversionType.PHOTO_COMPRESS -> {
                        val fmt = PhotoTargetFormat.entries.firstOrNull {
                            job.title.contains(it.label, ignoreCase = true) ||
                                job.detailLabel.contains(it.label, ignoreCase = true)
                        } ?: s.defaultPhotoFormat
                        converterEngine.batchCompressPhotos(
                            uris = listOf(uri),
                            format = fmt,
                            quality = s.defaultPhotoQuality,
                            scalePercent = s.defaultPhotoScalePercent,
                            skipIfNotSmaller = s.skipSmallCompressionSavings,
                            filenamePrefix = s.photoOutputPrefix.prefix
                        )
                    }
                    ConversionType.VIDEO_COMPRESS -> {
                        val codec = VideoCodecOption.entries.firstOrNull {
                            job.detailLabel.contains(it.shortBadge, ignoreCase = true)
                        } ?: s.defaultVideoCodec
                        val container = VideoContainerOption.entries.firstOrNull {
                            job.detailLabel.contains(it.ext, ignoreCase = true)
                        } ?: s.defaultVideoContainer
                        converterEngine.compressVideo(
                            uri = uri,
                            preset = s.defaultVideoPreset,
                            codec = codec,
                            container = container,
                            bitrateMbps = s.defaultVideoBitrateMbps,
                            skipIfNotSmaller = s.skipSmallCompressionSavings,
                            removeAudio = s.stripVideoAudioByDefault,
                            remuxOnly = job.detailLabel.contains("Remux", ignoreCase = true)
                        )
                    }
                    ConversionType.AUDIO_EXTRACT -> {
                        val fmt = AudioTargetFormat.entries.firstOrNull {
                            job.title.endsWith("-> ${it.ext.uppercase()}", ignoreCase = true) ||
                                job.detailLabel.contains(it.ext, ignoreCase = true)
                        } ?: AudioTargetFormat.OPUS
                        val rawTitle = job.title.substringBefore(" -> ").takeIf { it.isNotBlank() }
                        converterEngine.extractAudioFromVideo(
                            uri = uri,
                            customTitle = rawTitle,
                            targetFormat = fmt,
                            mp3Bitrate = s.mp3Bitrate
                        )
                    }
                }
            }
        }
    }

    fun clearFinishedConversions() {
        viewModelScope.launch {
            repository.clearFinishedConversionJobs()
            showStatus("Cleared finished conversion jobs")
        }
    }

    fun openPlaylistPickerForTrack(track: MediaTrack) {
        _uiState.update { it.copy(trackForPlaylistDialog = track) }
    }

    fun dismissPlaylistPicker() {
        _uiState.update { it.copy(trackForPlaylistDialog = null) }
    }

    fun openCreatePlaylistDialog() {
        _uiState.update { it.copy(showCreatePlaylistDialog = true) }
    }

    fun dismissCreatePlaylistDialog() {
        _uiState.update { it.copy(showCreatePlaylistDialog = false) }
    }

    fun openCreatePlaylistEditor() {
        _uiState.update { it.copy(showPlaylistEditorSheet = true, editingPlaylist = null) }
    }

    fun openEditPlaylistEditor(playlist: PlaylistUi) {
        _uiState.update { it.copy(showPlaylistEditorSheet = true, editingPlaylist = playlist) }
    }

    fun dismissPlaylistEditor() {
        _uiState.update { it.copy(showPlaylistEditorSheet = false, editingPlaylist = null) }
    }

    fun savePlaylistEditor(playlistId: Long?, name: String, orderedTrackIds: List<String>) {
        val cleanName = name.trim().ifEmpty { "My Playlist" }
        viewModelScope.launch {
            if (playlistId == null) {
                val createdId = repository.createPlaylistWithTracks(cleanName, orderedTrackIds)
                _uiState.update {
                    it.copy(
                        showPlaylistEditorSheet = false,
                        editingPlaylist = null,
                        selectedPlaylistId = createdId
                    )
                }
                showStatus("Created playlist \"$cleanName\" (${orderedTrackIds.size} items)")
            } else {
                repository.updatePlaylist(playlistId, cleanName, orderedTrackIds)
                _uiState.update {
                    it.copy(
                        showPlaylistEditorSheet = false,
                        editingPlaylist = null
                    )
                }
                showStatus("Saved changes to \"$cleanName\"")
            }
        }
    }

    fun removeTrackFromPlaylist(playlistId: Long, track: MediaTrack) {
        viewModelScope.launch {
            repository.removeTrackFromPlaylist(playlistId, track.id)
            showStatus("Removed \"${track.title}\" from playlist")
        }
    }

    fun deletePlaylist(playlist: PlaylistUi) {
        viewModelScope.launch {
            repository.deletePlaylist(playlist.id)
            _uiState.update { state ->
                state.copy(
                    showPlaylistEditorSheet = false,
                    editingPlaylist = null,
                    selectedPlaylistId = if (state.selectedPlaylistId == playlist.id) null else state.selectedPlaylistId
                )
            }
            showStatus("Deleted playlist \"${playlist.name}\"")
        }
    }

    fun createPlaylist(name: String, initialTrackId: String? = null) {
        viewModelScope.launch {
            repository.createPlaylist(name, initialTrackId)
            _uiState.update { it.copy(showCreatePlaylistDialog = false, trackForPlaylistDialog = null) }
            showStatus("Playlist \"$name\" created")
        }
    }

    fun addTrackToPlaylist(playlistId: Long, track: MediaTrack) {
        viewModelScope.launch {
            repository.addTrackToPlaylist(playlistId, track.id)
            _uiState.update { it.copy(trackForPlaylistDialog = null) }
            showStatus("Added \"${track.title}\" to playlist")
        }
    }

    fun loadLyricsForTrack(track: MediaTrack, forceRefresh: Boolean = false) {
        if (!forceRefresh && _lyricsState.value.trackId == track.id && _lyricsState.value.results.isNotEmpty()) {
            return
        }
        lyricsJob?.cancel()
        val ordered = listOf(LyricsProvider.EMBEDDED, LyricsProvider.LRCLIB, LyricsProvider.GENIUS)
        val initialProvider = ordered.first()
        _lyricsState.value = LyricsUiState(
            trackId = track.id,
            activeProvider = initialProvider,
            isLoading = true,
            customQueryTitle = track.title,
            customQueryArtist = track.artist.takeUnless { it.equals("<unknown>", true) }.orEmpty()
        )
        lyricsJob = viewModelScope.launch {
            var foundAny = false
            for (provider in ordered) {
                val res = lyricsRepository.fetchFromProvider(
                    track = track,
                    provider = provider,
                    bypassCache = forceRefresh
                )
                if (res != null && res.hasLyrics) {
                    if (provider == LyricsProvider.LRCLIB) {
                        val rawToCache = if (res.isSynced && res.lines.isNotEmpty()) {
                            res.lines.joinToString("\n") { line ->
                                val totalSec = (line.timeMs / 1000L).coerceAtLeast(0L)
                                val min = totalSec / 60L
                                val sec = totalSec % 60L
                                val cs = ((line.timeMs % 1000L) / 10L).coerceIn(0L, 99L)
                                String.format(java.util.Locale.US, "[%02d:%02d.%02d]%s", min, sec, cs, line.text)
                            }
                        } else {
                            res.plainText
                        }
                        repository.cacheTrackLyrics(track.id, rawToCache)
                    }
                    _lyricsState.update { state ->
                        if (state.trackId != track.id) state
                        else state.copy(
                            activeProvider = if (!foundAny) provider else state.activeProvider,
                            results = state.results + (provider to res),
                            isLoading = false,
                            errorMessage = null
                        )
                    }
                    foundAny = true
                    if (res.isSynced) break
                }
            }
            if (!foundAny) {
                _lyricsState.update { state ->
                    if (state.trackId != track.id) state
                    else state.copy(
                        isLoading = false,
                        errorMessage = "No lyrics found on LrcLib, Genius, or embedded tags."
                    )
                }
            }
        }
    }

    fun selectLyricsProvider(provider: LyricsProvider, track: MediaTrack) {
        val current = _lyricsState.value
        val cached = current.results[provider]
        if (current.trackId == track.id && cached != null) {
            _lyricsState.update { it.copy(activeProvider = provider, isLoading = false, errorMessage = null) }
            return
        }
        lyricsJob?.cancel()
        _lyricsState.update {
            it.copy(
                trackId = track.id,
                activeProvider = provider,
                isLoading = true,
                errorMessage = null
            )
        }
        lyricsJob = viewModelScope.launch {
            val res = lyricsRepository.fetchFromProvider(
                track = track,
                provider = provider,
                titleOverride = _lyricsState.value.customQueryTitle.takeIf { it.isNotBlank() },
                artistOverride = _lyricsState.value.customQueryArtist.takeIf { it.isNotBlank() }
            )
            _lyricsState.update { state ->
                if (state.trackId != track.id) state
                else if (res != null && res.hasLyrics) {
                    state.copy(
                        activeProvider = provider,
                        results = state.results + (provider to res),
                        isLoading = false,
                        errorMessage = null
                    )
                } else {
                    state.copy(
                        activeProvider = provider,
                        isLoading = false,
                        errorMessage = "No ${provider.label} lyrics matched \"${track.title}\"."
                    )
                }
            }
        }
    }

    fun searchLyricsManually(
        track: MediaTrack,
        title: String,
        artist: String,
        provider: LyricsProvider = _lyricsState.value.activeProvider
    ) {
        val cleanTitle = title.trim()
        val cleanArtist = artist.trim()
        if (cleanTitle.isEmpty()) return
        lyricsJob?.cancel()
        _lyricsState.update {
            it.copy(
                trackId = track.id,
                activeProvider = provider,
                isLoading = true,
                customQueryTitle = cleanTitle,
                customQueryArtist = cleanArtist,
                errorMessage = null
            )
        }
        lyricsJob = viewModelScope.launch {
            val res = lyricsRepository.fetchFromProvider(
                track = track,
                provider = provider,
                titleOverride = cleanTitle,
                artistOverride = cleanArtist,
                bypassCache = true
            )
            _lyricsState.update { state ->
                if (state.trackId != track.id) state
                else if (res != null && res.hasLyrics) {
                    state.copy(
                        activeProvider = provider,
                        results = state.results + (provider to res),
                        isLoading = false,
                        errorMessage = null
                    )
                } else {
                    state.copy(
                        isLoading = false,
                        errorMessage = "No ${provider.label} match for \"$cleanTitle\"."
                    )
                }
            }
        }
    }

    fun adjustLyricsOffset(deltaMs: Long) {
        _lyricsState.update { state ->
            state.copy(syncOffsetMs = (state.syncOffsetMs + deltaMs).coerceIn(-3000L, 3000L))
        }
    }

    fun resetLyricsOffset() {
        _lyricsState.update { it.copy(syncOffsetMs = 0L) }
    }

    fun moveQueueItem(fromIndex: Int, toIndex: Int) {
        playbackController.moveQueueItem(fromIndex, toIndex)
    }

    fun removeQueueItems(indices: Set<Int>) {
        playbackController.removeQueueItems(indices)
    }

    fun clearQueue() {
        playbackController.clearQueue(keepCurrent = true)
        showStatus("Cleared upcoming queue")
    }

    fun setAutoPlaySimilar(enabled: Boolean) {
        viewModelScope.launch { preferences.setAutoPlaySimilar(enabled) }
    }

    private fun handleQueueEndedAutoPlay() {
        if (!settings.value.autoPlaySimilar) return
        val current = playbackState.value.currentTrack ?: return
        val existingIds = playbackState.value.queue.map { it.id }.toSet()
        val candidates = allTracks.value.filter { it.id !in existingIds && it.mediaType == current.mediaType }
        if (candidates.isEmpty()) return
        val prioritized = candidates.sortedByDescending { candidate ->
            var score = 0
            if (candidate.artist.equals(current.artist, ignoreCase = true)) score += 4
            if (candidate.album.equals(current.album, ignoreCase = true)) score += 2
            if (candidate.moodTag.isNotBlank() && candidate.moodTag.equals(current.moodTag, ignoreCase = true)) score += 3
            if (candidate.genre.isNotBlank() && candidate.genre.equals(current.genre, ignoreCase = true)) score += 2
            score
        }.take(6)
        if (prioritized.isNotEmpty()) {
            playbackController.appendTracksToQueue(prioritized, autoStartIfEnded = true)
            showStatus("AutoPlay queued ${prioritized.size} similar tracks")
        }
    }

    // --- Sleep Timer ---
    fun setSleepTimerMinutes(minutes: Int) {
        val clamped = minutes.coerceIn(1, 360)
        sleepTimerJob?.cancel()
        playbackController.setPauseAtEndOfTrack(false)
        val totalMs = clamped * 60_000L
        _uiState.update { it.copy(sleepTimerRemainingMs = totalMs, sleepTimerEndOfTrack = false) }
        showStatus("Sleep timer set for ${clamped}m")
        sleepTimerJob = viewModelScope.launch {
            var remaining = totalMs
            while (remaining > 0L) {
                kotlinx.coroutines.delay(1000L)
                remaining = (remaining - 1000L).coerceAtLeast(0L)
                _uiState.update { it.copy(sleepTimerRemainingMs = remaining) }
            }
            playbackController.pause()
            _uiState.update { it.copy(sleepTimerRemainingMs = 0L, sleepTimerEndOfTrack = false) }
            showStatus("Sleep timer ended — playback paused")
        }
    }

    fun setSleepTimerEndOfTrack() {
        sleepTimerJob?.cancel()
        sleepTimerJob = null
        playbackController.setPauseAtEndOfTrack(true)
        _uiState.update { it.copy(sleepTimerRemainingMs = 0L, sleepTimerEndOfTrack = true) }
        showStatus("Playback will pause after this track")
    }

    fun cancelSleepTimer() {
        sleepTimerJob?.cancel()
        sleepTimerJob = null
        playbackController.setPauseAtEndOfTrack(false)
        _uiState.update { it.copy(sleepTimerRemainingMs = 0L, sleepTimerEndOfTrack = false) }
        showStatus("Sleep timer cancelled")
    }

    // --- Folder Exclude Filter ---
    fun toggleExcludedFolder(folderPath: String) {
        val current = settings.value.excludedFolders
        val updated = if (folderPath in current) current - folderPath else current + folderPath
        viewModelScope.launch {
            preferences.setExcludedFolders(updated)
            showStatus(
                if (folderPath in updated) "Excluded folder: $folderPath"
                else "Included folder: $folderPath"
            )
        }
    }

    // --- Granular Cache Telemetry & Cleaners ---
    fun refreshCacheSizes() {
        viewModelScope.launch(Dispatchers.IO) {
            val app = getApplication<Application>()
            val coilDir = File(app.cacheDir, "image_cache")
            val artistDir = File(app.filesDir, "artist_artwork")
            val artworkBytes = dirSizeBytes(coilDir) + dirSizeBytes(artistDir)

            val lyricsBytes = lyricsRepository.estimatedCacheSizeBytes()

            val updatesDir = File(app.cacheDir, "updates")
            val ytdlpDir = File(app.cacheDir, "ytdlp")
            val sharedDir = File(app.cacheDir, "shared")
            val tempBytes = dirSizeBytes(updatesDir) + dirSizeBytes(ytdlpDir) + dirSizeBytes(sharedDir) +
                (app.cacheDir.listFiles()?.filter { it.isFile }?.sumOf { it.length() } ?: 0L)

            _uiState.update {
                it.copy(
                    artworkCacheBytes = artworkBytes,
                    lyricsCacheBytes = lyricsBytes,
                    tempFilesBytes = tempBytes
                )
            }
        }
    }

    @OptIn(coil.annotation.ExperimentalCoilApi::class)
    fun clearArtworkCache() {
        viewModelScope.launch(Dispatchers.IO) {
            val app = getApplication<Application>()
            runCatching {
                coil.Coil.imageLoader(app).memoryCache?.clear()
                coil.Coil.imageLoader(app).diskCache?.clear()
            }
            runCatching { File(app.cacheDir, "image_cache").deleteRecursively() }
            runCatching { File(app.filesDir, "artist_artwork").deleteRecursively() }
            refreshCacheSizes()
            showStatus("Artwork cache cleared")
        }
    }

    fun clearLyricsCache() {
        viewModelScope.launch(Dispatchers.IO) {
            val count = lyricsRepository.clearCache()
            _lyricsState.update { it.copy(results = emptyMap()) }
            refreshCacheSizes()
            showStatus(if (count > 0) "Cleared $count cached lyrics entries" else "Lyrics cache is already empty")
        }
    }

    fun clearTempStudioFiles() {
        viewModelScope.launch(Dispatchers.IO) {
            val app = getApplication<Application>()
            runCatching { File(app.cacheDir, "updates").deleteRecursively() }
            runCatching { File(app.cacheDir, "ytdlp").deleteRecursively() }
            runCatching { File(app.cacheDir, "shared").deleteRecursively() }
            app.cacheDir.listFiles()?.forEach { file ->
                if (file.isFile) runCatching { file.delete() }
            }
            refreshCacheSizes()
            showStatus("Cleaned yt-dlp & Studio temporary files")
        }
    }

    private fun dirSizeBytes(dir: File): Long {
        if (!dir.exists()) return 0L
        return dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
    }

    private fun extractTrackFolder(track: MediaTrack): String {
        val explicitFolder = track.folderPath.trim().trimEnd('/')
        if (explicitFolder.isNotBlank()) return explicitFolder
        val uri = track.uriString
        if (uri.startsWith("file://")) {
            val parent = File(Uri.parse(uri).path.orEmpty()).parentFile
            return parent?.name ?: "Local"
        }
        val album = track.album.takeIf { it.isNotBlank() && !it.equals("<unknown>", true) }
        return when (track.source) {
            com.tanmaydatta.onecraft.data.model.MediaSource.DOWNLOADED -> "OneCraft Downloads"
            com.tanmaydatta.onecraft.data.model.MediaSource.EXPORTED -> "OneCraft Studio"
            else -> album ?: if (track.mediaType == MediaType.VIDEO) "Movies" else "Music"
        }
    }

    fun buildPlaybackDiagnosticLog(): String {
        val pb = playbackState.value
        val track = pb.currentTrack
        val lyrics = lyricsState.value
        val s = settings.value
        return buildString {
            appendLine("=== OneCraft Playback Diagnostic Log ===")
            appendLine("Track: ${track?.title ?: "None"} — ${track?.artist ?: "Unknown"}")
            appendLine("Album: ${track?.album ?: "-"} | MIME: ${track?.mimeType ?: "-"}")
            appendLine("Source: ${track?.source?.name ?: "-"} | Duration: ${pb.durationMs}ms | Pos: ${pb.positionMs}ms")
            appendLine("Speed: ${pb.playbackSpeed}x | Pitch: ${pb.playbackPitch}x | Playing: ${pb.isPlaying}")
            appendLine("Queue: ${pb.queue.size} items (idx ${pb.currentIndex}) | AutoPlay: ${s.autoPlaySimilar}")
            appendLine("EQ Enabled: ${s.eqEnabled} (${s.eqPreset.name}) | 32-bit Float: ${s.outputPrecision32Bit}")
            appendLine("Lyrics Provider: ${lyrics.activeProvider.label} | Synced: ${lyrics.activeResult?.isSynced ?: false} | Offset: ${lyrics.syncOffsetMs}ms")
            appendLine("URI: ${track?.uriString ?: "-"}")
        }
    }

    fun setPlaybackPitch(pitch: Float) {
        playbackController.setPlaybackPitch(pitch)
    }

    fun openHistory(open: Boolean) {
        _uiState.update { it.copy(showHistoryScreen = open) }
    }

    fun openDownloadsManager(open: Boolean) {
        _uiState.update { it.copy(showDownloadsScreen = open) }
    }

    fun setWatchHistoryPaused(paused: Boolean) {
        viewModelScope.launch { preferences.setWatchHistoryPaused(paused) }
        showStatus(if (paused) "Watch history paused" else "Watch history resumed")
    }

    fun clearWatchHistory() {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                db.oneCraftDao().clearAllWatchHistory()
            }
            showStatus("Watch history cleared")
        }
    }

    fun setBrowserSearchEngine(engine: String) {
        viewModelScope.launch { preferences.setBrowserSearchEngine(engine) }
    }

    fun setBrowserAddressBarBottom(bottom: Boolean) {
        viewModelScope.launch { preferences.setBrowserAddressBarBottom(bottom) }
    }

    fun setAskWhereToSaveDownloads(ask: Boolean) {
        viewModelScope.launch { preferences.setAskWhereToSaveDownloads(ask) }
    }

    fun setPdfEInkMode(enabled: Boolean) {
        viewModelScope.launch { preferences.setPdfEInkMode(enabled) }
    }

    fun openTopSheet(type: OneCraftTopSheetType?) {
        when (type) {
            OneCraftTopSheetType.CODECS -> _uiState.update { it.copy(showDeviceInfoDialog = true, activeTopSheet = null) }
            OneCraftTopSheetType.DOWNLOAD -> _uiState.update { it.copy(downloadSheetUrl = "", activeTopSheet = null) }
            OneCraftTopSheetType.HISTORY -> _uiState.update { it.copy(showHistoryScreen = true, activeTopSheet = null) }
            OneCraftTopSheetType.DOWNLOADS_QUEUE -> _uiState.update { it.copy(showDownloadsScreen = true, activeTopSheet = null) }
            else -> _uiState.update { it.copy(activeTopSheet = type) }
        }
    }

    fun clearStatus() {
        _uiState.update { it.copy(statusBannerMessage = null) }
    }

    fun showStatus(message: String) {
        _uiState.update { it.copy(statusBannerMessage = message) }
    }

    override fun onCleared() {
        sleepTimerJob?.cancel()
        playbackController.release()
        super.onCleared()
    }
}
