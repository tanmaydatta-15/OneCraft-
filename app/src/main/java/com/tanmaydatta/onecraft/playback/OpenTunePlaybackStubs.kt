/*
 * OneCraft — OpenTune Playback Compatibility Stubs (Batch 1 + 2 of 3)
 * Mirrors com.opentune.playback APIs used by verbatim Batch 1 & 2 UI components.
 */
package com.tanmaydatta.onecraft.playback

import androidx.compose.runtime.Immutable
import com.tanmaydatta.onecraft.data.model.Song
import com.tanmaydatta.onecraft.data.settings.SoundSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object AppOnScreen {
    private val _shown = MutableStateFlow(true)
    val shown: StateFlow<Boolean> = _shown.asStateFlow()

    suspend fun awaitShown() = Unit
}

object AudioCache {
    fun holds(@Suppress("UNUSED_PARAMETER") videoId: String): Boolean = false
    fun holds(
        @Suppress("UNUSED_PARAMETER") context: android.content.Context,
        @Suppress("UNUSED_PARAMETER") videoId: String,
    ): Boolean = false
    fun remove(@Suppress("UNUSED_PARAMETER") videoId: String) = Unit
    fun remove(
        @Suppress("UNUSED_PARAMETER") context: android.content.Context,
        @Suppress("UNUSED_PARAMETER") videoId: String,
    ) = Unit
    fun usedBytes(@Suppress("UNUSED_PARAMETER") context: android.content.Context): Long = 0L
    fun clear(@Suppress("UNUSED_PARAMETER") context: android.content.Context) = Unit
}

object PreloadPlanner {
    fun request(@Suppress("UNUSED_PARAMETER") videoId: String) = Unit
    fun cancel(@Suppress("UNUSED_PARAMETER") videoId: String) = Unit
    fun onScreen(
        @Suppress("UNUSED_PARAMETER") key: String,
        @Suppress("UNUSED_PARAMETER") songs: List<Song>,
        @Suppress("UNUSED_PARAMETER") now: Boolean = false,
    ) = Unit
    fun offScreen(@Suppress("UNUSED_PARAMETER") key: String) = Unit
    fun pressed(@Suppress("UNUSED_PARAMETER") song: Song) = Unit
}

@Immutable
data class SmartShuffleOrigin(
    val playlistId: String? = null,
)

object SmartShuffle {
    private val _origin = MutableStateFlow<SmartShuffleOrigin?>(null)
    val origin: StateFlow<SmartShuffleOrigin?> = _origin.asStateFlow()

    fun keep(@Suppress("UNUSED_PARAMETER") videoId: String) = Unit
}

enum class ShuffleMode { OFF, ON, SMART }

fun ShuffleMode.next(smartAvailable: Boolean = true): ShuffleMode = when (this) {
    ShuffleMode.OFF -> ShuffleMode.ON
    ShuffleMode.ON -> if (smartAvailable) ShuffleMode.SMART else ShuffleMode.OFF
    ShuffleMode.SMART -> ShuffleMode.OFF
}

@Immutable
data class AudioFormatInfo(
    val codec: String? = null,
    val bitrateKbps: Int? = null,
    val sampleRateHz: Int? = null,
    val bitDepth: Int? = null,
    val channels: Int? = null,
    val mimeType: String? = null,
)

fun dolbyName(format: AudioFormatInfo?): String? {
    val c = format?.codec?.lowercase() ?: return null
    return when {
        "ec-3" in c || "eac3" in c || "joc" in c || "atmos" in c -> "Dolby Atmos"
        "ac-3" in c || "ac3" in c -> "Dolby Digital"
        "ac-4" in c || "ac4" in c -> "Dolby AC-4"
        else -> null
    }
}

fun bestKbps(format: AudioFormatInfo?, measuredKbps: Int?, sourceKbps: Int?): Int? =
    format?.bitrateKbps?.takeIf { it > 0 }
        ?: measuredKbps?.takeIf { it > 0 }
        ?: sourceKbps?.takeIf { it > 0 }

object MeasuredBitrate {
    private val _kbps = MutableStateFlow<Int?>(null)
    val kbps: StateFlow<Int?> = _kbps.asStateFlow()

    fun report(value: Int?) { _kbps.value = value }
}

object BitPerfectUsb {
    sealed interface Status {
        @Immutable
        data class Active(
            val device: String = "",
            val sampleRate: Int = 48000,
            val bits: Int = 24,
            val format: String = "PCM",
        ) : Status

        @Immutable
        data class NoMatch(val sampleRate: Int = 48000) : Status

        data object NoDac : Status
        data object Unsupported : Status

        data object Off : Status
    }

    val supported: Boolean = false

    private val _status = MutableStateFlow<Status>(Status.Off)
    val status: StateFlow<Status> = _status.asStateFlow()
}

object AudioLevels {
    @Immutable
    data class Level(
        val level: Float = 0f,
        val bass: Float = 0f,
        val pace: Float = 0f,
        val tLow: Float = 0f,
        val tMid: Float = 0f,
        val tHigh: Float = 0f,
    )

    private val _level = MutableStateFlow(0f)
    val level: StateFlow<Float> = _level.asStateFlow()

    private val _bass = MutableStateFlow(0f)
    val bass: StateFlow<Float> = _bass.asStateFlow()

