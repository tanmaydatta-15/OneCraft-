package com.tanmaydatta.onecraft.data.model

import androidx.compose.runtime.Immutable

const val HEADER_ART_PX = 1080

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>

    @Immutable
    data class Error(val message: String = "") : UiState<Nothing>

    @Immutable
    data class Success<T>(val data: T) : UiState<T>
}

enum class SearchFilter(val label: String) {
    ALL("All"),
    SONGS("Songs"),
    VIDEOS("Videos"),
    ALBUMS("Albums"),
    ARTISTS("Artists"),
    PLAYLISTS("Playlists"),
    PODCASTS("Podcasts"),
}

@Immutable
data class BrowseItem(
    val id: String = "",
    val title: String = "",
    val name: String = title,
    val subtitle: String = "",
    val thumbnailUrl: String? = null,
    val browseId: String = id,
    val params: String? = null,
    val type: BrowseType = BrowseType.PLAYLIST,
    val isExplicit: Boolean? = null,
    val explicit: Boolean = isExplicit == true,
)

@Immutable
data class ShelfItem(
    val id: String = "",
    val title: String = "",
    val subtitle: String = "",
    val thumbnailUrl: String? = null,
    val artwork: String? = thumbnailUrl,
    val videoId: String? = null,
    val browseId: String? = null,
    val params: String? = null,
    val type: BrowseType = BrowseType.PLAYLIST,
    val song: Song? = null,
    val isExplicit: Boolean? = null,
    val explicit: Boolean = isExplicit == true,
    val video: Boolean = false,
    val opens: Boolean = browseId != null,
) {
    constructor(
        title: String,
        subtitle: String,
        thumbnailUrl: String?,
        videoId: String?,
        browseId: String?,
    ) : this(
        id = videoId ?: browseId ?: title,
        title = title,
        subtitle = subtitle,
        thumbnailUrl = thumbnailUrl,
        artwork = thumbnailUrl,
        videoId = videoId,
        browseId = browseId,
    )
}

@Immutable
data class HomeShelf(
    val title: String = "",
    val subtitle: String? = null,
    val items: List<ShelfItem> = emptyList(),
    val videos: Boolean = false,
    val browseId: String? = null,
    val params: String? = null,
    val isSpeedDial: Boolean = false,
    val personal: Boolean = false,
) {
    constructor(title: String, items: List<ShelfItem>) : this(
        title = title,
        subtitle = null,
        items = items,
    )
}

@Immutable
data class MoodGenre(
    val title: String = "",
    val browseId: String = "",
    val params: String? = null,
    val stripeColor: Long? = null,
    val thumbnailUrl: String? = null,
)

sealed interface SearchResult {
    @Immutable
    data class TopTrack(val song: Song) : SearchResult

    @Immutable
    data class Track(val song: Song) : SearchResult

    @Immutable
    data class Browse(val item: BrowseItem) : SearchResult
}

@Immutable
data class AccountChannel(
    val name: String = "",
    val handle: String = "",
    val subtitle: String = handle,
    val avatarUrl: String? = null,
    val thumbnailUrl: String? = avatarUrl,
    val pageId: String? = null,
    val selected: Boolean = false,
)
