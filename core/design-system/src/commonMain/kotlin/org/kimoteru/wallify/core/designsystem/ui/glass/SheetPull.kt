package org.kimoteru.wallify.core.designsystem.ui.glass

import androidx.compose.animation.core.animate
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Velocity
import org.kimoteru.wallify.core.designsystem.theme.AppTheme
import org.kimoteru.wallify.core.designsystem.ui.haptic.Haptic
import org.kimoteru.wallify.core.designsystem.ui.haptic.LocalHaptics

/** How far a released sheet would still go at its speed, in seconds: a short flick closes it like a long drag. */
private const val FLING_SECONDS = 0.2f

/**
 * The sheet follows the finger down and closes past `panel.sheetDismissDrag`, otherwise it returns. A drag that starts
 * on a scrolling content scrolls it to its top first and moves the sheet with the rest (nested scroll). The offset is
 * read only when the layer is drawn, so a drag composes nothing.
 */
@Composable
internal fun Modifier.pulledDown(onDismiss: () -> Unit): Modifier {
    val threshold = with(LocalDensity.current) { AppTheme.size.panel.sheetDismissDrag.toPx() }

    val currentOnDismiss by rememberUpdatedState(onDismiss)
    val haptics by rememberUpdatedState(LocalHaptics.current)
    val pull = remember(threshold) {
        SheetPull(
            threshold = threshold,
            onThreshold = { haptics.play(Haptic.Threshold) },
            onDismiss = { currentOnDismiss() }
        )
    }

    return this
        .nestedScroll(pull)
        .draggable(
            state = rememberDraggableState { delta -> pull.move(delta) },
            orientation = Orientation.Vertical,
            onDragStopped = { velocity -> pull.release(velocity) }
        )
        .graphicsLayer { translationY = pull.offset }
}

/** Where the pulled sheet is, moved by its own drags and by what a scrolling content has left of its ones. */
@Stable
private class SheetPull(
    private val threshold: Float,
    private val onThreshold: () -> Unit,
    private val onDismiss: () -> Unit
) : NestedScrollConnection {

    /** How far the sheet is below its place, in pixels; read while the layer is drawn. */
    var offset by mutableFloatStateOf(0f)
        private set

    /** Returns how much of [delta] the sheet took: it does not go above its place. */
    fun move(delta: Float): Float {
        val old = offset
        offset = (old + delta).coerceAtLeast(0f)
        val isThresholdCrossed = (old > threshold) != (offset > threshold)
        if (isThresholdCrossed) onThreshold()
        return offset - old
    }

    /** The finger has left the sheet at [velocity]: it closes or goes back to its place. */
    suspend fun release(velocity: Float) {
        if (offset + velocity * FLING_SECONDS > threshold) {
            onDismiss()
        } else {
            animate(initialValue = offset, targetValue = 0f) { value, _ -> offset = value }
        }
    }

    /** A pulled sheet goes back up before its content scrolls. */
    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset =
        if (available.y < 0f) Offset(x = 0f, y = move(available.y)) else Offset.Zero

    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
        val isPulledDown = source == NestedScrollSource.UserInput && available.y > 0f

        return if (isPulledDown) Offset(x = 0f, y = move(available.y)) else Offset.Zero
    }

    /** Only a sheet that has moved takes the fling: at its place the fling belongs to the content. */
    override suspend fun onPreFling(available: Velocity): Velocity {
        val isPulled = offset != 0f
        if (isPulled) release(available.y)

        return if (isPulled) available else Velocity.Zero
    }
}