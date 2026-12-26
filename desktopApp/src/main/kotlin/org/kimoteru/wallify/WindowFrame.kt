package org.kimoteru.wallify

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.window.FrameWindowScope
import androidx.compose.ui.window.WindowPlacement
import androidx.compose.ui.window.WindowState
import java.awt.Cursor
import java.awt.MouseInfo
import java.awt.Point
import java.awt.Rectangle
import org.jetbrains.compose.resources.stringResource
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.theme.withAlpha
import org.kimoteru.wallify.core.designsystem.ui.glass.GlassLevel
import org.kimoteru.wallify.core.designsystem.ui.glass.glassSurface
import org.kimoteru.wallify.core.designsystem.ui.icon.AppIcon
import org.kimoteru.wallify.core.designsystem.ui.icon.AppIcons
import org.kimoteru.wallify.core.designsystem.ui.window.LocalWindowCaption
import org.kimoteru.wallify.core.designsystem.ui.window.WindowCaption
import org.kimoteru.wallify.core.presentation.commands.AppCommands
import org.kimoteru.wallify.core.presentation.commands.CommandMenu
import org.kimoteru.wallify.core.resources.generated.resources.Res
import org.kimoteru.wallify.core.resources.generated.resources.common_close
import org.kimoteru.wallify.core.resources.generated.resources.nav_menu
import org.kimoteru.wallify.core.resources.generated.resources.window_maximize
import org.kimoteru.wallify.core.resources.generated.resources.window_minimize
import org.kimoteru.wallify.core.resources.generated.resources.window_restore

/**
 * Frame of a window without the system decorations: the app takes the whole window, and its own window buttons in the
 * colors of the theme lie over the top end corner and the button of the menu over the start one ([WindowCaption]). The
 * strip above the headers drags the window and a double click maximizes it, the bars of the screens do the same
 * ([windowDrag]). A window without a frame has no edges to grab, so [WindowResizeHandles] bring them back.
 * [minSize] is the smallest the window can be resized to.
 */
@Composable
internal fun FrameWindowScope.WindowFrame(
    windowState: WindowState,
    minSize: DpSize,
    commands: AppCommands,
    onClose: () -> Unit,
    content: @Composable () -> Unit
) {
    val appBorderWidth = AppTheme.borderWidth
    val appColor = AppTheme.color
    val appPadding = AppTheme.padding
    val appSize = AppTheme.size

    val isMaximized = windowState.placement == WindowPlacement.Maximized
    var isMenuOpen by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(appColor.basic.background)
            .border(appBorderWidth.small, appColor.glass.edge)
    ) {
        content()

        // The gutter above the headers has no controls, so the strip takes no press from the screens.
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .height(appPadding.medium)
                .then(LocalWindowCaption.current.dragModifier)
        )

        // Under the buttons of the window: with the menu open it still can be minimized and closed.
        if (isMenuOpen) {
            CommandMenu(
                commands = commands,
                contentPadding = PaddingValues(
                    start = appPadding.small,
                    top = appSize.window.titleBarHeight + appPadding.small,
                    bottom = appPadding.small
                ),
                onDismiss = { isMenuOpen = false }
            )
        }

        MenuButton(
            modifier = Modifier.align(Alignment.TopStart),
            onClick = { isMenuOpen = !isMenuOpen }
        )

        WindowButtons(
            modifier = Modifier.align(Alignment.TopEnd),
            isMaximized = isMaximized,
            onMinimize = { windowState.isMinimized = true },
            onToggleMaximize = { windowState.toggleMaximized() },
            onClose = onClose
        )

        if (windowState.placement == WindowPlacement.Floating) {
            WindowResizeHandles(
                window = window,
                minWidth = minSize.width.value.toInt(),
                minHeight = minSize.height.value.toInt()
            )
        }
    }
}

/**
 * Moves the window with the pointer, a double click maximizes or restores it. The pointer is read in screen
 * coordinates, as in [ResizeHandle]: the bar moves together with the window. A maximized window stays in its place.
 */
