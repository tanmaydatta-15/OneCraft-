/*
 * OneCraft — OpenTune Liquid Glass & Surface System (Zero-Dependency Native Compose Implementation)
 * Copyright (C) 2025-2026 Tanmay Datta
 * Adapted from OpenTune (justshivv/Opentune, GPL-3.0).
 * Uses native Android hardwareRenderEffect / translucent specular gradients with AMOLED & reduced-blur fallbacks.
 */
package com.tanmaydatta.onecraft.ui.components

import android.graphics.RenderEffect
import android.graphics.Shader
import android.os.Build
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.geometry.isUnspecified
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tanmaydatta.onecraft.ui.LocalPageBleed
import com.tanmaydatta.onecraft.ui.bridge.AppSettings
import com.tanmaydatta.onecraft.ui.bridge.GlassStyle
import com.tanmaydatta.onecraft.ui.bridge.Tr
import com.tanmaydatta.onecraft.ui.pageBleed
import com.tanmaydatta.onecraft.ui.pageBleedPadding
import com.tanmaydatta.onecraft.ui.theme.AppIcons
import com.tanmaydatta.onecraft.ui.theme.Icon
import com.tanmaydatta.onecraft.ui.theme.SystemBarBackdrops
import com.tanmaydatta.onecraft.ui.theme.Text

@Stable
open class GlassBackdrop

@Stable
class LayerBackdrop : GlassBackdrop()

@Composable
fun rememberLayerBackdrop(): LayerBackdrop = remember { LayerBackdrop() }

@Composable
fun rememberCombinedBackdrop(first: GlassBackdrop?, second: GlassBackdrop?): GlassBackdrop =
    remember(first, second) { GlassBackdrop() }

fun Modifier.layerBackdrop(@Suppress("UNUSED_PARAMETER") backdrop: LayerBackdrop): Modifier = this

data class PageWash(val tint: Color, val base: Color, val glow: Color)

val LocalPageWash = staticCompositionLocalOf<PageWash?> { null }
val LocalBackdrop = staticCompositionLocalOf<GlassBackdrop?> { null }

val liquidGlassSupported: Boolean get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
val backdropBlurSupported: Boolean get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

@Composable
fun backdropBlurOn(): Boolean {
    val ui by AppSettings.ui.collectAsState()
    return backdropBlurSupported && !ui.reduceBlur
}

@Composable
fun liquidGlassOn(): Boolean {
    val ui by AppSettings.ui.collectAsState()
    return liquidGlassSupported && !ui.reduceBlur
}

private const val FROST_FILM = 0.30f
private const val LIQUID_SWELL = 0.05f

@Composable
fun Modifier.glass(
    shape: Shape,
    tint: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    touchResponse: Boolean = true,
    swell: Boolean = true,
): Modifier {
    val ui by AppSettings.ui.collectAsState()
    val liquidOn = liquidGlassOn()
    val edge = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f)
    val dark = MaterialTheme.colorScheme.surface.luminance() <= 0.5f
    val lite = GlassPerformance.lite || GlassPerformance.isHeavy
    val touch = remember { LiquidTouch() }
    val live = liquidOn && !lite && !ui.reduceAnimation && touchResponse

    val press by animateFloatAsState(
        targetValue = if (live && touch.down) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.5f, stiffness = 320f),
        label = "liquidPress",
    )

    if (liquidOn) {
        DisposableEffect(Unit) {
            GlassPerformance.glassShowing++
            onDispose { GlassPerformance.glassShowing-- }
        }
    }

    val body = if (live) this.liquidTouch(touch, swell) { press } else this

    if (liquidOn && ui.glassStyle == GlassStyle.WEB) {
        val film = if (tint.alpha < 1f) tint else webFilm(dark)
        return body.webLensSurface(shape, film, dark) { touchLight(touch, press, dark) }
    }

    if (liquidOn && !ui.reduceBlur) {
        val base = if (tint.alpha < 1f) tint else {
            if (dark) Color(0xFF191920).copy(alpha = 0.72f) else Color.White.copy(alpha = 0.76f)
        }
        return body
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    0f to base.copy(alpha = (base.alpha + 0.08f).coerceAtMost(0.92f)),
                    0.5f to base,
                    1f to base.copy(alpha = (base.alpha - 0.04f).coerceAtLeast(0.45f)),
                ),
                shape = shape,
            )
            .drawWithContent {
                drawContent()
                drawRect(
                    Brush.verticalGradient(
                        0f to Color.White.copy(alpha = if (dark) 0.11f else 0.22f),
                        0.45f to Color.Transparent,
                    )
                )
                drawRect(
                    Brush.verticalGradient(
                        0.72f to Color.Transparent,
                        1f to Color.White.copy(alpha = if (dark) 0.06f else 0.14f),
                    )
                )
                touchLight(touch, press, dark)
            }
            .border(
                1.0.dp,
                Brush.linearGradient(
                    0f to Color.White.copy(alpha = if (dark) 0.42f else 0.80f),
                    0.45f to Color.White.copy(alpha = if (dark) 0.12f else 0.28f),
                    1f to Color.White.copy(alpha = if (dark) 0.30f else 0.56f),
                ),
                shape,
            )
    }

    val baseFill = if (tint.alpha < 1f) {
        lerp(MaterialTheme.colorScheme.surfaceContainerHigh, tint.copy(alpha = 1f), tint.alpha)
    } else {
        if (ui.reduceBlur) MaterialTheme.colorScheme.surfaceContainerHigh else tint.copy(alpha = 0.90f)
    }
    val filled = body.clip(shape).background(baseFill, shape)
    return if (ui.materialLook && ui.reduceBlur) {
        filled
    } else {
        filled.border(0.75.dp, edge, shape)
    }
}

