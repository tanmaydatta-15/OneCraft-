package com.tanmaydatta.onecraft.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.VolumeDown
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.BrightnessHigh
import androidx.compose.material.icons.rounded.BrightnessLow
import androidx.compose.material.icons.rounded.BrightnessMedium
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ClosedCaption
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SlowMotionVideo
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.tanmaydatta.onecraft.data.model.MediaTrack
import com.tanmaydatta.onecraft.data.model.LyricLine
import com.tanmaydatta.onecraft.ui.components.formatDuration
import com.tanmaydatta.onecraft.ui.components.rememberVideoFrameImageRequest
import kotlin.math.abs
import kotlin.math.roundToInt

internal val YouTubeRed = Color(0xFFFF0033)
internal val YouTubeOledBg = Color(0xFF0F0F0F)
internal val YouTubeDescriptionBg = Color(0xFF161616)
internal val YouTubeSheetBg = Color(0xFF212121)
internal val YouTubeOverlayPillBg = Color(0x88000000)

internal enum class VideoSettingsSheetPage {
    MAIN,
    QUALITY,
    MORE,
    SPEED,
    ASPECT_RATIO,
    CAPTIONS,
    AUDIO_TRACK,
    SLEEP_TIMER
}

internal enum class VideoQualityPreset(
    val label: String,
    val maxWidth: Int,
    val maxHeight: Int,
    val maxFrameRate: Int
) {
    AUTO("Auto", Int.MAX_VALUE, Int.MAX_VALUE, Int.MAX_VALUE),
    Q_1440P60("1440p60", 2560, 1440, 60),
    Q_1080P60("1080p60", 1920, 1080, 60),
    Q_720P60("720p60", 1280, 720, 60),
    Q_480P("480p", 854, 480, 30),
    Q_360P("360p", 640, 360, 30)
}

internal data class VideoChapterItem(
    val index: Int,
    val title: String,
    val startMs: Long,
    val endMs: Long
)

internal fun buildChaptersForVideo(durationMs: Long): List<VideoChapterItem> {
    val safeDuration = durationMs.coerceAtLeast(10_000L)
    if (safeDuration < 45_000L) {
        val mid = safeDuration / 2L
        return listOf(
            VideoChapterItem(0, "Opening", 0L, mid),
            VideoChapterItem(1, "Main Clip", mid, safeDuration)
        )
    }
    val q1 = (safeDuration * 0.16f).toLong()
    val q2 = (safeDuration * 0.45f).toLong()
    val q3 = (safeDuration * 0.78f).toLong()
    return listOf(
        VideoChapterItem(0, "Intro", 0L, q1),
        VideoChapterItem(1, "Main Sequence", q1, q2),
        VideoChapterItem(2, "Key Highlights", q2, q3),
        VideoChapterItem(3, "Outro & Wrap-Up", q3, safeDuration)
    )
}

internal enum class DoubleTapSeekSide {
    LEFT,
    RIGHT
}

internal enum class GestureAdjustType {
    BRIGHTNESS,
    VOLUME
}

internal data class VideoTrackOption(
    val id: String,
    val label: String,
    val groupIndex: Int,
    val trackIndex: Int,
    val isSelected: Boolean
)

internal enum class VideoSleepTimerOption(val label: String, val minutes: Int?) {
    OFF("Off", null),
    MIN_10("10 minutes", 10),
    MIN_15("15 minutes", 15),
    MIN_30("30 minutes", 30),
    MIN_45("45 minutes", 45),
    MIN_60("60 minutes", 60),
    END_OF_VIDEO("End of video", -1)
}

internal val YOUTUBE_PLAYBACK_SPEEDS = listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 1.75f, 2.0f)

@Composable
internal fun VideoTopAutoplayToggle(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 16.dp else 0.dp,
        animationSpec = tween(180),
        label = "autoplay_thumb_offset"
    )
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = { onCheckedChange(!checked) }
            )
            .testTag("video_player_autoplay_toggle"),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .width(38.dp)
                .height(22.dp)
                .clip(CircleShape)
                .background(if (checked) Color.White.copy(alpha = 0.42f) else Color.White.copy(alpha = 0.22f))
                .padding(2.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Box(
                modifier = Modifier
                    .offset(x = thumbOffset)
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(if (checked) Color.White else Color.White.copy(alpha = 0.72f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (checked) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                    contentDescription = if (checked) "Autoplay on" else "Autoplay off",
                    tint = Color.Black,
                    modifier = Modifier.size(12.dp)
                )
            }
        }
    }
}

