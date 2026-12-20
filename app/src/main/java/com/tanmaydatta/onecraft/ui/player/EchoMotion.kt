/*
 * OneCraft — OpenTune EchoMotion Ambient & Disc Physics
 * Copyright (C) 2025-2026 Tanmay Datta
 * Ported from OpenTune (justshivv/Opentune, GPL-3.0).
 * Ambient artwork radial aura, vinyl turntable spin + tonearm angle, cassette dual-reel physics,
 * and audio-reactive halo glow, all respecting LocalReduceAnimation.
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.tanmaydatta.onecraft.ui.player

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.tanmaydatta.onecraft.ui.theme.LocalDisableBlendEffects
import com.tanmaydatta.onecraft.ui.theme.LocalReduceAnimation
import com.tanmaydatta.onecraft.ui.theme.LocalReduceDynamicBlur
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun rememberSpinningAngle(
    isPlaying: Boolean,
    degreesPerSecond: Float = 38f
): Float {
    val reduceAnim = LocalReduceAnimation.current
    var angle by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(isPlaying, reduceAnim, degreesPerSecond) {
        if (!isPlaying || reduceAnim) return@LaunchedEffect
        var lastNanos = 0L
        while (true) {
            withFrameNanos { frameNanos ->
                if (lastNanos != 0L) {
                    val deltaSec = (frameNanos - lastNanos) / 1_000_000_000f
                    angle = (angle + degreesPerSecond * deltaSec) % 360f
                }
                lastNanos = frameNanos
            }
        }
    }
    return angle
}

@Composable
fun rememberTonearmAngle(isPlaying: Boolean): Float {
    val reduceAnim = LocalReduceAnimation.current
    val target = if (isPlaying) 22f else 4f
    val animated by animateFloatAsState(
        targetValue = target,
        animationSpec = if (reduceAnim) tween(100) else spring(dampingRatio = 0.72f, stiffness = 260f),
        label = "tonearm_angle"
    )
    return animated
}

@Composable
private fun rememberInfiniteFloat(
    initialValue: Float,
    targetValue: Float,
    durationMillis: Int,
    repeatMode: RepeatMode,
    label: String
): Float {
    val transition = rememberInfiniteTransition(label = label)
    val value by transition.animateFloat(
        initialValue = initialValue,
        targetValue = targetValue,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = durationMillis, easing = LinearEasing),
            repeatMode = repeatMode
        ),
        label = "${label}_val"
    )
    return value
}

@Composable
fun rememberHaloPulse(isPlaying: Boolean): Float {
    val reduceAnim = LocalReduceAnimation.current
    if (!isPlaying || reduceAnim) return 1f
    return rememberInfiniteFloat(
        initialValue = 0.94f,
        targetValue = 1.07f,
        durationMillis = 1900,
        repeatMode = RepeatMode.Reverse,
        label = "echo_halo_pulse"
    )
}

@Composable
fun EchoAmbientBackdrop(
    vibrant: Color,
    dominant: Color,
    deepBackdrop: Color,
    isPlaying: Boolean,
    modifier: Modifier = Modifier
) {
    val reduceAnim = LocalReduceAnimation.current
    val reduceBlur = LocalReduceDynamicBlur.current
    val disableBlend = LocalDisableBlendEffects.current

    val phase = if (!isPlaying || reduceAnim || disableBlend) {
        0f
    } else {
        rememberInfiniteFloat(
            initialValue = 0f,
            targetValue = (Math.PI * 2.0).toFloat(),
            durationMillis = 16000,
            repeatMode = RepeatMode.Restart,
            label = "echo_ambient_drift"
        )
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        drawRect(color = deepBackdrop)
        if (disableBlend) return@Canvas

        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas
        val orbAlpha = if (reduceBlur) 0.24f else 0.42f

        val cx1 = w * (0.28f + 0.12f * cos(phase))
        val cy1 = h * (0.26f + 0.08f * sin(phase))
        val r1 = (w * 0.85f).coerceAtLeast(1f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(vibrant.copy(alpha = orbAlpha), Color.Transparent),
                center = Offset(cx1, cy1),
                radius = r1
            ),
            center = Offset(cx1, cy1),
            radius = r1
        )

        val cx2 = w * (0.74f + 0.10f * sin(phase * 0.8f))
        val cy2 = h * (0.64f + 0.09f * cos(phase * 0.8f))
        val r2 = (w * 0.92f).coerceAtLeast(1f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(dominant.copy(alpha = (orbAlpha + 0.14f).coerceAtMost(0.7f)), Color.Transparent),
                center = Offset(cx2, cy2),
                radius = r2
            ),
            center = Offset(cx2, cy2),
            radius = r2
        )
    }
}
