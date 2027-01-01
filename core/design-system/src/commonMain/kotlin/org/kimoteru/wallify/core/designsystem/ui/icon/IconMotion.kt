package org.kimoteru.wallify.core.designsystem.ui.icon

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.DrawTransform
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.VectorPath
import androidx.compose.ui.graphics.vector.toPath
import kotlin.math.PI
import kotlin.math.sin

/** Side of the square in which the paths of an icon are drawn; the distances of a motion are in the same units. */
internal const val ICON_VIEWPORT = 24f

/** The moment at which an icon looks as it is drawn. */
internal const val REST = 1f

private val IconCenter = Offset(ICON_VIEWPORT / 2f, ICON_VIEWPORT / 2f)

/** An icon carries its [motion] with it, so there is no list of motions to keep beside the icons. */
internal class MovingIcon(
    val image: ImageVector,
    val motion: IconMotion
)

/**
 * How an icon plays its meaning: [move] places the given part of it (a path of the icon, in the order they are written)
 * at a moment from 0 to 1. A motion ends in the drawn look and starts from it, so it may be repeated without a jump.
 * Only an icon that [isDrawnIn] starts from nothing: it plays as soon as it is shown.
 */
internal class IconMotion(
    val isDrawnIn: Boolean = false,
    val move: DrawTransform.(part: Int, moment: Float) -> Unit
)

/** In the units of the viewport of the icon. */
internal fun ImageVector.toParts(): List<Path> =
    root.filterIsInstance<VectorPath>().map { part -> part.pathData.toPath().apply { fillType = part.pathFillType } }

internal fun DrawScope.drawIcon(parts: List<Path>, motion: IconMotion, moment: Float, tint: Color) {
    val scale = size.minDimension / ICON_VIEWPORT

    withTransform({ scale(scale, scale, Offset.Zero) }) {
        parts.forEachIndexed { index, part ->
            withTransform({ if (moment < REST) motion.move(this, index, moment) }) { drawPath(part, tint) }
        }
    }
}

/** The motion of an icon that has no meaning of its own to play: it gives way like a button. */
internal val PlainMotion = IconMotion { _, moment -> shrink(by = 0.2f * thereAndBack(moment)) }

internal fun turn(degrees: Float = 90f, pivot: Offset = IconCenter) = IconMotion { _, moment ->
    rotate(degrees = degrees * eased(moment), pivot = pivot)
}

internal fun swing(degrees: Float, pivot: Offset = IconCenter) = IconMotion { _, moment ->
    rotate(degrees = degrees * sin(3f * PI.toFloat() * moment) * (1f - moment), pivot = pivot)
}

internal fun squash(by: Float, pivot: Offset = IconCenter) = IconMotion { _, moment ->
    scale(scaleX = 1f, scaleY = 1f - by * thereAndBack(moment), pivot = pivot)
}

internal fun narrow(by: Float) = IconMotion { _, moment ->
    scale(scaleX = 1f - by * thereAndBack(moment), scaleY = 1f, pivot = IconCenter)
}

internal fun DrawTransform.shrink(by: Float, pivot: Offset = IconCenter) =
    scale(scaleX = 1f - by, scaleY = 1f - by, pivot = pivot)

/** Leaves the band above the tray of the icon on one side and comes back into it from the other. */
internal fun DrawTransform.passThrough(distance: Float, moment: Float) {
    clipRect(top = 0f, bottom = 17f, left = 0f, right = ICON_VIEWPORT)

    val way = 2f * eased(moment)
    translate(top = distance * if (way < 1f) way else way - 2f)
}

internal fun eased(moment: Float): Float = FastOutSlowInEasing.transform(moment)

internal fun thereAndBack(moment: Float): Float = sin(PI.toFloat() * eased(moment))

internal fun doubleBounce(moment: Float): Float =
    if (moment < 0.6f) sin(PI.toFloat() * moment / 0.6f) else 0.3f * sin(PI.toFloat() * (moment - 0.6f) / 0.4f)

/** The share of the part from [start] to [end] that has passed at this moment. */
internal fun Float.within(start: Float, end: Float): Float = ((this - start) / (end - start)).coerceIn(0f, 1f)