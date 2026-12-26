package org.kimoteru.wallify.feature.photo.presentation.ui.utils

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.toSize
import org.jetbrains.compose.resources.stringResource
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.theme.withAlpha
import org.kimoteru.wallify.core.designsystem.ui.blur.GlassBackdrop
import org.kimoteru.wallify.core.designsystem.ui.blur.LocalScreenCover
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassButton
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassButtonStyle
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassIconButton
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassLevel
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassSegmentedControl
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassSwitchRow
import org.kimoteru.wallify.core.designsystem.ui.glass.glassSurface
import org.kimoteru.wallify.core.designsystem.ui.glass.rememberScreenPadding
import org.kimoteru.wallify.core.designsystem.ui.icon.AppIcons
import org.kimoteru.wallify.core.designsystem.ui.image.ProgressiveAsyncImage
import org.kimoteru.wallify.core.designsystem.ui.top_bar.DefaultTopBar
import org.kimoteru.wallify.core.designsystem.ui.zoom.ZoomState
import org.kimoteru.wallify.core.designsystem.ui.zoom.zoomContent
import org.kimoteru.wallify.core.designsystem.ui.zoom.zoomGestures
import org.kimoteru.wallify.core.designsystem.ui.zoom.zoomViewport
import org.kimoteru.wallify.core.model.wallpaper.LockScreenWallpaper
import org.kimoteru.wallify.core.model.wallpaper.WALLPAPER_BLUR_SHARE
import org.kimoteru.wallify.core.model.wallpaper.WallpaperCrop
import org.kimoteru.wallify.core.model.wallpaper.WallpaperPlacement
import org.kimoteru.wallify.core.model.wallpaper.WallpaperScreen
import org.kimoteru.wallify.core.resources.generated.resources.Res
import org.kimoteru.wallify.core.resources.generated.resources.common_close
import org.kimoteru.wallify.core.resources.generated.resources.photo_set_wallpaper
import org.kimoteru.wallify.core.resources.generated.resources.wallpaper_apply
import org.kimoteru.wallify.core.resources.generated.resources.wallpaper_hint
import org.kimoteru.wallify.core.resources.generated.resources.wallpaper_home
import org.kimoteru.wallify.core.resources.generated.resources.wallpaper_lock
import org.kimoteru.wallify.core.resources.generated.resources.wallpaper_lock_in_settings
import org.kimoteru.wallify.core.resources.generated.resources.wallpaper_lock_same
import org.kimoteru.wallify.core.resources.generated.resources.wallpaper_open_settings
import org.kimoteru.wallify.core.resources.generated.resources.wallpaper_same_frame
import org.kimoteru.wallify.feature.photo.presentation.ui.PhotoContract.PhotoImageUi
import org.kimoteru.wallify.feature.photo.presentation.ui.PhotoContract.UiEvent
import org.kimoteru.wallify.feature.photo.presentation.ui.PhotoContract.WallpaperTargetUi
import org.kimoteru.wallify.feature.photo.presentation.ui.PhotoContract.WallpaperUi

private const val PANEL_MAX_SHARE = 0.5f

/**
 * The user frames the photo here: drags and enlarges it on a small copy of the real screen, and what is seen there is
 * what is set. With both screens chosen there are two copies side by side. They move together, or each by itself, as
 * the user chooses ([WallpaperUi.hasSameFrame]).
 */
@Composable
internal fun WallpaperSetup(
    image: PhotoImageUi,
    wallpaper: WallpaperUi,
    obtainEvent: (UiEvent) -> Unit
) {
    val appPadding = AppTheme.padding
    val appTypography = AppTheme.typography

    val screenPadding = rememberScreenPadding()
    val homeFrame = remember(image.photoId) { ZoomState(isFraming = true) }
    val lockFrame = remember(image.photoId) { ZoomState(isFraming = true) }
    val frameOf = { screen: WallpaperScreen ->
        if (screen == WallpaperScreen.Lock && !wallpaper.hasSameFrame) lockFrame else homeFrame
    }
    val hide = { obtainEvent(UiEvent.HideWallpaper) }
    val motion = rememberSetupMotion(onClosed = hide)
    val close = { motion.close(hide) }

    ZoomCommands(state = frameOf(wallpaper.target.screens.first()))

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
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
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
                            onClick = close
                        )
                    }
                )

                WallpaperScreens(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    image = image,
                    wallpaper = wallpaper,
                    motion = motion,
                    frameOf = frameOf
                )

                SetupPanel(
                    modifier = Modifier.graphicsLayer {
                        alpha = motion.progress
                        translationY = size.height * (1f - motion.progress)
                    },
                    wallpaper = wallpaper,
                    onSet = {
                        val crops = wallpaper.target.screens.associateWith { screen ->
                            frameOf(screen).visiblePart().toCrop()
                        }
                        obtainEvent(UiEvent.SetWallpaper(WallpaperPlacement(crops)))
                        close()
                    },
                    onSameFrameChange = { isSame ->
                        if (!isSame) lockFrame.continueFrom(homeFrame)
                        obtainEvent(UiEvent.ChangeSameFrame(isSame))
                    },
                    obtainEvent = obtainEvent
                )
            }
        }
    }
}

