/*
 * OneCraft — Legacy Theme Compatibility Layer
 * Preserves OneCraft's existing OneCraftTheme, haptics, glass modifiers, and CompositionLocals
 * while ui/theme/Theme.kt holds the verbatim OpenTune Theme.kt.
 */
package com.tanmaydatta.onecraft.ui.theme

import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.tanmaydatta.onecraft.data.local.GlassModePref
import com.tanmaydatta.onecraft.data.local.SpringMotionPref
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

val LocalReduceDynamicBlur = compositionLocalOf { false }
val LocalReduceAnimation = compositionLocalOf { false }
val LocalDisableBlendEffects = compositionLocalOf { false }
val LocalLiquidGlass = compositionLocalOf { true }
val LocalShowTotalDuration = compositionLocalOf { false }

@Immutable
data class OpenTuneGlassConfig(
    val mode: GlassModePref = GlassModePref.FROSTED,
    val springPreset: SpringMotionPref = SpringMotionPref.BALANCED,
    val adaptiveLuminance: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val reduceDynamicBlur: Boolean = false,
    val reduceAnimation: Boolean = false
) {
    val isGlassEnabled: Boolean
        get() = mode != GlassModePref.AMOLED_OFF
}

val LocalOpenTuneGlassConfig = compositionLocalOf { OpenTuneGlassConfig() }

enum class GlassFeel {
    Tick,
    Tap,
    Rise,
    Fall,
    Confirm,
    Thud
}

@Immutable
class OpenTuneHaptics(
    private val view: View,
    private val enabled: Boolean,
    private val scope: CoroutineScope
) {
    fun play(feel: GlassFeel) {
        if (!enabled) return
        val constant = when (feel) {
            GlassFeel.Tick -> HapticFeedbackConstants.CLOCK_TICK
            GlassFeel.Tap -> HapticFeedbackConstants.KEYBOARD_TAP
            GlassFeel.Rise -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) HapticFeedbackConstants.GESTURE_START else HapticFeedbackConstants.CONTEXT_CLICK
            GlassFeel.Fall -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) HapticFeedbackConstants.GESTURE_END else HapticFeedbackConstants.CLOCK_TICK
            GlassFeel.Confirm -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) HapticFeedbackConstants.CONFIRM else HapticFeedbackConstants.LONG_PRESS
            GlassFeel.Thud -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) HapticFeedbackConstants.REJECT else HapticFeedbackConstants.LONG_PRESS
        }
        runCatching { view.performHapticFeedback(constant) }
    }

    fun cascade(count: Int, feel: GlassFeel = GlassFeel.Tick, stepDelayMs: Long = 28L) {
        if (!enabled || count <= 0) return
        scope.launch {
            repeat(count.coerceAtMost(6)) {
                play(feel)
                delay(stepDelayMs)
            }
        }
    }
}

val LocalOneCraftHaptics = compositionLocalOf<OpenTuneHaptics> {
    error("LocalOneCraftHaptics must be provided inside OneCraftTheme")
}

object OpenTuneMotion {
    @Composable
    fun floatSpring(stiffnessMultiplier: Float = 1f): SpringSpec<Float> {
        val cfg = LocalOpenTuneGlassConfig.current
        if (cfg.reduceAnimation) {
            return spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessHigh)
        }
        return spring(
            dampingRatio = cfg.springPreset.dampingRatio,
            stiffness = cfg.springPreset.stiffness * stiffnessMultiplier
        )
    }

    @Composable
    fun offsetSpring(stiffnessMultiplier: Float = 1f): SpringSpec<IntOffset> {
        val cfg = LocalOpenTuneGlassConfig.current
        if (cfg.reduceAnimation) {
            return spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessHigh)
        }
        return spring(
            dampingRatio = cfg.springPreset.dampingRatio,
            stiffness = cfg.springPreset.stiffness * stiffnessMultiplier
        )
    }

    fun rawFloatSpring(
        preset: SpringMotionPref,
        stiffnessMultiplier: Float = 1f
    ): SpringSpec<Float> = spring(
        dampingRatio = preset.dampingRatio,
        stiffness = preset.stiffness * stiffnessMultiplier
    )
}

private val OpenTuneLegacyShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

