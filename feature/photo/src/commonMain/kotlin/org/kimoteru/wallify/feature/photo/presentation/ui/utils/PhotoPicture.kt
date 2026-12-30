package org.kimoteru.wallify.feature.photo.presentation.ui.utils

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import kotlin.math.roundToInt
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.ui.blur.blurContent
import org.kimoteru.wallify.core.designsystem.ui.blur.screenCover
import org.kimoteru.wallify.core.designsystem.ui.image.EnlargedAsyncImage
import org.kimoteru.wallify.core.designsystem.ui.image.ProgressiveAsyncImage
import org.kimoteru.wallify.core.designsystem.ui.zoom.ZoomState
import org.kimoteru.wallify.core.designsystem.ui.zoom.zoomContent
import org.kimoteru.wallify.core.designsystem.ui.zoom.zoomViewport
import org.kimoteru.wallify.core.presentation.photo.photoFlight
import org.kimoteru.wallify.feature.photo.presentation.ui.PhotoContract.PhotoImageUi

/** From this scale on the photo of the screen is seen to be blurred, and the full one is loaded. */
private const val FULL_PHOTO_SCALE = 1.5f

/** How much larger than its place the full photo is decoded. */
private const val FULL_PHOTO_ENLARGEMENT = 2.5f

/**
 * The photo not cut, in the middle of what [photoPadding] leaves beside the panel. The same photo, blurred, fills the
 * rest of the window, so there are no empty bars around it.
 */
@Composable
internal fun WholePhoto(
    modifier: Modifier = Modifier,
    image: PhotoImageUi,
    zoomState: ZoomState,
    photoPadding: PaddingValues
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .clipToBounds()
    ) {
        SoftPhoto(modifier = Modifier.fillMaxSize(), image = image)

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(photoPadding)
                .zoomViewport(zoomState),
            contentAlignment = Alignment.Center
        ) {
            PhotoImage(
                modifier = Modifier
                    .photoFlight()
                    .aspectRatio(image.aspectRatio)
                    .zoomContent(zoomState),
                image = image,
                zoomState = zoomState,
                contentScale = ContentScale.Fit
            )
        }
    }
}

/** The blurred photo that fills the place around the sharp one. */
@Composable
internal fun SoftPhoto(
    modifier: Modifier = Modifier,
    image: PhotoImageUi
) {
    val appAlpha = AppTheme.alpha

    ProgressiveAsyncImage(
        modifier = modifier
            .screenCover()
            .alpha(appAlpha.largeSpecial)
            .blurContent(),
        color = image.colorArgb?.let(::Color),
        lowUrl = null,
        highUrl = image.lowUrl,
        photoKey = image.photoId
    )
}

/**
 * The photo in the quality chosen for this screen: its color, then the small version, then the chosen one. While it
 * loads, the image from the list the photo was opened from (already in memory) stands in. The addresses come ready
 * from the logic ([PhotoImageUi]). The full photo is loaded over it only when the user enlarges it.
 */
@Composable
internal fun PhotoImage(
    modifier: Modifier = Modifier,
    image: PhotoImageUi,
    zoomState: ZoomState,
    contentScale: ContentScale
) {
    val isFullNeeded by remember(zoomState) { derivedStateOf { zoomState.scale >= FULL_PHOTO_SCALE } }

    Box(modifier = modifier) {
        ProgressiveAsyncImage(
            modifier = Modifier.fillMaxSize(),
            color = image.colorArgb?.let(::Color),
            lowUrl = image.lowUrl,
            highUrl = image.highUrl,
            placeholderKey = image.placeholderKey,
            photoKey = image.photoId,
            contentScale = contentScale
        )

        if (isFullNeeded) {
            EnlargedAsyncImage(
                modifier = Modifier.fillMaxSize(),
                url = image.fullUrl,
                enlargement = FULL_PHOTO_ENLARGEMENT,
                contentScale = contentScale
            )
        }
    }
}

/**
 * Covers the place with the whole photo: what does not fit goes past its edges and is cut by the parent, not by the
 * image. The flight shows these edges, they are on the card too.
 */
internal fun Modifier.covering(aspectRatio: Float): Modifier = layout { measurable, constraints ->
    val width = maxOf(constraints.maxWidth, (constraints.maxHeight * aspectRatio).roundToInt())
    val height = maxOf(constraints.maxHeight, (constraints.maxWidth / aspectRatio).roundToInt())
    val placeable = measurable.measure(Constraints.fixed(width, height))

    layout(constraints.maxWidth, constraints.maxHeight) {
        placeable.place((constraints.maxWidth - width) / 2, (constraints.maxHeight - height) / 2)
    }
}