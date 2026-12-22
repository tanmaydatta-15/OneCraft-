package com.tanmaydatta.onecraft.data.tips

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class Tip {
    DOWNLOAD,
    SWIPE_ROW,
    LONG_PRESS_SHUFFLE,
    COVER_DOUBLE_TAP,
    PLAYER,
    MINI_PLAYER,
    HOLD_TILE,
}

object Tips {
    private val _enabled = MutableStateFlow(false)
    val enabled: StateFlow<Boolean> = _enabled.asStateFlow()

    private val _seen = MutableStateFlow<Set<Tip>>(emptySet())
    val seen: StateFlow<Set<Tip>> = _seen.asStateFlow()

    private val _active = MutableStateFlow<Tip?>(null)
    val active: StateFlow<Tip?> = _active.asStateFlow()

    fun isDone(tip: Tip): Boolean = tip in _seen.value

    fun done(tip: Tip) {
        _seen.value = _seen.value + tip
        if (_active.value == tip) _active.value = null
    }

    fun markDone(tip: Tip) = done(tip)

    fun wanted(tip: Tip): Boolean = _enabled.value && tip !in _seen.value

    fun request(@Suppress("UNUSED_PARAMETER") tip: Tip) = Unit

    fun withdraw(tip: Tip) {
        if (_active.value == tip) _active.value = null
    }

    fun dismiss(tip: Tip) = done(tip)

    fun setEnabled(on: Boolean) {
        _enabled.value = on
        if (!on) _active.value = null
    }

    fun reset() {
        _seen.value = emptySet()
        _active.value = null
    }
}
