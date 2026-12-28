package org.kimoteru.wallify.core.platform.managers.image

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private const val WIDTH = 256
private const val HEIGHT = 12

class PhotoTopTest {

    @Test
    fun skyIsCalmThoughItGetsLighterToTheSide() {
        assertTrue(top { _, _ -> 120 }.isCalm())
        assertTrue(top { x, _ -> 120 + x * 60 / WIDTH }.isCalm())
    }

    /** The noise of the camera is in every photo and is gone in a patch. */
    @Test
    fun noiseDoesNotSpoilTheSky() {
        val random = Random(seed = 1)

        assertTrue(top { _, _ -> 120 + random.nextInt(-6, 7) }.isCalm())
    }

    @Test
    fun leavesAreNotCalm() {
        val random = Random(seed = 1)
        val leaves = List(WIDTH / 8) { random.nextInt(20, 160) }

        assertFalse(top { x, _ -> leaves[x / 8] }.isCalm())
    }

    /** There is only one border here, so the neighbours are almost the same everywhere. */
    @Test
    fun hillBesideTheSkyIsNotCalm() {
        assertFalse(top { x, _ -> if (x < WIDTH / 2) 40 else 200 }.isCalm())
    }

    @Test
    fun photoOfOnePixelIsNotCalm() {
        assertFalse(PhotoTop(width = 1, pixels = intArrayOf(0)).isCalm())
    }

    private fun top(gray: (x: Int, y: Int) -> Int) = PhotoTop(
        width = WIDTH,
        pixels = IntArray(WIDTH * HEIGHT) { index -> gray(index % WIDTH, index / WIDTH) * 0x010101 }
    )
}