package com.tanmaydatta.onecraft.data.reco

import androidx.compose.runtime.Immutable
import com.tanmaydatta.onecraft.data.history.DailyMixes
import com.tanmaydatta.onecraft.data.model.Song

@Immutable
data class ArtistSeed(
    val name: String = "",
    val browseId: String? = null,
    val thumbnailUrl: String? = null,
    val top: List<Song> = emptyList(),
    val radio: List<Song> = emptyList(),
)

object HomeSeed {
    const val TITLE_PREFIX = "Picked for you"
    fun isShort(count: Int): Boolean = count < 10
    fun mixes(
        existing: List<DailyMixes.Mix>,
        @Suppress("UNUSED_PARAMETER") seeds: List<ArtistSeed> = emptyList(),
        @Suppress("UNUSED_PARAMETER") historyCount: Int = 0,
    ): List<DailyMixes.Mix> = existing
}
