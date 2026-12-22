package com.kyant.backdrop.highlight

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

data class Highlight(
    val width: Dp = 1.dp,
    val blurRadius: Dp = 1.dp,
    val alpha: Float = 0.35f,
    val color: Color = Color.White,
) {
    companion object {
        val Default = Highlight()
    }
}
