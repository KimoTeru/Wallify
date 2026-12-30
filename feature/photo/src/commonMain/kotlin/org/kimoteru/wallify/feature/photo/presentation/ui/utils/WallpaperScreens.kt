package org.kimoteru.wallify.feature.photo.presentation.ui.utils

import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Transition
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.toSize
import org.jetbrains.compose.resources.stringResource
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.ui.zoom.ZoomState
import org.kimoteru.wallify.core.model.wallpaper.LockScreenWallpaper
import org.kimoteru.wallify.core.model.wallpaper.WallpaperScreen
import org.kimoteru.wallify.core.platform.time.DeviceTime
import org.kimoteru.wallify.core.resources.generated.resources.Res
import org.kimoteru.wallify.core.resources.generated.resources.wallpaper_home
import org.kimoteru.wallify.core.resources.generated.resources.wallpaper_lock
import org.kimoteru.wallify.feature.photo.presentation.ui.PhotoContract.PhotoImageUi
import org.kimoteru.wallify.feature.photo.presentation.ui.PhotoContract.WallpaperTargetUi
import org.kimoteru.wallify.feature.photo.presentation.ui.PhotoContract.WallpaperUi

/** What moves the screens of the setup; its values are read while drawing. */
private class ScreensMovement(
    /** The change from one choice of screens to another. */
    val transition: Transition<WallpaperTargetUi>,
    /** How every value of the change goes. */
    val spec: FiniteAnimationSpec<Float>,
    /** 0 is one screen in the middle, 1 is two side by side. */
    val pair: State<Float>,
    /** The opening and closing of the whole setup. */
    val motion: SetupMotion,
    /** Where the screens are drawn, `null` until the room for them is measured. */
    val place: () -> ScreensPlace?
) {

    /** Read while drawing: how far the screen still is from its place while the setup opens. */
    fun slideOffsetX(position: ScreenPosition, screen: WallpaperScreen): Float =
        (place()?.outside(position.scale) ?: 0f) * (1f - motion.progress) * screen.edge
}

/**
 * The screens change with the choice in one movement: they move apart, come together or go out to their side. Every
 * frame is laid out as large as the real screen and only its layer changes, so all of them frame the same part of the
 * photo and nothing is measured on the way. Where the lock screen cannot be chosen, only the desktop is shown.
 */
@Composable
internal fun WallpaperScreens(
    modifier: Modifier = Modifier,
    image: PhotoImageUi,
    wallpaper: WallpaperUi,
    motion: SetupMotion,
    frameOf: (WallpaperScreen) -> ZoomState
) {
    val appSize = AppTheme.size
    val appPadding = AppTheme.padding

    val density = LocalDensity.current
    val realScreen = rememberScreenSize(wallpaper.screenRatio)
    val labelHeight = appSize.control.chipHeight * density.fontScale
    var layout by remember { mutableStateOf<ScreensPlace?>(null) }
    val movement = rememberScreensMovement(wallpaper = wallpaper, motion = motion, place = { layout })

    Box(
        modifier = modifier.onPlaced { placed ->
            layout = with(density) {
                ScreensPlace(
                    place = placed.size.toSize(),
                    screen = realScreen.toSize(),
                    gap = appPadding.medium.toPx(),
                    labelHeight = labelHeight.toPx()
                )
            }
        },
        contentAlignment = Alignment.Center
    ) {
        WallpaperScreen.entries.forEach { screen ->
            MovingScreen(
                screen = screen,
                movement = movement,
                size = realScreen,
                labelHeight = labelHeight,
                image = image,
                zoomState = frameOf(screen),
                time = wallpaper.time
            )
        }
    }
}

