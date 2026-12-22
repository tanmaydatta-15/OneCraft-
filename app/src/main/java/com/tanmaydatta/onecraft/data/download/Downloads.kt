package com.tanmaydatta.onecraft.data.download

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.runtime.Immutable
import com.tanmaydatta.onecraft.data.model.Song
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flowOf

enum class DownloadState { QUEUED, DOWNLOADING, DONE, FAILED }

@Immutable
data class DownloadUpgrade(
    val progress: Float = 0f,
)

@Immutable
data class DownloadEntry(
    val videoId: String,
    val state: DownloadState = DownloadState.QUEUED,
    val progress: Float = 0f,
    val bytes: Long = 0L,
    val upgrade: DownloadUpgrade? = null,
    val song: Song = Song(videoId = videoId, title = ""),
    val addedAt: Long = 0L,
    val path: String? = null,
    val codec: String? = null,
    val bits: Int = 0,
    val sampleRate: Int = 0,
    val source: String? = null,
)

object Downloads {
    enum class WaitReason { WIFI, STORAGE, RETRYING }

    private val _entries = MutableStateFlow<Map<String, DownloadEntry>>(emptyMap())
    val entries: StateFlow<Map<String, DownloadEntry>> = _entries.asStateFlow()

    private val _done = MutableStateFlow<List<DownloadEntry>>(emptyList())
    val done: StateFlow<List<DownloadEntry>> = _done.asStateFlow()

    fun entry(videoId: String): Flow<DownloadEntry?> = flowOf(_entries.value[videoId])
    fun entryNow(videoId: String): DownloadEntry? = _entries.value[videoId]
    fun done(videoId: String): Flow<Boolean> = flowOf(_entries.value[videoId]?.state == DownloadState.DONE)
    fun doneNow(videoId: String): Boolean = _entries.value[videoId]?.state == DownloadState.DONE
    fun doneNow(): List<DownloadEntry> = _done.value

    fun waitReason(
        @Suppress("UNUSED_PARAMETER") context: Context,
        @Suppress("UNUSED_PARAMETER") entry: DownloadEntry,
    ): WaitReason? = null

    fun start(
        @Suppress("UNUSED_PARAMETER") videoId: String,
        @Suppress("UNUSED_PARAMETER") title: String = "",
        @Suppress("UNUSED_PARAMETER") artist: String = "",
    ) = Unit

    fun enqueue(
        @Suppress("UNUSED_PARAMETER") context: Context,
        @Suppress("UNUSED_PARAMETER") song: Song,
    ) = Unit

    fun retry(
        @Suppress("UNUSED_PARAMETER") context: Context,
        @Suppress("UNUSED_PARAMETER") videoId: String,
    ) = Unit

    fun downloadAgainLossless(
        @Suppress("UNUSED_PARAMETER") context: Context,
        @Suppress("UNUSED_PARAMETER") videoId: String,
    ): Boolean = false

    fun cancel(@Suppress("UNUSED_PARAMETER") videoId: String) = Unit
    fun cancelAll(@Suppress("UNUSED_PARAMETER") context: Context? = null, @Suppress("UNUSED_PARAMETER") ids: Collection<String> = emptyList()) = Unit
    @JvmName("cancelAllSongs")
    fun cancelAll(@Suppress("UNUSED_PARAMETER") context: Context, @Suppress("UNUSED_PARAMETER") songs: List<Song>) = Unit
    fun remove(@Suppress("UNUSED_PARAMETER") videoId: String) = Unit
    fun remove(
        @Suppress("UNUSED_PARAMETER") context: Context,
        @Suppress("UNUSED_PARAMETER") videoId: String,
    ) = Unit
    fun removeAll(@Suppress("UNUSED_PARAMETER") context: Context? = null, @Suppress("UNUSED_PARAMETER") ids: Collection<String> = emptyList()) = Unit
    @JvmName("removeAllSongs")
    fun removeAll(@Suppress("UNUSED_PARAMETER") context: Context, @Suppress("UNUSED_PARAMETER") songs: List<Song>) = Unit
    fun requeueWaiting(@Suppress("UNUSED_PARAMETER") context: Context) = Unit
    suspend fun exportExisting(@Suppress("UNUSED_PARAMETER") context: Context): Pair<Int, Int> = 0 to 0
    fun artFor(@Suppress("UNUSED_PARAMETER") videoId: String): java.io.File? = null
}

object DownloadedCopy {
    enum class Tier(val label: String) {
        HI_RES("Hi-Res"),
        LOSSLESS("Lossless"),
        DOLBY("Dolby"),
        DOLBY_ATMOS("Atmos"),
        HIGH("High"),
        NORMAL("Normal"),
        LOW("Low"),
    }

    fun tier(
        @Suppress("UNUSED_PARAMETER") entry: DownloadEntry,
        @Suppress("UNUSED_PARAMETER") durationMs: Long = 0L,
    ): Tier = Tier.NORMAL

    fun addonCanDownload(): Boolean = false
    fun canRedownloadLossless(@Suppress("UNUSED_PARAMETER") videoId: String): Boolean = false
    fun canRedownloadLossless(
        @Suppress("UNUSED_PARAMETER") entry: DownloadEntry,
        @Suppress("UNUSED_PARAMETER") addon: Boolean,
    ): Boolean = false
    fun describe(@Suppress("UNUSED_PARAMETER") videoId: String): String? = null
    fun describe(@Suppress("UNUSED_PARAMETER") entry: DownloadEntry): String? = null
}
