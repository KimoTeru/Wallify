package org.kimoteru.wallify.core.designsystem.ui.image

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import coil3.request.crossfade
import kotlin.math.roundToInt
import org.kimoteru.wallify.core.designsystem.theme.AppTheme

/**
 * Image for a view that is shown enlarged: it is decoded [enlargement] times larger than the view, or it would be
 * blurred there. It draws nothing until it is loaded, so the usual image under it stays seen.
 */
@Composable
fun EnlargedAsyncImage(
    modifier: Modifier = Modifier,
    url: String,
    enlargement: Float,
    contentScale: ContentScale = ContentScale.Crop
) {
    val appDuration = AppTheme.durationAnim

    val platformContext = LocalPlatformContext.current

    BoxWithConstraints(modifier = modifier) {
        val width = (constraints.maxWidth * enlargement).roundToInt()
        val height = (constraints.maxHeight * enlargement).roundToInt()

        AsyncImage(
            modifier = Modifier.fillMaxSize(),
            model = remember(url, width, height, appDuration.medium) {
                ImageRequest.Builder(platformContext)
                    .data(url)
                    .size(width, height)
                    .crossfade(appDuration.medium)
                    .build()
            },
            contentDescription = null,
            contentScale = contentScale
        )
    }
}