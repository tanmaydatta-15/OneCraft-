package com.tanmaydatta.onecraft.data.settings

import android.content.Context
import androidx.compose.runtime.Immutable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

val EQ_BANDS_HZ: List<Int> = listOf(31, 62, 125, 250, 500, 1000, 2000, 4000, 8000, 16000)

val AUTOMIX_LENGTHS: List<Int> = listOf(4, 8, 12, 16)
const val TRANSPORT_FADE_MIN_MS = 0
const val TRANSPORT_FADE_MAX_MS = 500

val SEED_COLORS: List<Int> = listOf(
    0xFF6366F1.toInt(),
    0xFFEF4444.toInt(),
    0xFFF59E0B.toInt(),
    0xFF10B981.toInt(),
    0xFF06B6D4.toInt(),
    0xFF8B5CF6.toInt(),
    0xFFEC4899.toInt(),
)

enum class EqGroup(val label: String) {
    SIGNATURE("Signature"),
    GENERAL("General"),
    BASS("Bass"),
    VOCAL("Vocal"),
    ROCK("Rock"),
    ELECTRONIC("Electronic"),
}

enum class EqPreset(
    val label: String,
    val summary: String = "",
    val group: EqGroup = EqGroup.SIGNATURE,
    val bands: List<Float> = List(10) { 0f },
) {
    FLAT("Flat", "Uncoloured reference response", EqGroup.SIGNATURE, List(10) { 0f }),
    BASS_BOOST("Bass Boost", "Fuller low end for punchy tracks", EqGroup.BASS, listOf(5f, 4f, 3f, 1f, 0f, 0f, 0f, 0f, 0f, 0f)),
    VOCAL("Vocal Clarity", "Forward voices and podcasts", EqGroup.VOCAL, listOf(-2f, -1f, 0f, 2f, 4f, 4f, 2f, 0f, -1f, -2f)),
    ROCK("Rock", "Crisp guitars and strong kick", EqGroup.ROCK, listOf(4f, 3f, 1f, -1f, -1f, 1f, 3f, 4f, 4f, 3f)),
    ELECTRONIC("Electronic", "Deep sub and sparkling highs", EqGroup.ELECTRONIC, listOf(5f, 4f, 1f, 0f, -1f, 1f, 2f, 4f, 5f, 4f)),
}

enum class AudioQuality(val label: String, val summary: String = "") {
    LOW("Low", "Lowest data usage"),
    NORMAL("Normal", "Balanced quality and data"),
    HIGH("High", "Clear, fuller audio"),
    LOSSLESS("Lossless", "Bit-exact when available"),
    MAX("Max", "Highest bitrate available"),
}
enum class DockLens(val label: String) { OFF("Off"), SUBTLE("Subtle"), STRONG("Strong") }
enum class DockMotion(val label: String) { CALM("Calm"), BALANCED("Balanced"), LIVELY("Lively") }
enum class Recommender(val label: String, val summary: String = "") {
    AUTO("Auto", "Balances history and discovery"),
    HISTORY("History", "Focuses on what you play most"),
    SIMILAR("Similar", "Finds artists like your favourites"),
}
enum class VolumeLevel(val label: String, val summary: String = "") { QUIET("Quiet"), NORMAL("Normal"), LOUD("Loud") }
enum class BitPerfectOutput(val label: String, val summary: String = "") { BUILT_IN("Built-in"), HEADPHONE_JACK("Headphone jack"), USB_ANDROID("USB (Android)"), USB_DIRECT("USB (Direct)") }
enum class ArtistShade(val label: String, val summary: String = "") { AUTO("Auto"), SOFT("Soft"), DEEP("Deep") }
enum class AutomixPerformance(val label: String, val summary: String = "") {
    BALANCED("Balanced", "Good blend quality and battery"),
    FAST("Fast", "Lighter analysis"),
    HIGH("High", "Most accurate beat matching"),
}
enum class DataSaver(val label: String, val summary: String = "") { OFF("Off"), CELLULAR("Cellular"), ALWAYS("Always") }
enum class ListBackground(val label: String, val summary: String = "") { PLAIN("Plain"), TINT("Tint"), COVER("Cover") }
enum class LosslessPreload(val label: String, val summary: String = "") { OFF("Off"), WIFI("Wi-Fi"), ALWAYS("Always") }
enum class TempoMatch(val label: String, val summary: String = "") { OFF("Off"), SUBTLE("Subtle"), FULL("Full") }

val PerformanceProfile.label: String
    get() = when (this) {
        PerformanceProfile.BALANCED -> "Balanced"
        PerformanceProfile.HIGH -> "High"
        PerformanceProfile.BATTERY_SAVER -> "Battery saver"
        PerformanceProfile.PERFORMANCE -> "Performance"
    }

val PerformanceProfile.summary: String
    get() = when (this) {
        PerformanceProfile.BALANCED -> "Smooth visuals and sensible battery"
        PerformanceProfile.HIGH -> "Full glass, blur and motion"
        PerformanceProfile.BATTERY_SAVER -> "Reduced blur and animations"
        PerformanceProfile.PERFORMANCE -> "Fastest response"
    }

