package com.tanmaydatta.onecraft.data.local

import android.net.Uri

object LocalMusic {
    const val PREFIX = "local:"

    fun isLocal(@Suppress("UNUSED_PARAMETER") id: String): Boolean = id.startsWith(PREFIX)

    fun contentUri(id: String): Uri? = runCatching {
        Uri.parse(id.removePrefix(PREFIX))
    }.getOrNull()
}
