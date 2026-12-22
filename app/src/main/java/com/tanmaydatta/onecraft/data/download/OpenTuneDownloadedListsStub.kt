package com.tanmaydatta.onecraft.data.download

import android.content.Context
import androidx.compose.runtime.Immutable
import com.tanmaydatta.onecraft.data.model.Song
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

@Immutable
data class DownloadedList(
    val id: String = "",
    val title: String = "",
    val subtitle: String = "",
    val coverUrl: String? = null,
    val thumbnailUrl: String? = coverUrl,
    val songIds: List<String> = emptyList(),
    val whole: Boolean = true,
) {
    fun shows(@Suppress("UNUSED_PARAMETER") entries: Map<String, DownloadEntry> = emptyMap()): Boolean = true
}

@Immutable
data class DownloadSelection(
    val wanted: List<Song> = emptyList(),
    val complete: List<Song> = emptyList(),
    val active: List<Song> = emptyList(),
    val stored: List<Song> = emptyList(),
)

object DownloadedLists {
    private val _lists = MutableStateFlow<List<DownloadedList>>(emptyList())
    val lists: StateFlow<List<DownloadedList>> = _lists.asStateFlow()

    fun get(id: String): DownloadedList? = _lists.value.firstOrNull { it.id == id }
    fun songsFor(@Suppress("UNUSED_PARAMETER") id: String): List<Song> = emptyList()
    fun artFor(@Suppress("UNUSED_PARAMETER") id: String): String? = get(id)?.thumbnailUrl
    fun noteSongs(@Suppress("UNUSED_PARAMETER") id: String, @Suppress("UNUSED_PARAMETER") songs: List<Song>) = Unit
    fun noteSongs(
        @Suppress("UNUSED_PARAMETER") id: String,
        @Suppress("UNUSED_PARAMETER") title: String,
        @Suppress("UNUSED_PARAMETER") subtitle: String,
        @Suppress("UNUSED_PARAMETER") thumbnailUrl: String?,
        @Suppress("UNUSED_PARAMETER") picked: List<String>,
        @Suppress("UNUSED_PARAMETER") allIds: List<String> = emptyList(),
    ) = Unit
    fun keep(@Suppress("UNUSED_PARAMETER") list: DownloadedList) = save(list)
    fun save(list: DownloadedList) {
        _lists.value = _lists.value.filterNot { it.id == list.id } + list
    }
    fun save(
        id: String,
        title: String,
        subtitle: String = "",
        thumbnailUrl: String? = null,
        songIds: List<String> = emptyList(),
    ) = save(DownloadedList(id, title, subtitle, thumbnailUrl, thumbnailUrl, songIds))
    fun remove(id: String) {
        _lists.value = _lists.value.filterNot { it.id == id }
    }
    fun shows(@Suppress("UNUSED_PARAMETER") list: DownloadedList, count: Int): Boolean = count > 0
}

object DownloadExport {
    val supported: Boolean = false
}

fun downloadSelection(
    songs: List<Song>,
    entries: Map<String, DownloadEntry>,
): DownloadSelection {
    val complete = songs.filter { entries[it.videoId]?.state == DownloadState.DONE }
    val active = songs.filter {
        val st = entries[it.videoId]?.state
        st == DownloadState.QUEUED || st == DownloadState.DOWNLOADING
    }
    return DownloadSelection(wanted = songs, complete = complete, active = active, stored = complete)
}

fun downloadSelection(
    @Suppress("UNUSED_PARAMETER") context: Context,
    @Suppress("UNUSED_PARAMETER") songs: List<Song>,
) = Unit

typealias DownloadedPlayback = com.tanmaydatta.onecraft.data.settings.DownloadedPlayback

fun downloadedPlayback(@Suppress("UNUSED_PARAMETER") videoId: String): Boolean = false

fun withDownloadedPlayback(songs: List<Song>): List<Song> = songs

