package com.tanmaydatta.onecraft.data

import android.content.Context
import androidx.compose.runtime.Immutable
import com.tanmaydatta.onecraft.data.model.BrowseItem
import com.tanmaydatta.onecraft.data.model.HomeShelf
import com.tanmaydatta.onecraft.data.model.MoodGenre
import com.tanmaydatta.onecraft.data.model.ShelfItem
import com.tanmaydatta.onecraft.data.model.Song
import com.tanmaydatta.onecraft.data.radio.ApproxLocation
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object ContentFilter {
    fun allows(@Suppress("UNUSED_PARAMETER") song: Song): Boolean = true
    fun filter(songs: List<Song>): List<Song> = songs
    fun songs(songs: List<Song>, @Suppress("UNUSED_PARAMETER") hideExplicit: Boolean = false): List<Song> = songs
    fun shelves(shelves: List<HomeShelf>, @Suppress("UNUSED_PARAMETER") hideExplicit: Boolean = false): List<HomeShelf> = shelves
}

class LibrarySignedOut(message: String = "Signed out") : Exception(message)

object DataPolicy {
    private val _now = MutableStateFlow(false)
    val now: StateFlow<Boolean> = _now.asStateFlow()
    fun saving(): Boolean = _now.value
}

object Contributors {
    @Immutable
    data class Person(
        val name: String = "",
        val avatarUrl: String = "",
        val profileUrl: String = "",
    )

    suspend fun people(): List<Person>? = emptyList()
}

@Immutable
data class ExploreFeed(
    val shelves: List<HomeShelf> = emptyList(),
    val moods: List<MoodGenre> = emptyList(),
) {
    enum class Kind(val label: String) {
        NEW_RELEASES("New releases"),
        CHARTS("Charts"),
        MOODS("Moods"),
        TRENDING("Trending"),
        VIDEOS("Videos"),
        PODCASTS("Podcasts"),
    }

    @Immutable
    data class Artist(
        val browseId: String = "",
        val name: String = "",
        val thumbnailUrl: String? = null,
    )

    sealed interface Tile {
        val key: String
        val kind: Kind

        @Immutable
        data class Mood(
            override val key: String,
            val mood: MoodGenre,
            override val kind: Kind = Kind.MOODS,
        ) : Tile

        @Immutable
        data class Item(
            override val key: String,
            val item: ShelfItem,
            override val kind: Kind = Kind.TRENDING,
            val from: String = "",
            val wide: Boolean = false,
        ) : Tile
    }

    @Immutable
    data class Canvas(
        val tiles: List<Tile> = emptyList(),
        val artists: List<Artist> = emptyList(),
        val shelves: List<HomeShelf> = emptyList(),
        val moods: List<MoodGenre> = emptyList(),
    )

    companion object {
        internal var canvasProvider: (suspend () -> Canvas)? = null
        suspend fun load(@Suppress("UNUSED_PARAMETER") force: Boolean = false): Canvas =
            canvasProvider?.invoke() ?: Canvas()
        suspend fun canvas(@Suppress("UNUSED_PARAMETER") force: Boolean = false): Canvas =
            canvasProvider?.invoke() ?: Canvas()
    }
}

object Festivals {
    @Immutable
    data class Festival(
        val id: String = "",
        val name: String = "",
        val greeting: String = "",
        val country: String = "",
        val colors: List<Long> = emptyList(),
    )

    val current: Festival? = null
    fun forLocation(@Suppress("UNUSED_PARAMETER") loc: ApproxLocation?): Festival? = null
    fun dismissed(@Suppress("UNUSED_PARAMETER") context: Context, @Suppress("UNUSED_PARAMETER") id: String): Boolean = false
    fun dismiss(@Suppress("UNUSED_PARAMETER") context: Context, @Suppress("UNUSED_PARAMETER") id: String) = Unit
    fun dismiss(@Suppress("UNUSED_PARAMETER") context: Context, @Suppress("UNUSED_PARAMETER") festival: Festival) = Unit
    fun promptNeeded(@Suppress("UNUSED_PARAMETER") context: Context): Boolean = false
    fun asked(@Suppress("UNUSED_PARAMETER") context: Context): Boolean = true
    fun country(@Suppress("UNUSED_PARAMETER") context: Context): String? = null
    fun answered(@Suppress("UNUSED_PARAMETER") context: Context, @Suppress("UNUSED_PARAMETER") allowed: Boolean = false) = Unit
    fun today(@Suppress("UNUSED_PARAMETER") context: Context): Festival? = null
    suspend fun detect(@Suppress("UNUSED_PARAMETER") context: Context): Festival? = null
}

object UpdateLock {
    private val _required = MutableStateFlow(false)
    val required: StateFlow<Boolean> = _required.asStateFlow()

    private val _minVersion = MutableStateFlow<String?>(null)
    val minVersion: StateFlow<String?> = _minVersion.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()
}

object Updater {
    @Immutable
    data class Release(
        val version: String = "",
        val tag: String = "",
        val name: String = version,
        val notes: String = "",
        val url: String = "",
        val apkUrl: String? = null,
        val bytes: Long = 0L,
        val sizeBytes: Long = bytes,
    )

    sealed interface Status {
        data object Idle : Status
        data object Checking : Status
        data class Downloading(val progress: Float = 0f, val bytes: Long = 0L, val total: Long = 0L) : Status
        data class Ready(val release: Release, val path: String = "") : Status
        data class Error(val message: String = "") : Status
    }

    private val _status = MutableStateFlow<Status>(Status.Idle)
    val status: StateFlow<Status> = _status.asStateFlow()

    suspend fun check(@Suppress("UNUSED_PARAMETER") context: Context, @Suppress("UNUSED_PARAMETER") manual: Boolean = false): Release? = null
    fun download(@Suppress("UNUSED_PARAMETER") context: Context, @Suppress("UNUSED_PARAMETER") release: Release) = Unit
    suspend fun download(
        @Suppress("UNUSED_PARAMETER") context: Context,
        @Suppress("UNUSED_PARAMETER") release: com.tanmaydatta.onecraft.data.UpdateCheck.Release,
        @Suppress("UNUSED_PARAMETER") onProgress: (Float) -> Unit = {},
    ): java.io.File = throw UnsupportedOperationException("Use OneCraft Auto-Update")
    fun install(@Suppress("UNUSED_PARAMETER") context: Context, @Suppress("UNUSED_PARAMETER") path: String) = Unit
    fun install(@Suppress("UNUSED_PARAMETER") context: Context, @Suppress("UNUSED_PARAMETER") file: java.io.File): String = ""
    fun cancel() { _status.value = Status.Idle }
    fun skip(@Suppress("UNUSED_PARAMETER") context: Context, @Suppress("UNUSED_PARAMETER") version: String) = Unit
    fun cachedBytes(@Suppress("UNUSED_PARAMETER") context: Context): Long = 0L
    fun clearCache(@Suppress("UNUSED_PARAMETER") context: Context) = Unit
    fun deleteCached(@Suppress("UNUSED_PARAMETER") context: Context) = Unit
    fun canInstall(@Suppress("UNUSED_PARAMETER") context: Context): Boolean = true
    fun allowInstallsIntent(@Suppress("UNUSED_PARAMETER") context: Context): android.content.Intent =
        android.content.Intent(android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES)
    val newest: StateFlow<Release?> = MutableStateFlow(null)
    val page: String = ""
    val apk: String? = null
}

