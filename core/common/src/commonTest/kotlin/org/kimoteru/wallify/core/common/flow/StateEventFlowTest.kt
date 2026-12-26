package org.kimoteru.wallify.core.common.flow

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class StateEventFlowTest {

    @Test
    fun eventIsHandledOnceAndIsConsumedByItself() = runTest {
        val events = MutableStateEventFlow()
        var handled = 0
        backgroundScope.launch { events.asStateEventFlow().collectLatest { handled++ } }
        runCurrent()
        assertEquals(0, handled)

        repeat(2) {
            events.trigger()
            runCurrent()
        }

        assertEquals(2, handled)
        assertEquals(stateEventConsumed, events.child.value)
    }

    @Test
    fun eventStaysUntilItIsConsumedByHand() = runTest {
        val events = MutableStateEventFlow()
        var handled = 0
        backgroundScope.launch { events.collect { handled++ } }

        events.trigger()
        runCurrent()
        events.trigger()
        runCurrent()
        assertEquals(1, handled)
        assertEquals(stateEventTriggered, events.child.value)

        events.consumed()
        runCurrent()
        events.trigger()
        runCurrent()
        assertEquals(2, handled)
    }

    @Test
    fun contentOfAnEventComesWithIt() = runTest {
        val events = MutableStateEventFlowWithContent<String>()
        val handled = mutableListOf<String>()
        backgroundScope.launch { events.asStateEventWithContentFlow().collectLatest { handled += it } }

        listOf("lake", "lake", "sea").forEach { content ->
            events.trigger(content)
            runCurrent()
        }

        assertEquals(listOf("lake", "lake", "sea"), handled)
    }

    /** Without the consumption the same content twice is one event: the state has not changed. */
    @Test
    fun keptContentIsNotRepeated() = runTest {
        val events = MutableStateEventFlowWithContent<String>()
        val handled = mutableListOf<String>()
        backgroundScope.launch { events.collect { handled += it } }

        listOf("lake", "lake", "sea").forEach { content ->
            events.trigger(content)
            runCurrent()
        }

        assertEquals(listOf("lake", "sea"), handled)
    }

    @Test
    fun eventsAreReadableInALog() {
        assertEquals("triggered", stateEventTriggered.toString())
        assertEquals("consumed", stateEventConsumed.toString())
        assertEquals("triggered(lake)", StateEventWithContentTriggered("lake").toString())
        assertEquals("consumed", StateEventWithContentConsumed.toString())
    }

    @Test
    fun selectedPartChangesOnlyWithItself() = runTest {
        val source = MutableStateFlow("a" to 1)
        val part = source.mapDistinctBy(backgroundScope) { it.first }
        assertEquals("a", part.value)

        source.value = "b" to 1
        runCurrent()

        assertEquals("b", part.value)
        assertEquals(
            listOf("a", "b"),
            flowOf("a" to 1, "a" to 2, "b" to 2).mapDistinctBy { it.first }.toList()
        )
    }

    @Test
    fun waitEndsWithTheFirstFittingValue() = runTest {
        val state = MutableStateFlow(1)
        assertEquals(1, state.awaitUntil { it > 0 })

        backgroundScope.launch { state.value = 5 }
        assertEquals(5, state.awaitUntil { it > 3 })

        assertEquals(1, flowOf(1, 2, 3).awaitUntil { it > 0 })
        assertEquals(3, flowOf(1, 2, 3).awaitUntil { it > 2 })
        assertEquals(2, flowOf(1, 2, 3).dropFirst().first())
    }
}