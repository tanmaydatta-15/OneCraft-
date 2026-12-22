package com.tanmaydatta.onecraft.data.library

import androidx.compose.runtime.Immutable
import com.tanmaydatta.onecraft.data.model.PlaylistPrivacy
import com.tanmaydatta.onecraft.data.model.Song
import com.tanmaydatta.onecraft.data.model.UserPlaylist
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

@Immutable
data class LocalPlaylist(
    val id: String,
    val name: String,
    val songs: List<Song> = emptyList(),
    val coverUrls: List<String> = emptyList(),
    val privacy: PlaylistPrivacy = PlaylistPrivacy.PRIVATE,
    val spotifyId: String? = null,
    val coverUrl: String? = null,
    val remoteId: String? = null,
    val synced: Boolean = false,
    val createdAt: Long = 0L,
)

@Immutable
data class SavedList(
    val browseId: String,
    val title: String,
    val subtitle: String = "",
    val thumbnailUrl: String? = null,
) {
    companion object {
        private val _ids = MutableStateFlow<Set<String>>(emptySet())
        val ids: StateFlow<Set<String>> = _ids.asStateFlow()

        fun isSaved(id: String): Boolean = id in _ids.value
        fun setSaved(id: String, saved: Boolean) {
            _ids.value = if (saved) _ids.value + id else _ids.value - id
        }
    }
}

@Immutable
data class HiddenArtist(
    val key: String,
    val name: String,
)

@Immutable
data class HiddenState(
    val songs: List<Song> = emptyList(),
    val artists: List<HiddenArtist> = emptyList(),
) {
    fun hidesSong(videoId: String): Boolean = songs.any { it.videoId == videoId }
    fun hidesArtist(name: String, @Suppress("UNUSED_PARAMETER") browseId: String? = null): Boolean {
        val norm = HiddenList.normalize(name)
        return artists.any { it.key == norm }
    }
    fun songs(list: List<Song>): List<Song> {
        if (songs.isEmpty()) return list
        val hiddenIds = songs.mapTo(HashSet()) { it.videoId }
        return list.filterNot { it.videoId in hiddenIds }
    }
    fun shelves(list: List<com.tanmaydatta.onecraft.data.model.HomeShelf>): List<com.tanmaydatta.onecraft.data.model.HomeShelf> = list
    fun records(list: List<com.tanmaydatta.onecraft.data.history.HistoryRecord>): List<com.tanmaydatta.onecraft.data.history.HistoryRecord> = list
    val isEmpty: Boolean get() = songs.isEmpty() && artists.isEmpty()
}

@Immutable
data class ResumePoint(
    val fraction: Float = 0f,
    val positionMs: Long = 0L,
)

object LibraryStore {
    private val _likedIds = MutableStateFlow<Set<String>>(emptySet())
    val likedIds: StateFlow<Set<String>> = _likedIds.asStateFlow()

    private val _ready = MutableStateFlow(true)
    val ready: StateFlow<Boolean> = _ready.asStateFlow()

    private val _liked = MutableStateFlow<List<Song>>(emptyList())
    val liked: StateFlow<List<Song>> = _liked.asStateFlow()

    private val _playlists = MutableStateFlow<List<LocalPlaylist>>(emptyList())
    val playlists: StateFlow<List<LocalPlaylist>> = _playlists.asStateFlow()

    private val _savedLists = MutableStateFlow<List<SavedList>>(emptyList())
    val savedLists: StateFlow<List<SavedList>> = _savedLists.asStateFlow()

    private val _hidden = MutableStateFlow(HiddenState())
    val hidden: StateFlow<HiddenState> = _hidden.asStateFlow()

    val smartPlaylists: StateFlow<List<SmartPlaylist>> get() = SmartPlaylists.all

    internal var onSetLiked: ((String, Boolean) -> Unit)? = null
    internal var onCreatePlaylist: ((String, String?) -> Unit)? = null
    internal var onDeletePlaylist: ((String) -> Unit)? = null
    internal var onAddToPlaylist: ((String, List<Song>) -> Unit)? = null
    internal var onRemoveFromPlaylist: ((String, Collection<String>) -> Unit)? = null

    internal fun syncFromOneCraft(likedSongs: List<Song>, localPlaylists: List<LocalPlaylist>) {
        _liked.value = likedSongs
        _likedIds.value = likedSongs.mapTo(HashSet()) { it.videoId }
        _playlists.value = localPlaylists
    }

