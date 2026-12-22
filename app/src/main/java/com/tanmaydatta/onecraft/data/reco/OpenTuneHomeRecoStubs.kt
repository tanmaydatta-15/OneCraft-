package com.tanmaydatta.onecraft.data.reco

import androidx.compose.runtime.Immutable
import com.tanmaydatta.onecraft.data.model.HomeShelf

object HomeLayout {
    @Immutable
    data class Personal(val id: String, val weight: Double = 1.0)

    fun withoutRepeats(shelves: List<HomeShelf>): List<HomeShelf> = shelves

    fun arrange(
        personal: List<Personal>,
        shelfKeys: List<String>,
        @Suppress("UNUSED_PARAMETER") weightOf: (String) -> Double = { 1.0 },
        @Suppress("UNUSED_PARAMETER") seed: Long = 0L,
    ): List<String> = personal.map { it.id } + shelfKeys
}

object HomeEngagement {
    private val _counts = kotlinx.coroutines.flow.MutableStateFlow<Map<String, Int>>(emptyMap())
    val counts: kotlinx.coroutines.flow.StateFlow<Map<String, Int>> = _counts

    fun shelfKey(title: String): String = title.trim().lowercase()
    fun weight(key: String, counts: Map<String, Int>): Double = 1.0 + (counts[key] ?: 0) * 0.1
    fun shown(@Suppress("UNUSED_PARAMETER") id: String) = Unit
    fun tapped(@Suppress("UNUSED_PARAMETER") id: String) = Unit
    fun record(@Suppress("UNUSED_PARAMETER") id: String) = Unit
}

object Recommendations {
    suspend fun youtube(@Suppress("UNUSED_PARAMETER") videoId: String): List<com.tanmaydatta.onecraft.data.model.Song> = emptyList()
}

object GenreDiscover {
    private val _mixes = kotlinx.coroutines.flow.MutableStateFlow<List<com.tanmaydatta.onecraft.data.history.DailyMixes.Mix>>(emptyList())
    val mixes: kotlinx.coroutines.flow.StateFlow<List<com.tanmaydatta.onecraft.data.history.DailyMixes.Mix>> = _mixes

    suspend fun refresh(
        @Suppress("UNUSED_PARAMETER") seeds: Map<String, List<com.tanmaydatta.onecraft.data.model.Song>>,
        @Suppress("UNUSED_PARAMETER") played: Set<String>,
        @Suppress("UNUSED_PARAMETER") hidden: com.tanmaydatta.onecraft.data.library.HiddenState = com.tanmaydatta.onecraft.data.library.HiddenState(),
        @Suppress("UNUSED_PARAMETER") genreOf: suspend (String) -> String? = { null },
        @Suppress("UNUSED_PARAMETER") known: Set<String> = emptySet(),
        @Suppress("UNUSED_PARAMETER") related: suspend (com.tanmaydatta.onecraft.data.model.Song) -> List<com.tanmaydatta.onecraft.data.model.Song> = { emptyList() },
    ) = Unit
}
