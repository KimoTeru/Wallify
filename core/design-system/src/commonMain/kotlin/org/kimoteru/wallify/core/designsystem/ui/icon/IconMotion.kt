package org.kimoteru.wallify.core.designsystem.ui.icon

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.DrawTransform
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Side of the square in which the paths of [AppIcons] are drawn; the distances of a motion are in the same units. */
internal const val ICON_VIEWPORT = 24f

/** The middle of the square of an icon, around which most motions turn. */
private val IconCenter = Offset(ICON_VIEWPORT / 2f, ICON_VIEWPORT / 2f)

/**
 * How an icon plays its meaning: [move] places the given part of it (a path of the icon, in the order of [AppIcons]) at
 * a moment from 0 to 1. A motion ends in the drawn look and starts from it, so it may be repeated without a jump. Only
 * an icon that [isDrawnIn] starts from nothing: it plays as soon as it is shown.
 */
internal class IconMotion(
    val isDrawnIn: Boolean = false,
    val move: DrawTransform.(part: Int, moment: Float) -> Unit
)

/** The bookmark gets shorter from below and back. */
private val BookmarkMotion = IconMotion { _, moment ->
    scale(scaleX = 1f, scaleY = 1f - 0.25f * thereAndBack(moment), pivot = Offset(12f, 3f))
}

/** Motions by the names of the icons. */
private val IconMotions: Map<String, IconMotion> = mapOf(
    "Back" to IconMotion { _, moment -> translate(left = -3f * thereAndBack(moment)) },
    "ChevronRight" to IconMotion { _, moment -> translate(left = 3f * thereAndBack(moment)) },
    "Close" to turn(degrees = 90f),
    "Add" to turn(degrees = 90f),
    "Refresh" to turn(degrees = 360f),
    "Settings" to turn(degrees = 180f),
    "LightMode" to turn(degrees = 90f, pivot = Offset(12f, 11.5f)),
    "DarkMode" to swing(degrees = 25f),
    "Share" to swing(degrees = 14f, pivot = Offset(6f, 12f)),
    "Edit" to swing(degrees = 12f, pivot = Offset(3f, 21f)),
    "Search" to IconMotion { _, moment ->
        val angle = 2f * PI.toFloat() * eased(moment)
        translate(left = 2f * sin(angle), top = 2f * (cos(angle) - 1f))
    },
    "Tune" to IconMotion { part, moment ->
        val side = if (part == 1) 1f else -1f
        translate(left = side * 2.5f * sin(2f * PI.toFloat() * eased(moment)))
    },
    "GridView" to IconMotion { part, moment ->
        val step = 10f * eased(moment)
        when (part) {
            0 -> translate(left = step)
            1 -> translate(top = step)
            2 -> translate(left = -step)
            else -> translate(top = -step)
        }
        // On the way the tiles pass each other's corners: smaller, they do not touch.
        shrink(
            by = 0.4f * thereAndBack(moment),
            pivot = Offset(x = if (part == 0 || part == 3) 7f else 17f, y = if (part < 2) 7f else 17f)
        )
    },
    "AutoAwesome" to IconMotion { part, moment ->
        when (part) {
            0 -> shrink(by = 0.25f * thereAndBack(moment), pivot = Offset(9f, 12f))
            1 -> shrink(by = thereAndBack(moment.within(start = 0f, end = 0.7f)), pivot = Offset(19f, 5f))
            else -> shrink(by = thereAndBack(moment.within(start = 0.3f, end = 1f)), pivot = Offset(19f, 19f))
        }
    },
    "Shuffle" to IconMotion { part, moment ->
        val step = 2.5f * thereAndBack(moment)
        translate(left = step, top = if (part == 1) -step else step)
    },
    "Camera" to IconMotion { part, moment ->
        if (part == 1) shrink(by = 0.6f * thereAndBack(moment))
    },
    "Download" to IconMotion { part, moment ->
        if (part == 0) passThrough(distance = 16f, moment = moment, top = 0f, bottom = 17f)
    },
    "Upload" to IconMotion { part, moment ->
        if (part == 0) passThrough(distance = -16f, moment = moment, top = 0f, bottom = 17f)
    },
    "Check" to IconMotion(isDrawnIn = true) { _, moment ->
        clipRect(left = 0f, top = 0f, right = ICON_VIEWPORT * eased(moment), bottom = ICON_VIEWPORT)
    },
    "Delete" to IconMotion { part, moment ->
        if (part == 1) rotate(degrees = 22f * thereAndBack(moment), pivot = Offset(19f, 6f))
    },
    "Location" to IconMotion { _, moment -> translate(top = -4f * hops(moment)) },
    "Person" to IconMotion { part, moment -> if (part == 0) translate(top = -2f * hops(moment)) },
    "Visibility" to IconMotion { _, moment ->
        scale(scaleX = 1f, scaleY = 1f - 0.9f * thereAndBack(moment), pivot = IconCenter)
    },
    "Bookmark" to BookmarkMotion,
    "BookmarkBorder" to BookmarkMotion,
    "Folder" to IconMotion { _, moment ->
        scale(scaleX = 1f, scaleY = 1f - 0.25f * thereAndBack(moment), pivot = Offset(12f, 20f))
    },
    "Menu" to IconMotion { part, moment ->
        val start = 0.2f * part
        translate(left = 3f * thereAndBack(moment.within(start = start, end = start + 0.6f)))
    },
    "Wallpaper" to IconMotion { part, moment ->
        if (part == 1) {
            clipRect(left = 3f, top = 4f, right = 21f, bottom = 16f)
            translate(top = 10f * thereAndBack(moment))
        }
    },
    "OpenInNew" to IconMotion { part, moment ->
        val step = 2.5f * thereAndBack(moment)
        if (part == 1) translate(left = step, top = -step)
    },
    "Logout" to IconMotion { part, moment -> if (part == 0) translate(left = 2f * thereAndBack(moment)) },
    "Language" to IconMotion { _, moment ->
        scale(scaleX = 1f - 0.9f * thereAndBack(moment), scaleY = 1f, pivot = IconCenter)
    },
    "Minimize" to IconMotion { _, moment ->
        scale(scaleX = 1f - 0.5f * thereAndBack(moment), scaleY = 1f, pivot = IconCenter)
    }
)

