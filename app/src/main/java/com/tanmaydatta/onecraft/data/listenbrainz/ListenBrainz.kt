package com.tanmaydatta.onecraft.data.listenbrainz

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object ListenBrainz {
    private val _token = MutableStateFlow("")
    val token: StateFlow<String> = _token.asStateFlow()

    private val _username = MutableStateFlow<String?>(null)
    val username: StateFlow<String?> = _username.asStateFlow()

    private val _enabled = MutableStateFlow(false)
    val enabled: StateFlow<Boolean> = _enabled.asStateFlow()

    data class Account(val user: String = "")

    private val _account = MutableStateFlow<Account?>(null)
    val account: StateFlow<Account?> = _account.asStateFlow()

    private val _queued = MutableStateFlow(0)
    val queued: StateFlow<Int> = _queued.asStateFlow()

    fun setToken(value: String) { _token.value = value }
    fun setEnabled(value: Boolean) { _enabled.value = value }
    suspend fun signIn(@Suppress("UNUSED_PARAMETER") token: String): Result<String> =
        Result.failure(UnsupportedOperationException("Not configured"))
    fun signOut() {
        _token.value = ""
        _username.value = null
        _account.value = null
        _enabled.value = false
    }
}
