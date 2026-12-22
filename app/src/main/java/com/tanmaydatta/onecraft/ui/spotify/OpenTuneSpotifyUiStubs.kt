package com.tanmaydatta.onecraft.ui.spotify

import android.app.Activity
import android.content.Context
import androidx.compose.runtime.Composable
import com.tanmaydatta.onecraft.data.spotify.SpotifySync
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class SpotifyConnectActivity : Activity()

object SpotifyConnection {
    private val _connected = MutableStateFlow(false)
    val connected: StateFlow<Boolean> = _connected.asStateFlow()

    private val _problem = MutableStateFlow<String?>(null)
    val problem: StateFlow<String?> = _problem.asStateFlow()

    fun checkPlaylists(
        @Suppress("UNUSED_PARAMETER") context: Context? = null,
        @Suppress("UNUSED_PARAMETER") withMixes: Boolean = false,
    ) = Unit
    fun disconnect(@Suppress("UNUSED_PARAMETER") context: Context? = null) { _connected.value = false }
    fun keepingSpotify(): Boolean = false
    fun keepingSpotify(block: ((Boolean) -> Unit) -> Unit) {
        block {}
    }
    fun refresh(@Suppress("UNUSED_PARAMETER") context: Context? = null) = Unit
}

@Composable
fun SpotifySyncPill(@Suppress("UNUSED_PARAMETER") status: SpotifySync.Status) = Unit
