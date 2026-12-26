package org.kimoteru.wallify.feature.photo.presentation.ui.utils

import androidx.compose.ui.geometry.Size
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ScreensPlaceTest {

    private val screen = Size(400f, 800f)

    @Test
    fun oneScreenStandsInTheMiddleAndTakesTheHeight() {
        val position = place(Size(400f, 640f)).at(pair = 0f, side = 0f)

        assertEquals(0.75f, position.scale)
        assertEquals(0f, position.shift.getDistance())
    }

    @Test
    fun twoScreensDoNotTouchEachOtherOrTheEdges() {
        val place = place(Size(400f, 640f))
        val left = place.at(pair = 1f, side = -1f)
        val right = place.at(pair = 1f, side = 1f)
        val halfWidth = screen.width * left.scale / 2

        assertTrue(left.shift.x + halfWidth < right.shift.x - halfWidth)
        assertTrue(right.shift.x + halfWidth < 200f)
        assertEquals(left.scale, right.scale)
    }

    /** A large font leaves the panel no room for the screens: the size must not get below zero. */
    @Test
    fun thereMayBeNoPlaceAtAll() {
        assertEquals(0f, place(Size(400f, 10f)).at(pair = 1f, side = 1f).scale)
    }

    private fun place(size: Size) = ScreensPlace(place = size, screen = screen, gap = 20f, labelHeight = 30f)
}