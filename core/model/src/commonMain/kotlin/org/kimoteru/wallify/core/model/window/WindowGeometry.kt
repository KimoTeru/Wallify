package org.kimoteru.wallify.core.model.window

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Geometry of the desktop window to open it the way it was closed. [width], [height], [x] and [y] are the last
 * floating ones (device-independent pixels): while the window is maximized they stay, un-maximizing returns to them.
 * [x] and [y] are `null` when the position was never known.
 */
@Serializable
data class WindowGeometry(
    @SerialName("width")
    val width: Float,

    @SerialName("height")
    val height: Float,

    @SerialName("x")
    val x: Float? = null,

    @SerialName("y")
    val y: Float? = null,

    @SerialName("placement")
    val placement: WindowPlacementMode = WindowPlacementMode.Floating
)

/** How the window stood on the screen when it was closed. */
@Serializable
enum class WindowPlacementMode {
    @SerialName("floating")
    Floating,

    @SerialName("maximized")
    Maximized,

    @SerialName("fullscreen")
    Fullscreen
}