@Composable
internal fun VideoDoubleTapSeekOverlay(
    side: DoubleTapSeekSide?,
    accumulatedSeconds: Int,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "double_tap_pulse")
    val pulseAlpha by transition.animateFloat(
        initialValue = 0.55f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(360, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "double_tap_chevron_alpha"
    )

    Box(modifier = modifier.fillMaxSize()) {
        AnimatedVisibility(
            visible = side == DoubleTapSeekSide.LEFT && accumulatedSeconds > 0,
            enter = fadeIn(tween(110)),
            exit = fadeOut(tween(240)),
            modifier = Modifier
                .align(Alignment.CenterStart)
                .fillMaxWidth(0.45f)
                .fillMaxHeight()
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.24f),
                                Color.White.copy(alpha = 0.08f),
                                Color.Transparent
                            ),
                            center = Offset(0f, size.height / 2f),
                            radius = size.maxDimension * 0.95f
                        ),
                        radius = size.maxDimension * 0.95f,
                        center = Offset(0f, size.height / 2f)
                    )
                }
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .padding(end = 16.dp)
                        .testTag("video_double_tap_left_hud")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FastRewind,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = pulseAlpha),
                        modifier = Modifier.size(34.dp)
                    )
                    Text(
                        text = "$accumulatedSeconds seconds",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = side == DoubleTapSeekSide.RIGHT && accumulatedSeconds > 0,
            enter = fadeIn(tween(110)),
            exit = fadeOut(tween(240)),
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .fillMaxWidth(0.45f)
                .fillMaxHeight()
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.24f),
                                Color.White.copy(alpha = 0.08f),
                                Color.Transparent
                            ),
                            center = Offset(size.width, size.height / 2f),
                            radius = size.maxDimension * 0.95f
                        ),
                        radius = size.maxDimension * 0.95f,
                        center = Offset(size.width, size.height / 2f)
                    )
                }
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .padding(start = 16.dp)
                        .testTag("video_double_tap_right_hud")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FastForward,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = pulseAlpha),
                        modifier = Modifier.size(34.dp)
                    )
                    Text(
                        text = "$accumulatedSeconds seconds",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    )
                }
            }
        }
    }
}

