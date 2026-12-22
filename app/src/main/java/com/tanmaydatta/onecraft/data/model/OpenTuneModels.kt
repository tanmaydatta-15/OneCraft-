package com.tanmaydatta.onecraft.data.model

import androidx.compose.runtime.Immutable

const val ROW_ART_PX = 180
const val CARD_ART_PX = 544
const val PLAYER_ART_PX = 1080

enum class QueueTier { USER, CONTEXT, AUTOPLAY }

enum class BrowseType { ARTIST, ALBUM, PLAYLIST, PODCAST, OTHER }

enum class PlaylistPrivacy(val label: String, val linkWorks: Boolean = false) {
    PRIVATE("Private", false),
    UNLISTED("Unlisted", true),
    PUBLIC("Public", true),
}

@Immutable
data class Song(
    val videoId: String,
    val title: String,
    val artist: String = "",
    val thumbnailUrl: String? = null,
    val durationText: String? = null,
    val artistId: String? = null,
    val albumId: String? = null,
    val albumName: String? = null,
    val isExplicit: Boolean? = null,
    val smartShuffle: Boolean = false,
    val queueTier: QueueTier = QueueTier.CONTEXT,
    val isVideo: Boolean = false,
    val addedAt: Long = 0L,
    val playbackSourceId: String? = null,
) {
    val id: String get() = videoId
}

@Immutable
data class UserPlaylist(
    val id: String,
    val title: String,
    val subtitle: String = "",
    val thumbnailUrl: String? = null,
    val privacy: PlaylistPrivacy = PlaylistPrivacy.PRIVATE,
    val count: Int = 0,
    val editable: Boolean = true,
    val browseId: String = id,
    val playlistId: String = id,
)

fun String?.artworkAt(@Suppress("UNUSED_PARAMETER") sizePx: Int): String? = this

fun Song.durationMillis(): Long? {
    val text = durationText?.trim().orEmpty()
    if (text.isEmpty()) return null
    val parts = text.split(':').mapNotNull { it.toLongOrNull() }
    return when (parts.size) {
        2 -> (parts[0] * 60 + parts[1]) * 1000L
        3 -> (parts[0] * 3600 + parts[1] * 60 + parts[2]) * 1000L
        else -> null
    }
}
