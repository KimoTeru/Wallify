package org.kimoteru.wallify.core.platform.managers.wallpaper

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import org.kimoteru.wallify.core.model.wallpaper.WallpaperCrop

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

    @Test
    fun surroundCoversTheScreen() {
        assertEquals(PixelArea(left = 1250, top = 0, width = 500, height = 1000), coveringPart(3000, 1000, 100, 200))
    }

    @Test
    fun blurSpreadsAnEdgeAndKeepsAPlainColor() {
        val plain = IntArray(400) { WHITE }.apply { blurSurround(width = 20) }
        assertTrue(plain.all { it == WHITE })

        val halves = IntArray(400) { index -> if (index % 20 < 10) BLACK else WHITE }.apply { blurSurround(width = 20) }
        val row = halves.slice(0 until 20).map { it and 0xFF }
        assertEquals(row.sorted(), row)
        assertTrue(row[9] in 1..254 && row[10] in 1..254)
    }
}