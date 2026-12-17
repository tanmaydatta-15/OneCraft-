/*
 * OneCraft — Video Player Compatibility Types & Chapter Builder
 * Copyright (C) 2025-2026 Tanmay Datta
 * Preserves package com.tanmaydatta.onecraft.ui.screens symbols referenced by unit tests.
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.tanmaydatta.onecraft.ui.screens

import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.AspectRatioFrameLayout

@androidx.annotation.OptIn(UnstableApi::class)
enum class VideoAspectRatioMode(
    val label: String,
    val resizeMode: Int
) {
    FIT("Fit", AspectRatioFrameLayout.RESIZE_MODE_FIT),
    FILL("Fill", AspectRatioFrameLayout.RESIZE_MODE_FILL),
    ZOOM("Zoom", AspectRatioFrameLayout.RESIZE_MODE_ZOOM);

    fun next(): VideoAspectRatioMode = when (this) {
        FIT -> FILL
        FILL -> ZOOM
        ZOOM -> FIT
    }
}

internal data class VideoChapterItem(
    val index: Int,
    val title: String,
    val startMs: Long,
    val endMs: Long
)

internal fun buildChaptersForVideo(durationMs: Long): List<VideoChapterItem> {
    val safeDuration = durationMs.coerceAtLeast(10_000L)
    if (safeDuration < 45_000L) {
        val mid = safeDuration / 2L
        return listOf(
            VideoChapterItem(0, "Opening", 0L, mid),
            VideoChapterItem(1, "Main Clip", mid, safeDuration)
        )
    }
    val q1 = (safeDuration * 0.16f).toLong()
    val q2 = (safeDuration * 0.45f).toLong()
    val q3 = (safeDuration * 0.78f).toLong()
    return listOf(
        VideoChapterItem(0, "Intro", 0L, q1),
        VideoChapterItem(1, "Main Sequence", q1, q2),
        VideoChapterItem(2, "Key Highlights", q2, q3),
        VideoChapterItem(3, "Outro & Wrap-Up", q3, safeDuration)
    )
}
