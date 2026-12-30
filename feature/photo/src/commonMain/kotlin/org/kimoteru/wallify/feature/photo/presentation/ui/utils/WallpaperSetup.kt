package org.kimoteru.wallify.feature.photo.presentation.ui.utils

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import org.jetbrains.compose.resources.stringResource
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.ui.blur.GlassBackdrop
import org.kimoteru.wallify.core.designsystem.ui.blur.LocalScreenCover
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassIconButton
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassLevel
import org.kimoteru.wallify.core.designsystem.ui.glass.rememberScreenPadding
import org.kimoteru.wallify.core.designsystem.ui.icon.AppIcons
import org.kimoteru.wallify.core.designsystem.ui.top_bar.DefaultTopBar
import org.kimoteru.wallify.core.designsystem.ui.zoom.ZoomState
import org.kimoteru.wallify.core.model.wallpaper.WallpaperPlacement
import org.kimoteru.wallify.core.model.wallpaper.WallpaperScreen
import org.kimoteru.wallify.core.resources.generated.resources.Res
import org.kimoteru.wallify.core.resources.generated.resources.common_close
import org.kimoteru.wallify.core.resources.generated.resources.photo_set_wallpaper
import org.kimoteru.wallify.feature.photo.presentation.components.WallpaperSetupContract.UiEvent as SetupEvent
import org.kimoteru.wallify.feature.photo.presentation.ui.PhotoContract.PhotoImageUi
import org.kimoteru.wallify.feature.photo.presentation.ui.PhotoContract.UiEvent
import org.kimoteru.wallify.feature.photo.presentation.ui.PhotoContract.WallpaperUi

private class SetupFrames(
    /** The frame on the desktop, and on both screens while they are framed together. */
    val home: ZoomState,
    val lock: ZoomState
) {

    fun of(screen: WallpaperScreen, hasSameFrame: Boolean): ZoomState {
        val hasOwnFrame = screen == WallpaperScreen.Lock && !hasSameFrame

        return if (hasOwnFrame) lock else home
    }

    fun placement(wallpaper: WallpaperUi): WallpaperPlacement {
        val crops = wallpaper.target.screens.associateWith { screen ->
            of(screen, wallpaper.hasSameFrame).visiblePart().toCrop()
        }

        return WallpaperPlacement(crops, wallpaper.screenRatio)
    }
}

@Composable
internal fun WallpaperSetup(
    image: PhotoImageUi,
    wallpaper: WallpaperUi,
    obtainEvent: (UiEvent) -> Unit
) {
    val frames = rememberSetupFrames(photoId = image.photoId, hasRoomOver = wallpaper.hasRoomOver)
    val hide = { obtainEvent(UiEvent.Wallpaper(SetupEvent.Hide)) }
    val motion = rememberSetupMotion(onClosed = hide)

    ZoomCommands(state = frames.of(wallpaper.target.screens.first(), wallpaper.hasSameFrame))

    SetupBackground(image = image, motion = motion) {
        SetupBar(motion = motion, onClose = { motion.close(hide) })

        WallpaperScreens(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            image = image,
            wallpaper = wallpaper,
            motion = motion,
            frameOf = { screen -> frames.of(screen, wallpaper.hasSameFrame) }
        )

        SetupPanel(
            modifier = Modifier.graphicsLayer {
                alpha = motion.progress
                translationY = size.height * (1f - motion.progress)
            },
            wallpaper = wallpaper,
            onSet = {
                obtainEvent(UiEvent.SetWallpaper(frames.placement(wallpaper)))
                motion.close(hide)
            },
            onSameFrameChange = { isSame ->
                if (!isSame) frames.lock.continueFrom(frames.home)
                obtainEvent(UiEvent.Wallpaper(SetupEvent.UpdateIsSameFrame(isSame)))
            },
            obtainEvent = obtainEvent
        )
    }
}

@Composable
private fun SetupBackground(
    image: PhotoImageUi,
    motion: SetupMotion,
    content: @Composable ColumnScope.() -> Unit
) {
    CompositionLocalProvider(LocalScreenCover provides motion.cover) {
        GlassBackdrop(
            modifier = Modifier
                .fillMaxSize()
                // The screen under it must not be pressed through the empty places.
                .pointerInput(Unit) { },
            backdrop = {
                SoftPhoto(modifier = Modifier.fillMaxSize(), image = image)
            }
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                content = content
            )
        }
    }
}

@Composable
private fun SetupBar(
    motion: SetupMotion,
    onClose: () -> Unit
) {
    val appPadding = AppTheme.padding
    val appTypography = AppTheme.typography

    val screenPadding = rememberScreenPadding()

    DefaultTopBar(
        modifier = Modifier.graphicsLayer { alpha = motion.progress },
        title = stringResource(Res.string.photo_set_wallpaper),
        titleStyle = appTypography.h5.semiBold,
        paddingValues = screenPadding.startHeader,
        actionsLeft = {
            GlassIconButton(
                modifier = Modifier.padding(end = appPadding.mediumSpecial),
                icon = AppIcons.Close,
                contentDescription = stringResource(Res.string.common_close),
                level = GlassLevel.Floating,
                onClick = onClose
            )
        }
    )
}

/** [hasRoomOver] lets the photo be moved down to open a place over it. */
@Composable
private fun rememberSetupFrames(photoId: String, hasRoomOver: Boolean): SetupFrames {
    val frames = SetupFrames(home = rememberFrame(photoId), lock = rememberFrame(photoId))

    SideEffect { listOf(frames.home, frames.lock).forEach { frame -> frame.hasRoomOver = hasRoomOver } }

    return frames
}

/** Saveable: the frame outlives a turn of the phone. */
@Composable
private fun rememberFrame(photoId: String): ZoomState =
    rememberSaveable(photoId, saver = ZoomState.Saver) { ZoomState(isFraming = true) }