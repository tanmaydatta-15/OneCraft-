package com.tanmaydatta.onecraft.data.library

import android.content.Context
import androidx.compose.runtime.Immutable
import com.tanmaydatta.onecraft.data.model.Song
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object LibraryArtwork {
    private val _covers = MutableStateFlow<Map<String, String>>(emptyMap())
    val covers: StateFlow<Map<String, String>> = _covers.asStateFlow()

    fun coverFor(@Suppress("UNUSED_PARAMETER") id: String): String? = _covers.value[id]
    fun local(@Suppress("UNUSED_PARAMETER") url: String): String? = null
    fun setCover(id: String, url: String?) {
        _covers.value = if (url == null) _covers.value - id else _covers.value + (id to url)
    }
    fun keep(@Suppress("UNUSED_PARAMETER") urls: List<String?>, @Suppress("UNUSED_PARAMETER") opened: Boolean = false) = Unit
}

object LikedSync {
    @Immutable
    data class Status(val running: Boolean = false, val message: String? = null)

    private val _status = MutableStateFlow(Status())
    val status: StateFlow<Status> = _status.asStateFlow()

    fun sync(@Suppress("UNUSED_PARAMETER") context: Context? = null) = Unit
}

object YtmSync {
    @Immutable
    data class Status(
        val running: Boolean = false,
        val checking: Boolean = false,
        val current: String? = null,
        val index: Int = 0,
        val changed: Int = 0,
        val message: String? = null,
        val line: String? = null,
        val count: Int = 0,
        val total: Int = 0,
        val error: String? = null,
        val lastSynced: Long = 0L,
    )

    private val _status = MutableStateFlow(Status())
    val status: StateFlow<Status> = _status.asStateFlow()

    fun sync(@Suppress("UNUSED_PARAMETER") context: Context? = null) = Unit
    fun check(@Suppress("UNUSED_PARAMETER") force: Boolean = false) = Unit
}

enum class SmartSource(val label: String) {
    EVERYTHING("Everything"),
    HISTORY("Played"),
    LIKED("Liked"),
    DOWNLOADS("Downloads"),
}

enum class SmartMatch(val label: String) { ALL("All"), ANY("Any") }

enum class SmartSort(val label: String) {
    MOST_PLAYED("Most played"),
    RECENTLY_PLAYED("Recently played"),
    LONGEST_UNPLAYED("Longest unplayed"),
    NEWEST("Newest"),
    TITLE("Title"),
    ARTIST("Artist"),
    SHUFFLE("Shuffle"),
}

sealed interface SmartRule {
    @Immutable
    data class Plays(val atLeast: Int = 1, val withinDays: Int? = null) : SmartRule

    @Immutable
    data class NotPlayedFor(val days: Int = 90) : SmartRule

    @Immutable
    data class NewWithin(val days: Int = 30) : SmartRule

    @Immutable
    data class Artist(val name: String = "") : SmartRule

    data object Liked : SmartRule
    data object Downloaded : SmartRule
    data object Lossless : SmartRule
}

@Immutable
data class SmartRules(
    val from: SmartSource = SmartSource.EVERYTHING,
    val match: SmartMatch = SmartMatch.ALL,
    val conditions: List<SmartRule> = emptyList(),
    val sort: SmartSort = SmartSort.MOST_PLAYED,
    val limit: Int? = null,
) {
    val contradictory: Boolean get() = false
}

object SmartRulesSerializer : kotlinx.serialization.json.JsonSerializer<SmartRules> {
    fun encode(@Suppress("UNUSED_PARAMETER") rules: SmartRules): String = "{}"
    fun decode(@Suppress("UNUSED_PARAMETER") raw: String): SmartRules = SmartRules()
}

@Immutable
data class SmartPlaylist(
    val id: String = "",
    val name: String = "",
    val rules: SmartRules = SmartRules(),
    val songIds: List<String> = emptyList(),
    val coverUrl: String? = null,
    val createdAt: Long = 0L,
)

@Immutable
data class SongRef(
    val videoId: String = "",
    val title: String = "",
    val artist: String = "",
    val thumbnailUrl: String? = null,
    val durationText: String? = null,
) {
    fun toSong(): Song = Song(
        videoId = videoId,
        title = title,
        artist = artist,
        thumbnailUrl = thumbnailUrl,
        durationText = durationText,
    )
}

object SmartPlaylists {
    val presets: List<Pair<String, SmartRules>> = listOf(
        "Most played" to SmartRules(from = SmartSource.HISTORY, sort = SmartSort.MOST_PLAYED, limit = 50),
        "Recently played" to SmartRules(from = SmartSource.HISTORY, sort = SmartSort.RECENTLY_PLAYED, limit = 50),
        "Liked & downloaded" to SmartRules(from = SmartSource.LIKED, conditions = listOf(SmartRule.Downloaded)),
    )

    @Immutable
    data class Facts(
        val history: List<com.tanmaydatta.onecraft.data.history.HistoryRecord> = emptyList(),
        val liked: List<Song> = emptyList(),
        val downloads: Map<String, com.tanmaydatta.onecraft.data.download.DownloadEntry> = emptyMap(),
        val playlists: List<LocalPlaylist> = emptyList(),
    )

    private val _all = MutableStateFlow<List<SmartPlaylist>>(emptyList())
    val all: StateFlow<List<SmartPlaylist>> = _all.asStateFlow()

    private val _records = MutableStateFlow<List<SmartPlaylist>>(emptyList())
    val records: StateFlow<List<SmartPlaylist>> = _records.asStateFlow()

    fun get(id: String): SmartPlaylist? = _all.value.firstOrNull { it.id == id }
    fun create(name: String, rules: SmartRules): SmartPlaylist {
        val created = SmartPlaylist(id = "smart_${System.currentTimeMillis()}", name = name, rules = rules)
        _all.value = _all.value + created
        _records.value = _all.value
        return created
    }
    fun update(playlist: SmartPlaylist) {
        _all.value = _all.value.map { if (it.id == playlist.id) playlist else it }
        _records.value = _all.value
    }
    fun delete(id: String) {
        _all.value = _all.value.filterNot { it.id == id }
        _records.value = _all.value
    }
    fun resolve(@Suppress("UNUSED_PARAMETER") playlist: SmartPlaylist): List<Song> = emptyList()
    fun songs(
        @Suppress("UNUSED_PARAMETER") rules: SmartRules,
        @Suppress("UNUSED_PARAMETER") facts: Facts,
        @Suppress("UNUSED_PARAMETER") seed: Long = 0L,
    ): List<SongRef> = emptyList()
    fun artists(facts: Facts): List<String> =
        (facts.history.map { it.artist } + facts.liked.map { it.artist }).filter { it.isNotBlank() }.distinct()
    fun fold(text: String): String = text.trim().lowercase()
}