/** The motion of an icon that has none of its own. */
private val PlainMotion = IconMotion { _, moment -> shrink(by = 0.2f * thereAndBack(moment)) }

/** Motion of an icon by its name; an icon without a motion of its own gives way like a button. */
internal fun iconMotion(name: String): IconMotion = IconMotions[name] ?: PlainMotion

/** A turn by [degrees] from start to end. */
private fun turn(degrees: Float, pivot: Offset = IconCenter) = IconMotion { _, moment ->
    rotate(degrees = degrees * eased(moment), pivot = pivot)
}

/** A swing to both sides that dies down. */
private fun swing(degrees: Float, pivot: Offset = IconCenter) = IconMotion { _, moment ->
    rotate(degrees = degrees * sin(3f * PI.toFloat() * moment) * (1f - moment), pivot = pivot)
}

/** Makes what is drawn smaller by the share [by]. */
private fun DrawTransform.shrink(by: Float, pivot: Offset = IconCenter) =
    scale(scaleX = 1f - by, scaleY = 1f - by, pivot = pivot)

/** Leaves the band from [top] to [bottom] on one side and comes back into it from the other. */
private fun DrawTransform.passThrough(distance: Float, moment: Float, top: Float, bottom: Float) {
    clipRect(top = top, bottom = bottom, left = 0f, right = ICON_VIEWPORT)

    val way = 2f * eased(moment)
    translate(top = distance * if (way < 1f) way else way - 2f)
}

/** The [moment] with a soft start and end. */
private fun eased(moment: Float): Float = FastOutSlowInEasing.transform(moment)

/** From 0 up to 1 and back to 0 over the motion. */
private fun thereAndBack(moment: Float): Float = sin(PI.toFloat() * eased(moment))

/** Two hops, the second one lower. */
private fun hops(moment: Float): Float =
    if (moment < 0.6f) sin(PI.toFloat() * moment / 0.6f) else 0.3f * sin(PI.toFloat() * (moment - 0.6f) / 0.4f)

/** The share of the part from [start] to [end] that has passed at this moment. */
private fun Float.within(start: Float, end: Float): Float = ((this - start) / (end - start)).coerceIn(0f, 1f)