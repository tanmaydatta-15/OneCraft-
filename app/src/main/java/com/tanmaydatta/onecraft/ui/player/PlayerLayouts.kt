/*
 * OneCraft — OpenTune 7-Layout Player Stage & Layout Switcher
 * Copyright (C) 2025-2026 Tanmay Datta
 * Ported from OpenTune (justshivv/Opentune, GPL-3.0).
 * Implements all 7 switchable Now Playing layouts: ARTWORK, VINYL, CASSETTE, HALO,
 * MATERIAL_YOU, LIQUID_GLASS, and VIDEO.
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.tanmaydatta.onecraft.ui.player

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CropSquare
import androidx.compose.material.icons.rounded.LensBlur
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayCircleOutline
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.tanmaydatta.onecraft.R
import com.tanmaydatta.onecraft.data.local.PlayerLayoutPref
import com.tanmaydatta.onecraft.data.model.MediaTrack
import com.tanmaydatta.onecraft.data.model.MediaType
import com.tanmaydatta.onecraft.ui.component.OpenTuneModalSheet
import com.tanmaydatta.onecraft.ui.component.cleanArtistLabel
import com.tanmaydatta.onecraft.ui.component.rememberSizedImageRequest
import com.tanmaydatta.onecraft.ui.component.safeDrawableResId
import com.tanmaydatta.onecraft.ui.theme.ArtworkPaletteColors
import com.tanmaydatta.onecraft.ui.theme.GlassFeel
import com.tanmaydatta.onecraft.ui.theme.LocalOneCraftHaptics
import com.tanmaydatta.onecraft.ui.theme.LocalReduceAnimation
import com.tanmaydatta.onecraft.ui.theme.TabularMonoTextStyle
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun PlayerArtworkStage(
    track: MediaTrack,
    layout: PlayerLayoutPref,
    isPlaying: Boolean,
    isFullBleedMode: Boolean,
    palette: ArtworkPaletteColors,
    onOpenVideoTheater: () -> Unit,
    modifier: Modifier = Modifier
) {
    val reduceAnim = LocalReduceAnimation.current
    val artScale by animateFloatAsState(
        targetValue = if (isPlaying || isFullBleedMode || reduceAnim) 1.0f else 0.90f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "artwork_stage_scale"
    )

    AnimatedContent(
        targetState = layout,
        transitionSpec = { fadeIn() togetherWith fadeOut() },
        label = "player_layout_stage",
        modifier = modifier
    ) { activeLayout ->
        when (activeLayout) {
            PlayerLayoutPref.ARTWORK -> {
                ArtworkSquareCard(
                    track = track,
                    shape = RoundedCornerShape(24.dp),
                    scale = artScale,
                    elevationDp = 24
                )
            }

            PlayerLayoutPref.VINYL -> {
                VinylTurntableStage(
                    track = track,
                    isPlaying = isPlaying,
                    palette = palette
                )
            }

            PlayerLayoutPref.CASSETTE -> {
                RetroCassetteStage(
                    track = track,
                    isPlaying = isPlaying,
                    palette = palette
                )
            }

            PlayerLayoutPref.HALO -> {
                HaloArtworkStage(
                    track = track,
                    isPlaying = isPlaying,
                    palette = palette,
                    scale = artScale
                )
            }

            PlayerLayoutPref.MATERIAL_YOU -> {
                MaterialYouArtworkStage(
                    track = track,
                    palette = palette,
                    scale = artScale
                )
            }

            PlayerLayoutPref.LIQUID_GLASS -> {
                LiquidGlassArtworkStage(
                    track = track,
                    palette = palette,
                    scale = artScale
                )
            }

            PlayerLayoutPref.VIDEO -> {
                VideoPreviewStage(
                    track = track,
                    palette = palette,
                    onOpenVideoTheater = onOpenVideoTheater
                )
            }
        }
    }
}

@Composable
private fun CoverImageContent(
    track: MediaTrack,
    modifier: Modifier = Modifier
) {
    val fallbackRes = safeDrawableResId(track.artworkResId) ?: R.drawable.bg_cover_midnight
    if (!track.artworkUriString.isNullOrBlank()) {
        val req = rememberSizedImageRequest(track.artworkUriString, targetSizeDp = 320.dp)
        AsyncImage(
            model = req,
            contentDescription = track.title,
            contentScale = ContentScale.Crop,
            error = painterResource(id = fallbackRes),
            placeholder = painterResource(id = fallbackRes),
            modifier = modifier
        )
    } else {
        Image(
            painter = painterResource(id = fallbackRes),
            contentDescription = track.title,
            contentScale = ContentScale.Crop,
            modifier = modifier
        )
    }
}

@Composable
private fun ArtworkSquareCard(
    track: MediaTrack,
    shape: RoundedCornerShape,
    scale: Float,
    elevationDp: Int
) {
    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(0.90f)
                .aspectRatio(1f)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .shadow(
                    elevation = elevationDp.dp,
                    shape = shape,
                    ambientColor = Color.Black.copy(alpha = 0.55f),
                    spotColor = Color.Black.copy(alpha = 0.65f)
                )
                .clip(shape)
                .background(Color(0xFF1A1A20)),
            contentAlignment = Alignment.Center
        ) {
            CoverImageContent(track = track, modifier = Modifier.fillMaxSize())
        }
    }
}

@Composable
private fun VinylTurntableStage(
    track: MediaTrack,
    isPlaying: Boolean,
    palette: ArtworkPaletteColors
) {
    val spinAngle = rememberSpinningAngle(isPlaying = isPlaying, degreesPerSecond = 34f)
    val tonearmDeg = rememberTonearmAngle(isPlaying = isPlaying)

    Box(
        modifier = Modifier
            .fillMaxWidth(0.90f)
            .aspectRatio(1f)
            .testTag("player_stage_vinyl"),
        contentAlignment = Alignment.Center
    ) {
        // Spinning grooved vinyl record
        Box(
            modifier = Modifier
                .fillMaxSize(0.92f)
                .graphicsLayer { rotationZ = spinAngle }
                .shadow(22.dp, CircleShape)
                .clip(CircleShape)
                .background(Color(0xFF101014)),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val maxR = size.minDimension / 2f
                listOf(0.96f, 0.86f, 0.76f, 0.66f, 0.56f).forEachIndexed { idx, factor ->
                    drawCircle(
                        color = Color.White.copy(alpha = if (idx % 2 == 0) 0.08f else 0.04f),
                        radius = maxR * factor,
                        style = Stroke(width = 1.2.dp.toPx())
                    )
                }
                // Subtle specular sheen arc
                drawArc(
                    brush = Brush.sweepGradient(
                        listOf(
                            Color.Transparent,
                            palette.vibrant.copy(alpha = 0.24f),
                            Color.Transparent,
                            Color.White.copy(alpha = 0.14f),
                            Color.Transparent
                        )
                    ),
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    style = Stroke(width = maxR * 0.26f)
                )
            }

            // Center label artwork
            Box(
                modifier = Modifier
                    .fillMaxSize(0.46f)
                    .clip(CircleShape)
                    .border(2.dp, palette.vibrant.copy(alpha = 0.8f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                CoverImageContent(track = track, modifier = Modifier.fillMaxSize())
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF0E0E12))
                        .border(2.dp, Color.White.copy(alpha = 0.65f), CircleShape)
                )
            }
        }

        // Tonearm overlay anchored top-right
        Canvas(modifier = Modifier.fillMaxSize()) {
            val pivot = Offset(size.width * 0.88f, size.height * 0.12f)
            drawCircle(
                color = Color(0xFFD8D8E0),
                radius = 12.dp.toPx(),
                center = pivot
            )
            rotate(degrees = tonearmDeg, pivot = pivot) {
                val end = Offset(pivot.x - size.width * 0.16f, pivot.y + size.height * 0.42f)
                drawLine(
                    color = Color(0xFFE6E6EC),
                    start = pivot,
                    end = end,
                    strokeWidth = 4.dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawCircle(
                    color = palette.vibrant,
                    radius = 6.dp.toPx(),
                    center = end
                )
            }
        }
    }
}

@Composable
private fun RetroCassetteStage(
    track: MediaTrack,
    isPlaying: Boolean,
    palette: ArtworkPaletteColors
) {
    val reelSpin = rememberSpinningAngle(isPlaying = isPlaying, degreesPerSecond = 82f)

    Box(
        modifier = Modifier
            .fillMaxWidth(0.92f)
            .aspectRatio(1.42f)
            .shadow(20.dp, RoundedCornerShape(24.dp))
            .clip(RoundedCornerShape(24.dp))
            .background(
                Brush.linearGradient(
                    listOf(
                        Color(0xFF1F2028),
                        palette.dominant.copy(alpha = 0.85f),
                        Color(0xFF15161B)
                    )
                )
            )
            .border(1.2.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(24.dp))
            .padding(16.dp)
            .testTag("player_stage_cassette")
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Cassette sticker label with cover thumbnail + title
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color(0xFFF3EFE6).copy(alpha = 0.94f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CoverImageContent(
                        track = track,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(8.dp))
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "SIDE A  •  ${track.title}",
                            style = TabularMonoTextStyle,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF16161A),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = cleanArtistLabel(track),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF4A4A54),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Dual spinning tape reels window
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color(0xFF0C0D12),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(86.dp)
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val leftCenter = Offset(size.width * 0.28f, size.height / 2f)
                    val rightCenter = Offset(size.width * 0.72f, size.height / 2f)
                    val radius = size.minDimension * 0.34f

                    drawRoundRect(
                        color = palette.vibrant.copy(alpha = 0.22f),
                        topLeft = Offset(size.width * 0.36f, size.height * 0.28f),
                        size = Size(size.width * 0.28f, size.height * 0.44f),
                        cornerRadius = CornerRadius(12f, 12f)
                    )

                    listOf(leftCenter, rightCenter).forEach { center ->
                        drawCircle(
                            color = Color(0xFFE4E4EC),
                            radius = radius,
                            center = center,
                            style = Stroke(width = 3.dp.toPx())
                        )
                        for (i in 0 until 6) {
                            val angleRad = Math.toRadians((reelSpin + i * 60f).toDouble())
                            val inner = Offset(
                                center.x + (radius * 0.25f * cos(angleRad)).toFloat(),
                                center.y + (radius * 0.25f * sin(angleRad)).toFloat()
                            )
                            val outer = Offset(
                                center.x + (radius * 0.85f * cos(angleRad)).toFloat(),
                                center.y + (radius * 0.85f * sin(angleRad)).toFloat()
                            )
                            drawLine(
                                color = palette.vibrant,
                                start = inner,
                                end = outer,
                                strokeWidth = 2.5.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                        }
                        drawCircle(color = Color(0xFF1C1D24), radius = radius * 0.28f, center = center)
                    }
                }
            }

            // Bottom trapezoid ridge detail
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                repeat(4) {
                    Box(
                        modifier = Modifier
                            .size(width = 22.dp, height = 6.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.16f))
                    )
                }
            }
        }
    }
}

@Composable
private fun HaloArtworkStage(
    track: MediaTrack,
    isPlaying: Boolean,
    palette: ArtworkPaletteColors,
    scale: Float
) {
    val pulse = rememberHaloPulse(isPlaying = isPlaying)

    Box(
        modifier = Modifier
            .fillMaxWidth(0.90f)
            .aspectRatio(1f)
            .testTag("player_stage_halo"),
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = pulse
                    scaleY = pulse
                }
        ) {
            val r = size.minDimension / 2f
            if (r <= 0f) return@Canvas
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        palette.vibrant.copy(alpha = 0.56f),
                        palette.dominant.copy(alpha = 0.26f),
                        Color.Transparent
                    ),
                    radius = r
                ),
                radius = r
            )
            drawCircle(
                color = palette.vibrant.copy(alpha = 0.72f),
                radius = r * 0.84f,
                style = Stroke(width = 3.dp.toPx())
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize(0.76f)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .shadow(22.dp, CircleShape)
                .clip(CircleShape)
                .border(2.dp, Color.White.copy(alpha = 0.28f), CircleShape)
        ) {
            CoverImageContent(track = track, modifier = Modifier.fillMaxSize())
        }
    }
}

@Composable
private fun MaterialYouArtworkStage(
    track: MediaTrack,
    palette: ArtworkPaletteColors,
    scale: Float
) {
    Surface(
        shape = RoundedCornerShape(32.dp),
        color = palette.dominant.copy(alpha = 0.55f),
        border = BorderStroke(1.5.dp, palette.vibrant.copy(alpha = 0.55f)),
        shadowElevation = 18.dp,
        modifier = Modifier
            .fillMaxWidth(0.88f)
            .aspectRatio(1f)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .testTag("player_stage_material_you")
    ) {
        Box(modifier = Modifier.padding(14.dp)) {
            CoverImageContent(
                track = track,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(22.dp))
            )
        }
    }
}

@Composable
private fun LiquidGlassArtworkStage(
    track: MediaTrack,
    palette: ArtworkPaletteColors,
    scale: Float
) {
    Box(
        modifier = Modifier
            .fillMaxWidth(0.90f)
            .aspectRatio(1f)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(24.dp, RoundedCornerShape(28.dp))
            .clip(RoundedCornerShape(28.dp))
            .background(
                Brush.linearGradient(
                    listOf(
                        Color.White.copy(alpha = 0.20f),
                        palette.vibrant.copy(alpha = 0.16f),
                        Color.White.copy(alpha = 0.06f)
                    )
                )
            )
            .border(1.2.dp, Color.White.copy(alpha = 0.36f), RoundedCornerShape(28.dp))
            .padding(12.dp)
            .testTag("player_stage_liquid_glass")
    ) {
        CoverImageContent(
            track = track,
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(20.dp))
        )
    }
}

@Composable
private fun VideoPreviewStage(
    track: MediaTrack,
    palette: ArtworkPaletteColors,
    onOpenVideoTheater: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth(0.92f)
            .testTag("player_stage_video"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .shadow(18.dp, RoundedCornerShape(22.dp))
                .clip(RoundedCornerShape(22.dp))
                .background(Color.Black)
                .border(1.dp, palette.vibrant.copy(alpha = 0.5f), RoundedCornerShape(22.dp))
                .clickable(onClick = onOpenVideoTheater),
            contentAlignment = Alignment.Center
        ) {
            CoverImageContent(track = track, modifier = Modifier.fillMaxSize())
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.38f))
            )
            Surface(
                shape = CircleShape,
                color = palette.vibrant,
                modifier = Modifier.size(62.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.PlayCircleOutline,
                        contentDescription = "Open dark OLED video theater",
                        tint = palette.onAccent,
                        modifier = Modifier.size(34.dp)
                    )
                }
            }
        }
        Button(
            onClick = onOpenVideoTheater,
            shape = CircleShape
        ) {
            Icon(Icons.Rounded.Videocam, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = if (track.mediaType == MediaType.VIDEO) "Open Dark OLED Video Theater" else "Open Visual Theater",
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
fun PlayerLayoutPickerSheet(
    currentLayout: PlayerLayoutPref,
    onSelectLayout: (PlayerLayoutPref) -> Unit,
    onDismiss: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val haptics = LocalOneCraftHaptics.current

    OpenTuneModalSheet(
        onDismiss = onDismiss,
        modifier = Modifier.testTag("player_layout_picker_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Player Layout",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = cs.onSurface
            )
            Text(
                text = "Switch between 7 expressive OpenTune player stages anytime",
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurfaceVariant
            )

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 4.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(PlayerLayoutPref.entries, key = { it.name }) { layout ->
                    val selected = layout == currentLayout
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = if (selected) cs.primaryContainer.copy(alpha = 0.55f) else cs.surfaceContainerHigh,
                        border = BorderStroke(
                            width = if (selected) 1.4.dp else 0.7.dp,
                            color = if (selected) cs.primary else cs.outlineVariant.copy(alpha = 0.4f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .clickable {
                                haptics.play(GlassFeel.Tick)
                                onSelectLayout(layout)
                                onDismiss()
                            }
                            .testTag("layout_option_${layout.name.lowercase()}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = layoutIcon(layout),
                                contentDescription = null,
                                tint = if (selected) cs.primary else cs.onSurfaceVariant,
                                modifier = Modifier.size(22.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = layout.label,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = cs.onSurface
                                )
                                Text(
                                    text = layout.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = cs.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "Selected",
                                    tint = cs.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun layoutIcon(layout: PlayerLayoutPref): ImageVector = when (layout) {
    PlayerLayoutPref.ARTWORK -> Icons.Rounded.CropSquare
    PlayerLayoutPref.VINYL -> Icons.Rounded.Album
    PlayerLayoutPref.CASSETTE -> Icons.Rounded.Radio
    PlayerLayoutPref.HALO -> Icons.Rounded.AutoAwesome
    PlayerLayoutPref.MATERIAL_YOU -> Icons.Rounded.Palette
    PlayerLayoutPref.LIQUID_GLASS -> Icons.Rounded.LensBlur
    PlayerLayoutPref.VIDEO -> Icons.Rounded.Videocam
}
