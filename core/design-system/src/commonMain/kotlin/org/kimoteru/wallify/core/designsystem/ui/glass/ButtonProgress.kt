package org.kimoteru.wallify.core.designsystem.ui.glass

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.theme.compositions.tabularNumbers
import org.kimoteru.wallify.core.designsystem.theme.withAlpha
import org.kimoteru.wallify.core.designsystem.ui.animation.progress.DefaultCircularProgressIndicator
import org.kimoteru.wallify.core.designsystem.ui.icon.AppIcon
import org.kimoteru.wallify.core.designsystem.ui.modifier.applyIf

/** Width of the wave of an endless progress as a share of the button. */
private const val WAVE_SHARE = 0.5f

/** The fill of a wide button would jump at its end with the usual threshold of one percent. */
private const val FILL_THRESHOLD = 0.001f

private const val HALF = 0.5f

/** Degrees of an arc: it starts at the top and goes with the clock. */
private const val RING_TOP = -90f
private const val FULL_TURN = 360f

private const val WIDEST_PERCENT = "100"

/** What a [GlassButton] shows while its action runs. */
@Immutable
sealed interface ButtonProgress {

    /** The action knows how much of it is done, 0…1: the button is filled. The number in its text is percents. */
    data class Share(val value: Float) : ButtonProgress

    /** The length is unknown: a wave goes over the button, and a circle turns in place of the icon. */
    data object Endless : ButtonProgress
}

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
    private val isFull by derivedStateOf { share.value >= 1f || rest.value >= 1f }

    /** Only a part of the button is filled, so the label needs a layer to be painted in two colors. */
    val isSplit by derivedStateOf { !isFull && (share.value > 0f || rest.value > 0f) }

    /** The color of the whole label while it has one. */
    val contentColor by derivedStateOf { if (isFull) onFill else onTrack }

    fun drawOn(scope: DrawScope) = scope.draw(color, restAlpha = rest.value, blendMode = BlendMode.SrcOver)

    /** The label takes its other color halfway: fading with the button, it would be gray on gray for a moment. */
    fun drawOnLabel(scope: DrawScope) =
        scope.draw(onFill, restAlpha = if (rest.value >= HALF) 1f else 0f, blendMode = BlendMode.SrcAtop)

    private fun DrawScope.draw(color: Color, restAlpha: Float, blendMode: BlendMode) {
        if (restAlpha > 0f) drawRect(color = color, alpha = restAlpha, blendMode = blendMode)
        drawRect(color = color, size = size.copy(width = size.width * share.value), blendMode = blendMode)
    }
}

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

    val shown = remember { Animatable(share ?: 0f, FILL_THRESHOLD) }
    val rest = animateFloatAsState(
        targetValue = if (share == null && isSolid) 1f else 0f,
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
            share == null && isSolid -> Unit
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

/** A screen reader hears the progress; the endless one is a wave too. Only drawing changes on a frame of it. */
@Composable
internal fun Modifier.buttonProgress(progress: ButtonProgress, contentColor: Color): Modifier = when (progress) {
    is ButtonProgress.Share -> semantics {
        progressBarRangeInfo = ProgressBarRangeInfo(current = progress.value, range = 0f..1f)
    }

    is ButtonProgress.Endless -> waving(contentColor)
}

@Composable
private fun Modifier.waving(contentColor: Color): Modifier {
    val appAlpha = AppTheme.alpha
    val appDurationAnim = AppTheme.durationAnim

    val way = rememberInfiniteTransition(label = "buttonWave").animateFloat(
        initialValue = -WAVE_SHARE,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(appDurationAnim.large, easing = LinearEasing)),
        label = "buttonWaveWay"
    )
    val crest = contentColor.withAlpha(appAlpha.small)

    return semantics { progressBarRangeInfo = ProgressBarRangeInfo.Indeterminate }
        .drawBehind {
            val start = size.width * way.value
            val end = start + size.width * WAVE_SHARE

            drawRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(Color.Transparent, crest, Color.Transparent),
                    startX = start,
                    endX = end
                ),
                topLeft = Offset(x = start, y = 0f),
                size = Size(width = end - start, height = size.height)
            )
        }
}

