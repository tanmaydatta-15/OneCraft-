/*
 * Preserved OneCraft legacy player composables referenced by PlayerLayouts.kt,
 * NowPlayingPlayer.kt, and MiniPlayer.kt while Batch 2 OpenTune ui/player/ files are active.
 */
package com.tanmaydatta.onecraft.ui.player

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.Player
import com.tanmaydatta.onecraft.data.model.MediaTrack
import com.tanmaydatta.onecraft.metadata.LyricsProvider
import com.tanmaydatta.onecraft.metadata.LyricsUiState
import com.tanmaydatta.onecraft.ui.theme.GlassFeel
import com.tanmaydatta.onecraft.ui.theme.LocalDisableBlendEffects
import com.tanmaydatta.onecraft.ui.theme.LocalOneCraftHaptics
import com.tanmaydatta.onecraft.ui.theme.LocalReduceAnimation
import com.tanmaydatta.onecraft.ui.theme.LocalReduceDynamicBlur
import com.tanmaydatta.onecraft.ui.theme.TabularMonoTextStyle
import com.tanmaydatta.onecraft.ui.theme.glassPressScale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.launch

// --- Preserved OneCraft legacy from EchoMotion.kt ---
@Composable
fun rememberSpinningAngle(
    isPlaying: Boolean,
    degreesPerSecond: Float = 38f
): Float {
    val reduceAnim = LocalReduceAnimation.current
    var angle by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(isPlaying, reduceAnim, degreesPerSecond) {
        if (!isPlaying || reduceAnim) return@LaunchedEffect
        var lastNanos = 0L
        while (true) {
            withFrameNanos { frameNanos ->
                if (lastNanos != 0L) {
                    val deltaSec = (frameNanos - lastNanos) / 1_000_000_000f
                    angle = (angle + degreesPerSecond * deltaSec) % 360f
                }
                lastNanos = frameNanos
            }
        }
    }
    return angle
}

@Composable
fun rememberTonearmAngle(isPlaying: Boolean): Float {
    val reduceAnim = LocalReduceAnimation.current
    val target = if (isPlaying) 22f else 4f
    val animated by animateFloatAsState(
        targetValue = target,
        animationSpec = if (reduceAnim) tween(100) else spring(dampingRatio = 0.72f, stiffness = 260f),
        label = "tonearm_angle"
    )
    return animated
}

@Composable
private fun rememberInfiniteFloat(
    initialValue: Float,
    targetValue: Float,
    durationMillis: Int,
    repeatMode: RepeatMode,
    label: String
): Float {
    val transition = rememberInfiniteTransition(label = label)
    val value by transition.animateFloat(
        initialValue = initialValue,
        targetValue = targetValue,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = durationMillis, easing = LinearEasing),
            repeatMode = repeatMode
        ),
        label = "${label}_val"
    )
    return value
}

@Composable
fun rememberHaloPulse(isPlaying: Boolean): Float {
    val reduceAnim = LocalReduceAnimation.current
    if (!isPlaying || reduceAnim) return 1f
    return rememberInfiniteFloat(
        initialValue = 0.94f,
        targetValue = 1.07f,
        durationMillis = 1900,
        repeatMode = RepeatMode.Reverse,
        label = "echo_halo_pulse"
    )
}

@Composable
fun EchoAmbientBackdrop(
    vibrant: Color,
    dominant: Color,
    deepBackdrop: Color,
    isPlaying: Boolean,
    modifier: Modifier = Modifier
) {
    val reduceAnim = LocalReduceAnimation.current
    val reduceBlur = LocalReduceDynamicBlur.current
    val disableBlend = LocalDisableBlendEffects.current

    val phase = if (!isPlaying || reduceAnim || disableBlend) {
        0f
    } else {
        rememberInfiniteFloat(
            initialValue = 0f,
            targetValue = (Math.PI * 2.0).toFloat(),
            durationMillis = 16000,
            repeatMode = RepeatMode.Restart,
            label = "echo_ambient_drift"
        )
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        drawRect(color = deepBackdrop)
        if (disableBlend) return@Canvas

        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas
        val orbAlpha = if (reduceBlur) 0.24f else 0.42f

        val cx1 = w * (0.28f + 0.12f * cos(phase))
        val cy1 = h * (0.26f + 0.08f * sin(phase))
        val r1 = (w * 0.85f).coerceAtLeast(1f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(vibrant.copy(alpha = orbAlpha), Color.Transparent),
                center = Offset(cx1, cy1),
                radius = r1
            ),
            center = Offset(cx1, cy1),
            radius = r1
        )

        val cx2 = w * (0.74f + 0.10f * sin(phase * 0.8f))
        val cy2 = h * (0.64f + 0.09f * cos(phase * 0.8f))
        val r2 = (w * 0.92f).coerceAtLeast(1f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(dominant.copy(alpha = (orbAlpha + 0.14f).coerceAtMost(0.7f)), Color.Transparent),
                center = Offset(cx2, cy2),
                radius = r2
            ),
            center = Offset(cx2, cy2),
            radius = r2
        )
    }
}

