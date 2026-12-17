/*
 * OneCraft — OpenTune Synced & Word-by-Word Lyrics View
 * Copyright (C) 2025-2026 Tanmay Datta
 * Ported from OpenTune (justshivv/Opentune, GPL-3.0).
 * Supports LrcLib / Genius / Embedded tabs, word-by-word highlight, blurUnfocusedLyrics,
 * tap-to-seek, sync offset (-3000..+3000ms), offline romanization/transliteration helper,
 * manual query lookup, and Share Lyrics as PNG Image Card.
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.tanmaydatta.onecraft.ui.player

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Search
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tanmaydatta.onecraft.data.model.MediaTrack
import com.tanmaydatta.onecraft.metadata.LyricsProvider
import com.tanmaydatta.onecraft.metadata.LyricsUiState
import com.tanmaydatta.onecraft.ui.theme.TabularMonoTextStyle
import kotlinx.coroutines.launch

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
