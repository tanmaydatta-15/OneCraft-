package com.tanmaydatta.onecraft.ui.connect

import android.content.Context
import com.tanmaydatta.onecraft.data.connect.WatchDevice
import com.tanmaydatta.onecraft.data.model.Song

object SendToWatch {
    fun label(): String = "Send to watch"
    fun label(
        watch: WatchDevice,
        @Suppress("UNUSED_PARAMETER") all: List<WatchDevice>,
    ): String = if (all.size > 1 && watch.name.isNotBlank()) "Send to ${watch.name}" else "Send to watch"

    fun song(@Suppress("UNUSED_PARAMETER") song: Song) = Unit
    fun song(
        @Suppress("UNUSED_PARAMETER") context: Context,
        @Suppress("UNUSED_PARAMETER") watch: WatchDevice,
        @Suppress("UNUSED_PARAMETER") song: Song,
    ) = Unit

    fun collection(@Suppress("UNUSED_PARAMETER") title: String, @Suppress("UNUSED_PARAMETER") songs: List<Song>) = Unit
    fun collection(
        @Suppress("UNUSED_PARAMETER") context: Context,
        @Suppress("UNUSED_PARAMETER") watch: WatchDevice,
        @Suppress("UNUSED_PARAMETER") browseId: String,
        @Suppress("UNUSED_PARAMETER") title: String,
        @Suppress("UNUSED_PARAMETER") subtitle: String = "",
        @Suppress("UNUSED_PARAMETER") thumbnailUrl: String? = null,
    ) = Unit
}
