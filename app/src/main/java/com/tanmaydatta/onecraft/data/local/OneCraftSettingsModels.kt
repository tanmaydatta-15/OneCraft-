package com.tanmaydatta.onecraft.data.local

import androidx.compose.runtime.Immutable
import com.tanmaydatta.onecraft.converter.PhotoTargetFormat
import com.tanmaydatta.onecraft.converter.VideoCodecOption
import com.tanmaydatta.onecraft.converter.VideoCompressionPreset
import com.tanmaydatta.onecraft.data.model.DownloadFormatPreset

enum class ThemeModePref(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark")
}

enum class PlayerLayoutPref(val label: String, val subtitle: String) {
    ARTWORK("Full Artwork", "Lush cover art with dynamic ambient aura"),
    VINYL("Spinning Vinyl", "Classic turntable record with animated tonearm"),
    CASSETTE("Retro Cassette", "Dual spinning tape reels with label window"),
    HALO("Glowing Halo", "Concentric audio-reactive halo ring"),
    MATERIAL_YOU("Minimal You", "Expressive Material 3 card with crisp contrast"),
    LIQUID_GLASS("Liquid Glass", "Translucent frosted layer over reactive backdrop"),
    VIDEO("Video Mode", "16:9 OLED theater & YouTube-style Up Next feed")
}

enum class GlassModePref(
    val label: String,
    val subtitle: String,
    val surfaceAlpha: Float
) {
    AMOLED_OFF("Pure AMOLED (Off)", "Solid high-contrast surfaces with zero blur overhead", 1.0f),
    FROSTED("Frosted", "Soft translucent glass with subtle 0.5dp specular rims", 0.78f),
    CRYSTAL("Crystal", "High-clarity refractive glass with crisp inner rim lighting", 0.62f),
    CLEAR("Clear", "Ultra-transparent floating glass over dynamic artwork", 0.42f)
}

enum class SpringMotionPref(
    val label: String,
    val subtitle: String,
    val dampingRatio: Float,
    val stiffness: Float
) {
    CALM("Calm", "Critically damped, gentle and unhurried", 0.90f, 320f),
    BALANCED("Balanced", "Crisp tactile response with natural settle", 0.75f, 420f),
    BOUNCY("Bouncy", "Playful overshoot with energetic recoil", 0.55f, 480f),
    JELLY("Jelly", "Elastic, fluid liquid-glass spring wobble", 0.42f, 280f)
}

val DEFAULT_PINNED_STUDIO_TOOLS: List<String> = listOf(
    "download",
    "scan_doc",
    "document",
    "word",
    "note",
    "gridcraft"
)

enum class AudioQualityPref(val label: String) {
    STUDIO("Studio Lossless"),
    HIGH("High (320 kbps)"),
    BALANCED("Balanced (192 kbps)"),
    DATA_SAVER("Data Saver (128 kbps)")
}

enum class CrossfadePref(val label: String, val seconds: Int) {
    OFF("Off", 0),
    SHORT("2 seconds", 2),
    MEDIUM("5 seconds", 5),
    LONG("8 seconds", 8),
    MAX("12 seconds", 12)
}

enum class LyricsPriorityPref(val label: String) {
    SYNCED_FIRST("LrcLib (Synced) → Genius → Embedded"),
    EMBEDDED_FIRST("Embedded → LrcLib → Genius"),
    AUTO_MATCH("Genius → LrcLib → Embedded")
}

enum class ChartRegionPref(val label: String) {
    SYSTEM_DEFAULT("System Default"),
    UNITED_STATES("United States"),
    UNITED_KINGDOM("United Kingdom"),
    JAPAN("Japan"),
    INDIA("India"),
    GLOBAL("Global Top 100")
}

enum class DownloadModePref(val label: String) {
    AUDIO("Audio"),
    VIDEO("Video"),
    COMMANDS("Commands"),
    BATCH("Batch / Playlist")
}

enum class UpdateChannelPref(val label: String) {
    STABLE("Stable"),
    PREVIEW("Preview")
}

enum class YtDlpChannelPref(val label: String, val repoBadge: String) {
    STABLE("yt-dlp", "Stable"),
    NIGHTLY("yt-dlp-nightly-builds", "Nightly")
}

enum class YtDlpAutoUpdatePref(val label: String, val intervalDays: Long) {
    OFF("Off", 0L),
    EVERY_DAY("Every day", 1L),
    EVERY_WEEK("Every week", 7L)
}

