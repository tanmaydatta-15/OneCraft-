package com.tanmaydatta.onecraft.data.history

import androidx.compose.runtime.Immutable
import com.tanmaydatta.onecraft.data.library.HiddenState
import com.tanmaydatta.onecraft.data.model.ShelfItem
import com.tanmaydatta.onecraft.data.model.Song
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.json.JsonElement

@Immutable
data class HistoryRecord(
    val videoId: String = "",
    val title: String = "",
    val artist: String = "",
    val album: String = "",
    val thumbnailUrl: String? = null,
    val durationText: String? = null,
    val durationMs: Long = 0L,
    val listenedMs: Long = 0L,
    val playedAt: Long = 0L,
) {
    fun toSong(): Song = Song(
        videoId = videoId,
        title = title,
        artist = artist,
        thumbnailUrl = thumbnailUrl,
        durationText = durationText,
    )
}

typealias PlayRecord = HistoryRecord

@Immutable
data class TopEntry(
    val key: String = "",
    val title: String = "",
    val name: String = title,
    val subtitle: String = "",
    val thumbnailUrl: String? = null,
    val plays: Int = 0,
    val listenedMs: Long = 0L,
    val song: Song? = null,
)

@Immutable
data class ReplaySummary(
    val periodLabel: String = "",
    val totalPlays: Int = 0,
    val totalMs: Long = 0L,
    val listenedMs: Long = totalMs,
    val artistCount: Int = 0,
    val albumCount: Int = 0,
    val songCount: Int = 0,
    val topSongs: List<TopEntry> = emptyList(),
    val topArtists: List<TopEntry> = emptyList(),
    val topAlbums: List<TopEntry> = emptyList(),
    val byHour: List<Long> = List(24) { 0L },
    val byWeekday: List<Long> = List(7) { 0L },
    val streakDays: Int = 0,
    val activeDays: Int = 0,
    val days: Int = 0,
    val newArtists: Int = 0,
    val mostActiveHour: Int = 0,
    val mostActiveDay: Int = 0,
    val biggestDay: Pair<Long, Long>? = null,
)

@Immutable
data class HistoryEntry(
    val song: Song,
    val playedAtMs: Long = 0L,
    val listenedMs: Long = 0L,
)

object History {
    const val MAX_RECORDS = 10_000
    private val _records = MutableStateFlow<List<HistoryRecord>>(emptyList())
    val records: StateFlow<List<HistoryRecord>> = _records.asStateFlow()

    private val _entries = MutableStateFlow<List<HistoryEntry>>(emptyList())
    val entries: StateFlow<List<HistoryEntry>> = _entries.asStateFlow()

    private val _recent = MutableStateFlow<List<Song>>(emptyList())
    val recent: StateFlow<List<Song>> = _recent.asStateFlow()

    fun summary(@Suppress("UNUSED_PARAMETER") days: Int? = null): ReplaySummary = ReplaySummary()
    fun replay(
        @Suppress("UNUSED_PARAMETER") records: List<HistoryRecord> = _records.value,
        @Suppress("UNUSED_PARAMETER") days: Int? = null,
    ): ReplaySummary = ReplaySummary()
    fun replay(
        @Suppress("UNUSED_PARAMETER") records: List<HistoryRecord>,
        @Suppress("UNUSED_PARAMETER") sinceMs: Long,
    ): ReplaySummary = ReplaySummary()
    fun clear() {
        _records.value = emptyList()
        _entries.value = emptyList()
        _recent.value = emptyList()
    }
    fun remove(@Suppress("UNUSED_PARAMETER") videoId: String) = Unit
    fun recentSongs(limit: Int = 20): List<Song> = _recent.value.take(limit)
    fun recents(
        records: List<HistoryRecord> = _records.value,
        limit: Int = 20,
    ): List<Song> = records.distinctBy { it.videoId }.take(limit).map { it.toSong() }
    fun exportJson(): JsonElement = kotlinx.serialization.json.JsonObject()
    fun importJson(@Suppress("UNUSED_PARAMETER") element: JsonElement) = Unit
}

object SpeedDial {
    const val TITLE = "Speed dial"
    const val ON_HOME = 9
    private val _items = MutableStateFlow<List<Song>>(emptyList())
    val items: StateFlow<List<Song>> = _items.asStateFlow()

    fun isSpeedDial(title: String): Boolean = title.equals(TITLE, ignoreCase = true)
    fun songs(limit: Int = 9): List<Song> = _items.value.take(limit)
    fun fromHistory(
        @Suppress("UNUSED_PARAMETER") records: List<HistoryRecord>,
        @Suppress("UNUSED_PARAMETER") collections: Map<String, Int> = emptyMap(),
        @Suppress("UNUSED_PARAMETER") limit: Int = 27,
    ): List<ShelfItem> = emptyList()
    fun personalized(local: List<ShelfItem>, remote: List<ShelfItem>): List<ShelfItem> =
        if (remote.isNotEmpty()) remote else local
}

