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
}