package com.tanmaydatta.onecraft.data.remote

enum class ScannedCode {
    SIGN_IN,
    WEB_SIGN_IN,
    REMOTE,
    OTHER_NEPTUNE,
    NOT_NEPTUNE;

    companion object {
        fun of(@Suppress("UNUSED_PARAMETER") text: String): ScannedCode = NOT_NEPTUNE
    }
}
