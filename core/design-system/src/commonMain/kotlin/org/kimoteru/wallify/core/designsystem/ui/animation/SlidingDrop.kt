package org.kimoteru.wallify.core.designsystem.ui.animation

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Transition
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import kotlin.math.roundToInt
import org.kimoteru.wallify.core.designsystem.theme.AppTheme

/**
 * The mark of the chosen one of several places in a row. On the way to a new place it stretches like a drop: the edge
 * in front leaves first, the other one catches up. The edges are in places, not in pixels.
 */
@Stable
class SlidingDrop internal constructor(
    internal val left: State<Float>,
    internal val right: State<Float>
)

/** The mark that goes to the place [index] each time it changes. */
@Composable
fun rememberSlidingDrop(index: Int): SlidingDrop {
    val transition = updateTransition(targetState = index, label = "slidingDrop")

    return SlidingDrop(
        left = transition.animateEdge(isInFront = { targetState < initialState }, label = "slidingDropLeft"),
        right = transition.animateEdge(isInFront = { targetState > initialState }, label = "slidingDropRight")
    )
}

/** One edge of the drop, in places: it leaves fast when it [isInFront] of the way and slowly when not. */
@Composable
private fun Transition<Int>.animateEdge(
    isInFront: Transition.Segment<Int>.() -> Boolean,
    label: String
): State<Float> {
    val appDurationAnim = AppTheme.durationAnim

    val quick: FiniteAnimationSpec<Float> = tween(appDurationAnim.smallExtra, easing = FastOutSlowInEasing)
    val slow: FiniteAnimationSpec<Float> = tween(appDurationAnim.medium, easing = FastOutSlowInEasing)

    return animateFloat(
        transitionSpec = { if (isInFront()) quick else slow },
        label = label
    ) { index -> index.toFloat() }
}

/** Puts the element where the [drop] is: a place is [width] wide, and the next one starts [step] later. */
fun Modifier.slidingDrop(drop: SlidingDrop, step: Dp, width: Dp): Modifier =
    slidingDrop(drop = drop, step = { step }, width = { width })

/** The places may change their size on every frame: it is read only here, while the mark is laid out. */
fun Modifier.slidingDrop(
    drop: SlidingDrop,
    step: () -> Dp,
    width: () -> Dp
): Modifier = layout { measurable, constraints ->
    val stepPx = step().toPx()
    val start = (stepPx * drop.left.value).roundToInt()
    val end = (stepPx * drop.right.value + width().toPx()).roundToInt()
    val dropWidth = (end - start).coerceAtLeast(0)

    val placeable = measurable.measure(
        Constraints(
            minWidth = dropWidth,
            maxWidth = dropWidth,
            minHeight = constraints.minHeight,
            maxHeight = constraints.maxHeight
        )
    )

    layout(width = width().roundToPx(), height = placeable.height) { placeable.place(x = start, y = 0) }
}