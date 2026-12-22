package com.tanmaydatta.onecraft.data.autoeq

import androidx.compose.runtime.Immutable

object AutoEq {
    @Immutable
    data class Profile(
        val name: String = "",
        val source: String = "",
        val path: String = "",
        val preampDb: Float = 0f,
        val bands: List<Float> = List(10) { 0f },
        val filters: List<com.tanmaydatta.onecraft.playback.dsp.Biquad> = emptyList(),
    )

    @Immutable
    data class Entry(
        val name: String = "",
        val source: String = "",
        val path: String = "",
    )

    suspend fun index(): List<Entry> = emptyList()
    suspend fun search(@Suppress("UNUSED_PARAMETER") query: String): List<Profile> = emptyList()
    fun search(entries: List<Entry>, query: String): List<Entry> =
        if (query.isBlank()) entries else entries.filter { it.name.contains(query, ignoreCase = true) || it.source.contains(query, ignoreCase = true) }
    suspend fun load(entry: Entry): Profile = Profile(name = entry.name, source = entry.source, path = entry.path)
}