enum class PreferredVideoFormatPref(val label: String, val description: String) {
    LEGACY("Legacy (H.264)", "Prefer MP4 (H.264 / AAC) for maximum compatibility when sharing"),
    QUALITY("Quality (AV1/VP9/HEVC)", "Prefer modern AOMedia AV1, VP9 or HEVC codecs for higher efficiency")
}

enum class VideoCodecPreference(
    val label: String,
    val shortBadge: String,
    val mimeType: String?,
    val ytDlpSortCodec: String?
) {
    AUTO("Auto (Hardware-Aware)", "AUTO", null, null),
    AV1("AV1 (AOMedia av01)", "AV1", "video/av01", "av01"),
    VP9("VP9 (vp09)", "VP9", "video/x-vnd.on2.vp9", "vp9"),
    HEVC("HEVC / H.265 (hvc1)", "HEVC", "video/hevc", "h265"),
    H264("AVC / H.264 (avc1)", "H.264", "video/avc", "h264")
}

enum class VideoQualityLimitPref(val label: String) {
    BEST("Best quality"),
    P2160("2160p"),
    P1440("1440p"),
    P1080("1080p"),
    P720("720p"),
    P480("480p"),
    P360("360p"),
    LOWEST("Lowest quality")
}

enum class DownloadAudioQualityPref(val label: String) {
    UNLIMITED("Unlimited / V0"),
    KBPS_320("320 kbps"),
    KBPS_256("256 kbps"),
    KBPS_192("192 kbps"),
    KBPS_128("128 kbps")
}

enum class VideoContainerPref(val label: String, val ext: String) {
    MP4("MP4 (Universal)", "mp4"),
    MKV("MKV (AV1 / VP9 + Opus + Subs)", "mkv"),
    WEBM("WebM (VP9 / Opus)", "webm")
}

enum class VideoResolutionPref(val label: String, val heightPx: Int) {
    RES_2160P("2160p (4K UHD)", 2160),
    RES_1440P("1440p (QHD)", 1440),
    RES_1080P("1080p (Full HD)", 1080),
    RES_720P("720p (HD)", 720),
    RES_480P("480p (SD)", 480)
}

enum class AudioFormatPref(val label: String, val ext: String) {
    NOT_SPECIFIED("Not specified (default)", "m4a"),
    OPUS("Opus (libopus)", "opus"),
    MP3("MP3 (libmp3lame)", "mp3"),
    M4A("M4A / AAC", "m4a"),
    FLAC("FLAC (Lossless)", "flac")
}

enum class FilenameTemplatePref(val label: String) {
    TITLE_ONLY("Title"),
    TITLE_ARTIST("Title - Artist"),
    ARTIST_TITLE("Artist - Title"),
    TITLE_TIMESTAMP("Title [Timestamp]")
}

enum class UserAgentPref(val label: String) {
    ANDROID_MOBILE("Android Mobile"),
    DESKTOP_CHROME("Desktop Chrome"),
    DL_ENGINE("Media Extractor UA")
}

enum class PhotoPrefixPref(val label: String, val prefix: String) {
    ONECRAFT("OneCraft_", "OneCraft_"),
    MEDIA("Media_", "Media_"),
    COMPRESSED("Compressed_", "Compressed_")
}

enum class CacheLimitPref(val label: String, val maxMb: Int) {
    MB_256("256 MB", 256),
    MB_512("512 MB", 512),
    GB_1("1 GB", 1024),
    GB_2("2 GB", 2048),
    UNLIMITED("Unlimited", -1)
}

enum class ScanCropModePref(val label: String) {
    ASK_EVERY_TIME("Ask every time"),
    AUTO_CROP("Auto crop"),
    NO_CROP("No crop")
}

enum class DocsLanguagePref(val label: String) {
    SYSTEM_DEFAULT("System default"),
    ENGLISH("English"),
    HINDI("हिन्दी (Hindi)"),
    SPANISH("Español"),
    FRENCH("Français"),
    GERMAN("Deutsch")
}

