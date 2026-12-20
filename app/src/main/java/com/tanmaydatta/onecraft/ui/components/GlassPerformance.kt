/*
 * OneCraft — OpenTune Glass Performance Governor
 * Copyright (C) 2025-2026 Tanmay Datta
 * Adapted from OpenTune (justshivv/Opentune, GPL-3.0).
 */
package com.tanmaydatta.onecraft.ui.components

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

object GlassPerformance {
    /** Automatically falls back to lighter glass rendering when many glass layers are visible or frame pressure is high. */
    var lite by mutableStateOf(false)
    var glassShowing by mutableIntStateOf(0)

    val isHeavy: Boolean get() = glassShowing > 6
}
