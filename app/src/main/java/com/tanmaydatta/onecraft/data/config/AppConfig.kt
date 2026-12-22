package com.tanmaydatta.onecraft.data.config

import androidx.compose.runtime.Immutable

@Immutable
data class AppConfig(
    val github: String = "https://github.com/tanmaydatta-15/OneCraft-",
    val website: String? = null,
    val socials: Map<String, String> = emptyMap(),
    val donate: String? = null,
    val privacy: String? = null,
)
