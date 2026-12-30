package org.kimoteru.wallify.core.designsystem.ui.image

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.paint
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import coil3.Image
import coil3.SingletonImageLoader
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.compose.asPainter
import coil3.decode.DataSource
import coil3.memory.MemoryCache
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.ui.modifier.applyIfNotNull

/** Not seen yet, but drawn: a large image reaches the graphics card now, and not in the first frames of its fade. */
private const val UNSEEN_ALPHA = 0.01f

/**
 * Image that appears in steps: the dominant [color] of the photo (parsed by the logic of the screen), then the small
 * version [lowUrl], then [highUrl] slowly fades in over it.
 *
 * - What is under [highUrl] stays whole until the fade is over: two half-transparent images would show the color.
 * - An image of the same photo that is already loaded takes the place of the small one, which is then not requested:
 *   the one shown here before [highUrl] changed, or one in the memory cache of the image loader. [placeholderKey] is
 *   the key of such an image, usually the address from the list the photo was opened from (the loader keys its memory
 *   cache by the address).
 * - [photoKey] tells one photo from another. The small address is the same for every quality, but the backend gives the
 *   same photo other addresses in another answer: a screen that takes a photo from a list first passes its id.
 * - [highUrl] from the memory cache shows at once. The small one is not requested either when it is the same address.
 * - The lower image is let go after the fade, so a card never holds two images.
 * - [onSettled] is called when there is a picture, not the color alone, or when [highUrl] has failed.
 *
 * The images are sized by the view, so a large address never decodes at its full size.
 */
@Composable
fun ProgressiveAsyncImage(
    modifier: Modifier = Modifier,
    color: Color?,
    lowUrl: String?,
    highUrl: String?,
    placeholderKey: String? = null,
    photoKey: Any? = lowUrl ?: highUrl,
    contentScale: ContentScale = ContentScale.Crop,
    onSettled: () -> Unit = {}
) {
    val appColor = AppTheme.color
    val appDuration = AppTheme.durationAnim

    val lastShown = remember(photoKey) { LastShown() }
    val layers = rememberImageLayers(lastShown, lowUrl, highUrl, placeholderKey)

    Box(
        modifier = modifier
            .background(color ?: appColor.glass.standard)
            .applyIfNotNull {
                layers.standIn?.let { paint(it, sizeToIntrinsics = false, contentScale = contentScale) }
            }
    ) {
        if (layers.isLowShown) {
            FadingAsyncImage(
                url = lowUrl,
                duration = appDuration.smallExtra,
                contentScale = contentScale,
                onLoaded = { onSettled() }
            )
        }

        if (highUrl != null) {
            FadingAsyncImage(
                url = highUrl,
                duration = if (layers.isCovering) appDuration.medium else appDuration.smallExtra,
                contentScale = contentScale,
                onLoaded = { image ->
                    lastShown.image = image
                    onSettled()
                },
                onFailed = onSettled,
                onShown = layers::letGo
            )
        }
    }
}

/** What lies under the large image until its fade is over. */
@Stable
private class ImageLayers(
    standIn: Painter?,
    isLowShown: Boolean
) {
    /** An image of the same photo that is already loaded. */
    var standIn by mutableStateOf(standIn)
        private set

    /** Whether the small version is requested and shown. */
    var isLowShown by mutableStateOf(isLowShown)
        private set

    /** Whether something is under the large image, so it has to fade in slowly. */
    val isCovering: Boolean
        get() = standIn != null || isLowShown

    /** The large image is whole: what is under it goes. */
    fun letGo() {
        standIn = null
        isLowShown = false
    }
}

/** The layers of a new [highUrl]: the loaded stand-in if there is one, otherwise the small version [lowUrl]. */
@Composable
private fun rememberImageLayers(
    lastShown: LastShown,
    lowUrl: String?,
    highUrl: String?,
    placeholderKey: String?
): ImageLayers {
    val platformContext = LocalPlatformContext.current
    val memoryCache = SingletonImageLoader.get(platformContext).memoryCache

    return remember(lastShown, highUrl) {
        val image = lastShown.image ?: memoryCache.image(placeholderKey) ?: memoryCache.image(highUrl)
        val standIn = image?.asPainter(platformContext)
        val isLowShown = lowUrl != null && lowUrl != highUrl && standIn == null

        ImageLayers(standIn, isLowShown)
    }
}

/**
 * Fades in over what is under it; from the memory cache it shows at once. The fade of Coil makes the lower image
 * transparent too and lives by its own clock, not by the one of the animations.
 */
@Composable
private fun FadingAsyncImage(
    url: String?,
    duration: Int,
    contentScale: ContentScale,
    onLoaded: (Image) -> Unit = {},
    onFailed: () -> Unit = {},
    onShown: () -> Unit = {}
) {
    val currentOnShown by rememberUpdatedState(onShown)
    var source: DataSource? by remember(url) { mutableStateOf(null) }
    val alpha = remember(url) { Animatable(UNSEEN_ALPHA) }

    LaunchedEffect(url, source) {
        source?.let { loadedFrom ->
            if (loadedFrom == DataSource.MEMORY_CACHE) {
                alpha.snapTo(1f)
            } else {
                withFrameNanos { }
                alpha.animateTo(1f, tween(duration, easing = LinearEasing))
            }
            currentOnShown()
        }
    }

    AsyncImage(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                this.alpha = alpha.value
                compositingStrategy = CompositingStrategy.ModulateAlpha
            },
        model = url,
        contentDescription = null,
        contentScale = contentScale,
        onSuccess = { state ->
            onLoaded(state.result.image)
            source = state.result.dataSource
        },
        onError = { onFailed() }
    )
}

/** The image of a photo that is on the screen now. Not a state: it is only looked up when the address changes. */
private class LastShown {
    /** The last loaded large image, `null` until one is loaded. */
    var image: Image? = null
}

/** The image the memory cache of the loader holds under [key]. */
private fun MemoryCache?.image(key: String?): Image? = key?.let { this?.get(MemoryCache.Key(it))?.image }