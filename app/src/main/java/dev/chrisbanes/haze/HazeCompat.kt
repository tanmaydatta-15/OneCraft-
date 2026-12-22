/*
 * OneCraft — Lightweight Haze Compatibility Shim (Pure Compose / zero extra dependency)
 * Provides the exact dev.chrisbanes.haze API used by ported OpenTune UI files.
 */
package dev.chrisbanes.haze

import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.foundation.background
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Stable
class HazeState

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

fun Modifier.hazeSource(@Suppress("UNUSED_PARAMETER") state: HazeState): Modifier = this

fun Modifier.hazeEffect(
    @Suppress("UNUSED_PARAMETER") state: HazeState,
    style: HazeStyle = HazeStyle(),
): Modifier {
    val film = style.tint?.color
        ?: style.tints.firstOrNull()?.color
        ?: if (style.backgroundColor != Color.Unspecified) {
            style.backgroundColor.copy(alpha = 0.72f)
        } else {
            Color.Transparent
        }
    return if (film.alpha > 0f) this.background(film) else this
}

fun Modifier.hazeEffect(
    @Suppress("UNUSED_PARAMETER") state: HazeState,
    block: HazeEffectScope.() -> Unit,
): Modifier {
    val scope = HazeEffectScope().apply(block)
    val tintColor = scope.tints.firstOrNull()?.color
        ?: scope.style.tint?.color
        ?: scope.style.tints.firstOrNull()?.color
    val bgColor = if (scope.backgroundColor != Color.Unspecified) scope.backgroundColor else scope.style.backgroundColor
    val baseColor = tintColor ?: if (bgColor != Color.Unspecified) bgColor else Color.Transparent
    val grad = scope.progressive as? HazeProgressive.VerticalGradient
    return if (grad != null && baseColor.alpha > 0f) {
        val topAlpha = (baseColor.alpha * grad.startIntensity).coerceIn(0f, 1f)
        val midAlpha = (baseColor.alpha * grad.easing.transform(0.5f) * (grad.startIntensity + grad.endIntensity) * 0.5f).coerceIn(0f, 1f)
        val botAlpha = (baseColor.alpha * grad.endIntensity).coerceIn(0f, 1f)
        this.drawWithContent {
            drawContent()
            drawRect(
                Brush.verticalGradient(
                    0f to baseColor.copy(alpha = topAlpha),
                    0.5f to baseColor.copy(alpha = midAlpha),
                    1f to baseColor.copy(alpha = botAlpha),
                )
            )
        }
    } else if (baseColor.alpha > 0f) {
        this.background(baseColor)
    } else {
        this
    }
}