    fun smartPlaylist(id: String): SmartPlaylist? = SmartPlaylists.get(id)

    fun createSmartPlaylist(name: String, rules: SmartRules): String =
        SmartPlaylists.create(name, rules).id

    fun updateSmartPlaylist(id: String, name: String, rules: SmartRules) {
        val existing = SmartPlaylists.get(id) ?: return
        SmartPlaylists.update(existing.copy(name = name, rules = rules))
    }

    fun deleteSmartPlaylist(id: String) = SmartPlaylists.delete(id)

    fun playlist(id: String): LocalPlaylist? = _playlists.value.firstOrNull { it.id == id }

    fun renamePlaylist(id: String, name: String) {
        _playlists.value = _playlists.value.map { if (it.id == id) it.copy(name = name) else it }
    }

    fun deletePlaylist(id: String) {
        _playlists.value = _playlists.value.filterNot { it.id == id }
        onDeletePlaylist?.invoke(id)
    }

    fun setPlaylistPrivacy(id: String, privacy: PlaylistPrivacy) {
        _playlists.value = _playlists.value.map { if (it.id == id) it.copy(privacy = privacy) else it }
    }

    fun removeFromPlaylist(playlistId: String, videoId: String) {
        removeSongsFromPlaylist(playlistId, listOf(videoId))
    }

    fun isLiked(videoId: String): Boolean = videoId in _likedIds.value

    fun setLiked(videoId: String, liked: Boolean) {
        _likedIds.value = if (liked) _likedIds.value + videoId else _likedIds.value - videoId
        onSetLiked?.invoke(videoId, liked)
    }

    fun setLiked(song: Song, liked: Boolean) {
        _likedIds.value = if (liked) _likedIds.value + song.videoId else _likedIds.value - song.videoId
        _liked.value = if (liked) {
            (_liked.value.filterNot { it.videoId == song.videoId }) + song
        } else {
            _liked.value.filterNot { it.videoId == song.videoId }
        }
        onSetLiked?.invoke(song.videoId, liked)
    }

    fun toggleLike(song: Song): Boolean {
        val next = song.videoId !in _likedIds.value
        setLiked(song, next)
        return next
    }

    fun dislike(@Suppress("UNUSED_PARAMETER") song: Song) = Unit

    fun hideSong(videoId: String) {
        if (_hidden.value.songs.none { it.videoId == videoId }) {
            _hidden.value = _hidden.value.copy(songs = _hidden.value.songs + Song(videoId = videoId, title = ""))
        }
    }

    fun hideSong(song: Song) {
        if (_hidden.value.songs.none { it.videoId == song.videoId }) {
            _hidden.value = _hidden.value.copy(songs = _hidden.value.songs + song)
        }
    }

    fun unhideSong(videoId: String) {
        _hidden.value = _hidden.value.copy(songs = _hidden.value.songs.filterNot { it.videoId == videoId })
    }

    fun hideArtist(name: String) {
        val key = HiddenList.normalize(name)
        if (_hidden.value.artists.none { it.key == key }) {
            _hidden.value = _hidden.value.copy(artists = _hidden.value.artists + HiddenArtist(key, name))
        }
    }

    fun hideArtist(song: Song) {
        val main = HiddenList.mainArtist(song.artist)
        if (main.isNotBlank()) hideArtist(main)
    }

    fun unhideArtist(key: String) {
        val norm = HiddenList.normalize(key)
        _hidden.value = _hidden.value.copy(artists = _hidden.value.artists.filterNot { it.key == norm })
    }

    fun setSaved(item: SavedList, saved: Boolean) {
        _savedLists.value = if (saved) {
            _savedLists.value.filterNot { it.browseId == item.browseId } + item
        } else {
            _savedLists.value.filterNot { it.browseId == item.browseId }
        }
    }

    fun addToPlaylist(playlistId: String, song: Song) = addAllToPlaylist(playlistId, listOf(song))

    fun addToPlaylist(playlistId: String, songs: List<Song>) = addAllToPlaylist(playlistId, songs)

    fun addAllToPlaylist(playlist: LocalPlaylist, songs: List<Song>) = addAllToPlaylist(playlist.id, songs)

    fun addAllToPlaylist(playlistId: String, songs: List<Song>) {
        _playlists.value = _playlists.value.map { p ->
            if (p.id == playlistId) {
                val existing = p.songs.mapTo(HashSet()) { it.videoId }
                p.copy(songs = p.songs + songs.filter { it.videoId !in existing })
            } else p
        }
        onAddToPlaylist?.invoke(playlistId, songs)
    }

