package com.tanmaydatta.onecraft.ui.share

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import com.tanmaydatta.onecraft.data.lyrics.LyricLine
import com.tanmaydatta.onecraft.data.model.Song

@Immutable
data class LyricCard(
    val song: Song,
    val lines: List<String> = emptyList(),
) {
    companion object {
        const val MAX_LINES = 5
    }
}

@Composable
fun LyricCardSheet(
    @Suppress("UNUSED_PARAMETER") song: Song,
    @Suppress("UNUSED_PARAMETER") lines: List<String>,
    @Suppress("UNUSED_PARAMETER") startAt: Int = 0,
    @Suppress("UNUSED_PARAMETER") pickable: Boolean = false,
    @Suppress("UNUSED_PARAMETER") timed: List<LyricLine>? = null,
    @Suppress("UNUSED_PARAMETER") offsetMs: Long = 0L,
    @Suppress("UNUSED_PARAMETER") canvasUrl: String? = null,
    @Suppress("UNUSED_PARAMETER") motion: Any? = null,
    onDismiss: () -> Unit,
) {
    onDismiss()
}

@Composable
fun LyricCardSheet(
    @Suppress("UNUSED_PARAMETER") card: LyricCard,
    onDismiss: () -> Unit,
) {
    onDismiss()
}
