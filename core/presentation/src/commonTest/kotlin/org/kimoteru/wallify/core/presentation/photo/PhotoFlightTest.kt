package org.kimoteru.wallify.core.presentation.photo

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.IntSize
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PhotoFlightTest {

    private val window = IntSize(1000, 1000)
    private val cardPlace = Rect(Offset(100f, 200f), Size(200f, 300f))
    private val screenPlace = Rect(Offset(200f, 0f), Size(600f, 1000f))
    private val flight = PhotoFlight().apply { begin(card = card(), start = cardPlace, window = window) }

    /** The rectangle in the window that the photo is seen in. */
    private fun seenAt(progress: Float): Rect {
        val position = flight.at(progress = progress, place = screenPlace)
        val size = position.visible * position.scale
        val center = screenPlace.center + position.shift
        return Rect(center - Offset(size.width / 2, size.height / 2), size)
    }

    @Test
    fun flightStartsExactlyAtTheCard() {
        val seen = seenAt(0f)

        assertEquals(cardPlace.left, seen.left, absoluteTolerance = 0.01f)
        assertEquals(cardPlace.top, seen.top, absoluteTolerance = 0.01f)
        assertEquals(cardPlace.right, seen.right, absoluteTolerance = 0.01f)
        assertEquals(cardPlace.bottom, seen.bottom, absoluteTolerance = 0.01f)
    }

    @Test
    fun photoAlwaysFillsWhatIsSeenOfIt() {
        listOf(0f, 0.25f, 0.5f, 0.75f, 1f).forEach { progress ->
            val position = flight.at(progress = progress, place = screenPlace)

            assertTrue(position.visible.width <= screenPlace.width + 0.01f, "width at $progress")
            assertTrue(position.visible.height <= screenPlace.height + 0.01f, "height at $progress")
        }
    }

    @Test
    fun flightEndsAtThePlaceOnTheScreen() {
        val landed = PhotoFlight.Position(
            scale = 1f,
            shift = Offset.Zero,
            visible = screenPlace.size,
            visibleShift = Offset.Zero
        )

        assertEquals(landed, flight.at(progress = 1f, place = screenPlace))
    }

    @Test
    fun photoWiderThanTheWindowStartsWholeAndLandsCut() {
        // The proportions of the card, as high as the window.
        val wide = Rect(Offset(-100f, -400f), Size(1200f, 1800f))

        val start = flight.at(progress = 0f, place = wide)
        assertEquals(cardPlace.width, wide.width * start.scale, absoluteTolerance = 0.01f)
        assertEquals(cardPlace.height, wide.height * start.scale, absoluteTolerance = 0.01f)
        assertEquals(cardPlace.size, start.visible * start.scale)

        assertEquals(Size(1000f, 1000f), flight.at(progress = 1f, place = wide).visible)
    }

    @Test
    fun pictureMovedInsideItsCardStartsMovedAndTheCardDoesNot() {
        val shift = Offset(0f, 30f)
        flight.begin(card = card(), start = cardPlace, window = window, pictureShift = shift)

        val start = flight.at(progress = 0f, place = screenPlace)
        val picture = screenPlace.center + start.shift

        assertEquals(cardPlace.center + shift, picture)
        assertEquals(cardPlace.center, picture + start.visibleShift * start.scale)
        assertEquals(Offset.Zero, flight.at(progress = 1f, place = screenPlace).shift)
    }

    @Test
    fun pressedCardOfTheListStaysBehindThePhoto() {
        flight.place = screenPlace

        listOf(0f, 0.25f, 0.5f, 0.75f, 1f).forEach { progress ->
            val list = flight.listAt(progress)
            val center = cardPlace.center + list.shift
            val size = cardPlace.size * list.scale
            val photo = seenAt(progress)

            assertEquals(photo.center.x, center.x, absoluteTolerance = 0.01f)
            assertEquals(photo.center.y, center.y, absoluteTolerance = 0.01f)
            assertTrue(size.width <= photo.width + 0.01f && size.height <= photo.height + 0.01f, "at $progress")
        }
    }

    @Test
    fun listGrowsWithTheCardAndNeverShrinks() {
        flight.place = screenPlace
        assertEquals(PhotoFlight.ListPosition(cardPlace.center, scale = 1f, shift = Offset.Zero), flight.listAt(0f))
        assertEquals(3f, flight.listAt(1f).scale)

        flight.place = Rect(Offset.Zero, cardPlace.size / 2f)
        assertEquals(1f, flight.listAt(1f).scale)
    }

    @Test
    fun onlyTheLastPressedCardInTheSameWindowIsReturnedTo() {
        assertTrue(flight.hasStart(photoId = "p1", window = window))

        assertFalse(flight.hasStart(photoId = "p2", window = window))
        assertFalse(flight.hasStart(photoId = "p1", window = IntSize(800, 1000)))
        assertFalse(PhotoFlight().hasStart(photoId = "p1", window = window))
    }

    private fun card() = PhotoCardUi(
        id = "p1",
        imageUrl = "",
        lowImageUrl = "",
        aspectRatio = 0.6f,
        colorArgb = null,
        author = null
    )
}