    fun removeSongsFromPlaylist(playlistId: String, videoIds: Collection<String>) {
        val remove = videoIds.toHashSet()
        _playlists.value = _playlists.value.map { p ->
            if (p.id == playlistId) p.copy(songs = p.songs.filterNot { it.videoId in remove }) else p
        }
        onRemoveFromPlaylist?.invoke(playlistId, videoIds)
    }

    fun createPlaylist(name: String, songs: List<Song> = emptyList()): LocalPlaylist {
        val created = LocalPlaylist(id = "local_${System.currentTimeMillis()}", name = name, songs = songs)
        _playlists.value = _playlists.value + created
        onCreatePlaylist?.invoke(name, songs.firstOrNull()?.videoId)
        return created
    }

    fun createPlaylist(name: String, firstSong: Song, privacy: PlaylistPrivacy? = PlaylistPrivacy.PRIVATE): LocalPlaylist {
        val created = LocalPlaylist(
            id = "local_${System.currentTimeMillis()}",
            name = name,
            songs = listOf(firstSong),
            privacy = privacy ?: PlaylistPrivacy.PRIVATE,
        )
        _playlists.value = _playlists.value + created
        onCreatePlaylist?.invoke(name, firstSong.videoId)
        return created
    }

    fun createPlaylist(name: String, privacy: PlaylistPrivacy?): String {
        val created = LocalPlaylist(
            id = "local_${System.currentTimeMillis()}",
            name = name,
            privacy = privacy ?: PlaylistPrivacy.PRIVATE,
        )
        _playlists.value = _playlists.value + created
        onCreatePlaylist?.invoke(name, null)
        return created.id
    }

    fun deletePlaylist(id: String, @Suppress("UNUSED_PARAMETER") alsoOnAccount: Boolean = false) {
        _playlists.value = _playlists.value.filterNot { it.id == id }
        onDeletePlaylist?.invoke(id)
    }

    fun saveToAccount(
        @Suppress("UNUSED_PARAMETER") id: String,
        @Suppress("UNUSED_PARAMETER") privacy: PlaylistPrivacy,
    ) = Unit

    fun removeFromPlaylist(playlistId: String, index: Int) {
        _playlists.value = _playlists.value.map { p ->
            if (p.id == playlistId && index in p.songs.indices) {
                p.copy(songs = p.songs.filterIndexed { i, _ -> i != index })
            } else p
        }
    }

    data class RemovedPlaylistSong(val playlistId: String, val index: Int, val song: Song)

    fun removeUndoably(playlistId: String, index: Int): RemovedPlaylistSong? {
        val playlist = _playlists.value.firstOrNull { it.id == playlistId } ?: return null
        val song = playlist.songs.getOrNull(index) ?: return null
        removeFromPlaylist(playlistId, index)
        return RemovedPlaylistSong(playlistId, index, song)
    }

    fun undoRemove(removed: RemovedPlaylistSong) {
        _playlists.value = _playlists.value.map { p ->
            if (p.id == removed.playlistId) {
                val next = p.songs.toMutableList()
                next.add(removed.index.coerceIn(0, next.size), removed.song)
                p.copy(songs = next)
            } else p
        }
    }

    fun exportJson(): kotlinx.serialization.json.JsonElement = kotlinx.serialization.json.JsonObject()
    fun importJson(@Suppress("UNUSED_PARAMETER") element: kotlinx.serialization.json.JsonElement) = Unit
}

object LibraryCache {
    private val _owned = MutableStateFlow<List<UserPlaylist>>(emptyList())
    val owned: StateFlow<List<UserPlaylist>> = _owned.asStateFlow()

    private val _playlists = MutableStateFlow<List<com.tanmaydatta.onecraft.data.model.ShelfItem>>(emptyList())
    val playlists: StateFlow<List<com.tanmaydatta.onecraft.data.model.ShelfItem>> = _playlists.asStateFlow()

    fun playlistBytes(): Long = 0L
    fun clearPlaylists() { _playlists.value = emptyList() }
    fun collection(@Suppress("UNUSED_PARAMETER") id: String): com.tanmaydatta.onecraft.data.CollectionResult? = null
}

