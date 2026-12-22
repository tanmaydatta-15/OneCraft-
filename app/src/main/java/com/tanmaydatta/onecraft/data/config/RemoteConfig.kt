package com.tanmaydatta.onecraft.data.config

import androidx.compose.runtime.Immutable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

@Immutable
data class RemoteConfigState(
    val communityPrompts: Boolean = false,
    val discord: String = "",
    val donate: String = "",
    val github: String = "https://github.com/tanmaydatta-15/OneCraft-",
)

object RemoteConfig {
    private val _state = MutableStateFlow(RemoteConfigState())
    val state: StateFlow<RemoteConfigState> = _state.asStateFlow()
    val current: RemoteConfigState get() = _state.value
}
