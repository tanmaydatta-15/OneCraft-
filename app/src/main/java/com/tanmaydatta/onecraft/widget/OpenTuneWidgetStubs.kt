package com.tanmaydatta.onecraft.widget

import android.content.Context
import android.provider.Settings

object RecognizeOverlay {
    fun allowed(context: Context): Boolean = Settings.canDrawOverlays(context)
}

object RecognizeWidget {
    fun refresh(@Suppress("UNUSED_PARAMETER") context: Context) = Unit
}
