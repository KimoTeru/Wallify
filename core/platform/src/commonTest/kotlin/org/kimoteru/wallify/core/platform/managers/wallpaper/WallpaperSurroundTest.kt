package org.kimoteru.wallify.core.platform.managers.wallpaper

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import org.kimoteru.wallify.core.model.wallpaper.WallpaperCrop
import org.kimoteru.wallify.core.model.wallpaper.WallpaperLayer

private const val WHITE = 0xFFFFFFFF.toInt()
private const val BLACK = 0xFF000000.toInt()

class WallpaperSurroundTest {

    @Test
    fun onlyAPhotoPastTheEdgeIsSurrounded() {
        assertFalse(WallpaperCrop(left = 0f, top = 0f, right = 1f, bottom = 1f).isPastEdge)
        assertTrue(WallpaperCrop(left = 0f, top = -0.1f, right = 1f, bottom = 0.9f).isPastEdge)
    }

    /** The whole wide photo on an upright screen: a band in the middle third. */
    @Test
    fun photoLiesWhereTheUserHasPutIt() {
        val crop = WallpaperCrop(left = 0f, top = -1f, right = 1f, bottom = 2f)

        assertEquals(PixelArea(left = 0, top = 1000, width = 1000, height = 1000), crop.photoPlace(1000, 3000))
    }

    /** A photo of four rows with a white one inside, on a screen three times higher: only the black edge goes on. */
    @Test
    fun onlyTheEdgeOfThePhotoIsAroundIt() {
        val crop = WallpaperCrop(left = 0f, top = -1f, right = 1f, bottom = 2f)
        val photo = intArrayOf(BLACK, WHITE, BLACK, BLACK)

        val screen = photo.layer(WallpaperLayer.Extension, photoWidth = 1, crop = crop, width = 1, height = 12)

        // One pixel wide, it is blurred by one more pixel on every pass.
        assertTrue((screen.take(2) + screen.takeLast(3)).all { it == BLACK })
        assertTrue(screen[5] != BLACK)
    }

    @Test
    fun wholePhotoIsReadNoSmallerThanItIsSeen() {
        val crop = WallpaperCrop(left = 0f, top = -1f, right = 1f, bottom = 2f)
        val photo = PixelArea(left = 0, top = 0, width = 4000, height = 4000)

        assertEquals(8, crop.sampleOfWhole(photo, width = 500, height = 1500))
        assertEquals(4, crop.sampleOfWhole(photo, width = 501, height = 1500))
    }

    @Test
    fun blurSpreadsAnEdgeAndKeepsAPlainColor() {
        val plain = IntArray(400) { WHITE }.apply { blurSurround(width = 20, share = 0.08f) }
        assertTrue(plain.all { it == WHITE })

        val halves = IntArray(400) { index -> if (index % 20 < 10) BLACK else WHITE }
        halves.blurSurround(width = 20, share = 0.08f)
        val row = halves.slice(0 until 20).map { it and 0xFF }
        assertEquals(row.sorted(), row)
        assertTrue(row[9] in 1..254 && row[10] in 1..254)
    }

    /** Six passes that each lose a part of a step made the fill darker than the photo and gave its colors steps. */
    @Test
    fun blurDoesNotMakeThePictureDarker() {
        val slope = IntArray(1600) { index -> (0xFF shl 24) or (100 + index % 40) }
        val before = slope.map { it and 0xFF }.average()

        slope.blurSurround(width = 40, share = 0.5f)

        assertEquals(before, slope.map { it and 0xFF }.average(), absoluteTolerance = 0.5)
    }

    /** It only breaks up the steps between close colors: seen by itself, it would be dirt on the wallpaper. */
    @Test
    fun grainIsTooWeakToBeSeen() {
        val alphas = grain().map { pixel -> pixel ushr 24 }

        assertEquals(GRAIN_SIDE * GRAIN_SIDE, alphas.size)
        assertTrue(alphas.max() in 1..3)
        assertEquals(setOf(WHITE and 0xFFFFFF, 0), grain().map { pixel -> pixel and 0xFFFFFF }.toSet())
    }
}