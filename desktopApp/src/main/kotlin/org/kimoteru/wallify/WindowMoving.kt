package org.kimoteru.wallify

import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.window.WindowPlacement
import androidx.compose.ui.window.WindowState
import java.awt.Cursor
import java.awt.MouseInfo
import java.awt.Point
import java.awt.Rectangle
import org.kimoteru.wallify.core.designsystem.theme.AppTheme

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

/** Maximizes the window or gives it its size back: the double click on a bar and the button of the frame. */
internal fun WindowState.toggleMaximized() {
    placement = if (placement == WindowPlacement.Maximized) WindowPlacement.Floating else WindowPlacement.Maximized
}

/** Part of the window border or corner that resizes the window in the given directions. */
private enum class ResizeSide(
    /** The AWT cursor shown over this part. */
    val cursor: Int,
    /** Whether dragging moves the left edge. */
    val isLeft: Boolean = false,
    /** Whether dragging moves the right edge. */
    val isRight: Boolean = false,
    /** Whether dragging moves the top edge. */
    val isTop: Boolean = false,
    /** Whether dragging moves the bottom edge. */
    val isBottom: Boolean = false
) {
    Top(Cursor.N_RESIZE_CURSOR, isTop = true),
    Bottom(Cursor.S_RESIZE_CURSOR, isBottom = true),
    Left(Cursor.W_RESIZE_CURSOR, isLeft = true),
    Right(Cursor.E_RESIZE_CURSOR, isRight = true),
    TopLeft(Cursor.NW_RESIZE_CURSOR, isLeft = true, isTop = true),
    TopRight(Cursor.NE_RESIZE_CURSOR, isRight = true, isTop = true),
    BottomLeft(Cursor.SW_RESIZE_CURSOR, isLeft = true, isBottom = true),
    BottomRight(Cursor.SE_RESIZE_CURSOR, isRight = true, isBottom = true)
}

/** Invisible strips along the edges and in the corners; the corners are drawn last, so they win over the edges. */
@Composable
internal fun BoxScope.WindowResizeHandles(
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
    window: java.awt.Window,
    side: ResizeSide,
    minWidth: Int,
    minHeight: Int,
    modifier: Modifier = Modifier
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
                            minimum = Point(minWidth, minHeight)
                        )
                    }
                )
            }
    )
}

/** The bounds after [side] is dragged by [dx] and [dy]; no side gets shorter than [minimum] (width, height). */
private fun Rectangle.resized(side: ResizeSide, dx: Int, dy: Int, minimum: Point): Rectangle {
    val bounds = Rectangle(this)

    if (side.isRight) {
        bounds.width = maxOf(minimum.x, width + dx)
    }

    if (side.isBottom) {
        bounds.height = maxOf(minimum.y, height + dy)
    }

    if (side.isLeft) {
        val newWidth = maxOf(minimum.x, width - dx)
        bounds.x = x + width - newWidth
        bounds.width = newWidth
    }

    if (side.isTop) {
        val newHeight = maxOf(minimum.y, height - dy)
        bounds.y = y + height - newHeight
        bounds.height = newHeight
    }

    return bounds
}