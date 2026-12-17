/*
 * OneCraft — OpenTune Soft Spring BottomSheet System
 * Copyright (C) 2025-2026 Tanmay Datta
 * Ported from OpenTune (justshivv/Opentune, GPL-3.0).
 * Provides spring-physics draggable expandable BottomSheetState + ModalOpenTuneSheet wrapper.
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.tanmaydatta.onecraft.ui.component

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.tanmaydatta.onecraft.ui.theme.LocalOpenTuneGlassConfig
import com.tanmaydatta.onecraft.ui.theme.LocalReduceAnimation
import com.tanmaydatta.onecraft.ui.theme.glassBorderColor
import com.tanmaydatta.onecraft.ui.theme.isLightScheme
import com.tanmaydatta.onecraft.ui.theme.oneCraftGlassSurface
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * OpenTune spring-physics state controller for inline expandable bottom drawers/players.
 */
@Stable
class OpenTuneBottomSheetState(
    private val scope: CoroutineScope,
    private val collapsedHeightPx: Float = 0f,
    private val dampingRatio: Float = 0.78f,
    private val stiffness: Float = 380f
) {
    private val offsetAnim = Animatable(0f)
    var maxOffsetPx by mutableFloatStateOf(0f)
        internal set

    val currentOffsetPx: Float get() = offsetAnim.value

    val progress: Float by derivedStateOf {
        val max = (maxOffsetPx - collapsedHeightPx).coerceAtLeast(1f)
        (1f - (offsetAnim.value / max)).coerceIn(0f, 1f)
    }

    val isExpanded: Boolean
        get() = progress > 0.65f

    val isCollapsed: Boolean
        get() = progress < 0.12f

    suspend fun expand() {
        offsetAnim.animateTo(
            targetValue = 0f,
            animationSpec = spring(dampingRatio = dampingRatio, stiffness = stiffness)
        )
    }

    suspend fun collapse() {
        val target = (maxOffsetPx - collapsedHeightPx).coerceAtLeast(0f)
        offsetAnim.animateTo(
            targetValue = target,
            animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = stiffness)
        )
    }

    fun launchExpand() = scope.launch { expand() }
    fun launchCollapse() = scope.launch { collapse() }

    suspend fun snapDelta(dy: Float) {
        val max = (maxOffsetPx - collapsedHeightPx).coerceAtLeast(0f)
        offsetAnim.snapTo((offsetAnim.value + dy).coerceIn(0f, max))
    }

    suspend fun settle(velocityY: Float) {
        val shouldExpand = when {
            velocityY < -650f -> true
            velocityY > 650f -> false
            else -> progress >= 0.45f
        }
        if (shouldExpand) expand() else collapse()
    }
}

@Composable
fun rememberOpenTuneBottomSheetState(
    collapsedHeight: Dp = 76.dp
): OpenTuneBottomSheetState {
    val scope = rememberCoroutineScope()
    val cfg = LocalOpenTuneGlassConfig.current
    val density = androidx.compose.ui.platform.LocalDensity.current
    val collapsedPx = with(density) { collapsedHeight.toPx() }
    return remember(scope, collapsedPx, cfg.springPreset, cfg.reduceAnimation) {
        OpenTuneBottomSheetState(
            scope = scope,
            collapsedHeightPx = collapsedPx,
            dampingRatio = if (cfg.reduceAnimation) Spring.DampingRatioNoBouncy else cfg.springPreset.dampingRatio,
            stiffness = if (cfg.reduceAnimation) Spring.StiffnessHigh else cfg.springPreset.stiffness
        )
    }
}

@Composable
fun OpenTuneDragHandle(
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 10.dp, bottom = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .width(42.dp)
                .height(4.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.36f))
        )
    }
}

/**
 * OpenTune ModalBottomSheet wrapper with Liquid Glass / AMOLED Dark surface styling,
 * consistent 28.dp rounded top corners, and BackHandler safety.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OpenTuneModalSheet(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    useGlassSurface: Boolean = true,
    content: @Composable ColumnScope.() -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val cs = MaterialTheme.colorScheme
    val containerColor = if (useGlassSurface) {
        if (cs.isLightScheme()) cs.surfaceContainerLowest else cs.surfaceContainerLow
    } else {
        cs.surfaceContainerLow
    }

    BackHandler(onBack = onDismiss)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = containerColor,
        contentColor = cs.onSurface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = { OpenTuneDragHandle() },
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding(),
            content = content
        )
    }
}

/**
 * Inline soft-spring drawer surface for overlay pickers and quick panels.
 */
@Composable
fun OpenTuneSpringDrawer(
    visible: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    if (!visible) return
    val reduceAnim = LocalReduceAnimation.current
    val scope = rememberCoroutineScope()
    val dragOffset = remember { Animatable(0f) }

    BackHandler(onBack = onDismiss)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.52f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            )
    ) {
        Surface(
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            color = Color.Transparent,
            modifier = modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .offset { IntOffset(0, dragOffset.value.roundToInt().coerceAtLeast(0)) }
                .onSizeChanged { /* measured cleanly */ }
                .pointerInput(Unit) {
                    detectVerticalDragGestures(
                        onDragEnd = {
                            scope.launch {
                                if (dragOffset.value > 180f) {
                                    onDismiss()
                                } else {
                                    dragOffset.animateTo(
                                        0f,
                                        if (reduceAnim) spring(stiffness = Spring.StiffnessHigh)
                                        else spring(dampingRatio = 0.72f, stiffness = 400f)
                                    )
                                }
                            }
                        }
                    ) { _, dy ->
                        scope.launch {
                            dragOffset.snapTo((dragOffset.value + dy).coerceAtLeast(0f))
                        }
                    }
                }
                .oneCraftGlassSurface(
                    shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                    elevated = true,
                    shadowElevation = 18.dp
                )
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {}
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
            ) {
                OpenTuneDragHandle()
                Box(modifier = Modifier.fillMaxWidth(), content = content)
            }
        }
    }
}
