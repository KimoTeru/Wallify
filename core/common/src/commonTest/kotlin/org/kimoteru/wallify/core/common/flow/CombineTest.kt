package org.kimoteru.wallify.core.common.flow

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

private typealias X = Any?

/** Every value must come to the transform in the place of its own flow: a mixed up index is easy to miss. */
@OptIn(ExperimentalCoroutinesApi::class)
class CombineTest {

    private val a = flowOf("a")
    private val b = flowOf("b")
    private val c = flowOf("c")
    private val d = flowOf("d")
    private val e = flowOf("e")
    private val f = flowOf("f")
    private val g = flowOf("g")
    private val h = flowOf("h")
    private val i = flowOf("i")
    private val j = flowOf("j")
    private val k = flowOf("k")
    private val l = flowOf("l")
    private val m = flowOf("m")
    private val n = flowOf("n")
    private val o = flowOf("o")

    /** A flow that is not there: its value is `null`. */
    private val none: Flow<String>? = null

    @Test
    fun combinedFlowsKeepTheirOrder() = runTest {
        assertEquals("abcdef", combine(a, b, c, d, e, f, ::join).first())
        assertEquals("abcdefg", combine(a, b, c, d, e, f, g, ::join).first())
        assertEquals("abcdefgh", combine(a, b, c, d, e, f, g, h, ::join).first())
        assertEquals("abcdefghi", combine(a, b, c, d, e, f, g, h, i, ::join).first())
        assertEquals("abcdefghij", combine(a, b, c, d, e, f, g, h, i, j, ::join).first())
        assertEquals("abcdefghijk", combine(a, b, c, d, e, f, g, h, i, j, k, ::join).first())
        assertEquals("abcdefghijkl", combine(a, b, c, d, e, f, g, h, i, j, k, l, ::join).first())
        assertEquals("abcdefghijklm", combine(a, b, c, d, e, f, g, h, i, j, k, l, m, ::join).first())
        assertEquals("abcdefghijklmn", combine(a, b, c, d, e, f, g, h, i, j, k, l, m, n, ::join).first())
        assertEquals("abcdefghijklmno", combine(a, b, c, d, e, f, g, h, i, j, k, l, m, n, o, ::join).first())
    }

    @Test
    fun combinedStateStartsWithTheInitialValueAndKeepsTheOrder() = runTest {
        val scope = backgroundScope

        assertState("a", combineState(scope, a, INITIAL, mapper = ::join))
        assertState("ab", combineState(scope, a, b, INITIAL, mapper = ::join))
        assertState("abc", combineState(scope, a, b, c, INITIAL, mapper = ::join))
        assertState("abcd", combineState(scope, a, b, c, d, INITIAL, mapper = ::join))
        assertState("abcde", combineState(scope, a, b, c, d, e, INITIAL, mapper = ::join))
        assertState("abcdef", combineState(scope, a, b, c, d, e, f, INITIAL, mapper = ::join))
        assertState("abcdefg", combineState(scope, a, b, c, d, e, f, g, INITIAL, mapper = ::join))
        assertState("abcdefgh", combineState(scope, a, b, c, d, e, f, g, h, INITIAL, mapper = ::join))
        assertState("abcdefghi", combineState(scope, a, b, c, d, e, f, g, h, i, INITIAL, mapper = ::join))
        assertState("abcdefghij", combineState(scope, a, b, c, d, e, f, g, h, i, j, INITIAL, mapper = ::join))
    }

    @Test
    fun missingFlowGivesNullInItsPlace() = runTest {
        val s = backgroundScope

        assertState("-", combineStateNullable(s, none, INITIAL, mapper = ::join))
        assertState("a-", combineStateNullable(s, a, none, INITIAL, mapper = ::join))
        assertState("a-c", combineStateNullable(s, a, none, c, INITIAL, mapper = ::join))
        assertState("abc-", combineStateNullable(s, a, b, c, none, INITIAL, mapper = ::join))
        assertState("-bcde", combineStateNullable(s, none, b, c, d, e, INITIAL, mapper = ::join))
        assertState("abcde-", combineStateNullable(s, a, b, c, d, e, none, INITIAL, mapper = ::join))
        assertState("abcdef-", combineStateNullable(s, a, b, c, d, e, f, none, INITIAL, mapper = ::join))
        assertState("abcdefg-", combineStateNullable(s, a, b, c, d, e, f, g, none, INITIAL, mapper = ::join))
        assertState("abcdefgh-", combineStateNullable(s, a, b, c, d, e, f, g, h, none, INITIAL, mapper = ::join))
        assertState("abcdefghi-", combineStateNullable(s, a, b, c, d, e, f, g, h, i, none, INITIAL, mapper = ::join))
        assertState(
            "abcdefghij-",
            combineStateNullable(s, a, b, c, d, e, f, g, h, i, j, none, INITIAL, mapper = ::join)
        )
        assertState(
            "abcdefghijk-",
            combineStateNullable(s, a, b, c, d, e, f, g, h, i, j, k, none, INITIAL, mapper = ::join)
        )
        assertState(
            "abcdefghijkl-",
            combineStateNullable(s, a, b, c, d, e, f, g, h, i, j, k, l, none, INITIAL, mapper = ::join)
        )
    }

