/*
 * OneCraft — Live Backdrop & RenderEffect Blur Shim (API 31+ hardware blur + pure Compose fallback)
 * Provides the exact com.kyant.backdrop API used by ported OpenTune Liquid Glass UI files.
 */
package com.kyant.backdrop

import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.RenderEffect as AndroidRenderEffect
import android.graphics.Shader
import android.os.Build
import androidx.compose.foundation.border
import androidx.compose.runtime.Stable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.tanmaydatta.onecraft.data.settings.AppSettings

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
    backdrop: Backdrop,
    shape: () -> Shape,
    highlight: (() -> com.kyant.backdrop.highlight.Highlight?)? = null,
    innerShadow: (() -> com.kyant.backdrop.shadow.InnerShadow?)? = null,
    effects: BackdropEffectScope.() -> Unit = {},
    shadow: (() -> com.kyant.backdrop.shadow.Shadow?)? = null,
    onDrawSurface: (DrawScope.() -> Unit)? = null,
    layerBlock: (() -> Unit)? = null,
): Modifier = composed {
    val ui by AppSettings.ui.collectAsState()
    val resolvedShape = runCatching { shape() }.getOrDefault(RectangleShape)
    val hl = highlight?.invoke()
    val hasInner = innerShadow?.invoke() != null
    val hasShadow = shadow?.invoke() != null
    val rimBrush = if (hl != null) {
        Brush.linearGradient(
            0f to Color.White.copy(alpha = 0.44f),
            0.45f to Color.White.copy(alpha = 0.14f),
            1f to Color.White.copy(alpha = 0.28f),
        )
    } else null
    val layerBackdrop = backdrop as? LayerBackdrop
    val canBlur = !ui.reduceBlur && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && layerBackdrop != null
    val blurLayer = if (canBlur) rememberGraphicsLayer() else null
    val isBlurRecording = remember { booleanArrayOf(false) }
    val myPos = remember { arrayOf(Offset.Zero) }

    val shadowed = if (hasShadow) {
        this.shadow(
            elevation = 10.dp,
            shape = resolvedShape,
            clip = false,
            ambientColor = Color.Black.copy(alpha = 0.22f),
            spotColor = Color.Black.copy(alpha = 0.28f),
        )
    } else this

    val base = shadowed
        .onGloballyPositioned { coords ->
            if (coords.isAttached) {
                runCatching { myPos[0] = coords.positionInRoot() }
            }
        }
        .clip(resolvedShape)
        .drawWithContent {
            val effectScope = BackdropEffectScope(size, this).apply(effects)
            val source = layerBackdrop?.layer
            if (
                canBlur &&
                blurLayer != null &&
                source != null &&
                size.width >= 1f &&
                size.height >= 1f &&
                layerBackdrop.hasRecorded &&
                !layerBackdrop.isRecording &&
                !isBlurRecording[0]
            ) {
                isBlurRecording[0] = true
                try {
                    val r = effectScope.blurPx.coerceIn(4f, 72f)
                    val blurEffect = AndroidRenderEffect.createBlurEffect(r, r, Shader.TileMode.CLAMP)
                    val sat = effectScope.saturation
                    val bri = effectScope.brightness
                    val finalEffect = if (sat != 1f || bri != 0f) {
                        val matrix = ColorMatrix().apply { setSaturation(sat) }
                        if (bri != 0f) {
                            val b = bri * 255f
                            matrix.postConcat(
                                ColorMatrix(
                                    floatArrayOf(
                                        1f, 0f, 0f, 0f, b,
                                        0f, 1f, 0f, 0f, b,
                                        0f, 0f, 1f, 0f, b,
                                        0f, 0f, 0f, 1f, 0f,
                                    )
                                )
                            )
                        }
                        val colorEffect = AndroidRenderEffect.createColorFilterEffect(ColorMatrixColorFilter(matrix))
                        AndroidRenderEffect.createChainEffect(colorEffect, blurEffect)
                    } else {
                        blurEffect
                    }
                    blurLayer.renderEffect = finalEffect.asComposeRenderEffect()
                    val dx = layerBackdrop.rootPosition.x - myPos[0].x
                    val dy = layerBackdrop.rootPosition.y - myPos[0].y
                    clipRect {
                        blurLayer.record {
                            translate(left = dx, top = dy) {
                                drawLayer(source)
                            }
                        }
                        drawLayer(blurLayer)
                    }
                } catch (_: Throwable) {
                } finally {
                    isBlurRecording[0] = false
                }
            }
            if (onDrawSurface != null) {
                onDrawSurface(this)
            }
            drawContent()
            if (effectScope.hasLens || hasInner || hasShadow) {
                drawRect(
                    Brush.verticalGradient(
                        0f to Color.White.copy(alpha = if (effectScope.hasLens) 0.18f else 0.08f),
                        0.38f to Color.Transparent,
                        0.76f to Color.Transparent,
                        1f to Color.White.copy(alpha = if (effectScope.hasLens) 0.10f else 0.04f),
                    )
                )
            }
        }
    if (rimBrush != null) base.border(1.dp, rimBrush, resolvedShape) else base
}
