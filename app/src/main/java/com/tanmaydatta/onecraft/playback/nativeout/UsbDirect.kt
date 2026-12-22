package com.tanmaydatta.onecraft.playback.nativeout

import android.content.Context
import androidx.compose.runtime.Immutable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object UsbDirect {
    sealed interface Status {
        data object NoDac : Status

        @Immutable
        data class NeedsPermission(val deviceName: String = "", val device: String = deviceName) : Status

        @Immutable
        data class Ready(val deviceName: String = "", val device: String = deviceName) : Status

        @Immutable
        data class Failed(val message: String = "", val device: String = "", val why: String = message) : Status
    }

    private val _status = MutableStateFlow<Status>(Status.NoDac)
    val status: StateFlow<Status> = _status.asStateFlow()

    fun requestPermission() = Unit
    fun requestPermission(@Suppress("UNUSED_PARAMETER") context: Context) = Unit
}
