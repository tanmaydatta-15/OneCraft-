package com.tanmaydatta.onecraft.ui.browse

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.tanmaydatta.onecraft.data.model.Song

enum class ListOrder(val label: String) {
    DEFAULT("Default"),
    RECENT("Recently added"),
    A_TO_Z("A–Z"),
    Z_TO_A("Z–A"),
    RELEASE("Release year");

    fun <T> grouped(
        items: List<T>,
        @Suppress("UNUSED_PARAMETER") years: Map<String, Int> = emptyMap(),
        @Suppress("UNUSED_PARAMETER") song: (T) -> Song,
    ): List<T> = items
}

data class SongActions(
    val currentVideoId: String? = null,
    val isPlaying: Boolean = false,
    val isSounding: Boolean = false,
    val queueSource: String? = null,
    val togglePlayPause: () -> Unit = {},
    val playSong: (Song, String) -> Unit = { _, _ -> },
    val playAll: (List<Song>, Int, Boolean, String) -> Unit = { _, _, _, _ -> },
    val smartShuffle: (List<Song>, String) -> Unit = { _, _ -> },
    val playNext: (Song) -> Unit = {},
    val addToQueue: (Song) -> Unit = {},
)

val LocalHeroTextAlign = compositionLocalOf { TextAlign.Start }

@Composable
fun CollectionHero(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit = {},
) = Box(modifier) { content() }

@Composable
fun CollectionHero(
    title: String,
    subtitle: String = "",
    explicit: Boolean = false,
    meta: String = "",
    thumbnailUrl: String?,
    fallbackCover: (@Composable () -> Unit)? = null,
    band: Any? = null,
    listState: Any? = null,
    kind: String = "",
    status: (@Composable () -> Unit)? = null,
    buttons: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier,
) = Box(modifier) {
    if (thumbnailUrl.isNullOrBlank()) fallbackCover?.invoke()
    status?.invoke()
    buttons?.invoke()
}

@Composable
fun CollectionHero(
    title: String,
    subtitle: String = "",
    explicit: Boolean = false,
    meta: String = "",
    cover: @Composable (Modifier) -> Unit,
    band: Any? = null,
    listState: Any? = null,
    kind: String = "",
    status: (@Composable () -> Unit)? = null,
    buttons: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier,
) = Box(modifier) {
    cover(Modifier)
    buttons?.invoke()
}

@Composable
fun ListHero(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit = {},
) = Box(modifier) { content() }

@Composable
fun ListHero(
    cover: @Composable (Modifier) -> Unit,
    footPadding: Dp = 0.dp,
    band: Any? = null,
    listState: Any? = null,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit = {},
) = Box(modifier) {
    cover(Modifier)
    content()
}

@Composable
fun ListPageList(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit = {},
) = Box(modifier) { content() }

@Composable
fun ListPageList(
    state: androidx.compose.foundation.lazy.LazyListState,
    band: Any? = null,
    contentPadding: androidx.compose.foundation.layout.PaddingValues = androidx.compose.foundation.layout.PaddingValues(),
    footPadding: Dp = 0.dp,
    modifier: Modifier = Modifier,
    searching: Boolean = false,
    headerKey: String? = null,
    header: (@Composable () -> Unit)? = null,
    body: androidx.compose.foundation.lazy.LazyListScope.() -> Unit,
) = androidx.compose.foundation.lazy.LazyColumn(
    state = state,
    contentPadding = contentPadding,
    modifier = modifier,
) {
    if (header != null) {
        item(key = headerKey ?: "hero") { header() }
    }
    body()
}

@Composable
fun ListPageList(
    title: String,
    subtitle: String = "",
    meta: String = "",
    cover: @Composable (Modifier) -> Unit,
    contentPadding: androidx.compose.foundation.layout.PaddingValues = androidx.compose.foundation.layout.PaddingValues(),
    footPadding: Dp = 0.dp,
    band: Any? = null,
    listState: androidx.compose.foundation.lazy.LazyListState = androidx.compose.foundation.lazy.rememberLazyListState(),
    kind: String = "",
    explicit: Boolean = false,
    status: (@Composable () -> Unit)? = null,
    buttons: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier,
    body: androidx.compose.foundation.lazy.LazyListScope.() -> Unit,
) = androidx.compose.foundation.lazy.LazyColumn(
    state = listState,
    contentPadding = contentPadding,
    modifier = modifier,
) {
    item(key = "hero") {
        cover(Modifier)
        buttons?.invoke()
    }
    body()
}

@Composable
fun ListPageTint(
    color: Color = Color.Transparent,
    modifier: Modifier = Modifier,
) = Box(modifier)

@Composable
fun ListPageTint(
    @Suppress("UNUSED_PARAMETER") coverUrl: String?,
    @Suppress("UNUSED_PARAMETER") seed: Color? = null,
    content: @Composable () -> Unit,
) = content()

