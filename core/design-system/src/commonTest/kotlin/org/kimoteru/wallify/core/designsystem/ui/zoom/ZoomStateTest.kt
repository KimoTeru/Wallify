package org.kimoteru.wallify.core.designsystem.ui.zoom

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ZoomStateTest {

    /** An upright photo in the middle of a square window. */
    private val state = ZoomState().apply {
        viewport = Size(1000f, 1000f)
        content = Size(500f, 1000f)
    }

    /** Where a point of the content, given from its center, is drawn in the window. */
    private fun drawn(point: Offset): Offset = Offset(500f, 500f) + state.offset + point * state.scale

    @Test
    fun pointUnderTheMouseStaysThere() {
        val point = Offset(0f, 300f)
        val before = drawn(point)

        state.transform(centroid = before, zoom = 3f, pan = Offset.Zero)

        assertEquals(3f, state.scale)
        assertEquals(before, drawn(point))
    }

    @Test
    fun scaleStaysInItsLimits() {
        state.transform(centroid = Offset(500f, 500f), zoom = 100f, pan = Offset.Zero)
        assertEquals(ZoomState.MAX_SCALE, state.scale)

        state.transform(centroid = Offset(500f, 500f), zoom = 0.001f, pan = Offset.Zero)
        assertEquals(1f, state.scale)
        assertFalse(state.isZoomed)
    }

    @Test
    fun photoIsNotDraggedOffItsPlace() {
        state.transform(centroid = Offset(500f, 500f), zoom = 3f, pan = Offset.Zero)

        state.transform(centroid = Offset(500f, 500f), zoom = 1f, pan = Offset(9_000f, 9_000f))

        // Three times larger it is 1500 × 3000 in a window of 1000: a half of what does not fit goes to each side.
        assertEquals(Offset(250f, 1000f), state.offset)
    }

    @Test
    fun sideThatFitsStaysInTheMiddle() {
        state.transform(centroid = Offset(500f, 500f), zoom = 1.5f, pan = Offset(300f, 0f))

        assertTrue(state.isZoomed)
        assertEquals(0f, state.offset.x)
    }

    @Test
    fun photoOfItsOwnSizeIsNotDragged() {
        state.content = Size(1000f, 2000f)

        state.transform(centroid = Offset(500f, 500f), zoom = 1f, pan = Offset(0f, 100f))

        assertEquals(Offset.Zero, state.offset)
    }

    @Test
    fun smallerAgainThePhotoReturnsToItsPlace() {
        state.transform(centroid = Offset(100f, 100f), zoom = 4f, pan = Offset(80f, 80f))

        state.transform(centroid = Offset(900f, 900f), zoom = 0.1f, pan = Offset.Zero)

        assertEquals(Offset.Zero, state.offset)
    }

    /** A wide photo over an upright screen: three screens of it stand side by side. */
    private val framed = ZoomState(isFraming = true).apply {
        viewport = Size(500f, 1000f)
        content = Size(1500f, 1000f)
    }

    @Test
    fun framedPhotoIsDraggedAtItsOwnSizeToItsEdge() {
        assertPart(left = 1 / 3f, top = 0f, right = 2 / 3f, bottom = 1f)

        framed.transform(centroid = Offset(250f, 500f), zoom = 1f, pan = Offset(530f, 60f))

        assertPart(left = 0f, top = 0f, right = 1 / 3f, bottom = 1f)
        assertFalse(framed.hasGap)
    }

    /** The left edge of the photo is in 500 pixels, it sticks for 40 more and stops at 175 past the edge. */
    @Test
    fun framedPhotoIsLedPastItsEdgeButNotAway() {
        framed.transform(centroid = Offset(250f, 500f), zoom = 1f, pan = Offset(640f, 0f))
        assertPart(left = -1 / 15f, top = 0f, right = 4 / 15f, bottom = 1f)
        assertTrue(framed.hasGap)

        framed.transform(centroid = Offset(250f, 500f), zoom = 1f, pan = Offset(9_000f, 0f))
        assertPart(left = -175 / 1500f, top = 0f, right = 325 / 1500f, bottom = 1f)
    }

    @Test
    fun framedPhotoGetsSmallerUntilTheWholeOfItIsSeen() {
        framed.transform(centroid = Offset(250f, 500f), zoom = 0.95f, pan = Offset.Zero)
        assertEquals(1f, framed.scale)

        framed.transform(centroid = Offset(250f, 500f), zoom = 0.01f, pan = Offset.Zero)
        assertPart(left = 0f, top = -1f, right = 1f, bottom = 2f)
    }

    @Test
    fun visiblePartGetsSmallerWithTheScale() {
        framed.transform(centroid = Offset(250f, 500f), zoom = 2f, pan = Offset.Zero)

        assertPart(left = 5 / 12f, top = 1 / 4f, right = 7 / 12f, bottom = 3 / 4f)
    }

    @Test
    fun secondFrameGoesOnFromTheFirstAndThenByItself() {
        framed.transform(centroid = Offset(250f, 500f), zoom = 2f, pan = Offset.Zero)
        val second = ZoomState(isFraming = true).apply { continueFrom(framed) }
        assertEquals(framed.visiblePart(), second.visiblePart())

        second.transform(centroid = Offset(250f, 500f), zoom = 1f, pan = Offset(100f, 0f))
        assertPart(left = 5 / 12f, top = 1 / 4f, right = 7 / 12f, bottom = 3 / 4f)
        assertTrue(second.visiblePart().left < framed.visiblePart().left)
    }

    private fun assertPart(left: Float, top: Float, right: Float, bottom: Float) {
        val part = framed.visiblePart()

        listOf(left to part.left, top to part.top, right to part.right, bottom to part.bottom)
            .forEach { (expected, actual) -> assertEquals(expected, actual, absoluteTolerance = 0.001f) }
    }
}