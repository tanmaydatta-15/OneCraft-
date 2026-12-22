package com.tanmaydatta.onecraft.data.download

import android.content.Context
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
)

object Downloads {
    enum class WaitReason { WIFI, STORAGE, RETRYING }

    private val _entries = MutableStateFlow<Map<String, DownloadEntry>>(emptyMap())
    val entries: StateFlow<Map<String, DownloadEntry>> = _entries.asStateFlow()

    fun entry(videoId: String): Flow<DownloadEntry?> = flowOf(_entries.value[videoId])
    fun entryNow(videoId: String): DownloadEntry? = _entries.value[videoId]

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
    fun remove(@Suppress("UNUSED_PARAMETER") videoId: String) = Unit
    fun remove(
        @Suppress("UNUSED_PARAMETER") context: Context,
        @Suppress("UNUSED_PARAMETER") videoId: String,
    ) = Unit
}

object DownloadedCopy {
    fun addonCanDownload(): Boolean = false
    fun canRedownloadLossless(@Suppress("UNUSED_PARAMETER") videoId: String): Boolean = false
    fun canRedownloadLossless(
        @Suppress("UNUSED_PARAMETER") entry: DownloadEntry,
        @Suppress("UNUSED_PARAMETER") addon: Boolean,
    ): Boolean = false
    fun describe(@Suppress("UNUSED_PARAMETER") videoId: String): String? = null
    fun describe(@Suppress("UNUSED_PARAMETER") entry: DownloadEntry): String? = null
}
