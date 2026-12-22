package com.tanmaydatta.onecraft.data.subsonic

import androidx.compose.runtime.Immutable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object Subsonic {
    @Immutable
    data class Config(
        val url: String = "",
        val username: String = "",
        val user: String = username,
        val connected: Boolean = false,
    )

    private val _config = MutableStateFlow(Config())
    val config: StateFlow<Config> = _config.asStateFlow()

    private val _server = MutableStateFlow<Config?>(null)
    val server: StateFlow<Config?> = _server.asStateFlow()

    suspend fun connect(
        @Suppress("UNUSED_PARAMETER") url: String,
        @Suppress("UNUSED_PARAMETER") user: String,
        @Suppress("UNUSED_PARAMETER") password: String,
    ): Result<Config> = Result.failure(UnsupportedOperationException("Not configured"))

    fun disconnect() {
        _config.value = Config()
        _server.value = null
    }
}