private val OpenTuneDarkScheme = darkColorScheme(
    primary = OpenTuneDarkPrimary,
    onPrimary = OpenTuneDarkOnPrimary,
    primaryContainer = OpenTuneDarkPrimaryContainer,
    onPrimaryContainer = OpenTuneDarkOnPrimaryContainer,
    secondary = OpenTuneDarkSecondary,
    onSecondary = OpenTuneDarkOnSecondary,
    secondaryContainer = OpenTuneDarkSecondaryContainer,
    onSecondaryContainer = OpenTuneDarkOnSecondaryContainer,
    tertiary = OpenTuneDarkTertiary,
    onTertiary = OpenTuneDarkOnTertiary,
    tertiaryContainer = OpenTuneDarkTertiaryContainer,
    onTertiaryContainer = OpenTuneDarkOnTertiaryContainer,
    error = OpenTuneDarkError,
    onError = OpenTuneDarkOnError,
    errorContainer = OpenTuneDarkErrorContainer,
    onErrorContainer = OpenTuneDarkOnErrorContainer,
    background = OpenTuneDarkBackground,
    onBackground = OpenTuneDarkOnBackground,
    surface = OpenTuneDarkSurface,
    onSurface = OpenTuneDarkOnSurface,
    surfaceVariant = OpenTuneDarkSurfaceVariant,
    onSurfaceVariant = OpenTuneDarkOnSurfaceVariant,
    surfaceDim = OpenTuneDarkSurfaceDim,
    surfaceBright = OpenTuneDarkSurfaceBright,
    surfaceContainerLowest = OpenTuneDarkSurfaceContainerLowest,
    surfaceContainerLow = OpenTuneDarkSurfaceContainerLow,
    surfaceContainer = OpenTuneDarkSurfaceContainer,
    surfaceContainerHigh = OpenTuneDarkSurfaceContainerHigh,
    surfaceContainerHighest = OpenTuneDarkSurfaceContainerHighest,
    outline = OpenTuneDarkOutline,
    outlineVariant = OpenTuneDarkOutlineVariant,
    inverseSurface = OpenTuneDarkInverseSurface,
    inverseOnSurface = OpenTuneDarkInverseOnSurface,
    inversePrimary = OpenTuneDarkInversePrimary
)

private val OpenTuneLightScheme = lightColorScheme(
    primary = OpenTuneLightPrimary,
    onPrimary = OpenTuneLightOnPrimary,
    primaryContainer = OpenTuneLightPrimaryContainer,
    onPrimaryContainer = OpenTuneLightOnPrimaryContainer,
    secondary = OpenTuneLightSecondary,
    onSecondary = OpenTuneLightOnSecondary,
    secondaryContainer = OpenTuneLightSecondaryContainer,
    onSecondaryContainer = OpenTuneLightOnSecondaryContainer,
    tertiary = OpenTuneLightTertiary,
    onTertiary = OpenTuneLightOnTertiary,
    tertiaryContainer = OpenTuneLightTertiaryContainer,
    onTertiaryContainer = OpenTuneLightOnTertiaryContainer,
    error = OpenTuneLightError,
    onError = OpenTuneLightOnError,
    errorContainer = OpenTuneLightErrorContainer,
    onErrorContainer = OpenTuneLightOnErrorContainer,
    background = OpenTuneLightBackground,
    onBackground = OpenTuneLightOnBackground,
    surface = OpenTuneLightSurface,
    onSurface = OpenTuneLightOnSurface,
    surfaceVariant = OpenTuneLightSurfaceVariant,
    onSurfaceVariant = OpenTuneLightOnSurfaceVariant,
    surfaceDim = OpenTuneLightSurfaceDim,
    surfaceBright = OpenTuneLightSurfaceBright,
    surfaceContainerLowest = OpenTuneLightSurfaceContainerLowest,
    surfaceContainerLow = OpenTuneLightSurfaceContainerLow,
    surfaceContainer = OpenTuneLightSurfaceContainer,
    surfaceContainerHigh = OpenTuneLightSurfaceContainerHigh,
    surfaceContainerHighest = OpenTuneLightSurfaceContainerHighest,
    outline = OpenTuneLightOutline,
    outlineVariant = OpenTuneLightOutlineVariant,
    inverseSurface = OpenTuneLightInverseSurface,
    inverseOnSurface = OpenTuneLightInverseOnSurface,
    inversePrimary = OpenTuneLightInversePrimary
)

fun ColorScheme.isLightScheme(): Boolean = background.luminance() > 0.5f

fun ColorScheme.glassSurfaceColor(alpha: Float = 0.88f, reduceBlur: Boolean = false): Color {
    val isLight = isLightScheme()
    val effectiveAlpha = if (reduceBlur) 0.98f else alpha
    return if (isLight) {
        Color.White.copy(alpha = (effectiveAlpha + 0.06f).coerceAtMost(0.99f))
    } else {
        surfaceContainer.copy(alpha = effectiveAlpha)
    }
}

fun ColorScheme.glassBorderColor(): Color =
    if (isLightScheme()) OneCraftGlassBorderLight else OneCraftGlassBorderDark

