package com.tanmaydatta.onecraft.data.local

import android.Manifest
import android.content.Context
import android.net.Uri
import android.os.Build
import androidx.compose.runtime.Immutable
import com.tanmaydatta.onecraft.data.model.Song
import com.tanmaydatta.onecraft.data.settings.LibrarySettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

@Immutable
data class MusicFolder(
    val path: String = "",
    val name: String = "",
    val songCount: Int = 0,
    val included: Boolean = true,
) {
    companion object {
        private val _progress = MutableStateFlow(LocalScanProgress())
        val progress: StateFlow<LocalScanProgress> = _progress.asStateFlow()

        fun forget(@Suppress("UNUSED_PARAMETER") context: Context) = Unit
        fun use(@Suppress("UNUSED_PARAMETER") context: Context, @Suppress("UNUSED_PARAMETER") tree: Uri): Boolean = false
    }
}

@Immutable
data class DatedTrack(
    val song: Song,
    val addedAt: Long = 0L,
)

@Immutable
data class LocalScanProgress(
    val scanning: Boolean = false,
    val found: Int = 0,
    val done: Int = 0,
    val total: Int = 0,
)

object LocalMusic {
    const val PREFIX = "local:"

    val audioPermission: String
        get() = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_AUDIO
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }

    private val _progress = MutableStateFlow(LocalScanProgress())
    val progress: StateFlow<LocalScanProgress> = _progress.asStateFlow()

    private val _ready = MutableStateFlow(false)
    val ready: StateFlow<Boolean> = _ready.asStateFlow()

    private val _folders = MutableStateFlow<List<MusicFolder>>(emptyList())
    val folders: StateFlow<List<MusicFolder>> = _folders.asStateFlow()

    suspend fun folders(@Suppress("UNUSED_PARAMETER") context: Context): List<Pair<String, Int>> = emptyList()

    fun isLocal(@Suppress("UNUSED_PARAMETER") id: String): Boolean = id.startsWith(PREFIX)

    fun contentUri(id: String): Uri? = runCatching {
        Uri.parse(id.removePrefix(PREFIX))
    }.getOrNull()

    fun canRead(
        @Suppress("UNUSED_PARAMETER") context: Context,
        @Suppress("UNUSED_PARAMETER") settings: LibrarySettings? = null,
    ): Boolean = false

    fun cachedCount(@Suppress("UNUSED_PARAMETER") settings: LibrarySettings? = null): Int = 0
    suspend fun count(
        @Suppress("UNUSED_PARAMETER") context: Context,
        @Suppress("UNUSED_PARAMETER") settings: LibrarySettings? = null,
    ): Int = 0

    fun forget(@Suppress("UNUSED_PARAMETER") context: Context? = null) = Unit
    suspend fun tracks(
        @Suppress("UNUSED_PARAMETER") context: Context,
        @Suppress("UNUSED_PARAMETER") settings: LibrarySettings? = null,
    ): List<Song> = emptyList()

    suspend fun tracksDated(
        @Suppress("UNUSED_PARAMETER") context: Context,
        @Suppress("UNUSED_PARAMETER") settings: LibrarySettings? = null,
    ): List<Pair<Song, Long>> = emptyList()

    suspend fun firstWithArtwork(
        @Suppress("UNUSED_PARAMETER") context: Context,
        songs: List<Song>,
    ): Song? = songs.firstOrNull { !it.thumbnailUrl.isNullOrBlank() }

    fun firstWithArtwork(songs: List<Song>): String? = songs.firstOrNull { !it.thumbnailUrl.isNullOrBlank() }?.thumbnailUrl
}

