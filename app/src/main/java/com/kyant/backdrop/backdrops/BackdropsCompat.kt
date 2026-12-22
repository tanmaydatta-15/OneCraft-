package com.kyant.backdrop.backdrops

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import com.kyant.backdrop.Backdrop

@Stable
class LayerBackdrop : Backdrop()

@Composable
fun rememberLayerBackdrop(): LayerBackdrop = remember { LayerBackdrop() }

@Composable
fun rememberCombinedBackdrop(first: Backdrop?, second: Backdrop?): Backdrop =
    remember(first, second) { Backdrop() }

fun emptyBackdrop(): Backdrop = Backdrop()

fun Modifier.layerBackdrop(@Suppress("UNUSED_PARAMETER") backdrop: LayerBackdrop): Modifier = this
