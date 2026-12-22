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

    private val _listeningAs = MutableStateFlow<String?>(null)
    val listeningAs: StateFlow<String?> = _listeningAs.asStateFlow()

    private val _profiles = MutableStateFlow<List<com.tanmaydatta.onecraft.data.model.AccountChannel>>(emptyList())
    val profiles: StateFlow<List<com.tanmaydatta.onecraft.data.model.AccountChannel>> = _profiles.asStateFlow()

    suspend fun profiles(): List<com.tanmaydatta.onecraft.data.model.AccountChannel> = _profiles.value

    fun switchTo(id: String) {
        _active.value = _accounts.value.firstOrNull { it.id == id }
    }

    fun listenAs(
        profile: com.tanmaydatta.onecraft.data.model.AccountChannel?,
        @Suppress("UNUSED_PARAMETER") own: Boolean = false,
    ) {
        _listeningAs.value = profile?.name
    }

    fun listenAs(
        @Suppress("UNUSED_PARAMETER") context: android.content.Context?,
        profile: com.tanmaydatta.onecraft.data.model.AccountChannel?,
    ) {
        _listeningAs.value = profile?.name
    }

    fun remove(id: String) {
        _accounts.value = _accounts.value.filterNot { it.id == id }
    }

    fun signOut() {
        _signedIn.value = false
        _active.value = null
        _listeningAs.value = null
    }
}
