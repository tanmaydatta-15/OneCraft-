/*
 * OneCraft — OpenTune Poster Layout Primitives
 * Copyright (C) 2025-2026 Tanmay Datta
 * Adapted from OpenTune (justshivv/Opentune, GPL-3.0).
 */
package com.tanmaydatta.onecraft.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tanmaydatta.onecraft.ui.bridge.AppSettings
import com.tanmaydatta.onecraft.ui.bridge.GlassStyle
import com.tanmaydatta.onecraft.ui.bridge.PageLayout
import com.tanmaydatta.onecraft.ui.theme.Text

@Composable
internal fun posterLayout(): Boolean =
    AppSettings.ui.collectAsState().value.pageLayout == PageLayout.POSTER

@Composable
internal fun PosterCaps(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.labelLarge,
    color: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    textAlign: TextAlign = TextAlign.Center,
) {
    Text(
        text.uppercase(),
        style = style.copy(letterSpacing = 3.sp),
        fontWeight = FontWeight.SemiBold,
        color = color,
        textAlign = textAlign,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier,
    )
}

@Composable
internal fun Modifier.posterGlass(shape: Shape): Modifier {
    val style = AppSettings.ui.collectAsState().value.glassStyle
    if (style != GlassStyle.WEB) return this.glass(shape).clip(shape)
    val dark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    return this.webLiquidGlass(shape, webFilm(dark)).clip(shape)
}

@Composable
internal fun PosterPill(
    label: String,
    icon: ImageVector,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = CircleShape
    val ink = pageButtonInk()
    Row(
        modifier
            .minimumInteractiveComponentSize()
            .height(56.dp)
            .graphicsLayer { alpha = if (enabled) 1f else 0.4f }
            .pageButtonFace(shape, poster = true)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 26.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, Modifier.size(24.dp), tint = ink)
        Spacer(Modifier.width(10.dp))
        Text(
            label,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = ink,
            maxLines = 1
        )
    }
}

@Composable
internal fun PosterRound(icon: ImageVector, label: String, enabled: Boolean = true, onClick: () -> Unit) {
    Box(
        Modifier
            .minimumInteractiveComponentSize()
            .size(POSTER_ROUND)
            .graphicsLayer { alpha = if (enabled) 1f else 0.4f }
            .pageButtonFace(CircleShape, poster = true)
            .clickable(enabled = enabled, onClickLabel = label, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, label, Modifier.size(22.dp), tint = pageButtonInk()) }
}

internal val POSTER_ROUND = 52.dp
internal val POSTER_SMOKE = Color(0xFF2A2D32)
