/*
 * OneCraft — OpenTune Shared Compose UI Components & Floating Navigation
 * Copyright (C) 2025-2026 Tanmay Datta
 * Ported from OpenTune (justshivv/Opentune, GPL-3.0).
 * Preserves Coil VideoFrameDecoder(1000ms) + EmbeddedMediaCoverFetcher and test/accessibility semantics.
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.tanmaydatta.onecraft.ui.component

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import coil.decode.VideoFrameDecoder
import coil.request.ImageRequest
import coil.request.videoFrameMillis
import com.tanmaydatta.onecraft.R
import com.tanmaydatta.onecraft.data.local.SmartMetadataCacheEntity
import com.tanmaydatta.onecraft.data.model.MediaSource
import com.tanmaydatta.onecraft.data.model.MediaTrack
import com.tanmaydatta.onecraft.data.model.MediaType
import com.tanmaydatta.onecraft.ui.OneCraftTab
import com.tanmaydatta.onecraft.ui.theme.GlassFeel
import com.tanmaydatta.onecraft.ui.theme.LocalOneCraftHaptics
import com.tanmaydatta.onecraft.ui.theme.LocalShowTotalDuration
import com.tanmaydatta.onecraft.ui.theme.OpenTuneEmerald
import com.tanmaydatta.onecraft.ui.theme.OpenTuneMotion
import com.tanmaydatta.onecraft.ui.theme.TabularMonoTextStyle
import com.tanmaydatta.onecraft.ui.theme.glassBorderColor
import com.tanmaydatta.onecraft.ui.theme.glassPressScale
import com.tanmaydatta.onecraft.ui.theme.isLightScheme
import com.tanmaydatta.onecraft.ui.theme.oneCraftBackPillColor
import com.tanmaydatta.onecraft.ui.theme.oneCraftDividerColor
import com.tanmaydatta.onecraft.ui.theme.oneCraftGlassSurface
import com.tanmaydatta.onecraft.ui.theme.oneCraftSwitchOffColor
import com.tanmaydatta.onecraft.ui.theme.oneCraftSwitchOnColor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

@Composable
fun rememberSizedImageRequest(
    data: Any?,
    targetSizeDp: Dp = 72.dp
): ImageRequest {
    val context = LocalContext.current
    val px = with(LocalDensity.current) { targetSizeDp.roundToPx().coerceAtLeast(64) }
    return remember(data, px) {
        ImageRequest.Builder(context)
            .data(data)
            .size(px, px)
            .crossfade(true)
            .build()
    }
}

@Composable
fun rememberVideoFrameImageRequest(
    data: Any?,
    targetWidthDp: Dp = 200.dp,
    targetHeightDp: Dp = 112.dp
): ImageRequest {
    val context = LocalContext.current
    val density = LocalDensity.current
    val wPx = with(density) { targetWidthDp.roundToPx().coerceAtLeast(120) }
    val hPx = with(density) { targetHeightDp.roundToPx().coerceAtLeast(90) }
    return remember(data, wPx, hPx) {
        ImageRequest.Builder(context)
            .data(data)
            .size(wPx, hPx)
            .decoderFactory { result, options, _ ->
                VideoFrameDecoder(result.source, options)
            }
            .videoFrameMillis(1000L)
            .allowHardware(false)
            .crossfade(true)
            .build()
    }
}

@Composable
fun safeDrawableResId(resId: Int?): Int? {
    if (resId == null || resId == 0) return null
    val context = LocalContext.current
    return remember(resId) {
        runCatching {
            val typeName = context.resources.getResourceTypeName(resId)
            if (typeName == "drawable") resId else null
        }.getOrNull()
    }
}

fun formatDuration(ms: Long): String {
    if (ms <= 0L) return "0:00"
    val totalSeconds = ms / 1000L
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return if (hours > 0) {
        String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.US, "%d:%02d", minutes, seconds)
    }
}

fun formatPlayCount(count: Int): String = when {
    count >= 1_000_000 -> String.format(Locale.US, "%.1fM plays", count / 1_000_000f)
    count >= 1_000 -> String.format(Locale.US, "%.1fK plays", count / 1_000f)
    count == 1 -> "1 play"
    else -> "$count plays"
}

fun cleanArtistLabel(track: MediaTrack): String {
    val raw = track.artist.trim()
    val missing = raw.isBlank() ||
        raw.equals("<unknown>", ignoreCase = true) ||
        raw.equals("Unknown Artist", ignoreCase = true)
    if (!missing) return raw
    val title = track.title.trim()
    if (title.contains(" - ")) {
        val candidate = title.substringBefore(" - ")
            .replace(Regex("""^(?i)(spotidown\.app|ytmp3|y2mate)\s*[-_]\s*"""), "")
            .trim()
        if (candidate.isNotBlank()) return candidate
    }
    return if (track.mediaType == MediaType.VIDEO) "Local Video" else "Local Audio"
}

fun formatBytes(bytes: Long): String {
    if (bytes <= 0L) return "0 B"
    val kb = bytes / 1024.0
    val mb = kb / 1024.0
    val gb = mb / 1024.0
    return when {
        gb >= 1.0 -> String.format(Locale.US, "%.2f GB", gb)
        mb >= 1.0 -> String.format(Locale.US, "%.1f MB", mb)
        kb >= 1.0 -> String.format(Locale.US, "%.0f KB", kb)
        else -> "$bytes B"
    }
}

fun formatTrackQualityBadge(track: MediaTrack): String {
    val mime = track.mimeType.lowercase()
    val uri = track.uriString.lowercase()
    val codec = track.formatBadges.firstOrNull() ?: when {
        mime.contains("flac") || uri.endsWith(".flac") -> "FLAC"
        mime.contains("alac") -> "ALAC"
        mime.contains("opus") || uri.endsWith(".opus") -> "OPUS"
        mime.contains("aac") || mime.contains("mp4a") || uri.endsWith(".m4a") -> "AAC"
        mime.contains("mpeg") || mime.contains("mp3") || uri.endsWith(".mp3") -> "MP3"
        mime.contains("av1") || mime.contains("av01") -> "AV1"
        mime.contains("hevc") || mime.contains("h265") -> "HEVC"
        mime.contains("vp9") -> "VP9"
        mime.contains("wav") || uri.endsWith(".wav") -> "PCM"
        mime.contains("mp4") || mime.contains("video") -> "MP4"
        else -> if (track.mediaType == MediaType.VIDEO) "VIDEO" else "AUDIO"
    }
    val estKbps = if (track.sizeBytes > 0L && track.durationMs > 1000L) {
        "${((track.sizeBytes * 8L) / track.durationMs).coerceIn(64L, 2800L)} kbps"
    } else ""
    val sr = if (codec == "FLAC" || codec == "PCM") "48 kHz" else "44.1 kHz"
    return listOf(codec, estKbps, sr).filter { it.isNotBlank() }.joinToString(" • ")
}

fun groupedCardShape(index: Int, totalCount: Int): Shape {
    if (totalCount <= 1) return RoundedCornerShape(20.dp)
    return when (index) {
        0 -> RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomStart = 6.dp, bottomEnd = 6.dp)
        totalCount - 1 -> RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp, bottomStart = 20.dp, bottomEnd = 20.dp)
        else -> RoundedCornerShape(6.dp)
    }
}

@Composable
fun OneCraftBrandBadge(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        shape = CircleShape,
        color = cs.primaryContainer.copy(alpha = 0.7f),
        border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.25f)),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .glassPressScale(pressedScale = 0.94f)
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .testTag("onecraft_brand_badge")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_onecraft_logo),
                contentDescription = "OneCraft logo",
                tint = cs.onPrimaryContainer,
                modifier = Modifier.size(22.dp)
            )
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = cs.onPrimaryContainer
            )
        }
    }
}

@Composable
fun OneCraftBrandEmblem(
    modifier: Modifier = Modifier,
    size: Dp = 32.dp,
    tint: Color = MaterialTheme.colorScheme.onBackground
) {
    Icon(
        painter = painterResource(id = R.drawable.ic_onecraft_logo),
        contentDescription = "OneCraft",
        tint = tint,
        modifier = modifier.size(size)
    )
}

@Composable
fun OneCraftGlassIconPill(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    badgeCount: Int = 0,
    showDot: Boolean = false,
    tint: Color = MaterialTheme.colorScheme.onSurface
) {
    val haptics = LocalOneCraftHaptics.current
    Box(
        modifier = modifier.minimumInteractiveComponentSize(),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = CircleShape,
            color = Color.Transparent,
            modifier = Modifier
                .size(44.dp)
                .glassPressScale(pressedScale = 0.90f, feelOnPress = null)
                .oneCraftGlassSurface(shape = CircleShape, elevated = false, shadowElevation = 4.dp)
                .clickable {
                    haptics.play(GlassFeel.Tap)
                    onClick()
                }
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = contentDescription,
                    tint = tint,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        if (badgeCount > 0) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 2.dp, end = 2.dp)
            ) {
                Text(
                    text = if (badgeCount > 99) "99+" else badgeCount.toString(),
                    style = TabularMonoTextStyle.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                )
            }
        } else if (showDot) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 5.dp, end = 5.dp)
                    .size(9.dp)
                    .clip(CircleShape)
                    .background(OpenTuneEmerald)
            )
        }
    }
}

@Composable
fun OneCraftBackButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = "back_button"
) {
    val haptics = LocalOneCraftHaptics.current
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.oneCraftBackPillColor(),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .glassPressScale(pressedScale = 0.90f, feelOnPress = null)
            .clip(CircleShape)
            .clickable {
                haptics.play(GlassFeel.Tick)
                onClick()
            }
            .testTag(testTag)
    ) {
        Box(
            modifier = Modifier.size(44.dp),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = "Navigate back",
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
fun OneCraftSubScreenHeader(
    title: String,
    subtitle: String? = null,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    backTestTag: String = "subscreen_back_btn",
    trailing: (@Composable RowScope.() -> Unit)? = null,
    trailingTopContent: (@Composable () -> Unit)? = null
) {
    Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = modifier.fillMaxWidth()
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OneCraftBackButton(onClick = onBack, testTag = backTestTag)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (trailing != null || trailingTopContent != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        trailing?.invoke(this)
                        trailingTopContent?.invoke()
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.oneCraftDividerColor())
        }
    }
}

@Composable
fun OneCraftSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    testTag: String? = null
) {
    val haptics = LocalOneCraftHaptics.current
    val trackColor by animateColorAsState(
        targetValue = if (checked) MaterialTheme.colorScheme.oneCraftSwitchOnColor() else MaterialTheme.colorScheme.oneCraftSwitchOffColor(),
        animationSpec = tween(180),
        label = "switch_track"
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 22.dp else 2.dp,
        animationSpec = OpenTuneMotion.floatSpring(stiffnessMultiplier = 1.2f).let {
            tween(180)
        },
        label = "switch_thumb"
    )

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .clip(CircleShape)
            .clickable(enabled = enabled) {
                haptics.play(if (!checked) GlassFeel.Confirm else GlassFeel.Tick)
                onCheckedChange(!checked)
            }
            .padding(vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(width = 50.dp, height = 30.dp)
                .clip(CircleShape)
                .background(if (enabled) trackColor else trackColor.copy(alpha = 0.45f)),
            contentAlignment = Alignment.CenterStart
        ) {
            Box(
                modifier = Modifier
                    .padding(start = thumbOffset)
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(Color.White)
            )
        }
    }
}

@Composable
fun <T> OneCraftSegmentedPill(
    options: List<T>,
    selectedOption: T,
    onSelect: (T) -> Unit,
    labelOf: (T) -> String,
    modifier: Modifier = Modifier,
    testTagPrefix: String? = null
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = cs.surfaceContainerHigh,
        border = BorderStroke(0.8.dp, cs.outlineVariant.copy(alpha = 0.6f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            options.forEachIndexed { idx, opt ->
                val selected = opt == selectedOption
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (selected) cs.primary else Color.Transparent,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onSelect(opt) }
                        .then(
                            if (testTagPrefix != null) Modifier.testTag("${testTagPrefix}_$idx") else Modifier
                        )
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = labelOf(opt),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) cs.onPrimary else cs.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun OneCraftSegmentedPill(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    testTagPrefix: String? = null
) {
    OneCraftSegmentedPill(
        options = options.indices.toList(),
        selectedOption = selectedIndex.coerceIn(0, (options.size - 1).coerceAtLeast(0)),
        onSelect = onSelect,
        labelOf = { idx -> options.getOrElse(idx) { "" } },
        modifier = modifier,
        testTagPrefix = testTagPrefix
    )
}

@Composable
fun OneCraftThickSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    steps: Int = 0,
    onValueChangeFinished: (() -> Unit)? = null,
    activeColor: Color = MaterialTheme.colorScheme.primary
) {
    Slider(
        value = value,
        onValueChange = onValueChange,
        onValueChangeFinished = onValueChangeFinished,
        valueRange = valueRange,
        steps = steps,
        colors = SliderDefaults.colors(
            thumbColor = activeColor,
            activeTrackColor = activeColor,
            inactiveTrackColor = activeColor.copy(alpha = 0.22f)
        ),
        modifier = modifier.fillMaxWidth()
    )
}

@Composable
fun OpenTuneSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        shape = CircleShape,
        color = cs.surfaceContainerHigh,
        border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.65f)),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 50.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = "Search",
                tint = cs.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
            Box(modifier = Modifier.weight(1f)) {
                if (query.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = MaterialTheme.typography.bodyMedium,
                        color = cs.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = cs.onSurface),
                    cursorBrush = SolidColor(cs.primary),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (query.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(cs.surfaceContainerHighest)
                        .clickable { onQueryChange("") },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Clear search",
                        tint = cs.onSurface,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            trailing?.invoke()
        }
    }
}

@Composable
fun OpenTuneFilterChipRow(
    items: List<String>,
    selectedItem: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items.forEach { item ->
            val selected = item == selectedItem
            FilterChip(
                selected = selected,
                onClick = { onSelect(item) },
                label = {
                    Text(
                        text = item,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                    )
                },
                shape = CircleShape,
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                ),
                modifier = Modifier.minimumInteractiveComponentSize()
            )
        }
    }
}

@Composable
fun TrackArtwork(
    track: MediaTrack,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(14.dp),
    sizeDp: Dp = 56.dp,
    cornerRadius: Dp? = null,
    @Suppress("UNUSED_PARAMETER") decodeSizePx: Int = 0,
    @Suppress("UNUSED_PARAMETER") showVideoBadge: Boolean = false
) {
    val cs = MaterialTheme.colorScheme
    val effectiveShape = cornerRadius?.let { RoundedCornerShape(it) } ?: shape
    val safeResId = safeDrawableResId(track.artworkResId)
    val modelData: Any? = remember(track.artworkUriString, track.uriString, track.mediaType, safeResId) {
        when {
            !track.artworkUriString.isNullOrBlank() -> track.artworkUriString
            track.mediaType == MediaType.VIDEO && track.uriString.isNotBlank() -> track.uriString
            track.mediaType == MediaType.AUDIO && track.uriString.isNotBlank() -> track.uriString
            safeResId != null -> safeResId
            else -> null
        }
    }

    val request = if (track.mediaType == MediaType.VIDEO && track.artworkUriString.isNullOrBlank()) {
        rememberVideoFrameImageRequest(modelData, targetWidthDp = sizeDp * 1.4f, targetHeightDp = sizeDp)
    } else {
        rememberSizedImageRequest(modelData, targetSizeDp = sizeDp)
    }

    Box(
        modifier = modifier
            .size(sizeDp)
            .clip(effectiveShape)
            .background(
                Brush.linearGradient(
                    listOf(
                        cs.primaryContainer.copy(alpha = 0.65f),
                        cs.surfaceContainerHigh
                    )
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        if (modelData != null) {
            SubcomposeAsyncImage(
                model = request,
                contentDescription = "${track.title} artwork",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
                error = {
                    FallbackArtworkIcon(track = track, tint = cs.onPrimaryContainer.copy(alpha = 0.72f))
                },
                loading = {
                    FallbackArtworkIcon(track = track, tint = cs.onPrimaryContainer.copy(alpha = 0.55f))
                }
            )
        } else {
            FallbackArtworkIcon(track = track, tint = cs.onPrimaryContainer.copy(alpha = 0.75f))
        }
    }
}

@Composable
private fun FallbackArtworkIcon(track: MediaTrack, tint: Color) {
    Icon(
        imageVector = when (track.mediaType) {
            MediaType.VIDEO -> Icons.Rounded.Videocam
            MediaType.AUDIO -> Icons.Rounded.MusicNote
        },
        contentDescription = null,
        tint = tint,
        modifier = Modifier.size(24.dp)
    )
}

@Composable
fun SmartSourceAvatar(
    track: MediaTrack,
    smartMetadata: SmartMetadataCacheEntity? = null,
    size: Dp = 36.dp,
    darkSurface: Boolean = false
) {
    val cs = MaterialTheme.colorScheme
    val bgColor = if (darkSurface) Color(0xFF272727) else cs.primaryContainer
    val fgColor = if (darkSurface) Color(0xFFF1F1F1) else cs.onPrimaryContainer
    val avatarUrl = smartMetadata?.channelAvatarUrl?.takeIf { it.isNotBlank() }

    Surface(
        shape = CircleShape,
        color = bgColor,
        modifier = Modifier.size(size)
    ) {
        if (avatarUrl != null) {
            SubcomposeAsyncImage(
                model = rememberSizedImageRequest(avatarUrl, targetSizeDp = size),
                contentDescription = cleanArtistLabel(track),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
                error = {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = cleanArtistLabel(track).firstOrNull()?.uppercase() ?: "V",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = fgColor
                        )
                    }
                }
            )
        } else {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = cleanArtistLabel(track).firstOrNull()?.uppercase() ?: "V",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = fgColor
                )
            }
        }
    }
}

@Composable
fun BoxyMusicSquareCard(
    track: MediaTrack,
    isCurrent: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (isCurrent) cs.primaryContainer.copy(alpha = 0.45f) else cs.surfaceContainerLow,
        border = BorderStroke(
            width = if (isCurrent) 1.5.dp else 0.8.dp,
            color = if (isCurrent) cs.primary else cs.outlineVariant.copy(alpha = 0.45f)
        ),
        modifier = modifier
            .width(152.dp)
            .glassPressScale(pressedScale = 0.96f)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag("music_square_card_${track.id}")
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(132.dp)
                    .clip(RoundedCornerShape(14.dp))
            ) {
                TrackArtwork(
                    track = track,
                    shape = RoundedCornerShape(14.dp),
                    sizeDp = 140.dp,
                    modifier = Modifier.fillMaxSize()
                )
                if (isCurrent) {
                    Surface(
                        shape = CircleShape,
                        color = cs.primary,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(6.dp)
                            .size(28.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.GraphicEq,
                                contentDescription = "Now playing",
                                tint = cs.onPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = track.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = if (isCurrent) cs.primary else cs.onSurface
            )
            Text(
                text = cleanArtistLabel(track),
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun YouTubeStyleVideoCard(
    video: MediaTrack,
    isCurrent: Boolean,
    smartMetadata: SmartMetadataCacheEntity? = null,
    onClick: () -> Unit,
    onPlayNext: (() -> Unit)? = null,
    onAddToPlaylist: (() -> Unit)? = null,
    onConvertOrExtract: (() -> Unit)? = null,
    onShare: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null,
    onShowInfo: (() -> Unit)? = null,
    onFetchEmbedPoster: (() -> Unit)? = null,
    darkSurface: Boolean = false,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    var menuExpanded by remember { mutableStateOf(false) }

    val cardBg = when {
        darkSurface && isCurrent -> Color(0xFF242429)
        darkSurface -> Color(0xFF181818)
        isCurrent -> cs.primaryContainer.copy(alpha = 0.28f)
        else -> cs.surfaceContainerLow
    }
    val cardBorderColor = when {
        darkSurface && isCurrent -> cs.primary
        darkSurface -> Color.White.copy(alpha = 0.08f)
        isCurrent -> cs.primary
        else -> cs.outlineVariant.copy(alpha = 0.45f)
    }
    val titleColor = when {
        isCurrent -> cs.primary
        darkSurface -> Color(0xFFF1F1F1)
        else -> cs.onSurface
    }
    val subtitleColor = if (darkSurface) Color(0xFFAAAAAA) else cs.onSurfaceVariant
    val avatarBg = if (darkSurface) Color(0xFF272727) else cs.primaryContainer
    val avatarFg = if (darkSurface) Color(0xFFF1F1F1) else cs.onPrimaryContainer

    val thumbData: Any? = remember(video.artworkUriString, video.uriString, smartMetadata?.posterUrl) {
        when {
            !video.artworkUriString.isNullOrBlank() -> video.artworkUriString
            !smartMetadata?.posterUrl.isNullOrBlank() -> smartMetadata?.posterUrl
            else -> video.uriString
        }
    }
    val thumbReq = rememberVideoFrameImageRequest(thumbData, targetWidthDp = 340.dp, targetHeightDp = 190.dp)

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = cardBg,
        border = BorderStroke(
            width = if (isCurrent) 1.2.dp else 0.8.dp,
            color = cardBorderColor
        ),
        modifier = modifier
            .fillMaxWidth()
            .glassPressScale(pressedScale = 0.98f)
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .testTag("youtube_video_card_${video.id}")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(194.dp)
                    .background(if (darkSurface) Color(0xFF121212) else cs.surfaceContainerHigh)
            ) {
                SubcomposeAsyncImage(
                    model = thumbReq,
                    contentDescription = "${video.title} preview",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                    error = {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Videocam,
                                contentDescription = null,
                                tint = subtitleColor,
                                modifier = Modifier.size(38.dp)
                            )
                        }
                    }
                )
                // Duration pill
                if (video.durationMs > 0L) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color.Black.copy(alpha = 0.78f),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(10.dp)
                    ) {
                        Text(
                            text = formatDuration(video.durationMs),
                            style = TabularMonoTextStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.SemiBold),
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                // Source pill
                if (video.source != MediaSource.LOCAL) {
                    Surface(
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.72f),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(10.dp)
                    ) {
                        Text(
                            text = video.source.name.lowercase().replaceFirstChar { it.uppercase() },
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 4.dp, top = 10.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Channel / source avatar (locked strictly to actual video artist/uploader, never Wikipedia)
                Surface(
                    shape = CircleShape,
                    color = avatarBg,
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = cleanArtistLabel(video).firstOrNull()?.uppercase() ?: "V",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = avatarFg
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = video.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = titleColor,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = listOfNotNull(
                            cleanArtistLabel(video),
                            if (video.playCount > 0) formatPlayCount(video.playCount) else null,
                            if (video.sizeBytes > 0L) formatBytes(video.sizeBytes) else null
                        ).joinToString(" • "),
                        style = MaterialTheme.typography.bodySmall,
                        color = subtitleColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Box {
                    IconButton(onClick = { menuExpanded = true }) {
                        Icon(
                            imageVector = Icons.Rounded.MoreVert,
                            contentDescription = "Video options",
                            tint = cs.onSurfaceVariant
                        )
                    }
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false }
                    ) {
                        onPlayNext?.let {
                            DropdownMenuItem(
                                text = { Text("Play next") },
                                leadingIcon = { Icon(Icons.AutoMirrored.Rounded.QueueMusic, null) },
                                onClick = { menuExpanded = false; it() }
                            )
                        }
                        onAddToPlaylist?.let {
                            DropdownMenuItem(
                                text = { Text("Add to playlist") },
                                leadingIcon = { Icon(Icons.AutoMirrored.Rounded.PlaylistAdd, null) },
                                onClick = { menuExpanded = false; it() }
                            )
                        }
                        onConvertOrExtract?.let {
                            DropdownMenuItem(
                                text = { Text("Convert / Extract audio") },
                                leadingIcon = { Icon(Icons.Rounded.Compress, null) },
                                onClick = { menuExpanded = false; it() }
                            )
                        }
                        onFetchEmbedPoster?.let {
                            DropdownMenuItem(
                                text = { Text("Fetch & embed poster") },
                                leadingIcon = { Icon(Icons.Rounded.Image, null) },
                                onClick = { menuExpanded = false; it() }
                            )
                        }
                        onShowInfo?.let {
                            DropdownMenuItem(
                                text = { Text("Media details") },
                                leadingIcon = { Icon(Icons.Rounded.Info, null) },
                                onClick = { menuExpanded = false; it() }
                            )
                        }
                        onShare?.let {
                            DropdownMenuItem(
                                text = { Text("Share") },
                                leadingIcon = { Icon(Icons.Rounded.Share, null) },
                                onClick = { menuExpanded = false; it() }
                            )
                        }
                        onDelete?.let {
                            DropdownMenuItem(
                                text = { Text("Remove from library", color = cs.error) },
                                leadingIcon = { Icon(Icons.Rounded.DeleteOutline, null, tint = cs.error) },
                                onClick = { menuExpanded = false; it() }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SectionHeaderWithPlayAll(
    title: String,
    subtitle: String? = null,
    onPlayAll: (() -> Unit)? = null,
    playAllLabel: String = stringResource(R.string.play_all),
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (onPlayAll != null) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(CircleShape)
                    .clickable(onClick = onPlayAll)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = playAllLabel,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }
    }
}

fun LazyListScope.groupedTrackItems(
    tracks: List<MediaTrack>,
    currentTrackId: String?,
    onPlayTrack: (MediaTrack) -> Unit,
    onPlayNext: ((MediaTrack) -> Unit)? = null,
    onAddToPlaylist: ((MediaTrack) -> Unit)? = null,
    onToggleLike: ((MediaTrack) -> Unit)? = null,
    onConvertOrExtract: ((MediaTrack) -> Unit)? = null,
    onShare: ((MediaTrack) -> Unit)? = null,
    onDelete: ((MediaTrack) -> Unit)? = null,
    onShowInfo: ((MediaTrack) -> Unit)? = null
) {
    itemsIndexed(
        items = tracks,
        key = { idx, t -> "${t.id}_$idx" }
    ) { index, track ->
        GroupedTrackRow(
            track = track,
            isCurrent = track.id == currentTrackId,
            shape = groupedCardShape(index, tracks.size),
            showDivider = index < tracks.lastIndex,
            onClick = { onPlayTrack(track) },
            onPlayNext = onPlayNext?.let { { it(track) } },
            onAddToPlaylist = onAddToPlaylist?.let { { it(track) } },
            onToggleLike = onToggleLike?.let { { it(track) } },
            onConvertOrExtract = onConvertOrExtract?.let { { it(track) } },
            onShare = onShare?.let { { it(track) } },
            onDelete = onDelete?.let { { it(track) } },
            onShowInfo = onShowInfo?.let { { it(track) } }
        )
    }
}

fun LazyListScope.groupedTrackItems(
    tracks: List<MediaTrack>,
    queueContext: List<MediaTrack>,
    currentTrackId: String?,
    keyPrefix: String,
    onPlayTrack: (MediaTrack, List<MediaTrack>) -> Unit,
    onPlayNext: ((MediaTrack) -> Unit)? = null,
    onAddToPlaylist: ((MediaTrack) -> Unit)? = null,
    onToggleLike: ((MediaTrack) -> Unit)? = null,
    onConvertOrExtract: ((MediaTrack) -> Unit)? = null,
    onShowSongInfo: ((MediaTrack) -> Unit)? = null,
    onRemoveTrack: ((MediaTrack) -> Unit)? = null,
    onShare: ((MediaTrack) -> Unit)? = null
) {
    itemsIndexed(
        items = tracks,
        key = { idx, t -> "${keyPrefix}_${t.id}_$idx" }
    ) { index, track ->
        GroupedTrackRow(
            track = track,
            isCurrent = track.id == currentTrackId,
            shape = groupedCardShape(index, tracks.size),
            showDivider = index < tracks.lastIndex,
            onClick = { onPlayTrack(track, queueContext) },
            onPlayNext = onPlayNext?.let { { it(track) } },
            onAddToPlaylist = onAddToPlaylist?.let { { it(track) } },
            onToggleLike = onToggleLike?.let { { it(track) } },
            onConvertOrExtract = onConvertOrExtract?.let { { it(track) } },
            onShare = onShare?.let { { it(track) } },
            onDelete = onRemoveTrack?.let { { it(track) } },
            onShowInfo = onShowSongInfo?.let { { it(track) } }
        )
    }
}

@Composable
fun OneCraftGradientTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    startColor: Color,
    endColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = Color.Transparent,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .glassPressScale(pressedScale = 0.96f)
            .clip(RoundedCornerShape(20.dp))
            .background(Brush.linearGradient(listOf(startColor, endColor)))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.22f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
            }
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.85f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun GroupedTrackRow(
    track: MediaTrack,
    isCurrent: Boolean,
    shape: Shape = RoundedCornerShape(16.dp),
    showDivider: Boolean = false,
    onClick: () -> Unit,
    onPlayNext: (() -> Unit)? = null,
    onAddToPlaylist: (() -> Unit)? = null,
    onToggleLike: (() -> Unit)? = null,
    onConvertOrExtract: (() -> Unit)? = null,
    onShare: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null,
    onShowInfo: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val showTotalDuration = LocalShowTotalDuration.current
    var menuExpanded by remember { mutableStateOf(false) }

    Column(modifier = modifier.padding(horizontal = 16.dp)) {
        Surface(
            shape = shape,
            color = if (isCurrent) cs.primaryContainer.copy(alpha = 0.42f) else cs.surfaceContainerLow,
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .clickable(onClick = onClick)
                .testTag("track_row_${track.id}")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                TrackArtwork(
                    track = track,
                    shape = RoundedCornerShape(12.dp),
                    sizeDp = 50.dp
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track.title,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.SemiBold,
                        color = if (isCurrent) cs.primary else cs.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val metaText = listOfNotNull(
                        cleanArtistLabel(track),
                        if (track.durationMs > 0L && (showTotalDuration || track.mediaType == MediaType.VIDEO)) {
                            formatDuration(track.durationMs)
                        } else null
                    ).joinToString(" • ")
                    Text(
                        text = metaText,
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (onToggleLike != null) {
                    IconButton(onClick = onToggleLike) {
                        Icon(
                            imageVector = if (track.isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = "Toggle favorite",
                            tint = if (track.isLiked) cs.primary else cs.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Box {
                    IconButton(onClick = { menuExpanded = true }) {
                        Icon(
                            imageVector = Icons.Rounded.MoreVert,
                            contentDescription = "Track options",
                            tint = cs.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false }
                    ) {
                        onPlayNext?.let {
                            DropdownMenuItem(
                                text = { Text("Play next") },
                                leadingIcon = { Icon(Icons.AutoMirrored.Rounded.QueueMusic, null) },
                                onClick = { menuExpanded = false; it() }
                            )
                        }
                        onAddToPlaylist?.let {
                            DropdownMenuItem(
                                text = { Text("Add to playlist") },
                                leadingIcon = { Icon(Icons.AutoMirrored.Rounded.PlaylistAdd, null) },
                                onClick = { menuExpanded = false; it() }
                            )
                        }
                        onConvertOrExtract?.let {
                            DropdownMenuItem(
                                text = { Text("Convert / Extract audio") },
                                leadingIcon = { Icon(Icons.Rounded.Compress, null) },
                                onClick = { menuExpanded = false; it() }
                            )
                        }
                        onShowInfo?.let {
                            DropdownMenuItem(
                                text = { Text("Song info & Tag Editor") },
                                leadingIcon = { Icon(Icons.Rounded.Info, null) },
                                onClick = { menuExpanded = false; it() }
                            )
                        }
                        onShare?.let {
                            DropdownMenuItem(
                                text = { Text("Share") },
                                leadingIcon = { Icon(Icons.Rounded.Share, null) },
                                onClick = { menuExpanded = false; it() }
                            )
                        }
                        onDelete?.let {
                            DropdownMenuItem(
                                text = { Text("Delete from library", color = cs.error) },
                                leadingIcon = { Icon(Icons.Rounded.DeleteOutline, null, tint = cs.error) },
                                onClick = { menuExpanded = false; it() }
                            )
                        }
                    }
                }
            }
        }
        if (showDivider) {
            Spacer(modifier = Modifier.height(2.dp))
        }
    }
}

@Composable
fun OneCraftQuickAccessCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = cs.surfaceContainerLow,
        border = BorderStroke(0.8.dp, cs.outlineVariant.copy(alpha = 0.5f)),
        modifier = modifier
            .glassPressScale(pressedScale = 0.96f)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accentColor.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = accentColor,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = cs.onSurfaceVariant
            )
        }
    }
}

/**
 * OpenTune Floating Translucent Navigation Capsule (Bottom Nav).
 */
@Composable
fun OpenTuneFloatingNavBar(
    currentTab: OneCraftTab,
    onSelectTab: (OneCraftTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val haptics = LocalOneCraftHaptics.current

    Box(
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 500.dp)
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .oneCraftGlassSurface(
                shape = CircleShape,
                elevated = true,
                shadowElevation = 14.dp
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 5.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OneCraftTab.entries.forEach { tab ->
                val selected = currentTab == tab
                val bgColor by animateColorAsState(
                    targetValue = if (selected) cs.primaryContainer else Color.Transparent,
                    animationSpec = tween(200),
                    label = "nav_pill_bg"
                )
                val fgColor = if (selected) cs.onPrimaryContainer else cs.onSurfaceVariant

                Surface(
                    shape = CircleShape,
                    color = bgColor,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .glassPressScale(pressedScale = 0.93f, feelOnPress = null)
                        .clip(CircleShape)
                        .clickable {
                            haptics.play(GlassFeel.Tick)
                            onSelectTab(tab)
                        }
                        .testTag(tab.testTag)
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Icon(
                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                            contentDescription = stringResource(tab.labelRes),
                            tint = fgColor,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = stringResource(tab.labelRes),
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = fgColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
