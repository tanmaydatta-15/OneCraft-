/*
 * OneCraft — OpenTune Liquid Glass & Backdrop Surface System
 * Copyright (C) 2025-2026 Tanmay Datta
 * Adapted from OpenTune (justshivv/Opentune, GPL-3.0).
 */
package com.tanmaydatta.onecraft.ui.components

import android.os.Build
import androidx.compose.animation.core.EaseOutCubic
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.geometry.isUnspecified
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberCombinedBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.colorControls
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.InnerShadow
import com.kyant.backdrop.shadow.Shadow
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
import dev.chrisbanes.haze.HazeInputScale
import dev.chrisbanes.haze.HazeProgressive
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState

val LocalHazeState = staticCompositionLocalOf<HazeState?> { null }

data class PageWash(val tint: Color, val base: Color, val glow: Color)

val LocalPageWash = staticCompositionLocalOf<PageWash?> { null }

val LocalBackdrop = staticCompositionLocalOf<Backdrop?> { null }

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

private val FROSTED_LIQUID_BLUR = 18.dp
private val FROST_BLUR = 20.dp
private const val FROST_FILM = 0.30f
private const val FROST_SATURATION = 2.0f

@Composable
fun Modifier.glass(
    shape: Shape,
    tint: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    touchResponse: Boolean = true,
    swell: Boolean = true,
): Modifier {
    val ui by AppSettings.ui.collectAsState()
    val liquidOn = liquidGlassOn()
    val haze = LocalHazeState.current
    val backdrop = LocalBackdrop.current
    val edge = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f)
    val dark = MaterialTheme.colorScheme.surface.luminance() <= 0.5f
    val frostFilm = if (tint.alpha < 1f) tint else tint.copy(alpha = FROST_FILM)
    val lite = GlassPerformance.lite
    val touch = remember { LiquidTouch() }
    val liquid = backdrop != null && liquidOn
    val live = liquid && !lite && !ui.reduceAnimation && touchResponse
    val press by animateFloatAsState(
        if (live && touch.down) 1f else 0f,
        spring(dampingRatio = 0.5f, stiffness = 320f),
        label = "liquidPress",
    )
    val body = if (live) this.liquidTouch(touch, swell) { press } else this
    if (backdrop != null && liquidOn) {
        DisposableEffect(Unit) {
            GlassPerformance.glassShowing++
            onDispose { GlassPerformance.glassShowing-- }
        }
    }
    if (backdrop != null && liquidOn && ui.glassStyle == GlassStyle.WEB) {
        val film = if (tint.alpha < 1f) tint else webFilm(dark)
        return body.webLens(backdrop, shape, film, dark, lite) { touchLight(touch, press, dark) }
    }
    if (backdrop != null && liquidOn) {
        val film = if (tint.alpha < 1f) tint else (if (dark) Color.White.copy(alpha = 0.05f) else Color.White.copy(alpha = 0.2f))
        return body.drawBackdrop(
            backdrop = backdrop,
            shape = { shape },
            effects = {
                vibrancy()
                blur(FROSTED_LIQUID_BLUR.toPx())
                val depth = lensDepth(30.dp.toPx(), size.minDimension)
                lens(depth, 62.dp.toPx() * depth / 30.dp.toPx(), depthEffect = true, chromaticAberration = !lite)
            },
            highlight = { Highlight.Default },
            shadow = { Shadow.Default },
            innerShadow = if (lite) null else ({ InnerShadow.Default }),
            onDrawSurface = {
                drawRect(film)
                drawRect(
                    Brush.verticalGradient(
                        0f to Color.White.copy(alpha = if (dark) 0.10f else 0.18f),
                        0.5f to Color.Transparent,
                    )
                )
                drawRect(
                    Brush.verticalGradient(
                        0.72f to Color.Transparent,
                        1f to Color.White.copy(alpha = if (dark) 0.07f else 0.12f),
                    )
                )
                touchLight(touch, press, dark)
            },
        ).border(
            1.1.dp,
            Brush.linearGradient(
                0f to Color.White.copy(alpha = if (dark) 0.6f else 0.85f),
                0.45f to Color.White.copy(alpha = if (dark) 0.14f else 0.3f),
                1f to Color.White.copy(alpha = if (dark) 0.44f else 0.65f),
            ),
            shape,
        )
    }
    if (backdrop != null && backdropBlurOn()) {
        return this.drawBackdrop(
            backdrop = backdrop,
            shape = { shape },
            effects = {
                colorControls(saturation = FROST_SATURATION)
                blur(FROST_BLUR.toPx())
            },
            shadow = { Shadow.Default },
            onDrawSurface = { drawRect(frostFilm) },
        ).border(0.75.dp, edge, shape)
    }
    val base = this.clip(shape)
    val filled = if (haze == null || ui.reduceBlur) {
        val face = if (tint.alpha < 1f) lerp(MaterialTheme.colorScheme.surfaceContainerHigh, tint.copy(alpha = 1f), tint.alpha) else tint
        base.background(face)
    } else {
        base.hazeEffect(
            state = haze,
            style = HazeStyle(
                backgroundColor = MaterialTheme.colorScheme.background,
                tint = HazeTint(frostFilm),
                blurRadius = FROST_BLUR,
                noiseFactor = 0f,
            ),
        )
    }
    if (ui.materialLook && (haze == null || ui.reduceBlur)) return filled
    return filled.border(0.75.dp, edge, shape)
}

