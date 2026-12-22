package com.tanmaydatta.onecraft.data.covers

import androidx.compose.runtime.Immutable
import com.tanmaydatta.onecraft.data.model.Song

@Immutable
data class CoverAsset(
    val url: String? = null,
    val fallbackUrl: String? = null,
    val videoUrl: String? = null,
)

object AlbumCovers {
    suspend fun find(
        @Suppress("UNUSED_PARAMETER") title: String,
        @Suppress("UNUSED_PARAMETER") artist: String,
    ): CoverAsset? = null
}

object AppleMotionArt {
    @Immutable
    data class Motion(
        val url: String = "",
        val fallbackUrl: String? = null,
    )

    suspend fun find(
        @Suppress("UNUSED_PARAMETER") title: String,
        @Suppress("UNUSED_PARAMETER") artist: String,
    ): Motion? = null

    suspend fun forSong(@Suppress("UNUSED_PARAMETER") song: Song): Motion? = null
    suspend fun forUrl(@Suppress("UNUSED_PARAMETER") url: String?): Motion? = null
    fun cached(@Suppress("UNUSED_PARAMETER") key: String?): Motion? = null
}

object AppleArtistArtRepository {
    @Immutable
    data class CachedArt(val heroUrl: String? = null)

    suspend fun artistIdFor(@Suppress("UNUSED_PARAMETER") name: String): String? = null
    fun cached(@Suppress("UNUSED_PARAMETER") name: String, @Suppress("UNUSED_PARAMETER") id: String): CachedArt? = null
}

object ArtistPhotos {
    fun pinned(@Suppress("UNUSED_PARAMETER") id: String): String? = null
    suspend fun urlFor(@Suppress("UNUSED_PARAMETER") name: String): String? = null
}
