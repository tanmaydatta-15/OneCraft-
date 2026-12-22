/*
 * OneCraft — OpenTune Settings Compatibility Bridge (Batch 1 + 2 + 3 of 3)
 * Mirrors OpenTune's com.opentune.data.settings API under com.tanmaydatta.onecraft.data.settings
 * so Batch 1/2/3 UI files compile verbatim and stay wired to OneCraft's state.
 */
package com.tanmaydatta.onecraft.data.settings

import androidx.compose.runtime.Immutable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

enum class ThemeMode { SYSTEM, LIGHT, DARK }

enum class PaletteStyleOption {
    TonalSpot, Neutral, Vibrant, Expressive, Rainbow, FruitSalad, Monochrome, Fidelity, Content
}

enum class GlassStyle { FROSTED, LIQUID, WEB }

enum class SheetStyle { SHEET, FLOATING, BLUR, SOLID }

enum class ChoiceMenuStyle { SHEET, POPUP, SCREEN }

enum class PageTransition { SLIDE, FADE, ZOOM, RISE, GROW }

enum class PageLayout { CLASSIC, POSTER }

enum class PageButtons { GLASS, ACCENT }

enum class PlayerStyle { CLASSIC, APPLE_MUSIC, MINIMAL, CASSETTE, HALO, LYRICS_FIRST, POLAROID, VINYL }

enum class PlayerBackground { ARTWORK, GRADIENT, AMOLED, BLUR, ECHO_GLOW, MESH }

enum class CoverChange { NONE, FADE, SLIDE, SCALE, FLIP, TOSS, ZOOM, CUBE, REVEAL, CAROUSEL, DECK, DISSOLVE }

enum class ControlStyle { CLASSIC, ECHO, BLOOM, CAPSULE, ORBIT, MORPH }

enum class CanvasLook { NONE, FROST, SHADE, TINT }

enum class SignalPathStyle { COMPACT, DETAILS }

enum class SeekbarThumb { DOT, LINE, NONE, TOUCH }

enum class SeekbarColor { GRADIENT, PLAIN, ACCENT }

enum class SeekbarTime { HIDDEN, TOTAL, REMAINING }

enum class SeekbarThickness(val dp: Float) { THIN(3f), NORMAL(4f), THICK(6f) }

enum class MotionQuality(val maxPx: Int, val maxBitrate: Int) {
    LOW(480, 1_500_000),
    MEDIUM(720, 3_000_000),
    HIGH(1080, 6_000_000),
}

enum class LyricsSource(val label: String) {
    AUTO("Auto"),
    EMBEDDED("Embedded"),
    LRCLIB("LRCLIB"),
    BETTER_LYRICS("Better Lyrics"),
    GENIUS("Genius"),
}

enum class LyricsAnimation { FLUID, KARAOKE, MINIMAL, ZOOM }

enum class LyricsAlign { LEFT, CENTER }

enum class ReverbLevel(val label: String) {
    OFF("Off"),
    SMALL_ROOM("Room"),
    HALL("Hall"),
    ARENA("Arena"),
}

enum class EightD(val label: String) {
    OFF("Off"),
    SLOW("Slow"),
    MEDIUM("Medium"),
    FAST("Fast"),
}

enum class Space3DSpeed(val label: String) {
    OFF("Off"),
    SLOW("Slow"),
    MEDIUM("Medium"),
    FAST("Fast"),
}

enum class ListeningHistoryTarget(val label: String) { BOTH("Both"), LOCAL("Device only"), ACCOUNT("Account") }

@Immutable
data class SoundSettings(
    val speed: Float = 1f,
    val pitch: Float = 1f,
    val reverb: ReverbLevel = ReverbLevel.OFF,
    val bassBoost: Int = 0,
    val space: Space3DSpeed = Space3DSpeed.OFF,
    val eightD: EightD = EightD.OFF,
    val balance: Float = 0f,
    val clarity: Boolean = false,
    val equalizer: Boolean = false,
    val loudnessNormalization: Boolean = false,
    val spatialAudio: Boolean = false,
    val systemEffects: Boolean = false,
    val offload: Boolean = false,
) {
    val isDefault: Boolean
        get() = kotlin.math.abs(speed - 1f) < 0.01f &&
            kotlin.math.abs(pitch - 1f) < 0.01f &&
            reverb == ReverbLevel.OFF &&
            bassBoost <= 0 &&
            space == Space3DSpeed.OFF &&
            eightD == EightD.OFF
}

