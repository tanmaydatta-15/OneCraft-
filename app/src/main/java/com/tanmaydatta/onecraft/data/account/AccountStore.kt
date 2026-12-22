package com.tanmaydatta.onecraft.data.account

import androidx.compose.runtime.Immutable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

@Immutable
data class SavedAccount(
    val id: String,
    val name: String,
    val email: String = "",
    val handle: String = "",
    val avatarUrl: String? = null,
    val thumbnailUrl: String? = avatarUrl,
    val active: Boolean = false,
)

object AccountStore {
    private val _signedIn = MutableStateFlow(false)
    val signedIn: StateFlow<Boolean> = _signedIn.asStateFlow()

    private val _accounts = MutableStateFlow<List<SavedAccount>>(emptyList())
    val accounts: StateFlow<List<SavedAccount>> = _accounts.asStateFlow()

    private val _active = MutableStateFlow<SavedAccount?>(null)
    val active: StateFlow<SavedAccount?> = _active.asStateFlow()
    val account: StateFlow<SavedAccount?> = _active.asStateFlow()

    fun switchTo(id: String) {
        _active.value = _accounts.value.firstOrNull { it.id == id }
    }
}
