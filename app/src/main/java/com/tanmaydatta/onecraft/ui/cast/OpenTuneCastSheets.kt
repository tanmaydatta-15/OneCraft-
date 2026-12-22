package com.tanmaydatta.onecraft.ui.cast

import androidx.compose.runtime.Composable

@Composable
fun AudioOutputSheet(
    onDismiss: () -> Unit,
    onCast: (() -> Unit)? = null,
    onPipeline: (() -> Unit)? = null,
    onDevices: (() -> Unit)? = null,
) {
    onDismiss()
}

@Composable
fun CastSheet(onDismiss: () -> Unit) {
    onDismiss()
}