object HiddenList {
    private val _songs = MutableStateFlow<Set<String>>(emptySet())
    val songs: StateFlow<Set<String>> = _songs.asStateFlow()
    private val _artists = MutableStateFlow<Set<String>>(emptySet())
    val artists: StateFlow<Set<String>> = _artists.asStateFlow()

    fun normalize(name: String): String = name.trim().lowercase()
    fun mainArtist(artist: String): String = artist.split(",", "&", "feat.", "ft.").firstOrNull()?.trim().orEmpty()

    fun hideSong(videoId: String) { _songs.value = _songs.value + videoId }
    fun hideArtist(name: String) { _artists.value = _artists.value + name }
    fun unhideSong(videoId: String) { _songs.value = _songs.value - videoId }
    fun unhideArtist(name: String) { _artists.value = _artists.value - name }
}

object PlaylistLinks {
    fun pickable(@Suppress("UNUSED_PARAMETER") playlistId: String): Boolean = false
    fun pickable(
        @Suppress("UNUSED_PARAMETER") account: List<UserPlaylist>,
        @Suppress("UNUSED_PARAMETER") owned: List<UserPlaylist>,
        @Suppress("UNUSED_PARAMETER") local: List<LocalPlaylist>,
    ): List<UserPlaylist> = emptyList()
    @JvmName("pickableShelves")
    fun pickable(
        @Suppress("UNUSED_PARAMETER") account: List<com.tanmaydatta.onecraft.data.model.ShelfItem>,
        @Suppress("UNUSED_PARAMETER") owned: List<UserPlaylist>,
        @Suppress("UNUSED_PARAMETER") local: List<LocalPlaylist>,
    ): List<UserPlaylist> = emptyList()
    fun link(@Suppress("UNUSED_PARAMETER") localId: String, @Suppress("UNUSED_PARAMETER") remoteId: String) = Unit
    fun unlinked(
        account: List<com.tanmaydatta.onecraft.data.model.ShelfItem>,
        local: List<LocalPlaylist>,
    ): List<com.tanmaydatta.onecraft.data.model.ShelfItem> {
        val linkedIds = local.mapNotNullTo(HashSet()) { it.remoteId }
        return account.filterNot { it.browseId in linkedIds }
    }
}

@Immutable
data class PlaylistEdit(
    val playlist: String = "",
    val kind: Kind = Kind.CREATE,
) {
    enum class Kind { CREATE, UPDATE, DELETE }
}

object PlaylistSync {
    private val _pending = MutableStateFlow<List<PlaylistEdit>>(emptyList())
    val pending: StateFlow<List<PlaylistEdit>> = _pending.asStateFlow()

    fun refresh(@Suppress("UNUSED_PARAMETER") force: Boolean = false): kotlinx.coroutines.Job =
        kotlinx.coroutines.Job().apply { complete() }

    fun refresh(@Suppress("UNUSED_PARAMETER") id: String): kotlinx.coroutines.Job = refresh(false)

    fun saveToAccount(
        @Suppress("UNUSED_PARAMETER") playlist: LocalPlaylist,
        @Suppress("UNUSED_PARAMETER") privacy: PlaylistPrivacy = PlaylistPrivacy.PRIVATE,
        onResult: (Boolean) -> Unit = {},
    ) = onResult(false)

    suspend fun addAllToAccountPlaylist(
        @Suppress("UNUSED_PARAMETER") playlistId: String,
        @Suppress("UNUSED_PARAMETER") songs: List<Song>,
    ): Result<Unit> = Result.success(Unit)

    fun addAllToAccountPlaylist(
        @Suppress("UNUSED_PARAMETER") playlistId: String,
        @Suppress("UNUSED_PARAMETER") songs: List<Song>,
        onResult: (Boolean) -> Unit,
    ) = onResult(false)

    fun addToAccountPlaylist(
        @Suppress("UNUSED_PARAMETER") playlistId: String,
        @Suppress("UNUSED_PARAMETER") song: Song,
        onResult: (Boolean) -> Unit,
    ) = onResult(false)

    fun removeFromAccountPlaylist(
        @Suppress("UNUSED_PARAMETER") playlistId: String,
        @Suppress("UNUSED_PARAMETER") songs: List<Song>,
        onResult: (Boolean) -> Unit,
    ) = onResult(false)
}

object ResumePoints {
    private val _points = MutableStateFlow<Map<String, ResumePoint>>(emptyMap())
    val points: StateFlow<Map<String, ResumePoint>> = _points.asStateFlow()
}
