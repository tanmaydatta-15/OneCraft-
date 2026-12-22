package com.tanmaydatta.onecraft.data.innertube

import com.tanmaydatta.onecraft.data.model.SearchFilter
import com.tanmaydatta.onecraft.data.model.SearchResult
import com.tanmaydatta.onecraft.data.model.Song

object InnertubeParser {
    suspend fun search(query: String, filter: SearchFilter = SearchFilter.ALL): List<SearchResult> =
        com.tanmaydatta.onecraft.data.MusicRepository.search(query, filter)
    suspend fun suggestions(query: String): List<String> =
        com.tanmaydatta.onecraft.data.MusicRepository.suggestions(query)
    fun artistFromSubtitle(subtitle: String): String =
        subtitle.split("•", "·", "-", "—").firstOrNull()?.trim().orEmpty()
}

object StreamResolver {
    internal var resolver: (suspend (String) -> String?)? = null
    suspend fun urlFor(song: Song): String? = resolve(song.videoId)
    suspend fun resolve(videoId: String): String? = resolver?.invoke(videoId)
}

