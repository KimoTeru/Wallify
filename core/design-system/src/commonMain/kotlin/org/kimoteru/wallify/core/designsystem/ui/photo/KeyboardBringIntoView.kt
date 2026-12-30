package org.kimoteru.wallify.core.designsystem.ui.photo

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.BringIntoViewSpec
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput

/**
 * A scrolling container moves a focused element into view as a whole, so a pressed card seen by half would jump from
 * under the mouse: the container moves only after a key.
 */
internal class KeyboardBringIntoView(private val usual: BringIntoViewSpec) : BringIntoViewSpec {

    private var isPointerUsed = false

    val modifier: Modifier = Modifier
        .onPreviewKeyEvent {
            isPointerUsed = false
            false
        }
        .pointerInput(this) {
            awaitPointerEventScope {
                while (true) {
                    if (awaitPointerEvent(PointerEventPass.Initial).type == PointerEventType.Press) isPointerUsed = true
                }
            }
        }

    override fun calculateScrollDistance(offset: Float, size: Float, containerSize: Float): Float =
        if (isPointerUsed) 0f else usual.calculateScrollDistance(offset, size, containerSize)
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun rememberKeyboardBringIntoView(): KeyboardBringIntoView {
    val usual = LocalBringIntoViewSpec.current
    return remember(usual) { KeyboardBringIntoView(usual) }
}