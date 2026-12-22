package com.tanmaydatta.onecraft.data.reco

import androidx.compose.runtime.Immutable
import com.tanmaydatta.onecraft.data.history.HistoryRecord
import com.tanmaydatta.onecraft.data.history.TopEntry
import com.tanmaydatta.onecraft.data.model.Song

@Immutable
data class ListenerPortrait(
    val headline: String = "",
    val summary: String = "",
    val traits: List<Trait> = emptyList(),
    val listening: Listening = Listening(),
    val sound: Sound? = null,
    val engine: Engine = Engine(),
) {
    enum class Trait {
        NIGHT_OWL, EARLY_BIRD, AFTERNOON, EVENING,
        EXPLORER, COMFORT, DEVOTED, WIDE, ON_REPEAT,
        SKIPPER, FINISHER, WEEKENDER,
        HIGH_ENERGY, CALM, MINOR_KEYS,
    }

    @Immutable
    data class Listening(
        val plays: Int = 0,
        val artists: Int = 0,
        val songs: Int = 0,
        val listenedMs: Long = 0L,
        val activeDays: Int = 0,
        val sessions: Int = 0,
        val averageSessionMs: Long = 0L,
        val averageSessionSongs: Double = 0.0,
        val newArtists: Int = 0,
        val byHour: List<Int> = List(24) { 0 },
        val byPart: List<Double> = List(4) { 0.0 },
        val firstListenShare: Double? = null,
        val topArtistShare: Double? = null,
        val repeatShare: Double? = null,
        val skipShare: Double? = null,
        val finishShare: Double? = null,
        val weekendShare: Double? = null,
        val topArtists: List<TopEntry> = emptyList(),
    )

    @Immutable
    data class Sound(
        val energy: Double = 0.0,
        val valence: Double = 0.0,
        val danceability: Double = 0.0,
        val acousticness: Double = 0.0,
        val minorShare: Double = 0.0,
        val tempo: Double = 0.0,
        val bpm: Double = tempo,
        val sampled: Int = 0,
    )

    @Immutable
    data class Shift(
        val feature: String = "",
        val start: Double = 0.0,
        val now: Double = 0.0,
        val stronger: Boolean = false,
    )

    @Immutable
    data class Session(
        val songs: Int = 0,
        val through: Int = 0,
        val skipped: Int = 0,
        val discovery: Double = 0.0,
        val autoplaySkipStreak: Int = 0,
    )

    @Immutable
    data class Engine(
        val name: String = "On-device",
        val ready: Boolean = true,
        val examples: Int = 0,
        val learned: Int = 0,
        val moved: Double = 0.0,
        val discovery: Double = 0.0,
        val newArtistRate: Double = 0.0,
        val knownArtistRate: Double = 0.0,
        val smoothness: Double = 1.0,
        val songsRead: Int = 0,
        val soundReady: Boolean = false,
        val artistsKnown: Int = 0,
        val liked: Int = 0,
        val shifts: List<Shift> = emptyList(),
        val session: Session? = null,
        val detail: String = "",
    )

    companion object {
        const val DAYS = 90
        const val TOP = 5
        const val REPEAT_PLAYS = 3
        const val MIN_PLAYS = 10

        fun build(): ListenerPortrait = ListenerPortrait()
        fun now(
            @Suppress("UNUSED_PARAMETER") records: List<HistoryRecord>,
            @Suppress("UNUSED_PARAMETER") liked: List<Song> = emptyList(),
        ): ListenerPortrait = ListenerPortrait()
    }
}

