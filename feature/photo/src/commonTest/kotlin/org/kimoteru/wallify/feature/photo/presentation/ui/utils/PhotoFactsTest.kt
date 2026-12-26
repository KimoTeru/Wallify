package org.kimoteru.wallify.feature.photo.presentation.ui.utils

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import org.kimoteru.wallify.core.model.photo.PhotoCoordinates
import org.kimoteru.wallify.core.model.photo.PhotoExif

class PhotoFactsTest {

    @Test
    fun usualRatiosAreNamed() {
        assertEquals("3:2", ratioName(6000, 4000))
        assertEquals("2:3", ratioName(4128, 6192))
        assertEquals("16:9", ratioName(3840, 2161))
        assertEquals("1:1", ratioName(3000, 3000))
    }

    @Test
    fun otherRatiosAreCounted() {
        assertEquals("6.0:1", ratioName(9000, 1500))
        assertEquals("1:1.46", ratioName(1000, 1460))
        assertNull(ratioName(0, 100))
    }

    @Test
    fun dateIsTheDayOfTheAuthor() {
        assertEquals(PhotoDate(year = 2016, month = 5, day = 3), "2016-05-03T23:00:28-04:00".toPhotoDate())
        assertNull("yesterday".toPhotoDate())
        assertNull("2016-13-03".toPhotoDate())
    }

    @Test
    fun coordinatesAreShortened() {
        assertEquals("45.4733, -73.6385", PhotoCoordinates(45.473298, -73.638488).toText())
    }

    @Test
    fun makerIsNotRepeated() {
        assertEquals("Canon EOS 40D", exif(make = "Canon", model = "Canon EOS 40D").cameraName())
        assertEquals("SONY ILCE-6700", exif(make = "SONY", model = "ILCE-6700").cameraName())
        assertEquals("SONY", exif(make = "SONY", model = null).cameraName())
        assertNull(exif(make = null, model = null).cameraName())
    }

    private fun exif(make: String?, model: String?) = PhotoExif(
        make = make,
        model = model,
        exposureTime = null,
        aperture = null,
        focalLength = null,
        iso = null
    )
}