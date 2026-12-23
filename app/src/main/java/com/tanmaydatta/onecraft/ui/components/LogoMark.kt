package com.tanmaydatta.onecraft.ui.components

import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.PathParser

/**
 * The OneCraft geometric craft mark as path data in the launcher icon's 108 by 108 space,
 * matching res/drawable/ic_onecraft_logo.xml and res/drawable/ic_launcher_foreground.xml
 * for drawing at any size.
 */
internal const val MARK_VIEWPORT = 108f

internal val MARK_PATH_DATA: String =
    "M54,27 L77.38,40.5 L77.38,67.5 L54,81 L30.62,67.5 L30.62,40.5 Z " +
        "M54,34 L36.68,44 L36.68,64 L54,74 L71.32,64 L71.32,44 Z " +
        "M54,41 C55.2,49.8 58.2,52.8 67,54 C58.2,55.2 55.2,58.2 54,67 " +
        "C52.8,58.2 49.8,55.2 41,54 C49.8,52.8 52.8,49.8 54,41 Z"

/** The mark as a [Path] in [MARK_VIEWPORT] units. */
internal fun markPath(): Path = PathParser().parsePathString(MARK_PATH_DATA).toPath()
