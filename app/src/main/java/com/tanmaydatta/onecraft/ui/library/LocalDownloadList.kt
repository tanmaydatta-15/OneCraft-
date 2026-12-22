package com.tanmaydatta.onecraft.ui.library

import androidx.compose.runtime.staticCompositionLocalOf
import com.tanmaydatta.onecraft.data.model.Song

class DownloadListScope(
    val id: String = "",
    private val onKeepPicked: (List<Song>) -> Unit = {},
) {
    fun keepPicked(songs: List<Song>) = onKeepPicked(songs)
}

val LocalDownloadList = staticCompositionLocalOf<DownloadListScope?> { null }
