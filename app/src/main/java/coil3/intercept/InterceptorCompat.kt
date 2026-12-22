package coil3.intercept

import coil3.request.ImageRequest
import coil3.request.ImageResult

interface Interceptor {
    interface Chain {
        val request: ImageRequest
        suspend fun proceed(request: ImageRequest = this.request): ImageResult
    }

    suspend fun intercept(chain: Chain): ImageResult
}
