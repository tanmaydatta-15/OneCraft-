/*
 * OneCraft — OpenTune TabPillBar & Registry
 * Copyright (C) 2025-2026 Tanmay Datta
 * Adapted from OpenTune (justshivv/Opentune, GPL-3.0).
 */
package com.tanmaydatta.onecraft.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.tanmaydatta.onecraft.ui.theme.AppIcons
import com.tanmaydatta.onecraft.ui.theme.Icon

const val TAB_PILL_TAG = "tab_pill_bar"

@Stable
class TabPillRegistry {
    private val actions = mutableStateMapOf<String, (@Composable RowScope.() -> Unit)>()
    var activePageKey by mutableStateOf<String?>(null)

    fun register(pageKey: String, content: @Composable RowScope.() -> Unit) {
        actions[pageKey] = content
    }

    fun unregister(pageKey: String) {
        actions.remove(pageKey)
    }

    fun actionFor(pageKey: String?): (@Composable RowScope.() -> Unit)? =
        if (pageKey == null) null else actions[pageKey]
}

val LocalTabPill = compositionLocalOf<TabPillRegistry?> { null }

@Composable
fun TabPillBar(
    registry: TabPillRegistry,
    page: String?,
    visible: Boolean,
    onOpenSettings: () -> Unit,
    reduceMotion: Boolean = false,
    modifier: Modifier = Modifier,
) {
    if (!visible) return
    Box(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(top = 8.dp, end = 16.dp),
        contentAlignment = Alignment.TopEnd,
    ) {
        GlassPill(
            modifier = Modifier
                .animateContentSize(animationSpec = tween(if (reduceMotion) 0 else 220))
                .testTag(TAB_PILL_TAG),
        ) {
            AnimatedContent(
                targetState = page,
                transitionSpec = {
                    if (reduceMotion) {
                        fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                    } else {
                        fadeIn(tween(180)) togetherWith fadeOut(tween(120))
                    }
                },
                label = "tab_pill_actions",
            ) { key ->
                val pageActions = registry.actionFor(key)
                if (pageActions != null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        pageActions()
                    }
                }
            }
            IconButton(
                onClick = onOpenSettings,
                modifier = Modifier.testTag("tab_pill_settings_btn"),
            ) {
                Icon(
                    imageVector = AppIcons.Settings,
                    contentDescription = "Settings",
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(21.dp),
                )
            }
        }
    }
}
