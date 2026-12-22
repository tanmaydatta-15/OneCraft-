package com.tanmaydatta.onecraft.data.lossless

import com.tanmaydatta.onecraft.data.addons.AddonStream
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object ExternalStreams {
    private val _streams = MutableStateFlow<Map<String, AddonStream>>(emptyMap())
    val streams: StateFlow<Map<String, AddonStream>> = _streams.asStateFlow()

    fun offer(videoId: String, stream: AddonStream) {
        _streams.value = _streams.value + (videoId to stream)
    }

    fun get(videoId: String): AddonStream? = _streams.value[videoId]

    fun clear(videoId: String) {
        _streams.value = _streams.value - videoId
    }
}