    /** With all the flows missing the state still gets its value: nothing waits for a flow that is not there. */
    @Test
    fun stateOfMissingFlowsIsReadyToo() = runTest {
        val s = backgroundScope
        val x = none

        assertState("--", combineStateNullable(s, x, x, INITIAL, mapper = ::join))
        assertState("---", combineStateNullable(s, x, x, x, INITIAL, mapper = ::join))
        assertState("----", combineStateNullable(s, x, x, x, x, INITIAL, mapper = ::join))
        assertState("-----", combineStateNullable(s, x, x, x, x, x, INITIAL, mapper = ::join))
        assertState("------", combineStateNullable(s, x, x, x, x, x, x, INITIAL, mapper = ::join))
        assertState("-------", combineStateNullable(s, x, x, x, x, x, x, x, INITIAL, mapper = ::join))
        assertState("--------", combineStateNullable(s, x, x, x, x, x, x, x, x, INITIAL, mapper = ::join))
        assertState("---------", combineStateNullable(s, x, x, x, x, x, x, x, x, x, INITIAL, mapper = ::join))
        assertState("----------", combineStateNullable(s, x, x, x, x, x, x, x, x, x, x, INITIAL, mapper = ::join))
        assertState("-----------", combineStateNullable(s, x, x, x, x, x, x, x, x, x, x, x, INITIAL, mapper = ::join))
    }

    /** The long versions are called with only the flows that are there. */
    @Test
    fun flowsMayBeLeftOut() = runTest {
        val s = backgroundScope
        val of7: (String?, X, X, X, X, X, X) -> String = ::join
        val of8: (String?, X, X, X, X, X, X, X) -> String = ::join
        val of9: (String?, X, X, X, X, X, X, X, X) -> String = ::join
        val of10: (String?, X, X, X, X, X, X, X, X, X) -> String = ::join
        val of11: (String?, X, X, X, X, X, X, X, X, X, X) -> String = ::join
        val of12: (String?, X, X, X, X, X, X, X, X, X, X, X) -> String = ::join
        val of13: (String?, X, X, X, X, X, X, X, X, X, X, X, X) -> String = ::join

        assertState("a------", combineStateNullable(s, f1 = a, initialValue = INITIAL, mapper = of7))
        assertState("a-------", combineStateNullable(s, f1 = a, initialValue = INITIAL, mapper = of8))
        assertState("a--------", combineStateNullable(s, f1 = a, initialValue = INITIAL, mapper = of9))
        assertState("a---------", combineStateNullable(s, f1 = a, initialValue = INITIAL, mapper = of10))
        assertState("a----------", combineStateNullable(s, f1 = a, initialValue = INITIAL, mapper = of11))
        assertState("a-----------", combineStateNullable(s, f1 = a, initialValue = INITIAL, mapper = of12))
        assertState("a------------", combineStateNullable(s, f1 = a, initialValue = INITIAL, mapper = of13))

        assertState("-------", combineStateNullable(s, initialValue = INITIAL, mapper = of7))
        assertState("--------", combineStateNullable(s, initialValue = INITIAL, mapper = of8))
        assertState("---------", combineStateNullable(s, initialValue = INITIAL, mapper = of9))
        assertState("----------", combineStateNullable(s, initialValue = INITIAL, mapper = of10))
        assertState("-----------", combineStateNullable(s, initialValue = INITIAL, mapper = of11))
        assertState("------------", combineStateNullable(s, initialValue = INITIAL, mapper = of12))
        assertState("-------------", combineStateNullable(s, initialValue = INITIAL, mapper = of13))
    }

    private fun TestScope.assertState(expected: String, state: StateFlow<String>) {
        assertEquals(INITIAL, state.value)
        runCurrent()
        assertEquals(expected, state.value)
    }

    private fun join(vararg parts: Any?): String = parts.joinToString("") { it?.toString() ?: "-" }

    private companion object {
        const val INITIAL = "initial"
    }
}