/*
 * OneCraft — OpenTune UI Micro-Primitives
 * Copyright (C) 2025-2026 Tanmay Datta
 * Adapted from OpenTune (justshivv/Opentune, GPL-3.0).
 */
package com.tanmaydatta.onecraft.ui.components

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

fun Modifier.focusRing(
    focused: Boolean,
    shape: Shape = RoundedCornerShape(18.dp),
    color: Color? = null,
): Modifier = if (!focused) this else this.border(
    width = 2.dp,
    color = color ?: Color.White.copy(alpha = 0.85f),
    shape = shape,
)

@Composable
fun SoftGlow(
    color: Color,
    modifier: Modifier = Modifier,
    alpha: Float = 0.34f,
) {
    Canvas(modifier = modifier) {
        drawCircle(
            brush = Brush.radialGradient(
                0f to color.copy(alpha = alpha),
                0.55f to color.copy(alpha = alpha * 0.35f),
                1f to Color.Transparent,
            )
        )
    }
}

@Composable
fun OfficialBadge(
    modifier: Modifier = Modifier,
    size: Dp = 15.dp,
    tint: Color = MaterialTheme.colorScheme.primary,
) {
    Icon(
        imageVector = Icons.Rounded.Verified,
        contentDescription = "Verified",
        tint = tint,
        modifier = modifier.size(size),
    )
}

@Composable
fun UpdateDot(
    modifier: Modifier = Modifier,
    size: Dp = 9.dp,
    color: Color = Color(0xFF10B981),
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(color)
            .border(1.2.dp, MaterialTheme.colorScheme.background, CircleShape)
    )
}

fun Context.launchIntentSafely(intent: Intent): Boolean = runCatching {
    startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    true
}.getOrDefault(false)
