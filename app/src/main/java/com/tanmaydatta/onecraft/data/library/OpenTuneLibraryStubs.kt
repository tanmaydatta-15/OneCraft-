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
    val songs: Set<String> = emptySet(),
    val artists: List<HiddenArtist> = emptyList(),
) {
    fun hidesSong(videoId: String): Boolean = videoId in songs
}

@Immutable
data class ResumePoint(
    val fraction: Float = 0f,
    val positionMs: Long = 0L,
)

object LibraryStore {
    private val _likedIds = MutableStateFlow<Set<String>>(emptySet())
    val likedIds: StateFlow<Set<String>> = _likedIds.asStateFlow()

    private val _liked = MutableStateFlow<List<Song>>(emptyList())
    val liked: StateFlow<List<Song>> = _liked.asStateFlow()

    private val _playlists = MutableStateFlow<List<LocalPlaylist>>(emptyList())
    val playlists: StateFlow<List<LocalPlaylist>> = _playlists.asStateFlow()

    private val _savedLists = MutableStateFlow<List<SavedList>>(emptyList())
    val savedLists: StateFlow<List<SavedList>> = _savedLists.asStateFlow()

    private val _hidden = MutableStateFlow(HiddenState())
    val hidden: StateFlow<HiddenState> = _hidden.asStateFlow()

    fun playlist(id: String): LocalPlaylist? = _playlists.value.firstOrNull { it.id == id }

    fun isLiked(videoId: String): Boolean = videoId in _likedIds.value

    fun setLiked(videoId: String, liked: Boolean) {
        _likedIds.value = if (liked) _likedIds.value + videoId else _likedIds.value - videoId
    }

    fun setLiked(song: Song, liked: Boolean) {
        setLiked(song.videoId, liked)
        _liked.value = if (liked) {
            (_liked.value.filterNot { it.videoId == song.videoId }) + song
        } else {
            _liked.value.filterNot { it.videoId == song.videoId }
        }
    }

    fun toggleLike(song: Song): Boolean {
        val next = song.videoId !in _likedIds.value
        setLiked(song, next)
        return next
    }

    fun dislike(@Suppress("UNUSED_PARAMETER") song: Song) = Unit

    fun hideSong(videoId: String) {
        _hidden.value = _hidden.value.copy(songs = _hidden.value.songs + videoId)
    }

    fun hideSong(song: Song) = hideSong(song.videoId)

    fun unhideSong(videoId: String) {
        _hidden.value = _hidden.value.copy(songs = _hidden.value.songs - videoId)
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

    fun addAllToPlaylist(playlistId: String, songs: List<Song>) {
        _playlists.value = _playlists.value.map { p ->
            if (p.id == playlistId) {
                val existing = p.songs.mapTo(HashSet()) { it.videoId }
                p.copy(songs = p.songs + songs.filter { it.videoId !in existing })
            } else p
        }
    }

    fun removeSongsFromPlaylist(playlistId: String, videoIds: Collection<String>) {
        val remove = videoIds.toHashSet()
        _playlists.value = _playlists.value.map { p ->
            if (p.id == playlistId) p.copy(songs = p.songs.filterNot { it.videoId in remove }) else p
        }
    }

    fun createPlaylist(name: String, songs: List<Song> = emptyList()): LocalPlaylist {
        val created = LocalPlaylist(id = "local_${System.currentTimeMillis()}", name = name, songs = songs)
        _playlists.value = _playlists.value + created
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
        return created
    }

    fun createPlaylist(name: String, privacy: PlaylistPrivacy?): String {
        val created = LocalPlaylist(
            id = "local_${System.currentTimeMillis()}",
            name = name,
            privacy = privacy ?: PlaylistPrivacy.PRIVATE,
        )
        _playlists.value = _playlists.value + created
        return created.id
    }
}

object LibraryCache {
    private val _owned = MutableStateFlow<List<UserPlaylist>>(emptyList())
    val owned: StateFlow<List<UserPlaylist>> = _owned.asStateFlow()

    private val _playlists = MutableStateFlow<List<UserPlaylist>>(emptyList())
    val playlists: StateFlow<List<UserPlaylist>> = _playlists.asStateFlow()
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
    fun link(@Suppress("UNUSED_PARAMETER") localId: String, @Suppress("UNUSED_PARAMETER") remoteId: String) = Unit
}

object PlaylistSync {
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