@Composable
fun GlassPage(
    modifier: Modifier = Modifier,
    overlay: @Composable BoxScope.() -> Unit,
    content: @Composable BoxScope.() -> Unit,
) {
    val backdrop = rememberLayerBackdrop()
    val sampled = backdropBlurOn()
    val bleed = LocalPageBleed.current
    Box(modifier) {
        Box(
            Modifier
                .fillMaxSize()
                .pageBleed(bleed)
                .background(MaterialTheme.colorScheme.background),
        ) {
            Box(
                Modifier
                    .fillMaxSize()
                    .pageBleedPadding(bleed),
                content = content,
            )
        }
        CompositionLocalProvider(
            LocalBackdrop provides backdrop.takeIf { sampled },
        ) {
            TopEdgeFrost(Modifier.align(Alignment.TopCenter).pageBleed(bleed))
            SystemBarBackdrops(top = true, bottom = false, modifier = Modifier.pageBleed(bleed))
            overlay()
        }
    }
}

@Stable
internal class LiquidTouch {
    var down by mutableStateOf(false)
    var at by mutableStateOf(Offset.Unspecified)
}

private fun Modifier.liquidTouch(
    touch: LiquidTouch,
    swell: Boolean,
    press: () -> Float,
): Modifier {
    val tracked = this.pointerInput(touch) {
        awaitEachGesture {
            val first = awaitPointerEvent(PointerEventPass.Initial)
                .changes
                .firstOrNull { it.pressed } ?: return@awaitEachGesture
            touch.at = first.position
            touch.down = true
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                val still = event.changes.firstOrNull { it.pressed } ?: break
                touch.at = still.position
            }
            touch.down = false
        }
    }
    if (!swell) return tracked
    return tracked.graphicsLayer {
        val p = press()
        if (p == 0f || size.width <= 0f || size.height <= 0f) return@graphicsLayer
        scaleX = 1f + minOf(LIQUID_SWELL, 8.dp.toPx() / size.width) * p
        scaleY = 1f + minOf(LIQUID_SWELL, 5.dp.toPx() / size.height) * p
        val at = touch.at
        if (at.isSpecified) {
            transformOrigin = TransformOrigin(
                1f - (at.x / size.width).coerceIn(0f, 1f),
                1f - (at.y / size.height).coerceIn(0f, 1f),
            )
        }
    }
}

private fun DrawScope.touchLight(touch: LiquidTouch, press: Float, dark: Boolean) {
    val at = touch.at
    val strength = press.coerceIn(0f, 1f)
    if (strength < 0.01f || at.isUnspecified) return
    val radius = maxOf(size.width, size.height) * 0.62f
    if (radius <= 0f) return
    drawRect(
        Brush.radialGradient(
            0f to Color.White.copy(alpha = (if (dark) 0.28f else 0.40f) * strength),
            1f to Color.Transparent,
            center = at,
            radius = radius,
        ),
    )
}

@Composable
fun Modifier.webLiquidGlass(shape: Shape, film: Color): Modifier {
    val ui by AppSettings.ui.collectAsState()
    if (!liquidGlassSupported || ui.reduceBlur) return this.glass(shape, tint = film, swell = false)
    val dark = MaterialTheme.colorScheme.surface.luminance() <= 0.5f
    DisposableEffect(Unit) {
        GlassPerformance.glassShowing++
        onDispose { GlassPerformance.glassShowing-- }
    }
    return this.webLensSurface(shape, film, dark)
}

internal fun webFilm(dark: Boolean): Color =
    if (dark) Color(0xFF1E2026).copy(alpha = 0.64f) else Color.White.copy(alpha = 0.68f)