@Composable
fun GlassPage(modifier: Modifier = Modifier, overlay: @Composable BoxScope.() -> Unit, content: @Composable BoxScope.() -> Unit) {
    val ui by AppSettings.ui.collectAsState()
    val haze = rememberHazeState()
    val backdrop = rememberLayerBackdrop()
    val sampled = backdropBlurOn()
    val bleed = LocalPageBleed.current
    Box(modifier) {
        Box(
            Modifier.fillMaxSize()
                .pageBleed(bleed)
                .then(if (sampled) Modifier.layerBackdrop(backdrop) else Modifier)
                .background(MaterialTheme.colorScheme.background)
                .hazeSource(haze),
        ) {
            Box(Modifier.fillMaxSize().pageBleedPadding(bleed), content = content)
        }
        CompositionLocalProvider(
            LocalHazeState provides haze.takeIf { !ui.reduceBlur },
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

private fun Modifier.liquidTouch(touch: LiquidTouch, swell: Boolean, press: () -> Float): Modifier {
    val tracked = this.pointerInput(touch) {
        awaitEachGesture {
            val first = awaitPointerEvent(PointerEventPass.Initial).changes.firstOrNull { it.pressed } ?: return@awaitEachGesture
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
        if (at.isSpecified) transformOrigin = TransformOrigin(1f - (at.x / size.width).coerceIn(0f, 1f), 1f - (at.y / size.height).coerceIn(0f, 1f))
    }
}

private const val LIQUID_SWELL = 0.05f

private fun DrawScope.touchLight(touch: LiquidTouch, press: Float, dark: Boolean) {
    val at = touch.at
    val strength = press.coerceIn(0f, 1f)
    if (strength < 0.01f || at.isUnspecified) return
    drawRect(
        Brush.radialGradient(
            0f to Color.White.copy(alpha = (if (dark) 0.30f else 0.42f) * strength),
            1f to Color.Transparent,
            center = at,
            radius = maxOf(size.width, size.height) * 0.62f,
        ),
    )
}

private fun lensDepth(wanted: Float, shortSide: Float): Float = minOf(wanted, shortSide * 0.42f).coerceAtLeast(0f)

@Composable
fun Modifier.webLiquidGlass(shape: Shape, film: Color): Modifier {
    val ui by AppSettings.ui.collectAsState()
    val backdrop = LocalBackdrop.current
    if (backdrop == null || !liquidGlassSupported || ui.reduceBlur) return this.glass(shape, tint = film, swell = false)
    val dark = MaterialTheme.colorScheme.surface.luminance() <= 0.5f
    val lite = GlassPerformance.lite
    DisposableEffect(Unit) {
        GlassPerformance.glassShowing++
        onDispose { GlassPerformance.glassShowing-- }
    }
    return this.webLens(backdrop, shape, film, dark, lite)
}

internal fun webFilm(dark: Boolean): Color = if (dark) Color.White.copy(alpha = 0.06f) else Color.White.copy(alpha = 0.3f)

private fun Modifier.webLens(
    backdrop: Backdrop,
    shape: Shape,
    film: Color,
    dark: Boolean,
    lite: Boolean,
    overlay: DrawScope.() -> Unit = {},
): Modifier =
    this.drawBackdrop(
        backdrop = backdrop,
        shape = { shape },
        effects = {
            colorControls(brightness = 0.04f, saturation = 1.8f)
            blur(5.dp.toPx())
            val depth = lensDepth(22.dp.toPx(), size.minDimension)
            lens(depth, depth * 2f, depthEffect = true, chromaticAberration = !lite)
        },
        highlight = { Highlight.Default },
        shadow = { Shadow.Default },
        onDrawSurface = {
            drawRect(film)
            drawRect(Brush.verticalGradient(0f to Color.White.copy(alpha = if (dark) 0.10f else 0.16f), 0.45f to Color.Transparent))
            overlay()
        },
    ).border(
        1.dp,
        Brush.linearGradient(
            0f to Color.White.copy(alpha = if (dark) 0.6f else 0.95f),
            0.5f to Color.White.copy(alpha = if (dark) 0.08f else 0.2f),
            1f to Color.White.copy(alpha = if (dark) 0.3f else 0.6f),
        ),
        shape,
    )

@Composable
fun TopEdgeFrost(modifier: Modifier = Modifier) {
    val ui by AppSettings.ui.collectAsState()
    if (!ui.frostedTopEdge) return
    val haze = LocalHazeState.current
    val page = MaterialTheme.colorScheme.background
    val edge = LocalPageWash.current?.tint ?: page
    val height = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 28.dp
    Box(
        modifier
            .fillMaxWidth()
            .height(height)
            .then(
                if (haze == null || ui.reduceBlur) Modifier else Modifier.hazeEffect(haze) {
                    backgroundColor = edge
                    tints = emptyList()
                    blurRadius = 20.dp
                    noiseFactor = 0f
                    inputScale = HazeInputScale.Fixed(0.5f)
                    progressive = HazeProgressive.verticalGradient(easing = EaseOutCubic, startIntensity = 1f, endIntensity = 0f)
                },
            )
            .background(Brush.verticalGradient(0f to edge.copy(alpha = 0.6f), 0.55f to edge.copy(alpha = 0.25f), 1f to edge.copy(alpha = 0f))),
    )
}

@Composable
fun GlassIconButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 56.dp,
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
            if (content != null) content() else Icon(icon, contentDescription, Modifier.size(size * 0.46f))
        }
    }
}

@Composable
fun GlassBackButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    GlassIconButton(ImageVector.vectorResource(AppIcons.ArrowBack), "Back", onClick, modifier)
}

