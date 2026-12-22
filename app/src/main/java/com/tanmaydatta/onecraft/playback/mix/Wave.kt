package com.tanmaydatta.onecraft.playback.mix

import androidx.compose.runtime.Immutable

@Immutable
data class Wave(
    val startMs: Long = 0L,
    val endMs: Long = 0L,
    val values: FloatArray = FloatArray(0),
) {
    override fun equals(other: Any?): Boolean =
        this === other || (other is Wave && startMs == other.startMs && endMs == other.endMs && values.contentEquals(other.values))
    override fun hashCode(): Int = (startMs.hashCode() * 31 + endMs.hashCode()) * 31 + values.contentHashCode()
}