@Immutable
data class EqualizerSettings(
    val enabled: Boolean = false,
    val balance: Float = 0f,
    val preampDb: Float = 0f,
    val bassDb: Float = 0f,
    val trebleDb: Float = 0f,
    val bands: List<Float> = List(10) { 0f },
    val headphone: com.tanmaydatta.onecraft.data.autoeq.AutoEq.Profile? = null,
    val perOutput: Boolean = false,
    val outputs: Map<String, List<Float>> = emptyMap(),
)

enum class RemixPreset(
    val label: String,
    val speed: Float = 1f,
    val pitch: Float = 1f,
    val reverb: ReverbLevel = ReverbLevel.OFF,
    val bassBoost: Int = 0,
    val space: Space3DSpeed = Space3DSpeed.OFF,
    val eightD: EightD = EightD.OFF,
) {
    NORMAL("Normal"),
    SLOWED_REVERB("Slowed + Reverb", speed = 0.86f, pitch = 0.88f, reverb = ReverbLevel.HALL, bassBoost = 250),
    NIGHTCORE("Nightcore", speed = 1.22f, pitch = 1.22f),
    BASS_BOOST("Bass Boost", bassBoost = 650),
    LIVE_HALL("Live Hall", reverb = ReverbLevel.ARENA),
    EIGHT_D("8D Audio", eightD = EightD.MEDIUM);

    val sound: SoundSettings
        get() = SoundSettings(
            speed = speed,
            pitch = pitch,
            reverb = reverb,
            bassBoost = bassBoost,
            space = space,
            eightD = eightD,
        )

    companion object {
        fun matching(sound: SoundSettings): RemixPreset? = entries.firstOrNull {
            kotlin.math.abs(it.speed - sound.speed) < 0.02f &&
                kotlin.math.abs(it.pitch - sound.pitch) < 0.02f &&
                it.reverb == sound.reverb &&
                it.bassBoost == sound.bassBoost &&
                it.space == sound.space &&
                it.eightD == sound.eightD
        }
    }
}

enum class PerformanceProfile { BALANCED, HIGH, BATTERY_SAVER, PERFORMANCE }

enum class AppFont(val label: String) {
    OUTFIT("Outfit"),
    SYSTEM("System"),
    SERIF("Serif"),
    MONO("Monospace"),
    CUSTOM("Custom"),
}

enum class TextWeight(val label: String, val minimum: Int) {
    NORMAL("Normal", 400),
    MEDIUM("Medium", 500),
    SEMIBOLD("Semibold", 600),
    BOLD("Bold", 700),
}

enum class DownloadExport(val label: String, val summary: String = "") {
    OFF("Off", "Keep downloads inside OneCraft"),
    AUDIO("Audio only", "Copy audio files to Music folder"),
    WITH_ARTWORK("With artwork", "Copy audio files and cover art"),
}

@Immutable
data class LibrarySettings(
    val localFolders: Set<String> = emptySet(),
    val localFolder: String? = null,
    val localTree: String? = null,
    val localTreeName: String = "",
    val filterNonMusic: Boolean = true,
    val cachePlaylists: Boolean = false,
    val showLocalMusic: Boolean = true,
    val minLocalSeconds: Int = 30,
    val ytmSync: Boolean = false,
    val spotifySync: Boolean = false,
    val hideExplicit: Boolean = false,
    val sort: String = "recent",
    val downloadQuality: AudioQuality = AudioQuality.MAX,
    val releaseAlerts: Boolean = false,
    val smartDownloads: Boolean = false,
    val smartDownloadMixes: Boolean = false,
    val smartDownloadLimit: Int = 50,
    val smartDownloadMinBattery: Int = 20,
    val downloadWifiOnly: Boolean = true,
    val exportDownloads: Boolean = false,
    val songCacheMb: Int = 512,
)

