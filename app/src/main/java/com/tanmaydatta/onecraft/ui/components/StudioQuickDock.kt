/*
 * OneCraft — Unified Android Media Suite
 * Copyright (C) 2025-2026 Tanmay Datta
 * Expandable + Quick-Action Studio Dock with spring-physics 45° morphing and cascading haptics.
 * Inspired by Artefact (Chethan616/Artefact, GPL-3.0).
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.tanmaydatta.onecraft.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.DeveloperBoard
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.MovieFilter
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Slideshow
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.tanmaydatta.onecraft.ui.theme.GlassFeel
import com.tanmaydatta.onecraft.ui.theme.OpenTuneMotion
import com.tanmaydatta.onecraft.ui.theme.LocalOneCraftHaptics
import com.tanmaydatta.onecraft.ui.theme.glassPressScale
import com.tanmaydatta.onecraft.ui.theme.oneCraftGlassSurface
import com.tanmaydatta.onecraft.ui.theme.isLightScheme
import kotlinx.coroutines.delay

enum class StudioToolId(
    val id: String,
    val label: String,
    val shortDescription: String,
    val icon: ImageVector,
    val accentColor: Color
) {
    DOWNLOAD_URL(
        id = "download",
        label = "Download URL",
        shortDescription = "yt-dlp & NewPipe format picker & cover embed",
        icon = Icons.Rounded.Download,
        accentColor = Color(0xFFF59E0B)
    ),
    QUICK_SCAN(
        id = "scan_doc",
        label = "Quick Scan",
        shortDescription = "ML Kit document scanner, ID cards & OCR",
        icon = Icons.Rounded.DocumentScanner,
        accentColor = Color(0xFF7C3AED)
    ),
    NEW_DOCUMENT_PDF(
        id = "document",
        label = "PdfCraft Studio",
        shortDescription = "PDF reader, OCR, annotator & page manager",
        icon = Icons.Rounded.PictureAsPdf,
        accentColor = Color(0xFFE11D48)
    ),
    WORDCRAFT_DOCS(
        id = "word",
        label = "WordCraft Docs",
        shortDescription = "Offline DOCX / Markdown writer & PDF export",
        icon = Icons.Rounded.Description,
        accentColor = Color(0xFF2563EB)
    ),
    NOTECRAFT_NOTES(
        id = "note",
        label = "NoteCraft Notes",
        shortDescription = "Offline OneNote notebooks, ink & voice memos",
        icon = Icons.Rounded.EditNote,
        accentColor = Color(0xFF9333EA)
    ),
    GRIDCRAFT_SHEET(
        id = "gridcraft",
        label = "GridCraft Sheets",
        shortDescription = "XLSX / CSV spreadsheet, formulas & charts",
        icon = Icons.Rounded.GridOn,
        accentColor = Color(0xFF10B981)
    ),
    DECKCRAFT_SLIDES(
        id = "deckcraft",
        label = "DeckCraft Slides",
        shortDescription = "PPTX slide builder, presenter & PDF export",
        icon = Icons.Rounded.Slideshow,
        accentColor = Color(0xFFEA580C)
    ),
    VIDEO_CONVERTER(
        id = "video_convert",
        label = "Video Converter",
        shortDescription = "Offline MP4 / MKV / WebM • H.264 / HEVC / AV1 / VP9",
        icon = Icons.Rounded.MovieFilter,
        accentColor = Color(0xFF0EA5E9)
    ),
    EXTRACT_AUDIO(
        id = "audio",
        label = "Extract Audio",
        shortDescription = "Opus / FLAC / M4A / MP3 audio converter",
        icon = Icons.Rounded.AudioFile,
        accentColor = Color(0xFF14B8A6)
    ),
    EQUALIZER(
        id = "eq",
        label = "Tone Pad EQ",
        shortDescription = "13×9 2D Tone Matrix, Bass & Surround",
        icon = Icons.Rounded.GraphicEq,
        accentColor = Color(0xFF8B5CF6)
    ),
    CODEC_RADAR(
        id = "codecs",
        label = "Codec Radar",
        shortDescription = "Hardware AV1 / VP9 / HEVC / Opus check",
        icon = Icons.Rounded.DeveloperBoard,
        accentColor = Color(0xFF3B82F6)
    ),
    SCAN_MEDIA(
        id = "scan",
        label = "Scan Local Media",
        shortDescription = "Refresh device MediaStore vault",
        icon = Icons.Rounded.Refresh,
        accentColor = Color(0xFF06B6D4)
    );

    companion object {
        fun resolvePinned(pinnedIds: List<String>): List<StudioToolId> {
            val mapped = pinnedIds.mapNotNull { key -> entries.find { it.id == key } }.distinct()
            return if (mapped.isEmpty()) {
                listOf(DOWNLOAD_URL, QUICK_SCAN, NEW_DOCUMENT_PDF, WORDCRAFT_DOCS, NOTECRAFT_NOTES, GRIDCRAFT_SHEET)
            } else {
                mapped.take(6)
            }
        }
    }
}

/**
 * Floating morphing `+` pill that rotates 45° with spring physics and fans upward into a staggered
 * stack of color-coded Liquid Glass quick-action pills with cascading haptic ticks.
 */
