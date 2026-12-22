package com.tanmaydatta.onecraft.ui.wrapped

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Immutable
data class StoryMode(
    val still: Boolean = false,
    val held: () -> Boolean = { false },
    val feel: (com.tanmaydatta.onecraft.ui.components.Haptics.Cue) -> Unit = {},
) {
    companion object {
        val INTERACTIVE = StoryMode()
        val EXPORT = StoryMode(still = true)
    }
}

val LocalStoryMode = compositionLocalOf { StoryMode() }

@Immutable
data class Palette(
    val top: Color = Color(0xFF1A162B),
    val bottom: Color = Color(0xFF0A0A12),
    val bg: Color = Color(0xFF101018),
    val accent: Color = Color(0xFF7C5CFF),
    val glow: Color = Color(0xFF7C5CFF),
    val ink: Color = Color.White,
    val muted: Color = Color(0xFFB4B4C4),
)

class StoryCues(val totalMs: Long = 5_000L) {
    fun at(@Suppress("UNUSED_PARAMETER") ms: Long, @Suppress("UNUSED_PARAMETER") cue: com.tanmaydatta.onecraft.ui.components.Haptics.Cue) = Unit
    fun at(@Suppress("UNUSED_PARAMETER") ms: Int, @Suppress("UNUSED_PARAMETER") cue: com.tanmaydatta.onecraft.ui.components.Haptics.Cue) = Unit
    fun each(@Suppress("UNUSED_PARAMETER") startMs: Long, @Suppress("UNUSED_PARAMETER") stepMs: Long, @Suppress("UNUSED_PARAMETER") count: Int) = Unit
    fun each(@Suppress("UNUSED_PARAMETER") startMs: Int, @Suppress("UNUSED_PARAMETER") stepMs: Int, @Suppress("UNUSED_PARAMETER") count: Int) = Unit
    fun count(@Suppress("UNUSED_PARAMETER") startMs: Int, @Suppress("UNUSED_PARAMETER") durationMs: Int, @Suppress("UNUSED_PARAMETER") notches: Int = 12) = Unit
}

val Soft: Color = Color.White.copy(alpha = 0.72f)

val Ease = androidx.compose.animation.core.Easing { t ->
    val u = 1f - t.coerceIn(0f, 1f)
    1f - u * u * u
}

val Overshoot = androidx.compose.animation.core.Easing { t ->
    t.coerceIn(0f, 1f)
}

object Wrapped {
    fun available(): Boolean = false
}

object ArtistFaces {
    fun faceFor(@Suppress("UNUSED_PARAMETER") name: String): String? = null
    suspend fun fetch(@Suppress("UNUSED_PARAMETER") names: List<String>): Map<String, String> = emptyMap()
}

fun paletteFor(
    @Suppress("UNUSED_PARAMETER") index: Int,
    @Suppress("UNUSED_PARAMETER") accent: Color? = null,
    @Suppress("UNUSED_PARAMETER") dark: Boolean = true,
): Palette = Palette()

fun paletteFor(
    @Suppress("UNUSED_PARAMETER") seed: Color?,
    @Suppress("UNUSED_PARAMETER") hue: Double = 0.0,
): Palette = Palette()

fun inkFor(
    bg: Color,
    @Suppress("UNUSED_PARAMETER") alpha: Float = 1f,
): Color = if (bg.red * 0.299f + bg.green * 0.587f + bg.blue * 0.114f > 0.55f) Color.Black else Color.White

fun inkFor(
    @Suppress("UNUSED_PARAMETER") look: Palette,
    dark: Boolean = true,
): Color = if (dark) Color.White else Color.Black