// --- Preserved OneCraft legacy from LyricsView.kt ---
@Composable
fun OpenTuneLyricsView(
    track: MediaTrack,
    lyricsState: LyricsUiState,
    positionMs: Long,
    blurUnfocusedLyrics: Boolean,
    wordByWordLyrics: Boolean,
    accentColor: Color,
    deepColor: Color,
    onSeekTo: (Long) -> Unit,
    onSelectProvider: (LyricsProvider, MediaTrack) -> Unit,
    onSearchManually: (MediaTrack, String, String, LyricsProvider) -> Unit,
    onAdjustOffset: (Long) -> Unit,
    onResetOffset: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    var showRomanized by remember { mutableStateOf(false) }
    var showManualSearch by remember { mutableStateOf(false) }

    val result = lyricsState.activeResult
    val effectivePos = (positionMs + lyricsState.syncOffsetMs).coerceAtLeast(0L)

    val activeIndex = remember(result, effectivePos) {
        if (result == null || !result.isSynced || result.lines.isEmpty()) -1
        else {
            val idx = result.lines.indexOfLast { it.timeMs <= effectivePos }
            idx.coerceAtLeast(0)
        }
    }

    LaunchedEffect(activeIndex) {
        if (activeIndex >= 0 && result?.isSynced == true) {
            listState.animateScrollToItem((activeIndex - 1).coerceAtLeast(0))
        }
    }

    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Provider tabs + Tools bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LyricsProvider.entries.forEach { provider ->
                val selected = lyricsState.activeProvider == provider
                val hasData = lyricsState.results[provider]?.hasLyrics == true
                Surface(
                    shape = CircleShape,
                    color = if (selected) accentColor else Color.White.copy(alpha = 0.12f),
                    border = BorderStroke(
                        1.dp,
                        if (selected) accentColor else Color.White.copy(alpha = if (hasData) 0.28f else 0.12f)
                    ),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .clickable { onSelectProvider(provider, track) }
                        .testTag("lyrics_provider_${provider.name.lowercase()}")
                ) {
                    Text(
                        text = provider.label + if (hasData) " ✓" else "",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (selected) Color.Black else Color.White,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }

            // Romanize helper toggle
            Surface(
                shape = CircleShape,
                color = if (showRomanized) accentColor.copy(alpha = 0.26f) else Color.White.copy(alpha = 0.10f),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(CircleShape)
                    .clickable { showRomanized = !showRomanized }
                    .testTag("lyrics_romanize_btn")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(Icons.Rounded.Translate, null, tint = Color.White, modifier = Modifier.size(16.dp))
                    Text("Romanize", style = MaterialTheme.typography.labelSmall, color = Color.White)
                }
            }

            // Share PNG card
            Surface(
                shape = CircleShape,
                color = Color.White.copy(alpha = 0.12f),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(CircleShape)
                    .clickable {
                        val linesForCard = if (result != null && result.lines.isNotEmpty()) {
                            val start = (activeIndex.coerceAtLeast(0)).coerceAtMost((result.lines.size - 1).coerceAtLeast(0))
                            result.lines.drop(start).take(4).map { it.text }
                        } else {
                            result?.plainText?.lines()?.filter { it.isNotBlank() }?.take(4) ?: listOf(track.title)
                        }
                        scope.launch {
                            LyricsShareCard.shareLyricsAsImage(
                                context = context,
                                track = track,
                                lines = linesForCard,
                                accentColor = accentColor,
                                deepColor = deepColor
                            )
                        }
                    }
                    .testTag("lyrics_share_card_btn")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(Icons.Rounded.Image, null, tint = Color.White, modifier = Modifier.size(16.dp))
                    Text("Share Card", style = MaterialTheme.typography.labelSmall, color = Color.White)
                }
            }

            // Search manually
            IconButton(
                onClick = { showManualSearch = true },
                modifier = Modifier.minimumInteractiveComponentSize().testTag("lyrics_manual_search_btn")
            ) {
                Icon(Icons.Rounded.Search, contentDescription = "Search lyrics manually", tint = Color.White)
            }
        }

        // Sync Offset pill row
        if (result?.isSynced == true) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Sync offset: ${if (lyricsState.syncOffsetMs >= 0) "+" else ""}${lyricsState.syncOffsetMs} ms",
                    style = TabularMonoTextStyle,
                    color = Color.White.copy(alpha = 0.78f)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { onAdjustOffset(-250L) }, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(Icons.Rounded.Remove, contentDescription = "Delay lyrics -250ms", tint = Color.White)
                    }
                    IconButton(onClick = onResetOffset, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Reset offset", tint = Color.White)
                    }
                    IconButton(onClick = { onAdjustOffset(250L) }, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(Icons.Rounded.Add, contentDescription = "Advance lyrics +250ms", tint = Color.White)
                    }
                    IconButton(
                        onClick = {
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            val text = result.lines.joinToString("\n") { it.text }.ifBlank { result.plainText }
                            cm.setPrimaryClip(ClipData.newPlainText("Lyrics", text))
                            Toast.makeText(context, "Lyrics copied", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy all lyrics", tint = Color.White)
                    }
                }
            }
        }

        // Main lyrics surface
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            when {
                lyricsState.isLoading && result == null -> {
                    Column(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressIndicator(color = accentColor)
                        Text("Fetching ${lyricsState.activeProvider.label} lyrics…", color = Color.White.copy(alpha = 0.8f))
                    }
                }

                result == null || !result.hasLyrics -> {
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = lyricsState.errorMessage ?: "No lyrics found for this track yet.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                        OutlinedButton(
                            onClick = { showManualSearch = true },
                            shape = CircleShape,
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f))
                        ) {
                            Icon(Icons.Rounded.Search, null, tint = Color.White)
                            Spacer(Modifier.width(6.dp))
                            Text("Search Manually", color = Color.White)
                        }
                    }
                }

                result.lines.isNotEmpty() -> {
                    LazyColumn(
                        state = listState,
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 28.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        itemsIndexed(result.lines) { idx, line ->
                            val isActive = idx == activeIndex
                            val isNear = activeIndex < 0 || kotlin.math.abs(idx - activeIndex) <= 1
                            val nextTs = result.lines.getOrNull(idx + 1)?.timeMs ?: (line.timeMs + 3500L)
                            val lineProgress = if (isActive && wordByWordLyrics && result.isSynced) {
                                val span = (nextTs - line.timeMs).coerceAtLeast(400L)
                                ((effectivePos - line.timeMs).toFloat() / span.toFloat()).coerceIn(0f, 1f)
                            } else {
                                if (isActive) 1f else 0f
                            }

                            val displayLine = if (showRomanized) romanizeOffline(line.text) else line.text
                            val words = remember(displayLine) { displayLine.split(" ") }
                            val textColor by animateColorAsState(
                                targetValue = when {
                                    isActive -> Color.White
                                    !result.isSynced -> Color.White.copy(alpha = 0.92f)
                                    else -> Color.White.copy(alpha = 0.44f)
                                },
                                animationSpec = tween(220),
                                label = "lyric_line_color"
                            )

                            val blurMod = if (blurUnfocusedLyrics && result.isSynced && !isNear) {
                                Modifier.blur(1.5.dp).alpha(0.55f)
                            } else {
                                Modifier
                            }

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .then(blurMod)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable(enabled = result.isSynced) {
                                        onSeekTo((line.timeMs - lyricsState.syncOffsetMs).coerceAtLeast(0L))
                                    }
                                    .padding(vertical = 4.dp, horizontal = 4.dp)
                            ) {
                                if (isActive && wordByWordLyrics && result.isSynced && words.size > 1) {
                                    val litCount = ((lineProgress * words.size).toInt() + 1).coerceIn(1, words.size)
                                    Text(
                                        text = buildAnnotatedString {
                                            words.forEachIndexed { wIdx, word ->
                                                withStyle(
                                                    SpanStyle(
                                                        color = if (wIdx < litCount) Color.White else Color.White.copy(alpha = 0.48f),
                                                        fontWeight = if (wIdx < litCount) FontWeight.ExtraBold else FontWeight.SemiBold
                                                    )
                                                ) {
                                                    append(word)
                                                    if (wIdx < words.lastIndex) append(" ")
                                                }
                                            }
                                        },
                                        fontSize = 23.sp,
                                        lineHeight = 31.sp
                                    )
                                } else {
                                    Text(
                                        text = displayLine,
                                        fontSize = if (isActive) 23.sp else 18.sp,
                                        lineHeight = if (isActive) 31.sp else 26.sp,
                                        fontWeight = if (isActive) FontWeight.ExtraBold else FontWeight.SemiBold,
                                        color = textColor
                                    )
                                }
                            }
                        }
                    }
                }

                else -> {
                    val plain = if (showRomanized) romanizeOffline(result.plainText) else result.plainText
                    LazyColumn(
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 20.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        item {
                            Text(
                                text = plain,
                                fontSize = 18.sp,
                                lineHeight = 28.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color.White.copy(alpha = 0.92f)
                            )
                        }
                    }
                }
            }
        }
    }

    if (showManualSearch) {
        var titleDraft by remember(track.id) { mutableStateOf(lyricsState.customQueryTitle.ifBlank { track.title }) }
        var artistDraft by remember(track.id) { mutableStateOf(lyricsState.customQueryArtist) }
        AlertDialog(
            onDismissRequest = { showManualSearch = false },
            title = { Text("Search Lyrics", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = titleDraft,
                        onValueChange = { titleDraft = it },
                        label = { Text("Song Title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = artistDraft,
                        onValueChange = { artistDraft = it },
                        label = { Text("Artist (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSearchManually(track, titleDraft, artistDraft, lyricsState.activeProvider)
                        showManualSearch = false
                    },
                    shape = CircleShape
                ) {
                    Text("Fetch")
                }
            },
            dismissButton = {
                TextButton(onClick = { showManualSearch = false }) { Text("Cancel") }
            }
        )
    }
}

/**
 * Lightweight 100% offline phonetic romanizer helper for common Devanagari & accented scripts
 * (zero cloud dependency).
 */
private fun romanizeOffline(input: String): String {
    if (input.isBlank()) return input
    val normalized = java.text.Normalizer.normalize(input, java.text.Normalizer.Form.NFD)
        .replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
    val sb = StringBuilder(normalized.length)
    for (ch in normalized) {
        val mapped = when (ch) {
            'अ' -> "a"; 'आ' -> "aa"; 'इ' -> "i"; 'ई' -> "ee"; 'उ' -> "u"; 'ऊ' -> "oo"
            'ए' -> "e"; 'ऐ' -> "ai"; 'ओ' -> "o"; 'औ' -> "au"
            'क' -> "ka"; 'ख' -> "kha"; 'ग' -> "ga"; 'घ' -> "gha"
            'च' -> "cha"; 'छ' -> "chha"; 'ज' -> "ja"; 'झ' -> "jha"
            'ट' -> "ta"; 'ठ' -> "tha"; 'ड' -> "da"; 'ढ' -> "dha"; 'ण' -> "na"
            'त' -> "ta"; 'थ' -> "tha"; 'द' -> "da"; 'ध' -> "dha"; 'न' -> "na"
            'प' -> "pa"; 'फ' -> "pha"; 'ब' -> "ba"; 'भ' -> "bha"; 'म' -> "ma"
            'य' -> "ya"; 'र' -> "ra"; 'ल' -> "la"; 'व' -> "va"
            'श' -> "sha"; 'ष' -> "sha"; 'स' -> "sa"; 'ह' -> "ha"
            'ा' -> "a"; 'ि' -> "i"; 'ी' -> "ee"; 'ु' -> "u"; 'ू' -> "oo"
            'े' -> "e"; 'ै' -> "ai"; 'ो' -> "o"; 'ौ' -> "au"; 'ं' -> "n"; '्' -> ""
            else -> ch.toString()
        }
        sb.append(mapped)
    }
    return sb.toString()
}

// --- Preserved OneCraft legacy from PlayerButtons.kt ---
@Composable
fun OpenTuneWavyPlayPauseButton(
    isPlaying: Boolean,
    onClick: () -> Unit,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
    sizeDp: Dp = 72.dp,
    iconSizeDp: Dp = 36.dp,
    testTag: String = "player_play_pause_btn"
) {
    val reduceAnim = LocalReduceAnimation.current
    val haptics = LocalOneCraftHaptics.current
    val cornerDp by animateDpAsState(
        targetValue = if (isPlaying) 22.dp else sizeDp / 2f,
        animationSpec = if (reduceAnim) tween(80) else spring(dampingRatio = 0.65f, stiffness = 400f),
        label = "play_pause_morph"
    )
    val shape = RoundedCornerShape(cornerDp)

    Surface(
        shape = shape,
        color = containerColor,
        shadowElevation = 8.dp,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(sizeDp)
            .glassPressScale(pressedScale = 0.90f, feelOnPress = null)
            .clip(shape)
            .clickable {
                haptics.play(GlassFeel.Tap)
                onClick()
            }
            .testTag(testTag)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                contentDescription = if (isPlaying) "Pause" else "Play",
                tint = contentColor,
                modifier = Modifier.size(iconSizeDp)
            )
        }
    }
}

