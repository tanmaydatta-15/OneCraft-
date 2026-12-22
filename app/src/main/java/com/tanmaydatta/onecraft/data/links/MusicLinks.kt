package com.tanmaydatta.onecraft.data.links

import androidx.compose.runtime.Immutable

@Immutable
data class ServiceLink(
    val service: String = "",
    val url: String = "",
)

object MusicLinks {
    suspend fun platformLinks(@Suppress("UNUSED_PARAMETER") url: String): Map<String, String> = emptyMap()
    suspend fun forSong(
        @Suppress("UNUSED_PARAMETER") videoId: String,
        @Suppress("UNUSED_PARAMETER") title: String,
        @Suppress("UNUSED_PARAMETER") artist: String,
    ): Map<String, String> = emptyMap()
}
