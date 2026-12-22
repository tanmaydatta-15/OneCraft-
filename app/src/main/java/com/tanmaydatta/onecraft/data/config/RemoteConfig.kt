package com.tanmaydatta.onecraft.data.config

import androidx.compose.runtime.Immutable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

@Immutable
data class RemoteBanner(
    val id: String = "",
    val title: String = "",
    val body: String = "",
    val url: String = "",
    val imageUrl: String? = null,
    val actionLabel: String = "",
    val action: String = actionLabel,
    val accent: Long? = null,
    val platforms: Set<String> = emptySet(),
)

@Immutable
data class RemoteSection(
    val id: String = "",
    val enabled: Boolean = true,
    val title: String = "",
)

@Immutable
data class RemoteConfigState(
    val communityPrompts: Boolean = false,
    val discord: String = "",
    val donate: String = "",
    val github: String = "https://github.com/tanmaydatta-15/OneCraft-",
    val tv: String = "",
    val web: String = "",
    val title: String = "",
    val banner: RemoteBanner? = null,
    val banners: List<RemoteBanner> = emptyList(),
    val sections: List<RemoteSection> = emptyList(),
    val playlists: List<com.tanmaydatta.onecraft.data.model.ShelfItem> = emptyList(),
    val showsPlaylists: Boolean = false,
    val website: String? = null,
    val socials: Map<String, String> = emptyMap(),
    val privacy: String? = null,
) {
    fun repo(path: String): String = "${github.trimEnd('/')}/$path"
    fun title(@Suppress("UNUSED_PARAMETER") id: String, default: String): String = default
}

object RemoteConfig {
    private val _state = MutableStateFlow(RemoteConfigState())
    val state: StateFlow<RemoteConfigState> = _state.asStateFlow()
    val current: RemoteConfigState get() = _state.value
    suspend fun refresh(@Suppress("UNUSED_PARAMETER") force: Boolean = false) = Unit
}

object HomeDismissals {
    private val _banners = MutableStateFlow<Set<String>>(emptySet())
    val banners: StateFlow<Set<String>> = _banners.asStateFlow()

    private val _playlists = MutableStateFlow<Set<String>>(emptySet())
    val playlists: StateFlow<Set<String>> = _playlists.asStateFlow()

    fun dismissBanner(id: String) { _banners.value = _banners.value + id }
    fun dismissPlaylist(id: String) { _playlists.value = _playlists.value + id }
    fun dismissPlaylists(@Suppress("UNUSED_PARAMETER") id: String = "") = Unit
    fun dismissPlaylists(ids: List<String>) { _playlists.value = _playlists.value + ids }
    fun showsPlaylists(ids: List<String>, closed: Set<String>): Boolean = ids.any { it !in closed }
}