@Composable
fun OpenTuneTransportSkipButton(
    isNext: Boolean,
    onClick: () -> Unit,
    tint: Color,
    modifier: Modifier = Modifier
) {
    val haptics = LocalOneCraftHaptics.current
    IconButton(
        onClick = {
            haptics.play(GlassFeel.Tick)
            onClick()
        },
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(52.dp)
            .testTag(if (isNext) "player_skip_next_btn" else "player_skip_prev_btn")
    ) {
        Icon(
            imageVector = if (isNext) Icons.Rounded.SkipNext else Icons.Rounded.SkipPrevious,
            contentDescription = if (isNext) "Next track" else "Previous track",
            tint = tint,
            modifier = Modifier.size(34.dp)
        )
    }
}

@Composable
fun OpenTuneShuffleButton(
    enabled: Boolean,
    onClick: () -> Unit,
    activeColor: Color,
    inactiveColor: Color,
    modifier: Modifier = Modifier
) {
    val haptics = LocalOneCraftHaptics.current
    IconButton(
        onClick = {
            haptics.play(GlassFeel.Tick)
            onClick()
        },
        modifier = modifier
            .minimumInteractiveComponentSize()
            .testTag("player_shuffle_btn")
    ) {
        Icon(
            imageVector = Icons.Rounded.Shuffle,
            contentDescription = if (enabled) "Shuffle enabled" else "Shuffle disabled",
            tint = if (enabled) activeColor else inactiveColor,
            modifier = Modifier.size(23.dp)
        )
    }
}