@Composable
fun ListPageWash(
    color: Color = Color.Transparent,
    modifier: Modifier = Modifier,
) = Box(modifier)

@Composable
fun ListPlayRow(
    onPlay: () -> Unit = {},
    onShuffle: () -> Unit = {},
    onSmartShuffle: (() -> Unit)? = null,
    showPause: Boolean = false,
    onToggle: (() -> Unit)? = null,
    busy: Boolean = false,
    onSave: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    saved: Boolean = false,
    actionLabel: String? = null,
    extra: @Composable () -> Unit = {},
) = Row(modifier) { extra() }

@Composable
fun ListSortMenu(
    order: ListOrder = ListOrder.DEFAULT,
    onSelect: (ListOrder) -> Unit = {},
) = Unit

@Composable
fun ListSortMenu(
    @Suppress("UNUSED_PARAMETER") expanded: Boolean,
    @Suppress("UNUSED_PARAMETER") order: ListOrder,
    @Suppress("UNUSED_PARAMETER") includeRecent: Boolean = true,
    @Suppress("UNUSED_PARAMETER") onPick: (ListOrder) -> Unit = {},
    @Suppress("UNUSED_PARAMETER") onDismiss: () -> Unit = {},
) = Unit

@Composable
fun ShuffleButton(
    onClick: () -> Unit = {},
    onSmartShuffle: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    tint: Color = Color.Unspecified,
) = Box(modifier)

class PlaylistSearch(
    var query: String = "",
    var open: Boolean = false,
) {
    val active: Boolean get() = open
    fun close() {
        open = false
        query = ""
    }
}

@Composable
fun PlaylistSearchHeader(
    query: String = "",
    onQuery: (String) -> Unit = {},
    onClose: () -> Unit = {},
    modifier: Modifier = Modifier,
) = Unit

@Composable
fun PlaylistSearchHeader(
    @Suppress("UNUSED_PARAMETER") search: PlaylistSearch,
    content: @Composable () -> Unit,
) = content()

fun dismissPlaylistSearch(@Suppress("UNUSED_PARAMETER") search: PlaylistSearch? = null) = Unit
fun Modifier.dismissPlaylistSearch(
    @Suppress("UNUSED_PARAMETER") search: PlaylistSearch? = null,
    @Suppress("UNUSED_PARAMETER") enabled: Boolean = true,
): Modifier = this

fun Modifier.playlistSearchResults(@Suppress("UNUSED_PARAMETER") search: PlaylistSearch? = null): Modifier = this

fun playlistSearchResults(songs: List<Song>, query: String): List<Song> =
    if (query.isBlank()) songs else songs.filter {
        it.title.contains(query, ignoreCase = true) || it.artist.contains(query, ignoreCase = true)
    }

@Composable
fun rememberSearchReturn(
    @Suppress("UNUSED_PARAMETER") search: Any? = null,
    @Suppress("UNUSED_PARAMETER") listState: Any? = null,
    @Suppress("UNUSED_PARAMETER") key: Any? = null,
    @Suppress("UNUSED_PARAMETER") pastHeader: ((Int, Int) -> Boolean)? = null,
): Boolean = false

@Composable
fun rememberReleaseYears(
    @Suppress("UNUSED_PARAMETER") songs: List<Song>,
    @Suppress("UNUSED_PARAMETER") enabled: Boolean = true,
): Map<String, Int> = emptyMap()

@Composable
fun rememberReleaseYears(
    @Suppress("UNUSED_PARAMETER") order: ListOrder,
    @Suppress("UNUSED_PARAMETER") songs: List<Song>,
): Map<String, Int> = emptyMap()

@Composable
fun rememberBleedPadding(
    contentPadding: androidx.compose.foundation.layout.PaddingValues,
): androidx.compose.foundation.layout.PaddingValues = contentPadding

fun collectionHeroHeight(widthDp: Dp = 400.dp): Dp = (widthDp * 0.85f).coerceIn(260.dp, 420.dp)
fun coverWash(color: Color): Color = color.copy(alpha = 0.25f)
fun pageWashStops(color: Color): List<Color> = listOf(color.copy(alpha = 0.35f), Color.Transparent)
fun pageWashStops(color: Color, @Suppress("UNUSED_PARAMETER") base: Color): List<Color> = listOf(color.copy(alpha = 0.35f), Color.Transparent)
fun fullListCover(): Boolean = false
fun fullListCover(songs: List<Song>): String? = songs.firstOrNull()?.thumbnailUrl
fun playlistMeta(count: Int, durationText: String = ""): String =
    listOfNotNull("$count songs", durationText.takeIf { it.isNotBlank() }).joinToString(" • ")
fun playlistMeta(songs: List<Song>): String = playlistMeta(songs.size)

fun <T> grouped(items: List<T>, key: (T) -> String): Map<String, List<T>> = items.groupBy(key)

@androidx.compose.runtime.Composable
fun ArtistSignatureSettings() = Unit