@Immutable
data class PlaybackSettings(
    val swipeToQueue: Boolean = true,
    val autoplay: Boolean = true,
    val automix: Boolean = false,
    val automixAlwaysMix: Boolean = false,
    val automixPerformance: AutomixPerformance = AutomixPerformance.BALANCED,
    val automixSeconds: Int = 8,
    val bitPerfectMode: BitPerfectOutput = BitPerfectOutput.BUILT_IN,
    val bitPerfectOutput: BitPerfectOutput = BitPerfectOutput.BUILT_IN,
    val crossfadeSeconds: Int = 0,
    val dataSaver: DataSaver = DataSaver.OFF,
    val downloadedPlayback: DownloadedPlayback = DownloadedPlayback.ALWAYS,
    val gaplessAlbums: Boolean = true,
    val importAccountHistory: Boolean = false,
    val listeningHistoryTarget: ListeningHistoryTarget = ListeningHistoryTarget.BOTH,
    val loudnessNormalization: Boolean = false,
    val losslessOffSpeaker: Boolean = false,
    val losslessPreload: LosslessPreload = LosslessPreload.WIFI,
    val losslessStreaming: Boolean = false,
    val losslessWifiOnly: Boolean = true,
    val mobileQuality: AudioQuality = AudioQuality.NORMAL,
    val mobileVideoQuality: Int = 480,
    val noRepeatInSession: Boolean = false,
    val normalizeOnSpeaker: Boolean = false,
    val offload: Boolean = false,
    val bitPerfectUsb: Boolean = false,
    val floatOutput: Boolean = false,
    val pauseAtZeroVolume: Boolean = false,
    val pauseListeningHistory: Boolean = false,
    val preferUsbDac: Boolean = false,
    val preloadBoostOnWifi: Boolean = true,
    val preloadUpcoming: Boolean = true,
    val qualityUpgrade: Boolean = false,
    val recommender: Recommender = Recommender.AUTO,
    val resumeAfterOtherApps: Boolean = true,
    val resumeOnConnect: Boolean = false,
    val skipSilence: Boolean = false,
    val smartShuffle: Boolean = false,
    val songsOnly: Boolean = false,
    val spatialAudio: Boolean = false,
    val sponsorBlock: Boolean = false,
    val sponsorBlockCategories: Set<String> = setOf("sponsor", "intro", "outro"),
    val stopOnTaskRemoved: Boolean = false,
    val streamDownloadsOnlyIfBetter: Boolean = false,
    val clarity: Boolean = false,
    val balance: Float = 0f,
    val systemEffects: Boolean = false,
    val tempoMatch: TempoMatch = TempoMatch.OFF,
    val transportFade: Boolean = false,
    val transportFadeMs: Int = 180,
    val videoModeEnabled: Boolean = true,
    val volumeLevel: VolumeLevel = VolumeLevel.NORMAL,
    val wifiQuality: AudioQuality = AudioQuality.HIGH,
    val wifiVideoQuality: Int = 1080,
    val equalizer: Boolean = false,
    val seekStepSeconds: Int = 10,
    val doubleTapSeek: Boolean = true,
    val sleepWindDown: Boolean = true,
    val jioSaavnQuality: Boolean = true,
)

enum class DownloadedPlayback(val label: String, val summary: String = "") {
    FILE("Never", "Always play the downloaded file"),
    ALWAYS("Always", "Play downloaded copy when available"),
    ONLY_IF_BETTER("Prefer better stream", "Stream if online quality is higher"),
    OFFLINE_ONLY("Offline only", "Stream when online"),
}

fun PlaybackSettings.withDownloadedPlayback(mode: DownloadedPlayback): PlaybackSettings =
    copy(
        downloadedPlayback = mode,
        streamDownloadsOnlyIfBetter = mode == DownloadedPlayback.ONLY_IF_BETTER,
    )

