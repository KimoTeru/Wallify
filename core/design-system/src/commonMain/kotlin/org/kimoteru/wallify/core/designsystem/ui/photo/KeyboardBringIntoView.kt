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
 * A pressed card takes the focus, and a scrolling container moves a focused element into view as a whole: a card seen
 * by half would jump from under the mouse. The one who presses it sees it already, so the container moves only after a
 * key: the keyboard goes to cards that are not seen yet.
 */
internal class KeyboardBringIntoView(private val usual: BringIntoViewSpec) : BringIntoViewSpec {

    /** Whether the last input was a press of the pointer and not a key. */
    private var isPointerUsed = false

    /** Put on the scrolling container to learn whether a key or the pointer was used last. */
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

/** The rule of scrolling into view for a grid, on top of the usual one of the platform. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun rememberKeyboardBringIntoView(): KeyboardBringIntoView {
    val usual = LocalBringIntoViewSpec.current
    return remember(usual) { KeyboardBringIntoView(usual) }
}