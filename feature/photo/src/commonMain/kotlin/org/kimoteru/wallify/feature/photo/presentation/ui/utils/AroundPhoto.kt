package org.kimoteru.wallify.feature.photo.presentation.ui.utils

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import kotlin.math.round
import org.kimoteru.wallify.core.designsystem.theme.withAlpha
import org.kimoteru.wallify.core.designsystem.ui.image.ProgressiveAsyncImage
import org.kimoteru.wallify.core.designsystem.ui.zoom.ZoomState
import org.kimoteru.wallify.core.model.wallpaper.PhotoBand
import org.kimoteru.wallify.core.model.wallpaper.WALLPAPER_FADE_CURVE
import org.kimoteru.wallify.core.model.wallpaper.WallpaperCrop
import org.kimoteru.wallify.core.model.wallpaper.WallpaperFade
import org.kimoteru.wallify.core.model.wallpaper.WallpaperLayer
import org.kimoteru.wallify.core.model.wallpaper.columns
import org.kimoteru.wallify.core.model.wallpaper.fades
import org.kimoteru.wallify.core.model.wallpaper.rows
import org.kimoteru.wallify.feature.photo.presentation.ui.PhotoContract.PhotoImageUi

/**
 * What a photo that does not cover the screen goes on with: the colors of its edge, matte near the photo and even
 * further out. The photo itself fades into it with [fadeIntoSurround]. The file is written in the same way, by the
 * setter of the platform.
 */
@Composable
internal fun AroundPhoto(
    modifier: Modifier = Modifier,
    image: PhotoImageUi,
    zoomState: ZoomState
) {
    BoxWithConstraints(modifier = modifier) {
        listOf(WallpaperLayer.Fill, WallpaperLayer.Extension).forEach { layer ->
            ProgressiveAsyncImage(
                modifier = Modifier
                    .fillMaxSize()
                    .fadeIntoSurround(layer, zoomState)
                    .blur(maxWidth * layer.blurShare)
                    .drawnOut(layer, zoomState),
                color = image.colorArgb?.let(::Color),
                lowUrl = null,
                highUrl = image.lowUrl,
                photoKey = image.photoId,
                // The bands give the photo its proportions back.
                contentScale = ContentScale.FillBounds
            )
        }
    }
}

/** The whole photo, stretched over this place, is drawn in the bands of [layer]. */
private fun Modifier.drawnOut(layer: WallpaperLayer, state: ZoomState): Modifier = drawWithContent {
    val crop = state.visiblePart().toCrop()

    crop.rows(layer).forEach { row ->
        crop.columns(layer).forEach { column ->
            withTransform({
                // Whole pixels: two half-covered ones would leave a line between the bands.
                clipRect(
                    left = round(column.from * size.width),
                    top = round(row.from * size.height),
                    right = round(column.to * size.width),
                    bottom = round(row.to * size.height)
                )
                translate(left = column.shift * size.width, top = row.shift * size.height)
                scale(scaleX = column.scale, scaleY = row.scale, pivot = Offset.Zero)
            }) {
                this@drawWithContent.drawContent()
            }
        }
    }
}

/** How much the part of the photo in this band is stretched to fill it. */
private val PhotoBand.scale: Float
    get() = (to - from) / (photoTo - photoFrom)

/** Where the stretched photo starts, so that its part falls into this band. */
private val PhotoBand.shift: Float
    get() = from - photoFrom * scale

/** The edges of [layer] of the framed photo fade out. Read while drawing: they follow the fingers. */
internal fun Modifier.fadeIntoSurround(layer: WallpaperLayer, state: ZoomState): Modifier = this
    .graphicsLayer {
        val isFading = state.fades(layer, size).isNotEmpty()
        compositingStrategy = if (isFading) CompositingStrategy.Offscreen else CompositingStrategy.Auto
    }
    .drawWithContent {
        drawContent()
        state.fades(layer, size).forEach { fade -> drawRect(brush = fade.brush(size), blendMode = BlendMode.DstIn) }
    }

/** The edges of [layer] that fade out in [place] with the photo framed as it is now. */
private fun ZoomState.fades(layer: WallpaperLayer, place: Size): List<WallpaperFade> =
    if (place.isEmpty()) emptyList() else visiblePart().toCrop().fades(layer, place.width / place.height)

/** The gradient that takes this edge away. */
private fun WallpaperFade.brush(place: Size): Brush {
    val colors = WALLPAPER_FADE_CURVE.map { alpha -> Color.Black.withAlpha(alpha) }

    return if (isVertical) {
        Brush.verticalGradient(colors, startY = from * place.height, endY = to * place.height)
    } else {
        Brush.horizontalGradient(colors, startX = from * place.width, endX = to * place.width)
    }
}

/** The visible part of a zoomed photo in the shape the wallpaper is set from. */
internal fun Rect.toCrop() = WallpaperCrop(left = left, top = top, right = right, bottom = bottom)