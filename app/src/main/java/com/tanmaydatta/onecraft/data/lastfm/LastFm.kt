package com.tanmaydatta.onecraft.data.lastfm

import androidx.compose.runtime.Immutable

object LastFm {
    @Immutable
    data class Wiki(
        val text: String = "",
        val summary: String? = null,
        val url: String = "",
        val tags: List<String> = emptyList(),
    )

    @Immutable
    data class TrackInfo(val summary: String? = null, val url: String? = null, val tags: List<String> = emptyList())

    @Immutable
    data class Account(val user: String = "")

    private val _account = kotlinx.coroutines.flow.MutableStateFlow<Account?>(null)
    val account: kotlinx.coroutines.flow.StateFlow<Account?> = _account

    private val _queued = kotlinx.coroutines.flow.MutableStateFlow(0)
    val queued: kotlinx.coroutines.flow.StateFlow<Int> = _queued

    val canSignIn: Boolean = false

    suspend fun signIn(
        @Suppress("UNUSED_PARAMETER") user: String = "",
        @Suppress("UNUSED_PARAMETER") pass: String = "",
    ): Result<Unit> = Result.failure(UnsupportedOperationException("Not configured"))

    fun signOut() {
        _account.value = null
        _queued.value = 0
    }

    suspend fun trackWiki(@Suppress("UNUSED_PARAMETER") artist: String, @Suppress("UNUSED_PARAMETER") title: String): Wiki? = null
    suspend fun trackInfo(@Suppress("UNUSED_PARAMETER") artist: String, @Suppress("UNUSED_PARAMETER") title: String): TrackInfo? = null
}