/**
 * The screens change with the choice in one movement: they move apart, come together or go out to their side. Every
 * frame is laid out as large as the real screen and only its layer changes, so all of them frame the same part of the
 * photo and nothing is measured on the way. Where the lock screen cannot be chosen, only the desktop is shown.
 */
@Composable
private fun WallpaperScreens(
    modifier: Modifier = Modifier,
    image: PhotoImageUi,
    wallpaper: WallpaperUi,
    motion: SetupMotion,
    frameOf: (WallpaperScreen) -> ZoomState
) {
    val appDurationAnim = AppTheme.durationAnim
    val appMotion = AppTheme.motion
    val appPadding = AppTheme.padding
    val appSize = AppTheme.size

    val density = LocalDensity.current
    val realScreen = rememberScreenSize(wallpaper.screenRatio)
    val labelHeight = appSize.control.chipHeight * density.fontScale

    var layout by remember { mutableStateOf<ScreensPlace?>(null) }

    val spec = tween<Float>(if (appMotion.transitions) appDurationAnim.medium else 0, easing = SetupEasing)
    val canBeChosen = wallpaper.lockScreen == LockScreenWallpaper.Own
    val transition = updateTransition(if (canBeChosen) wallpaper.target else WallpaperTargetUi.Home)

    // Read while drawing: how far the screen still is from its place.
    fun ScreenPosition.wayFromOutside(screen: WallpaperScreen): Float =
        (layout?.outside(scale) ?: 0f) * (1f - motion.progress) * screen.edge

    val pair = transition.animateFloat({ spec }) { target -> if (target == WallpaperTargetUi.Both) 1f else 0f }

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
            val side = transition.animateFloat({ spec }) { target -> screen.sideIn(target) }
            val shown = transition.animateFloat({ spec }) { target -> if (screen in target.screens) 1f else 0f }
            val isShown by remember { derivedStateOf { shown.value > 0f } }

            // Not an early return: in an inlined composable it breaks the groups, and the next choice crashes.
            if (isShown) {
                WallpaperFrame(
                    modifier = Modifier
                        .requiredSize(realScreen)
                        .graphicsLayer {
                            val position = layout?.at(pair = pair.value, side = side.value) ?: return@graphicsLayer

                            alpha = shown.value
                            scaleX = position.scale
                            scaleY = position.scale
                            translationX = position.shift.x + position.wayFromOutside(screen)
                            translationY = position.shift.y
                        },
                    image = image,
                    zoomState = frameOf(screen)
                ) {
                    if (screen == WallpaperScreen.Lock) LockSketch(wallpaper.time) else HomeSketch(wallpaper.time)
                }

                ScreenLabel(
                    modifier = Modifier
                        .height(labelHeight)
                        .graphicsLayer {
                            val position = layout?.at(pair = 1f, side = side.value) ?: return@graphicsLayer

                            alpha = labelAlpha(pair.value) * shown.value
                            translationX = position.shift.x + position.wayFromOutside(screen)
                            translationY = layout?.labelTop ?: 0f
                        },
                    screen = screen
                )
            }
        }
    }
}

/** The lock screen is on the left of the desktop, and each comes and goes on its own side. */
private val WallpaperScreen.edge: Float
    get() = if (this == WallpaperScreen.Lock) -1f else 1f

private fun WallpaperScreen.sideIn(target: WallpaperTargetUi): Float = when {
    target == WallpaperTargetUi.Both -> edge
    this in target.screens -> 0f
    else -> edge * 2
}

