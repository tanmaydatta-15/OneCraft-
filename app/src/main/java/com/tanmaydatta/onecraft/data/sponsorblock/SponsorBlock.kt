package com.tanmaydatta.onecraft.data.sponsorblock

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object SponsorBlock {
    data class Category(val label: String)

    val CATEGORIES: Map<String, Category> = linkedMapOf(
        "sponsor" to Category("Sponsor"),
        "intro" to Category("Intro / Intermission"),
        "outro" to Category("Outro / Credits"),
        "selfpromo" to Category("Self-promotion"),
        "interaction" to Category("Interaction reminder"),
        "music_offtopic" to Category("Non-music section"),
    )

    private val _enabled = MutableStateFlow(false)
    val enabled: StateFlow<Boolean> = _enabled.asStateFlow()

    private val _categories = MutableStateFlow<Set<String>>(setOf("sponsor", "intro", "outro"))
    val categories: StateFlow<Set<String>> = _categories.asStateFlow()

    fun setEnabled(on: Boolean) { _enabled.value = on }
    fun setCategories(next: Set<String>) { _categories.value = next }
}
