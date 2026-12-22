package com.tanmaydatta.onecraft.ui.share

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import com.tanmaydatta.onecraft.data.history.ReplaySummary
import com.tanmaydatta.onecraft.data.library.LocalPlaylist
import com.tanmaydatta.onecraft.data.model.Song

object ShareCard {
    fun share(
        @Suppress("UNUSED_PARAMETER") context: Context,
        @Suppress("UNUSED_PARAMETER") song: Song,
        @Suppress("UNUSED_PARAMETER") atMs: Long = 0L,
        @Suppress("UNUSED_PARAMETER") lengthMs: Long = 0L,
        @Suppress("UNUSED_PARAMETER") fromHere: Boolean = false,
    ) = Unit

    val saveNeedsPermission: Boolean = false

    fun saveImage(
        @Suppress("UNUSED_PARAMETER") context: Context,
        @Suppress("UNUSED_PARAMETER") bitmap: Bitmap,
        @Suppress("UNUSED_PARAMETER") name: String = "onecraft_share",
    ): android.net.Uri? = null

    fun sendImage(
        @Suppress("UNUSED_PARAMETER") context: Context,
        @Suppress("UNUSED_PARAMETER") bitmap: Bitmap?,
        @Suppress("UNUSED_PARAMETER") fileName: String = "onecraft.png",
        @Suppress("UNUSED_PARAMETER") text: String? = null,
        @Suppress("UNUSED_PARAMETER") title: String = "OneCraft",
    ) = Unit
}

object ListShare {
    fun countLine(count: Int): String = "$count songs"
    fun coversFor(songs: List<Song>): List<String?> = songs.mapNotNull { it.thumbnailUrl }.take(4)
    fun coversFor(cover: String?, songs: List<Song>): List<String?> =
        listOfNotNull(cover) + songs.mapNotNull { it.thumbnailUrl }.take(4)
    fun shareList(
        @Suppress("UNUSED_PARAMETER") context: Context,
        @Suppress("UNUSED_PARAMETER") title: String,
        @Suppress("UNUSED_PARAMETER") url: String,
        @Suppress("UNUSED_PARAMETER") thumbnails: List<String?> = emptyList(),
        @Suppress("UNUSED_PARAMETER") subtitle: String = "",
    ) = Unit
    fun shareLocal(@Suppress("UNUSED_PARAMETER") context: Context, @Suppress("UNUSED_PARAMETER") playlist: LocalPlaylist) = Unit
    fun shareLocal(
        @Suppress("UNUSED_PARAMETER") context: Context,
        @Suppress("UNUSED_PARAMETER") name: String,
        @Suppress("UNUSED_PARAMETER") songs: List<Song>,
    ) = Unit
    fun sharePlaylist(
        @Suppress("UNUSED_PARAMETER") context: Context,
        @Suppress("UNUSED_PARAMETER") id: String,
        @Suppress("UNUSED_PARAMETER") title: String = "",
        @Suppress("UNUSED_PARAMETER") covers: List<String?> = emptyList(),
        @Suppress("UNUSED_PARAMETER") subtitle: String = "",
    ) = Unit
    fun shareSpotify(@Suppress("UNUSED_PARAMETER") context: Context, @Suppress("UNUSED_PARAMETER") id: String, @Suppress("UNUSED_PARAMETER") title: String = "") = Unit
    fun shareSpotify(
        @Suppress("UNUSED_PARAMETER") context: Context,
        @Suppress("UNUSED_PARAMETER") title: String,
        @Suppress("UNUSED_PARAMETER") id: String,
        @Suppress("UNUSED_PARAMETER") covers: List<String?>,
        @Suppress("UNUSED_PARAMETER") subtitle: String,
    ) = Unit
}

@Composable
fun ReplayShareSheet(
    @Suppress("UNUSED_PARAMETER") summary: ReplaySummary,
    @Suppress("UNUSED_PARAMETER") onDismiss: () -> Unit,
) = Unit

@Composable
fun ReplayShareSheet(
    @Suppress("UNUSED_PARAMETER") summary: ReplaySummary,
    @Suppress("UNUSED_PARAMETER") heading: String,
    @Suppress("UNUSED_PARAMETER") onDismiss: () -> Unit,
) = Unit
