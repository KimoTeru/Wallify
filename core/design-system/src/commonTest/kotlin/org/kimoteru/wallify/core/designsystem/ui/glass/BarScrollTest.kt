package org.kimoteru.wallify.core.designsystem.ui.glass

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class BarScrollTest {

    private var scrolledPx = 0
    private val bar = BarScroll(
        settleMillis = 0,
        scrolledPx = { scrolledPx },
        initialHeight = 100f
    )

    /** The list goes up by [px]; past its first item it only knows that it is not at its top. */
    private fun drag(px: Float, listShows: Int) {
        bar.onPreScroll(available = Offset(0f, -px), source = NestedScrollSource.UserInput)
        scrolledPx = listShows
        bar.onPostScroll(
            consumed = Offset(0f, -px),
            available = Offset.Zero,
            source = NestedScrollSource.UserInput
        )
    }

    /** At the start of the page the bar leaves together with the list, so nothing is under it and it has no glass. */
    @Test
    fun barLeavesWithTheListAndNoFurtherThanItsHeight() {
        drag(px = 30f, listShows = 30)
        assertEquals(30f to 0f, bar.hiddenPx to bar.coveredPx)

        drag(px = 20f, listShows = Int.MAX_VALUE)
        assertEquals(50f to 0f, bar.hiddenPx to bar.coveredPx)

        drag(px = 500f, listShows = Int.MAX_VALUE)
        assertEquals(100f to 0f, bar.hiddenPx to bar.coveredPx)
    }

    @Test
    fun barComesBackWithTheFirstDragDownAnywhereInTheList() {
        drag(px = 500f, listShows = Int.MAX_VALUE)

        drag(px = -40f, listShows = Int.MAX_VALUE)
        assertEquals(60f, bar.hiddenPx)
        assertTrue(bar.coveredPx > 100f)

        drag(px = -100f, listShows = Int.MAX_VALUE)
        assertEquals(0f, bar.hiddenPx)
    }

    /** The list is almost at its top: the glass goes away together with the last photos under the bar. */
    @Test
    fun barHasNothingUnderItAtTheTop() {
        drag(px = 500f, listShows = Int.MAX_VALUE)

        drag(px = -470f, listShows = 30)
        assertEquals(0f to 30f, bar.hiddenPx to bar.coveredPx)

        drag(px = -30f, listShows = 0)
        assertEquals(0f to 0f, bar.hiddenPx to bar.coveredPx)
    }

    @Test
    fun listMovedToItsTopWithoutADragShowsTheBar() {
        drag(px = 500f, listShows = Int.MAX_VALUE)
        scrolledPx = 0
        assertEquals(0f, bar.hiddenPx)

        drag(px = 10f, listShows = 10)
        assertEquals(10f to 0f, bar.hiddenPx to bar.coveredPx)
    }

    @Test
    fun listOpenedInItsMiddleIsUnderTheBar() {
        scrolledPx = Int.MAX_VALUE
        assertEquals(0f, bar.hiddenPx)
        assertTrue(bar.coveredPx > 100f)

        drag(px = 20f, listShows = Int.MAX_VALUE)
        assertEquals(20f, bar.hiddenPx)
        assertTrue(bar.coveredPx > 100f)
    }
}