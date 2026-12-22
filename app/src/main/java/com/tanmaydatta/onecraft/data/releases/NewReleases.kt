package com.tanmaydatta.onecraft.data.releases

import androidx.compose.runtime.Immutable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object NewReleases {
    @Immutable
    data class Followed(
        val browseId: String = "",
        val name: String = "",
        val thumbnailUrl: String? = null,
        val followedAt: Long = 0L,
    )

    @Immutable
    data class Release(
        val id: String = "",
        val title: String = "",
        val artist: String = "",
        val thumbnailUrl: String? = null,
        val browseId: String = "",
        val dateText: String = "",
    )

    private val _releases = MutableStateFlow<List<Release>>(emptyList())
    val releases: StateFlow<List<Release>> = _releases.asStateFlow()

    private val _followed = MutableStateFlow<List<Followed>>(emptyList())
    val followed: StateFlow<List<Followed>> = _followed.asStateFlow()

    fun toggleFollow(id: String, name: String = "", thumbnailUrl: String? = null) {
        _followed.value = if (_followed.value.any { it.browseId == id }) {
            _followed.value.filterNot { it.browseId == id }
        } else {
            _followed.value + Followed(browseId = id, name = name, thumbnailUrl = thumbnailUrl, followedAt = System.currentTimeMillis())
        }
    }

    fun isFollowing(id: String): Boolean = _followed.value.any { it.browseId == id }
    fun setFollowed(id: String, name: String = "", thumbnailUrl: String? = null, followed: Boolean = true) {
        if (followed != isFollowing(id)) toggleFollow(id, name, thumbnailUrl)
    }
    suspend fun check(): List<Release> = emptyList()
    fun schedule(@Suppress("UNUSED_PARAMETER") context: android.content.Context) = Unit
    fun notify(
        @Suppress("UNUSED_PARAMETER") context: android.content.Context,
        @Suppress("UNUSED_PARAMETER") found: List<Release>,
    ) = Unit
}

object ArtistSync {
    @Immutable
    data class Status(
        val running: Boolean = false,
        val signedIn: Boolean = false,
        val failed: Boolean = false,
    )

    private val _status = MutableStateFlow(Status())
    val status: StateFlow<Status> = _status.asStateFlow()

    fun check(@Suppress("UNUSED_PARAMETER") force: Boolean = false) = Unit
    fun sync(@Suppress("UNUSED_PARAMETER") force: Boolean = false) = Unit
    fun notify(@Suppress("UNUSED_PARAMETER") context: android.content.Context? = null) = Unit
    fun setFollowed(
        @Suppress("UNUSED_PARAMETER") context: android.content.Context,
        id: String,
        name: String = "",
        thumbnailUrl: String? = null,
        on: Boolean = true,
    ) = NewReleases.setFollowed(id, name, thumbnailUrl, on)
}

