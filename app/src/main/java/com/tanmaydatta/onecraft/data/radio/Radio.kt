package com.tanmaydatta.onecraft.data.radio

import androidx.compose.runtime.Immutable

@Immutable
data class ApproxLocation(
    val country: String = "",
    val countryCode: String = "",
    val region: String = "",
    val city: String = "",
) {
    companion object {
        fun granted(@Suppress("UNUSED_PARAMETER") context: android.content.Context): Boolean = false
    }
}

object Radio {
    fun isRadio(@Suppress("UNUSED_PARAMETER") videoId: String): Boolean = false
}