internal fun Modifier.windowDrag(window: java.awt.Window, windowState: WindowState): Modifier =
    pointerInput(window, windowState) {
        detectTapGestures(onDoubleTap = { windowState.toggleMaximized() })
    }.pointerInput(window, windowState) {
        var startLocation = Point()
        var startPointer = Point()

        detectDragGestures(
            onDragStart = {
                startLocation = window.location
                startPointer = MouseInfo.getPointerInfo().location
            },
            onDrag = { change, _ ->
                change.consume()

                if (windowState.placement == WindowPlacement.Floating) {
                    val pointer = MouseInfo.getPointerInfo().location
                    window.setLocation(
                        startLocation.x + pointer.x - startPointer.x,
                        startLocation.y + pointer.y - startPointer.y
                    )
                }
            }
        )
    }

private fun WindowState.toggleMaximized() {
    placement = if (placement == WindowPlacement.Maximized) WindowPlacement.Floating else WindowPlacement.Maximized
}

/** Opens the commands of the app ([CommandMenu]). */
@Composable
private fun MenuButton(
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val appCorner = AppTheme.corner
    val appSize = AppTheme.size

    Box(
        modifier = modifier
            .height(appSize.window.titleBarHeight)
            .glassSurface(
                level = GlassLevel.Floating,
                shape = RoundedCornerShape(bottomEnd = appCorner.mediumSpecial),
                edges = emptySet()
            )
    ) {
        WindowButton(
            icon = AppIcons.Menu,
            contentDescription = stringResource(Res.string.nav_menu),
            onClick = onClick
        )
    }
}

/** Photos scroll under the buttons, so they stand on a dense tone of their own. */
@Composable
private fun WindowButtons(
    modifier: Modifier = Modifier,
    isMaximized: Boolean,
    onMinimize: () -> Unit,
    onToggleMaximize: () -> Unit,
    onClose: () -> Unit
) {
    val appCorner = AppTheme.corner
    val appSize = AppTheme.size

    Row(
        modifier = modifier
            .height(appSize.window.titleBarHeight)
            .glassSurface(
                level = GlassLevel.Floating,
                shape = RoundedCornerShape(bottomStart = appCorner.mediumSpecial),
                edges = emptySet()
            ),
        verticalAlignment = Alignment.CenterVertically
    ) {
        WindowButton(
            icon = AppIcons.Minimize,
            contentDescription = stringResource(Res.string.window_minimize),
            onClick = onMinimize
        )

        WindowButton(
            icon = if (isMaximized) AppIcons.Restore else AppIcons.CropSquare,
            contentDescription = stringResource(
                if (isMaximized) Res.string.window_restore else Res.string.window_maximize
            ),
            onClick = onToggleMaximize
        )

        WindowButton(
            icon = AppIcons.Close,
            contentDescription = stringResource(Res.string.common_close),
            isClose = true,
            onClick = onClose
        )
    }
}

@Composable
private fun WindowButton(
    icon: ImageVector,
    contentDescription: String,
    isClose: Boolean = false,
    onClick: () -> Unit
) {
    val appAlpha = AppTheme.alpha
    val appColor = AppTheme.color
    val appSize = AppTheme.size

    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()

    val background = when {
        isHovered && isClose -> appColor.basic.error
        isHovered -> appColor.basic.primary.withAlpha(appAlpha.small)
        else -> Color.Transparent
    }
    val tint = if (isHovered && isClose) appColor.text.reversed else appColor.text.title

    Box(
        modifier = Modifier
            .width(appSize.window.titleButtonWidth)
            .fillMaxHeight()
            .background(background)
            .hoverable(interactionSource)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        AppIcon(
            icon = icon,
            contentDescription = contentDescription,
            tint = tint,
            size = appSize.icon.small,
            isActive = isHovered
        )
    }
}

/** Part of the window border or corner that resizes the window in the given directions. */
private enum class ResizeSide(
    val cursor: Int,
    val left: Boolean = false,
    val right: Boolean = false,
    val top: Boolean = false,
    val bottom: Boolean = false
) {
    Top(Cursor.N_RESIZE_CURSOR, top = true),
    Bottom(Cursor.S_RESIZE_CURSOR, bottom = true),
    Left(Cursor.W_RESIZE_CURSOR, left = true),
    Right(Cursor.E_RESIZE_CURSOR, right = true),
    TopLeft(Cursor.NW_RESIZE_CURSOR, left = true, top = true),
    TopRight(Cursor.NE_RESIZE_CURSOR, right = true, top = true),
    BottomLeft(Cursor.SW_RESIZE_CURSOR, left = true, bottom = true),
    BottomRight(Cursor.SE_RESIZE_CURSOR, right = true, bottom = true)
}

