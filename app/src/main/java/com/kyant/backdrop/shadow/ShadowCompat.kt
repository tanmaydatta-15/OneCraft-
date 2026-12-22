package com.kyant.backdrop.shadow

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

data class Shadow(
    val radius: Dp = 8.dp,
    val color: Color = Color.Black.copy(alpha = 0.24f),
) {
    companion object {
        val Default = Shadow()
    }
}

data class InnerShadow(
    val radius: Dp = 6.dp,
    val color: Color = Color.White.copy(alpha = 0.14f),
) {
    companion object {
        val Default = InnerShadow()
    }
}
