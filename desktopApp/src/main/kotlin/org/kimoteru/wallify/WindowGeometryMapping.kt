package org.kimoteru.wallify

import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.isSpecified
import androidx.compose.ui.window.WindowPlacement
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.WindowState
import androidx.compose.ui.window.rememberWindowState
import java.awt.GraphicsEnvironment
import java.awt.Rectangle
import kotlinx.coroutines.runBlocking
import org.kimoteru.wallify.core.domain.repository.WindowStateRepository
import org.kimoteru.wallify.core.model.window.WindowGeometry
import org.kimoteru.wallify.core.model.window.WindowPlacementMode

/** Width of a window nobody has sized yet, in dp. */
private const val DEFAULT_WIDTH = 1100f

/** Height of a window nobody has sized yet, in dp. */
private const val DEFAULT_HEIGHT = 800f

/** So much of the title bar must be on a screen for the window to be grabbed by it. */
private const val MIN_VISIBLE_WIDTH = 100

/**
 * [minSize] is the smallest window allowed: a stored size below it (or no stored geometry) is replaced by the
 * default.
 */
internal fun WindowGeometry?.orDefault(minSize: DpSize): WindowGeometry =
    this?.takeIf { it.width >= minSize.width.value && it.height >= minSize.height.value }
        ?: WindowGeometry(width = DEFAULT_WIDTH, height = DEFAULT_HEIGHT)

/** A monitor can be gone since the last launch: a position outside every screen is dropped. */
@Composable
internal fun rememberWindowState(geometry: WindowGeometry): WindowState {
    val x = geometry.x
    val y = geometry.y
    val isSavedPositionVisible = x != null && y != null && isOnScreen(x, y, geometry.width)
    val position = if (isSavedPositionVisible) {
        WindowPosition(x.dp, y.dp)
    } else {
        WindowPosition.PlatformDefault
    }

    return rememberWindowState(
        // The entries of both enums mirror each other by name.
        placement = WindowPlacement.valueOf(geometry.placement.name),
        position = position,
        size = DpSize(geometry.width.dp, geometry.height.dp)
    )
}

/**
 * Size and position are taken from the state only while the window is floating: while it is maximized or fullscreen
 * the last floating ones stay, they are what un-maximizing returns to. The placement is always taken.
 */
internal fun WindowGeometry.updatedFrom(state: WindowState): WindowGeometry {
    val placement = WindowPlacementMode.valueOf(state.placement.name)

    return if (state.placement == WindowPlacement.Floating) {
        copy(
            width = if (state.size.isSpecified) state.size.width.value else width,
            height = if (state.size.isSpecified) state.size.height.value else height,
            x = if (state.position.isSpecified) state.position.x.value else x,
            y = if (state.position.isSpecified) state.position.y.value else y,
            placement = placement
        )
    } else {
        copy(placement = placement)
    }
}

/** Keeps the last geometry written, which the next one is built on (see [updatedFrom]). */
internal class WindowGeometrySaver(
    private var geometry: WindowGeometry,
    private val repository: WindowStateRepository
) {
    /** Writes where the window is now. */
    suspend fun save(state: WindowState) {
        geometry = geometry.updatedFrom(state)
        repository.save(geometry)
    }

    /** For the close of the window: the process exits right after, so the write must be done by then. */
    fun saveBlocking(state: WindowState) = runBlocking { save(state) }
}

/**
 * Whether enough of the top edge is on some screen to grab the title bar. The corner alone is not the measure: a window
 * pushed a little over the left edge is still in its place.
 */
private fun isOnScreen(x: Float, y: Float, width: Float): Boolean {
    val topEdge = Rectangle(x.toInt(), y.toInt(), width.toInt(), 1)

    return GraphicsEnvironment.getLocalGraphicsEnvironment().screenDevices.any { screen ->
        val visible = screen.defaultConfiguration.bounds.intersection(topEdge)
        !visible.isEmpty && visible.width >= MIN_VISIBLE_WIDTH
    }
}