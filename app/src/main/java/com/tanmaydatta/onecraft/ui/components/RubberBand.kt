/*
 * OneCraft — OpenTune RubberBand Overscroll
 * Copyright (C) 2025-2026 Tanmay Datta
 * Adapted from OpenTune (justshivv/Opentune, GPL-3.0).
 */
package com.tanmaydatta.onecraft.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.Velocity
import kotlin.math.abs
import kotlin.math.sign
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

@Composable
fun Modifier.rubberBand(orientation: Orientation = Orientation.Vertical): Modifier {
    val scope = rememberCoroutineScope()
    val state = remember(scope, orientation) { RubberBandState(scope, orientation) }
    return this
        .nestedScroll(state.connection)
        .graphicsLayer {
            val stretch = state.stretchPx
            if (stretch == 0f) return@graphicsLayer
            val dim = if (orientation == Orientation.Vertical) size.height else size.width
            if (dim <= 0f) return@graphicsLayer
            val scale = 1f + (abs(stretch) / dim).coerceAtMost(0.18f)
            if (orientation == Orientation.Vertical) {
                scaleY = scale
                transformOrigin = TransformOrigin(0.5f, if (stretch > 0f) 0f else 1f)
            } else {
                scaleX = scale
                transformOrigin = TransformOrigin(if (stretch > 0f) 0f else 1f, 0.5f)
            }
        }
}

private class RubberBandState(
    private val scope: CoroutineScope,
    private val orientation: Orientation,
) {
    private val stretch = Animatable(0f)
    val stretchPx: Float get() = stretch.value

    val connection = object : NestedScrollConnection {
        override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
            val delta = if (orientation == Orientation.Vertical) available.y else available.x
            if (stretch.value != 0f && sign(delta) != sign(stretch.value)) {
                val consumed = delta * 0.5f
                scope.launch { stretch.snapTo(stretch.value + consumed) }
                return if (orientation == Orientation.Vertical) Offset(0f, consumed) else Offset(consumed, 0f)
            }
            return Offset.Zero
        }

        override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
            if (source != NestedScrollSource.UserInput) return Offset.Zero
            val leftover = if (orientation == Orientation.Vertical) available.y else available.x
            if (leftover == 0f) return Offset.Zero
            scope.launch {
                stretch.snapTo((stretch.value + leftover * 0.25f).coerceIn(-180f, 180f))
            }
            return if (orientation == Orientation.Vertical) Offset(0f, leftover) else Offset(leftover, 0f)
        }

        override suspend fun onPreFling(available: Velocity): Velocity {
            if (stretch.value != 0f) {
                stretch.animateTo(0f, spring(dampingRatio = 0.72f, stiffness = 360f))
            }
            return Velocity.Zero
        }
    }
}
