/*
 * OneCraft — OpenTune PageButtons & PageBackdropScope
 * Copyright (C) 2025-2026 Tanmay Datta
 * Adapted from OpenTune (justshivv/Opentune, GPL-3.0).
 */
package com.tanmaydatta.onecraft.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.kyant.backdrop.backdrops.emptyBackdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberCombinedBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.tanmaydatta.onecraft.ui.bridge.AppSettings
import com.tanmaydatta.onecraft.ui.bridge.PageButtons
import com.tanmaydatta.onecraft.ui.pageBleed

@Immutable
data class PageAccent(val fill: Color, val ink: Color)

val LocalPageAccent = compositionLocalOf<PageAccent?> { null }

val LocalPageBackdrop = staticCompositionLocalOf<LayerBackdrop?> { null }

@Composable
fun pageGlassOn(): Boolean {
    val ui by AppSettings.ui.collectAsState()
    return ui.pageButtons == PageButtons.GLASS && backdropBlurOn()
}

@Composable
fun PageBackdropScope(content: @Composable () -> Unit) {
    val backdrop = rememberLayerBackdrop()
    val on = pageGlassOn()
    CompositionLocalProvider(LocalPageBackdrop provides backdrop.takeIf { on }, content = content)
}

@Composable
fun Modifier.recordPageBackdrop(): Modifier {
    val backdrop = LocalPageBackdrop.current ?: return this
    return this.layerBackdrop(backdrop)
}

@Composable
fun PlainPageBackdrop() {
    if (LocalPageBackdrop.current == null) return
    Box(Modifier.fillMaxSize().pageBleed().recordPageBackdrop().background(MaterialTheme.colorScheme.background))
}

@Composable
fun rememberHeaderBackdrop(picture: LayerBackdrop?): Backdrop? {
    val page = LocalPageBackdrop.current
    val on = pageGlassOn()
    val both = rememberCombinedBackdrop(page ?: emptyBackdrop(), picture ?: emptyBackdrop())
    return both.takeIf { on && (page != null || picture != null) }
}

fun Modifier.recordHeaderPicture(picture: LayerBackdrop, backdrop: Backdrop?): Modifier =
    if (backdrop == null) this else this.layerBackdrop(picture)

@Composable
fun HeaderButtonsScope(backdrop: Backdrop?, accent: PageAccent?, content: @Composable () -> Unit) {
    val ui by AppSettings.ui.collectAsState()
    CompositionLocalProvider(
        LocalBackdrop provides (backdrop ?: LocalBackdrop.current),
        LocalPageAccent provides accent.takeIf { ui.pageButtons == PageButtons.ACCENT },
        content = content,
    )
}

@Composable
internal fun Modifier.pageButtonFace(shape: Shape, poster: Boolean = posterLayout()): Modifier {
    val accent = LocalPageAccent.current
    if (accent != null) {
        return this.clip(shape).background(accent.fill).border(
            1.dp,
            Brush.verticalGradient(0f to Color.White.copy(alpha = 0.34f), 1f to Color.White.copy(alpha = 0.12f)),
            shape,
        )
    }
    return if (poster) this.posterGlass(shape) else this.glass(shape).clip(shape)
}

@Composable
internal fun pageButtonInk(): Color = LocalPageAccent.current?.ink ?: MaterialTheme.colorScheme.onSurface

internal fun inkOn(fill: Color): Color {
    val l = fill.luminance()
    return if ((l + 0.05f) * (l + 0.05f) > 1.05f * 0.05f) Color(0xFF111114) else Color.White
}
