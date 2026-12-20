/*
 * OneCraft — OpenTune Settings Bridge
 * Copyright (C) 2025-2026 Tanmay Datta
 * Adapted from OpenTune (justshivv/Opentune, GPL-3.0).
 */
package com.tanmaydatta.onecraft.ui.bridge

import androidx.compose.runtime.Immutable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class GlassStyle {
    LIQUID,
    WEB,
}

enum class PageLayout {
    CLASSIC,
    POSTER,
}

enum class PageButtons {
    GLASS,
    ACCENT,
}

enum class PageTransition {
    SLIDE,
    FADE,
    NONE,
}

enum class DockMotion {
    MINIMIZE,
    CAPSULE,
    SINK,
}

enum class DockLens {
    STRETCH,
    JELLY,
    GLIDE,
}

enum class ChoiceMenuStyle {
    SCREEN,
    POPUP,
}

@Immutable
data class InterfaceSettings(
    val glassStyle: GlassStyle = GlassStyle.LIQUID,
    val pageLayout: PageLayout = PageLayout.CLASSIC,
    val pageButtons: PageButtons = PageButtons.GLASS,
    val pageTransition: PageTransition = PageTransition.SLIDE,
    val dockMotion: DockMotion = DockMotion.MINIMIZE,
    val dockLens: DockLens = DockLens.STRETCH,
    val choiceMenus: ChoiceMenuStyle = ChoiceMenuStyle.POPUP,
    val reduceBlur: Boolean = false,
    val reduceAnimation: Boolean = false,
    val frostedTopEdge: Boolean = true,
    val materialLook: Boolean = false,
    val wideLayout: Boolean = true,
    val sidePlayer: Boolean = true,
)

object AppSettings {
    private val _ui = MutableStateFlow(InterfaceSettings())
    val ui: StateFlow<InterfaceSettings> = _ui.asStateFlow()

    fun updateUi(transform: (InterfaceSettings) -> InterfaceSettings) {
        _ui.update(transform)
    }

    fun applyReduceBlur(enabled: Boolean) {
        _ui.update { it.copy(reduceBlur = enabled) }
    }

    fun applyReduceAnimation(enabled: Boolean) {
        _ui.update { it.copy(reduceAnimation = enabled) }
    }

    fun applyLiquidGlass(enabled: Boolean) {
        _ui.update {
            it.copy(
                glassStyle = if (enabled) GlassStyle.LIQUID else GlassStyle.WEB,
                materialLook = !enabled
            )
        }
    }
}
