package com.tanmaydatta.onecraft.data.innertube

import com.tanmaydatta.onecraft.data.model.SearchFilter
import com.tanmaydatta.onecraft.data.model.SearchResult
import com.tanmaydatta.onecraft.data.model.Song

object InnertubeParser {
    suspend fun search(@Suppress("UNUSED_PARAMETER") query: String, @Suppress("UNUSED_PARAMETER") filter: SearchFilter = SearchFilter.ALL): List<SearchResult> = emptyList()
    suspend fun suggestions(@Suppress("UNUSED_PARAMETER") query: String): List<String> = emptyList()
    fun artistFromSubtitle(subtitle: String): String =
        subtitle.split("•", "·", "-", "—").firstOrNull()?.trim().orEmpty()
}

object StreamResolver {
    suspend fun urlFor(@Suppress("UNUSED_PARAMETER") song: Song): String? = null
    suspend fun resolve(@Suppress("UNUSED_PARAMETER") videoId: String): String? = null
}

