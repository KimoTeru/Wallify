package org.kimoteru.wallify.core.designsystem.ui.shimmer

import androidx.compose.ui.graphics.Color
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ShimmerTest {

    @Test
    fun lightGoesOnlyForwardAndRestsAtTheEnd() {
        val way = List(101) { step -> shimmerWay(step / 100f) }

        assertEquals(0f, way.first())
        assertTrue(way.zipWithNext().all { (one, next) -> next >= one })
        assertEquals(listOf(1f, 1f), listOf(way[95], way[100]))
    }

    /** An edge that starts at once is seen as a line over the placeholders. */
    @Test
    fun lightMeltsAtBothEnds() {
        val alphas = lightColors(listOf(Color.Blue, Color.Red, Color.Yellow)).map { color -> color.alpha }

        assertEquals(0f, alphas.first(), absoluteTolerance = 0.01f)
        assertEquals(0f, alphas.last(), absoluteTolerance = 0.01f)
        assertTrue(alphas.zipWithNext().all { (one, next) -> abs(next - one) < 0.06f }, "a line: $alphas")
        assertEquals(alphas.max(), alphas[alphas.size / 2])
    }
}