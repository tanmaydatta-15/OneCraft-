package com.tanmaydatta.onecraft.ui.share

import android.content.Context
import com.tanmaydatta.onecraft.data.model.Song

object ShareCard {
    fun share(
        @Suppress("UNUSED_PARAMETER") context: Context,
        @Suppress("UNUSED_PARAMETER") song: Song,
        @Suppress("UNUSED_PARAMETER") atMs: Long = 0L,
        @Suppress("UNUSED_PARAMETER") lengthMs: Long = 0L,
        @Suppress("UNUSED_PARAMETER") fromHere: Boolean = false,
    ) = Unit
}

object ListShare {
    fun shareList(
        @Suppress("UNUSED_PARAMETER") context: Context,
        @Suppress("UNUSED_PARAMETER") title: String,
        @Suppress("UNUSED_PARAMETER") url: String,
        @Suppress("UNUSED_PARAMETER") thumbnails: List<String?> = emptyList(),
        @Suppress("UNUSED_PARAMETER") subtitle: String = "",
    ) = Unit
}
