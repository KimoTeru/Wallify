package org.kimoteru.wallify.core.designsystem.ui.zoom

import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.saveable.SaverScope
import androidx.compose.runtime.snapshots.Snapshot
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

    /** Neither a side nor the lower edge opens, however far the photo is led. */
    @Test
    fun framedPhotoStaysAtTheSidesAndAtTheBottom() {
        listOf(Offset(9_000f, 0f), Offset(-9_000f, 0f), Offset(0f, -9_000f)).forEach { pan ->
            framed.transform(centroid = Offset(250f, 500f), zoom = 1f, pan = pan)
            assertFalse(framed.hasGap, "$pan")
        }
    }

    /** Over the photo there is room for the clock: it sticks for 80 pixels and opens by a third of the screen. */
    @Test
    fun framedPhotoIsLedDownFromTheUpperEdge() {
        framed.transform(centroid = Offset(250f, 500f), zoom = 1f, pan = Offset(0f, 180f))
        assertPart(left = 1 / 3f, top = -0.1f, right = 2 / 3f, bottom = 0.9f)
        assertTrue(framed.hasGap)

        framed.transform(centroid = Offset(250f, 500f), zoom = 1f, pan = Offset(0f, 9_000f))
        assertPart(left = 1 / 3f, top = -0.35f, right = 2 / 3f, bottom = 0.65f)
    }

    /** The screen asks for the gap in its first composition, when nothing is measured yet. */
    @Test
    fun gapAskedForBeforeTheMeasurementIsSeenLater() {
        val fresh = ZoomState(isFraming = true)
        val hasGap by derivedStateOf { fresh.hasGap }
        assertFalse(hasGap)

        fresh.viewport = Size(500f, 1000f)
        fresh.content = Size(1500f, 1000f)
        fresh.transform(centroid = Offset(250f, 500f), zoom = 0.01f, pan = Offset.Zero)
        Snapshot.sendApplyNotifications()

        assertTrue(hasGap)
    }

    /** All the free place is over it, wherever it is led: it lies on the lower edge from side to side. */
    @Test
    fun smallerFramedPhotoLiesAtTheBottom() {
        framed.transform(centroid = Offset(250f, 500f), zoom = 0.95f, pan = Offset.Zero)
        assertEquals(1f, framed.scale)

        framed.transform(centroid = Offset(250f, 500f), zoom = 0.01f, pan = Offset.Zero)
        assertPart(left = 0f, top = -2f, right = 1f, bottom = 1f)

        listOf(-9_000f, 9_000f).forEach { pan ->
            framed.transform(centroid = Offset(250f, 500f), zoom = 1f, pan = Offset(0f, pan))
            assertPart(left = 0f, top = -2f, right = 1f, bottom = 1f)
        }
    }

    /** Its top is not even, so there is nothing to fill the place over it with. */
    @Test
    fun framedPhotoWithoutRoomOverItCoversTheScreen() {
        framed.hasRoomOver = false

        framed.transform(centroid = Offset(250f, 500f), zoom = 0.01f, pan = Offset(0f, 9_000f))

        assertEquals(1f, framed.scale)
        assertFalse(framed.hasGap)
    }

    /** A photo higher than an upright screen is as wide as it from the start: smaller, it would leave the sides. */
    @Test
    fun framedPhotoIsNeverNarrowerThanAnUprightScreen() {
        framed.content = Size(500f, 2000f)

        framed.transform(centroid = Offset(250f, 500f), zoom = 0.01f, pan = Offset.Zero)

        assertEquals(1f, framed.scale)
    }

    /** On the screen of a computer an upright photo is a narrow strip of itself, so there all of it may be seen. */
    @Test
    fun uprightPhotoIsSeenWholeOnAWideScreen() {
        framed.viewport = Size(1000f, 500f)
        framed.content = Size(1000f, 2000f)

        framed.transform(centroid = Offset(500f, 250f), zoom = 0.01f, pan = Offset.Zero)

        assertPart(left = -1.5f, top = 0f, right = 2.5f, bottom = 1f)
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

    @Test
    fun smallerWindowKeepsTheChosenPartOfAFramedPhoto() {
        framed.transform(centroid = Offset(250f, 500f), zoom = 2f, pan = Offset(9_000f, 0f))

        framed.viewport = Size(250f, 500f)
        framed.content = Size(750f, 500f)
        framed.transform(centroid = Offset(125f, 250f), zoom = 1f, pan = Offset.Zero)

        assertPart(left = 0f, top = 1 / 4f, right = 1 / 6f, bottom = 3 / 4f)
    }

    @Test
    fun smallerWindowKeepsTheChosenPartOfAnEnlargedPhoto() {
        state.transform(centroid = Offset(500f, 500f), zoom = 3f, pan = Offset(9_000f, 9_000f))

        state.viewport = Size(500f, 500f)
        state.content = Size(250f, 500f)

        assertEquals(Offset(125f, 500f), state.offset)
    }

    @Test
    fun widerWindowDoesNotLeaveTheEnlargedPhotoOffItsEdge() {
        state.transform(centroid = Offset(500f, 500f), zoom = 3f, pan = Offset(9_000f, 9_000f))

        state.viewport = Size(1400f, 1000f)

        assertEquals(Offset(50f, 1000f), state.offset)
    }

    @Test
    fun savedFrameChoosesTheSamePartInAWindowOfAnotherSize() {
        framed.transform(centroid = Offset(250f, 500f), zoom = 2f, pan = Offset(100f, 50f))
        val saved = with(ZoomState.Saver) { SaverScope { true }.save(framed) }

        val restored = checkNotNull(ZoomState.Saver.restore(checkNotNull(saved)))
        restored.viewport = Size(250f, 500f)
        restored.content = Size(750f, 500f)

        // Drawn 1500 × 1000 in a place of 250 × 500, led by 50 and 25 pixels from the middle.
        val part = restored.visiblePart()
        assertEquals(0.383f, part.left, absoluteTolerance = 0.001f)
        assertEquals(0.225f, part.top, absoluteTolerance = 0.001f)
        assertEquals(0.55f, part.right, absoluteTolerance = 0.001f)
        assertEquals(0.725f, part.bottom, absoluteTolerance = 0.001f)
    }

    private fun assertPart(left: Float, top: Float, right: Float, bottom: Float) {
        val part = framed.visiblePart()

        listOf(left to part.left, top to part.top, right to part.right, bottom to part.bottom)
            .forEach { (expected, actual) -> assertEquals(expected, actual, absoluteTolerance = 0.001f) }
    }
}