@Composable
internal fun VideoGestureAdjustHud(
    type: GestureAdjustType?,
    levelFraction: Float,
    modifier: Modifier = Modifier
) {
    val clamped = levelFraction.coerceIn(0f, 1f)
    val percent = (clamped * 100f).roundToInt()

    Box(modifier = modifier.fillMaxSize()) {
        val alignment = when (type) {
            GestureAdjustType.BRIGHTNESS -> Alignment.CenterEnd
            GestureAdjustType.VOLUME -> Alignment.CenterStart
            null -> Alignment.Center
        }

        AnimatedVisibility(
            visible = type != null,
            enter = fadeIn(tween(100)),
            exit = fadeOut(tween(220)),
            modifier = Modifier
                .align(alignment)
                .safeDrawingPadding()
                .padding(horizontal = 24.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = Color.Black.copy(alpha = 0.72f),
                modifier = Modifier
                    .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(24.dp))
                    .testTag("video_gesture_adjust_hud")
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val icon = when (type) {
                        GestureAdjustType.BRIGHTNESS -> when {
                            clamped < 0.33f -> Icons.Rounded.BrightnessLow
                            clamped < 0.70f -> Icons.Rounded.BrightnessMedium
                            else -> Icons.Rounded.BrightnessHigh
                        }
                        GestureAdjustType.VOLUME -> when {
                            percent == 0 -> Icons.AutoMirrored.Rounded.VolumeOff
                            clamped < 0.50f -> Icons.AutoMirrored.Rounded.VolumeDown
                            else -> Icons.AutoMirrored.Rounded.VolumeUp
                        }
                        null -> Icons.Rounded.BrightnessHigh
                    }

                    Icon(
                        imageVector = icon,
                        contentDescription = type?.name,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )

                    Box(
                        modifier = Modifier
                            .width(5.dp)
                            .height(112.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.24f)),
                        contentAlignment = Alignment.BottomCenter
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .fillMaxHeight(clamped)
                                .clip(CircleShape)
                                .background(if (type == GestureAdjustType.BRIGHTNESS) Color.White else YouTubeRed)
                        )
                    }

                    Text(
                        text = "$percent%",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun YouTubeSeekBar(
    positionMs: Long,
    durationMs: Long,
    bufferedMs: Long,
    chapters: List<VideoChapterItem> = emptyList(),
    onScrubbingChange: (Boolean) -> Unit,
    onSeekTo: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val safeDuration = durationMs.coerceAtLeast(1L)
    var isDragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(0f) }

    val fraction = if (isDragging) {
        dragFraction
    } else {
        (positionMs.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f)
    }
    val bufferedFraction = (bufferedMs.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f)
    val trackHeight by animateDpAsState(
        targetValue = if (isDragging) 6.dp else 3.5.dp,
        animationSpec = tween(140),
        label = "yt_track_height"
    )
    val thumbSize by animateDpAsState(
        targetValue = if (isDragging) 18.dp else 13.dp,
        animationSpec = tween(140),
        label = "yt_thumb_size"
    )

    Slider(
        value = fraction,
        onValueChange = { value ->
            if (!isDragging) {
                isDragging = true
                onScrubbingChange(true)
            }
            dragFraction = value
        },
        onValueChangeFinished = {
            isDragging = false
            onScrubbingChange(false)
            onSeekTo((dragFraction * safeDuration).toLong())
        },
        thumb = {
            Box(
                modifier = Modifier
                    .size(thumbSize)
                    .clip(CircleShape)
                    .background(YouTubeRed)
                    .border(1.5.dp, Color.White.copy(alpha = if (isDragging) 0.9f else 0f), CircleShape)
            )
        },
        track = { sliderState ->
            val activeFraction = sliderState.value.coerceIn(0f, 1f)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(trackHeight)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.28f))
            ) {
                if (bufferedFraction > activeFraction) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(bufferedFraction)
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.42f))
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth(activeFraction)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .background(YouTubeRed)
                )
                // Draw crisp dark chapter segment dividers across the progress track
                if (chapters.size > 1) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        chapters.drop(1).forEach { chapter ->
                            val x = (chapter.startMs.toFloat() / safeDuration.toFloat()).coerceIn(0.02f, 0.98f) * size.width
                            drawLine(
                                color = Color.Black.copy(alpha = 0.85f),
                                start = Offset(x, 0f),
                                end = Offset(x, size.height),
                                strokeWidth = 2.dp.toPx()
                            )
                        }
                    }
                }
            }
        },
        colors = SliderDefaults.colors(
            thumbColor = YouTubeRed,
            activeTrackColor = YouTubeRed,
            inactiveTrackColor = Color.White.copy(alpha = 0.28f)
        ),
        modifier = modifier
            .fillMaxWidth()
            .height(28.dp)
            .testTag("video_player_seek_slider")
    )
}

