package org.kimoteru.wallify.core.presentation.base

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update

/** A flag a block raises when its work is done, for the screen that waits for it. */
class ComponentCompletionDelegate {
    /** Whether the work is done. */
    val isCompleted: StateFlow<Boolean>
        field = MutableStateFlow(false)

    /** Raises the flag. */
    fun complete() {
        isCompleted.update { true }
    }

    /** Lowers the flag before the work starts again. */
    fun reset() {
        isCompleted.update { false }
    }
}