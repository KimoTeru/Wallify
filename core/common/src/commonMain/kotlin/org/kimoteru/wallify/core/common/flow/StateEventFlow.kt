package org.kimoteru.wallify.core.common.flow

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update

/** One-time events without data for whoever listens, such as "go back"; only the listener's side. */
interface StateEventFlow {
    /** Runs [block] for every signal and marks it taken afterwards. */
    suspend fun collectLatest(block: suspend () -> Unit)

    /** Runs [block] for every signal and leaves it raised. */
    suspend fun collect(block: suspend () -> Unit)

    /** The signal as a plain flow. */
    val child: StateFlow<StateEvent>
}

/** The sender's side of [StateEventFlow]. */
class MutableStateEventFlow(defaultValue: StateEvent = stateEventConsumed) : StateEventFlow {
    /** The current signal. */
    private val stateEventFlow = MutableStateFlow(defaultValue)

    override val child = stateEventFlow.asStateFlow()

    override suspend fun collectLatest(block: suspend () -> Unit) {
        stateEventFlow.collect { stateEvent ->
            when (stateEvent) {
                is StateEvent.Consumed -> Unit
                is StateEvent.Triggered -> {
                    block()
                    stateEventFlow.emit(stateEventConsumed)
                }
            }
        }
    }

    override suspend fun collect(block: suspend () -> Unit) {
        stateEventFlow.collect { stateEvent ->
            when (stateEvent) {
                is StateEvent.Consumed -> Unit
                is StateEvent.Triggered -> block()
            }
        }
    }

    /** Takes the signal back, for a listener that uses [collect]. */
    fun consumed() {
        stateEventFlow.update { stateEventConsumed }
    }

    /** Raises the signal; it waits until someone takes it. */
    fun trigger() {
        stateEventFlow.update { stateEventTriggered }
    }
}

/** Gives out only the listener's side. */
fun MutableStateEventFlow.asStateEventFlow(): StateEventFlow = this

/** One-time events that carry a value; only the listener's side. */
interface StateEventFlowWithContent<T> {
    /** Marks every event taken and then runs [block] with its value. */
    suspend fun collectLatest(block: suspend (T) -> Unit)

    /** Runs [block] with every value and leaves the event raised. */
    suspend fun collect(block: suspend (T) -> Unit)
}

/** The sender's side of [StateEventFlowWithContent]. */
class MutableStateEventFlowWithContent<T>(
    defaultValue: StateEventWithContent<T> = StateEventWithContentConsumed
) : StateEventFlowWithContent<T> {
    /** The current event. */
    private val stateEventFlow = MutableStateFlow(defaultValue)

    override suspend fun collectLatest(block: suspend (T) -> Unit) {
        stateEventFlow.collect { stateEvent ->
            when (stateEvent) {
                is StateEventWithContentTriggered<T> -> {
                    stateEventFlow.emit(StateEventWithContentConsumed)
                    block(stateEvent.content)
                }
                is StateEventWithContentConsumed -> return@collect
            }
        }
    }

    override suspend fun collect(block: suspend (T) -> Unit) {
        stateEventFlow.collect { stateEvent ->
            when (stateEvent) {
                is StateEventWithContentTriggered<T> -> block(stateEvent.content)
                is StateEventWithContentConsumed -> return@collect
            }
        }
    }

    /** Raises an event with [value]; it replaces one that nobody took yet. */
    fun trigger(value: T) {
        stateEventFlow.update { StateEventWithContentTriggered(value) }
    }
}

/** Gives out only the listener's side. */
fun <T> MutableStateEventFlowWithContent<T>.asStateEventWithContentFlow(): StateEventFlowWithContent<T> = this