fun rise(t: Float, from: Dp = 24.dp): Dp = from * (1f - t.coerceIn(0f, 1f))
fun Modifier.rise(@Suppress("UNUSED_PARAMETER") progress: Float, @Suppress("UNUSED_PARAMETER") by: Dp = 18.dp): Modifier = this
fun Modifier.wash(
    @Suppress("UNUSED_PARAMETER") top: Color = Color.Transparent,
    @Suppress("UNUSED_PARAMETER") glow: Color = Color.Transparent,
    @Suppress("UNUSED_PARAMETER") bottom: Color = Color.Transparent,
): Modifier = this
fun Modifier.wash(@Suppress("UNUSED_PARAMETER") look: Palette): Modifier = this
fun step(
    t: Float,
    start: Float,
    end: Float,
    @Suppress("UNUSED_PARAMETER") easing: Any? = null,
): Float = ((t - start) / (end - start).coerceAtLeast(0.001f)).coerceIn(0f, 1f)
fun step(
    t: Float,
    start: Int,
    duration: Int,
    @Suppress("UNUSED_PARAMETER") easing: Any? = null,
): Float = ((t - start) / duration.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
fun step(
    t: Long,
    start: Int,
    duration: Int,
    @Suppress("UNUSED_PARAMETER") easing: Any? = null,
): Float = ((t - start).toFloat() / duration.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
fun fitted(value: Float, min: Float = 0f, max: Float = 1f): Float = value.coerceIn(min, max)
fun fitted(
    @Suppress("UNUSED_PARAMETER") text: String,
    @Suppress("UNUSED_PARAMETER") weight: FontWeight,
    @Suppress("UNUSED_PARAMETER") maxWidth: Dp,
    @Suppress("UNUSED_PARAMETER") maxHeight: Dp,
    cap: TextUnit = 160.sp,
    floor: Float = 40f,
): TextUnit = cap.value.coerceAtLeast(floor).sp
fun burst(t: Float): Float = t.coerceIn(0f, 1f)
fun androidx.compose.ui.graphics.drawscope.DrawScope.burst(
    @Suppress("UNUSED_PARAMETER") center: androidx.compose.ui.geometry.Offset,
    @Suppress("UNUSED_PARAMETER") radius: Float,
    @Suppress("UNUSED_PARAMETER") progress: Float,
    @Suppress("UNUSED_PARAMETER") colors: List<Color>,
    @Suppress("UNUSED_PARAMETER") seed: Int = 0,
) = Unit
fun storyScale(t: Float): Float = 0.96f + 0.04f * t.coerceIn(0f, 1f)
fun storyScale(
    @Suppress("UNUSED_PARAMETER") column: Dp,
    @Suppress("UNUSED_PARAMETER") height: Dp,
    @Suppress("UNUSED_PARAMETER") wide: Boolean,
): Float = (minOf(column.value / 400f, height.value / 780f)).coerceIn(0.65f, 1.3f)
fun wash(color: Color): Color = color.copy(alpha = 0.28f)
fun timeline(progress: Float, count: Int): List<Float> = List(count) { progress.coerceIn(0f, 1f) }
@Composable
fun timeline(
    durationMs: Int,
    still: Boolean,
    @Suppress("UNUSED_PARAMETER") cues: StoryCues.() -> Unit = {},
): Float = if (still) durationMs.toFloat() else durationMs.toFloat()
fun barTimes(count: Int, eachMs: Long = 5_000L): List<Long> = List(count) { eachMs }
fun barTimes(count: Int, startMs: Int, durationMs: Int): List<Long> =
    List(count) { i -> startMs.toLong() + (durationMs.toLong() * i) / count.coerceAtLeast(1) }

fun type(
    size: TextUnit = 16.sp,
    weight: FontWeight = FontWeight.Normal,
    color: Color = Color.Unspecified,
): TextStyle = TextStyle(fontSize = size, fontWeight = weight, color = color)

@Composable
fun ArtTile(
    url: String? = null,
    contentDescription: String? = null,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(8.dp),
) = Box(modifier)

@Composable
fun CoverWall(
    urls: List<String?> = emptyList(),
    still: Boolean = false,
    modifier: Modifier = Modifier,
    tile: Dp = 80.dp,
    rows: Int = 4,
    fade: Boolean = false,
) = Box(modifier)

@Composable
fun Figures(
    items: List<Pair<Long, String>> = emptyList(),
    k: Float = 1f,
    progress: Float = 1f,
    modifier: Modifier = Modifier,
    accent: Color = Color.Unspecified,
) = Box(modifier)

@Composable
fun NameRow(
    name: String = "",
    subtitle: String = "",
    modifier: Modifier = Modifier,
    size: TextUnit = 14.sp,
) = Row(modifier) {}

@Composable
fun StoryBar(
    progress: Float = 0f,
    modifier: Modifier = Modifier,
) = Box(modifier)

@Composable
fun StoryBar(
    count: Int,
    current: Int,
    progress: Float,
    modifier: Modifier = Modifier,
    color: Color = Color.White,
) = Box(modifier)

@Composable
fun StoryBar(
    count: Int,
    current: Int,
    progress: () -> Float,
    modifier: Modifier = Modifier,
    color: Color = Color.White,
) = Box(modifier)

@Composable
fun StoryBars(
    title: String = "",
    values: List<Long> = emptyList(),
    labels: List<String> = emptyList(),
    look: Palette = Palette(),
    k: Float = 1f,
    chart: Dp = 100.dp,
    progress: Float = 1f,
    modifier: Modifier = Modifier,
    labelEvery: Int = 1,
    caption: String? = null,
) = Box(modifier)

@Composable fun StoryClose(onClick: () -> Unit = {}, modifier: Modifier = Modifier) = Box(modifier)
@Composable fun StoryShareButton(onClick: () -> Unit = {}, modifier: Modifier = Modifier) = Box(modifier)
@Composable
fun StorySharePicture(
    @Suppress("UNUSED_PARAMETER") look: Palette = Palette(),
    @Suppress("UNUSED_PARAMETER") label: String = "",
    @Suppress("UNUSED_PARAMETER") layer: androidx.compose.ui.graphics.layer.GraphicsLayer,
    content: @Composable () -> Unit = {},
) = Box { content() }
@Composable
fun StorySharePicture(
    @Suppress("UNUSED_PARAMETER") look: Palette = Palette(),
    @Suppress("UNUSED_PARAMETER") label: String = "",
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit = {},
) = Box(modifier) { content() }
@Composable
fun WrappedBanner(
    onOpen: () -> Unit = {},
    modifier: Modifier = Modifier,
) = Box(modifier)
@Composable
fun WrappedBanner(
    @Suppress("UNUSED_PARAMETER") title: String,
    @Suppress("UNUSED_PARAMETER") subtitle: String,
    @Suppress("UNUSED_PARAMETER") onOpen: () -> Unit,
    modifier: Modifier = Modifier,
    @Suppress("UNUSED_PARAMETER") covers: List<String> = emptyList(),
) = Box(modifier)
