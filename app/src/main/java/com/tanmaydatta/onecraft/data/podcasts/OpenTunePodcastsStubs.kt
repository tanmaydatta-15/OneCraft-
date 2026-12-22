package com.tanmaydatta.onecraft.data.podcasts

import androidx.compose.runtime.Immutable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

@Immutable
data class EpisodeProgress(val fraction: Float = 0f, val finished: Boolean = false)

object Podcasts {
    private val _progress = MutableStateFlow<Map<String, EpisodeProgress>>(emptyMap())
    val progress: StateFlow<Map<String, EpisodeProgress>> = _progress.asStateFlow()

    private val _subscriptions = MutableStateFlow<List<String>>(emptyList())
    val subscriptions: StateFlow<List<String>> = _subscriptions.asStateFlow()

    fun isEpisode(@Suppress("UNUSED_PARAMETER") id: String): Boolean = false
    fun isChapter(@Suppress("UNUSED_PARAMETER") id: String): Boolean = false
    fun resumeAt(@Suppress("UNUSED_PARAMETER") videoId: String): Long? = null
}

object PodcastFeeds {
    fun isFeedEpisode(@Suppress("UNUSED_PARAMETER") id: String): Boolean = false
}
