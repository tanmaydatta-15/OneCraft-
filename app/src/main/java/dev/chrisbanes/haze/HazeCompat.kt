/*
 * OneCraft — Live Backdrop & RenderEffect Blur Shim (API 31+ hardware blur + pure Compose fallback)
 * Provides the exact dev.chrisbanes.haze API used by ported OpenTune Liquid Glass UI files.
 */
package dev.chrisbanes.haze

import android.graphics.RenderEffect as AndroidRenderEffect
import android.graphics.Shader
import android.os.Build
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.foundation.background
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.tanmaydatta.onecraft.data.settings.AppSettings

@Stable
class HazeState {
    internal var layer: GraphicsLayer? = null
    internal var rootPosition: Offset = Offset.Zero
    internal var hasRecorded: Boolean = false
    internal var isRecording: Boolean = false
}

@Composable
fun rememberHazeState(): HazeState = remember { HazeState() }

data class HazeTint(
    val color: Color,
)

data class HazeStyle(
    val backgroundColor: Color = Color.Unspecified,
    val tint: HazeTint? = null,
    val tints: List<HazeTint> = emptyList(),
    val blurRadius: Dp = 20.dp,
    val noiseFactor: Float = 0f,
)

sealed interface HazeInputScale {
    data object None : HazeInputScale
    data class Fixed(val scale: Float) : HazeInputScale
}

sealed interface HazeProgressive {
    data class VerticalGradient(
        val easing: Easing = LinearEasing,
        val startIntensity: Float = 1f,
        val endIntensity: Float = 0f,
        val preferPerformance: Boolean = false,
    ) : HazeProgressive

    companion object {
        fun verticalGradient(
            easing: Easing = LinearEasing,
            startIntensity: Float = 1f,
            endIntensity: Float = 0f,
            preferPerformance: Boolean = false,
        ): HazeProgressive = VerticalGradient(easing, startIntensity, endIntensity, preferPerformance)
    }
}

class HazeEffectScope internal constructor() {
    var style: HazeStyle = HazeStyle()
    var backgroundColor: Color = Color.Unspecified
    var tints: List<HazeTint> = emptyList()
    var blurRadius: Dp = 20.dp
    var noiseFactor: Float = 0f
    var inputScale: HazeInputScale = HazeInputScale.None
    var progressive: HazeProgressive? = null
    var blurEnabled: Boolean = true
}

fun Modifier.hazeSource(state: HazeState): Modifier = composed {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return@composed this
    val ui by AppSettings.ui.collectAsState()
    if (ui.reduceBlur) {
        state.hasRecorded = false
        state.isRecording = false
        return@composed this
    }
    val layer = rememberGraphicsLayer()
    state.layer = layer
    DisposableEffect(state, layer) {
        onDispose {
            if (state.layer === layer) {
                state.layer = null
                state.hasRecorded = false
                state.isRecording = false
            }
        }
    }
    this
        .onGloballyPositioned { coords: LayoutCoordinates ->
            if (coords.isAttached) {
                runCatching { state.rootPosition = coords.positionInRoot() }
            }
        }
        .drawWithContent {
            if (size.width < 1f || size.height < 1f || state.isRecording) {
                drawContent()
                return@drawWithContent
            }
            state.isRecording = true
            val recorded = try {
                layer.record {
                    this@drawWithContent.drawContent()
                }
                true
            } catch (_: Throwable) {
                false
            } finally {
                state.isRecording = false
            }
            if (recorded) {
                state.hasRecorded = true
                try {
                    drawLayer(layer)
                } catch (_: Throwable) {
                    state.hasRecorded = false
                    drawContent()
                }
            } else {
                state.hasRecorded = false
                drawContent()
            }
        }
}

fun Modifier.hazeEffect(
    state: HazeState,
    style: HazeStyle = HazeStyle(),
): Modifier = hazeEffect(state) {
    this.style = style
    this.backgroundColor = style.backgroundColor
    this.tints = style.tints
    this.blurRadius = style.blurRadius
    this.noiseFactor = style.noiseFactor
}

fun Modifier.hazeEffect(
    state: HazeState,
    block: HazeEffectScope.() -> Unit,
): Modifier = composed {
    val ui by AppSettings.ui.collectAsState()
    val scope = HazeEffectScope().apply(block)
    val tintColor = scope.tints.firstOrNull()?.color
        ?: scope.style.tint?.color
        ?: scope.style.tints.firstOrNull()?.color
    val bgColor = if (scope.backgroundColor != Color.Unspecified) scope.backgroundColor else scope.style.backgroundColor
    val baseColor = tintColor ?: if (bgColor != Color.Unspecified) bgColor else Color.Transparent
    val grad = scope.progressive as? HazeProgressive.VerticalGradient
    val canBlur = !ui.reduceBlur && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && scope.blurEnabled && scope.blurRadius.value > 0f
    val blurLayer = if (canBlur) rememberGraphicsLayer() else null
    val isBlurRecording = remember { booleanArrayOf(false) }
    val myPos = remember { arrayOf(Offset.Zero) }

    this
        .onGloballyPositioned { coords: LayoutCoordinates ->
            if (coords.isAttached) {
                runCatching { myPos[0] = coords.positionInRoot() }
            }
        }
        .drawWithContent {
            val sourceLayer = state.layer
            if (
                canBlur &&
                blurLayer != null &&
                sourceLayer != null &&
                size.width >= 1f &&
                size.height >= 1f &&
                state.hasRecorded &&
                !state.isRecording &&
                !isBlurRecording[0]
            ) {
                isBlurRecording[0] = true
                try {
                    val radiusPx = scope.blurRadius.toPx().coerceIn(2f, 96f)
                    blurLayer.renderEffect = AndroidRenderEffect
                        .createBlurEffect(radiusPx, radiusPx, Shader.TileMode.CLAMP)
                        .asComposeRenderEffect()
                    val dx = state.rootPosition.x - myPos[0].x
                    val dy = state.rootPosition.y - myPos[0].y
                    clipRect {
                        blurLayer.record {
                            translate(left = dx, top = dy) {
                                drawLayer(sourceLayer)
                            }
                        }
                        drawLayer(blurLayer)
                    }
                } catch (_: Throwable) {
                } finally {
                    isBlurRecording[0] = false
                }
            }
            if (grad != null && baseColor.alpha > 0f) {
                val topAlpha = (baseColor.alpha * grad.startIntensity).coerceIn(0f, 1f)
                val midAlpha = (baseColor.alpha * grad.easing.transform(0.5f) * (grad.startIntensity + grad.endIntensity) * 0.5f).coerceIn(0f, 1f)
                val botAlpha = (baseColor.alpha * grad.endIntensity).coerceIn(0f, 1f)
                drawRect(
                    Brush.verticalGradient(
                        0f to baseColor.copy(alpha = topAlpha),
                        0.5f to baseColor.copy(alpha = midAlpha),
                        1f to baseColor.copy(alpha = botAlpha),
                    )
                )
            } else if (baseColor.alpha > 0f) {
                drawRect(baseColor)
            }
            drawContent()
        }
}
