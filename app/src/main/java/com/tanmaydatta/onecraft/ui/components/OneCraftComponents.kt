package com.tanmaydatta.onecraft.ui.components

import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeveloperBoard
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Transform
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ImageSearch
import androidx.compose.material.icons.rounded.MovieFilter
import androidx.compose.material.icons.rounded.Share
import android.net.Uri
import coil.compose.AsyncImage
import coil.compose.SubcomposeAsyncImage
import coil.decode.VideoFrameDecoder
import coil.request.ImageRequest
import coil.request.videoFrameMillis
import coil.size.Precision
import com.tanmaydatta.onecraft.data.local.SmartMetadataCacheEntity
import java.io.File
import com.tanmaydatta.onecraft.R
import com.tanmaydatta.onecraft.data.model.MediaSource
import com.tanmaydatta.onecraft.data.model.MediaTrack
import com.tanmaydatta.onecraft.data.model.MediaType
import com.tanmaydatta.onecraft.playback.PlaybackUiState
import com.tanmaydatta.onecraft.ui.glass.GlassFeel
import com.tanmaydatta.onecraft.ui.glass.OneCraftGlassMotion
import com.tanmaydatta.onecraft.ui.glass.LocalOneCraftHaptics
import com.tanmaydatta.onecraft.ui.glass.glassPressScale
import com.tanmaydatta.onecraft.ui.glass.oneCraftGlassSurface
import com.tanmaydatta.onecraft.ui.theme.LocalReduceDynamicBlur
import com.tanmaydatta.onecraft.ui.theme.OneCraftBrandAccent
import com.tanmaydatta.onecraft.ui.theme.OneCraftBrandAccentEnd
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun rememberSizedImageRequest(
    data: Any?,
    sizePx: Int = 192
): ImageRequest {
    val context = LocalContext.current
    return remember(context, data, sizePx) {
        ImageRequest.Builder(context)
            .data(data)
            .size(sizePx, sizePx)
            .precision(Precision.INEXACT)
            .allowRgb565(true)
            .crossfade(120)
            .build()
    }
}

@Composable
fun rememberVideoFrameImageRequest(
    videoData: Any?,
    widthPx: Int = 640,
    heightPx: Int = 360
): ImageRequest {
    val context = LocalContext.current
    return remember(context, videoData, widthPx, heightPx) {
        val normalizedData: Any? = when (videoData) {
            is String -> when {
                videoData.startsWith("file://") -> File(Uri.parse(videoData).path ?: videoData)
                videoData.startsWith("content://") -> Uri.parse(videoData)
                videoData.startsWith("/") -> File(videoData)
                else -> videoData
            }
            else -> videoData
        }
        ImageRequest.Builder(context)
            .data(normalizedData)
            .decoderFactory(VideoFrameDecoder.Factory())
            .videoFrameMillis(1000L)
            .size(widthPx, heightPx)
            .precision(Precision.INEXACT)
            .crossfade(140)
            .build()
    }
}

@Composable
fun safeDrawableResId(
    resId: Int?,
    fallback: Int = R.drawable.bg_cover_midnight
): Int {
    val context = LocalContext.current
    return remember(resId, fallback) {
        if (resId == null || resId == 0) {
            fallback
        } else {
            val isValid = runCatching {
                context.resources.getResourceTypeName(resId) == "drawable"
            }.getOrDefault(false)
            if (isValid) resId else fallback
        }
    }
}

/**
 * BitChord-inspired vector circular emblem (`ic_onecraft_logo`) used across headers,
 * navigation drawer, settings, and about screens.
 */
@Composable
fun OneCraftBrandBadge(
    size: Dp = 36.dp,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val base = modifier
        .size(size)
        .clip(CircleShape)
    val finalMod = if (onClick != null) base.clickable(onClick = onClick) else base
    Image(
        painter = painterResource(id = R.drawable.ic_onecraft_logo),
        contentDescription = "OneCraft",
        contentScale = ContentScale.Crop,
        modifier = finalMod
    )
}

/**
 * Circular BitChord action pill (38.dp CircleShape, #E5E5EA / #FFFFFF in Light, #1C1C1E in Dark)
 * with optional numeric badge count or update indicator dot.
 */
@Composable
fun OneCraftGlassIconPill(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    badgeCount: Int = 0,
    showBadgeDot: Boolean = false,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    modifier: Modifier = Modifier
) {
    val haptics = LocalOneCraftHaptics.current
    Box(
        modifier = modifier.minimumInteractiveComponentSize(),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .glassPressScale(pressedScale = 0.91f, feelOnPress = null)
                .oneCraftGlassSurface(
                    shape = CircleShape,
                    elevated = true,
                    shadowElevation = 2.dp
                )
                .clickable {
                    haptics.play(GlassFeel.Tap)
                    onClick()
                },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = tint,
                modifier = Modifier.size(20.dp)
            )
        }
        if (badgeCount > 0) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.secondary,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 2.dp, end = 2.dp)
            ) {
                Text(
                    text = if (badgeCount > 9) "9+" else badgeCount.toString(),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                )
            }
        } else if (showBadgeDot) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 5.dp, end = 5.dp)
                    .size(9.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.secondary)
            )
        }
    }
}

