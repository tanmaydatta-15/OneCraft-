package com.tanmaydatta.onecraft.ui.sheets

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.outlined.AudioFile
import androidx.compose.material.icons.outlined.Cancel
import androidx.compose.material.icons.outlined.Hd
import androidx.compose.material.icons.outlined.VideoFile
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Autorenew
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.tanmaydatta.onecraft.converter.PhotoTargetFormat
import com.tanmaydatta.onecraft.converter.VideoCodecOption
import com.tanmaydatta.onecraft.converter.VideoCompressionPreset
import com.tanmaydatta.onecraft.converter.VideoFileMetrics
import com.tanmaydatta.onecraft.data.local.AudioFormatPref
import com.tanmaydatta.onecraft.data.local.DownloadAudioQualityPref
import com.tanmaydatta.onecraft.data.local.DownloadModePref
import com.tanmaydatta.onecraft.data.local.PreferredVideoFormatPref
import com.tanmaydatta.onecraft.data.local.VideoContainerPref
import com.tanmaydatta.onecraft.data.local.VideoQualityLimitPref
import com.tanmaydatta.onecraft.data.local.VideoCodecPreference
import com.tanmaydatta.onecraft.data.model.AudioTargetFormat
import com.tanmaydatta.onecraft.data.model.DownloadFormatPreset
import com.tanmaydatta.onecraft.data.model.MediaTrack
import com.tanmaydatta.onecraft.data.model.Mp3BitrateOption
import com.tanmaydatta.onecraft.data.model.PlaylistUi
import com.tanmaydatta.onecraft.data.model.VideoContainerOption
import com.tanmaydatta.onecraft.diagnostics.DeviceCapabilityInspector
import com.tanmaydatta.onecraft.ui.OneCraftTopSheetType
import com.tanmaydatta.onecraft.ui.components.formatBytes
import com.tanmaydatta.onecraft.ui.components.formatDuration
import com.tanmaydatta.onecraft.ui.components.groupedCardShape
import kotlin.math.roundToInt

private enum class DownloadConfigureType(val label: String) {
    AUDIO("Audio"),
    VIDEO("Video"),
    COMMANDS("Commands")
}

