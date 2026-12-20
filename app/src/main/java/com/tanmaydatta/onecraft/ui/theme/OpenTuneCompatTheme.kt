/*
 * OneCraft — OpenTune Theme Compatibility Layer
 * Copyright (C) 2025-2026 Tanmay Datta
 * Adapted from OpenTune (justshivv/Opentune, GPL-3.0).
 */
package com.tanmaydatta.onecraft.ui.theme

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.tanmaydatta.onecraft.ui.bridge.Tr

object AppIcons {
    val ArrowBack: ImageVector = Icons.AutoMirrored.Rounded.ArrowBack
    val Home: ImageVector = Icons.Rounded.Home
    val HomeOutline: ImageVector = Icons.Outlined.Home
    val Explore: ImageVector = Icons.Rounded.Explore
    val ExploreOutline: ImageVector = Icons.Outlined.Explore
    val LibraryMusic: ImageVector = Icons.Rounded.LibraryMusic
    val LibraryMusicOutline: ImageVector = Icons.Outlined.LibraryMusic
    val Search: ImageVector = Icons.Rounded.Search
    val Settings: ImageVector = Icons.Rounded.Settings
    val Close: ImageVector = Icons.Rounded.Close
}

object AppShapes {
    val Small = RoundedCornerShape(12.dp)
    val Medium = RoundedCornerShape(18.dp)
    val Large = RoundedCornerShape(24.dp)
    val Sheet = RoundedCornerShape(28.dp)
}

@Composable
fun Icon(
    imageVector: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = LocalContentColor.current,
) {
    androidx.compose.material3.Icon(
        imageVector = imageVector,
        contentDescription = contentDescription?.let(Tr::t),
        modifier = modifier,
        tint = tint,
    )
}

@Composable
fun Text(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    style: TextStyle = LocalTextStyle.current,
    fontWeight: FontWeight? = null,
    textAlign: TextAlign? = null,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip,
) {
    androidx.compose.material3.Text(
        text = Tr.t(text),
        modifier = modifier,
        color = color,
        style = style,
        fontWeight = fontWeight,
        textAlign = textAlign,
        maxLines = maxLines,
        overflow = overflow,
    )
}

@Composable
fun SystemBarBackdrops(
    top: Boolean = true,
    bottom: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val bg = MaterialTheme.colorScheme.background
    if (top) {
        val statusHeight = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
        if (statusHeight > 0.dp) {
            Box(
                modifier
                    .fillMaxWidth()
                    .height(statusHeight + 12.dp)
                    .background(
                        Brush.verticalGradient(
                            0f to bg.copy(alpha = 0.72f),
                            0.6f to bg.copy(alpha = 0.28f),
                            1f to Color.Transparent,
                        )
                    )
            )
        }
    }
    if (bottom) {
        val navHeight = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        if (navHeight > 0.dp) {
            Box(
                modifier
                    .fillMaxWidth()
                    .height(navHeight + 16.dp)
                    .background(
                        Brush.verticalGradient(
                            0f to Color.Transparent,
                            0.5f to bg.copy(alpha = 0.35f),
                            1f to bg.copy(alpha = 0.78f),
                        )
                    )
            )
        }
    }
}

@Composable
fun AppLoading(modifier: Modifier = Modifier) {
    val reduce = LocalReduceAnimation.current
    val spin by rememberInfiniteTransition(label = "app_loading").animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "app_loading_spin",
    )
    Box(
        modifier = modifier.size(44.dp),
        contentAlignment = Alignment.Center,
    ) {
        CircularProgressIndicator(
            modifier = Modifier
                .size(34.dp)
                .graphicsLayer { if (!reduce) rotationZ = spin * 0.25f },
            color = MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
            strokeWidth = 3.5.dp,
            strokeCap = StrokeCap.Round,
        )
    }
}
