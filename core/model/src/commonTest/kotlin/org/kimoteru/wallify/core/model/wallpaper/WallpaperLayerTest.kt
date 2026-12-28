package org.kimoteru.wallify.core.model.wallpaper

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private const val PHONE = 0.5f

class WallpaperLayerTest {

    /** The whole photo is a band in the middle third of the screen. */
    private val band = WallpaperCrop(left = 0f, top = -1f, right = 1f, bottom = 2f)

    @Test
    fun photoThatCoversTheScreenIsDrawnAsItIs() {
        listOf(
            WallpaperCrop(left = 0.2f, top = 0f, right = 0.7f, bottom = 1f),
            WallpaperCrop(left = 0f, top = -0.0001f, right = 1f, bottom = 1f)
        ).forEach { crop ->
            WallpaperLayer.entries.forEach { layer ->
                assertEquals(emptyList(), crop.fades(layer, PHONE))
                assertEquals(PhotoBand(0f, 1f, crop.left, crop.right), crop.columns(layer).single())
            }
        }
    }

    @Test
    fun edgesOfThePhotoMeltInwards() {
        val (upper, lower) = band.fades(WallpaperLayer.Photo, PHONE)

        assertTrue(upper.isVertical && lower.isVertical)
        assertEquals(1 / 3f, upper.from, absoluteTolerance = 0.001f)
        assertEquals(2 / 3f, lower.from, absoluteTolerance = 0.001f)
        assertTrue(upper.to > upper.from && lower.to < lower.from)
        assertTrue(upper.to < lower.to)
    }

    /** At the photo its extension is whole, and it is gone further out. */
    @Test
    fun extensionTurnsIntoTheFillOutwards() {
        val (upper, lower) = band.fades(WallpaperLayer.Extension, PHONE)

        assertEquals(1 / 3f, upper.to, absoluteTolerance = 0.001f)
        assertEquals(2 / 3f, lower.to, absoluteTolerance = 0.001f)
        assertTrue(upper.from < upper.to && lower.from > lower.to)
        assertEquals(emptyList(), band.fades(WallpaperLayer.Fill, PHONE))
    }

    /** Past the edge there is only a narrow strip along it, and it starts with the edge itself. */
    @Test
    fun onlyTheEdgeGoesOnPastThePhoto() {
        val (over, photo, under) = band.rows(WallpaperLayer.Extension)

        assertEquals(0f to 1f, photo.photoFrom to photo.photoTo)
        assertEquals(0f to 1f, over.photoTo to under.photoFrom)
        assertTrue(over.photoFrom < 0.1f && under.photoTo > 0.9f)
        assertEquals(listOf(0f, over.to, under.from, 1f), listOf(over.from, photo.from, photo.to, under.to))
    }

    @Test
    fun fillHasNothingOfTheMiddleOfThePhoto() {
        val upper = WallpaperCrop(left = 0f, top = -1f, right = 1f, bottom = 1f).rows(WallpaperLayer.Fill).single()
        assertEquals(0f to 1f, upper.from to upper.to)
        assertTrue(maxOf(upper.photoFrom, upper.photoTo) < 0.1f)

        val both = band.rows(WallpaperLayer.Fill)
        assertTrue(both.none { part -> part.photoFrom in 0.1f..0.9f || part.photoTo in 0.1f..0.9f })
    }

    @Test
    fun meltingGrowsWithTheGap() {
        val crop = WallpaperCrop(left = -0.01f, top = 0f, right = 0.99f, bottom = 1f)
        val fade = crop.fades(WallpaperLayer.Photo, PHONE).single()

        assertEquals(0.01f, fade.from, absoluteTolerance = 0.001f)
        assertEquals(0.02f, fade.to, absoluteTolerance = 0.001f)
    }

    /** The same depth in pixels on both sides, whatever the proportions of the screen are. */
    @Test
    fun fadeIsAsDeepAcrossAsItIsAlong() {
        val crop = WallpaperCrop(left = -0.5f, top = -0.5f, right = 1.5f, bottom = 1.5f)

        listOf(PHONE, 1.6f).forEach { ratio ->
            val fades = crop.fades(WallpaperLayer.Extension, ratio)
            val across = fades.first { fade -> !fade.isVertical }
            val along = fades.first { fade -> fade.isVertical }

            assertEquals((across.to - across.from) * ratio, along.to - along.from, absoluteTolerance = 0.001f)
        }
    }
}