@Immutable
data class LyricsSettings(
    val source: LyricsSource = LyricsSource.AUTO,
    val sources: List<LyricsSourceEntry> = LyricsSource.entries.map { LyricsSourceEntry(it, true) },
    val chosen: Map<String, LyricsSource> = emptyMap(),
    val romanize: Boolean = false,
    val translateTo: String = "",
    val translateTarget: String = "",
    val blurLyrics: Boolean = true,
    val keepScreenOnLyrics: Boolean = true,
    val lyricsAnimation: LyricsAnimation = LyricsAnimation.FLUID,
    val lyricsAlign: LyricsAlign = LyricsAlign.CENTER,
    val lyricsGlow: Boolean = true,
    val lyricsTextScale: Float = 1f,
    val offsets: Map<String, Long> = emptyMap(),
    val order: List<LyricsSourceEntry> = emptyList(),
    val onWidgets: Boolean = false,
    val floating: Boolean = false,
    val preferWordSynced: Boolean = true,
) {
    val ordered: List<LyricsSourceEntry>
        get() = sources.ifEmpty { order.ifEmpty { LyricsSource.entries.map { LyricsSourceEntry(it, true) } } }
}

@Immutable
data class InterfaceSettings(
    val glassStyle: GlassStyle = GlassStyle.LIQUID,
    val sheetStyle: SheetStyle = SheetStyle.FLOATING,
    val choiceMenus: ChoiceMenuStyle = ChoiceMenuStyle.POPUP,
    val pageTransition: PageTransition = PageTransition.SLIDE,
    val pageLayout: PageLayout = PageLayout.CLASSIC,
    val pageButtons: PageButtons = PageButtons.GLASS,
    val playerStyle: PlayerStyle = PlayerStyle.CLASSIC,
    val performanceProfile: PerformanceProfile = PerformanceProfile.BALANCED,
    val reduceBlur: Boolean = false,
    val reduceAnimation: Boolean = false,
    val liteMode: Boolean = false,
    val liteThreeDotMenu: Boolean = false,
    val frostedTopEdge: Boolean = true,
    val solidSystemBars: Boolean = false,
    val materialLook: Boolean = false,
    val fullScreenCover: Boolean = false,
    val fullScreenListCover: Boolean = false,
    val liquidSongStart: Boolean = true,
    val coverCornerDp: Int = 20,
    val hapticStrength: Float = 1f,
    // Batch 2 player preferences
    val coverChange: CoverChange = CoverChange.FADE,
    val coverColorBackground: Boolean = true,
    val likeCoverColor: Boolean = true,
    val controlStyle: ControlStyle = ControlStyle.CLASSIC,
    val canvasLook: CanvasLook = CanvasLook.SHADE,
    val signalPathStyle: SignalPathStyle = SignalPathStyle.DETAILS,
    val seekbarThumb: SeekbarThumb = SeekbarThumb.DOT,
    val seekbarColor: SeekbarColor = SeekbarColor.GRADIENT,
    val seekbarTime: SeekbarTime = SeekbarTime.TOTAL,
    val seekbarThickness: SeekbarThickness = SeekbarThickness.NORMAL,
    val seekbarMarks: Boolean = true,
    val seekbarWaveform: Boolean = false,
    val wavySeekbar: Boolean = true,
    val motionQuality: MotionQuality = MotionQuality.HIGH,
    val coverGlow: Boolean = true,
    val coverVideo: Boolean = false,
    val movingCover: Boolean = false,
    val stillBackdrops: Boolean = false,
    val doubleTapSeek: Boolean = true,
    val sourcePill: Boolean = true,
    val statsForNerds: Boolean = false,
    val commentsButton: Boolean = false,
    val hideOutputDevice: Boolean = false,
    val hideDeviceVolumeBar: Boolean = false,
    val hideSongStatus: Boolean = false,
    val hideVolumeBar: Boolean = false,
    val hideNavigationBarOnLyrics: Boolean = false,
    val hideStatusBarOnLyrics: Boolean = false,
    val keepScreenOnLyrics: Boolean = true,
    val blurLyrics: Boolean = true,
    val romanize: Boolean = false,
    val translateTo: String = "",
    val translateTarget: String = "",
    val lyricsAnimation: LyricsAnimation = LyricsAnimation.FLUID,
    val lyricsAlign: LyricsAlign = LyricsAlign.CENTER,
    val lyricsGlow: Boolean = true,
    val lyricsTextScale: Float = 1f,
    val lyricsPreview: Boolean = true,
    val lyricScrubPreview: Boolean = true,
    val canvasLyricsLine: Boolean = true,
    val videoLyricsLine: Boolean = true,
    val videoAmbient: Boolean = true,
    val videoCrop: Boolean = false,
    val miniPlayerTint: Boolean = true,
    val sleepWindDown: Boolean = true,
    val equalizer: Boolean = false,
    val lyricsFocus: Boolean = false,
    val canvasFocus: Boolean = false,
    val videoFocus: Boolean = false,
    val syncedLyrics: Boolean = true,
    val videoGrow: Boolean = false,
    val skipToChorus: Boolean = false,
    // Batch 3 preferences
    val albumCovers: Boolean = true,
    val animatedCovers: Boolean = false,
    val animatedCoversWifiOnly: Boolean = true,
    val artistPageTint: Boolean = true,
    val artistShade: ArtistShade = ArtistShade.AUTO,
    val checkForUpdates: Boolean = false,
    val countUsage: Boolean = false,
    val dockLens: DockLens = DockLens.SUBTLE,
    val dockMotion: DockMotion = DockMotion.BALANCED,
    val dockSlidesAway: Boolean = false,
    val gridColumns: Int = 2,
    val highRefreshRate: Boolean = true,
    val homeDaylist: Boolean = true,
    val homeMovingCovers: Boolean = false,
    val homeStreaks: Boolean = true,
    val likedCoverFromLatest: Boolean = false,
    val listBackground: ListBackground = ListBackground.TINT,
    val openingAnimation: Boolean = true,
    val pinnedPlaylists: List<String> = emptyList(),
    val playlistList: Boolean = false,
    val podcasts: Boolean = false,
    val radioTab: Boolean = false,
    val recentsAsGrid: Boolean = false,
    val recognizeOverApps: Boolean = false,
    val refreshRateHz: Int = 0,
    val sidePlayer: Boolean = false,
    val speedDial: Boolean = true,
    val spotifyCanvas: Boolean = false,
    val spotifyMixes: Boolean = false,
    val spotifySaveLikes: Boolean = false,
    val wideLayout: Boolean = true,
)

