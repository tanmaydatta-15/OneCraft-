/*
 * OneCraft — OpenTune Wavy Player Buttons & Expressive Seekbar
 * Copyright (C) 2025-2026 Tanmay Datta
 * Ported from OpenTune (justshivv/Opentune, GPL-3.0).
 * Features wavy morphing Play/Pause squircle-to-circle button and animated sine-wave seekbar.
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.tanmaydatta.onecraft.ui.player

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.media3.common.Player
import com.tanmaydatta.onecraft.ui.theme.GlassFeel
import com.tanmaydatta.onecraft.ui.theme.LocalOneCraftHaptics
import com.tanmaydatta.onecraft.ui.theme.LocalReduceAnimation
import com.tanmaydatta.onecraft.ui.theme.glassPressScale
import kotlin.math.PI
import kotlin.math.sin

@Composable
fun OpenTuneWavyPlayPauseButton(
    isPlaying: Boolean,
    onClick: () -> Unit,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
    sizeDp: Dp = 72.dp,
    iconSizeDp: Dp = 36.dp,
    testTag: String = "player_play_pause_btn"
) {
    val reduceAnim = LocalReduceAnimation.current
    val haptics = LocalOneCraftHaptics.current
    val cornerDp by animateDpAsState(
        targetValue = if (isPlaying) 22.dp else sizeDp / 2f,
        animationSpec = if (reduceAnim) tween(80) else spring(dampingRatio = 0.65f, stiffness = 400f),
        label = "play_pause_morph"
    )
    val shape = RoundedCornerShape(cornerDp)

    Surface(
        shape = shape,
        color = containerColor,
        shadowElevation = 8.dp,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(sizeDp)
            .glassPressScale(pressedScale = 0.90f, feelOnPress = null)
            .clip(shape)
            .clickable {
                haptics.play(GlassFeel.Tap)
                onClick()
            }
            .testTag(testTag)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                contentDescription = if (isPlaying) "Pause" else "Play",
                tint = contentColor,
                modifier = Modifier.size(iconSizeDp)
            )
        }
    }
}

@Composable
fun OpenTuneTransportSkipButton(
    isNext: Boolean,
    onClick: () -> Unit,
    tint: Color,
    modifier: Modifier = Modifier
) {
    val haptics = LocalOneCraftHaptics.current
    IconButton(
        onClick = {
            haptics.play(GlassFeel.Tick)
            onClick()
        },
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(52.dp)
            .testTag(if (isNext) "player_skip_next_btn" else "player_skip_prev_btn")
    ) {
        Icon(
            imageVector = if (isNext) Icons.Rounded.SkipNext else Icons.Rounded.SkipPrevious,
            contentDescription = if (isNext) "Next track" else "Previous track",
            tint = tint,
            modifier = Modifier.size(34.dp)
        )
    }
}

@Composable
fun OpenTuneShuffleButton(
    enabled: Boolean,
    onClick: () -> Unit,
    activeColor: Color,
    inactiveColor: Color,
    modifier: Modifier = Modifier
) {
    val haptics = LocalOneCraftHaptics.current
    IconButton(
        onClick = {
            haptics.play(GlassFeel.Tick)
            onClick()
        },
        modifier = modifier
            .minimumInteractiveComponentSize()
            .testTag("player_shuffle_btn")
    ) {
        Icon(
            imageVector = Icons.Rounded.Shuffle,
            contentDescription = if (enabled) "Shuffle enabled" else "Shuffle disabled",
            tint = if (enabled) activeColor else inactiveColor,
            modifier = Modifier.size(23.dp)
        )
    }
}

@Composable
fun OpenTuneRepeatButton(
    repeatMode: Int,
    onClick: () -> Unit,
    activeColor: Color,
    inactiveColor: Color,
    modifier: Modifier = Modifier
) {
    val haptics = LocalOneCraftHaptics.current
    val isActive = repeatMode != Player.REPEAT_MODE_OFF
    IconButton(
        onClick = {
            haptics.play(GlassFeel.Tick)
            onClick()
        },
        modifier = modifier
            .minimumInteractiveComponentSize()
            .testTag("player_repeat_btn")
    ) {
        Icon(
            imageVector = if (repeatMode == Player.REPEAT_MODE_ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
            contentDescription = "Cycle repeat mode",
            tint = if (isActive) activeColor else inactiveColor,
            modifier = Modifier.size(23.dp)
        )
    }
}

@Composable
fun OpenTuneFavoriteButton(
    isLiked: Boolean,
    onClick: () -> Unit,
    activeColor: Color,
    inactiveColor: Color,
    modifier: Modifier = Modifier
) {
    val haptics = LocalOneCraftHaptics.current
    IconButton(
        onClick = {
            haptics.play(if (!isLiked) GlassFeel.Confirm else GlassFeel.Tick)
            onClick()
        },
        modifier = modifier
            .minimumInteractiveComponentSize()
            .testTag("player_favorite_btn")
    ) {
        Icon(
            imageVector = if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
            contentDescription = "Toggle favorite",
            tint = if (isLiked) activeColor else inactiveColor,
            modifier = Modifier.size(24.dp)
        )
    }
}

/**
 * OpenTune animated wavy progress seekbar: gently ripples when playing, flattens when paused,
 * and supports instant tap & drag scrubbing with 48dp touch height.
 */
