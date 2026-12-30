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

/** Share of the scale one notch of a mouse wheel changes. */
private const val WHEEL_STEP = 0.12f

/** The place of the image: it is drawn enlarged and moved by [state]. The scale is read only while drawing. */
fun Modifier.zoomViewport(state: ZoomState): Modifier = this
    .onSizeChanged { size -> state.viewport = size.toSize() }
    .graphicsLayer {
        scaleX = state.scale
        scaleY = state.scale
        translationX = state.offset.x
        translationY = state.offset.y
    }

/** The image itself inside [zoomViewport]: it may be smaller than its place. */
fun Modifier.zoomContent(state: ZoomState): Modifier = onSizeChanged { size -> state.content = size.toSize() }

/**
 * Area where the image of [state] is enlarged with two fingers, a trackpad, a double tap or, where nothing scrolls
 * under the mouse ([hasWheel]), its wheel, and dragged while it is enlarged. An image of its own size leaves a drag to
 * the list around, unless it is being framed ([ZoomState.isFraming]). The area starts in the same corner as
 * [zoomViewport].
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

/** Enlarges and shrinks the image of [state] by the wheel of a mouse, around the pointer. */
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

/** The answer to a double tap at [point]: an enlarged image goes back to its size, any other one is enlarged. */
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