@Immutable
data class ThemeSettings(
    val mode: ThemeMode = ThemeMode.SYSTEM,
    val dynamicColor: Boolean = true,
    val colorFromArtwork: Boolean = true,
    val coverColorBackground: Boolean = true,
    val pureBlack: Boolean = true,
    val seedColor: Int = 0xFF6366F1.toInt(),
    val paletteStyle: PaletteStyleOption = PaletteStyleOption.TonalSpot,
    val playerBackground: PlayerBackground = PlayerBackground.ARTWORK,
    val font: AppFont = AppFont.OUTFIT,
    val customFontId: String = "",
    val customFontName: String = "",
    val textWeight: TextWeight = TextWeight.NORMAL,
    val language: String = "",
)

object AppSettings {
    val json: Json = Json { ignoreUnknownKeys = true }

    private val _ui = MutableStateFlow(InterfaceSettings())
    val ui: StateFlow<InterfaceSettings> = _ui.asStateFlow()

    private val _theme = MutableStateFlow(ThemeSettings())
    val theme: StateFlow<ThemeSettings> = _theme.asStateFlow()

    private val _playback = MutableStateFlow(PlaybackSettings())
    val playback: StateFlow<PlaybackSettings> = _playback.asStateFlow()

    private val _sound = MutableStateFlow(SoundSettings())
    val sound: StateFlow<SoundSettings> = _sound.asStateFlow()

    private val _lyrics = MutableStateFlow(LyricsSettings())
    val lyrics: StateFlow<LyricsSettings> = _lyrics.asStateFlow()

    private val _library = MutableStateFlow(LibrarySettings())
    val library: StateFlow<LibrarySettings> = _library.asStateFlow()

