package com.tanmaydatta.onecraft.data.innertube

import com.tanmaydatta.onecraft.data.settings.PlaybackSettings

object VideoQuality {
    const val AUTO = 0
    val CHOICES: List<Int> = listOf(AUTO, 360, 480, 720, 1080)
    val rungs: List<Int> = listOf(AUTO, 360, 480, 720, 1080, 1440, 2160)
    fun label(rung: Int): String = if (rung <= 0) "Auto" else "${rung}p"
    fun rungOf(width: Int, height: Int): Int {
        val h = minOf(width, height).takeIf { it > 0 } ?: return 0
        return rungs.drop(1).minByOrNull { kotlin.math.abs(it - h) } ?: 0
    }
    fun chosen(
        @Suppress("UNUSED_PARAMETER") playback: PlaybackSettings,
        @Suppress("UNUSED_PARAMETER") metered: Boolean,
    ): Int = AUTO
    fun withChoice(
        pb: PlaybackSettings,
        metered: Boolean,
        rung: Int,
    ): PlaybackSettings =
        if (metered) pb.copy(mobileVideoQuality = rung) else pb.copy(wifiVideoQuality = rung)
}
