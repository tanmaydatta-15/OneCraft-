package com.tanmaydatta.onecraft.data.telegram

import androidx.compose.runtime.Immutable
import com.tanmaydatta.onecraft.data.model.Song
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

sealed interface TelegramState {
    data object Unavailable : TelegramState
    data object SignedOut : TelegramState
    data class Ready(val name: String = "") : TelegramState
}

@Immutable
data class TelegramLibrary(
    val songs: List<Song> = emptyList(),
    val tracks: List<Song> = songs,
    val sources: List<String> = emptyList(),
)

object Telegram {
    private val _state = MutableStateFlow<TelegramState>(TelegramState.Unavailable)
    val state: StateFlow<TelegramState> = _state.asStateFlow()

    private val _library = MutableStateFlow(TelegramLibrary())
    val library: StateFlow<TelegramLibrary> = _library.asStateFlow()

    fun syncInBackground() = Unit
}
