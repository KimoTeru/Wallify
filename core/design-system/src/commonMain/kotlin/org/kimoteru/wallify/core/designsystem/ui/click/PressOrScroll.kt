package org.kimoteru.wallify.core.designsystem.ui.click

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput

/**
 * Tells that the content was pressed or scrolled with a wheel and leaves the event to the content: what floats over it
 * folds, and the pressed photo still opens with the same press.
 */
@Composable
fun Modifier.onPressOrScroll(
    isEnabled: Boolean,
    onEvent: () -> Unit
): Modifier {
    val currentOnEvent by rememberUpdatedState(onEvent)

    return pointerInput(isEnabled) {
        if (isEnabled) reportPressOrScroll { currentOnEvent() }
    }
}

/** Watches the pointer before the content does and reports every press and wheel scroll, taking neither. */
private suspend fun PointerInputScope.reportPressOrScroll(onEvent: () -> Unit) {
    awaitPointerEventScope {
        while (true) {
            val type = awaitPointerEvent(PointerEventPass.Initial).type
            if (type == PointerEventType.Press || type == PointerEventType.Scroll) onEvent()
        }
    }
}