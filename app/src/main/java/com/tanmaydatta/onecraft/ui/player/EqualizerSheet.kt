/*
 * OneCraft — OpenTune 15-Band Equalizer, Tone Matrix, AutoEq & Audio Remix DSP
 * Copyright (C) 2025-2026 Tanmay Datta
 * Adapted from OpenTune (justshivv/Opentune, GPL-3.0).
 * Features 15 ISO bands (25 Hz - 16 kHz), 13x9 2D Dotted Tone Matrix, searchable AutoEq
 * headphone presets, Audio Remix DSP (Slowed + Reverb, Nightcore, Bass Boost, Vocal Clarity +
 * Reverb Wet Mix 0-100%), Crossfade (0-12s), Gapless Flow, Balance, and Bit-Perfect USB DAC.
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.tanmaydatta.onecraft.ui.player

import android.content.Intent
import android.media.audiofx.AudioEffect
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Speaker
import androidx.compose.material.icons.rounded.SurroundSound
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Usb
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tanmaydatta.onecraft.data.local.CrossfadePref
import com.tanmaydatta.onecraft.playback.AudioRemixPreset
import com.tanmaydatta.onecraft.playback.AutoEqCatalog
import com.tanmaydatta.onecraft.playback.AutoEqProfile
import com.tanmaydatta.onecraft.playback.EqualizerPreset
import com.tanmaydatta.onecraft.playback.EqualizerSpec
import com.tanmaydatta.onecraft.playback.EqualizerState
import com.tanmaydatta.onecraft.ui.component.OneCraftSegmentedPill
import com.tanmaydatta.onecraft.ui.component.OneCraftSubScreenHeader
import com.tanmaydatta.onecraft.ui.component.OneCraftSwitch
import com.tanmaydatta.onecraft.ui.component.OneCraftThickSlider
import com.tanmaydatta.onecraft.ui.component.OpenTuneModalSheet
import com.tanmaydatta.onecraft.ui.theme.GlassFeel
import com.tanmaydatta.onecraft.ui.theme.LocalOneCraftHaptics
import com.tanmaydatta.onecraft.ui.theme.TabularMonoTextStyle
import com.tanmaydatta.onecraft.ui.theme.oneCraftDividerColor
import java.util.Locale
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.roundToInt

private enum class EqualizerViewMode(val label: String) {
    DYNAMIC("Tone Matrix"),
    MANUAL("15-Band ISO")
}

private enum class ToneScope(val label: String, val subtitle: String, val qScale: Float) {
    BROAD("Broad", "Gentle musical tilt across all 15 ISO bands", 1.8f),
    FOCUSED("Focused", "Targeted presence curve with tighter Q", 3.0f)
}

private fun tonePadTo15Bands(x: Float, y: Float, scope: ToneScope): List<Float> {
    val nx = ((x.coerceIn(0f, 1f)) - 0.5f) * 2f
    val ny = (0.5f - y.coerceIn(0f, 1f)) * 2f
    return List(EqualizerSpec.BAND_COUNT) { idx ->
        val pos = idx.toFloat() / (EqualizerSpec.BAND_COUNT - 1).toFloat()
        val tilt = (pos - 0.5f) * 2f
        val tiltDb = nx * tilt * 7.5f

        val midDist = (pos - 0.5f) * scope.qScale
        val midBell = exp(-(midDist * midDist)).toFloat()
        val contourDb = ny * ((midBell * 2f) - 1f) * 6.5f

        val raw = (tiltDb + contourDb).coerceIn(EqualizerSpec.MIN_DB, EqualizerSpec.MAX_DB)
        (raw * 2f).roundToInt() / 2f
    }
}

private fun estimateTonePadCoords15(bands: List<Float>): Pair<Float, Float> {
    val norm = EqualizerSpec.normalizeBands(bands)
    val lowAvg = norm.subList(0, 5).average().toFloat()
    val midAvg = norm.subList(5, 10).average().toFloat()
    val highAvg = norm.subList(10, 15).average().toFloat()
    val tilt = ((highAvg - lowAvg) / 15f).coerceIn(-1f, 1f)
    val midContour = ((midAvg - (lowAvg + highAvg) * 0.5f) / 13f).coerceIn(-1f, 1f)
    val x = (tilt * 0.5f + 0.5f).coerceIn(0f, 1f)
    val y = (0.5f - midContour * 0.5f).coerceIn(0f, 1f)
    return x to y
}

@Composable
fun OpenTuneEqualizerScreen(
    state: EqualizerState,
    balance: Float = 0f,
    crossfade: CrossfadePref = CrossfadePref.OFF,
    gaplessFlow: Boolean = true,
    bitPerfectUsbDac: Boolean = false,
    isUsbDacConnected: Boolean = false,
    onToggleMaster: (Boolean) -> Unit,
    onSelectPreset: (EqualizerPreset) -> Unit,
    onSelectAutoEqProfile: (AutoEqProfile) -> Unit = {},
    onClearAutoEqProfile: () -> Unit = {},
    onApplyAudioRemixPreset: (AudioRemixPreset) -> Unit = {},
    onSetReverbWetPercent: (Int) -> Unit = {},
    onChangeBandDb: (bandIndex: Int, db: Float) -> Unit,
    onApplyTonePadBands: (List<Float>) -> Unit,
    onChangeBalance: (Float) -> Unit = {},
    onSetCrossfade: (CrossfadePref) -> Unit = {},
    onSetGaplessFlow: (Boolean) -> Unit = {},
    onToggleBitPerfectUsbDac: (Boolean) -> Unit = {},
    onToggleBassBoost: (Boolean) -> Unit,
    onChangeBassBoostStrength: (Int) -> Unit,
    onToggleVirtualizer: (Boolean) -> Unit,
    onChangeVirtualizerStrength: (Int) -> Unit,
    onResetFlat: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val haptics = LocalOneCraftHaptics.current

    var viewMode by rememberSaveable { mutableStateOf(EqualizerViewMode.DYNAMIC) }
    var toneScope by rememberSaveable { mutableStateOf(ToneScope.BROAD) }
    var showPresetPicker by remember { mutableStateOf(false) }
    var showAutoEqSheet by remember { mutableStateOf(false) }

    val initialCoords = remember(state.preset, state.autoEqProfileName) {
        estimateTonePadCoords15(state.bandLevelsDb)
    }
    var padX by rememberSaveable { mutableFloatStateOf(initialCoords.first) }
    var padY by rememberSaveable { mutableFloatStateOf(initialCoords.second) }

    LaunchedEffect(state.preset, state.autoEqProfileName) {
        if (state.preset != EqualizerPreset.CUSTOM || state.autoEqProfileName.isNotBlank()) {
            val (ex, ey) = estimateTonePadCoords15(state.bandLevelsDb)
            padX = ex
            padY = ey
        }
    }

    Surface(
        modifier = modifier
            .fillMaxSize()
            .testTag("equalizer_screen"),
        color = cs.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
        ) {
            OneCraftSubScreenHeader(
                title = "Equalizer & DSP",
                onBack = onBack,
                backTestTag = "equalizer_back_btn",
                trailingTopContent = {
                    IconButton(onClick = {
                        haptics.play(GlassFeel.Tick)
                        onResetFlat()
                    }) {
                        Icon(
                            imageVector = Icons.Rounded.RestartAlt,
                            contentDescription = "Reset flat",
                            tint = cs.onSurfaceVariant
                        )
                    }
                }
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Master Equalizer Toggle
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = cs.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onToggleMaster(!state.enabled) }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "15-Band Mastering Equalizer",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = cs.onSurface
                            )
                            Text(
                                text = if (state.autoEqProfileName.isNotBlank()) {
                                    "AutoEq Active: ${state.autoEqProfileName}"
                                } else {
                                    "25 Hz – 16 kHz ISO curve with real-time Android DSP"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant
                            )
                        }
                        OneCraftSwitch(
                            checked = state.enabled,
                            onCheckedChange = onToggleMaster,
                            modifier = Modifier.testTag("eq_master_switch")
                        )
                    }
                }

                // AutoEq Headphone Preset Selector Card
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = cs.surfaceContainerLow,
                    border = if (state.autoEqProfileName.isNotBlank()) {
                        BorderStroke(1.2.dp, cs.primary.copy(alpha = 0.6f))
                    } else null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .clickable { showAutoEqSheet = true }
                        .testTag("eq_autoeq_card")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Headphones,
                            contentDescription = null,
                            tint = cs.primary,
                            modifier = Modifier.size(22.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "AutoEq Headphone Targets",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = cs.onSurface
                            )
                            Text(
                                text = state.autoEqProfileName.ifBlank { "Harman, Sony WH-1000XM5, AirPods Pro, HD600, Moondrop…" },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (state.autoEqProfileName.isNotBlank()) cs.primary else cs.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (state.autoEqProfileName.isNotBlank()) {
                            IconButton(onClick = onClearAutoEqProfile) {
                                Icon(Icons.Rounded.Close, contentDescription = "Clear AutoEq", modifier = Modifier.size(18.dp))
                            }
                        } else {
                            Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = cs.onSurfaceVariant)
                        }
                    }
                }

                // View Mode Segmented Pill (Tone Matrix vs 15-Band ISO)
                OneCraftSegmentedPill(
                    options = EqualizerViewMode.entries,
                    selectedOption = viewMode,
                    onSelect = { viewMode = it },
                    labelOf = { it.label },
                    testTagPrefix = "eq_view_mode",
                    modifier = Modifier.fillMaxWidth()
                )

                // Interactive EQ Stage
                val activeAlpha = if (state.enabled) 1f else 0.45f
                AnimatedContent(
                    targetState = viewMode,
                    label = "eq_view_mode",
                    modifier = Modifier.alpha(activeAlpha)
                ) { mode ->
                    if (mode == EqualizerViewMode.DYNAMIC) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Surface(
                                shape = RoundedCornerShape(22.dp),
                                color = cs.surfaceContainerLow,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "2D Tone Matrix",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = cs.onSurface
                                        )
                                        Text(
                                            text = toneScope.subtitle,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = cs.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    OneCraftToneMatrixPad(
                                        padX = padX,
                                        padY = padY,
                                        enabled = state.enabled,
                                        accentColor = cs.primary,
                                        dotBaseColor = cs.onSurface,
                                        onCoordsChanged = { nx, ny ->
                                            padX = nx
                                            padY = ny
                                            onApplyTonePadBands(tonePadTo15Bands(nx, ny, toneScope))
                                        }
                                    )

                                    OneCraftSegmentedPill(
                                        options = ToneScope.entries,
                                        selectedOption = toneScope,
                                        onSelect = { scope ->
                                            toneScope = scope
                                            onApplyTonePadBands(tonePadTo15Bands(padX, padY, scope))
                                        },
                                        labelOf = { it.label },
                                        testTagPrefix = "eq_tone_scope",
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    } else {
                        // 15-Band ISO Sliders (25 Hz .. 16 kHz)
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = cs.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "15-Band ISO Graphic EQ",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = cs.onSurface
                                    )
                                    Text(
                                        text = state.preset.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = cs.primary,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .clickable { showPresetPicker = true }
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }

                                val normalized = EqualizerSpec.normalizeBands(state.bandLevelsDb)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    EqualizerSpec.BAND_LABELS.forEachIndexed { idx, label ->
                                        val gainDb = normalized[idx]
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(6.dp),
                                            modifier = Modifier.width(38.dp)
                                        ) {
                                            Text(
                                                text = String.format(Locale.US, "%+.0f", gainDb),
                                                style = TabularMonoTextStyle.copy(fontSize = 10.sp),
                                                color = if (gainDb != 0f) cs.primary else cs.onSurfaceVariant
                                            )
                                            VerticalEqBandSlider(
                                                gainDb = gainDb,
                                                enabled = state.enabled,
                                                accentColor = cs.primary,
                                                trackColor = cs.surfaceContainerHighest,
                                                onGainChange = { db -> onChangeBandDb(idx, db) }
                                            )
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                                color = cs.onSurfaceVariant,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Quick Preset Card
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = cs.surfaceContainerLow,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { showPresetPicker = true }
                        .testTag("eq_preset_picker_btn")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Equalizer, contentDescription = null, tint = cs.onSurfaceVariant)
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "EQ Curve Preset",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = state.preset.label,
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                        Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = cs.onSurfaceVariant)
                    }
                }

                // Audio Remix DSP (Slowed + Reverb, Nightcore, Bass Boost, Vocal Clarity + Reverb Wet Mix)
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = cs.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = cs.primary, modifier = Modifier.size(20.dp))
                            Text(
                                text = "Audio Remix DSP & Reverb",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = cs.onSurface
                            )
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AudioRemixPreset.entries.forEach { remix ->
                                FilterChip(
                                    selected = false,
                                    onClick = {
                                        haptics.play(GlassFeel.Tap)
                                        onApplyAudioRemixPreset(remix)
                                    },
                                    label = { Text(remix.label) },
                                    modifier = Modifier.testTag("eq_remix_${remix.name.lowercase()}")
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Hall Reverb Wet Mix", style = MaterialTheme.typography.labelLarge)
                            Text(
                                text = "${state.reverbWetPercent}%",
                                style = TabularMonoTextStyle,
                                fontWeight = FontWeight.Bold,
                                color = cs.primary
                            )
                        }
                        OneCraftThickSlider(
                            value = state.reverbWetPercent / 100f,
                            onValueChange = { onSetReverbWetPercent((it * 100f).roundToInt()) },
                            modifier = Modifier.testTag("eq_reverb_slider")
                        )
                    }
                }

                // Spatial, BassBoost, L/R Balance & Playback Transition
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = cs.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = "Dynamics, Balance & Transitions",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = cs.onSurface
                        )

                        // L/R Balance
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("L / R Channel Balance", style = MaterialTheme.typography.labelLarge)
                            val balText = when {
                                balance < -0.04f -> "L ${(-balance * 100).roundToInt()}%"
                                balance > 0.04f -> "R ${(balance * 100).roundToInt()}%"
                                else -> "Center"
                            }
                            Text(balText, style = TabularMonoTextStyle, fontWeight = FontWeight.Bold)
                        }
                        OneCraftThickSlider(
                            value = (balance + 1f) / 2f,
                            onValueChange = { frac ->
                                val raw = (frac * 2f) - 1f
                                onChangeBalance(if (kotlin.math.abs(raw) < 0.06f) 0f else raw)
                            }
                        )

                        HorizontalDivider(thickness = 0.5.dp, color = cs.oneCraftDividerColor())

                        // Bass Boost
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Speaker, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Bass Boost", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                            OneCraftSwitch(checked = state.bassBoostEnabled, onCheckedChange = onToggleBassBoost)
                        }
                        if (state.bassBoostEnabled) {
                            OneCraftThickSlider(
                                value = state.bassBoostStrength / 1000f,
                                onValueChange = { onChangeBassBoostStrength((it * 1000f).roundToInt()) }
                            )
                        }

                        // Virtualizer
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.SurroundSound, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Surround Sound Virtualizer", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                            OneCraftSwitch(checked = state.virtualizerEnabled, onCheckedChange = onToggleVirtualizer)
                        }
                        if (state.virtualizerEnabled) {
                            OneCraftThickSlider(
                                value = state.virtualizerStrength / 1000f,
                                onValueChange = { onChangeVirtualizerStrength((it * 1000f).roundToInt()) }
                            )
                        }

                        HorizontalDivider(thickness = 0.5.dp, color = cs.oneCraftDividerColor())

                        // Crossfade
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Crossfade Duration", style = MaterialTheme.typography.labelLarge)
                            Text(crossfade.label, style = TabularMonoTextStyle, color = cs.primary, fontWeight = FontWeight.Bold)
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CrossfadePref.entries.forEach { opt ->
                                FilterChip(
                                    selected = crossfade == opt,
                                    onClick = { onSetCrossfade(opt) },
                                    label = { Text(if (opt.seconds == 0) "Off" else "${opt.seconds}s") }
                                )
                            }
                        }

                        // Gapless playback
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.GraphicEq, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Gapless Playback Flow", style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    text = "Seamless transitions across album & mix tracks",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = cs.onSurfaceVariant
                                )
                            }
                            OneCraftSwitch(checked = gaplessFlow, onCheckedChange = onSetGaplessFlow)
                        }

                        // Android 14+ Bit-Perfect USB DAC
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Usb, contentDescription = null, tint = if (isUsbDacConnected) cs.primary else cs.onSurfaceVariant, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Bit-Perfect USB DAC (Android 14+)", style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    text = if (isUsbDacConnected) "USB DAC detected • Bypass mixer when active" else "Connect USB-C DAC to enable exclusive output",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (isUsbDacConnected) cs.primary else cs.onSurfaceVariant
                                )
                            }
                            OneCraftSwitch(checked = bitPerfectUsbDac, onCheckedChange = onToggleBitPerfectUsbDac)
                        }
                    }
                }

                // System Equalizer Intent Link
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = cs.surfaceContainerLow,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .clickable {
                            runCatching {
                                val eqIntent = Intent(AudioEffect.ACTION_DISPLAY_AUDIO_EFFECT_CONTROL_PANEL).apply {
                                    putExtra(AudioEffect.EXTRA_PACKAGE_NAME, context.packageName)
                                    putExtra(AudioEffect.EXTRA_CONTENT_TYPE, AudioEffect.CONTENT_TYPE_MUSIC)
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                                context.startActivity(eqIntent)
                            }
                        }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Tune, contentDescription = null, tint = cs.onSurfaceVariant)
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "Open System Audio Effects Panel",
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = cs.onSurfaceVariant)
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }

    if (showPresetPicker) {
        AlertDialog(
            onDismissRequest = { showPresetPicker = false },
            title = { Text("EQ Presets", fontWeight = FontWeight.Bold) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    EqualizerPreset.entries.forEach { preset ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    onSelectPreset(preset)
                                    showPresetPicker = false
                                }
                                .padding(horizontal = 10.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = preset.label,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (state.preset == preset) FontWeight.Bold else FontWeight.Normal,
                                color = if (state.preset == preset) cs.primary else cs.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            if (state.preset == preset) {
                                Icon(Icons.Rounded.Check, contentDescription = null, tint = cs.primary)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showPresetPicker = false }) {
                    Text("Done")
                }
            }
        )
    }

    if (showAutoEqSheet) {
        AutoEqSearchSheet(
            activeProfileName = state.autoEqProfileName,
            onSelectProfile = { profile ->
                onSelectAutoEqProfile(profile)
                showAutoEqSheet = false
            },
            onDismiss = { showAutoEqSheet = false }
        )
    }
}

@Composable
private fun OneCraftToneMatrixPad(
    padX: Float,
    padY: Float,
    enabled: Boolean,
    accentColor: Color,
    dotBaseColor: Color,
    onCoordsChanged: (Float, Float) -> Unit
) {
    val cols = 13
    val rows = 9
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1.42f)
            .clip(RoundedCornerShape(18.dp))
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                detectTapGestures { offset ->
                    val nx = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                    val ny = (offset.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                    onCoordsChanged(nx, ny)
                }
            }
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                detectDragGestures { change, _ ->
                    change.consume()
                    val nx = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                    val ny = (change.position.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                    onCoordsChanged(nx, ny)
                }
            }
            .testTag("eq_tone_matrix_pad")
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val padPx = 18.dp.toPx()
            val usableW = (size.width - padPx * 2f).coerceAtLeast(1f)
            val usableH = (size.height - padPx * 2f).coerceAtLeast(1f)
            val px = padPx + padX * usableW
            val py = padPx + padY * usableH

            for (r in 0 until rows) {
                for (c in 0 until cols) {
                    val cx = padPx + (c.toFloat() / (cols - 1)) * usableW
                    val cy = padPx + (r.toFloat() / (rows - 1)) * usableH
                    val dist = hypot((cx - px).toDouble(), (cy - py).toDouble()).toFloat()
                    val influence = (1f - (dist / (usableW * 0.32f))).coerceIn(0f, 1f)
                    val dotRadius = 2.4.dp.toPx() + influence * 4.dp.toPx()
                    val dotColor = if (influence > 0.25f) {
                        accentColor.copy(alpha = 0.35f + influence * 0.65f)
                    } else {
                        dotBaseColor.copy(alpha = 0.18f)
                    }
                    drawCircle(color = dotColor, radius = dotRadius, center = Offset(cx, cy))
                }
            }

            drawCircle(
                color = accentColor,
                radius = 12.dp.toPx(),
                center = Offset(px, py)
            )
            drawCircle(
                color = Color.White,
                radius = 4.5.dp.toPx(),
                center = Offset(px, py)
            )
        }
    }
}

@Composable
private fun VerticalEqBandSlider(
    gainDb: Float,
    enabled: Boolean,
    accentColor: Color,
    trackColor: Color,
    onGainChange: (Float) -> Unit
) {
    val norm = ((gainDb - EqualizerSpec.MIN_DB) / (EqualizerSpec.MAX_DB - EqualizerSpec.MIN_DB)).coerceIn(0f, 1f)
    Box(
        modifier = Modifier
            .width(34.dp)
            .height(148.dp)
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                detectTapGestures { offset ->
                    val frac = 1f - (offset.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                    val db = EqualizerSpec.MIN_DB + frac * (EqualizerSpec.MAX_DB - EqualizerSpec.MIN_DB)
                    onGainChange((db * 2f).roundToInt() / 2f)
                }
            }
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                detectVerticalDragGestures { change, _ ->
                    change.consume()
                    val frac = 1f - (change.position.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                    val db = EqualizerSpec.MIN_DB + frac * (EqualizerSpec.MAX_DB - EqualizerSpec.MIN_DB)
                    onGainChange((db * 2f).roundToInt() / 2f)
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val trackW = 6.dp.toPx()
            val trackX = (size.width - trackW) / 2f
            drawRoundRect(
                color = trackColor,
                topLeft = Offset(trackX, 0f),
                size = Size(trackW, size.height),
                cornerRadius = CornerRadius(trackW / 2f, trackW / 2f)
            )
            val thumbY = size.height * (1f - norm)
            val midY = size.height / 2f
            val top = minOf(midY, thumbY)
            val fillH = kotlin.math.abs(thumbY - midY).coerceAtLeast(2.dp.toPx())
            drawRoundRect(
                color = accentColor,
                topLeft = Offset(trackX, top),
                size = Size(trackW, fillH),
                cornerRadius = CornerRadius(trackW / 2f, trackW / 2f)
            )
            drawCircle(
                color = accentColor,
                radius = 7.dp.toPx(),
                center = Offset(size.width / 2f, thumbY)
            )
        }
    }
}

@Composable
private fun AutoEqSearchSheet(
    activeProfileName: String,
    onSelectProfile: (AutoEqProfile) -> Unit,
    onDismiss: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    var query by remember { mutableStateOf("") }
    val filtered = remember(query) { AutoEqCatalog.search(query) }

    OpenTuneModalSheet(
        onDismiss = onDismiss,
        modifier = Modifier.testTag("autoeq_search_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "AutoEq Headphone Targets",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = cs.onSurface
            )
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                placeholder = { Text("Search brand, model, IEM, Harman…") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("autoeq_search_input")
            )
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 380.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 4.dp)
            ) {
                items(filtered, key = { it.id }) { profile ->
                    val fullName = "${profile.brand} ${profile.model}"
                    val selected = activeProfileName.equals(fullName, ignoreCase = true)
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (selected) cs.primaryContainer.copy(alpha = 0.55f) else cs.surfaceContainerHigh,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onSelectProfile(profile) }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = fullName,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = cs.onSurface
                                )
                                Text(
                                    text = "${profile.category} • ${profile.target}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = cs.onSurfaceVariant
                                )
                            }
                            if (selected) {
                                Icon(Icons.Rounded.Check, contentDescription = "Selected", tint = cs.primary)
                            }
                        }
                    }
                }
            }
        }
    }
}
