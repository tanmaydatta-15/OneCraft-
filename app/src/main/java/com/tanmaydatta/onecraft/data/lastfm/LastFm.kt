package com.tanmaydatta.onecraft.data.lastfm

import androidx.compose.runtime.Immutable

object LastFm {
    @Immutable
    data class Wiki(
        val text: String = "",
        val summary: String? = null,
        val url: String = "",
        val tags: List<String> = emptyList(),
    )

    @Immutable
    data class TrackInfo(val summary: String? = null, val url: String? = null, val tags: List<String> = emptyList())

    suspend fun trackWiki(@Suppress("UNUSED_PARAMETER") artist: String, @Suppress("UNUSED_PARAMETER") title: String): Wiki? = null
    suspend fun trackInfo(@Suppress("UNUSED_PARAMETER") artist: String, @Suppress("UNUSED_PARAMETER") title: String): TrackInfo? = null
}
