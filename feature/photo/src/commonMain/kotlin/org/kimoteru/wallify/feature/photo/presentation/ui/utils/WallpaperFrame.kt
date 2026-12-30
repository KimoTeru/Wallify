package org.kimoteru.wallify.feature.photo.presentation.ui.utils

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.theme.withAlpha
import org.kimoteru.wallify.core.designsystem.ui.zoom.ZoomState
import org.kimoteru.wallify.core.designsystem.ui.zoom.zoomContent
import org.kimoteru.wallify.core.designsystem.ui.zoom.zoomGestures
import org.kimoteru.wallify.core.designsystem.ui.zoom.zoomViewport
import org.kimoteru.wallify.core.model.wallpaper.WallpaperLayer
import org.kimoteru.wallify.feature.photo.presentation.ui.PhotoContract.PhotoImageUi

/** The photo covers the frame, whatever proportions it has, and over it lies what the user will see there. */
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
        if (hasGap) AroundPhoto(modifier = Modifier.fillMaxSize(), image = image, zoomState = zoomState)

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
                zoomState = zoomState,
                contentScale = ContentScale.Crop
            )
        }

        // A picture of a screen does not grow with the font of the system.
        CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density)) {
            sketch()
        }
    }
}