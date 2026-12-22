/*
 * OneCraft — OpenTune Settings Compatibility Bridge (Batch 1 + 2 of 3)
 * Mirrors OpenTune's com.opentune.data.settings API under com.tanmaydatta.onecraft.data.settings
 * so Batch 1/2/3 UI files compile verbatim and stay wired to OneCraft's state.
 */
package com.tanmaydatta.onecraft.data.settings

import androidx.compose.runtime.Immutable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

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

enum class PerformanceProfile { BALANCED, HIGH, BATTERY_SAVER }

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

@Immutable
data class PlaybackSettings(
    val swipeToQueue: Boolean = true,
    val autoplay: Boolean = true,
    val automix: Boolean = false,
    val loudnessNormalization: Boolean = false,
    val offload: Boolean = false,
    val bitPerfectUsb: Boolean = false,
    val floatOutput: Boolean = false,
    val spatialAudio: Boolean = false,
    val clarity: Boolean = false,
    val balance: Float = 0f,
    val systemEffects: Boolean = false,
    val equalizer: Boolean = false,
    val seekStepSeconds: Int = 10,
    val doubleTapSeek: Boolean = true,
    val sleepWindDown: Boolean = true,
)

@Immutable
data class LyricsSettings(
    val source: LyricsSource = LyricsSource.AUTO,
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
)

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
    val commentsButton: Boolean = true,
    val hideOutputDevice: Boolean = false,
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

    private val _language = MutableStateFlow("")
    val language: StateFlow<String> = _language.asStateFlow()

    private val _equalizer = MutableStateFlow(EqualizerSettings())
    val equalizer: StateFlow<EqualizerSettings> = _equalizer.asStateFlow()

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
