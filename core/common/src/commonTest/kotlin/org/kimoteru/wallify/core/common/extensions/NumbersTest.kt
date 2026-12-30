package org.kimoteru.wallify.core.common.extensions

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class NumbersTest {

    @Test
    fun partsOfAWholeNumberAreRoundedDown() {
        assertEquals(listOf(15, 20, 30, 40), 10.run { listOf(times1_5, times2, times3, times4) })
        assertEquals(listOf(5, 2, 2), 11.run { listOf(half, quarter, fifth) })
    }

    @Test
    fun partsOfAFractionAreExact() {
        assertEquals(listOf(15f, 20f, 30f, 40f), 10f.run { listOf(times1_5, times2, times3, times4) })
        assertEquals(listOf(5f, 2.5f, 2f), 10f.run { listOf(half, quarter, fifth) })
    }

    @Test
    fun missingNumberIsNoNumber() {
        val missing: Int? = null

        assertFalse(missing.isEven || missing.isPositive || missing.isMoreThanOne || missing.isZero || missing.isOne)
        assertTrue(2.isEven && 1.isPositive && 2.isMoreThanOne && 0.isZero && 1.isOne)
        assertFalse(3.isEven || 0.isPositive || 1.isMoreThanOne || 1.isZero || 2.isOne)
    }

    @Test
    fun unfitNumberBecomesNull() {
        assertEquals(listOf(1, 2, 0), listOf(1.positiveOrNull, 2.moreThanOneOrNull, 0.isZeroValue))
        assertEquals(listOf(null, null, null), listOf(0.positiveOrNull, 1.moreThanOneOrNull, 1.isZeroValue))
        assertNull(0.zeroToNull())
        assertEquals(4, 4.zeroToNull())
        assertNull(4.toNullIf { it > 3 })
        assertEquals(3, 3.toNullIf { it > 3 })
    }

    @Test
    fun valueMovesToAnotherRange() {
        assertEquals(50f, 0.5f.mapRange(0f, 1f, 0f, 100f))
        assertEquals(100f, 7f.mapRange(0f, 1f, 0f, 100f))
        assertEquals(75f, 0.25f.mapRange(1f, 0f, 0f, 100f))
        assertEquals(10f, 3f.mapRange(2f, 2f, 10f, 20f))
    }

    @Test
    fun preciseShareIsLimitedToo() {
        assertEquals(listOf(0.0, 1.0, 0.5, 0.0), listOf(-1.0, 2.0, 0.5, Double.NaN).map { it.clampToPercent() })
        assertEquals(0, Float.NaN.toPixelOffset(100))
        assertEquals(1, Float.NaN.toPixelSize(100))
    }

    @Test
    fun pairHasItsEnds() {
        assertEquals(2 to 5, (5 to 2).run { min() to max() })
    }

    @Test
    fun timeIsConverted() {
        assertEquals(2L, 2_500L.millisToSeconds)
        assertEquals(2_000L, 2L.secondsToMillis)
        assertEquals(7_200L, 2L.hoursToSeconds)
        assertEquals(1L, 90_000_000L.millisToEpochDay)
    }
}