/** Invisible strips along the edges and in the corners; the corners are drawn last, so they win over the edges. */
@Composable
private fun BoxScope.WindowResizeHandles(
    window: java.awt.Window,
    minWidth: Int,
    minHeight: Int
) {
    val appSize = AppTheme.size

    val edge = appSize.window.resizeEdge
    val corner = appSize.window.resizeCorner

    ResizeHandle(
        modifier = Modifier.align(Alignment.TopCenter).fillMaxWidth().height(edge),
        window = window, side = ResizeSide.Top, minWidth = minWidth, minHeight = minHeight
    )
    ResizeHandle(
        modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(edge),
        window = window, side = ResizeSide.Bottom, minWidth = minWidth, minHeight = minHeight
    )
    ResizeHandle(
        modifier = Modifier.align(Alignment.CenterStart).fillMaxHeight().width(edge),
        window = window, side = ResizeSide.Left, minWidth = minWidth, minHeight = minHeight
    )
    ResizeHandle(
        modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight().width(edge),
        window = window, side = ResizeSide.Right, minWidth = minWidth, minHeight = minHeight
    )
    ResizeHandle(
        modifier = Modifier.align(Alignment.TopStart).size(corner),
        window = window, side = ResizeSide.TopLeft, minWidth = minWidth, minHeight = minHeight
    )
    ResizeHandle(
        modifier = Modifier.align(Alignment.TopEnd).size(corner),
        window = window, side = ResizeSide.TopRight, minWidth = minWidth, minHeight = minHeight
    )
    ResizeHandle(
        modifier = Modifier.align(Alignment.BottomStart).size(corner),
        window = window, side = ResizeSide.BottomLeft, minWidth = minWidth, minHeight = minHeight
    )
    ResizeHandle(
        modifier = Modifier.align(Alignment.BottomEnd).size(corner),
        window = window, side = ResizeSide.BottomRight, minWidth = minWidth, minHeight = minHeight
    )
}

/**
 * Resizes [window] while dragged. The pointer is read in screen coordinates: a handle on the left or top edge moves
 * together with the window, so coordinates relative to the handle would make the window jitter.
 */
@Composable
private fun ResizeHandle(
    modifier: Modifier,
    window: java.awt.Window,
    side: ResizeSide,
    minWidth: Int,
    minHeight: Int
) {
    Box(
        modifier = modifier
            .pointerHoverIcon(PointerIcon(Cursor.getPredefinedCursor(side.cursor)))
            .pointerInput(side, minWidth, minHeight) {
                var startBounds = Rectangle()
                var startPointer = Point()

                detectDragGestures(
                    onDragStart = {
                        startBounds = window.bounds
                        startPointer = MouseInfo.getPointerInfo().location
                    },
                    onDrag = { change, _ ->
                        change.consume()

                        val pointer = MouseInfo.getPointerInfo().location
                        window.bounds = startBounds.resized(
                            side = side,
                            dx = pointer.x - startPointer.x,
                            dy = pointer.y - startPointer.y,
                            minWidth = minWidth,
                            minHeight = minHeight
                        )
                    }
                )
            }
    )
}

private fun Rectangle.resized(side: ResizeSide, dx: Int, dy: Int, minWidth: Int, minHeight: Int): Rectangle {
    val result = Rectangle(this)

    if (side.right) {
        result.width = maxOf(minWidth, width + dx)
    }

    if (side.bottom) {
        result.height = maxOf(minHeight, height + dy)
    }

    if (side.left) {
        val newWidth = maxOf(minWidth, width - dx)
        result.x = x + width - newWidth
        result.width = newWidth
    }

    if (side.top) {
        val newHeight = maxOf(minHeight, height - dy)
        result.y = y + height - newHeight
        result.height = newHeight
    }

    return result
}