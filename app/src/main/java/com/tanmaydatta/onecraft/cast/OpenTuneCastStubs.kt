package com.tanmaydatta.onecraft.cast

import androidx.compose.runtime.Immutable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

@Immutable
data class ReceiverStatus(
    val volume: Float = 1f,
)

@Immutable
data class CastTarget(
    val name: String = "",
)

@Immutable
data class Receiver(
    val name: String = "",
    val volume: Float = 1f,
) {
    val status: StateFlow<ReceiverStatus> = MutableStateFlow(ReceiverStatus(volume)).asStateFlow()
    suspend fun setVolume(@Suppress("UNUSED_PARAMETER") level: Float) = Unit
}

@Immutable
data class Session(
    val receiver: Receiver? = null,
    val controlling: Boolean = false,
    val target: CastTarget = CastTarget(),
)

object Cast {
    private val _session = MutableStateFlow<Session?>(null)
    val session: StateFlow<Session?> = _session.asStateFlow()

    private val _receiver = MutableStateFlow<Receiver?>(null)
    val receiver: StateFlow<Receiver?> = _receiver.asStateFlow()

    private val _controlling = MutableStateFlow(false)
    val controlling: StateFlow<Boolean> = _controlling.asStateFlow()

    fun setVolume(@Suppress("UNUSED_PARAMETER") volume: Float) = Unit
}
