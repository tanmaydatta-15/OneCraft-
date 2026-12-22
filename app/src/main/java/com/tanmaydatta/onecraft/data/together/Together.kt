package com.tanmaydatta.onecraft.data.together

import androidx.compose.runtime.Immutable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object Together {
    sealed interface Phase {
        data object Off : Phase
        data object Connecting : Phase
        data object Active : Phase
        data object Live : Phase
    }

    @Immutable
    data class Member(val id: String = "", val name: String = "", val avatarUrl: String? = null)

    @Immutable
    data class Room(
        val active: Boolean = false,
        val hosting: Boolean = false,
        val hostName: String = "",
        val members: List<Member> = emptyList(),
        val holding: Boolean = false,
        val playing: Boolean = false,
        val phase: Phase = Phase.Off,
    )

    private val _room = MutableStateFlow<Room?>(null)
    val room: StateFlow<Room?> = _room.asStateFlow()

    private val _phase = MutableStateFlow<Phase>(Phase.Off)
    val phase: StateFlow<Phase> = _phase.asStateFlow()
}