private enum class DownloadFormatSelection {
    AUTO,
    CUSTOM
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MediaDownloaderSheet(
    initialUrl: String,
    defaultMode: DownloadModePref = DownloadModePref.VIDEO,
    defaultPreset: DownloadFormatPreset = DownloadFormatPreset.VIDEO_MP4_HIGH,
    defaultPreferredVideoFormat: PreferredVideoFormatPref = PreferredVideoFormatPref.QUALITY,
    defaultPreferredCodec: VideoCodecPreference = VideoCodecPreference.AUTO,
    defaultVideoContainer: VideoContainerPref = VideoContainerPref.MP4,
    defaultVideoQualityLimit: VideoQualityLimitPref = VideoQualityLimitPref.BEST,
    defaultAudioFormat: AudioFormatPref = AudioFormatPref.NOT_SPECIFIED,
    defaultAudioQuality: DownloadAudioQualityPref = DownloadAudioQualityPref.UNLIMITED,
    defaultMp3Bitrate: Mp3BitrateOption = Mp3BitrateOption.KBPS_320,
    defaultConvertAudio: Boolean = false,
    defaultEmbedSubtitles: Boolean = false,
    defaultSaveThumbnail: Boolean = true,
    onSaveConfigurePrefs: (
        downloadMode: DownloadModePref,
        preferredVideoFormat: PreferredVideoFormatPref,
        preferredCodec: VideoCodecPreference,
        videoContainer: VideoContainerPref,
        videoQualityLimit: VideoQualityLimitPref,
        audioFormat: AudioFormatPref,
        audioQuality: DownloadAudioQualityPref,
        mp3Bitrate: Mp3BitrateOption,
        convertAudio: Boolean,
        embedSubtitles: Boolean,
        saveThumbnail: Boolean
    ) -> Unit = { _, _, _, _, _, _, _, _, _, _, _ -> },
    onDismiss: () -> Unit,
    onInspectFormats: (String) -> Unit = {},
    onOpenBrowserDownloader: (String) -> Unit = {},
    onOpenHowToGuide: () -> Unit = {},
    onOpenInlineFormatSheet: (String) -> Unit = {},
    onStartDownload: (
        url: String,
        customTitle: String?,
        preset: DownloadFormatPreset,
        customCommandFlags: String?,
        preferredCodec: VideoCodecPreference?,
        videoContainer: VideoContainerOption?,
        mp3Bitrate: Mp3BitrateOption?
    ) -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val av1SoftwareOnly = remember(context) { DeviceCapabilityInspector.isAv1SoftwareOnly(context) }

    var urlText by remember(initialUrl) { mutableStateOf(initialUrl) }
    var downloadType by remember(defaultMode) {
        mutableStateOf(
            when (defaultMode) {
                DownloadModePref.AUDIO -> DownloadConfigureType.AUDIO
                DownloadModePref.COMMANDS -> DownloadConfigureType.COMMANDS
                DownloadModePref.VIDEO,
                DownloadModePref.BATCH -> DownloadConfigureType.VIDEO
            }
        )
    }
    var formatSelection by remember { mutableStateOf(DownloadFormatSelection.AUTO) }
    var preferredVideoFormat by remember(defaultPreferredVideoFormat) {
        mutableStateOf(defaultPreferredVideoFormat)
    }
    var preferredCodec by remember(defaultPreferredCodec) {
        mutableStateOf(defaultPreferredCodec)
    }
    var videoContainer by remember(defaultVideoContainer) {
        mutableStateOf(defaultVideoContainer)
    }
    var videoQualityLimit by remember(defaultVideoQualityLimit) {
        mutableStateOf(defaultVideoQualityLimit)
    }
    var audioFormat by remember(defaultAudioFormat) {
        mutableStateOf(defaultAudioFormat)
    }
    var audioQuality by remember(defaultAudioQuality) {
        mutableStateOf(defaultAudioQuality)
    }
    var mp3Bitrate by remember(defaultMp3Bitrate) {
        mutableStateOf(defaultMp3Bitrate)
    }
    var convertAudio by remember(defaultConvertAudio) { mutableStateOf(defaultConvertAudio) }
    var customPreset by remember(defaultPreset) { mutableStateOf(defaultPreset) }

    var downloadPlaylist by remember(defaultMode) {
        mutableStateOf(defaultMode == DownloadModePref.BATCH)
    }
    var downloadSubtitles by remember(defaultEmbedSubtitles) {
        mutableStateOf(defaultEmbedSubtitles)
    }
    var saveThumbnail by remember(defaultSaveThumbnail) {
        mutableStateOf(defaultSaveThumbnail)
    }

    var customCommandFlags by remember(
        videoQualityLimit,
        preferredVideoFormat,
        preferredCodec,
        videoContainer,
        audioFormat,
        downloadSubtitles,
        saveThumbnail
    ) {
        mutableStateOf(
            buildString {
                append(
                    if (preferredVideoFormat == PreferredVideoFormatPref.LEGACY) {
                        "-f mp4/best "
                    } else {
                        "-f bv*+ba/best "
                    }
                )
                if (videoQualityLimit != VideoQualityLimitPref.BEST && videoQualityLimit != VideoQualityLimitPref.LOWEST) {
                    append("-S res:${videoQualityLimit.label.removeSuffix("p")} ")
                }
                preferredCodec.ytDlpSortCodec?.let { append("-S vcodec:$it ") }
                append("--merge-output-format ${videoContainer.ext} ")
                if (downloadSubtitles) append("--write-subs ")
                if (saveThumbnail) append("--embed-thumbnail ")
            }.trim()
        )
    }

    var showPreferredVideoDialog by remember { mutableStateOf(false) }
    var showVideoQualityDialog by remember { mutableStateOf(false) }
    var showAudioFormatDialog by remember { mutableStateOf(false) }

    val resolvedPreset = remember(
        downloadType,
        formatSelection,
        customPreset,
        videoQualityLimit,
        videoContainer,
        preferredCodec,
        audioFormat
    ) {
        if (formatSelection == DownloadFormatSelection.CUSTOM) {
            customPreset
        } else if (downloadType == DownloadConfigureType.AUDIO) {
            when (audioFormat) {
                AudioFormatPref.FLAC -> DownloadFormatPreset.AUDIO_FLAC_LOSSLESS
                AudioFormatPref.MP3 -> DownloadFormatPreset.AUDIO_MP3_STANDARD
                AudioFormatPref.OPUS -> DownloadFormatPreset.AUDIO_OPUS_HIGH
                AudioFormatPref.NOT_SPECIFIED,
                AudioFormatPref.M4A -> DownloadFormatPreset.AUDIO_M4A_HIGH
            }
        } else if (videoContainer == VideoContainerPref.MKV) {
            when (preferredCodec) {
                VideoCodecPreference.HEVC -> DownloadFormatPreset.VIDEO_MKV_HEVC
                VideoCodecPreference.AV1 -> DownloadFormatPreset.VIDEO_MKV_AV1
                else -> DownloadFormatPreset.VIDEO_MKV_HIGH
            }
        } else {
            when (videoQualityLimit) {
                VideoQualityLimitPref.BEST,
                VideoQualityLimitPref.P2160 -> DownloadFormatPreset.VIDEO_MP4_4K
                VideoQualityLimitPref.P1440,
                VideoQualityLimitPref.P1080 -> DownloadFormatPreset.VIDEO_MP4_HIGH
                VideoQualityLimitPref.P720 -> DownloadFormatPreset.VIDEO_MP4_STANDARD
                VideoQualityLimitPref.P480,
                VideoQualityLimitPref.P360,
                VideoQualityLimitPref.LOWEST -> DownloadFormatPreset.VIDEO_MP4_COMPACT
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
                .testTag("downloader_bottom_sheet")
        ) {
            // Centered Seal Header + Top-Right "?" Download Walkthrough button
            androidx.compose.foundation.layout.Box(
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DoneAll,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(26.dp)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Configure before download",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Adjust this download",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onOpenHowToGuide,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .testTag("downloader_how_to_btn")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.HelpOutline,
                        contentDescription = "How to download guide",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Video Link Input Box (Seal-style)
            OutlinedTextField(
                value = urlText,
                onValueChange = { urlText = it },
                label = {
                    Text(
                        if (downloadPlaylist) "Video links (one per line)"
                        else "Video link"
                    )
                },
                placeholder = { Text("YouTube, Spotify link/song name, Instagram, or URL...") },
                singleLine = !downloadPlaylist,
                minLines = if (downloadPlaylist) 3 else 1,
                maxLines = if (downloadPlaylist) 5 else 2,
                trailingIcon = {
                    if (urlText.isNotEmpty()) {
                        IconButton(onClick = { urlText = "" }) {
                            Icon(
                                imageVector = Icons.Outlined.Cancel,
                                contentDescription = "Clear link"
                            )
                        }
                    } else {
                        IconButton(
                            onClick = {
                                clipboard.getText()?.text?.let { pasted ->
                                    if (pasted.isNotBlank()) urlText = pasted
                                }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ContentPaste,
                                contentDescription = "Paste link"
                            )
                        }
                    }
                },
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("downloader_url_field")
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Quick In-App Browser & Inline Format/Rename Sheet Actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { onOpenBrowserDownloader(urlText.trim()) },
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("downloader_open_browser_btn")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Public,
                        contentDescription = null,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Web Browser",
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                OutlinedButton(
                    onClick = { onOpenInlineFormatSheet(urlText.trim()) },
                    enabled = urlText.isNotBlank(),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("downloader_inline_format_btn")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = null,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Quick Format",
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Seal-Grade Granular Format Selector / Spotify & Instagram Carousel Resolver Trigger
            OutlinedButton(
                onClick = { onInspectFormats(urlText.trim()) },
                enabled = urlText.isNotBlank(),
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("downloader_inspect_formats_btn")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Hd,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Inspect Formats, Subtitles, Clip, Spotify & IG Carousel",
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Download type section (Segmented control: Audio | Video | Commands)
            Text(
                text = "Download type",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(8.dp))
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier.fillMaxWidth()
            ) {
                DownloadConfigureType.entries.forEachIndexed { index, type ->
                    val selected = downloadType == type
                    SegmentedButton(
                        selected = selected,
                        onClick = { downloadType = type },
                        shape = SegmentedButtonDefaults.itemShape(
                            index = index,
                            count = DownloadConfigureType.entries.size
                        ),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                        icon = {
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        },
                        modifier = Modifier.testTag("dl_type_${type.name.lowercase()}")
                    ) {
                        Text(
                            text = type.label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Commands custom flags field when Commands is chosen
            AnimatedVisibility(visible = downloadType == DownloadConfigureType.COMMANDS) {
                Column {
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = customCommandFlags,
                        onValueChange = { customCommandFlags = it },
                        label = { Text("Command flags") },
                        singleLine = false,
                        minLines = 2,
                        maxLines = 3,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            if (downloadType != DownloadConfigureType.COMMANDS) {
                Spacer(modifier = Modifier.height(16.dp))

                // Format selection (Auto | Custom)
                Text(
                    text = "Format selection",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    FilterChip(
                        selected = formatSelection == DownloadFormatSelection.AUTO,
                        onClick = { formatSelection = DownloadFormatSelection.AUTO },
                        label = { Text("Auto") },
                        leadingIcon = if (formatSelection == DownloadFormatSelection.AUTO) {
                            {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        } else null,
                        shape = CircleShape,
                        modifier = Modifier.testTag("dl_format_auto")
                    )
                    FilterChip(
                        selected = formatSelection == DownloadFormatSelection.CUSTOM,
                        onClick = {
                            formatSelection = DownloadFormatSelection.CUSTOM
                            val matching = DownloadFormatPreset.entries.filter {
                                it.isVideo == (downloadType == DownloadConfigureType.VIDEO)
                            }
                            if (customPreset !in matching && matching.isNotEmpty()) {
                                customPreset = matching.first()
                            }
                        },
                        label = { Text("Custom") },
                        leadingIcon = if (formatSelection == DownloadFormatSelection.CUSTOM) {
                            {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        } else null,
                        shape = CircleShape,
                        modifier = Modifier.testTag("dl_format_custom")
                    )
                }

                AnimatedVisibility(visible = formatSelection == DownloadFormatSelection.CUSTOM) {
                    Column {
                        Spacer(modifier = Modifier.height(6.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            DownloadFormatPreset.entries
                                .filter { it.isVideo == (downloadType == DownloadConfigureType.VIDEO) }
                                .forEach { preset ->
                                    FilterChip(
                                        selected = customPreset == preset,
                                        onClick = { customPreset = preset },
                                        label = { Text(preset.label) },
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Format preference card (wrapping FlowRow prevents right-edge clipping)
                Text(
                    text = "Format preference",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))
                ) {
                    FlowRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (downloadType == DownloadConfigureType.VIDEO) {
                            DownloadActionChip(
                                icon = Icons.Outlined.VideoFile,
                                label = preferredVideoFormat.label,
                                onClick = { showPreferredVideoDialog = true },
                                testTag = "dl_chip_preferred_video"
                            )
                            DownloadActionChip(
                                icon = Icons.Outlined.Hd,
                                label = videoQualityLimit.label,
                                onClick = { showVideoQualityDialog = true },
                                testTag = "dl_chip_video_quality"
                            )
                            DownloadActionChip(
                                icon = Icons.Outlined.AudioFile,
                                label = if (audioFormat == AudioFormatPref.NOT_SPECIFIED) {
                                    "Audio format"
                                } else {
                                    "Audio: ${audioFormat.ext.uppercase()}"
                                },
                                onClick = { showAudioFormatDialog = true },
                                testTag = "dl_chip_audio_format"
                            )
                        } else {
                            DownloadActionChip(
                                icon = Icons.Outlined.AudioFile,
                                label = if (audioFormat == AudioFormatPref.NOT_SPECIFIED) {
                                    "Audio format"
                                } else {
                                    audioFormat.label
                                },
                                onClick = { showAudioFormatDialog = true },
                                testTag = "dl_chip_audio_format"
                            )
                            DownloadActionChip(
                                icon = Icons.Rounded.Autorenew,
                                label = if (convertAudio) {
                                    "Convert (${audioFormat.ext.uppercase()})"
                                } else {
                                    "Unconverted"
                                },
                                selected = convertAudio,
                                onClick = { convertAudio = !convertAudio },
                                testTag = "dl_chip_convert_audio"
                            )
                        }
                    }
                }

                if (downloadType == DownloadConfigureType.VIDEO) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Container & Video Codec",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                VideoContainerPref.entries.forEach { cont ->
                                    FilterChip(
                                        selected = videoContainer == cont,
                                        onClick = { videoContainer = cont },
                                        label = { Text(cont.ext.uppercase(), maxLines = 1) },
                                        shape = CircleShape,
                                        modifier = Modifier.testTag("dl_container_${cont.ext}")
                                    )
                                }
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                VideoCodecPreference.entries.forEach { codecOpt ->
                                    FilterChip(
                                        selected = preferredCodec == codecOpt,
                                        onClick = { preferredCodec = codecOpt },
                                        label = { Text(codecOpt.shortBadge, maxLines = 1) },
                                        shape = CircleShape,
                                        modifier = Modifier.testTag("dl_codec_${codecOpt.name.lowercase()}")
                                    )
                                }
                            }
                        }
                    }

                    val showAv1Warning = av1SoftwareOnly &&
                        (preferredCodec == VideoCodecPreference.AV1 || resolvedPreset == DownloadFormatPreset.VIDEO_MKV_AV1)
                    AnimatedVisibility(visible = showAv1Warning) {
                        Av1SoftwareWarningCard(
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }
                } else if (audioFormat == AudioFormatPref.MP3 || resolvedPreset == DownloadFormatPreset.AUDIO_MP3_STANDARD) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "MP3 Bitrate (libmp3lame)",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))
                    ) {
                        FlowRow(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Mp3BitrateOption.entries.forEach { rate ->
                                FilterChip(
                                    selected = mp3Bitrate == rate,
                                    onClick = { mp3Bitrate = rate },
                                    label = { Text(rate.label, maxLines = 1) },
                                    shape = CircleShape
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Additional settings wrapped cleanly inside rounded container card (fixes Save thumbnail clipping)
            Text(
                text = "Additional settings",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(8.dp))

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))
            ) {
                FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    FilterChip(
                        selected = downloadPlaylist,
                        onClick = { downloadPlaylist = !downloadPlaylist },
                        label = { Text("Download playlist", maxLines = 1) },
                        leadingIcon = if (downloadPlaylist) {
                            {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        } else null,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.testTag("dl_chip_playlist")
                    )
                    FilterChip(
                        selected = downloadSubtitles,
                        onClick = { downloadSubtitles = !downloadSubtitles },
                        label = { Text("Download subtitles", maxLines = 1) },
                        leadingIcon = if (downloadSubtitles) {
                            {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        } else null,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.testTag("dl_chip_subtitles")
                    )
                    FilterChip(
                        selected = saveThumbnail,
                        onClick = { saveThumbnail = !saveThumbnail },
                        label = { Text("Save thumbnail", maxLines = 1) },
                        leadingIcon = if (saveThumbnail) {
                            {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        } else null,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.testTag("dl_chip_thumbnail")
                    )
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            // Bottom Cancel & Download action buttons (right-aligned pill buttons)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    shape = CircleShape,
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                    modifier = Modifier.testTag("downloader_cancel_btn")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Cancel,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Cancel")
                }

                Spacer(modifier = Modifier.width(12.dp))

                Button(
                    onClick = {
                        val persistedMode = when {
                            downloadPlaylist -> DownloadModePref.BATCH
                            downloadType == DownloadConfigureType.AUDIO -> DownloadModePref.AUDIO
                            downloadType == DownloadConfigureType.COMMANDS -> DownloadModePref.COMMANDS
                            else -> DownloadModePref.VIDEO
                        }
                        val mappedContainer = when (videoContainer) {
                            VideoContainerPref.MKV -> VideoContainerOption.MKV
                            VideoContainerPref.WEBM -> VideoContainerOption.WEBM
                            VideoContainerPref.MP4 -> VideoContainerOption.MP4
                        }
                        onSaveConfigurePrefs(
                            persistedMode,
                            preferredVideoFormat,
                            preferredCodec,
                            videoContainer,
                            videoQualityLimit,
                            audioFormat,
                            audioQuality,
                            mp3Bitrate,
                            convertAudio,
                            downloadSubtitles,
                            saveThumbnail
                        )
                        onStartDownload(
                            urlText,
                            null,
                            resolvedPreset,
                            if (downloadType == DownloadConfigureType.COMMANDS) customCommandFlags else null,
                            preferredCodec,
                            mappedContainer,
                            mp3Bitrate
                        )
                    },
                    enabled = urlText.isNotBlank(),
                    shape = CircleShape,
                    contentPadding = PaddingValues(horizontal = 22.dp, vertical = 12.dp),
                    modifier = Modifier.testTag("downloader_start_btn")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DownloadDone,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Download")
                }
            }
        }
    }

    if (showPreferredVideoDialog) {
        PreferredVideoFormatDialog(
            initialSelection = preferredVideoFormat,
            onDismiss = { showPreferredVideoDialog = false },
            onConfirm = {
                preferredVideoFormat = it
                showPreferredVideoDialog = false
            }
        )
    }

    if (showVideoQualityDialog) {
        VideoQualityDialog(
            initialQuality = videoQualityLimit,
            onDismiss = { showVideoQualityDialog = false },
            onConfirm = {
                videoQualityLimit = it
                showVideoQualityDialog = false
            }
        )
    }

    if (showAudioFormatDialog) {
        AudioFormatDialog(
            initialFormat = audioFormat,
            initialQuality = audioQuality,
            onDismiss = { showAudioFormatDialog = false },
            onConfirm = { fmt, qual ->
                audioFormat = fmt
                audioQuality = qual
                showAudioFormatDialog = false
            }
        )
    }
}

@Composable
private fun DownloadActionChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    selected: Boolean = false,
    onClick: () -> Unit,
    testTag: String
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label, maxLines = 1) },
        leadingIcon = {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
        },
        shape = RoundedCornerShape(10.dp),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selected,
            borderColor = MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier.testTag(testTag)
    )
}

@Composable
private fun PreferredVideoFormatDialog(
    initialSelection: PreferredVideoFormatPref,
    onDismiss: () -> Unit,
    onConfirm: (PreferredVideoFormatPref) -> Unit
) {
    var pending by remember(initialSelection) { mutableStateOf(initialSelection) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        icon = {
            Icon(
                imageVector = Icons.Outlined.VideoFile,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        title = {
            Text(
                text = "Preferred video format",
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PreferredVideoFormatPref.entries.forEach { option ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { pending = option }
                            .padding(vertical = 8.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = pending == option,
                            onClick = { pending = option }
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = option.label,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = option.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(pending) }) {
                Text("Confirm")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun VideoQualityDialog(
    initialQuality: VideoQualityLimitPref,
    onDismiss: () -> Unit,
    onConfirm: (VideoQualityLimitPref) -> Unit
) {
    var pending by remember(initialQuality) { mutableStateOf(initialQuality) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        icon = {
            Icon(
                imageVector = Icons.Outlined.Hd,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        title = {
            Text(
                text = "Video quality",
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Column {
                Text(
                    text = "Limit the video quality when multiple are present",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(12.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    VideoQualityLimitPref.entries.forEach { option ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { pending = option }
                                .padding(vertical = 6.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = pending == option,
                                onClick = { pending = option }
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = option.label,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(pending) }) {
                Text("Confirm")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AudioFormatDialog(
    initialFormat: AudioFormatPref,
    initialQuality: DownloadAudioQualityPref,
    onDismiss: () -> Unit,
    onConfirm: (AudioFormatPref, DownloadAudioQualityPref) -> Unit
) {
    var pendingFormat by remember(initialFormat) { mutableStateOf(initialFormat) }
    var pendingQuality by remember(initialQuality) { mutableStateOf(initialQuality) }
    var formatMenuExpanded by remember { mutableStateOf(false) }
    var qualityMenuExpanded by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        icon = {
            Icon(
                imageVector = Icons.Outlined.AudioFile,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        title = {
            Text(
                text = "Audio format",
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                ExposedDropdownMenuBox(
                    expanded = formatMenuExpanded,
                    onExpandedChange = { formatMenuExpanded = it }
                ) {
                    OutlinedTextField(
                        value = pendingFormat.label,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Preferred audio format") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.AudioFile,
                                contentDescription = null
                            )
                        },
                        trailingIcon = {
                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = formatMenuExpanded)
                        },
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(
                        expanded = formatMenuExpanded,
                        onDismissRequest = { formatMenuExpanded = false }
                    ) {
                        AudioFormatPref.entries.forEach { option ->
                            DropdownMenuItem(
                                text = { Text(option.label) },
                                onClick = {
                                    pendingFormat = option
                                    formatMenuExpanded = false
                                }
                            )
                        }
                    }
                }

                ExposedDropdownMenuBox(
                    expanded = qualityMenuExpanded,
                    onExpandedChange = { qualityMenuExpanded = it }
                ) {
                    OutlinedTextField(
                        value = pendingQuality.label,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Audio quality") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.Hd,
                                contentDescription = null
                            )
                        },
                        trailingIcon = {
                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = qualityMenuExpanded)
                        },
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(
                        expanded = qualityMenuExpanded,
                        onDismissRequest = { qualityMenuExpanded = false }
                    ) {
                        DownloadAudioQualityPref.entries.forEach { option ->
                            DropdownMenuItem(
                                text = { Text(option.label) },
                                onClick = {
                                    pendingQuality = option
                                    qualityMenuExpanded = false
                                }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(pendingFormat, pendingQuality) }) {
                Text("Confirm")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PhotoConverterSheet(
    defaultFormat: PhotoTargetFormat = PhotoTargetFormat.WEBP,
    defaultQuality: Int = 80,
    defaultScalePercent: Int = 100,
    defaultSkipSmall: Boolean = true,
    onDismiss: () -> Unit,
    onStartConvert: (List<Uri>, PhotoTargetFormat, Int, Int, Boolean) -> Unit
) {
    var selectedUris by remember { mutableStateOf<List<Uri>>(emptyList()) }
    var format by remember(defaultFormat) { mutableStateOf(defaultFormat) }
    var quality by remember(defaultQuality) { mutableFloatStateOf(defaultQuality.toFloat()) }
    var scalePercent by remember(defaultScalePercent) { mutableFloatStateOf(defaultScalePercent.toFloat()) }
    var skipIfNotSmaller by remember(defaultSkipSmall) { mutableStateOf(defaultSkipSmall) }

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 25)
    ) { uris ->
        if (uris.isNotEmpty()) selectedUris = uris
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainer
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Text(
                text = "Photo Converter & Compressor",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Batch resize, compress & convert between JPEG, PNG, and WebP",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(14.dp))

            OutlinedButton(
                onClick = {
                    picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                shape = CircleShape,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.Collections, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    if (selectedUris.isEmpty()) "Select Photos via Photo Picker"
                    else "${selectedUris.size} photo(s) selected"
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            Text("Quick Presets", style = MaterialTheme.typography.labelLarge)
            Spacer(modifier = Modifier.height(6.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                FilterChip(
                    selected = quality.roundToInt() == 75 && scalePercent.roundToInt() == 75,
                    onClick = { quality = 75f; scalePercent = 75f; format = PhotoTargetFormat.WEBP },
                    label = { Text("Social WebP 75%") },
                    shape = CircleShape
                )
                FilterChip(
                    selected = quality.roundToInt() == 85 && scalePercent.roundToInt() == 100,
                    onClick = { quality = 85f; scalePercent = 100f; format = PhotoTargetFormat.JPEG },
                    label = { Text("Balanced JPEG 85%") },
                    shape = CircleShape
                )
                FilterChip(
                    selected = quality.roundToInt() == 95 && scalePercent.roundToInt() == 100,
                    onClick = { quality = 95f; scalePercent = 100f; format = PhotoTargetFormat.PNG },
                    label = { Text("Lossless PNG") },
                    shape = CircleShape
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            Text("Target Format", style = MaterialTheme.typography.labelLarge)
            Spacer(modifier = Modifier.height(6.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                PhotoTargetFormat.entries.forEach { fmt ->
                    FilterChip(
                        selected = format == fmt,
                        onClick = { format = fmt },
                        label = { Text(fmt.label) },
                        shape = CircleShape,
                        modifier = Modifier.testTag("photo_fmt_${fmt.ext}")
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Text("Quality: ${quality.roundToInt()}%", style = MaterialTheme.typography.labelLarge)
            Slider(
                value = quality,
                onValueChange = { quality = it },
                valueRange = 15f..100f
            )

            Text("Resolution Scale: ${scalePercent.roundToInt()}%", style = MaterialTheme.typography.labelLarge)
            Slider(
                value = scalePercent,
                onValueChange = { scalePercent = it },
                valueRange = 25f..100f
            )

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Skip if savings < 10%", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Smart storage guard avoids larger outputs",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(checked = skipIfNotSmaller, onCheckedChange = { skipIfNotSmaller = it })
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            Button(
                onClick = {
                    onStartConvert(
                        selectedUris,
                        format,
                        quality.roundToInt(),
                        scalePercent.roundToInt(),
                        skipIfNotSmaller
                    )
                },
                enabled = selectedUris.isNotEmpty(),
                shape = CircleShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Text("Convert & Save to Pictures/OneCraft")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun VideoCompressorSheet(
    preselectedUri: Uri?,
    preselectedTitle: String?,
    inspectedMetrics: VideoFileMetrics?,
    defaultPreset: VideoCompressionPreset = VideoCompressionPreset.BALANCED_720P,
    defaultCodec: VideoCodecOption = VideoCodecOption.AUTO,
    defaultContainer: VideoContainerOption = VideoContainerOption.MP4,
    defaultBitrateMbps: Float = 3.0f,
    defaultStripAudio: Boolean = false,
    defaultSkipSmall: Boolean = true,
    onInspectVideo: (Uri) -> Unit,
    onDismiss: () -> Unit,
    onStartCompress: (
        Uri,
        VideoCompressionPreset,
        VideoCodecOption,
        VideoContainerOption,
        Float,
        Boolean,
        Boolean,
        Boolean
    ) -> Unit
) {
    val context = LocalContext.current
    val av1SoftwareOnly = remember(context) { DeviceCapabilityInspector.isAv1SoftwareOnly(context) }

    var selectedUri by remember(preselectedUri) { mutableStateOf(preselectedUri) }
    var preset by remember(defaultPreset) { mutableStateOf(defaultPreset) }
    var codec by remember(defaultCodec) { mutableStateOf(defaultCodec) }
    var container by remember(defaultContainer) { mutableStateOf(defaultContainer) }
    var bitrateMbps by remember(defaultBitrateMbps) { mutableFloatStateOf(defaultBitrateMbps) }
    var stripAudio by remember(defaultStripAudio) { mutableStateOf(defaultStripAudio) }
    var skipIfNotSmaller by remember(defaultSkipSmall) { mutableStateOf(defaultSkipSmall) }
    var remuxOnly by remember { mutableStateOf(false) }

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            selectedUri = uri
            onInspectVideo(uri)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainer
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Text(
                text = "Video Converter & Remuxer",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = preselectedTitle ?: "AV1 / HEVC / VP9 / H.264 encoding & lossless MP4 ↔ MKV remuxing",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(14.dp))

            OutlinedButton(
                onClick = {
                    picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                },
                shape = CircleShape,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.Videocam, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(if (selectedUri == null) "Select Video" else "Video Selected • Change")
            }

            if (inspectedMetrics != null) {
                val estBytes = if (remuxOnly) {
                    inspectedMetrics.sizeBytes
                } else if (inspectedMetrics.durationMs > 0L) {
                    val durSec = inspectedMetrics.durationMs / 1000.0
                    ((durSec * bitrateMbps * 1_000_000.0 / 8.0) + (durSec * 128_000.0 / 8.0)).toLong()
                } else 0L
                val savedPct = if (inspectedMetrics.sizeBytes > 0L && estBytes > 0L) {
                    (((inspectedMetrics.sizeBytes - estBytes).toDouble() / inspectedMetrics.sizeBytes) * 100.0)
                        .roundToInt()
                        .coerceIn(0, 95)
                } else 0

                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "${inspectedMetrics.displayName} • ${inspectedMetrics.width}x${inspectedMetrics.height} • ${formatDuration(inspectedMetrics.durationMs)}",
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (remuxOnly) {
                                "Lossless stream copy -> ${container.ext.uppercase()} (~${formatBytes(inspectedMetrics.sizeBytes)})"
                            } else {
                                "Original: ${formatBytes(inspectedMetrics.sizeBytes)}  ->  Est. ${formatBytes(estBytes)} (~$savedPct% saved)"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Text("Output Container", style = MaterialTheme.typography.labelLarge)
            Spacer(modifier = Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                VideoContainerOption.entries.forEach { cont ->
                    FilterChip(
                        selected = container == cont,
                        onClick = { container = cont },
                        label = { Text(cont.ext.uppercase()) },
                        shape = CircleShape,
                        modifier = Modifier.testTag("conv_container_${cont.ext}")
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Lossless Remux (MP4 ↔ MKV)", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Instant container switch via FFmpeg (-c copy) without re-encoding",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(checked = remuxOnly, onCheckedChange = { remuxOnly = it })
                }
            }

            AnimatedVisibility(visible = !remuxOnly) {
                Column {
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("Resolution Preset", style = MaterialTheme.typography.labelLarge)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        VideoCompressionPreset.entries.forEach { item ->
                            FilterChip(
                                selected = preset == item,
                                onClick = {
                                    preset = item
                                    bitrateMbps = item.bitrateBps / 1_000_000f
                                },
                                label = { Text("${item.heightPx}p") },
                                shape = CircleShape
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Video Codec", style = MaterialTheme.typography.labelLarge)
                    Spacer(modifier = Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        VideoCodecOption.entries.forEach { opt ->
                            FilterChip(
                                selected = codec == opt,
                                onClick = { codec = opt },
                                label = { Text(opt.shortBadge) },
                                shape = CircleShape,
                                modifier = Modifier.testTag("conv_codec_${opt.name.lowercase()}")
                            )
                        }
                    }

                    AnimatedVisibility(visible = av1SoftwareOnly && codec == VideoCodecOption.AV1) {
                        Av1SoftwareWarningCard(modifier = Modifier.padding(top = 8.dp))
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Target Bitrate: ${String.format("%.1f", bitrateMbps)} Mbps",
                        style = MaterialTheme.typography.labelLarge
                    )
                    Slider(
                        value = bitrateMbps,
                        onValueChange = { bitrateMbps = (it * 2f).roundToInt() / 2f },
                        valueRange = 1.0f..12.0f
                    )

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Strip audio track", style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        "Remove audio stream for silent / smaller clips",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(checked = stripAudio, onCheckedChange = { stripAudio = it })
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Skip if savings < 10%", style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        "Smart storage guard avoids larger outputs",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(checked = skipIfNotSmaller, onCheckedChange = { skipIfNotSmaller = it })
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = {
                    selectedUri?.let {
                        onStartCompress(
                            it,
                            preset,
                            codec,
                            container,
                            bitrateMbps,
                            skipIfNotSmaller,
                            stripAudio,
                            remuxOnly
                        )
                    }
                },
                enabled = selectedUri != null,
                shape = CircleShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Text(
                    if (remuxOnly) "Remux Losslessly to ${container.ext.uppercase()}"
                    else "Encode ${codec.shortBadge} to ${container.ext.uppercase()}"
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AudioExtractorSheet(
    preselectedUri: Uri?,
    preselectedTitle: String?,
    defaultMp3Bitrate: Mp3BitrateOption = Mp3BitrateOption.KBPS_320,
    onDismiss: () -> Unit,
    onStartExtract: (Uri, String?, AudioTargetFormat, Mp3BitrateOption) -> Unit
) {
    var selectedUri by remember(preselectedUri) { mutableStateOf(preselectedUri) }
    var customName by remember(preselectedTitle) { mutableStateOf(preselectedTitle.orEmpty()) }
    var targetFormat by remember { mutableStateOf(AudioTargetFormat.OPUS) }
    var mp3Bitrate by remember(defaultMp3Bitrate) { mutableStateOf(defaultMp3Bitrate) }

    val videoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) selectedUri = uri
    }

    val audioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) selectedUri = uri
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainer
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Text(
                text = "Audio Extractor & Converter",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Extract from video or convert audio into IAMF (AOMedia), Opus, MP3, M4A, or FLAC",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        videoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                    },
                    shape = CircleShape,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.Videocam, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Pick Video", maxLines = 1)
                }
                OutlinedButton(
                    onClick = { audioPicker.launch("audio/*") },
                    shape = CircleShape,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.AudioFile, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Pick Audio", maxLines = 1)
                }
            }

            if (selectedUri != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Source media ready • Tap above to change",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.secondary
                )
            }

            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "Target Audio Format",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(8.dp))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))
            ) {
                FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    AudioTargetFormat.entries.forEach { fmt ->
                        FilterChip(
                            selected = targetFormat == fmt,
                            onClick = { targetFormat = fmt },
                            label = { Text(fmt.label, maxLines = 1) },
                            shape = CircleShape,
                            modifier = Modifier.testTag("audio_fmt_${fmt.ext}")
                        )
                    }
                }
            }

            val supportsBitrate = targetFormat == AudioTargetFormat.MP3 ||
                targetFormat == AudioTargetFormat.IAMF ||
                targetFormat == AudioTargetFormat.OPUS
            AnimatedVisibility(visible = supportsBitrate) {
                Column {
                    Spacer(modifier = Modifier.height(12.dp))
                    val bitrateHeading = when (targetFormat) {
                        AudioTargetFormat.IAMF -> "IAMF Audio Bitrate (AOMedia Opus)"
                        AudioTargetFormat.OPUS -> "Opus Bitrate (libopus)"
                        else -> "MP3 Bitrate (libmp3lame)"
                    }
                    Text(
                        text = bitrateHeading,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))
                    ) {
                        FlowRow(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Mp3BitrateOption.entries.forEach { rate ->
                                FilterChip(
                                    selected = mp3Bitrate == rate,
                                    onClick = { mp3Bitrate = rate },
                                    label = { Text(rate.label, maxLines = 1) },
                                    shape = CircleShape
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            OutlinedTextField(
                value = customName,
                onValueChange = { customName = it },
                label = { Text("Output audio title (optional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = {
                    selectedUri?.let {
                        onStartExtract(
                            it,
                            customName.takeIf { s -> s.isNotBlank() },
                            targetFormat,
                            mp3Bitrate
                        )
                    }
                },
                enabled = selectedUri != null,
                shape = CircleShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Text("Export ${targetFormat.ext.uppercase()} to Music/OneCraft")
            }
        }
    }
}

@Composable
private fun Av1SoftwareWarningCard(modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = Icons.Rounded.WarningAmber,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.tertiary,
                modifier = Modifier
                    .padding(top = 2.dp)
                    .size(20.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "AV1 is Software-Only on this device",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onTertiaryContainer
                )
                Text(
                    text = "OneCraft plays AV1 smoothly using Media3 dav1d software decoding, though encoding uses more CPU/battery. Choose Auto, HEVC, or VP9 for hardware acceleration.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onTertiaryContainer
                )
            }
        }
    }
}

@Composable
fun CreatePlaylistDialog(
    onDismiss: () -> Unit,
    onCreate: (String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Playlist") },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Playlist name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Button(
                onClick = { onCreate(name.ifBlank { "My Playlist" }) },
                shape = CircleShape
            ) {
                Text("Create")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun AddToPlaylistDialog(
    track: MediaTrack,
    playlists: List<PlaylistUi>,
    onDismiss: () -> Unit,
    onSelectPlaylist: (Long) -> Unit,
    onCreateNewPlaylist: (String) -> Unit
) {
    var newName by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add \"${track.title}\"") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                playlists.forEach { playlist ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectPlaylist(playlist.id) }
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.PlaylistAdd, contentDescription = null)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(playlist.name, style = MaterialTheme.typography.titleSmall)
                        }
                    }
                }
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    label = { Text("Or create new playlist") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            if (newName.isNotBlank()) {
                Button(onClick = { onCreateNewPlaylist(newName) }) {
                    Text("Create & Add")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OneCraftTopActionSheet(
    sheetType: OneCraftTopSheetType,
    tracks: List<MediaTrack>,
    downloads: List<com.tanmaydatta.onecraft.data.model.DownloadTaskUi> = emptyList(),
    onOpenNewDownload: () -> Unit = {},
    onRetryDownload: (String) -> Unit = {},
    onDismissDownload: (String) -> Unit = {},
    onPlayTrack: (MediaTrack) -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainer
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            when (sheetType) {
                OneCraftTopSheetType.HISTORY -> {
                    Text("Recently Played", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(10.dp))
                    val recent = tracks.filter { it.playCount > 0 }.sortedByDescending { it.playCount }.take(8)
                    if (recent.isEmpty()) {
                        Text(
                            text = "No playback history yet. Play a local or downloaded track to see it here.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        recent.forEachIndexed { idx, track ->
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 2.dp)
                                    .clickable {
                                        onPlayTrack(track)
                                        onDismiss()
                                    },
                                shape = groupedCardShape(idx, recent.size),
                                color = MaterialTheme.colorScheme.surfaceContainerLow
                            ) {
                                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text(track.title, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${track.playCount} plays", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
                OneCraftTopSheetType.DOWNLOADS_QUEUE -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Downloads Queue",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                onDismiss()
                                onOpenNewDownload()
                            },
                            shape = CircleShape,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("New URL", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    if (downloads.isEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "No active yt-dlp downloads",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "Paste any YouTube, SoundCloud, Instagram, or direct media URL to download or extract audio.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else {
                        downloads.take(6).forEachIndexed { idx, task ->
                            Surface(
                                shape = groupedCardShape(idx, downloads.take(6).size),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 2.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = task.title,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            val statusDetail = when (task.status) {
                                                com.tanmaydatta.onecraft.data.model.JobStatus.COMPLETED -> "Completed"
                                                com.tanmaydatta.onecraft.data.model.JobStatus.FAILED -> task.errorMessage ?: "Failed"
                                                com.tanmaydatta.onecraft.data.model.JobStatus.RUNNING -> listOfNotNull(task.speedLabel, task.etaLabel).joinToString(" • ").ifBlank { "${(task.progress * 100).toInt()}%" }
                                                com.tanmaydatta.onecraft.data.model.JobStatus.QUEUED -> "Queued"
                                            }
                                            Text(
                                                text = "${task.preset.label} • $statusDetail",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        if (task.status == com.tanmaydatta.onecraft.data.model.JobStatus.FAILED) {
                                            IconButton(onClick = { onRetryDownload(task.id) }) {
                                                Icon(Icons.Rounded.Refresh, contentDescription = "Retry")
                                            }
                                        }
                                        IconButton(onClick = { onDismissDownload(task.id) }) {
                                            Icon(Icons.Rounded.Close, contentDescription = "Dismiss")
                                        }
                                    }
                                    if (task.status == com.tanmaydatta.onecraft.data.model.JobStatus.RUNNING ||
                                        task.status == com.tanmaydatta.onecraft.data.model.JobStatus.QUEUED
                                    ) {
                                        LinearProgressIndicator(
                                            progress = { task.progress.coerceIn(0f, 1f) },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(4.dp)
                                                .clip(CircleShape)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                OneCraftTopSheetType.CODECS,
                OneCraftTopSheetType.DOWNLOAD -> {
                    onDismiss()
                }
            }
        }
    }
}
