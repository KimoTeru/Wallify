package org.kimoteru.wallify.core.common.flow

/** A one-time signal that carries a value. */
sealed interface StateEventWithContent<out T>

/** The signal waits to be taken with its [content]. */
data class StateEventWithContentTriggered<T>(val content: T) : StateEventWithContent<T> {
    override fun toString(): String = "triggered($content)"
}

/** Nothing to do. */
data object StateEventWithContentConsumed : StateEventWithContent<Nothing> {
    override fun toString(): String = "consumed"
}