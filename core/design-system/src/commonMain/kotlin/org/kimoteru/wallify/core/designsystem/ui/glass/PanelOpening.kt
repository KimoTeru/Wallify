package org.kimoteru.wallify.core.designsystem.ui.glass

import androidx.compose.animation.core.Transition
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.geometry.toRect
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.util.lerp
import org.kimoteru.wallify.core.designsystem.theme.AppTheme

/** The share of the way in which one thing takes the place of another. */
private const val FADE_SHARE = 0.25f

/** A panel that opens from a round button at its lower start corner. */
@Stable
internal class PanelOpening(
    private val transition: Transition<Boolean>,
    progress: State<Float>,
    val buttonSize: Dp,
    val panelCorner: Dp
) {

    /** 0 is the button, 1 is the whole panel. Read it, and every alpha, only in the layout or while drawing. */
    val progress by progress

    val isVisible get() = transition.currentState || transition.targetState

    val isOpened get() = transition.currentState && transition.targetState

    val isMoving get() = transition.isRunning

    /** The icon is gone before the rows are seen, or the two would be read at once. */
    val iconAlpha get() = (1f - progress * 2 / FADE_SHARE).coerceAtLeast(0f)

    val panelAlpha get() = (progress / FADE_SHARE).coerceAtMost(1f)

    /** For what has the size of the whole panel: it appears when the panel has almost reached it. */
    val endAlpha get() = (1f - (1f - progress) / FADE_SHARE).coerceAtLeast(0f)

    /** The shadow of the button is seen around the panel, so it must not go out at once. */
    val buttonAlpha get() = 1f - endAlpha
}

@Composable
internal fun rememberPanelOpening(isOpen: Boolean): PanelOpening {
    val appSize = AppTheme.size
    val appCorner = AppTheme.corner
    val appDurationAnim = AppTheme.durationAnim

    val transition = updateTransition(targetState = isOpen, label = "panelOpening")
    val progress = transition.animateFloat(
        transitionSpec = { tween(appDurationAnim.small) },
        label = "panelProgress"
    ) { isOpened -> if (isOpened) 1f else 0f }

    return remember(transition, progress, appSize, appCorner) {
        PanelOpening(
            transition = transition,
            progress = progress,
            buttonSize = appSize.navigation.railWidth,
            panelCorner = appCorner.panel
        )
    }
}

/** The panel keeps its size and is only uncovered: a blur is built anew for every size and drops out on some frames. */
internal fun Modifier.openPanel(opening: PanelOpening): Modifier = graphicsLayer {
    alpha = opening.panelAlpha
    clip = true
    shape = OpeningShape(
        progress = opening.progress,
        buttonSize = opening.buttonSize,
        panelCorner = opening.panelCorner
    )
}

/** The size itself grows, for liquid glass: it is drawn right at any size. */
internal fun Modifier.growToPanel(opening: PanelOpening): Modifier = layout { measurable, constraints ->
    val buttonSize = opening.buttonSize.roundToPx()
    val width = lerp(buttonSize, constraints.maxWidth, opening.progress)
    val height = lerp(buttonSize, constraints.maxHeight, opening.progress)
    val placeable = measurable.measure(Constraints.fixed(width, height))

    layout(width, height) { placeable.place(0, 0) }
}

/** The usual layer with an alpha cuts off what is drawn outside its bounds, a shadow too. */
internal fun Modifier.fade(alpha: () -> Float): Modifier = graphicsLayer {
    this.alpha = alpha()
    compositingStrategy = CompositingStrategy.ModulateAlpha
}

internal data class OpeningShape(
    private val progress: Float,
    private val buttonSize: Dp,
    private val panelCorner: Dp
) : Shape {

    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline = with(density) {
        val side = buttonSize.toPx()
        val left = if (layoutDirection == LayoutDirection.Ltr) 0f else size.width - side
        val button = Rect(left = left, top = size.height - side, right = left + side, bottom = size.height)
        val radius = lerp(side / 2, panelCorner.toPx(), progress)

        Outline.Rounded(
            RoundRect(rect = lerp(button, size.toRect(), progress), cornerRadius = CornerRadius(radius))
        )
    }
}