private fun Modifier.webLensSurface(
    shape: Shape,
    film: Color,
    dark: Boolean,
    overlay: DrawScope.() -> Unit = {},
): Modifier = this
    .clip(shape)
    .background(film, shape)
    .drawWithContent {
        drawContent()
        drawRect(
            Brush.verticalGradient(
                0f to Color.White.copy(alpha = if (dark) 0.12f else 0.20f),
                0.45f to Color.Transparent,
            )
        )
        overlay()
    }
    .border(
        1.dp,
        Brush.linearGradient(
            0f to Color.White.copy(alpha = if (dark) 0.50f else 0.90f),
            0.5f to Color.White.copy(alpha = if (dark) 0.08f else 0.22f),
            1f to Color.White.copy(alpha = if (dark) 0.28f else 0.58f),
        ),
        shape,
    )

fun Modifier.hardwareBlurBackground(radiusPx: Float): Modifier =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && radiusPx > 0.5f) {
        this.graphicsLayer {
            renderEffect = RenderEffect.createBlurEffect(
                radiusPx,
                radiusPx,
                Shader.TileMode.CLAMP,
            ).asComposeRenderEffect()
        }
    } else {
        this
    }

@Composable
fun TopEdgeFrost(modifier: Modifier = Modifier) {
    val ui by AppSettings.ui.collectAsState()
    if (!ui.frostedTopEdge) return
    val page = MaterialTheme.colorScheme.background
    val edge = LocalPageWash.current?.tint ?: page
    val height = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 28.dp
    Box(
        modifier
            .fillMaxWidth()
            .height(height)
            .background(
                Brush.verticalGradient(
                    0f to edge.copy(alpha = if (ui.reduceBlur) 0.85f else 0.62f),
                    0.55f to edge.copy(alpha = 0.25f),
                    1f to Color.Transparent,
                )
            ),
    )
}

@Composable
fun GlassIconButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 52.dp,
    content: (@Composable () -> Unit)? = null,
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onSurface,
        modifier = modifier
            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
            .size(size)
            .then(if (posterLayout()) Modifier.posterGlass(CircleShape) else Modifier.glass(CircleShape)),
    ) {
        val named = if (content != null && contentDescription != null) {
            val said = Tr.t(contentDescription)
            Modifier.clearAndSetSemantics { this.contentDescription = said }
        } else Modifier
        Box(named, contentAlignment = Alignment.Center) {
            if (content != null) content() else Icon(icon, contentDescription, Modifier.size(size * 0.44f))
        }
    }
}

@Composable
fun GlassBackButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    GlassIconButton(AppIcons.ArrowBack, "Back", onClick, modifier)
}

@Composable
fun GlassPill(modifier: Modifier = Modifier, content: @Composable RowScope.() -> Unit) {
    Row(
        modifier
            .height(48.dp)
            .glass(CircleShape)
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

@Composable
fun PageHeader(title: String, onBack: (() -> Unit)? = null, actions: (@Composable () -> Unit)? = null) {
    Column(
        Modifier
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(top = 8.dp),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (onBack != null) GlassBackButton(onBack) else Box(Modifier.size(48.dp))
            Box(Modifier.weight(1f))
            actions?.invoke()
        }
        Text(
            title,
            style = if (posterLayout()) {
                MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Black, letterSpacing = (-0.5).sp)
            } else {
                MaterialTheme.typography.displaySmall
            },
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 8.dp),
        )
    }
}

class LensSource internal constructor(internal val layer: LayerBackdrop, internal val bent: GlassBackdrop)

@Composable
fun rememberLensSource(): LensSource? {
    val page = LocalBackdrop.current
    val layer = rememberLayerBackdrop()
    if (page == null || !liquidGlassOn() || GlassPerformance.lite) return null
    val bent = rememberCombinedBackdrop(page, layer)
    return remember(layer, bent) { LensSource(layer, bent) }
}

fun Modifier.lensSource(source: LensSource?): Modifier =
    if (source == null) this else this.layerBackdrop(source.layer)

fun Modifier.raisedLens(source: LensSource?, shape: Shape, dark: Boolean): Modifier =
    if (source != null) {
        this
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color.White.copy(alpha = if (dark) 0.16f else 0.42f),
                        Color.White.copy(alpha = if (dark) 0.06f else 0.22f),
                        Color.White.copy(alpha = if (dark) 0.11f else 0.30f),
                    )
                ),
                shape = shape,
            )
            .border(
                1.dp,
                Brush.verticalGradient(
                    0f to Color.White.copy(alpha = if (dark) 0.45f else 0.85f),
                    1f to Color.White.copy(alpha = if (dark) 0.16f else 0.36f),
                ),
                shape,
            )
    } else {
        this
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color.White.copy(alpha = 0.12f),
                        Color.White.copy(alpha = 0.02f),
                        Color.White.copy(alpha = 0.06f),
                    )
                )
            )
    }
