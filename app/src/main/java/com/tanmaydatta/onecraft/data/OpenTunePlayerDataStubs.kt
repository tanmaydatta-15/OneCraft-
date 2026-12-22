package com.tanmaydatta.onecraft.data

import android.content.Context
import androidx.compose.runtime.Immutable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object NerdStats {
    @Immutable
    data class Source(
        val mediaId: String = "",
        val provider: String = "",
        val kbps: Int? = null,
        val bits: Int? = null,
        val sampleRate: Int? = null,
        val url: String? = null,
        val selectionDetail: String? = null,
    )

    @Immutable
    data class Pipeline(
        val decoderName: String? = null,
        val decoderOutput: String? = null,
        val outputSampleRateHz: Int? = null,
        val outputEncoding: String? = null,
        val bufferFrames: Int? = null,
        val bufferMs: Int? = null,
        val selectionDetail: String? = null,
        val floatOutput: Boolean = false,
        val offload: Boolean = false,
    )

    private val _playbackSource = MutableStateFlow<Source?>(null)
    val playbackSource: StateFlow<Source?> = _playbackSource.asStateFlow()

    private val _upgrading = MutableStateFlow<String?>(null)
    val upgrading: StateFlow<String?> = _upgrading.asStateFlow()

    private val _pipeline = MutableStateFlow(Pipeline())
    val pipeline: StateFlow<Pipeline> = _pipeline.asStateFlow()

    private val _externalSource = MutableStateFlow<String?>(null)
    val externalSource: StateFlow<String?> = _externalSource.asStateFlow()

    private val _loudnessGainDb = MutableStateFlow<Float?>(null)
    val loudnessGainDb: StateFlow<Float?> = _loudnessGainDb.asStateFlow()

    private val _loudnessOffOnSpeaker = MutableStateFlow(false)
    val loudnessOffOnSpeaker: StateFlow<Boolean> = _loudnessOffOnSpeaker.asStateFlow()

    private val _startupMs = MutableStateFlow<Long?>(null)
    val startupMs: StateFlow<Long?> = _startupMs.asStateFlow()

    private val _lastPicked = MutableStateFlow<Pair<String, Int>?>(null)
    val lastPicked: StateFlow<Pair<String, Int>?> = _lastPicked.asStateFlow()

    private val _engine = MutableStateFlow<String?>(null)
    val engine: StateFlow<String?> = _engine.asStateFlow()

    fun reportSource(source: Source?) { _playbackSource.value = source }
    fun reportUpgrading(mediaId: String?) { _upgrading.value = mediaId }
    fun reportPipeline(pipeline: Pipeline) { _pipeline.value = pipeline }
}

object DebugLog {
    fun d(@Suppress("UNUSED_PARAMETER") tag: String, @Suppress("UNUSED_PARAMETER") msg: String) = Unit
    fun w(@Suppress("UNUSED_PARAMETER") tag: String, @Suppress("UNUSED_PARAMETER") msg: String, @Suppress("UNUSED_PARAMETER") err: Throwable? = null) = Unit
    fun e(@Suppress("UNUSED_PARAMETER") tag: String, @Suppress("UNUSED_PARAMETER") msg: String, @Suppress("UNUSED_PARAMETER") err: Throwable? = null) = Unit
}

object LogExport {
    fun share(@Suppress("UNUSED_PARAMETER") context: Context) = Unit
    fun recent(): String = ""
    suspend fun build(@Suppress("UNUSED_PARAMETER") context: Context): String = ""
}
