/*
 * OneCraft — Lightweight Backdrop Compatibility Shim (Pure Compose / zero extra dependency)
 * Provides the exact com.kyant.backdrop API used by ported OpenTune Liquid Glass UI files.
 */
package com.kyant.backdrop

import androidx.compose.foundation.border
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Stable
open class Backdrop

class BackdropEffectScope internal constructor(
    val size: Size,
    val density: Density,
) {
    internal var blurPx: Float = 0f
    internal var saturation: Float = 1f
    internal var brightness: Float = 0f
    internal var hasLens: Boolean = false
    internal var lensDepthPx: Float = 0f

    fun Float.toPx(): Float = this * density.density
    val Dp.toPxVal: Float get() = this.value * density.density
    fun Dp.toPx(): Float = this.value * density.density
}

class BackdropDrawScope internal constructor(
    private val backing: DrawScope,
) : DrawScope by backing

fun Modifier.drawBackdrop(
    @Suppress("UNUSED_PARAMETER") backdrop: Backdrop,
    shape: () -> Shape,
    highlight: (() -> com.kyant.backdrop.highlight.Highlight?)? = null,
    innerShadow: (() -> com.kyant.backdrop.shadow.InnerShadow?)? = null,
    effects: BackdropEffectScope.() -> Unit = {},
    shadow: (() -> com.kyant.backdrop.shadow.Shadow?)? = null,
    onDrawSurface: (DrawScope.() -> Unit)? = null,
    layerBlock: (() -> Unit)? = null,
): Modifier {
    val resolvedShape = runCatching { shape() }.getOrDefault(RectangleShape)
    val hl = highlight?.invoke()
    val hasInner = innerShadow?.invoke() != null
    val hasShadow = shadow?.invoke() != null
    val rimBrush = if (hl != null) {
        Brush.linearGradient(
            0f to Color.White.copy(alpha = 0.48f),
            0.45f to Color.White.copy(alpha = 0.12f),
            1f to Color.White.copy(alpha = 0.28f),
        )
    } else null
    val base = this.clip(resolvedShape).drawWithContent {
        val effectScope = BackdropEffectScope(size, this).apply(effects)
        drawContent()
        if (onDrawSurface != null) {
            onDrawSurface(this)
        }
        if (effectScope.hasLens || hasInner || hasShadow) {
            drawRect(
                Brush.verticalGradient(
                    0f to Color.White.copy(alpha = if (effectScope.hasLens) 0.16f else 0.08f),
                    0.4f to Color.Transparent,
                    0.78f to Color.Transparent,
                    1f to Color.White.copy(alpha = if (effectScope.hasLens) 0.09f else 0.04f),
                )
            )
        }
    }
    return if (rimBrush != null) base.border(1.dp, rimBrush, resolvedShape) else base
}