@Immutable
data class OneCraftSettings(
    // Appearance & OpenTune Player Layouts
    val themeMode: ThemeModePref = ThemeModePref.SYSTEM,
    val pureBlackAmoled: Boolean = true,
    val dynamicColor: Boolean = true,
    val useCoverArtAccent: Boolean = true,
    val customAccentColorArgb: Long = 0L, // 0L = follow OpenTune default / cover art
    val paletteStyle: String = "TonalSpot",
    val miniPlayerTint: Boolean = true,
    val materialLook: Boolean = false,
    val playerLayout: PlayerLayoutPref = PlayerLayoutPref.ARTWORK,
    val showMiniProgressBar: Boolean = true,
    val fullBleedPlayer: Boolean = true,
    val playerBlurBackground: Boolean = true,
    val reduceDynamicBlur: Boolean = false,
    val reduceAnimation: Boolean = false,
    val disableBlendEffects: Boolean = false,
    val liquidGlass: Boolean = true,
    val glassMode: GlassModePref = GlassModePref.FROSTED,
    val springMotion: SpringMotionPref = SpringMotionPref.BALANCED,
    val adaptiveGlassLuminance: Boolean = true,
    val glassHapticsEnabled: Boolean = true,
    val showTotalDuration: Boolean = false,
    val blurUnfocusedLyrics: Boolean = true,
    val highPerformanceMode: Boolean = false,
    val showQualityBadge: Boolean = true,
    val showSongDnaBadge: Boolean = true,

    // Playback, Audio & Lyrics
    val audioQuality: AudioQualityPref = AudioQualityPref.STUDIO,
    val outputPrecision32Bit: Boolean = false,
    val bitPerfectUsbDac: Boolean = false,
    val defaultSpeed: Float = 1.0f,
    val crossfade: CrossfadePref = CrossfadePref.OFF,
    val skipSilence: Boolean = false,
    val fadeOutBeforePausing: Boolean = true,
    val normalizeVolume: Boolean = true,
    val gaplessFlow: Boolean = true,
    val pauseOnHeadsetDisconnect: Boolean = true,
    val keepScreenOn: Boolean = false,
    val wordByWordLyrics: Boolean = true,
    val lyricsPriority: LyricsPriorityPref = LyricsPriorityPref.SYNCED_FIRST,
    val chartRegion: ChartRegionPref = ChartRegionPref.SYSTEM_DEFAULT,
    val excludeExplicit: Boolean = false,
    val autoPipForVideo: Boolean = true,
    val persistentQueue: Boolean = true,
    val autoPlaySimilar: Boolean = true,
    val filterNonMusicAudio: Boolean = true,

    // Media Downloader (Hybrid NewPipe + yt-dlp + FFmpegKit)
    val downloadMode: DownloadModePref = DownloadModePref.VIDEO,
    val defaultDownloadPreset: DownloadFormatPreset = DownloadFormatPreset.VIDEO_MP4_HIGH,
    val downloadVideoContainer: VideoContainerPref = VideoContainerPref.MP4,
    val preferredDownloadCodec: VideoCodecPreference = VideoCodecPreference.AUTO,
    val downloadVideoResolution: VideoResolutionPref = VideoResolutionPref.RES_1080P,
    val downloadAudioFormat: AudioFormatPref = AudioFormatPref.NOT_SPECIFIED,
    val preferredVideoFormat: PreferredVideoFormatPref = PreferredVideoFormatPref.QUALITY,
    val videoQualityLimit: VideoQualityLimitPref = VideoQualityLimitPref.BEST,
    val downloadAudioQuality: DownloadAudioQualityPref = DownloadAudioQualityPref.UNLIMITED,
    val mp3Bitrate: com.tanmaydatta.onecraft.data.model.Mp3BitrateOption = com.tanmaydatta.onecraft.data.model.Mp3BitrateOption.KBPS_320,
    val saveDownloadThumbnail: Boolean = true,
    val convertDownloadedAudio: Boolean = false,
    val wifiOnlyDownloads: Boolean = false,
    val concurrentDownloads: Int = 2,
    val embedDownloadMetadata: Boolean = true,
    val embedSubtitles: Boolean = false,
    val splitSubfolders: Boolean = true,
    val restrictFilenames: Boolean = true,
    val filenameTemplate: FilenameTemplatePref = FilenameTemplatePref.TITLE_ARTIST,
    val useCookiesAuth: Boolean = false,
    val downloadUserAgent: UserAgentPref = UserAgentPref.ANDROID_MOBILE,
    val autoImportDownloads: Boolean = true,

    // Video Converter & Compressor
    val defaultVideoPreset: VideoCompressionPreset = VideoCompressionPreset.BALANCED_720P,
    val defaultVideoCodec: VideoCodecOption = VideoCodecOption.AUTO,
    val defaultVideoContainer: com.tanmaydatta.onecraft.data.model.VideoContainerOption = com.tanmaydatta.onecraft.data.model.VideoContainerOption.MP4,
    val defaultVideoBitrateMbps: Float = 3.0f,
    val stripVideoAudioByDefault: Boolean = false,
    val hardwareEncoderPriority: Boolean = true,
    val keepOriginalVideo: Boolean = true,

    // Photo Compressor
    val defaultPhotoFormat: PhotoTargetFormat = PhotoTargetFormat.WEBP,
    val defaultPhotoQuality: Int = 80,
    val defaultPhotoScalePercent: Int = 100,
    val stripPhotoExif: Boolean = true,
    val photoOutputPrefix: PhotoPrefixPref = PhotoPrefixPref.ONECRAFT,
    val keepOriginalPhoto: Boolean = true,

    // Storage & Library
    val skipSmallCompressionSavings: Boolean = true,
    val autoScanOnLaunch: Boolean = true,
    val autoDownloadArtistImages: Boolean = true,
    val cacheLimit: CacheLimitPref = CacheLimitPref.GB_1,
    val excludedFolders: Set<String> = emptySet(),
    val folderWhitelistMode: Boolean = false,
    val pinnedStudioTools: List<String> = DEFAULT_PINNED_STUDIO_TOOLS,

    // 15-Band Equalizer, AutoEq & Audio Remix DSP
    val eqEnabled: Boolean = false,
    val eqPreset: com.tanmaydatta.onecraft.playback.EqualizerPreset = com.tanmaydatta.onecraft.playback.EqualizerPreset.FLAT,
    val eqBandLevelsDb: List<Float> = com.tanmaydatta.onecraft.playback.EqualizerPreset.FLAT.bandLevelsDb,
    val eqBassBoostEnabled: Boolean = false,
    val eqBassBoostStrength: Int = 0,
    val eqVirtualizerEnabled: Boolean = false,
    val eqVirtualizerStrength: Int = 0,
    val eqBalance: Float = 0.0f,
    val eqReverbWetPercent: Int = 0,
    val autoEqProfileName: String = "",
    val audioRemixPreset: com.tanmaydatta.onecraft.playback.AudioRemixPreset = com.tanmaydatta.onecraft.playback.AudioRemixPreset.NONE,

    // Auto Update (GitHub Releases / Direct Feed)
    val autoUpdateEnabled: Boolean = true,
    val updateChannel: UpdateChannelPref = UpdateChannelPref.STABLE,
    val updateRepoSlug: String = "tanmaydatta-15/OneCraft-",
    val directUpdateFeedUrl: String = "",

    // Seal yt-dlp Auto-Updater & Pro Download Controls
    val ytDlpChannel: YtDlpChannelPref = YtDlpChannelPref.STABLE,
    val ytDlpAutoUpdateInterval: YtDlpAutoUpdatePref = YtDlpAutoUpdatePref.EVERY_WEEK,
    val downloadIncognitoMode: Boolean = false,
    val downloadArchiveEnabled: Boolean = false,
    val downloadConcurrentFragments: Int = 8,
    val downloadRateLimitKbps: Int = 0,
    val downloadForceIpv4: Boolean = false,
    val downloadCustomCliTemplate: String = "",

    // Privacy, Security & What's New
    val appLockEnabled: Boolean = false,
    val appLockPinHash: String = "",
    val appLockUseBiometric: Boolean = true,
    val lastSeenWhatsNewVersionCode: Int = 0,

    // Docs Settings
    val scanCropMode: ScanCropModePref = ScanCropModePref.ASK_EVERY_TIME,
    val docsLanguage: DocsLanguagePref = DocsLanguagePref.SYSTEM_DEFAULT,
    val defaultReaderDismissed: Boolean = false,

    // In-App Browser Downloader Onboarding & Chrome-Style Browser/PDF Preferences
    val browserDownloadGuideSeen: Boolean = false,
    val browserSearchEngine: String = "Google",
    val browserAddressBarBottom: Boolean = false,
    val askWhereToSaveDownloads: Boolean = false,
    val watchHistoryPaused: Boolean = false,
    val pdfEInkMode: Boolean = false
) {
    fun toEqualizerState(): com.tanmaydatta.onecraft.playback.EqualizerState =
        com.tanmaydatta.onecraft.playback.EqualizerState(
            enabled = eqEnabled,
            preset = eqPreset,
            bandLevelsDb = eqBandLevelsDb,
            bassBoostEnabled = eqBassBoostEnabled,
            bassBoostStrength = eqBassBoostStrength,
            virtualizerEnabled = eqVirtualizerEnabled,
            virtualizerStrength = eqVirtualizerStrength,
            reverbWetPercent = eqReverbWetPercent,
            autoEqProfileName = autoEqProfileName
        )
}
