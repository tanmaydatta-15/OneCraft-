package com.tanmaydatta.onecraft.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tanmaydatta.onecraft.OneCraftApplication
import com.tanmaydatta.onecraft.R
import com.tanmaydatta.onecraft.ui.component.formatBytes
import com.tanmaydatta.onecraft.ui.components.GlassBackButton
import com.tanmaydatta.onecraft.ui.components.TopEdgeFrost
import com.tanmaydatta.onecraft.updater.AppReleaseInfo
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val PLAY_BLUE = Color(0xFF1A73E8)

private enum class UpdateActionPhase {
    IDLE_UP_TO_DATE,
    UPDATE_AVAILABLE,
    DOWNLOADING,
    APPLYING,
    READY_TO_INSTALL
}

@Composable
fun UpdatesScreen(
    installedVersionLabel: String,
    isCheckingUpdates: Boolean,
    updateCheckResultMessage: String?,
    availableRelease: AppReleaseInfo?,
    latestGitHubRelease: AppReleaseInfo? = null,
    isDownloadingUpdate: Boolean,
    updateDownloadProgress: Float,
    updateDownloadStage: String? = null,
    downloadedApkPath: String?,
    needsInstallPermission: Boolean,
    onCheckForUpdates: () -> Unit,
    onDownloadAndInstall: (forceFullApk: Boolean) -> Unit,
    onCancelDownload: () -> Unit,
    onRetryInstallApk: () -> Unit,
    onOpenUnknownSourcesSettings: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val cs = MaterialTheme.colorScheme

    var overflowOpen by remember { mutableStateOf(false) }
    var detailsExpanded by remember { mutableStateOf(false) }
    var showCrashLog by remember { mutableStateOf(false) }
    var crashLogText by remember { mutableStateOf<String?>(null) }

    val release = availableRelease ?: latestGitHubRelease
    val hasUpdate = availableRelease != null
    val isApplying = isDownloadingUpdate && (
        updateDownloadStage?.contains("Applying", true) == true ||
            updateDownloadStage?.contains("Verifying", true) == true
        )

    val phase = when {
        !downloadedApkPath.isNullOrBlank() -> UpdateActionPhase.READY_TO_INSTALL
        isApplying -> UpdateActionPhase.APPLYING
        isDownloadingUpdate -> UpdateActionPhase.DOWNLOADING
        hasUpdate -> UpdateActionPhase.UPDATE_AVAILABLE
        else -> UpdateActionPhase.IDLE_UP_TO_DATE
    }

    val iconScale by animateFloatAsState(
        targetValue = if (isCheckingUpdates || isDownloadingUpdate) 0.65f else 1f,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 360f),
        label = "updateIconScale"
    )
    val ringProgress by animateFloatAsState(
        targetValue = updateDownloadProgress.coerceIn(0f, 1f),
        animationSpec = tween(220),
        label = "updateRingProgress"
    )
    val chevronAngle by animateFloatAsState(
        targetValue = if (detailsExpanded) 180f else 0f,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 350f),
        label = "updateChevron"
    )
    val infinite = rememberInfiniteTransition(label = "updateSpin")
    val spinAngle by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(950, easing = LinearEasing)),
        label = "spinAngle"
    )

    val releaseDateLabel = remember(release?.publishedAtMs) {
        val ts = release?.publishedAtMs ?: 0L
        if (ts > 0L) SimpleDateFormat("MMM d, yyyy", Locale.getDefault()).format(Date(ts)) else "Latest build"
    }

    val sizeBadge = remember(release) {
        when {
            release == null -> null
            release.isDeltaPatchApplicable && release.patchSizeBytes > 0L ->
                "Delta patch • ${formatBytes(release.patchSizeBytes)}"
            release.apkSizeBytes > 0L ->
                "${release.deltaFallbackReason ?: "Full APK"} • ${formatBytes(release.apkSizeBytes)}"
            else -> release.deltaFallbackReason ?: "Full APK"
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(cs.background)
            .testTag("updates_screen")
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            item(key = "top_bar") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(top = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    GlassBackButton(onClick = onBack, modifier = Modifier.testTag("updates_back_btn"))
                    Box {
                        IconButton(
                            onClick = { overflowOpen = true },
                            modifier = Modifier.testTag("updates_overflow_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MoreVert,
                                contentDescription = "More options",
                                tint = cs.onBackground
                            )
                        }
                        DropdownMenu(
                            expanded = overflowOpen,
                            onDismissRequest = { overflowOpen = false },
                            containerColor = cs.surfaceContainerHigh
                        ) {
                            DropdownMenuItem(
                                text = { Text("Check again") },
                                onClick = {
                                    overflowOpen = false
                                    onCheckForUpdates()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Force full APK") },
                                enabled = release != null && !isDownloadingUpdate,
                                onClick = {
                                    overflowOpen = false
                                    onDownloadAndInstall(true)
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("View crash log") },
                                onClick = {
                                    overflowOpen = false
                                    crashLogText = OneCraftApplication.readLastCrashLog(context)
                                    showCrashLog = true
                                }
                            )
                        }
                    }
                }
            }

            // Play Store-style Hero Row
            item(key = "hero") {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Box(
                            modifier = Modifier.size(64.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isCheckingUpdates || isDownloadingUpdate) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val strokeWidth = 3.5.dp.toPx()
                                    drawCircle(
                                        color = PLAY_BLUE.copy(alpha = 0.16f),
                                        style = Stroke(width = strokeWidth)
                                    )
                                    if (isCheckingUpdates || isApplying) {
                                        drawArc(
                                            color = PLAY_BLUE,
                                            startAngle = spinAngle,
                                            sweepAngle = 95f,
                                            useCenter = false,
                                            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                                        )
                                    } else {
                                        drawArc(
                                            color = PLAY_BLUE,
                                            startAngle = -90f,
                                            sweepAngle = (ringProgress * 360f).coerceAtLeast(6f),
                                            useCenter = false,
                                            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                                        )
                                    }
                                }
                            }
                            Image(
                                painter = painterResource(id = R.drawable.ic_onecraft_logo),
                                contentDescription = "OneCraft logo",
                                modifier = Modifier
                                    .size(64.dp)
                                    .scale(iconScale)
                                    .clip(RoundedCornerShape(16.dp))
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "OneCraft",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = cs.onBackground
                            )
                            Text(
                                text = when {
                                    isCheckingUpdates -> "Checking GitHub releases..."
                                    isDownloadingUpdate -> updateDownloadStage ?: "Downloading update..."
                                    !downloadedApkPath.isNullOrBlank() -> "Ready to install ${release?.resolvedVersionLabel.orEmpty()}"
                                    hasUpdate -> "${release?.resolvedVersionLabel.orEmpty()} available • Installed $installedVersionLabel"
                                    else -> "Installed $installedVersionLabel"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = cs.onSurfaceVariant
                            )
                            if (sizeBadge != null && (hasUpdate || isDownloadingUpdate)) {
                                Text(
                                    text = if (isDownloadingUpdate && !isApplying) {
                                        "${(ringProgress * 100).toInt()}% • $sizeBadge"
                                    } else {
                                        sizeBadge
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (release?.isDeltaPatchApplicable == true) PLAY_BLUE else cs.onSurfaceVariant
                                )
                            }
                        }
                    }

                    // Verified by SHA-256 badge
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.VerifiedUser,
                            contentDescription = "Verified by SHA-256",
                            tint = Color(0xFF188038),
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Verified by SHA-256",
                            style = MaterialTheme.typography.labelLarge,
                            color = cs.onSurfaceVariant
                        )
                    }

                    // Animated Play Store action buttons
                    AnimatedContent(
                        targetState = phase,
                        transitionSpec = { (fadeIn(tween(180)) togetherWith fadeOut(tween(140))) },
                        label = "updateActionButtons"
                    ) { currentPhase ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            when (currentPhase) {
                                UpdateActionPhase.IDLE_UP_TO_DATE -> {
                                    OutlinedButton(
                                        onClick = onCheckForUpdates,
                                        enabled = !isCheckingUpdates,
                                        shape = CircleShape,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("updates_check_btn")
                                    ) {
                                        Text(if (isCheckingUpdates) "Checking..." else "Check again")
                                    }
                                    Button(
                                        onClick = onBack,
                                        shape = CircleShape,
                                        colors = ButtonDefaults.buttonColors(containerColor = PLAY_BLUE),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                    ) {
                                        Text("Open", color = Color.White, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                                UpdateActionPhase.UPDATE_AVAILABLE -> {
                                    Button(
                                        onClick = { onDownloadAndInstall(false) },
                                        shape = CircleShape,
                                        colors = ButtonDefaults.buttonColors(containerColor = PLAY_BLUE),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("updates_download_btn")
                                    ) {
                                        Text("Update", color = Color.White, fontWeight = FontWeight.SemiBold)
                                    }
                                    OutlinedButton(
                                        onClick = onBack,
                                        shape = CircleShape,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                    ) {
                                        Text("Open")
                                    }
                                }
                                UpdateActionPhase.DOWNLOADING -> {
                                    OutlinedButton(
                                        onClick = onCancelDownload,
                                        shape = CircleShape,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("updates_cancel_btn")
                                    ) {
                                        Text("Cancel")
                                    }
                                }
                                UpdateActionPhase.APPLYING -> {
                                    OutlinedButton(
                                        onClick = {},
                                        enabled = false,
                                        shape = CircleShape,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                    ) {
                                        Text("Cancel")
                                    }
                                    OutlinedButton(
                                        onClick = onBack,
                                        shape = CircleShape,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                    ) {
                                        Text("Open")
                                    }
                                }
                                UpdateActionPhase.READY_TO_INSTALL -> {
                                    Button(
                                        onClick = {
                                            if (needsInstallPermission) onOpenUnknownSourcesSettings()
                                            else onRetryInstallApk()
                                        },
                                        shape = CircleShape,
                                        colors = ButtonDefaults.buttonColors(containerColor = PLAY_BLUE),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("updates_install_btn")
                                    ) {
                                        Text(
                                            if (needsInstallPermission) "Allow install" else "Restart",
                                            color = Color.White,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = onBack,
                                        shape = CircleShape,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                    ) {
                                        Text("Open")
                                    }
                                }
                            }
                        }
                    }

                    if (!updateCheckResultMessage.isNullOrBlank()) {
                        Text(
                            text = updateCheckResultMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant
                        )
                    }
                }
            }

            // Expandable technical details row
            item(key = "details_card") {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = cs.surfaceContainerLow,
                    border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { detailsExpanded = !detailsExpanded }
                                .padding(horizontal = 18.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Update details",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = cs.onSurface
                            )
                            Icon(
                                imageVector = Icons.Rounded.ExpandMore,
                                contentDescription = if (detailsExpanded) "Collapse" else "Expand",
                                tint = cs.onSurfaceVariant,
                                modifier = Modifier.rotate(chevronAngle)
                            )
                        }
                        AnimatedVisibility(
                            visible = detailsExpanded,
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 18.dp, end = 18.dp, bottom = 16.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text("Installed: $installedVersionLabel", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                                Text("Channel: GitHub Releases (tanmaydatta-15/OneCraft-)", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                                if (release != null) {
                                    Text("Latest tag: ${release.tagName}", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                                    Text(
                                        text = if (release.isDeltaPatchApplicable) {
                                            "Delivery: RFC 3284 VCDIFF delta patch (${formatBytes(release.patchSizeBytes)})"
                                        } else {
                                            "Delivery: ${release.deltaFallbackReason ?: "Full APK"} (${formatBytes(release.apkSizeBytes)})"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = cs.onSurfaceVariant
                                    )
                                    if (!release.expectedSha256.isNullOrBlank()) {
                                        Text(
                                            text = "SHA-256: ${release.expectedSha256.take(18)}…",
                                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                            color = cs.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // What's new section
            item(key = "whats_new") {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = cs.surfaceContainerLow,
                    border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "What's new •",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = cs.onSurface
                        )
                        Text(
                            text = "Last updated $releaseDateLabel",
                            style = MaterialTheme.typography.labelMedium,
                            color = cs.onSurfaceVariant
                        )
                        val notes = release?.releaseNotes?.takeIf { it.isNotBlank() }
                            ?: "Tap Check again to load the latest release notes from GitHub."
                        notes.lines()
                            .map { it.trim() }
                            .filter { it.isNotBlank() }
                            .take(24)
                            .forEach { rawLine ->
                                val clean = rawLine
                                    .removePrefix("### ")
                                    .removePrefix("## ")
                                    .removePrefix("# ")
                                    .replace("**", "")
                                    .replace("`", "")
                                Text(
                                    text = clean,
                                    style = if (rawLine.startsWith("#")) {
                                        MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                                    } else {
                                        MaterialTheme.typography.bodyMedium
                                    },
                                    color = if (rawLine.startsWith("#")) cs.onSurface else cs.onSurfaceVariant
                                )
                            }
                    }
                }
            }
        }

        TopEdgeFrost(modifier = Modifier.align(Alignment.TopCenter))
    }

    if (showCrashLog) {
        AlertDialog(
            onDismissRequest = { showCrashLog = false },
            containerColor = cs.surfaceContainerHigh,
            tonalElevation = 0.dp,
            title = { Text("Last crash log", fontWeight = FontWeight.Bold) },
            text = {
                val content = crashLogText
                if (content.isNullOrBlank()) {
                    Text("No crash logs recorded in filesDir/last_crash.txt.")
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(260.dp)
                            .verticalScroll(rememberScrollState())
                    ) {
                        Text(
                            text = content,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp
                            )
                        )
                    }
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (!crashLogText.isNullOrBlank()) {
                        TextButton(onClick = { clipboard.setText(AnnotatedString(crashLogText.orEmpty())) }) {
                            Text("Copy")
                        }
                    }
                    TextButton(onClick = { showCrashLog = false }) { Text("Close") }
                }
            }
        )
    }
}
