package org.kimoteru.wallify.core.designsystem.ui.glass

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.clearAndSetSemantics
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.theme.compositions.tabularNumbers
import org.kimoteru.wallify.core.designsystem.ui.animation.progress.DefaultCircularProgressIndicator
import org.kimoteru.wallify.core.designsystem.ui.icon.AppIcon

/** The widest number of percents, the place of the label is taken by it. */
private const val WIDEST_PERCENT = "100"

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
    val appPadding = AppTheme.padding
    val appDurationAnim = AppTheme.durationAnim

    val label = LabelState(text = text, isPercent = progress is ButtonProgress.Share, stage = stage)
    val hasIcon = icon != null || progress == ButtonProgress.Endless

    Row(
        horizontalArrangement = Arrangement.spacedBy(appPadding.small, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (hasIcon) {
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
    val appSize = AppTheme.size
    val appDurationAnim = AppTheme.durationAnim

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

/** What the label of a button shows now; a new [stage] is what the text is animated by. */
private data class LabelState(
    val text: String,
    val isPercent: Boolean,
    val stage: Any?
)