object ListenedCollections {
    private val _plays = MutableStateFlow<Map<String, Int>>(emptyMap())
    val plays: StateFlow<Map<String, Int>> = _plays.asStateFlow()
    fun clear() { _plays.value = emptyMap() }
}

@Immutable
data class MixEntry(
    val id: String = "",
    val title: String = "",
    val subtitle: String = "",
    val songs: List<Song> = emptyList(),
    val covers: List<String> = emptyList(),
)

object DailyMixes {
    @Immutable
    data class Mix(
        val id: String = "",
        val title: String = "",
        val subtitle: String = "",
        val songs: List<Song> = emptyList(),
        val covers: List<String> = emptyList(),
    )
    fun build(
        @Suppress("UNUSED_PARAMETER") records: List<HistoryRecord>,
        @Suppress("UNUSED_PARAMETER") hidden: HiddenState = HiddenState(),
    ): List<Mix> = emptyList()
}

object GenreMixes {
    fun build(
        @Suppress("UNUSED_PARAMETER") records: List<HistoryRecord>,
        @Suppress("UNUSED_PARAMETER") genreOf: (String) -> String?,
        @Suppress("UNUSED_PARAMETER") hidden: HiddenState = HiddenState(),
    ): List<DailyMixes.Mix> = emptyList()

    fun favourites(
        @Suppress("UNUSED_PARAMETER") records: List<HistoryRecord>,
        @Suppress("UNUSED_PARAMETER") genreOf: (String) -> String?,
        @Suppress("UNUSED_PARAMETER") hidden: HiddenState = HiddenState(),
    ): LinkedHashMap<String, List<Song>> = LinkedHashMap()
}

object MixSnapshots {
    const val GENRES = "genres"
    fun mixes(@Suppress("UNUSED_PARAMETER") key: String): StateFlow<List<DailyMixes.Mix>> =
        MutableStateFlow(emptyList())
    fun due(@Suppress("UNUSED_PARAMETER") key: String, @Suppress("UNUSED_PARAMETER") ids: List<String>): Boolean = false
    fun save(@Suppress("UNUSED_PARAMETER") key: String, @Suppress("UNUSED_PARAMETER") mixes: List<DailyMixes.Mix>) = Unit
}

object Streaks {
    @Immutable
    data class Streak(val current: Int = 0, val longest: Int = 0, val activeToday: Boolean = false)

    sealed interface Badge {
        data class DayStreak(val days: Int) : Badge
        data class NewArtists(val count: Int) : Badge
        data class ArtistHours(val artist: String, val hours: Int) : Badge
    }

    fun of(@Suppress("UNUSED_PARAMETER") records: List<HistoryRecord>): Streak = Streak()
    fun badges(@Suppress("UNUSED_PARAMETER") records: List<HistoryRecord>): List<Badge> = emptyList()
}

object ArtistFaces {
    fun cached(@Suppress("UNUSED_PARAMETER") name: String): String? = null
    suspend fun photoFor(
        @Suppress("UNUSED_PARAMETER") name: String,
        @Suppress("UNUSED_PARAMETER") artistId: String? = null,
    ): String? = null
}

object Wrapped {
    fun available(): Boolean = false
    fun mainArtist(artist: String): String = artist.split(",", "&", "feat.", "ft.").firstOrNull()?.trim().orEmpty()
    fun year(): Int = java.util.Calendar.getInstance().get(java.util.Calendar.YEAR)
}

object Daylist {
    fun partAt(@Suppress("UNUSED_PARAMETER") millis: Long = System.currentTimeMillis()): String = "day"
    fun current(
        @Suppress("UNUSED_PARAMETER") records: List<HistoryRecord> = emptyList(),
        @Suppress("UNUSED_PARAMETER") hidden: HiddenState = HiddenState(),
    ): DailyMixes.Mix? = null
    fun build(
        @Suppress("UNUSED_PARAMETER") records: List<HistoryRecord> = emptyList(),
        @Suppress("UNUSED_PARAMETER") hidden: HiddenState = HiddenState(),
        @Suppress("UNUSED_PARAMETER") part: String = "day",
    ): DailyMixes.Mix? = null
    fun build(
        @Suppress("UNUSED_PARAMETER") records: List<HistoryRecord>,
        @Suppress("UNUSED_PARAMETER") genreOf: (String) -> String?,
        @Suppress("UNUSED_PARAMETER") hidden: HiddenState = HiddenState(),
    ): DailyMixes.Mix? = null
}

object GenreDiscover {
    fun build(
        @Suppress("UNUSED_PARAMETER") records: List<HistoryRecord> = emptyList(),
        @Suppress("UNUSED_PARAMETER") genreOf: (String) -> String? = { null },
        @Suppress("UNUSED_PARAMETER") hidden: HiddenState = HiddenState(),
    ): List<DailyMixes.Mix> = emptyList()
}

typealias ListeningHistoryTarget = com.tanmaydatta.onecraft.data.settings.ListeningHistoryTarget




