/*
 * OneCraft — OpenTune Adaptive Window Layout
 * Copyright (C) 2025-2026 Tanmay Datta
 * Breakpoints and layout contracts adapted from OpenTune (justshivv/Opentune, GPL-3.0).
 */
package com.tanmaydatta.onecraft.ui

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.unit.dp

const val SIDE_PLAYER_MIN_HEIGHT_DP = 560
val RAIL_GUTTER = 96.dp
val PANE_GUTTER = 404.dp
val STRIP_GUTTER = 96.dp

enum class WidthClass {
    COMPACT,
    MEDIUM,
    EXPANDED;

    companion object {
        fun of(widthDp: Int): WidthClass = when {
            widthDp < 600 -> COMPACT
            widthDp < 840 -> MEDIUM
            else -> EXPANDED
        }
    }
}

enum class NavChrome {
    DOCK,
    RAIL,
}

enum class NowPlaying {
    NONE,
    DOCK,
    BAR,
    PANE,
    STRIP,
}

enum class PageSpread {
    PHONE,
    ROOMY,
    SIDE_BY_SIDE,
}

@Immutable
data class AppLayout(
    val width: WidthClass = WidthClass.COMPACT,
    val nav: NavChrome = NavChrome.DOCK,
    val nowPlaying: NowPlaying = NowPlaying.NONE,
    val contentMaxWidthDp: Int? = null,
    val sidePlayer: Boolean = false,
    val spread: PageSpread = PageSpread.PHONE,
)

fun appLayout(
    widthDp: Int,
    heightDp: Int,
    hasSong: Boolean,
    paneCollapsed: Boolean = false,
    sidePlayer: Boolean = true,
    wideLayout: Boolean = true,
): AppLayout {
    if (widthDp <= 0 || heightDp <= 0 || !wideLayout) {
        return AppLayout(
            width = WidthClass.of(widthDp.coerceAtLeast(0)),
            nav = NavChrome.DOCK,
            nowPlaying = if (hasSong) NowPlaying.DOCK else NowPlaying.NONE,
            contentMaxWidthDp = null,
            sidePlayer = false,
            spread = PageSpread.PHONE,
        )
    }

    val widthClass = WidthClass.of(widthDp)
    if (widthClass == WidthClass.COMPACT) {
        return AppLayout(
            width = widthClass,
            nav = NavChrome.DOCK,
            nowPlaying = if (hasSong) NowPlaying.DOCK else NowPlaying.NONE,
            contentMaxWidthDp = null,
            sidePlayer = false,
            spread = PageSpread.PHONE,
        )
    }

    val canDockPane = widthClass == WidthClass.EXPANDED && heightDp >= SIDE_PLAYER_MIN_HEIGHT_DP && sidePlayer
    val nowPlaying = when {
        !hasSong -> NowPlaying.NONE
        canDockPane && paneCollapsed -> NowPlaying.STRIP
        canDockPane -> NowPlaying.PANE
        else -> NowPlaying.BAR
    }
    val docked = nowPlaying == NowPlaying.PANE || nowPlaying == NowPlaying.STRIP
    val contentMaxWidthDp = when (widthClass) {
        WidthClass.MEDIUM -> 720
        WidthClass.EXPANDED -> 840
        WidthClass.COMPACT -> null
    }
    val endReserve = when (nowPlaying) {
        NowPlaying.PANE -> 404
        NowPlaying.STRIP -> 96
        else -> 0
    }
    val availablePageWidth = widthDp - 96 - endReserve
    val spread = when {
        heightDp < SIDE_PLAYER_MIN_HEIGHT_DP -> PageSpread.PHONE
        availablePageWidth >= 700 && widthDp > heightDp -> PageSpread.SIDE_BY_SIDE
        availablePageWidth >= 560 -> PageSpread.ROOMY
        else -> PageSpread.PHONE
    }

    return AppLayout(
        width = widthClass,
        nav = NavChrome.RAIL,
        nowPlaying = nowPlaying,
        contentMaxWidthDp = contentMaxWidthDp,
        sidePlayer = docked,
        spread = spread,
    )
}

fun gridColumns(
    availableWidthDp: Float,
    @Suppress("UNUSED_PARAMETER") minCellDp: Float = 0f,
    @Suppress("UNUSED_PARAMETER") spacingDp: Float = 0f,
): Int = when {
    availableWidthDp >= 900f -> 4
    availableWidthDp >= 600f -> 3
    else -> 2
}

@androidx.compose.runtime.Composable
fun currentPageSpread(): PageSpread = LocalAppLayout.current.spread

val LocalAppLayout = compositionLocalOf { AppLayout() }
