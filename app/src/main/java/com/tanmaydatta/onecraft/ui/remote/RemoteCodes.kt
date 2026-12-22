package com.tanmaydatta.onecraft.ui.remote

import kotlinx.coroutines.flow.MutableStateFlow

object RemoteCodes {
    val pending: MutableStateFlow<String?> = MutableStateFlow(null)
}
