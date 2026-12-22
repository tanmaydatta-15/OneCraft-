package coil3.compose

import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.DefaultAlpha
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage as V2AsyncImage
import coil.compose.AsyncImagePainter as V2AsyncImagePainter
import coil3.request.ImageRequest

object AsyncImagePainter {
    sealed class State {
        data object Empty : State()
        data class Loading(val painter: Painter?) : State()
        data class Success(val painter: Painter) : State()
        data class Error(val painter: Painter?) : State()
    }
}

private fun V2AsyncImagePainter.State.toCompat(): AsyncImagePainter.State = when (this) {
    is V2AsyncImagePainter.State.Empty -> AsyncImagePainter.State.Empty
    is V2AsyncImagePainter.State.Loading -> AsyncImagePainter.State.Loading(painter)
    is V2AsyncImagePainter.State.Success -> AsyncImagePainter.State.Success(painter)
    is V2AsyncImagePainter.State.Error -> AsyncImagePainter.State.Error(painter)
}

@Composable
fun AsyncImage(
    model: Any?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    placeholder: Painter? = null,
    error: Painter? = null,
    fallback: Painter? = error,
    onLoading: ((AsyncImagePainter.State.Loading) -> Unit)? = null,
    onSuccess: ((AsyncImagePainter.State.Success) -> Unit)? = null,
    onError: ((AsyncImagePainter.State.Error) -> Unit)? = null,
    alignment: Alignment = Alignment.Center,
    contentScale: ContentScale = ContentScale.Fit,
    alpha: Float = DefaultAlpha,
    colorFilter: ColorFilter? = null,
    filterQuality: FilterQuality = DrawScope.DefaultFilterQuality,
) {
    val resolvedModel = if (model is ImageRequest) model.toV2() else model
    V2AsyncImage(
        model = resolvedModel,
        contentDescription = contentDescription,
        modifier = modifier,
        placeholder = placeholder,
        error = error,
        fallback = fallback,
        onLoading = onLoading?.let { cb -> { s -> cb(AsyncImagePainter.State.Loading(s.painter)) } },
        onSuccess = onSuccess?.let { cb -> { s -> cb(AsyncImagePainter.State.Success(s.painter)) } },
        onError = onError?.let { cb -> { s -> cb(AsyncImagePainter.State.Error(s.painter)) } },
        alignment = alignment,
        contentScale = contentScale,
        alpha = alpha,
        colorFilter = colorFilter,
        filterQuality = filterQuality,
    )
}

@Composable
fun AsyncImage(
    model: Any?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    onState: ((AsyncImagePainter.State) -> Unit)?,
    alignment: Alignment = Alignment.Center,
    contentScale: ContentScale = ContentScale.Fit,
    alpha: Float = DefaultAlpha,
    colorFilter: ColorFilter? = null,
    filterQuality: FilterQuality = DrawScope.DefaultFilterQuality,
) {
    val resolvedModel = if (model is ImageRequest) model.toV2() else model
    V2AsyncImage(
        model = resolvedModel,
        contentDescription = contentDescription,
        modifier = modifier,
        onState = onState?.let { cb -> { s -> cb(s.toCompat()) } },
        alignment = alignment,
        contentScale = contentScale,
        alpha = alpha,
        colorFilter = colorFilter,
        filterQuality = filterQuality,
    )
}

@Composable
fun rememberAsyncImagePainter(
    model: Any?,
    contentScale: ContentScale = ContentScale.Fit,
    filterQuality: FilterQuality = DrawScope.DefaultFilterQuality,
): Painter {
    val resolvedModel = if (model is ImageRequest) model.toV2() else model
    return coil.compose.rememberAsyncImagePainter(
        model = resolvedModel,
        contentScale = contentScale,
        filterQuality = filterQuality,
    )
}