@Composable
fun ExpandableStudioQuickDock(
    pinnedToolIds: List<String>,
    onTriggerTool: (StudioToolId) -> Unit,
    onOpenCustomizeDock: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalOneCraftHaptics.current
    val isLight = MaterialTheme.colorScheme.isLightScheme()
    var expanded by rememberSaveable { mutableStateOf(false) }

    val activeTools = remember(pinnedToolIds) {
        StudioToolId.resolvePinned(pinnedToolIds)
    }

    val rotation by animateFloatAsState(
        targetValue = if (expanded) 45f else 0f,
        animationSpec = OpenTuneMotion.floatSpring(),
        label = "studio_dock_fab_rotation"
    )

    LaunchedEffect(expanded) {
        if (expanded) {
            haptics.play(GlassFeel.Rise)
            delay(40L)
            haptics.cascade(count = activeTools.size.coerceAtMost(5), feel = GlassFeel.Tick, stepDelayMs = 26L)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Soft dismiss scrim when expanded
        AnimatedVisibility(
            visible = expanded,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = if (isLight) 0.22f else 0.48f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        haptics.play(GlassFeel.Fall)
                        expanded = false
                    }
            )
        }

        Column(
            modifier = modifier,
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Staggered vertical stack of quick-action pills
            activeTools.forEachIndexed { index, tool ->
                val reverseOrder = activeTools.lastIndex - index
                AnimatedVisibility(
                    visible = expanded,
                    enter = fadeIn() +
                        slideInVertically(
                            animationSpec = OpenTuneMotion.offsetSpring(
                                stiffnessMultiplier = (1.15f - reverseOrder * 0.08f).coerceAtLeast(0.75f)
                            ),
                            initialOffsetY = { (it * (reverseOrder + 1) * 0.45f).toInt() }
                        ) +
                        scaleIn(
                            animationSpec = OpenTuneMotion.floatSpring(),
                            initialScale = 0.82f
                        ),
                    exit = fadeOut() +
                        slideOutVertically(targetOffsetY = { it / 2 }) +
                        scaleOut(targetScale = 0.85f)
                ) {
                    StudioQuickActionPill(
                        label = tool.label,
                        icon = tool.icon,
                        accentColor = tool.accentColor,
                        onClick = {
                            haptics.play(GlassFeel.Confirm)
                            expanded = false
                            onTriggerTool(tool)
                        },
                        testTag = "studio_dock_action_${tool.id}"
                    )
                }
            }

            // Customize Dock mini-pill when expanded
            AnimatedVisibility(
                visible = expanded,
                enter = fadeIn() + scaleIn(animationSpec = OpenTuneMotion.floatSpring(), initialScale = 0.85f),
                exit = fadeOut() + scaleOut(targetScale = 0.85f)
            ) {
                Box(
                    modifier = Modifier
                        .glassPressScale(pressedScale = 0.93f, feelOnPress = null)
                        .oneCraftGlassSurface(
                            shape = CircleShape,
                            elevated = true,
                            shadowElevation = 6.dp
                        )
                        .clickable {
                            haptics.play(GlassFeel.Tap)
                            expanded = false
                            onOpenCustomizeDock()
                        }
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                        .testTag("studio_dock_customize_btn")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = "Customize dock",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Customize Dock",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            // Primary Morphing + Glass Pill Button
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .glassPressScale(pressedScale = 0.90f, feelOnPress = null)
                    .oneCraftGlassSurface(
                        shape = RoundedCornerShape(20.dp),
                        elevated = true,
                        backdropTint = if (expanded) MaterialTheme.colorScheme.surfaceContainerHighest else MaterialTheme.colorScheme.primary.copy(alpha = 0.22f),
                        shadowElevation = 12.dp
                    )
                    .clickable {
                        if (expanded) {
                            haptics.play(GlassFeel.Fall)
                        }
                        expanded = !expanded
                    }
                    .testTag("studio_quick_dock_fab"),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(
                            if (expanded) {
                                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f)
                            } else {
                                MaterialTheme.colorScheme.primary
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = if (expanded) "Close Studio Quick Dock" else "Open Studio Quick Dock",
                        tint = if (expanded) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier
                            .size(24.dp)
                            .graphicsLayer { rotationZ = rotation }
                    )
                }
            }
        }
    }
}

@Composable
private fun StudioQuickActionPill(
    label: String,
    icon: ImageVector,
    accentColor: Color,
    onClick: () -> Unit,
    testTag: String
) {
    Box(
        modifier = Modifier
            .glassPressScale(pressedScale = 0.93f, feelOnPress = null)
            .oneCraftGlassSurface(
                shape = CircleShape,
                elevated = true,
                backdropTint = accentColor.copy(alpha = 0.14f),
                shadowElevation = 10.dp
            )
            .clickable(onClick = onClick)
            .padding(start = 14.dp, end = 8.dp, top = 7.dp, bottom = 7.dp)
            .testTag(testTag)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.width(10.dp))
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(accentColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
