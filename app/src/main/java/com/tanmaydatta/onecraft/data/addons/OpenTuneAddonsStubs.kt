package com.tanmaydatta.onecraft.data.addons

import androidx.compose.runtime.Immutable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

@Immutable
data class AddonManifest(val name: String = "", val id: String = "")

@Immutable
data class InstalledAddon(
    val base: String = "",
    val manifest: AddonManifest = AddonManifest(),
)

object AddonStore {
    private val _addons = MutableStateFlow<List<InstalledAddon>>(emptyList())
    val addons: StateFlow<List<InstalledAddon>> = _addons.asStateFlow()
}

object FirstPartyAddonAuth {
    fun isAerTune(@Suppress("UNUSED_PARAMETER") base: String): Boolean = false
}
