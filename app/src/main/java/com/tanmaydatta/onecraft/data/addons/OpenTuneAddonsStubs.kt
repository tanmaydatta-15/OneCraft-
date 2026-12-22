package com.tanmaydatta.onecraft.data.addons

import androidx.compose.runtime.Immutable
import com.tanmaydatta.onecraft.data.model.Song
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

@Immutable
data class AddonManifest(
    val name: String = "",
    val id: String = "",
    val version: String = "",
    val description: String = "",
    val homepage: String? = null,
    val outputRequired: Boolean = false,
    val downloads: Boolean = false,
)

@Immutable
data class AddonTrack(
    val id: String = "",
    val title: String = "",
    val artist: String = "",
    val album: String? = null,
    val durationMs: Long = 0L,
    val thumbnailUrl: String? = null,
    val artwork: String? = thumbnailUrl,
    val quality: String? = null,
    val format: String? = quality,
) {
    fun toSong(addonKey: String = ""): Song = Song(
        videoId = if (addonKey.isNotBlank()) "$addonKey:$id" else id,
        title = title,
        artist = artist,
        thumbnailUrl = thumbnailUrl,
    )
}

@Immutable
data class AddonStream(
    val url: String = "",
    val lossless: Boolean = false,
    val bits: Int = 0,
    val sampleRate: Int = 0,
    val qualityScore: Int = 0,
    val addonId: String = "",
    val provider: String = "",
)

@Immutable
data class AudioAddon(
    val key: String = "",
    val base: String = key,
    val name: String = "",
    val manifest: AddonManifest = AddonManifest(),
    val enabled: Boolean = true,
)

@Immutable
data class InstalledAddon(
    val base: String = "",
    val manifest: AddonManifest = AddonManifest(),
    val enabled: Boolean = true,
    val ownerOff: Boolean = false,
    val admin: Boolean = false,
) {
    val key: String get() = base
    val url: String get() = base
}

object AddonHttp {
    class Failure(val status: Int, message: String = "HTTP $status") : Exception(message)
}

object AddonRefresh {
    private val _availability = MutableStateFlow<Map<String, Boolean>>(emptyMap())
    val availability: StateFlow<Map<String, Boolean>> = _availability.asStateFlow()

    suspend fun refresh(@Suppress("UNUSED_PARAMETER") force: Boolean = false): Boolean = true
}

object AddonStore {
    private val _addons = MutableStateFlow<List<InstalledAddon>>(emptyList())
    val addons: StateFlow<List<InstalledAddon>> = _addons.asStateFlow()

    private val _refreshed = MutableStateFlow(0L)
    val refreshed: StateFlow<Long> = _refreshed.asStateFlow()

    fun add(base: String, manifest: AddonManifest) {
        _addons.value = _addons.value.filterNot { it.base == base } + InstalledAddon(base, manifest)
    }

    fun remove(base: String) {
        _addons.value = _addons.value.filterNot { it.base == base }
    }

    fun setEnabled(base: String, enabled: Boolean) {
        _addons.value = _addons.value.map { if (it.base == base) it.copy(enabled = enabled) else it }
    }

    fun enable(base: String, enabled: Boolean) = setEnabled(base, enabled)
    fun usable(): List<InstalledAddon> = _addons.value.filter { it.enabled && !it.ownerOff }
    fun usable(addon: InstalledAddon): Boolean = addon.enabled && !addon.ownerOff
    fun move(@Suppress("UNUSED_PARAMETER") from: Int, @Suppress("UNUSED_PARAMETER") to: Int) = Unit
    fun move(@Suppress("UNUSED_PARAMETER") key: String, @Suppress("UNUSED_PARAMETER") delta: Int) = Unit
    fun refreshed(@Suppress("UNUSED_PARAMETER") key: String, @Suppress("UNUSED_PARAMETER") manifest: AddonManifest) {
        _refreshed.value = System.currentTimeMillis()
    }
    fun outputAllowed(): Boolean = true
    fun tracks(@Suppress("UNUSED_PARAMETER") addon: InstalledAddon): List<AddonTrack> = emptyList()
}

class AddonClient(val base: String = "") {
    suspend fun manifest(): AddonManifest = AddonManifest()
    suspend fun manifest(@Suppress("UNUSED_PARAMETER") base: String): AddonManifest = AddonManifest()
    suspend fun search(@Suppress("UNUSED_PARAMETER") query: String): List<AddonTrack> = emptyList()
    suspend fun search(
        @Suppress("UNUSED_PARAMETER") query: String,
        @Suppress("UNUSED_PARAMETER") manifest: AddonManifest,
        @Suppress("UNUSED_PARAMETER") tier: String = "",
    ): List<AddonTrack> = emptyList()
    suspend fun stream(
        @Suppress("UNUSED_PARAMETER") addon: InstalledAddon,
        @Suppress("UNUSED_PARAMETER") trackId: String,
    ): AddonStream? = null
    suspend fun stream(
        @Suppress("UNUSED_PARAMETER") trackId: String,
        @Suppress("UNUSED_PARAMETER") manifest: AddonManifest,
        @Suppress("UNUSED_PARAMETER") tier: String = "",
    ): AddonStream = AddonStream()

    companion object {
        fun forBase(base: String): AddonClient = AddonClient(base)
        suspend fun manifest(base: String): AddonManifest = AddonClient(base).manifest()
        suspend fun search(
            @Suppress("UNUSED_PARAMETER") addon: InstalledAddon,
            @Suppress("UNUSED_PARAMETER") query: String,
        ): List<AddonTrack> = emptyList()
        suspend fun stream(
            @Suppress("UNUSED_PARAMETER") addon: InstalledAddon,
            @Suppress("UNUSED_PARAMETER") trackId: String,
        ): AddonStream? = null
    }
}

object AddonProtocol {
    fun normalizeBase(raw: String): String = raw.trim().trimEnd('/')
    fun normalize(raw: String): String = normalizeBase(raw)
    fun url(raw: String): okhttp3.HttpUrl = raw.toHttpUrlOrNull() ?: "https://localhost".toHttpUrlOrNull()!!
}

object AddonResolver {
    fun hasAny(): Boolean = AddonStore.addons.value.any { it.enabled }
    fun paused(@Suppress("UNUSED_PARAMETER") key: String): Boolean = false
    fun qualityScore(bits: Int, sampleRate: Int): Int = bits * 1000 + sampleRate / 1000
    fun notePaused(@Suppress("UNUSED_PARAMETER") key: String, @Suppress("UNUSED_PARAMETER") paused: Boolean = true) = Unit
    fun notePaused(@Suppress("UNUSED_PARAMETER") key: String, @Suppress("UNUSED_PARAMETER") error: Exception) = Unit
}

object FirstPartyAddonAuth {
    const val AERTUNE_ORIGIN = "https://aertune.onecraft.invalid"
    fun isAerTune(@Suppress("UNUSED_PARAMETER") base: String): Boolean = false
}

