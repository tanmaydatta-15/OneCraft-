package com.tanmaydatta.onecraft.playback

import android.content.Context
import androidx.compose.runtime.Immutable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object OutputEqualizer {
    @Immutable
    data class Output(val name: String = "Device", val isHeadphones: Boolean = false)

    private val _output = MutableStateFlow(Output())
    val output: StateFlow<Output> = _output.asStateFlow()
}

object PhoneEqualizer {
    fun available(@Suppress("UNUSED_PARAMETER") context: Context): Boolean = false
    fun open(@Suppress("UNUSED_PARAMETER") context: Context) = Unit
}
