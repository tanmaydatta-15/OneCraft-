/*
 * OneCraft — OpenTune PageBleed Edge-to-Edge Margin System
 * Copyright (C) 2025-2026 Tanmay Datta
 * Adapted from OpenTune (justshivv/Opentune, GPL-3.0).
 */
package com.tanmaydatta.onecraft.ui

import androidx.compose.runtime.Stable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.offset

@Stable
class PageBleed(
    val startPx: () -> Int,
    val endPx: () -> Int,
) {
    companion object {
        /**
         * Returns the (start, end) room beside the centered page content column,
         * excluding the rail gutter and optional docked player pane/strip gutter.
         */
        fun around(
            windowWidthPx: Int,
            startGutterPx: Int,
            endGutterPx: Int,
            maxContentWidthPx: Int?,
            @Suppress("UNUSED_PARAMETER") direction: LayoutDirection = LayoutDirection.Ltr,
        ): Pair<Int, Int> {
            val remaining = (windowWidthPx - startGutterPx - endGutterPx).coerceAtLeast(0)
            val contentWidth = if (maxContentWidthPx != null) minOf(remaining, maxContentWidthPx) else remaining
            val extra = (remaining - contentWidth).coerceAtLeast(0)
            val leftExtra = extra / 2
            val rightExtra = extra - leftExtra
            return (startGutterPx + leftExtra) to (endGutterPx + rightExtra)
        }
    }
}

val LocalPageBleed = staticCompositionLocalOf<PageBleed?> { null }

fun Modifier.pageBleed(bleed: PageBleed? = null): Modifier {
    if (bleed == null) return this
    return this.layout { measurable, constraints ->
        val start = bleed.startPx()
        val end = bleed.endPx()
        val placeable = measurable.measure(
            if (constraints.hasBoundedWidth) {
                constraints.offset(horizontal = start + end)
            } else {
                constraints
            }
        )
        layout(placeable.width - start - end, placeable.height) {
            placeable.place(-start, 0)
        }
    }
}

fun Modifier.pageBleedPadding(bleed: PageBleed? = null): Modifier {
    if (bleed == null) return this
    return this.layout { measurable, constraints ->
        val start = bleed.startPx()
        val end = bleed.endPx()
        val placeable = measurable.measure(
            if (constraints.hasBoundedWidth) {
                constraints.offset(horizontal = -(start + end))
            } else {
                constraints
            }
        )
        layout(placeable.width + start + end, placeable.height) {
            placeable.place(start, 0)
        }
    }
}

@androidx.compose.runtime.Composable
fun rememberBleedPadding(
    contentPadding: androidx.compose.foundation.layout.PaddingValues,
): androidx.compose.foundation.layout.PaddingValues = contentPadding

