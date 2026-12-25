package org.kimoteru.wallify.core.designsystem.ui.glass

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import kotlin.test.Test
import kotlin.test.assertEquals

class ScrollDistanceTest {

    private var scrolledPx = 0
    private val distance = ScrollDistance().also { it.scrolledPx = { scrolledPx } }

    /** The list goes up by [px]; past its first item it only knows that it is not at its top. */
    private fun drag(px: Float, listShows: Int) {
        distance.onPreScroll(available = Offset(0f, -px), source = NestedScrollSource.UserInput)
        scrolledPx = listShows
        distance.onPostScroll(
            consumed = Offset(0f, -px),
            available = Offset.Zero,
            source = NestedScrollSource.UserInput
        )
    }

    @Test
    fun barFollowsTheDragsAndIsNotPushedFurtherThanItsHeight() {
        drag(px = 30f, listShows = 30)
        assertEquals(30f, distance.upTo(100f))

        drag(px = 20f, listShows = Int.MAX_VALUE)
        assertEquals(50f, distance.upTo(100f))

        drag(px = 500f, listShows = Int.MAX_VALUE)
        assertEquals(100f, distance.upTo(100f))
    }

    @Test
    fun barComesBackOnlyAtTheTopOfTheList() {
        drag(px = 500f, listShows = Int.MAX_VALUE)

        drag(px = -200f, listShows = Int.MAX_VALUE)
        assertEquals(100f, distance.upTo(100f))

        drag(px = -300f, listShows = 0)
        assertEquals(0f, distance.upTo(100f))
    }

    @Test
    fun listMovedToItsTopWithoutADragStartsFromZero() {
        drag(px = 500f, listShows = Int.MAX_VALUE)
        scrolledPx = 0

        drag(px = 10f, listShows = 10)

        assertEquals(10f, distance.upTo(100f))
    }

    @Test
    fun listOpenedInItsMiddleHasNoBar() {
        scrolledPx = Int.MAX_VALUE

        assertEquals(100f, distance.upTo(100f))
    }
}