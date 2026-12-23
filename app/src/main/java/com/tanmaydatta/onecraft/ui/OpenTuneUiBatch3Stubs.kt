package com.tanmaydatta.onecraft.ui

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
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

class Loader<T>(
    private val cacheKey: String? = null,
    initial: UiState<T> = UiState.Loading,
) {
    private val _state = MutableStateFlow(initial)
    val state: StateFlow<UiState<T>> = _state.asStateFlow()
    private val _refreshing = MutableStateFlow(false)
    val refreshing: StateFlow<Boolean> = _refreshing.asStateFlow()
    private val _reloadNonce = MutableStateFlow(0)
    internal val reloadNonce: StateFlow<Int> = _reloadNonce.asStateFlow()
    private var keepContentOnReload = false

    fun reload(keepContent: Boolean = false) {
        keepContentOnReload = keepContent && _state.value is UiState.Success
        if (cacheKey != null && !keepContentOnReload) ScreenCache.invalidate(cacheKey)
        _reloadNonce.value += 1
    }

    internal suspend fun execute(load: suspend () -> T) {
        val cached = if (!keepContentOnReload && _reloadNonce.value == 0) cacheKey?.let { ScreenCache.get(it) } else null
        if (cached != null) {
            try {
                @Suppress("UNCHECKED_CAST")
                _state.value = UiState.Success(cached as T)
                return
            } catch (_: Throwable) {
                if (cacheKey != null) ScreenCache.invalidate(cacheKey)
            }
        }
        val hasContent = _state.value is UiState.Success
        if (keepContentOnReload || hasContent) {
            _refreshing.value = true
        } else {
            _state.value = UiState.Loading
        }
        keepContentOnReload = false
        try {
            val result = load()
            if (cacheKey != null) ScreenCache.put(cacheKey, result)
            _state.value = UiState.Success(result)
        } catch (c: kotlinx.coroutines.CancellationException) {
            throw c
        } catch (t: Throwable) {
            if (!hasContent) _state.value = UiState.Error(friendlyError(t))
        } finally {
            _refreshing.value = false
        }
    }
}

@Composable
fun <T> rememberLoader(
    key: Any? = null,
    load: suspend () -> T,
): Loader<T> {
    val cacheKey = key?.toString()
    val loader = remember(cacheKey) { Loader<T>(cacheKey = cacheKey) }
    val nonce by loader.reloadNonce.collectAsState()
    LaunchedEffect(loader, nonce) {
        loader.execute(load)
    }
    return loader
}

fun opens(@Suppress("UNUSED_PARAMETER") item: Any?): Boolean = false

fun type(@Suppress("UNUSED_PARAMETER") item: Any?): String = ""

object ScreenCache {
    const val SAVING_FRESH_MS = 30_000L
    private val entries = java.util.concurrent.ConcurrentHashMap<String, Any>()

    fun get(key: String): Any? = entries[key]
    fun put(key: String, value: Any?) {
        if (value == null) entries.remove(key) else entries[key] = value
    }
    fun invalidate(key: String? = null) {
        if (key == null) entries.clear() else entries.remove(key)
    }
    fun invalidatePrefix(prefix: String) {
        entries.keys.removeIf { it.startsWith(prefix) }
    }
    fun clear() = entries.clear()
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
