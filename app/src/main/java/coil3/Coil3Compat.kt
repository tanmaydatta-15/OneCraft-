/*
 * OneCraft — Thin Coil 3 -> Coil 2 Adapter
 * Delegates directly to io.coil-kt:coil-compose:2.7.0 already bundled in OneCraft.
 */
package coil3

import android.content.Context
import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import androidx.core.graphics.drawable.toBitmap as ktxToBitmap
import coil.imageLoader as coil2ImageLoader

class Image internal constructor(internal val drawable: Drawable)

fun Image.toBitmap(): Bitmap = when (val d = drawable) {
    is BitmapDrawable -> d.bitmap
    else -> d.ktxToBitmap()
}

class ImageLoader internal constructor(private val delegate: coil.ImageLoader) {
    val memoryCache: coil.memory.MemoryCache? get() = delegate.memoryCache
    val diskCache: coil.disk.DiskCache? get() = delegate.diskCache

    suspend fun execute(request: coil3.request.ImageRequest): coil3.request.ImageResult {
        val v2Req = request.toV2()
        return when (val r = delegate.execute(v2Req)) {
            is coil.request.SuccessResult -> coil3.request.SuccessResult(Image(r.drawable))
            else -> coil3.request.ErrorResult(null)
        }
    }

    fun enqueue(request: coil3.request.ImageRequest) {
        delegate.enqueue(request.toV2())
    }
}

val Context.imageLoader: ImageLoader
    get() = ImageLoader(this.coil2ImageLoader)

object SingletonImageLoader {
    fun get(context: Context): ImageLoader = context.imageLoader
}