@Composable
internal fun ScreenLockedOverlay(
    showUnlockPrompt: Boolean,
    onUnlock: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = showUnlockPrompt,
        enter = fadeIn(tween(150)),
        exit = fadeOut(tween(220)),
        modifier = modifier
    ) {
        Surface(
            shape = CircleShape,
            color = Color.Black.copy(alpha = 0.82f),
            modifier = Modifier
                .border(1.dp, Color.White.copy(alpha = 0.22f), CircleShape)
                .clip(CircleShape)
                .clickable(onClick = onUnlock)
                .testTag("video_player_unlock_btn")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.LockOpen,
                    contentDescription = "Unlock screen",
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "Unlock",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun VideoDescriptionChaptersSheet(
    track: MediaTrack,
    resolutionLabel: String,
    codecBitrateLabel: String,
    durationMs: Long,
    positionMs: Long,
    chapters: List<VideoChapterItem>,
    transcriptLines: List<LyricLine>,
    initialShowSummary: Boolean = false,
    onSeekTo: (Long) -> Unit,
    onOpenUrl: (String) -> Unit = {},
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false)
    var showTranscript by remember { mutableStateOf(false) }
    var showSummary by remember(track.id, initialShowSummary) { mutableStateOf(initialShowSummary) }

    val summarySourceText = remember(track, chapters, transcriptLines) {
        buildString {
            if (transcriptLines.isNotEmpty()) {
                transcriptLines.forEach { appendLine(it.text) }
            }
            if (track.comment.isNotBlank()) {
                appendLine(track.comment)
            }
            if (chapters.isNotEmpty()) {
                append("Video chapters cover: ")
                appendLine(chapters.joinToString(". ") { "${it.title} starting at ${formatDuration(it.startMs)}" })
            }
            appendLine("${track.title} by ${com.tanmaydatta.onecraft.ui.components.cleanArtistLabel(track)} in $resolutionLabel ($codecBitrateLabel), duration ${formatDuration(durationMs)}.")
        }
    }
    val offlineSummary = remember(summarySourceText, showSummary) {
        if (showSummary) {
            com.tanmaydatta.onecraft.nativecore.OneCraftCoreBridge.summarizeTextOffline(summarySourceText, maxBullets = 3)
        } else null
    }
    val channelHandle = remember(track.artist) {
        val raw = com.tanmaydatta.onecraft.ui.components.cleanArtistLabel(track).replace(Regex("[^A-Za-z0-9]"), "")
        "@" + raw.ifBlank { "OneCraftCreator" }
    }
    val dateLabel = remember(track.dateAdded) {
        if (track.dateAdded > 0L) {
            java.text.SimpleDateFormat("d MMM yyyy", java.util.Locale.getDefault())
                .format(java.util.Date(track.dateAdded))
        } else "Local Vault"
    }
    val extractedLinks = remember(track.comment) {
        Regex("https?://[^\\s]+|@[A-Za-z0-9_.-]+")
            .findAll(track.comment)
            .map { it.value }
            .distinct()
            .take(4)
            .toList()
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xFF181818),
        contentColor = Color.White,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(vertical = 10.dp)
                    .width(38.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.28f))
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp)
                .padding(bottom = 36.dp)
                .testTag("video_description_sheet"),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Description",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("video_description_close_btn")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close description",
                        tint = Color.White
                    )
                }
            }

            Text(
                text = track.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )

            // 3 Dark Rounded Stat Cards (Likes / Quality, Views / Bitrate, Date / Duration)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFF242424),
                    modifier = Modifier.weight(1f)
                ) {
                    MetricStatColumn(
                        value = resolutionLabel,
                        label = if (track.isLiked) "Liked • Quality" else "Quality",
                        modifier = Modifier.padding(vertical = 12.dp, horizontal = 6.dp)
                    )
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFF242424),
                    modifier = Modifier.weight(1f)
                ) {
                    MetricStatColumn(
                        value = if (track.playCount > 0) "${track.playCount} views" else codecBitrateLabel,
                        label = "Views / Stream",
                        modifier = Modifier.padding(vertical = 12.dp, horizontal = 6.dp)
                    )
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFF242424),
                    modifier = Modifier.weight(1f)
                ) {
                    MetricStatColumn(
                        value = formatDuration(durationMs),
                        label = dateLabel,
                        modifier = Modifier.padding(vertical = 12.dp, horizontal = 6.dp)
                    )
                }
            }

            // #242424 Description Box with Clickable URL / Handle Pills
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color(0xFF242424),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = track.comment.ifBlank {
                            "${track.title}\nStored offline in ${track.folderPath.ifBlank { "OneCraft Library" }} • $codecBitrateLabel"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFE5E5E5)
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item("handle_pill") {
                            Surface(
                                shape = CircleShape,
                                color = Color(0xFF323232),
                                modifier = Modifier.clickable { }
                            ) {
                                Text(
                                    text = channelHandle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFF3EA6FF),
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                        items(extractedLinks, key = { it }) { link ->
                            Surface(
                                shape = CircleShape,
                                color = Color(0xFF323232),
                                modifier = Modifier.clickable {
                                    if (link.startsWith("http")) onOpenUrl(link)
                                }
                            ) {
                                Text(
                                    text = link.take(32),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFF3EA6FF),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Offline Rust Extractive Summarizer ("✦ Summarise the video")
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color(0xFF242424),
                border = BorderStroke(0.5.dp, Color(0xFF3EA6FF).copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showSummary = !showSummary }
                            .testTag("video_summarise_offline_btn"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "✦ Summarise the video",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF8AB4F8),
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = if (showSummary) "Hide" else "Offline Rust",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFAAAAAA)
                        )
                    }
                    if (showSummary && offlineSummary != null) {
                        HorizontalDivider(color = Color.White.copy(alpha = 0.10f))
                        offlineSummary.bullets.forEach { bullet ->
                            Text(
                                text = "• $bullet",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFF1F1F1)
                            )
                        }
                        if (offlineSummary.keywords.isNotEmpty()) {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(offlineSummary.keywords, key = { "kw_$it" }) { kw ->
                                    Surface(
                                        shape = CircleShape,
                                        color = Color(0xFF323232)
                                    ) {
                                        Text(
                                            text = "#$kw",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color(0xFFCCCCCC),
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Clickable Timestamp Chapter List
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Chapters",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                chapters.forEach { chapter ->
                    val isCurrent = positionMs in chapter.startMs..chapter.endMs
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isCurrent) Color.White.copy(alpha = 0.12f) else Color.Transparent)
                            .clickable { onSeekTo(chapter.startMs) }
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                            .testTag("video_chapter_ts_${chapter.index}"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = formatDuration(chapter.startMs),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF3EA6FF)
                        )
                        Text(
                            text = chapter.title,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Normal,
                            color = Color.White,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Horizontal Chapters Thumbnail Carousel
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(chapters, key = { "chap_card_${it.index}" }) { chapter ->
                    val isCurrent = positionMs in chapter.startMs..chapter.endMs
                    Column(
                        modifier = Modifier
                            .width(154.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF212121))
                            .border(
                                width = if (isCurrent) 1.5.dp else 0.5.dp,
                                color = if (isCurrent) YouTubeRed else Color.White.copy(alpha = 0.12f),
                                shape = RoundedCornerShape(12.dp)
                            )
                            .clickable { onSeekTo(chapter.startMs) }
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(16f / 9f)
                                .background(Color(0xFF1A1A1A))
                        ) {
                            val thumbModel = track.artworkUriString?.takeIf { it.isNotBlank() } ?: track.uriString
                            val req = rememberVideoFrameImageRequest(thumbModel, widthPx = 320, heightPx = 180)
                            AsyncImage(
                                model = req,
                                contentDescription = chapter.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = Color.Black.copy(alpha = 0.80f),
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(6.dp)
                            ) {
                                Text(
                                    text = formatDuration(chapter.startMs),
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    color = Color(0xFF3EA6FF),
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(
                            text = chapter.title,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp)
                        )
                    }
                }
            }

            // Transcript Section
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color(0xFF242424),
                border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.10f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showTranscript = !showTranscript }
                            .testTag("video_toggle_transcript_btn"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Subtitles,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = if (showTranscript) "Hide transcript" else "Show transcript",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.7f)
                        )
                    }

                    if (showTranscript) {
                        Spacer(modifier = Modifier.height(10.dp))
                        HorizontalDivider(color = Color.White.copy(alpha = 0.10f))
                        Spacer(modifier = Modifier.height(10.dp))
                        if (transcriptLines.isEmpty()) {
                            Text(
                                text = "No synced transcript or lyrics loaded for this video yet. Embedded captions appear live on the video when enabled.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.65f)
                            )
                        } else {
                            val activeIndex = remember(transcriptLines, positionMs) {
                                transcriptLines.indexOfLast { it.timeMs <= positionMs }.coerceAtLeast(0)
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                transcriptLines.forEachIndexed { idx, line ->
                                    val isActive = idx == activeIndex
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (isActive) Color.White.copy(alpha = 0.14f) else Color.Transparent)
                                            .clickable { onSeekTo(line.timeMs) }
                                            .padding(horizontal = 8.dp, vertical = 6.dp),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Text(
                                            text = formatDuration(line.timeMs),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF3EA6FF)
                                        )
                                        Text(
                                            text = line.text,
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal,
                                            color = if (isActive) Color.White else Color.White.copy(alpha = 0.76f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricStatColumn(
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.65f),
            maxLines = 1
        )
    }
}

@Composable
internal fun VideoSettingsModalSheet(
    page: VideoSettingsSheetPage?,
    qualityLabel: String,
    selectedQualityPreset: VideoQualityPreset,
    aspectRatioMode: VideoAspectRatioMode,
    playbackSpeed: Float,
    captionsLabel: String,
    captionOptions: List<VideoTrackOption>,
    audioTrackLabel: String,
    audioOptions: List<VideoTrackOption>,
    loopVideo: Boolean,
    ambientMode: Boolean,
    stableVolume: Boolean,
    sleepTimerLabel: String,
    activeSleepTimer: VideoSleepTimerOption,
    onNavigate: (VideoSettingsSheetPage) -> Unit,
    onSelectQualityPreset: (VideoQualityPreset) -> Unit,
    onSelectAspectRatio: (VideoAspectRatioMode) -> Unit,
    onSelectSpeed: (Float) -> Unit,
    onSelectCaption: (VideoTrackOption?) -> Unit,
    onSelectAudioTrack: (VideoTrackOption) -> Unit,
    onLockScreen: () -> Unit,
    onToggleLoopVideo: (Boolean) -> Unit,
    onToggleAmbientMode: (Boolean) -> Unit,
    onToggleStableVolume: (Boolean) -> Unit,
    onSelectSleepTimer: (VideoSleepTimerOption) -> Unit,
    onDismiss: () -> Unit
) {
    AnimatedVisibility(
        visible = page != null,
        enter = fadeIn(tween(160)),
        exit = fadeOut(tween(160)),
        modifier = Modifier.fillMaxSize()
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.56f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
                .safeDrawingPadding()
                .padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = YouTubeSheetBg,
                tonalElevation = 8.dp,
                shadowElevation = 16.dp,
                modifier = Modifier
                    .widthIn(min = 280.dp, max = 380.dp)
                    .fillMaxWidth(0.92f)
                    .heightIn(max = 390.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
                    .testTag("video_settings_sheet")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(top = 10.dp, bottom = 10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .width(36.dp)
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.30f))
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    when (page) {
                        VideoSettingsSheetPage.MAIN -> {
                            SettingsNavRow(
                                icon = Icons.Rounded.HighQuality,
                                title = "Quality",
                                trailingValue = if (selectedQualityPreset == VideoQualityPreset.AUTO) {
                                    "Auto ($qualityLabel)"
                                } else {
                                    selectedQualityPreset.label
                                },
                                testTag = "video_setting_quality",
                                onClick = { onNavigate(VideoSettingsSheetPage.QUALITY) }
                            )
                            SettingsNavRow(
                                icon = Icons.Rounded.SlowMotionVideo,
                                title = "Playback speed",
                                trailingValue = formatYouTubeSpeed(playbackSpeed),
                                testTag = "video_setting_speed",
                                onClick = { onNavigate(VideoSettingsSheetPage.SPEED) }
                            )
                            SettingsNavRow(
                                icon = Icons.Rounded.ClosedCaption,
                                title = "Captions",
                                trailingValue = captionsLabel,
                                testTag = "video_setting_captions",
                                onClick = { onNavigate(VideoSettingsSheetPage.CAPTIONS) }
                            )
                            SettingsNavRow(
                                icon = Icons.Rounded.RecordVoiceOver,
                                title = "Audio track",
                                trailingValue = audioTrackLabel,
                                testTag = "video_setting_audio_track",
                                onClick = { onNavigate(VideoSettingsSheetPage.AUDIO_TRACK) }
                            )
                            SettingsActionRow(
                                icon = Icons.Rounded.Lock,
                                title = "Lock screen",
                                testTag = "video_setting_lock_screen",
                                onClick = {
                                    onDismiss()
                                    onLockScreen()
                                }
                            )
                            SettingsNavRow(
                                icon = Icons.Rounded.AspectRatio,
                                title = "Aspect ratio",
                                trailingValue = aspectRatioMode.label,
                                testTag = "video_setting_aspect",
                                onClick = { onNavigate(VideoSettingsSheetPage.ASPECT_RATIO) }
                            )
                            SettingsNavRow(
                                icon = Icons.Rounded.Settings,
                                title = "More",
                                trailingValue = "",
                                testTag = "video_setting_more",
                                onClick = { onNavigate(VideoSettingsSheetPage.MORE) }
                            )
                        }

                        VideoSettingsSheetPage.QUALITY -> {
                            SettingsSubHeader(
                                title = "Video quality ($qualityLabel)",
                                onBack = { onNavigate(VideoSettingsSheetPage.MAIN) }
                            )
                            VideoQualityPreset.entries.forEach { preset ->
                                SettingsCheckRow(
                                    label = if (preset == VideoQualityPreset.AUTO) {
                                        "Auto ($qualityLabel)"
                                    } else {
                                        preset.label
                                    },
                                    selected = selectedQualityPreset == preset,
                                    onClick = {
                                        onSelectQualityPreset(preset)
                                        onDismiss()
                                    }
                                )
                            }
                        }

                        VideoSettingsSheetPage.MORE -> {
                            SettingsSubHeader(
                                title = "Additional settings",
                                onBack = { onNavigate(VideoSettingsSheetPage.MAIN) }
                            )
                            SettingsToggleRow(
                                icon = Icons.Rounded.RepeatOne,
                                title = "Loop video",
                                checked = loopVideo,
                                testTag = "video_setting_loop_toggle",
                                onCheckedChange = onToggleLoopVideo
                            )
                            SettingsToggleRow(
                                icon = Icons.Rounded.Tv,
                                title = "Ambient mode",
                                checked = ambientMode,
                                testTag = "video_setting_ambient_toggle",
                                onCheckedChange = onToggleAmbientMode
                            )
                            SettingsToggleRow(
                                icon = Icons.Rounded.GraphicEq,
                                title = "Stable volume",
                                checked = stableVolume,
                                testTag = "video_setting_stable_volume_toggle",
                                onCheckedChange = onToggleStableVolume
                            )
                            SettingsNavRow(
                                icon = Icons.Rounded.Bedtime,
                                title = "Sleep timer",
                                trailingValue = sleepTimerLabel,
                                testTag = "video_setting_sleep_timer",
                                onClick = { onNavigate(VideoSettingsSheetPage.SLEEP_TIMER) }
                            )
                        }

                        VideoSettingsSheetPage.SPEED -> {
                            SettingsSubHeader(
                                title = "Playback speed",
                                onBack = { onNavigate(VideoSettingsSheetPage.MAIN) }
                            )
                            YOUTUBE_PLAYBACK_SPEEDS.forEach { speed ->
                                val selected = abs(playbackSpeed - speed) < 0.01f
                                SettingsCheckRow(
                                    label = if (abs(speed - 1.0f) < 0.01f) "Normal (1x)" else formatYouTubeSpeed(speed),
                                    selected = selected,
                                    onClick = {
                                        onSelectSpeed(speed)
                                        onDismiss()
                                    }
                                )
                            }
                        }

                        VideoSettingsSheetPage.ASPECT_RATIO -> {
                            SettingsSubHeader(
                                title = "Aspect ratio",
                                onBack = { onNavigate(VideoSettingsSheetPage.MAIN) }
                            )
                            VideoAspectRatioMode.entries.forEach { mode ->
                                SettingsCheckRow(
                                    label = when (mode) {
                                        VideoAspectRatioMode.FIT -> "Fit to screen"
                                        VideoAspectRatioMode.FILL -> "Stretch to fill"
                                        VideoAspectRatioMode.ZOOM -> "Zoom to fill"
                                    },
                                    selected = aspectRatioMode == mode,
                                    onClick = {
                                        onSelectAspectRatio(mode)
                                        onDismiss()
                                    }
                                )
                            }
                        }

                        VideoSettingsSheetPage.CAPTIONS -> {
                            SettingsSubHeader(
                                title = "Captions",
                                onBack = { onNavigate(VideoSettingsSheetPage.MAIN) }
                            )
                            val anySelected = captionOptions.any { it.isSelected }
                            SettingsCheckRow(
                                label = "Off",
                                selected = !anySelected,
                                onClick = {
                                    onSelectCaption(null)
                                    onDismiss()
                                }
                            )
                            if (captionOptions.isEmpty()) {
                                Text(
                                    text = "No embedded subtitle tracks in this video",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.62f),
                                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
                                )
                            } else {
                                captionOptions.forEach { opt ->
                                    SettingsCheckRow(
                                        label = opt.label,
                                        selected = opt.isSelected,
                                        onClick = {
                                            onSelectCaption(opt)
                                            onDismiss()
                                        }
                                    )
                                }
                            }
                        }

                        VideoSettingsSheetPage.AUDIO_TRACK -> {
                            SettingsSubHeader(
                                title = "Audio track",
                                onBack = { onNavigate(VideoSettingsSheetPage.MAIN) }
                            )
                            if (audioOptions.isEmpty()) {
                                Text(
                                    text = "Default audio track",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.White.copy(alpha = 0.75f),
                                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)
                                )
                            } else {
                                audioOptions.forEach { opt ->
                                    SettingsCheckRow(
                                        label = opt.label,
                                        selected = opt.isSelected,
                                        onClick = {
                                            onSelectAudioTrack(opt)
                                            onDismiss()
                                        }
                                    )
                                }
                            }
                        }

                        VideoSettingsSheetPage.SLEEP_TIMER -> {
                            SettingsSubHeader(
                                title = "Sleep timer",
                                onBack = { onNavigate(VideoSettingsSheetPage.MORE) }
                            )
                            VideoSleepTimerOption.entries.forEach { opt ->
                                SettingsCheckRow(
                                    label = opt.label,
                                    selected = activeSleepTimer == opt,
                                    onClick = {
                                        onSelectSleepTimer(opt)
                                        onDismiss()
                                    }
                                )
                            }
                        }

                        null -> Unit
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsSubHeader(
    title: String,
    onBack: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onBack)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
            contentDescription = "Back",
            tint = Color.White,
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
    HorizontalDivider(
        color = Color.White.copy(alpha = 0.10f),
        modifier = Modifier.padding(bottom = 4.dp)
    )
}

@Composable
private fun SettingsNavRow(
    icon: ImageVector,
    title: String,
    trailingValue: String,
    testTag: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 12.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(22.dp)
        )
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = Color.White,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (trailingValue.isNotBlank()) {
            Text(
                text = trailingValue,
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.65f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.65f),
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun SettingsActionRow(
    icon: ImageVector,
    title: String,
    testTag: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 12.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(22.dp)
        )
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = Color.White,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun SettingsToggleRow(
    icon: ImageVector,
    title: String,
    checked: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 18.dp, vertical = 8.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(22.dp)
        )
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = Color.White,
            modifier = Modifier.weight(1f)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color(0xFF1F1F1F),
                checkedTrackColor = Color.White,
                uncheckedThumbColor = Color(0xFFB5B5B5),
                uncheckedTrackColor = Color.White.copy(alpha = 0.16f),
                uncheckedBorderColor = Color.White.copy(alpha = 0.35f)
            )
        )
    }
}