fun ColorScheme.oneCraftDividerColor(): Color =
    if (isLightScheme()) OneCraftDividerLight else OneCraftDividerDark

fun ColorScheme.oneCraftBackPillColor(): Color =
    if (isLightScheme()) OneCraftBackPillLight else OneCraftBackPillDark

fun ColorScheme.oneCraftNavActiveColor(): Color =
    if (isLightScheme()) OneCraftNavActiveLight else OneCraftNavActiveDark

fun ColorScheme.oneCraftSwitchOnColor(): Color = primary

fun ColorScheme.oneCraftSwitchOffColor(): Color =
    if (isLightScheme()) OneCraftSwitchOffLight else OneCraftSwitchOffDark

fun Modifier.oneCraftGlassSurface(
    shape: Shape = RoundedCornerShape(22.dp),
    elevated: Boolean = true,
    backdropTint: Color? = null,
    shadowElevation: Dp = 8.dp
): Modifier = composed {
    val cfg = LocalOpenTuneGlassConfig.current
    val cs = MaterialTheme.colorScheme
    val isLight = cs.isLightScheme()
    val isSolid = !cfg.isGlassEnabled || cfg.reduceDynamicBlur
    val fillBrush = if (isSolid) {
        val solidColor = when {
            isLight -> cs.surfaceContainerLowest
            cfg.mode == GlassModePref.AMOLED_OFF && cs.background == Color.Black -> Color(0xFF141418)
            else -> cs.surfaceContainer
        }
        Brush.verticalGradient(listOf(solidColor, solidColor))
    } else {
        val baseAlpha = when (cfg.mode) {
            GlassModePref.CLEAR -> if (elevated) 0.56f else 0.42f
            GlassModePref.CRYSTAL -> if (elevated) 0.72f else 0.58f
            GlassModePref.FROSTED -> if (elevated) 0.88f else 0.78f
            GlassModePref.AMOLED_OFF -> 1f
        }
        val base = if (isLight) Color.White else cs.surfaceContainerLow
        val tintTop = backdropTint?.copy(alpha = (backdropTint.alpha * 0.6f).coerceAtMost(0.24f))
        val top = if (tintTop != null) {
            Color(
                red = (base.red * 0.85f + tintTop.red * 0.15f).coerceIn(0f, 1f),
                green = (base.green * 0.85f + tintTop.green * 0.15f).coerceIn(0f, 1f),
                blue = (base.blue * 0.85f + tintTop.blue * 0.15f).coerceIn(0f, 1f),
                alpha = (baseAlpha + 0.05f).coerceAtMost(0.98f)
            )
        } else {
            base.copy(alpha = (baseAlpha + 0.04f).coerceAtMost(0.98f))
        }
        val bottom = base.copy(alpha = baseAlpha)
        Brush.verticalGradient(listOf(top, bottom))
    }
    val borderColor = when {
        isSolid -> cs.outlineVariant.copy(alpha = 0.65f)
        isLight -> Color.Black.copy(alpha = 0.08f)
        else -> Color.White.copy(alpha = if (elevated) 0.14f else 0.10f)
    }
    val shadowMod = if (elevated && shadowElevation > 0.dp && !isSolid) {
        Modifier.shadow(
            elevation = shadowElevation,
            shape = shape,
            ambientColor = Color.Black.copy(alpha = 0.28f),
            spotColor = Color.Black.copy(alpha = 0.32f)
        )
    } else Modifier
    this
        .then(shadowMod)
        .clip(shape)
        .background(brush = fillBrush, shape = shape)
        .border(width = 0.8.dp, color = borderColor, shape = shape)
}

fun Modifier.glassPressScale(
    pressedScale: Float = 0.94f,
    interactionSource: MutableInteractionSource? = null,
    feelOnPress: GlassFeel? = GlassFeel.Tap
): Modifier = composed {
    val cfg = LocalOpenTuneGlassConfig.current
    val haptics = LocalOneCraftHaptics.current
    val src = interactionSource ?: remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && !cfg.reduceAnimation) pressedScale else 1f,
        animationSpec = OpenTuneMotion.floatSpring(stiffnessMultiplier = 1.15f),
        label = "opentune_press_scale"
    )
    if (pressed && feelOnPress != null) {
        LaunchedEffect(pressed) { haptics.play(feelOnPress) }
    }
    this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

