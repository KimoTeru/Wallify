package org.kimoteru.wallify.core.designsystem.ui.zoom

import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.center
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.toSize
import kotlin.math.exp
import kotlinx.coroutines.launch
import org.kimoteru.wallify.core.designsystem.theme.AppTheme

private const val WHEEL_STEP = 0.12f

/** The scale is read only while drawing. */
fun Modifier.zoomViewport(state: ZoomState): Modifier = this
    .onSizeChanged { size -> state.viewport = size.toSize() }
    .graphicsLayer {
        scaleX = state.scale
        scaleY = state.scale
        translationX = state.offset.x
        translationY = state.offset.y
    }

fun Modifier.zoomContent(state: ZoomState): Modifier = onSizeChanged { size -> state.content = size.toSize() }

/**
 * [hasWheel] only where nothing scrolls under the mouse. An image of its own size leaves a drag to the list around,
 * unless it is being framed. The area must start in the same corner as [zoomViewport].
 */
@Composable
fun Modifier.zoomGestures(
    state: ZoomState,
    hasWheel: Boolean = false
): Modifier {
    val appDurationAnim = AppTheme.durationAnim

    val scope = rememberCoroutineScope()
    val transformableState = rememberTransformableState { centroid, zoomChange, panChange, _ ->
        state.transform(
            centroid = if (centroid.isSpecified) centroid else state.viewport.center,
            zoom = zoomChange,
            pan = panChange
        )
    }

    return this
        .pointerInput(state, hasWheel) {
            if (hasWheel) zoomByWheel(state)
        }
        .transformable(state = transformableState, canPan = { state.isZoomed || state.isFraming })
        .pointerInput(state, appDurationAnim) {
            detectTapGestures(
                onDoubleTap = { point ->
                    scope.launch { state.toggleZoom(point, appDurationAnim.small) }
                }
            )
        }
}

private suspend fun PointerInputScope.zoomByWheel(state: ZoomState) {
    awaitPointerEventScope {
        while (true) {
            val event = awaitPointerEvent()
            val change = event.changes.first()
            val isWheelTurn = event.type == PointerEventType.Scroll && !change.isConsumed

            if (isWheelTurn) {
                state.transform(
                    centroid = change.position,
                    zoom = exp(-change.scrollDelta.y * WHEEL_STEP),
                    pan = Offset.Zero
                )
                change.consume()
            }
        }
    }
}

private suspend fun ZoomState.toggleZoom(
    point: Offset,
    durationMillis: Int
) {
    animateScaleTo(
        target = if (isZoomed) 1f else ZoomState.TAP_SCALE,
        centroid = point,
        animationSpec = tween(durationMillis)
    )
}