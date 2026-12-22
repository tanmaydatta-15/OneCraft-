package com.tanmaydatta.onecraft.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.runtime.Immutable
import com.tanmaydatta.onecraft.data.model.Song
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

fun isYouTubeId(value: String?): Boolean =
    !value.isNullOrBlank() && value.length == 11 && value.all { it.isLetterOrDigit() || it == '_' || it == '-' }

object Pills {
    enum class Kind { INFO, DONE, ERROR }

    @Immutable
    data class Pill(
        val id: Long,
        val text: String,
        val kind: Kind = Kind.INFO,
        val action: String? = null,
        val onAction: (() -> Unit)? = null,
        val durationMs: Long = 2800L,
    )

    private var nextId = 1L
    private val _posted = kotlinx.coroutines.flow.MutableSharedFlow<Pill>(extraBufferCapacity = 16)
    val posted: kotlinx.coroutines.flow.SharedFlow<Pill> = _posted

    fun info(text: String, @Suppress("UNUSED_PARAMETER") context: Context? = null) {
        _posted.tryEmit(Pill(nextId++, text, Kind.INFO))
    }

    fun done(text: String, @Suppress("UNUSED_PARAMETER") context: Context? = null) {
        _posted.tryEmit(Pill(nextId++, text, Kind.DONE))
    }

    fun error(text: String, @Suppress("UNUSED_PARAMETER") context: Context? = null) {
        _posted.tryEmit(Pill(nextId++, text, Kind.ERROR))
    }

    fun withAction(text: String, actionLabel: String, onAction: () -> Unit) {
        _posted.tryEmit(Pill(nextId++, text, Kind.INFO, actionLabel, onAction))
    }

    fun dismiss(@Suppress("UNUSED_PARAMETER") id: Long? = null) = Unit
}

object UpdateCheck {
    @Immutable
    data class ApkAsset(
        val name: String = "",
        val url: String = "",
        val bytes: Long = 0L,
    )

    @Immutable
    data class Release(
        val version: String = "",
        val tag: String = "",
        val name: String = "",
        val notes: String = "",
        val page: String = "",
        val url: String = "",
        val apk: ApkAsset? = null,
        val apkUrl: String? = null,
        val sizeBytes: Long = 0L,
        val publishedAt: String = "",
    )

    @Immutable
    data class UpdateInfo(val version: String = "", val url: String = "")

    private val _available = MutableStateFlow<UpdateInfo?>(null)
    val available: StateFlow<UpdateInfo?> = _available.asStateFlow()

    private val _pending = MutableStateFlow<Release?>(null)
    val pending: StateFlow<Release?> = _pending.asStateFlow()

    private val _hasUpdate = MutableStateFlow(false)
    val hasUpdate: StateFlow<Boolean> = _hasUpdate.asStateFlow()

    fun setAvailable(version: String?, url: String = "") {
        val info = version?.let { UpdateInfo(it, url) }
        _available.value = info
        _pending.value = version?.let { Release(version = it, url = url, page = url) }
        _hasUpdate.value = !version.isNullOrBlank()
    }

    sealed interface Result {
        data class Newer(val release: Release) : Result
        data object UpToDate : Result
        data object NoReleases : Result
        data class Failed(val reason: String = "") : Result
    }

    suspend fun check(@Suppress("UNUSED_PARAMETER") manual: Boolean = false): Release? = null
    suspend fun checkNow(@Suppress("UNUSED_PARAMETER") context: Context): Result = Result.UpToDate
    fun schedule(@Suppress("UNUSED_PARAMETER") context: Context) = Unit
    suspend fun newest(@Suppress("UNUSED_PARAMETER") context: Context, current: Release): Release = current
}

object Ringtones {
    enum class Kind(val label: String) {
        RINGTONE("Ringtone"),
        NOTIFICATION("Notification"),
        ALARM("Alarm"),
    }

    val needsStoragePermission: Boolean
        get() = Build.VERSION.SDK_INT < Build.VERSION_CODES.Q

    fun allowed(context: Context): Boolean = Settings.System.canWrite(context)

    fun canUse(@Suppress("UNUSED_PARAMETER") song: Song): Boolean = false

    suspend fun set(
        @Suppress("UNUSED_PARAMETER") context: Context,
        @Suppress("UNUSED_PARAMETER") song: Song,
        @Suppress("UNUSED_PARAMETER") kind: Kind,
    ): Unit = throw UnsupportedOperationException("Ringtone export is wired in Batch 2")

    fun canWriteSettings(context: Context): Boolean = Settings.System.canWrite(context)

