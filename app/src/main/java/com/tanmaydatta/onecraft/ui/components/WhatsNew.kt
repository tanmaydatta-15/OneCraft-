package com.tanmaydatta.onecraft.ui.components

import com.tanmaydatta.onecraft.ui.theme.AppShapes

import android.content.Context
import android.os.Build
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import com.tanmaydatta.onecraft.ui.theme.Icon
import androidx.compose.material3.MaterialTheme
import com.tanmaydatta.onecraft.ui.theme.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import androidx.compose.ui.res.vectorResource
import com.tanmaydatta.onecraft.ui.theme.AppIcons

/**
 * What changed, shown once after an update: the notes for each version
 * since the one last opened, newest first. Not shown on a fresh install.
 */
object WhatsNew {
    data class Note(val iconRes: ImageVector? = null, val title: String, val line: String, val iconVector: ImageVector? = null)

    /** Newest first. Add the coming version's notes at the top when releasing. */
    val NOTES: List<Pair<String, List<Note>>> = listOf(
        "4.1.0" to listOf(
            Note(AppIcons.BlurOn, "Liquid Glass dock", "Live RenderEffect frosted glass dock with Home, PDF, Browser, Tools, and a detached circular Search orb."),
            Note(AppIcons.Description, "Minimal PDF Studio", "Focused PDF-only hub with Scan to PDF, Open / Merge PDF, clean filters, and a frosted PDF Tools sheet powered by PdfCraft and Stirling tools."),
            Note(AppIcons.Tune, "Dedicated Tools Hub", "One-tap access to Video Converter (Media3 Transformer + FFmpeg), Audio Extractor, Image Compressor, Downloads, 15-Band Equalizer, Codec Radar, and Storage Analytics."),
            Note(AppIcons.AutoAwesome, "1-Click Auto-Tag", "Automatically clean track titles, fetch cover art and synced lyrics, and embed metadata straight into local MP3 and M4A files."),
            Note(AppIcons.Lock, "100% Offline-First", "No accounts, no sign-in walls, no Discord or cloud telemetry—your media and PDFs stay private on your device."),
        ),
        "4.0.0" to listOf(
            Note(AppIcons.Memory, "9-Crate Rust Core", "High-performance Rust workspace powering PDF rendering, conversion planning, media DSP math, and offline security."),
            Note(AppIcons.GraphicEq, "Live Audio Pipeline", "Inspect the active Media3 decoder, sample rate, codec, and exact bitrate directly from the player."),
            Note(AppIcons.Palette, "Reactive Material You", "Instant live updates for System/Light/Dark, Pure black AMOLED, Accent color, Material You, and Color from artwork."),
        ),
    )

    private const val PREFS = "whats_new"