@Composable
fun OneCraftTheme(
    darkTheme: Boolean = false,
    pureBlackAmoled: Boolean = true,
    dynamicColor: Boolean = true,
    useCoverArtAccent: Boolean = true,
    customAccentColorArgb: Long = 0L,
    activeArtworkUri: String? = null,
    activeArtworkResId: Int? = null,
    reduceDynamicBlur: Boolean = false,
    reduceAnimation: Boolean = false,
    disableBlendEffects: Boolean = false,
    liquidGlass: Boolean = true,
    glassMode: GlassModePref = if (liquidGlass) GlassModePref.FROSTED else GlassModePref.AMOLED_OFF,
    springMotion: SpringMotionPref = SpringMotionPref.BALANCED,
    adaptiveGlassLuminance: Boolean = true,
    glassHapticsEnabled: Boolean = true,
    showTotalDuration: Boolean = false,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val baseScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> OpenTuneDarkScheme
        else -> OpenTuneLightScheme
    }
    val amoledScheme = if (darkTheme && pureBlackAmoled) {
        baseScheme.copy(
            background = Color.Black,
            surface = Color.Black,
            surfaceDim = Color.Black,
            surfaceContainerLowest = Color.Black,
            surfaceContainerLow = Color(0xFF0E0E12),
            surfaceContainer = Color(0xFF15151B),
            surfaceContainerHigh = Color(0xFF1E1E26),
            surfaceContainerHighest = Color(0xFF282832),
            outlineVariant = Color(0xFF23232C)
        )
    } else baseScheme

    val artworkPalette = if (useCoverArtAccent && (!activeArtworkUri.isNullOrBlank() || (activeArtworkResId != null && activeArtworkResId != 0))) {
        rememberArtworkPalette(
            artworkUri = activeArtworkUri,
            artworkResId = activeArtworkResId,
            fallbackAccent = amoledScheme.primary
        )
    } else null

    val finalScheme = when {
        customAccentColorArgb != 0L -> amoledScheme.withOpenTuneAccentSeed(Color(customAccentColorArgb.toInt()), darkTheme)
        artworkPalette != null -> amoledScheme.withOpenTuneAccentSeed(artworkPalette.vibrant, darkTheme)
        else -> amoledScheme
    }

    val effectiveGlassMode = if (!liquidGlass) GlassModePref.AMOLED_OFF else glassMode
    val glassConfig = OpenTuneGlassConfig(
        mode = effectiveGlassMode,
        springPreset = springMotion,
        adaptiveLuminance = adaptiveGlassLuminance,
        hapticsEnabled = glassHapticsEnabled,
        reduceDynamicBlur = reduceDynamicBlur,
        reduceAnimation = reduceAnimation
    )

    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val haptics = remember(view, glassHapticsEnabled, scope) {
        OpenTuneHaptics(view = view, enabled = glassHapticsEnabled, scope = scope)
    }

    val openTuneTheme by com.tanmaydatta.onecraft.data.settings.AppSettings.theme.collectAsState()
    val openTuneUi by com.tanmaydatta.onecraft.data.settings.AppSettings.ui.collectAsState()

    // Seed data.settings.AppSettings once from persisted OneCraft settings without overriding subsequent live toggles.
    LaunchedEffect(Unit) {
        com.tanmaydatta.onecraft.data.settings.AppSettings.updateTheme { current ->
            current.copy(
                pureBlack = pureBlackAmoled,
                dynamicColor = dynamicColor,
                colorFromArtwork = useCoverArtAccent,
                seedColor = if (customAccentColorArgb != 0L) customAccentColorArgb.toInt() else current.seedColor,
                mode = if (darkTheme) com.tanmaydatta.onecraft.data.settings.ThemeMode.DARK else current.mode,
            )
        }
        com.tanmaydatta.onecraft.data.settings.AppSettings.updateUi { current ->
            current.copy(
                reduceBlur = reduceDynamicBlur,
                reduceAnimation = reduceAnimation,
                glassStyle = if (liquidGlass) com.tanmaydatta.onecraft.data.settings.GlassStyle.LIQUID else com.tanmaydatta.onecraft.data.settings.GlassStyle.FROSTED,
            )
        }
    }

    val liveArtworkSeed = artworkPalette?.vibrant

    CompositionLocalProvider(
        LocalReduceDynamicBlur provides openTuneUi.reduceBlur,
        LocalReduceAnimation provides openTuneUi.reduceAnimation,
        LocalDisableBlendEffects provides disableBlendEffects,
        LocalLiquidGlass provides !openTuneUi.materialLook,
        LocalShowTotalDuration provides showTotalDuration,
        LocalOpenTuneGlassConfig provides glassConfig.copy(
            reduceDynamicBlur = openTuneUi.reduceBlur,
            reduceAnimation = openTuneUi.reduceAnimation,
        ),
        LocalOneCraftHaptics provides haptics,
    ) {
        OpenTuneTheme(
            settings = openTuneTheme,
            artworkSeed = liveArtworkSeed,
            content = content,
        )
    }
}
