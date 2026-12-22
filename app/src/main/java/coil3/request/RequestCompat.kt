package coil3.request

import android.content.Context
import android.graphics.Bitmap
import coil.request.ImageRequest as V2Request

sealed interface ImageResult

data class SuccessResult(val image: coil3.Image) : ImageResult
data class ErrorResult(val throwable: Throwable?) : ImageResult

class ImageRequest internal constructor(
    val data: Any?,
    private val builder: V2Request.Builder,
) {
    internal fun toV2(): V2Request = builder.build()

    class Builder(context: Context) {
        private val inner = V2Request.Builder(context)
        private var rawData: Any? = null

        fun data(data: Any?): Builder = apply {
            rawData = data
            inner.data(data)
        }

        fun size(size: Int): Builder = apply { inner.size(size) }
        fun size(width: Int, height: Int): Builder = apply { inner.size(width, height) }
        fun crossfade(enable: Boolean): Builder = apply { inner.crossfade(enable) }
        fun crossfade(durationMillis: Int): Builder = apply { inner.crossfade(durationMillis) }
        fun allowHardware(enable: Boolean): Builder = apply { inner.allowHardware(enable) }
        fun bitmapConfig(config: Bitmap.Config): Builder = apply { inner.bitmapConfig(config) }
        fun build(): ImageRequest = ImageRequest(rawData, inner)
    }
}

fun ImageRequest.Builder.allowHardware(enable: Boolean): ImageRequest.Builder = this.allowHardware(enable)
