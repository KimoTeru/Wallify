package org.kimoteru.wallify.core.common.flow

/** A one-time signal without data: raised, then taken once. */
sealed interface StateEvent {
    /** The signal waits to be taken. */
    data object Triggered : StateEvent {
        override fun toString(): String = "triggered"
    }

    /** Nothing to do. */
    data object Consumed : StateEvent {
        override fun toString(): String = "consumed"
    }
}

/** Short name of [StateEvent.Triggered]. */
val stateEventTriggered = StateEvent.Triggered

/** Short name of [StateEvent.Consumed]. */
val stateEventConsumed = StateEvent.Consumed