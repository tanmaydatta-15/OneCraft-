package com.tanmaydatta.onecraft.data

object ChannelLink {
    fun isChannel(text: String): Boolean = text.startsWith("@") && text.length > 1
    fun channelUrl(@Suppress("UNUSED_PARAMETER") text: String): String? = null
}
