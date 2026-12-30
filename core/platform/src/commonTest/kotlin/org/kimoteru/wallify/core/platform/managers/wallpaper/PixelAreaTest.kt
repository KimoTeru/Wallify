package org.kimoteru.wallify.core.platform.managers.wallpaper

import kotlin.test.Test
import kotlin.test.assertEquals
import org.kimoteru.wallify.core.model.wallpaper.WallpaperCrop

class PixelAreaTest {

    @Test
    fun cropBecomesPixels() {
        val area = WallpaperCrop(left = 0.25f, top = 0f, right = 0.75f, bottom = 1f).toPixels(4000, 3000)

        assertEquals(PixelArea(left = 1000, top = 0, width = 2000, height = 3000), area)
    }

    @Test
    fun areaStaysInsideThePictureAndIsNotEmpty() {
        assertEquals(PixelArea(0, 0, 10, 10), WallpaperCrop(-1f, -1f, 2f, 2f).toPixels(10, 10))
        assertEquals(PixelArea(9, 9, 1, 1), WallpaperCrop(1f, 1f, 1f, 1f).toPixels(10, 10))
    }

    @Test
    fun largePhotoIsReadSmallerButNotSmallerThanTheScreen() {
        val area = PixelArea(left = 0, top = 0, width = 5000, height = 10_000)

        assertEquals(4, area.sampleFor(screenWidth = 1080, screenHeight = 2400))
        assertEquals(1, area.sampleFor(screenWidth = 3000, screenHeight = 6000))
    }

    /** The wide photo takes 1440 × 960 of the screen, so a quarter of its side is enough; a half of that is not. */
    @Test
    fun photoWithASurroundIsReadForItsPlaceAndNotForTheWholeScreen() {
        val crop = WallpaperCrop(left = 0f, top = -2.25f, right = 1f, bottom = 1f)

        val sample = crop.sampleOfPart(PixelArea(0, 0, 6000, 4000), width = 1440, height = 3120)

        assertEquals(4, sample)
    }
}