/**
 * Exact grouped card shape:
 * - First item: 20.dp top corners, 4.dp bottom corners
 * - Middle items: 4.dp corners
 * - Last item: 4.dp top corners, 20.dp bottom corners
 * - Single item: 20.dp all corners
 */
fun groupedCardShape(index: Int, totalCount: Int): Shape {
    return when {
        totalCount <= 1 -> RoundedCornerShape(20.dp)
        index == 0 -> RoundedCornerShape(
            topStart = 20.dp,
            topEnd = 20.dp,
            bottomStart = 4.dp,
            bottomEnd = 4.dp
        )
        index == totalCount - 1 -> RoundedCornerShape(
            topStart = 4.dp,
            topEnd = 4.dp,
            bottomStart = 20.dp,
            bottomEnd = 20.dp
        )
        else -> RoundedCornerShape(4.dp)
    }
}

@Composable
fun TrackArtwork(
    track: MediaTrack,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 12.dp,
    decodeSizePx: Int = 192,
    showVideoBadge: Boolean = true,
    fallbackPosterModel: Any? = null,
    showWikipediaPosterBadge: Boolean = false
) {
    val shape = RoundedCornerShape(cornerRadius)
    val isVideo = track.mediaType == MediaType.VIDEO
    val hasExplicitImageThumb = !track.artworkUriString.isNullOrBlank() &&
        track.artworkUriString != track.uriString &&
        !track.artworkUriString.endsWith(".mp4", true) &&
        !track.artworkUriString.endsWith(".mkv", true) &&
        !track.artworkUriString.endsWith(".webm", true)

    Box(
        modifier = modifier
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.surfaceContainerHigh,
                        MaterialTheme.colorScheme.surfaceContainerHighest
                    )
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        when {
            isVideo && hasExplicitImageThumb -> {
                val thumbRequest = rememberSizedImageRequest(
                    data = track.artworkUriString,
                    sizePx = decodeSizePx.coerceAtLeast(360)
                )
                val fallbackFrameRequest = rememberVideoFrameImageRequest(
                    videoData = track.uriString,
                    widthPx = decodeSizePx.coerceAtLeast(480),
                    heightPx = ((decodeSizePx.coerceAtLeast(480)) * 9) / 16
                )
                SubcomposeAsyncImage(
                    model = thumbRequest,
                    contentDescription = track.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                    error = {
                        SubcomposeAsyncImage(
                            model = fallbackFrameRequest,
                            contentDescription = track.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                            error = {
                                if (fallbackPosterModel != null) {
                                    PosterFallbackLayer(
                                        posterModel = fallbackPosterModel,
                                        title = track.title,
                                        decodeSizePx = decodeSizePx.coerceAtLeast(480),
                                        showWikipediaBadge = showWikipediaPosterBadge
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.Videocam,
                                        contentDescription = track.title,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                            }
                        )
                    }
                )
            }
            isVideo && track.uriString.isNotBlank() -> {
                val frameRequest = rememberVideoFrameImageRequest(
                    videoData = track.uriString,
                    widthPx = decodeSizePx.coerceAtLeast(480),
                    heightPx = ((decodeSizePx.coerceAtLeast(480)) * 9) / 16
                )
                SubcomposeAsyncImage(
                    model = frameRequest,
                    contentDescription = track.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                    loading = {
                        if (fallbackPosterModel != null) {
                            PosterFallbackLayer(
                                posterModel = fallbackPosterModel,
                                title = track.title,
                                decodeSizePx = decodeSizePx.coerceAtLeast(480),
                                showWikipediaBadge = showWikipediaPosterBadge
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Videocam,
                                contentDescription = track.title,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    },
                    error = {
                        if (fallbackPosterModel != null) {
                            PosterFallbackLayer(
                                posterModel = fallbackPosterModel,
                                title = track.title,
                                decodeSizePx = decodeSizePx.coerceAtLeast(480),
                                showWikipediaBadge = showWikipediaPosterBadge
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Videocam,
                                contentDescription = track.title,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                )
            }
            !track.artworkUriString.isNullOrBlank() -> {
                val request = rememberSizedImageRequest(
                    data = track.artworkUriString,
                    sizePx = decodeSizePx
                )
                SubcomposeAsyncImage(
                    model = request,
                    contentDescription = track.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                    error = {
                        if (fallbackPosterModel != null) {
                            PosterFallbackLayer(
                                posterModel = fallbackPosterModel,
                                title = track.title,
                                decodeSizePx = decodeSizePx,
                                showWikipediaBadge = false
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.MusicNote,
                                contentDescription = track.title,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                )
            }
            fallbackPosterModel != null -> {
                PosterFallbackLayer(
                    posterModel = fallbackPosterModel,
                    title = track.title,
                    decodeSizePx = decodeSizePx.coerceAtLeast(360),
                    showWikipediaBadge = isVideo && showWikipediaPosterBadge
                )
            }
            track.artworkResId != null && track.artworkResId != R.drawable.bg_cover_horizon -> {
                val resolvedResId = safeDrawableResId(track.artworkResId, R.drawable.bg_cover_midnight)
                Image(
                    painter = painterResource(id = resolvedResId),
                    contentDescription = track.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            else -> {
                Icon(
                    imageVector = if (isVideo) Icons.Rounded.Videocam else Icons.Rounded.MusicNote,
                    contentDescription = track.title,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(26.dp)
                )
            }
        }

        if (isVideo && showVideoBadge) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(4.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color.Black.copy(alpha = 0.78f))
                    .padding(horizontal = 4.dp, vertical = 1.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Videocam,
                    contentDescription = "Video",
                    tint = Color.White,
                    modifier = Modifier.size(11.dp)
                )
            }
        }
    }
}

@Composable
private fun PosterFallbackLayer(
    posterModel: Any,
    title: String,
    decodeSizePx: Int,
    showWikipediaBadge: Boolean
) {
    val posterRequest = rememberSizedImageRequest(
        data = posterModel,
        sizePx = decodeSizePx
    )
    Box(modifier = Modifier.fillMaxSize()) {
        SubcomposeAsyncImage(
            model = posterRequest,
            contentDescription = title,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
            error = {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Videocam,
                        contentDescription = title,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
        )
        if (showWikipediaBadge) {
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = Color(0xBF000000),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(8.dp)
            ) {
                Text(
                    text = "Poster • Wikipedia",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                )
            }
        }
    }
}

/**
 * Circular 36.dp smart media source avatar replacing plain text-letter circles:
 * 1. Real YouTube/platform channel avatar (when downloaded)
 * 2. Cached Wikipedia/Wikimedia poster or franchise logo (for movies/anime/shows)
 * 3. Craft tool icon badge (for user-created Craft exports)
 * 4. Stylized monogram fallback ONLY when offline and uncached
 */
@Composable
fun SmartSourceAvatar(
    track: MediaTrack,
    smartMetadata: SmartMetadataCacheEntity? = null,
    size: Dp = 36.dp,
    darkSurface: Boolean = false,
    modifier: Modifier = Modifier
) {
    val imageModel: Any? = remember(smartMetadata?.channelAvatarUrl) {
        smartMetadata?.channelAvatarUrl?.takeIf { it.isNotBlank() }
    }

    val avatarInitial = remember(track.artist, track.title, track.source) {
        val clean = cleanArtistLabel(track).trim()
        val sourceChar = clean.firstOrNull { it.isLetterOrDigit() }
            ?: track.title.firstOrNull { it.isLetterOrDigit() }
            ?: 'O'
        sourceChar.uppercaseChar().toString()
    }

    val bgColor = if (darkSurface) Color(0xFF272727) else MaterialTheme.colorScheme.surfaceContainerHigh
    val borderColor = if (darkSurface) Color.White.copy(alpha = 0.14f) else MaterialTheme.colorScheme.outlineVariant
    val fgColor = if (darkSurface) Color.White else MaterialTheme.colorScheme.primary

    Surface(
        shape = CircleShape,
        color = bgColor,
        border = BorderStroke(0.5.dp, borderColor),
        modifier = modifier.size(size)
    ) {
        when {
            imageModel != null -> {
                val req = rememberSizedImageRequest(data = imageModel, sizePx = 128)
                SubcomposeAsyncImage(
                    model = req,
                    contentDescription = cleanArtistLabel(track),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                    error = {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                            if (track.source == MediaSource.EXPORTED) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoFixHigh,
                                    contentDescription = "Craft Export",
                                    tint = fgColor,
                                    modifier = Modifier.size(size * 0.52f)
                                )
                            } else {
                                Text(
                                    text = avatarInitial,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = fgColor
                                )
                            }
                        }
                    }
                )
            }
            track.source == MediaSource.EXPORTED -> {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                    Icon(
                        imageVector = Icons.Rounded.AutoFixHigh,
                        contentDescription = "Craft Export",
                        tint = fgColor,
                        modifier = Modifier.size(size * 0.52f)
                    )
                }
            }
            else -> {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                    Text(
                        text = avatarInitial,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = fgColor
                    )
                }
            }
        }
    }
}

/**
 * Square 1:1 boxy card for music tracks, albums, and playlists (16.dp corners).
 */
@Composable
fun BoxyMusicSquareCard(
    track: MediaTrack,
    isActive: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitleOverride: String? = null,
    smartMetadata: SmartMetadataCacheEntity? = null
) {
    val fallbackPoster = remember(smartMetadata) {
        smartMetadata?.localPosterPath?.takeIf { it.isNotBlank() }?.let { File(it) }?.takeIf { it.exists() }
            ?: smartMetadata?.posterUrl?.takeIf { it.isNotBlank() }
            ?: smartMetadata?.channelAvatarUrl?.takeIf { it.isNotBlank() }
    }
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("boxy_music_card_${track.id}")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(16.dp))
        ) {
            TrackArtwork(
                track = track,
                cornerRadius = 16.dp,
                decodeSizePx = 360,
                showVideoBadge = false,
                fallbackPosterModel = fallbackPoster,
                modifier = Modifier.fillMaxSize()
            )
            if (isActive) {
                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.76f),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(8.dp)
                        .size(30.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.GraphicEq,
                            contentDescription = "Now playing",
                            tint = Color.White,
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
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = subtitleOverride ?: cleanArtistLabel(track),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * YouTube-style 16:9 widescreen card for local, exported, and downloaded videos.
 * Displays real video frame (or saved .jpg thumbnail), bottom-right duration + codec pill,
 * 36.dp circular source avatar, 2-line bold title, metadata line, and 3-dot overflow menu.
 */
@Composable
fun YouTubeStyleVideoCard(
    track: MediaTrack,
    isActive: Boolean,
    onPlay: () -> Unit,
    onExtractAudio: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
    smartMetadata: SmartMetadataCacheEntity? = null,
    onFetchEmbedPoster: (() -> Unit)? = null,
    darkSurface: Boolean = false
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val durationLabel = remember(track.durationMs) { formatDurationLabel(track.durationMs) }
    val codecBadge = remember(track.mimeType, track.uriString, track.artist) {
        inferVideoCodecResolutionBadge(track)
    }
    val wikiPosterModel: Any? = remember(smartMetadata) {
        smartMetadata?.localPosterPath?.takeIf { it.isNotBlank() }?.let { File(it) }?.takeIf { it.exists() }
            ?: smartMetadata?.posterUrl?.takeIf { it.isNotBlank() }
    }
    val titleColor = if (darkSurface) Color(0xFFF1F1F1) else MaterialTheme.colorScheme.onBackground
    val secondaryTextColor = if (darkSurface) Color(0xFFAAAAAA) else MaterialTheme.colorScheme.onSurfaceVariant
    val metaLine = remember(track.source, track.artist, track.sizeBytes, track.dateAdded, codecBadge) {
        val rawChannel = track.artist.substringBefore(" • ").trim()
        val hasRealChannel = rawChannel.isNotBlank() &&
            !rawChannel.equals("Local Media", true) &&
            !rawChannel.equals("Unknown", true) &&
            !rawChannel.equals("<unknown>", true) &&
            !rawChannel.startsWith("Exported Video", true)
        val sourceName = when {
            hasRealChannel -> rawChannel
            track.source == MediaSource.DOWNLOADED -> "Downloaded"
            track.source == MediaSource.EXPORTED -> "OneCraft Export"
            track.source == MediaSource.LOCAL -> "Local Device"
            track.source == MediaSource.CACHED -> "Cached"
            else -> "Featured"
        }
        val sizeText = if (track.sizeBytes > 0L) formatFileSizeShort(track.sizeBytes) else null
        val dateText = if (track.dateAdded > 0L) {
            runCatching {
                SimpleDateFormat("MMM d", Locale.US).format(Date(track.dateAdded))
            }.getOrNull()
        } else null
        listOfNotNull(sourceName, codecBadge, sizeText, dateText).joinToString(" • ")
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onPlay)
            .testTag("youtube_video_card_${track.id}")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0xFF141416))
        ) {
            TrackArtwork(
                track = track,
                cornerRadius = 14.dp,
                decodeSizePx = 720,
                showVideoBadge = false,
                fallbackPosterModel = wikiPosterModel,
                showWikipediaPosterBadge = smartMetadata != null && (smartMetadata.source == "WIKIPEDIA" || smartMetadata.source == "MANUAL"),
                modifier = Modifier.fillMaxSize()
            )
            if (isActive) {
                Surface(
                    shape = CircleShape,
                    color = Color(0xCC000000),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.GraphicEq,
                            contentDescription = "Playing",
                            tint = OneCraftBrandAccent,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "Playing",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }
            // Bottom-right dark pill showing duration (mm:ss) and codec/resolution badge
            Surface(
                shape = RoundedCornerShape(7.dp),
                color = Color(0xCC000000),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(8.dp)
            ) {
                val pillText = listOfNotNull(
                    durationLabel.takeIf { it.isNotBlank() && it != "0:00" },
                    codecBadge
                ).joinToString(" • ").ifBlank { "VIDEO" }
                Text(
                    text = pillText,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 10.dp, bottom = 6.dp, start = 2.dp, end = 0.dp),
            verticalAlignment = Alignment.Top
        ) {
            SmartSourceAvatar(
                track = track,
                smartMetadata = smartMetadata,
                size = 36.dp
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = track.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = titleColor,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = metaLine,
                    style = MaterialTheme.typography.bodySmall,
                    color = secondaryTextColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Box {
                IconButton(
                    onClick = { menuExpanded = true },
                    modifier = Modifier
                        .size(36.dp)
                        .testTag("video_card_more_${track.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = "Video options",
                        tint = secondaryTextColor,
                        modifier = Modifier.size(19.dp)
                    )
                }
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("Play") },
                        leadingIcon = { Icon(Icons.Rounded.PlayArrow, contentDescription = null) },
                        onClick = {
                            menuExpanded = false
                            onPlay()
                        }
                    )
                    if (onFetchEmbedPoster != null) {
                        DropdownMenuItem(
                            text = { Text("Fetch & Embed Poster") },
                            leadingIcon = { Icon(Icons.Rounded.ImageSearch, contentDescription = null) },
                            onClick = {
                                menuExpanded = false
                                onFetchEmbedPoster()
                            }
                        )
                    }
                    DropdownMenuItem(
                        text = { Text("Extract Audio") },
                        leadingIcon = { Icon(Icons.Rounded.AudioFile, contentDescription = null) },
                        onClick = {
                            menuExpanded = false
                            onExtractAudio()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Share") },
                        leadingIcon = { Icon(Icons.Rounded.Share, contentDescription = null) },
                        onClick = {
                            menuExpanded = false
                            onShare()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Delete", color = MaterialTheme.colorScheme.error) },
                        leadingIcon = {
                            Icon(
                                Icons.Rounded.DeleteOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onDelete()
                        }
                    )
                }
            }
        }
    }
}

internal fun inferVideoCodecResolutionBadge(track: MediaTrack): String {
    val haystack = "${track.artist} ${track.title} ${track.mimeType} ${track.uriString}".uppercase()
    val res = when {
        haystack.contains("2160") || haystack.contains("4K") -> "4K"
        haystack.contains("1440") -> "1440p"
        haystack.contains("1080") -> "1080p"
        haystack.contains("720") -> "720p"
        haystack.contains("480") -> "480p"
        else -> null
    }
    val codec = when {
        haystack.contains("AV1") || haystack.contains("AV01") -> "AV1"
        haystack.contains("HEVC") || haystack.contains("H265") || haystack.contains("H.265") -> "HEVC"
        haystack.contains("VP9") -> "VP9"
        haystack.contains("MKV") || haystack.contains("MATROSKA") -> "MKV"
        haystack.contains("WEBM") -> "WEBM"
        haystack.contains("H264") || haystack.contains("AVC") -> "H.264"
        else -> "MP4"
    }
    return listOfNotNull(res, codec).joinToString(" • ")
}

private fun formatDurationLabel(durationMs: Long): String {
    if (durationMs <= 0L) return "0:00"
    val totalSec = durationMs / 1000L
    val hours = totalSec / 3600L
    val mins = (totalSec % 3600L) / 60L
    val secs = totalSec % 60L
    return if (hours > 0L) {
        String.format(Locale.US, "%d:%02d:%02d", hours, mins, secs)
    } else {
        String.format(Locale.US, "%d:%02d", mins, secs)
    }
}

private fun formatFileSizeShort(bytes: Long): String {
    return when {
        bytes >= 1_073_741_824L -> String.format(Locale.US, "%.1f GB", bytes / 1_073_741_824.0)
        bytes >= 1_048_576L -> String.format(Locale.US, "%.1f MB", bytes / 1_048_576.0)
        bytes >= 1024L -> "${bytes / 1024L} KB"
        else -> "$bytes B"
    }
}

@Composable
fun SectionHeaderWithPlayAll(
    title: String,
    onPlayAll: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        OutlinedButton(
            onClick = onPlayAll,
            shape = CircleShape,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
            modifier = Modifier
                .height(34.dp)
                .testTag("play_all_${title.lowercase().replace(" ", "_")}")
        ) {
            Text(
                text = stringResource(R.string.play_all),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

/**
 * True lazy grouped track list emitter for [LazyColumn] to guarantee 60fps scrolling on large libraries.
 */
fun LazyListScope.groupedTrackItems(
    tracks: List<MediaTrack>,
    queueContext: List<MediaTrack> = tracks,
    currentTrackId: String?,
    keyPrefix: String,
    onPlayTrack: (MediaTrack, List<MediaTrack>) -> Unit,
    onPlayNext: (MediaTrack) -> Unit,
    onAddToPlaylist: (MediaTrack) -> Unit,
    onToggleLike: (MediaTrack) -> Unit,
    onConvertOrExtract: (MediaTrack) -> Unit,
    onShowSongInfo: (MediaTrack) -> Unit = {},
    onRemoveTrack: ((MediaTrack) -> Unit)? = null
) {
    val total = tracks.size
    itemsIndexed(
        items = tracks,
        key = { _, track -> "${keyPrefix}_${track.id}" },
        contentType = { _, _ -> "grouped_track_row" }
    ) { index, track ->
        val bottomSpacing = if (index < total - 1) 2.dp else 0.dp
        if (onRemoveTrack != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 8.dp, bottom = bottomSpacing),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    GroupedTrackRow(
                        track = track,
                        index = index,
                        totalCount = total,
                        isActive = track.id == currentTrackId,
                        onClick = { onPlayTrack(track, queueContext) },
                        onPlayNext = { onPlayNext(track) },
                        onAddToPlaylist = { onAddToPlaylist(track) },
                        onToggleLike = { onToggleLike(track) },
                        onConvertOrExtract = { onConvertOrExtract(track) },
                        onSongInfo = { onShowSongInfo(track) }
                    )
                }
                IconButton(
                    onClick = { onRemoveTrack(track) },
                    modifier = Modifier.testTag("playlist_remove_track_${track.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Remove from playlist",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        } else {
            GroupedTrackRow(
                track = track,
                index = index,
                totalCount = total,
                isActive = track.id == currentTrackId,
                onClick = { onPlayTrack(track, queueContext) },
                onPlayNext = { onPlayNext(track) },
                onAddToPlaylist = { onAddToPlaylist(track) },
                onToggleLike = { onToggleLike(track) },
                onConvertOrExtract = { onConvertOrExtract(track) },
                onSongInfo = { onShowSongInfo(track) },
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = bottomSpacing)
            )
        }
    }
}

@Composable
fun GroupedTrackRow(
    track: MediaTrack,
    index: Int,
    totalCount: Int,
    isActive: Boolean = false,
    leadingRank: Int? = null,
    subtitleOverride: String? = null,
    onClick: () -> Unit,
    onPlayNext: () -> Unit = {},
    onAddToPlaylist: () -> Unit = {},
    onToggleLike: () -> Unit = {},
    onConvertOrExtract: () -> Unit = {},
    onSongInfo: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val shape = remember(index, totalCount) { groupedCardShape(index, totalCount) }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .clickable(onClick = onClick)
            .testTag("track_row_${track.id}"),
        shape = shape,
        color = if (isActive) {
            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        border = BorderStroke(
            width = 0.5.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (leadingRank != null) {
                Text(
                    text = leadingRank.toString(),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (leadingRank <= 3) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.width(26.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
            }

            Box(contentAlignment = Alignment.Center) {
                TrackArtwork(
                    track = track,
                    cornerRadius = 12.dp,
                    decodeSizePx = 160,
                    modifier = Modifier.size(48.dp)
                )
                if (isActive) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.Black.copy(alpha = 0.45f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.GraphicEq,
                            contentDescription = "Playing",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = track.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = subtitleOverride ?: cleanArtistLabel(track),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    val badges = remember(track.id, track.mimeType, track.uriString, track.artist, track.album) {
                        if (track.source == MediaSource.DOWNLOADED ||
                            track.source == MediaSource.EXPORTED ||
                            track.source == MediaSource.LOCAL
                        ) {
                            track.formatBadges
                        } else {
                            emptyList()
                        }
                    }
                    badges.forEach { badge ->
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.8f)
                        ) {
                            Text(
                                text = badge,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                            )
                        }
                    }
                }
            }

            Box {
                IconButton(
                    onClick = { menuExpanded = true },
                    modifier = Modifier.testTag("track_more_${track.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = stringResource(R.string.action_more_options),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("Play next") },
                        leadingIcon = { Icon(Icons.AutoMirrored.Rounded.QueueMusic, contentDescription = null) },
                        onClick = {
                            menuExpanded = false
                            onPlayNext()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Add to playlist") },
                        leadingIcon = { Icon(Icons.AutoMirrored.Rounded.PlaylistAdd, contentDescription = null) },
                        onClick = {
                            menuExpanded = false
                            onAddToPlaylist()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text(if (track.isLiked) "Remove from Liked" else "Add to Liked") },
                        leadingIcon = {
                            Icon(
                                if (track.isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                contentDescription = null
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onToggleLike()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Song info") },
                        leadingIcon = { Icon(Icons.Rounded.Info, contentDescription = null) },
                        onClick = {
                            menuExpanded = false
                            onSongInfo()
                        },
                        modifier = Modifier.testTag("track_menu_song_info_${track.id}")
                    )
                    DropdownMenuItem(
                        text = { Text("Convert / Extract Audio") },
                        leadingIcon = {
                            Icon(
                                if (track.mediaType == MediaType.VIDEO) Icons.Rounded.AudioFile else Icons.Rounded.Transform,
                                contentDescription = null
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onConvertOrExtract()
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun OneCraftQuickAccessCard(
    title: String,
    subtitle: String? = null,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.85f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(19.dp)
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun OneCraftMiniPlayerBar(
    playbackState: PlaybackUiState,
    showProgressBar: Boolean = true,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    onExpand: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrevious: () -> Unit = {},
    onDismiss: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val track = playbackState.currentTrack ?: return
    val progress = if (playbackState.durationMs > 0L) {
        (playbackState.positionMs.toFloat() / playbackState.durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f

    val view = LocalView.current
    val density = LocalDensity.current
    val swipeSkipThresholdPx = with(density) { 68.dp.toPx() }
    val swipeDismissThresholdPx = with(density) { 54.dp.toPx() }

    var rawDragX by remember { mutableFloatStateOf(0f) }
    var rawDragY by remember { mutableFloatStateOf(0f) }
    var thresholdTickFired by remember { mutableStateOf(false) }

    val animatedOffsetX by animateFloatAsState(
        targetValue = rawDragX,
        animationSpec = OneCraftGlassMotion.floatSpring(),
        label = "mini_player_drag_x"
    )
    val animatedOffsetY by animateFloatAsState(
        targetValue = rawDragY,
        animationSpec = OneCraftGlassMotion.floatSpring(),
        label = "mini_player_drag_y"
    )

    val haptics = LocalOneCraftHaptics.current
    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f
    val reduceBlur = LocalReduceDynamicBlur.current
    val pillShape = RoundedCornerShape(28.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .graphicsLayer {
                translationX = animatedOffsetX
                translationY = animatedOffsetY
                val dismissRatio = (animatedOffsetY / (swipeDismissThresholdPx * 1.6f)).coerceIn(0f, 0.65f)
                alpha = 1f - dismissRatio
            }
            .glassPressScale(pressedScale = 0.975f, feelOnPress = null)
            .oneCraftGlassSurface(
                shape = pillShape,
                elevated = true,
                backdropTint = accentColor.copy(alpha = if (isLight) 0.08f else 0.14f),
                shadowElevation = if (reduceBlur) 4.dp else if (isLight) 10.dp else 14.dp
            )
            .pointerInput(track.id) {
                detectDragGestures(
                    onDragStart = { thresholdTickFired = false },
                    onDragEnd = {
                        when {
                            rawDragY >= swipeDismissThresholdPx -> {
                                haptics.play(GlassFeel.Fall)
                                onDismiss()
                            }
                            rawDragX <= -swipeSkipThresholdPx -> {
                                haptics.play(GlassFeel.Confirm)
                                onSkipNext()
                            }
                            rawDragX >= swipeSkipThresholdPx -> {
                                haptics.play(GlassFeel.Confirm)
                                onSkipPrevious()
                            }
                        }
                        rawDragX = 0f
                        rawDragY = 0f
                        thresholdTickFired = false
                    },
                    onDragCancel = {
                        rawDragX = 0f
                        rawDragY = 0f
                        thresholdTickFired = false
                    }
                ) { change, dragAmount ->
                    change.consume()
                    val nextX = (rawDragX + dragAmount.x).coerceIn(-swipeSkipThresholdPx * 1.35f, swipeSkipThresholdPx * 1.35f)
                    val nextY = (rawDragY + dragAmount.y).coerceIn(0f, swipeDismissThresholdPx * 1.5f)
                    if (kotlin.math.abs(nextX) >= nextY) {
                        rawDragX = nextX
                        rawDragY = 0f
                    } else {
                        rawDragY = nextY
                        rawDragX = 0f
                    }
                    val crossed = kotlin.math.abs(rawDragX) >= swipeSkipThresholdPx || rawDragY >= swipeDismissThresholdPx
                    if (crossed && !thresholdTickFired) {
                        thresholdTickFired = true
                        haptics.play(GlassFeel.Detent)
                    } else if (!crossed && thresholdTickFired) {
                        thresholdTickFired = false
                    }
                }
            }
            .clickable {
                haptics.play(GlassFeel.Rise)
                onExpand()
            }
            .testTag("mini_player_bar")
    ) {
        Box(
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            start = 10.dp,
                            end = 6.dp,
                            top = 7.dp,
                            bottom = if (showProgressBar) 5.dp else 7.dp
                        ),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        TrackArtwork(
                            track = track,
                            cornerRadius = 10.dp,
                            decodeSizePx = 128,
                            modifier = Modifier.size(40.dp)
                        )
                        if (playbackState.isBuffering && !playbackState.isPlaying) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color.Black.copy(alpha = 0.48f)),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(
                                    strokeWidth = 2.dp,
                                    color = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(1.dp)
                    ) {
                        Text(
                            text = track.title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = cleanArtistLabel(track),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(modifier = Modifier.width(4.dp))

                    IconButton(
                        onClick = {
                            view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                            onTogglePlayPause()
                        },
                        modifier = Modifier.testTag("mini_player_play_pause")
                    ) {
                        Icon(
                            imageVector = if (playbackState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = stringResource(R.string.action_play_pause),
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(25.dp)
                        )
                    }

                    IconButton(
                        onClick = {
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            onSkipNext()
                        },
                        modifier = Modifier.testTag("mini_player_next")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SkipNext,
                            contentDescription = stringResource(R.string.action_skip_next),
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    // Close / Dismiss (X) button so user can stop playback and dismiss the mini-player pill
                    IconButton(
                        onClick = {
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            onDismiss()
                        },
                        modifier = Modifier.testTag("mini_player_dismiss")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close player",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }

                if (showProgressBar) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 18.dp, end = 18.dp, bottom = 4.dp)
                            .height(2.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(progress)
                                .height(2.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.onSurface)
                        )
                    }
                }
            }
        }
    }
}

/**
 * YouTube-style persistent floating corner video miniplayer (14.dp rounded dark card docked bottom-right
 * above the navigation bar across Home, Docs, Explore, Library, and History).
 */
@Composable
fun FloatingVideoMiniplayer(
    playbackState: PlaybackUiState,
    onExpand: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val track = playbackState.currentTrack ?: return
    val duration = playbackState.durationMs.coerceAtLeast(1L)
    val progress = (playbackState.positionMs.toFloat() / duration.toFloat()).coerceIn(0f, 1f)
    val shape = RoundedCornerShape(14.dp)

    Surface(
        onClick = onExpand,
        shape = shape,
        color = Color(0xFF141414),
        shadowElevation = 10.dp,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
        modifier = modifier
            .width(196.dp)
            .height(112.dp)
            .testTag("floating_video_miniplayer")
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            TrackArtwork(
                track = track,
                cornerRadius = 14.dp,
                decodeSizePx = 384,
                showVideoBadge = false,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to Color.Black.copy(alpha = 0.45f),
                            0.45f to Color.Black.copy(alpha = 0.15f),
                            1.0f to Color.Black.copy(alpha = 0.78f)
                        )
                    )
            )
            // Top-right close button
            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(32.dp)
                    .padding(4.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.55f))
                    .testTag("floating_video_miniplayer_close")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Close miniplayer",
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                )
            }
            // Center play/pause button
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.60f))
                    .clickable(onClick = onTogglePlayPause)
                    .testTag("floating_video_miniplayer_play_pause"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (playbackState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (playbackState.isPlaying) "Pause" else "Play",
                    tint = Color.White,
                    modifier = Modifier.size(22.dp)
                )
            }
            // Bottom title + progress strip
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
            ) {
                Text(
                    text = track.title,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .background(Color.White.copy(alpha = 0.22f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progress)
                            .height(3.dp)
                            .background(Color(0xFFFF0033))
                    )
                }
            }
        }
    }
}

fun formatTrackQualityBadge(track: MediaTrack): String {
    val badges = track.formatBadges
    if (badges.size >= 2) {
        return "${badges[0]} • ${badges[1]}"
    }
    val mime = track.mimeType.lowercase()
    val uri = track.uriString.lowercase()
    return when {
        mime.contains("matroska") || uri.endsWith(".mkv") -> "MKV • Matroska"
        mime.contains("webm") || uri.endsWith(".webm") -> "WebM • VP9/Opus"
        mime.contains("opus") || uri.endsWith(".opus") -> "OPUS • 160k"
        track.mediaType == MediaType.VIDEO -> "MP4 • HD"
        mime.contains("flac") || uri.endsWith(".flac") -> "FLAC • Lossless"
        mime.contains("wav") -> "WAV • Studio"
        mime.contains("mp4") || mime.contains("m4a") || mime.contains("aac") -> "M4A • AAC"
        else -> "MP3 • 320k"
    }
}

fun formatDuration(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val min = totalSec / 60L
    val sec = totalSec % 60L
    return String.format(Locale.US, "%d:%02d", min, sec)
}

fun formatPlayCount(count: Int): String {
    return when {
        count >= 1_000_000 -> String.format(Locale.US, "%.1fM plays", count / 1_000_000f)
        count >= 1_000 -> String.format(Locale.US, "%.0fK plays", count / 1_000f)
        else -> "$count plays"
    }
}

fun cleanArtistLabel(track: MediaTrack): String {
    val raw = track.artist.trim()
    return if (raw.isEmpty() || raw.equals("<unknown>", ignoreCase = true) || raw.equals("unknown", ignoreCase = true)) {
        if (track.mediaType == MediaType.VIDEO) "OneCraft Video" else "OneCraft Artist"
    } else {
        raw
    }
}

fun formatBytes(bytes: Long): String {
    if (bytes <= 0L) return "0 KB"
    val kb = bytes / 1024.0
    val mb = kb / 1024.0
    return if (mb >= 1.0) String.format(Locale.US, "%.1f MB", mb) else String.format(Locale.US, "%.0f KB", kb)
}
