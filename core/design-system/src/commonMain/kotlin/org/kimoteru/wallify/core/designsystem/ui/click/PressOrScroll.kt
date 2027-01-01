package org.kimoteru.wallify.core.designsystem.ui.click

import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput

/**
 * Leaves the event to the content: what floats over it folds, and the pressed photo still opens with the same press.
 */
fun Modifier.onPressOrScroll(isEnabled: Boolean, onEvent: () -> Unit): Modifier = pointerInput(isEnabled, onEvent) {
    if (isEnabled) reportPressOrScroll(onEvent)
}

private suspend fun PointerInputScope.reportPressOrScroll(onEvent: () -> Unit) {
    awaitPointerEventScope {
        while (true) {
            val type = awaitPointerEvent(PointerEventPass.Initial).type
            if (type == PointerEventType.Press || type == PointerEventType.Scroll) onEvent()
        }
    }
}