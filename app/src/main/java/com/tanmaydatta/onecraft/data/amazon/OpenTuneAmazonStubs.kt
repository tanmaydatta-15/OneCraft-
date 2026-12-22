package com.tanmaydatta.onecraft.data.amazon

import android.content.Context
import android.net.Uri
import androidx.compose.runtime.Immutable
import com.tanmaydatta.onecraft.data.model.Song
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

@Immutable
data class AmazonMusicUnmatched(
    val id: String = "",
    val key: String = id,
    val title: String = "",
    val artist: String = "",
    val playlist: String = "",
    val source: String = playlist,
) {
    @Immutable
    data class Item(
        val key: String = "",
        val title: String = "",
        val artist: String = "",
        val album: String? = null,
        val source: String = "",
        val durationMs: Long = 0L,
    )

    companion object {
        const val MAX_RECORDS = 500
        private val _items = MutableStateFlow<List<Item>>(emptyList())
        val items: StateFlow<List<Item>> = _items.asStateFlow()

        fun init(@Suppress("UNUSED_PARAMETER") context: Context) = Unit
        fun clear(@Suppress("UNUSED_PARAMETER") context: Context? = null) { _items.value = emptyList() }
        fun remove(key: String) { _items.value = _items.value.filterNot { it.key == key } }
        fun match(
            @Suppress("UNUSED_PARAMETER") context: Context,
            @Suppress("UNUSED_PARAMETER") item: Item,
            @Suppress("UNUSED_PARAMETER") song: Song,
        ) {
            remove(item.key)
        }
        fun match(item: Item, @Suppress("UNUSED_PARAMETER") song: Song) {
            remove(item.key)
        }
    }
}

object AmazonMusicImport {
    const val MAX_RECORDS = 500

    @Immutable
    data class Summary(
        val likes: Int = 0,
        val likesMissed: Int = 0,
        val playlists: Int = 0,
        val playlistSongs: Int = 0,
        val playlistMissed: Int = 0,
        val artists: Int = 0,
        val artistsMissed: Int = 0,
        val plays: Int = 0,
        val playsMissed: Int = 0,
        val playlistsSkipped: Int = 0,
        val skipped: Int = 0,
        val playsTrimmed: Int = 0,
        val albums: Int = 0,
        val missed: List<String> = emptyList(),
    )

    @Immutable
    data class Progress(
        val running: Boolean = false,
        val done: Int = 0,
        val total: Int = 0,
        val found: Int = 0,
        val message: String? = null,
        val phase: String = "",
        val error: String? = null,
        val summary: Summary? = null,
        val finished: Boolean = false,
    )

    private val _progress = MutableStateFlow<Progress?>(null)
    val progress: StateFlow<Progress?> = _progress.asStateFlow()

    fun start(@Suppress("UNUSED_PARAMETER") context: Context, @Suppress("UNUSED_PARAMETER") uri: Uri) = Unit
    fun cancel() { _progress.value = null }
    fun dismiss() { _progress.value = null }
}

object AmazonMusicMatches {
    private val _unmatched = MutableStateFlow<List<AmazonMusicUnmatched>>(emptyList())
    val unmatched: StateFlow<List<AmazonMusicUnmatched>> = _unmatched.asStateFlow()

    fun resolve(@Suppress("UNUSED_PARAMETER") item: AmazonMusicUnmatched, @Suppress("UNUSED_PARAMETER") song: Song) = Unit
    fun skip(@Suppress("UNUSED_PARAMETER") item: AmazonMusicUnmatched) = Unit
    fun clear() = Unit
}