@Composable
private fun SettingsCheckRow(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(modifier = Modifier.size(20.dp), contentAlignment = Alignment.Center) {
            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = "Selected",
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = if (selected) Color.White else Color.White.copy(alpha = 0.84f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
internal fun MoreVideosOverlay(
    visible: Boolean,
    videos: List<MediaTrack>,
    currentTrackId: String,
    onSelectVideo: (MediaTrack) -> Unit,
    onDismiss: () -> Unit
) {
    AnimatedVisibility(
        visible = visible,
        enter = slideInVertically(initialOffsetY = { it / 2 }) + fadeIn(tween(180)),
        exit = slideOutVertically(targetOffsetY = { it / 2 }) + fadeOut(tween(160)),
        modifier = Modifier.fillMaxSize()
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.86f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
                .testTag("video_more_videos_overlay")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .safeDrawingPadding()
                    .padding(vertical = 12.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    ),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "More videos",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("video_more_videos_close_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close more videos",
                            tint = Color.White
                        )
                    }
                }

                val otherVideos = remember(videos, currentTrackId) {
                    videos.filter { it.id != currentTrackId }
                }

                if (otherVideos.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No other videos in your library yet",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.7f)
                        )
                    }
                } else {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    ) {
                        items(otherVideos, key = { it.id }) { item ->
                            MoreVideoCard(
                                video = item,
                                onClick = {
                                    onSelectVideo(item)
                                    onDismiss()
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MoreVideoCard(
    video: MediaTrack,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .width(236.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .testTag("more_video_card_${video.id}")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xFF1A1A1A)),
            contentAlignment = Alignment.Center
        ) {
            val thumbModel = video.artworkUriString?.takeIf { it.isNotBlank() } ?: video.uriString
            val req = rememberVideoFrameImageRequest(thumbModel, widthPx = 480, heightPx = 270)
            AsyncImage(
                model = req,
                contentDescription = video.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            if (video.durationMs > 0L) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = Color.Black.copy(alpha = 0.80f),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(6.dp)
                ) {
                    Text(
                        text = formatDuration(video.durationMs),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = video.title,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = Color(0xFFF1F1F1),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = video.artist.substringBefore(" • ").takeIf { it.isNotBlank() && it != "Unknown Artist" } ?: "OneCraft",
            style = MaterialTheme.typography.labelSmall,
            color = Color(0xFFAAAAAA),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

internal fun formatYouTubeSpeed(speed: Float): String {
    return when {
        abs(speed - 1.0f) < 0.01f -> "Normal"
        speed % 1f == 0f -> "${speed.toInt()}x"
        else -> "${speed}x"
    }
}