    private val _language = MutableStateFlow("")
    val language: StateFlow<String> = _language.asStateFlow()

    private val _equalizer = MutableStateFlow(EqualizerSettings())
    val equalizer: StateFlow<EqualizerSettings> = _equalizer.asStateFlow()

    private val _recentSearches = MutableStateFlow<List<String>>(emptyList())
    val recentSearches: StateFlow<List<String>> = _recentSearches.asStateFlow()

    private val _recentAddonSearches = MutableStateFlow<List<String>>(emptyList())
    val recentAddonSearches: StateFlow<List<String>> = _recentAddonSearches.asStateFlow()

    fun isOnline(): Boolean = true

    fun onMeteredNetwork(): Boolean = false

    fun updateUi(transform: (InterfaceSettings) -> InterfaceSettings) {
        _ui.update(transform)
    }

    fun updateTheme(transform: (ThemeSettings) -> ThemeSettings) {
        _theme.update(transform)
    }

    fun updatePlayback(transform: (PlaybackSettings) -> PlaybackSettings) {
        _playback.update(transform)
    }

    fun updateSound(transform: (SoundSettings) -> SoundSettings) {
        _sound.update(transform)
    }

    fun updateLyrics(transform: (LyricsSettings) -> LyricsSettings) {
        _lyrics.update(transform)
    }

    fun updateLibrary(transform: (LibrarySettings) -> LibrarySettings) {
        _library.update(transform)
    }

    fun updateEqualizer(transform: (EqualizerSettings) -> EqualizerSettings) {
        _equalizer.update(transform)
    }

    fun updateAll(transform: (InterfaceSettings) -> InterfaceSettings) {
        _ui.update(transform)
    }

    fun updateAll(
        ui: ((InterfaceSettings) -> InterfaceSettings)? = null,
        theme: ((ThemeSettings) -> ThemeSettings)? = null,
        playback: ((PlaybackSettings) -> PlaybackSettings)? = null,
    ) {
        if (ui != null) _ui.update(ui)
        if (theme != null) _theme.update(theme)
        if (playback != null) _playback.update(playback)
    }

    fun addRecentSearch(query: String) {
        val q = query.trim()
        if (q.isNotEmpty()) _recentSearches.value = (listOf(q) + _recentSearches.value.filterNot { it == q }).take(20)
    }

    fun removeRecentSearch(query: String) {
        _recentSearches.value = _recentSearches.value.filterNot { it == query }
    }

    fun addRecentAddonSearch(query: String) {
        val q = query.trim()
        if (q.isNotEmpty()) _recentAddonSearches.value = (listOf(q) + _recentAddonSearches.value.filterNot { it == q }).take(20)
    }

    fun removeRecentAddonSearch(query: String) {
        _recentAddonSearches.value = _recentAddonSearches.value.filterNot { it == query }
    }

    fun clearRecentSearches() {
        _recentSearches.value = emptyList()
    }

    fun clearRecentAddonSearches() {
        _recentAddonSearches.value = emptyList()
    }

    fun exportJson(): JsonElement = JsonObject()
    fun importJson(@Suppress("UNUSED_PARAMETER") element: JsonElement) = Unit

    fun setLyricsOffset(
        videoId: String,
        offsetMs: Long,
        @Suppress("UNUSED_PARAMETER") keepZero: Boolean = false,
    ) {
        _lyrics.update { it.copy(offsets = it.offsets + (videoId to offsetMs)) }
    }

    fun setLyricsSource(source: LyricsSource) {
        _lyrics.update { it.copy(source = source) }
    }

    fun setLyricsSource(videoId: String, source: LyricsSource?) {
        _lyrics.update {
            val next = if (source == null) it.chosen - videoId else it.chosen + (videoId to source)
            it.copy(chosen = next)
        }
    }

    fun setAutoplay(on: Boolean) {
        _playback.update { it.copy(autoplay = on) }
    }

    fun setLanguage(tag: String) {
        _language.value = tag
        _theme.update { it.copy(language = tag) }
    }
}