    fun askWriteSettings(context: Context) {
        runCatching {
            val intent = Intent(
                Settings.ACTION_MANAGE_WRITE_SETTINGS,
                Uri.parse("package:${context.packageName}"),
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        }
    }
}

@Immutable
data class CollectionResult(
    val songs: List<Song> = emptyList(),
)

@Immutable
data class ArtistSummary(
    val id: String = "",
    val name: String = "",
    val thumbnailUrl: String? = null,
)

object MusicRepository {
    private val _homeMore = MutableStateFlow<List<com.tanmaydatta.onecraft.data.model.HomeShelf>>(emptyList())
    val homeMore: StateFlow<List<com.tanmaydatta.onecraft.data.model.HomeShelf>> = _homeMore.asStateFlow()

    private val _seeds = MutableStateFlow<List<com.tanmaydatta.onecraft.data.reco.ArtistSeed>>(emptyList())
    val seeds: StateFlow<List<com.tanmaydatta.onecraft.data.reco.ArtistSeed>> = _seeds.asStateFlow()

    internal var homeProvider: (suspend () -> List<com.tanmaydatta.onecraft.data.model.HomeShelf>)? = null
    internal var searchProvider: (suspend (String, com.tanmaydatta.onecraft.data.model.SearchFilter) -> List<com.tanmaydatta.onecraft.data.model.SearchResult>)? = null
    internal var suggestionsProvider: (suspend (String) -> List<String>)? = null
    internal var collectionProvider: (suspend (String) -> CollectionResult)? = null

    fun homeLocale(): String = java.util.Locale.getDefault().toLanguageTag()
    suspend fun home(): List<com.tanmaydatta.onecraft.data.model.HomeShelf> =
        homeProvider?.invoke() ?: emptyList()
    fun refreshPicks(): kotlinx.coroutines.Deferred<List<com.tanmaydatta.onecraft.data.model.HomeShelf>> =
        kotlinx.coroutines.CompletableDeferred(emptyList())
    suspend fun libraryPlaylists(): List<com.tanmaydatta.onecraft.data.model.ShelfItem> = emptyList()
    fun typeOf(@Suppress("UNUSED_PARAMETER") id: String): com.tanmaydatta.onecraft.data.model.BrowseType = com.tanmaydatta.onecraft.data.model.BrowseType.PLAYLIST
    suspend fun collection(id: String): CollectionResult =
        collectionProvider?.invoke(id) ?: CollectionResult()
    suspend fun artistIdFor(@Suppress("UNUSED_PARAMETER") song: Song, @Suppress("UNUSED_PARAMETER") name: String): String? = null
    suspend fun artist(id: String): ArtistSummary = ArtistSummary(id = id, name = id)
    suspend fun search(
        query: String,
        limit: Int = 20,
    ): List<Song> {
        val results = search(query, com.tanmaydatta.onecraft.data.model.SearchFilter.SONGS)
        return results.mapNotNull {
            when (it) {
                is com.tanmaydatta.onecraft.data.model.SearchResult.TopTrack -> it.song
                is com.tanmaydatta.onecraft.data.model.SearchResult.Track -> it.song
                is com.tanmaydatta.onecraft.data.model.SearchResult.Browse -> null
            }
        }.take(limit)
    }
    suspend fun search(
        query: String,
        filter: com.tanmaydatta.onecraft.data.model.SearchFilter,
    ): List<com.tanmaydatta.onecraft.data.model.SearchResult> =
        searchProvider?.invoke(query, filter) ?: emptyList()
    suspend fun suggestions(query: String): List<String> =
        suggestionsProvider?.invoke(query) ?: emptyList()
    suspend fun searchPage(
        query: String,
        filter: com.tanmaydatta.onecraft.data.model.SearchFilter = com.tanmaydatta.onecraft.data.model.SearchFilter.ALL,
    ): Pair<List<com.tanmaydatta.onecraft.data.model.SearchResult>, String?> = search(query, filter) to null
    suspend fun searchMore(
        @Suppress("UNUSED_PARAMETER") continuation: String,
        @Suppress("UNUSED_PARAMETER") filter: com.tanmaydatta.onecraft.data.model.SearchFilter = com.tanmaydatta.onecraft.data.model.SearchFilter.ALL,
    ): Pair<List<com.tanmaydatta.onecraft.data.model.SearchResult>, String?> = emptyList<com.tanmaydatta.onecraft.data.model.SearchResult>() to null
    suspend fun resolve(@Suppress("UNUSED_PARAMETER") url: String): Song? = null
    suspend fun shelves(
        @Suppress("UNUSED_PARAMETER") browseId: String,
        @Suppress("UNUSED_PARAMETER") params: String? = null,
    ): List<com.tanmaydatta.onecraft.data.model.HomeShelf> = emptyList()
    fun refreshHomeRecommendations() = Unit
}
