package com.tanmaydatta.onecraft.ui.account

import androidx.compose.runtime.Composable

object PairingLinks {
    fun receive(@Suppress("UNUSED_PARAMETER") raw: String) = Unit
    fun receive(@Suppress("UNUSED_PARAMETER") intent: android.content.Intent?): Boolean = false
}

@Composable
fun QrScannerDialog(
    onDismiss: () -> Unit = {},
    onResult: (String) -> Unit = {},
) = Unit