@Composable
fun OpenTuneRepeatButton(
    repeatMode: Int,
    onClick: () -> Unit,
    activeColor: Color,
    inactiveColor: Color,
    modifier: Modifier = Modifier
) {
    val haptics = LocalOneCraftHaptics.current
    val isActive = repeatMode != Player.REPEAT_MODE_OFF
    IconButton(
        onClick = {
            haptics.play(GlassFeel.Tick)
            onClick()
        },
        modifier = modifier
            .minimumInteractiveComponentSize()
            .testTag("player_repeat_btn")
    ) {
        Icon(
            imageVector = if (repeatMode == Player.REPEAT_MODE_ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
            contentDescription = "Cycle repeat mode",
            tint = if (isActive) activeColor else inactiveColor,
            modifier = Modifier.size(23.dp)
        )
    }
}

@Composable
fun OpenTuneFavoriteButton(
    isLiked: Boolean,
    onClick: () -> Unit,
    activeColor: Color,
    inactiveColor: Color,
    modifier: Modifier = Modifier
) {
    val haptics = LocalOneCraftHaptics.current
    IconButton(
        onClick = {
            haptics.play(if (!isLiked) GlassFeel.Confirm else GlassFeel.Tick)
            onClick()
        },
        modifier = modifier
            .minimumInteractiveComponentSize()
            .testTag("player_favorite_btn")
    ) {
        Icon(
            imageVector = if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
            contentDescription = "Toggle favorite",
            tint = if (isLiked) activeColor else inactiveColor,
            modifier = Modifier.size(24.dp)
        )
    }
}

/**
 * OpenTune animated wavy progress seekbar: gently ripples when playing, flattens when paused,
 * and supports instant tap & drag scrubbing with 48dp touch height.
 */
@Composable
fun WavyPlayerSlider(
    positionMs: Long,
    durationMs: Long,
    isPlaying: Boolean,
    onSeekTo: (Long) -> Unit,
    activeColor: Color,
    inactiveColor: Color,
    modifier: Modifier = Modifier
) {
    val reduceAnim = LocalReduceAnimation.current
    val safeDur = durationMs.coerceAtLeast(1L)
    val liveProgress = (positionMs.toFloat() / safeDur.toFloat()).coerceIn(0f, 1f)

    var isScrubbing by remember { mutableStateOf(false) }
    var scrubProgress by remember { mutableFloatStateOf(liveProgress) }
    val displayProgress = if (isScrubbing) scrubProgress else liveProgress

    val waveAmp by animateFloatAsState(
        targetValue = if (isPlaying && !isScrubbing && !reduceAnim) 4.5f else 0f,
        animationSpec = tween(260),
        label = "wavy_amp"
    )

    val phase = if (isPlaying && !isScrubbing && !reduceAnim) rememberWavyPhase() else 0f

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .pointerInput(safeDur) {
                detectTapGestures { offset ->
                    val frac = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                    onSeekTo((frac * safeDur).toLong())
                }
            }
            .pointerInput(safeDur) {
                detectDragGestures(
                    onDragStart = { offset ->
                        isScrubbing = true
                        scrubProgress = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                    },
                    onDrag = { change, _ ->
                        change.consume()
                        scrubProgress = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                    },
                    onDragEnd = {
                        onSeekTo((scrubProgress * safeDur).toLong())
                        isScrubbing = false
                    },
                    onDragCancel = {
                        isScrubbing = false
                    }
                )
            }
            .testTag("wavy_player_seekbar"),
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(22.dp)
        ) {
            val midY = size.height / 2f
            val totalW = size.width
            val activeW = (totalW * displayProgress).coerceIn(0f, totalW)

            // Remaining track
            drawLine(
                color = inactiveColor,
                start = Offset(activeW, midY),
                end = Offset(totalW, midY),
                strokeWidth = 3.5.dp.toPx(),
                cap = StrokeCap.Round
            )

            // Active wavy track
            if (activeW > 1f) {
                val path = Path()
                val step = 4f
                var x = 0f
                val wavelength = 34.dp.toPx()
                while (x <= activeW) {
                    val angle = (x / wavelength) * (2f * PI.toFloat()) - phase
                    // Smooth taper near start and thumb
                    val env = ((x / 18f).coerceIn(0f, 1f)) * (((activeW - x) / 14f).coerceIn(0f, 1f))
                    val y = midY + sin(angle) * waveAmp * env * density
                    if (x == 0f) path.moveTo(0f, midY) else path.lineTo(x, y)
                    x += step
                }
                path.lineTo(activeW, midY)
                drawPath(
                    path = path,
                    color = activeColor,
                    style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            // Crisp pill thumb
            val thumbRadius = if (isScrubbing) 8.5.dp.toPx() else 6.5.dp.toPx()
            drawCircle(
                color = activeColor,
                radius = thumbRadius,
                center = Offset(activeW.coerceIn(thumbRadius, (totalW - thumbRadius).coerceAtLeast(thumbRadius)), midY)
            )
        }
    }
}

@Composable
private fun rememberWavyPhase(): Float {
    val inf = rememberInfiniteTransition(label = "wavy_phase")
    val phase by inf.animateFloat(
        initialValue = 0f,
        targetValue = (PI * 2.0).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wavy_phase_val"
    )
    return phase
}