/** The photo covers the frame, whatever proportions it has, and over it lies what the user will see there. */
@Composable
private fun WallpaperFrame(
    modifier: Modifier = Modifier,
    image: PhotoImageUi,
    zoomState: ZoomState,
    sketch: @Composable () -> Unit
) {
    val appAlpha = AppTheme.alpha
    val appBorderWidth = AppTheme.borderWidth
    val appColor = AppTheme.color
    val appCorner = AppTheme.corner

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
        if (hasGap) AroundPhoto(modifier = Modifier.fillMaxSize(), image = image)

        Box(modifier = Modifier.fillMaxSize().zoomViewport(zoomState)) {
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

/** What a photo that does not cover the screen is surrounded by. The file is written with the same blur. */
@Composable
private fun AroundPhoto(
    modifier: Modifier = Modifier,
    image: PhotoImageUi
) {
    BoxWithConstraints(modifier = modifier) {
        ProgressiveAsyncImage(
            modifier = Modifier
                .fillMaxSize()
                .blur(maxWidth * WALLPAPER_BLUR_SHARE),
            color = image.colorArgb?.let(::Color),
            lowUrl = null,
            highUrl = image.lowUrl,
            photoKey = image.photoId
        )
    }
}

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

/** The larger part of the window stays to the photo: with a large font the notes are scrolled, the button is not. */
@Composable
private fun SetupPanel(
    modifier: Modifier = Modifier,
    wallpaper: WallpaperUi,
    onSet: () -> Unit,
    onSameFrameChange: (Boolean) -> Unit,
    obtainEvent: (UiEvent) -> Unit
) {
    val appCorner = AppTheme.corner
    val appPadding = AppTheme.padding
    val appSize = AppTheme.size

    val windowHeight = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.height.toDp() }

    Column(
        modifier = modifier
            .navigationBarsPadding()
            .padding(appPadding.small)
            .widthIn(max = appSize.panel.sheetMaxWidth)
            .heightIn(max = windowHeight * PANEL_MAX_SHARE)
            .fillMaxWidth()
            .glassSurface(level = GlassLevel.Panel, shape = RoundedCornerShape(appCorner.panel))
            .padding(appPadding.mediumSpecial),
        verticalArrangement = Arrangement.spacedBy(appPadding.mediumSpecial)
    ) {
        Column(
            modifier = Modifier
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(appPadding.mediumSpecial)
        ) {
            SetupNote(stringResource(Res.string.wallpaper_hint))

            when (wallpaper.lockScreen) {
                LockScreenWallpaper.Own -> Column {
                    GlassSegmentedControl(
                        modifier = Modifier.fillMaxWidth(),
                        options = WallpaperTargetUi.entries.map { target -> stringResource(target.label) },
                        selectedIndex = wallpaper.target.ordinal,
                        onSelect = { index ->
                            obtainEvent(UiEvent.ChooseWallpaperTarget(WallpaperTargetUi.entries[index]))
                        }
                    )

                    SameFrameRow(
                        isShown = wallpaper.target == WallpaperTargetUi.Both,
                        isSame = wallpaper.hasSameFrame,
                        onChange = onSameFrameChange
                    )
                }

                LockScreenWallpaper.SameAsHome -> SetupNote(stringResource(Res.string.wallpaper_lock_same))

                LockScreenWallpaper.InSettings -> {
                    SetupNote(stringResource(Res.string.wallpaper_lock_in_settings))

                    GlassButton(
                        modifier = Modifier.fillMaxWidth(),
                        text = stringResource(Res.string.wallpaper_open_settings),
                        onClick = { obtainEvent(UiEvent.OpenLockScreenSettings) }
                    )
                }

                LockScreenWallpaper.Unknown -> Unit
            }
        }

        GlassButton(
            modifier = Modifier.fillMaxWidth(),
            text = stringResource(Res.string.wallpaper_apply),
            style = GlassButtonStyle.Solid,
            icon = AppIcons.Wallpaper,
            onClick = onSet
        )
    }
}

/** The panel makes room for the row and takes it back in step with the screens. */
@Composable
private fun ColumnScope.SameFrameRow(
    isShown: Boolean,
    isSame: Boolean,
    onChange: (Boolean) -> Unit
) {
    val appDurationAnim = AppTheme.durationAnim
    val appMotion = AppTheme.motion
    val appPadding = AppTheme.padding

    val durationMillis = if (appMotion.transitions) appDurationAnim.medium else 0
    val sizeSpec = tween<IntSize>(durationMillis, easing = SetupEasing)
    val alphaSpec = tween<Float>(durationMillis, easing = SetupEasing)

    AnimatedVisibility(
        visible = isShown,
        enter = expandVertically(sizeSpec, expandFrom = Alignment.Top) + fadeIn(alphaSpec),
        exit = shrinkVertically(sizeSpec, shrinkTowards = Alignment.Top) + fadeOut(alphaSpec)
    ) {
        GlassSwitchRow(
            modifier = Modifier.padding(top = appPadding.mediumSpecial),
            text = stringResource(Res.string.wallpaper_same_frame),
            checked = isSame,
            onChange = onChange
        )
    }
}

@Composable
private fun SetupNote(text: String) {
    val appColor = AppTheme.color
    val appTypography = AppTheme.typography

    Text(
        modifier = Modifier.fillMaxWidth(),
        text = text,
        style = appTypography.h6.regular,
        color = appColor.text.common,
        textAlign = TextAlign.Center
    )
}

private fun Rect.toCrop() = WallpaperCrop(left = left, top = top, right = right, bottom = bottom)