@Composable
fun GlassPill(modifier: Modifier = Modifier, content: @Composable RowScope.() -> Unit) {
    Row(
        modifier.height(48.dp).glass(CircleShape).padding(horizontal = 2.dp),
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
            Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (onBack != null) GlassBackButton(onBack) else Box(Modifier.size(56.dp))
            Box(Modifier.weight(1f))
            actions?.invoke()
        }
        Text(
            title,
            style = if (posterLayout()) MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Black, letterSpacing = (-0.5).sp)
            else MaterialTheme.typography.displaySmall,
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 8.dp),
        )
    }
}

class LensSource internal constructor(internal val layer: LayerBackdrop, internal val bent: Backdrop)

@Composable
fun rememberLensSource(): LensSource? {
    val page = LocalBackdrop.current
    val layer = rememberLayerBackdrop()
    if (page == null || !liquidGlassOn() || GlassPerformance.lite) return null
    val bent = rememberCombinedBackdrop(page, layer)
    return remember(layer, bent) { LensSource(layer, bent) }
}

fun Modifier.lensSource(source: LensSource?): Modifier = if (source == null) this else this.layerBackdrop(source.layer)

fun Modifier.raisedLens(source: LensSource?, shape: Shape, dark: Boolean): Modifier =
    if (source != null) this.drawBackdrop(
        backdrop = source.bent,
        shape = { shape },
        effects = {
            val d = size.minDimension
            lens(d * 0.24f, d * 0.55f, depthEffect = true, chromaticAberration = true)
        },
        highlight = { Highlight.Default },
        onDrawSurface = {
            drawRect(Color.White.copy(alpha = if (dark) 0.03f else 0.10f))
            drawRect(Brush.verticalGradient(0f to Color.White.copy(alpha = if (dark) 0.10f else 0.18f), 0.45f to Color.Transparent))
        },
    ) else this.clip(shape).background(
        Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.12f), Color.White.copy(alpha = 0.02f), Color.White.copy(alpha = 0.06f)))
    )