/** [progress] of a round button, along its edge from the top. */
@Composable
internal fun BoxScope.ProgressRing(progress: ButtonProgress, color: Color) {
    val appAlpha = AppTheme.alpha
    val appBorderWidth = AppTheme.borderWidth

    if (progress !is ButtonProgress.Share) {
        DefaultCircularProgressIndicator(
            modifier = Modifier.matchParentSize(),
            color = color,
            strokeWidth = appBorderWidth.large
        )
        return
    }

    val shown = animateFloatAsState(
        targetValue = progress.value,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow, visibilityThreshold = FILL_THRESHOLD),
        label = "buttonRing"
    )

    Canvas(
        modifier = Modifier
            .matchParentSize()
            .semantics { progressBarRangeInfo = ProgressBarRangeInfo(current = progress.value, range = 0f..1f) }
    ) {
        val stroke = Stroke(width = appBorderWidth.large.toPx(), cap = StrokeCap.Round)
        val place = Offset(stroke.width / 2, stroke.width / 2)
        val ring = Size(size.width - stroke.width, size.height - stroke.width)

        drawArc(color.withAlpha(appAlpha.small), RING_TOP, FULL_TURN, false, place, ring, style = stroke)
        drawArc(color, RING_TOP, FULL_TURN * shown.value, false, place, ring, style = stroke)
    }
}

/**
 * Icon and text of a button. When [stage] changes, the new text comes from below; a change within a stage (percents)
 * is not animated, or the label would never stand still. The icon lives apart from the text: while it is the same one,
 * its motion goes on through the stages, and only another icon pops up in its place.
 */
@Composable
internal fun ButtonLabel(
    text: String,
    icon: ImageVector?,
    progress: ButtonProgress?,
    contentColor: Color,
    stage: Any?
) {
    val appDurationAnim = AppTheme.durationAnim
    val appPadding = AppTheme.padding

    val label = LabelState(text = text, isPercent = progress is ButtonProgress.Share, stage = stage)

    Row(
        horizontalArrangement = Arrangement.spacedBy(appPadding.small, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null || progress == ButtonProgress.Endless) {
            LabelIcon(icon = icon, progress = progress, contentColor = contentColor, isAnimated = stage != null)
        }

        if (stage == null) {
            LabelText(label = label, color = contentColor)
        } else {
            AnimatedContent(
                targetState = label,
                contentKey = { state -> state.stage },
                contentAlignment = Alignment.Center,
                transitionSpec = {
                    val enter = fadeIn(tween(appDurationAnim.small)) +
                        slideInVertically(tween(appDurationAnim.small)) { height -> height / 2 }
                    val exit = fadeOut(tween(appDurationAnim.smallExtra)) +
                        slideOutVertically(tween(appDurationAnim.smallExtra)) { height -> -height / 2 }

                    enter togetherWith exit using SizeTransform(clip = false) { _, _ -> tween(appDurationAnim.small) }
                },
                label = "buttonLabel"
            ) { state ->
                LabelText(label = state, color = contentColor)
            }
        }
    }
}

/** `null` in place of the icon is the circle of an endless progress. */
@Composable
private fun LabelIcon(
    icon: ImageVector?,
    progress: ButtonProgress?,
    contentColor: Color,
    isAnimated: Boolean
) {
    val appDurationAnim = AppTheme.durationAnim
    val appSize = AppTheme.size

    AnimatedContent(
        targetState = icon.takeIf { progress != ButtonProgress.Endless },
        contentAlignment = Alignment.Center,
        transitionSpec = {
            if (isAnimated) {
                scaleIn(spring(dampingRatio = Spring.DampingRatioMediumBouncy)) togetherWith
                    fadeOut(tween(appDurationAnim.smallExtra))
            } else {
                EnterTransition.None togetherWith ExitTransition.None
            }
        },
        label = "buttonIcon"
    ) { shown ->
        if (shown == null) {
            DefaultCircularProgressIndicator(
                modifier = Modifier.size(appSize.icon.mediumSpecial),
                color = contentColor
            )
        } else {
            AppIcon(
                icon = shown,
                tint = contentColor,
                size = appSize.icon.mediumSpecial,
                isLooping = progress != null
            )
        }
    }
}

/** With percents the text takes the place of its widest value from the start, so 9 → 10 → 100 moves nothing. */
@Composable
private fun LabelText(label: LabelState, color: Color) {
    val appAlpha = AppTheme.alpha
    val appTypography = AppTheme.typography

    val style = appTypography.h6.semiBold.tabularNumbers()

    Box {
        if (label.isPercent) {
            Text(
                modifier = Modifier
                    .alpha(appAlpha.transparent)
                    .clearAndSetSemantics { },
                text = label.text.withWidestPercent(),
                style = style
            )
        }

        Text(text = label.text, style = style, color = color)
    }
}

/** Without a `Regex`: the first one of the app takes Android tens of milliseconds, just when a button appears. */
private fun String.withWidestPercent(): String {
    val start = indexOfFirst(Char::isDigit)

    return if (start < 0) this else take(start) + WIDEST_PERCENT + drop(start).dropWhile(Char::isDigit)
}

private data class LabelState(
    val text: String,
    val isPercent: Boolean,
    val stage: Any?
)