/** One screen of the setup, its frame and its name, while any of it is seen. */
@Composable
private fun BoxScope.MovingScreen(
    screen: WallpaperScreen,
    movement: ScreensMovement,
    size: DpSize,
    labelHeight: Dp,
    image: PhotoImageUi,
    zoomState: ZoomState,
    time: DeviceTime
) {
    val side = movement.transition.animateFloat({ movement.spec }) { target -> screen.sideIn(target) }
    val shown = movement.transition.animateFloat({ movement.spec }) { target -> screen.shownIn(target) }
    val isShown by remember { derivedStateOf { shown.value > 0f } }

    if (isShown) {
        WallpaperFrame(
            modifier = Modifier
                .requiredSize(size)
                .graphicsLayer {
                    val position = movement.place()?.at(pair = movement.pair.value, side = side.value)
                        ?: return@graphicsLayer

                    alpha = shown.value
                    scaleX = position.scale
                    scaleY = position.scale
                    translationX = position.shift.x + movement.slideOffsetX(position, screen)
                    translationY = position.shift.y
                },
            image = image,
            zoomState = zoomState
        ) {
            if (screen == WallpaperScreen.Lock) LockSketch(time) else HomeSketch(time)
        }

        ScreenLabel(
            modifier = Modifier
                .height(labelHeight)
                .graphicsLayer {
                    val position = movement.place()?.at(pair = 1f, side = side.value) ?: return@graphicsLayer

                    alpha = labelAlpha(movement.pair.value) * shown.value
                    translationX = position.shift.x + movement.slideOffsetX(position, screen)
                    translationY = movement.place()?.labelTop ?: 0f
                },
            screen = screen
        )
    }
}

/** The movement of the screens to the choice of [wallpaper], in the speed the user has chosen. */
@Composable
private fun rememberScreensMovement(
    wallpaper: WallpaperUi,
    motion: SetupMotion,
    place: () -> ScreensPlace?
): ScreensMovement {
    val appMotion = AppTheme.motion
    val appDurationAnim = AppTheme.durationAnim

    val spec = tween<Float>(if (appMotion.isEnabledTransitions) appDurationAnim.medium else 0, easing = SetupEasing)
    val canBeChosen = wallpaper.lockScreen == LockScreenWallpaper.Own
    val transition = updateTransition(if (canBeChosen) wallpaper.target else WallpaperTargetUi.Home)
    val pair = transition.animateFloat({ spec }) { target -> if (target == WallpaperTargetUi.Both) 1f else 0f }

    return ScreensMovement(transition = transition, spec = spec, pair = pair, motion = motion, place = place)
}

/** The lock screen is on the left of the desktop, and each comes and goes on its own side. */
private val WallpaperScreen.edge: Float
    get() = if (this == WallpaperScreen.Lock) -1f else 1f

/** Where the screen stands with the choice [target]: in the middle, on its side or out of sight. */
private fun WallpaperScreen.sideIn(target: WallpaperTargetUi): Float = when {
    target == WallpaperTargetUi.Both -> edge
    this in target.screens -> 0f
    else -> edge * 2
}

/** How much of the screen is seen with the choice [target]. */
private fun WallpaperScreen.shownIn(target: WallpaperTargetUi): Float = if (this in target.screens) 1f else 0f

/** The name of the screen under its frame. */
@Composable
private fun ScreenLabel(
    modifier: Modifier = Modifier,
    screen: WallpaperScreen
) {
    val appColor = AppTheme.color
    val appTypography = AppTheme.typography

    val label = if (screen == WallpaperScreen.Lock) Res.string.wallpaper_lock else Res.string.wallpaper_home

    Box(modifier = modifier, contentAlignment = Alignment.BottomCenter) {
        Text(
            text = stringResource(label),
            style = appTypography.h6.medium,
            color = appColor.text.title,
            overflow = TextOverflow.Ellipsis,
            maxLines = 1
        )
    }
}

/**
 * As large as a screen of [ratio] is in this window: what is drawn on it keeps its real size before it shrinks. In a
 * low window the screen would be narrower than any phone, and nothing would fit on it.
 */
@Composable
private fun rememberScreenSize(ratio: Float): DpSize {
    val appSize = AppTheme.size

    val window = LocalWindowInfo.current.containerSize
    val density = LocalDensity.current

    return remember(window, density, ratio) {
        with(density) {
            val fitting = minOf(window.width.toFloat(), window.height * ratio)
            val width = maxOf(fitting, appSize.window.minWidth.toPx() * maxOf(ratio, 1f))
            DpSize(width.toDp(), (width / ratio).toDp())
        }
    }
}