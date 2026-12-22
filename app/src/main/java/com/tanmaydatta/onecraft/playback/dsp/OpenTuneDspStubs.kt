package com.tanmaydatta.onecraft.playback.dsp

import androidx.compose.runtime.Immutable

@Immutable
data class DspParams(
    val preampDb: Float = 0f,
    val bands: List<Float> = List(10) { 0f },
    val equalizer: com.tanmaydatta.onecraft.data.settings.EqualizerSettings = com.tanmaydatta.onecraft.data.settings.EqualizerSettings(),
) {
    fun stages(@Suppress("UNUSED_PARAMETER") sampleRate: Int): List<() -> Biquad> = emptyList()
}

class Biquad {
    fun magnitudeDb(
        @Suppress("UNUSED_PARAMETER") freqHz: Double,
        @Suppress("UNUSED_PARAMETER") sampleRate: Double = 48_000.0,
    ): Double = 0.0

    companion object {
        fun responseDb(
            @Suppress("UNUSED_PARAMETER") freqHz: Double,
            @Suppress("UNUSED_PARAMETER") bandsDb: List<Float>,
        ): Double = 0.0
    }
}
