package com.tanmaydatta.onecraft.ui

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import com.tanmaydatta.onecraft.data.model.BrowseItem
import com.tanmaydatta.onecraft.data.model.ShelfItem
import com.tanmaydatta.onecraft.data.model.Song
import com.tanmaydatta.onecraft.data.model.UiState
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

fun friendlyError(error: Throwable?): String = error?.message?.takeIf { it.isNotBlank() } ?: "Something went wrong"

fun ShelfItem.toSong(): Song = song ?: Song(
    videoId = videoId ?: id,
    title = title,
    artist = subtitle,
    thumbnailUrl = thumbnailUrl,
    isExplicit = isExplicit,
)

fun BrowseItem.toSong(): Song = Song(
    videoId = id,
    title = title,
    artist = subtitle,
    thumbnailUrl = thumbnailUrl,
    isExplicit = isExplicit,
)

fun Song.toSong(): Song = this

fun Modifier.cardMenu(@Suppress("UNUSED_PARAMETER") onMenu: () -> Unit): Modifier = this

fun ShelfItem.toCardMenu(): com.tanmaydatta.onecraft.ui.components.CardMenu? = when {
    browseId != null -> com.tanmaydatta.onecraft.ui.components.CardMenu.ForList(
        com.tanmaydatta.onecraft.ui.components.MenuList(
            browseId = browseId,
            title = title,
            subtitle = subtitle,
            thumbnailUrl = thumbnailUrl,
            type = type,
        )
    )
    videoId != null -> com.tanmaydatta.onecraft.ui.components.CardMenu.ForSong(toSong())
    else -> null
}

@Composable
fun pageBox(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) = Box(modifier = modifier, content = content)

fun pageBox(@Suppress("UNUSED_PARAMETER") bleed: PageBleed?): Pair<Float, Float> = 0f to 1f

class Loader<T>(initial: UiState<T> = UiState.Loading) {
    private val _state = MutableStateFlow(initial)
    val state: StateFlow<UiState<T>> = _state.asStateFlow()
    private val _refreshing = MutableStateFlow(false)
    val refreshing: StateFlow<Boolean> = _refreshing.asStateFlow()
    fun reload(@Suppress("UNUSED_PARAMETER") keepContent: Boolean = false) = Unit
}

@Composable
fun <T> rememberLoader(
    @Suppress("UNUSED_PARAMETER") key: Any? = null,
    @Suppress("UNUSED_PARAMETER") load: suspend () -> T,
): Loader<T> = remember(key) { Loader() }

fun opens(@Suppress("UNUSED_PARAMETER") item: Any?): Boolean = false

fun type(@Suppress("UNUSED_PARAMETER") item: Any?): String = ""

object ScreenCache {
    const val SAVING_FRESH_MS = 30_000L
    fun invalidate(@Suppress("UNUSED_PARAMETER") key: String? = null) = Unit
    fun clear() = Unit
}

object TabEvents {
    private val _reselected = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val reselected: SharedFlow<String> = _reselected
}

sealed interface LinkTarget {
    data class Song(val videoId: String) : LinkTarget
    data class Browse(val browseId: String, val params: String? = null) : LinkTarget
    data class SpotifyImport(val url: String) : LinkTarget
    data class Together(val code: String) : LinkTarget
    data class Resolve(val url: String) : LinkTarget
    data class Elsewhere(val url: String) : LinkTarget
}

object Links {
    fun parse(@Suppress("UNUSED_PARAMETER") url: String): LinkTarget? = null
    fun targetOf(@Suppress("UNUSED_PARAMETER") url: String): LinkTarget? = null
    fun open(@Suppress("UNUSED_PARAMETER") context: Context, @Suppress("UNUSED_PARAMETER") url: String) = Unit
    fun open(@Suppress("UNUSED_PARAMETER") url: String): Boolean = false
    fun receive(@Suppress("UNUSED_PARAMETER") intent: Intent?): Boolean = false
}

object LinkHandling {
    fun enabled(@Suppress("UNUSED_PARAMETER") context: Context): Boolean = false
    fun openSettings(@Suppress("UNUSED_PARAMETER") context: Context) = Unit
}

object LauncherShortcuts {
    fun update(@Suppress("UNUSED_PARAMETER") context: Context, @Suppress("UNUSED_PARAMETER") force: Boolean = false) = Unit
}