@Composable
fun WavyPlayerSlider(
    positionMs: Long,
    durationMs: Long,
    isPlaying: Boolean,
    onSeekTo: (Long) -> Unit,
    activeColor: Color,
    inactiveColor: Color,
    modifier: Modifier = Modifier
) {
    val reduceAnim = LocalReduceAnimation.current
    val safeDur = durationMs.coerceAtLeast(1L)
    val liveProgress = (positionMs.toFloat() / safeDur.toFloat()).coerceIn(0f, 1f)

    var isScrubbing by remember { mutableStateOf(false) }
    var scrubProgress by remember { mutableFloatStateOf(liveProgress) }
    val displayProgress = if (isScrubbing) scrubProgress else liveProgress

    val waveAmp by animateFloatAsState(
        targetValue = if (isPlaying && !isScrubbing && !reduceAnim) 4.5f else 0f,
        animationSpec = tween(260),
        label = "wavy_amp"
    )

    val phase = if (isPlaying && !isScrubbing && !reduceAnim) rememberWavyPhase() else 0f

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .pointerInput(safeDur) {
                detectTapGestures { offset ->
                    val frac = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                    onSeekTo((frac * safeDur).toLong())
                }
            }
            .pointerInput(safeDur) {
                detectDragGestures(
                    onDragStart = { offset ->
                        isScrubbing = true
                        scrubProgress = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                    },
                    onDrag = { change, _ ->
                        change.consume()
                        scrubProgress = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                    },
                    onDragEnd = {
                        onSeekTo((scrubProgress * safeDur).toLong())
                        isScrubbing = false
                    },
                    onDragCancel = {
                        isScrubbing = false
                    }
                )
            }
            .testTag("wavy_player_seekbar"),
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(22.dp)
        ) {
            val midY = size.height / 2f
            val totalW = size.width
            val activeW = (totalW * displayProgress).coerceIn(0f, totalW)

            // Remaining track
            drawLine(
                color = inactiveColor,
                start = Offset(activeW, midY),
                end = Offset(totalW, midY),
                strokeWidth = 3.5.dp.toPx(),
                cap = StrokeCap.Round
            )

            // Active wavy track
            if (activeW > 1f) {
                val path = Path()
                val step = 4f
                var x = 0f
                val wavelength = 34.dp.toPx()
                while (x <= activeW) {
                    val angle = (x / wavelength) * (2f * PI.toFloat()) - phase
                    // Smooth taper near start and thumb
                    val env = ((x / 18f).coerceIn(0f, 1f)) * (((activeW - x) / 14f).coerceIn(0f, 1f))
                    val y = midY + sin(angle) * waveAmp * env * density
                    if (x == 0f) path.moveTo(0f, midY) else path.lineTo(x, y)
                    x += step
                }
                path.lineTo(activeW, midY)
                drawPath(
                    path = path,
                    color = activeColor,
                    style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            // Crisp pill thumb
            val thumbRadius = if (isScrubbing) 8.5.dp.toPx() else 6.5.dp.toPx()
            drawCircle(
                color = activeColor,
                radius = thumbRadius,
                center = Offset(activeW.coerceIn(thumbRadius, (totalW - thumbRadius).coerceAtLeast(thumbRadius)), midY)
            )
        }
    }
}

@Composable
private fun rememberWavyPhase(): Float {
    val inf = rememberInfiniteTransition(label = "wavy_phase")
    val phase by inf.animateFloat(
        initialValue = 0f,
        targetValue = (PI * 2.0).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wavy_phase_val"
    )
    return phase
}