    fun hold(@Suppress("UNUSED_PARAMETER") owner: Any? = null) = Unit
    fun release(@Suppress("UNUSED_PARAMETER") owner: Any? = null) = Unit
    fun atSmooth(@Suppress("UNUSED_PARAMETER") positionMs: Long): Level? = null
}

object SleepTimer {
    sealed interface State {
        data object Off : State
        data object EndOfTrack : State

        @Immutable
        data class At(val startedAtMs: Long, val endsAtMs: Long) : State
    }

    private val _state = MutableStateFlow<State>(State.Off)
    val state: StateFlow<State> = _state.asStateFlow()

    private val _windDown = MutableStateFlow(0f)
    val windDown: StateFlow<Float> = _windDown.asStateFlow()

    private val _endsAtMs = MutableStateFlow<Long?>(null)
    val endsAtMs: StateFlow<Long?> = _endsAtMs.asStateFlow()

    private val _startedAtMs = MutableStateFlow<Long?>(null)
    val startedAtMs: StateFlow<Long?> = _startedAtMs.asStateFlow()

    fun startMinutes(minutes: Int) {
        val now = System.currentTimeMillis()
        val end = now + minutes * 60_000L
        _windDown.value = 0f
        _startedAtMs.value = now
        _endsAtMs.value = end
        _state.value = State.At(now, end)
    }

    fun addMinutes(minutes: Int) {
        val cur = _state.value as? State.At ?: return startMinutes(minutes)
        val next = cur.endsAtMs + minutes * 60_000L
        _endsAtMs.value = next
        _state.value = cur.copy(endsAtMs = next)
    }

    fun endOfTrack() {
        _windDown.value = 0f
        _endsAtMs.value = null
        _startedAtMs.value = null
        _state.value = State.EndOfTrack
    }

    fun cancel() {
        _windDown.value = 0f
        _endsAtMs.value = null
        _startedAtMs.value = null
        _state.value = State.Off
    }
}

object PlaybackRequests {
    private val _seeks = MutableStateFlow(0L)
    val seeks: StateFlow<Long> = _seeks.asStateFlow()
    var soundingPosition: (() -> Long)? = null
    fun notifySeek(posMs: Long) { _seeks.value = posMs }
    fun revertQuality() = Unit
    fun upgradeQuality() = Unit
    fun switchToPicked(@Suppress("UNUSED_PARAMETER") videoId: String) = Unit
}

open class PlayerConnection {
    private val _videoSize = MutableStateFlow(androidx.media3.common.VideoSize.UNKNOWN)
    val videoSize: StateFlow<androidx.media3.common.VideoSize> = _videoSize.asStateFlow()

    private val _firstFrames = MutableStateFlow(0)
    val firstFrames: StateFlow<Int> = _firstFrames.asStateFlow()

    fun videoChoices(): List<Int> = emptyList()
    fun setVideoQuality(@Suppress("UNUSED_PARAMETER") rung: Int) = Unit
    fun setVideoSurface(@Suppress("UNUSED_PARAMETER") surface: Any?) = Unit
    fun clearVideoSurface(@Suppress("UNUSED_PARAMETER") surface: Any?) = Unit
}

object SoundEffects {
    private val _reverbAvailable = MutableStateFlow(true)
    val reverbAvailable: StateFlow<Boolean> = _reverbAvailable.asStateFlow()

    internal var onApply: ((SoundSettings) -> Unit)? = null

    fun apply(settings: SoundSettings) { onApply?.invoke(settings) }
}

object MixState {
    @Immutable
    data class Side(
        val title: String = "",
        val artist: String = "",
        val artworkUrl: String? = null,
        val bpm: Double? = null,
        val key: String? = null,
        val durationMs: Long = 0L,
        val wave: com.tanmaydatta.onecraft.playback.mix.Wave? = null,
    )

    @Immutable
    data class Plan(
        val blendMs: Long = 0L,
        val beatMs: Double? = null,
        val outBeatMs: Double = 0.0,
        val outSpeed: Float = 1f,
        val alignBeats: Int = 0,
        val bassSwap: Boolean = false,
        val inFromMs: Long = 0L,
        val outStartMs: Long = 0L,
        val mixAtMs: Long = 0L,
        val outEndMs: Long = 0L,
    )

    @Immutable
    data class Picture(
        val automix: Boolean = true,
        val reading: Boolean = false,
        val out: Side = Side(),
        val into: Side = Side(),
        val plan: Plan = Plan(),
        val outWave: com.tanmaydatta.onecraft.playback.mix.Wave? = null,
        val inWave: com.tanmaydatta.onecraft.playback.mix.Wave? = null,
    )

    @Immutable
    data class Mix(
        val label: String = "Mixing",
        val progress: Float = 0f,
    )

    @Immutable
    data class State(
        val active: Boolean = false,
        val plan: Plan? = null,
        val progress: Float = 0f,
    )

    private val _now = MutableStateFlow<Mix?>(null)
    val now: StateFlow<Mix?> = _now.asStateFlow()

    private val _state = MutableStateFlow(State())
    val state: StateFlow<State> = _state.asStateFlow()

    private val _upcoming = MutableStateFlow<Picture?>(null)
    val upcoming: StateFlow<Picture?> = _upcoming.asStateFlow()

    var clock: (() -> Long)? = null
}
