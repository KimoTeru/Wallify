package org.kimoteru.wallify.core.designsystem.ui.glass

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.ui.modifier.applyIf

/** The fill of a wide button would jump at its end with the usual threshold of one percent. */
internal const val FILL_THRESHOLD = 0.001f

/** The share of the fading rest look at which the label takes its other color. */
private const val HALF = 0.5f

/**
 * The fill of a button: a [share] of it from the left, and the [rest] look of a solid button, which is full and fades
 * out under the progress. The part of the label over the fill has the color [onFill], the rest [onTrack], so a letter
 * on the edge has both. Both values are read only while drawing: a frame of the fill composes nothing.
 */
@Stable
internal class ButtonFill(
    private val share: State<Float>,
    private val rest: State<Float>,
    private val color: Color,
    private val onFill: Color,
    private val onTrack: Color
) {
    /** The fill covers the whole button. */
    private val isFull by derivedStateOf { share.value >= 1f || rest.value >= 1f }

    /** Only a part of the button is filled, so the label needs a layer to be painted in two colors. */
    val isSplit by derivedStateOf { !isFull && (share.value > 0f || rest.value > 0f) }

    /** The color of the whole label while it has one. */
    val contentColor by derivedStateOf { if (isFull) onFill else onTrack }

    /** Draws the fill under the label. */
    fun drawOn(scope: DrawScope) = scope.draw(color, restAlpha = rest.value, blendMode = BlendMode.SrcOver)

    /** The label takes its other color halfway: fading with the button, it would be gray on gray for a moment. */
    fun drawOnLabel(scope: DrawScope) =
        scope.draw(onFill, restAlpha = if (rest.value >= HALF) 1f else 0f, blendMode = BlendMode.SrcAtop)

    /** The rest look and the filled share of the button in one [color]. */
    private fun DrawScope.draw(color: Color, restAlpha: Float, blendMode: BlendMode) {
        if (restAlpha > 0f) drawRect(color = color, alpha = restAlpha, blendMode = blendMode)
        drawRect(color = color, size = size.copy(width = size.width * share.value), blendMode = blendMode)
    }
}

/** Paints the [fill] of a button behind its content. */
internal fun Modifier.buttonFill(fill: ButtonFill): Modifier = drawBehind { fill.drawOn(this) }

/** Paints what is already drawn of the label: the letters are cut by the edge of the fill, not doubled. */
internal fun Modifier.splitColor(fill: ButtonFill): Modifier = applyIf(fill.isSplit) {
    graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen).drawWithContent {
        drawContent()
        fill.drawOnLabel(this)
    }
}

/**
 * [share] is `null` while the button is not being filled: a button that [isSolid] is then full, others are empty. The
 * full look fades out when the work starts and comes back after it; to run back from full to nothing would look like
 * progress lost.
 */
@Composable
internal fun rememberButtonFill(
    share: Float?,
    isSolid: Boolean,
    color: Color,
    onTrack: Color,
    onFill: Color
): ButtonFill {
    val appDurationAnim = AppTheme.durationAnim

    val isResting = share == null && isSolid
    val shown = remember { Animatable(share ?: 0f, FILL_THRESHOLD) }
    val rest = animateFloatAsState(
        targetValue = if (isResting) 1f else 0f,
        animationSpec = tween(appDurationAnim.small),
        label = "buttonRest"
    )

    // A new work starts from its own share, not from where the last one has ended.
    LaunchedEffect(share == null) {
        share?.let { shown.snapTo(it) }
    }
    LaunchedEffect(share) {
        when {
            // A solid button hides the last share under its full look.
            isResting -> Unit
            appDurationAnim.small > 0 -> shown.animateTo(
                targetValue = share ?: 0f,
                animationSpec = spring(stiffness = Spring.StiffnessMediumLow, visibilityThreshold = FILL_THRESHOLD)
            )
            else -> shown.snapTo(share ?: 0f)
        }
    }

    return remember(shown, rest, color, onTrack, onFill) {
        ButtonFill(share = shown.asState(), rest = rest, color = color, onFill = onFill, onTrack = onTrack)
    }
}