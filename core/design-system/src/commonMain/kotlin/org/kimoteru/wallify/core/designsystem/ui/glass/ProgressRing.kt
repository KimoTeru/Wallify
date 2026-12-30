package org.kimoteru.wallify.core.designsystem.ui.glass

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.theme.withAlpha
import org.kimoteru.wallify.core.designsystem.ui.animation.progress.DefaultCircularProgressIndicator

/** Degrees where an arc starts: at the top. */
private const val RING_TOP = -90f

/** Degrees of the whole circle. */
private const val FULL_TURN = 360f

/** [progress] of a round button, along its edge from the top. */
@Composable
internal fun BoxScope.ProgressRing(progress: ButtonProgress, color: Color) {
    val appBorderWidth = AppTheme.borderWidth

    when (progress) {
        is ButtonProgress.Share -> ShareRing(progress = progress, color = color)
        is ButtonProgress.Endless -> DefaultCircularProgressIndicator(
            modifier = Modifier.matchParentSize(),
            color = color,
            strokeWidth = appBorderWidth.large
        )
    }
}

/** The ring filled by the known share of the action. */
@Composable
private fun BoxScope.ShareRing(progress: ButtonProgress.Share, color: Color) {
    val appAlpha = AppTheme.alpha
    val appBorderWidth = AppTheme.borderWidth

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