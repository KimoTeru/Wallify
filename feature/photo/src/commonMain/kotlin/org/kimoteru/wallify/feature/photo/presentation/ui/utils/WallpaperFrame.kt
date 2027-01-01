package org.kimoteru.wallify.feature.photo.presentation.ui.utils

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.theme.withAlpha
import org.kimoteru.wallify.core.designsystem.ui.image.ProgressiveAsyncImage
import org.kimoteru.wallify.core.designsystem.ui.zoom.ZoomState
import org.kimoteru.wallify.core.designsystem.ui.zoom.zoomContent
import org.kimoteru.wallify.core.designsystem.ui.zoom.zoomGestures
import org.kimoteru.wallify.core.designsystem.ui.zoom.zoomViewport
import org.kimoteru.wallify.core.model.wallpaper.WallpaperLayer
import org.kimoteru.wallify.feature.photo.presentation.ui.PhotoContract.PhotoImageUi

@Composable
internal fun WallpaperFrame(
    modifier: Modifier = Modifier,
    image: PhotoImageUi,
    zoomState: ZoomState,
    sketch: @Composable () -> Unit
) {
    val appAlpha = AppTheme.alpha
    val appColor = AppTheme.color
    val appCorner = AppTheme.corner
    val appBorderWidth = AppTheme.borderWidth

    val shape = RoundedCornerShape(appCorner.panel)

    Box(
        modifier = modifier
            .clip(shape)
            .border(
                width = appBorderWidth.large,
                color = appColor.basic.white.withAlpha(appAlpha.medium),
                shape = shape
            )
            .zoomGestures(zoomState, hasWheel = true)
    ) {
        val hasGap by remember(zoomState) { derivedStateOf { zoomState.hasGap } }
        // The setter of the platform writes the file in the same way: change the two together.
        if (hasGap) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                listOf(WallpaperLayer.Fill, WallpaperLayer.Extension).forEach { layer ->
                    ProgressiveAsyncImage(
                        modifier = Modifier
                            .fillMaxSize()
                            .fadeIntoSurround(layer, zoomState)
                            .blur(maxWidth * layer.blurShare)
                            .drawnInBands(layer, zoomState),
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

        Box(
            modifier = Modifier
                .fillMaxSize()
                .fadeIntoSurround(WallpaperLayer.Photo, zoomState)
                .zoomViewport(zoomState)
        ) {
            PhotoImage(
                modifier = Modifier
                    .fillMaxSize()
                    .covering(image.aspectRatio)
                    .zoomContent(zoomState),
                image = image,
                zoomState = zoomState
            )
        }

        // A picture of a screen does not grow with the font of the system.
        CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density)) {
            sketch()
        }
    }
}