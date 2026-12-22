/*
 * OneCraft — Unified Android Media Suite
 * Copyright (C) 2025-2026 Tanmay Datta
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.tanmaydatta.onecraft.ui.screens

import android.app.Activity
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.tanmaydatta.onecraft.data.model.MediaTrack
import com.tanmaydatta.onecraft.metadata.AudioMetadataEngine
import com.tanmaydatta.onecraft.metadata.EditableAudioTags
import com.tanmaydatta.onecraft.metadata.SongDetailedMetadata
import com.tanmaydatta.onecraft.metadata.TagSaveResult
import androidx.compose.material3.minimumInteractiveComponentSize
import com.tanmaydatta.onecraft.ui.component.OneCraftSubScreenHeader
import com.tanmaydatta.onecraft.ui.component.TrackArtwork
import com.tanmaydatta.onecraft.ui.theme.glassBorderColor
import com.tanmaydatta.onecraft.ui.theme.oneCraftDividerColor
import com.tanmaydatta.onecraft.ui.theme.oneCraftSwitchOnColor
import kotlinx.coroutines.launch

@Composable
fun TagEditorScreen(
    track: MediaTrack,
    initialMetadata: SongDetailedMetadata?,
    onSaveCompleted: (EditableAudioTags, String?, Boolean) -> Unit,
    onShowMessage: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var title by remember(track.id) { mutableStateOf(initialMetadata?.tags?.title ?: track.title) }
    var album by remember(track.id) { mutableStateOf(initialMetadata?.tags?.album ?: track.album) }
    var artist by remember(track.id) { mutableStateOf(initialMetadata?.tags?.artist ?: track.artist) }
    var albumArtist by remember(track.id) { mutableStateOf(initialMetadata?.tags?.albumArtist ?: track.albumArtist) }
    var composer by remember(track.id) { mutableStateOf(initialMetadata?.tags?.composer ?: track.composer) }
    var genre by remember(track.id) { mutableStateOf(initialMetadata?.tags?.genre ?: track.genre) }
    var lyricist by remember(track.id) { mutableStateOf(initialMetadata?.tags?.lyricist ?: track.lyricist) }
    var trackNumber by remember(track.id) { mutableStateOf(initialMetadata?.tags?.trackNumber ?: track.trackNumber) }
    var discNumber by remember(track.id) { mutableStateOf(initialMetadata?.tags?.discNumber ?: track.discNumber) }
    var year by remember(track.id) { mutableStateOf(initialMetadata?.tags?.year ?: track.year) }
    var comment by remember(track.id) { mutableStateOf(initialMetadata?.tags?.comment ?: track.comment) }
    var embeddedLyrics by remember(track.id) {
        mutableStateOf(
            initialMetadata?.tags?.embeddedLyrics
                ?: track.embeddedLyrics.ifBlank { track.lyrics.joinToString("\n") { it.text } }
        )
    }

    var selectedCoverUri by remember(track.id) { mutableStateOf<Uri?>(null) }
    var removeArtwork by remember(track.id) { mutableStateOf(false) }
    var showLyricsDialog by remember { mutableStateOf(false) }
    var isSaving by remember { mutableStateOf(false) }

    LaunchedEffect(track.id) {
        if (initialMetadata == null) {
            val inspected = AudioMetadataEngine.inspectTrack(context, track)
            val t = inspected.tags
            if (title.isBlank()) title = t.title
            if (album.isBlank()) album = t.album
            if (artist.isBlank()) artist = t.artist
            if (albumArtist.isBlank()) albumArtist = t.albumArtist
            if (composer.isBlank()) composer = t.composer
            if (genre.isBlank()) genre = t.genre
            if (lyricist.isBlank()) lyricist = t.lyricist
            if (trackNumber.isBlank()) trackNumber = t.trackNumber
            if (discNumber.isBlank()) discNumber = t.discNumber
            if (year.isBlank()) year = t.year
            if (comment.isBlank()) comment = t.comment
            if (embeddedLyrics.isBlank()) embeddedLyrics = t.embeddedLyrics
        }
    }

    fun buildCurrentTags(): EditableAudioTags = EditableAudioTags(
        title = title,
        album = album,
        artist = artist,
        albumArtist = albumArtist,
        composer = composer,
        genre = genre,
        lyricist = lyricist,
        trackNumber = trackNumber,
        discNumber = discNumber,
        year = year,
        comment = comment,
        embeddedLyrics = embeddedLyrics
    )

    val coverPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            selectedCoverUri = uri
            removeArtwork = false
        }
    }

    lateinit var triggerSave: () -> Unit

    val writePermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            triggerSave()
        } else {
            isSaving = false
            onShowMessage("Storage write permission declined — tags not modified on disk.")
        }
    }

    triggerSave = {
        if (!isSaving) {
            isSaving = true
            val tags = buildCurrentTags()
            scope.launch {
                when (
                    val saveRes = AudioMetadataEngine.saveTags(
                        context = context,
                        track = track,
                        tags = tags,
                        newArtworkUri = selectedCoverUri,
                        removeArtwork = removeArtwork
                    )
                ) {
                    is TagSaveResult.Success -> {
                        isSaving = false
                        onSaveCompleted(saveRes.updatedTags, saveRes.updatedArtworkUri, saveRes.writtenToFile)
                    }
                    is TagSaveResult.NeedsWritePermission -> {
                        isSaving = false
                        runCatching {
                            writePermissionLauncher.launch(
                                IntentSenderRequest.Builder(saveRes.intentSender).build()
                            )
                        }.onFailure {
                            onShowMessage("Unable to request file write permission.")
                        }
                    }
                    is TagSaveResult.Error -> {
                        isSaving = false
                        onShowMessage(saveRes.message)
                    }
                }
            }
        }
    }

    val saveAccent = MaterialTheme.colorScheme.oneCraftSwitchOnColor()

    Surface(
        modifier = modifier
            .fillMaxSize()
            .testTag("tag_editor_screen"),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
        ) {
            var autoTagStatus by remember(track.id) { mutableStateOf<String?>(null) }
            OneCraftSubScreenHeader(
                title = "Edit tags",
                subtitle = track.title,
                onBack = onBack,
                backTestTag = "tag_editor_back_btn",
                trailingTopContent = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Surface(
                            onClick = {
                                if (autoTagStatus == "Searching…" || autoTagStatus == "Writing tags…") return@Surface
                                scope.launch {
                                    val outcome = com.tanmaydatta.onecraft.metadata.AutoTagEngine.autoTagAndEmbed(
                                        context = context,
                                        track = track,
                                        saveToFile = false,
                                        onStatus = { autoTagStatus = it },
                                    )
                                    title = outcome.tags.title
                                    artist = outcome.tags.artist
                                    album = outcome.tags.album
                                    genre = outcome.tags.genre
                                    year = outcome.tags.year
                                    trackNumber = outcome.tags.trackNumber
                                    embeddedLyrics = outcome.tags.embeddedLyrics
                                    outcome.artworkUri?.takeIf { it != track.artworkUriString }?.let {
                                        selectedCoverUri = Uri.parse(it)
                                        removeArtwork = false
                                    }
                                    onShowMessage(outcome.summary)
                                }
                            },
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .height(38.dp)
                                .testTag("tag_editor_autotag_btn"),
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 12.dp),
                            ) {
                                Text(
                                    text = autoTagStatus ?: "Auto-Tag",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                        if (isSaving) {
                            CircularProgressIndicator(
                                modifier = Modifier
                                    .padding(end = 6.dp)
                                    .size(24.dp),
                                strokeWidth = 2.5.dp,
                                color = saveAccent
                            )
                        } else {
                            Surface(
                                onClick = { triggerSave() },
                                shape = CircleShape,
                                color = saveAccent,
                                contentColor = Color.White,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .height(38.dp)
                                    .testTag("tag_editor_save_btn")
                            ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "Save tags",
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Save",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                    }
                }
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Square Album Artwork with Pick Gallery & Delete circular overlay buttons
                Box(
                    modifier = Modifier
                        .padding(top = 4.dp)
                        .widthIn(max = 228.dp)
                        .fillMaxWidth(0.62f)
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(22.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                    contentAlignment = Alignment.Center
                ) {
                    when {
                        removeArtwork -> {
                            Icon(
                                imageVector = Icons.Rounded.MusicNote,
                                contentDescription = "Artwork removed",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(60.dp)
                            )
                        }
                        selectedCoverUri != null -> {
                            AsyncImage(
                                model = ImageRequest.Builder(context)
                                    .data(selectedCoverUri)
                                    .crossfade(true)
                                    .build(),
                                contentDescription = "Selected album artwork",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        else -> {
                            TrackArtwork(
                                track = track,
                                modifier = Modifier.fillMaxSize(),
                                cornerRadius = 22.dp
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            onClick = {
                                coverPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            shape = CircleShape,
                            color = Color.Black.copy(alpha = 0.72f),
                            contentColor = Color.White,
                            border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.25f)),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(44.dp)
                                .testTag("tag_editor_pick_cover_btn")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.PhotoLibrary,
                                    contentDescription = "Pick new cover image",
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        Surface(
                            onClick = {
                                selectedCoverUri = null
                                removeArtwork = true
                            },
                            shape = CircleShape,
                            color = Color(0xFFDC2626).copy(alpha = 0.88f),
                            contentColor = Color.White,
                            border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.25f)),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(44.dp)
                                .testTag("tag_editor_delete_cover_btn")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Delete,
                                    contentDescription = "Delete existing artwork",
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }

                // Embedded Lyrics Grouped Action Card
                TagGroupedCard(sectionTitle = "LYRICS") {
                    val lineCount = remember(embeddedLyrics) {
                        embeddedLyrics.lines().count { it.isNotBlank() }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showLyricsDialog = true }
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                            .testTag("tag_editor_lyrics_btn"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lyrics,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Embedded lyrics",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (lineCount == 0) "No lyrics embedded — tap to add plain or LRC" else "$lineCount lines embedded",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                // Core Track Metadata Grouped Card
                TagGroupedCard(sectionTitle = "TRACK DETAILS") {
                    GroupedTagInputRow(
                        label = "Title",
                        value = title,
                        placeholder = "Song title",
                        onValueChange = { title = it },
                        testTag = "tag_field_title"
                    )
                    TagInsetDivider()
                    GroupedTagInputRow(
                        label = "Artist",
                        value = artist,
                        placeholder = "Primary artist",
                        onValueChange = { artist = it },
                        testTag = "tag_field_artist"
                    )
                    TagInsetDivider()
                    GroupedTagInputRow(
                        label = "Album",
                        value = album,
                        placeholder = "Album name",
                        onValueChange = { album = it },
                        testTag = "tag_field_album"
                    )
                    TagInsetDivider()
                    GroupedTagInputRow(
                        label = "Album-Artist",
                        value = albumArtist,
                        placeholder = "Album artist",
                        onValueChange = { albumArtist = it },
                        testTag = "tag_field_album_artist"
                    )
                }

                // Credits & Genre Grouped Card
                TagGroupedCard(sectionTitle = "CREDITS & GENRE") {
                    GroupedTagInputRow(
                        label = "Composer",
                        value = composer,
                        placeholder = "Composer",
                        onValueChange = { composer = it },
                        testTag = "tag_field_composer"
                    )
                    TagInsetDivider()
                    GroupedTagInputRow(
                        label = "Genre",
                        value = genre,
                        placeholder = "Genre",
                        onValueChange = { genre = it },
                        testTag = "tag_field_genre"
                    )
                    TagInsetDivider()
                    GroupedTagInputRow(
                        label = "Lyricist",
                        value = lyricist,
                        placeholder = "Lyricist",
                        onValueChange = { lyricist = it },
                        testTag = "tag_field_lyricist"
                    )
                }

                // Numbering, Release & Notes Grouped Card
                TagGroupedCard(sectionTitle = "RELEASE & NOTES") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(modifier = Modifier.weight(1f)) {
                            GroupedTagInputRow(
                                label = "Track #",
                                value = trackNumber,
                                placeholder = "1",
                                onValueChange = { trackNumber = it },
                                keyboardType = KeyboardType.Number,
                                testTag = "tag_field_track_number"
                            )
                        }
                        Box(
                            modifier = Modifier
                                .width(0.5.dp)
                                .height(46.dp)
                                .background(MaterialTheme.colorScheme.oneCraftDividerColor())
                        )
                        Box(modifier = Modifier.weight(1f)) {
                            GroupedTagInputRow(
                                label = "Disc #",
                                value = discNumber,
                                placeholder = "1",
                                onValueChange = { discNumber = it },
                                keyboardType = KeyboardType.Number,
                                testTag = "tag_field_disc_number"
                            )
                        }
                    }
                    TagInsetDivider()
                    GroupedTagInputRow(
                        label = "Year",
                        value = year,
                        placeholder = "2026",
                        onValueChange = { year = it },
                        keyboardType = KeyboardType.Number,
                        testTag = "tag_field_year"
                    )
                    TagInsetDivider()
                    GroupedTagInputRow(
                        label = "Comment",
                        value = comment,
                        placeholder = "Optional notes or rip info",
                        onValueChange = { comment = it },
                        singleLine = false,
                        testTag = "tag_field_comment"
                    )
                }

                Spacer(modifier = Modifier.height(28.dp))
            }
        }
    }

    if (showLyricsDialog) {
        var draftLyrics by remember(embeddedLyrics) { mutableStateOf(embeddedLyrics) }
        AlertDialog(
            onDismissRequest = { showLyricsDialog = false },
            title = {
                Text(
                    text = "Embedded lyrics",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                OutlinedTextField(
                    value = draftLyrics,
                    onValueChange = { draftLyrics = it },
                    placeholder = { Text("Paste plain or synced [mm:ss.xx] LRC lyrics...") },
                    minLines = 7,
                    maxLines = 12,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tag_editor_lyrics_input")
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        embeddedLyrics = draftLyrics
                        showLyricsDialog = false
                    },
                    modifier = Modifier.testTag("tag_editor_lyrics_save_btn")
                ) {
                    Text("Apply")
                }
            },
            dismissButton = {
                TextButton(onClick = { showLyricsDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun TagGroupedCard(
    sectionTitle: String,
    content: @Composable () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = sectionTitle,
            style = MaterialTheme.typography.labelSmall.copy(
                letterSpacing = 0.9.sp,
                fontSize = 11.sp
            ),
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 14.dp, bottom = 6.dp)
        )
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.glassBorderColor()),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                content()
            }
        }
    }
}

@Composable
private fun TagInsetDivider() {
    HorizontalDivider(
        thickness = 0.5.dp,
        color = MaterialTheme.colorScheme.oneCraftDividerColor(),
        modifier = Modifier.padding(horizontal = 16.dp)
    )
}

@Composable
private fun GroupedTagInputRow(
    label: String,
    value: String,
    placeholder: String,
    onValueChange: (String) -> Unit,
    keyboardType: KeyboardType = KeyboardType.Text,
    singleLine: Boolean = true,
    testTag: String
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(4.dp))
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = singleLine,
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
            textStyle = MaterialTheme.typography.bodyLarge.copy(
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Medium
            ),
            cursorBrush = SolidColor(MaterialTheme.colorScheme.oneCraftSwitchOnColor()),
            modifier = Modifier
                .fillMaxWidth()
                .testTag(testTag),
            decorationBox = { innerTextField ->
                Box(modifier = Modifier.fillMaxWidth()) {
                    if (value.isEmpty()) {
                        Text(
                            text = placeholder,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
                        )
                    }
                    innerTextField()
                }
            }
        )
    }
}
