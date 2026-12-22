package com.tanmaydatta.onecraft.data.metadata

import androidx.compose.runtime.Immutable
import com.tanmaydatta.onecraft.data.model.Song

@Immutable
data class Credit(
    val name: String,
    val roles: List<String> = emptyList(),
)

@Immutable
data class SongCredits(
    val performers: List<Credit> = emptyList(),
    val composition: List<Credit> = emptyList(),
    val production: List<Credit> = emptyList(),
    val label: String? = null,
    val copyright: String? = null,
    val released: String? = null,
) {
    val isEmpty: Boolean
        get() = performers.isEmpty() && composition.isEmpty() && production.isEmpty() && label.isNullOrBlank() && copyright.isNullOrBlank()
}

object SongCreditsRepository {
    suspend fun get(@Suppress("UNUSED_PARAMETER") title: String, @Suppress("UNUSED_PARAMETER") artist: String): SongCredits? = null
    suspend fun description(@Suppress("UNUSED_PARAMETER") videoId: String): String? = null
    suspend fun lookup(@Suppress("UNUSED_PARAMETER") videoId: String): SongCredits? = null
    suspend fun lookup(
        @Suppress("UNUSED_PARAMETER") song: Song,
        @Suppress("UNUSED_PARAMETER") durationMs: Long = 0L,
    ): SongCredits? = null
    suspend fun lookup(
        @Suppress("UNUSED_PARAMETER") title: String,
        @Suppress("UNUSED_PARAMETER") artist: String,
        @Suppress("UNUSED_PARAMETER") isrc: String? = null,
    ): SongCredits? = null
    suspend fun credits(
        @Suppress("UNUSED_PARAMETER") title: String,
        @Suppress("UNUSED_PARAMETER") artist: String,
        @Suppress("UNUSED_PARAMETER") isrc: String? = null,
    ): SongCredits? = null
    fun parse(@Suppress("UNUSED_PARAMETER") description: String): SongCredits? = null
}

@Immutable
data class TrackMetadata(
    val recordingId: String? = null,
    val title: String? = null,
    val artist: String? = null,
    val album: String? = null,
    val releaseDate: String? = null,
    val trackNumber: Int? = null,
    val discNumber: Int? = null,
    val genre: String? = null,
    val credits: String = "",
    val isrcs: List<String> = emptyList(),
    val explicitness: String? = null,
)

object TrackMetadataRepository {
    suspend fun lookup(@Suppress("UNUSED_PARAMETER") song: Song, @Suppress("UNUSED_PARAMETER") durationMs: Long = 0L): TrackMetadata? = null
    suspend fun lookup(@Suppress("UNUSED_PARAMETER") title: String, @Suppress("UNUSED_PARAMETER") artist: String): TrackMetadata? = null
}

@Immutable
data class AppleTrackMetadata(
    val url: String = "",
    val artist: String = "",
    val album: String = "",
    val genre: String? = null,
    val releaseDate: String? = null,
    val trackNumber: Int? = null,
    val discNumber: Int? = null,
    val explicitness: String? = null,
    val isrcs: List<String> = emptyList(),
)

object AppleTrackMetadataRepository {
    suspend fun lookup(@Suppress("UNUSED_PARAMETER") song: Song, @Suppress("UNUSED_PARAMETER") durationMs: Long = 0L): AppleTrackMetadata? = null
    suspend fun lookup(@Suppress("UNUSED_PARAMETER") title: String, @Suppress("UNUSED_PARAMETER") artist: String): AppleTrackMetadata? = null
}

object ArtistGenres {
    private val _genres = kotlinx.coroutines.flow.MutableStateFlow<Map<String, String>>(emptyMap())
    val genres: kotlinx.coroutines.flow.StateFlow<Map<String, String>> = _genres

    fun key(name: String): String = name.trim().lowercase()
    fun learn(@Suppress("UNUSED_PARAMETER") names: Collection<String>) = Unit
    suspend fun forArtist(@Suppress("UNUSED_PARAMETER") name: String): List<String> = emptyList()
    fun genreOf(@Suppress("UNUSED_PARAMETER") name: String): String? = _genres.value[key(name)]
}

object Deezer {
    @Immutable
    data class Track(
        val id: Long = 0L,
        val title: String = "",
        val artist: String = "",
        val durationS: Int = 0,
        val released: String? = null,
    )

    suspend fun lookupUrl(@Suppress("UNUSED_PARAMETER") title: String, @Suppress("UNUSED_PARAMETER") artist: String): String? = null
    suspend fun search(
        @Suppress("UNUSED_PARAMETER") query: String,
        @Suppress("UNUSED_PARAMETER") limit: Int = 5,
    ): List<Track> = emptyList()
}

object SongWiki {
    @Immutable
    data class Article(
        val title: String = "",
        val text: String = "",
        val url: String = "",
    )

    @Immutable
    data class Wiki(
        val article: Article? = null,
        val description: String? = null,
        val pinned: Boolean = false,
        val cached: Boolean = false,
    )

    suspend fun summary(@Suppress("UNUSED_PARAMETER") title: String, @Suppress("UNUSED_PARAMETER") artist: String): String? = null
    suspend fun lookup(@Suppress("UNUSED_PARAMETER") title: String, @Suppress("UNUSED_PARAMETER") artist: String): Wiki? = null
    suspend fun article(@Suppress("UNUSED_PARAMETER") title: String, @Suppress("UNUSED_PARAMETER") artist: String): Article? = null
    suspend fun trackWiki(@Suppress("UNUSED_PARAMETER") title: String, @Suppress("UNUSED_PARAMETER") artist: String): Article? = null
    fun bareTitle(title: String): String = title
}
