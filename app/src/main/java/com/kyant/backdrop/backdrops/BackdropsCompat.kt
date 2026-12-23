package com.kyant.backdrop.backdrops

import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import com.kyant.backdrop.Backdrop

@Stable
class LayerBackdrop : Backdrop() {
    internal var layer: GraphicsLayer? = null
    internal var rootPosition: Offset = Offset.Zero
    internal var hasRecorded: Boolean = false
    internal var isRecording: Boolean = false
}

@Composable
fun rememberLayerBackdrop(): LayerBackdrop = remember { LayerBackdrop() }

@Composable
fun rememberCombinedBackdrop(first: Backdrop?, second: Backdrop?): Backdrop =
    remember(first, second) {
        (second as? LayerBackdrop) ?: (first as? LayerBackdrop) ?: Backdrop()
    }

fun emptyBackdrop(): Backdrop = Backdrop()

fun Modifier.layerBackdrop(backdrop: LayerBackdrop): Modifier = composed {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return@composed this
    val layer = rememberGraphicsLayer()
    backdrop.layer = layer
    this
        .onGloballyPositioned { coords ->
            if (coords.isAttached) backdrop.rootPosition = coords.positionInRoot()
        }
        .drawWithContent {
            if (size.width < 1f || size.height < 1f || backdrop.isRecording) {
                this@drawWithContent.drawContent()
                return@drawWithContent
            }
            backdrop.isRecording = true
            val recorded = try {
                runCatching {
                    layer.record {
                        this@drawWithContent.drawContent()
                    }
                }.isSuccess
            } finally {
                backdrop.isRecording = false
            }
            if (recorded) {
                backdrop.hasRecorded = true
                runCatching { drawLayer(layer) }.onFailure { drawContent() }
            } else {
                drawContent()
            }
        }
}