    /**
     * The notes to show now, if any, and remembers the version as seen. A
     * fresh install has nothing new to tell, so it only remembers.
     */
    fun due(context: Context, version: String): List<Pair<String, List<Note>>> {
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val seen = p.getString("seen", null)
        if (seen == version) return emptyList()
        p.edit().putString("seen", version).apply()
        val fresh = seen == null && runCatching {
            val info = if (Build.VERSION.SDK_INT >= 33) {
                context.packageManager.getPackageInfo(context.packageName, android.content.pm.PackageManager.PackageInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION") context.packageManager.getPackageInfo(context.packageName, 0)
            }
            info.firstInstallTime == info.lastUpdateTime
        }.getOrDefault(true)
        if (fresh) return emptyList()
        return since(seen, version, "")
    }

    /**
     * The notes for versions after [seen] up to [version], at most three
     * versions. When [version] has none of its own (it was released before
     * they were written), its store [changelog] stands in, so an update
     * from 0.4.5 to 0.4.7 never opens on 0.4.6's notes.
     */
    internal fun since(seen: String?, version: String, changelog: String = ""): List<Pair<String, List<Note>>> {
        val notes = NOTES.filter { (v, _) -> compare(v, version) <= 0 && (seen == null || compare(v, seen) > 0) }
        val own = notes.firstOrNull()?.first?.let { compare(it, version) == 0 } == true
        val stand = if (own) null else fromChangelog(changelog).takeIf { it.isNotEmpty() }?.let { version to it }
        return (listOfNotNull(stand) + notes).take(3)
    }

    /** A store changelog's "• line" items as notes. */
    internal fun fromChangelog(text: String): List<Note> =
        text.lineSequence().map { it.trim().removePrefix("•").removePrefix("-").trim() }.filter { it.isNotEmpty() }
            .map { Note(AppIcons.NewReleases, it, "") }.toList()

    internal fun compare(a: String, b: String): Int {
        val x = a.split('.', '-').map { it.toIntOrNull() ?: 0 }
        val y = b.split('.', '-').map { it.toIntOrNull() ?: 0 }
        for (i in 0 until maxOf(x.size, y.size)) {
            val c = (x.getOrElse(i) { 0 }).compareTo(y.getOrElse(i) { 0 })
            if (c != 0) return c
        }
        return 0
    }
}

/** A release cover, readable feature cards, and older changes tucked into version groups. */
@Composable
fun WhatsNewSheet(notes: List<Pair<String, List<WhatsNew.Note>>>, version: String, onDismiss: () -> Unit) {
    val ownNotes = notes.firstOrNull()?.first == version
    FloatingCard(
        onDismiss = onDismiss,
        title = com.tanmaydatta.onecraft.i18n.Tr.f("What's new in {0}", version),
        expandable = true,
        fullFraction = 1f,
        actions = {
            Button(onClick = onDismiss, modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp)) { Text("Start listening") }
        },
    ) {
        Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())
            .padding(horizontal = 4.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            ReleaseHero(version, "Installed · ready to listen")
            if (notes.isEmpty()) Text("You're up to date. Enjoy your music.", Modifier.padding(16.dp))
            notes.forEachIndexed { group, (releaseVersion, list) ->
                if (group == 0) {
                    Text(if (ownNotes) "The highlights" else com.tanmaydatta.onecraft.i18n.Tr.f("In {0}", releaseVersion),
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.padding(top = 8.dp, start = 4.dp).semantics { heading() })
                    list.forEachIndexed { index, note -> NoteRow(note, index) }
                } else {
                    var expanded by rememberSaveable(releaseVersion) { mutableStateOf(false) }
                    Column(Modifier.fillMaxWidth().clip(AppShapes.large)
                        .background(MaterialTheme.colorScheme.surfaceContainer)) {
                        Row(Modifier.fillMaxWidth().clickable { expanded = !expanded }.padding(18.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(com.tanmaydatta.onecraft.i18n.Tr.f("Earlier · {0}", releaseVersion), style = MaterialTheme.typography.titleMedium)
                                Text(com.tanmaydatta.onecraft.i18n.Tr.f("{0} changes", list.size), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Icon(if (expanded) com.tanmaydatta.onecraft.ui.theme.vectorRes(AppIcons.ExpandLess) else com.tanmaydatta.onecraft.ui.theme.vectorRes(AppIcons.ExpandMore),
                                if (expanded) "Collapse changes" else "Expand changes")
                        }
                        if (expanded) list.forEachIndexed { index, note -> NoteRow(note, index) }
                    }
                }
            }
            Spacer(Modifier.size(8.dp))
        }
    }
}

@Composable
private fun NoteRow(note: WhatsNew.Note, index: Int) {
    val ui by com.tanmaydatta.onecraft.data.settings.AppSettings.ui.collectAsState()
    val shown = remember { Animatable(if (ui.reduceAnimation) 1f else 0f) }
    LaunchedEffect(ui.reduceAnimation) {
        if (ui.reduceAnimation) shown.snapTo(1f) else {
            delay(60L + index.coerceAtMost(5) * 45L)
            shown.animateTo(1f, spring(dampingRatio = 0.9f, stiffness = 300f))
        }
    }
    Row(
        Modifier
            .fillMaxWidth()
            .graphicsLayer {
                alpha = shown.value.coerceIn(0f, 1f)
                translationY = (1f - shown.value) * 24.dp.toPx()
            }
            .clip(AppShapes.large)
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .padding(18.dp),
        horizontalArrangement = Arrangement.Start,
        verticalAlignment = Alignment.Top,
    ) {
        Box(
            Modifier.size(42.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(note.iconVector ?: (note.iconRes ?: AppIcons.NewReleases), null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(note.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            if (note.line.isNotEmpty()) Text(note.line, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp))
        }
    }
}
