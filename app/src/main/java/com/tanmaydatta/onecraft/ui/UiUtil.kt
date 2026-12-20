/*
 * OneCraft — OpenTune UI Utility Helpers
 * Copyright (C) 2025-2026 Tanmay Datta
 * Adapted from OpenTune (justshivv/Opentune, GPL-3.0).
 */
package com.tanmaydatta.onecraft.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

fun Context.launchUrlSafely(url: String): Boolean = runCatching {
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    startActivity(intent)
    true
}.getOrDefault(false)

fun Color.isDark(): Boolean = luminance() <= 0.5f

fun Color.contrastInk(): Color = if (luminance() > 0.5f) Color(0xFF111114) else Color.White

@Composable
fun Modifier.clickableNoRipple(onClick: () -> Unit): Modifier = this.clickable(
    interactionSource = remember { MutableInteractionSource() },
    indication = null,
    onClick = onClick,
)