val PlayerStyle.label: String
    get() = when (this) {
        PlayerStyle.CLASSIC -> "Classic"
        PlayerStyle.APPLE_MUSIC -> "Apple Music"
        PlayerStyle.MINIMAL -> "Minimal"
        PlayerStyle.CASSETTE -> "Cassette"
        PlayerStyle.HALO -> "Halo"
        PlayerStyle.LYRICS_FIRST -> "Lyrics first"
        PlayerStyle.POLAROID -> "Polaroid"
        PlayerStyle.VINYL -> "Vinyl"
    }

val PlayerStyle.summary: String get() = ""
val ControlStyle.label: String get() = name.lowercase().replaceFirstChar { it.uppercase() }
val ControlStyle.summary: String get() = ""
val DockMotion.summary: String get() = ""
val DockLens.summary: String get() = ""
val GlassStyle.label: String get() = name.lowercase().replaceFirstChar { it.uppercase() }
val GlassStyle.summary: String get() = ""
val SheetStyle.label: String get() = name.lowercase().replaceFirstChar { it.uppercase() }
val SheetStyle.summary: String get() = ""
val ChoiceMenuStyle.label: String get() = name.lowercase().replaceFirstChar { it.uppercase() }
val ChoiceMenuStyle.summary: String get() = ""
val PageTransition.label: String get() = name.lowercase().replaceFirstChar { it.uppercase() }
val PageTransition.summary: String get() = ""
val PageLayout.label: String get() = name.lowercase().replaceFirstChar { it.uppercase() }
val PageLayout.summary: String get() = ""
val PageButtons.label: String get() = name.lowercase().replaceFirstChar { it.uppercase() }
val PageButtons.summary: String get() = ""
val CoverChange.label: String get() = name.lowercase().replaceFirstChar { it.uppercase() }
val CoverChange.summary: String get() = ""
val ThemeMode.label: String get() = name.lowercase().replaceFirstChar { it.uppercase() }
val PaletteStyleOption.label: String get() = name
val PaletteStyleOption.summary: String get() = ""
val PlayerBackground.label: String get() = name.lowercase().replace('_', ' ').replaceFirstChar { it.uppercase() }
val SeekbarThickness.label: String get() = name.lowercase().replaceFirstChar { it.uppercase() }
val SeekbarThumb.label: String get() = name.lowercase().replaceFirstChar { it.uppercase() }
val SeekbarColor.label: String get() = name.lowercase().replaceFirstChar { it.uppercase() }
val SeekbarTime.label: String get() = name.lowercase().replaceFirstChar { it.uppercase() }
val SignalPathStyle.label: String get() = name.lowercase().replaceFirstChar { it.uppercase() }
val MotionQuality.label: String get() = name.lowercase().replaceFirstChar { it.uppercase() }
val CanvasLook.label: String get() = name.lowercase().replaceFirstChar { it.uppercase() }
val CanvasLook.summary: String get() = ""
val LyricsAnimation.label: String get() = name.lowercase().replaceFirstChar { it.uppercase() }
val LyricsAnimation.summary: String get() = ""
val LyricsAlign.label: String get() = name.lowercase().replaceFirstChar { it.uppercase() }
val LyricsSource.summary: String
    get() = when (this) {
        LyricsSource.AUTO -> "Pick the best available source automatically"
        LyricsSource.EMBEDDED -> "Tags stored directly inside audio files"
        LyricsSource.LRCLIB -> "Synced open-source lyrics"
        LyricsSource.BETTER_LYRICS -> "Word-by-word timed lyrics"
        LyricsSource.GENIUS -> "Community plain lyrics"
    }

val ListeningHistoryTarget.summary: String
    get() = when (this) {
        ListeningHistoryTarget.BOTH -> "Save locally and to your account"
        ListeningHistoryTarget.LOCAL -> "Keep listening history on this device only"
        ListeningHistoryTarget.ACCOUNT -> "Sync listening history to your account"
    }

@Immutable
data class LyricsSourceEntry(
    val source: LyricsSource,
    val enabled: Boolean = true,
)

fun bitPerfectMode(
    @Suppress("UNUSED_PARAMETER") context: Context? = null,
): BitPerfectOutput = BitPerfectOutput.BUILT_IN

fun liteModeApplied(ui: InterfaceSettings): InterfaceSettings = ui.copy(liteMode = true, reduceBlur = true, reduceAnimation = true)
fun liteModeApplied(ui: InterfaceSettings, enabled: Boolean): InterfaceSettings = ui.copy(liteMode = enabled, reduceBlur = enabled, reduceAnimation = enabled)
fun materialLookApplied(ui: InterfaceSettings): InterfaceSettings = ui.copy(materialLook = true)
fun materialLookApplied(ui: InterfaceSettings, enabled: Boolean): InterfaceSettings = ui.copy(materialLook = enabled)
fun performanceApplied(
    ui: InterfaceSettings,
    profile: PerformanceProfile = PerformanceProfile.HIGH,
): InterfaceSettings = ui.copy(
    performanceProfile = profile,
    reduceBlur = profile == PerformanceProfile.BATTERY_SAVER,
    reduceAnimation = profile == PerformanceProfile.BATTERY_SAVER,
)

fun performanceApplied(
    ui: InterfaceSettings,
    pb: PlaybackSettings,
    profile: PerformanceProfile,
): Pair<InterfaceSettings, PlaybackSettings> = performanceApplied(ui, profile) to pb


