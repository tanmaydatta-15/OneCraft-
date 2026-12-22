package com.tanmaydatta.onecraft.ui

import android.content.Context
import java.util.Locale

object LauncherShortcuts {
    fun update(@Suppress("UNUSED_PARAMETER") context: Context) = Unit
}

object ScreenCache {
    fun clear() = Unit
}

fun formatTime(ms: Long): String {
    val totalSeconds = (ms.coerceAtLeast(0L)) / 1000L
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return if (hours > 0L) {
        String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.US, "%d:%02d", minutes, seconds)
    }
}
